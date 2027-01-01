import base64
import json
import os
import re

BODY_LIMIT = 2048
INSTALLATION_RE = re.compile(r"^[A-Za-z0-9_-]{8,64}$")


def response(status, payload):
    return {
        "statusCode": status,
        "headers": {"Content-Type": "application/json", "Cache-Control": "no-store"},
        "body": json.dumps(payload),
    }


def issue_credentials():
    from tencentcloud.common import credential
    from tencentcloud.sts.v20180813 import models, sts_client

    sc = credential.Credential(os.environ["TENCENTCLOUD_SECRETID"],
                               os.environ["TENCENTCLOUD_SECRETKEY"],
                               os.environ["TENCENTCLOUD_SESSIONTOKEN"])
    req = models.AssumeRoleRequest()
    req.RoleArn = os.environ["KCM_TARGET"]
    req.RoleSessionName = "kcm-voice-qa"
    req.DurationSeconds = 900
    result = sts_client.StsClient(sc, "ap-guangzhou").AssumeRole(req)
    return {"secretId": result.Credentials.TmpSecretId,
            "secretKey": result.Credentials.TmpSecretKey,
            "token": result.Credentials.Token,
            "expiredTime": int(result.ExpiredTime)}


def main_handler(event, context=None):
    try:
        if not isinstance(event, dict):
            return response(400, {"ok": False})
        if event.get("httpMethod") != "POST" or event.get("path") != "/authorize":
            return response(404, {"ok": False})
        raw = event.get("body", "")
        if not isinstance(raw, str):
            return response(400, {"ok": False})
        if event.get("isBase64Encoded"):
            raw = base64.b64decode(raw, validate=True).decode("utf-8")
        if len(raw.encode("utf-8")) > BODY_LIMIT:
            return response(413, {"ok": False})
        payload = json.loads(raw)
        if not isinstance(payload, dict) or set(payload) != {"installationId"}:
            return response(400, {"ok": False})
        installation = payload["installationId"]
        if not isinstance(installation, str) or not INSTALLATION_RE.fullmatch(installation):
            return response(400, {"ok": False})
        return response(200, issue_credentials())
    except (ValueError, TypeError, UnicodeError):
        return response(400, {"ok": False})
    except Exception:
        return response(503, {"ok": False})
