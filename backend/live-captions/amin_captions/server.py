from __future__ import annotations

import json
import ssl
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlsplit

from .core import CaptionBuffer, Pairing, fingerprint


class CaptionServer(ThreadingHTTPServer):
    daemon_threads = True
    allow_reuse_address = True
    request_queue_size = 8

    def __init__(self, address, buffers: dict[str, CaptionBuffer], pairing: Pairing, save_tokens=lambda _: None):
        super().__init__(address, CaptionHandler)
        self.buffers, self.pairing, self.save_tokens = buffers, pairing, save_tokens
        self.slots = threading.BoundedSemaphore(8)
        self.tls_context = None

    def get_request(self):
        request, address = super().get_request()
        request.settimeout(3)
        try:
            if self.tls_context is not None:
                request = self.tls_context.wrap_socket(request, server_side=True)
            return request, address
        except Exception:
            request.close()
            raise

    def process_request(self, request, client_address):
        if not self.slots.acquire(blocking=False):
            self.shutdown_request(request)
            return
        try:
            super().process_request(request, client_address)
        except Exception:
            self.slots.release()
            raise

    def process_request_thread(self, request, client_address):
        try:
            super().process_request_thread(request, client_address)
        finally:
            self.slots.release()


class CaptionHandler(BaseHTTPRequestHandler):
    server: CaptionServer
    protocol_version = "HTTP/1.0"

    def setup(self):
        self.request.settimeout(8)
        super().setup()

    def log_message(self, *_):
        pass  # Request paths/authentication are deliberately never logged.

    def send_json(self, status: int, document):
        data = json.dumps(document, ensure_ascii=False, separators=(",", ":")).encode()
        if len(data) > 32_768:
            status, data = 503, b'{"error":"response_limit"}'
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def authorised(self):
        value = self.headers.get("Authorization", "")
        return value.startswith("Bearer ") and len(value) < 200 and self.server.pairing.allowed(value[7:])

    def do_POST(self):
        if self.path != "/v1/pair":
            return self.send_json(404, {"error": "not_found"})
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if not 0 < length <= 128:
                raise ValueError()
            document = json.loads(self.rfile.read(length))
            if not isinstance(document, dict):
                raise ValueError()
            code = document.get("code", "")
            if not isinstance(code, str) or len(code) != 6 or not code.isascii() or not code.isdigit():
                raise ValueError()
        except (ValueError, TypeError):
            return self.send_json(400, {"error": "invalid_request"})
        token = self.server.pairing.pair(code)
        if token is None:
            return self.send_json(403, {"error": "pairing_expired_or_rejected"})
        self.server.save_tokens(self.server.pairing.tokens)
        self.send_json(200, {"version": 1, "token": token})

    def do_GET(self):
        if not self.authorised():
            return self.send_json(401, {"error": "pairing_required"})
        parts = urlsplit(self.path)
        if parts.path == "/v1/channels":
            return self.send_json(200, {"version": 1, "channels": [
                dict(id=b.source.channel, sourceFingerprint=fingerprint(b.source.url),
                     testMedia=b.source.test_media) for b in self.server.buffers.values()
            ]})
        if parts.path != "/v1/captions" or len(parts.query) > 256:
            return self.send_json(404, {"error": "not_found"})
        try:
            query = parse_qs(parts.query, max_num_fields=3, strict_parsing=True)
            channel = query["channel"][0]
            epoch = query.get("epoch", [""])[0]
            after = int(query.get("after", ["0"])[0])
            if not 0 <= after <= 2**53 or len(epoch) > 64:
                raise ValueError()
            buffer = self.server.buffers[channel]
        except (KeyError, ValueError):
            return self.send_json(400, {"error": "unsupported_request"})
        self.send_json(200, buffer.snapshot(epoch, after))


def enable_tls(server: CaptionServer, certificate, key):
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.minimum_version = ssl.TLSVersion.TLSv1_2
    context.load_cert_chain(certificate, key)
    server.tls_context = context
