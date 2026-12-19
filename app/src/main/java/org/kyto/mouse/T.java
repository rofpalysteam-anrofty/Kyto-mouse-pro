// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Text in the language of the phone: English is the text in the code, Bahasa Indonesia is looked up here. */
final class T {
    private static final boolean ID;
    private static final Map<String, String> IDN = new HashMap<String, String>();

    static {
        String l = Locale.getDefault().getLanguage();
        ID = l.equals("in") || l.equals("id");
        IDN.put("Setup", "Persiapan");
        IDN.put("Shizuku is not installed", "Shizuku belum terpasang");
        IDN.put("Shizuku is installed but not running", "Shizuku terpasang tapi belum berjalan");
        IDN.put("Shizuku needs your permission", "Shizuku butuh izinmu");
        IDN.put("Shizuku is ready", "Shizuku siap");
        IDN.put("Open Shizuku", "Buka Shizuku");
        IDN.put("Allow Kyto Mouse Pro in Shizuku", "Izinkan Kyto Mouse Pro di Shizuku");
        IDN.put("Get Shizuku", "Unduh Shizuku");
        IDN.put("Display over other apps: allowed", "Tampil di atas aplikasi lain: diizinkan");
        IDN.put("Display over other apps: not allowed", "Tampil di atas aplikasi lain: belum diizinkan");
        IDN.put("Allow", "Izinkan");
        IDN.put("Notifications: allowed", "Notifikasi: diizinkan");
        IDN.put("Notifications: not allowed", "Notifikasi: belum diizinkan");
        IDN.put("Play", "Main");
        IDN.put("Start", "Mulai");
        IDN.put("Stop", "Berhenti");
        IDN.put("Pause", "Jeda");
        IDN.put("Resume", "Lanjut");
        IDN.put("Edit layout (opens in 5 s)", "Ubah tata letak (terbuka 5 dtk)");
        IDN.put("Open your game now. The editor appears over it in 5 seconds.", "Buka gamemu sekarang. Editor muncul di atasnya dalam 5 detik.");
        IDN.put("Test touch", "Tes sentuhan");
        IDN.put("Diagnostics", "Diagnosis");
        IDN.put("Close", "Tutup");
        IDN.put("Copy", "Salin");
        IDN.put("Status: off", "Status: mati");
        IDN.put("Status: mapping (game mode)", "Status: memetakan (mode game)");
        IDN.put("Status: pointer mode", "Status: mode pointer");
        IDN.put("Status: paused", "Status: dijeda");
        IDN.put("Profile", "Profil");
        IDN.put("New", "Baru");
        IDN.put("Duplicate", "Gandakan");
        IDN.put("Rename", "Ganti nama");
        IDN.put("Delete", "Hapus");
        IDN.put("Export", "Ekspor");
        IDN.put("Import", "Impor");
        IDN.put("Name", "Nama");
        IDN.put("Profile copied to the clipboard", "Profil disalin ke papan klip");
        IDN.put("Paste a profile here", "Tempel profil di sini");
        IDN.put("That is not a profile", "Itu bukan profil");
        IDN.put("Cancel", "Batal");
        IDN.put("OK", "OK");
        IDN.put("Mouse", "Mouse");
        IDN.put("Look sensitivity X", "Sensitivitas kamera X");
        IDN.put("Look sensitivity Y", "Sensitivitas kamera Y");
        IDN.put("Lift the look finger after (ms)", "Angkat jari kamera setelah (ms)");
        IDN.put("Pointer speed", "Kecepatan pointer");
        IDN.put("Tap length (ms)", "Lama ketukan (ms)");
        IDN.put("Keys", "Tombol");
        IDN.put("Pause key", "Tombol jeda");
        IDN.put("Pointer key", "Tombol pointer");
        IDN.put("Pointer key works as", "Tombol pointer bekerja sebagai");
        IDN.put("hold", "tahan");
        IDN.put("toggle", "sakelar");
        IDN.put("Pointer", "Pointer");
        IDN.put("Style", "Gaya");
        IDN.put("Colour", "Warna");
        IDN.put("Size", "Ukuran");
        IDN.put("Opacity", "Kejelasan");
        IDN.put("arrow", "panah");
        IDN.put("dot", "titik");
        IDN.put("cross", "silang");
        IDN.put("ring", "cincin");
        IDN.put("White", "Putih");
        IDN.put("Green", "Hijau");
        IDN.put("Red", "Merah");
        IDN.put("Blue", "Biru");
        IDN.put("Yellow", "Kuning");
        IDN.put("Pink", "Merah muda");
        IDN.put("Cyan", "Sian");
        IDN.put("Other", "Lainnya");
        IDN.put("Show the layout on the game", "Tampilkan tata letak di atas game");
        IDN.put("Take the mouse away from Android while mapping", "Ambil mouse dari Android saat memetakan");
        IDN.put("Take the keyboard away from Android while mapping", "Ambil keyboard dari Android saat memetakan");
        IDN.put("Macros", "Makro");
        IDN.put("Add macro", "Tambah makro");
        IDN.put("Key", "Tombol");
        IDN.put("Runs", "Berjalan");
        IDN.put("press", "sekali");
        IDN.put("Script", "Skrip");
        IDN.put("Help", "Bantuan");
        IDN.put("Layout editor", "Editor tata letak");
        IDN.put("Press the key for UP", "Tekan tombol untuk ATAS");
        IDN.put("Press the key for LEFT", "Tekan tombol untuk KIRI");
        IDN.put("Press the key for DOWN", "Tekan tombol untuk BAWAH");
        IDN.put("Press the key for RIGHT", "Tekan tombol untuk KANAN");
        IDN.put("Press a key or a mouse button", "Tekan tombol atau tombol mouse");
        IDN.put("Select a button first", "Pilih tombol dulu");
        IDN.put("The look area uses the mouse movement", "Area kamera memakai gerakan mouse");
        IDN.put("There is only one look area", "Hanya boleh satu area kamera");
        IDN.put("Shizuku is not ready: keys cannot be learned", "Shizuku belum siap: tombol tidak bisa dipelajari");
        IDN.put("Layout saved", "Tata letak disimpan");
        IDN.put("Allow \"Display over other apps\" first", "Izinkan \"Tampil di atas aplikasi lain\" dulu");
        IDN.put("Shizuku is not ready", "Shizuku belum siap");
        IDN.put("Connecting to Shizuku ...", "Menyambung ke Shizuku ...");
        IDN.put("Could not connect to Shizuku", "Tidak bisa tersambung ke Shizuku");
        IDN.put("Mapping is on. Press ` to pause.", "Pemetaan aktif. Tekan ` untuk jeda.");
        IDN.put("Mapping paused", "Pemetaan dijeda");
        IDN.put("Mapping is off", "Pemetaan mati");
        IDN.put("1. Install Shizuku.\n2. Open Shizuku and start it. Android 11 or newer: turn on Wireless debugging in Developer options and follow the steps inside Shizuku. Older Android: use a computer and the command that Shizuku shows.\n3. Come back here and press Allow in Shizuku.\n4. Plug in your mouse and keyboard, then press Start.", "1. Pasang Shizuku.\n2. Buka Shizuku dan jalankan. Android 11 ke atas: nyalakan Debugging nirkabel di Opsi pengembang lalu ikuti langkah di dalam Shizuku. Android lama: pakai komputer dan perintah yang ditampilkan Shizuku.\n3. Kembali ke sini dan tekan Izinkan di Shizuku.\n4. Colok mouse dan keyboard, lalu tekan Mulai.");
        IDN.put("1. Turn on Developer options (Settings > About phone > tap Build number 7 times) and turn on USB debugging.\n2. Connect the phone to your computer with the cable and allow USB debugging on the phone.\n3. On the computer open a terminal where adb is installed and run this command:", "1. Nyalakan Opsi pengembang (Pengaturan > Tentang ponsel > ketuk Nomor build 7 kali) lalu nyalakan Debugging USB.\n2. Sambungkan ponsel ke komputer dengan kabel dan izinkan debugging USB di ponsel.\n3. Di komputer buka terminal yang sudah ada adb-nya dan jalankan perintah ini:");
        IDN.put("4. When it says the server started, unplug the cable and plug in your mouse and keyboard (OTG). Then press Check connection and Start.\nAfter you restart the phone, do steps 2 and 3 again.", "4. Kalau muncul tulisan server dimulai, cabut kabel lalu colok mouse dan keyboard (OTG). Lalu tekan Cek koneksi dan Mulai.\nSetelah ponsel di-restart, ulangi langkah 2 dan 3.");
        IDN.put("Activation", "Aktivasi");
        IDN.put("Activation method", "Metode aktivasi");
        IDN.put("An independent app. Not affiliated with any other mouse-mapping app.", "Aplikasi independen. Tidak berafiliasi dengan aplikasi pemeta mouse lain mana pun.");
        IDN.put("Black / Blue", "Hitam / Biru");
        IDN.put("Black / Red", "Hitam / Merah");
        IDN.put("Button", "Tombol");
        IDN.put("Button mode", "Mode tombol");
        IDN.put("CONNECTED", "TERHUBUNG");
        IDN.put("Cable / Computer activation", "Aktivasi Kabel/Komputer");
        IDN.put("Change method", "Ganti metode");
        IDN.put("Check connection", "Cek koneksi");
        IDN.put("Choose from list", "Pilih dari daftar");
        IDN.put("Choose how Kyto Mouse Pro gets the rights to read the mouse and keyboard and to touch the screen. You can change it later in Settings > Activation method.", "Pilih cara Kyto Mouse Pro mendapat hak untuk membaca mouse dan keyboard serta menyentuh layar. Bisa diubah nanti di Pengaturan > Metode aktivasi.");
        IDN.put("Connected", "Terhubung");
        IDN.put("Connecting ...", "Menyambung ...");
        IDN.put("Copied", "Disalin");
        IDN.put("Could not start", "Tidak bisa mulai");
        IDN.put("Drag the buttons to where they are in your game. Tap one to select it.", "Seret tombol ke posisinya di gamemu. Ketuk satu untuk memilihnya.");
        IDN.put("Drag to move", "Seret untuk memindah");
        IDN.put("Edit", "Ubah");
        IDN.put("Edit layout", "Ubah tata letak");
        IDN.put("Exit", "Keluar");
        IDN.put("Keep at least one profile", "Sisakan minimal satu profil");
        IDN.put("Legacy mode starts the server through the Shizuku shell instead of Shizuku's user service. Use it if the normal Shizuku mode does not connect on your phone.", "Mode legacy menjalankan server lewat shell Shizuku, bukan lewat user service Shizuku. Pakai kalau mode Shizuku biasa tidak tersambung di ponselmu.");
        IDN.put("Needs a one-time step from a computer", "Butuh satu langkah sekali dari komputer");
        IDN.put("Needs a rooted phone (Magisk, KernelSU ...). Press Start server: your root manager asks once. The server keeps running until you stop it or restart the phone.", "Butuh ponsel yang di-root (Magisk, KernelSU ...). Tekan Mulai server: aplikasi root akan bertanya sekali. Server terus berjalan sampai kamu hentikan atau ponsel di-restart.");
        IDN.put("No server found. Start it first.", "Server tidak ditemukan. Jalankan dulu.");
        IDN.put("Not available in this version", "Belum tersedia di versi ini");
        IDN.put("OFFLINE", "TERPUTUS");
        IDN.put("Options", "Opsi");
        IDN.put("Other method", "Metode lain");
        IDN.put("Permissions", "Izin");
        IDN.put("Play mobile games with a mouse and keyboard, like on a PC.", "Main game HP pakai mouse dan keyboard, seperti di PC.");
        IDN.put("Press Start first", "Tekan Mulai dulu");
        IDN.put("Press the button. The counter must go up by one although you do not touch the pad.", "Tekan tombol. Angka harus naik satu walau kamu tidak menyentuh kotaknya.");
        IDN.put("Press the key or the mouse button now ...", "Tekan tombol keyboard atau mouse sekarang ...");
        IDN.put("Root activation", "Aktivasi Root");
        IDN.put("Root permission is asked when you press Start", "Izin root ditanya saat kamu menekan Mulai");
        IDN.put("Root was refused or is not available", "Root ditolak atau tidak tersedia");
        IDN.put("Save", "Simpan");
        IDN.put("Send test tap", "Kirim ketukan tes");
        IDN.put("Setup steps", "Langkah persiapan");
        IDN.put("Start server", "Mulai server");
        IDN.put("Stop server", "Hentikan server");
        IDN.put("The connection to the server was lost", "Koneksi ke server terputus");
        IDN.put("The server did not come up. See Diagnostics.", "Server tidak jalan. Lihat Diagnosis.");
        IDN.put("The server is not ready: keys cannot be learned", "Server belum siap: tombol tidak bisa dipelajari");
        IDN.put("The server is not running.", "Server belum berjalan.");
        IDN.put("The server is not running. Start it from a computer first (see the steps).", "Server belum berjalan. Jalankan dulu dari komputer (lihat langkahnya).");
        IDN.put("The server is not running: choose from the list.", "Server belum berjalan: pilih dari daftar.");
        IDN.put("Theme", "Tema");
        IDN.put("There are changes. Press Exit again to throw them away.", "Ada perubahan. Tekan Keluar sekali lagi untuk membuangnya.");
        IDN.put("There is only one move stick", "Hanya boleh satu stik gerak");
        IDN.put("This method needs ADB pairing inside the app, which is not in this version. Use Shizuku instead: with Wireless debugging (Android 11 or newer) it also starts without a computer.", "Metode ini butuh pairing ADB di dalam aplikasi, yang belum ada di versi ini. Pakai Shizuku saja: dengan Debugging nirkabel (Android 11 ke atas) Shizuku juga bisa dijalankan tanpa komputer.");
        IDN.put("Use Shizuku", "Pakai Shizuku");
        IDN.put("Wireless activation", "Aktivasi nirkabel");
    }

