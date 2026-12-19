<div align="center">

# KYTO MOUSE PRO 3

**Main game HP pakai mouse dan keyboard, seperti di PC.**

[Unduh APK](https://github.com/rofpalysteam-anrofty/Kyto-mouse-pro/releases/latest/download/KytoMousePro.apk) · [English](README.md)

</div>

Kyto Mouse Pro 3 mengubah tombol dan mouse kabel menjadi sentuhan di layar: WASD menggerakkan stik virtual, mouse memutar kamera, tombol mouse menembak, tombol keyboard menekan tombol di layar. Kamu atur tata letaknya sekali di atas game, lalu disimpan sebagai profil.

> **Status: versi 0.2.0, rilis kedua.** Mesin pemetaannya diuji otomatis dan APK dibangun di GitHub, tetapi **belum dicoba di HP sungguhan oleh pembuatnya**. Kalau ada yang tidak jalan, buka *Diagnosis* di aplikasi, salin teksnya, lalu buat issue.

Ini aplikasi independen dan orisinal. Tidak terkait dan tidak menyalin aplikasi pemeta mouse lain.

## Tampilan Kyto Mouse Pro 3

<div align="center">

![Logo Kyto Mouse Pro 3](assets/kyto-mouse-pro-3.svg)

![Pratinjau keymapping animasi](assets/keymap-preview.svg)

![Pratinjau macro animasi](assets/macro-preview.svg)

![Pratinjau mouse animasi](assets/mouse-preview.svg)

</div>

## Fitur

- Stik gerak (WASD atau 4 tombol bebas), area kamera (gerakan mouse), tombol ketuk (tahan / ketuk / sakelar)
- Tombol mouse (kiri, kanan, tengah, samping) dan roda mouse sebagai tombol
- Mode pointer: tahan sebuah tombol untuk memunculkan pointer, klik dan seret di layar
- Gaya pointer: panah / titik / silang / cincin, warna, ukuran, kejelasan
- Makro (`tap`, `swipe`, `down`, `up`, `wait`), profil (gandakan, ganti nama, ekspor/impor)
- Tombol jeda: mengembalikan mouse dan keyboard ke Android
- Tema gaming Indigo / Violet
- Game Library: pilih, simpan, jalankan, dan hapus game yang terpasang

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
5. Tekan **Mulai**, buka game, tarik notifikasi ke bawah, tekan **Ubah tata letak**. Taruh tombol sesuai posisi di game, tekan **Simpan**.
6. Tekan tombol jeda (`` ` `` bawaannya) untuk mengembalikan mouse ke Android, tekan lagi untuk lanjut.

APK ditandatangani dengan kunci sementara sampai pemilik repo memasang kunci tetap (`tools/make_keystore.py`): untuk memperbarui, hapus versi lama dulu.

## Harap dibaca

- Sebagian game online **mem-banned akun** yang memakai alat mouse dan keyboard. Pakai hanya di game yang membolehkan. Risikonya kamu tanggung sendiri.
- Game yang mendeteksi sentuhan buatan bisa mengabaikannya.
- Tidak semua HP mengizinkan semua metode. *Diagnosis* di aplikasi menunjukkan apa yang berhasil.

## Rilis 0.2.0

Rilis publik kedua. Memperkenalkan identitas visual Kyto Mouse Pro 3, tema indigo/violet, dan Game Library lokal untuk memilih serta menjalankan game yang sudah terpasang. Mesin keymapping dan metode aktivasi yang sudah ada tetap dipertahankan.

## Lisensi

[BSL-1.0](LICENSE) (Boost Software License).
