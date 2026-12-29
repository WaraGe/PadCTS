<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | [日本語](README.ja.md) | **Русский** | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="Значок PadCTS" style="border-radius:24px;">
</p>

**v1.3.4** · **разделение причины сбоя сравнения `not_open` («не открылся» и «не удалось проверить») + завершение карточки обновления ([Копировать адрес] · [Поделиться] · сворачиваемый SHA-256 ожидающего APK) + кросс-патч SmoothOS v0.4.3 (защита тактильного тика от обратного хода часов, линейное удаление `#`, кэш отпечатка подписи на процесс) + 6 исправлений аудита** — экран, явно признанный не открытым (`SCREEN_NOT_OPENED`), раньше показывал причину `probe` («не удалось проверить фокус экрана»); теперь у него свой код **`not_open`** и метка на 6 языках («Причина: экран Google не открылся»), а `probe` остаётся только для `SCREEN_UNKNOWN` (фокус не прочитать); отказ доступа dumpsys по-прежнему `permission`. В карточке обновления рядом с **[Открыть страницу релиза]** появились **[Копировать адрес]** и **[Поделиться]** (оба заново проверяют то же правило страницы релиза) и строка `Страница релиза: <адрес>`; 64-символьный SHA-256 ожидающего APK по умолчанию показан в коротком виде и раскрывается запоминаемым переключателем **[Показать полный SHA-256] · [Свернуть]**. Тактильный тик на границе вкладок переведён на `TabBarMotion.boundaryHapticDue` (порог 45 мс, проверка `now < last` до вычитания), четыре геометрических помощника `TabBarMotion` закрываются при NaN/±∞, удаление `#` в заметках к релизу стало одним проходом по индексу, а отпечаток подписи установленного приложения кэшируется на время жизни процесса. Аудит также исправил проверку 64-hex в `UpdateCenter.pendingSha` и перенёс [Копировать адрес] · [Поделиться] во вторую строку, чтобы три кнопки не сжимались при 600 dp. Подробнее: [CHANGELOG.md](../CHANGELOG.md) · [заметки к релизу v1.3.4](releases/v1.3.4.md). Повторное сравнение, счётчик попыток `no_focus`, `DOWNLOAD_URL_MAX = 2048`, исправление двойного тактильного тика и очистка черновиков из v1.3.3, а также кристаллическая полупрозрачная панель вкладок v1.2.6 и редизайн v1.2.5 сохранены. Сохранены также проверка экрана с приоритетом `mCurrentFocus`, коды сбоев, сворачивание заметок, отпечаток подписи (v1.3.2), исправление тактильного тика и политика URL загрузки (v1.3.1).

Удерживайте панель жестов для поиска по экрану или кнопку питания для запуска Gemini. Плитки быстрых настроек позволяют сохранить обычные действия кнопок. Наблюдение за журналом Breeno нужно только для долгого нажатия. Приложению требуется временный root.

## Что нужно (официальные ссылки)

