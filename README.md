# Mỗi ngày một câu (Motion Pro)

Ứng dụng Android hiển thị câu nói truyền cảm hứng mỗi ngày, hỗ trợ **Widget màn hình chính cá nhân hóa** (ảnh nền, lớp phủ tối, ảnh thumbnail, ghim chữ cố định, chạm đổi câu tức thì) và tự động đổi câu mỗi **1 giờ** bằng **WorkManager**.

- **Package ID:** `com.example.motionpro`
- **Tên hiển thị hiện tại:** `Motion Pro` (cấu hình trong `app/src/main/res/values/strings.xml`)
- **Phiên bản:** `1.0`

---

## Tính năng chính

### Trong ứng dụng (`MainActivity`)
- **Thẻ câu nói hôm nay:** Hiển thị nhãn chủ đề, nội dung câu nói và tác giả kèm 3 nút thao tác:
  - **Đổi câu:** Chọn ngẫu nhiên câu khác (tránh trùng câu hiện tại) và đồng bộ ngay lên Widget.
  - **Sao chép:** Copy câu nói + tác giả vào Clipboard.
  - **Yêu thích:** Thả tim / bỏ tim để lưu vào danh sách yêu thích.
- **Bộ sưu tập Yêu thích & Câu tự thêm:**
  - Hộp thoại xem danh sách câu đã yêu thích (hỗ trợ sao chép và bỏ yêu thích).
  - Biểu mẫu tự thêm câu nói mới (nội dung + tác giả tùy chọn).
  - Hộp thoại quản lý câu tự thêm (hỗ trợ sao chép và xóa).
- **Bộ lọc chủ đề:** Nhóm `Chip` bật/tắt 6 chủ đề (`ca_dao`, `ky_luat`, `khac_ky`, `hoc_tap`, `ban_linh`, `custom`). Luôn giữ tối thiểu 1 chủ đề được bật.
- **Cài đặt Widget cá nhân:**
  - Khung **xem trước trực tiếp** giao diện Widget ngay trong app.
  - **Ghim chữ cố định:** Công tắc bật/tắt và ô nhập nội dung muốn ghim lên Widget (khi ghim sẽ tạm dừng tự đổi câu).
  - **Ảnh cá nhân:** Chọn ảnh bằng **Android Photo Picker** (không yêu cầu quyền truy cập bộ nhớ), tự động xoay đúng hướng EXIF, thu nhỏ cạnh dài tối đa `720px` và nén JPEG (`82%`) vào `filesDir/widget_image.jpg` để tránh tràn bộ nhớ Widget.
  - **Chế độ hiển thị ảnh:** Chọn giữa **Không dùng ảnh**, **Ảnh nền** (kèm thanh trượt `SeekBar` chỉnh độ tối lớp phủ `0–220`), hoặc **Ảnh thu nhỏ (Thumbnail)**, kèm nút **Xóa ảnh**.
- **Giao diện Material Design 3:** Hỗ trợ **Light/Dark Mode** tự động theo hệ thống (`Theme.Material3.DayNight.NoActionBar`) và Edge-to-Edge.

### Widget màn hình chính (`QuoteWidgetProvider` & `QuoteWidgetWorker`)
- Tự động đổi câu mỗi **1 giờ** bằng `WorkManager` (`ExistingPeriodicWorkPolicy.KEEP`, tiết kiệm pin).
- Chạm vào nút **Đổi câu** trên Widget để chuyển câu tức thì (ẩn khi đang bật chế độ ghim chữ).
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

> Tất cả dữ liệu yêu thích, câu tự thêm, bộ lọc chủ đề và cấu hình Widget được lưu cục bộ bằng `SharedPreferences` (`app_prefs`).

---

## Cấu trúc dự án

```text
app/src/main/
├── AndroidManifest.xml                  # Khai báo MainActivity và QuoteWidgetProvider receiver
├── assets/
│   └── quotes.json                      # 400 câu nói mặc định
├── java/com/example/motionpro/
│   ├── Quote.kt                         # Data class câu nói
│   ├── QuoteRepository.kt               # Đọc JSON, lưu/đọc SharedPreferences, lọc & chọn ngẫu nhiên
│   ├── QuoteWidgetWorker.kt             # Lập lịch WorkManager đổi câu mỗi 1 giờ
│   ├── QuoteWidgetProvider.kt           # Cập nhật RemoteViews, ảnh, lớp phủ & sự kiện chạm
│   └── MainActivity.kt                  # Giao diện chính, Photo Picker, nén ảnh & đồng bộ Widget
└── res/
    ├── drawable/
    │   ├── widget_bg.xml                # Nền bo góc cho Widget
    │   └── ic_*.xml                     # Các icon vector Material
    ├── layout/
    │   ├── activity_main.xml            # Bố cục màn hình chính (ScrollView + Material 3)
    │   ├── dialog_quote_item.xml        # Dòng câu nói trong hộp thoại Yêu thích / Tự thêm
    │   └── widget_quote.xml             # Bố cục Widget màn hình chính
    ├── values/
    │   ├── strings.xml                  # Tên ứng dụng
    │   └── themes.xml                   # Theme.Material3.DayNight.NoActionBar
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
  - Android Photo Picker (`ActivityResultContracts.PickVisualMedia`)

---

## Hướng dẫn build & cài đặt APK

### Cách 1: Dùng Android Studio
1. Mở thư mục dự án `MotionPro` bằng Android Studio.
2. Chờ Gradle Sync hoàn tất.
3. Chọn thiết bị thật hoặc máy ảo và nhấn **Run** (hoặc chọn **Build → Generate App Bundles or APKs → Generate APKs**).

### Cách 2: Dùng dòng lệnh (Windows PowerShell)
```powershell
.\gradlew.bat :app:assembleDebug
```

File APK debug sau khi build nằm tại:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Chép file APK vào điện thoại Android và mở để cài đặt.

---

## Hướng dẫn thêm Widget ra màn hình chính

1. Mở ứng dụng ít nhất 1 lần (để khởi tạo lịch đổi câu tự động `WorkManager`).
2. Ra màn hình chính điện thoại, nhấn giữ vào vùng trống → chọn **Widget**.
3. Tìm **Motion Pro**, kéo Widget ra màn hình chính và điều chỉnh kích thước theo ý muốn.
4. Quay lại app để tùy chỉnh chủ đề, ghim chữ, chọn ảnh nền/thumbnail và độ tối lớp phủ — Widget sẽ tự đồng bộ ngay.

---

## Ghi chú

- Muốn đổi tên hiển thị dưới biểu tượng app trên điện thoại, chỉnh `<string name="app_name">` trong `app/src/main/res/values/strings.xml`.
- Hiện ứng dụng dùng file APK **Debug** để cài thử; trước khi phát hành chính thức nên cấu hình signing key và build bản **Release**.
