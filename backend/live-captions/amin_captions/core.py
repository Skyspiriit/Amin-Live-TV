"""Bounded caption protocol. No media, credentials or transcripts are written to logs."""
from __future__ import annotations

import hashlib
import secrets
import threading
import time
from collections import deque
from dataclasses import dataclass

CHANNELS = frozenset({"dw-english", "france24-english"})


def now_ms() -> int:
    return time.time_ns() // 1_000_000


def fingerprint(url: str) -> str:
    return hashlib.sha256(url.encode()).hexdigest()


@dataclass(frozen=True)
class Source:
    channel: str
    url: str
    permission: str
    attribution: str
    test_media: bool = False

    def __post_init__(self):
        if self.channel not in CHANNELS or not self.permission.strip() or not self.attribution.strip():
            raise ValueError("An allowlisted channel and documented media permission/attribution are required")
        if not self.url.startswith("https://") and not (
            self.test_media and self.url.startswith("http://127.0.0.1:")
        ):
            raise ValueError("Source requires HTTPS (loopback HTTP only for explicitly labelled test media)")


class CaptionBuffer:
    def __init__(self, source: Source):
        self.source = source
        self.lock = threading.Lock()
        self.events = deque(maxlen=32)
        self.epoch = secrets.token_hex(16)
        self.sequence = 0
        self.state = "starting"
        self.last_request = 0.0
        self.last_media_ms = 0

    def reset(self, state="starting"):
        with self.lock:
            self.epoch = secrets.token_hex(16)
            self.sequence = 0
            self.events.clear()
            self.state = state
            self.last_media_ms = 0

    def status(self, value: str):
        with self.lock:
            self.state = value
            if value != "ready":
                self.events.clear()

    def publish(self, start: int, end: int, text: str, *, produced: int | None = None):
        produced = now_ms() if produced is None else produced
        if not (0 < end - start <= 12_000) or not text.strip() or len(text) > 180:
            raise ValueError("Invalid caption bounds")
        # Captured stale content and hallucinated far-future timestamps are never delivered.
        if end < produced - 60_000 or start > produced + 2_000:
            return False
        with self.lock:
            if self.events and start < self.events[-1]["startMs"]:
                return False
            self.sequence += 1
            self.events.append(dict(seq=self.sequence, startMs=start, endMs=end, text=text,
                                    producedMs=produced, expiresMs=end + 60_000))
            self.state = "ready"
        return True

    def snapshot(self, epoch: str, after: int, *, at: int | None = None):
        at = now_ms() if at is None else at
        with self.lock:
            self.last_request = time.monotonic()
            events = [e for e in self.events if e["expiresMs"] > at and
                      (epoch != self.epoch or e["seq"] > after)]
            return dict(version=1, channel=self.source.channel, epoch=self.epoch,
                        sourceFingerprint=fingerprint(self.source.url), serverMs=at,
                        state=self.state, testMedia=self.source.test_media, cues=events)


class Pairing:
    def __init__(self, tokens: set[str] | None = None):
        self.tokens = tokens or set()
        self.code = f"{secrets.randbelow(1_000_000):06d}"
        self.expires = time.monotonic() + 300
        self.attempts = 0
        self.lock = threading.Lock()

    def pair(self, code: str) -> str | None:
        with self.lock:
            self.attempts += 1
            if self.attempts > 10 or time.monotonic() > self.expires or len(self.tokens) >= 8:
                return None
            if not secrets.compare_digest(code, self.code):
                return None
            token = secrets.token_urlsafe(32)
            self.tokens.add(token)
            # One-time code; restarting the service creates another expiring code.
            self.expires = 0
            return token

    def allowed(self, token: str) -> bool:
        with self.lock:
            return any(secrets.compare_digest(token, t) for t in self.tokens)
