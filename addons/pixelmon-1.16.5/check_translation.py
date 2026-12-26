import json
import re
import sys
from pathlib import Path
from zipfile import ZipFile

assets = Path(__file__).parent / "src/main/resources/assets"
lang = assets / "mcaccessibility_pixelmon/lang"


def tokens(text):
    return re.findall(r"%%|%(?:\d+\$)?[a-zA-Z]", text)


def valid(source, value):
    return value and value.strip() and source != value and tokens(value) == tokens(source)


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


with ZipFile(sys.argv[1]) as jar:
    english, russian, tcg = [json.loads(jar.read("assets/" + path + ".json"))
                             for path in ("pixelmon/lang/en_us", "pixelmon/lang/ru_ru", "tcg/lang/en_us")]
    screens = {Path(key).stem for key in jar.namelist() if "/client/gui/" in key and key.endswith("Screen.class")}

supplement = read(lang / "translation_ru.json")
items = read(lang / "item_fallback_ru.json")
missing = {}
counts = {}
for key, source in english.items():
    legacy = re.sub(r"^(block|item|entity)\.pixelmon\.", r"\1.", key)
    for origin, value in (("native", russian.get(key)), ("supplement", supplement.get(key)),
                          ("legacy", russian.get(legacy)), ("item", items.get(key))):
        if valid(source, value):
            counts[origin] = counts.get(origin, 0) + 1
            break
    else:
        if re.search("[a-zA-Z]{2,}", source) and source not in {
                "Pixelmon", "Discord", "NBT", "?NAME?", "https://pokepast.es"} and not source.startswith("§k"):
            missing[key] = source

for source, target in [(english, supplement), (english, items),
                       (tcg, read(assets / "tcg/lang/ru_ru.json")),
                       (read(lang / "en_us.json"), read(lang / "ru_ru.json"))]:
    if source is not english:
        assert source.keys() == target.keys(), source.keys() ^ target.keys()
    for key, text in target.items():
        assert key in source and tokens(source[key]) == tokens(text), (key, source.get(key), text)
        assert not source[key].strip() or text.strip(), key

labels = read(lang / "ru_ru.json")
for screen in screens:
    assert "mcaccessibility_pixelmon.screen." + screen in labels, screen
print("Pixelmon", len(english), counts, "TCG", len(tcg), "screen names", len(screens))
assert not missing, missing
