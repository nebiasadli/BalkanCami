"""Review staged paths and common secret patterns before commit. No secret values printed."""
from pathlib import Path
import re
import json
import subprocess
import sys

root = Path(__file__).resolve().parents[1]
def git(*args):
    return subprocess.check_output(["git", "-C", str(root), *args])
paths = git("diff", "--cached", "--name-only", "--diff-filter=ACMR", "-z").decode().split("\0")
blocked = re.compile(r"(^|/)(google-services(?:\.[^/]*)?\.json|local\.properties|keystore\.properties|signing\.properties|secrets\.(json|properties)|credentials\.properties|\.env(?:\..*)?|\.dev\.vars(?:\..*)?|[^/]*(?:service[-_]?account|firebase-adminsdk|private-key|credentials)[^/]*\.json|balkan-cami-[0-9a-f]+\.json)$|\.(?:jks|keystore|p12|pfx|pem|key|apk|aab)$|^app/src/main/res/raw/azan[12]\.ogg$", re.I)
patterns = [re.compile(rb"AIza[A-Za-z0-9_-]{35}"), re.compile(rb"gh[pousr]_[A-Za-z0-9]{30,}"), re.compile(rb"github_pat_[A-Za-z0-9_]{20,}"), re.compile(rb"EA[A-Za-z0-9]{70,}"), re.compile(rb"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----[\s\\n]+[A-Za-z0-9+/=]{80,}")]
issues = []
for path in filter(None, paths):
    if blocked.search(path) and not path.endswith((".env.example", ".dev.vars.example")):
        issues.append((path, "excluded local/secret file"))
        continue
    data = git("show", ":" + path)
    if any(pattern.search(data) for pattern in patterns):
        issues.append((path, "possible credential pattern"))
    if path.lower().endswith(".json"):
        try:
            document = json.loads(data)
        except (ValueError, UnicodeError):
            document = None
        if isinstance(document, dict) and (document.get("type") == "service_account" or (document.get("private_key") and document.get("client_email"))):
            issues.append((path, "possible service account JSON"))
for path, reason in issues:
    print(f"BLOCK: {path} ({reason})")
print(f"Reviewed {len([x for x in paths if x])} staged files; {len(issues)} findings. Pattern checks are not a full secret scanner.")
sys.exit(bool(issues))
