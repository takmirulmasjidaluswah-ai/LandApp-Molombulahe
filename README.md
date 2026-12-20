# SID Desa: Aplikasi Android (APK) lewat GitHub

Cukup **upload file, atur satu berkas, lalu build**. Tidak perlu Android Studio.

## Langkah (sekitar 10 menit)
1. Buat repository baru di GitHub dan pilih **Public** (wajib agar info update dan unduhan APK berfungsi).
2. **Upload seluruh isi folder ini** (termasuk folder `.github`).
   Jika `.github` tidak ikut terunggah: *Add file > Create new file*, ketik nama `.github/workflows/build-apk.yml`, lalu tempel isi file tersebut.
3. Buka `app-config/config.json` dan isi:
   - `exec_url`: link Web App Anda (berakhiran `/exec`). **Wajib.**
   - `app_name`, `package_id` (contoh `id.desa.mutiara`), `theme_color`, `icon_background`.
   - Logo: ganti `app-config/logo.png` (PNG persegi, latar transparan, minimal 512x512).
4. Buka tab **Actions**. Build berjalan otomatis setelah upload (atau pilih *Build APK > Run workflow*). Tunggu sekitar 5-8 menit sampai ada centang hijau.
5. Buka **Releases**, unduh `SID-x.x.x.apk`, lalu pasang di HP (izinkan "Pasang dari sumber tidak dikenal").

## Memperbarui aplikasi
Ubah config/logo atau tekan *Run workflow*. Rilis baru terbit otomatis. Di aplikasi muncul info update di bagian bawah, dan mengetuk teks Versi langsung mengunduh APK terbaru.
**Jangan hapus folder `keystore/`**: itu kunci penanda tangan. Tanpa kunci yang sama, APK baru tidak bisa dipasang menimpa yang lama.

## Setelah APK jadi
Tempel `apps-script/Code.gs` dan `apps-script/Index.html` (v1.16.1) ke proyek Apps Script, lalu *Deploy > Manage deployments > Edit > New version*. Ini diperlukan untuk notifikasi dan info update. Akses Web App harus **Anyone**.

## Yang dilakukan aplikasi
- **Tanpa spanduk Google**: /exec dimuat di dalam bingkai (iframe), seperti saat disematkan di Google Sites. Semua tautan /exec lain di dalam aplikasi dibuka dengan cara yang sama.
- **Notifikasi**: HP memeriksa pesan baru tiap sekitar 15 menit (batas Android) dan menampilkannya melayang. Jenis pesan diatur admin di panel Admin; setiap pengguna bisa mematikannya di menu roda gigi > Notifikasi.
- **Ikon**: lebar logo 50% dari kanvas ikon (atur lewat `icon_logo_persen` di config.json, 30 sampai 70). Pengaman otomatis memperkecil logo bila ada bagian lambang yang keluar dari zona aman ikon, sehingga tidak terpotong di bentuk ikon apa pun.

## Info update tidak muncul?
- Aplikasi membaca versi terbaru dari `latest.json` di GitHub Pages (tanpa batas permintaan), lalu cadangannya dari API GitHub. Aktifkan Pages sekali: Settings > Pages > Source: GitHub Actions, lalu jalankan build.
- Isian `github_repo` di sheet Config harus berbentuk `pemilik/nama-repo`. Isian keliru (mis. `true`) diabaikan. APK memakai repo bawaannya sendiri, dan website bisa menurunkan repo dari `web_url` (alamat Pages).
- Jika pengecekan gagal, bagian bawah aplikasi menampilkan pesan penyebabnya dan bisa diketuk untuk mencoba lagi. Tombol **Uji pengecekan versi** di Admin menampilkan sumber dan hasil.

## Layar pembuka (launcher)
Saat dibuka, aplikasi menampilkan logo beranimasi (membal, cincin riak, busur berputar, kilau) sehingga tidak ada layar kosong selama data dimuat. Di APK ada layar pembuka native yang memudar mulus ke layar pembuka web. Bisa dimatikan lewat `splash_aktif` = `false` di sheet Config.

