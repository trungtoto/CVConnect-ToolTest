# CVConnect - ToolTest (API Automation)

Repository này chứa bộ công cụ kiểm thử tự động cho các API của dự án CVConnect sử dụng Postman và Newman.

## Cấu trúc thư mục
- `postman/`: Chứa các collection JSON và script xử lý báo cáo.
- `reports/`: (Tự động tạo) Chứa kết quả test dưới dạng JSON và HTML (htmlextra).
- `run-api-tests.ps1`: Script chạy test tự động cho Windows.
- `run-api-tests.sh`: Script chạy test tự động cho Linux/Mac.

## Yêu cầu
- **Node.js** (để chạy Newman)
- **Newman** (Sẽ tự động cài đặt nếu chưa có khi chạy script)

## Hướng dẫn chạy Test

### 1. Trên Windows (PowerShell)
Mở terminal tại thư mục gốc và chạy:
```powershell
.\run-api-tests.ps1
```

### 2. Trên Linux/Mac (Bash)
Mở terminal tại thư mục gốc và chạy:
```bash
bash run-api-tests.sh
```

## Xem kết quả
Sau khi chạy xong, bạn có thể xem báo cáo trực quan tại:
- Báo cáo HTML: `reports/report.html` (Mở bằng trình duyệt)
- Báo cáo CLI: Hiển thị trực tiếp trên terminal.