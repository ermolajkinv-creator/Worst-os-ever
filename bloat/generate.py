#!/usr/bin/env python3
"""Generate the twelve standalone Java/Android 13 mini-apps. No SDK needed here."""

from argparse import ArgumentParser
from pathlib import Path
from textwrap import indent
from xml.sax.saxutils import escape

HERE = Path(__file__).resolve().parent

# Android adaptive icon foregrounds. All coordinates use a 96 × 96 viewport.
# The path winding rule is evenOdd, so the holes reveal each app's own colour.
APPS = {
    "boost": ("Турболаг", "#BB9DFF",
              "M49,21 L67,21 L53,42 H72 L39,76 L45,53 H26 Z"),
    "weather": ("Погода ±", "#81ECFF",
                "M56,22 a13,13 0,1 0,0.01,0 Z "
                "M24,58 Q24,49 33,47 Q36,36 47,36 Q59,36 63,48 "
                "Q73,49 73,58 Q73,68 62,68 H34 Q24,68 24,58 Z"),
    "store": ("ХламМаркет", "#FFAA67",
              "M26,35 H35 V32 Q35,21 48,21 Q61,21 61,32 V35 H70 L73,63 "
              "Q73,69 67,69 H29 Q23,69 23,63 Z M42,35 H54 V32 "
              "Q54,27 48,27 Q42,27 42,32 Z M35,47 H42 V54 H35 Z M54,47 H61 V54 H54 Z"),
    "cleaner": ("Грязнуля", "#90FFC5",
                "M27,32 H39 V26 H56 V32 H69 V39 H27 Z M30,44 H66 L63,69 H33 Z "
                "M40,49 H45 V63 H40 Z M51,49 H56 V63 H51 Z"),
    "ram": ("Скачать ОЗУ", "#ECFF36",
            "M37,24 H43 V31 H53 V24 H59 V31 H65 V37 H72 V43 H65 V53 H72 V59 "
            "H65 V65 H59 V72 H53 V65 H43 V72 H37 V65 H31 V59 H24 V53 H31 V43 H24 "
            "V37 H31 V31 H37 Z M45,37 H51 V48 H59 L48,59 L37,48 H45 Z"),
    "ads": ("Реклама+", "#FFA2DA",
            "M23,41 H36 L58,27 V65 L36,51 H35 L41,67 H32 L26,51 H23 Z "
            "M65,35 H71 V42 H78 V49 H71 V56 H65 V49 H58 V42 H65 Z"),
    "wallpapers": ("Обоина", "#99BCFF",
                   "M25,27 H71 V69 H25 Z M32,34 H64 V52 L55,43 L42,56 L38,52 L32,58 Z "
                   "M40,37 a4.5,4.5 0,1 0,0.01,0 Z"),
    "updates": ("Обновлятор", "#FF928C",
                "M26,48 A22,22 0,0 1,62,31 L69,24 V44 H49 L56,37 A14,14 0,0 0,34,48 Z "
                "M70,50 A22,22 0,0 1,34,67 L27,74 V54 H47 L40,61 A14,14 0,0 0,62,50 Z"),
    "battery": ("Батарейка−", "#B6FF76",
                "M22,32 H66 V40 H73 V56 H66 V64 H22 Z M31,45 H57 V51 H31 Z"),
    "cloud": ("Туча", "#B5DEFF",
              "M34,59 Q23,59 23,48 Q23,37 34,37 Q37,25 49,25 Q62,25 64,39 "
              "Q74,41 74,49 Q74,59 64,59 H52 V47 H59 L48,36 L37,47 H44 V59 Z "
              "M44,63 H52 V71 H44 Z"),
    "antivirus": ("Антиёж", "#FFCA99",
                  "M26,63 L21,48 L30,50 L24,36 L35,39 L33,27 L43,35 L48,22 L53,34 "
                  "L62,28 L61,40 L70,36 L66,49 L76,56 L68,63 Z "
                  "M57,46 a4,4 0,1 0,0.01,0 Z"),
    "news": ("Кликбейт", "#FF9BBB",
             "M23,28 H73 V68 H23 Z M30,35 H47 V52 H30 Z M53,35 H66 V41 H53 Z "
             "M53,46 H66 V52 H53 Z M30,57 H66 V62 H30 Z"),
}

MANIFEST = """<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="ru.hlamos.{package}">
    <uses-sdk android:minSdkVersion="33" android:targetSdkVersion="33" />
    <application android:allowBackup="false" android:label="@string/app_name"
        android:theme="@android:style/Theme.Material.NoActionBar"
        android:icon="@drawable/icon">
        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
"""

ICON = """<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/accent" />
    <foreground android:drawable="@drawable/glyph" />
    <monochrome android:drawable="@drawable/glyph" />
</adaptive-icon>
"""

GLYPH = """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="96" android:viewportHeight="96">
    <path android:fillColor="#1B1232" android:fillType="evenOdd"
        android:pathData="{path}" />
</vector>
"""

VALUES = """<resources>
    <string name="app_name">{name}</string>
    <color name="accent">{accent}</color>
</resources>
"""


def write(target, content):
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding="utf-8")


def generate(output):
    template = (HERE / "MainActivity.java.in").read_text(encoding="utf-8")
    for number, (package, (name, accent, path)) in enumerate(APPS.items()):
        app = output / package
        code = (HERE / "apps" / f"{package}.java.inc").read_text(encoding="utf-8")
        source = (template.replace("@PACKAGE@", package)
                  .replace("@BANNER@", str(number))
                  .replace("@ACCENT@", accent[1:])
                  .replace("@CODE@", indent(code.strip(), "    ")))
        write(app / "src/ru/hlamos" / package / "MainActivity.java", source)
        write(app / "AndroidManifest.xml", MANIFEST.format(package=package))
        write(app / "res/drawable/icon.xml", ICON)
        write(app / "res/drawable/glyph.xml", GLYPH.format(path=path))
        write(app / "res/values/values.xml", VALUES.format(name=escape(name), accent=accent))


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    generate(parser.parse_args().output)
