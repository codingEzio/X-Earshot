#!/bin/sh
# Apply a reproducible X-Earshot overlay to the pinned Android source.
set -eu
cd -- "$(dirname -- "$0")"
root=$PWD
mkdir -p build
staging=$(mktemp -d "$root/build/android-package.XXXXXX")
trap 'rm -rf -- "$staging"' EXIT
archive="${1:-$staging/earshot.tar.gz}"
if [ "$#" -eq 0 ]; then
    curl -fL --silent --show-error --max-filesize 9000000 \
        https://codeload.github.com/HellzYeahh/earshot/tar.gz/refs/tags/v0.9.1 -o "$archive"
fi
digest=$(shasum -a 256 "$archive" | cut -d ' ' -f 1)
[ "$digest" = 8306900669330ed5912ea2cd0616dc917cadeeeea87e22920a76c370ecd1cdb8 ] || {
    echo 'Unexpected Earshot source checksum.' >&2
    exit 1
}
tar -xzf "$archive" -C "$staging"
checkout="$staging/earshot-0.9.1"
patch -d "$checkout" -p1 -F 0 -s < "$root/android/logs.patch"
patch -d "$checkout" -p1 -F 0 -s < "$root/android/performance.patch"
patch -d "$checkout" -p1 -F 0 -s < "$root/android/presentation.patch"
patch -d "$checkout" -p1 -F 0 -s < "$root/android/controls.patch"
cp -R "$root/android/overlay/." "$checkout/app/src/main/kotlin/"
res="$checkout/app/src/main/res"
cp android/values/*.xml "$res/values/"
cp -R android/values-zh-* "$res/"
cp android/locales.xml "$res/xml/x_earshot_locales.xml"
python3 - "$checkout" <<'PY'
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

checkout = Path(sys.argv[1])


def replace(path, original, replacement):
    text = path.read_text()
    if text.count(original) != 1:
        raise SystemExit(f"Unexpected upstream layout in {path.name}: {original}")
    path.write_text(text.replace(original, replacement, 1))


app = checkout / "app"
res = app / "src/main/res"
replace(app / "build.gradle.kts", 'applicationId = "dev.earshot"', 'applicationId = "io.github.codingezio.xearshot"')
replace(app / "build.gradle.kts", 'signingConfig = signingConfigs.findByName("fossRelease")', 'signingConfig = signingConfigs.getByName("debug")')
replace(app / "build.gradle.kts", 'applicationIdSuffix = ".github"', '// Keep the X-Earshot application ID for this build.')
replace(app / "build.gradle.kts", 'localeFilters += listOf("en")', 'localeFilters += listOf("en", "zh-rCN", "zh-rTW")')
replace(app / "build.gradle.kts", 'versionCode = 11', 'versionCode = 20')
replace(app / "build.gradle.kts", 'versionName = "0.9.1"', 'versionName = "1.4.3"')
replace(app / "src/main/AndroidManifest.xml", '<application\n', '<application\n        android:localeConfig="@xml/x_earshot_locales"\n')
strings = res / "values/strings.xml"
replace(strings, '<string name="app_name">Earshot</string>', '<string name="app_name">X-Earshot</string>')

def values(path):
    entries = ET.parse(path).getroot().findall("string")
    result = {item.attrib["name"]: "".join(item.itertext()) for item in entries}
    if len(entries) != len(result):
        raise SystemExit(f"Duplicate resource names in {path}")
    return result

format_keys = re.compile(r"%\d+\$[a-zA-Z]")
source = {}
for file in sorted((res / "values").glob("*.xml")):
    source.update(values(file))
locales = [values(res / f"values-{locale}" / "strings.xml") for locale in ("zh-rCN", "zh-rTW")]
if locales[0].keys() != locales[1].keys():
    raise SystemExit("Android Chinese translations cover different resource keys.")
for layer in locales:
    for key, translation in layer.items():
        if key not in source or sorted(format_keys.findall(source[key])) != sorted(format_keys.findall(translation)):
            raise SystemExit(f"Invalid translation for {key}")
print(f"Verified {len(locales[0])} translated Android strings per Chinese locale.")
PY

(
    cd "$checkout"
    sh gradlew --no-daemon --max-workers=3 :app:assembleFossRelease
)
install -m 644 "$checkout/app/build/outputs/apk/foss/release/app-foss-release.apk" \
    "$root/build/X-Earshot-1.4.3-Android-preview.apk"
shasum -a 256 "$root/build/X-Earshot-1.4.3-Android-preview.apk"
