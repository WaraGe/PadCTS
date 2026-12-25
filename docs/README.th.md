# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | **ไทย**

<img src="icon.png" width="108" align="right" alt="ไอคอน PadCTS" style="border-radius:24px;">

แอป Android น้ำหนักเบาที่เรียก **Circle to Search และ Gemini บน OPPO Pad Mini (OPD2515 · ColorOS 17) ด้วย root ชั่วคราว (`su`) เท่านั้น**

- **ไม่มี Xposed, Vector, Zygisk หรือฮุกตัวเรียกใช้** — ฮุกใน `system_server` (Vector/Zygisk) ทำให้แท็บเล็ตนี้เกิด crash `oplus.fg` `DeadObjectException` และรีบูตแบบซอฟต์รีบูต PadCTS ตัดโค้ดกลุ่มนั้นออกทั้งหมด
- **สิทธิ์น้อยที่สุด · 0 ฮุก** — ขอสิทธิ์ทั้งหมด 5 รายการ: สำหรับตัวเฝ้าดูบันทึก Breeno (ไม่บังคับ) 3 รายการ (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + สำหรับอัปเดตในแอป 2 รายการ (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) ไม่มี `READ_LOGS`, `WRITE_SECURE_SETTINGS`, ที่เก็บภายนอก หรือสิทธิ์การเข้าถึง root ใช้เพียงรันคำสั่ง `su -c`
- **ไทล์การตั้งค่าด่วน 2 แบบ** — `Circle to Search (CTS)` และ `Gemini` แตะแล้วแผงจะยุบก่อนแล้วจึงเรียกใช้
- **ตั้งค่าคลิกเดียวและคืนค่าต้นฉบับ** — ตั้ง Google เป็นผู้ช่วยเริ่มต้น เปิด/ปิดการอ่านหน้าจอ (Assistant can see the screen) ปิด/เปิด Breeno ตรวจ HeyTap App Market แบบอ่านอย่างเดียว ค่าเดิมจะถูกสำรองไว้ที่ `/data/adb/padcts/backup.env` ก่อนเปลี่ยนครั้งแรก
- **ตัวเฝ้าดูบันทึก Breeno (ไม่บังคับ ปิดโดยค่าเริ่มต้น)** — อ่าน `logcat -b system` ผ่าน `su` เพื่อตรวจจับการกดแถบด้านล่างค้าง (ต้องปิด Breeno) และการกดปุ่มเปิดปิดค้าง แล้วเรียก CTS / Gemini ขณะเปิดตัวเฝ้าดู **ตัวช่วยอุ่นเครื่องที่ทำงานอยู่** จะผูก `IVoiceInteractionManagerService` ไว้ล่วงหน้า
- **สวิตช์ซ่อนจากแอปล่าสุด (ปิดโดยค่าเริ่มต้น)** — ซ่อนเฉพาะงานของหน้านี้ ไม่ต้องใช้ root หรือฮุก
- **ไอคอนแอป 5 แบบ (v0.2.1)** — Amber, Indigo, Aurora, Titanium, Violet ผ่าน `<activity-alias>` และ `DONT_KILL_APP`
- **6 ภาษา (v0.2.2)** — 한국어 · English · 中文 · 日本語 · Русский · ไทย ตามภาษาของอุปกรณ์อัตโนมัติ (`zh-CN`/`zh-TW` → จีน) ภาษาอื่นใช้ English
- **รายการตรวจ STATUS แบบแตะได้ (v0.2)** — ป้าย `N/7 พร้อม`, 9 รายการแตะเพื่อตรวจซ้ำพร้อมคำแนะนำวิธีแก้
- **คู่มือละเอียดในแอป + สคริปต์ ADB คลิกเดียว (v0.2.9)** — การ์ด GUIDE มีภาพรวม ข้อแตกต่างจาก Ember ปุ่มลิงก์ 10 ปุ่ม คู่มือ 6 ขั้น FAQ และคำสั่ง PowerShell/CMD บน PC (ADB) พร้อมปุ่มคัดลอก `tools/setup-windows.ps1` จะติดตั้ง ADB (หากไม่มี) และ APK ที่ต้องใช้ ตรวจแอป Google เสนอการตั้งค่า ADB ปลอดภัยหลังยืนยัน และแสดงตารางสรุป PASS/FAIL/SKIP/UNKNOWN

- **Liquid Glass UI + 3 แท็บ (v1.0.0)** — พื้นผิวกระจกโปร่งแสงสร้างด้วย Android API ล้วน (`LiquidGlassDrawable.java`: ไฮไลต์เชียร์บน→ล่าง, ขอบไล่สีแบบสเปกคูลาร์ 1dp, เงาถ่ายนอกนุ่ม, ตัวชี้เลือกเลื่อน 200ms, ไม่มีการจัดสรรหน่วยความจำใน `onDraw`, ทางสำรองปลอดภัย API 28–35) แถบนำทางแคปซูลลอยด้านล่างแบ่งเป็น **หน้าแรก (สถานะ · ใช้งาน) / ตั้งค่า / คู่มือ** และหน้าจอเลื่อนพ้นแถบ
- **อัปเดตในแอป (v1.0.0)** — ตรวจรีลีสล่าสุดบน GitHub วันละ 1 ครั้งแบบเงียบ ๆ และแสดงป๊อปอัป Liquid Glass (`[ภายหลัง]` / `[อัปเดต]`) เมื่อมีเวอร์ชันใหม่ ดาวน์โหลด APK และ SHA-256 (ฟิลด์ `digest` ของ API หรือไฟล์ `.sha256`) **ตรวจแฮชก่อนบันทึก**ลง `cache/updates/` ส่วนตัวของแอป หากไม่มีสิทธิ์จะพาไปที่ `การตั้งค่า → ติดตั้งแอปที่ไม่รู้จัก` แล้วเปิดหน้าจอติดตั้งด้วย `ACTION_VIEW` เมื่ออนุญาต `UpdateProvider` แบบไม่ส่งออกให้บริการเฉพาะ `cache/updates/PadCTS-*.apk` แบบอ่านอย่างเดียว
- **กู้คืนการเฝ้าดู · เบลอพื้นหลังและซ่อนอัตโนมัติของแถบล่าง (v1.1)** — หากการเฝ้าดูล็อก Breeno ขาดอย่างไม่คาดคิด จะลองใหม่อัตโนมัติสูงสุด 5 ครั้งโดยเว้นระยะ 1 วินาที→16 วินาที และเมื่อเปิดหน้าจอจะเลื่อนการลองที่รออยู่ให้เร็วขึ้น (การเฝ้าดูที่ผู้ใช้ปิดเองจะไม่เปิดกลับเอง) ด้านหลังแถบแคปซูลล่างมีการเบลอจริง (API 31+) และจะซ่อนเมื่อเลื่อนลง ปรากฏอีกครั้งเมื่อเลื่อนขึ้น v1.1 ลงนามด้วยคีย์เดิมเช่นเดียวกับ v1.0.0 · v0.3.x: v1.0.0 อัปเดตทับได้ ส่วน v1.0 ที่ใช้คีย์ใหม่ต้องถอนการติดตั้งก่อน
เวอร์ชัน: **v1.1 (กู้คืนคีย์ลงนามแล้ว)** (คีย์ลงนามเดิมเช่นเดียวกับ v1.0.0 · v0.3.x · ยืนยันบน OPD2515 · ColorOS 17 จริงแล้ว · Liquid Glass UI + 3 แท็บ · อัปเดตในแอป (ป๊อปอัป·ตรวจ SHA-256·ติดตั้ง) · รวมการปรับปรุงของ v1.0)

---

## ต่างจาก Ember หรือ OPD2515_CST อย่างไร?

| | **PadCTS (แอปนี้)** | Ember (+ Zygisk Next · Vector) | OPD2515_CST (ไม่ต้อง root) |
|---|---|---|---|
| ต้องใช้ root ชั่วคราว | ✅ Shark-en + KernelSU v3.3.1 | ✅ Shark-en + KernelSU v3.3.1 | ❌ ไม่ต้อง |
| ฮุก system_server / ตัวเรียกใช้ | **❌ ไม่มี (0 ฮุก)** | ✅ Zygisk Next · Vector · ฮุกตัวเรียกใช้ Ember | ❌ ไม่มี (การดีบักไร้สาย + การเข้าถึง) |
| กดแถบด้านล่างค้าง | ตรวจจับจากบันทึก Breeno (ต้องปิด Breeno) | ฮุกตัวเรียกใช้ดักโดยตรง | บริการการเข้าถึง |
| กดปุ่มเปิดปิดค้าง | ตรวจจับจากบันทึกปุ่มเปิดปิด | ฮุกตัวเรียกใช้ | บริการการเข้าถึง |
| ความเสี่ยง crash | ต่ำ (ใช้ `su` เท่านั้น 0 ฮุก) | บนแท็บเล็ตนี้ทำให้ system_server DeadObjectException รีบูตแบบซอฟต์ | ต่ำ |
| การเรียก CTS / Gemini | `su` → เรียก showSessionFromSession โดยตรง + ตัวช่วยอุ่นเครื่องที่ทำงานอยู่ | ฮุก + Vector | การดีบักไร้สาย + การเข้าถึง |
| สิทธิ์ที่ใช้ | 5 (เฝ้าดู 3 + อัปเดต `INTERNET`·`REQUEST_INSTALL_PACKAGES`) · 0 ฮุก | หลายอย่าง + โมดูล | การเข้าถึง การแจ้งเตือน ฯลฯ |

> Ember ใส่ Zygisk Next · Vector · ฮุกตัวเรียกใช้ Ember ลงใน `system_server` และตัวเรียกใช้เพื่อดักการกดแถบด้านล่างค้าง แต่บนแท็บเล็ตนี้วิธีนั้นทำให้เกิด `system_server DeadObjectException (oplus.fg)` และรีบูตแบบซอฟต์รีบูต **PadCTS ตัดโค้ดกลุ่มนั้นออกทั้งหมด แล้วใช้ `su` (KernelSU) กับการตรวจจับบันทึก Breeno/ปุ่มเปิดปิดอย่างปลอดภัยเพื่อเรียก CTS และ Gemini โดยตรง** จึงลดความกังวลเรื่องฮุกตัวเรียกใช้พังได้มาก
>
> **ไม่ต้องใช้ Zygisk Next · Vector · Ember ฮุกเลย** ข้ามขั้นตอนเหล่านั้นในคู่มือ DCInside ต้นฉบับสำหรับ PadCTS ได้

---

## สิ่งที่ต้องเตรียม (ลิงก์ทางการ)

| รายการ | จำเป็น | ดาวน์โหลด / ลิงก์ | หมายเหตุ |
|---|---|---|---|
| แอป Google | ✅ | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) | ติดตั้งและลงชื่อเข้าใช้ CTS และ Gemini ถูกเรียกผ่านแอปนี้ |
| Shizuku | ✅ | [GitHub ล่าสุด](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) | Shark-en ต้องใช้ตอนทำ root |
| KernelSU | ✅ | [v3.3.1 ล็อกเวอร์ชัน](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ⚠️ **อย่าอัปเดตเป็น v3.3.2 ขึ้นไป** (LKM เคอร์เนลไม่ตรงอาจทำให้ Soft Reboot ใช้ไม่ได้) |
| Shark-en (root ชั่วคราว) | ✅ | [v2.6.1 ล็อก](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | เวอร์ชันที่ยืนยันในคู่มือ DCInside: **v2.6.1 (ล็อกเวอร์ชัน)** — v2.6.10 ติดตอนติดตั้งบนแท็บเล็ต |
| PadCTS | ✅ | [รีลิสต์ล่าสุด](https://github.com/WaraGe/PadCTS/releases/latest) | แอปนี้ |
| PadFont (แอปคู่หู) | ไม่บังคับ | [ล่าสุด](https://github.com/WaraGe/PadFont/releases/latest) | เมื่อต้องการเปลี่ยนฟอนต์ระบบ |
| OPD2515_CST | ไม่บังคับ | [GitHub](https://github.com/JngVedere/OPD2515_CST) | ทางเลือกที่ไม่ต้อง root |
| คู่มือต้นฉบับ | — | [คู่มือ DCInside](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) | OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB | เมื่อใช้ PC | [platform-tools ทางการของ Google](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) | สคริปต์คลิกเดียวจะดาวน์โหลดให้เอง |

---

## เคล็ดลับจำเป็นที่ยืนยันบนเครื่องจริง (OPD2515 · ColorOS 17)

> บนเครื่อง OPD2515 · ColorOS 17 จริง ยืนยันแล้วว่าทั้ง **การกดปุ่มเปิดปิดค้าง (Gemini)** และ **การกดแถบด้านล่างค้าง (Circle to Search)** ทำงานสำเร็จ

1. **กู้คืน Breeno (`com.heytap.speechassist`) เมื่อขึ้น "ไม่มี (ถูกลบ)"** — หาก Breeno ถูกลบจนการตรวจแถบด้านล่างไม่ทำงาน ให้รันสองคำสั่งนี้ตามลำดับบน PC คำสั่งแรกกู้แอปในระบบ คำสั่งที่สองเพียงปิดใช้งาน (ห้ามลบ)

   ```sh
   adb shell cmd package install-existing com.heytap.speechassist
   adb shell pm disable-user --user 0 com.heytap.speechassist
   ```

2. **หากแถบด้านล่างไม่ตอบสนอง ให้เปิดการตั้งค่าแถบแนะนำท่าทาง** — **การตั้งค่าแท็บเล็ต → ระบบนำทาง → ท่าทาง → "กดแถบแนะนำท่าทางค้างเพื่อเปิด Breeno"** หากปิดอยู่ แม้ Breeno ถูกปิดใช้งาน (`disabled-user`) ก็จะไม่มีบันทึก

---

## ติดตั้งใน 1 นาที: ADB คลิกเดียวบน PC (Windows)

เชื่อมต่อแท็บเล็ตกับ PC **ผ่าน USB** เปิด **การดีบัก USB** แล้วรันคำสั่งหนึ่งบรรทัดด้านล่าง

**PowerShell 5.1+ (แนะนำ)**

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

**พรอมต์คำสั่ง Windows (CMD)**

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

สิ่งที่สคริปต์ทำ:

1. หากไม่มี `adb` จะดาวน์โหลด `platform-tools-latest-windows.zip` ทางการของ Google และแตกไฟล์ไปที่ `%LOCALAPPDATA%\PadTools\platform-tools`
2. รออุปกรณ์ด้วย `adb devices` หากเป็น `unauthorized` จะแนะนำหน้าต่าง [อนุญาตการดีบัก USB] บนแท็บเล็ต
3. ตรวจสอบ **แอป Google** (`com.google.android.googlequicksearchbox`) หากไม่มีจะเปิด Play Store บนแท็บเล็ต (`market://details?id=…`) ให้อัตโนมัติและรอการติดตั้ง
4. ใช้ GitHub REST API ดาวน์โหลดและ `adb install -r` **KernelSU v3.3.1** (แท็กที่ล็อก), **Shizuku ล่าสุด**, **Shark-en v2.6.1** (แท็กที่ล็อก), **PadCTS ล่าสุด** (รวมพรีรีลิสต์ผ่าน `/releases?per_page=10`) ก่อนติดตั้งจะแสดงข้อความ 1 บรรทัดให้กดผ่านคำเตือนความปลอดภัยของ ColorOS หรือการยืนยันแบบเลื่อนบนหน้าจอแท็บเล็ต ใส่ `-InstallPadFont` เพื่อติดตั้ง PadFont ด้วย
5. **การตั้งค่า ADB แบบเลือกได้** (ถาม Y/N): บทบาทผู้ช่วย Google (`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`) + การอ่านหน้าจอ (`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **ปิดใช้งาน Breeno** (`pm disable-user --user 0 com.heytap.speechassist` — ไม่ถอนการติดตั้ง ทำเฉพาะเมื่อต้องการ), สิทธิ์**การแจ้งเตือน** (`POST_NOTIFICATIONS`) และ**ไวต์ลิสต์แบตเตอรี่** (`deviceidle whitelist`) ของ PadCTS สคริปต์ไม่เปลี่ยนการปรับแต่งระดับระบบของ ColorOS (`safecenter_system_optimization`)
6. แสดง**ตารางสรุป PASS / FAIL / SKIP / UNKNOWN**: `ADB · การเชื่อมต่ออุปกรณ์ · แอป Google · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · บทบาทผู้ช่วย Google · ปิดใช้งาน Breeno · การแจ้งเตือน / แบตเตอรี่`
7. ลบโฟลเดอร์ชั่วคราวและแสดง **4 ขั้นตอนที่ต้องแตะบนแท็บเล็ตเอง**

**ภาษาที่แสดง**: ตรวจภาษาของ PC (`(Get-UICulture).TwoLetterISOLanguageName`) โดยอัตโนมัติและแสดงเป็น **한국어 · English · 中文 · 日本語 · Русский · ไทย** (ภาษาอื่นใช้ English) หากต้องการล็อกภาษา:

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang th
```

**ตัวเลือก**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant` (ข้ามคำถามแรกเข้าสู่การตั้งค่าแบบเลือกได้) · `-SkipConfigure` · `-Yes` · `-DryRun` (แสดงแผนโดยไม่ดาวน์โหลดหรือติดตั้ง)

> ⚠️ **ด้วยความปลอดภัยของ Android หน้าต่างอนุญาตการดีบัก USB การเริ่ม Shizuku การกด [One-click root] ใน Shark-en และการอนุญาตซูเปอร์ยูสเซอร์ของ KernelSU ต้องแตะบนแท็บเล็ตเอง** สคริปต์ช่วยอัตโนมัติเพียงการติดตั้งแอปและการตั้งค่า ADB ปลอดภัยที่คุณยืนยัน
> หากพบลายเซ็นขัดกัน (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) ให้ถอนการติดตั้งแอปเดิม (`adb uninstall <แพ็กเกจ>`) แล้วรันใหม่ ข้อมูลของแอปนั้นจะถูกลบ

### สคริปต์ Unix (macOS/Linux) แบบง่าย

`tools/setup-unix.sh` (ต้องมี curl, unzip, python3) ทำงานลำดับเดียวกันจากเทอร์มินัล: `bash tools/setup-unix.sh --lang th`

---

## ติดตั้งเอง — ทำตามทีละขั้นบนแท็บเล็ต

> มือใหม่ก็ทำตามลำดับได้ เนื้อหาเดียวกันอยู่ในการ์ด **GUIDE · คู่มือละเอียดสำหรับมือใหม่** ในแอป และปุ่มลิงก์จะเปิดหน้าทางการในเบราว์เซอร์

### ขั้นที่ 1 · เตรียมพร้อม
การตั้งค่า → เกี่ยวกับแท็บเล็ต → แตะหมายเลขบิลด์ 7 ครั้งเพื่อเปิดตัวเลือกนักพัฒนา จากนั้นเปิดการดีบัก USB (หรือการดีบักไร้สาย) ติดตั้งแอป Google และลงชื่อเข้าใช้

### ขั้นที่ 2 · ติดตั้งแอป
ติดตั้ง Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 และ PadCTS หากหน้าจอแท็บเล็ตแสดงคำเตือนความปลอดภัยของ ColorOS หรือการยืนยันแบบเลื่อน ให้กดผ่านบนหน้าจอได้เลย **ไม่ต้องติดตั้ง Zygisk Next · Vector · Ember**

### ขั้นที่ 3 · root ชั่วคราว (Shark-en → KernelSU)
เปิด Shizuku ตรวจใน Shark-en ว่าเชื่อมต่อ Shizuku (authorized) แล้วเลือก Root manager เป็น KernelSU และแตะ **[One-click root]** เมื่อบันทึกขึ้น `DONE` และตัวจัดการ KernelSU ใช้งานได้ก็เสร็จ หากล้มเหลว **อย่ากดซ้ำในการบูตเดียวกัน** ให้รีบูตแล้วลองใหม่อีกครั้งเดียว

### ขั้นที่ 4 · อนุญาต PadCTS เป็นซูเปอร์ยูสเซอร์
อนุญาต PadCTS ในแท็บ **[ซูเปอร์ยูสเซอร์]** ของตัวจัดการ KernelSU เมื่อการ์ด STATUS ของ PadCTS แสดง `root ชั่วคราว (su)` เป็น**อนุญาตแล้ว** ก็พร้อมใช้งาน

### ขั้นที่ 5 · ตั้งค่าและทดสอบ PadCTS
ใน SETUP กด **[ตั้ง Google เป็นผู้ช่วยเริ่มต้น]** และ **[เปิดการอ่านหน้าจอ]** แล้วอนุญาตการแจ้งเตือน หากจะใช้การกดแถบด้านล่างและปุ่มเปิดปิดค้าง ให้กด **[ปิดใช้งาน Breeno]** แล้วเปิด **ตัวเฝ้าดูบันทึก Breeno** ใน TRIGGERS (ไม่บังคับ) ทดสอบด้วย **[ทดสอบ Circle to Search]**, **[ทดสอบ Gemini]** และไทล์การตั้งค่าด่วน ('Circle to Search (CTS)', 'Gemini')

### ขั้นที่ 6 · หลังรีบูตเต็มรูปแบบ
root ชั่วคราวจะหลุดเมื่อรีบูตเต็มรูปแบบ แอปและการตั้งค่ายังอยู่ครบ เพียงทำ root ชั่วคราวด้วย Shark-en อีกครั้งและอนุญาต PadCTS ใน KernelSU ก็ใช้ต่อได้ทันที เมื่อเปลี่ยนการตั้งค่าให้ใช้ **Soft Reboot** แทนการรีบูตปกติ

---

## คำถามที่พบบ่อย · ข้อควรระวัง

- **อย่าอัปเดต KernelSU เป็น v3.3.2 ขึ้นไป** ควรคง v3.3.1
- **Breeno ถูกปิดเป็นเรื่องปกติ** ห้ามลบ ให้ปิดใช้งานเท่านั้น หากขึ้น "ไม่มี (ถูกลบ)" ให้กู้คืนด้วยคำสั่งด้านบนก่อน
- **หากแถบด้านล่างไม่ตอบสนอง** ตรวจว่า **การตั้งค่า → ระบบนำทาง → ท่าทาง → "กดแถบแนะนำท่าทางค้างเพื่อเปิด Breeno"** เปิดอยู่
- **รีบูตเต็มจะปิดทั้ง root และตัวเฝ้าดู** ทำ root ใหม่ด้วย Shark-en แล้วเปิดตัวเฝ้าดูอีกครั้ง
- **ซ่อนจากแอปล่าสุด** — สวิตช์ในการ์ด RECENTS ในแท็บตั้งค่า
- **หากติดตั้งอัปเดตไม่ได้** ให้กด `[เปิดการตั้งค่า]` ในการ์ด UPDATE แล้วอนุญาต "ติดตั้งแอปที่ไม่รู้จัก" หาก SHA-256 ไม่ตรงจะหยุดและไม่เก็บไฟล์
- **ไม่ต้องการ root?** ดู [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)
- **แอปเฝ้าดูอื่น (OpdCTS ฯลฯ)** เปิดพร้อมกันอาจทำงานซ้ำ เปิดเพียงตัวเดียว
- **การเฝ้าดูและไทล์ทำงานเฉพาะเมื่อหน้าจอเปิดและปลดล็อก**
- **หากตัวเฝ้าดูหยุดในเบื้องหลัง** ตรวจการประหยัดแบตเตอรี่/เปิดอัตโนมัติ

---

## สิทธิ์ · ความปลอดภัย

- ขอสิทธิ์ทั้งหมด **5 รายการ**: ตัวเฝ้าดูบันทึก Breeno 3 รายการ (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + อัปเดตในแอป 2 รายการ (`INTERNET`, `REQUEST_INSTALL_PACKAGES`)
- **ใช้ `INTERNET` เฉพาะการตรวจสอบและดาวน์โหลดอัปเดต** ลิงก์ GUIDE ยังเปิดเบราว์เซอร์ภายนอกด้วย `Intent.ACTION_VIEW` ดาวน์โหลดเฉพาะ JSON รีลีสล่าสุดของ GitHub กับไฟล์ APK / SHA-256 ไม่มี `READ_LOGS`, `WRITE_SECURE_SETTINGS`, ที่เก็บภายนอก หรือสิทธิ์การเข้าถึง
- **บันทึกไฟล์อัปเดตหลังตรวจ SHA-256 เท่านั้น** ลงใน `cache/updates/` ส่วนตัว `UpdateProvider` แบบไม่ส่งออก (exported=false) ให้บริการเฉพาะ `cache/updates/PadCTS-*.apk` แบบอ่านอย่างเดียว หากไม่มีสิทธิ์ติดตั้งจะพาไป การตั้งค่า → ติดตั้งแอปที่ไม่รู้จัก แล้วเปิด `ACTION_VIEW`
- **ใช้ `su` เท่านั้น · 0 ฮุก** root ใช้เพียงรันคำสั่ง `su -c`
- ไม่เก็บหรือส่งบันทึกใด ๆ ออกไป ใช้เฉพาะประเภทเหตุการณ์แบบมีโครงสร้าง

---

## ใช้ร่วมกับ PadFont

แอปนี้จับคู่กับ [PadFont](https://github.com/WaraGe/PadFont/releases/latest): ฟอนต์ใช้ PadFont ส่วน Circle to Search และ Gemini ใช้ PadCTS บน `su` เดียวกัน (KernelSU v3.3.1) ใส่ `-InstallPadFont` ในสคริปต์คลิกเดียวเพื่อติดตั้ง PadFont ด้วย

---

## ข้อจำกัดตามจริง

> **หากไม่มีฮุก Vector ระบบจะบล็อกการดักการกดแถบด้านล่างค้างและปุ่มเปิดปิด ดังนั้น PadCTS จึงแทนที่ด้วยไทล์การตั้งค่าด่วน การแตะครั้งเดียว และตัวเฝ้าดูบันทึก Breeno**

- ฮุกจริงต้องใช้ Vector/Zygisk ใน `system_server` / `com.android.launcher` PadCTS ไม่ใช้วิธีนั้น
- แทนที่ด้วย 3 เส้นทางปลอดภัย: (1) ไทล์การตั้งค่าด่วน, (2) ปุ่มทดสอบในแอป, (3) ตัวเฝ้าดูบันทึกผ่าน `su`
- ✅ **ยืนยันบนเครื่อง OPD2515 · ColorOS 17 จริงแล้ว** — ทั้งการกดปุ่มเปิดปิดค้าง (Gemini) และการกดแถบด้านล่างค้าง (Circle to Search) ทำงานสำเร็จ อ้างอิง [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST)
- เคล็ดลับจำเป็น 2 ข้อสรุปไว้ในหัวข้อด้านบนและ GUIDE ในแอป

---

## โครงสร้างหน้าจอ

**แถบนำทางแคปซูล Liquid Glass ลอยด้านล่าง** สลับ 3 แท็บ (ตัวชี้เลื่อน 200ms) ด้านล่างของ ScrollView แต่ละแท็บเผื่อความสูงแถบ

| แท็บ | การ์ด | เนื้อหา |
|---|---|---|
| หน้าแรก | Header | `PadCTS` · สลับธีมมืด/สว่าง · รีเฟรชสถานะ |
| หน้าแรก | STATUS · สถานะปัจจุบัน | ป้าย `N/7 พร้อม` · แตะเพื่อตรวจซ้ำ + ผลลัพธ์ + วิธีแก้ · 9 รายการ |
| หน้าแรก | TRIGGERS · เรียกใช้แตะครั้งเดียว | ทดสอบ Circle to Search · ทดสอบ Gemini (**ms·เส้นทาง**) · คำแนะนำไทล์ · **เปิด/ปิดตัวเฝ้าดูบันทึก Breeno** |
| หน้าแรก | SETUP · ตั้งค่าคลิกเดียวและคืนค่าต้นฉบับ | ตั้ง Google เป็นผู้ช่วยเริ่มต้น · เปิด/ปิดการอ่านหน้าจอ · เปิดแอป Google · **ปิด/เปิด Breeno** · คืนค่าต้นฉบับ |
| ตั้งค่า | THEME · ธีม | มืด / สว่าง (มีผลทันที) |
| ตั้งค่า | LANGUAGE · ภาษา | อัตโนมัติ (ภาษาอุปกรณ์) · 한국어 · English · 中文 · 日本語 · Русский · ไทย |
| ตั้งค่า | ICON · ไอคอนแอป | ตัวอย่าง 5 แบบ (Amber·Indigo·Aurora·Titanium·Violet) |
| ตั้งค่า | RECENTS · ซ่อนจากแอปล่าสุด | สวิตช์ซ่อนจากแอปล่าสุด (ค่าเริ่มต้นปิด) |
| ตั้งค่า | UPDATE · อัปเดตแอป | `[ตรวจสอบอัปเดต]` · ตรวจอัตโนมัติวันละ 1 ครั้ง · เวลาตรวจล่าสุด · ป๊อปอัปเวอร์ชันใหม่ (`[ภายหลัง]`/`[อัปเดต]`) · ตรวจ SHA-256 · เปิดหน้าจอติดตั้ง |
| คู่มือ | GUIDE | คู่มือละเอียดสำหรับมือใหม่ · **เคล็ดลับจำเป็น 2 ข้อ** · ลิงก์ 10 ปุ่ม · 6 ขั้น · FAQ 8 ข้อ · คำสั่ง PowerShell/CMD (ADB) + คัดลอก · ข้อจำกัดตามจริง |

---

## วิธีการทำงาน

```
/data/adb/padcts/                    ← เฉพาะ PadCTS
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status (ติดตั้งจาก assets ของ APK)
  trigger-helper.dex                 ← ตัวช่วยเรียกโดยตรงที่รันด้วย su + app_process (ครั้งเดียว + โพรโทคอลดีมอน)
  backup.env                         ← ค่าเดิมที่บันทึกก่อนเปลี่ยนครั้งแรก (0600)
  watch.pid                          ← PID ของตัวเฝ้าดูบันทึก
  warm.pid                           ← PID ของตัวช่วยอุ่นเครื่องที่ทำงานอยู่ (เชื่อถือ/ปิดเฉพาะหลังตรวจ cmdline)
```

- **เส้นทางเร็ว (v0.1.12)**: ขณะเปิดตัวเฝ้าดู ตัวช่วยที่ทำงานอยู่ได้ผูก binder `IVoiceInteractionManagerService` ไว้แล้ว เขียนหนึ่งบรรทัด (`gemini`/`cts`) ลงไปป์ก็เรียก `showSessionFromSession` ได้ทันที หากไม่มีตัวช่วยหรือไม่ตอบสนอง จะรีสตาร์ทหนึ่งครั้งแล้วลองใหม่ จากนั้นจึงใช้เส้นทางครั้งเดียว `padcts.sh trigger` → `am start`
- ข้อมูลการเรียกโดยตรง (`flags=7`, `omni.entry_point=1`, อินเทนต์ handoff/ค้นหาด้วยเสียง/ค้นหาทั่วไป) อ้างอิงจากการสังเกต OPD2515 ของ `JngVedere/OPD2515_CST` ดีปลิงก์ Lens / Search Live ปิดตัวเองบน ROM นี้จึงตัดออก
- **สำรอง · คืนค่าต้นฉบับ**: ก่อนเปลี่ยนครั้งแรกจะบันทึกค่าเดิมลง `backup.env` (0600 แทนที่แบบอะตอมด้วย `.tmp` → `mv -f`) `[คืนค่าต้นฉบับ]` จะอ่านสถานะใหม่และลบ `backup.env` เฉพาะเมื่อทุกค่าตรงกัน หากคืนค่าได้บางส่วนจะเก็บสำรองไว้ให้ลองใหม่

---

## บิลด์และทดสอบ

ใช้เพียง Android SDK (`platforms;android-35`, `build-tools;35.0.0`) และ JDK 17 ไม่มีดีเพนเดนซี Gradle

```bash
# 1) ทดสอบ: JVM (AppUpdater, Liquid Glass, 6 ภาษา) + padcts.sh + ตัวช่วย CI + ตรวจสคริปต์ + setup-unix flow
sh tests/run-tests.sh

# 2) บิลด์ APK → padcts-unsigned.apk
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) ลงนาม (เก็บคีย์สโตร์นอกรีโป)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-1.0.0.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-1.0.0.apk
zipalign -c 4 PadCTS-1.0.0.apk
```

สโมกเทสต์ UI บนอีมูเลเตอร์ (`ci/emulator-smoke.sh`) รันบน API 34 ไล่แท็บหน้าแรก ตั้งค่า คู่มือ และตรวจข้อความการ์ดเป็นคู่ **เกาหลี|อังกฤษ**

---

## การเปลี่ยนแปลง (v1.1)

- **กู้คืนคีย์ลงนาม** — v1.1 สร้างและลงนามใหม่ด้วยคีย์รีลีส PadCTS เดิม (ใบรับรอง SHA-256 `baebebd3…66fdff`, CN=PadCTS Release) เหมือน v1.0.0 และ v0.3.x ผู้ใช้ v1.0.0 อัปเดตทับได้ (อัปเดตในแอปหรือ `adb install -r`) ผู้ที่ติดตั้ง v1.0 ที่ใช้คีย์ใหม่ (2026-12-25 01:05 KST) ต้องถอนการติดตั้งแอปก่อน ข้อมูลในแอปจะถูกล้าง
- **รวมการปรับปรุงของ v1.0** — การเฝ้าดูล็อก Breeno ลองใหม่อัตโนมัติสูงสุด 5 ครั้ง (1 วินาที→16 วินาที) และเมื่อเปิดหน้าจอจะเลื่อนการลองที่รออยู่ให้เร็วขึ้น บริการเฝ้าดูกู้คืนด้วย `START_STICKY` และการตรวจจำนวนการบูต (`watch_boot`) และเมื่อเปิดแอปอีกครั้งจะเริ่มการเฝ้าดูที่เปิดไว้ให้อัตโนมัติ เบลอพื้นหลังแถบล่าง (API 31+ `RenderEffect`) และซ่อนอัตโนมัติเมื่อเลื่อน จัดชุดสีมืด/สว่างให้เรียบร้อย
- ไฟล์: `PadCTS-1.1.apk` + `PadCTS-1.1.apk.sha256` · versionName `1.1` · versionCode `31`

## การเปลี่ยนแปลง (v1.0.0)

- **🎉 PadCTS v1.0.0 ทางการ** — บนเครื่อง OPD2515 · ColorOS 17 จริง ยืนยันทั้งการกดปุ่มเปิดปิดค้าง (Gemini) และการกดแถบด้านล่างค้าง (Circle to Search) ทำงานสำเร็จ
- **Liquid Glass UI + 3 แท็บ** — แถบนำทางแคปซูลลอยด้านล่าง (**หน้าแรก · ตั้งค่า · คู่มือ**), ตัวชี้เลื่อน 200ms, เชียร์ · ขอบไล่สี 1dp · เงานุ่ม (`LiquidGlassDrawable.java`, ไม่มีการจัดสรรใน `onDraw`, ทางสำรองปลอดภัย API 28–35) การ์ดและป๊อปอัปอัปเดตใช้พื้นผิวเดียวกัน รักษาการทำงานเดิม 100%
- **อัปเดตในแอป** — ตรวจรีลีสล่าสุด GitHub วันละ 1 ครั้งแบบเงียบ ๆ → ป๊อปอัป Liquid Glass (`[ภายหลัง]`/`[อัปเดต]`) → ตรวจ APK + SHA-256 (ฟิลด์ `digest` หรือ `.sha256`) → `UpdateProvider` แบบไม่ส่งออก → หน้าจอติดตั้ง (`ACTION_VIEW`)
- **อัปเดตสิทธิ์เป็น 5 รายการ** — เฝ้าดู 3 (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + อัปเดต 2 (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) · ไม่มี `READ_LOGS` · ไม่มี `WRITE_SECURE_SETTINGS` · ไม่มีที่เก็บภายนอก · 0 ฮุก
- **เคล็ดลับจำเป็น 2 ข้อจากเครื่องจริง** — คำสั่งกู้คืน Breeno (`adb shell cmd package install-existing com.heytap.speechassist` → `adb shell pm disable-user --user 0 com.heytap.speechassist`) และ **การตั้งค่า → ระบบนำทาง → ท่าทาง → "กดแถบแนะนำท่าทางค้างเพื่อเปิด Breeno" เปิด**
- **จัดระเบียบเอกสาร** — ประวัติยาว ๆ (`v0.1.0` ~ `v0.3.3`) แยกไปที่ [`CHANGELOG.md`](../CHANGELOG.md)
- ไฟล์: `PadCTS-1.0.0.apk` + `PadCTS-1.0.0.apk.sha256` · versionName `1.0.0` · versionCode `29`

## สัญญาอนุญาต

GPL-3.0-only ดูประกาศบุคคลที่สามได้ที่ [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)
ระบบออกแบบ UI ได้แรงบันดาลใจจาก [`wolfdate25/ember`](https://github.com/wolfdate25/ember) และข้อเท็จจริงเรื่องทริกเกอร์/บันทึกมาจาก [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (สคริปต์ `scripts/adb_setup.ps1` ของที่นั้นเป็นแรงบันดาลใจให้การตั้งค่า ADB แบบเลือกได้และตารางสรุป)
