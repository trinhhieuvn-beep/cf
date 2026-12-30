# Sổ bán cà phê – app Android (APK)

Bản app chạy thẳng trên điện thoại Android, dùng được cả khi không có mạng.
GitHub sẽ tự build ra file APK mỗi khi bạn tải code lên.

## Khác gì so với link Claude

- Dữ liệu lưu **trong điện thoại**, không đồng bộ với link Claude hay máy khác.
- Có **thông báo nhắc giao hàng** lúc 7h sáng và 8h tối (6h nếu tắt báo thức hàng ngày). Nút Backup lưu luôn file sao lưu vào Tài liệu › SoBanCaPhe, không phải chọn. Thông báo vẫn hiện khi đang dùng app khác.
- Có **báo thức hàng ngày lúc 6h sáng** và **báo thức trước giờ hẹn giao 12 tiếng** cho từng đơn (chỉnh ở Sao lưu → App trên điện thoại → Hẹn giờ báo thức): kêu chuông báo thức liên tục, bật màn hình và hiện danh sách đơn cần giao, tới khi bấm Tắt hoặc Báo lại 10 phút. Đơn không ghi giờ thì tính là giao lúc 7h sáng, nên báo lúc 7h tối hôm trước.
- Xuất Excel, file sao lưu và file lịch qua bảng **Chia sẻ** của điện thoại (lưu vào Drive, gửi Zalo…).
- **Gỡ app là mất dữ liệu.** Muốn cập nhật thì cài bản mới đè lên bản cũ, dữ liệu vẫn còn.

## Cách làm (nên làm trên máy tính)

### 1. Tạo kho trên GitHub
1. Vào https://github.com, đăng ký hoặc đăng nhập.
2. Bấm **+** (góc trên bên phải) → **New repository**.
3. Repository name: `so-ban-ca-phe`. Chọn **Private** (quan trọng, vì trong gói có khoá ký app).
4. Bấm **Create repository**.

### 2. Tải code lên
1. Giải nén file zip, sẽ có thư mục `ca-phe-apk`.
2. Trong trang repo vừa tạo, bấm **uploading an existing file**.
3. Mở thư mục `ca-phe-apk`, chọn **tất cả** file và thư mục bên trong, rồi kéo thả vào trang GitHub.
   - Trên **Mac**, thư mục `.github` bị ẩn: bấm `Cmd + Shift + .` trong Finder để hiện ra rồi kéo cùng.
4. Bấm **Commit changes**.

Kiểm tra: trong repo phải thấy thư mục `.github`. Nếu không thấy, làm thêm bước sau:
**Add file → Create new file**, gõ tên `.github/workflows/build-apk.yml`, mở file
`.github/workflows/build-apk.yml` trong thư mục đã giải nén, chép toàn bộ nội dung dán vào, rồi bấm **Commit changes**.

### 3. Đợi GitHub build
1. Vào tab **Actions**. Sẽ thấy mục **Build APK** đang chạy (vòng tròn vàng), mất khoảng 5–8 phút.
2. Khi có dấu ✅ xanh là xong. Nếu có dấu ❌ đỏ, bấm vào, chụp màn hình phần lỗi gửi cho Claude.

### 4. Cài lên điện thoại Android
1. Trên điện thoại, đăng nhập GitHub, mở repo → mục **Releases** (cột bên phải) → bản mới nhất.
2. Tải file **so-ban-ca-phe.apk** rồi mở.
3. Điện thoại hỏi "Cho phép cài ứng dụng không rõ nguồn" thì bấm **Cài đặt → bật Cho phép**, quay lại bấm **Cài đặt**.
   - Nếu Google Play Protect cảnh báo, bấm **Chi tiết → Vẫn cài đặt**. App do chính bạn build nên Google chưa biết.
4. Mở app, bấm **Cho phép** thông báo.
   - Nếu app hỏi quyền **"Báo thức và lời nhắc"**, bật lên để thông báo đến đúng giờ.

Để thông báo nổi lên khi đang dùng app khác: Cài đặt → Ứng dụng → Sổ bán cà phê → Thông báo → Nhắc giao hàng → bật **Hiện trên màn hình / Pop-up**.

### 5. Chuyển dữ liệu từ link Claude sang app
1. Mở link Claude → tab **Sao lưu** → **Tải file sao lưu**.
2. Gửi file `.json` đó sang điện thoại (Zalo, Drive, email…).
3. Trong app: tab **Sao lưu** → **Chọn file sao lưu** → chọn file vừa gửi.

### 6. Tự tích "đã trả" khi có tiền vào
App đọc tin báo biến động số dư (Zalo, app ngân hàng) và tự tích "đã trả" cho đơn khớp.
1. Trong app: tab **Đơn hàng** → ô **💰 Tiền vào tự động** → **Bật quyền đọc thông báo** → chọn **Sổ bán cà phê** → bật → **Cho phép**.
2. Nếu nút bật bị mờ hoặc báo **"Cài đặt bị hạn chế"** (Android 13 trở lên): Cài đặt → Ứng dụng → Sổ bán cà phê → nút **⋮** góc trên → **Cho phép cài đặt bị hạn chế**, rồi làm lại bước 1.
3. Tin có mã hóa đơn (VD `HD2912QAP`) và đúng số tiền: app tự tích, kể cả nợ cũ in trên hóa đơn.
   Tin không có mã hoặc lệch tiền: app hiện trong ô Tiền vào để chọn đơn. Tích nhầm thì bấm **Hoàn tác**.
4. Máy Xiaomi/Oppo/Vivo/Samsung hay tự tắt app chạy nền: Cài đặt → Ứng dụng → Sổ bán cà phê → **Pin** → **Không giới hạn** (và bật **Tự khởi động** nếu có).
   Tin báo vẫn được cất lại khi app đang tắt; mở app lên là app tự tích.

## Cập nhật app sau này
- Thay file `app-goc.html` bằng bản mới của trang trên Claude, chạy `python3 tools/make_www.py`,
  rồi tải `app-goc.html` và `www/index.html` lên GitHub. GitHub tự build bản mới trong mục Releases.
- Cài APK mới **đè lên** bản cũ, **không gỡ** bản cũ trước.

## Các file trong gói
- `www/` – app (giao diện, font, thư viện Excel đều nằm sẵn để chạy offline).
- `www/native.js` – phần nối với điện thoại: thông báo nhắc giao, lưu và chia sẻ file, tiền vào tự động.
- `android-extra/java/` – phần đọc thông báo tiền vào (TienVaoService, TienVaoPlugin).
- `app-goc.html` – bản gốc trên Claude. `tools/make_www.py` chuyển bản gốc thành `www/index.html`.
- `assets/` – biểu tượng và màn hình chờ.
- `android-extra/` – khoá ký app (giữ nguyên để cập nhật không mất dữ liệu) và chỉnh sửa cho Android.
- `.github/workflows/build-apk.yml` – lệnh để GitHub tự build APK.
