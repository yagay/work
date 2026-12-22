#!/usr/bin/env python3
"""Check app-owned strings, placeholders and source coverage."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1] / "app/src/main"
def catalog(folder):
    result = {}
    for item in ET.parse(root / "res" / folder / "strings.xml").getroot():
        key = item.attrib["name"]
        assert key not in result and item.text and item.text.strip(), key
        result[key] = item.text
    return result

base = catalog("values")
for folder in ("values-b+zh+Hans", "values-b+zh+Hant"):
    translated = catalog(folder)
    assert translated.keys() == base.keys(), folder
    for key, value in base.items():
        fmt = r"%(?:\d+\$)?(?:\.\d+)?[dfs]"
        assert re.findall(fmt, value) == re.findall(fmt, translated[key]), (folder, key)
for path in (root / "java").rglob("*.java"):
    source = path.read_text()
    for key in re.findall(r"R\.string\.(\w+)", source):
        assert key in base, (path, key)
    for token in re.finditer(r'//[^\n]*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"', source):
        if token.group().startswith('"'):
            assert not re.search(r"[\u3400-\u9fff]", token.group()), (path, token.group())
print(f"Verified {len(base)} string keys in three catalogues and Java resource references.")
