# GptLyrics

GptLyrics'in web deneme sürümü ve Android uygulama iskeleti.

## Web sürümü
Şarkı adı veya sanatçı ile LRCLIB üzerinden söz arar; zaman damgalı sözleri satır satır takip etmeyi sağlar.

## Android sürümü (ilk geliştirme aşaması)
Android projesi `app/` klasöründedir. Uygulama web arayüzünü WebView içinde açar ve Android'in MediaSession altyapısından YouTube Music parça bilgisini okuyacak yerel servisi içerir.

### Gerekli izin
YouTube Music bilgisini algılamak için kullanıcı, Android ayarlarından GptLyrics için **Bildirim erişimi** iznini elle vermelidir. Bu izin verilmeden başka uygulamanın medya oturumları okunamaz.

### Derleme
1. Android Studio'yu aç.
2. **Open** seçeneğiyle bu depo klasörünü seç.
3. Gradle senkronizasyonunun tamamlanmasını bekle.
4. Bir Android cihaz veya emülatör bağla.
5. **Run** ile uygulamayı yükle.

Android projesi şu anda kaynak kodu iskeletidir; henüz APK derlemesi ve gerçek cihaz testi yapılmamıştır.

## Önemli sınır
Web sürümü tek başına YouTube Music'te başka bir uygulamada çalan parçayı okuyamaz. Android uygulamasındaki MediaSession servisi, kullanıcı izni verildikten sonra YouTube Music parça başlığını ve sanatçıyı GptLyrics web arayüzüne aktarır. İlk aşama yalnızca medya bilgisini okur; oynatmayı kontrol etmez.

## Söz verisi
Arama ve söz verisi LRCLIB API üzerinden alınır. Sonuçların bulunması ve senkronizasyonu, ilgili kaydın LRCLIB'de mevcut olmasına bağlıdır.

## Ana dosyalar
- `index.html`: Web arayüzü
- `styles.css`: Görsel tasarım
- `app.js`: Şarkı arama, söz zamanlama ve Android web köprüsü
- `app/src/main/java/.../MainActivity.java`: Android WebView ana ekranı
- `app/src/main/java/.../MusicSessionListener.java`: YouTube Music MediaSession algılama
- `.github/workflows/pages.yml`: GitHub Pages dağıtımı
