# Hệ trợ giúp quyết định xét duyệt và phân bổ chỗ ở ký túc xá sinh viên (DSS)

Hệ trợ giúp quyết định đa mục tiêu (Decision Support System) hỗ trợ Ban quản lý ký túc xá (KTX) xét duyệt sinh viên được cấp chỗ, bố trí phòng tối ưu và so sánh đánh đổi giữa các chính sách ưu tiên trong đợt đăng ký đầu năm học.

> **Câu hỏi cốt lõi:** Cùng một tập hồ sơ đầu năm học và quỹ phòng cố định, khi nhà trường chuyển trọng tâm giữa **thành tích học tập**, **hỗ trợ sinh viên khó khăn**, **tân sinh viên**, **duy trì chỗ ở** và **mức độ phù hợp phòng**, những ai sẽ được nhận, những ai phải chờ và các chỉ số nghiệp vụ thay đổi như thế nào?

Tài liệu đặc tả nghiệp vụ và mô hình toán học đầy đủ xem tại [dss_xep_phong_ky_tuc_xa_dau_nam_hoc.md](./dss_xep_phong_ky_tuc_xa_dau_nam_hoc.md).

---

## 1. Kiến trúc & Công nghệ

- **Backend (`be/`):** Java 25, Spring Boot 4.2.0, Spring Data JPA, Flyway Migration, SpringDoc OpenAPI (Swagger UI).
- **Bộ giải tối ưu (Solver):** Google OR-Tools Java (`9.11.4210`) dùng bộ giải MILP **HiGHS 1.7.2** giải mô hình quy hoạch tuyến tính nguyên 0–1 hai cấp trực tiếp trong Spring Boot.
- **Cơ sở dữ liệu:** PostgreSQL 18 (8 bảng quan hệ chuẩn đặc tả).
- **Frontend (`fe/`):** React 19 + TypeScript + Vite (phục vụ qua Nginx reverse-proxy `/api` khi chạy Docker).
- **Containerization:** Docker multi-stage build (Ubuntu Noble `glibc` cho OR-Tools native JNI) & Docker Compose.

### Cấu trúc thư mục

```text
Decision-Support-Systems/
├── be/                                    # Backend Spring Boot + OR-Tools ILP Solver
│   ├── Dockerfile
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── java/com/bohoang/decision/
│       │   │   ├── config/                # CORS, OpenAPI, StartupDataSeeder
│       │   │   ├── domain/                # 8 JPA Entities & Enums
│       │   │   ├── repository/            # 8 Spring Data JPA Repositories
│       │   │   ├── engine/                # Validation, Scoring, 2-Stage Solver, Verifier, Metrics
│       │   │   ├── service/               # Overview, CRUD, Plan, Explain, Compare, What-if, Seed
│       │   │   └── web/                   # REST Controllers & GlobalExceptionHandler
│       │   └── resources/
│       │       ├── application.properties
│       │       └── db/migration/V1__init_schema.sql
│       └── test/                          # 11 ca chuẩn A–K, benchmark 1.200 SV, E2E API tests
├── fe/                                    # Frontend Vite + React + TypeScript + Nginx
│   ├── Dockerfile
│   └── nginx.conf
├── docker-compose.yml                     # PostgreSQL 18 + Backend + Frontend
├── .env.example                           # Mẫu biến môi trường cho Docker Compose
└── dss_xep_phong_ky_tuc_xa_dau_nam_hoc.md # Tài liệu đặc tả đầy đủ
```

---

## 2. Mô hình bài toán & Cơ sở dữ liệu

### Cơ sở dữ liệu 8 bảng (`V1__init_schema.sql`)
- **6 bảng dữ liệu môi trường:** `student`, `academic_record`, `building`, `room`, `registration_period`, `application`.
- **2 bảng phương án quyết định:** `plan` (lưu 6 trọng số, 2 chỉ tiêu tỷ lệ nhóm, trạng thái `DRAFT`/`APPROVED`/`SUPERSEDED` kèm partial unique index bảo đảm tối đa 1 phương án `APPROVED` mỗi đợt) và `assignment` (lưu kết quả gán phòng hoặc danh sách chờ).

