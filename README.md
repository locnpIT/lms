# Mini Meeting Room Booking API

API đặt phòng họp, viết bằng Java 21, Spring Boot 3.5, PostgreSQL 17 theo Clean Architecture.

## Chạy project

Yêu cầu: JDK 21, Maven 3.9+, Docker.

```bash
# macOS: nếu máy có nhiều JDK, chọn JDK 21 cho terminal hiện tại
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

docker compose up -d --wait   # PostgreSQL ở localhost:5432
mvn spring-boot:run           # API ở http://localhost:8080, Flyway tự tạo bảng
```

Dừng database: `docker compose down` (thêm `-v` để xóa cả dữ liệu).

Biến môi trường (đều có giá trị mặc định cho máy dev): `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`,
`DB_PASSWORD`, `SERVER_PORT`, `APP_TIME_ZONE` (mặc định `Asia/Ho_Chi_Minh`).

## Chạy test

```bash
mvn test
```

- Unit test: nghiệp vụ (JUnit 5, Mockito) và controller (MockMvc).
- `BookingIntegrationTest`: chạy với PostgreSQL thật qua Testcontainers, gồm test 10 request đặt phòng đồng thời.
  Test này cần Docker đang chạy; nếu không có Docker sẽ được báo là *skipped*.

## API

| Method | Đường dẫn | Chức năng |
|---|---|---|
| GET | `/api/rooms` | Danh sách phòng |
| POST | `/api/rooms` | Tạo phòng |
| PUT | `/api/rooms/{id}` | Sửa phòng |
| DELETE | `/api/rooms/{id}` | Xóa phòng |
| GET | `/api/rooms/{id}/availability?startTime=&endTime=` | Kiểm tra phòng trống |
| GET | `/api/bookings?roomId=&date=` | Danh sách lịch đặt, hai bộ lọc đều tùy chọn |
| POST | `/api/bookings` | Đặt phòng |
| PATCH | `/api/bookings/{id}/cancel` | Hủy lịch đặt |

### Test bằng curl

Các lệnh dưới đây giả định database mới, phòng và lịch đầu tiên có id là 1.

```bash
# Tạo phòng
curl -i -X POST http://localhost:8080/api/rooms \
  -H 'Content-Type: application/json' \
  -d '{"name": "Sakura", "location": "Tầng 3", "capacity": 8}'

# Danh sách phòng
curl -i http://localhost:8080/api/rooms

# Sửa phòng
curl -i -X PUT http://localhost:8080/api/rooms/1 \
  -H 'Content-Type: application/json' \
  -d '{"name": "Sakura", "location": "Tầng 5", "capacity": 10}'

# Đặt phòng
curl -i -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -d '{"roomId": 1, "title": "Sprint planning", "bookedBy": "An", "startTime": "2030-01-10T09:00:00", "endTime": "2030-01-10T10:00:00"}'

# Đặt trùng giờ: 409 BOOKING_TIME_CONFLICT
curl -i -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -d '{"roomId": 1, "title": "Họp khách hàng", "bookedBy": "Bình", "startTime": "2030-01-10T09:30:00", "endTime": "2030-01-10T10:30:00"}'

# Giờ kết thúc trước giờ bắt đầu: 400 INVALID_TIME_RANGE
curl -i -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -d '{"roomId": 1, "title": "Sai giờ", "bookedBy": "An", "startTime": "2030-01-10T12:00:00", "endTime": "2030-01-10T11:00:00"}'

# Kiểm tra phòng trống
curl -i 'http://localhost:8080/api/rooms/1/availability?startTime=2030-01-10T10:00:00&endTime=2030-01-10T11:00:00'

# Danh sách lịch đặt của phòng 1 trong một ngày
curl -i 'http://localhost:8080/api/bookings?roomId=1&date=2030-01-10'

# Hai request đồng thời cùng khung giờ: một request nhận 201, một request nhận 409
for user in An Binh; do
  curl -s -w '\nHTTP %{http_code}\n' -X POST http://localhost:8080/api/bookings \
    -H 'Content-Type: application/json' \
    -d "{\"roomId\": 1, \"title\": \"Dong thoi\", \"bookedBy\": \"$user\", \"startTime\": \"2030-01-11T09:00:00\", \"endTime\": \"2030-01-11T10:00:00\"}" &
done; wait

# Hủy lịch đặt
curl -i -X PATCH http://localhost:8080/api/bookings/1/cancel

# Xóa phòng: 409 ROOM_HAS_UPCOMING_BOOKINGS vì lịch ngày 2030-01-11 vẫn còn hiệu lực
curl -i -X DELETE http://localhost:8080/api/rooms/1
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
infrastructure  implement repository bằng JPA, config
```

- `domain` không import Spring hay JPA (chỉ dùng Lombok lúc biên dịch). JPA entity tách riêng trong `infrastructure/persistence`.
- `application` dùng `@Service` và `@Transactional` của Spring. Đây là đánh đổi có chủ đích để không phải
  tự viết lớp quản lý transaction.
- Chỉ repository có interface. Use case là class thường vì mỗi use case chỉ có một cách cài đặt.

## Luồng CreateBooking

1. **`BookingController.create`** nhận `POST /api/bookings`. `@Valid` kiểm tra trường bắt buộc và độ dài;
   nếu sai, `GlobalExceptionHandler` trả 400.
2. **`CreateBookingUseCase.execute`** mở transaction (`@Transactional`).
3. **`TimeSlot`** kiểm tra giờ bắt đầu trước giờ kết thúc, **`Booking.create`** từ chối giờ bắt đầu trong quá khứ.
4. **`RoomRepository.findByIdForUpdate`** khóa dòng của phòng trong bảng `rooms`. Không có phòng: 404.
5. **`BookingRepository.existsOverlapping`** tìm lịch còn hiệu lực bị trùng. Có trùng: 409.
6. **`BookingRepository.save`** được `BookingRepositoryImpl` chuyển thành `BookingJpaEntity` và `INSERT` vào `bookings`.
7. Transaction commit, khóa được nhả, API trả 201. Nếu có exception ở bất kỳ bước nào, transaction rollback.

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
- Lịch đã hủy không chiếm phòng nhưng vẫn được giữ lại.
- Không xóa được phòng còn lịch chưa kết thúc. Phòng được xóa mềm để giữ lịch sử đặt.
- Tên phòng là duy nhất, không phân biệt hoa thường; tên của phòng đã xóa được dùng lại.

## Giới hạn hiện tại

- Chưa có đăng nhập: `bookedBy` do client tự khai và ai cũng có thể hủy lịch của người khác.
- Danh sách chưa phân trang.
