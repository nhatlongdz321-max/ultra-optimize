package com.nh.longg.ultraoptimizer;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.util.List;

/**
 * Nơi tập trung mọi hành động thật của các toggle trong giao diện.
 * Mỗi hàm đều dùng ShizukuHelper.exec() để chạy lệnh ở quyền shell (ADB) — y hệt như bạn
 * tự gõ lệnh đó qua `adb shell`. KHÔNG có hàm nào ở đây là giả/placebo; nếu một tính năng
 * trong ảnh chụp màn hình không có cách nào làm thật trên Android không-root, hàm tương ứng
 * sẽ ghi rõ trong comment là "hiệu quả hạn chế" thay vì giả vờ nó mạnh như quảng cáo.
 */
public final class OptimizerActions {

    private OptimizerActions() {}

    // ---------- FIX LAG HỆ THỐNG (thật 100%) ----------
    // Tắt hẳn animation hệ thống -> UI phản hồi nhanh hơn rõ rệt, đúng cách nhiều ROM gaming làm.
    public static void setFixLag(boolean enabled) {
        String scale = enabled ? "0" : "1";
        ShizukuHelper.exec("settings put global window_animation_scale " + scale);
        ShizukuHelper.exec("settings put global transition_animation_scale " + scale);
        ShizukuHelper.exec("settings put global animator_duration_scale " + scale);
    }

    // ---------- DỌN RAM TỐI ƯU (thật, nhưng hiệu quả tạm thời) ----------
    // Kill các tiến trình nền của app người dùng (không đụng tới app hệ thống/app đang chạy ở
    // foreground). Giống hệt nút "dọn RAM" trong các launcher — KHÔNG tăng dung lượng RAM vật lý,
    // chỉ giải phóng RAM app nền đang chiếm.
    public static void cleanRam(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        PackageManager pm = ctx.getPackageManager();
        if (am == null) return;
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo app : apps) {
            boolean isSystemApp = (app.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (!isSystemApp && !app.packageName.equals(ctx.getPackageName())) {
                am.killBackgroundProcesses(app.packageName);
            }
        }
        // Dùng thêm Shizuku để trim cache hệ thống thật sự (cần quyền shell)
        ShizukuHelper.exec("pm trim-caches 999999999999");
    }

    // ---------- MỞ KHÓA 120FPS (thật ở mức hệ thống, KHÔNG phải riêng từng game) ----------
    // Android chỉ cho đặt tần số quét tối đa/tối thiểu CHUNG cho cả máy, không có API để ép
    // FPS riêng cho 1 game cụ thể nếu không sửa file config của chính game đó (cần root+patch).
    // Vì vậy mọi toggle "per-game" trong màn Mở Khóa 120FPS đều gọi chung hàm này.
    public static void setHighRefreshRate(boolean enabled) {
        if (enabled) {
            ShizukuHelper.exec("settings put system peak_refresh_rate 120.0");
            ShizukuHelper.exec("settings put system min_refresh_rate 90.0");
        } else {
            ShizukuHelper.exec("settings put system peak_refresh_rate 60.0");
            ShizukuHelper.exec("settings put system min_refresh_rate 60.0");
        }
    }

    // ---------- ĐỒ HỌA API ----------
    // Ép renderer dùng Skia/OpenGL - có tác dụng thật trên nhiều máy, nhưng 1 số máy OEM khóa
    // quyền set prop này ngay cả với Shizuku (SELinux chặn) -> có thể không có tác dụng trên máy bạn.
    public static void setGraphicsApiBoost(boolean enabled) {
        ShizukuHelper.exec("setprop debug.hwui.renderer " + (enabled ? "skiagl" : "default"));
    }

    // ---------- CẢM ỨNG SIÊU NHẠY / TĂNG TỐC PHẢN HỒI CẢM ỨNG ----------
    // QUAN TRỌNG: tốc độ lấy mẫu cảm ứng (touch sampling rate) là thông số PHẦN CỨNG/FIRMWARE,
    // phần mềm không thể tăng nó lên dù có root. Đây cũng là sự thật ở hầu hết app "booster"
    // ngoài thị trường (kể cả app bạn đang nhái) — chúng thường chỉ tắt vài hiệu ứng phụ.
    // Ở đây mình làm phần có thật duy nhất liên quan: tắt hiển thị con trỏ chạm (giảm 1 lớp vẽ)
    // và tắt haptic feedback khi chạm (giảm độ trễ cảm nhận được, không phải độ trễ thật).
    public static void setTouchBoost(boolean enabled) {
        ShizukuHelper.exec("settings put system show_touches " + (enabled ? "0" : "1"));
        ShizukuHelper.exec("settings put system haptic_feedback_enabled " + (enabled ? "0" : "1"));
    }

    // ---------- MÀU SẮC RỰC RỠ (thật trên máy hỗ trợ) ----------
    public static void setVividColor(boolean enabled) {
        ShizukuHelper.exec("cmd display set-saturation " + (enabled ? "1.2" : "1.0"));
    }

    // ---------- DNS GAMING: Cloudflare 1.1.1.1 (thật 100%) ----------
    public static void setGamingDns(boolean enabled) {
        if (enabled) {
            ShizukuHelper.exec("settings put global private_dns_mode hostname");
            ShizukuHelper.exec("settings put global private_dns_specifier one.one.one.one");
        } else {
            ShizukuHelper.exec("settings put global private_dns_mode off");
        }
    }

    // ---------- WI-FI GAMING MODE (thật): không cho WiFi ngủ, không throttle quét mạng ----------
    public static void setWifiGamingMode(boolean enabled) {
        // wifi_sleep_policy: 0 = mặc định, 2 = never sleep
        ShizukuHelper.exec("settings put global wifi_sleep_policy " + (enabled ? "2" : "0"));
        ShizukuHelper.exec("settings put global wifi_scan_throttle_enabled " + (enabled ? "0" : "1"));
    }

    // ---------- TỐI ƯU 4G/5G / ƯU TIÊN MẠNG PING THẤP ----------
    // Giới hạn thực tế: Android không cho app thường chỉnh băng tần/APN qua Shizuku shell an
    // toàn. Hành động thật duy nhất khả thi chung là gỡ giới hạn nền cho mạng di động.
    public static void setMobileDataPriority(boolean enabled) {
        ShizukuHelper.exec("settings put global mobile_data_always_on " + (enabled ? "1" : "0"));
    }

    // ---------- SỨC KHỎE PIN (thật): bật/tắt Chế độ tiết kiệm pin ----------
    public static void setBatterySaver(boolean enabled) {
        ShizukuHelper.exec("settings put global low_power " + (enabled ? "1" : "0"));
    }

    // ---------- ĐỘ PHÂN GIẢI MÀN HÌNH (thật 100%) ----------
    public static void setResolution(String widthXHeight) {
        ShizukuHelper.exec("wm size " + widthXHeight);
    }

    public static void resetResolution() {
        ShizukuHelper.exec("wm size reset");
    }

    // ---------- KHÔI PHỤC MẶC ĐỊNH ----------
    public static void resetAllToDefault() {
        setFixLag(false);
        setHighRefreshRate(false);
        setGraphicsApiBoost(false);
        setTouchBoost(false);
        setVividColor(false);
        setGamingDns(false);
        setWifiGamingMode(false);
        setMobileDataPriority(false);
        setBatterySaver(false);
        resetResolution();
    }
}
