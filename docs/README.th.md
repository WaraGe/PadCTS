<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | **ไทย**

<p align="center">
  <img src="icon.png" width="108" alt="ไอคอน PadCTS" style="border-radius:24px;">
</p>

**v1.3.10** · **เวลาแต่ละครั้งที่ตรวจ (ms) + ป้ายตัวกรองพร้อมจำนวน (`ทั้งหมด 5` · `สำเร็จ 3` · `ล้มเหลว 2`) + แพตช์ข้ามแอป (งบเวลารวมการตรวจอัปเดต 16 วินาที `UpdateCheck.TOTAL_MS = 16000`, ลดเวลาเหลือตามงบในแต่ละฮอป, บล็อกการรอไม่สิ้นสุดจาก `setConnectTimeout(0)`, กัน overflow ใน `hopTimeout`, ขอบเขตคำใน `httpStatus`, กัน `isHostOnlyOffline` ตัดสินผิดจากตัวคั่นอย่างเดียว) + ตรวจสอบ (ป้องกันการเขียน pref ใน UpdateCenter, [สิ่งที่ควรทำต่อ] ยังแสดงหลังบันทึกประวัติล้มเหลว)** — ประวัติการตรวจอัปเดตแต่ละรายการบันทึกเวลาที่ใช้เป็นมิลลิวินาทีและแสดงในบรรทัดบันทึก (`สำเร็จ · 12-29 17:40 · 1,200 ms`) กับรายงานวินิจฉัย และชิปทั้งหมด/สำเร็จ/ล้มเหลวแสดงจำนวน (`ทั้งหมด 5` · `สำเร็จ 3` · `ล้มเหลว 2`) การตรวจหนึ่งครั้งจบภายในงบรวม 16 วินาทีที่ครอบทั้ง API และเว็บสำรอง และเมื่องบหมดจะไม่เปิดการเชื่อมต่อใหม่ รายละเอียดใน [CHANGELOG.md](../CHANGELOG.md) และ [บันทึกรีลีส v1.3.10](releases/v1.3.10.md)

**v1.3.9** · **ประวัติการตรวจอัปเดต 5 รายการ + ชิปตัวกรองทั้งหมด/สำเร็จ/ล้มเหลว + [คัดลอกการวินิจฉัย]/[แชร์การวินิจฉัย] + แพตช์ข้ามแอป (ตรวจ digest `sha256:`/64-hex อย่างเข้มงวด, ตัวแยก `.sha256` เข้มงวด, ชนิด JSON รีลีสเข้มงวด, ล้าง pref `open.*`/`help.*` ที่กำพร้าของแอคคอร์เดียน, ตรวจเวอร์ชันล่าสุดที่บันทึกไว้) + ตรวจสอบ (FlowLayout UNSPECIFIED/RTL)** — ประวัติการตรวจเก็บได้สูงสุด 5 รายการและกรองได้ด้วยชิปทั้งหมด/สำเร็จ/ล้มเหลว ถ้าไม่มีประวัติจะซ่อนชิป เมื่อล้างประวัติตัวกรองจะกลับเป็นทั้งหมด และค่าที่เลือกคงอยู่หลังหมุนจอหรือเปลี่ยนธีม บนหน้าจอ 360 dp ชิปจะขึ้นบรรทัดใหม่ **[คัดลอกการวินิจฉัย] · [แชร์การวินิจฉัย]** บนการ์ดอัปเดตจะสร้างรายงานที่ทำความสะอาดแล้ว (เวอร์ชันแอป การตรวจล่าสุด เวอร์ชันล่าสุด ขนาด APK อัปเดตที่ดาวน์โหลดไว้ ลายนิ้วมือคีย์ลงนาม ประวัติการตรวจ; จำกัด 2,000 ตัวอักษร ไม่มีบันทึกต้นฉบับ) แล้วคัดลอกหรือส่งผ่านหน้าต่างแชร์ของระบบ (`ACTION_SEND` ไม่เพิ่มสิทธิ์ หากล้มเหลวคัดลอกลงคลิปบอร์ดพร้อมแจ้งเตือน) รายละเอียดใน [CHANGELOG.md](../CHANGELOG.md) และ [บันทึกรีลีส v1.3.9](releases/v1.3.9.md)

