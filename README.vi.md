# SpeakMate — Luyện nói tiếng Anh cùng AI theo thời gian thực

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-24764B?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-2459A9?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Gemini-Live-5243B5?style=for-the-badge&logo=googlegemini&logoColor=white" alt="Gemini Live" />
  <img src="https://img.shields.io/badge/Firebase-B74412?style=for-the-badge&logo=firebase&logoColor=white" alt="Firebase" />
</p>

<p align="center"><a href="README.md">English</a> · <strong>Tiếng Việt</strong></p>

---

## 📌 Tổng quan dự án

**SpeakMate** là ứng dụng Android giúp bạn luyện giao tiếp tiếng Anh qua các cuộc hội thoại nhập vai với **Gemini Live**. Bạn có thể tự chọn tình huống cần luyện hoặc theo học một lộ trình phù hợp với trình độ nói. Sau cuộc gọi, bạn có thể đọc lại hội thoại, xem nhận xét về cách diễn đạt và kiểm tra mình đã hoàn thành yêu cầu của tình huống chưa.

---

## ✨ Tính năng chính

- 🎙️ **Hội thoại trực tiếp với AI.** Gemini Live nghe và trả lời bằng giọng nói theo vai trong tình huống. Bạn có thể ngắt lời khi muốn hỏi lại, tắt micrô khi cần suy nghĩ và theo dõi lời thoại của cả hai bên trên màn hình.

- 🗂️ **Luyện tập tự do theo tình huống.** Lọc danh sách theo chủ đề, chọn tình huống rồi xem trước từ vựng, mẫu câu và ngữ pháp. Bạn có thể luyện lại cùng một tình huống để thử cách diễn đạt khác.

- 🎯 **Đánh giá đầu vào từ A1 đến B2.** Bài nói đầu tiên ở mức A2. Kết quả từng bài quyết định bạn sẽ thử mức cao hơn hay làm thêm bài để xác nhận trình độ. Mức được xác nhận là điểm bắt đầu của lộ trình học.

- 🧭 **Lộ trình theo mục tiêu.** Mỗi mục tiêu gồm các bài luyện và một bài đánh giá cuối mục tiêu. Đạt yêu cầu sẽ mở hoạt động tiếp theo. Bạn có thể ôn lại bài cũ mà không bị tính trùng tiến độ và đánh giá lại trình độ khi đủ điều kiện.

- 📊 **Phản hồi sau cuộc gọi.** Xem kết quả theo năm tiêu chí nói và kiểm tra từng yêu cầu của tình huống. Chẳng hạn, trong bài đặt bàn, bạn có thể nói trôi chảy nhưng vẫn bỏ sót yêu cầu xác nhận giờ đặt.

- 📖 **Tra từ ngay trong cuộc gọi.** Tra nghĩa tiếng Anh, nghe cách phát âm và lưu từ vào hồ sơ. Sau buổi luyện, tìm lại từ theo từ khóa trong **Từ vựng đã lưu** để ôn tập.

- 🕘 **Lịch sử luyện tập.** Lọc theo buổi luyện tự do, bài học hoặc bài đánh giá mục tiêu. Mở một phiên đã lưu để đọc lại từng lượt thoại và xem phản hồi nếu có.

- 🌐 **Tài khoản và ngôn ngữ.** Đăng nhập bằng Google để truy cập tiến độ, lịch sử và từ vựng của bạn. Chuyển giao diện giữa tiếng Việt và tiếng Anh trong phần cài đặt.

---

## 🏗️ Kiến trúc hệ thống

SpeakMate sử dụng **MVVM**. Các màn hình Compose hiển thị trạng thái do ViewModel quản lý. ViewModel điều phối cuộc gọi, chấm bài và lưu dữ liệu thông qua các interface repository được Hilt cung cấp.

```mermaid
flowchart TD
    UI[Jetpack Compose] <-->|UiState · Thao tác| VM[ViewModel]
    VM --> R[Repositories]
    R --> C[CallSessionManager]
    C <--> A[Thu và phát âm thanh]
    C <-->|WebSocket| L[Gemini Live]
    R --> P[PracticeCompletionManager]
    P -->|HTTP| G[Chấm bài với Gemini]
    P --> H[Lịch sử và tiến độ]
    H --> DB[Cloud Firestore]
```

| Thành phần | Công nghệ |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Lottie |
| Quản lý trạng thái và phụ thuộc | AndroidX ViewModel, StateFlow, Kotlin Coroutines, Hilt |
| Hội thoại và chấm bài | Gemini Live qua WebSocket của OkHttp, Gemini qua HTTP để chấm bài |
| Âm thanh và từ vựng | API thu và phát âm thanh của Android, TextToSpeech, Free Dictionary API |
| Xác thực và lưu trữ | Credential Manager, Google Sign-In, Firebase Authentication, Cloud Firestore |
| Kiểm thử | JUnit, kotlinx-coroutines-test, kiểm thử giao diện Compose |

---

## 📁 Cấu trúc dự án

