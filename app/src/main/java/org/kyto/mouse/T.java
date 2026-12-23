// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * Text in the language the person chose (English until another is picked): English is the text in the code, Bahasa Indonesia is looked up
 * below, Chinese / Japanese / Korean / German come from assets/lang/xx.tsv (one line per text: English, a tab, the translation; \n = new line).
 * A text that has no translation shows in English.
 */
final class T {
    /** Code and the name of the language written in that language. */
    static final String[][] LANGS = {
            {"en", "English"}, {"id", "Bahasa Indonesia"}, {"zh", "\u4E2D\u6587"}, {"ja", "\u65E5\u672C\u8A9E"}, {"ko", "\uD55C\uAD6D\uC5B4"}, {"de", "Deutsch"}};

    private static volatile String lang = "en";
    private static volatile Map<String, String> other = new HashMap<String, String>();
    private static final Map<String, String> IDN = new HashMap<String, String>();

    static {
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
        IDN.put("A key for music, volume, Home or Back", "Satu tombol untuk musik, volume, Beranda atau Kembali");
        IDN.put("A key runs a series of touches", "Satu tombol menjalankan rangkaian sentuhan");
        IDN.put("A key slides a finger from one spot to another", "Satu tombol menggeser jari dari satu titik ke titik lain");
        IDN.put("A key touches a spot on the screen", "Satu tombol menyentuh satu titik di layar");
        IDN.put("Action", "Aksi");
        IDN.put("Add a key", "Tambah tombol");
        IDN.put("Add component", "Tambah komponen");
        IDN.put("Add game", "Tambah game");
        IDN.put("Add the usual keys (F7 - F12)", "Tambah tombol umum (F7 - F12)");
        IDN.put("Add your games here. PLAY starts the mapping with the game's profile and opens the game.", "Tambahkan gamemu di sini. MAIN menjalankan pemetaan dengan profil game itu lalu membuka gamenya.");
        IDN.put("Add your games in the app first (Game tab).", "Tambahkan gamemu di aplikasi dulu (tab Game).");
        IDN.put("Added", "Ditambahkan");
        IDN.put("Auto tap", "Ketuk otomatis");
        IDN.put("Back", "Kembali");
        IDN.put("Basic settings", "Pengaturan dasar");
        IDN.put("Choose a picture first: Settings > Pointer", "Pilih gambar dulu: Pengaturan > Pointer");
        IDN.put("Choose a picture for the pointer", "Pilih gambar untuk pointer");
        IDN.put("Choose music app", "Pilih aplikasi musik");
        IDN.put("Components", "Komponen");
        IDN.put("Components: tap, swipe, mouse wheel, joystick, FPS view, free look, skill aim, auto tap, action (music, Home, Back), recoil control, macro.", "Komponen: sentuh, geser, gulir mouse, joystick, tampilan FPS, lihat bebas, bidik skill, ketuk otomatis, aksi (musik, Beranda, Kembali), kontrol recoil, makro.");
        IDN.put("Controls the song that is playing now. It works with Rofpalys and with any player that shows a media notification.", "Mengontrol lagu yang sedang diputar. Bisa dengan Rofpalys dan pemutar apa pun yang punya notifikasi media.");
        IDN.put("Down", "Bawah");
        IDN.put("Drag the circle to where the swipe starts and the small ring to where it ends.", "Seret lingkaran ke tempat geseran dimulai dan cincin kecil ke tempat geseran berakhir.");
        IDN.put("Edit keymap", "Ubah keymap");
        IDN.put("Every", "Tiap");
        IDN.put("F7 previous, F8 play / pause, F9 next, F10 volume -, F11 volume +, F12 mute.", "F7 lagu sebelumnya, F8 putar / jeda, F9 lagu berikutnya, F10 volume -, F11 volume +, F12 bisu.");
        IDN.put("FPS view", "Tampilan FPS");
        IDN.put("Four keys move your character", "Empat tombol menggerakkan karaktermu");
        IDN.put("Free look", "Lihat bebas");
        IDN.put("Game", "Game");
        IDN.put("Games", "Game");
        IDN.put("Get Rofpalys", "Unduh Rofpalys");
        IDN.put("Highest mouse polling rate (Hz)", "Polling rate mouse tertinggi (Hz)");
        IDN.put("Hold a key to look around with a second finger", "Tahan tombol untuk melihat sekeliling dengan jari kedua");
        IDN.put("Hold a key, aim with the mouse, let go to cast", "Tahan tombol, bidik dengan mouse, lepas untuk menembakkan skill");
        IDN.put("Home", "Beranda");
        IDN.put("In the game, the round K button opens the side menu: profile, keymap, settings, typing, music, task manager.", "Di dalam game, tombol bulat K membuka menu samping: profil, keymap, pengaturan, mengetik, musik, pengelola tugas.");
        IDN.put("Indicator clearness", "Kejelasan indikator");
        IDN.put("Indicator colour", "Warna indikator");
        IDN.put("Items", "Daftar");
        IDN.put("Joystick", "Joystick");
        IDN.put("Keyboard: connect the server first", "Keyboard: sambungkan server dulu");
        IDN.put("Keyboard: connected", "Keyboard: terhubung");
        IDN.put("Keyboard: not found. Plug it in with an OTG adapter.", "Keyboard: tidak ditemukan. Colok dengan adaptor OTG.");
        IDN.put("Keymap", "Keymap");
        IDN.put("Keymap settings", "Pengaturan keymap");
        IDN.put("Loading ...", "Memuat ...");
        IDN.put("Macro", "Makro");
        IDN.put("Mouse wheel", "Gulir mouse");
        IDN.put("Mouse: connect the server first", "Mouse: sambungkan server dulu");
        IDN.put("Mouse: connected", "Mouse: terhubung");
        IDN.put("Mouse: not found. Plug it in with an OTG adapter.", "Mouse: tidak ditemukan. Colok dengan adaptor OTG.");
        IDN.put("Music", "Musik");
        IDN.put("Music app", "Aplikasi musik");
        IDN.put("Music keys in the game", "Tombol musik di dalam game");
        IDN.put("Mute", "Bisukan");
        IDN.put("Next song", "Lagu berikutnya");
        IDN.put("No keys yet. A key can play / pause, change the song or the volume while you play.", "Belum ada tombol. Satu tombol bisa memutar / menjeda, ganti lagu atau atur volume saat kamu main.");
        IDN.put("No limit", "Tanpa batas");
        IDN.put("No music app chosen. Choose one in the app: Music tab.", "Belum ada aplikasi musik. Pilih di aplikasi: tab Musik.");
        IDN.put("No typing key", "Tanpa tombol mengetik");
        IDN.put("Nothing here yet. Press + Add component.", "Belum ada apa-apa. Tekan + Tambah komponen.");
        IDN.put("Open music app", "Buka aplikasi musik");
        IDN.put("Picture", "Gambar");
        IDN.put("Picture saved", "Gambar disimpan");
        IDN.put("Play / pause", "Putar / jeda");
        IDN.put("Pointer colour", "Warna pointer");
        IDN.put("Pointer size", "Ukuran pointer");
        IDN.put("Pointer style", "Gaya pointer");
        IDN.put("Press the key that fires (for example the left mouse button)", "Tekan tombol untuk menembak (misalnya klik kiri mouse)");
        IDN.put("Press the key that stops the macro", "Tekan tombol yang menghentikan makro");
        IDN.put("Preview", "Pratinjau");
        IDN.put("Previous song", "Lagu sebelumnya");
        IDN.put("Pulls the camera down while you fire", "Menarik kamera ke bawah saat kamu menembak");
        IDN.put("Recent apps", "Aplikasi terbaru");
        IDN.put("Recoil control", "Kontrol recoil");
        IDN.put("Reverse", "Balik");
        IDN.put("Rofpalys is not installed and no other music app is chosen.", "Rofpalys belum terpasang dan belum ada aplikasi musik lain yang dipilih.");
        IDN.put("Rofpalys is the music player of the same developer. Its notification (5.19 and newer) answers these buttons, also with the screen off.", "Rofpalys adalah pemutar musik dari pembuat yang sama. Notifikasinya (5.19 ke atas) menjawab tombol-tombol ini, juga saat layar mati.");
        IDN.put("Select", "Pilih");
        IDN.put("Sensitivity", "Sensitivitas");
        IDN.put("Settings", "Pengaturan");
        IDN.put("Show keymap indicator", "Tampilkan indikator keymap");
        IDN.put("Show touch points", "Tampilkan titik sentuh");
        IDN.put("Side", "Samping");
        IDN.put("Skill aim", "Bidik skill");
        IDN.put("Status", "Status");
        IDN.put("Status: typing with the keyboard", "Status: mengetik dengan keyboard");
        IDN.put("Stop asks Android to close the game completely (like Force stop in the app settings).", "Berhenti meminta Android menutup game sepenuhnya (seperti Paksa berhenti di pengaturan aplikasi).");
        IDN.put("Stop key", "Tombol berhenti");
        IDN.put("Stop mapping", "Hentikan pemetaan");
        IDN.put("Stop music", "Hentikan musik");
        IDN.put("Stopped", "Dihentikan");
        IDN.put("Swipe", "Geser");
        IDN.put("Tap", "Sentuh");
        IDN.put("Taps again and again while you hold the key", "Mengetuk berulang-ulang selama tombol ditahan");
        IDN.put("Task manager", "Pengelola tugas");
        IDN.put("That key is already used in this profile", "Tombol itu sudah dipakai di profil ini");
        IDN.put("That picture could not be read", "Gambar itu tidak bisa dibaca");
        IDN.put("The macro taps the middle of the screen. Change its script in the app: Keymap > Macros.", "Makro ini mengetuk tengah layar. Ubah skripnya di aplikasi: Keymap > Makro.");
        IDN.put("The mouse turns the camera", "Mouse memutar kamera");
        IDN.put("The mouse wheel scrolls here. Drag the circle to the place.", "Roda mouse menggulir di sini. Seret lingkaran ke tempatnya.");
        IDN.put("The wheel scrolls at a spot (zoom, lists)", "Roda menggulir di satu titik (zoom, daftar)");
        IDN.put("This game is not installed", "Game ini belum terpasang");
        IDN.put("Time", "Waktu");
        IDN.put("Tools", "Alat");
        IDN.put("Type with keyboard", "Mengetik dengan keyboard");
        IDN.put("Type with keyboard key", "Tombol mengetik dengan keyboard");
        IDN.put("Typing: keys go to the game. ESC to leave.", "Mengetik: tombol masuk ke game. ESC untuk keluar.");
        IDN.put("Typing: the keyboard types into the game (chat). ESC leaves it. You can also start it from the side menu.", "Mengetik: keyboard mengetik ke dalam game (chat). ESC untuk keluar. Bisa juga dimulai dari menu samping.");
        IDN.put("Volume +", "Volume +");
        IDN.put("Volume -", "Volume -");
        IDN.put("Works with the music player that shows a media notification, Rofpalys included.", "Bisa dengan pemutar musik yang punya notifikasi media, termasuk Rofpalys.");
        IDN.put("both", "tekan+lepas");
        IDN.put("loop", "ulang");
        IDN.put("off", "mati");
        IDN.put("on", "nyala");
        IDN.put("press: once. hold: while held. loop: again and again while held. toggle: on / off. release: when you let go. both: on press and on release.", "sekali: sekali saat ditekan. tahan: selama ditahan. ulang: berulang selama ditahan. sakelar: nyala / mati. lepas: saat dilepas. tekan+lepas: saat ditekan dan saat dilepas.");
        IDN.put("release", "lepas");
        IDN.put("selected one", "yang terpilih");
        IDN.put("tap", "ketuk");
        IDN.put("Back to lobby (pointer)", "Kembali ke lobi (pointer)");
        IDN.put("Drag the circle to where the mouse button should touch.", "Geser lingkaran ke tempat yang harus disentuh tombol mouse.");
        IDN.put("In the lobby the mouse moves a pointer and clicks. Walking (W A S D) or this key starts the match: the pointer goes away and the mouse turns the camera like a finger on the screen. The ball menu switches too.", "Di lobi mouse menggerakkan pointer dan mengklik. Berjalan (W A S D) atau tombol ini memulai match: pointer hilang dan mouse memutar kamera seperti jari di layar. Menu bola juga bisa memindahkan.");
        IDN.put("Keep the indicators during the match (otherwise they fade away)", "Tetap tampilkan indikator saat match (kalau mati, indikator memudar)");
        IDN.put("Keyboard key", "Tombol keyboard");
        IDN.put("Keyboard: Android sees it, but the server cannot read it yet", "Keyboard: terlihat oleh Android, tapi helper (yang jalan lewat Shizuku) belum bisa membacanya");
        IDN.put("Left", "Kiri");
        IDN.put("Left mouse button", "Mouse kiri");
        IDN.put("Lobby / match key", "Tombol lobi / match");
        IDN.put("Lobby first: pointer in the lobby, camera in the match", "Lobi dulu: pointer di lobi, kamera di match");
        IDN.put("Mouse button", "Tombol mouse");
        IDN.put("Mouse: Android sees it, but the server cannot read it yet", "Mouse: terlihat oleh Android, tapi helper (yang jalan lewat Shizuku) belum bisa membacanya");
        IDN.put("Only the left or the right mouse button", "Hanya tombol mouse kiri atau kanan");
        IDN.put("Open Diagnostics in Tools.", "Buka Diagnosis di Alat.");
        IDN.put("Pointer size follows the screen", "Ukuran pointer mengikuti layar");
        IDN.put("Press a key on your keyboard", "Tekan tombol di keyboard");
        IDN.put("Right", "Kanan");
        IDN.put("Right mouse button", "Mouse kanan");
        IDN.put("Start match (mouse turns the camera)", "Mulai match (mouse memutar kamera)");
        IDN.put("Status: lobby (pointer)", "Status: lobi (pointer)");
        IDN.put("Tap here, then press a key on your keyboard (for example N): it is used right away", "Ketuk ini, lalu tekan tombol di keyboard (misalnya N): langsung dipakai");
        IDN.put("Turn the screen to landscape while mapping (like a game booster)", "Putar layar ke landscape saat pemetaan (seperti game booster)");
        IDN.put("Use a keyboard key", "Pakai tombol keyboard");
        IDN.put("Home screen", "Layar utama");
        IDN.put("Home: the normal pointer. Left click taps.", "Home: pointer biasa. Klik kiri = ketuk.");
        IDN.put("Match: no pointer. Moving the mouse moves the screen like a finger.", "Match: tanpa pointer. Menggeser mouse menggeser layar seperti jari.");
        IDN.put("Choose Home for the pointer or Match for the camera.", "Pilih Home untuk pointer atau Match untuk kamera.");
        IDN.put("A small player that floats over your game: song, picture, progress and buttons. Drag it anywhere, tap it to open.", "Pemutar kecil yang mengambang di atas gamemu: lagu, gambar, progres, dan tombol. Seret ke mana saja, ketuk untuk membuka.");
        IDN.put("Add games", "Tambah game");
        IDN.put("Add games to Gamespace", "Tambahkan game ke Gamespace");
        IDN.put("Add your first game", "Tambahkan game pertamamu");
        IDN.put("Allow song info", "Izinkan info lagu");
        IDN.put("Booster", "Booster");
        IDN.put("Choose how to activate first (Mobile PC).", "Pilih dulu cara mengaktifkan (Mobile PC).");
        IDN.put("Choose how to use it", "Pilih cara memakainya");
        IDN.put("Choose the profile for this game", "Pilih profil untuk game ini");
        IDN.put("Circle", "Lingkaran");
        IDN.put("Cleaning ...", "Membersihkan ...");
        IDN.put("Cross", "Silang");
        IDN.put("Crosshair", "Crosshair");
        IDN.put("Done", "Selesai");
        IDN.put("Dot", "Titik");
        IDN.put("Edge bars", "Bilah tepi");
        IDN.put("Floating music", "Musik mengambang");
        IDN.put("Gamespace", "Gamespace");
        IDN.put("Gap", "Celah");
        IDN.put("Hide crosshair", "Sembunyikan crosshair");
        IDN.put("Hide player", "Sembunyikan pemutar");
        IDN.put("Language", "Bahasa");
        IDN.put("Left bar", "Bilah kiri");
        IDN.put("Lobby", "Lobi");
        IDN.put("Match", "Match");
        IDN.put("Mobile PC", "Mobile PC");
        IDN.put("Mouse Pro", "Mouse Pro");
        IDN.put("Mouse mapping", "Pemetaan mouse");
        IDN.put("Mouse mapping is off", "Pemetaan mouse mati");
        IDN.put("Mouse mapping is ready", "Pemetaan mouse siap");
        IDN.put("Mouse mode", "Mode mouse");
        IDN.put("Never played", "Belum pernah dimainkan");
        IDN.put("No game yet", "Belum ada game");
        IDN.put("No music playing", "Tidak ada musik diputar");
        IDN.put("Open the last choice next time without asking", "Buka pilihan terakhir lain kali tanpa bertanya");
        IDN.put("Performance mode off", "Mode performa mati");
        IDN.put("Performance mode on (depends on the phone)", "Mode performa nyala (tergantung ponsel)");
        IDN.put("RAM cleaned", "RAM dibersihkan");
        IDN.put("Recording (3 minutes at most). Open this tool again to stop.", "Merekam (maksimal 3 menit). Buka alat ini lagi untuk berhenti.");
        IDN.put("Recording saved in Movies/KytoGamespace", "Rekaman disimpan di Movies/KytoGamespace");
        IDN.put("Remove from Gamespace", "Hapus dari Gamespace");
        IDN.put("Right bar", "Bilah kanan");
        IDN.put("Screenshot saved in Pictures/KytoGamespace", "Tangkapan layar disimpan di Pictures/KytoGamespace");
        IDN.put("Search", "Cari");
        IDN.put("Selected game", "Game terpilih");
        IDN.put("Show crosshair", "Tampilkan crosshair");
        IDN.put("Show player", "Tampilkan pemutar");
        IDN.put("Side panels", "Panel samping");
        IDN.put("Start game", "Mulai game");
        IDN.put("Start it in Mobile PC (Game tab).", "Mulai di Mobile PC (tab Game).");
        IDN.put("Start the server, or allow Do not disturb access for this app.", "Jalankan server, atau izinkan akses Jangan ganggu untuk aplikasi ini.");
        IDN.put("Stop panels", "Hentikan panel");
        IDN.put("Stop recording", "Hentikan rekaman");
        IDN.put("Swipe in from the edge of the screen to open the panels", "Geser dari tepi layar ke dalam untuk membuka panel");
        IDN.put("Tap + to add your games.", "Ketuk + untuk menambah gamemu.");
        IDN.put("Tap here to allow notification access (to see the song)", "Ketuk di sini untuk mengizinkan akses notifikasi (untuk melihat lagu)");
        IDN.put("Tap the picture to open the music app", "Ketuk gambar untuk membuka aplikasi musik");
        IDN.put("Tap the ring to clean the RAM", "Ketuk cincin untuk membersihkan RAM");
        IDN.put("That did not work", "Itu tidak berhasil");
        IDN.put("The crosshair shows when you open a game from Gamespace (or switch on Side panels).", "Crosshair muncul saat kamu membuka game dari Gamespace (atau menyalakan Panel samping).");
        IDN.put("The game lobby with tools, side panels over the game and a floating music player.", "Lobi game dengan alat, panel samping di atas game, dan pemutar musik mengambang.");
        IDN.put("The list is empty.", "Daftarnya kosong.");
        IDN.put("The mouse mapping is not running. Start it with the Mouse mapping switch.", "Pemetaan mouse belum berjalan. Mulai dengan sakelar Pemetaan mouse.");
        IDN.put("The player is hidden", "Pemutar disembunyikan");
        IDN.put("The player is showing", "Pemutar ditampilkan");
        IDN.put("The screen stays on while a game is open from Gamespace (or Side panels is on).", "Layar tetap menyala selama game dibuka dari Gamespace (atau Panel samping menyala).");
        IDN.put("Toolbox", "Kotak alat");
        IDN.put("Use a mouse and keyboard in your games, like on a computer: keys and clicks become touches.", "Pakai mouse dan keyboard di gamemu seperti di komputer: tombol dan klik menjadi sentuhan.");
        IDN.put("song info is not allowed yet", "info lagu belum diizinkan");
        IDN.put("starts", "kali main");
        IDN.put("Do not disturb", "Jangan ganggu");
        IDN.put("Block pop-ups", "Blokir pop-up");
        IDN.put("Performance", "Performa");
        IDN.put("Screenshot", "Tangkapan layar");
        IDN.put("Record", "Rekam");
        IDN.put("Clean RAM", "Bersihkan RAM");
        IDN.put("Lock rotation", "Kunci rotasi");
        IDN.put("Keep screen on", "Layar tetap nyala");
        IDN.put("Background", "Latar");
        IDN.put("Black hole", "Lubang hitam");
        IDN.put("Crimson", "Merah tua");
        IDN.put("Cyber blue", "Biru siber");
        IDN.put("Aurora", "Aurora");
        IDN.put("Nebula", "Nebula");
        IDN.put("Crosshair position", "Posisi crosshair");
        IDN.put("Drag or use the arrows", "Seret atau pakai panah");
        IDN.put("Reset", "Atur ulang");
        IDN.put("Middle: screen", "Tengah: layar penuh");
        IDN.put("Middle: safe area", "Tengah: area aman");
        IDN.put("This game", "Game ini");
        IDN.put("All games", "Semua game");
        IDN.put("Time for a break", "Waktunya istirahat");
        IDN.put("min", "mnt");
        IDN.put("Game HUD", "HUD game");
        IDN.put("Break reminder", "Pengingat istirahat");
        IDN.put("Eye care", "Mode mata");
        IDN.put("Show touches", "Tampilkan sentuhan");
        IDN.put("Mute media", "Bisukan media");
        IDN.put("Low-latency Wi-Fi", "Wi-Fi latensi rendah");
        IDN.put("Auto-boost", "Auto-boost");
        IDN.put("Ping meter", "Meter ping");
        IDN.put("This shows when you open a game from Gamespace (or switch on Side panels).", "Ini tampil saat kamu membuka game dari Gamespace (atau menyalakan Panel samping).");
        IDN.put("Break reminder off", "Pengingat istirahat mati");
        IDN.put("Break reminder every", "Pengingat istirahat tiap");
        IDN.put("Eye care off", "Mode mata mati");
        IDN.put("Low-latency Wi-Fi off", "Wi-Fi latensi rendah mati");
        IDN.put("Low-latency Wi-Fi on (depends on the phone and the Wi-Fi, works while the screen is on)", "Wi-Fi latensi rendah aktif (tergantung ponsel dan Wi-Fi-nya, bekerja saat layar menyala)");
        IDN.put("Wi-Fi is not available", "Wi-Fi tidak tersedia");
        IDN.put("Auto-boost on: when a game opens from Gamespace, RAM is cleaned and performance mode and do not disturb start (needs the server)", "Auto-boost aktif: saat game dibuka dari Gamespace, RAM dibersihkan serta mode performa dan jangan ganggu dinyalakan (butuh server)");
        IDN.put("Auto-boost off", "Auto-boost mati");
        IDN.put("Ping meter on (a short connection to a public server every few seconds)", "Meter ping aktif (koneksi singkat ke server publik tiap beberapa detik)");
        IDN.put("Ping meter off", "Meter ping mati");
        IDN.put("Rofpalys (built in)", "Rofpalys (bawaan)");
        IDN.put("Use Rofpalys (built in)", "Pakai Rofpalys (bawaan)");
        IDN.put("Rofpalys is built into this app: open it, type the address of your Rofpalys server once and play. Its notification answers these buttons, also with the screen off.", "Rofpalys sudah ada di dalam app ini: buka, masukkan alamat server Rofpalys-mu sekali, lalu putar. Notifikasinya menjawab tombol-tombol ini, juga saat layar mati.");
        IDN.put("Your own music server as an app: type its address once, then play your songs, also in the background.", "Server musikmu sendiri sebagai app: masukkan alamatnya sekali, lalu putar lagumu, juga di latar belakang.");
        IDN.put("Tap the picture to open Rofpalys", "Ketuk gambar untuk membuka Rofpalys");
        IDN.put("Search songs", "Cari lagu");
        IDN.put("Open Rofpalys", "Buka Rofpalys");
        IDN.put("Open Rofpalys, sign in and play a song first.", "Buka Rofpalys, masuk, lalu putar sebuah lagu dulu.");
        IDN.put("No songs found", "Tidak ada lagu yang cocok");
        IDN.put("A small Rofpalys player that floats over your game: song cover, progress, buttons and song search. Drag it anywhere, tap the picture to open the song in Rofpalys.", "Pemutar Rofpalys kecil yang melayang di atas gamemu: cover lagu, progres, tombol, dan pencari lagu. Geser ke mana saja, ketuk gambarnya untuk membuka lagunya di Rofpalys.");
    }

