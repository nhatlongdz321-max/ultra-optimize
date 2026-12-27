package com.nh.longg.ultraoptimizer;

import android.content.pm.PackageManager;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import rikka.shizuku.Shizuku;

/**
 * Bọc toàn bộ phần giao tiếp với Shizuku server.
 * Một khi người dùng cấp quyền (Shizuku.requestPermission) MỘT LẦN, Shizuku server sẽ nhớ
 * quyền này cho package của app (giống hệt cách cấp quyền runtime bình thường) — đúng yêu cầu
 * "chỉ cần kích hoạt 1 lần". Quyền chỉ mất khi Shizuku bị restart lại từ đầu bằng ADB khác,
 * hoặc người dùng tự thu hồi trong app Shizuku Manager.
 */
public final class ShizukuHelper {

    private static final String TAG = "ShizukuHelper";
    public static final int REQUEST_CODE = 9001;

    private ShizukuHelper() {}

    /** Shizuku server (app Shizuku) có đang chạy và app này có thể kết nối tới không */
    public static boolean isAvailable() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    /** App đã được Shizuku cấp quyền chạy lệnh shell/ADB chưa */
    public static boolean hasPermission() {
        if (!isAvailable()) return false;
        try {
            if (Shizuku.isPreV11()) {
                // Phiên bản Shizuku rất cũ dùng broadcast permission thay vì model mới
                return false;
            }
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Hiện hộp thoại xin quyền của Shizuku — chỉ cần gọi 1 lần duy nhất */
    public static void requestPermission() {
        if (!isAvailable()) return;
        try {
            Shizuku.requestPermission(REQUEST_CODE);
        } catch (Throwable t) {
            Log.e(TAG, "requestPermission failed", t);
        }
    }

    /**
     * Chạy 1 lệnh shell với quyền ADB (shell uid) do Shizuku cấp — KHÔNG cần root.
     * Đây là cách mọi toggle trong app thật sự đổi cài đặt máy (settings put, wm size, cmd ...).
     * Trả về output (stdout+stderr) để debug nếu cần, hoặc null nếu lỗi.
     */
    public static String exec(String command) {
        if (!hasPermission()) {
            Log.w(TAG, "Chưa có quyền Shizuku, bỏ qua lệnh: " + command);
            return null;
        }
        try {
            Process process = Shizuku.newProcess(new String[]{"sh", "-c", command}, null, null);
            StringBuilder out = new StringBuilder();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) out.append(line).append('\n');
            BufferedReader err = new BufferedReader(new InputStreamReader(process.getErrorStream()));
            while ((line = err.readLine()) != null) out.append(line).append('\n');
            process.waitFor();
            return out.toString();
        } catch (NoSuchMethodError e) {
            // Một số bản Shizuku mới (14+) bỏ newProcess() vì lý do bảo mật.
            // Nếu build báo lỗi ở đây, cần chuyển sang cơ chế UserService (AIDL) của Shizuku —
            // xem README.md mục "Nếu Shizuku.newProcess không còn tồn tại".
            Log.e(TAG, "Shizuku.newProcess không tồn tại trên phiên bản Shizuku này", e);
            return null;
        } catch (Throwable t) {
            Log.e(TAG, "Lỗi khi chạy lệnh: " + command, t);
            return null;
        }
    }
}
