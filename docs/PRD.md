# PRD Jejak

## Masalah

Pengguna non-root (dan teman-temannya) ingin membaca pesan WhatsApp yang
dihapus pengirimnya dan melihat story yang dihapus, seperti dulu di WA mod.
Audit APK WhatsApp 2.26.49.97 (2026-12-29) membuktikan tidak ada jalur
resmi WhatsApp untuk membaca pesan/story dari aplikasi pihak ketiga.

## Keputusan

- Tanpa root, tanpa pairing/perangkat tertaut, tanpa client tidak resmi
  (jalur companion ditolak user 2026-12-29). Tanpa risiko ban.
- Tiga lapis lokal: (1) NotificationListenerService MessagingStyle,
  (2) SAF folder `.Statuses` + salin berkala, (3) aksesibilitas opsional
  — lapis 3 belum dibangun, menunggu keputusan terpisah user.
- Semua data lokal (Room + file aplikasi), nol server/analytics.
- UI gelap premium netral, aksen biru iOS #007AFF/#0A84FF (bukan hijau
  WA), merah hanya cap dihapus, kartu netral tanpa tint. Bahasa
  Indonesia wajar, konten padat (banner + statistik + filter, grid
  story 3 kolom). Layout final menunggu acc mockup redesain user.
- Bahasa UI Indonesia lugas, nol emoji, ikon vektor.
- minSdk 26, targetSdk 36. Update dari dalam aplikasi via GitHub Releases.

## Batas yang disampaikan apa adanya

- Chat mute / notifikasi mati / pratinjau disembunyikan: pesan bisa lolos
  atau hanya teks generik.
- WhatsApp foreground tanpa notifikasi: pesan bisa lolos.
- Media pesan: label dari notifikasi, bukan file asli.
- Story dihapus sebelum ter-download: tidak ada file, tidak tertangkap.
- Story tanpa nama pengirim/caption (nama file hash) sampai lapis 3 ada.
- Deteksi penghapusan pesan bergantung perilaku notifikasi WhatsApp
  (placeholder "pesan ini dihapus"); belum terbukti di HP.

## Bagian

1. v0.1.0 — scaffold, Room, listener, UI 3 tab, log debug, search.
2. v0.2.0 — SAF `.Statuses`, penyalinan berkala, grid + viewer story.
3. v0.3.0 — in-app update, ikon final, poles empty/error state.
