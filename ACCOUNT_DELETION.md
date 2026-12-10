# EŞİK — Hesap ve veri silme talebi

Bu sayfa, EŞİK uygulamasına erişemeyen kullanıcıların Supabase hesabı ve ilişkili verilerinin silinmesini istemesi içindir.

## Silme talebi nasıl gönderilir?

1. Uygulamaya erişebiliyorsanız Ayarlar > Hesabımı ve Tüm Verilerimi Kalıcı Olarak Sil seçeneğini kullanın.
2. Erişemiyorsanız aşağıdaki e-posta bağlantısını açın.
3. E-postada hesap e-posta adresinizi veya uygulamada görünen kullanıcı kimliğinizi paylaşabilirsiniz. Parola, erişim token'ı veya doğrulama kodu göndermeyin.

[EŞİK hesap silme talebi gönder](mailto:salih.kurt.1511@gmail.com?subject=E%C5%9E%C4%B0K%20hesap%20silme%20talebi&body=Merhaba%2C%0A%0ASupabase%20hesab%C4%B1m%C4%B1n%20ve%20ili%C5%9Fkili%20verilerimin%20silinmesini%20talep%20ediyorum.%0A%0AE-posta%20adresim%3A%20%0A%0AUygulama%20kullan%C4%B1c%C4%B1%20kimli%C4%9Fim%3A%20)

## Silinecek veriler

Talep doğrulandıktan sonra EŞİK Supabase Auth hesabı ve bu hesaba bağlı yorumlar, kullanıcı bildirimleri, tercihler, profiller, sohbet kayıtları ve etkileşim kayıtları silinir. Veritabanındaki kullanıcı kayıtları foreign-key cascade ile kaldırılır. Genel haber içerikleri ve diğer kullanıcıların verileri korunur. Cihazdaki yerel uygulama verileri ayrıca uygulama içinden veya Android uygulama verisi temizlenerek kaldırılır.

## İşlem süresi ve istisnalar

Talepler, kimlik eşleştirmesi ve kötüye kullanım kontrolleri tamamlandıktan sonra mümkün olan en kısa sürede ve en geç 30 takvim günü içinde işleme alınır. Güvenlik veya yasal yükümlülükler nedeniyle tutulması gereken sınırlı kayıtlar varsa yalnızca gerekli süre boyunca saklanır. Yedekler ve hizmet sağlayıcıların güvenlik kayıtları kendi saklama süreçlerine tabi olabilir.

## İletişim

EŞİK geliştiricisi: Salih Kurt  
E-posta: salih.kurt.1511@gmail.com  
Gizlilik politikası: https://github.com/slhkurt/ESIK/blob/main/PRIVACY.md

Bu sayfa Google Play hesap ve veri silme talepleri için dışarıdan erişilebilir başvuru yolu sağlar.
