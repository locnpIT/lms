# Mini Meeting Room Booking API

API đặt phòng họp, viết bằng Java 21, Spring Boot 3.5, PostgreSQL 17 theo Clean Architecture.

## Chạy project

Yêu cầu: JDK 21, Maven 3.9+, Docker.

```bash
# macOS: nếu máy có nhiều JDK, chọn JDK 21 cho terminal hiện tại
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

cp .env.example .env          # rồi điền JWT_SECRET, ADMIN_EMAIL, ADMIN_PASSWORD
docker compose up -d --wait   # PostgreSQL ở localhost:5432
mvn spring-boot:run           # API ở http://localhost:8080, Flyway tự tạo bảng
```

Dừng database: `docker compose down` (thêm `-v` để xóa cả dữ liệu).

Cấu hình qua `.env` (không commit) hoặc biến môi trường:

| Biến | Ý nghĩa |
|---|---|
| `JWT_SECRET` | **Bắt buộc**, tối thiểu 32 ký tự, dùng để ký token. Tạo bằng `openssl rand -hex 32`. Thiếu thì app không khởi động |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Admin đầu tiên, chỉ được tạo lúc khởi động khi hệ thống chưa có admin nào |
| `JWT_EXPIRATION` | Thời hạn token, mặc định `1h` |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | Kết nối database, có sẵn mặc định cho máy dev |
| `SERVER_PORT`, `APP_TIME_ZONE` | Mặc định `8080` và `Asia/Ho_Chi_Minh` |

## Chạy test

```bash
mvn test
```

- Unit test: nghiệp vụ (JUnit 5, Mockito) và controller (MockMvc).
- `BookingIntegrationTest`: chạy với PostgreSQL thật qua Testcontainers, gồm test 10 request đặt phòng đồng thời.
- `SecurityIntegrationTest`: đăng ký, đăng nhập và phân quyền với token thật.

  Hai integration test này cần Docker đang chạy; nếu không có Docker sẽ được báo là *skipped*.

## API

| Method | Đường dẫn | Chức năng | Quyền |
|---|---|---|---|
| POST | `/api/auth/register` | Đăng ký, luôn nhận quyền `USER` | Công khai |
| POST | `/api/auth/login` | Đăng nhập, nhận access token | Công khai |
| GET | `/api/users/me` | Thông tin tài khoản hiện tại | Đã đăng nhập |
| GET | `/api/users` | Danh sách tài khoản | `ADMIN` |
| POST | `/api/users` | Tạo tài khoản kèm quyền | `ADMIN` |
| PATCH | `/api/users/{id}/role` | Đổi quyền | `ADMIN` |
| GET | `/api/rooms` | Danh sách phòng | Đã đăng nhập |
| POST | `/api/rooms` | Tạo phòng | `ADMIN` |
| PUT | `/api/rooms/{id}` | Sửa phòng | `ADMIN` |
| DELETE | `/api/rooms/{id}` | Xóa phòng | `ADMIN` |
| GET | `/api/rooms/{id}/availability?startTime=&endTime=` | Kiểm tra phòng trống | Đã đăng nhập |
| GET | `/api/bookings?roomId=&date=` | Danh sách lịch đặt, hai bộ lọc đều tùy chọn | Đã đăng nhập |
| POST | `/api/bookings` | Đặt phòng cho chính mình | Đã đăng nhập |
| PATCH | `/api/bookings/{id}/cancel` | Hủy lịch đặt | Người đặt hoặc `ADMIN` |

### Test bằng curl

Các lệnh dưới đây giả định database mới (admin có id 1, phòng và lịch đầu tiên có id 1).
Thay email và mật khẩu admin bằng giá trị trong `.env`.

