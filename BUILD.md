# ХламOS 13 · сборка TEST 2

> [!CAUTION]
> **Не устанавливать.** Загрузка GSI на ARM64 не проверена. Здесь описана работа с обычными файлами на компьютере.

## Базовый образ

Используется [lineage-20.0-20251021-UNOFFICIAL-arm64_bvN.img.gz](https://sourceforge.net/projects/andyyan-gsi/files/lineage-20-td/lineage-20.0-20251021-UNOFFICIAL-arm64_bvN.img.gz/download) от Andy Yan. Это ветка Android 13 для устройств с [Project Treble](https://source.android.com/docs/core/tests/vts/gsi), ARM64 A/B, vanilla, без добавления GApps. В исходнике указан уровень патчей 2025-09-05. Сборка экспериментальная и устаревшая.

- [Репозиторий сборочных скриптов Andy Yan](https://github.com/AndyCGYan/lineage_build_unified/tree/lineage-20-td)
- [Патчи для ветки lineage-20-td](https://github.com/AndyCGYan/lineage_patches_unified/tree/lineage-20-td)
- [Манифест LineageOS 20](https://github.com/LineageOS/android/tree/lineage-20.0)
- [Исходники TrebleDroid](https://github.com/TrebleDroid) и [AOSP](https://android.googlesource.com/)

Компоненты базового образа распространяются под своими лицензиями. Сохранены встроенные уведомления, включая `/system/etc/NOTICE.xml.gz`. Перечень репозиториев описывает происхождение базы и не фиксирует каждый коммит её зависимостей.

## Повторная сборка из исходников надстройки

Для точного восстановления опубликованной версии с прежними подписями используй `python3 tools/restore.py` из [README](README.md). При самостоятельной сборке меняются ключи, даты и SHA-256.

Для сборки нужны Linux, Bash, GNU coreutils, OpenSSL, JDK 17 или новее, Android SDK Platform 35, Build Tools 35.0.0, Python 3.9+, Pillow 9.1+, DejaVu Sans Bold, e2fsprogs с debugfs и Android avbtool. Проверено с e2fsprogs 1.47.4 и avbtool 1.4.0. Укажи каталог SDK через `ANDROID_HOME` или задай пути к инструментам и android.jar переменными `BT` и `ANDROID_JAR`. Приложения используют minSdk и targetSdk 33.

```sh
bash tools/apks.sh
python3 tools/image.py
```

Можно передать `tools/image.py` первым аргументом путь к скачанному архиву или к его распакованному `system.img`. База сверяется по [SHA-256](release/manifest.json). Существующий выходной образ скрипт не заменяет. Каталоги `.work/`, `.keys/` и `out/` локальные. Приватные ключи из `.keys/` не публикуй.

1. `bloat/generate.py` создаёт двенадцать проектов из шаблона и двенадцати наборов действий. Сборщик добавляет каждому [привязанную службу](https://developer.android.com/develop/background-work/services/bound-services) с разрешением уровня signature. Тот же ключ подписывает панель управления и лаунчер.
2. `chaos/` содержит панель управления. Только после нажатия кнопки она запускает [службу с уведомлением](https://developer.android.com/develop/background-work/services/fgs/launch), проверяет подписи пакетов и привязывается к двенадцати службам. Каждая один раз сообщает свой PID по Binder. В службах нет циклов нагрузки, сетевых запросов, будильников или блокировок сна.
3. `tools/boot.py` создаёт зацикленную заставку из 64 оригинальных кадров без звука. Параметр `p` позволяет системе закончить показ при готовности. Лаунчер использует копию этих кадров в отдельном экране имитации. При уходе с него проигрывание прекращается. Приложение не запрашивает разрешений на перезагрузку или показ поверх окон.
4. `tools/image.py` меняет копию исходной GSI без монтирования. В `/system/build.prop` изменены имя сборки, исходная локаль на ru-RU, значения ro.adb.secure на 1, ro.debuggable на 0 и persist.sys.usb.config на none. Фактическое поведение USB на устройстве не проверялось. В `/system/product/media/` заменена заставка. В `/system/app/` добавлено четырнадцать каталогов с APK. Размер раздела и shared_blocks сохранены.
5. Скрипт проверяет содержимое, владельца, режим и метку SELinux каждого нового файла. Затем заново строит дерево AVB SHA-256 без FEC, подписывает его собственным тестовым RSA-ключом и выполняет проверку. Хеши образа и подпись не доказывают совместимость с загрузчиком.

## Проверка выпуска

Для TEST 2 сравнили извлечённые файлы и ссылки обоих деревьев `/system`. Из 7 187 исходных записей удалено 0, изменены только build.prop и bootanimation.zip, добавлены 14 APK. Файловая система прошла `e2fsck -fn`. Дерево и подпись прошли `avbtool verify_image`. Скриншоты в README сделаны на эмуляторе Android 13 x86_64 с отдельно установленными APK. Ни одно физическое устройство для тестов не использовалось.

Для пересоздания дельты своей сборки понадобятся распакованный исходный образ, новая GSI и свободное место ещё для одной копии. Первая команда обновляет файлы выпуска в `release/`.

```sh
python3 tools/make_delta.py .work/base/system.img out/HlamOS-13-arm64-bvN-TEST2.img
python3 tools/restore.py .work/base/system.img --output .work/roundtrip.img
cmp .work/roundtrip.img out/HlamOS-13-arm64-bvN-TEST2.img
```

Дельта хранит по одному коду на каждый блок 4096 байт. Коды обозначают неизменённый блок, нули или побайтовую разницу XOR относительно той же позиции в проверенной базе. Поток сжат XZ. Восстановление завершается только при совпадении контрольной суммы.
