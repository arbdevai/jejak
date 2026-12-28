# STATE Jejak

## Status per bagian

- Bagian 1 (v0.1.0): scaffold Compose modular, Room, notification
  listener WhatsApp + WhatsApp Business, deteksi placeholder penghapusan,
  UI sementara 3 tab, log debug tanpa isi pesan, search.
- Bagian 2 (v0.2.0): SAF folder .Statuses (persist), pindai berkala
  WorkManager 15 menit + picu dari notifikasi WA + manual, salin file
  story, tandai dihapus (<24 jam) / kedaluwarsa, grid 3 kolom, viewer,
  simpan ke galeri, bagikan. Koreksi desain user: aksen biru iOS
  #0A84FF, bahasa wajar, layar padat (banner + 3 statistik + filter),
  banner aset di header. Layout final menunggu acc mockup redesain.
- Bagian 3 (v0.3.0): update dalam aplikasi (GitHub Releases, OkHttp
  streaming .part, verifikasi APK 4 lapis, SemVer numerik, popup
  senyap harian), ikon biru iOS, UI final dikunci sesuai mockup biru
  yang di-acc user 2026-12-29 (banner, statistik, filter, daftar
  berkelompok pill merah, grid story 3 kolom, navbar pil biru).

## Terbukti

- Audit APK WA 2.26.49.97: tidak ada provider/intent resmi pesan/story;
  notifikasi MessagingStyle dan folder publik `.Statuses` adalah
  permukaan yang layak (laporan audit 2026-12-29).

## Belum terbukti di HP

- Isi extras notifikasi persisnya per skenario (teks, grup, media, mute).
- Perilaku notifikasi saat pesan dihapus (update placeholder vs hilang).
- SAF memilih `.Statuses` di Android 14/15/16.
- File story muncul/hilang kapan saat diterbitkan/dihapus/kedaluwarsa.
- Seluruh UI dan alur izin di HP nyata.

## Known CI Failure Patterns

- Validator menolak pola runCatching{}.getOrNull() (dianggap Result);
  pakai try/catch untuk akses DocumentFile.