```bash
API=http://localhost:8080/api
JSON='Content-Type: application/json'

# Đăng ký
curl -i $API/auth/register -H "$JSON" \
  -d '{"email": "an@example.com", "fullName": "An", "password": "password123"}'

# Đăng nhập, lưu token vào biến
login() {
  curl -s $API/auth/login -H "$JSON" -d "{\"email\": \"$1\", \"password\": \"$2\"}" \
    | sed -E 's/.*"accessToken":"([^"]+)".*/\1/'
}
ADMIN="Authorization: Bearer $(login admin@example.com change-me-please)"
USER="Authorization: Bearer $(login an@example.com password123)"

# Tài khoản hiện tại
curl -i $API/users/me -H "$USER"

# Không có token: 401. USER tạo phòng: 403
curl -i $API/rooms
curl -i $API/rooms -H "$USER" -H "$JSON" -d '{"name": "Sakura", "capacity": 8}'

# ADMIN tạo tài khoản kèm quyền, rồi đổi quyền
curl -i $API/users -H "$ADMIN" -H "$JSON" \
  -d '{"email": "binh@example.com", "fullName": "Binh", "password": "password123", "role": "ADMIN"}'
curl -i -X PATCH $API/users/3/role -H "$ADMIN" -H "$JSON" -d '{"role": "USER"}'
curl -i $API/users -H "$ADMIN"

# ADMIN tạo và sửa phòng
curl -i $API/rooms -H "$ADMIN" -H "$JSON" -d '{"name": "Sakura", "location": "Tầng 3", "capacity": 8}'
curl -i -X PUT $API/rooms/1 -H "$ADMIN" -H "$JSON" -d '{"name": "Sakura", "location": "Tầng 5", "capacity": 10}'
curl -i $API/rooms -H "$USER"

# Đặt phòng, người đặt lấy từ token
curl -i $API/bookings -H "$USER" -H "$JSON" \
  -d '{"roomId": 1, "title": "Sprint planning", "startTime": "2030-01-10T09:00:00", "endTime": "2030-01-10T10:00:00"}'

# Đặt trùng giờ: 409 BOOKING_TIME_CONFLICT
curl -i $API/bookings -H "$ADMIN" -H "$JSON" \
  -d '{"roomId": 1, "title": "Họp khách hàng", "startTime": "2030-01-10T09:30:00", "endTime": "2030-01-10T10:30:00"}'

# Giờ kết thúc trước giờ bắt đầu: 400 INVALID_TIME_RANGE
curl -i $API/bookings -H "$USER" -H "$JSON" \
  -d '{"roomId": 1, "title": "Sai giờ", "startTime": "2030-01-10T12:00:00", "endTime": "2030-01-10T11:00:00"}'

# Kiểm tra phòng trống, xem lịch đặt của phòng 1 trong một ngày
curl -i "$API/rooms/1/availability?startTime=2030-01-10T10:00:00&endTime=2030-01-10T11:00:00" -H "$USER"
curl -i "$API/bookings?roomId=1&date=2030-01-10" -H "$USER"

# Hai request đồng thời cùng khung giờ: một request nhận 201, một request nhận 409
for auth in "$ADMIN" "$USER"; do
  curl -s -w '\nHTTP %{http_code}\n' $API/bookings -H "$auth" -H "$JSON" \
    -d '{"roomId": 1, "title": "Dong thoi", "startTime": "2030-01-11T09:00:00", "endTime": "2030-01-11T10:00:00"}' &
done; wait

# Hủy lịch đặt
curl -i -X PATCH $API/bookings/1/cancel -H "$USER"

# Xóa phòng: 409 ROOM_HAS_UPCOMING_BOOKINGS vì lịch ngày 2030-01-11 vẫn còn hiệu lực
curl -i -X DELETE $API/rooms/1 -H "$ADMIN"
```

Lỗi có cùng một định dạng; `fieldErrors` chỉ xuất hiện khi dữ liệu đầu vào không hợp lệ:

```json
{"code": "VALIDATION_FAILED", "message": "Invalid request data", "fieldErrors": {"title": "Title is required"}}
```

## Kiến trúc

```
presentation    controller, xử lý exception -> HTTP
      |
application     use case (transaction, luồng nghiệp vụ), dto
      |
domain          entity, quy tắc nghiệp vụ, interface repository, exception
      ^
infrastructure  implement repository bằng JPA, JWT, config
```

Bên trong mỗi tầng, code được chia tiếp theo chức năng:

```
application/usecase/          room, booking, user, auth
application/dto/              room, booking, user, auth
application/security/         CurrentUser, TokenIssuer
infrastructure/persistence/   room, booking, user
```

Các package ít file (`domain/entity`, `domain/repository`, `presentation/controller`) được giữ phẳng.

- `domain` không import Spring hay JPA (chỉ dùng Lombok lúc biên dịch). JPA entity tách riêng trong `infrastructure/persistence`.
- `application` dùng `@Service` và `@Transactional` của Spring. Đây là đánh đổi có chủ đích để không phải
  tự viết lớp quản lý transaction.
