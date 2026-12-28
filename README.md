# Jejak

Penangkap pesan dan story WhatsApp yang dihapus, **tanpa root**.

Jejak mengarsipkan pesan dari notifikasi WhatsApp dan menyalin file story
dari folder `.Statuses`, sehingga isinya tetap terbaca setelah pengirim
menghapusnya. Semua data tersimpan lokal di HP, tanpa server dan tanpa
akun tambahan.

## Cara kerja

- **Pesan**: `NotificationListenerService` membaca notifikasi WhatsApp
  (MessagingStyle) dan mengarsipkan pengirim, chat/grup, isi, dan waktu.
  Update notifikasi "pesan ini dihapus" menandai arsip terkait.
- **Story**: izin folder `.Statuses` sekali lewat pemilih folder sistem,
  lalu file foto/video story baru disalin berkala ke arsip aplikasi.
  File yang hilang sebelum 24 jam ditandai dihapus pengirim, sesudahnya
  kedaluwarsa.

## Batas yang jujur

Ini bukan anti-delete 100% seperti modul root. Pesan chat yang di-mute,
pesan saat WhatsApp terbuka tanpa notifikasi, media asli pesan (hanya
label dari notifikasi), dan story yang dihapus sebelum sempat
ter-download ke HP bisa tidak tertangkap. Nama pengirim dan caption
story tidak ada di file story, jadi arsip story urut waktu.

Dasar teknisnya dari audit APK WhatsApp 2.26.49.97: tidak ada jalur
resmi WhatsApp untuk membaca pesan/story, jadi Jejak memakai permukaan
resmi Android di sekitarnya.

## Izin yang diminta

- Akses notifikasi (wajib untuk pesan)
- Folder story lewat pemilih folder sistem (wajib untuk story)
- Baterai tanpa batas (disarankan)
- Notifikasi peringatan pesan dihapus (opsional)

## Update

Aplikasi memeriksa rilis GitHub repo ini dan menawarkan update dari
dalam aplikasi.
