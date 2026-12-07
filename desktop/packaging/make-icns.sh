#!/bin/sh
# Iz icon-1024.png složi Recepti.icns (za Mac aplikaciju) i icon.png (ikona prozora).
set -e
cd "$(dirname "$0")"
set_dir=$(mktemp -d)/Recepti.iconset
mkdir -p "$set_dir"
for size in 16 32 128 256 512; do
  sips -z $size $size icon-1024.png --out "$set_dir/icon_${size}x${size}.png" >/dev/null
  double=$((size * 2))
  sips -z $double $double icon-1024.png --out "$set_dir/icon_${size}x${size}@2x.png" >/dev/null
done
iconutil -c icns "$set_dir" -o Recepti.icns
sips -z 256 256 icon-1024.png --out ../src/main/resources/icon.png >/dev/null
