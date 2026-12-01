#!/bin/bash
# Lineage boot animation pre-rotated for the portrait panel shown in landscape.
# Frames are turned 90° clockwise to match ROTATION_90 (mLandscapeRotation) and centred
# with trim.txt, so desc.txt keeps the native panel size without full-screen textures.
set -euo pipefail

OUT="$1"      # output directory; writes $OUT/bootanimation.zip
WIDTH="$2"    # native panel width (800)
HEIGHT="$3"   # native panel height (1280)
SRC=vendor/lineage/bootanimation

STAGE="$OUT/bootanimation"
rm -rf "$STAGE" "$OUT/bootanimation.zip"
mkdir -p "$STAGE"
tar xfp "$SRC/bootanimation.tar" -C "$STAGE"

# Landscape logo spans the panel's short side, like Lineage's own generator.
mogrify -resize "${WIDTH}x$((WIDTH / 3))" -colors 250 -rotate 90 "$STAGE"/part*/*.png

read -r FW FH < <(identify -format '%w %h\n' "$(ls "$STAGE"/part0/*.png | head -n 1)")
for part in "$STAGE"/part*; do
    for frame in "$part"/*.png; do
        echo "${FW}x${FH}+$(((WIDTH - FW) / 2))+$(((HEIGHT - FH) / 2))"
    done > "$part/trim.txt"
done

{ echo "$WIDTH $HEIGHT 60"; cat "$SRC/desc.txt"; } > "$STAGE/desc.txt"

cd "$STAGE"
zip -qr0 ../bootanimation.zip .