**v1.3.8** · **[แชร์] สรุปการเปรียบเทียบล่าสุด + คำแนะนำขั้นถัดไปแยกตามสาเหตุและสรุปจำนวนสาเหตุความล้มเหลวในประวัติการตรวจอัปเดต + แพตช์ข้ามแอป (ป้องกันการเขียน prefs ในเส้นทางล้มเหลวของ `startCheck`, เท็กมาตรฐานใน `fallbackRelease`, ขีดจำกัดเวลา `MAX_AT_MS` ของ `UpdateHistory`, ไม่แสดง "เวอร์ชันล่าสุด" ค้างหลังการตรวจล้มเหลว) + ตรวจสอบ (อ่าน pref วินิจฉัยและแอปแบบปลอดภัยชนิด, เวิร์กเกอร์เรียกทำงานปลอดภัยจากข้อยกเว้น)** — ข้างปุ่ม **[คัดลอกสรุป]** ใต้รายการเปรียบเทียบมีปุ่ม **[แชร์]** ใหม่ ส่งสรุปโครงสร้างเดียวกัน (5 รายการล่าสุด ไม่มีบันทึกต้นฉบับหรือข้อความหน้าจอ) ไปยังแอปอื่นผ่านหน้าต่างแชร์ของระบบ (`ACTION_SEND text/plain` ไม่เพิ่มสิทธิ์) หากเปิดหน้าต่างแชร์ไม่ได้จะคัดลอกไปยังคลิปบอร์ดและแจ้งผลด้วยทอสต์ ประวัติการตรวจบนการ์ดอัปเดตมีคำแนะนำขั้นถัดไปหนึ่งบรรทัดสำหรับความล้มเหลว **ออฟไลน์ · HTTP 403 · หมดเวลา** และบรรทัดสรุปจำนวน เช่น `สำเร็จ 1 · ล้มเหลว 2 · HTTP 403 ×1 …` และเมื่อการตรวจล่าสุดล้มเหลวจะไม่แสดง "ใช้เวอร์ชันล่าสุด" จากข้อมูลเวอร์ชันเก่าอีก รายละเอียดใน [CHANGELOG.md](../CHANGELOG.md) และ [บันทึกรีลีส v1.3.8](releases/v1.3.8.md) ยังคงไว้: v1.3.7 การคัดลอกสรุปการเปรียบเทียบ 5 รายการ การเน้นแอป Google ถูกแช่แข็ง ประวัติการตรวจ 3 บรรทัด [ล้างประวัติ] และการผูกแอสเซต `releaseDownloadPath`; v1.3.6 ปุ่มลัดแบตเตอรี่ `not_open` การขยายประวัติและบรรทัดสถานะ; v1.3.5 ปุ่มลัดตามสาเหตุและประวัติ 5 รายการ; v1.3.4 การแยก `not_open` และปุ่มคัดลอก/แชร์; v1.3.3 [เปรียบเทียบอีกครั้ง] และ `DOWNLOAD_URL_MAX = 2048`; v1.3.2 การตัดสินหน้าจอด้วย `mCurrentFocus` ก่อนและการพับบันทึกรีลีส; v1.3.1 การแก้การสั่นขอบและการกำหนด URL ดาวน์โหลด; แถบแท็บแก้วคริสตัลโปร่งแสง v1.2.6 และการปรับ UI/UX v1.2.5

กดแถบท่าทางค้างไว้เพื่อใช้วงเพื่อค้นหา หรือกดปุ่มเปิดปิดค้างไว้เพื่อเปิด Gemini หากต้องการคงการทำงานเดิมของปุ่ม ให้ใช้ไทล์การตั้งค่าด่วน การเฝ้าดูบันทึก Breeno จำเป็นเฉพาะเมื่อใช้การกดค้าง แอปต้องใช้สิทธิ์รูทชั่วคราว

## สิ่งที่ต้องเตรียม (ลิงก์ทางการ)