| Что | Скачать / ссылка · Примечание |
| --- | --- |
| Приложение Google<br>Обязательно | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox)<br>Установите и войдите. CTS и Gemini запускаются через него. |
| Shizuku<br>Обязательно | [GitHub последний](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api)<br>Нужен Shark-en для получения root. |
| KernelSU<br>Обязательно | [v3.3.1 фиксированная](https://github.com/tiann/KernelSU/releases/tag/v3.3.1)<br>⚠️ **Не обновляйте до v3.3.2+** (несовпадение LKM ядра может сломать Soft Reboot) |
| Shark-en (временный root)<br>Обязательно | [v2.6.1 закреплена](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1)<br>Версия из гайда DCInside: **v2.6.1 (закреплена)** — на 2.6.10 установка на планшете застревает |
| PadCTS<br>Обязательно | [Последний релиз](https://github.com/WaraGe/PadCTS/releases/latest)<br>Это приложение |
| PadFont (парное приложение)<br>Необязательно | [Последний](https://github.com/WaraGe/PadFont/releases/latest)<br>Для смены системного шрифта |
| OPD2515_CST<br>Необязательно | [GitHub](https://github.com/JngVedere/OPD2515_CST)<br>Альтернатива без root |
| Оригинальный гайд<br>— | [Гайд DCInside](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)<br>OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB<br>Для установки с ПК | [Официальные platform-tools Google](https://dl.google.com/android/repository/platform-tools-latest-windows.zip)<br>Скрипт скачает их сам. |

## Ручная установка — по шагам на планшете

> Новичок тоже справится, если идти по порядку. То же самое есть в карточке **GUIDE · Подробное руководство** в приложении, а кнопки-ссылки открывают официальные страницы в браузере.

### Шаг 1 · Подготовка
Настройки → О планшете → 7 раз нажмите «Номер сборки», чтобы включить «Для разработчиков», затем включите отладку по USB (или по беспроводной сети). Установите приложение Google и войдите в аккаунт.

### Шаг 2 · Установка приложений
Установите Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 и PadCTS. Если на экране планшета появится предупреждение безопасности ColorOS или проверка слайдером, пройдите её прямо на экране. **Не устанавливайте Zygisk Next · Vector · Ember.**

### Шаг 3 · Временный root (Shark-en → KernelSU)
Запустите Shizuku, убедитесь, что Shark-en показывает Shizuku подключён (authorized), выберите Root manager — KernelSU и нажмите **[One-click root]**. Когда в журнале появится `DONE` и менеджер KernelSU станет активным, готово. При неудаче **не нажимайте подряд в той же загрузке**: перезагрузите планшет и попробуйте ещё раз один раз.

### Шаг 4 · Разрешить PadCTS суперпользователя
Разрешите PadCTS на вкладке **[Суперпользователь]** менеджера KernelSU. Когда в карточке STATUS приложения PadCTS пункт `Временный root (su)` станет **Разрешено**, всё готово.

### Шаг 5 · Настройка и проверка PadCTS
В SETUP нажмите **[Назначить Google ассистентом]** и **[Включить чтение экрана]**, разрешите уведомления. Для долгого нажатия нижней панели и кнопки питания нажмите **[Отключить Breeno]** и включите **наблюдение за журналом Breeno** в TRIGGERS (необязательно). Проверьте кнопками **[Тест поиска по обводке]**, **[Тест Gemini]** и плитками быстрых настроек («Поиск по обводке (CTS)», «Gemini»).

### Шаг 6 · После полной перезагрузки
Временный root снимается при полной перезагрузке. Приложения и настройки остаются: снова получите root через Shark-en и разрешите PadCTS в KernelSU — и можно сразу пользоваться. Для применения настроек используйте **Soft Reboot** вместо обычной перезагрузки.

## Частые вопросы и предостережения

<div align="left">

- **Не обновляйте KernelSU до v3.3.2 или новее.** Держите v3.3.1.
- **Отключённый Breeno — нормально.** Не удаляйте, только отключайте. Если он «нет (удалён)», сначала восстановите командами выше.
- **Если нижняя панель не реагирует**, проверьте, что **Настройки → Системная навигация → Жесты → «Долгое нажатие на панель жестов для запуска Breeno»** ВКЛ.
- **Полная перезагрузка выключает root и наблюдение.** Снова получите root через Shark-en и включите наблюдение.
- **Скрытие из недавних** — переключатель в карточке RECENTS на вкладке «Настройки».
- **Если установка обновления заблокирована**, нажмите `[Открыть настройки]` в карточке UPDATE и разрешите «Установку неизвестных приложений». При несовпадении SHA-256 установка останавливается, файл не сохраняется.
- **Не хотите root?** См. [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).
- **Другое приложение-наблюдатель (OpdCTS и т. п.)** одновременно может выполнить действие дважды. Оставьте одно.
- **Наблюдение и плитки работают только при включённом экране и разблокировке.**
- **Если наблюдение останавливается в фоне**, проверьте оптимизацию батареи и автозапуск. Если наблюдение всё равно часто прерывается, отключите **быструю заморозку приложений (App Quick Freeze)** для PadCTS в Настройки → Батарея. Если ColorOS замораживает приложения через `com.oplus.athena`, выполните `adb shell pm disable-user --user 0 com.oplus.athena` (расширение ОЗУ и кнопка «закрыть всё» перестанут работать; вернуть: `adb shell pm enable com.oplus.athena`).

</div>

## Разрешения · Безопасность

<div align="left">

- Запрашивает ровно **5 разрешений**: три для необязательного наблюдения за журналом Breeno (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) и два для обновлений в приложении (`INTERNET`, `REQUEST_INSTALL_PACKAGES`).
- **`INTERNET` используется только для проверки и загрузки обновлений.** Ссылки GUIDE по-прежнему открывают внешний браузер через `Intent.ACTION_VIEW`; приложение скачивает только JSON последнего релиза GitHub и файлы APK / SHA-256. Нет `READ_LOGS`, `WRITE_SECURE_SETTINGS`, внешнего хранилища и специальных возможностей.
- **Файл обновления записывается только после проверки SHA-256** в приватный `cache/updates/`; неэкспортируемый `UpdateProvider` (exported=false) отдаёт только `cache/updates/PadCTS-*.apk` в режиме чтения. Без разрешения на установку ведёт в Настройки → Установка неизвестных приложений, затем открывает `ACTION_VIEW`.
- **Только `su` · 0 хуков.** Root применяется только для `su -c` команд.
- Сырой текст журналов не сохраняется и никуда не отправляется; обрабатываются только структурированные типы событий.

</div>

<details>
<summary>Настройка · Windows</summary>

Подключите планшет к ПК **по USB**, включите **отладку по USB** и выполните одну из строк.

**PowerShell 5.1+ (рекомендуется)**

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

</div>

**Командная строка Windows (CMD)**

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

</div>

Что делает скрипт:

<div align="left">

1. Если `adb` нет, скачивает официальный `platform-tools-latest-windows.zip` Google и распаковывает в `%LOCALAPPDATA%\PadTools\platform-tools`.
2. Ждёт устройство через `adb devices` и при `unauthorized` подсказывает нажать [Разрешить отладку по USB] на планшете.
3. Проверяет **приложение Google** (`com.google.android.googlequicksearchbox`); если его нет, автоматически открывает Play Store на планшете (`market://details?id=…`) и ждёт установки.
4. Через GitHub REST API скачивает и устанавливает `adb install -r` **KernelSU v3.3.1** (фиксированный тег), **последний Shizuku**, **Shark-en v2.6.1** (фиксированный тег) и **последний PadCTS** (включая пре-релизы, `/releases?per_page=10`). Перед установкой выводит строку-напоминание: предупреждение безопасности ColorOS или проверку слайдером на экране планшета нужно пройти прямо на экране. С `-InstallPadFont` ставится и PadFont.
5. **Необязательные настройки ADB** (с подтверждением Y/N): роль ассистента Google (`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`) + чтение экрана (`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **отключение Breeno** (`pm disable-user --user 0 com.heytap.speechassist` — без удаления, только если вы хотите), разрешение **уведомлений** PadCTS (`POST_NOTIFICATIONS`) и **белый список батареи** (`deviceidle whitelist`). Системные настройки оптимизации ColorOS (`safecenter_system_optimization`) не меняются.
6. Печатает **итоговую таблицу PASS / FAIL / SKIP / UNKNOWN**: `ADB · Подключение устройства · Приложение Google · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Роль ассистента Google · Breeno отключён · Уведомления / батарея`.
7. Удаляет временную папку и выводит **4 шага, которые нужно нажать на планшете**.

</div>

**Язык вывода**: автоматически определяется по языку интерфейса ПК (`(Get-UICulture).TwoLetterISOLanguageName`), поддерживаются **한국어 · English · 中文 · 日本語 · Русский · ไทย** (для остальных — English). Чтобы задать язык:

<div align="left">

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang ru
```

</div>

**Параметры**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant` (без первого вопроса) · `-SkipConfigure` · `-Yes` · `-DryRun` (только показать план)

> ⚠️ **Из-за безопасности Android окно разрешения отладки по USB, запуск Shizuku, Shark-en [One-click root] и разрешение суперпользователя KernelSU нужно нажимать на планшете самостоятельно.** Скрипт автоматизирует только установку приложений и безопасные настройки ADB после вашего подтверждения.
> При конфликте подписи (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) удалите установленное приложение (`adb uninstall <пакет>`) и запустите снова. Его данные будут удалены.

### Простой скрипт для Unix (macOS/Linux)

`tools/setup-unix.sh` (нужны curl, unzip, python3) выполняет тот же сценарий из терминала: `bash tools/setup-unix.sh --lang ru`.

</details>

<details>
<summary>Сборка и тесты</summary>

Нужны только Android SDK (`platforms;android-35`, `build-tools;35.0.0`) и JDK 17. Без Gradle.

<div align="left">

```bash
# 1) тесты: JVM (AppUpdater, Liquid Glass, 6 языков) + padcts.sh + CI + скрипты + setup-unix flow
sh tests/run-tests.sh

# 2) сборка APK → padcts-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) подпись (хранилище ключей вне репозитория)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-1.0.0.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-1.0.0.apk
zipalign -c 4 PadCTS-1.0.0.apk
```

</div>

Эмуляторный смоук-тест UI (`ci/emulator-smoke.sh`) на API 34 проходит по вкладкам «Главная», «Настройки», «Руководство» и проверяет текст карточек парами **корейский|английский**.

</details>

## Лицензия

GPL-3.0-only. Уведомления о сторонних компонентах — в [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).
Система дизайна UI вдохновлена [`wolfdate25/ember`](https://github.com/wolfdate25/ember); факты о триггерах/журналах — от [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (их `scripts/adb_setup.ps1` вдохновил необязательные настройки ADB и итоговую таблицу).

<details>
<summary>Другие ссылки</summary>

[`CHANGELOG.md`](../CHANGELOG.md)

</details>

</div>
