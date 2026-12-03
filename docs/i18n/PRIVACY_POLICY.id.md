# KeepBill: Brankas Struk & Garansi — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.keepbill`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Penyimpanan Lokal di Perangkat Utama
Pengambilan kamera, pemulihan tinta termal, OCR struk, penguraian barcode/nomor seri, pembuatan PDF Paket Klaim, dan pencarian semantik berjalan **100% di perangkat Anda**. Struk, tanggal garansi, nomor seri, dan foto bukti tidak pernah meninggalkan ponsel kecuali Anda mengekspor atau menyinkronkannya secara eksplisit.

## 2. Nol Iklan & Nol Pelacak
KeepBill **tidak memuat SDK iklan**, **tidak memuat analitik perilaku**, dan **tidak memuat pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Flavor `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) mendeklarasikan **nol izin `INTERNET`**. Struk tersimpan, foto bukti, dan cadangan portabel tetap berada secara eksklusif di penyimpanan perangkat lokal.

## 4. Sinkronisasi Cloud Opsional (Flavor `play`)
Masuk akun bersifat sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email di build Google Play, snapshot brankas hanya disinkronkan saat Anda menekan **Sinkronkan Sekarang** ke ruang kerja Firestore terisolasi (`keepbill-vault`). Anda dapat keluar dengan satu ketukan atau menghapus permanen akun cloud dan seluruh data cloud kapan saja melalui **Pengaturan -> Akun & Sinkronisasi Cloud -> Hapus Akun**.

## 5. Portabilitas & Kontrol Data
Anda tetap memegang kepemilikan penuh atas arsip kapan saja:
- Ekspor arsip **ZIP** lengkap (JSON + CSV + foto), buku register **CSV**, cadangan **JSON**, dan laporan **Bundel Pajak CSV/PDF** langsung dari **Klaim & Pajak**.
- Bersihkan cache berbagi ekspor sementara kapan saja dari **Pengaturan**.
- Pulihkan atau gabungkan cadangan tanpa penguncian vendor.

## 6. Pemberitahuan Pencatatan Pribadi
KeepBill membantu mengatur struk belanja, batas retur, kedaluwarsa garansi, dan paket klaim. Selalu simpan bukti pembelian asli bila diperlukan dan verifikasi ketentuan retur atau garansi langsung dengan penjual atau produsen.
