#!/bin/sh
set -eu
cd -- "$(dirname -- "$0")"

for tool in uv rsvg-convert swiftc iconutil; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        printf 'Required tool missing: %s\n' "$tool" >&2
        exit 1
    fi
done

style="${1:-default}"
case "$style" in
    default|outline|bold|pixel|dot-grid|retro|material) ;;
    *) printf 'Unknown icon: %s\n' "$style" >&2; exit 2 ;;
esac

mkdir -p build
staging=$(mktemp -d "$PWD/build/stage.XXXXXX")
trap 'rm -rf -- "$staging"' EXIT
app="$staging/X-Earshot.app"
resources="$app/Contents/Resources"
mkdir -p "$app/Contents/MacOS" "$resources/Python" "$staging/Earshot.iconset"

if [ -n "${X_EARSHOT_RUNTIME_ARCHIVE:-}" ]; then
    runtime="$resources/Runtime"
    mkdir "$runtime"
    tar -xzf "$X_EARSHOT_RUNTIME_ARCHIVE" -C "$runtime" --strip-components=1
    python="$runtime/bin/python3.14"
else
    python="${X_EARSHOT_PYTHON:-$(command -v python3.14 || true)}"
fi
if [ -z "$python" ] || ! "$python" -c 'import sys; sys.exit(sys.version_info[:2] != (3, 14))'; then
    printf '%s\n' 'Put Python 3.14 on PATH or set X_EARSHOT_PYTHON.' >&2
    exit 1
fi

# Keep the editable artwork square. Apply the macOS icon inset only here.
"$python" - "$style" "$staging/AppIcon.svg" <<'PY'
from pathlib import Path
import sys

source = Path("icons", sys.argv[1] + ".svg").read_text()
scene = source.split(">", 1)[1].rsplit("</svg>", 1)[0]
Path(sys.argv[2]).write_text(
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 80 80">'
    '<defs><clipPath id="mask"><rect width="64" height="64" rx="13"/></clipPath></defs>'
    f'<g transform="translate(8 8)" clip-path="url(#mask)">{scene}</g></svg>'
)
PY
for size in 16 32 128 256 512; do
    basename="$staging/Earshot.iconset/icon_${size}x${size}"
    rsvg-convert -w "$size" -h "$size" "$staging/AppIcon.svg" -o "$basename.png"
    big=$((size * 2))
    rsvg-convert -w "$big" -h "$big" "$staging/AppIcon.svg" -o "$basename@2x.png"
done
iconutil -c icns "$staging/Earshot.iconset" -o "$resources/Earshot.icns"

uv --no-config pip install --python "$python" --target "$resources/Python" -r dependencies.txt
cp -R Sources/Locales/*.lproj "$resources/"
cp Sources/Info.plist "$app/Contents/Info.plist"
cp Sources/control.py LICENSE THIRD-PARTY-pybmap.txt "$resources/"
install -m 755 Sources/x-earshot "$resources/x-earshot"
swiftc -target "$(uname -m)-apple-macos14.0" -swift-version 5 -O -parse-as-library Sources/Controls.swift Sources/BoseControls.swift -o "$app/Contents/MacOS/BoseControls"
plutil -lint "$app/Contents/Info.plist"
if [ -n "${X_EARSHOT_RUNTIME_ARCHIVE:-}" ]; then
    find "$runtime" -name __pycache__ -type d -prune -exec rm -rf {} +
fi
codesign --force --sign - "$app"
codesign --verify --deep --strict "$app"
if [ -n "${X_EARSHOT_RUNTIME_ARCHIVE:-}" ]; then
    "$resources/x-earshot" --help >/dev/null
else
    X_EARSHOT_PYTHON="$python" "$resources/x-earshot" --help >/dev/null
fi

# Refresh only the build output after checks pass.
result="$PWD/build/X-Earshot.app"
if [ -e "$result" ]; then
    mv "$result" "$staging/previous.app"
fi
if ! mv "$app" "$result"; then
    if [ -e "$staging/previous.app" ]; then mv "$staging/previous.app" "$result"; fi
    exit 1
fi
printf 'Built %s\n' "$result"
