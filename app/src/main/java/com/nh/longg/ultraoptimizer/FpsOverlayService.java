package com.nh.longg.ultraoptimizer;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.IBinder;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

/**
 * Overlay "Đo FPS" THẬT — không phải số giả ngẫu nhiên.
 * Dùng Choreographer.FrameCallback để đếm số khung hình thực tế được hệ thống vẽ ra mỗi giây,
 * giống hệt cách các công cụ đo FPS khác trên Android hoạt động (không cần root/Shizuku vì
 * chỉ cần quyền "Hiển thị trên các ứng dụng khác" - SYSTEM_ALERT_WINDOW).
 */
public class FpsOverlayService extends Service {

    private WindowManager windowManager;
    private TextView fpsView;
    private int frameCount = 0;
    private long lastReportTimeNs = 0;
    private boolean running = false;

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!running) return;
            frameCount++;
            if (lastReportTimeNs == 0) lastReportTimeNs = frameTimeNanos;
            long elapsed = frameTimeNanos - lastReportTimeNs;
            if (elapsed >= 1_000_000_000L) { // mỗi 1 giây cập nhật số FPS thật
                final int fps = frameCount;
                if (fpsView != null) {
                    fpsView.post(() -> fpsView.setText(fps + " FPS"));
                }
                frameCount = 0;
                lastReportTimeNs = frameTimeNanos;
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        fpsView = new TextView(this);
        fpsView.setText("-- FPS");
        fpsView.setTextColor(Color.GREEN);
        fpsView.setTextSize(16f);
        fpsView.setBackgroundColor(Color.parseColor("#AA000000"));
        fpsView.setPadding(16, 8, 16, 8);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 20;
        params.y = 100;

        windowManager.addView(fpsView, params);
        running = true;
        Choreographer.getInstance().postFrameCallback(frameCallback);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (windowManager != null && fpsView != null) {
            try {
                windowManager.removeView(fpsView);
            } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
