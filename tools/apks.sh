#!/usr/bin/env bash
# Requires JDK 17+ and Android SDK Build Tools 35.0.0 (app min/target 33).
set -euo pipefail
cd "$(dirname "$0")/.."
BT=${BT:-"${ANDROID_HOME:?}/build-tools/35.0.0"}
ANDROID_JAR=${ANDROID_JAR:-"${ANDROID_HOME:?}/platforms/android-35/android.jar"}
test -f "$ANDROID_JAR" && test -x "$BT/apksigner" || { echo "Check BT and ANDROID_JAR" >&2; exit 1; }
mkdir -p .work/apps .work/bin out/apks
mkdir -p -m 700 .keys
if [[ ! -e .keys/apps.pk8 && ! -e .keys/apps.pem ]]; then
    (umask 077
     openssl genrsa -out .keys/apps.rsa 3072
     openssl req -new -x509 -sha256 -key .keys/apps.rsa -out .keys/apps.pem -days 7300 -subj '/CN=HlamOS Demo Apps'
     openssl pkcs8 -topk8 -in .keys/apps.rsa -outform DER -out .keys/apps.pk8 -nocrypt
     rm .keys/apps.rsa)
fi

python3 bloat/generate.py .work/apps
build_package() {
    local app=$1 src obj=".work/bin/$1" apk="out/apks/Hlam$1.apk"
    case "$app" in
        Home) src=launcher ;;
        Chaos) src=chaos ;;
        *) src=".work/apps/${app,,}"
           sed -i '/<\/application>/i\        <service android:name="ru.hlamos.worker.Worker" android:exported="true" android:permission="ru.hlamos.chaos.BIND_WORKER" />' "$src/AndroidManifest.xml"
           cp bloat/Worker.java "$src/src/Worker.java" ;;
    esac
    rm -rf "$obj"
    mkdir -p "$obj"/{gen,classes}
    "$BT/aapt2" compile --dir "$src/res" -o "$obj/res.zip"
    "$BT/aapt2" link -I "$ANDROID_JAR" --manifest "$src/AndroidManifest.xml" \
      --min-sdk-version 33 --target-sdk-version 33 --version-code 1 --version-name 1.0 \
      --java "$obj/gen" -o "$obj/base.apk" "$obj/res.zip"
    find "$src/src" "$obj/gen" -name '*.java' -print0 | xargs -0 javac \
      -encoding UTF-8 -source 8 -target 8 -Xlint:-options -bootclasspath "$ANDROID_JAR" \
      -classpath "$BT/core-lambda-stubs.jar" -d "$obj/classes"
    find "$obj/classes" -name '*.class' -print0 | xargs -0 "$BT/d8" --min-api 33 --lib "$ANDROID_JAR" --output "$obj"
    (cd "$obj"; python3 -c 'import zipfile; zipfile.ZipFile("base.apk","a").write("classes.dex")')
    "$BT/zipalign" -f 4 "$obj/base.apk" "$obj/aligned.apk"
    "$BT/apksigner" sign --key .keys/apps.pk8 --cert .keys/apps.pem --v4-signing-enabled false \
        --out "$apk" "$obj/aligned.apk"
    "$BT/apksigner" verify "$apk"
    echo "Verified $apk"
}
export BT ANDROID_JAR
export -f build_package
printf '%s\n' Home Chaos Ads Boost Cleaner Ram Store Updates Wallpapers Weather | \
    xargs -n1 -P "${JOBS:-2}" bash -eu -o pipefail -c 'build_package "$1"' _
