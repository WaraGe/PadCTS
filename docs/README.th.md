# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | **ไทย**

<img src="icon.png" width="108" align="right" alt="ไอคอน PadCTS" style="border-radius:24px;">

แอป Android น้ำหนักเบาที่เรียก **Circle to Search และ Gemini บน OPPO Pad Mini (OPD2515 · ColorOS 17) ด้วย root ชั่วคราว (`su`) เท่านั้น**

- **ไม่มี Xposed, Vector, Zygisk หรือฮุกตัวเรียกใช้** — ฮุกใน `system_server` (Vector/Zygisk) ทำให้แท็บเล็ตนี้เกิด crash `oplus.fg` `DeadObjectException` และรีบูตแบบซอฟต์รีบูต PadCTS ตัดโค้ดกลุ่มนั้นออกทั้งหมด
- **สิทธิ์น้อยที่สุด** — ไม่มี `INTERNET`, `READ_LOGS`, `WRITE_SECURE_SETTINGS` หรือสิทธิ์การเข้าถึง ขอเพียง 3 สิทธิ์สำหรับตัวเฝ้าดูบันทึก Breeno (ไม่บังคับ): `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS` และใช้ root เฉพาะสั่ง `su -c` เท่านั้น
- **ไทล์การตั้งค่าด่วน 2 แบบ** — `Circle to Search (CTS)` และ `Gemini` แตะแล้วแผงจะยุบก่อนแล้วจึงเรียกใช้
- **ตั้งค่าคลิกเดียวและคืนค่าต้นฉบับ** — ตั้ง Google เป็นผู้ช่วยเริ่มต้น เปิด/ปิดการอ่านหน้าจอ (Assistant can see the screen) ปิด/เปิด Breeno ตรวจ HeyTap App Market แบบอ่านอย่างเดียว ค่าเดิมจะถูกสำรองไว้ที่ `/data/adb/padcts/backup.env` ก่อนเปลี่ยนครั้งแรก
- **ตัวเฝ้าดูบันทึก Breeno (ไม่บังคับ ปิดโดยค่าเริ่มต้น)** — อ่าน `logcat -b system` ผ่าน `su` เพื่อตรวจจับการกดแถบด้านล่างค้าง (ต้องปิด Breeno) และการกดปุ่มเปิดปิดค้าง แล้วเรียก CTS / Gemini ขณะเปิดตัวเฝ้าดู **ตัวช่วยอุ่นเครื่องที่ทำงานอยู่** จะผูก `IVoiceInteractionManagerService` ไว้ล่วงหน้า
- **สวิตช์ซ่อนจากแอปล่าสุด (ปิดโดยค่าเริ่มต้น)** — ซ่อนเฉพาะงานของหน้านี้ ไม่ต้องใช้ root หรือฮุก
- **ไอคอนแอป 5 แบบ (v0.2.1)** — Amber, Indigo, Aurora, Titanium, Violet ผ่าน `<activity-alias>` และ `DONT_KILL_APP`
- **6 ภาษา (v0.2.2)** — 한국어 · English · 中文 · 日本語 · Русский · ไทย ตามภาษาของอุปกรณ์อัตโนมัติ (`zh-CN`/`zh-TW` → จีน) ภาษาอื่นใช้ English
- **รายการตรวจ STATUS แบบแตะได้ (v0.2)** — ป้าย `N/7 พร้อม`, 9 รายการแตะเพื่อตรวจซ้ำพร้อมคำแนะนำวิธีแก้
- **คู่มือละเอียดในแอป + สคริปต์ ADB คลิกเดียว (v0.2.9)** — การ์ด GUIDE มีภาพรวม ข้อแตกต่างจาก Ember ปุ่มลิงก์ 10 ปุ่ม คู่มือ 6 ขั้น FAQ และคำสั่ง PowerShell/CMD บน PC (ADB) พร้อมปุ่มคัดลอก `tools/setup-windows.ps1` จะติดตั้ง ADB (หากไม่มี) และ APK ที่ต้องใช้ ตรวจแอป Google เสนอการตั้งค่า ADB ปลอดภัยหลังยืนยัน และแสดงตารางสรุป PASS/FAIL/SKIP/UNKNOWN

