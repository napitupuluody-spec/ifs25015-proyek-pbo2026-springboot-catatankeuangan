# Catatan Keuangan Kos Putri — Proyek Akhir PBO 2026

Aplikasi web untuk mengelola **keuangan kos-kosan putri**: kamar, penghuni, pembayaran sewa bulanan, pemasukan dan pengeluaran,
hutang & piutang, laporan tahunan, **skor kesehatan keuangan**, dan **Generate AI** (catatan bebas → transaksi).
Dibangun dengan Clean Architecture (Java 25 · Spring Boot 4.1.2 · Vaadin 25.3.4 · JDBC PostgreSQL).

| Item | Nilai |
|---|---|
| Username | `ifs25015` |
| Domain | `catatankeuangan` (versi kos putri) |
| Nama proyek / repository / Sonar key | `ifs25015-proyek-pbo2026-springboot-catatankeuangan` |
| Package | `org.delcom.ifs25015springbootcatatankeuangan` |
| Database | `proyek_pbo2026_catatankeuangan` |
| Branch | `main` |

## 1. Alur utama sistem
1. Pemilik kos mendaftar dan login, lalu menambah **Kamar** (nama, tarif sewa per bulan).
2. Mendaftarkan **Penghuni** ke kamar kosong (nama, telepon, tanggal masuk). Satu kamar hanya boleh satu penghuni aktif.
3. Tiap bulan, klik **Catat Sewa** pada penghuni. Sistem menyimpan pembayaran **dan otomatis membuat transaksi pemasukan**.
4. Biaya operasional (listrik, air, kebersihan, dan lain-lain) dicatat sebagai **pengeluaran** di menu Keuangan. Pengeluaran tidak boleh melebihi saldo.
5. **Dashboard** merangkum kamar terisi/kosong, pemasukan dan pengeluaran bulan ini, grafik setahun, dan daftar penghuni yang **belum bayar** bulan ini.
6. **Laporan** menampilkan pemasukan, pengeluaran, dan selisih per bulan untuk tahun yang dipilih.
7. Penghuni pindah: klik **Keluar**, kamar kembali kosong dan riwayat pembayarannya tetap tersimpan.

## 2. Fitur

| Menu | Rute | Keterangan |
|---|---|---|
| Dashboard | `/` | 4 kartu (kamar terisi, kamar kosong, pemasukan, pengeluaran bulan ini), grafik batang setahun, 4 ringkasan tahunan dengan perubahan dari tahun lalu, daftar belum bayar |
| Kamar | `/rooms` | CRUD kamar, nama unik per pemilik, status terisi/kosong, kamar yang pernah dihuni tidak bisa dihapus |
| Penghuni | `/tenants` | Daftar penghuni, masuk, ubah, keluar, hapus (bila belum ada riwayat sewa), catat sewa, riwayat pembayaran |
| Keuangan | `/finance` | Transaksi pemasukan/pengeluaran, bukti gambar (zoom), cari/filter/urut, Generate AI, Reset Data |
| Hutang & Piutang | `/debts` | Catatan hutang/piutang, status jatuh tempo, **Lunasi** otomatis membuat transaksi |
| Laporan | `/reports` | Laporan bulanan per tahun dengan total |
| Kesehatan Keuangan | `/health` | Skor 0-100, estimasi uang bertahan (hari), saran otomatis |
| Profil Saya | `/profile` | Nama, password baru (≥ 8), foto |
| Admin | `/users`, `/user-transactions` | Daftar pengguna dan transaksi pengguna lain (hanya baca) |
| Masuk / Daftar | `/login`, `/register` | Sesi bertahan setelah refresh; sudah login → `/` |

Seed data contoh (database kosong): 7 kamar, 5 penghuni (1 sudah keluar), 6 bulan pembayaran sewa dan biaya operasional,
3 catatan hutang/piutang, satu penghuni belum bayar bulan ini. Matikan dengan `SEED_SAMPLE_DATA=false`.

Edisi konsol (menu teks, tanpa database) tetap ada dan lolos 20 test case `TC-01 … TC-20`: `run-console.bat`.