```text
app/src/main/java/com/project/speakmate/
├── MainActivity.kt
├── app/               Khởi tạo ứng dụng, điều hướng, thanh điều hướng dưới
├── data/
│   ├── audio/         Thu, phát, định tuyến âm thanh và phát âm từ
│   ├── dto/           Cấu trúc dữ liệu từ dịch vụ và bộ nhớ
│   ├── local/         Tùy chọn trên thiết bị và trạng thái khôi phục
│   ├── remote/
│   │   ├── ai/        Giao thức Gemini Live và trình khách chấm bài
│   │   └── firebase/  Nguồn dữ liệu Firebase
│   ├── repository/    Triển khai repository và ánh xạ dữ liệu
│   └── session/       Vòng đời cuộc gọi, chấm bài và lưu kết quả
├── di/                Các mô-đun Hilt
├── domain/
│   ├── model/         Trình độ nói, tình huống và lần luyện tập
│   ├── repository/    Các interface repository
│   └── rules/         Đánh giá, tiến độ, lịch sử và quy tắc thử lại
├── ui/
│   ├── auth/          Đăng nhập bằng Google
│   ├── call/          Hội thoại và quyền sử dụng micrô
│   ├── components/    Thành phần Compose dùng chung
│   ├── history/       Các buổi luyện trước và bản chép lời
│   ├── placement/     Đánh giá đầu vào và đánh giá lại trình độ
│   ├── practice/      Luyện tập tự do
│   ├── profile/       Cài đặt và từ vựng đã lưu
│   ├── theme/         Màu sắc và kiểu chữ
│   └── training/      Lộ trình, bài luyện, mục tiêu và kết quả
└── utils/             Hằng số dùng chung và hàm mở rộng Kotlin
```

---

## 🚀 Hướng dẫn cài đặt

### Yêu cầu môi trường

- Android Studio và Android SDK Platform 37
- Dự án Firebase có đăng nhập bằng Google, Cloud Firestore và dữ liệu học tập
- Khóa API Gemini cho hội thoại và chấm bài
- Thiết bị Android 8.0 trở lên có Google Play services, micrô và kết nối Internet

### 1. Mở dự án

Sao chép kho mã nguồn bằng Git, mở thư mục chứa `settings.gradle.kts` trong Android Studio và dùng Gradle Wrapper đi kèm dự án.

### 2. Cấu hình Firebase và đăng nhập bằng Google

1. Đăng ký ứng dụng Android với tên gói `com.project.speakmate` trong dự án Firebase.
2. Thêm dấu vân tay SHA-1 của chứng chỉ ký bản debug và bật phương thức đăng nhập bằng Google trong Firebase Authentication.
3. Tải tệp cấu hình Firebase đã cập nhật về và đặt tại `app/google-services.json`. AuthRoute sử dụng tài nguyên `default_web_client_id` được tạo từ cấu hình này.
4. Thiết lập Cloud Firestore và cấu hình quyền truy cập nội dung học tập cũng như dữ liệu riêng của từng người dùng đã đăng nhập.

### 3. Chuẩn bị nội dung học tập

Nếu Firestore chưa có dữ liệu, ứng dụng sẽ không có tình huống hoặc lộ trình học để hiển thị. Hãy dùng dự án Firebase đã cấu hình cho môi trường phát triển hoặc tạo các tài liệu phù hợp trong những bộ sưu tập sau.

| Mục đích | Bộ sưu tập trong Firestore |
| --- | --- |
| Luyện tập tự do | `freePractices`, `scenarios` |
| Đánh giá đầu vào và đánh giá lại trình độ | `assessmentTasks` |
| Luyện tập theo lộ trình | `training_paths`, `training_goals`, `training_units`, `goal_assessments` |
| Dữ liệu người học do ứng dụng ghi | `users/{uid}`, `users/{uid}/practiceAttempts/{attemptId}` và bộ sưu tập con `messages` của từng lần luyện tập |

Mã tài liệu của mỗi lộ trình trùng với tên trình độ tương ứng (`A1`, `A2`, `B1`, `B2`). Đảm bảo các mã tham chiếu đến mục tiêu, bài luyện, bài đánh giá và tình huống khớp với tài liệu tương ứng.

### 4. Cấu hình Gemini

Đặt `GEMINI_API_KEY` trong tệp `local.properties` ở thư mục gốc hoặc khai báo biến môi trường cùng tên để Gradle đọc được. Nếu cần khóa dự phòng cho việc chấm bài, khai báo `GEMINI_API_KEYS` với các khóa cách nhau bằng dấu phẩy.

Không đưa thông tin xác thực vào Git. Tập lệnh Gradle của ứng dụng nhúng các giá trị này vào `BuildConfig`, vì vậy bạn không nên phân phối APK chứa khóa riêng dùng cho môi trường phát triển.

---

## 📱 Chạy ứng dụng

Mở Windows PowerShell tại thư mục gốc của dự án và chạy lệnh sau.

```powershell
.\gradlew.bat :app:assembleDebug
```

