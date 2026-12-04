import json
import ssl
import threading
import time
import urllib.error
import urllib.request

import pytest

from amin_captions.cli import certificate_files, secure_state
from amin_captions.core import CaptionBuffer, Pairing, Source, fingerprint, now_ms
from amin_captions.media import parse_playlist, next_segments, Segment
from amin_captions.server import CaptionServer, enable_tls


def source():
    return Source("dw-english", "http://127.0.0.1:8000/test.m3u8", "Creator-owned test speech", "Amin TV test", True)


def test_source_requires_allowlist_permission_and_tls():
    for channel, url, permission in [("other", "https://example.org/a", "yes"),
                                      ("dw-english", "http://example.org/a", "yes"),
                                      ("dw-english", "https://example.org/a", "")]:
        with pytest.raises(ValueError):
            Source(channel, url, permission, "test")


def test_private_state_never_restricts_an_unrelated_existing_directory(tmp_path):
    unrelated = tmp_path / "existing"
    unrelated.mkdir()
    (unrelated / "owner-file").write_text("preserve")
    with pytest.raises(ValueError):
        secure_state(unrelated)
    assert (unrelated / "owner-file").read_text() == "preserve"
    assert not (unrelated / ".amin-caption-state").exists()
    private = tmp_path / "new-caption-state"
    secure_state(private)
    secure_state(private)  # Recognised dedicated state can reopen across service restarts.
    assert (private / ".amin-caption-state").read_text() == "amin-caption-state-v1"


def test_bounded_queue_cursor_epoch_and_expiry():
    b = CaptionBuffer(source())
    now = now_ms()
    for i in range(50):
        b.publish(now - 1000 + i, now + 100 + i, "آزمایش", produced=now)
    snapshot = b.snapshot("", 0, at=now)
    assert len(snapshot["cues"]) == 32
    assert snapshot["cues"][0]["seq"] == 19
    assert not b.snapshot(b.epoch, 50, at=now)["cues"]
    assert not b.snapshot("", 0, at=now + 61000)["cues"]
    old = b.epoch
    b.reset()
    assert b.epoch != old and not b.events and b.sequence == 0


def test_stale_future_out_of_order_and_failure_never_replay_headline():
    b, now = CaptionBuffer(source()), now_ms()
    assert not b.publish(now - 80000, now - 70000, "قدیمی", produced=now)
    assert not b.publish(now + 3000, now + 4000, "آینده", produced=now)
    assert b.publish(now - 1000, now, "یک", produced=now)
    assert not b.publish(now - 1500, now, "دو", produced=now)
    b.status("unavailable")
    assert not b.snapshot("", 0)["cues"]


def test_pair_code_one_use_rate_limited_expiring():
    p = Pairing()
    token = p.pair(p.code)
    assert token and p.allowed(token)
    assert p.pair(p.code) is None
    assert not p.allowed("wrong")
    p = Pairing()
    for _ in range(10):
        p.pair("not-the-code")
    assert p.pair(p.code) is None
    p = Pairing()
    p.expires = time.monotonic() - 1
    assert p.pair(p.code) is None


def playlist(extra="", uri="a.ts"):
    return "#EXTM3U\n#EXT-X-DISCONTINUITY-SEQUENCE:3\n" + extra + (
        "#EXT-X-PROGRAM-DATE-TIME:2026-12-04T20:00:00Z\n#EXTINF:6.000,\n" + uri +
        "\n#EXT-X-DISCONTINUITY\n#EXTINF:6.000,\nb.ts\n")


def test_pdt_duration_discontinuity_relative_urls():
    rows = parse_playlist(playlist(), "https://example.org/live/index.m3u8")
    assert rows[0].url == "https://example.org/live/a.ts"
    assert rows[1].start_ms - rows[0].start_ms == 6000
    assert [s.discontinuity for s in rows] == [3, 4]


def test_live_join_never_reprocesses_older_neighbours_and_outage_skips_backlog():
    rows = [Segment(f"https://example.org/{i}.ts", 100000 + i * 6000, 6, 0) for i in range(10)]
    first = next_segments(rows[:4], None)
    assert first == [rows[3]]
    assert next_segments(rows[:4], first[0]) == []
    assert next_segments(rows[:5], first[0]) == [rows[4]]
    assert next_segments(rows, first[0]) == [rows[9]]
    assert next_segments(rows[:2], rows[9]) == [rows[1]]  # explicit clock reset, not stale caption replay


@pytest.mark.parametrize("text", [playlist('#EXT-X-KEY:METHOD=AES-128,URI="secret"\n'),
                                     playlist(uri="https://other.example/a.ts"),
                                     "#EXTM3U\n#EXTINF:6,\na.ts\n",
                                     "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1\na.m3u8\n",
                                     playlist().replace("6.000", "30.000")])
def test_bad_protected_unbounded_untimed_sources_rejected(text):
    with pytest.raises(ValueError):
        parse_playlist(text, "https://example.org/live/index.m3u8")


def test_actual_tls_pairing_authentication_and_caption_delivery(tmp_path):
    cert, key, pin = certificate_files(tmp_path)
    assert len(pin) == 64
    p, b = Pairing(), CaptionBuffer(source())
    server = CaptionServer(("127.0.0.1", 0), {"dw-english": b}, p)
    enable_tls(server, cert, key)
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()
    context = ssl.create_default_context(cafile=str(cert))
    context.check_hostname = False  # Unit client trusts this one explicit self-signed test certificate.
    base = f"https://127.0.0.1:{server.server_port}"
    def request(path, token=None, data=None):
        headers = {"Authorization": "Bearer " + token} if token else {}
        req = urllib.request.Request(base + path, data=data, headers=headers)
        with urllib.request.urlopen(req, context=context, timeout=3) as response:
            return json.load(response)
    try:
        with pytest.raises(urllib.error.HTTPError) as error:
            request("/v1/channels")
        assert error.value.code == 401
        with pytest.raises(urllib.error.HTTPError) as malformed:
            request("/v1/pair", data=b"[]")
        assert malformed.value.code == 400
        token = request("/v1/pair", data=json.dumps({"code": p.code}).encode())["token"]
        assert request("/v1/channels", token)["channels"][0]["testMedia"]
        now = now_ms()
        b.publish(now - 1000, now + 1000, "این یک آزمایش است", produced=now)
        result = request("/v1/captions?channel=dw-english&epoch=&after=0", token)
        # parse_qs ignores blank epoch; the server defaults it to the empty cursor correctly.
        assert result["cues"][0]["text"] == "این یک آزمایش است"
        assert result["sourceFingerprint"] == fingerprint(source().url)
        with pytest.raises(urllib.error.HTTPError):
            request("/v1/captions?channel=not-supported", token)
        with pytest.raises(urllib.error.HTTPError):
            request("/v1/pair", data=json.dumps({"code": p.code}).encode())
    finally:
        server.shutdown()
        server.server_close()
        thread.join(timeout=3)
