"""Serve only a dedicated owned-fixture directory on loopback. Never a source/state directory."""
import argparse
import functools
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument("directory", type=Path)
args = parser.parse_args()
directory = args.directory.resolve(strict=True)
if not (directory / "speech.wav").is_file():
    parser.error("Expected the dedicated directory created by owned_fixture.ps1")


class Fixture(SimpleHTTPRequestHandler):
    def log_message(self, *_):
        pass

    def do_GET(self):
        # Do not expose logs/other files or directory listings, including through URL encoding.
        import re
        if not re.fullmatch(r"/(live\.m3u8|part[0-9]+\.ts)", self.path):
            self.send_error(404)
            return
        super().do_GET()


server = ThreadingHTTPServer(("127.0.0.1", 18766), functools.partial(Fixture, directory=str(directory)))
try:
    server.serve_forever()
except KeyboardInterrupt:
    pass
finally:
    server.server_close()
