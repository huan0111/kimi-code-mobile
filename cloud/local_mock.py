import json
import os
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

CALLS = {"asr": 0}
MODE = os.environ.get("MOCK_MODE", "success")


class Handler(BaseHTTPRequestHandler):
    def reply(self, status, payload):
        body = json.dumps(payload, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        if length > 4 * 1024 * 1024:
            self.reply(413, {"ok": False})
            return
        self.rfile.read(length)
        if self.path == "/authorize":
            if MODE == "auth":
                self.reply(401, {"ok": False})
                return
            self.reply(200, {"secretId": "local", "secretKey": "local", "token": "local", "expiredTime": int(time.time()) + 1800})
            return
        if self.path == "/asr":
            CALLS["asr"] += 1
            if MODE == "network_once" and CALLS["asr"] == 1:
                self.reply(503, {"ok": False})
                return
            if MODE == "network":
                self.reply(503, {"ok": False})
                return
            if MODE == "quota":
                self.reply(200, {"Response": {"Error": {"Code": "FailedOperation.UserHasNoFreeAmount"}}})
                return
            self.reply(200, {"Response": {"Result": "测试段%d" % CALLS["asr"], "AudioDuration": 1000}})
            return
        self.reply(404, {"ok": False})

    def log_message(self, fmt, *args):
        print("mock", self.command, self.path, self.code if hasattr(self, "code") else "")


if __name__ == "__main__":
    port = int(os.environ.get("MOCK_PORT", "8080"))
    print("local mock on 127.0.0.1:%d mode=%s" % (port, MODE))
    ThreadingHTTPServer(("127.0.0.1", port), Handler).serve_forever()
