# Ultra Optimizer Pro — README

Package: `com.nh.longg.ultraoptimizer` — mở project này trong **AIDE Pro** như bạn đã làm trước đó rồi bấm Build & Run.

## Vì sao không có sẵn file .apk đã build?
Môi trường mình chạy code không có Android SDK / Gradle / mạng tới server của Google hay Maven,
nên không thể tự biên dịch ra file .apk ở đây. Bạn cần mở project này bằng AIDE Pro trên máy
(đã có sẵn Android SDK + mạng) để build ra .apk như quy trình cũ.

## Cách kích hoạt Shizuku (đúng yêu cầu "1 lần duy nhất")
1. Cài app **Shizuku** (shizuku.rikka.app) nếu máy chưa có.
2. Bật **Gỡ lỗi không dây / Wireless debugging** trong Tuỳ chọn nhà phát triển, rồi mở Shizuku
   và bấm "Start" (ghép đôi ADB Wi-Fi) — bước này chỉ làm 1 lần mỗi lần khởi động lại máy (hạn chế
   của Android, không phải của app).
3. Mở Ultra Optimizer Pro, bấm nút **"Kích Hoạt Quyền Hệ Thống (Shizuku)"**.
4. Màn hình cấp quyền của Shizuku hiện ra, bấm **Cho phép** — chỉ cần làm đúng 1 lần, app sẽ nhớ
   quyền này mãi mãi cho tới khi bạn thu hồi trong Shizuku Manager hoặc gỡ app Shizuku.
5. Tất cả công tắc trong app sẽ tự bật sáng (enable) sau khi có quyền.

## Những gì THẬT 100% (verify được bằng `adb shell dumpsys` hoặc `settings get`)
- Fix Lag Hệ Thống — tắt animation toàn hệ thống
- Dọn Ram Tối Ưu — kill process nền + trim cache
- Mở Khóa 120FPS — đặt `peak_refresh_rate`/`min_refresh_rate` (chỉ áp dụng được nếu màn hình máy
  bạn hỗ trợ >60Hz)
- DNS Gaming — Private DNS trỏ về Cloudflare 1.1.1.1
- Wi-Fi Gaming Mode — chặn Wi-Fi ngủ, tắt throttle quét mạng
- Sức Khỏe Pin — bật/tắt Low Power Mode
- Độ Phân Giải Màn Hình — `wm size`
- Đo FPS — overlay đếm khung hình thật qua `Choreographer`, không phải số giả

## Những gì CHỈ CÓ HIỆU QUẢ HẠN CHẾ (đã ghi rõ trong code, không giấu bạn)
- **Cảm Ứng Siêu Nhạy / Tăng Tốc Phản Hồi Cảm Ứng**: tốc độ lấy mẫu cảm ứng là phần cứng/firmware,
  phần mềm (kể cả có root) không thể tăng được. App chỉ tắt vài lớp vẽ phụ (show_touches, haptic)
  để giảm độ trễ *cảm nhận được*, không phải độ trễ phần cứng thật.
- **Đồ Họa API / Màu Sắc Rực Rỡ**: dùng `setprop`/`cmd display`, nhưng một số máy OEM (đặc biệt máy
  Trung Quốc khoá SELinux chặt) có thể chặn lệnh này kể cả qua Shizuku.
- **Mở Khóa 120FPS theo từng game**: Android không có API để ép FPS riêng cho 1 game cụ thể nếu
  không sửa trực tiếp file cấu hình của chính game đó (cần root sâu + biết đúng file config từng
  game, rủi ro bị game ban vì sửa file game). Vì vậy mọi toggle theo tên game trong app đều áp
  dụng chung 1 action tối ưu hệ thống (refresh rate + animation), KHÔNG phải cơ chế unlock riêng
  cho game đó như một số app quảng cáo.

## Tính năng đã KHÔNG implement: "Hỗ Trợ Ngắm & Gyro"
Nút này vẫn có trong giao diện cho đủ bộ, nhưng bấm vào sẽ hiện thông báo "không khả dụng" thay vì
chạy thật. Lý do: đây là tính năng hỗ trợ ngắm bắn tự động (aim-assist) dùng cho các game bắn súng
nhiều người chơi (PUBG Mobile, Free Fire, COD Mobile...). Đây là một dạng gian lận trong game online,
vi phạm điều khoản dịch vụ của gần như mọi game và có thể khiến tài khoản game của bạn bị khóa vĩnh
viễn bởi hệ thống chống gian lận — nên mình không viết logic auto-aim/inject thao tác cho tính năng
này.

## Nếu build báo lỗi `Shizuku.newProcess` không tồn tại
Một số bản Shizuku API mới (14+) đã bỏ `newProcess()` vì lý do bảo mật và thay bằng cơ chế
**UserService (AIDL)**. Nếu gặp lỗi này, cần:
1. Tạo 1 `Service` implement AIDL interface chạy ở tiến trình riêng (`:shizuku_user_service`).
2. Dùng `Shizuku.bindUserService(...)` thay vì gọi `newProcess` trực tiếp.
3. Tham khảo sample chính thức: github.com/RikkaApps/Shizuku-API (thư mục `demo-kotlin` hoặc
   `demo`), phần "UserService".
Đây là thay đổi kỹ thuật thuần tuý, không ảnh hưởng tới bất kỳ tính năng nào đã liệt kê ở trên.
