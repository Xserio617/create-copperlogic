"""Builds en_us.json and tr_tr.json from tools/lang/*.py (key -> (English, Turkish))."""
import json
import pathlib
import re
import runpy
import sys

root = pathlib.Path(__file__).resolve().parent.parent
out = root / "src/main/resources/assets/create_circuit/lang"
en, tr, origin = {}, {}, {}
for f in sorted((root / "tools/lang").glob("*.py")):
    for key, (e, t) in runpy.run_path(str(f))["TEXT"].items():
        if key in origin:
            sys.exit(f"{key} is defined in {origin[key]} and {f.name}")
        if sorted(re.findall(r"%(?:\d\$)?[sd]", e)) != sorted(re.findall(r"%(?:\d\$)?[sd]", t)):
            sys.exit(f"{key}: placeholders differ")
        en[key], tr[key], origin[key] = e, t, f.name
for name, table in (("en_us", en), ("tr_tr", tr)):
    text = json.dumps(dict(sorted(table.items())), ensure_ascii=False, indent=2) + "\n"
    (out / f"{name}.json").write_text(text, encoding="utf-8", newline="\n")
print(len(en), "keys")
