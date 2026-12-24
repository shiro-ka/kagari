import pathlib
import re
import sys

root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else ".")
patterns = [
    "app/src/main/res/values*/strings.xml",
    "compose-ui/src/commonMain/composeResources/values*/strings.xml",
]
word = re.compile(r"(?<![A-Za-z0-9_])Flare|フレア")
total = 0
for pattern in patterns:
    for path in sorted(root.glob(pattern)):
        text = path.read_text(encoding="utf-8")
        new, count = re.subn(
            r'(<string name="(?!settings_about_localization_description")[^"]+"[^>]*>)(.*?)(</string>)',
            lambda m: m.group(1) + word.sub("kagari", m.group(2)) + m.group(3),
            text,
            flags=re.S,
        )
        count = len(word.findall(text)) - len(word.findall(new))
        if count:
            path.write_text(new, encoding="utf-8")
            total += count
print(f"replaced {total}")
if total == 0:
    sys.exit(1)