## Warna launcher, menu bawah, dan peringatan update
- **Warna layar pembuka** mengikuti tema aplikasi (pilihan pengguna, lalu tema bawaan di sheet Config `tema`). APK mengingat warna tema terakhir untuk status bar dan layar pembuka pada pembukaan berikutnya; untuk pembukaan pertama, samakan `theme_color` di config.json dengan tema bawaan.
- **Menu navigasi bawah** hanya tampil di perangkat mobile (layar sentuh) dan selalu di APK. Di desktop, Tema dan Panel admin tetap ada di menu roda gigi.
- **Peringatan update**: bila APK terpasang lebih lama dari rilis terbaru, teks berjalan dan notifikasi melayang menampilkan "Segera Update Aplikasinya, versi terinstall saat ini ..., versi terbaru ...". Notifikasi muncul sekali untuk setiap versi baru, dan mengetuknya membuka unduhan APK. Diatur oleh `info_versi` dan `notif_versi` di sheet Config.
- **Website**: bagian bawah menampilkan "Unduh aplikasi Android (vX)" beserta baris "sumber: pemilik/repo · nama-file.apk".

## Kamera dan galeri (aplikasi Absensi dan Kinerja)
- Tombol unggah foto kini menawarkan **kamera atau galeri**. Bila halaman meminta langsung kamera (atribut `capture`, seperti selfie absensi), kamera **depan** terbuka langsung.
- Izin Kamera dan Lokasi diminta saat pertama dipakai. Jika izin Kamera ditolak, pilihan galeri tetap bisa dipakai.
- Jika selfie Anda memakai tombol unggah biasa (tanpa `capture`) tetapi kamera depan diinginkan, isi `kamera_depan_url` di `app-config/config.json` dengan potongan alamat aplikasi Absensi, misalnya `["AKfycbxxxxxxxx"]` (bagian ID pada link /exec-nya).

## Alamat tanpa spanduk untuk peramban (GitHub Pages)
Build juga membuat halaman pembungkus yang membuka /exec di dalam bingkai, sehingga **di peramban pun spanduk Google tidak tampil**.
1. Sekali saja: di GitHub buka **Settings > Pages > Source: GitHub Actions**.
2. Jalankan *Build APK > Run workflow* (atau upload ulang). Alamatnya: `https://NAMAANDA.github.io/NAMAREPO/` (tertera juga di ringkasan build).
3. Di aplikasi: **Admin > Pengaturan aplikasi**, isi *Alamat halaman tanpa spanduk*. Sejak itu tautan /exec lain di dalam aplikasi dibuka lewat halaman ini, dan muncul tautan "Buka tanpa spanduk Google" di bagian bawah.
4. Bagikan alamat Pages itu kepada warga, bukan alamat /exec mentah. Di HP, pilih menu peramban *Tambahkan ke layar utama* agar tampil seperti aplikasi.

Jika Pages belum diaktifkan, langkah ini gagal sendiri tanpa memengaruhi pembuatan APK.

## Pengaturan info update & unduhan APK (sheet Config)
Kunci berikut muncul otomatis di sheet **Config** (dengan kolom Keterangan) setelah admin login, atau bisa diatur di **Admin > Pengaturan aplikasi**:
- `github_repo`: repo berisi rilis APK, format `pemilik/nama-repo`. Kosong = memakai repo bawaan APK.
- `apk_cek_update`: `true`/`false`, menampilkan info update dan tautan unduh di bagian bawah aplikasi.
- `apk_url` dan `apk_versi`: opsional, menimpa tautan dan versi dari GitHub (mis. jika repo Private).
- `info_versi`: `true`/`false`, menambahkan kode versi (`Server v... • APK v...`) ke teks berjalan, tanpa kalimat penjelasan.
- `notif_versi`: `true`/`false`, mengirim kode versi yang sama sebagai notifikasi melayang bila ada versi baru.
- Isian `apk_url` dan `apk_versi` yang tidak valid (mis. `true`) diabaikan dan dibersihkan otomatis. Versi harus berbentuk `v1.0.12`, tautan harus diawali `https://`.
- Tombol **Uji pengecekan versi** menampilkan sumber, versi terbaru, dan tautan unduhan yang akan dipakai.

## Jika build gagal
Buka Actions > build yang gagal > klik langkah bertanda merah, lalu salin pesannya. Kesalahan konfigurasi (mis. `exec_url` belum diisi) ditampilkan dengan jelas di langkah *Siapkan konfigurasi*.