## 3. Aturan bisnis
* Saldo tidak boleh negatif: `Saldo tidak cukup (tersisa Rp …)` (transaksi baru, ubah transaksi, dan pelunasan hutang).
* Satu kamar = satu penghuni aktif. Penghuni keluar membuat kamar kosong lagi.
* Sewa satu penghuni untuk satu bulan hanya bisa dibayar sekali. Periode tidak boleh sebelum bulan masuk atau setelah bulan keluar.
* Pembayaran sewa membuat pemasukan `Sewa <kamar> - <penghuni> (MM/yyyy)`.
* Skor kesehatan (30 hari terakhir): rasio tabungan 40% + estimasi bertahan 40% + beban hutang 20%. ≥ 70 Sehat, 40-69 Waspada, < 40 Bahaya.
* Password minimal 8 karakter, disimpan dengan PBKDF2-HMAC-SHA256 + salt acak + 210.000 iterasi (bukan SHA-256).

## 4. Arsitektur (Dependency Rule)
```
framework (Vaadin view, AuthSession, console) ─┐
adapter (JDBC repo, AI HTTP, presenter, file)  ─┼─►  usecase  ─►  domain (entity, port, exception)
config/AppConfig (composition root @Bean)      ─┘
```
`domain` tidak mengimpor Spring/Vaadin/JDBC/HTTP.

| Layer | Isi |
|---|---|
| `domain.entity` | `Transaction`, `User`, `Debt`, `Room`, `Tenant`, `RentPayment`, `DashboardSummary`, `FinancialHealth`, dan record/enum pendukung |
| `domain.repository` | Port `IRepository` + `ITransactionRepository`, `IDebtRepository`, `IRoomRepository`, `ITenantRepository`, `IRentPaymentRepository`, `IUserRepository`, `IFinanceAiService` |
| `usecase` | `AuthUseCase`, `UserUseCase`, `FinanceUseCase`, `DebtUseCase`, `RoomUseCase`, `TenantUseCase`, `RentUseCase`, `DashboardUseCase`, `FinancialHealthUseCase`, `FinanceAiUseCase`, `SampleDataSeeder` |
| `adapter` | `Jdbc*Repository` (6), repo in-memory (tes), `FileTransactionRepository` (konsol), `OpenAiFinanceService`, `FinancePresenter`, `DebtPresenter`, `KosPresenter`, `FileStorage` |
| `framework` | View: Dashboard, Room, Tenant, Finance, Debt, Report, Health, Profile, Users, UserTransactions, Login, Register; `AuthSession`; konsol |

Grafik dashboard dibuat dari elemen HTML/CSS biasa (`KosBarChart`); perhitungan skalanya ada di `KosPresenter` sehingga teruji.

## 5. Skema database (JDBC, tanpa ORM; dibuat idempoten oleh `SchemaInitializer`)
* `users`, `transactions`
* `debts` (hutang/piutang)
* `rooms` (user_id, name unik per user, monthly_rate, note)
* `tenants` (user_id, full_name, phone, room_id → rooms, move_in_date, move_out_date)
* `rent_payments` (user_id, tenant_id → tenants, period, amount, paid_at, transaction_id; unik per tenant dan bulan)

## 6. Menjalankan lokal
```
# 1) Buat database kosong:  CREATE DATABASE proyek_pbo2026_catatankeuangan;
# 2) Salin .env.example menjadi .env lalu isi DB_PASSWORD (dan OPENAI_* bila ingin Generate AI)
.\mvnw.cmd clean verify          # JUnit + JaCoCo 100%
.\mvnw.cmd spring-boot:run       # http://localhost:8080  (admin / admin dari ROOT_*)
```
Jika database sudah berisi data dari versi sebelumnya, hapus dan buat ulang database agar seed kos terisi.

## 7. Testing & coverage
JUnit 5 + JaCoCo (INSTRUCTION, BRANCH, LINE, METHOD, CLASS = 100%); `framework/view` dan `framework/auth` dikecualikan.
Use case diuji dengan repository in-memory, repository JDBC dengan H2 (mode PostgreSQL), adapter AI dengan stub,
dan `ConsoleTestCasesTest` memutar ulang 20 test case.

## 8. CI/CD, Sonar, Deploy
`Jenkinsfile` 8 stage (Checkout → Build & Test `-Pproduction` → Trivy → SonarQube → Quality Gate → Package → Publish → Deploy).
Deploy Delcom: isi tab `.env` website dengan `DB_*`, `ROOT_*`, `OPENAI_*`, `APP_PORT`. Jangan commit `.env`, `OPENAI_KEY`, `DB_PASSWORD`, token.

## 9. Pertanggungjawaban penggunaan AI
Isi dengan jujur: nama + versi alat AI, bagian yang dibantu, contoh prompt, bagian yang dikerjakan mandiri, dan cara verifikasi
(`clean verify`, review kode, coverage, SonarQube, uji manual).
