"""Lightweight local HTTP server for the Sign Ready laptop browser preview."""

from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent


class DemoHandler(SimpleHTTPRequestHandler):
    def do_GET(self) -> None:
        if self.path in ("/", "/index.html"):
            self.path = "/web-demo/index.html"
        super().do_GET()


if __name__ == "__main__":
    handler = partial(DemoHandler, directory=str(ROOT_DIR))
    server = ThreadingHTTPServer(("127.0.0.1", 8085), handler)
    print("Sign Ready laptop demo running at http://localhost:8085/")
    server.serve_forever()
