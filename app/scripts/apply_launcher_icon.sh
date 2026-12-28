#!/bin/bash
set -e

SRC=""
if [ -f "app/src/main/res/drawable/quran_icon.png" ]; then
    SRC="app/src/main/res/drawable/quran_icon.png"
elif [ -f "quran_icon.png" ]; then
    SRC="quran_icon.png"
elif [ -f "app/quran_icon.png" ]; then
    SRC="app/quran_icon.png"
else
    FOUND=$(find . -maxdepth 5 -name "*quran_icon*.png" 2>/dev/null | head -n 1)
    if [ -n "$FOUND" ]; then
        SRC="$FOUND"
    fi
fi

if [ -z "$SRC" ] || [ ! -f "$SRC" ]; then
    echo "ERROR: Source image quran_icon.png not found."
    exit 1
fi

echo "Using source artwork: $SRC"

# 1. Ensure high-res drawable copy exists
if [ "$SRC" != "app/src/main/res/drawable/quran_icon.png" ]; then
    cp "$SRC" app/src/main/res/drawable/quran_icon.png
fi

# 2. Densities and dimensions
declare -A SIZES=(
    ["mdpi"]=48
    ["hdpi"]=72
    ["xhdpi"]=96
    ["xxhdpi"]=144
    ["xxxhdpi"]=192
)

for DENSITY in "${!SIZES[@]}"; do
    SIZE=${SIZES[$DENSITY]}
    OUT_DIR="app/src/main/res/mipmap-${DENSITY}"
    mkdir -p "$OUT_DIR"
    
    # Standard square/full launcher icon
    convert "$SRC" -resize ${SIZE}x${SIZE} "$OUT_DIR/ic_launcher.png"
    
    # Circular masked launcher icon
    convert "$SRC" -resize ${SIZE}x${SIZE} \
      \( -size ${SIZE}x${SIZE} xc:none -fill white -draw "circle $((SIZE/2)),$((SIZE/2)) $((SIZE/2)),0" \) \
      -compose DstIn -composite "$OUT_DIR/ic_launcher_round.png"
    
    echo "Generated $DENSITY icons (${SIZE}x${SIZE})"
done

# 3. Update ic_launcher_background.xml
cat << 'EOF' > app/src/main/res/drawable/ic_launcher_background.xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:startX="10"
                android:startY="10"
                android:endX="98"
                android:endY="98"
                android:type="linear">
                <item android:color="#063827" android:offset="0.0" />
                <item android:color="#04261B" android:offset="0.5" />
                <item android:color="#021B13" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
EOF

# 4. Update ic_launcher_foreground.xml to safely embed the exact PNG artwork
cat << 'EOF' > app/src/main/res/drawable/ic_launcher_foreground.xml
<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item
        android:width="76dp"
        android:height="76dp"
        android:gravity="center"
        android:drawable="@drawable/quran_icon" />
</layer-list>
EOF

# 5. Update adaptive mipmap xmls
cat << 'EOF' > app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
EOF

cat << 'EOF' > app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
EOF

echo "All launcher icons successfully updated from $SRC!"
