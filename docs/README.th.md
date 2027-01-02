<div align="center">

# PadCTS

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | **ไทย**

<img src="icon.png" width="120" alt="ไอคอน PadCTS">

**แอปเปิด Circle to Search และ Gemini บน OPPO Pad Mini (OPD2515 · ColorOS 17) ด้วยรูทชั่วคราว (`su`) เท่านั้น**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadCTS?label=release&color=4F46E5)](https://github.com/WaraGe/PadCTS/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-4F46E5) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ ดาวน์โหลดเวอร์ชันล่าสุด (PadCTS-2.0.1.apk)**](https://github.com/WaraGe/PadCTS/releases/latest) · [ประวัติการเปลี่ยนแปลง (Releases)](https://github.com/WaraGe/PadCTS/releases) · [คู่มือติดตั้งละเอียด (GUIDE-v1.0.md)](../GUIDE-v1.0.md)

เวอร์ชันปัจจุบัน **2.0.1** (versionCode 78) · แพ็กเกจ `dev.warage.padcts` · [คู่มือติดตั้งละเอียด](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### ไอคอนแอป 5 แบบ

ไอคอนหน้าจอหลักที่เลือกได้ในการตั้งค่าแอป (ค่าเริ่มต้น **อำพัน** · แตะแล้วใช้กับตัวเรียกใช้ทันที)

<table>
  <tr>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_amber.png" width="84" alt="ไอคอนอำพัน"><br><sub><b>อำพัน</b> (ค่าเริ่มต้น)</sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_indigo.png" width="84" alt="ไอคอนคราม"><br><sub><b>คราม</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_aurora.png" width="84" alt="ไอคอนออโรรา"><br><sub><b>ออโรรา</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_titanium.png" width="84" alt="ไอคอนไทเทเนียม"><br><sub><b>ไทเทเนียม</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_violet.png" width="84" alt="ไอคอนม่วง"><br><sub><b>ม่วง</b></sub></td>
  </tr>
</table>

</div>

---

## ฟีเจอร์หลัก

| ฟีเจอร์ | รายละเอียด |
|---|---|
| **ไทล์การตั้งค่าด่วน 2 แบบ** | `Circle to Search (CTS)`, `Gemini` แตะแล้วแผงการแจ้งเตือนจะพับลงและเปิดใช้งานทันที |
| **เปิดจากหน้าแรกในแตะเดียว** | ปุ่มบนหน้าแรกสำหรับทดสอบและเปิด Circle to Search กับ Gemini แยกกัน |
| **กดค้าง (เลือกได้ ค่าเริ่มต้นปิด)** | กดค้างแถบ gesture ด้านล่างเพื่อเปิด Circle to Search กดค้างปุ่มเพาเวอร์เพื่อเปิด Gemini จะทำงานเฉพาะเมื่อเปิดเท่านั้น (บริการหน้าบ้านตรวจบันทึก Breeno) และไม่เก็บหรือส่งบันทึกต้นฉบับ |
| **ตั้งค่าในคลิกเดียวและคืนค่าออร์จินัล** | ตั้ง Google เป็นผู้ช่วยเริ่มต้น เปิดการอ่านหน้าจอ ปิด/คืนค่า Breeno ค่าเดิมสำรองที่ `/data/adb/padcts/backup.env` อัตโนมัติ และคืนได้ด้วย **คืนค่าออร์จินัล** |
| **ความสะดวก** | สวิตช์ซ่อน PadCTS จากรายการแอปล่าสุด (ค่าเริ่มต้นปิด), ไอคอน 5 แบบ (อำพัน·คราม·ออโรรา·ไทเทเนียม·ม่วง), ธีม (อัตโนมัติ/สว่าง/มืด), UI Liquid Glass, 6 ภาษา (한국어·English·中文·日本語·Русский·ไทย), อัปเดตในแอป (GitHub Releases, ตรวจ SHA-256) |
| **สิทธิ์น้อยที่สุด · ฮุก 0 ตัว** | ไม่ใช้ Xposed·Vector·Zygisk·ฮุกตัวเรียกใช้ ใช้เฉพาะคำสั่ง `su -c` |

## สภาพแวดล้อมที่รองรับ

| รายการ | รายละเอียด |
|---|---|
| อุปกรณ์ | OPPO Pad Mini **OPD2515** · อ้างอิง ColorOS 17 CN01 (รอมจีน) |
| Android | Android 9.0 ขึ้นไป (minSdk 28) |
| เตรียมการ | ต้องติดตั้งและลงชื่อเข้าใช้แอป Google · รูทชั่วคราว (Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**) |
| สิทธิ์ | 5 รายการ (ดูส่วนย่อด้านล่าง) |
| รอมโกลบอล | ฟีเจอร์พื้นฐาน (ไทล์ 2 แบบ·เปิดจากหน้าแรก·เรียก su·อัปเดตในแอป) ใช้ได้โดยไม่ต้องมีตัวตรวจบันทึก Breeno · หากให้สิทธิ์ไม่สำเร็จ ให้เปิด 'ปิดการใช้การตรวจสอบสิทธิ์' ในตัวเลือกนักพัฒนา (ColorOS 16+ โกลบอล: 'Disable system optimization' อาจแสดงเฉพาะ UI ภาษาอังกฤษ) แล้วลองใหม่ |

## ติดตั้งและใช้งาน

1. ดาวน์โหลด `PadCTS-2.0.1.apk` จาก [Releases](https://github.com/WaraGe/PadCTS/releases/latest) แล้วติดตั้ง ตรวจสอบความถูกต้องได้ด้วย `.sha256`
2. เตรียมรูทชั่วคราว: เริ่ม Shizuku → ใน Shark-en เลือก **Root manager → KernelSU** แล้วกด **[One-click root]** (รอ `DONE`) → อนุญาต PadCTS ใน KernelSU **ซูเปอร์ยูสเซอร์** → กด **ตรวจสอบอีกครั้ง** ในหน้าแรก PadCTS
3. ใน **SETUP** กด **ตั้งเป็นผู้ช่วยเริ่มต้นของ Google** และ **เปิดการอ่านหน้าจอ** ตามลำดับ แล้วลองเปิด Circle to Search กับ Gemini จากหน้าแรก
4. หากใช้การกดค้าง: ในแท็บเล็ต **ตั้งค่า → การนำทางระบบ → ท่าทาง** เปิด ‘กดค้างแถบนำทางเพื่อเปิด Breeno’ → ใน PadCTS กด **ปิด Breeno** → อนุญาตการแจ้งเตือนและเปิด **ตัวตรวจบันทึก Breeno** หากใช้แค่ไทล์การตั้งค่าด่วนไม่ต้องทำข้อ 4

<details>
<summary><b>สิ่งที่ต้องเตรียมและการติดตั้งครั้งแรก (ทีละขั้น)</b></summary>

| รายการ | หน้าที่ | ลิงก์ |
|---|---|---|
| แอป Google (จำเป็น) | เปิด CTS·Gemini | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | เตรียมเชื่อม Shark-en (ดีบักไร้สายหรือ ADB จาก PC) | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | รูทชั่วคราว (**ยึด v2.6.1** — 2.6.10 ค้างที่ขั้นติดตั้งบนแท็บเล็ต) | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ให้สิทธิ์ซูเปอร์ยูสเซอร์กับ PadCTS (**ยึด v3.3.1** — ห้าม v3.3.2 ขึ้นไป) | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| PadFont (เลือกได้) | เปลี่ยนฟอนต์ระบบ | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. เปิด **ตั้งค่า → เกี่ยวกับแท็บเล็ต → หมายเลขบิลด์ 7 ครั้ง** เพื่อเปิดตัวเลือกนักพัฒนา แล้วเปิด **ดีบัก USB (หรือไร้สาย)** ติดตั้งและลงชื่อเข้าใช้แอป Google
2. ติดตั้ง Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 · PadCTS หากมีคำเตือนความปลอดภัยหรือปัดยืนยันของ ColorOS ให้ผ่านบนหน้าจอแท็บเล็ต **อย่าติดตั้ง Zygisk Next · Vector · Ember**
3. เริ่ม Shizuku ยืนยัน `authorized` ใน Shark-en เลือก Root manager เป็น **KernelSU** แล้วกด **[One-click root]** หากขึ้น `DONE` ตัวจัดการ KernelSU ก็ใช้งานได้ ถ้าล้มเหลวอย่ากดซ้ำในการบูตเดียวกัน ให้รีบูตแล้วลองอีกครั้งเดียว
4. ใน KernelSU **[ซูเปอร์ยูสเซอร์]** อนุญาต PadCTS และดูที่การ์ด STATUS ของ PadCTS ว่า ‘루트ชั่วคราว (su)’ เป็น **อนุญาต** ถือว่าเตรียมพร้อม
5. ใน **SETUP**: **ตั้งเป็นผู้ช่วยเริ่มต้นของ Google** → **เปิดการอ่านหน้าจอ** → อนุญาตการแจ้งเตือน หากใช้การกดค้าง: **ปิด Breeno** → เปิด **ตัวตรวจบันทึก Breeno** ใน TRIGGERS ตรวจด้วย **[ทดสอบ Circle to Search]**, **[ทดสอบ Gemini]** และไทล์การตั้งค่าด่วน
6. หลังรีบูตเต็ม รูทชั่วคราวจะหลุด แอปและการตั้งยังอยู่ จึงใช้ Shark-en ทำรูทใหม่และอนุญาต PadCTS ใน KernelSU ก็ใช้งานได้ทันที

หากต้องการติดตั้งหลายแอปจาก PC ดูคำสั่งสำหรับ Windows (รวม Linux) ใน [GUIDE-v1.0.md](../GUIDE-v1.0.md) เนื้อหาเดียวกันอยู่ใน การ์ด **GUIDE** ในแอป 6 ภาษา

</details>

<details>
<summary><b>เพิ่มไทล์การตั้งค่าด่วน · ตั้งค่าการกดค้าง</b></summary>

**ไทล์การตั้งค่าด่วน** — ปัดลงจากด้านบนเพื่อเปิดการตั้งค่าด่วน กด **แก้ไข** แล้วย้าย <strong>Circle to Search (CTS)</strong> และ **Gemini** ไปตำแหน่งที่ต้องการและบันทึก กดไทล์แล้วแผงจะพับและเปิดฟีเจอร์ที่เลือก เพียงเท่านี้จะไม่แตะ Breeno ก็ได้

**การกดค้าง**

1. ในแท็บเล็ต **ตั้งค่า → การนำทางระบบ → ท่าทาง** เปิด **กดค้างแถบนำทางเพื่อเปิด Breeno**
2. ใน PadCTS กด **ปิด Breeno** ต้องเปิดตัวเลือกท่าทางไว้และปิดเฉพาะแอป Breeno เพื่อให้ PadCTS เห็นบันทึกการเรียก
3. อนุญาตการแจ้งเตือนของ PadCTS และเปิด **ตัวตรวจบันทึก Breeno** แล้วตรวจว่ามีการแจ้งเตือนตัวตรวจ
4. เปิดแอปอื่นแล้วกดค้างแถบล่างและปุ่มเพาเวอร์ดู หากต้องการหยุดตรวจ ให้กด **ปิด** ในแอปหรือการแจ้งเตือน

การเปิดตัวตรวจจะเริ่มตัวช่วยจัดการการเรียกไว้ล่วงหน้าเพื่อลดเวลารอ ไม่เก็บหรือส่งบันทึกต้นฉบับ

</details>

<details>
<summary><b>เมื่อไม่ทำงาน · กลับไปตั้งค่าเดิม</b></summary>

| อาการ | สิ่งที่ตรวจสอบ |
|---|---|
| ไทล์ใช้ได้แต่แถบล่างไม่ตอบสนอง | ตรวจว่าตัวเลือกท่าทางเปิดอยู่และสถานะ Breeno เป็น ‘ปิดใช้งาน’ ถ้าเป็น ‘ไม่มี’ ให้ทำขั้นตอนกู้คืนด้านล่าง |
| หลังล็อกนานตัวตรวจหยุด | ใน ColorOS อนุญาตกิจกรรมพื้นหลังและการเริ่มอัตโนมัติของ PadCTS และนำออกจาก App Quick Freeze ในตั้งค่า → แบตเตอรี่ เปิดแอปใหม่แล้วตรวจสถานะตัวตรวจและสิทธิ์รูท |
| ปิดแล้วเปิดเครื่องไม่ทำงาน | เปิดรูทชั่วคราวใหม่อีกครั้ง ตรวจสิทธิ์ KernelSU แล้วเปิดตัวตรวจ ไม่ต้องติดตั้งแอปใหม่ |
| ติดตั้งอัปเดตถูกบล็อก | ในการ์ด UPDATE กด `[เปิดการตั้งค่า]` แล้วอนุญาต ‘ติดตั้งแอปที่ไม่รู้จัก’ ให้ PadCTS หาก SHA-256 ไม่ตรงจะหยุดติดตั้งและไม่ทิ้งไฟล์ |

**กู้คืนเมื่อ Breeno แสดง ‘ไม่มี’** — เชื่อมต่อ ADB จาก PC แล้วรันคำสั่งตามลำดับ บรรทัดแรกคืน Breeno ในตัว บรรทัดที่สองปิดใช้งานสำหรับผู้ใช้หลัก

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

หลังรัน ให้กด **ตรวจสอบอีกครั้ง** ใน PadCTS และตรวจตัวเลือกท่าทาง

**กลับไปตั้งค่าเดิม** — ปิดตัวตรวจบันทึกก่อน แล้วเลือก **คืนค่าออร์จินัล** ค่าเดิมสำรองใน `/data/adb/padcts/backup.env` หากปิดแค่ตัวตรวจ การตั้งค่าผู้ช่วยเริ่มต้น Google และ Breeno จะยังอยู่

**ข้อควรทราบ**

- คง KernelSU ไว้ที่ **v3.3.1** (v3.3.2 ขึ้นไปอาจทำให้รีบูตซอฟต์เสียหาย) Breeno ‘ปิดใช้งาน’ เป็นสถานะปกติ ห้ามลบ
- ตัวตรวจและไทล์ทำงานขณะหน้าจอเปิดและปลดล็อก หากเปิดแอปตรวจอื่น (OpdCTS ฯลฯ) พร้อมกัน การทำงานอาจเกิดสองครั้ง ให้เปิดเพียงอย่างเดียว
- ทางเลือกที่ไม่ต้องรูทดูที่ [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)

</details>

<details>
<summary><b>คำถามที่พบบ่อย</b></summary>

- **ใช้แค่ไทล์ต้องปิด Breeno ไหม?** ไม่ต้อง ไทล์และปุ่มบนหน้าแรกใช้ได้โดยไม่แตะ Breeno ต้องปิด Breeno และเปิดตัวตรวจบันทึกเฉพาะเมื่อใช้การกดค้าง
- **ใช้บนรอมโกลบอลได้ไหม?** ฟีเจอร์พื้นฐาน (ไทล์ 2 แบบ·เปิดจากหน้าแรก·เรียก su·อัปเดตในแอป) ใช้ได้บนรอมโกลบอลเช่นกัน หากให้สิทธิ์ไม่สำเร็จให้เปิด 'ปิดการใช้การตรวจสอบสิทธิ์' ในตัวเลือกนักพัฒนา บน ColorOS 16.0.7+ โกลบอลเปลี่ยนชื่อเป็น 'Disable system optimization' และอาจแสดงเฉพาะ UI ภาษาอังกฤษ ให้เปลี่ยนภาษาระบบเป็น English ค้นหาแล้วเปิด ('Turn on anyway') จากนั้นเปลี่ยนกลับ
- **ปิดตัวเลือกท่าทางแล้วจะเป็นอย่างไร?** PadCTS ตรวจบันทึกการเรียกไม่ได้ การกดค้างจะไม่ทำงาน ให้เปิดตัวเลือกท่าทางไว้และปิดเฉพาะแอป Breeno
- **ลบ Breeno ได้ไหม?** ไม่ได้ ‘ปิดใช้งาน’ เป็นสถานะปกติ ห้ามลบ หากแสดง ‘ไม่มี’ ให้คืนด้วยคำสั่งกู้คืนด้านบน
- **ปิดแล้วเปิดเครื่องไม่ทำงาน** รูทชั่วคราวหลุดไป ใช้ Shark-en ทำรูทใหม่และอนุญาต PadCTS ใน KernelSU ก็ใช้ได้โดยไม่ต้องติดตั้งใหม่
- **เปิดพร้อมแอป Circle to Search อื่นได้ไหม?** แอปตรวจอื่นเช่น OpdCTS อาจทำให้ทำงานสองครั้ง ให้เปิดเพียงอย่างเดียว
- **อยากใช้โดยไม่รูท** ดูทางเลือก [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST)

</details>

<details>
<summary><b>สิทธิ์และความปลอดภัย</b></summary>

- ขอสิทธิ์ **5 รายการพอดี** — 3 รายการสำหรับตัวตรวจบันทึก Breeno แบบเลือก (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) และ 2 รายการสำหรับอัปเดตในแอป (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) ไม่มี `READ_LOGS`·`WRITE_SECURE_SETTINGS`·พื้นที่จัดเก็บภายนอก·สิทธิ์การเข้าถึง
- `INTERNET` ใช้เฉพาะตรวจและดาวน์โหลดอัปเดต ลิงก์คู่มือเปิดในเบราว์เซอร์ภายนอก แอปดาวน์โหลดเฉพาะ JSON รุ่นล่าสุดจาก GitHub กับไฟล์ APK·SHA-256
- ไฟล์อัปเดตจะบันทึกใน `cache/updates/` ของแอปเฉพาะหลังผ่าน SHA-256 และ `UpdateProvider` แบบส่วนตัวให้บริการเฉพาะ `cache/updates/PadCTS-*.apk` แบบอ่านอย่างเดียว
- ใช้เฉพาะ `su` ฮุก 0 ตัว ไม่เก็บหรือส่งข้อความบันทึกต้นฉบับที่ใดเลย ดูแลเฉพาะชนิดของอีเวนต์แบบมีโครงสร้าง

</details>

<details>
<summary><b>เอกสาร · สัญญาอนุญาต</b></summary>

- [คู่มือติดตั้งละเอียด (GUIDE-v1.0.md)](../GUIDE-v1.0.md) · [ซอฟต์แวร์ประกอบ (THIRD_PARTY_NOTICES.md)](../THIRD_PARTY_NOTICES.md)
- สัญญาอนุญาต: **GPL-3.0-only** ([LICENSE](../LICENSE))
- อ้างอิง OPD2515 รอมจีน (ColorOS 17) บนรอมโกลบอลยืนยันเฉพาะฟีเจอร์พื้นฐาน หากรอมโกลบอล ColorOS 16+ ให้สิทธิ์ไม่สำเร็จ ให้เปิด 'Disable system optimization' (ปิดการใช้การตรวจสอบสิทธิ์ อาจแสดงเฉพาะ UI ภาษาอังกฤษ) ในตัวเลือกนักพัฒนาแล้วลองใหม่

</details>

## ประวัติการเปลี่ยนแปลง

ดูประวัติทั้งหมดได้ที่ **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)** รายละเอียดรายเวอร์ชันอยู่ใน `docs/releases/`

## สัญญาอนุญาต

**GPL-3.0-only** · [LICENSE](../LICENSE) · ซอฟต์แวร์ประกอบ [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android, OPPO, OPPO Pad Mini และ ColorOS เป็นเครื่องหมายการค้าของเจ้าของแต่ละราย โปรเจกต์นี้ไม่มีความเกี่ยวข้องกับบริษัทเหล่านั้น