    private T() {
    }

    /** The code of the language in use ("en", "id", "zh", "ja", "ko", "de"). */
    static String lang() {
        return lang;
    }

    /** Loads the saved language. Called once when the app starts (KytoApp). */
    static void init(Context c) {
        String l = "en";
        try {
            l = c.getApplicationContext().getSharedPreferences("kyto", Context.MODE_PRIVATE).getString("lang", "en");
        } catch (Throwable ignore) {
        }
        use(c, l);
    }

    /** Switches the language and remembers it. Screens that are open have to be rebuilt (recreate) to show it. */
    static void set(Context c, String l) {
        try {
            c.getApplicationContext().getSharedPreferences("kyto", Context.MODE_PRIVATE).edit().putString("lang", l).apply();
        } catch (Throwable ignore) {
        }
        use(c, l);
    }

    static String langName(String code) {
        for (String[] l : LANGS) if (l[0].equals(code)) return l[1];
        return "English";
    }

    private static void use(Context c, String l) {
        boolean known = false;
        for (String[] x : LANGS) if (x[0].equals(l)) known = true;
        if (!known) l = "en";
        Map<String, String> m = new HashMap<String, String>();
        if (!l.equals("en") && !l.equals("id")) {
            try {
                InputStream in = c.getApplicationContext().getAssets().open("lang/" + l + ".tsv");
                BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                try {
                    String line;
                    while ((line = r.readLine()) != null) {
                        int tab = line.indexOf('\t');
                        if (tab <= 0 || line.startsWith("#")) continue;
                        m.put(line.substring(0, tab).replace("\\n", "\n"), line.substring(tab + 1).replace("\\n", "\n"));
                    }
                } finally {
                    r.close();
                }
            } catch (Throwable ignore) {
                // no file: everything stays English
            }
        }
        other = m;
        lang = l;
    }