เวอร์ชัน: **v0.3.3** (พรีรีลิสต์ก่อนตรวจบนอุปกรณ์จริง · ล็อก Shark-en ที่เวอร์ชัน v2.6.1 ตามคู่มือ DCInside · เพิ่มข้อความแจ้งคำเตือนความปลอดภัย ColorOS / การยืนยันแบบเลื่อน)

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
| สิทธิ์ที่ใช้ | 3 (การแจ้งเตือน / foreground service) · ไม่มี `INTERNET` | หลายอย่าง + โมดูล | การเข้าถึง การแจ้งเตือน ฯลฯ |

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

- **อย่าอัปเดต KernelSU เป็น v3.3.2 ขึ้นไป** เวอร์ชัน LKM ของเคอร์เนลอาจไม่ตรงและ Soft Reboot อาจไม่ทำงาน แนะนำให้ใช้ v3.3.1 ต่อไป
- **การที่ Breeno ถูกปิดใช้งานเป็นเรื่องปกติ** ต้องปิดใช้งาน Breeno เพื่อให้ยังมีบันทึกสำหรับตรวจจับการกดแถบด้านล่างค้าง อย่าถอนการติดตั้ง ให้ปิดใช้งานเท่านั้น
- **การรีบูตเต็มรูปแบบจะปิดทั้ง root และตัวเฝ้าดูบันทึก** ให้ทำ root ชั่วคราวด้วย Shark-en อีกครั้ง เปิด PadCTS แล้วเปิดตัวเฝ้าดูบันทึก Breeno ใหม่
- **ซ่อนจากแอปล่าสุด** — เปิดสวิตช์ในการ์ด RECENTS มีผลเฉพาะงานของหน้านี้ ไทล์ยังทำงานตามเดิม
- **ไม่อยากใช้ root?** ดูทางเลือกที่ไม่ต้อง root [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)
- **หากเปิดแอปเฝ้าดูอื่น (เช่น OpdCTS) พร้อมกัน** การทำงานเดียวกันอาจถูกเรียกสองครั้ง ให้เปิดเพียงตัวเดียว
- **ตัวเฝ้าดูและไทล์ทำงานได้เฉพาะเมื่อหน้าจอเปิดและปลดล็อกแล้ว**
- **หากตัวเฝ้าดูหยุดในเบื้องหลัง** ให้ตรวจสอบการปรับแบตเตอรี่/เปิดอัตโนมัติของ PadCTS บนแท็บเล็ต สคริปต์คลิกเดียวไม่เปลี่ยนการตั้งค่าการปรับแต่งระดับระบบของ ColorOS

---

## สิทธิ์ · ความปลอดภัย

