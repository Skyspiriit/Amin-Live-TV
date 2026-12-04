from __future__ import annotations

import io
import time
from dataclasses import dataclass
from datetime import datetime
from urllib.parse import urljoin, urlsplit

import httpx

from .core import CaptionBuffer, now_ms


@dataclass(frozen=True)
class Segment:
    url: str
    start_ms: int
    duration: float
    discontinuity: int


def parse_playlist(text: str, base: str) -> list[Segment]:
    if not text.startswith("#EXTM3U") or len(text) > 256_000:
        raise ValueError("Invalid/big HLS playlist")
    if "#EXT-X-STREAM-INF" in text:
        raise ValueError("Configure a timestamped media playlist, not a master playlist")
    result, start, duration, discontinuity = [], None, None, 0
    for line in text.splitlines():
        line = line.strip()
        if line.startswith("#EXT-X-KEY:") and "METHOD=NONE" not in line:
            raise ValueError("Encrypted audio is not supported or bypassed")
        if line.startswith("#EXT-X-DISCONTINUITY-SEQUENCE:"):
            discontinuity = int(line.split(":", 1)[1])
        elif line == "#EXT-X-DISCONTINUITY":
            discontinuity += 1
        elif line.startswith("#EXT-X-PROGRAM-DATE-TIME:"):
            value = datetime.fromisoformat(line.split(":", 1)[1].replace("Z", "+00:00"))
            if value.tzinfo is None:
                raise ValueError("Programme timestamps require a timezone")
            start = round(value.timestamp() * 1000)
        elif line.startswith("#EXTINF:"):
            duration = float(line.split(":", 1)[1].split(",")[0])
        elif line and not line.startswith("#"):
            if start is None or duration is None or not 0 < duration <= 10:
                raise ValueError("Missing/unsupported programme timeline")
            target = urljoin(base, line)
            if urlsplit(target).netloc != urlsplit(base).netloc or urlsplit(target).scheme != urlsplit(base).scheme:
                raise ValueError("Cross-origin media requires a separately reviewed source")
            result.append(Segment(target, start, duration, discontinuity))
            start += round(duration * 1000)
            duration = None
    if not result:
        raise ValueError("No timestamped media segments")
    return result


def decode_audio(data: bytes):
    """Decode only audio; preserve its original container offset. No video/model work on TV."""
    import av
    import numpy as np
    blocks, first_pts = [], None
    with av.open(io.BytesIO(data), mode="r") as container:
        audio = next((s for s in container.streams if s.type == "audio"), None)
        if audio is None:
            raise ValueError("No audio stream")
        # TS audio can start a few milliseconds after video. PDT describes the segment origin.
        origin = float(container.start_time or 0) / av.time_base
        resampler = av.AudioResampler(format="fltp", layout="mono", rate=16000)
        for frame in container.decode(audio):
            if first_pts is None:
                first_pts = float(frame.pts * frame.time_base) if frame.pts is not None else origin
            for output in resampler.resample(frame):
                blocks.append(output.to_ndarray().reshape(-1))
                if sum(len(b) for b in blocks) > 16000 * 12:
                    raise ValueError("Audio segment exceeded time budget")
        for output in resampler.resample(None):
            blocks.append(output.to_ndarray().reshape(-1))
    if not blocks:
        raise ValueError("No decoded audio")
    return np.concatenate(blocks).astype("float32"), max(-.5, min(.5, (first_pts or origin) - origin))


def limited_get(client: httpx.Client, url: str, maximum: int) -> bytes:
    with client.stream("GET", url) as response:
        response.raise_for_status()
        data = bytearray()
        for block in response.iter_bytes():
            data.extend(block)
            if len(data) > maximum:
                raise ValueError("Response exceeded limit")
        return bytes(data)


def next_segments(segments: list[Segment], previous: Segment | None) -> list[Segment]:
    # Joining a live window starts at its newest complete segment, never at the older neighbours
    # which the next playlist refresh still contains. After falling behind, jump to live again.
    if previous is None:
        return segments[-1:]
    fresh = [s for s in segments[-3:] if s.start_ms > previous.start_ms]
    if fresh and fresh[0].start_ms > previous.start_ms + previous.duration * 1000 + 1500:
        return fresh[-1:]
    if not fresh and segments[-1].start_ms < previous.start_ms - 1500:
        return segments[-1:]  # backwards programme clock -> caller starts a new epoch
    return fresh


def run_worker(buffer: CaptionBuffer, models, stopped, metrics):
    previous = None
    with httpx.Client(timeout=httpx.Timeout(8, connect=4), follow_redirects=False,
                      headers={"User-Agent": "AminTV-caption-research/0.1"}) as client:
        while not stopped.is_set():
            if time.monotonic() - buffer.last_request > 15:
                buffer.status("idle")
                previous = None
                stopped.wait(1)
                continue
            try:
                segments = parse_playlist(limited_get(client, buffer.source.url, 256_000).decode(), buffer.source.url)
                # Never consume a historical window or accumulate catch-up jobs after an outage.
                fresh = next_segments(segments, previous)
                for segment in fresh:
                    if stopped.is_set():
                        break
                    if previous is not None and (segment.discontinuity != previous.discontinuity or
                            abs(segment.start_ms - previous.start_ms - previous.duration * 1000) > 1500):
                        buffer.reset()
                    previous = segment
                    if now_ms() - segment.start_ms > 45_000:
                        raise ValueError("Source media clock is stale")
                    samples, offset = decode_audio(limited_get(client, segment.url, 12_000_000))
                    started = time.monotonic()
                    speech = models.process(samples)
                    if now_ms() - segment.start_ms > 45_000:
                        raise ValueError("Inference missed live budget")
                    buffer.status("ready")
                    for item in speech:
                        start = segment.start_ms + round((item.start_s + offset) * 1000)
                        end = segment.start_ms + round((item.end_s + offset) * 1000)
                        if buffer.publish(start, end, item.persian):
                            metrics(dict(channel=buffer.source.channel, testMedia=buffer.source.test_media,
                                         asrMs=round(item.asr_ms), translationMs=round(item.translation_ms),
                                         contentToProducedMs=now_ms() - start,
                                         windowProcessingMs=round((time.monotonic() - started) * 1000)))
                    buffer.last_media_ms = now_ms()
                if buffer.last_media_ms and now_ms() - buffer.last_media_ms > 15_000:
                    raise ValueError("Source stopped advancing")
                stopped.wait(.7)
            except Exception as error:
                # Never print token URLs, raw speech, captions or exception response bodies.
                buffer.status("unavailable")
                metrics(dict(channel=buffer.source.channel, error=type(error).__name__))
                previous = None
                stopped.wait(3)
