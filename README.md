# Motion Pro

Ứng dụng Android hiển thị câu nói truyền cảm hứng mỗi ngày với **800 câu song ngữ Việt – Anh**, hỗ trợ **Widget màn hình chính cá nhân hóa** (ảnh nền, lớp phủ tối, ảnh thumbnail, ghim chữ cố định, chữ lớn tự giãn full chiều ngang, nút đổi câu mờ gọn cạnh tác giả), **Smart Shuffle theo vòng**, **Kho dữ liệu tìm kiếm, sắp xếp & sao lưu JSON**, **tùy chỉnh tần suất đổi câu** và **thông báo nhắc nhở mỗi sáng**.

- **Package ID:** `com.example.motionpro`
- **Tên hiển thị:** `Motion Pro` (cấu hình trong `app/src/main/res/values/strings.xml`)
- **Phiên bản:** `2.5` (`versionCode = 10`)

---

## Tính năng chính

### Tab 1: Trang chủ & Widget (`MainActivity`)
1. **Thẻ câu nói hôm nay:** Hiển thị nhãn chủ đề, nội dung và tác giả kèm 3 nút **Đổi câu** (Smart Shuffle theo vòng), **Sao chép** và **Yêu thích**.
2. **Cài đặt Widget cá nhân & Ảnh cá nhân:**
   - Khung **xem trước trực tiếp** giao diện Widget ngay trong app.
   - **Ảnh cá nhân:** Chọn ảnh bằng **Android Photo Picker** (không xin quyền bộ nhớ), tự xoay theo EXIF, thu nhỏ tối đa `720px` và nén JPEG (`82%`) vào `filesDir/widget_image.jpg`.
   - **Chế độ hiển thị ảnh:** **Không dùng ảnh**, **Ảnh nền** (kèm thanh trượt `SeekBar` chỉnh độ tối lớp phủ `0–220`), hoặc **Ảnh thu nhỏ (Thumbnail)**, kèm nút **Xóa ảnh**.
   - **Tần suất tự động đổi câu:** **10 giây**, **30 phút**, **1 giờ** (mặc định), **3 giờ**, hoặc **Mỗi ngày (24h)** — kết hợp `AlarmManager` + `WorkManager` (`CANCEL_AND_REENQUEUE`) và fast ticker nội bộ cho chế độ 10 giây; tự khôi phục sau khi khởi động lại máy.
   - **Ghim chữ cố định:** Công tắc bật/tắt và ô nhập nội dung muốn ghim lên Widget (tạm dừng tự đổi câu và ẩn nút đổi câu).
3. **Yêu thích & Câu tự thêm:** Hộp thoại xem danh sách yêu thích, thêm câu mới (nội dung + tác giả tùy chọn, có lưu ngày tạo `created_at`) và quản lý/xóa câu tự thêm.
4. **Bộ lọc chủ đề:** Nhóm `Chip` bật/tắt **7 chủ đề** (`ca_dao`, `ky_luat`, `khac_ky`, `hoc_tap`, `ban_linh`, `english`, `custom`). Luôn giữ tối thiểu 1 chủ đề được bật.
5. **Nhắc nhở buổi sáng (`DailyQuoteNotificationWorker`):** Công tắc bật/tắt kèm `TimePickerDialog` (mặc định `07:00`), xin quyền `POST_NOTIFICATIONS` chuẩn Android 13+, tạo `NotificationChannel` (`Nhắc nhở mỗi sáng`), lặp mỗi **24 giờ**.

### Tab 2: Kho dữ liệu & Sao lưu
- **Kho 800+ câu (`RecyclerView`):** Hiển thị toàn bộ câu tự thêm + 800 câu mặc định (400 tiếng Việt + 400 tiếng Anh), có ô **tìm kiếm** theo nội dung, tác giả hoặc chủ đề.
- **Sắp xếp linh hoạt:** 4 tùy chọn ngay dưới ô tìm kiếm: **Mới nhất**, **Cũ nhất**, **A → Z**, **Z → A** (dùng `Collator` `vi-VN` chuẩn bảng chữ cái tiếng Việt).
- **Thao tác nhanh:** Chạm vào câu bất kỳ để **Đưa lên Widget** hoặc **Thả tim / Bỏ thích**.
- **Sao lưu / Khôi phục `.json`:** Dùng **Storage Access Framework** (`CreateDocument` / `OpenDocument` — không xin quyền bộ nhớ) để xuất/nhập Yêu thích & Câu tự thêm (giữ nguyên `created_at`, gộp không trùng lặp).