Gradle tạo bản APK debug tại `app/build/outputs/apk/debug/app-debug.apk`. Để chạy ứng dụng từ Android Studio, chọn cấu hình `app` rồi nhấn **Run**.

Để bắt đầu buổi luyện đầu tiên, đăng nhập bằng Google, mở **Luyện tập tự do**, chọn tình huống và cấp quyền micrô khi được hỏi. Sau khi trò chuyện, kết thúc cuộc gọi và mở **Lịch sử** khi phiên đã được lưu.

---

## 🔄 Vòng đời cuộc gọi

- **Quản lý cuộc gọi.** CallSessionManager điều phối âm thanh, kết nối, xử lý gián đoạn, giới hạn thời gian và giải phóng tài nguyên theo vòng đời của ViewModel cuộc gọi.
- **Xử lý sau cuộc gọi.** PracticeCompletionManager hoạt động trong phạm vi ứng dụng nên có thể tiếp tục chấm và lưu kết quả sau khi màn hình cuộc gọi đóng. AssessmentGradingManager xử lý riêng các bài đánh giá đầu vào và đánh giá lại trình độ.
- **Lưu dữ liệu nhất quán.** HistoryRepositoryImpl dùng một giao dịch Firestore để lưu lần luyện tập, các lượt thoại đã hoàn chỉnh và tiến độ học nếu có. Khi thử lưu lại, ứng dụng dùng cùng một mã định danh cho lần luyện tập đó.

Nếu mất kết nối trong lúc đang nói, ứng dụng có tối đa **30 giây** để thử kết nối lại. Khoảng chờ giữa các lần thử tăng từ 0,5 giây lên 1, 2 rồi tối đa 4 giây. Nếu bạn đã chủ động tạm dừng trước khi mất mạng, cuộc gọi vẫn ở trạng thái tạm dừng khi mạng trở lại.

---

## 📈 Đánh giá kỹ năng nói và tiến độ học

Trước khi chấm, SpeakMate kiểm tra bản ghi âm và bản chép lời đã hoàn chỉnh. Người học cần có **ít nhất 3 lượt nói hoặc tổng cộng 20 từ** và bản ghi âm có thể sử dụng được. Nếu chưa đủ dữ liệu để chấm, ứng dụng vẫn có thể lưu buổi luyện đã hoàn thành mà không kèm điểm.

Năm tiêu chí gồm **độ đa dạng trong cách diễn đạt, độ chính xác, độ trôi chảy, khả năng tương tác và tính mạch lạc**. Kết quả còn phụ thuộc vào các hành động bắt buộc. Ví dụ, khi nhà hàng hết bàn lúc 7 giờ và đề bài yêu cầu hỏi giờ khác, câu “Do you have anything earlier?” đáp ứng yêu cầu đó.

| Hành động bắt buộc | Số tiêu chí nói đạt được | Kết quả |
| --- | --- | --- |
| Thiếu ít nhất một hành động | Bất kỳ | Không đạt |
| Hoàn thành tất cả | 4–5 | Đạt |
| Hoàn thành tất cả | 3 | Đạt một phần |
| Hoàn thành tất cả | 0–2 | Không đạt |

Bảng trên áp dụng cho từng bài nói. Ứng dụng dùng quy tắc riêng để xếp trình độ và cập nhật tiến độ học. Các cuộc gọi đánh giá đầu vào và đánh giá lại trình độ không xuất hiện trong lịch sử luyện tập.

### Kết quả ảnh hưởng đến lộ trình như thế nào?

- **Xếp trình độ.** Với bài A2 đầu tiên, nếu đạt, bạn chuyển sang thử sức ở B1. Nếu đạt một phần, bạn làm bài xác nhận A2. Nếu chưa đạt, bạn làm bài xác nhận A1.
- **Tiến độ.** Khi chỉ đạt một phần, chưa đạt hoặc chưa đủ dữ liệu để chấm, bạn có thể luyện lại hoạt động hiện tại. Lộ trình vẫn giữ nguyên bước này.
- **Đánh giá lại.** Khi đủ điều kiện, bạn có thể thử sức ở trình độ kế tiếp. Ví dụ, người học ở A2 sẽ làm bài hướng tới B1. B2 là mức cao nhất mà SpeakMate hiện hỗ trợ.

---

## 🧪 Kiểm thử

Chạy bộ kiểm thử đơn vị trên JVM từ thư mục gốc của dự án.

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Bộ kiểm thử bao gồm các ngưỡng chấm điểm, xếp trình độ, tiến độ học, ghép bản chép lời, khôi phục cuộc gọi, ánh xạ dữ liệu Firestore, thử lưu lại và chuyển đổi trạng thái của ViewModel.

Kết nối thiết bị Android hoặc khởi động máy ảo rồi chạy bộ kiểm thử giao diện Compose.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Bộ kiểm thử này bao phủ một số màn hình và thành phần dùng chung. Để kiểm tra toàn bộ luồng đăng nhập bằng Google, hội thoại qua micrô và lưu kết quả lên Firestore, bạn vẫn cần chạy thử với các dịch vụ đã cấu hình.
