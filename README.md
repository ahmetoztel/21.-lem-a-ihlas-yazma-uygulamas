# 21.-lem-a-ihlas-yazma-uygulamas

**Hatt-ı Nur**: Risale-i Nur'u Osmanlıca yazarak çalışmak için Android tablet uygulaması. Sayfadaki yazı açık gri görünür, kalemle üzerinden geçilir.

![Ekranlar](ekranlar.png)

- İhlas Risalesi (21. Lem'a) uygulamanın içindedir: el yazması rık'a, iri rık'a, iri nesih.
- Diğer kitapların metni, açılan bölüm risale.online'dan indirilerek alınır ve tablette saklanır.

## Derleme

JDK 17+, Gradle 8.14 ve Android SDK 36 gerekir. SDK yolunu `local.properties` dosyasına yazın (`sdk.dir=...`).

    gradle testReleaseUnitTest assembleRelease

İmza anahtarı depoda değildir. Kendi anahtarınız için kök dizine `imza.properties` koyun (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`; `storeFile` yolu `app/` klasörüne göredir). Dosya yoksa hata ayıklama anahtarı kullanılır.
Tabletteki uygulama ancak aynı anahtarla imzalanmış sürümle, yazılanlar silinmeden güncellenir.

Örnek sayfa isteyen testler `KUL`, canlı indirme testi `CANLI` ortam değişkeni yoksa atlanır.

## Kaynaklar

El yazması: 1366 (hicrî) tarihli Asâ-yı Mûsâ nüshası, archive.org. Yazı tipleri: Amiri ve Aref Ruqaa (SIL OFL; lisanslar `app/src/main/assets` içinde). Aref Ruqaa'ya ڭ harfi eklenmiştir (`tools/rika_kef.py`).
