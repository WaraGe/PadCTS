// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure-Java localization core for PadCTS (v0.2.2): six supported languages
 * (ko, en, zh, ja, ru, th), automatic device-locale detection with an English fallback for any
 * unsupported locale, and an in-memory translation table shared by the Android UI and the desktop
 * JVM tests.
 *
 * <p>No Android imports: the activity/service/tile layers read SharedPreferences and the device
 * locale themselves and pass the values to {@link #resolve(ChoiceStore, String)}.
 */
public final class Lang {
  /** SharedPreferences file and key the manual language choice is stored under. */
  public static final String PREFS = "ui";
  public static final String KEY = "lang";

  /** Stored value meaning "follow the device language". */
  public static final String AUTO = "system";
  /** Fallback for device locales outside the six supported languages. */
  public static final String FALLBACK = "en";

  /** Supported language codes in menu order. */
  public static final List<String> SUPPORTED =
      Collections.unmodifiableList(Arrays.asList("ko", "en", "zh", "ja", "ru", "th"));

  private static final int KO = 0, EN = 1, ZH = 2, JA = 3, RU = 4, TH = 5;

  /** Minimal preference reader so the resolve logic is testable without Android. */
  public interface ChoiceStore {
    String getString(String key, String defaultValue);
  }

  private static volatile String current = FALLBACK;

  private static final Map<String, String[]> TABLE = new LinkedHashMap<>();

  private static void row(
      String key, String ko, String en, String zh, String ja, String ru, String th) {
    TABLE.put(key, new String[] {ko, en, zh, ja, ru, th});
  }

  static {
    // ---- shared pills / states ----
    row("checking", "확인 중…", "Checking…", "检查中…", "確認中…", "Проверка…", "กำลังตรวจสอบ…");
    row("pill_allowed", "허용됨", "Allowed", "已允许", "許可済み", "Разрешено", "อนุญาตแล้ว");
    row("pill_denied", "미허용", "Not allowed", "未允许", "未許可", "Не разрешено", "ยังไม่อนุญาต");
    row("pill_on", "켜짐", "On", "开启", "オン", "Вкл.", "เปิด");
    row("pill_off", "꺼짐", "Off", "关闭", "オフ", "Выкл.", "ปิด");
    row("pill_connected", "연결됨", "Connected", "已连接", "接続済み", "Подключено", "เชื่อมต่อแล้ว");
    row("pill_need_permission", "권한 필요", "Permission needed", "需要权限", "権限が必要", "Нужны права", "ต้องขอสิทธิ์");
    row("pill_in_use", "사용 중", "Enabled", "使用中", "使用中", "Включено", "ใช้งานอยู่");
    row("pill_google_disabled", "사용 중지됨", "Disabled", "已停用", "無効", "Отключено", "ปิดใช้งาน");
    row("pill_not_installed", "설치 안 됨", "Not installed", "未安装", "未インストール", "Не установлено", "ยังไม่ได้ติดตั้ง");
    row("pill_unset", "미설정", "Not set", "未设置", "未設定", "Не задано", "ยังไม่ได้ตั้งค่า");
    row("pill_other_app", "다른 앱", "Other app", "其他应用", "他のアプリ", "Другое приложение", "แอปอื่น");
    row("pill_absent", "없음", "Absent", "不存在", "なし", "Нет", "ไม่มี");
    row("pill_inactive", "비활성", "Inactive", "已停用", "無効", "Неактивно", "ปิดใช้งาน");
    row("pill_active", "활성", "Active", "已启用", "有効", "Активно", "ใช้งาน");
    row("pill_running", "실행 중", "Running", "运行中", "実行中", "Работает", "กำลังทำงาน");
    row("pill_standby", "대기 중", "Standby", "待机中", "待機中", "В ожидании", "รอพร้อม");

    // ---- accessibility ----
    row("a11y_refresh", "상태 새로고침", "Refresh status", "刷新状态", "状態を更新", "Обновить состояние", "รีเฟรชสถานะ");
    row("a11y_check_row", "{1}, {2}, 눌러서 다시 확인", "{1}, {2}, tap to check again", "{1}，{2}，点按重新检查", "{1}、{2}、タップして再確認", "{1}, {2}, нажмите, чтобы проверить снова", "{1}, {2}, แตะเพื่อตรวจสอบอีกครั้ง");
    row("a11y_icon_selected", "{1} 아이콘, 선택됨", "{1} icon, selected", "{1} 图标，已选择", "{1} アイコン、選択中", "Значок «{1}», выбран", "ไอคอน {1} ถูกเลือก");
    row("a11y_icon_unselected", "{1} 아이콘, 눌러서 선택", "{1} icon, tap to select", "{1} 图标，点按选择", "{1} アイコン、タップして選択", "Значок «{1}», нажмите, чтобы выбрать", "ไอคอน {1} แตะเพื่อเลือก");
    row("a11y_expanded", "{1}, 펼쳐짐", "{1}, expanded", "{1}，已展开", "{1}、展開済み", "{1}, раскрыто", "{1} ขยายแล้ว");
    row("a11y_collapsed", "{1}, 접힘", "{1}, collapsed", "{1}，已折叠", "{1}、折りたたみ済み", "{1}, свёрнуто", "{1} ยุบแล้ว");
    row("a11y_lang_selected", "{1}, 선택됨", "{1}, selected", "{1}，已选择", "{1}、選択中", "{1}, выбран", "{1} ถูกเลือก");
    row("a11y_lang_unselected", "{1}, 눌러서 선택", "{1}, tap to select", "{1}，点按选择", "{1}、タップして選択", "{1}, нажмите, чтобы выбрать", "{1} แตะเพื่อเลือก");

    // ---- header / footer ----
    row("app_tagline", "서클 투 서치 · 제미나이", "Circle to Search · Gemini", "即圈即搜 · Gemini", "かこって検索 · Gemini", "Поиск по обводке · Gemini", "Circle to Search · Gemini");
    row("app_summary", "임시 루팅(su)만으로 빠른 설정 타일과 원탭 실행을 켜요. Vector·Zygisk·Xposed·런처 훅 없음.", "Quick Settings tiles and one-tap launch with temporary root (su) only. No Vector, Zygisk, Xposed or launcher hooks.", "仅靠临时 root（su）即可使用快捷设置磁贴和一键启动。没有 Vector、Zygisk、Xposed 或桌面钩子。", "一時 root（su）だけでクイック設定タイルとワンタップ実行を使えます。Vector・Zygisk・Xposed・ランチャーフックなし。", "Быстрые плитки и запуск в одно касание только с временным root (su). Без Vector, Zygisk, Xposed и хуков лаунчера.", "ใช้ไทล์การตั้งค่าด่วนและการเรียกใช้แตะครั้งเดียวด้วย root ชั่วคราว (su) เท่านั้น ไม่มี Vector, Zygisk, Xposed หรือฮุกตัวเรียกใช้");
    row("footer_credit", " · GPL-3.0-only · UI 참고: wolfdate25/ember · 로그·호출 사실 참고: JngVedere/OPD2515_CST", " · GPL-3.0-only · UI reference: wolfdate25/ember · Log/trigger facts: JngVedere/OPD2515_CST", " · GPL-3.0-only · UI 参考：wolfdate25/ember · 日志与调用事实参考：JngVedere/OPD2515_CST", " · GPL-3.0-only · UI 参考: wolfdate25/ember · ログ・呼び出し事実の参考: JngVedere/OPD2515_CST", " · GPL-3.0-only · UI: wolfdate25/ember · Факты журналов и вызовов: JngVedere/OPD2515_CST", " · GPL-3.0-only · UI อ้างอิง: wolfdate25/ember · ข้อมูลบันทึกและการเรียก: JngVedere/OPD2515_CST");
    row("theme_to_light", "라이트 테마로 전환", "Switch to light theme", "切换到浅色主题", "ライトテーマに切り替え", "Переключить на светлую тему", "สลับเป็นธีมสว่าง");
    row("theme_to_dark", "다크 테마로 전환", "Switch to dark theme", "切换到深色主题", "ダークテーマに切り替え", "Переключить на тёмную тему", "สลับเป็นธีมมืด");
    row("back_busy_toast", "작업이 진행 중이에요. 끝날 때까지 기다려 주세요.", "Work in progress. Please wait until it finishes.", "任务正在进行中，请等待完成。", "処理中です。終わるまでお待ちください。", "Идёт работа. Подождите до завершения.", "กำลังดำเนินการ โปรดรอจนเสร็จ");

    // ---- STATUS card ----
    row("status_title", "지금 상태", "Current status", "当前状态", "現在の状態", "Текущее состояние", "สถานะปัจจุบัน");
    row("status_summary", "항목을 누르면 그 항목을 바로 다시 확인하고, 부족하면 고치는 방법을 안내해요.", "Tap an item to re-check it right away; if something is missing, you'll see how to fix it.", "点按项目可立即重新检查；如有不足，会提示修复方法。", "項目をタップするとすぐに再確認し、不足があれば直し方を案内します。", "Нажмите на пункт, чтобы сразу перепроверить его; если чего-то не хватает, появится подсказка, как исправить.", "แตะรายการเพื่อตรวจสอบซ้ำทันที และหากยังไม่พร้อมจะแนะนำวิธีแก้ไข");
    row("status_checking_badge", "점검 중…", "Checking…", "检查中…", "確認中…", "Проверка…", "กำลังตรวจสอบ…");
    row("status_loading_caption", "상태를 확인하는 중…", "Reading status…", "正在检查状态…", "状態を確認中…", "Чтение состояния…", "กำลังตรวจสอบสถานะ…");
    row("root_guide", "Shark-en v2.6.1로 임시 루팅하고 KernelSU v3.3.1에서 PadCTS의 su 요청을 허용하세요.", "Temporarily root with Shark-en v2.6.1 and allow PadCTS's su request in KernelSU v3.3.1.", "请用 Shark-en v2.6.1 临时 root，并在 KernelSU v3.3.1 中允许 PadCTS 的 su 请求。", "Shark-en v2.6.1 で一時 root し、KernelSU v3.3.1 で PadCTS の su リクエストを許可してください。", "Временно получите root через Shark-en v2.6.1 и разрешите запрос su для PadCTS в KernelSU v3.3.1.", "ทำ root ชั่วคราวด้วย Shark-en v2.6.1 และอนุญาตคำขอ su ของ PadCTS ใน KernelSU v3.3.1");
    row("status_root_needed_title", "임시 루팅(su)이 필요해요", "Temporary root (su) is required", "需要临时 root（su）", "一時 root（su）が必要です", "Нужен временный root (su)", "ต้องมี root ชั่วคราว (su)");
    row("status_read_failed_title", "상태 확인 실패", "Could not read status", "状态检查失败", "状態の確認に失敗", "Не удалось прочитать состояние", "ตรวจสอบสถานะไม่สำเร็จ");
    row("status_google_disabled_title", "HeyTap 앱스토어가 Google 앱을 비활성화했을 수 있어요", "HeyTap App Market may have disabled the Google app", "HeyTap 应用商店可能已停用 Google 应用", "HeyTap アプリストアが Google アプリを無効にした可能性があります", "HeyTap App Market мог отключить приложение Google", "HeyTap App Market อาจปิดใช้งานแอป Google ไปแล้ว");
    row("status_google_disabled_body", "사용 중지된 Google 패키지: {1}\nSETUP의 [Google 앱 사용 설정] 또는 [순정 복구] 뒤 다시 확인하세요.", "Disabled Google packages: {1}\nUse [Enable Google app] or [Restore stock] in SETUP, then check again.", "已停用的 Google 软件包：{1}\n请使用 SETUP 中的[启用 Google 应用]或[恢复原厂]后再检查。", "無効になっている Google パッケージ: {1}\nSETUP の [Google アプリを有効にする] または [純正に復元] の後に再確認してください。", "Отключённые пакеты Google: {1}\nНажмите [Включить приложение Google] или [Восстановить заводские] в SETUP и проверьте снова.", "แพ็กเกจ Google ที่ถูกปิดใช้งาน: {1}\nกด [เปิดใช้งานแอป Google] หรือ [คืนค่าต้นฉบับ] ใน SETUP แล้วตรวจสอบอีกครั้ง");
    row("status_market_caption", "HeyTap 앱스토어 점검은 읽기 전용이에요. 백그라운드에서 다른 앱을 강제로 끄지 않아요.", "The HeyTap App Market check is read-only. It never force-stops other apps in the background.", "HeyTap 应用商店检查为只读，不会在后台强制关闭其他应用。", "HeyTap アプリストアの確認は読み取り専用です。バックグラウンドで他のアプリを強制終了しません。", "Проверка HeyTap App Market только на чтение: приложения в фоне принудительно не закрываются.", "การตรวจสอบ HeyTap App Market เป็นแบบอ่านอย่างเดียว ไม่บังคับปิดแอปอื่นในเบื้องหลัง");
    row("status_refresh_caption", "각 항목을 누르면 그 항목만 다시 확인해요. 오른쪽 위 새로고침은 전체를 다시 읽어요.", "Tap an item to re-check only that item. The refresh button at the top right re-reads everything.", "点按项目只会重新检查该项目；右上角刷新会重新读取全部。", "項目をタップするとその項目だけ再確認します。右上の更新は全体を読み直します。", "Нажатие на пункт перепроверяет только его. Кнопка обновления справа вверху перечитывает всё.", "แตะรายการเพื่อตรวจสอบเฉพาะรายการนั้น ปุ่มรีเฟรชมุมขวาบนจะอ่านทั้งหมดใหม่");
    row("fix_open_notification_settings", "알림 설정 열기", "Open notification settings", "打开通知设置", "通知設定を開く", "Открыть настройки уведомлений", "เปิดการตั้งค่าการแจ้งเตือน");
    row("fix_open_market_settings", "HeyTap 앱스토어 설정 열기", "Open HeyTap App Market settings", "打开 HeyTap 应用商店设置", "HeyTap アプリストアの設定を開く", "Открыть настройки HeyTap App Market", "เปิดการตั้งค่า HeyTap App Market");
    row("item_root", "임시 루팅 (su)", "Temporary root (su)", "临时 root（su）", "一時 root（su）", "Временный root (su)", "root ชั่วคราว (su)");
    row("item_notif", "알림 권한", "Notification permission", "通知权限", "通知の権限", "Разрешение на уведомления", "สิทธิ์การแจ้งเตือน");
    row("item_google", "Google 앱", "Google app", "Google 应用", "Google アプリ", "Приложение Google", "แอป Google");
    row("item_assistant", "기본 어시스턴트", "Default assistant", "默认助理", "デフォルトのアシスタント", "Ассистент по умолчанию", "ผู้ช่วยเริ่มต้น");
    row("item_screen", "화면 읽기", "Screen reading", "屏幕读取", "画面読み取り", "Чтение экрана", "การอ่านหน้าจอ");
    row("item_breeno", "Breeno", "Breeno", "Breeno", "Breeno", "Breeno", "Breeno");
    row("item_market", "HeyTap 앱스토어", "HeyTap App Market", "HeyTap 应用商店", "HeyTap アプリストア", "HeyTap App Market", "HeyTap App Market");
    row("item_watch", "Breeno 로그 감시", "Breeno log watcher", "Breeno 日志监视", "Breeno ログ監視", "Наблюдение за журналом Breeno", "ตัวเฝ้าดูบันทึก Breeno");
    row("item_warm", "빠른 호출", "Fast call", "快速调用", "高速呼び出し", "Быстрый вызов", "การเรียกเร็ว");

    // ---- STATUS checklist rows ----
    row("sc_root_ok_title", "임시 루팅 (su) 연결됨", "Temporary root (su) connected", "临时 root（su）已连接", "一時 root（su）接続済み", "Временный root (su) подключён", "root ชั่วคราว (su) เชื่อมต่อแล้ว");
    row("sc_root_ok_msg", "su 명령이 정상 동작해요. SETUP과 TRIGGERS를 쓸 수 있어요.", "su commands work. SETUP and TRIGGERS are available.", "su 命令正常，可使用 SETUP 和 TRIGGERS。", "su コマンドが正常に動作しています。SETUP と TRIGGERS を使えます。", "Команды su работают. Доступны SETUP и TRIGGERS.", "คำสั่ง su ทำงานได้ ใช้ SETUP และ TRIGGERS ได้");
    row("sc_notif_granted_title", "알림 권한이 허용됐어요", "Notification permission granted", "通知权限已允许", "通知の権限が許可されました", "Разрешение на уведомления предоставлено", "อนุญาตสิทธิ์การแจ้งเตือนแล้ว");
    row("sc_notif_granted_msg", "감시 알림과 결과 알림을 표시할 수 있어요.", "Watcher and result notifications can be shown.", "可以显示监视和结果通知。", "監視通知と結果通知を表示できます。", "Можно показывать уведомления наблюдения и результата.", "สามารถแสดงการแจ้งเตือนตัวเฝ้าดูและผลลัพธ์ได้");
    row("sc_notif_perm_ok_off_title", "권한은 허용됐지만 알림이 꺼져 있어요", "Permission is allowed, but notifications are off", "权限已允许，但通知已关闭", "権限は許可されていますが通知がオフです", "Разрешение есть, но уведомления отключены", "อนุญาตสิทธิ์แล้วแต่การแจ้งเตือนปิดอยู่");
    row("sc_notif_perm_ok_off_msg", "알림 설정 화면에서 PadCTS 알림을 켜 주세요.", "Turn on PadCTS notifications in notification settings.", "请在通知设置中开启 PadCTS 通知。", "通知設定で PadCTS の通知をオンにしてください。", "Включите уведомления PadCTS в настройках уведомлений.", "เปิดการแจ้งเตือน PadCTS ในการตั้งค่าการแจ้งเตือน");
    row("sc_notif_denied_title", "알림 권한이 허용되지 않았어요", "Notification permission not granted", "通知权限未允许", "通知の権限が許可されていません", "Разрешение на уведомления не предоставлено", "ยังไม่ได้อนุญาตสิทธิ์การแจ้งเตือน");
    row("sc_notif_denied_msg", "알림 없이도 감시는 동작해요. 행을 다시 누르면 권한을 다시 요청하거나 알림 설정 화면을 열게요.", "The watcher still works without notifications. Tap the row again to request permission again or open notification settings.", "即使没有通知，监视也能运行。再次点按该行可重新请求权限或打开通知设置。", "通知がなくても監視は動作します。行をもう一度タップすると、権限の再要求または通知設定画面を開きます。", "Наблюдение работает и без уведомлений. Нажмите на строку снова, чтобы запросить разрешение или открыть настройки уведомлений.", "ตัวเฝ้าดูยังทำงานได้แม้ไม่มีการแจ้งเตือน แตะแถวอีกครั้งเพื่อขอสิทธิ์หรือเปิดการตั้งค่าการแจ้งเตือน");
    row("sc_settings_open_failed_title", "설정 화면을 열지 못했어요", "Could not open settings", "无法打开设置界面", "設定画面を開けませんでした", "Не удалось открыть настройки", "เปิดหน้าการตั้งค่าไม่สำเร็จ");
    row("sc_settings_open_failed_msg", "시스템 설정 > 앱 > PadCTS > 알림에서 직접 허용해 주세요.", "Allow it manually in System settings > Apps > PadCTS > Notifications.", "请在 系统设置 > 应用 > PadCTS > 通知 中手动允许。", "システム設定 > アプリ > PadCTS > 通知 で手動で許可してください。", "Разрешите вручную: Настройки > Приложения > PadCTS > Уведомления.", "อนุญาตด้วยตนเองที่ การตั้งค่าระบบ > แอป > PadCTS > การแจ้งเตือน");
    row("sc_notif_off_title", "알림이 꺼져 있어요", "Notifications are off", "通知已关闭", "通知がオフです", "Уведомления отключены", "การแจ้งเตือนปิดอยู่");
    row("sc_notif_off_msg", "시스템 알림 설정에서 PadCTS 알림을 켜 주세요. (감시 자체는 계속 동작해요.)", "Turn on PadCTS notifications in system notification settings. (The watcher keeps working.)", "请在系统通知设置中开启 PadCTS 通知。（监视本身仍会运行。）", "システムの通知設定で PadCTS の通知をオンにしてください。(監視自体は動作を続けます)", "Включите уведомления PadCTS в системных настройках. (Наблюдение продолжает работать.)", "เปิดการแจ้งเตือน PadCTS ในการตั้งค่าการแจ้งเตือนของระบบ (ตัวเฝ้าดูยังทำงานต่อไป)");
    row("sc_notif_need_title", "알림 권한이 필요해요", "Notification permission is needed", "需要通知权限", "通知の権限が必要です", "Нужно разрешение на уведомления", "ต้องมีสิทธิ์การแจ้งเตือน");
    row("sc_notif_settings_msg", "알림 설정 화면에서 PadCTS 알림을 허용으로 바꿔 주세요.", "Allow PadCTS notifications in notification settings.", "请在通知设置中将 PadCTS 通知设为允许。", "通知設定で PadCTS の通知を許可に変えてください。", "Разрешите уведомления PadCTS в настройках уведомлений.", "เปลี่ยนการแจ้งเตือน PadCTS เป็นอนุญาตในการตั้งค่าการแจ้งเตือน");
    row("sc_loading_title", "상태를 읽는 중이에요", "Reading status", "正在读取状态", "状態を読み込み中です", "Чтение состояния", "กำลังอ่านสถานะ");
    row("sc_loading_msg", "잠시 후 항목을 다시 눌러 확인하세요.", "Tap the item again in a moment to check.", "请稍后再次点按项目进行检查。", "少し待ってから項目をもう一度タップして確認してください。", "Через мгновение нажмите на пункт снова.", "แตะรายการอีกครั้งในอีกสักครู่เพื่อตรวจสอบ");
    row("sc_notif_ready_title", "알림 권한 허용됨", "Notification permission allowed", "通知权限已允许", "通知の権限は許可済み", "Разрешение на уведомления есть", "อนุญาตสิทธิ์การแจ้งเตือนแล้ว");
    row("sc_notif_ready_msg_pre33", "알림이 켜져 있어요. 감시 알림과 결과 알림을 표시할 수 있어요.", "Notifications are on. Watcher and result notifications can be shown.", "通知已开启，可以显示监视和结果通知。", "通知がオンです。監視通知と結果通知を表示できます。", "Уведомления включены. Можно показывать уведомления наблюдения и результата.", "การแจ้งเตือนเปิดอยู่ สามารถแสดงการแจ้งเตือนตัวเฝ้าดูและผลลัพธ์ได้");
    row("sc_notif_ready_msg", "알림 권한이 허용되어 있어요. 감시 알림과 결과 알림을 표시할 수 있어요.", "Notification permission is allowed. Watcher and result notifications can be shown.", "通知权限已允许，可以显示监视和结果通知。", "通知の権限が許可されています。監視通知と結果通知を表示できます。", "Разрешение на уведомления предоставлено. Можно показывать уведомления наблюдения и результата.", "ได้รับอนุญาตสิทธิ์การแจ้งเตือนแล้ว สามารถแสดงการแจ้งเตือนตัวเฝ้าดูและผลลัพธ์ได้");
    row("sc_notif_request_msg", "알림 권한 요청 창에서 [허용]을 눌러 주세요.", "Tap [Allow] in the notification permission dialog.", "请在通知权限请求窗口中点按[允许]。", "通知権限のリクエスト画面で [許可] を押してください。", "Нажмите [Разрешить] в окне запроса разрешения на уведомления.", "กด [อนุญาต] ในหน้าต่างขอสิทธิ์การแจ้งเตือน");
    row("sc_google_missing_title", "Google 앱이 설치되어 있지 않아요", "Google app is not installed", "未安装 Google 应用", "Google アプリがインストールされていません", "Приложение Google не установлено", "ยังไม่ได้ติดตั้งแอป Google");
    row("sc_google_missing_msg", "com.google.android.googlequicksearchbox 패키지가 필요해요. Play 스토어에서 Google 앱을 설치하세요.", "The com.google.android.googlequicksearchbox package is required. Install Google app from Play Store.", "需要 com.google.android.googlequicksearchbox 软件包。请从 Play 商店安装 Google 应用。", "com.google.android.googlequicksearchbox パッケージが必要です。Play ストアから Google アプリをインストールしてください。", "Требуется пакет com.google.android.googlequicksearchbox. Установите приложение Google из Play Store.", "ต้องมีแพ็กเกจ com.google.android.googlequicksearchbox ติดตั้งแอป Google จาก Play Store");
    row("sc_google_disabled_title", "Google 앱이 사용 중지되어 있어요", "Google app is disabled", "Google 应用已停用", "Google アプリが無効になっています", "Приложение Google отключено", "แอป Google ถูกปิดใช้งานอยู่");
    row("sc_google_disabled_msg", "SETUP의 [Google 앱 사용 설정]을 누르세요.", "Tap [Enable Google app] in SETUP.", "请点按 SETUP 中的[启用 Google 应用]。", "SETUP の [Google アプリを有効にする] を押してください。", "Нажмите [Включить приложение Google] в SETUP.", "กด [เปิดใช้งานแอป Google] ใน SETUP");
    row("sc_google_ok_title", "Google 앱 사용 중", "Google app enabled", "Google 应用使用中", "Google アプリ使用中", "Приложение Google включено", "กำลังใช้แอป Google");
    row("sc_google_ok_msg", "서클 투 서치·제미나이가 Google 앱을 통해 호출돼요.", "Circle to Search and Gemini are launched through the Google app.", "即圈即搜和 Gemini 通过 Google 应用调用。", "かこって検索と Gemini は Google アプリを通じて呼び出されます。", "Поиск по обводке и Gemini запускаются через приложение Google.", "Circle to Search และ Gemini ถูกเรียกผ่านแอป Google");
    row("sc_assist_google_title", "기본 어시스턴트: Google", "Default assistant: Google", "默认助理：Google", "デフォルトのアシスタント: Google", "Ассистент по умолчанию: Google", "ผู้ช่วยเริ่มต้น: Google");
    row("sc_assist_google_msg", "Google이 기본 디지털 어시스턴트로 지정되어 있어요.", "Google is set as the default digital assistant.", "Google 已设为默认数字助理。", "Google がデフォルトのデジタルアシスタントに設定されています。", "Google назначен ассистентом по умолчанию.", "Google ถูกตั้งเป็นผู้ช่วยดิจิทัลเริ่มต้นแล้ว");
    row("sc_assist_unset_title", "기본 어시스턴트가 미설정이에요", "Default assistant is not set", "未设置默认助理", "デフォルトのアシスタントが未設定です", "Ассистент по умолчанию не задан", "ยังไม่ได้ตั้งค่าผู้ช่วยเริ่มต้น");
    row("sc_assist_other_title", "다른 앱이 기본 어시스턴트예요", "Another app is the default assistant", "其他应用是默认助理", "他のアプリがデフォルトのアシスタントです", "Другое приложение — ассистент по умолчанию", "แอปอื่นเป็นผู้ช่วยเริ่มต้นอยู่");
    row("sc_assist_need_google_msg", "SETUP의 [Google 기본 어시스턴트로 설정]을 누르세요.", "Tap [Set Google as default assistant] in SETUP.", "请点按 SETUP 中的[设为默认 Google 助理]。", "SETUP の [Google をデフォルトのアシスタントに設定] を押してください。", "Нажмите [Назначить Google ассистентом] в SETUP.", "กด [ตั้ง Google เป็นผู้ช่วยเริ่มต้น] ใน SETUP");
    row("sc_screen_on_title", "화면 읽기 켜짐", "Screen reading on", "屏幕读取已开启", "画面読み取りオン", "Чтение экрана включено", "การอ่านหน้าจอเปิดอยู่");
    row("sc_screen_on_msg", "Assistant can see the screen(화면 텍스트·스크린샷)이 켜져 있어요.", "Assistant can see the screen (screen text and screenshots) is on.", "已开启 Assistant can see the screen（屏幕文字与截图）。", "Assistant can see the screen（画面テキスト・スクリーンショット）がオンです。", "Параметр Assistant can see the screen (текст экрана и снимки) включён.", "Assistant can see the screen (ข้อความหน้าจอและภาพหน้าจอ) เปิดอยู่");
    row("sc_screen_off_title", "화면 읽기가 꺼져 있어요", "Screen reading is off", "屏幕读取已关闭", "画面読み取りがオフです", "Чтение экрана отключено", "การอ่านหน้าจอปิดอยู่");
    row("sc_screen_off_msg", "SETUP의 [화면 읽기 켜기 (Assistant can see the screen)]를 누르세요.", "Tap [Turn on screen reading (Assistant can see the screen)] in SETUP.", "请点按 SETUP 中的[开启屏幕读取（Assistant can see the screen）]。", "SETUP の [画面読み取りをオン (Assistant can see the screen)] を押してください。", "Нажмите [Включить чтение экрана (Assistant can see the screen)] в SETUP.", "กด [เปิดการอ่านหน้าจอ (Assistant can see the screen)] ใน SETUP");
    row("sc_breeno_absent_title", "Breeno 앱이 없어요", "Breeno app is not present", "没有 Breeno 应用", "Breeno アプリがありません", "Приложение Breeno отсутствует", "ไม่มีแอป Breeno");
    row("sc_breeno_absent_msg", "하단 바 감지는 불가능하고 전원 버튼 길게 누르기 감지만 동작해요.", "Bottom-bar detection is unavailable; only power-button long-press detection works.", "无法检测底部导航栏，仅长按电源键的检测可用。", "下部バーの検知は不可で、電源ボタン長押しの検知のみ動作します。", "Обнаружение нижней панели недоступно; работает только долгое нажатие кнопки питания.", "ตรวจสอบแถบด้านล่างไม่ได้ ใช้งานได้เฉพาะการตรวจจับการกดปุ่มเปิดปิดค้าง");
    row("sc_breeno_disabled_title", "Breeno 비활성 (원하는 상태)", "Breeno disabled (desired)", "Breeno 已停用（理想状态）", "Breeno 無効（望ましい状態）", "Breeno отключён (как нужно)", "ปิดใช้งาน Breeno (ตามที่ต้องการ)");
    row("sc_breeno_disabled_msg", "하단 바 길게 누르기 감지가 동작할 수 있어요.", "Bottom-bar long-press detection can work.", "长按底部导航栏的检测可以工作。", "下部バー長押しの検知が動作できます。", "Обнаружение долгого нажатия нижней панели может работать.", "การตรวจจับการกดแถบด้านล่างค้างทำงานได้");
    row("sc_breeno_enabled_title", "Breeno가 활성 상태예요", "Breeno is enabled", "Breeno 处于启用状态", "Breeno が有効です", "Breeno включён", "Breeno เปิดใช้งานอยู่");
    row("sc_breeno_enabled_msg", "하단 바 감지를 쓰려면 SETUP의 [Breeno 비활성화]를 누르세요. 전원 버튼 감지는 Breeno 상태와 무관해요.", "To use bottom-bar detection, tap [Disable Breeno] in SETUP. Power-button detection works regardless of Breeno.", "要使用底部导航栏检测，请点按 SETUP 中的[停用 Breeno]。电源键检测与 Breeno 状态无关。", "下部バー検知を使うには SETUP の [Breeno を無効にする] を押してください。電源ボタン検知は Breeno の状態と無関係です。", "Чтобы использовать обнаружение нижней панели, нажмите [Отключить Breeno] в SETUP. Долгое нажатие кнопки питания не зависит от Breeno.", "หากต้องการใช้การตรวจสอบแถบด้านล่าง ให้กด [ปิดใช้งาน Breeno] ใน SETUP การตรวจจับปุ่มเปิดปิดไม่ขึ้นกับสถานะ Breeno");
    row("sc_market_absent_title", "HeyTap 앱스토어가 없어요", "HeyTap App Market is not present", "没有 HeyTap 应用商店", "HeyTap アプリストアがありません", "HeyTap App Market отсутствует", "ไม่มี HeyTap App Market");
    row("sc_market_absent_msg", "Google 앱을 다시 끄는 감시 대상이 없어요.", "There is nothing for it to disable again.", "没有会再次停用 Google 应用的对象。", "Google アプリを再び無効にする監視対象がありません。", "Некому снова отключать приложение Google.", "ไม่มีเป้าหมายที่จะปิดใช้งานแอป Google อีก");
    row("sc_market_ok_title", "HeyTap 앱스토어 활성", "HeyTap App Market active", "HeyTap 应用商店已启用", "HeyTap アプリストア有効", "HeyTap App Market активен", "HeyTap App Market ใช้งานอยู่");
    row("sc_market_ok_msg", "Google 앱을 비활성화하지 않았는지 읽기 전용으로 점검해요.", "Read-only check that it has not disabled the Google app.", "以只读方式检查是否停用了 Google 应用。", "Google アプリを無効にしていないかを読み取り専用で確認します。", "Проверка только на чтение: не отключён ли Google.", "ตรวจสอบแบบอ่านอย่างเดียวว่าไม่ได้ปิดใช้งานแอป Google");
    row("sc_market_disabled_title", "HeyTap 앱스토어가 비활성 상태예요", "HeyTap App Market is disabled", "HeyTap 应用商店已停用", "HeyTap アプリストアが無効です", "HeyTap App Market отключён", "HeyTap App Market ถูกปิดใช้งานอยู่");
    row("sc_market_disabled_msg", "Google 앱을 다시 켜 두세요. 필요하면 앱 설정 화면에서 HeyTap 앱스토어를 사용으로 바꿀 수 있어요.", "Enable the Google app again. If needed, enable HeyTap App Market in its app settings screen.", "请重新启用 Google 应用。如有需要，可在应用设置中将 HeyTap 应用商店改为启用。", "Google アプリを再度オンにしてください。必要ならアプリ設定画面で HeyTap アプリストアを使用可にできます。", "Снова включите приложение Google. При необходимости включите HeyTap App Market в настройках приложения.", "เปิดใช้งานแอป Google อีกครั้ง หากจำเป็นสามารถเปิด HeyTap App Market ในการตั้งค่าแอปได้");
    row("sc_watch_on_title", "Breeno 로그 감시 실행 중", "Breeno log watcher running", "Breeno 日志监视运行中", "Breeno ログ監視を実行中", "Наблюдение за журналом Breeno работает", "ตัวเฝ้าดูบันทึก Breeno กำลังทำงาน");
    row("sc_watch_on_msg", "알림의 [끄기] 또는 TRIGGERS 버튼으로 한 번에 끌 수 있어요.", "Turn it off at once with [Stop] in the notification or the TRIGGERS button.", "可通过通知中的[停止]或 TRIGGERS 按钮一次关闭。", "通知の [停止] または TRIGGERS のボタンで一気にオフにできます。", "Отключите сразу кнопкой [Выкл.] в уведомлении или кнопкой в TRIGGERS.", "ปิดได้ทันทีด้วย [ปิด] ในการแจ้งเตือนหรือปุ่มใน TRIGGERS");
    row("sc_watch_off_title", "Breeno 로그 감시가 꺼져 있어요", "Breeno log watcher is off", "Breeno 日志监视已关闭", "Breeno ログ監視がオフです", "Наблюдение за журналом Breeno отключено", "ตัวเฝ้าดูบันทึก Breeno ปิดอยู่");
    row("sc_watch_off_msg", "TRIGGERS의 [Breeno 로그 감시 켜기]를 누르면 하단 바·전원 버튼 길게 누르기를 감지해요.", "Tap [Turn on Breeno log watcher] in TRIGGERS to detect bottom-bar and power-button long presses.", "点按 TRIGGERS 中的[开启 Breeno 日志监视]即可检测长按底部导航栏和电源键。", "TRIGGERS の [Breeno ログ監視をオン] を押すと、下部バー・電源ボタンの長押しを検知します。", "Нажмите [Включить наблюдение за журналом Breeno] в TRIGGERS, чтобы обнаруживать долгие нажатия нижней панели и кнопки питания.", "กด [เปิดตัวเฝ้าดูบันทึก Breeno] ใน TRIGGERS เพื่อตรวจจับการกดแถบด้านล่างและปุ่มเปิดปิดค้าง");
    row("sc_warm_ready_title", "빠른 호출: 대기 중", "Fast call: standby", "快速调用：待机中", "高速呼び出し: 待機中", "Быстрый вызов: в ожидании", "การเรียกเร็ว: รอพร้อม");
    row("sc_warm_ready_msg", "상주 워밍업 헬퍼가 바인더를 잡아 두어 감지 즉시 파이프 한 줄로 호출해요.", "The resident warm-up helper holds the binder, so one pipe line launches immediately upon detection.", "常驻预热助手已持有 binder，检测到时可立即通过一行管道调用。", "常駐ウォームアップヘルパーがバインダーを保持し、検知と同時にパイプ1行で呼び出します。", "Постоянный прогретый помощник держит binder и запускает вызов одной строкой в канал сразу после обнаружения.", "ตัวช่วยอุ่นเครื่องที่ทำงานอยู่ถือ binder ไว้ จึงเรียกได้ทันทีด้วยข้อความเดียวในไปป์เมื่อตรวจพบ");
    row("sc_warm_loading_title", "빠른 호출 상태를 읽는 중이에요", "Reading fast-call status", "正在读取快速调用状态", "高速呼び出しの状態を読み込み中です", "Чтение состояния быстрого вызова", "กำลังอ่านสถานะการเรียกเร็ว");
    row("sc_warm_off_title", "빠른 호출: 꺼짐", "Fast call: off", "快速调用：关闭", "高速呼び出し: オフ", "Быстрый вызов: выкл.", "การเรียกเร็ว: ปิด");
    row("sc_warm_orphan_msg", "상주 헬퍼 PID가 남아 있지만 이 앱이 연결하고 있지 않아요. 감시를 껐다 켜면 정리돼요.", "A resident helper PID remains, but this app is not connected to it. Turn the watcher off and on to clean it up.", "残留了常驻助手 PID，但本应用未连接。关闭再开启监视即可清理。", "常駐ヘルパーの PID が残っていますが、このアプリは接続していません。監視をオフにしてオンにすると整理されます。", "Остался PID постоянного помощника, но приложение к нему не подключено. Выключите и снова включите наблюдение, чтобы очистить.", "ยังมี PID ของตัวช่วยที่ทำงานอยู่ แต่แอปนี้ไม่ได้เชื่อมต่อ ปิดแล้วเปิดตัวเฝ้าดูอีกครั้งเพื่อล้าง");
    row("sc_warm_off_msg", "Breeno 로그 감시를 켜면 상주 헬퍼가 함께 대기해요. 감시 없이 원탭·타일은 원샷 호출로 동작해요.", "Turning on the Breeno log watcher starts the resident helper in standby. Without it, one-tap and tiles use a one-shot call.", "开启 Breeno 日志监视时，常驻助手会一起待机。没有监视时，一键和磁贴使用单次调用。", "Breeno ログ監視をオンにすると常駐ヘルパーも待機します。監視なしのワンタップ・タイルはワンショット呼び出しで動作します。", "При включении наблюдения за журналом Breeno постоянный помощник тоже переходит в ожидание. Без наблюдения кнопки и плитки используют одиночный вызов.", "เมื่อเปิดตัวเฝ้าดูบันทึก Breeno ตัวช่วยที่ทำงานอยู่จะรอพร้อมด้วย หากไม่เปิดตัวเฝ้าดู ปุ่มแตะครั้งเดียวและไทล์จะเรียกแบบครั้งเดียว");
    row("badge_ready", "{1}/{2} 준비됨", "{1}/{2} ready", "{1}/{2} 已就绪", "{1}/{2} 準備完了", "{1}/{2} готово", "พร้อม {1}/{2}");

    // ---- SETUP card ----
    row("setup_title", "원클릭 설정 & 순정 복구", "One-tap setup & restore stock", "一键设置与恢复原厂", "ワンクリック設定と純正復元", "Настройка в один клик и восстановление", "ตั้งค่าในคลิกเดียวและคืนค่าต้นฉบับ");
    row("setup_summary", "바꾸기 전에 현재 값을 /data/adb/padcts/backup.env에 저장하고, [순정 복구]로 그대로 되돌려요.", "Current values are saved to /data/adb/padcts/backup.env before any change, and [Restore stock] puts them back exactly.", "更改前会把当前值保存到 /data/adb/padcts/backup.env，[恢复原厂] 可原样还原。", "変更前に現在の値を /data/adb/padcts/backup.env に保存し、[純正に復元] でそのまま戻します。", "Перед изменением текущие значения сохраняются в /data/adb/padcts/backup.env, а [Восстановить заводские] возвращает их как было.", "ก่อนเปลี่ยนแปลงจะบันทึกค่าปัจจุบันไว้ที่ /data/adb/padcts/backup.env และ [คืนค่าต้นฉบับ] จะคืนค่าให้เหมือนเดิม");
    row("done_title", "완료", "Done", "完成", "完了", "Готово", "เสร็จสิ้น");
    row("problem_title", "문제가 생겼어요", "Something went wrong", "出了问题", "問題が発生しました", "Возникла проблема", "เกิดปัญหา");
    row("setup_assistant_done", "✓ Google이 기본 어시스턴트", "✓ Google is the default assistant", "✓ Google 是默认助理", "✓ Google がデフォルトのアシスタント", "✓ Google — ассистент по умолчанию", "✓ Google เป็นผู้ช่วยเริ่มต้น");
    row("setup_assistant_btn", "Google 기본 어시스턴트로 설정", "Set Google as default assistant", "设为默认 Google 助理", "Google をデフォルトのアシスタントに設定", "Назначить Google ассистентом", "ตั้ง Google เป็นผู้ช่วยเริ่มต้น");
    row("setup_assistant_busy", "Google 기본 어시스턴트로 설정 중…", "Setting Google as default assistant…", "正在设为默认 Google 助理…", "Google をデフォルトのアシスタントに設定中…", "Назначение Google ассистентом…", "กำลังตั้ง Google เป็นผู้ช่วยเริ่มต้น…");
    row("setup_assistant_need_google", "Google 앱을 먼저 설치·사용 설정해야 어시스턴트로 지정할 수 있어요.", "Install and enable the Google app first to set it as the assistant.", "请先安装并启用 Google 应用，才能设为助理。", "アシスタントに指定するには、先に Google アプリをインストールして有効にしてください。", "Сначала установите и включите приложение Google, чтобы назначить его ассистентом.", "ติดตั้งและเปิดใช้งานแอป Google ก่อนจึงจะตั้งเป็นผู้ช่วยได้");
    row("setup_screen_off_btn", "화면 읽기 끄기", "Turn off screen reading", "关闭屏幕读取", "画面読み取りをオフ", "Отключить чтение экрана", "ปิดการอ่านหน้าจอ");
    row("setup_screen_on_btn", "화면 읽기 켜기 (Assistant can see the screen)", "Turn on screen reading (Assistant can see the screen)", "开启屏幕读取（Assistant can see the screen）", "画面読み取りをオン (Assistant can see the screen)", "Включить чтение экрана (Assistant can see the screen)", "เปิดการอ่านหน้าจอ (Assistant can see the screen)");
    row("setup_screen_off_busy", "화면 읽기 끄는 중…", "Turning off screen reading…", "正在关闭屏幕读取…", "画面読み取りをオフにしています…", "Отключение чтения экрана…", "กำลังปิดการอ่านหน้าจอ…");
    row("setup_screen_on_busy", "화면 읽기 켜는 중…", "Turning on screen reading…", "正在开启屏幕读取…", "画面読み取りをオンにしています…", "Включение чтения экрана…", "กำลังเปิดการอ่านหน้าจอ…");
    row("setup_google_enable_btn", "Google 앱 사용 설정", "Enable Google app", "启用 Google 应用", "Google アプリを有効にする", "Включить приложение Google", "เปิดใช้งานแอป Google");
    row("setup_google_enable_busy", "Google 앱 사용 설정 중…", "Enabling Google app…", "正在启用 Google 应用…", "Google アプリを有効にしています…", "Включение приложения Google…", "กำลังเปิดใช้งานแอป Google…");
    row("setup_breeno_enable_btn", "Breeno 다시 활성화", "Re-enable Breeno", "重新启用 Breeno", "Breeno を再度有効にする", "Снова включить Breeno", "เปิดใช้งาน Breeno อีกครั้ง");
    row("setup_breeno_disable_btn", "Breeno 비활성화", "Disable Breeno", "停用 Breeno", "Breeno を無効にする", "Отключить Breeno", "ปิดใช้งาน Breeno");
    row("setup_breeno_enable_busy", "Breeno 다시 활성화 중…", "Re-enabling Breeno…", "正在重新启用 Breeno…", "Breeno を再度有効にしています…", "Повторное включение Breeno…", "กำลังเปิดใช้งาน Breeno อีกครั้ง…");
    row("setup_breeno_disable_busy", "Breeno 비활성화 중…", "Disabling Breeno…", "正在停用 Breeno…", "Breeno を無効にしています…", "Отключение Breeno…", "กำลังปิดใช้งาน Breeno…");
    row("setup_breeno_absent_caption", "Breeno 앱(com.heytap.speechassist)이 없어 비활성화할 대상이 없어요. 삭제된 경우 하단 바 감지는 동작하지 않아요.", "The Breeno app (com.heytap.speechassist) is missing, so there is nothing to disable. If it was removed, bottom-bar detection will not work.", "没有 Breeno 应用（com.heytap.speechassist），无需停用。若已被删除，底部导航栏检测将无法工作。", "Breeno アプリ (com.heytap.speechassist) がないため無効にする対象がありません。削除されている場合、下部バー検知は動作しません。", "Приложение Breeno (com.heytap.speechassist) отсутствует, отключать нечего. Если оно удалено, обнаружение нижней панели не работает.", "ไม่มีแอป Breeno (com.heytap.speechassist) จึงไม่มีอะไรให้ปิดใช้งาน หากถูกลบ การตรวจสอบแถบด้านล่างจะไม่ทำงาน");
    row("setup_restore_btn", "순정 복구 (저장된 초기값으로 되돌리기)", "Restore stock (back to saved original values)", "恢复原厂（还原为保存的初始值）", "純正に復元（保存した初期値に戻す）", "Восстановить заводские (вернуть сохранённые значения)", "คืนค่าต้นฉบับ (กลับเป็นค่าเริ่มต้นที่บันทึกไว้)");
    row("setup_restore_busy", "순정 복구 중…", "Restoring stock…", "正在恢复原厂…", "純正に復元中…", "Восстановление заводских…", "กำลังคืนค่าต้นฉบับ…");
    row("setup_backup_present", "backup.env가 있어요. 어시스턴트·화면 읽기·Breeno 상태를 저장해 둔 값으로 되돌려요.", "backup.env exists. It restores the assistant, screen reading and Breeno state to the saved values.", "存在 backup.env，可将助理、屏幕读取和 Breeno 状态还原为保存的值。", "backup.env があります。アシスタント・画面読み取り・Breeno の状態を保存した値に戻します。", "Есть backup.env: ассистент, чтение экрана и Breeno вернутся к сохранённым значениям.", "มี backup.env จะคืนค่าผู้ช่วย การอ่านหน้าจอ และสถานะ Breeno กลับเป็นค่าที่บันทึกไว้");
    row("setup_backup_absent", "아직 저장된 초기값이 없어요. 위 설정을 바꾸면 자동으로 backup.env를 만들어요.", "No stock values saved yet. Changing a setting above creates backup.env automatically.", "尚未保存初始值。更改上方设置时会自动创建 backup.env。", "まだ保存された初期値はありません。上の設定を変更すると自動で backup.env を作ります。", "Сохранённых значений ещё нет. Изменение настройки выше автоматически создаст backup.env.", "ยังไม่มีค่าเริ่มต้นที่บันทึกไว้ การเปลี่ยนการตั้งค่าด้านบนจะสร้าง backup.env โดยอัตโนมัติ");

    // ---- TRIGGERS card ----
    row("triggers_title", "원탭 실행 · 빠른 설정 타일", "One-tap launch · Quick Settings tiles", "一键启动 · 快捷设置磁贴", "ワンタップ実行・クイック設定タイル", "Запуск в одно касание · Плитки", "เรียกใช้แตะครั้งเดียว · ไทล์การตั้งค่าด่วน");
    row("triggers_summary", "su로 직접 호출하고, 거부되면 Google 핸드오프 → ASSIST → 검색 순서로 자동 대체해요.", "Calls directly through su; if refused, falls back in order: Google handoff → ASSIST → search.", "通过 su 直接调用；若被拒绝，会按 Google 交接 → ASSIST → 搜索的顺序自动替代。", "su で直接呼び出し、拒否されたら Google ハンドオフ → ASSIST → 検索の順に自動で代替します。", "Вызов напрямую через su; при отказе автоматически перебирает: Google handoff → ASSIST → поиск.", "เรียกผ่าน su โดยตรง หากถูกปฏิเสธจะลองใหม่ตามลำดับ Google handoff → ASSIST → ค้นหา");
    row("trigger_running", "{1} 실행 중…", "Running {1}…", "正在运行 {1}…", "{1} を実行中…", "Выполняется: {1}…", "กำลังทำงาน {1}…");
    row("trigger_result_title", "호출 결과", "Call result", "调用结果", "呼び出し結果", "Результат вызова", "ผลการเรียก");
    row("trigger_fail_title", "호출 실패", "Call failed", "调用失败", "呼び出し失敗", "Вызов не удался", "การเรียกไม่สำเร็จ");
    row("last_trigger_caption", "마지막 실행: {1}", "Last run: {1}", "上次运行：{1}", "最後の実行: {1}", "Последний запуск: {1}", "ล่าสุด: {1}");
    row("test_cts_btn", "서클 투 서치 테스트", "Test Circle to Search", "测试即圈即搜", "かこって検索をテスト", "Тест поиска по обводке", "ทดสอบ Circle to Search");
    row("test_gemini_btn", "제미나이 테스트", "Test Gemini", "测试 Gemini", "Gemini をテスト", "Тест Gemini", "ทดสอบ Gemini");
    row("trigger_need_root", "임시 루팅(su)을 허용하면 테스트할 수 있어요.", "Allow temporary root (su) to test.", "允许临时 root（su）后即可测试。", "一時 root（su）を許可するとテストできます。", "Разрешите временный root (su), чтобы протестировать.", "อนุญาต root ชั่วคราว (su) เพื่อทดสอบ");
    row("trigger_need_google", "Google 앱을 사용 설정해야 실행할 수 있어요.", "Enable the Google app to run.", "需要启用 Google 应用才能运行。", "実行するには Google アプリを有効にしてください。", "Включите приложение Google, чтобы запускать.", "ต้องเปิดใช้งานแอป Google จึงจะทำงานได้");
    row("trigger_hint", "화면이 켜져 있고 잠금이 해제된 상태에서 실행하세요. 결과는 '요청 전달됨'이며 실제 화면 표시는 기기에서 확인해야 해요.", "Run with the screen on and unlocked. The result means 'request delivered'; confirm the actual screen on the device.", "请在屏幕开启且已解锁时运行。结果表示“请求已送达”，实际画面需在设备上确认。", "画面がオンでロック解除された状態で実行してください。結果は「リクエスト送信済み」で、実際の画面表示は端末で確認が必要です。", "Запускайте при включённом и разблокированном экране. Результат означает «запрос отправлен»; фактический экран проверьте на устройстве.", "เรียกใช้ขณะหน้าจอเปิดและปลดล็อกแล้ว ผลลัพธ์หมายถึง 'ส่งคำขอแล้ว' ต้องตรวจสอบการแสดงผลจริงบนอุปกรณ์");
    row("tile_add_heading", "빠른 설정 타일 추가", "Add Quick Settings tiles", "添加快捷设置磁贴", "クイック設定タイルを追加", "Добавить плитки быстрых настроек", "เพิ่มไทล์การตั้งค่าด่วน");
    row("tile_add_body", "알림 패널을 내리고 편집(연필) → '서클 투 서치 (CTS)'와 '제미나이' 타일을 끌어다 놓으세요. 타일을 누르면 알림 패널이 접힌 뒤 실행돼요.", "Open the notification shade → Edit (pencil) → drag in the 'Circle to Search (CTS)' and 'Gemini' tiles. Tapping a tile collapses the shade first, then runs.", "下拉通知栏 → 编辑（铅笔）→ 将“即圈即搜 (CTS)”和“Gemini”磁贴拖入。点按磁贴会先收起通知栏再运行。", "通知パネルを開き、編集（鉛筆）→「かこって検索 (CTS)」と「Gemini」タイルをドラッグして追加。タイルをタップすると通知パネルが閉じてから実行されます。", "Откройте панель уведомлений → Изменить (карандаш) → перетащите плитки «Поиск по обводке (CTS)» и «Gemini». При нажатии панель сначала сворачивается, затем запускается вызов.", "เปิดแผงการแจ้งเตือน → แก้ไข (ดินสอ) → ลากไทล์ 'Circle to Search (CTS)' และ 'Gemini' มาใส่ เมื่อแตะไทล์ แผงจะยุบก่อนแล้วจึงทำงาน");
    row("tile_add_caption", "타일은 알림 패널을 내리는 시스템 동작(startActivityAndCollapse)을 거쳐 잠금 화면에서는 해제를 먼저 요청해요.", "Tiles use the system call that collapses the shade (startActivityAndCollapse) and ask for unlock first on the lock screen.", "磁贴通过收起通知栏的系统调用（startActivityAndCollapse）运行，锁屏时会先请求解锁。", "タイルは通知パネルを閉じるシステム動作 (startActivityAndCollapse) を経由し、ロック画面では先にロック解除を要求します。", "Плитки используют системный вызов сворачивания панели (startActivityAndCollapse), а на экране блокировки сначала просят разблокировать.", "ไทล์ใช้การยุบแผงของระบบ (startActivityAndCollapse) และบนหน้าจอล็อกจะขอบปลดล็อกก่อน");
    row("watch_heading", "Breeno 로그 감시 (선택 · 기본 꺼짐)", "Breeno log watcher (optional, off by default)", "Breeno 日志监视（可选 · 默认关闭）", "Breeno ログ監視（任意・既定はオフ）", "Наблюдение за журналом Breeno (необязательно, по умолчанию выкл.)", "ตัวเฝ้าดูบันทึก Breeno (ไม่บังคับ · ปิดโดยค่าเริ่มต้น)");
    row("watch_body", "su로 `logcat -b system`을 읽어 하단 바 길게 누르기(Breeno 비활성 상태)와 전원 버튼 길게 누르기를 감지하면 각각 서클 투 서치와 제미나이를 실행해요. ADB READ_LOGS 재승인도, system_server 훅도 없어요.", "Reads `logcat -b system` via su; a bottom-bar long press (with Breeno disabled) runs Circle to Search and a power-button long press runs Gemini. No ADB READ_LOGS re-grant, no system_server hook.", "通过 su 读取 `logcat -b system`，检测到长按底部导航栏（Breeno 已停用）和长按电源键时，分别运行即圈即搜和 Gemini。无需重新授予 ADB READ_LOGS，也没有 system_server 钩子。", "su で `logcat -b system` を読み、下部バー長押し（Breeno 無効時）と電源ボタン長押しを検知すると、それぞれかこって検索と Gemini を実行します。ADB READ_LOGS の再許可も system_server フックもありません。", "Читает `logcat -b system` через su: долгое нажатие нижней панели (при отключённом Breeno) запускает поиск по обводке, долгое нажатие кнопки питания — Gemini. Без повторного разрешения ADB READ_LOGS и без хука system_server.", "อ่าน `logcat -b system` ด้วย su เมื่อตรวจพบการกดแถบด้านล่างค้าง (เมื่อ Breeno ปิดใช้งาน) และการกดปุ่มเปิดปิดค้าง จะเรียก Circle to Search และ Gemini ตามลำดับ ไม่ต้องอนุมัติ ADB READ_LOGS ซ้ำ และไม่มีฮุก system_server");
    row("watch_breeno_active_title", "하단 바 감지는 Breeno가 비활성일 때만 동작해요", "Bottom-bar detection works only while Breeno is disabled", "底部导航栏检测仅在 Breeno 停用时有效", "下部バー検知は Breeno が無効なときだけ動作します", "Обнаружение нижней панели работает только при отключённом Breeno", "การตรวจสอบแถบด้านล่างทำงานเฉพาะเมื่อ Breeno ถูกปิดใช้งาน");
    row("watch_breeno_active_body", "Breeno가 활성 상태면 실패 로그가 남지 않아요. 전원 버튼 길게 누르기 감지는 Breeno 상태와 무관하게 동작합니다. [Breeno 비활성화]를 누른 뒤 감시를 켜세요.", "While Breeno is enabled, no failure log is written. Power-button detection works regardless of Breeno. Tap [Disable Breeno], then turn on the watcher.", "Breeno 启用时不会留下失败日志。长按电源键的检测与 Breeno 状态无关。请先点按[停用 Breeno]，再开启监视。", "Breeno が有効な間は失敗ログが残りません。電源ボタン長押し検知は Breeno の状態と無関係に動作します。[Breeno を無効にする] を押してから監視をオンにしてください。", "Пока Breeno включён, строки ошибки не появляются. Обнаружение кнопки питания работает независимо. Нажмите [Отключить Breeno] и включите наблюдение.", "เมื่อ Breeno เปิดใช้งานจะไม่มีบันทึกความล้มเหลว การตรวจจับปุ่มเปิดปิดค้างทำงานได้ไม่ขึ้นกับ Breeno กด [ปิดใช้งาน Breeno] แล้วเปิดตัวเฝ้าดู");
    row("watch_breeno_absent_title", "Breeno가 삭제되어 있어요", "Breeno has been removed", "Breeno 已被删除", "Breeno が削除されています", "Breeno удалён", "Breeno ถูกลบออกแล้ว");
    row("watch_breeno_absent_body", "하단 바 길게 누르기 감지는 불가능하고 전원 버튼 길게 누르기 감지만 동작해요.", "Bottom-bar long-press detection is unavailable; only power-button detection works.", "无法检测长按底部导航栏，仅长按电源键检测可用。", "下部バー長押し検知は不可で、電源ボタン長押し検知のみ動作します。", "Обнаружение долгого нажатия нижней панели недоступно; работает только кнопка питания.", "ตรวจสอบการกดแถบด้านล่างค้างไม่ได้ ใช้งานได้เฉพาะการตรวจจับปุ่มเปิดปิดค้าง");
    row("watch_running_title", "감시가 실행 중이에요", "Watcher is running", "监视正在运行", "監視を実行中です", "Наблюдение работает", "ตัวเฝ้าดูกำลังทำงาน");
    row("watch_running_body", "알림의 [끄기] 또는 아래 버튼으로 한 번에 끌 수 있어요.", "Turn it off at once with [Stop] in the notification or the button below.", "可通过通知中的[停止]或下方按钮一次关闭。", "通知の [停止] または下のボタンで一気にオフにできます。", "Отключите сразу кнопкой [Выкл.] в уведомлении или кнопкой ниже.", "ปิดได้ทันทีด้วย [ปิด] ในการแจ้งเตือนหรือปุ่มด้านล่าง");
    row("watch_last_event_caption", "감시 기록: {1}", "Watcher log: {1}", "监视记录：{1}", "監視記録: {1}", "Журнал наблюдения: {1}", "บันทึกตัวเฝ้าดู: {1}");
    row("watch_stop_btn", "Breeno 로그 감시 끄기", "Turn off Breeno log watcher", "关闭 Breeno 日志监视", "Breeno ログ監視をオフ", "Отключить наблюдение за журналом Breeno", "ปิดตัวเฝ้าดูบันทึก Breeno");
    row("watch_start_btn", "Breeno 로그 감시 켜기", "Turn on Breeno log watcher", "开启 Breeno 日志监视", "Breeno ログ監視をオン", "Включить наблюдение за журналом Breeno", "เปิดตัวเฝ้าดูบันทึก Breeno");
    row("watch_caption", "감시는 화면이 켜져 있고 잠금이 해제됐을 때만 실행해요. 최근 앱 '모두 닫기'로 Google이 종료되면 첫 호출이 비어 보일 수 있어요.", "The watcher runs only while the screen is on and unlocked. If 'Close all' in recents stops Google, the first call may appear empty.", "监视仅在屏幕开启且已解锁时运行。若最近任务中的“全部关闭”结束了 Google，首次调用可能空白。", "監視は画面がオンでロック解除されているときだけ実行します。最近のアプリの「すべて閉じる」で Google が終了すると、最初の呼び出しが空に見えることがあります。", "Наблюдение работает только при включённом и разблокированном экране. Если «Закрыть все» в недавних приложениях остановит Google, первый вызов может быть пустым.", "ตัวเฝ้าดูทำงานเฉพาะเมื่อหน้าจอเปิดและปลดล็อกแล้ว หาก 'ปิดทั้งหมด' ในแอปล่าสุดทำให้ Google หยุดลง การเรียกครั้งแรกอาจว่างเปล่า");

    // ---- RECENTS card ----
    row("recents_title", "최근 앱에서 숨기기 (기본 꺼짐)", "Hide from recents (off by default)", "在最近任务中隐藏（默认关闭）", "最近のアプリから隠す（既定はオフ）", "Скрыть из недавних (по умолчанию выкл.)", "ซ่อนจากแอปล่าสุด (ปิดโดยค่าเริ่มต้น)");
    row("recents_row_label", "최근 앱 숨기기", "Hide from recents", "隐藏于最近任务", "最近のアプリから隠す", "Скрыть из недавних", "ซ่อนจากแอปล่าสุด");
    row("recents_apply_failed_title", "최근 앱 설정을 적용하지 못했어요", "Could not apply the recents setting", "无法应用最近任务设置", "最近のアプリ設定を適用できませんでした", "Не удалось применить настройку недавних", "ใช้การตั้งค่าแอปล่าสุดไม่สำเร็จ");
    row("recents_enable_btn", "최근 앱 숨기기 켜기", "Turn on hide from recents", "开启隐藏于最近任务", "最近のアプリから隠すをオン", "Включить скрытие из недавних", "เปิดการซ่อนจากแอปล่าสุด");
    row("recents_disable_btn", "최근 앱 숨기기 끄기", "Turn off hide from recents", "关闭隐藏于最近任务", "最近のアプリから隠すをオフ", "Отключить скрытие из недавних", "ปิดการซ่อนจากแอปล่าสุด");
    row("recents_body", "최근 앱(작업 전환) 화면에서 숨겨 실수로 밀어 끄는 걸 줄여 줍니다. 일부 기기는 백그라운드 유지를 위해 배터리 최적화 제외·자동 실행 허용을 함께 권장합니다.", "Hides this screen from recents (task switcher) to reduce accidental swipes. Some devices also recommend excluding it from battery optimization and allowing auto-start to stay alive in the background.", "在最近任务（任务切换）画面中隐藏，减少误滑关闭。部分设备还建议将应用排除在电池优化之外并允许自启动，以保持后台运行。", "最近のアプリ（タスク切り替え）画面から隠し、誤ってスワイプして閉じるのを減らします。一部の端末ではバックグラウンド維持のためバッテリー最適化の除外と自動起動の許可も推奨されます。", "Скрывает этот экран из недавних (переключателя задач), чтобы реже закрывать его случайным свайпом. На некоторых устройствах также советуют отключить оптимизацию батареи и разрешить автозапуск.", "ซ่อนหน้านี้จากแอปล่าสุด (ตัวสลับงาน) เพื่อลดการปัดปิดโดยไม่ตั้งใจ บางอุปกรณ์แนะนำให้ยกเว้นการประหยัดแบตเตอรี่และอนุญาตให้เริ่มอัตโนมัติเพื่อทำงานเบื้องหลัง");
    row("recents_caption", "켜면 이 화면(PadCTS)의 작업이 최근 앱 목록에서 빠지고, 끄면 다시 나타나요. 최근 앱 표시만 바꾸는 설정이며 백그라운드 종료를 막아 주지는 않아요.", "When on, this screen's (PadCTS) task disappears from recents and reappears when off. It only changes the recents display; it does not stop the background from being killed.", "开启后此画面（PadCTS）的任务会从最近任务列表中消失，关闭后重新出现。此项只改变最近任务显示，并不会阻止后台被结束。", "オンにするとこの画面 (PadCTS) のタスクが最近のアプリ一覧から消え、オフにすると再び表示されます。最近のアプリ表示だけを変える設定で、バックグラウンド終了を防ぐものではありません。", "Во включённом состоянии задача этого экрана (PadCTS) исчезает из недавних, а при выключении появляется снова. Настройка меняет только отображение в недавних и не защищает от завершения в фоне.", "เมื่อเปิด งานของหน้านี้ (PadCTS) จะหายจากรายการแอปล่าสุด และจะกลับมาเมื่อปิด เป็นการตั้งค่าการแสดงในแอปล่าสุดเท่านั้น ไม่ได้ป้องกันการถูกปิดในเบื้องหลัง");
    row("recents_task_not_found_apply", "이 화면의 작업을 찾지 못해 최근 앱 숨기기를 적용하지 못했어요.", "Could not find this screen's task, so hide from recents was not applied.", "找不到此画面的任务，无法应用隐藏于最近任务。", "この画面のタスクが見つからず、最近のアプリから隠すを適用できませんでした。", "Не удалось найти задачу этого экрана, поэтому скрытие из недавних не применено.", "ไม่พบงานของหน้านี้ จึงใช้การซ่อนจากแอปล่าสุดไม่ได้");
    row("recents_task_not_found_disable", "이 화면의 작업을 찾지 못해 최근 앱 숨기기를 해제하지 못했어요.", "Could not find this screen's task, so hide from recents was not turned off.", "找不到此画面的任务，无法关闭隐藏于最近任务。", "この画面のタスクが見つからず、最近のアプリから隠すを解除できませんでした。", "Не удалось найти задачу этого экрана, поэтому скрытие из недавних не отключено.", "ไม่พบงานของหน้านี้ จึงปิดการซ่อนจากแอปล่าสุดไม่ได้");
    row("recents_save_failed", "최근 앱 숨기기 설정을 저장하지 못했어요.", "Could not save the hide-from-recents setting.", "无法保存隐藏于最近任务设置。", "最近のアプリから隠す設定を保存できませんでした。", "Не удалось сохранить настройку скрытия из недавних.", "บันทึกการตั้งค่าซ่อนจากแอปล่าสุดไม่สำเร็จ");
    row("recents_err_no_am", "활동 관리자를 사용할 수 없어요: {1}", "Activity manager is unavailable: {1}", "无法使用活动管理器：{1}", "アクティビティ マネージャーを利用できません: {1}", "Менеджер действий недоступен: {1}", "ใช้ตัวจัดการกิจกรรมไม่ได้: {1}");
    row("recents_err_no_am_generic", "활동 관리자를 사용할 수 없어요.", "Activity manager is unavailable.", "无法使用活动管理器。", "アクティビティ マネージャーを利用できません。", "Менеджер действий недоступен.", "ใช้ตัวจัดการกิจกรรมไม่ได้");
    row("recents_err_read_failed", "최근 앱 목록을 읽지 못했어요: {1}", "Could not read the recents list: {1}", "无法读取最近任务列表：{1}", "最近のアプリ一覧を読み取れませんでした: {1}", "Не удалось прочитать список недавних: {1}", "อ่านรายการแอปล่าสุดไม่ได้: {1}");
    row("recents_err_no_permission", "최근 앱 숨기기 권한이 없어요: {1}", "No permission to hide from recents: {1}", "没有隐藏于最近任务的权限：{1}", "最近のアプリから隠す権限がありません: {1}", "Нет прав на скрытие из недавних: {1}", "ไม่มีสิทธิ์ซ่อนจากแอปล่าสุด: {1}");
    row("recents_err_change_failed", "최근 앱 설정을 바꾸지 못했어요: {1}", "Could not change the recents setting: {1}", "无法更改最近任务设置：{1}", "最近のアプリ設定を変更できませんでした: {1}", "Не удалось изменить настройку недавних: {1}", "เปลี่ยนการตั้งค่าแอปล่าสุดไม่สำเร็จ: {1}");

    // ---- ICON card ----
    row("icon_title", "앱 아이콘", "App icon", "应用图标", "アプリアイコン", "Значок приложения", "ไอคอนแอป");
    row("icon_summary", "마음에 드는 아이콘을 누르면 런처에 바로 반영돼요.", "Tap the icon you like and it applies to the launcher right away.", "点按喜欢的图标即可立即应用到桌面。", "お好みのアイコンをタップするとランチャーにすぐ反映されます。", "Нажмите понравившийся значок — он сразу применится в лаунчере.", "แตะไอคอนที่ชอบเพื่อใช้กับตัวเรียกใช้ทันที");
    row("icon_switch_failed_title", "아이콘을 바꾸지 못했어요", "Could not change the icon", "无法更换图标", "アイコンを変更できませんでした", "Не удалось сменить значок", "เปลี่ยนไอคอนไม่สำเร็จ");
    row("icon_switched_title", "앱 아이콘을 바꿨어요", "App icon changed", "已更换应用图标", "アプリアイコンを変更しました", "Значок приложения изменён", "เปลี่ยนไอคอนแอปแล้ว");
    row("icon_current_caption", "지금은 {1} 아이콘을 쓰고 있어요. 선택은 이 기기에 저장돼요.", "Currently using the {1} icon. The choice is saved on this device.", "当前使用{1}图标。选择保存在此设备上。", "現在は {1} アイコンを使用中です。選択はこの端末に保存されます。", "Сейчас используется значок «{1}». Выбор сохраняется на этом устройстве.", "ขณะนี้ใช้ไอคอน {1} อยู่ ตัวเลือกจะถูกบันทึกในอุปกรณ์นี้");
    row("icon_amber", "앰버", "Amber", "琥珀", "アンバー", "Янтарь", "อำพัน");
    row("icon_indigo", "인디고", "Indigo", "靛蓝", "インディゴ", "Индиго", "คราม");
    row("icon_aurora", "오로라", "Aurora", "极光", "オーロラ", "Аврора", "ออโรรา");
    row("icon_titanium", "티타늄", "Titanium", "钛金", "チタン", "Титан", "ไทเทเนียม");
    row("icon_violet", "바이올렛", "Violet", "紫罗兰", "バイオレット", "Фиолетовый", "ม่วง");
    row("icon_launcher_delay", "일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요.", "Some launchers may take a few seconds to show the new icon.", "部分桌面可能需要几秒钟才会显示新图标。", "一部のランチャーでは、アイコンの反映に数秒かかることがあります。", "Некоторые лаунчеры могут обновлять значок несколько секунд.", "ตัวเรียกใช้บางตัวอาจใช้เวลาสองสามวินาทีจึงจะแสดงไอคอนใหม่");
    row("icon_switch_notice", "{1} 아이콘으로 바꿨어요. {2}", "Changed to the {1} icon. {2}", "已更换为{1}图标。{2}", "{1} アイコンに変更しました。{2}", "Значок изменён на «{1}». {2}", "เปลี่ยนเป็นไอคอน {1} แล้ว {2}");
    row("icon_err_no_pm", "패키지 관리자를 사용할 수 없어요.", "Package manager is unavailable.", "无法使用软件包管理器。", "パッケージマネージャーを利用できません。", "Менеджер пакетов недоступен.", "ใช้ตัวจัดการแพ็กเกจไม่ได้");
    row("icon_err_switch", "아이콘을 바꾸지 못했어요: {1}", "Could not change the icon: {1}", "无法更换图标：{1}", "アイコンを変更できませんでした: {1}", "Не удалось сменить значок: {1}", "เปลี่ยนไอคอนไม่สำเร็จ: {1}");
    row("icon_err_switch_generic", "아이콘을 바꾸지 못했어요.", "Could not change the icon.", "无法更换图标。", "アイコンを変更できませんでした。", "Не удалось сменить значок.", "เปลี่ยนไอคอนไม่สำเร็จ");
    row("icon_err_disable_old", "이전 아이콘을 정리하지 못했어요: {1}", "Could not clean up the previous icon: {1}", "无法清理旧图标：{1}", "前のアイコンを整理できませんでした: {1}", "Не удалось убрать прежний значок: {1}", "ล้างไอคอนเดิมไม่สำเร็จ: {1}");
    row("icon_err_save", "아이콘 설정을 저장하지 못했어요: {1}", "Could not save the icon setting: {1}", "无法保存图标设置：{1}", "アイコン設定を保存できませんでした: {1}", "Не удалось сохранить настройку значка: {1}", "บันทึกการตั้งค่าไอคอนไม่สำเร็จ: {1}");

    // ---- LANGUAGE card ----
    row("lang_title", "언어", "Language", "语言", "言語", "Язык", "ภาษา");
    row("lang_summary", "앱 표시 언어를 선택하세요. 자동은 기기 언어를 따르고, 지원하지 않는 언어는 English로 표시해요.", "Choose the app language. Auto follows the device language; unsupported languages show in English.", "选择应用显示语言。自动跟随设备语言；不支持的语言显示为 English。", "アプリの表示言語を選択します。自動は端末の言語に従い、未対応の言語は English で表示します。", "Выберите язык приложения. Авто следует языку устройства; неподдерживаемые языки показываются на English.", "เลือกภาษาที่แสดงในแอป อัตโนมัติจะตามภาษาของอุปกรณ์ ภาษาที่ไม่รองรับจะแสดงเป็น English");
    row("lang_auto", "자동 (기기 언어)", "Auto (device language)", "自动（设备语言）", "自動（端末の言語）", "Авто (язык устройства)", "อัตโนมัติ (ภาษาของอุปกรณ์)");
    row("lang_saved_caption", "선택은 이 기기에 저장되고 바로 적용돼요.", "The choice is saved on this device and applied immediately.", "选择保存在此设备上并立即应用。", "選択はこの端末に保存され、すぐに適用されます。", "Выбор сохраняется на устройстве и применяется сразу.", "ตัวเลือกจะบันทึกในอุปกรณ์นี้และมีผลทันที");

    // ---- GUIDE card ----
    row("guide_title", "초보자 상세 설명서", "Beginner's full guide", "新手详细指南", "初心者向け詳しい説明書", "Подробное руководство для новичков", "คู่มือละเอียดสำหรับมือใหม่");
    row("guide_summary", "처음 설치하는 분도 순서대로 따라 할 수 있게 정리했어요. 버튼을 누르면 공식 페이지가 브라우저에서 열립니다.", "Everything in order so even a first-time user can follow along. Buttons open the official pages in your browser.", "按顺序整理，第一次安装的人也能照着做。按钮会在浏览器中打开官方页面。", "初めての人でも順番に進められるようにまとめました。ボタンを押すと公式ページがブラウザで開きます。", "Всё по порядку, чтобы справился даже новичок. Кнопки открывают официальные страницы в браузере.", "เรียบเรียงตามลำดับให้แม้เพิ่งเคยติดตั้งก็ทำตามได้ ปุ่มจะเปิดหน้าทางการในเบราว์เซอร์");
    row("guide_glance_title", "한눈에 보기", "At a glance", "一览", "ひと目でわかる概要", "Коротко о приложении", "ภาพรวมสั้น ๆ");
    row("guide_glance_body", "PadCTS는 OPPO Pad Mini(OPD2515 · ColorOS 17)에서 임시 루팅(su)만으로 서클 투 서치와 제미나이를 실행하는 경량 앱이에요. Xposed · Vector · Zygisk · 런처 훅을 전혀 쓰지 않아요.", "PadCTS is a lightweight app that launches Circle to Search and Gemini on the OPPO Pad Mini (OPD2515 · ColorOS 17) using only temporary root (su). It uses no Xposed, Vector, Zygisk or launcher hooks at all.", "PadCTS 是在 OPPO Pad Mini（OPD2515 · ColorOS 17）上仅靠临时 root（su）启动即圈即搜和 Gemini 的轻量应用。完全不使用 Xposed、Vector、Zygisk 或桌面钩子。", "PadCTS は OPPO Pad Mini（OPD2515 · ColorOS 17）で一時 root（su）だけでかこって検索と Gemini を起動する軽量アプリです。Xposed・Vector・Zygisk・ランチャーフックは一切使いません。", "PadCTS — лёгкое приложение, которое запускает «Поиск по обводке» и Gemini на OPPO Pad Mini (OPD2515 · ColorOS 17) только через временный root (su). Без Xposed, Vector, Zygisk и хуков лаунчера.", "PadCTS เป็นแอปน้ำหนักเบาที่เรียก Circle to Search และ Gemini บน OPPO Pad Mini (OPD2515 · ColorOS 17) ด้วย root ชั่วคราว (su) เท่านั้น ไม่ใช้ Xposed, Vector, Zygisk หรือฮุกตัวเรียกใช้เลย");
    row("guide_diff_title", "Ember와의 핵심 차이", "Key difference from Ember", "与 Ember 的核心区别", "Ember との決定的な違い", "Ключевое отличие от Ember", "ข้อแตกต่างหลักจาก Ember");
    row("guide_diff_body", "Ember는 Zygisk Next · Vector · Ember 런처 훅을 system_server와 런처에 넣어 하단 바 길게 누르기를 가로채지만, 이 태블릿에서는 그 방식이 system_server DeadObjectException(oplus.fg) 소프트 리부팅 크래시를 일으켰어요. PadCTS는 그 계열 코드를 모두 빼고 su(KernelSU) + 안전한 Breeno/전원 버튼 로그 감지로 CTS와 제미나이를 직접 호출해요(showSessionFromSession + 상주 워밍업 헬퍼). 그래서 Ember 런처 훅 크래시 걱정을 줄일 수 있어요.", "Ember injects Zygisk Next · Vector · Ember launcher hooks into system_server and the launcher to intercept the bottom-bar long press, but on this tablet that caused system_server DeadObjectException (oplus.fg) soft-reboot crashes. PadCTS drops that whole family of code and calls CTS and Gemini directly with su (KernelSU) plus safe Breeno/power-button log detection (showSessionFromSession + a resident warm-up helper), so there is far less to worry about from launcher-hook crashes.", "Ember 会把 Zygisk Next · Vector · Ember 桌面钩子注入 system_server 和桌面来拦截长按底部导航栏，但在这台平板上这种方式导致了 system_server DeadObjectException（oplus.fg）软重启崩溃。PadCTS 完全移除了那一类代码，改用 su（KernelSU）加安全的 Breeno/电源键日志检测直接调用 CTS 和 Gemini（showSessionFromSession + 常驻预热助手），因此大大减少了桌面钩子崩溃的担忧。", "Ember は Zygisk Next・Vector・Ember ランチャーフックを system_server とランチャーに入れて下部バー長押しを横取りしますが、このタブレットではその方式が system_server DeadObjectException（oplus.fg）のソフトリブートクラッシュを起こしました。PadCTS はその系統のコードをすべて外し、su（KernelSU）と安全な Breeno・電源ボタンのログ検知で CTS と Gemini を直接呼び出します（showSessionFromSession + 常駐ウォームアップヘルパー）。そのためランチャーフックのクラッシュの心配が少なくなります。", "Ember внедряет Zygisk Next · Vector и хуки лаунчера в system_server и лаунчер, чтобы перехватывать долгое нажатие нижней панели, но на этом планшете это вызывало краши с soft reboot из-за system_server DeadObjectException (oplus.fg). PadCTS убирает весь этот код и вызывает CTS и Gemini напрямую через su (KernelSU) и безопасное обнаружение по журналам Breeno/кнопки питания (showSessionFromSession + постоянный прогретый помощник), поэтому рисков краша от хуков лаунчера гораздо меньше.", "Ember ใส่ Zygisk Next · Vector · ฮุกตัวเรียกใช้ Ember ลงใน system_server และตัวเรียกใช้เพื่อดักการกดแถบด้านล่างค้าง แต่บนแท็บเล็ตนี้วิธีนั้นทำให้ system_server เกิด DeadObjectException (oplus.fg) และรีบูตแบบซอฟต์รีบูต PadCTS ตัดโค้ดกลุ่มนั้นออกทั้งหมด แล้วใช้ su (KernelSU) กับการตรวจจับบันทึก Breeno/ปุ่มเปิดปิดอย่างปลอดภัยเพื่อเรียก CTS และ Gemini โดยตรง (showSessionFromSession + ตัวช่วยอุ่นเครื่องที่ทำงานอยู่) จึงลดความกังวลเรื่องฮุกตัวเรียกใช้พังได้มาก");
    row("guide_nohook_title", "Zygisk Next · Vector · Ember 훅은 필요 없어요", "Zygisk Next · Vector · Ember hooks are not needed", "不需要 Zygisk Next · Vector · Ember 钩子", "Zygisk Next・Vector・Ember フックは不要です", "Zygisk Next · Vector · Ember хуки не нужны", "ไม่ต้องใช้ Zygisk Next · Vector · Ember ฮุก");
    row("guide_nohook_body", "디시 원문의 Zygisk Next · Vector · Ember 설치 단계는 PadCTS에 필요 없습니다. Shizuku + Shark-en + KernelSU v3.3.1 + Google 앱 + PadCTS면 충분해요. 제미나이 앱은 Play 스토어에서 설치할 수 있지만 필수는 아닙니다.", "The Zygisk Next · Vector · Ember steps in the DCInside guide are not needed for PadCTS. Shizuku + Shark-en + KernelSU v3.3.1 + Google app + PadCTS is enough. The Gemini app can be installed from the Play Store but is optional.", "DCInside 原帖中的 Zygisk Next · Vector · Ember 安装步骤对 PadCTS 并不需要。Shizuku + Shark-en + KernelSU v3.3.1 + Google 应用 + PadCTS 就够了。Gemini 应用可在 Play 商店安装，但不是必须的。", "ディシィ原典の Zygisk Next・Vector・Ember の導入ステップは PadCTS には不要です。Shizuku + Shark-en + KernelSU v3.3.1 + Google アプリ + PadCTS で十分です。Gemini アプリは Play ストアから入れられますが必須ではありません。", "Шаги с Zygisk Next · Vector · Ember из оригинального гайда DCInside для PadCTS не нужны. Достаточно Shizuku + Shark-en + KernelSU v3.3.1 + приложение Google + PadCTS. Приложение Gemini можно поставить из Play Store, но оно не обязательно.", "ขั้นตอน Zygisk Next · Vector · Ember ในโพสต์ DCInside ไม่จำเป็นสำหรับ PadCTS ใช้ Shizuku + Shark-en + KernelSU v3.3.1 + แอป Google + PadCTS ก็พอ แอป Gemini ติดตั้งจาก Play Store ได้แต่ไม่บังคับ");
    row("guide_links_title", "준비물 바로가기", "Quick links to the required apps", "必备应用快捷链接", "準備物へのショートカット", "Ссылки на нужные приложения", "ลิงก์ลัดไปยังแอปที่ต้องใช้");
    row("guide_links_body", "버튼을 누르면 브라우저에서 공식 페이지가 열려요. PadCTS는 INTERNET 권한을 쓰지 않아서 앱이 직접 내려받지 않고 브라우저로 엽니다.", "A button opens the official page in your browser. PadCTS does not use the INTERNET permission, so it opens pages in the browser instead of downloading inside the app.", "点按按钮会在浏览器中打开官方页面。PadCTS 不使用 INTERNET 权限，因此不在应用内下载，而是用浏览器打开。", "ボタンを押すと公式ページがブラウザで開きます。PadCTS は INTERNET 権限を使わないため、アプリ内でダウンロードせずブラウザで開きます。", "Кнопка откроет официальную страницу в браузере. PadCTS не использует разрешение INTERNET, поэтому ничего не скачивает сам, а открывает страницы в браузере.", "กดปุ่มแล้วจะเปิดหน้าทางการในเบราว์เซอร์ PadCTS ไม่ใช้สิทธิ์ INTERNET จึงไม่ดาวน์โหลดเองในแอป แต่เปิดในเบราว์เซอร์แทน");
    row("guide_link_google", "Google 앱 (Play 스토어)", "Google app (Play Store)", "Google 应用（Play 商店）", "Google アプリ（Play ストア）", "Приложение Google (Play Store)", "แอป Google (Play Store)");
    row("guide_link_shizuku_github", "Shizuku (GitHub 최신)", "Shizuku (GitHub latest)", "Shizuku（GitHub 最新）", "Shizuku（GitHub 最新）", "Shizuku (GitHub, последний)", "Shizuku (GitHub ล่าสุด)");
    row("guide_link_shizuku_play", "Shizuku (Play 스토어)", "Shizuku (Play Store)", "Shizuku（Play 商店）", "Shizuku（Play ストア）", "Shizuku (Play Store)", "Shizuku (Play Store)");
    row("guide_link_kernelsu", "KernelSU v3.3.1 (고정 권장)", "KernelSU v3.3.1 (pinned)", "KernelSU v3.3.1（建议固定）", "KernelSU v3.3.1（固定推奨）", "KernelSU v3.3.1 (фиксированная)", "KernelSU v3.3.1 (แนะนำเวอร์ชันนี้)");
    row("guide_link_sharken", "Shark-en v2.6.1 (고정)", "Shark-en v2.6.1 (pinned)", "Shark-en v2.6.1（固定）", "Shark-en v2.6.1（固定）", "Shark-en v2.6.1 (фиксированная)", "Shark-en v2.6.1 (ล็อกเวอร์ชัน)");
    row("guide_link_padfont", "짝꿍 앱 PadFont (최신)", "Companion app PadFont (latest)", "配套应用 PadFont（最新）", "相棒アプリ PadFont（最新）", "Парное приложение PadFont (последнее)", "แอปคู่หู PadFont (ล่าสุด)");
    row("guide_link_opd2515", "OPD2515_CST (비루팅 대안)", "OPD2515_CST (non-root alternative)", "OPD2515_CST（免 root 替代方案）", "OPD2515_CST（非 root の代替）", "OPD2515_CST (альтернатива без root)", "OPD2515_CST (ทางเลือกไม่ต้อง root)");
    row("guide_link_dcinside", "디시 원문 가이드", "Original DCInside guide", "DCInside 原帖指南", "ディシィ原典ガイド", "Оригинальный гайд DCInside", "คู่มือต้นฉบับ DCInside");
    row("guide_link_readme", "GitHub README (전체 문서)", "GitHub README (full docs)", "GitHub README（完整文档）", "GitHub README（全体ドキュメント）", "GitHub README (полная документация)", "GitHub README (เอกสารทั้งหมด)");
    row("guide_link_padcts", "PadCTS 최신 버전 받기", "Get the latest PadCTS", "下载最新 PadCTS", "PadCTS 最新版を入手", "Скачать последнюю версию PadCTS", "ดาวน์โหลด PadCTS ล่าสุด");
    row("guide_link_copied_toast", "링크를 클립보드에 복사했어요.", "Link copied to the clipboard.", "已将链接复制到剪贴板。", "リンクをクリップボードにコピーしました。", "Ссылка скопирована в буфер обмена.", "คัดลอกลิงก์ไปยังคลิปบอร์ดแล้ว");
    row("guide_link_unavailable_toast", "브라우저를 열 수 없어 주소를 클립보드에 복사했어요.", "Could not open a browser, so the address was copied to the clipboard.", "无法打开浏览器，已将地址复制到剪贴板。", "ブラウザを開けなかったため、アドレスをクリップボードにコピーしました。", "Не удалось открыть браузер — адрес скопирован в буфер обмена.", "เปิดเบราว์เซอร์ไม่ได้ จึงคัดลอกที่อยู่ไปยังคลิปบอร์ดแล้ว");
    row("guide_steps_title", "단계별 초보자 가이드", "Step-by-step guide for beginners", "新手分步指南", "初心者向けステップガイド", "Пошаговое руководство", "คู่มือทีละขั้นสำหรับมือใหม่");
    row("guide_p1_title", "1단계 · 준비", "Step 1 · Prepare", "第 1 步 · 准备", "ステップ 1 · 準備", "Шаг 1 · Подготовка", "ขั้นที่ 1 · เตรียมพร้อม");
    row("guide_p1_body", "설정 → 태블릿 정보 → 빌드 번호를 7번 탭해 개발자 옵션을 켜고, 개발자 옵션에서 USB 디버깅(또는 무선 디버깅)을 켜세요. Google 앱을 설치하고 로그인해 둡니다.", "Settings → About tablet → tap Build number 7 times to enable Developer options, then turn on USB debugging (or Wireless debugging) there. Install the Google app and sign in.", "设置 → 关于平板 → 连点版本号 7 次以开启开发者选项，然后在开发者选项中打开 USB 调试（或无线调试）。安装 Google 应用并登录。", "設定 → タブレット情報 → ビルド番号を7回タップして開発者向けオプションを有効にし、USB デバッグ（またはワイヤレスデバッグ）をオンにします。Google アプリをインストールしてログインしておきます。", "Настройки → О планшете → 7 раз нажмите «Номер сборки», чтобы включить «Для разработчиков», затем включите там отладку по USB (или по беспроводной сети). Установите приложение Google и войдите в аккаунт.", "การตั้งค่า → เกี่ยวกับแท็บเล็ต → แตะหมายเลขบิลด์ 7 ครั้งเพื่อเปิดตัวเลือกนักพัฒนา จากนั้นเปิดการดีบัก USB (หรือการดีบักไร้สาย) ติดตั้งแอป Google และลงชื่อเข้าใช้");
    row("guide_p2_title", "2단계 · 앱 설치", "Step 2 · Install the apps", "第 2 步 · 安装应用", "ステップ 2 · アプリのインストール", "Шаг 2 · Установка приложений", "ขั้นที่ 2 · ติดตั้งแอป");
    row("guide_p2_body", "Shizuku, KernelSU v3.3.1, Shark-en v2.6.1, PadCTS를 설치하세요. ColorOS 보안 경고나 슬라이드 인증이 뜨면 그대로 통과하면 돼요. Zygisk Next · Vector · Ember는 설치하지 않습니다.", "Install Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 and PadCTS. If a ColorOS security warning or slide verification appears, just pass it. Do not install Zygisk Next · Vector · Ember.", "安装 Shizuku、KernelSU v3.3.1、Shark-en v2.6.1 和 PadCTS。若出现 ColorOS 安全警告或滑动验证，直接通过即可。不要安装 Zygisk Next · Vector · Ember。", "Shizuku、KernelSU v3.3.1、Shark-en v2.6.1、PadCTS をインストールします。ColorOS のセキュリティ警告やスライド認証が出たらそのまま通します。Zygisk Next・Vector・Ember はインストールしません。", "Установите Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 и PadCTS. Если появятся предупреждение безопасности ColorOS или проверка слайдером, просто пройдите её. Zygisk Next · Vector · Ember устанавливать не нужно.", "ติดตั้ง Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 และ PadCTS หากมีคำเตือนความปลอดภัยของ ColorOS หรือการยืนยันแบบเลื่อน ก็ผ่านไปตามปกติ ไม่ต้องติดตั้ง Zygisk Next · Vector · Ember");
    row("guide_p3_title", "3단계 · 임시 루팅 (Shark-en → KernelSU)", "Step 3 · Temporary root (Shark-en → KernelSU)", "第 3 步 · 临时 root（Shark-en → KernelSU）", "ステップ 3 · 一時 root（Shark-en → KernelSU）", "Шаг 3 · Временный root (Shark-en → KernelSU)", "ขั้นที่ 3 · root ชั่วคราว (Shark-en → KernelSU)");
    row("guide_p3_body", "Shizuku를 켜고 Shark-en에서 Shizuku 연결(authorized)을 확인한 뒤 Root manager를 KernelSU로 고르고 [One-click root]를 누르세요. 로그에 DONE이 뜨고 KernelSU 매니저가 활성화되면 끝이에요. 실패하면 같은 부팅에서 연타하지 말고, 재부팅 후 한 번만 다시 시도하세요.", "Start Shizuku, confirm Shark-en shows Shizuku connected (authorized), choose KernelSU as the Root manager and tap [One-click root]. When the log shows DONE and KernelSU manager is active, you are done. If it fails, do not tap repeatedly in the same boot: restart the tablet and try once more.", "启动 Shizuku，在 Shark-en 中确认 Shizuku 连接（authorized），把 Root manager 选为 KernelSU 并点按 [One-click root]。日志出现 DONE 且 KernelSU 管理器激活即完成。若失败，不要在同一次启动中反复点按，重启后只再试一次。", "Shizuku を起動し、Shark-en で Shizuku 接続（authorized）を確認して Root manager を KernelSU に選び [One-click root] を押します。ログに DONE が出て KernelSU マネージャーが有効になれば完了です。失敗したら同じ起動で連打せず、再起動してから一度だけやり直してください。", "Запустите Shizuku, убедитесь, что Shark-en показывает подключение Shizuku (authorized), выберите KernelSU как Root manager и нажмите [One-click root]. Если в журнале появилось DONE и менеджер KernelSU активен — готово. При неудаче не нажимайте подряд в той же загрузке: перезагрузите планшет и попробуйте ещё раз один раз.", "เปิด Shizuku ตรวจสอบใน Shark-en ว่าเชื่อมต่อ Shizuku (authorized) แล้วเลือก Root manager เป็น KernelSU และกด [One-click root] เมื่อบันทึกขึ้น DONE และตัวจัดการ KernelSU ใช้งานได้ก็เสร็จ หากล้มเหลวอย่ากดซ้ำในการบูตเดียวกัน ให้รีบูตแล้วลองใหม่อีกครั้งเดียว");
    row("guide_p4_title", "4단계 · PadCTS 슈퍼유저 허용", "Step 4 · Allow PadCTS as superuser", "第 4 步 · 允许 PadCTS 超级用户", "ステップ 4 · PadCTS のスーパーユーザー許可", "Шаг 4 · Разрешите PadCTS суперпользователя", "ขั้นที่ 4 · อนุญาต PadCTS เป็นซูเปอร์ยูสเซอร์");
    row("guide_p4_body", "KernelSU 매니저의 [슈퍼유저] 탭에서 PadCTS를 허용하세요. PadCTS의 STATUS 카드에서 [임시 루팅 (su)]이 허용됨으로 바뀌면 준비된 거예요.", "Allow PadCTS in the [Superuser] tab of the KernelSU manager. When the PadCTS STATUS card shows [Temporary root (su)] as Allowed, it is ready.", "在 KernelSU 管理器的[超级用户]选项卡中允许 PadCTS。PadCTS 的 STATUS 卡片中[临时 root（su）]变为已允许即准备完成。", "KernelSU マネージャーの [スーパーユーザー] タブで PadCTS を許可します。PadCTS の STATUS カードで [一時 root（su）] が許可済みになれば準備完了です。", "Разрешите PadCTS на вкладке [Суперпользователь] в менеджере KernelSU. Когда в карточке STATUS приложения PadCTS пункт [Временный root (su)] станет «Разрешено», всё готово.", "อนุญาต PadCTS ในแท็บ [ซูเปอร์ยูสเซอร์] ของตัวจัดการ KernelSU เมื่อการ์ด STATUS ของ PadCTS แสดง [root ชั่วคราว (su)] เป็นอนุญาตแล้ว ก็พร้อมใช้งาน");
    row("guide_p5_title", "5단계 · PadCTS 설정과 동작 확인", "Step 5 · PadCTS setup and test", "第 5 步 · PadCTS 设置与验证", "ステップ 5 · PadCTS の設定と動作確認", "Шаг 5 · Настройка и проверка PadCTS", "ขั้นที่ 5 · ตั้งค่าและทดสอบ PadCTS");
    row("guide_p5_body", "SETUP에서 [Google 기본 어시스턴트로 설정]과 [화면 읽기 켜기]를 누르고 알림 권한을 허용하세요. 하단 바·전원 버튼 길게 누르기를 쓰려면 [Breeno 비활성화] 후 TRIGGERS에서 Breeno 로그 감시를 켭니다(선택). TRIGGERS의 [서클 투 서치 테스트]·[제미나이 테스트]와 빠른 설정 타일로 동작을 확인하세요.", "In SETUP tap [Set Google as default assistant] and [Turn on screen reading], and allow notifications. To use the bottom-bar and power-button long press, tap [Disable Breeno] and turn on the Breeno log watcher in TRIGGERS (optional). Check with [Test Circle to Search] and [Test Gemini] in TRIGGERS and the Quick Settings tiles.", "在 SETUP 中点按[设为默认 Google 助理]和[开启屏幕读取]，并允许通知权限。要使用长按底部导航栏和电源键，请点按[停用 Breeno]，再在 TRIGGERS 中开启 Breeno 日志监视（可选）。用 TRIGGERS 的[测试即圈即搜]和[测试 Gemini]以及快捷设置磁贴确认动作。", "SETUP で [Google をデフォルトのアシスタントに設定] と [画面読み取りをオン] を押し、通知権限を許可します。下部バー・電源ボタン長押しを使うには [Breeno を無効にする] の後、TRIGGERS で Breeno ログ監視をオンにします（任意）。TRIGGERS の [かこって検索をテスト]・[Gemini をテスト] とクイック設定タイルで動作を確認してください。", "В SETUP нажмите [Назначить Google ассистентом] и [Включить чтение экрана], разрешите уведомления. Для долгого нажатия нижней панели и кнопки питания нажмите [Отключить Breeno] и включите наблюдение за журналом Breeno в TRIGGERS (необязательно). Проверьте кнопками [Тест поиска по обводке] и [Тест Gemini] и плитками быстрых настроек.", "ใน SETUP กด [ตั้ง Google เป็นผู้ช่วยเริ่มต้น] และ [เปิดการอ่านหน้าจอ] แล้วอนุญาตการแจ้งเตือน หากจะใช้การกดแถบด้านล่างและปุ่มเปิดปิดค้าง ให้กด [ปิดใช้งาน Breeno] แล้วเปิดตัวเฝ้าดูบันทึก Breeno ใน TRIGGERS (ไม่บังคับ) ทดสอบด้วย [ทดสอบ Circle to Search] และ [ทดสอบ Gemini] และไทล์การตั้งค่าด่วน");
    row("guide_p6_title", "6단계 · 완전 재부팅 후 다시 켜기", "Step 6 · After a full reboot", "第 6 步 · 完全重启后重新开启", "ステップ 6 · 完全再起動後の復帰", "Шаг 6 · После полной перезагрузки", "ขั้นที่ 6 · หลังรีบูตเต็มรูปแบบ");
    row("guide_p6_body", "임시 루팅이라 완전 재부팅하면 루트가 풀려요. 앱과 설정은 그대로 남으니 Shark-en으로 임시 루팅만 다시 잡고 KernelSU에서 PadCTS를 허용하면 바로 다시 쓸 수 있어요. 설정을 바꿀 때는 일반 재부팅 대신 소프트 리부팅(Soft Reboot)을 쓰세요.", "Temporary root is lost on a full reboot. Apps and settings stay, so just root again with Shark-en and allow PadCTS in KernelSU to use it right away. Use Soft Reboot instead of a normal reboot when applying settings.", "临时 root 在完全重启后会失效。应用和设置都会保留，只需用 Shark-en 重新临时 root 并在 KernelSU 中允许 PadCTS，即可马上继续使用。更改设置时请使用软重启（Soft Reboot）而不是普通重启。", "一時 root は完全再起動で解除されます。アプリと設定は残るので、Shark-en で一時 root をやり直し KernelSU で PadCTS を許可すればすぐ使えます。設定を変えるときは通常再起動ではなくソフトリブート（Soft Reboot）を使ってください。", "При полной перезагрузке временный root снимается. Приложения и настройки остаются: просто снова получите root через Shark-en и разрешите PadCTS в KernelSU. Для применения настроек используйте Soft Reboot вместо обычной перезагрузки.", "root ชั่วคราวจะหลุดเมื่อรีบูตเต็มรูปแบบ แอปและการตั้งค่ายังอยู่ครบ เพียงทำ root ชั่วคราวด้วย Shark-en อีกครั้งและอนุญาต PadCTS ใน KernelSU ก็ใช้ต่อได้ทันที เมื่อเปลี่ยนการตั้งค่าให้ใช้ Soft Reboot แทนการรีบูตปกติ");
    row("guide_faq_title", "자주 묻는 질문 · 주의사항", "FAQ · Cautions", "常见问题 · 注意事项", "よくある質問・注意事項", "Частые вопросы и предостережения", "คำถามที่พบบ่อย · ข้อควรระวัง");
    row("guide_faq_1", "• KernelSU를 v3.3.2 이상으로 업데이트하지 마세요. 커널 LKM 버전이 어긋나 소프트 리부팅이 안 될 수 있어 v3.3.1을 유지하는 걸 권장합니다.", "• Do not update KernelSU to v3.3.2 or newer. A kernel LKM version mismatch can break Soft Reboot, so keep v3.3.1.", "• 不要把 KernelSU 更新到 v3.3.2 以上。内核 LKM 版本不匹配可能导致软重启失效，建议保持 v3.3.1。", "• KernelSU を v3.3.2 以上に更新しないでください。カーネル LKM のバージョンが合わずソフトリブートが効かなくなることがあるため、v3.3.1 のままがおすすめです。", "• Не обновляйте KernelSU до v3.3.2 или новее. Несовпадение версии LKM ядра может сломать Soft Reboot — держите v3.3.1.", "• อย่าอัปเดต KernelSU เป็น v3.3.2 ขึ้นไป เพราะเวอร์ชัน LKM ของเคอร์เนลอาจไม่ตรงและ Soft Reboot อาจไม่ทำงาน แนะนำให้ใช้ v3.3.1 ต่อไป");
    row("guide_faq_2", "• Breeno가 꺼지는 건 정상이에요. 하단 바 길게 누르기 감지 로그를 남기려면 Breeno를 비활성화해야 합니다. 삭제하지 말고 비활성화만 하세요.", "• Breeno being off is normal. Bottom-bar long-press detection needs Breeno disabled so its log line appears. Disable it; do not uninstall it.", "• Breeno 被停用是正常的。要留下长按底部导航栏的检测日志，必须停用 Breeno。不要卸载，只停用即可。", "• Breeno が無効になるのは正常です。下部バー長押しの検知ログを残すには Breeno を無効にする必要があります。削除せず無効にするだけにしてください。", "• То, что Breeno отключён, — нормально. Для обнаружения долгого нажатия нижней панели нужен журнал с выключенным Breeno. Не удаляйте его, только отключите.", "• การที่ Breeno ถูกปิดใช้งานเป็นเรื่องปกติ ต้องปิดใช้งาน Breeno เพื่อให้ยังมีบันทึกสำหรับตรวจจับการกดแถบด้านล่างค้าง อย่าถอนการติดตั้ง ให้ปิดใช้งานเท่านั้น");
    row("guide_faq_3", "• 완전 재부팅되면 루트와 로그 감시가 모두 꺼져요. Shark-en으로 임시 루팅을 다시 잡고 PadCTS를 열어 Breeno 로그 감시를 다시 켜면 됩니다.", "• A full reboot turns off both root and the log watcher. Root again with Shark-en, open PadCTS and turn the Breeno log watcher back on.", "• 完全重启后 root 和日志监视都会关闭。用 Shark-en 重新临时 root，打开 PadCTS 重新开启 Breeno 日志监视即可。", "• 完全再起動すると root もログ監視もオフになります。Shark-en で一時 root をやり直し、PadCTS を開いて Breeno ログ監視を再度オンにしてください。", "• Полная перезагрузка выключает и root, и наблюдение за журналом. Снова получите root через Shark-en, откройте PadCTS и включите наблюдение за журналом Breeno.", "• การรีบูตเต็มรูปแบบจะปิดทั้ง root และตัวเฝ้าดูบันทึก ให้ทำ root ชั่วคราวด้วย Shark-en อีกครั้ง เปิด PadCTS แล้วเปิดตัวเฝ้าดูบันทึก Breeno ใหม่");
    row("guide_faq_4", "• 최근 앱 목록에서 PadCTS를 숨기려면 RECENTS 카드의 토글을 켜세요. 이 화면 작업에만 적용되고 타일 동작은 그대로 유지돼요.", "• To hide PadCTS from recents, turn on the toggle in the RECENTS card. It applies only to this screen's task and tiles keep working.", "• 想在最近任务中隐藏 PadCTS，请开启 RECENTS 卡片中的开关。它只作用于本屏幕的任务，磁贴照常工作。", "• 最近のアプリ一覧から PadCTS を隠すには RECENTS カードのトグルをオンにします。この画面のタスクだけに適用され、タイルはそのまま動きます。", "• Чтобы скрыть PadCTS из недавних, включите переключатель в карточке RECENTS. Он влияет только на задачу этого экрана, а плитки продолжают работать.", "• หากต้องการซ่อน PadCTS จากรายการแอปล่าสุด ให้เปิดสวิตช์ในการ์ด RECENTS มีผลเฉพาะงานของหน้านี้ และไทล์ยังทำงานตามเดิม");
    row("guide_faq_5", "• 루팅 없이 쓰고 싶다면 비루팅 대안 OPD2515_CST를 참고하세요. 위 준비물 바로가기의 OPD2515_CST 버튼으로 열 수 있어요.", "• If you prefer not to root, see the non-root alternative OPD2515_CST. Open it with the OPD2515_CST button in the quick links above.", "• 不想 root 的话，可以参考免 root 替代方案 OPD2515_CST。用上方快捷链接中的 OPD2515_CST 按钮打开。", "• root せずに使いたい場合は非 root の代替 OPD2515_CST を参考にしてください。上のショートカットの OPD2515_CST ボタンから開けます。", "• Если не хотите root, посмотрите альтернативу без root — OPD2515_CST. Откройте её кнопкой OPD2515_CST в ссылках выше.", "• หากไม่ต้องการ root ให้ดูทางเลือกที่ไม่ต้อง root อย่าง OPD2515_CST เปิดได้ด้วยปุ่ม OPD2515_CST ในลิงก์ลัดด้านบน");
    row("guide_faq_6", "• 다른 감시 앱(OpdCTS 등)과 동시에 켜면 같은 동작이 두 번 실행될 수 있어요. 감시 앱은 하나만 켜세요.", "• Running another watcher app (such as OpdCTS) at the same time can trigger the same action twice. Keep only one watcher on.", "• 与其他监视应用（如 OpdCTS）同时开启时，同一操作可能执行两次。请只开启一个监视应用。", "• 他の監視アプリ（OpdCTS など）と同時にオンにすると同じ動作が二重に実行されることがあります。監視アプリは1つだけにしてください。", "• Одновременная работа с другим приложением-наблюдателем (например, OpdCTS) может выполнить действие дважды. Оставьте включённым только одно.", "• หากเปิดแอปเฝ้าดูอื่น (เช่น OpdCTS) พร้อมกัน การทำงานเดียวกันอาจถูกเรียกสองครั้ง ให้เปิดตัวเฝ้าดูเพียงตัวเดียว");
    row("guide_faq_7", "• 감시와 타일 실행은 화면이 켜져 있고 잠금이 해제된 상태에서만 동작해요.", "• The watcher and tiles work only while the screen is on and unlocked.", "• 监视和磁贴只在屏幕开启且已解锁时工作。", "• 監視とタイルは画面がオンでロック解除された状態でのみ動作します。", "• Наблюдение и плитки работают только при включённом и разблокированном экране.", "• ตัวเฝ้าดูและไทล์ทำงานได้เฉพาะเมื่อหน้าจอเปิดและปลดล็อกแล้ว");
    row("guide_faq_8", "• PadCTS는 어떤 로그 내용도 저장하거나 외부로 보내지 않아요. Google 앱의 화면 읽기(화면 텍스트·스크린샷)는 Google 어시스턴트 기능입니다.", "• PadCTS never stores or sends log contents anywhere. Screen reading (screen text and screenshots) is a Google assistant feature.", "• PadCTS 不会保存或外传任何日志内容。Google 应用的屏幕读取（屏幕文字与截图）是 Google 助理的功能。", "• PadCTS はログの内容を保存も外部送信も一切しません。Google アプリの画面読み取り（画面テキスト・スクリーンショット）は Google アシスタントの機能です。", "• PadCTS не сохраняет и никуда не отправляет содержимое журналов. Чтение экрана (текст и снимки) — функция ассистента Google.", "• PadCTS ไม่บันทึกหรือส่งเนื้อหาบันทึกใด ๆ ออกไป การอ่านหน้าจอ (ข้อความหน้าจอและภาพหน้าจอ) เป็นฟีเจอร์ของผู้ช่วย Google");
    row("guide_ps_title", "PC(ADB) PowerShell 원클릭 설치", "PC (ADB) one-click PowerShell setup", "PC（ADB）PowerShell 一键安装", "PC（ADB）PowerShell ワンクリック導入", "Установка в один клик через PC (ADB) PowerShell", "ติดตั้งคลิกเดียวผ่าน PowerShell บน PC (ADB)");
    row("guide_ps_body", "Windows PC에 태블릿을 USB로 연결하고 USB 디버깅을 켠 뒤, PowerShell에서 아래 한 줄을 붙여 넣고 실행하세요. ADB가 없으면 Google 공식 platform-tools를 자동으로 받고, 연결된 기기를 확인한 뒤 KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS 최신 APK를 내려받아 설치해요.", "Connect the tablet to a Windows PC by USB, turn on USB debugging, then paste this one line into PowerShell and run it. If ADB is missing it downloads Google's official platform-tools, checks the connected device, then downloads and installs the KernelSU v3.3.1, Shizuku, Shark-en v2.6.1 and latest PadCTS APKs.", "用 USB 把平板连接到 Windows PC 并打开 USB 调试，然后在 PowerShell 中粘贴并运行下面这一行。若没有 ADB，会自动下载 Google 官方 platform-tools，确认已连接设备后下载并安装 KernelSU v3.3.1、Shizuku、Shark-en v2.6.1、最新 PadCTS 的 APK。", "タブレットを USB で Windows PC につなぎ USB デバッグをオンにしたら、PowerShell に下の1行を貼り付けて実行します。ADB がなければ Google 公式 platform-tools を自動で取得し、接続端末を確認してから KernelSU v3.3.1・Shizuku・Shark-en v2.6.1・最新 PadCTS の APK をダウンロードしてインストールします。", "Подключите планшет к ПК с Windows по USB, включите отладку по USB, затем вставьте в PowerShell эту одну строку и выполните её. Если ADB нет, скрипт скачает официальные platform-tools Google, проверит подключённое устройство и установит APK KernelSU v3.3.1, Shizuku, Shark-en v2.6.1 и последнего PadCTS.", "เชื่อมต่อแท็บเล็ตกับ PC Windows ด้วย USB เปิดการดีบัก USB แล้ววางคำสั่งหนึ่งบรรทัดด้านล่างใน PowerShell และรัน หากไม่มี ADB จะดาวน์โหลด platform-tools ทางการของ Google ให้อัตโนมัติ ตรวจสอบอุปกรณ์ที่เชื่อมต่อ แล้วดาวน์โหลดและติดตั้ง APK ของ KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS ล่าสุด");
    row("guide_ps_copy_btn", "명령어 복사", "Copy command", "复制命令", "コマンドをコピー", "Скопировать команду", "คัดลอกคำสั่ง");
    row("guide_ps_copied_toast", "PowerShell 명령어를 클립보드에 복사했어요.", "PowerShell command copied to the clipboard.", "已将 PowerShell 命令复制到剪贴板。", "PowerShell コマンドをクリップボードにコピーしました。", "Команда PowerShell скопирована в буфер обмена.", "คัดลอกคำสั่ง PowerShell ไปยังคลิปบอร์ดแล้ว");
    row("guide_ps_copied_cmd_toast", "CMD 명령어를 클립보드에 복사했어요. 명령 프롬프트(CMD) 창에 붙여넣고 Enter를 누르세요.", "CMD command copied to the clipboard. Paste it into the Command Prompt (CMD) window and press Enter.", "已将 CMD 命令复制到剪贴板。请粘贴到命令提示符（CMD）窗口并按 Enter。", "CMD コマンドをクリップボードにコピーしました。コマンド プロンプト（CMD）に貼り付けて Enter を押してください。", "Команда CMD скопирована в буфер обмена. Вставьте её в окно командной строки (CMD) и нажмите Enter.", "คัดลอกคำสั่ง CMD ไปยังคลิปบอร์ดแล้ว วางในหน้าต่าง Command Prompt (CMD) แล้วกด Enter");
    row("guide_ps_copy_failed", "클립보드에 복사하지 못했어요.", "Could not copy to the clipboard.", "无法复制到剪贴板。", "クリップボードにコピーできませんでした。", "Не удалось скопировать в буфер обмена.", "คัดลอกไปยังคลิปบอร์ดไม่สำเร็จ");
    row("guide_ps_honest", "Android 보안상 USB 디버깅 허용 팝업, Shizuku 시작, Shark-en [One-click root], KernelSU 슈퍼유저 허용은 반드시 태블릿에서 직접 눌러야 해요. 스크립트는 앱 설치와 확인을 거친 안전한 ADB 설정까지만 자동으로 해 줍니다.", "For Android security, the USB debugging allow popup, starting Shizuku, Shark-en [One-click root] and allowing KernelSU superuser must be tapped on the tablet yourself. The script only automates installing the apps and the safe ADB settings you confirm.", "出于 Android 安全限制，USB 调试允许弹窗、启动 Shizuku、Shark-en [One-click root]、允许 KernelSU 超级用户必须在平板上亲自点按。脚本只自动完成应用安装和你确认过的安全 ADB 设置。", "Android のセキュリティ上、USB デバッグ許可のポップアップ、Shizuku の開始、Shark-en [One-click root]、KernelSU スーパーユーザー許可は必ずタブレットで自分で押す必要があります。スクリプトはアプリのインストールと確認済みの安全な ADB 設定までを自動化します。", "Из-за безопасности Android окно разрешения отладки по USB, запуск Shizuku, Shark-en [One-click root] и разрешение суперпользователя KernelSU нужно нажимать на планшете самостоятельно. Скрипт автоматизирует только установку приложений и безопасные настройки ADB после подтверждения.", "ด้วยความปลอดภัยของ Android หน้าต่างอนุญาตการดีบัก USB การเริ่ม Shizuku การกด [One-click root] ใน Shark-en และการอนุญาตซูเปอร์ยูสเซอร์ของ KernelSU ต้องแตะบนแท็บเล็ตเอง สคริปต์ช่วยอัตโนมัติเพียงการติดตั้งแอปและการตั้งค่า ADB ที่ปลอดภัยหลังได้รับการยืนยัน");
    row("guide_ps_options", "옵션: -InstallPadFont (PadFont도 설치) · -SkipKernelSU · -SkipShizuku · -SkipShark · -DryRun (다운로드·설치 없이 계획만 출력)", "Options: -InstallPadFont (also install PadFont) · -SkipKernelSU · -SkipShizuku · -SkipShark · -DryRun (print the plan without downloading or installing)", "选项：-InstallPadFont（同时安装 PadFont）· -SkipKernelSU · -SkipShizuku · -SkipShark · -DryRun（只输出计划，不下载也不安装）", "オプション: -InstallPadFont（PadFont も導入）· -SkipKernelSU · -SkipShizuku · -SkipShark · -DryRun（ダウンロード・インストールせず計画だけ表示）", "Параметры: -InstallPadFont (также установить PadFont) · -SkipKernelSU · -SkipShizuku · -SkipShark · -DryRun (только показать план, без скачивания и установки)", "ตัวเลือก: -InstallPadFont (ติดตั้ง PadFont ด้วย) · -SkipKernelSU · -SkipShizuku · -SkipShark · -DryRun (แสดงแผนโดยไม่ดาวน์โหลดหรือติดตั้ง)");
    row("guide_ps_cmd_ps", "PowerShell 5.1+ (권장)", "PowerShell 5.1+ (recommended)", "PowerShell 5.1+（推荐）", "PowerShell 5.1+（推奨）", "PowerShell 5.1+ (рекомендуется)", "PowerShell 5.1+ (แนะนำ)");
    row("guide_ps_cmd_cmd", "Windows 명령 프롬프트 (CMD)", "Windows Command Prompt (CMD)", "Windows 命令提示符（CMD）", "Windows コマンド プロンプト (CMD)", "Командная строка Windows (CMD)", "พรอมต์คำสั่ง Windows (CMD)");
    row("guide_ps_autolang", "PC 표시 언어를 자동으로 감지해 한국어·English·中文·日本語·Русский·ไทย로 안내해요(그 외 언어는 English). 언어를 고정하려면: {1}", "The script detects your PC display language and speaks 한국어·English·中文·日本語·Русский·ไทย (any other language falls back to English). To force a language: {1}", "脚本会自动识别电脑显示语言并使用 한국어·English·中文·日本語·Русский·ไทย（其他语言回退为 English）。要固定语言：{1}", "PC の表示言語を自動判定し、한국어·English·中文·日本語·Русский·ไทย で案内します（それ以外は English）。言語を固定するには: {1}", "Скрипт сам определяет язык системы и говорит на 한국어·English·中文·日本語·Русский·ไทย (для остальных — English). Чтобы задать язык вручную: {1}", "สคริปต์ตรวจภาษาของ PC โดยอัตโนมัติและแสดงเป็น 한국어·English·中文·日本語·Русский·ไทย (ภาษาอื่นใช้ English) หากต้องการล็อกภาษา: {1}");
    row("guide_ps_summary", "마지막에는 ADB · 기기 연결 · Google 앱 · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google 어시스턴트 역할 · Breeno 비활성화 · 알림/배터리 상태를 PASS/FAIL/SKIP/UNKNOWN 표로 정리해 보여 줘요.", "At the end it prints a PASS/FAIL/SKIP/UNKNOWN table for ADB, device connection, Google app, KernelSU v3.3.1, Shizuku, Shark-en v2.6.1, PadCTS, Google assistant role, Breeno disabled, and notifications/battery.", "最后会以 PASS/FAIL/SKIP/UNKNOWN 表格汇总 ADB、设备连接、Google 应用、KernelSU v3.3.1、Shizuku、Shark-en v2.6.1、PadCTS、Google 助理角色、Breeno 停用、通知/电池状态。", "最後に ADB・端末接続・Google アプリ・KernelSU v3.3.1・Shizuku・Shark-en v2.6.1・PadCTS・Google アシスタントの役割・Breeno 無効化・通知/バッテリーの状態を PASS/FAIL/SKIP/UNKNOWN の表で表示します。", "В конце выводится таблица PASS/FAIL/SKIP/UNKNOWN по пунктам: ADB, подключение устройства, приложение Google, KernelSU v3.3.1, Shizuku, Shark-en v2.6.1, PadCTS, роль ассистента Google, Breeno отключён, уведомления/батарея.", "ตอนท้ายจะแสดงตาราง PASS/FAIL/SKIP/UNKNOWN ของ ADB · การเชื่อมต่ออุปกรณ์ · แอป Google · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · บทบาทผู้ช่วย Google · ปิดใช้งาน Breeno · การแจ้งเตือน/แบตเตอรี่");
    row("guide_ps_optional", "설치 뒤에는 확인을 거쳐 Google 어시스턴트 역할·화면 읽기, Breeno 비활성화(원할 때만), PadCTS 알림 권한·배터리 화이트리스트를 적용할 수 있어요. Google 앱이 없으면 태블릿에서 Play 스토어를 자동으로 열어 줍니다.", "After installing, with your confirmation it can set the Google assistant role and screen reading, disable Breeno (only if you want), and grant PadCTS notifications plus the battery whitelist. If the Google app is missing it opens the Play Store on the tablet for you.", "安装后经你确认，可以设置 Google 助理角色与屏幕读取、停用 Breeno（仅在你需要时）、授予 PadCTS 通知权限并加入电池白名单。若缺少 Google 应用，会自动在平板上打开 Play 商店。", "インストール後、確認のうえ Google アシスタントの役割と画面読み取り、Breeno の無効化（希望時のみ）、PadCTS の通知権限とバッテリー許可リストを適用できます。Google アプリがなければタブレットで Play ストアを自動で開きます。", "После установки, с вашего подтверждения, скрипт может задать роль ассистента Google и чтение экрана, отключить Breeno (только если нужно) и выдать PadCTS уведомления и белый список батареи. Если приложения Google нет, откроет Play Store на планшете.", "หลังติดตั้ง เมื่อได้รับการยืนยันจากคุณ จะตั้งบทบาทผู้ช่วย Google และการอ่านหน้าจอ ปิดใช้งาน Breeno (เฉพาะเมื่อต้องการ) และอนุญาตการแจ้งเตือนพร้อมไวต์ลิสต์แบตเตอรี่ให้ PadCTS หากไม่มีแอป Google จะเปิด Play Store บนแท็บเล็ตให้");
    row("guide_step1", "1  Shark-en v2.6.1로 임시 루팅(KernelSU v3.3.1)하고, KernelSU 알림에서 PadCTS의 su 요청을 허용하세요.", "1  Temporarily root with Shark-en v2.6.1 (KernelSU v3.3.1) and allow PadCTS's su request in the KernelSU notification.", "1  用 Shark-en v2.6.1 临时 root（KernelSU v3.3.1），并在 KernelSU 通知中允许 PadCTS 的 su 请求。", "1  Shark-en v2.6.1 で一時 root（KernelSU v3.3.1）し、KernelSU の通知で PadCTS の su リクエストを許可してください。", "1  Получите временный root через Shark-en v2.6.1 (KernelSU v3.3.1) и разрешите запрос su для PadCTS в уведомлении KernelSU.", "1  ทำ root ชั่วคราวด้วย Shark-en v2.6.1 (KernelSU v3.3.1) และอนุญาตคำขอ su ของ PadCTS ในการแจ้งเตือน KernelSU");
    row("guide_step2", "2  SETUP에서 [Google 기본 어시스턴트로 설정]과 [화면 읽기 켜기]를 누르세요. 감시를 쓸 거면 [Breeno 비활성화]도 누릅니다(초기값은 자동 백업).", "2  In SETUP, tap [Set Google as default assistant] and [Turn on screen reading]. If you will use the watcher, also tap [Disable Breeno] (original values are backed up automatically).", "2  在 SETUP 中点按[设为默认 Google 助理]和[开启屏幕读取]。若要使用监视，也请点按[停用 Breeno]（初始值会自动备份）。", "2  SETUP で [Google をデフォルトのアシスタントに設定] と [画面読み取りをオン] を押します。監視を使う場合は [Breeno を無効にする] も押します（初期値は自動バックアップ）。", "2  В SETUP нажмите [Назначить Google ассистентом] и [Включить чтение экрана]. Если будете пользоваться наблюдением, нажмите также [Отключить Breeno] (исходные значения сохраняются автоматически).", "2  ใน SETUP กด [ตั้ง Google เป็นผู้ช่วยเริ่มต้น] และ [เปิดการอ่านหน้าจอ] หากจะใช้ตัวเฝ้าดู ให้กด [ปิดใช้งาน Breeno] ด้วย (ค่าเดิมจะสำรองอัตโนมัติ)");
    row("guide_step3", "3  TRIGGERS에서 두 버튼을 테스트하고, 알림 패널 편집에서 '서클 투 서치 (CTS)'·'제미나이' 타일을 추가하세요.", "3  Test both buttons in TRIGGERS, then add the 'Circle to Search (CTS)' and 'Gemini' tiles in the notification panel edit screen.", "3  在 TRIGGERS 中测试两个按钮，并在通知栏编辑中添加“即圈即搜 (CTS)”和“Gemini”磁贴。", "3  TRIGGERS で2つのボタンをテストし、通知パネルの編集で「かこって検索 (CTS)」・「Gemini」タイルを追加してください。", "3  Проверьте обе кнопки в TRIGGERS и добавьте плитки «Поиск по обводке (CTS)» и «Gemini» в редактировании панели уведомлений.", "3  ทดสอบปุ่มทั้งสองใน TRIGGERS แล้วเพิ่มไทล์ 'Circle to Search (CTS)' และ 'Gemini' ในการแก้ไขแผงการแจ้งเตือน");
    row("guide_limit_title", "정직한 한계", "Honest limits", "诚实的限制", "正直な限界", "Честные ограничения", "ข้อจำกัดตามจริง");
    row("guide_limit_body", "하단 제스처 바 길게 누르기·전원 버튼 하드웨어 가로채기는 Vector 훅 없이는 OS가 막아 두었으며, 빠른 설정 타일·원탭·Breeno 로그 감시로 안전하게 대체합니다.", "The OS blocks intercepting the bottom gesture bar and the hardware power button without Vector hooks, so PadCTS safely replaces them with Quick Settings tiles, one-tap launch and the Breeno log watcher.", "没有 Vector 钩子时，系统会阻止拦截底部手势栏和电源键硬件，因此用快捷设置磁贴、一键启动和 Breeno 日志监视安全替代。", "Vector フックなしでは下部ジェスチャーバー長押し・電源ボタンのハードウェア横取りは OS が塞いでいるため、クイック設定タイル・ワンタップ・Breeno ログ監視で安全に代替します。", "ОС не даёт перехватывать долгое нажатие нижней панели жестов и аппаратную кнопку питания без хуков Vector, поэтому PadCTS безопасно заменяет их плитками, запуском в одно касание и наблюдением за журналом Breeno.", "ระบบไม่อนุญาตให้ดักจับการกดแถบ gesture ด้านล่างค้างและปุ่มเปิดปิดฮาร์ดแวร์หากไม่มีฮุก Vector จึงใช้ไทล์การตั้งค่าด่วน การแตะครั้งเดียว และตัวเฝ้าดูบันทึก Breeno แทนอย่างปลอดภัย");
    row("guide_preverify_title", "실기기 검증 전 빌드예요", "Pre-release before on-device verification", "尚未在实机验证的版本", "実機検証前のビルドです", "Сборка до проверки на устройстве", "บิลด์ก่อนการตรวจสอบบนอุปกรณ์จริง");
    row("guide_preverify_body", "OPD2515 · ColorOS 17 실기기에서 아직 확인하지 않았어요. 직접 호출(showSessionFromSession)과 로그 패턴은 JngVedere/OPD2515_CST가 OPD2515에서 관찰한 방식을 근거로 하며, 이 앱에서의 동작은 기기에서 확인이 필요해요.", "Not yet verified on an OPD2515 · ColorOS 17 device. The direct call (showSessionFromSession) and log patterns are based on what JngVedere/OPD2515_CST observed on OPD2515; actual behavior in this app needs on-device checking.", "尚未在 OPD2515 · ColorOS 17 实机上确认。直接调用（showSessionFromSession）和日志模式依据 JngVedere/OPD2515_CST 在 OPD2515 上观察到的结果，本应用中的实际行为需在设备上确认。", "OPD2515 · ColorOS 17 の実機ではまだ確認していません。直接呼び出し (showSessionFromSession) とログパターンは JngVedere/OPD2515_CST が OPD2515 で観察した方式に基づき、このアプリでの動作は端末での確認が必要です。", "На устройстве OPD2515 · ColorOS 17 ещё не проверено. Прямой вызов (showSessionFromSession) и шаблоны журналов основаны на наблюдениях JngVedere/OPD2515_CST на OPD2515; фактическое поведение в этом приложении нужно проверить на устройстве.", "ยังไม่ได้ตรวจสอบบนอุปกรณ์ OPD2515 · ColorOS 17 การเรียกโดยตรง (showSessionFromSession) และรูปแบบบันทึกอ้างอิงจากสิ่งที่ JngVedere/OPD2515_CST สังเกตบน OPD2515 พฤติกรรมจริงในแอปนี้ต้องตรวจสอบบนอุปกรณ์");
    row("guide_notes_title", "알아두면 좋은 점", "Good to know", "值得了解", "知っておくと便利なこと", "Полезно знать", "เรื่องน่ารู้");
    row("guide_notes_1", "• 직접 호출은 su로 app_process(helper dex)를 실행해 시스템 voiceinteraction 서비스에 showSessionFromSession을 요청해요. Xposed·Vector·Zygisk·런처 훅은 전혀 쓰지 않아요.", "• The direct call runs app_process (helper dex) via su and asks the system voiceinteraction service for showSessionFromSession. No Xposed, Vector, Zygisk or launcher hooks at all.", "• 直接调用通过 su 运行 app_process（helper dex），向系统 voiceinteraction 服务请求 showSessionFromSession。完全不使用 Xposed、Vector、Zygisk 或桌面钩子。", "• 直接呼び出しは su で app_process（helper dex）を実行し、システムの voiceinteraction サービスに showSessionFromSession を要求します。Xposed・Vector・Zygisk・ランチャーフックは一切使いません。", "• Прямой вызов запускает app_process (helper dex) через su и запрашивает showSessionFromSession у системного сервиса voiceinteraction. Xposed, Vector, Zygisk и хуки лаунчера не используются вовсе.", "• การเรียกโดยตรงรัน app_process (helper dex) ผ่าน su และขอ showSessionFromSession จากบริการ voiceinteraction ของระบบ ไม่ใช้ Xposed, Vector, Zygisk หรือฮุกตัวเรียกใช้เลย");
    row("guide_notes_2", "• 직접 호출이 거부되면 CTS는 Google 핸드오프 → ASSIST → Google 검색, 제미나이는 Google 음성 검색 → ASSIST → Gemini 앱 → Google 검색 순서로 대체해요.", "• If the direct call is refused, CTS falls back in order: Google handoff → ASSIST → Google search; Gemini: Google voice search → ASSIST → Gemini app → Google search.", "• 直接调用被拒绝时，CTS 依次替代为 Google 交接 → ASSIST → Google 搜索；Gemini 依次为 Google 语音搜索 → ASSIST → Gemini 应用 → Google 搜索。", "• 直接呼び出しが拒否された場合、CTS は Google ハンドオフ → ASSIST → Google 検索、Gemini は Google 音声検索 → ASSIST → Gemini アプリ → Google 検索の順に代替します。", "• Если прямой вызов отклонён, CTS переходит по порядку: Google handoff → ASSIST → поиск Google; Gemini: голосовой поиск Google → ASSIST → приложение Gemini → поиск Google.", "• หากการเรียกโดยตรงถูกปฏิเสธ CTS จะลองตามลำดับ Google handoff → ASSIST → ค้นหา Google ส่วน Gemini คือ ค้นหาด้วยเสียง Google → ASSIST → แอป Gemini → ค้นหา Google");
    row("guide_notes_3", "• Lens·Search Live 딥링크는 이 ROM에서 스스로 닫혀 대체 경로에서 뺐어요(참고 앱 실기기 관찰).", "• Lens and Search Live deep links close themselves on this ROM, so they were left out of the fallbacks (observed on-device in the reference app).", "• Lens 和 Search Live 深度链接在此 ROM 上会自动关闭，已从替代路径中移除（参考应用实机观察）。", "• Lens・Search Live のディープリンクはこの ROM で勝手に閉じるため、代替経路から外しました（参考アプリの実機観察）。", "• Диплинки Lens и Search Live сами закрываются на этой ROM, поэтому исключены из запасных маршрутов (наблюдение эталонного приложения на устройстве).", "• ดีปลิงก์ Lens และ Search Live ปิดตัวเองบน ROM นี้ จึงตัดออกจากเส้นทางสำรอง (จากการสังเกตแอปอ้างอิงบนอุปกรณ์)");
    row("guide_notes_4", "• 작업 파일은 /data/adb/padcts/ 에만 저장돼요: padcts.sh, trigger-helper.dex, backup.env, watch.pid.", "• Working files are stored only in /data/adb/padcts/: padcts.sh, trigger-helper.dex, backup.env, watch.pid.", "• 工作文件仅保存在 /data/adb/padcts/：padcts.sh、trigger-helper.dex、backup.env、watch.pid。", "• 作業ファイルは /data/adb/padcts/ にのみ保存されます: padcts.sh, trigger-helper.dex, backup.env, watch.pid。", "• Рабочие файлы хранятся только в /data/adb/padcts/: padcts.sh, trigger-helper.dex, backup.env, watch.pid.", "• ไฟล์ทำงานถูกเก็บไว้ที่ /data/adb/padcts/ เท่านั้น: padcts.sh, trigger-helper.dex, backup.env, watch.pid");
    row("guide_notes_5", "• OpdCTS 등 다른 감시 앱과 동시에 켜면 같은 동작이 두 번 실행될 수 있어요.", "• Running alongside another watcher app such as OpdCTS can trigger the same action twice.", "• 与 OpdCTS 等其他监视应用同时开启时，可能同一操作会执行两次。", "• OpdCTS など他の監視アプリと同時にオンにすると、同じ動作が二重に実行されることがあります。", "• При одновременной работе с другими приложениями-наблюдателями (например, OpdCTS) одно действие может выполниться дважды.", "• หากเปิดพร้อมแอปเฝ้าดูอื่น เช่น OpdCTS การทำงานเดียวกันอาจถูกเรียกสองครั้ง");
    row("guide_notes_6", "• /system 파티션은 수정하지 않아요. 완전 재부팅하면 임시 루팅과 함께 su 기능이 모두 풀려요.", "• The /system partition is never modified. A full reboot removes temporary root and all su functions.", "• 不修改 /system 分区。完全重启后，临时 root 和所有 su 功能都会解除。", "• /system パーティションは変更しません。完全再起動すると一時 root とともに su 機能がすべて解除されます。", "• Раздел /system не изменяется. Полная перезагрузка снимает временный root и все функции su.", "• ไม่แก้ไขพาร์ทิชัน /system การรีบูตเต็มรูปแบบจะยกเลิก root ชั่วคราวและฟังก์ชัน su ทั้งหมด");

    // ---- errors / sources ----
    row("error_need_root", "임시 루팅(su)을 허용해야 실행할 수 있어요.", "Allow temporary root (su) to run this.", "需要允许临时 root（su）才能执行。", "実行するには一時 root（su）を許可してください。", "Разрешите временный root (su), чтобы выполнить.", "ต้องอนุญาต root ชั่วคราว (su) จึงจะทำงานได้");
    row("error_run_failed", "실행 중 오류: {1}", "Error while running: {1}", "运行中出错：{1}", "実行中のエラー: {1}", "Ошибка при выполнении: {1}", "เกิดข้อผิดพลาดระหว่างทำงาน: {1}");
    row("error_watch_stop_failed", "감시를 끄는 중 오류: {1}", "Error turning off the watcher: {1}", "关闭监视时出错：{1}", "監視をオフにする際のエラー: {1}", "Ошибка при отключении наблюдения: {1}", "เกิดข้อผิดพลาดขณะปิดตัวเฝ้าดู: {1}");
    row("error_watch_need_root", "임시 루팅(su)을 허용해야 감시를 켤 수 있어요.", "Allow temporary root (su) to turn on the watcher.", "需要允许临时 root（su）才能开启监视。", "監視をオンにするには一時 root（su）を許可してください。", "Разрешите временный root (su), чтобы включить наблюдение.", "ต้องอนุญาต root ชั่วคราว (su) จึงจะเปิดตัวเฝ้าดูได้");
    row("error_watch_need_google", "Google 앱을 먼저 사용 설정해야 감시를 켤 수 있어요.", "Enable the Google app first to turn on the watcher.", "请先启用 Google 应用才能开启监视。", "監視をオンにするには先に Google アプリを有効にしてください。", "Сначала включите приложение Google, чтобы включить наблюдение.", "ต้องเปิดใช้งานแอป Google ก่อนจึงจะเปิดตัวเฝ้าดูได้");
    row("notif_missing_watch_warning", "알림 권한이 없으면 감시 알림이 보이지 않을 수 있어요. 감시는 계속 실행할 수 있습니다.", "Without notification permission, the watcher notification may not appear. The watcher can still keep running.", "没有通知权限时，可能看不到监视通知。监视仍可继续运行。", "通知の権限がないと監視通知が表示されないことがあります。監視は引き続き実行できます。", "Без разрешения на уведомления уведомление наблюдения может не показываться. Наблюдение всё равно может работать.", "หากไม่มีสิทธิ์การแจ้งเตือน การแจ้งเตือนตัวเฝ้าดูอาจไม่แสดง ตัวเฝ้าดูยังทำงานต่อได้");
    row("error_watch_start_failed", "감시 서비스를 시작하지 못했어요: {1}", "Could not start the watcher service: {1}", "无法启动监视服务：{1}", "監視サービスを開始できませんでした: {1}", "Не удалось запустить службу наблюдения: {1}", "เริ่มบริการตัวเฝ้าดูไม่สำเร็จ: {1}");
    row("source_app", "앱", "App", "应用", "アプリ", "Приложение", "แอป");
    row("source_watch", "감시", "Watcher", "监视", "監視", "Наблюдение", "ตัวเฝ้าดู");
    row("source_tile", "타일", "Tile", "磁贴", "タイル", "Плитка", "ไทล์");

    // ---- trigger plan / runner ----
    row("step_direct_cts", "Google 음성 세션 직접 호출 (CTS)", "Direct Google voice session call (CTS)", "直接调用 Google 语音会话（CTS）", "Google 音声セッションを直接呼び出し (CTS)", "Прямой вызов голосовой сессии Google (CTS)", "เรียกเซสชันเสียง Google โดยตรง (CTS)");
    row("step_direct_gemini", "Google 음성 세션 직접 호출 (제미나이)", "Direct Google voice session call (Gemini)", "直接调用 Google 语音会话（Gemini）", "Google 音声セッションを直接呼び出し (Gemini)", "Прямой вызов голосовой сессии Google (Gemini)", "เรียกเซสชันเสียง Google โดยตรง (Gemini)");
    row("step_handoff", "Google 핸드오프 액티비티", "Google handoff activity", "Google 交接 Activity", "Google ハンドオフアクティビティ", "Активность Google handoff", "Activity Google handoff");
    row("step_assist", "시스템 어시스턴트(ASSIST)", "System assistant (ASSIST)", "系统助理（ASSIST）", "システムアシスタント (ASSIST)", "Системный ассистент (ASSIST)", "ผู้ช่วยระบบ (ASSIST)");
    row("step_voice", "Google 음성 검색", "Google voice search", "Google 语音搜索", "Google 音声検索", "Голосовой поиск Google", "ค้นหาด้วยเสียง Google");
    row("step_bard", "Gemini 앱", "Gemini app", "Gemini 应用", "Gemini アプリ", "Приложение Gemini", "แอป Gemini");
    row("step_search", "Google 검색", "Google search", "Google 搜索", "Google 検索", "Поиск Google", "ค้นหา Google");
    row("warm_label_gemini", "상주 헬퍼 직접 호출 (제미나이)", "Resident helper direct call (Gemini)", "常驻助手直接调用（Gemini）", "常駐ヘルパー直接呼び出し (Gemini)", "Прямой вызов через постоянный помощник (Gemini)", "เรียกผ่านตัวช่วยที่ทำงานอยู่โดยตรง (Gemini)");
    row("warm_label_cts", "상주 헬퍼 직접 호출 (CTS)", "Resident helper direct call (CTS)", "常驻助手直接调用（CTS）", "常駐ヘルパー直接呼び出し (CTS)", "Прямой вызов через постоянный помощник (CTS)", "เรียกผ่านตัวช่วยที่ทำงานอยู่โดยตรง (CTS)");
    row("route_warm", "빠른 호출", "Fast call", "快速调用", "高速呼び出し", "Быстрый вызов", "การเรียกเร็ว");
    row("route_direct", "기본 호출", "Direct call", "直接调用", "通常呼び出し", "Прямой вызов", "การเรียกปกติ");
    row("route_fallback", "폴백", "Fallback", "后备", "フォールバック", "Резервный", "สำรอง");
    row("kind_gemini", "제미나이", "Gemini", "Gemini", "Gemini", "Gemini", "Gemini");
    row("kind_cts", "서클 투 서치", "Circle to Search", "即圈即搜", "かこって検索", "Поиск по обводке", "Circle to Search");
    row("outcome_ok", "{1} 호출 완료 · {2}ms", "{1} call complete · {2}ms", "{1} 调用完成 · {2}ms", "{1} 呼び出し完了 · {2}ms", "{1}: вызов выполнен · {2}ms", "เรียก {1} สำเร็จ · {2}ms");
    row("outcome_ok_path", "{1} 호출 완료 · {2}ms ({3})", "{1} call complete · {2}ms ({3})", "{1} 调用完成 · {2}ms（{3}）", "{1} 呼び出し完了 · {2}ms ({3})", "{1}: вызов выполнен · {2}ms ({3})", "เรียก {1} สำเร็จ · {2}ms ({3})");
    row("outcome_fail_ms", "{1} 호출 실패 · {2}ms", "{1} call failed · {2}ms", "{1} 调用失败 · {2}ms", "{1} 呼び出し失敗 · {2}ms", "{1}: вызов не удался · {2}ms", "เรียก {1} ไม่สำเร็จ · {2}ms");
    row("outcome_fail", "{1} 실행 실패", "{1} failed to run", "{1} 运行失败", "{1} の実行に失敗", "{1}: не удалось запустить", "เรียกใช้ {1} ไม่สำเร็จ");
    row("tr_screen_off", "화면이 꺼져 있어 실행하지 않았어요.", "The screen is off, so nothing was run.", "屏幕已关闭，未运行。", "画面がオフのため実行しませんでした。", "Экран выключен, запуск не выполнен.", "หน้าจอปิดอยู่ จึงไม่ได้ทำงาน");
    row("tr_locked", "잠금을 해제한 뒤 다시 눌러 주세요.", "Unlock the device and tap again.", "请解锁后再次点按。", "ロックを解除してからもう一度押してください。", "Разблокируйте устройство и нажмите снова.", "ปลดล็อกแล้วแตะอีกครั้ง");
    row("toast_ok", "{1} 요청을 전달했어요 · {2} · {3}ms", "{1} request delivered · {2} · {3}ms", "{1} 请求已送达 · {2} · {3}ms", "{1} リクエストを送信しました · {2} · {3}ms", "{1}: запрос отправлен · {2} · {3}ms", "ส่งคำขอ {1} แล้ว · {2} · {3}ms");
    row("toast_ok_path", "{1} 요청을 전달했어요 · {2} · {3}ms ({4})", "{1} request delivered · {2} · {3}ms ({4})", "{1} 请求已送达 · {2} · {3}ms（{4}）", "{1} リクエストを送信しました · {2} · {3}ms ({4})", "{1}: запрос отправлен · {2} · {3}ms ({4})", "ส่งคำขอ {1} แล้ว · {2} · {3}ms ({4})");
    row("tr_not_run", "실행하지 못했어요.", "Could not run.", "未能运行。", "実行できませんでした。", "Не удалось выполнить.", "ไม่สามารถทำงานได้");
    row("toast_fail", "{1} 실행 실패 · {2}", "{1} failed to run · {2}", "{1} 运行失败 · {2}", "{1} の実行に失敗 · {2}", "{1}: не удалось запустить · {2}", "เรียกใช้ {1} ไม่สำเร็จ · {2}");

    // ---- WatcherService notifications ----
    row("watch_channel_name", "PadCTS 감시", "PadCTS watch", "PadCTS 监视", "PadCTS 監視", "Наблюдение PadCTS", "ตัวเฝ้าดู PadCTS");
    row("watch_channel_desc", "Breeno·전원 버튼 로그 감시 상태", "Breeno and power-button log watcher status", "Breeno 与电源键日志监视状态", "Breeno・電源ボタンのログ監視状態", "Состояние наблюдения за журналом Breeno и кнопки питания", "สถานะตัวเฝ้าดูบันทึก Breeno และปุ่มเปิดปิด");
    row("watch_preparing", "Breeno 로그 감시 준비 중…", "Preparing Breeno log watcher…", "正在准备 Breeno 日志监视…", "Breeno ログ監視を準備中…", "Подготовка наблюдения за журналом Breeno…", "กำลังเตรียมตัวเฝ้าดูบันทึก Breeno…");
    row("watch_err_su", "su 실행 실패: {1}", "su launch failed: {1}", "su 运行失败：{1}", "su の実行に失敗: {1}", "Ошибка запуска su: {1}", "เรียกใช้ su ไม่สำเร็จ: {1}");
    row("watch_err_process", "감시 처리 오류: {1}", "Watcher processing error: {1}", "监视处理出错：{1}", "監視処理のエラー: {1}", "Ошибка обработки наблюдения: {1}", "เกิดข้อผิดพลาดในการประมวลผลตัวเฝ้าดู: {1}");
    row("watch_event_bar", "하단 바 길게 누르기 감지 → 서클 투 서치", "Bottom-bar long press detected → Circle to Search", "检测到长按底部导航栏 → 即圈即搜", "下部バー長押しを検知 → かこって検索", "Обнаружено долгое нажатие нижней панели → Поиск по обводке", "ตรวจพบการกดแถบด้านล่างค้าง → Circle to Search");
    row("watch_event_home", "홈 버튼 길게 누르기 감지 → 서클 투 서치", "Home button long press detected → Circle to Search", "检测到长按主页键 → 即圈即搜", "ホームボタン長押しを検知 → かこって検索", "Обнаружено долгое нажатие кнопки «Домой» → Поиск по обводке", "ตรวจพบการกดปุ่ม Home ค้าง → Circle to Search");
    row("watch_event_power", "전원 버튼 길게 누르기 감지 → 제미나이", "Power-button long press detected → Gemini", "检测到长按电源键 → Gemini", "電源ボタン長押しを検知 → Gemini", "Обнаружено долгое нажатие кнопки питания → Gemini", "ตรวจพบการกดปุ่มเปิดปิดค้าง → Gemini");
    row("watch_event_google_died", "최근 앱 정리로 Google 종료 감지 (실행하지 않음)", "Google stopped by recents cleanup detected (not launched)", "检测到最近任务清理导致 Google 结束（不运行）", "最近のアプリ整理で Google の終了を検知（実行しない）", "Обнаружено завершение Google при очистке недавних (не запускается)", "ตรวจพบ Google หยุดลงจากการล้างแอปล่าสุด (ไม่เรียกใช้)");
    row("watch_notif_idle", "하단 바 → CTS · 전원 버튼 길게 → 제미나이", "Bottom bar → CTS · Power long press → Gemini", "底部导航栏 → CTS · 长按电源键 → Gemini", "下部バー → CTS · 電源ボタン長押し → Gemini", "Нижняя панель → CTS · Долгое нажатие питания → Gemini", "แถบด้านล่าง → CTS · กดปุ่มเปิดปิดค้าง → Gemini");
    row("watch_notif_last", "마지막: {1}", "Last: {1}", "上次：{1}", "最後: {1}", "Последнее: {1}", "ล่าสุด: {1}");
    row("watch_notif_title", "PadCTS Breeno 로그 감시", "PadCTS Breeno log watcher", "PadCTS Breeno 日志监视", "PadCTS Breeno ログ監視", "PadCTS — наблюдение за журналом Breeno", "ตัวเฝ้าดูบันทึก Breeno ของ PadCTS");
    row("watch_notif_stop", "끄기", "Stop", "停止", "停止", "Выкл.", "ปิด");
    row("watch_finished", "감시가 종료됐어요.", "The watcher stopped.", "监视已结束。", "監視が終了しました。", "Наблюдение завершено.", "ตัวเฝ้าดูหยุดแล้ว");
    row("watch_finished_err", "감시가 종료됐어요 · {1}", "The watcher stopped · {1}", "监视已结束 · {1}", "監視が終了しました · {1}", "Наблюдение завершено · {1}", "ตัวเฝ้าดูหยุดแล้ว · {1}");

    // ---- Quick Settings tile ----
    row("tile_subtitle", "누르면 실행", "Tap to run", "点按运行", "タップで実行", "Нажмите для запуска", "แตะเพื่อทำงาน");
    row("tile_label_cts", "서클 투 서치 (CTS)", "Circle to Search (CTS)", "即圈即搜 (CTS)", "かこって検索 (CTS)", "Поиск по обводке (CTS)", "Circle to Search (CTS)");
    row("tile_label_gemini", "제미나이", "Gemini", "Gemini", "Gemini", "Gemini", "Gemini");

    // ---- CtsRepository / RootRunner details ----
    row("repo_err_no_script", "APK에 padcts.sh가 없어요.", "padcts.sh is missing from the APK.", "APK 中没有 padcts.sh。", "APK に padcts.sh がありません。", "В APK отсутствует padcts.sh.", "ไม่มี padcts.sh ใน APK");
    row("repo_err_no_dex", "APK에 trigger-helper.dex가 없어요.", "trigger-helper.dex is missing from the APK.", "APK 中没有 trigger-helper.dex。", "APK に trigger-helper.dex がありません。", "В APK отсутствует trigger-helper.dex.", "ไม่มี trigger-helper.dex ใน APK");
    row("repo_err_deploy", "준비 파일 배포 실패: {1}", "Failed to deploy support files: {1}", "部署准备文件失败：{1}", "準備ファイルの配布に失敗: {1}", "Не удалось развернуть файлы: {1}", "ติดตั้งไฟล์เตรียมการไม่สำเร็จ: {1}");
    row("repo_su_read_hint", "su 권한을 허용하면 상태를 읽을 수 있어요.", "Allow su permission to read the status.", "允许 su 权限后即可读取状态。", "su の権限を許可すると状態を読み取れます。", "Разрешите su, чтобы прочитать состояние.", "อนุญาตสิทธิ์ su เพื่ออ่านสถานะ");
    row("repo_backup_kept", "기존 백업 유지", "Kept existing backup", "保留现有备份", "既存のバックアップを維持", "Существующая резервная копия сохранена", "เก็บสำรองเดิมไว้");
    row("repo_backup_failed", "초기값 백업에 실패했어요: {1}", "Failed to back up original values: {1}", "备份初始值失败：{1}", "初期値のバックアップに失敗: {1}", "Не удалось сохранить исходные значения: {1}", "สำรองค่าเดิมไม่สำเร็จ: {1}");
    row("repo_backup_saved", "초기값 백업 저장", "Saved original values", "已保存初始值", "初期値を保存しました", "Исходные значения сохранены", "บันทึกค่าเดิมแล้ว");
    row("repo_google_missing", "Google 앱(com.google.android.googlequicksearchbox)이 설치되어 있지 않아요.", "The Google app (com.google.android.googlequicksearchbox) is not installed.", "未安装 Google 应用（com.google.android.googlequicksearchbox）。", "Google アプリ (com.google.android.googlequicksearchbox) がインストールされていません。", "Приложение Google (com.google.android.googlequicksearchbox) не установлено.", "ยังไม่ได้ติดตั้งแอป Google (com.google.android.googlequicksearchbox)");
    row("repo_google_enable_failed", "Google 앱 사용 설정 실패: {1}", "Failed to enable the Google app: {1}", "启用 Google 应用失败：{1}", "Google アプリの有効化に失敗: {1}", "Не удалось включить приложение Google: {1}", "เปิดใช้งานแอป Google ไม่สำเร็จ: {1}");
    row("repo_google_enable_verify_failed", "Google 앱을 사용 설정했지만 상태 확인에 실패했어요.", "Enabled the Google app, but could not verify its state.", "已启用 Google 应用，但无法确认状态。", "Google アプリを有効にしましたが、状態を確認できませんでした。", "Приложение Google включено, но проверить состояние не удалось.", "เปิดใช้งานแอป Google แล้วแต่ตรวจสอบสถานะไม่สำเร็จ");
    row("repo_google_enabled", "Google 앱을 사용 설정했어요.", "Enabled the Google app.", "已启用 Google 应用。", "Google アプリを有効にしました。", "Приложение Google включено.", "เปิดใช้งานแอป Google แล้ว");
    row("repo_google_not_usable", "Google 앱이 설치되어 있지 않거나 사용 중지 상태예요.", "The Google app is not installed or is disabled.", "Google 应用未安装或已停用。", "Google アプリがインストールされていないか無効です。", "Приложение Google не установлено или отключено.", "แอป Google ยังไม่ได้ติดตั้งหรือถูกปิดใช้งาน");
    row("repo_setting_failed", "설정 실패: {1}", "Setting failed: {1}", "设置失败：{1}", "設定に失敗: {1}", "Не удалось изменить настройку: {1}", "ตั้งค่าไม่สำเร็จ: {1}");
    row("repo_assistant_verify_failed", "설정을 썼지만 다시 읽은 값이 Google이 아니에요. 다시 시도해 주세요.", "Wrote the setting, but readback is not Google. Please try again.", "已写入设置，但读取结果不是 Google。请重试。", "設定を書き込みましたが、読み戻した値が Google ではありません。再試行してください。", "Настройка записана, но при чтении значение не Google. Повторите попытку.", "เขียนการตั้งค่าแล้วแต่ค่าที่อ่านกลับไม่ใช่ Google โปรดลองอีกครั้ง");
    row("repo_assistant_set", "Google을 기본 디지털 어시스턴트로 설정했어요.", "Set Google as the default digital assistant.", "已将 Google 设为默认数字助理。", "Google をデフォルトのデジタルアシスタントに設定しました。", "Google назначен ассистентом по умолчанию.", "ตั้ง Google เป็นผู้ช่วยดิจิทัลเริ่มต้นแล้ว");
    row("repo_setting_mismatch", "설정을 썼지만 다시 읽은 값이 기대와 달라요. 다시 시도해 주세요.", "Wrote the setting, but readback differs from expected. Please try again.", "已写入设置，但读取结果与预期不符。请重试。", "設定を書き込みましたが、読み戻した値が期待と異なります。再試行してください。", "Настройка записана, но значение при чтении отличается от ожидаемого. Повторите попытку.", "เขียนการตั้งค่าแล้วแต่ค่าที่อ่านกลับไม่ตรงกับที่คาดไว้ โปรดลองอีกครั้ง");
    row("repo_screen_on", "화면 읽기(화면 텍스트·스크린샷 사용)를 켰어요.", "Turned on screen reading (screen text and screenshots).", "已开启屏幕读取（屏幕文字与截图）。", "画面読み取り（画面テキスト・スクリーンショット）をオンにしました。", "Включено чтение экрана (текст экрана и снимки).", "เปิดการอ่านหน้าจอแล้ว (ข้อความหน้าจอและภาพหน้าจอ)");
    row("repo_screen_off", "화면 읽기를 껐어요.", "Turned off screen reading.", "已关闭屏幕读取。", "画面読み取りをオフにしました。", "Чтение экрана отключено.", "ปิดการอ่านหน้าจอแล้ว");
    row("repo_breeno_missing", "Breeno 앱(com.heytap.speechassist)이 없어요.", "The Breeno app (com.heytap.speechassist) is missing.", "没有 Breeno 应用（com.heytap.speechassist）。", "Breeno アプリ (com.heytap.speechassist) がありません。", "Приложение Breeno (com.heytap.speechassist) отсутствует.", "ไม่มีแอป Breeno (com.heytap.speechassist)");
    row("repo_breeno_already_disabled", "Breeno는 이미 비활성 상태예요.", "Breeno is already disabled.", "Breeno 已处于停用状态。", "Breeno はすでに無効です。", "Breeno уже отключён.", "Breeno ถูกปิดใช้งานอยู่แล้ว");
    row("repo_breeno_disable_failed", "Breeno 비활성화 실패: {1}", "Failed to disable Breeno: {1}", "停用 Breeno 失败：{1}", "Breeno の無効化に失敗: {1}", "Не удалось отключить Breeno: {1}", "ปิดใช้งาน Breeno ไม่สำเร็จ: {1}");
    row("repo_breeno_still_active", "명령은 실행됐지만 Breeno가 아직 활성 상태로 보여요.", "The command ran, but Breeno still appears enabled.", "命令已执行，但 Breeno 仍显示为启用。", "コマンドは実行されましたが、Breeno はまだ有効に見えます。", "Команда выполнена, но Breeno всё ещё выглядит включённым.", "รันคำสั่งแล้วแต่ Breeno ยังดูเหมือนเปิดใช้งานอยู่");
    row("repo_breeno_disabled", "Breeno를 비활성화했어요. (삭제하지 않아야 하단 바 감지 로그가 남아요.)", "Disabled Breeno. (Do not uninstall it, or the bottom-bar log disappears.)", "已停用 Breeno。（不要卸载，否则底部导航栏检测日志会消失。）", "Breeno を無効にしました。（削除しないでください。削除すると下部バー検知ログが残りません。）", "Breeno отключён. (Не удаляйте его, иначе журнал нижней панели пропадёт.)", "ปิดใช้งาน Breeno แล้ว (อย่าถอนการติดตั้ง มิฉะนั้นบันทึกการตรวจจับแถบด้านล่างจะหายไป)");
    row("repo_breeno_cannot_restore", "Breeno 앱이 없어 복원할 수 없어요.", "The Breeno app is missing, so it cannot be restored.", "没有 Breeno 应用，无法恢复。", "Breeno アプリがないため復元できません。", "Приложение Breeno отсутствует, восстановить нельзя.", "ไม่มีแอป Breeno จึงคืนค่าไม่ได้");
    row("repo_breeno_already_enabled", "Breeno는 이미 활성 상태예요.", "Breeno is already enabled.", "Breeno 已处于启用状态。", "Breeno はすでに有効です。", "Breeno уже включён.", "Breeno เปิดใช้งานอยู่แล้ว");
    row("repo_breeno_restore_failed", "Breeno 복원 실패: {1}", "Failed to restore Breeno: {1}", "恢复 Breeno 失败：{1}", "Breeno の復元に失敗: {1}", "Не удалось восстановить Breeno: {1}", "คืนค่า Breeno ไม่สำเร็จ: {1}");
    row("repo_breeno_restore_verify_failed", "명령은 실행됐지만 Breeno 상태 확인에 실패했어요.", "The command ran, but checking Breeno's state failed.", "命令已执行，但检查 Breeno 状态失败。", "コマンドは実行されましたが、Breeno の状態確認に失敗しました。", "Команда выполнена, но проверить состояние Breeno не удалось.", "รันคำสั่งแล้วแต่ตรวจสอบสถานะ Breeno ไม่สำเร็จ");
    row("repo_breeno_restored", "Breeno를 다시 활성화했어요.", "Re-enabled Breeno.", "已重新启用 Breeno。", "Breeno を再度有効にしました。", "Breeno снова включён.", "เปิดใช้งาน Breeno อีกครั้งแล้ว");
    row("repo_restore_no_backup", "저장된 초기값(backup.env)이 없어 순정 복구를 할 수 없어요.", "No saved original values (backup.env), so stock restore is unavailable.", "没有保存的初始值（backup.env），无法恢复原厂。", "保存された初期値 (backup.env) がないため、純正に復元できません。", "Нет сохранённых исходных значений (backup.env) — восстановление недоступно.", "ไม่มีค่าเดิมที่บันทึกไว้ (backup.env) จึงคืนค่าต้นฉบับไม่ได้");
    row("repo_restore_parse_failed", "backup.env를 해석하지 못했어요.", "Could not parse backup.env.", "无法解析 backup.env。", "backup.env を解析できませんでした。", "Не удалось разобрать backup.env.", "อ่าน backup.env ไม่ได้");
    row("repo_restore_failed", "순정 복구 실패: {1}", "Stock restore failed: {1}", "恢复原厂失败：{1}", "純正復元に失敗: {1}", "Не удалось восстановить заводские значения: {1}", "คืนค่าต้นฉบับไม่สำเร็จ: {1}");
    row("repo_restore_cleanup_failed", "저장해 둔 순정 값으로 되돌렸어요. (backup.env 정리는 실패했지만 값은 복구됐어요)", "Restored the saved original values. (Cleaning up backup.env failed, but the values were restored.)", "已还原为保存的初始值。（清理 backup.env 失败，但值已恢复）", "保存した純正値に戻しました。（backup.env の整理には失敗しましたが、値は復元されました）", "Сохранённые исходные значения восстановлены. (Удалить backup.env не удалось, но значения восстановлены.)", "คืนค่าเดิมที่บันทึกไว้แล้ว (ล้าง backup.env ไม่สำเร็จแต่คืนค่าแล้ว)");
    row("repo_restored", "저장해 둔 순정 값으로 되돌렸어요.", "Restored the saved original values.", "已还原为保存的初始值。", "保存した純正値に戻しました。", "Сохранённые исходные значения восстановлены.", "คืนค่าเดิมที่บันทึกไว้แล้ว");
    row("repo_restore_mismatch", "복구 명령은 실행됐지만 일부 값이 저장된 초기값과 달라요. backup.env는 그대로 남겨 뒀으니 [순정 복구]를 다시 시도하거나 상태 카드를 확인해 주세요.", "The restore ran, but some values differ from the saved originals. backup.env was kept, so try [Restore stock] again or check the status card.", "恢复命令已执行，但部分值与保存的初始值不同。backup.env 已保留，请重试[恢复原厂]或查看状态卡。", "復元コマンドは実行されましたが、一部の値が保存した初期値と異なります。backup.env は残してあるので、[純正に復元] を再試行するか状態カードを確認してください。", "Команда восстановления выполнена, но некоторые значения отличаются от сохранённых. backup.env сохранён — повторите [Восстановить заводские] или проверьте карточку состояния.", "รันคำสั่งคืนค่าแล้วแต่ค่าบางส่วนต่างจากค่าเดิมที่บันทึกไว้ ยังเก็บ backup.env ไว้ ลอง [คืนค่าต้นฉบับ] อีกครั้งหรือตรวจสอบการ์ดสถานะ");
    row("tr_log_prepare_failed", "준비 실패 · {1}", "Preparation failed · {1}", "准备失败 · {1}", "準備失敗 · {1}", "Ошибка подготовки · {1}", "เตรียมการไม่สำเร็จ · {1}");
    row("tr_log_no_response_retry", "✗ {1} · 무응답 → 1회 재시작 후 재시도", "✗ {1} · no response → restart once and retry", "✗ {1} · 无响应 → 重启一次后重试", "✗ {1} · 無応答 → 1回再起動して再試行", "✗ {1} · нет ответа → перезапуск и повтор", "✗ {1} · ไม่ตอบสนอง → รีสตาร์ทหนึ่งครั้งแล้วลองใหม่");
    row("tr_log_no_response_fallback", "✗ {1} · 응답 없음 → 기존 경로", "✗ {1} · no response → existing route", "✗ {1} · 无响应 → 原路径", "✗ {1} · 応答なし → 既存経路", "✗ {1} · нет ответа → прежний маршрут", "✗ {1} · ไม่มีการตอบสนอง → เส้นทางเดิม");
    row("tr_log_response_fallback", "✗ {1} · {2} → 기존 경로", "✗ {1} · {2} → existing route", "✗ {1} · {2} → 原路径", "✗ {1} · {2} → 既存経路", "✗ {1} · {2} → прежний маршрут", "✗ {1} · {2} → เส้นทางเดิม");
    row("tr_log_su_needed", "su 권한이 필요해요 · {1}", "su permission is required · {1}", "需要 su 权限 · {1}", "su の権限が必要です · {1}", "Нужно разрешение su · {1}", "ต้องมีสิทธิ์ su · {1}");
    row("tr_log_google_unusable", "Google 앱이 설치되어 있지 않거나 사용 중지 상태예요.", "The Google app is not installed or is disabled.", "Google 应用未安装或已停用。", "Google アプリがインストールされていないか無効です。", "Приложение Google не установлено или отключено.", "แอป Google ยังไม่ได้ติดตั้งหรือถูกปิดใช้งาน");
    row("root_err_no_launch", "명령을 실행할 수 없어요.", "Could not launch the command.", "无法执行命令。", "コマンドを実行できません。", "Не удалось запустить команду.", "เรียกใช้คำสั่งไม่ได้");
    row("root_err_timeout", "명령이 응답하지 않아 시간 초과로 중단했어요.", "The command did not respond and timed out.", "命令无响应，已超时中止。", "コマンドが応答しないためタイムアウトで中断しました。", "Команда не отвечает — прервано по таймауту.", "คำสั่งไม่ตอบสนอง จึงหยุดเพราะหมดเวลา");
  }

  private Lang() {}

  // ---------------------------------------------------------------- language resolution

  /** True for one of the six supported language codes. */
  public static boolean isSupported(String code) {
    return code != null && SUPPORTED.contains(code);
  }

  /** Normalizes a saved menu choice: a supported code, or {@link #AUTO} for anything else. */
  public static String normalizeChoice(String choice) {
    if (choice == null) return AUTO;
    String c = choice.trim().toLowerCase(Locale.ROOT);
    return SUPPORTED.contains(c) ? c : AUTO;
  }

  /**
   * Maps a device locale tag (e.g. "ko-KR", "zh-CN", "zh_TW", "zh-Hans-CN") to one of the six
   * supported languages. Any other language or empty value falls back to English.
   */
  public static String fromLocale(String deviceLocale) {
    if (deviceLocale == null) return FALLBACK;
    String tag = deviceLocale.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    if (tag.isEmpty()) return FALLBACK;
    int dash = tag.indexOf('-');
    String base = dash < 0 ? tag : tag.substring(0, dash);
    // zh-CN / zh-TW / zh-Hans / zh-Hant / zh all share the "zh" translation.
    if ("zh".equals(base)) return "zh";
    if (SUPPORTED.contains(base)) return base;
    return FALLBACK;
  }

  /**
   * Resolves the active language: a valid manual choice wins; when the stored value is missing,
   * {@link #AUTO}, or unrecognized, the device locale decides (unsupported -> English).
   */
  public static String resolve(String savedChoice, String deviceLocale) {
    String choice = normalizeChoice(savedChoice);
    if (SUPPORTED.contains(choice)) return choice;
    return fromLocale(deviceLocale);
  }

  /** Reads the saved choice through a preference store, then resolves it like the activity. */
  public static String resolve(ChoiceStore store, String deviceLocale) {
    String saved = AUTO;
    if (store != null) {
      try {
        saved = store.getString(KEY, AUTO);
      } catch (RuntimeException ignored) {
        saved = AUTO;
      }
    }
    return resolve(saved, deviceLocale);
  }

  /** Self-name of a supported language shown in the LANGUAGE card (never translated). */
  public static String displayName(String code) {
    if ("ko".equals(code)) return "한국어";
    if ("en".equals(code)) return "English";
    if ("zh".equals(code)) return "中文";
    if ("ja".equals(code)) return "日本語";
    if ("ru".equals(code)) return "Русский";
    if ("th".equals(code)) return "ไทย";
    return FALLBACK;
  }

  // ---------------------------------------------------------------- active language + lookup

  /** Sets the language used by {@link #t(String)}/{@link #f(String, Object...)}. */
  public static void setLanguage(String code) {
    current = isSupported(code) ? code : FALLBACK;
  }

  public static String language() {
    return current;
  }

  public static String t(String key) {
    return t(current, key);
  }

  public static String f(String key, Object... args) {
    return format(t(current, key), args);
  }

  /** Translation of {@code key} in an explicit language (missing/empty falls back to English). */
  public static String t(String langCode, String key) {
    String[] row = TABLE.get(key);
    if (row == null) return key;
    int index = indexOf(langCode);
    String value = row[index];
    if (value == null || value.isEmpty()) value = row[EN];
    return value == null || value.isEmpty() ? key : value;
  }

  public static String format(String pattern, Object... args) {
    if (pattern == null || args == null) return pattern;
    String out = pattern;
    for (int i = 0; i < args.length; i++) {
      Object arg = args[i];
      out = out.replace("{" + (i + 1) + "}", arg == null ? "" : String.valueOf(arg));
    }
    return out;
  }

  private static int indexOf(String code) {
    if (code == null) return EN;
    switch (code) {
      case "ko":
        return KO;
      case "en":
        return EN;
      case "zh":
        return ZH;
      case "ja":
        return JA;
      case "ru":
        return RU;
      case "th":
        return TH;
      default:
        return EN;
    }
  }

  // ---------------------------------------------------------------- introspection (tests)

  public static int keyCount() {
    return TABLE.size();
  }

  public static List<String> keys() {
    return Collections.unmodifiableList(new ArrayList<>(TABLE.keySet()));
  }

  /** Translation of {@code key} for a language index (0..5 in SUPPORTED order), or null. */
  public static String raw(String key, int languageIndex) {
    String[] row = TABLE.get(key);
    if (row == null || languageIndex < 0 || languageIndex >= row.length) return null;
    return row[languageIndex];
  }
}
