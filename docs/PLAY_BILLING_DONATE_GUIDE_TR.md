# OmniAtmos — Google Play Bağış (In-App Tip) Kurulum Rehberi

Bu rehber, uygulamaya eklenen **Google Play Billing 8.3.0** destekli gönüllü bağış modalının Play Console'da nasıl aktif edileceğini özetler.

---

## 1. Tanımlı Ürün Kimlikleri (Consumable / Tek Seferlik)

Uygulama içinde `DonationTier` ile birebir eşleşen 3 adet tüketilebilir (*consumable*) uygulama içi ürün kimliği tanımlıdır:

| Kademe | Play Console Ürün ID'si | Önerilen Fiyat | Varsayılan Görünüm |
| :--- | :--- | :---: | :--- |
| **Sıcak Bir Kahve** | `tv_ambience_tip_small` | **\$2.99** | Giriş seviyesi destek |
| **Sıcak Destek** *(Popüler)* | `tv_ambience_tip_medium` | **\$7.99** | Öne çıkarılan orta paket |
| **Büyük Destekçi** | `tv_ambience_tip_large` | **\$19.99** | En yüksek katkı kademesi |

> **Not:** Bağlantı olmadığında veya Play Console'da ürünler henüz yayınlanmadığında uygulama bu 3 kademeyi varsayılan tutarlarıyla gösterir; Play Store aktif olduğunda her ülkenin yerel para birimindeki gerçek fiyat otomatik olarak çekilir (`ProductDetails.oneTimePurchaseOfferDetails.formattedPrice`).

---

## 2. Google Play Console Adımları

1. **Uygulama İmzalı Sürüm Yükle:** Öncelikle uygulamayı *Dahili Test (Internal Testing)* kanalına yükleyin (Play Console, billing ürünlerini aktif edebilmek için `BILLING` iznine sahip en az bir build ister; `play-billing-ktx` bu izni manifest'e otomatik ekler).
2. **Ürünleri Oluştur:**
   - Play Console → Uygulamanız → **Monetize with Play (Gelir Elde Etme) → Products → In-app products (Tek seferlik ürünler)** bölümüne girin.
   - Yukarıdaki 3 Ürün ID'sini (`tv_ambience_tip_small`, `tv_ambience_tip_medium`, `tv_ambience_tip_large`) birebir oluşturun ve **Activate (Etkinleştir)** edin.
   - Fiyat şablonlarını **\$2.99**, **\$7.99** ve **\$19.99** olarak belirleyin; Play Console diğer tüm ülkelerin yerel para birimlerini (TRY, EUR, GBP vb.) otomatik dönüştürür.
3. **Tüketilebilir (Consumable) Davranış:** Kod tarafında `DonationBillingManager.consumeDonationPurchase` her başarılı ödemeyi anında `consumeAsync` ile tüketir; böylece kullanıcılar dilediği zaman tekrar destek olmaya devam edebilir.

---

## 3. Android TV'de Yayın Öncesi Test Kontrol Listesi

1. Play Console → **Setup → License testing** ekranına kendi Google test hesabınızı ekleyin.
2. Android TV veya Google TV cihazınıza *Internal Testing* üzerinden yükleyin (Play Store hesabı test listesinde olmalıdır).
3. Ana ekranda sağ üstteki destek butonundan veya sol menüdeki **Destek Ol** butonundan bağış modalını açın:
   - Kartlarda yerel para birimi fiyatlarının göründüğünü doğrulayın.
   - *Test card, always approves* seçeneği ile ödeme akışını tamamlayın.
   - İşlem sonunda **"Cömert desteğin için çok teşekkür ederiz!"** mesajının ve **Destekçi** rozetinin göründüğünü, yeniden açıldığında tekrar satın alınabildiğini doğrulayın.
4. Play Store inceleme politikaları gereği: bağış tamamen **gönüllüdür**, hiçbir sahne/ses/özellik ödeme arkasına kilitlenmez ve abonelik içermez.
