package com.nh.longg.ultraoptimizer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private LinearLayout container;
    private TextView txtStatus;
    private Button btnActivate;

    // Danh sách game hiển thị trong mục "Mở Khóa 120FPS & Fix Lag" — khớp với 2 ảnh chụp màn hình.
    // Mọi toggle ở đây gọi chung OptimizerActions.setHighRefreshRate(...) vì Android không có
    // API để ép FPS riêng cho từng game cụ thể (xem comment trong OptimizerActions).
    private static final String[] GAMES = {
            "FreeFire + FF Max", "PUBG Mobile", "PUBG Fix Lag", "Liên Quân 1", "Liên Quân 2",
            "Call of Duty", "Blood Strike 1", "Blood Strike 2", "FC Mobile",
            "Genshin Impact - Vulkan", "Wuthering Waves", "Delta Force",
            "Honkai: Star Rail", "Honor of Kings", "Mobile Legends"
    };

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> {
                if (requestCode == ShizukuHelper.REQUEST_CODE) {
                    runOnUiThread(this::refreshStatus);
                }
            };

    private final Shizuku.OnBinderReceivedListener binderReceivedListener = this::refreshStatus;
    private final Shizuku.OnBinderDeadListener binderDeadListener = this::refreshStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        container = findViewById(R.id.container);
        txtStatus = findViewById(R.id.txt_status);
        btnActivate = findViewById(R.id.btn_activate);

        try {
            Shizuku.addRequestPermissionResultListener(permissionListener);
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener);
            Shizuku.addBinderDeadListener(binderDeadListener);
        } catch (Throwable ignored) {
            // Thư viện Shizuku chưa được build đúng — xem README.md
        }

        btnActivate.setOnClickListener(v -> onActivateClicked());

        buildUi();
        refreshStatus();
    }

    @Override
    protected void onDestroy() {
        try {
            Shizuku.removeRequestPermissionResultListener(permissionListener);
            Shizuku.removeBinderReceivedListener(binderReceivedListener);
            Shizuku.removeBinderDeadListener(binderDeadListener);
        } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private void onActivateClicked() {
        if (!ShizukuHelper.isAvailable()) {
            new AlertDialog.Builder(this)
                    .setTitle(getString(R.string.activate_shizuku))
                    .setMessage(R.string.shizuku_not_installed)
                    .setPositiveButton("Đã hiểu", null)
                    .show();
            return;
        }
        if (ShizukuHelper.hasPermission()) {
            Toast.makeText(this, R.string.shizuku_active, Toast.LENGTH_SHORT).show();
            return;
        }
        // Chỉ cần người dùng bấm "Cho phép" ở hộp thoại này MỘT LẦN — Shizuku sẽ tự nhớ quyền
        // cho package này từ đây về sau, kể cả sau khi tắt mở lại app.
        ShizukuHelper.requestPermission();
    }

    private void refreshStatus() {
        boolean granted = ShizukuHelper.hasPermission();
        txtStatus.setText(granted ? getString(R.string.shizuku_active)
                : "Chưa kích hoạt — bấm nút phía trên 1 lần duy nhất để cấp quyền hệ thống");
        setAllTogglesEnabled(granted);
    }

    private void setAllTogglesEnabled(boolean enabled) {
        setEnabledRecursive(container, enabled);
    }

    private void setEnabledRecursive(View v, boolean enabled) {
        if (v instanceof Switch) {
            v.setEnabled(enabled);
        }
        if (v instanceof LinearLayout) {
            LinearLayout group = (LinearLayout) v;
            for (int i = 0; i < group.getChildCount(); i++) {
                setEnabledRecursive(group.getChildAt(i), enabled);
            }
        }
    }

    // ---------------------------------------------------------------------
    // Xây dựng giao diện — dựng view bằng code để bám sát đúng danh sách
    // công tắc trong 4 ảnh chụp màn hình bạn gửi.
    // ---------------------------------------------------------------------
    private void buildUi() {
        addSectionTitle(R.string.section_core);
        addToggle(R.string.t_fps, (btn, checked) -> {
            if (checked) startFpsOverlay(); else stopService(new Intent(this, FpsOverlayService.class));
        });
        addToggle(R.string.t_touch_sensitive, (btn, checked) -> OptimizerActions.setTouchBoost(checked));
        addToggle(R.string.t_touch_response, (btn, checked) -> OptimizerActions.setTouchBoost(checked));
        addToggle(R.string.t_fix_lag, (btn, checked) -> OptimizerActions.setFixLag(checked));
        addActionRow(R.string.t_ram, "DỌN NGAY", v -> {
            OptimizerActions.cleanRam(getApplicationContext());
            Toast.makeText(this, "Đã dọn RAM nền", Toast.LENGTH_SHORT).show();
        });
        addToggle(R.string.t_graphics_api, (btn, checked) -> OptimizerActions.setGraphicsApiBoost(checked));

        addSectionTitle(R.string.section_fps_unlock);
        addInfoText(R.string.fps_unlock_note);
        for (String game : GAMES) {
            addToggle(game, (btn, checked) -> OptimizerActions.setHighRefreshRate(checked));
        }

        addToggle(R.string.t_aim_gyro, (btn, checked) -> {
            btn.setChecked(false);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.t_aim_gyro)
                    .setMessage(R.string.aim_gyro_unavailable)
                    .setPositiveButton("Đã hiểu", null)
                    .show();
        });

        addToggle(R.string.t_vivid_color, (btn, checked) -> OptimizerActions.setVividColor(checked));

        addSectionTitle(R.string.section_network);
        addToggle(R.string.t_net_priority, (btn, checked) -> OptimizerActions.setMobileDataPriority(checked));
        addToggle(R.string.t_net_boost, (btn, checked) -> OptimizerActions.setMobileDataPriority(checked));
        addToggle(R.string.t_wifi_gaming, (btn, checked) -> OptimizerActions.setWifiGamingMode(checked));
        addToggle(R.string.t_mobile_data, (btn, checked) -> OptimizerActions.setMobileDataPriority(checked));
        addToggle(R.string.t_dns_gaming, (btn, checked) -> OptimizerActions.setGamingDns(checked));

        addSectionTitle(R.string.section_misc);
        addToggle(R.string.t_battery, (btn, checked) -> OptimizerActions.setBatterySaver(checked));
        addActionRow(R.string.t_resolution, "ĐỔI", v -> showResolutionDialog());

        addActionRow(R.string.btn_reset, "RESET", v -> {
            OptimizerActions.resetAllToDefault();
            Toast.makeText(this, "Đã khôi phục toàn bộ cài đặt mặc định", Toast.LENGTH_SHORT).show();
        });
    }

    private void startFpsOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
            Toast.makeText(this, "Hãy cấp quyền hiển thị trên ứng dụng khác rồi bật lại", Toast.LENGTH_LONG).show();
            return;
        }
        startService(new Intent(this, FpsOverlayService.class));
    }

    private void showResolutionDialog() {
        String[] options = {"Mặc định (Reset)", "1080x2400", "900x2000", "720x1600"};
        new AlertDialog.Builder(this)
                .setTitle(R.string.t_resolution)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) OptimizerActions.resetResolution();
                    else OptimizerActions.setResolution(options[which]);
                    Toast.makeText(this, "Đã đổi độ phân giải: " + options[which], Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    // ---------------------------------------------------------------------
    // Helper dựng view
    // ---------------------------------------------------------------------
    private interface ToggleListener {
        void onToggle(CompoundButton btn, boolean checked);
    }

    private void addSectionTitle(int resId) {
        TextView t = new TextView(this);
        t.setText(resId);
        t.setTextColor(getColor(R.color.accent_blue));
        t.setTextSize(14f);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(16, 32, 16, 8);
        container.addView(t);
    }

    private void addInfoText(int resId) {
        TextView t = new TextView(this);
        t.setText(resId);
        t.setTextColor(getColor(R.color.text_gray));
        t.setTextSize(12f);
        t.setPadding(16, 0, 16, 12);
        container.addView(t);
    }

    private void addToggle(int labelRes, ToggleListener listener) {
        addToggle(getString(labelRes), listener);
    }

    private void addToggle(String label, ToggleListener listener) {
        LinearLayout row = makeRow();
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(getColor(R.color.text_white));
        t.setTextSize(14f);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setEnabled(ShizukuHelper.hasPermission());
        sw.setOnCheckedChangeListener(listener::onToggle);

        row.addView(t);
        row.addView(sw);
        container.addView(row);
    }

    private void addActionRow(int labelRes, String buttonText, View.OnClickListener onClick) {
        LinearLayout row = makeRow();
        TextView t = new TextView(this);
        t.setText(labelRes);
        t.setTextColor(getColor(R.color.text_white));
        t.setTextSize(14f);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button b = new Button(this);
        b.setText(buttonText);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.accent_red)));
        b.setTextColor(getColor(R.color.text_white));
        b.setOnClickListener(onClick);

        row.addView(t);
        row.addView(b);
        container.addView(row);
    }

    private LinearLayout makeRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(16, 14, 16, 14);
        return row;
    }
}
