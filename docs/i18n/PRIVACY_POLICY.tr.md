# SayaçLens — Gizlilik Politikası

**Son Güncelleme:** 2026-12-03 · **Paket Kimliği:** `io.appfactory.meterlens`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Önce Cihaz İçi Sayaç OCR ve Analitik
Kamera sayaç OCR (7-segment LCD ve tamburlu sayaç sınıflandırması), tüketim normalleştirme, tarife tahmini, kaçak anormallik tespiti, SHA-256 fotoğraf kanıtı özetleme ve PDF itiraz dosyası oluşturma işlemleri **%100 cihazınızda çalışır**. Sayaç fotoğrafları ve kamera kareleri telefonunuzdan asla çıkmaz.

## 2. Sıfır Reklam ve Sıfır İzleyici
SayaçLens içinde **hiçbir reklam SDK\'sı**, **hiçbir davranışsal analitik** ve **hiçbir üçüncü taraf izleme kütüphanesi** bulunmaz.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Sürümü)
Açık kaynaklı `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılır) **`INTERNET` ve `ACCESS_NETWORK_STATE` izinlerini tamamen kaldırır**. Tüm sayaçlar, okumalar, tarifeler, fotoğraf kanıtları ve CSV/JSON dışa aktarımları yalnızca yerel cihaz depolamasında tutulur.

## 4. İsteğe Bağlı Bulut Eşitleme (`play` Sürümü)
Hesap girişi tamamen isteğe bağlıdır. Google Play sürümünde Google ile oturum açmayı seçerseniz yalnızca sayaçlarınız, okumalarınız, tarifeleriniz ve özet sayaçlarınız yalıtılmış bulut alanınıza (`/tenants/meter-lens/users/{uid}/...`) eşitlenir. Ham fotoğraf kanıtları, kişisel iletişim bilgileri veya faturalandırma yetki alanları asla yüklenmez. **Ayarlar** içinden tek dokunuşla oturumu kapatabilirsiniz.

## 5. Yerel Depolama Kontrolü ve Veri Taşınabilirliği
Verileriniz üzerinde her zaman tam kontrole sahipsiniz:
- Doğrudan **Ayarlar** üzerinden **ECAS CSV** veya tam **JSON yedek** anlık görüntüleriyle verileri içe ve dışa aktarın.
- Kendi kayıtlarınız için zaman damgalı **Fotoğraf Kanıtlı PDF İtiraz Raporlarını** yerel olarak dışa aktarın.
- Uygulama içinden dilediğiniz zaman tekil okumaları, sayaçları veya tarifeleri silin.

## 6. Bilgilendirme Amaçlı Kullanım Uyarısı
SayaçLens tüketim analizlerini, fatura tahminlerini ve kaçak/bekleme uyarılarını yalnızca bilgilendirme ve kişisel kayıt tutma amacıyla sunar — resmi faturalandırma ölçümü veya profesyonel tesisat/elektrik muayenesi **değildir**. Her zaman fiziksel sayaç kadranlarını ve resmi kurum faturalarını doğrulayın.