- ขอเพียง **3 สิทธิ์**: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`
- **ไม่มีสิทธิ์ `INTERNET`** ลิงก์และปุ่มดาวน์โหลดใน GUIDE เปิดเบราว์เซอร์ภายนอกด้วย `Intent.ACTION_VIEW` เท่านั้น แอปไม่ดาวน์โหลดเอง และไม่มี `READ_LOGS`, `WRITE_SECURE_SETTINGS` หรือสิทธิ์การเข้าถึง
- **ใช้ `su` เท่านั้น · 0 ฮุก** ไม่ใช้ Xposed, Vector, Zygisk หรือฮุกตัวเรียกใช้เลย ใช้ root เฉพาะสั่ง `su -c`
- ไม่บันทึกหรือส่งเนื้อหาบันทึกใด ๆ ออกไป ประมวลผลเฉพาะชนิดเหตุการณ์แบบมีโครงสร้าง

---

## ใช้ร่วมกับ PadFont

แอปนี้จับคู่กับ [PadFont](https://github.com/WaraGe/PadFont/releases/latest): ฟอนต์ใช้ PadFont ส่วน Circle to Search และ Gemini ใช้ PadCTS บน `su` เดียวกัน (KernelSU v3.3.1) ใส่ `-InstallPadFont` ในสคริปต์คลิกเดียวเพื่อติดตั้ง PadFont ด้วย

---

## ข้อจำกัดตามจริง

> **หากไม่มีฮุก Vector ระบบจะไม่อนุญาตให้ดักการกดแถบ gesture ด้านล่างค้างและปุ่มเปิดปิดฮาร์ดแวร์ จึงใช้ไทล์การตั้งค่าด่วน การแตะครั้งเดียว และตัวเฝ้าดูบันทึก Breeno แทนอย่างปลอดภัย**

- ฮุก "กดแถบ gesture ค้าง" / "ดักปุ่มเปิดปิดฮาร์ดแวร์" จริงต้องให้ Vector/Zygisk ทำงานใน `system_server` / `com.android.launcher` ซึ่ง PadCTS ไม่ใช้วิธีนั้น
- แทนด้วย 3 เส้นทางปลอดภัย: (1) ไทล์การตั้งค่าด่วน (2) ปุ่มทดสอบในแอป (3) ตัวเฝ้าดูบันทึกผ่าน `su` (รูปแบบบันทึกระบบที่เหลืออยู่ขณะปิด Breeno)
- 🔴 **บิลด์นี้ยังไม่ได้ตรวจสอบบนอุปกรณ์ OPD2515 · ColorOS 17 จริง** การเรียกโดยตรง (`showSessionFromSession`) และรูปแบบบันทึกอ้างอิงจากการสังเกตของ [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) บน OPD2515 พฤติกรรมจริงในแอปนี้ต้องตรวจสอบบนอุปกรณ์

---

## โครงสร้างหน้าจอ

| การ์ด | เนื้อหา |
|---|---|
| Header | `PadCTS` · สลับธีมมืด/สว่าง · รีเฟรชสถานะ |
| STATUS · สถานะปัจจุบัน | ป้าย `N/7 พร้อม` · แตะเพื่อตรวจซ้ำรายการ + ผลลัพธ์ + วิธีแก้ · root ชั่วคราว (su) · สิทธิ์การแจ้งเตือน · แอป Google · ผู้ช่วยเริ่มต้น · การอ่านหน้าจอ · Breeno · HeyTap App Market · ตัวเฝ้าดูบันทึก Breeno · การเรียกเร็ว |
| SETUP · ตั้งค่าคลิกเดียวและคืนค่าต้นฉบับ | ตั้ง Google เป็นผู้ช่วยเริ่มต้น · เปิด/ปิดการอ่านหน้าจอ · เปิดใช้งานแอป Google (เมื่อจำเป็น) · ปิด/เปิด Breeno · คืนค่าต้นฉบับ |
| TRIGGERS · เรียกใช้แตะครั้งเดียว | ทดสอบ Circle to Search · ทดสอบ Gemini (บันทึกทีละขั้น + **ms/เส้นทาง**) · คำอธิบายไทล์ · เปิด/ปิดตัวเฝ้าดูบันทึก Breeno |
| RECENTS · ซ่อนจากแอปล่าสุด | สวิตช์ซ่อนจากแอปล่าสุด (ปิดโดยค่าเริ่มต้น) · คำอธิบาย |
| ICON · ไอคอนแอป | ตัวอย่าง 5 แบบ (Amber·Indigo·Aurora·Titanium·Violet) · ขอบ/เครื่องหมายถูกเมื่อเลือก · หมายเหตุการหน่วงของตัวเรียกใช้ |
| LANGUAGE · ภาษา | อัตโนมัติ (ภาษาของอุปกรณ์) · 한국어 · English · 中文 · 日本語 · Русский · ไทย — แตะแล้วบันทึกและมีผลทันที |
| GUIDE · คู่มือละเอียดสำหรับมือใหม่ | ภาพรวม · ข้อแตกต่างหลักจาก Ember · ปุ่มลิงก์ 10 ปุ่ม (เปิดในเบราว์เซอร์) · คู่มือ 6 ขั้น · FAQ 8 ข้อ · คำสั่ง PC (ADB) PowerShell/CMD + ปุ่มคัดลอก · ข้อจำกัดตามจริง · บิลด์ก่อนตรวจอุปกรณ์จริง · "เรื่องน่ารู้" แบบพับเก็บ |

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
# 1) ทดสอบ: JVM + padcts.sh 80 รายการ + ตัวช่วย CI 38 รายการ
sh tests/run-tests.sh

# 2) บิลด์ APK → padcts-unsigned.apk (บิลด์ dex ของตัวช่วยและฝังใน assets/padcts/trigger-helper.dex)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) ลงลายเซ็น (คีย์สโตร์เก็บไว้นอกรีโป)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.10.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.10.apk
zipalign -c 4 PadCTS-0.2.10.apk
```

UI smoke บนอีมูเลเตอร์ (`ci/emulator-smoke.sh`) รันบน API 34 ตรวจข้อความการ์ดเป็นคู่ **เกาหลี|อังกฤษ** รวมส่วนใหม่ของคู่มือ

---

## การเปลี่ยนแปลง (v0.3)

