# Mỗi ngày một câu (Motion Pro)

Ứng dụng Android hiển thị câu nói truyền cảm hứng mỗi ngày, hỗ trợ **Widget màn hình chính cá nhân hóa** (ảnh nền, lớp phủ tối, ảnh thumbnail, ghim chữ cố định, nút Undo quay lại câu trước, chạm đổi câu tức thì), **Kho 400+ câu có tìm kiếm & sao lưu JSON**, **tùy chỉnh tần suất đổi câu** và **thông báo nhắc nhở mỗi sáng**.

- **Package ID:** `com.example.motionpro`
- **Tên hiển thị hiện tại:** `Motion Pro` (cấu hình trong `app/src/main/res/values/strings.xml`)
- **Phiên bản:** `1.2` (`versionCode = 3`)

---

## Tính năng chính

### Tab 1: Trang chủ & Widget (`MainActivity`)
- **Thẻ câu nói hôm nay:** Hiển thị nhãn chủ đề, nội dung câu nói và tác giả kèm 3 nút thao tác:
  - **Đổi câu:** Chọn ngẫu nhiên câu khác (tránh trùng câu hiện tại, lưu lịch sử Undo) và đồng bộ ngay lên Widget.
  - **Sao chép:** Copy câu nói + tác giả vào Clipboard.
  - **Yêu thích:** Thả tim / bỏ tim để lưu vào danh sách yêu thích.
- **Bộ sưu tập Yêu thích & Câu tự thêm:**
  - Hộp thoại xem danh sách câu đã yêu thích (hỗ trợ sao chép và bỏ yêu thích).
  - Biểu mẫu tự thêm câu nói mới (nội dung + tác giả tùy chọn).
  - Hộp thoại quản lý câu tự thêm (hỗ trợ sao chép và xóa).
- **Bộ lọc chủ đề:** Nhóm `Chip` bật/tắt 6 chủ đề (`ca_dao`, `ky_luat`, `khac_ky`, `hoc_tap`, `ban_linh`, `custom`). Luôn giữ tối thiểu 1 chủ đề được bật.
- **Cài đặt Widget cá nhân:**
  - Khung **xem trước trực tiếp** giao diện Widget ngay trong app.
  - **Tần suất tự động đổi câu:** Chọn giữa **30 phút**, **1 giờ** (mặc định), **3 giờ**, hoặc **Mỗi ngày (24h)** — áp dụng ngay lập tức bằng `ExistingPeriodicWorkPolicy.UPDATE`.
  - **Ghim chữ cố định:** Công tắc bật/tắt và ô nhập nội dung muốn ghim lên Widget (khi ghim sẽ tạm dừng tự đổi câu và ẩn nút Refresh/Undo).
  - **Ảnh cá nhân:** Chọn ảnh bằng **Android Photo Picker** (không yêu cầu quyền truy cập bộ nhớ), tự động xoay đúng hướng EXIF, thu nhỏ cạnh dài tối đa `720px` và nén JPEG (`82%`) vào `filesDir/widget_image.jpg` để tránh tràn bộ nhớ Widget.
  - **Chế độ hiển thị ảnh:** Chọn giữa **Không dùng ảnh**, **Ảnh nền** (kèm thanh trượt `SeekBar` chỉnh độ tối lớp phủ `0–220`), hoặc **Ảnh thu nhỏ (Thumbnail)**, kèm nút **Xóa ảnh**.
- **Nhắc nhở buổi sáng (`DailyQuoteNotificationWorker`):**
  - Công tắc bật/tắt thông báo mỗi sáng kèm nút chọn giờ (`TimePickerDialog`, mặc định `07:00`).
  - Xin quyền `POST_NOTIFICATIONS` đúng chuẩn Android 13+, tạo `NotificationChannel` (`Nhắc nhở mỗi sáng`), lặp lại mỗi **24 giờ**. Chạm vào thông báo để mở app.
- **Giao diện Material Design 3:** Hỗ trợ **Light/Dark Mode** tự động theo hệ thống (`Theme.Material3.DayNight.NoActionBar`) và Edge-to-Edge.

### Tab 2: Kho dữ liệu & Sao lưu
- **Kho 400+ câu (`RecyclerView`):** Hiển thị toàn bộ câu tự thêm + 400 câu mặc định, có ô **tìm kiếm** trực tiếp theo nội dung, tác giả hoặc chủ đề.
- **Thao tác nhanh:** Chạm vào một câu bất kỳ để chọn **Đưa lên Widget** hoặc **Thả tim / Bỏ thích** (có nút thả tim nhanh ngay trên từng dòng).
- **Sao lưu / Khôi phục `.json`:** Dùng **Storage Access Framework** (`CreateDocument` / `OpenDocument` — không xin quyền bộ nhớ) để xuất và nhập lại danh sách Yêu thích & Câu tự thêm (gộp thông minh, không trùng lặp).

