# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | **ไทย**

<img src="icon.png" width="108" align="right" alt="ไอคอน PadCTS" style="border-radius:24px;">

แอป Android ขนาดเล็กที่ **เปิด Circle to Search และ Gemini บน OPPO Pad Mini (OPD2515 · ColorOS 17) ด้วย root ชั่วคราว (`su`) เท่านั้น**

- **ไม่มี Xposed, Vector, Zygisk หรือฮุกตัวเรียกใช้** — ฮุกภายใน `system_server` (Vector/Zygisk) ทำให้แท็บเล็ตนี้รีบูตแบบซอฟต์ด้วย `oplus.fg` `DeadObjectException` PadCTS ตัดโค้ดกลุ่มนั้นออกทั้งหมด
- **สิทธิ์น้อยที่สุด** — ไม่มี `INTERNET`, `READ_LOGS`, `WRITE_SECURE_SETTINGS` หรือสิทธิ์การช่วยการเข้าถึง ใช้เพียง 3 สิทธิ์สำหรับตัวเฝ้าดูบันทึก Breeno ที่เลือกได้: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS` root ใช้เฉพาะการรันคำสั่ง `su -c`
- **ไทล์การตั้งค่าด่วน 2 แบบ** — `Circle to Search (CTS)` และ `Gemini` เมื่อแตะ แผงจะยุบก่อนแล้วจึงเรียกใช้
- **ตั้งค่าในคลิกเดียวและคืนค่าต้นฉบับ** — ตั้ง Google เป็นผู้ช่วยเริ่มต้น เปิด/ปิดการอ่านหน้าจอ (Assistant can see the screen) ปิด/เปิด Breeno อีกครั้ง และตรวจสอบ HeyTap App Market แบบอ่านอย่างเดียว ค่าเดิมจะถูกสำรองไปที่ `/data/adb/padcts/backup.env` ก่อนเปลี่ยนแปลงครั้งแรก
- **ตัวเฝ้าดูบันทึก Breeno (ไม่บังคับ · ปิดโดยค่าเริ่มต้น)** — อ่าน `logcat -b system` ผ่าน `su` และตรวจจับการกดแถบด้านล่างค้าง (เมื่อ Breeno ปิดใช้งาน) และการกดปุ่มเปิดปิดค้าง เพื่อเรียก CTS / Gemini **ไม่ต้องอนุมัติ ADB `READ_LOGS` ซ้ำ** ปิดได้ทันทีจากการแจ้งเตือน เมื่อเปิดตัวเฝ้าดู **ตัวช่วยอุ่นเครื่องที่ทำงานอยู่** (`padcts.sh warm`, `app_process` เดียว) จะถือ binder ของ `IVoiceInteractionManagerService` ไว้ล่วงหน้า จึงเรียกได้ด้วยข้อความเดียวในไปป์เมื่อตรวจพบ (ปิดอย่างสะอาดด้วย EOF ของไปป์ + ตรวจ `warm.pid` เมื่อหยุดหรือเปลี่ยนรุ่น)
- **สลับซ่อนจากแอปล่าสุด (ปิดโดยค่าเริ่มต้น)** — ซ่อนเฉพาะงานของหน้านี้ด้วย `ActivityManager.getAppTasks()` → `AppTask.setExcludeFromRecents` ไม่ใช้ root หรือฮุก และไม่แตะงานของตัวกระโดดไทล์ (`TriggerActivity`)
- **ไอคอนแอป 5 แบบให้เลือก (v0.2.1)** — แตะ **อำพัน, คราม, ออโรรา, ไทเทเนียม, ม่วง** ใน카드 `ICON` แล้ว PadCTS จะสลับ `<activity-alias>` ทั้ง 5 ด้วย `PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)` เปิดนามแฝงที่เลือกก่อนแล้วปิดอีก 4 ตัว และบันทึกตัวเลือกใน `ui` SharedPreferences (`icon`)
- **6 ภาษา (v0.2.2)** — UI ทั้งหมดรองรับ **한국어 · English · 中文 · 日本語 · Русский · ไทย** การ์ด `LANGUAGE · 언어` มี `อัตโนมัติ (ภาษาของอุปกรณ์)` และแต่ละภาษาด้วยชื่อภาษาของตนเอง อัตโนมัติจะตามภาษาของอุปกรณ์ `zh-CN`/`zh-TW`/`zh` จับคู่เป็นภาษาจีน และ**ภาษาที่ไม่รองรับทั้งหมดจะแสดงเป็น English** เมื่อแตะจะบันทึกใน SharedPreferences และมีผลทันที โดยมีตัวกัน `busy`/`triggering`/`watchBusy`
- **รายการตรวจ STATUS แบบโต้ตอบ (v0.2)** — ป้าย `พร้อม N/7` และ 9 รายการ (root ชั่วคราว, สิทธิ์การแจ้งเตือน, แอป Google, ผู้ช่วยเริ่มต้น, การอ่านหน้าจอ, Breeno, HeyTap App Market, ตัวเฝ้าดูบันทึก Breeno, การเรียกเร็ว) แตะรายการเพื่อตรวจเฉพาะรายการนั้น แสดงผลลัพธ์และวิธีแก้ (ขอสิทธิ์, การตั้งค่าการแจ้งเตือน, ข้อมูลแอป, คำแนะนำ Shark-en/KernelSU)
- **เวลาเรียก + เส้นทาง (v0.2)** — ผลลัพธ์ ทอสต์ และบันทึกล่าสุดแสดงเวลาเรียกจริงและเส้นทาง (`การเรียกเร็ว` / `การเรียกปกติ` / `สำรอง`) เช่น `เรียก Gemini สำเร็จ · 12ms (การเรียกเร็ว)`

เวอร์ชัน: **v0.2.8** (พรีรีลิสก่อนตรวจสอบบนอุปกรณ์จริง · คงข้อความแจ้งเมื่อสลับธีมซ้ำ + แก้การตัดสินการหยุดตัวเฝ้าดูซ้ำ)

---

## ข้อจำกัดตามจริง

> **หากไม่มีฮุก Vector ระบบจะไม่อนุญาตให้ดักจับการกดแถบ gesture ด้านล่างค้างและปุ่มเปิดปิดฮาร์ดแวร์ PadCTS จึงใช้ไทล์การตั้งค่าด่วน การแตะครั้งเดียว และตัวเฝ้าดูบันทึก Breeno แทนอย่างปลอดภัย**

- ฮุก "กดแถบ gesture ค้าง" / "ดักจับปุ่มเปิดปิด" จริงต้องให้ Vector/Zygisk ทำงานใน `system_server` / `com.android.launcher` PadCTS ไม่ใช้วิธีนั้น
- แทนที่ด้วย 3 เส้นทางปลอดภัย: (1) ไทล์การตั้งค่าด่วน, (2) ปุ่มทดสอบในแอป, (3) ตัวเฝ้าดูบันทึกผ่าน `su` (รูปแบบบันทึกระบบที่เหลือเมื่อ Breeno ปิดใช้งาน)
- 🔴 **บิลด์นี้ยังไม่ได้ตรวจสอบบนอุปกรณ์ OPD2515 · ColorOS 17 จริง** การเรียกโดยตรง (`showSessionFromSession`) และรูปแบบบันทึกอ้างอิงจากสิ่งที่ [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) สังเกตบน OPD2515 พฤติกรรมจริงในแอปนี้ต้องตรวจสอบบนอุปกรณ์

---

## วิธีใช้ (3 ขั้นตอน)

1. ทำ root ชั่วคราวด้วย **Shark-en v2.6.1** และอนุญาตคำขอ `su` ของ PadCTS ใน **KernelSU v3.3.1**
2. ใน **SETUP** กด **[ตั้ง Google เป็นผู้ช่วยเริ่มต้น]** → **[เปิดการอ่านหน้าจอ]** หากจะใช้ตัวเฝ้าดูบันทึก ให้กด **[ปิดใช้งาน Breeno]** ด้วย (ค่าเดิมจะสำรองอัตโนมัติ)
3. ใน **TRIGGERS** ทดสอบ **[ทดสอบ Circle to Search]** และ **[ทดสอบ Gemini]** แล้วเพิ่มไทล์ **'Circle to Search (CTS)'** และ **'Gemini'** ในการแก้ไขแผงการแจ้งเตือน

> ⚠️ ตัวเฝ้าดูและไทล์ทำงานเฉพาะเมื่อหน้าจอเปิดและปลดล็อกแล้ว (บนหน้าจอล็อกจะขอบปลดล็อกก่อน)

### โครงสร้างหน้าจอ

| การ์ด | เนื้อหา |
|---|---|
| Header | `PadCTS` · สลับธีมมืด/สว่าง · รีเฟรชสถานะ |
| STATUS · สถานะปัจจุบัน | ป้าย `พร้อม N/7` · แตะรายการเพื่อตรวจซ้ำทันที + ผลลัพธ์ + วิธีแก้ |
| SETUP · ตั้งค่าในคลิกเดียวและคืนค่าต้นฉบับ | ตั้ง Google เป็นผู้ช่วยเริ่มต้น · เปิด/ปิดการอ่านหน้าจอ · เปิดใช้งานแอป Google (เมื่อจำเป็น) · ปิด/เปิด Breeno · คืนค่าต้นฉบับ |
| TRIGGERS · เรียกใช้แตะครั้งเดียว | ทดสอบ Circle to Search · ทดสอบ Gemini (บันทึกทีละขั้น + **เวลา/เส้นทาง**) · คำแนะนำไทล์ · เปิด/ปิดตัวเฝ้าดูบันทึก Breeno |
| RECENTS · ซ่อนจากแอปล่าสุด | สวิตช์ซ่อนจากแอปล่าสุด (ปิดโดยค่าเริ่มต้น) · คำแนะนำ |
| ICON · ไอคอนแอป | ตัวอย่าง 5 แบบ (อำพัน·คราม·ออโรรา·ไทเทเนียม·ม่วง) · กรอบ/เครื่องหมายถูกของที่เลือก · หมายเหตุการหน่วงของตัวเรียกใช้ |
| LANGUAGE · ภาษา | อัตโนมัติ (ภาษาของอุปกรณ์) · 한국어 · English · 中文 · 日本語 · Русский · ไทย — แตะเพื่อบันทึกและมีผลทันที |
| GUIDE | 3 ขั้นตอน root ชั่วคราว Shark-en · ข้อจำกัดตามจริง · คำเตือนก่อนตรวจสอบ · หัวข้อ "เรื่องน่ารู้" แบบยุบได้ |

---

## หลักการทำงาน

```
/data/adb/padcts/                    ← สำหรับ PadCTS เท่านั้น
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status (ติดตั้งจาก assets ของ APK)
  trigger-helper.dex                 ← ตัวช่วยเรียกโดยตรงขนาดเล็กที่รันด้วย su + app_process (แบบครั้งเดียว + โปรโตคอล daemon ที่ทำงานอยู่)
  backup.env                         ← ค่าเดิมก่อนเปลี่ยนแปลงครั้งแรก (0600)
  watch.pid                          ← PID ของโปรเซสตัวเฝ้าดูบันทึก
  warm.pid                           ← PID ของตัวช่วยอุ่นเครื่องที่ทำงานอยู่ (เชื่อถือ/ปิดเฉพาะหลังตรวจ cmdline)