- Chỉ repository và `TokenIssuer` (tách JWT khỏi use case) có interface. Use case là class thường vì mỗi use case
  chỉ có một cách cài đặt.

## Đăng nhập và phân quyền

- Mật khẩu được băm bằng BCrypt, không bao giờ xuất hiện trong response hay log.
- Đăng nhập trả JWT ký HS256, gửi lại qua header `Authorization: Bearer <token>`.
- Token chỉ chứa id. Mỗi request đọc lại quyền từ database, nên đổi quyền có hiệu lực ngay với token đã phát.
- Quyền theo đường dẫn nằm trong `SecurityConfig`. Quyền theo dữ liệu (chỉ hủy lịch của mình) nằm trong `CancelBookingUseCase`.
- Admin không tự đổi quyền của chính mình, tránh vô tình mất admin cuối cùng.

## Luồng CreateBooking

1. **Spring Security** xác thực token và nạp `CurrentUser`. Token thiếu hoặc sai: 401.
2. **`BookingController.create`** nhận `POST /api/bookings`. `@Valid` kiểm tra trường bắt buộc và độ dài;
   nếu sai, `GlobalExceptionHandler` trả 400.
3. **`CreateBookingUseCase.execute`** mở transaction (`@Transactional`).
4. **`TimeSlot`** kiểm tra giờ bắt đầu trước giờ kết thúc, **`Booking.create`** từ chối giờ bắt đầu trong quá khứ.
5. **`RoomRepository.findByIdForUpdate`** khóa dòng của phòng trong bảng `rooms`. Không có phòng: 404.
6. **`BookingRepository.existsOverlapping`** tìm lịch còn hiệu lực bị trùng. Có trùng: 409.
7. **`BookingRepository.save`** được `BookingRepositoryImpl` chuyển thành `BookingJpaEntity` và `INSERT` vào `bookings`.
8. Transaction commit, khóa được nhả, API trả 201. Nếu có exception ở bất kỳ bước nào, transaction rollback.

### Chống đặt trùng khi có request đồng thời

Nếu chỉ kiểm tra rồi ghi, hai request có thể cùng thấy phòng trống và cùng ghi. Project dùng hai lớp bảo vệ:

1. **Khóa dòng (pessimistic lock) trên phòng.** Khóa được lấy *trước* khi kiểm tra trùng:

   ```
   Request A: khóa phòng 1 -> không trùng -> INSERT -> COMMIT (nhả khóa)
   Request B: chờ khóa phòng 1 ........................ -> thấy lịch của A -> 409
   ```

   Khóa trên `rooms` thay vì `bookings` vì khi phòng chưa có lịch thì không có dòng `bookings` nào để khóa.
   Các phòng khác nhau không phải chờ nhau. Xóa phòng dùng cùng khóa này, nên không thể xóa phòng đúng lúc có người đang đặt.
   Cách này dựa vào mức cô lập mặc định `READ COMMITTED` của PostgreSQL.
2. **Exclusion constraint `ex_bookings_no_overlap`.** PostgreSQL từ chối mọi cặp lịch `CONFIRMED` bị trùng trong cùng phòng,
   kể cả khi dữ liệu được ghi bằng SQL trực tiếp hoặc bởi ứng dụng khác.

## Quy tắc nghiệp vụ

- Khung giờ là nửa mở `[startTime, endTime)`: lịch 09:00-10:00 và 10:00-11:00 không trùng nhau.
- Thời gian là giờ địa phương theo `APP_TIME_ZONE`, không kèm offset.
- Người đặt luôn là người đang đăng nhập. `bookedBy` lưu tên tại thời điểm đặt.
- Lịch tạo trước khi có tài khoản không có chủ, chỉ admin hủy được.
- Lịch đã hủy không chiếm phòng nhưng vẫn được giữ lại.
- Không xóa được phòng còn lịch chưa kết thúc. Phòng được xóa mềm để giữ lịch sử đặt.
- Tên phòng là duy nhất, không phân biệt hoa thường; tên của phòng đã xóa được dùng lại.

## Giới hạn hiện tại

- Chưa có đổi/quên mật khẩu, xác minh email, khóa tài khoản và refresh token.
- Chưa giới hạn số lần đăng nhập sai. Cần có trước khi mở ra internet.
- Không có đăng xuất phía server: token còn hiệu lực đến khi hết hạn.
- Danh sách chưa phân trang.
