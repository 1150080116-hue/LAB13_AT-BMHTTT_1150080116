# Lab 4: Diffie–Hellman và TCP Socket

Project Maven Java 17, package `week_04`, tạo và chạy bằng Apache NetBeans. Có 18 lớp Java ứng dụng, 8 tệp `.form` cho GUI Builder, `pom.xml`, 3 script SQL và chương trình kiểm tra `LabChecks`.

## Mở trong NetBeans

1. Chọn **File → Open Project**, mở thư mục chứa `pom.xml` này.
2. Chọn JDK 17 trở lên và chạy **Clean and Build**.
3. Bấm **F6** để mở `week_04.frm_Menu`.

Mở các lớp `frm_*.java`, chọn tab **Design** để sửa giao diện. Các form có đủ tệp `.java` và `.form` tương ứng.

## Chạy bằng Maven

Từ thư mục này:

```powershell
mvn clean package
mvn exec:java
```

Chạy server và client dòng lệnh trong hai terminal riêng, server chạy trước:

```powershell
mvn '-Dexec.mainClass=week_04.socket_Server' exec:java
```

```powershell
mvn '-Dexec.mainClass=week_04.socket_Client' exec:java
```

Client mặc định kết nối `127.0.0.1:12345`. Nhập `exit` để ngắt kết nối.

## Kết nối SQL Server

Chạy `03_SQL_SERVER/01_Tao_CSDL.sql`, sau đó `02_Tao_User_SQL.sql` bằng tài khoản có quyền tạo database và login. Cấu hình mẫu của bài thực hành:

| Trường | Giá trị |
|---|---|
| Server | `127.0.0.1` |
| Port | `14333` |
| Database | `LAB4_DHSocket` |
| User | `lab4_user` |
| Password | `LabUser@2026` |

Đây là tài khoản minh họa trong script bài lab. Mật khẩu ứng dụng được nhập trên form và chỉ giữ trong bộ nhớ. SQL Server cần bật TCP/IP và SQL Server Authentication. Dùng `03_Kiem_Tra.sql` để đối chiếu lịch sử.

## Thực hành

**Bài 4.1:** Alice Generate trước, rồi Bob Generate. Mỗi bên Display khóa công khai của bên kia, Make Secret Key và so sánh vân tay. Bấm Encrypt Secret Key để tạo khóa DES trong `data_lab4/A.txt` và `B.txt`. Trên DESCS, nạp khóa Alice để mã hóa, nạp khóa Bob để giải mã; hỗ trợ lưu và mở bản mã.

**Bài 4.2:** Socket Server Start, Socket Client Connect rồi gửi thông điệp. Hai bên bắt tay DH và dùng AES-GCM cho từng thông điệp. Disconnect rồi Connect sẽ tạo khóa AES mới. Có thể nhập IPv4 của máy server để thử trên hai máy.

Lịch sử thao tác được ghi vào `dbo.EventHistory`; không lưu bản rõ, khóa riêng hay bí mật chung. Khóa riêng chỉ nằm trong bộ nhớ. Các tệp trong `data_lab4` được tạo khi chạy và không đưa vào Git.

## Kiểm tra

```powershell
mvn '-Dexec.mainClass=week_04.LabChecks' '-Dexec.classpathScope=test' test-compile exec:java
```

`LabChecks` kiểm tra DH, DES, Unicode, AES-GCM, bản mã bị sửa, giới hạn thông điệp, TCP reconnect và dừng server. Đây là chương trình kiểm tra độc lập, không tự chạy bằng Surefire. Không đặt `LAB4_DB_PASSWORD` thì chạy 18 kiểm tra mật mã/TCP; đặt biến đó theo mật khẩu SQL đã cấu hình để chạy thêm 2 kiểm tra JDBC/SQL.

Bản dựng này đã được Clean and Build, F6 chạy trong NetBeans và đạt 20 kiểm tra với SQL Server cục bộ. Kết nối hai máy/VM chưa được xác minh trong lượt thực hành đã quay.
