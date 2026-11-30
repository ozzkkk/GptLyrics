# GptLyrics

GptLyrics'in ilk web deneme sürümü. Şarkı adı veya sanatçı ile LRCLIB üzerinden söz arar; zaman damgalı sözleri satır satır takip etmeyi sağlar.

## Çalıştırma
GitHub Pages üzerinden yayınlanabilir. Yerel test için bu klasörde basit bir HTTP sunucusu açıp `index.html` dosyasını tarayıcıda görüntüleyebilirsin.

## Önemli sınır
Bu web sürümü YouTube Music'te başka bir sekmede veya uygulamada çalan parçayı okuyamaz ve oynatmayı kontrol edemez. Zaman çizelgesi, yalnızca seçilen şarkının senkronize sözlerini önizlemek içindir. YouTube Music entegrasyonu için daha sonra Android tarafında MediaSession erişimi gerekir.

## Söz verisi
Arama ve söz verisi LRCLIB API üzerinden alınır. Sonuçların bulunması ve senkronizasyonu, ilgili kaydın LRCLIB'de mevcut olmasına bağlıdır.

## Dosyalar
- `index.html`: Uygulama arayüzü
- `styles.css`: Görsel tasarım
- `app.js`: Şarkı arama ve söz zamanlama mantığı
- `.github/workflows/pages.yml`: GitHub Pages dağıtımı