```

### 1. ลำดับเรียก Circle to Search / Gemini

ทุกขั้นตอนรันผ่าน `su` และหยุดเมื่อคำขอแรกถูกยอมรับ

**เส้นทางเร็ว (v0.1.12)**: เมื่อเปิดตัวเฝ้าดู **ตัวช่วยที่ทำงานอยู่** ใน `WarmHelper` (`padcts.sh warm` → `app_process --nice-name=padcts-warm TriggerHelper daemon`) ได้แคช binder และเมธอดของ `IVoiceInteractionManagerService` ไว้แล้ว เมื่อเรียกใช้เพียงเขียนหนึ่งบรรทัด (`gemini`/`cts`) ลงไปป์ ก็เรียก `showSessionFromSession` ทันทีผ่าน binder ที่แคชไว้ — ไม่มี fork `su`, ไม่มีคอลด์สตาร์ท `app_process`, ไม่มีสคริปต์ `status`, ไม่ค้นหา binder หากไม่มีตัวช่วย (ตัวเฝ้าดูปิด) หรือไม่ตอบสนอง จะรีสตาร์ทหนึ่งครั้งแล้วลองใหม่ หากยังไม่ได้จะถอยไปใช้เส้นทางครั้งเดียวด้านล่าง หากเจอ `DeadObjectException` ตัวช่วยจะผูก binder ใหม่หนึ่งครั้งแล้วลองอีกครั้ง ปุ่มแตะครั้งเดียวและไทล์ก็ใช้ตัวช่วยที่ยังทำงานอยู่ก่อนเช่นกัน

**เส้นทางครั้งเดียวแบบเย็น (สำรอง เหมือน v0.1.11)**:

| ลำดับ | Circle to Search (CTS) | Gemini |
|---|---|---|
| 1 | `padcts.sh trigger cts` → ตัวช่วย `app_process` เรียก `IVoiceInteractionManagerService.showSessionFromSession(null, {omni.entry_point=1, invocation_time_ms}, 7)` | `padcts.sh trigger gemini` → เรียกแบบเดียวกันโดยไม่มีอาร์กิวเมนต์ CTS |
| 2 | `am start -n …AssistantHandoffActivity` (Activity Google handoff) | `am start -a ….action.CLASSIC_GSA_VOICE_SEARCH -p com.google.android.googlequicksearchbox` |
| 3 | `am start -a android.intent.action.ASSIST` | `am start -a android.intent.action.ASSIST` |
| 4 | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` | `am start` แอป Gemini (`com.google.android.apps.bard` หากติดตั้ง) |
| 5 | — | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` |

- `flags=7`, `omni.entry_point=1` และอินเทนต์ handoff/ค้นหาด้วยเสียง/ค้นหาทั่วไป อ้างอิงจากการสังเกตของ `JngVedere/OPD2515_CST` บน OPD2515
- **ดีปลิงก์ Lens / Search Live ปิดตัวเองบน ROM นี้** จึงตัดออกจากเส้นทางสำรองโดยตั้งใจ
- การเรียกโดยตรงรันใน `app_process` ของ root (uid 0) เพื่อเลี่ยงข้อจำกัด hidden API ของแอป (ไม่ใช่ Xposed/Zygisk) หากระบบปฏิเสธจะไปยังเส้นทางสำรองถัดไปทันที

### 2. ตัวเฝ้าดูบันทึก Breeno (ไม่บังคับ · ปิดโดยค่าเริ่มต้น)

```
su -c "sh /data/adb/padcts/padcts.sh watch"
  → logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I
