"""Local preflight; prints paths/status only, never credential values."""
import json
from pathlib import Path
import sys

root = Path(__file__).resolve().parents[1]
errors = []
config = root / "app/google-services.json"
try:
    data = json.loads(config.read_text(encoding="utf-8-sig"))
    packages = {c["client_info"]["android_client_info"]["package_name"] for c in data["client"]}
    if data["project_info"]["project_id"] != "balkan-cami" or not {"com.balkancami.app", "com.balkancami.app.debug"} <= packages:
        errors.append("Firebase project or Android package registrations do not match.")
except (OSError, ValueError, KeyError, TypeError):
    errors.append("Missing or invalid app/google-services.json")
for name in ("azan1.ogg", "azan2.ogg"):
    path = root / "app/src/main/res/raw" / name
    if not path.is_file():
        errors.append("Missing local audio: " + str(path.relative_to(root)))
    else:
        with path.open("rb") as audio:
            if audio.read(4) != b"OggS":
                errors.append("Invalid OGG header: " + name)
for error in errors:
    print("ERROR:", error)
if not errors:
    print("OK: Firebase release/debug configuration and both local OGG assets present.")
sys.exit(bool(errors))
