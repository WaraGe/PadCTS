# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | [日本語](README.ja.md) | **Русский** | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="Значок PadCTS" style="border-radius:24px;">

Лёгкое приложение для Android, которое запускает **«Поиск по обводке» и Gemini на OPPO Pad Mini (OPD2515 · ColorOS 17) только через временный root (`su`)**.

- **Без Xposed, Vector, Zygisk и хуков лаунчера** — хуки внутри `system_server` (Vector/Zygisk) вызывали на этом планшете краши с soft reboot из-за `oplus.fg` `DeadObjectException`. PadCTS полностью исключает этот класс кода.
- **Минимум разрешений** — нет `INTERNET`, `READ_LOGS`, `WRITE_SECURE_SETTINGS` и специальных возможностей. Только 3 разрешения для необязательного наблюдения за журналом Breeno: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`. Root используется только для команд `su -c`.
- **Две плитки быстрых настроек** — `Поиск по обводке (CTS)` и `Gemini`. Нажатие сначала сворачивает панель, затем запускает.
- **Настройка в один клик и восстановление заводских** — назначить Google ассистентом по умолчанию, включить/выключить чтение экрана (Assistant can see the screen), отключить/включить Breeno, проверка HeyTap App Market только на чтение. Перед первым изменением значения сохраняются в `/data/adb/padcts/backup.env`.
- **Необязательное наблюдение за журналом Breeno (по умолчанию выкл.)** — читает `logcat -b system` через `su` и определяет долгое нажатие нижней панели (при отключённом Breeno) и кнопки питания для запуска CTS / Gemini. Пока наблюдение включено, **постоянный прогретый помощник** заранее привязывает `IVoiceInteractionManagerService`.
- **Скрытие из недавних (по умолчанию выкл.)** — скрывает только задачу этого экрана, без root и хуков.
- **Пять значков приложения (v0.2.1)** — Amber, Indigo, Aurora, Titanium, Violet через `<activity-alias>` и `DONT_KILL_APP`.
- **Шесть языков (v0.2.2)** — 한국어 · English · 中文 · 日本語 · Русский · ไทย; авто следует языку устройства (`zh-CN`/`zh-TW` → китайский), остальные — English.
- **Интерактивный чек-лист STATUS (v0.2)** — значок `N/7 готово`, девять нажимаемых строк с результатом и подсказкой исправления.
- **Подробное руководство в приложении + скрипт ADB в один клик (v0.2.9)** — в карточке GUIDE теперь есть обзор, отличия от Ember, 10 кнопок-ссылок, пошаговое руководство из 6 шагов, FAQ и команды PowerShell/CMD для ПК (ADB) с кнопками копирования. `tools/setup-windows.ps1` устанавливает ADB (если нет) и нужные APK, проверяет приложение Google, предлагает безопасные настройки ADB и печатает итоговую таблицу PASS/FAIL/SKIP/UNKNOWN.

Версия: **v0.3.2** (пре-релиз до проверки на устройстве · добавлена статическая проверка: в скриптах установки нет «кривых» кавычек, которые PowerShell принимает за разделители строк)

---

## Чем отличается от Ember и OPD2515_CST?

| | **PadCTS (это приложение)** | Ember (+ Zygisk Next · Vector) | OPD2515_CST (без root) |
|---|---|---|---|
| Нужен временный root | ✅ Shark-en + KernelSU v3.3.1 | ✅ Shark-en + KernelSU v3.3.1 | ❌ Не нужен |
| Хуки system_server / лаунчера | **❌ Нет (0 хуков)** | ✅ Zygisk Next · Vector · Ember хуки лаунчера | ❌ Нет (беспроводная отладка + специальные возможности) |
| Долгое нажатие нижней панели | Обнаружение по журналу Breeno (Breeno должен быть отключён) | Перехват хуками лаунчера | Служба специальных возможностей |
| Долгое нажатие кнопки питания | Обнаружение по журналу питания | Хуки лаунчера | Служба специальных возможностей |
| Риск краша | Низкий (только `su`, 0 хуков) | На этом планшете вызывал `system_server DeadObjectException` и soft reboot | Низкий |
| Вызов CTS / Gemini | `su` → прямой `showSessionFromSession` + постоянный прогретый помощник | Хуки + Vector | Беспроводная отладка + специальные возможности |
| Разрешения | 3 (уведомления / foreground service) · нет `INTERNET` | Много + модули | Спец. возможности, уведомления и т. д. |

> Ember внедряет Zygisk Next · Vector и хуки лаунчера в `system_server` и лаунчер, чтобы перехватывать долгое нажатие нижней панели, но на этом планшете это вызывало краши с soft reboot из-за `system_server DeadObjectException (oplus.fg)`. **PadCTS убирает весь этот код и вызывает CTS и Gemini напрямую через `su` (KernelSU) и безопасное обнаружение по журналам Breeno/кнопки питания**, поэтому рисков краша от хуков лаунчера гораздо меньше.
>
> **Zygisk Next · Vector · Ember хуки не нужны вовсе.** Пропустите эти шаги оригинального гайда DCInside для PadCTS.

---

## Что нужно (официальные ссылки)

| Что | Обязательно | Скачать / ссылка | Примечание |
|---|---|---|---|
| Приложение Google | ✅ | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) | Установите и войдите. CTS и Gemini запускаются через него. |
| Shizuku | ✅ | [GitHub последний](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) | Нужен Shark-en для получения root. |
| KernelSU | ✅ | [v3.3.1 фиксированная](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ⚠️ **Не обновляйте до v3.3.2+** (несовпадение LKM ядра может сломать Soft Reboot) |
| Shark-en (временный root) | ✅ | [Последний](https://github.com/kpgc10kai/Shark-en/releases/latest) | Версия из гайда DCInside: v2.6.1 |
| PadCTS | ✅ | [Последний релиз](https://github.com/WaraGe/PadCTS/releases/latest) | Это приложение |
| PadFont (парное приложение) | Необязательно | [Последний](https://github.com/WaraGe/PadFont/releases/latest) | Для смены системного шрифта |
| OPD2515_CST | Необязательно | [GitHub](https://github.com/JngVedere/OPD2515_CST) | Альтернатива без root |
| Оригинальный гайд | — | [Гайд DCInside](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) | OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB | Для установки с ПК | [Официальные platform-tools Google](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) | Скрипт скачает их сам. |

---

## Установка за минуту: ADB в один клик на ПК (Windows)

Подключите планшет к ПК **по USB**, включите **отладку по USB** и выполните одну из строк.

**PowerShell 5.1+ (рекомендуется)**

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

**Командная строка Windows (CMD)**

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

Что делает скрипт:

1. Если `adb` нет, скачивает официальный `platform-tools-latest-windows.zip` Google и распаковывает в `%LOCALAPPDATA%\PadTools\platform-tools`.
2. Ждёт устройство через `adb devices` и при `unauthorized` подсказывает нажать [Разрешить отладку по USB] на планшете.
3. Проверяет **приложение Google** (`com.google.android.googlequicksearchbox`); если его нет, автоматически открывает Play Store на планшете (`market://details?id=…`) и ждёт установки.
4. Через GitHub REST API скачивает и устанавливает `adb install -r` **KernelSU v3.3.1** (фиксированный тег), **последний Shizuku**, **последний Shark-en** и **последний PadCTS** (включая пре-релизы, `/releases?per_page=10`). С `-InstallPadFont` ставится и PadFont.
5. **Необязательные настройки ADB** (с подтверждением Y/N): роль ассистента Google (`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`) + чтение экрана (`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **отключение Breeno** (`pm disable-user --user 0 com.heytap.speechassist` — без удаления, только если вы хотите), разрешение **уведомлений** PadCTS (`POST_NOTIFICATIONS`) и **белый список батареи** (`deviceidle whitelist`). Системные настройки оптимизации ColorOS (`safecenter_system_optimization`) не меняются.
6. Печатает **итоговую таблицу PASS / FAIL / SKIP / UNKNOWN**: `ADB · Подключение устройства · Приложение Google · KernelSU v3.3.1 · Shizuku · Shark-en · PadCTS · Роль ассистента Google · Breeno отключён · Уведомления / батарея`.
7. Удаляет временную папку и выводит **4 шага, которые нужно нажать на планшете**.

**Язык вывода**: автоматически определяется по языку интерфейса ПК (`(Get-UICulture).TwoLetterISOLanguageName`), поддерживаются **한국어 · English · 中文 · 日本語 · Русский · ไทย** (для остальных — English). Чтобы задать язык:

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang ru
```

**Параметры**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant` (без первого вопроса) · `-SkipConfigure` · `-Yes` · `-DryRun` (только показать план)

> ⚠️ **Из-за безопасности Android окно разрешения отладки по USB, запуск Shizuku, Shark-en [One-click root] и разрешение суперпользователя KernelSU нужно нажимать на планшете самостоятельно.** Скрипт автоматизирует только установку приложений и безопасные настройки ADB после вашего подтверждения.
> При конфликте подписи (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) удалите установленное приложение (`adb uninstall <пакет>`) и запустите снова. Его данные будут удалены.

### Простой скрипт для Unix (macOS/Linux)

`tools/setup-unix.sh` (нужны curl, unzip, python3) выполняет тот же сценарий из терминала: `bash tools/setup-unix.sh --lang ru`.

---

## Ручная установка — по шагам на планшете

> Новичок тоже справится, если идти по порядку. То же самое есть в карточке **GUIDE · Подробное руководство** в приложении, а кнопки-ссылки открывают официальные страницы в браузере.

### Шаг 1 · Подготовка
Настройки → О планшете → 7 раз нажмите «Номер сборки», чтобы включить «Для разработчиков», затем включите отладку по USB (или по беспроводной сети). Установите приложение Google и войдите в аккаунт.

### Шаг 2 · Установка приложений
Установите Shizuku, KernelSU v3.3.1, Shark-en (последний) и PadCTS. Если появится предупреждение безопасности ColorOS или проверка слайдером, просто пройдите её. **Не устанавливайте Zygisk Next · Vector · Ember.**

### Шаг 3 · Временный root (Shark-en → KernelSU)
Запустите Shizuku, убедитесь, что Shark-en показывает Shizuku подключён (authorized), выберите Root manager — KernelSU и нажмите **[One-click root]**. Когда в журнале появится `DONE` и менеджер KernelSU станет активным, готово. При неудаче **не нажимайте подряд в той же загрузке**: перезагрузите планшет и попробуйте ещё раз один раз.

### Шаг 4 · Разрешить PadCTS суперпользователя
Разрешите PadCTS на вкладке **[Суперпользователь]** менеджера KernelSU. Когда в карточке STATUS приложения PadCTS пункт `Временный root (su)` станет **Разрешено**, всё готово.

### Шаг 5 · Настройка и проверка PadCTS
В SETUP нажмите **[Назначить Google ассистентом]** и **[Включить чтение экрана]**, разрешите уведомления. Для долгого нажатия нижней панели и кнопки питания нажмите **[Отключить Breeno]** и включите **наблюдение за журналом Breeno** в TRIGGERS (необязательно). Проверьте кнопками **[Тест поиска по обводке]**, **[Тест Gemini]** и плитками быстрых настроек («Поиск по обводке (CTS)», «Gemini»).

### Шаг 6 · После полной перезагрузки
Временный root снимается при полной перезагрузке. Приложения и настройки остаются: снова получите root через Shark-en и разрешите PadCTS в KernelSU — и можно сразу пользоваться. Для применения настроек используйте **Soft Reboot** вместо обычной перезагрузки.

---

## Частые вопросы и предостережения

- **Не обновляйте KernelSU до v3.3.2 или новее.** Несовпадение версии LKM ядра может сломать Soft Reboot — держите v3.3.1.
- **То, что Breeno отключён, — нормально.** Для обнаружения долгого нажатия нижней панели нужен журнал с выключенным Breeno. Отключите его, не удаляйте.
- **Полная перезагрузка выключает и root, и наблюдение.** Снова получите root через Shark-en, откройте PadCTS и включите наблюдение за журналом Breeno.
- **Скрыть из недавних** — включите переключатель в карточке RECENTS. Он влияет только на задачу этого экрана, плитки продолжают работать.
- **Не хотите root?** См. альтернативу без root [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).
- **Другое приложение-наблюдатель (например, OpdCTS)** одновременно может выполнить действие дважды. Оставьте только одно.
- **Наблюдение и плитки работают только при включённом и разблокированном экране.**
- **Если наблюдение останавливается в фоне**, проверьте оптимизацию батареи и автозапуск PadCTS на планшете. Скрипт в один клик не меняет системные настройки оптимизации ColorOS.

---

## Разрешения · Безопасность

- Запрашивает только **3 разрешения**: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`.
- **Нет разрешения `INTERNET`.** Ссылки и кнопки загрузки в GUIDE только открывают внешний браузер через `Intent.ACTION_VIEW`; приложение ничего не скачивает само. Нет также `READ_LOGS`, `WRITE_SECURE_SETTINGS` и специальных возможностей.
- **Только `su` · 0 хуков.** Никаких Xposed, Vector, Zygisk или хуков лаунчера. Root используется только для команд `su -c`.
- Содержимое журналов не сохраняется и никуда не отправляется — обрабатываются только типы структурированных событий.

---

## Вместе с PadFont

Это приложение работает в паре с [PadFont](https://github.com/WaraGe/PadFont/releases/latest): шрифты — PadFont, «Поиск по обводке» и Gemini — PadCTS, на одном и том же `su` (KernelSU v3.3.1). Добавьте `-InstallPadFont` в скрипт установки, чтобы поставить и PadFont.

---

## Честные ограничения

> **Без хуков Vector ОС не даёт перехватывать долгое нажатие нижней панели жестов и аппаратную кнопку питания, поэтому PadCTS безопасно заменяет их плитками быстрых настроек, запуском в одно касание и наблюдением за журналом Breeno.**

- Настоящие хуки «долгое нажатие панели жестов» / «перехват аппаратной кнопки питания» требуют Vector/Zygisk внутри `system_server` / `com.android.launcher`. PadCTS этот подход не использует.
- Вместо этого есть три безопасных пути: (1) плитки быстрых настроек, (2) кнопки теста в приложении, (3) наблюдение за журналом через `su` (шаблоны системного журнала, остающиеся при отключённом Breeno).
- 🔴 **Сборка не проверялась на реальном устройстве OPD2515 · ColorOS 17.** Прямой вызов (`showSessionFromSession`) и шаблоны журналов основаны на наблюдениях [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) на OPD2515; фактическое поведение в этом приложении нужно проверить на устройстве.

---

## Экран

| Карточка | Содержимое |
|---|---|
| Header | `PadCTS` · переключатель тёмной/светлой темы · обновить состояние |
| STATUS · Текущее состояние | Значок `N/7 готово` · нажатие перепроверяет пункт + результат + исправление · временный root (su) · разрешение уведомлений · приложение Google · ассистент по умолчанию · чтение экрана · Breeno · HeyTap App Market · наблюдение за журналом Breeno · быстрый вызов |
| SETUP · Настройка и восстановление | Назначить Google ассистентом · чтение экрана вкл/выкл · включить приложение Google (при необходимости) · отключить/включить Breeno · восстановить заводские |
| TRIGGERS · Запуск в одно касание | Тест поиска по обводке · Тест Gemini (пошаговый журнал + **мс/маршрут**) · справка по плиткам · наблюдение за журналом Breeno вкл/выкл |
| RECENTS · Скрыть из недавних | Переключатель скрытия из недавних (по умолчанию выкл.) · подсказка |
| ICON · Значок приложения | 5 превью (Amber·Indigo·Aurora·Titanium·Violet) · рамка/галочка выбранного · примечание о задержке лаунчера |
| LANGUAGE · Язык | Авто (язык устройства) · 한국어 · English · 中文 · 日本語 · Русский · ไทย — нажатие сохраняет и применяет сразу |
| GUIDE · Подробное руководство | Обзор · ключевое отличие от Ember · 10 кнопок-ссылок (открываются в браузере) · 6 шагов · 8 пунктов FAQ · команды ПК (ADB) PowerShell/CMD + кнопки копирования · честные ограничения · сборка до проверки на устройстве · сворачиваемое «Полезно знать» |

---

## Как это работает

```
/data/adb/padcts/                    ← только PadCTS
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status (из assets APK)
  trigger-helper.dex                 ← помощник прямого вызова через su + app_process (одноразовый + демон)
  backup.env                         ← исходные значения до первого изменения (0600)
  watch.pid                          ← PID наблюдателя журнала
  warm.pid                           ← PID постоянного прогретого помощника (доверие/убийство только после проверки cmdline)
```

- **Быстрый путь (v0.1.12)**: пока наблюдение включено, постоянный помощник уже привязал binder `IVoiceInteractionManagerService`. Одна строка (`gemini`/`cts`) в канал сразу вызывает `showSessionFromSession`. Если помощника нет или он не отвечает, он перезапускается один раз и пробуется снова, затем — одноразовая цепочка `padcts.sh trigger` → `am start`.
- Факты прямого вызова (`flags=7`, `omni.entry_point=1`, интенты handoff/голосового/глобального поиска) основаны на наблюдениях `JngVedere/OPD2515_CST` на OPD2515. Диплинки Lens / Search Live сами закрываются на этой ROM, поэтому исключены.
- **Резервная копия · восстановление заводских**: перед первым изменением значения сохраняются в `backup.env` (0600, атомарно `.tmp` → `mv -f`). `[Восстановить заводские]` перечитывает состояние и удаляет `backup.env` только если все значения совпали; частичное восстановление оставляет копию для повтора.

---

## Сборка и тесты

Нужны только Android SDK (`platforms;android-35`, `build-tools;35.0.0`) и JDK 17. Зависимостей Gradle нет.

```bash
# 1) тесты: JVM + padcts.sh 80 проверок + вспомогательные CI 38 проверок
sh tests/run-tests.sh

# 2) сборка APK → padcts-unsigned.apk (собирает dex помощника и встраивает в assets/padcts/trigger-helper.dex)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) подпись (хранилище ключей вне репозитория)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.10.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.10.apk
zipalign -c 4 PadCTS-0.2.10.apk
```

UI-смоук на эмуляторе (`ci/emulator-smoke.sh`) запускается на API 34 и проверяет текст карточек парами **корейский|английский**, включая новые разделы руководства.

---

## Изменения (v0.3)

- **Исправлен BOM для однострочника `irm ... | iex` (`tools/setup-windows.ps1` теперь UTF-8 без BOM)**: `Invoke-RestMethod` оставляет ведущий UTF-8 BOM как `U+FEFF` в начале строки, и `Invoke-Expression` не может разобрать скрипт. `raw.githubusercontent.com` отдаёт `text/plain; charset=utf-8`, поэтому шесть языков корректно декодируются и без BOM.
- **Отдельное сообщение для копирования CMD (6 языков)**: кнопка CMD больше не пишет «Команда PowerShell скопирована…», используется новый ключ `guide_ps_copied_cmd_toast`.
- **Исправления `setup-unix.sh`**: отсутствие значения у `--lang`/`--serial` теперь завершает скрипт с ошибкой (без бесконечного цикла); при запуске через `curl | bash -s -- …` ввод читается из `/dev/tty`, чтобы `read` не «съедал» строки скрипта; `--serial`/`-Serial` больше не подставляют другое единственное устройство; для `offline` выводится подсказка (`device_offline`).

## Изменения (v0.2.10)

- **Скрипт установки для Windows больше не прерывается в PowerShell 5.1 (`tools/setup-windows.ps1`)**: при `$ErrorActionPreference = 'Stop'` перенаправление stderr через `adb ... 2>&1` превращает каждую строку stderr в ErrorRecord, и Windows PowerShell 5.1 завершает скрипт на первой же строке (adb пишет в stderr сообщения о запуске демона и об ошибке установки). Теперь `Invoke-Adb` понижает `$ErrorActionPreference` до `'Continue'` только вокруг вызова adb (в области функции) и возвращает текст `ErrorRecord` как обычный текст. PowerShell 7.2+ это не затрагивает.
- **Для Shark-en ставится стабильный релиз, а не экспериментальный пре-релиз (`setup-windows.ps1`·`setup-unix.sh`)**: список `/releases?per_page=10` фильтруется (`draft` пропускается), и **сначала выбираются стабильные релизы (`prerelease = false`) по убыванию `published_at`**; репозитории только с пре-релизами (PadCTS · PadFont) получают самый новый пре-релиз. Раньше выбирался первый в списке экспериментальный `Shark-en_2.6.10-op15-…-preview`.
- **Наведение порядка в Unix-скрипте (`tools/setup-unix.sh`)**: в сообщениях `adb.exe` → `adb` (macOS/Linux), проверка `curl`·`python3` перед запуском.
- Тесты: JVM 916 → **919 проверок**, `setup-scripts-test.sh` 25 → **26 проверок**.
- Не проверено на устройстве: реальный запуск на OPD2515 · Windows по-прежнему впереди (v1.0.0 остаётся на паузе).

## Изменения (v0.2.9)

- Сборка с подробным руководством и ADB в один клик: `dev.warage.padcts` v0.2.9 (versionCode 23), minSdk 28, targetSdk 35, те же 3 разрешения · только `su` · 0 хуков · без `INTERNET`.
- **Карточка GUIDE переработана** (`MainActivity.buildGuideCard`, 6 языков): обзор · ключевое отличие от Ember · блок «Zygisk Next · Vector · Ember хуки не нужны» · **10 кнопок-ссылок** (приложение Google, Shizuku GitHub/Play, KernelSU v3.3.1, Shark-en, PadFont, OPD2515_CST, гайд DCInside, GitHub README, последний релиз PadCTS) · **6 шагов** · **8 пунктов FAQ** · **PowerShell и Windows CMD команды + 2 кнопки копирования** · примечание об автоопределении языка с примером `-Lang` · честные ограничения.
- **Ссылки открываются во внешнем браузере** (`GuideLinks.java`, чистый Java): `Intent.ACTION_VIEW`, при `ActivityNotFoundException` и т. п. URL копируется в буфер обмена с тостом. **Разрешение `INTERNET` не добавлено.**
- **`tools/setup-windows.ps1`** (UTF-8 с BOM, PowerShell 5.1+): скачивание официальных platform-tools · ожидание устройства · **проверка Google и автооткрытие Play Store** (`market://details?id=…`) · установка через GitHub REST API KernelSU v3.3.1 (фиксированный тег), последнего Shizuku, Shark-en и PadCTS (с пре-релизами) · подсказка при `INSTALL_FAILED_UPDATE_INCOMPATIBLE` · **необязательные настройки ADB с подтверждением Y/N** (роль ассистента, чтение экрана, отключение Breeno через `pm disable-user`, `POST_NOTIFICATIONS` и белый список батареи для PadCTS; Breeno не удаляется, системные настройки оптимизации не меняются) · **итоговая таблица PASS/FAIL/SKIP/UNKNOWN по 10 пунктам** · **вывод на 6 языках** (`-Lang` или язык ПК, иначе English) · `-InstallPadFont`, `-SkipKernelSU`, `-SkipShizuku`, `-SkipShark`, `-Serial`, `-ConfigureAssistant`, `-SkipConfigure`, `-Yes`, `-DryRun`.
- **`tools/setup-unix.sh`**: тот же сценарий для macOS/Linux с выводом на 6 языках.
- **README переписаны на 6 языках**: сравнение с Ember/OPD2515_CST, таблица требований, команды PowerShell/CMD, ручные шаги, FAQ, PadFont, разрешения и безопасность.
- Тесты: JVM 832 → добавлены проверки ключей руководства, `GuideLinks`, связей в `MainActivity`, скрипта (BOM, параметры, URL, 6 языков, баланс скобок) и всех шести README.

### Известные непроверенные вещи

- На реальном OPD2515 · ПК с Windows: кнопки-ссылки GUIDE и открытие браузера, копирование в буфер, реальный запуск `setup-windows.ps1` (установка ADB, APK, необязательные настройки, итоговая таблица) ещё не проверены.
- UI-смоук эмулятора локально здесь не запускается (нет `/dev/kvm`); выполнялись только shell/статические проверки.

---

## Лицензия

GPL-3.0-only. Уведомления о сторонних компонентах — в [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).
Система дизайна UI вдохновлена [`wolfdate25/ember`](https://github.com/wolfdate25/ember); факты о триггерах/журналах — от [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (их `scripts/adb_setup.ps1` вдохновил необязательные настройки ADB и итоговую таблицу).