### Widget màn hình chính (`QuoteWidgetProvider` & `QuoteWidgetWorker`)
- **Cỡ chữ lớn & tự giãn tối đa:** Nội dung `22.5sp` tự giãn hết chiều ngang (`maxLines="6"`), tác giả `18sp`.
- **Nút đổi câu tối giản:** Đặt gọn cạnh tên tác giả ở hàng dưới và làm mờ tinh tế (`alpha = 0.15`), tự ẩn khi đang bật chế độ ghim chữ.
- **Smart Shuffle theo vòng:** Lưu `seen_quote_ids` để hiển thị hết 100% câu trong các chủ đề đang bật rồi mới reset vòng mới (áp dụng chung cho cả Widget và thông báo mỗi sáng).
- Hỗ trợ thay đổi kích thước theo chiều ngang và dọc (`4×2` mặc định, tối thiểu `250dp × 110dp`).

---

## Kho dữ liệu câu nói

Dữ liệu mặc định nằm tại `app/src/main/assets/quotes.json`, hiện gồm **800 câu** (không trùng ID, không trùng nội dung):

| Mã chủ đề | Tên hiển thị | Số lượng câu |
| --- | --- | ---: |
| `ca_dao` | Ca dao tục ngữ | 100 |
| `ky_luat` | Kỷ luật | 75 |
| `khac_ky` | Khắc kỷ | 75 |
| `hoc_tap` | Học tập | 75 |
| `ban_linh` | Bản lĩnh | 75 |
| `english` | Tiếng Anh | 400 |
| `custom` | Câu tự thêm | Do người dùng thêm |

> Dữ liệu yêu thích, câu tự thêm, vòng Smart Shuffle, kiểu sắp xếp, bộ lọc chủ đề, cài đặt Widget và lịch thông báo được lưu cục bộ bằng `SharedPreferences` (`app_prefs`). Có thể dùng nút **Sao lưu .json** trong tab **Kho dữ liệu** để sao lưu hoặc chuyển máy.

---

## Cấu trúc dự án

```text
app/src/main/
├── AndroidManifest.xml                  # POST_NOTIFICATIONS, MainActivity và QuoteWidgetProvider
├── assets/
│   └── quotes.json                      # 800 câu mặc định (400 tiếng Việt + 400 tiếng Anh)
├── java/com/example/motionpro/
│   ├── Quote.kt                         # Data class câu nói (kèm createdAt)
│   ├── QuoteRepository.kt               # JSON, SharedPreferences, Smart Shuffle, backup/restore
│   ├── QuoteListAdapter.kt              # RecyclerView Adapter cho Tab Kho dữ liệu
│   ├── QuoteWidgetWorker.kt             # WorkManager đổi câu tự động theo tần suất tùy chỉnh
│   ├── DailyQuoteNotificationWorker.kt  # WorkManager gửi thông báo nhắc nhở mỗi sáng
│   ├── QuoteWidgetProvider.kt           # Cập nhật RemoteViews, ảnh, lớp phủ & nút đổi câu
│   └── MainActivity.kt                  # Giao diện 2 tab, Photo Picker, SAF backup/restore, sắp xếp
└── res/
    ├── drawable/                        # widget_bg, ic_launcher_background & các icon vector
    ├── drawable-nodpi/                  # ic_launcher_cat_foreground.png (icon mèo cam cute)
    ├── layout/
    │   ├── activity_main.xml            # Bố cục 2 tab với BottomNavigationView
    │   ├── dialog_quote_item.xml        # Dòng câu nói trong hộp thoại Yêu thích / Tự thêm
    │   ├── item_quote_library.xml       # Dòng câu nói trong Tab Kho dữ liệu
    │   └── widget_quote.xml             # Bố cục Widget (full chiều ngang, nút đổi câu mờ cạnh tác giả)
    ├── menu/
    │   └── bottom_nav_menu.xml          # Menu 2 tab (Trang chủ, Kho dữ liệu)
    ├── mipmap-*/                        # Bộ icon mèo cam các độ phân giải
    ├── values/                          # strings.xml & themes.xml (Material 3 DayNight)
    └── xml/
        └── quote_widget_info.xml        # Cấu hình kích thước & metadata Widget
```

---

## Công nghệ & yêu cầu kỹ thuật

- **Ngôn ngữ:** Kotlin `2.2.10` (Java compatibility `11`)
- **AGP:** `9.5.3`
- **SDK:** `minSdk = 26` (Android 8.0+), `compileSdk = 37`, `targetSdk = 37`
- **Thư viện chính:** `appcompat:1.8.0`, `material:1.14.0`, `work-runtime-ktx:2.9.1`, `core-ktx:1.10.1`, `lifecycle-runtime-ktx:2.6.1`

---

## Hướng dẫn build & cài đặt APK

### Cách 1: Tải trực tiếp từ GitHub Releases
Vào mục **Releases** của repo, tải file `app-debug.apk` bản mới nhất về điện thoại Android (8.0+) và mở để cài đặt.

### Cách 2: Build bằng Android Studio hoặc dòng lệnh
```powershell
.\gradlew.bat :app:assembleDebug
```

File APK debug sau khi build nằm tại: `app/build/outputs/apk/debug/app-debug.apk`.
