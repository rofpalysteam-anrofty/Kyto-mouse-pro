<div align="center">

# KYTO MOUSE PRO

**Main game HP pakai mouse dan keyboard, seperti di PC.**

[Unduh APK](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest/download/KytoMousePro.apk) · [English](README.md)

</div>

Kyto Mouse Pro mengubah tombol dan mouse kabel menjadi sentuhan di layar: WASD menggerakkan stik virtual, mouse memutar kamera, tombol mouse menembak, tombol keyboard menekan tombol di layar. Kamu atur tata letaknya sekali di atas game, lalu disimpan sebagai profil.

> **Status: versi 0.5.0.** Mesin pemetaannya diuji otomatis dan APK dibangun di GitHub, tetapi **belum dicoba di HP sungguhan oleh pembuatnya**. Kalau ada yang tidak jalan, buka *Diagnosis* di aplikasi, salin teksnya, lalu buat issue.

Ini aplikasi independen dan orisinal. Tidak terkait dan tidak menyalin aplikasi pemeta mouse lain.

## Fitur

- **Sentuh**: tombol / klik mouse / roda mouse → ketuk, tahan atau sakelar
- **Geser**: satu tombol menggeser jari dari A ke B (kedua ujungnya kamu seret di editor)
- **Gulir mouse**: roda mouse menggulir di satu titik (zoom, daftar), bisa dibalik
- **Joystick**: WASD (atau 4 tombol bebas) menggerakkan jari di layar
- **Tampilan FPS**: gerakan mouse memutar kamera (sensitivitas bisa diatur)
- **Lihat bebas**: tahan tombol, jari kedua melihat sekeliling
- **Bidik skill**: tahan tombol, bidik dengan mouse di dalam lingkaran, lepas untuk menembakkan skill
- **Ketuk otomatis**: mengetuk berulang selama tombol ditahan (atau sakelar)
- **Aksi**: satu tombol untuk putar / jeda, lagu berikutnya / sebelumnya, volume, bisu, Beranda, Kembali, aplikasi terbaru
- **Kontrol recoil**: menarik kamera ke bawah (dan ke samping) saat menembak
- **Makro** (`tap`, `swipe`, `down`, `up`, `wait`): mulai saat ditekan, ditahan, diulang, sakelar, dilepas atau keduanya; ada tombol berhenti
- **Mengetik dengan keyboard**: tombol masuk ke game untuk chat; ESC untuk keluar
- **Tombol Home / Match** di menu tombol bulat: **Home** = pointer biasa, **Match** = pointer dihilangkan dan mouse menggeser layar
- **Lobi dan match**: mulai di **lobi** (pointer kecil, klik = ketuk); W A S D atau tombol lobi/match (F2) memulai **match**: pointer hilang, mouse memutar kamera seperti jari di layar, label tombol memudar dan hanya tombol bulat berlogo yang tetap terlihat
- Pointer: tahan tombol untuk memunculkan pointer saat match; gaya panah / titik / silang / cincin / gambarmu sendiri, ukurannya mengikuti layar
- **Landscape otomatis** seperti game booster saat pemetaan berjalan
- **Tombol bulat berlogo di dalam game**: menu samping (profil, keymap, pengaturan, mengetik, musik, pengelola tugas, tombol sistem)
- **Daftar game**: tambahkan gamemu, satu profil untuk tiap game, MAIN menjalankan semuanya
- **Musik**: pemutar Rofpalys melayang di atas game (cover, progres, tombol, pencari lagu); tombol media untuk pemutar lain
- Pengaturan: polling rate mouse tertinggi (125 / 250 / 500 / tanpa batas), titik sentuh, warna indikator, ukuran pointer
- Profil (gandakan, ganti nama, ekspor/impor), tombol jeda, tema Hitam / Merah dan Hitam / Biru

## Metode aktivasi

Android tidak mengizinkan aplikasi biasa membaca mouse atau memalsukan sentuhan. Kyto Mouse Pro menjalankan "server" kecil dengan hak lebih tinggi. Pilih caranya di aplikasi (**Ganti metode**):