### Mô hình tối ưu 2 cấp (0–1 ILP)
1. **Tiền xử lý & ràng buộc cứng (R1–R10):** Lọc hồ sơ hợp lệ ($I$) và chỉ tạo biến nhị phân $x_{ij}$ cho các cặp khả thi $E = \{(i, j) : a_{ij} = 1\}$ thỏa đồng thời giới tính, phòng đang hoạt động còn chỗ ($b_j = c_j - r_j$), giá thuê không vượt ngân sách, nhu cầu tiếp cận và quy tắc chuyển phòng.
2. **Cấp 1 — Tối đa hóa số chỗ cấp ($F_0 = \sum_i y_i$):** Tìm $K^*$. Nếu bật chỉ tiêu tỷ lệ tân sinh viên ($\alpha$) hoặc sinh viên khó khăn ($\beta$), giải hai lần để đo rõ số chỗ giảm $K_0 - K^*$.
3. **Cấp 2 — Tối ưu đa mục tiêu có trọng số:** Cố định $\sum_i y_i = K^*$ và tối đa hóa:
   $$Z = \sum_{(i,j)\in E}(q_i + w_6 P_{ij}) x_{ij}, \quad q_i = w_1 A_i + w_2 H_i + w_3 D_i + w_4 N_i + w_5 C_i$$
   Khi $w_6 = 0$, thực hiện tối ưu phụ điểm phù hợp phòng $F_6 = \sum P_{ij} x_{ij}$ trên tập nghiệm đồng hạng.
4. **Kiểm chứng độc lập:** `SolutionVerifier` kiểm tra độc lập toàn bộ ràng buộc R1–R10 và chỉ tiêu nhóm sau mỗi lần giải và trước khi phê duyệt.

---

## 3. Hướng dẫn chạy nhanh

### Cách 1: Chạy toàn bộ hệ thống bằng Docker Compose (Khuyến nghị)

1. (Tùy chọn) Tạo file `.env` từ mẫu:
   ```powershell
   copy .env.example .env
   ```
2. Build và khởi chạy 3 container (`postgres`, `be`, `fe`):
   ```powershell
   docker compose up --build -d
   ```
   - Mặc định `DSS_AUTO_SEED=true`: khi PostgreSQL trong Docker còn trống, Backend tự động nạp bộ **`MAIN_1200`** (1.200 hồ sơ hợp lệ + 10 không hợp lệ, 5 tòa nhà, 160 phòng / 800 chỗ khả dụng) và chạy lưu sẵn 3 phương án mẫu (*Ưu tiên học tập*, *Hỗ trợ xã hội*, *Cân bằng*).
   - PostgreSQL trong Docker map ra cổng host **`5433`** để tránh trùng với PostgreSQL cài sẵn trên máy ở cổng `5432`.

3. Truy cập:
   - **Frontend:** http://localhost:3000
   - **Backend Swagger UI:** http://localhost:8080/swagger-ui.html (hoặc http://localhost:3000/swagger-ui.html)

4. Dừng hệ thống:
   ```powershell
   docker compose down        # giữ lại dữ liệu volume PostgreSQL
   docker compose down -v     # xóa cả volume dữ liệu
   ```

### Cách 2: Chạy trực tiếp trên máy (Local Dev)

**Yêu cầu:** JDK 25, PostgreSQL 18 (`dorm_dss`, mặc định `postgres` / `admin` ở cổng `5432`), Node.js 22+.

1. **Chạy Backend:**
   ```powershell
   cd be
   .\gradlew.bat bootRun
   ```
   Mở Swagger UI tại http://localhost:8080/swagger-ui.html.

   *(Tùy chọn)* Seed nhanh bộ `MAIN_1200` + 3 phương án mẫu vào DB trống rồi tự thoát:
   ```powershell
   .\gradlew.bat bootRun --args="--spring.main.web-application-type=none --dss.seed.auto-if-empty=true"
   ```

2. **Chạy Frontend dev server:**
   ```powershell
   cd fe
   npm install
   npm run dev
   ```
   Mở http://localhost:5173 (Vite tự proxy `/api` sang `http://localhost:8080`).

---

## 4. Danh mục REST API chính