| รายการ | ดาวน์โหลด / ลิงก์ · หมายเหตุ |
| --- | --- |
| แอป Google<br>จำเป็น | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox)<br>ติดตั้งและลงชื่อเข้าใช้ CTS และ Gemini ถูกเรียกผ่านแอปนี้ |
| Shizuku<br>จำเป็น | [GitHub ล่าสุด](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api)<br>Shark-en ต้องใช้ตอนทำ root |
| KernelSU<br>จำเป็น | [v3.3.1 ล็อกเวอร์ชัน](https://github.com/tiann/KernelSU/releases/tag/v3.3.1)<br>⚠️ **อย่าอัปเดตเป็น v3.3.2 ขึ้นไป** (LKM เคอร์เนลไม่ตรงอาจทำให้ Soft Reboot ใช้ไม่ได้) |
| Shark-en (root ชั่วคราว)<br>จำเป็น | [v2.6.1 ล็อก](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1)<br>เวอร์ชันที่ยืนยันในคู่มือ DCInside: **v2.6.1 (ล็อกเวอร์ชัน)** — v2.6.10 ติดตอนติดตั้งบนแท็บเล็ต |
| PadCTS<br>จำเป็น | [รีลิสต์ล่าสุด](https://github.com/WaraGe/PadCTS/releases/latest)<br>แอปนี้ |
| PadFont (แอปคู่หู)<br>ไม่บังคับ | [ล่าสุด](https://github.com/WaraGe/PadFont/releases/latest)<br>เมื่อต้องการเปลี่ยนฟอนต์ระบบ |
| OPD2515_CST<br>ไม่บังคับ | [GitHub](https://github.com/JngVedere/OPD2515_CST)<br>ทางเลือกที่ไม่ต้อง root |
| คู่มือต้นฉบับ<br>— | [คู่มือ DCInside](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504)<br>OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB<br>เมื่อใช้ PC | [platform-tools ทางการของ Google](https://dl.google.com/android/repository/platform-tools-latest-windows.zip)<br>สคริปต์คลิกเดียวจะดาวน์โหลดให้เอง |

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

## คำถามที่พบบ่อย · ข้อควรระวัง

<div align="left">

- **อย่าอัปเดต KernelSU เป็น v3.3.2 ขึ้นไป** ควรคง v3.3.1
- **Breeno ถูกปิดเป็นเรื่องปกติ** ห้ามลบ ให้ปิดใช้งานเท่านั้น หากขึ้น "ไม่มี (ถูกลบ)" ให้กู้คืนด้วยคำสั่งด้านบนก่อน
- **หากแถบด้านล่างไม่ตอบสนอง** ตรวจว่า **การตั้งค่า → ระบบนำทาง → ท่าทาง → "กดแถบแนะนำท่าทางค้างเพื่อเปิด Breeno"** เปิดอยู่
- **รีบูตเต็มจะปิดทั้ง root และตัวเฝ้าดู** ทำ root ใหม่ด้วย Shark-en แล้วเปิดตัวเฝ้าดูอีกครั้ง
- **ซ่อนจากแอปล่าสุด** — สวิตช์ในการ์ด RECENTS ในแท็บตั้งค่า
- **หากติดตั้งอัปเดตไม่ได้** ให้กด `[เปิดการตั้งค่า]` ในการ์ด UPDATE แล้วอนุญาต "ติดตั้งแอปที่ไม่รู้จัก" หาก SHA-256 ไม่ตรงจะหยุดและไม่เก็บไฟล์
- **ไม่ต้องการ root?** ดู [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)
- **แอปเฝ้าดูอื่น (OpdCTS ฯลฯ)** เปิดพร้อมกันอาจทำงานซ้ำ เปิดเพียงตัวเดียว
- **การเฝ้าดูและไทล์ทำงานเฉพาะเมื่อหน้าจอเปิดและปลดล็อก**
- **หากตัวเฝ้าดูหยุดในเบื้องหลัง** ตรวจการประหยัดแบตเตอรี่/เปิดอัตโนมัติ หากยังหยุดบ่อย ให้ปิด **แอปแช่แข็งเร็ว (App Quick Freeze)** ของ PadCTS ในการตั้งค่า → แบตเตอรี่ หาก ColorOS แช่แข็งแอปผ่าน `com.oplus.athena` ให้รัน `adb shell pm disable-user --user 0 com.oplus.athena` (การขยาย RAM และปุ่มปิดทั้งหมดจะหยุดทำงานด้วย คืนค่า: `adb shell pm enable com.oplus.athena`)

</div>

## สิทธิ์ · ความปลอดภัย

<div align="left">

- ขอสิทธิ์ทั้งหมด **5 รายการ**: ตัวเฝ้าดูบันทึก Breeno 3 รายการ (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + อัปเดตในแอป 2 รายการ (`INTERNET`, `REQUEST_INSTALL_PACKAGES`)
- **ใช้ `INTERNET` เฉพาะการตรวจสอบและดาวน์โหลดอัปเดต** ลิงก์ GUIDE ยังเปิดเบราว์เซอร์ภายนอกด้วย `Intent.ACTION_VIEW` ดาวน์โหลดเฉพาะ JSON รีลีสล่าสุดของ GitHub กับไฟล์ APK / SHA-256 ไม่มี `READ_LOGS`, `WRITE_SECURE_SETTINGS`, ที่เก็บภายนอก หรือสิทธิ์การเข้าถึง
- **บันทึกไฟล์อัปเดตหลังตรวจ SHA-256 เท่านั้น** ลงใน `cache/updates/` ส่วนตัว `UpdateProvider` แบบไม่ส่งออก (exported=false) ให้บริการเฉพาะ `cache/updates/PadCTS-*.apk` แบบอ่านอย่างเดียว หากไม่มีสิทธิ์ติดตั้งจะพาไป การตั้งค่า → ติดตั้งแอปที่ไม่รู้จัก แล้วเปิด `ACTION_VIEW`
- **ใช้ `su` เท่านั้น · 0 ฮุก** root ใช้เพียงรันคำสั่ง `su -c`
- ไม่เก็บหรือส่งบันทึกใด ๆ ออกไป ใช้เฉพาะประเภทเหตุการณ์แบบมีโครงสร้าง

</div>

<details>
<summary>การตั้งค่า · Windows</summary>

เชื่อมต่อแท็บเล็ตกับ PC **ผ่าน USB** เปิด **การดีบัก USB** แล้วรันคำสั่งหนึ่งบรรทัดด้านล่าง

**PowerShell 5.1+ (แนะนำ)**

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

</div>

**พรอมต์คำสั่ง Windows (CMD)**

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

</div>

สิ่งที่สคริปต์ทำ:

<div align="left">

1. หากไม่มี `adb` จะดาวน์โหลด `platform-tools-latest-windows.zip` ทางการของ Google และแตกไฟล์ไปที่ `%LOCALAPPDATA%\PadTools\platform-tools`
2. รออุปกรณ์ด้วย `adb devices` หากเป็น `unauthorized` จะแนะนำหน้าต่าง [อนุญาตการดีบัก USB] บนแท็บเล็ต
3. ตรวจสอบ **แอป Google** (`com.google.android.googlequicksearchbox`) หากไม่มีจะเปิด Play Store บนแท็บเล็ต (`market://details?id=…`) ให้อัตโนมัติและรอการติดตั้ง
4. ใช้ GitHub REST API ดาวน์โหลดและ `adb install -r` **KernelSU v3.3.1** (แท็กที่ล็อก), **Shizuku ล่าสุด**, **Shark-en v2.6.1** (แท็กที่ล็อก), **PadCTS ล่าสุด** (รวมพรีรีลิสต์ผ่าน `/releases?per_page=10`) ก่อนติดตั้งจะแสดงข้อความ 1 บรรทัดให้กดผ่านคำเตือนความปลอดภัยของ ColorOS หรือการยืนยันแบบเลื่อนบนหน้าจอแท็บเล็ต ใส่ `-InstallPadFont` เพื่อติดตั้ง PadFont ด้วย
5. **การตั้งค่า ADB แบบเลือกได้** (ถาม Y/N): บทบาทผู้ช่วย Google (`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`) + การอ่านหน้าจอ (`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **ปิดใช้งาน Breeno** (`pm disable-user --user 0 com.heytap.speechassist` — ไม่ถอนการติดตั้ง ทำเฉพาะเมื่อต้องการ), สิทธิ์**การแจ้งเตือน** (`POST_NOTIFICATIONS`) และ**ไวต์ลิสต์แบตเตอรี่** (`deviceidle whitelist`) ของ PadCTS สคริปต์ไม่เปลี่ยนการปรับแต่งระดับระบบของ ColorOS (`safecenter_system_optimization`)
6. แสดง**ตารางสรุป PASS / FAIL / SKIP / UNKNOWN**: `ADB · การเชื่อมต่ออุปกรณ์ · แอป Google · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · บทบาทผู้ช่วย Google · ปิดใช้งาน Breeno · การแจ้งเตือน / แบตเตอรี่`
7. ลบโฟลเดอร์ชั่วคราวและแสดง **4 ขั้นตอนที่ต้องแตะบนแท็บเล็ตเอง**

</div>

**ภาษาที่แสดง**: ตรวจภาษาของ PC (`(Get-UICulture).TwoLetterISOLanguageName`) โดยอัตโนมัติและแสดงเป็น **한국어 · English · 中文 · 日本語 · Русский · ไทย** (ภาษาอื่นใช้ English) หากต้องการล็อกภาษา:

<div align="left">

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang th
```

</div>

**ตัวเลือก**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant` (ข้ามคำถามแรกเข้าสู่การตั้งค่าแบบเลือกได้) · `-SkipConfigure` · `-Yes` · `-DryRun` (แสดงแผนโดยไม่ดาวน์โหลดหรือติดตั้ง)

> ⚠️ **ด้วยความปลอดภัยของ Android หน้าต่างอนุญาตการดีบัก USB การเริ่ม Shizuku การกด [One-click root] ใน Shark-en และการอนุญาตซูเปอร์ยูสเซอร์ของ KernelSU ต้องแตะบนแท็บเล็ตเอง** สคริปต์ช่วยอัตโนมัติเพียงการติดตั้งแอปและการตั้งค่า ADB ปลอดภัยที่คุณยืนยัน
> หากพบลายเซ็นขัดกัน (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) ให้ถอนการติดตั้งแอปเดิม (`adb uninstall <แพ็กเกจ>`) แล้วรันใหม่ ข้อมูลของแอปนั้นจะถูกลบ

### สคริปต์ Unix (macOS/Linux) แบบง่าย

`tools/setup-unix.sh` (ต้องมี curl, unzip, python3) ทำงานลำดับเดียวกันจากเทอร์มินัล: `bash tools/setup-unix.sh --lang th`

</details>

<details>
<summary>การสร้างและทดสอบ</summary>

ใช้เพียง Android SDK (`platforms;android-35`, `build-tools;35.0.0`) และ JDK 17 ไม่มีดีเพนเดนซี Gradle

<div align="left">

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

</div>

สโมกเทสต์ UI บนอีมูเลเตอร์ (`ci/emulator-smoke.sh`) รันบน API 34 ไล่แท็บหน้าแรก ตั้งค่า คู่มือ และตรวจข้อความการ์ดเป็นคู่ **เกาหลี|อังกฤษ**

</details>

## สัญญาอนุญาต

GPL-3.0-only ดูประกาศบุคคลที่สามได้ที่ [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)
ระบบออกแบบ UI ได้แรงบันดาลใจจาก [`wolfdate25/ember`](https://github.com/wolfdate25/ember) และข้อเท็จจริงเรื่องทริกเกอร์/บันทึกมาจาก [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (สคริปต์ `scripts/adb_setup.ps1` ของที่นั้นเป็นแรงบันดาลใจให้การตั้งค่า ADB แบบเลือกได้และตารางสรุป)

<details>
<summary>ลิงก์เพิ่มเติม</summary>

[`CHANGELOG.md`](../CHANGELOG.md)

</details>

</div>
