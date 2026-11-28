#!/usr/bin/env bash
# Personalizaciones del proyecto Android (se ejecuta tras `npx cap add android`):
# iconos, pantalla de inicio y plugin nativo "Guardar como".
set -e
RES=android/app/src/main/res

# 1) Iconos y pantalla de inicio
cp -r android-res/. "$RES"/
find "$RES" -name 'splash.png' -exec cp assets/splash-android.png {} \;

# 2) Plugin nativo SaveFile + MainActivity que lo registra
APP_ID=$(node -p "require('./capacitor.config.json').appId")
DIR="android/app/src/main/java/${APP_ID//./\/}"
mkdir -p "$DIR"
rm -f "$DIR"/MainActivity.java "$DIR"/MainActivity.kt
for f in MainActivity SaveFilePlugin BiometricLockPlugin; do
  sed "s/PACKAGE_PLACEHOLDER/${APP_ID}/" "android-java/$f.java" > "$DIR/$f.java"
done

# 3) Dependencia de huella (androidx.biometric) y permiso
GRADLE=android/app/build.gradle
if ! grep -q "androidx.biometric" "$GRADLE"; then
  sed -i "/^dependencies {/a\\    implementation 'androidx.biometric:biometric:1.1.0'" "$GRADLE"
fi
grep -q "androidx.biometric" "$GRADLE" || { echo "ERROR: no se pudo añadir androidx.biometric a $GRADLE"; exit 1; }
MANIFEST=android/app/src/main/AndroidManifest.xml
if ! grep -q "USE_BIOMETRIC" "$MANIFEST"; then
  sed -i 's#</manifest>#    <uses-permission android:name="android.permission.USE_BIOMETRIC" />\n</manifest>#' "$MANIFEST"
fi

echo "Iconos y plugin aplicados en $DIR:"
ls "$DIR" "$RES"/mipmap-xxxhdpi "$RES"/mipmap-anydpi-v26