    static String help() {
        return lang.equals("id") ? "Cara pakai\n1. Di Pengaturan pilih metode aktivasi dan selesaikan langkahnya (titik jadi hijau).\n2. Colok mouse dan keyboard dengan adaptor OTG.\n3. Di tab Game tambahkan gamemu lalu tekan Main (atau tekan Mulai dan buka gamenya sendiri).\n4. Ketuk tombol bulat K di atas game, pilih Ubah keymap, lalu + Tambah komponen untuk menaruh tombol sesuai posisi di gamemu.\n5. Tekan tombol jeda (` bawaannya) untuk mengembalikan mouse dan keyboard ke Android, tekan lagi untuk lanjut. Tahan tombol pointer (Alt kiri) untuk memunculkan pointer dan mengklik layar.\n\nGamespace\n- Di layar awal pilih GameSpace. Tambahkan gamemu dengan +, pilih satu lalu tekan Mulai game: pemetaan mouse dan panel samping menyala, lalu gamenya terbuka.\n- Di dalam game, geser dari tepi kiri atau kanan layar ke dalam untuk membuka panel (alat, kecerahan, volume, crosshair, Home / Match).\n- Musik mengambang: tab Musik, atau alat musik di panel. Izinkan akses notifikasi sekali supaya lagunya bisa tampil.\n\nPerlu diketahui\n- Kalau mouse masih menggerakkan pointer Android saat memetakan, berarti pengambilalihan mouse tidak berhasil di ponselmu (lihat Diagnosis, baris grab).\n- Kalau Diagnosis bilang Android melihat mouse tetapi server tidak bisa membacanya, tekan Berhenti lalu Mulai di tab Game sekali, dan colok ulang mouse-nya.\n- Tombol musik bekerja dengan pemutar yang punya notifikasi media (Rofpalys termasuk).\n- Sebagian game online mem-banned akun yang memakai alat mouse dan keyboard. Pakai hanya di game yang membolehkan. Risikonya kamu tanggung sendiri.\n- Kalau ada yang tidak berfungsi, buka Diagnosis (tab Game), salin teksnya dan kirim ke pembuat." : s("How to use\n1. In Settings choose an activation method and finish its steps (the dot turns green).\n2. Plug in your mouse and keyboard with an OTG adapter.\n3. In the Game tab add your game and press Play (or press Start and open the game yourself).\n4. Tap the round K button over the game, choose Edit keymap, then + Add component to put the buttons where they are in your game.\n5. Press the pause key (` by default) to give the mouse and keyboard back to Android, press it again to continue. Hold the pointer key (Left Alt) to get a pointer and click on the screen.\n\nGamespace\n- On the start screen choose GameSpace. Add your games with +, pick one and press Start game: the mouse mapping and the side panels start, then the game opens.\n- In the game, swipe in from the left or right edge of the screen to open the panels (tools, brightness, volume, crosshair, Home / Match).\n- Floating music: Music tab, or the music tool in the panel. Allow notification access once so that it can show the song.\n\nGood to know\n- If the mouse also moves a pointer in Android while mapping, taking the mouse away from Android did not work on your phone (see Diagnostics, line grab).\n- If Diagnostics says Android sees the mouse but the server cannot read it, press Stop and Start in the Game tab once, and plug the mouse in again.\n- The music buttons work with a player that shows a media notification (Rofpalys included).\n- Some online games ban accounts that use mouse and keyboard tools. Use this only where it is allowed. The risk is yours.\n- If something does nothing, open Diagnostics (Game tab), copy the text and send it to the developer.");
    }

    static String s(String en) {
        String l = lang;
        if (l.equals("en")) return en;
        String t = l.equals("id") ? IDN.get(en) : other.get(en);
        return t != null ? t : en;
    }
}