| Nhóm | Method & Endpoint | Mô tả |
|---|---|---|
| **Seed & Đợt** | `POST /api/seed/main-1200` | Reset & nạp bộ 1.200 hồ sơ / 160 phòng (800 chỗ khả dụng) |
| | `POST /api/seed/small-demo` | Reset & nạp bộ nhỏ 8 hồ sơ / 4 phòng minh họa ràng buộc |
| | `GET /api/policy-presets` | Lấy 6 bộ trọng số chính sách mẫu (Mục 7.1) |
| | `GET /api/periods/{id}/overview` | Tổng quan cung/cầu, phòng bảo trì, chỗ cam kết, thiếu hụt theo giới tính |
| **Dữ liệu đầu vào** | `GET/POST /api/buildings`, `GET/POST/PUT /api/rooms` | Quản lý và lọc tòa nhà, phòng |
| | `GET/PUT /api/students`, `GET/POST/PUT /api/periods/{id}/applications` | Quản lý sinh viên, kết quả học tập và hồ sơ đăng ký |
| **Giải & Kết quả** | `POST /api/periods/{id}/plans/solve` | Chạy tối ưu 2 cấp, kiểm tra R1–R10, lưu `PLAN` + `ASSIGNMENT` và trả 15 KPI |
| | `GET /api/periods/{id}/plans` & `GET /api/plans/{planId}` | Danh sách và chi tiết phương án |
| | `GET /api/plans/{planId}/assignments` | Danh sách phân bổ theo phòng và danh sách chờ (có bộ lọc) |
| | `GET /api/plans/{planId}/applications/{appId}/explain` | Giải thích điểm thành phần, $P_{ij}$ hoặc nguyên nhân vào danh sách chờ |
| **So sánh & What-if** | `GET /api/periods/{id}/plans/compare?planIds=1,2,3` | So sánh 2+ phương án theo 15 chỉ số và danh sách hồ sơ đổi trạng thái |
| | `POST /api/periods/{id}/what-if` | Mô phỏng in-memory đổi trọng số, chỉ tiêu, giá thuê, phòng bảo trì (**không sửa DB**) |
| **Phê duyệt & Xuất** | `POST /api/plans/{planId}/approve` | Kiểm tra lại ràng buộc trên dữ liệu hiện tại, phê duyệt (phương án cũ → `SUPERSEDED`) |
| | `GET /api/plans/{planId}/export?scope=PUBLIC\|INTERNAL` | Xuất CSV (`PUBLIC` ẩn thông tin hoàn cảnh kinh tế & nhu cầu tiếp cận) |

---

## 5. Kiểm thử & Kết quả Benchmark thực chạy

Chạy toàn bộ bộ kiểm thử tự động:
```powershell
cd be
.\gradlew.bat test
```

Bộ test bao gồm **15 test cases (100% PASS)**:
- **11 ca kiểm thử chuẩn A–K** (`AllocationEngineCasesTest`, gồm đối chiếu vét cạn 90 tổ hợp ở Ca A, tranh phòng rẻ Ca B, chỉ tiêu nhóm giảm 10→6 Ca C, lệch giới tính Ca D, bảo trì & cam kết Ca E, tiếp cận Ca F, chuyển phòng Ca G, hồ sơ & học tập Ca H, 0 chỗ / N/A Ca I, đổi danh sách theo $w_6$ Ca J, chỉ tiêu giao nhau Ca K).
- **Benchmark bộ chính 1.200 hồ sơ × 160 phòng** (`MainDatasetBenchmarkTest`, 58.782 cặp khả thi, `seed = 20260901`):

| Chính sách | Trạng thái | Thời gian | Cấp chỗ | Điểm HT TB | SV khó khăn | Tân SV | Gia hạn | Phù hợp TB |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Ưu tiên học tập | `OPTIMAL` | ~4,1–5,2s | 800 / 1.200 | 70,83 | 387 / 546 (70,9%) | 315 / 500 (63,0%) | 81,7% | 57,67 |
| Hỗ trợ xã hội | `OPTIMAL` | ~3,7–4,2s | 800 / 1.200 | 60,78 | 529 / 546 (96,9%) | 340 / 500 (68,0%) | 70,3% | 55,53 |
| Cân bằng | `OPTIMAL` | ~3,8–4,5s | 800 / 1.200 | 62,18 | 451 / 546 (82,6%) | 384 / 500 (76,8%) | 82,0% | 57,52 |

- **Integration Test E2E** (`DssApiIntegrationTest`): kiểm tra trọn luồng Seed → Overview → Solve → Compare → Explain → What-if (đảm bảo DB không bị thay đổi) → Approve/Supersede → Export CSV `PUBLIC` vs `INTERNAL`.

---

## 6. Biến môi trường chính

| Biến | Mặc định (Local) | Mặc định (Docker) | Ý nghĩa |
|---|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/dorm_dss` | `jdbc:postgresql://postgres:5432/dorm_dss` | JDBC URL PostgreSQL |
| `DB_USER` | `postgres` | `postgres` | Tài khoản PostgreSQL |
| `DB_PASSWORD` | `admin` | `admin` | Mật khẩu PostgreSQL |
| `POSTGRES_PORT` | `5432` | `5433` | Cổng host ánh xạ cho container Postgres |
| `BE_PORT` / `FE_PORT` | `8080` / `5173` | `8080` / `3000` | Cổng Backend và Frontend |
| `DSS_SOLVER_ENGINE` | `HIGHS` | `HIGHS` | Bộ giải OR-Tools (`HIGHS`, `SCIP`, `CBC`) |
| `DSS_SOLVER_TIME_LIMIT_SECONDS` | `30` | `30` | Giới hạn thời gian giải (giây) |
| `DSS_AUTO_SEED` | `false` | `true` | Tự nạp `MAIN_1200` + 3 phương án mẫu khi DB trống |