```

| บันทึก | ตรวจพบ | ทำงาน |
|---|---|---|
| `ActivityManager` W `Unable to start service Intent { …ACTIVATE_SPEECH_ASSIST… } … mCallingUid=<UID SystemUI/ตัวเรียกใช้> } U=0: not found` | กดแถบ gesture ด้านล่างค้าง (ต้องปิด Breeno) | Circle to Search |
| บรรทัดเดียวกัน `mCallingUid=1000` | กดปุ่ม Home ค้าง (3 ปุ่ม) | Circle to Search (หางจากการกดปุ่มเปิดปิดค้างจะถูกละเว้นในหน้าต่าง 1 วินาที) |
| `KEYLOG_SinglePowerKeyMonitor` `PowerKey:onLongPress` | กดปุ่มเปิดปิดค้าง | Gemini |
| `KEYLOG_PhoneWindowManagerExtImpl` `PowerKey: send base.powerPress…` / `onMultiPress … count:2` | กดปุ่มเปิดปิดครั้งเดียว/สองครั้ง (ใช้ตัดซ้ำเท่านั้น) | — |
| `UserAwareMgr` I `process killed: {pkgName='com.google.android.googlequicksearchbox'…` | Google หยุดลงจากการล้างแอปล่าสุด | แสดงสถานะเท่านั้น (ไม่เรียกใช้) |

- เนื้อหาบันทึกดิบจะไม่ถูกบันทึกหรือส่งออกไปที่ใด ประมวลผลเฉพาะประเภทอีเวนต์ที่มีโครงสร้าง ปุ่ม **[ปิด]** ในการแจ้งเตือนหรือปุ่มในแอปจะล้างโปรเซส `watch.pid` ทันที
- `watch.pid` จะถือว่ากำลังทำงานหรือถูกปิดเฉพาะหลังตรวจ `/proc/<pid>/cmdline` ว่าเป็น `logcat` (หรือเชลล์ `padcts.sh watch`) เพื่อป้องกันการนำ PID กลับมาใช้ซ้ำ

### 3. สำรอง · คืนค่าต้นฉบับ

- ก่อนเปลี่ยนแปลงครั้งแรก จะบันทึก `assistant`, `voice_interaction_service`, `assist_structure_enabled`, `assist_screenshot_enabled`, `breeno_state` ลง `backup.env` (0600 รูปแบบ single-quote) เขียนผ่าน `backup.env.tmp` → `mv -f` แบบอะตอมมิก และไม่เขียนทับสำรองเดิม
- **[คืนค่าต้นฉบับ]** จะลบค่าที่เป็น `null` และคืนค่าอื่น แล้วอ่านสถานะซ้ำและลบ `backup.env` **เฉพาะเมื่อทุกค่าตรงกัน** หากคืนค่าได้บางส่วนหรือหมดเวลาจะเก็บสำรองไว้ให้ลองใหม่ได้

---

## บิลด์และทดสอบ

ต้องการเพียง Android SDK (`platforms;android-35`, `build-tools;35.0.0`) และ JDK 17 ไม่มีดีเพนเดนซี Gradle

```bash
# 1) ทดสอบ: JVM 803 รายการ + padcts.sh 80 + ตัวช่วย CI 38
sh tests/run-tests.sh

# 2) บิลด์ APK → padcts-unsigned.apk (บิลด์ helper dex และฝังเป็น assets/padcts/trigger-helper.dex)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) ลงนาม (เก็บ keystore ไว้นอกรีโป)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.3.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.2.apk
zipalign -c 4 PadCTS-0.2.2.apk
```

สคริปต์ทดสอบ UI บนอีมูเลเตอร์ (`ci/emulator-smoke.sh`) รันบน API 34 และตรวจข้อความการ์ดเป็นคู่ **เกาหลี|English** จึงผ่านทั้งภาษาเริ่มต้นของอีมูเลเตอร์ (`en-US`) และภาษาเกาหลี

---

## การเปลี่ยนแปลง (v0.2.3)

- บิลด์แพตช์: `dev.warage.padcts` v0.2.3 (versionCode 17), minSdk 28, targetSdk 35, สิทธิ์คงเดิม 3 รายการ · ไม่มีฮุก
- **ข้อความผลการแตะ STATUS ค้างเป็นภาษาเดิม**: `checkResult` เป็น `StatusCheck.Row` ที่แปลข้อความไว้แล้ว จึงเหลือเพียงข้อความนี้ที่ค้างภาษาเดิมเมื่อเปลี่ยนภาษาแล้ววาดใหม่ → `onLanguageChoice()` ประเมินรายการเดิมใหม่ด้วย `StatusCheck.evaluate(checkResult.item, status, checkEnv())`
- **การแจ้งเตือนตัวเฝ้าดูที่ทำงานอยู่และชื่อช่องค้างภาษาเดิม**: เพิ่ม `WatcherService.refreshNotification(Context)` โพสต์การแจ้งเตือนซ้ำเป็นภาษาใหม่และอัปเดตชื่อ/คำอธิบายช่อง (เรียกซ้ำด้วย id ช่องเดิมจะอัปเดตเฉพาะชื่อและคำอธิบาย) เรียกจาก `onLanguageChoice()`
- **บันทึกเหตุการณ์ตัวเฝ้าดูแปลตอนแสดง**: `KEY_LAST_EVENT` เก็บคีย์ `Lang` (`watch_event_bar` / `watch_event_home` / `watch_event_power` / `watch_event_google_died`) และเนื้อหาการแจ้งเตือนกับคำอธิบาย `บันทึกตัวเฝ้าดู: …` แปลด้วย `Lang.t()` ข้อความที่เวอร์ชันเก่าบันทึกไว้จะแสดงตามเดิม
- **ป้ายไทล์การตั้งค่าด่วนตามภาษาแอป**: เพิ่ม `tile_label_cts` และ `tile_label_gemini` ใน `Lang`; `BaseLaunchTile.onStartListening()` เรียก `tile.setLabel(Lang.t(labelKey()))` บน API 29+ (API 28 ใช้ป้ายจากทรัพยากรเหมือนเดิม)
- ทดสอบ: JVM 803 → **815 รายการ**, `padcts.sh` 80, ตัวช่วย CI 38

## การเปลี่ยนแปลง (v0.2.2)

- **บิลด์รองรับ 6 ภาษา**: `dev.warage.padcts` v0.2.2 (versionCode 16), minSdk 28, targetSdk 35, สิทธิ์คงเดิม 3 รายการ · ไม่มีฮุก
- **`Lang.java` แบบ Java ล้วน**: ตารางแปล `ko`/`en`/`zh`/`ja`/`ru`/`th` (300 กว่าคีย์) พร้อมการตรวจอัตโนมัติและลำดับความสำคัญของการเลือกเอง หากไม่มีค่าที่บันทึกหรือเป็น `system` จะตามภาษาของอุปกรณ์ (`ko`/`en`/`zh` รวม `zh-CN`·`zh-TW`/`ja`/`ru`/`th`) และ**ภาษาอื่นทั้งหมด (`fr`, `de`, `es`, `vi`, `ar` …) จะถอยเป็น English** `Languages.java` อ่าน `ui` SharedPreferences (`lang`) และภาษาของอุปกรณ์
- **การ์ด `LANGUAGE · 언어`**: `อัตโนมัติ (ภาษาของอุปกรณ์)` + `한국어`/`English`/`中文`/`日本語`/`Русский`/`ไทย` แสดงด้วยชื่อภาษาของตนเอง แตะเพื่อบันทึกและ `render()` ทันที (ไม่สร้าง Activity ใหม่) พร้อมตัวกัน `busy`/`triggering`/`watchBusy`
- **แปลข้อความ UI ทั้งหมด**: MainActivity, StatusCheck, TriggerPlan/TriggerRunner, IconChoice/LauncherIcons, CtsRepository/RootRunner/RecentAppsHider, การแจ้งเตือน/ปุ่ม ปิด ของ WatcherService, คำบรรยายไทล์/ทอสต์, คำอธิบายการช่วยการเข้าถึง คีย์ที่ขาด 0 · ข้อความว่าง 0
- **ทรัพยากรป้ายไทล์**: ค่าเริ่มต้น `res/values/strings.xml` เป็นภาษาอังกฤษ และเพิ่มคำแปลป้ายไทล์และชื่อช่องใน `values-ko`/`values-zh`/`values-ja`/`values-ru`/`values-th`
- **เอกสาร GitHub**: แถบภาษาในส่วนบนของ README เกาหลี + เอกสารแปลอังกฤษ จีน ญี่ปุ่น รัสเซีย ไทย
- ทดสอบ: JVM 693 → **803 รายการ**, `padcts.sh` 80, ตัวช่วย CI 38 สคริปต์ทดสอบอีมูเลเตอร์จับข้อความเกาหลีหรืออังกฤษได้ทั้งคู่ และตรวจการ์ด `LANGUAGE` กับชื่อภาษา 6 แบบ

### ยังไม่ได้ตรวจสอบ

- **ยังไม่ยืนยันพฤติกรรมบนอุปกรณ์จริง**: การเปลี่ยนภาษาทันทีจากการ์ด `LANGUAGE`, ภาษาของข้อความการแจ้งเตือน/ไทล์ และการคงงานที่กำลังทำระหว่างเปลี่ยนภาษา ล้วนต้องตรวจสอบบน OPD2515
- **การเปลี่ยนภาษาบนอุปกรณ์จริง**: ต้องตรวจสอบบน OPD2515 · ColorOS 17 ว่าหลังแตะการ์ด `LANGUAGE` แล้ว ข้อความผลการแตะ STATUS การแจ้งเตือนตัวเฝ้าดูที่ค้างอยู่ ชื่อช่อง และป้ายไทล์เปลี่ยนเป็นภาษาใหม่ทันทีหรือไม่ และการโพสต์การแจ้งเตือนซ้ำยังคงเป็นการแจ้งเตือนบริการ foreground หรือไม่ (API 28 ไม่มี `Tile.setLabel` ป้ายไทล์จึงตามทรัพยากรภาษาของอุปกรณ์)
- **สโมก UI บนอีมูเลเตอร์**: สภาพแวดล้อมนี้ไม่มี `/dev/kvm` จึงรันในเครื่องไม่ได้ (ตรวจเฉพาะสคริปต์และข้อความ) CI API 34 รองรับทั้งภาษาเกาหลีและอังกฤษ

---

## สัญญาอนุญาต

GPL-3.0-only ดูประกาศบุคคลที่สามที่ [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)
ระบบดีไซน์ UI ได้แรงบันดาลใจจาก [`wolfdate25/ember`](https://github.com/wolfdate25/ember) ข้อมูลทริกเกอร์และบันทึกจาก [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)