### Widget màn hình chính (`QuoteWidgetProvider` & `QuoteWidgetWorker`)
- Tự động đổi câu theo tần suất người dùng chọn bằng `WorkManager` (tiết kiệm pin).
- Nút **Refresh** để đổi câu tức thì và nút **Undo** (`ACTION_UNDO_QUOTE`) để quay lại tối đa **10 câu gần nhất** (tự ẩn khi đang bật chế độ Ghim cố định hoặc chưa có lịch sử).
- Chạm vào phần nội dung chữ để mở ứng dụng.
- Hỗ trợ thay đổi kích thước theo cả chiều ngang và chiều dọc (`4×2` mặc định, tối thiểu `250dp × 110dp`).

---

## Kho dữ liệu câu nói

Dữ liệu mặc định nằm tại `app/src/main/assets/quotes.json`, hiện gồm **400 câu** chia theo 5 chủ đề:

| Mã chủ đề | Tên hiển thị | Số lượng câu |
| --- | --- | ---: |
| `ca_dao` | Ca dao tục ngữ | 100 |
| `ky_luat` | Kỷ luật | 75 |
| `khac_ky` | Khắc kỷ | 75 |
| `hoc_tap` | Học tập | 75 |
| `ban_linh` | Bản lĩnh | 75 |
| `custom` | Câu tự thêm | Do người dùng thêm |

Mỗi phần tử trong `quotes.json` có định dạng:

```json
{
  "id": "vn_001",
  "text": "Có công mài sắt, có ngày nên kim.",
  "author": "Tục ngữ Việt Nam",
  "category": "ca_dao"
}
```

> Tất cả dữ liệu yêu thích, câu tự thêm, lịch sử Undo, bộ lọc chủ đề, cài đặt Widget và lịch thông báo được lưu cục bộ bằng `SharedPreferences` (`app_prefs`). Có thể dùng nút **Sao lưu .json** trong tab **Kho dữ liệu** để giữ/chuyển dữ liệu sang máy khác.

---

## Cấu trúc dự án

```text
app/src/main/
├── AndroidManifest.xml                  # Khai báo POST_NOTIFICATIONS, MainActivity và QuoteWidgetProvider
├── assets/
│   └── quotes.json                      # 400 câu nói mặc định
├── java/com/example/motionpro/
│   ├── Quote.kt                         # Data class câu nói
│   ├── QuoteRepository.kt               # JSON, SharedPreferences, lịch sử Undo, backup/restore, cài đặt
│   ├── QuoteListAdapter.kt              # RecyclerView Adapter cho Tab Kho dữ liệu
│   ├── QuoteWidgetWorker.kt             # WorkManager đổi câu tự động theo tần suất tùy chỉnh
│   ├── DailyQuoteNotificationWorker.kt  # WorkManager gửi thông báo nhắc nhở mỗi sáng
│   ├── QuoteWidgetProvider.kt           # Cập nhật RemoteViews, ảnh, lớp phủ, Refresh & Undo
│   └── MainActivity.kt                  # Giao diện 2 tab, Photo Picker, SAF backup/restore, thông báo
└── res/
    ├── drawable/                        # widget_bg, ic_launcher_background & các icon vector
    ├── drawable-nodpi/                  # ic_launcher_cat_foreground.png (icon mèo cam cute)
    ├── layout/
    │   ├── activity_main.xml            # Bố cục 2 tab với BottomNavigationView
    │   ├── dialog_quote_item.xml        # Dòng câu nói trong hộp thoại Yêu thích / Tự thêm
    │   ├── item_quote_library.xml       # Dòng câu nói trong Tab Kho dữ liệu
    │   └── widget_quote.xml             # Bố cục Widget màn hình chính (có nút Undo & Refresh)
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
- **Thư viện chính:**
  - `androidx.appcompat:appcompat:1.8.0`
  - `com.google.android.material:material:1.14.0`
  - `androidx.work:work-runtime-ktx:2.9.1`
  - `androidx.core:core-ktx:1.10.1`
  - `androidx.lifecycle:lifecycle-runtime-ktx:2.6.1`
  - Android Photo Picker & Storage Access Framework (`CreateDocument` / `OpenDocument`)

---

## Hướng dẫn build & cài đặt APK

### Cách 1: Tải trực tiếp từ GitHub Releases
Vào mục **Releases** của repo, tải file `app-debug.apk` bản mới nhất về điện thoại Android (8.0+) và mở để cài đặt.

### Cách 2: Build bằng Android Studio hoặc dòng lệnh
```powershell
.\gradlew.bat :app:assembleDebug
```

File APK debug sau khi build nằm tại: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Hướng dẫn thêm Widget ra màn hình chính

1. Mở ứng dụng ít nhất 1 lần (để khởi tạo lịch đổi câu tự động `WorkManager`).
2. Ra màn hình chính điện thoại, nhấn giữ vào vùng trống → chọn **Widget**.
3. Tìm **Motion Pro**, kéo Widget ra màn hình chính và điều chỉnh kích thước theo ý muốn.
4. Quay lại app để tùy chỉnh chủ đề, tần suất đổi câu, ghim chữ, ảnh nền/thumbnail và thông báo mỗi sáng.

---

## Ghi chú

- Muốn đổi tên hiển thị dưới biểu tượng app trên điện thoại, chỉnh `<string name="app_name">` trong `app/src/main/res/values/strings.xml`.
- Hiện ứng dụng phát hành bản APK **Debug** để cài thử; trước khi đưa lên Google Play nên cấu hình signing key và build bản **Release**.