- **แก้ BOM ของคำสั่ง `irm ... | iex` (`tools/setup-windows.ps1` เป็น UTF-8 ไม่มี BOM)**: `Invoke-RestMethod` เก็บ UTF-8 BOM ไว้เป็น `U+FEFF` ที่ต้นสตริง ทำให้ `Invoke-Expression` แยกวิเคราะห์สคริปต์ไม่ได้ `raw.githubusercontent.com` ส่ง `text/plain; charset=utf-8` จึงถอดรหัสทั้ง 6 ภาษาได้ถูกต้องโดยไม่ต้องมี BOM
- **แยกข้อความคัดลอก CMD (6 ภาษา)**: ปุ่มคัดลอก CMD ไม่ขึ้นว่า "คัดลอกคำสั่ง PowerShell ไปยังคลิปบอร์ดแล้ว" อีกต่อไป ใช้คีย์ใหม่ `guide_ps_copied_cmd_toast`
- **แก้ `setup-unix.sh`**: ถ้า `--lang`/`--serial` ไม่มีค่าจะแจ้งข้อผิดพลาดและออกทันที (ไม่วนลูปไม่รู้จบ); เมื่อรันผ่าน `curl | bash -s -- …` จะอ่านอินพุตจาก `/dev/tty` ไม่ให้ `read` กินบรรทัดของสคริปต์; `--serial`/`-Serial` ไม่ถอยไปใช้อุปกรณ์อื่นที่มีเครื่องเดียว และจะแสดงคำแนะนำ (`device_offline`) เมื่ออุปกรณ์ offline

## การเปลี่ยนแปลง (v0.2.10)

- **แก้สคริปต์ติดตั้ง Windows ที่หยุดกลางคันบน PowerShell 5.1 (`tools/setup-windows.ps1`)**: เมื่อใช้ `$ErrorActionPreference = 'Stop'` แล้วรีไดเรกต์ stderr ด้วย `adb ... 2>&1` Windows PowerShell 5.1 จะเปลี่ยน stderr ของคำสั่งเนทีฟเป็น ErrorRecord และเลิกสคริปต์ที่บรรทัดแรก (`adb` พิมพ์ข้อความเริ่มดีมอนและข้อความติดตั้งล้มเหลวออกทาง stderr) ตอนนี้ `Invoke-Adb` ลด `$ErrorActionPreference` เป็น `'Continue'` เฉพาะรอบการเรียก adb (ขอบเขตฟังก์ชัน) และแปลง `ErrorRecord` กลับเป็นข้อความธรรมดา PowerShell 7.2+ ไม่ได้รับผลกระทบ
- **ติดตั้ง Shark-en เป็นรุ่นเสถียรแทนพรีรีลิสต์ทดลอง (`setup-windows.ps1`·`setup-unix.sh`)**: รายการ `/releases?per_page=10` จะข้าม `draft` และ**เลือกรุ่นเสถียร (`prerelease = false`) ก่อน เรียงตาม `published_at` ใหม่สุด**; รีโปที่มีแต่พรีรีลิสต์ (PadCTS · PadFont) จะใช้พรีรีลิสต์ล่าสุดแทน ก่อนหน้านี้เลือกบิลด์ทดลอง `Shark-en_2.6.10-op15-…-preview` ที่อยู่รายการแรก
- **ปรับปรุงสคริปต์ Unix (`tools/setup-unix.sh`)**: ข้อความเปลี่ยน `adb.exe` → `adb` (macOS/Linux) และตรวจ `curl`·`python3` ก่อนเริ่ม
- ทดสอบ: JVM 916 → **919 เช็ก**, `setup-scripts-test.sh` 25 → **26 เช็ก**
- ยังไม่ได้ตรวจบนอุปกรณ์จริง: การรันจริงบน OPD2515 · Windows ยังคงรออยู่ (v1.0.0 ยังชะลอไว้)

## การเปลี่ยนแปลง (v0.2.9)

