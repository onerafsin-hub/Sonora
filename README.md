# Sonora — Modern Hi-Fi Müzik Çalar

**Sonora**, Jetpack Compose ve Material 3 ile geliştirilmiş; reklamsız, sınırsız atlamalı, yüksek kaliteli ses işleme ve çevrimdışı kütüphane özellikleri sunan modern bir Android müzik çalardır.

## Öne Çıkan Özellikler

- **Reklamsız ve Sınırsız Atlama:** Kesintisiz müzik deneyimi, karıştırma (Shuffle) ve tekrarlama (Kapalı / Tüm Liste / Tek Parça).
- **Canlı Çevrimiçi Katalog & Senkronize Sözler (API Anahtarı Gerekmez):**
  - **Audius API (`api.audius.co/v1`):** Canlı trend şarkılar, gerçek zamanlı çevrimiçi arama, yüksek çözünürlüklü albüm kapakları ve tam uzunlukta ücretsiz ses akışı. Tek dokunuşla cihazınıza `.mp3` olarak indirip çevrimdışı dinleyebilirsiniz.
  - **LRCLIB API (`lrclib.net/api`):** Çevrimiçi veya yerel parçalar için otomatik zaman kodlu senkronize şarkı sözleri.
- **Gerçek Zamanlı Ses Motoru & Yerel Müzik Desteği:**
  - Dahili katalogdaki her parça gerçek zamanlı stereo PCM sentezleyici ile doğrudan çalar.
  - **Cihazdan Müzik Ekle** ile telefonunuzdaki MP3, FLAC, WAV, M4A ve OGG dosyalarını izin gerektirmeden (Android Storage Access Framework) kitaplığa ekleyip kapak görselleriyle çalabilirsiniz.
- **5 Bant Ekolayzır & DSP:** 60 Hz – 14 kHz aralığında 5 bant ekolayzır, hazır ses profilleri (Düz, Güçlü Bas, Vokal Netliği, Elektronik, Akustik, Gece Modu), Bas Güçlendirici ve Mekansal Sıcaklık kontrolü.
- **Senkronize Şarkı Sözleri:** Zaman kodlu aktif satır vurgusu ve herhangi bir satıra dokunarak o saniyeye atlama.
- **Çalma Sırası (Queue) Yönetimi:** Parça sırasını yukarı/aşağı taşıma, sıradaki olarak ekleme, sıradan çıkarma ve temizleme.
- **Uyku Zamanlayıcı:** 5–60 dakika veya parça sonunda durdurma (son 10 saniyede yumuşak ses kısma).
- **Çevrimdışı Mod & İndirilenler:** Parça veya tüm çalma listelerini çevrimdışı olarak işaretleme ve “Çevrimdışı Mod” filtresi.
- **Çalma Listeleri & Beğenilenler:** Özel liste oluşturma, düzenleme, silme ve Room veritabanı ile kalıcı saklama.
- **Ses Kalitesi & Oynatma Hızı:** Standart (96k), Yüksek (160k), Çok Yüksek (320k), Kayıpsız (FLAC 24-bit), Crossfade (0–12 sn), Kesintisiz Oynatma (Gapless) ve 0.75x – 2.0x hız kontrolü.
- **Dinleme İstatistikleri & Modern Arayüz:** Dinleme süresi/sayısı özeti, Koyu Stüdyo / Sistem Teması, tabletler için uyarlanabilir `NavigationRail` ve canlı ses dalgası görselleştiricisi.

## Proje Mimarisi

- **UI:** Jetpack Compose, Material 3, Outfit & Plus Jakarta Sans (yerel `.ttf`), Coil
- **Mimari:** MVVM + Manuel `AppContainer` + StateFlow
- **Veri Katmanı:** Room Database (şarkılar, listeler, dinleme geçmişi) & DataStore Preferences (EQ, ses ayarları, son aramalar)
- **Ses Katmanı:** `SynthMusicEngine` (gerçek zamanlı biquad EQ & stereo PCM) + `MediaPlayer` (yerel dosyalar) + `PlaybackService` (`mediaPlayback` foreground service)

## Yerel Kurulum ve Derleme

```bash
git clone <repo-url>
cd sonora
./gradlew assembleDebug
```

Üretilen APK dosyası: `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Releases Otomatik Yayınlama

Projede `.github/workflows/release.yml` dosyası hazırdır. Yeni bir sürüm etiketi gönderdiğinizde GitHub Actions APK dosyasını otomatik derler, SHA256 doğrulama özetini oluşturur ve GitHub Releases sayfasına yükler:

```bash
git tag v1.0.0
git push origin v1.0.0
```

İmzalı **Release APK** üretmek için GitHub repository ayarlarına (**Settings → Secrets and variables → Actions**) aşağıdaki secret'ları ekleyebilirsiniz:
- `KEYSTORE_BASE64`: Upload keystore (`.jks`) dosyasının Base64 hali
- `STORE_PASSWORD`: Keystore parolası
- `KEY_PASSWORD`: Key parolası

*(Secret tanımlanmazsa workflow otomatik olarak yüklenebilir APK üretip yayınlar.)*

## Lisans

Bu proje açık kaynaklı olarak paylaşılmaya uygundur.