| Metode | Butuh | Status |
|---|---|---|
| **Shizuku** | aplikasi Shizuku (gratis), dijalankan setiap habis restart (Debugging nirkabel di Android 11+, tanpa komputer) | ada |
| **Shizuku (Legacy Mode)** | Shizuku; server dijalankan lewat shell Shizuku. Coba kalau mode biasa tidak tersambung | ada |
| **Root** | HP yang di-root | ada |
| **Kabel/Komputer** | komputer dengan `adb`, satu perintah setiap habis restart | ada |
| **Nirkabel** | pairing Debugging nirkabel di dalam aplikasi | **belum tersedia** |

## Pasang

1. Unduh `KytoMousePro.apk` dari [Releases](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest) lalu pasang (Android 8.0 ke atas).
2. Buka aplikasi, tekan **Ganti metode**, selesaikan langkahnya sampai titik hijau.
3. Izinkan **Tampil di atas aplikasi lain**.
4. Colok mouse dan keyboard (adaptor OTG atau hub USB-C).
5. Tambahkan gamemu di tab **Game** lalu tekan **Main** (atau tekan **Mulai** dan buka gamenya sendiri). Ketuk tombol bulat **K** di atas game, pilih **Ubah keymap**, tekan **+ Tambah komponen** dan taruh tombol sesuai posisi di game, tekan **Simpan**.
6. Tekan tombol jeda (`` ` `` bawaannya) untuk mengembalikan mouse ke Android, tekan lagi untuk lanjut.

APK ditandatangani dengan kunci sementara sampai pemilik repo memasang kunci tetap (`tools/make_keystore.py`): untuk memperbarui, hapus versi lama dulu.

## Musik

**Rofpalys sudah ada di dalam app.** Pilih **Rofpalys** di layar awal (atau tekan-tahan ikon app > Rofpalys). Di layar pertamanya masukkan alamat server Rofpalys-mu (HP yang menjalankan `rofpalys web --tunnel`), masuk seperti di app Rofpalys, lalu putar. Notifikasinya sama seperti app Rofpalys (sampul, progres, sebelumnya / putar / berikutnya, juga di layar kunci) dan musik tetap jalan saat kamu keluar. Ia berjalan di proses dan kartu "aplikasi terbaru" sendiri, jadi tidak mengganggu mouse mapping; menggeser kartu itu (atau Kyto) menghentikan musik. Tombol "Buka di app" di halaman web Rofpalys (`rofpalys://connect?...`) juga membukanya. Karena yang tampil adalah Rofpalys dari server **milikmu**, lagu, akun, dan chat tetap di servermu; app ini hanya menyimpan alamat server dan bahasa.

**Pemutar melayang** (Gamespace > Musik, atau tile-nya) hanya mengontrol Rofpalys bawaan: gambarnya adalah cover lagu yang sedang diputar (ketuk untuk membuka lagunya di Rofpalys), ada bilah progres, sebelumnya / putar / berikutnya, volume, dan **tombol cari** yang membuka Rofpalys kecil di atas game - ketik, ketuk lagu, lagu diputar. Tidak butuh akses notifikasi. Ia hidup di proses Rofpalys, jadi menggeser kartu Rofpalys / Kyto juga menutup pemutar melayang.

Menu **K** (dan Mobile PC > Musik) mengirim tombol media seperti yang dikirim headset, jadi lagu yang sedang diputar menjawab: [Rofpalys](https://github.com/rofpalysteam-anrofty/Rofpalys-App) (notifikasi medianya, versi 5.19 ke atas) atau pemutar lain. Tombol seperti F7 - F12 bisa diikat ke putar / jeda, lagu berikutnya / sebelumnya dan volume saat main. Aplikasi tidak bisa menampilkan judul lagu.

## Harap dibaca

- Sebagian game online **mem-banned akun** yang memakai alat mouse dan keyboard. Pakai hanya di game yang membolehkan. Risikonya kamu tanggung sendiri.
- Game yang mendeteksi sentuhan buatan bisa mengabaikannya.
- Tidak semua HP mengizinkan semua metode. *Diagnosis* di aplikasi menunjukkan apa yang berhasil.

## Lisensi

[BSL-1.0](LICENSE) (Boost Software License). Bagian Rofpalys (`RofpalysActivity`, `RofpalysPlayback`, `assets/rofpalys`) berasal dari [Rofpalys App](https://github.com/rofpalysteam-anrofty/Rofpalys-App) milik pembuat yang sama dan ditandai GPL-3.0-or-later di file-nya; APK hasil build yang memuatnya karena itu dibagikan di bawah ketentuan GPL-3.0-or-later secara keseluruhan.