- บิลด์คู่มือละเอียดสำหรับมือใหม่ + ADB คลิกเดียว: `dev.warage.padcts` v0.2.9 (versionCode 23), minSdk 28, targetSdk 35, สิทธิ์ 3 อย่างเดิม · ใช้ `su` เท่านั้น · 0 ฮุก · ไม่มี `INTERNET`
- **ปรับปรุงการ์ด GUIDE ใหม่** (`MainActivity.buildGuideCard`, 6 ภาษา): ภาพรวม · ข้อแตกต่างหลักจาก Ember · กล่อง "ไม่ต้องใช้ Zygisk Next · Vector · Ember ฮุก" · **ปุ่มลิงก์ 10 ปุ่ม** (แอป Google, Shizuku GitHub/Play, KernelSU v3.3.1, Shark-en, PadFont, OPD2515_CST, คู่มือ DCInside, GitHub README, รีลิสต์ PadCTS ล่าสุด) · **คู่มือ 6 ขั้น** · **FAQ 8 ข้อ** · **คำสั่ง PowerShell + Windows CMD + ปุ่มคัดลอก 2 ปุ่ม** · คำอธิบายการตรวจภาษาอัตโนมัติพร้อมตัวอย่าง `-Lang` · ข้อจำกัดตามจริง
- **ลิงก์เปิดในเบราว์เซอร์ภายนอก** (`GuideLinks.java`, Java ล้วน): `Intent.ACTION_VIEW` และเมื่อ `ActivityNotFoundException` ฯลฯ จะคัดลอก URL ไปคลิปบอร์ดพร้อมโทสต์ **ไม่เพิ่มสิทธิ์ `INTERNET`**
- **`tools/setup-windows.ps1`** (UTF-8 BOM, PowerShell 5.1+): ดาวน์โหลด platform-tools ทางการหากไม่มี `adb` · รออุปกรณ์ที่อนุญาต · **ตรวจแอป Google และเปิด Play Store อัตโนมัติ** (`market://details?id=…`) · ใช้ GitHub REST API ติดตั้ง KernelSU v3.3.1 (ล็อกแท็ก), Shizuku ล่าสุด, Shark-en ล่าสุด, PadCTS ล่าสุด (รวมพรีรีลิสต์) · แนะนำเมื่อ `INSTALL_FAILED_UPDATE_INCOMPATIBLE` · **การตั้งค่า ADB แบบเลือกได้พร้อมยืนยัน Y/N** (บทบาทผู้ช่วย การอ่านหน้าจอ ปิด Breeno ด้วย `pm disable-user`, `POST_NOTIFICATIONS` + ไวต์ลิสต์แบตเตอรี่ของ PadCTS; ไม่ถอน Breeno และไม่เปลี่ยนการปรับแต่งระดับระบบ) · **ตารางสรุป PASS/FAIL/SKIP/UNKNOWN 10 รายการ** · **แสดง 6 ภาษา** (`-Lang` หรือตรวจภาษาของ PC อัตโนมัติ ภาษาอื่นใช้ English) · `-InstallPadFont`, `-SkipKernelSU`, `-SkipShizuku`, `-SkipShark`, `-Serial`, `-ConfigureAssistant`, `-SkipConfigure`, `-Yes`, `-DryRun`
- **`tools/setup-unix.sh`**: ลำดับเดียวกันสำหรับ macOS/Linux แสดง 6 ภาษา
- **เขียน README ใหม่ 6 ภาษา**: ตารางเปรียบเทียบ Ember/OPD2515_CST, ตารางสิ่งที่ต้องเตรียม, คำสั่ง PowerShell/CMD, ขั้นตอนติดตั้งเอง, FAQ, PadFont และสิทธิ์/ความปลอดภัย
- การทดสอบ: JVM 832 → เพิ่มการตรวจคีย์คู่มือ, `GuideLinks`, การผูกใน `MainActivity`, สคริปต์ (BOM, ตัวเลือก, URL, 6 ภาษา, สมดุลวงเล็บ) และ README ทั้ง 6 ไฟล์

### สิ่งที่ยังไม่ได้ตรวจสอบ

- บน OPD2515 · PC Windows จริง: ปุ่มลิงก์ GUIDE และการเปิดเบราว์เซอร์ การคัดลอกไปคลิปบอร์ด การรัน `setup-windows.ps1` จริง (ติดตั้ง ADB, APK, การตั้งค่าแบบเลือกได้, ตารางสรุป) ยังรอตรวจสอบ
- UI smoke บนอีมูเลเตอร์ไม่สามารถรันในสภาพแวดล้อมนี้ (ไม่มี `/dev/kvm`) จึงรันเฉพาะการตรวจ shell/แบบสถิต

---

## สัญญาอนุญาต

GPL-3.0-only ดูประกาศบุคคลที่สามได้ที่ [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)
ระบบออกแบบ UI ได้แรงบันดาลใจจาก [`wolfdate25/ember`](https://github.com/wolfdate25/ember) และข้อเท็จจริงเรื่องทริกเกอร์/บันทึกมาจาก [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (สคริปต์ `scripts/adb_setup.ps1` ของที่นั้นเป็นแรงบันดาลใจให้การตั้งค่า ADB แบบเลือกได้และตารางสรุป)