    private T() {
    }

    static String help() {
        return ID ? "Cara pakai\n1. Pilih metode aktivasi dan selesaikan langkahnya (titik jadi hijau).\n2. Colok mouse dan keyboard dengan adaptor OTG.\n3. Tekan Mulai, lalu buka gamemu. Tarik notifikasi ke bawah dan tekan Ubah tata letak untuk menaruh tombol sesuai posisi di gamemu.\n4. Tekan tombol jeda (` bawaannya) untuk mengembalikan mouse dan keyboard ke Android, tekan lagi untuk lanjut. Tahan tombol pointer (Alt kiri) untuk memunculkan pointer dan mengklik layar.\n\nPerlu diketahui\n- Kalau mouse masih menggerakkan pointer Android saat memetakan, berarti pengambilalihan mouse tidak berhasil di ponselmu (lihat Diagnosis, baris grab).\n- Sebagian game online mem-banned akun yang memakai alat mouse dan keyboard. Pakai hanya di game yang membolehkan. Risikonya kamu tanggung sendiri.\n- Kalau ada yang tidak berfungsi, buka Diagnosis, salin teksnya dan kirim ke pembuat." : "How to use\n1. Choose an activation method and finish its steps (the dot turns green).\n2. Plug in your mouse and keyboard with an OTG adapter.\n3. Press Start, then open your game. Pull down the notification and press Edit layout to put the buttons where they are in your game.\n4. Press the pause key (` by default) to give the mouse and keyboard back to Android, press it again to continue. Hold the pointer key (Left Alt) to get a pointer and click on the screen.\n\nGood to know\n- If the mouse also moves a pointer in Android while mapping, taking the mouse away from Android did not work on your phone (see Diagnostics, line grab).\n- Some online games ban accounts that use mouse and keyboard tools. Use this only where it is allowed. The risk is yours.\n- If something does nothing, open Diagnostics, copy the text and send it to the developer.";
    }

    static String s(String en) {
        if (!ID) return en;
        String t = IDN.get(en);
        return t != null ? t : en;
    }
}
