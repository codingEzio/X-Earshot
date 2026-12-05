#!/bin/sh
# Build the drag-and-drop app with its own Python runtime.
set -eu
cd -- "$(dirname -- "$0")"

[ "$(uname -m)" = arm64 ] || { echo 'This package targets Apple silicon.' >&2; exit 1; }
mkdir -p build
staging=$(mktemp -d "$PWD/build/macos-package.XXXXXX")
trap 'rm -rf -- "$staging"' EXIT
archive="${1:-$staging/python.tar.gz}"
if [ "$#" -eq 0 ]; then
    release=https://github.com/astral-sh/python-build-standalone/releases/download/20261110
    curl -fL --silent --show-error --max-filesize 27000000 \
        "$release/cpython-3.14.10%2B20261110-aarch64-apple-darwin-install_only_stripped.tar.gz" -o "$archive"
fi
archive=$(cd -- "$(dirname -- "$archive")" && printf '%s/%s\n' "$PWD" "$(basename -- "$archive")")
digest=$(shasum -a 256 "$archive" | cut -d ' ' -f 1)
[ "$digest" = f15ec3d15460dd66c2eb88639b152cd9040e7d1ece11e38bf89e8f53f0171e02 ] || {
    echo 'Unexpected CPython archive checksum.' >&2
    exit 1
}
X_EARSHOT_RUNTIME_ARCHIVE="$archive" ./build.sh
version=$(/usr/libexec/PlistBuddy -c 'Print CFBundleShortVersionString' Sources/Info.plist)
zip="build/X-Earshot-$version-macOS-arm64.zip"
ditto -c -k --keepParent build/X-Earshot.app "$staging/app.zip"
mv "$staging/app.zip" "$zip"
shasum -a 256 "$zip"
