# TV Ambience — Hibrit Uzaktan Medya & Katalog Rehberi

Bu rehber, **TV Ambience** uygulamasında APK boyutunu büyütmeden **Cloudflare R2 + GitHub** üzerinden yeni 2K resimler, döngülü 1080p MP4 videolar ve Suno müzikleri yayınlamak için kullanılır.

---

## 1. Altyapı Özeti

* **Çevrimdışı Çekirdek (APK İçi):** Mevcut 16 tema × 10+ resim (`app/src/main/assets/`) her zaman cihazda kalır. TV'de internet olmasa bile uygulama eksiksiz çalışır.
* **Cloudflare R2 Medya Deposu:**
  * Bucket adı: **`tvambience-media`** (Konum: Eastern Europe / EEUR)
  * Aktif Public URL: **`https://pub-f8b15cfc24a40bd84259fa4d3efb6e2.r2.dev`**
  * S3 API: `https://a6a5461b2fbb4fd9ea960e4407a1b596.r2.cloudflarestorage.com/tvambience-media`
  * *Not (Google Play Yayını İçin):* `r2.dev` herkese açık geliştirme adresi test ve erken kullanım için hazırdır; yüksek kullanıcı sayısına çıkıldığında Cloudflare üzerinde bir alan adı bağlayıp `remote/remote_catalog.json` içindeki `mediaBaseUrl` alanını güncellemek yeterlidir (uygulama güncellemesi gerekmez).
* **GitHub Uzaktan Katalog:**
  * Dosya: [`remote/remote_catalog.json`](../remote/remote_catalog.json)
  * Birincil CDN adresi: `https://cdn.jsdelivr.net/gh/Faysoftr/tvambience@main/remote/remote_catalog.json`
  * Yedek adres: `https://raw.githubusercontent.com/Faysoftr/tvambience/main/remote/remote_catalog.json`

---

## 2. R2 Klasör Yapısı

`tvambience-media` bucket'ının içine şu düzenli klasörleri açıp dosyaları sürükle-bırak ile yükleyebilirsiniz:

* `images/` — Ekstra 2K WebP veya JPEG sahne görselleri (örn. `images/warm_fire_11.webp`)
* `thumbs/` — Kart küçük resimleri (`1280x720` WebP, hızlı listeleme için; boş bırakılırsa `visualUri` kullanılır)
* `videos/` — 1080p döngülü MP4 videolar (örn. `videos/fireplace_4k_loop.mp4`)
* `audio/` — Suno'dan indirdiğiniz `.m4a` veya `.mp3` müzikler (örn. `audio/warm_fire_suno_01.m4a`)

---

## 3. Video ve Resim Optimizasyon Komutları (FFmpeg)

Uygulamadaki `ExoPlayer` **disk önbelleği (`250 MB`)** kullandığı için bir video veya müzik ilk kez açıldıktan sonra TV'de önbelleğe alınır ve döngü boyunca tekrar internet harcamaz. Akıcı başlangıç için yükleyeceğiniz videoları şu şekilde hazırlayın:

### 1080p Döngülü Sessiz Arka Plan Videosu (~15–30 sn, `faststart`)
```bash
ffmpeg -i ham_video.mp4 -c:v libx264 -profile:v high -level 4.1 -pix_fmt yuv420p -r 30 -b:v 4500k -maxrate 6000k -bufsize 9000k -an -movflags +faststart cikti_loop.mp4
```

### 2K Resmi Hafif WebP'ye Çevirme (~150–250 KB)
```bash
ffmpeg -i sahne.jpg -vf "scale='min(2560,iw)':-1" -c:v libwebp -quality 85 sahne.webp
```

---

## 4. `remote/remote_catalog.json` Nasıl Güncellenir?

Dosyada 3 ana liste bulunur:
1. **`extraScenes`**: Var olan 16 temaya ekstra resim veya video sahne ekler (TV'de internet yoksa otomatik gizlenir).
2. **`extraMusicTracks`**: Seçilen temalardaki tüm sahnelere yeni Suno müziği ekler.
3. **`categories`**: Uygulamaya sıfırdan yepyeni temalar ekler.

İsterseniz göreli yol (örn. `"images/warm_fire_11.webp"` -> otomatik olarak `mediaBaseUrl` ile birleşir) veya tam `https://...` adresi yazabilirsiniz. Ses için lokal APK içindeki sesleri (`"asset:///media/audio/ambience_fire.m4a"`) de aynen kullanabilirsiniz.

### Örnek `remote_catalog.json`
```json
{
  "version": 1,
  "mediaBaseUrl": "https://pub-f8b15cfc24a40bd84259fa4d3efb6e2.r2.dev",
  "categories": [],
  "extraScenes": [
    {
      "categoryId": "warm_fire",
      "id": "warm_fire_remote_video_01",
      "title": "Kış Gecesi Taş Şömine (Canlı)",
      "subtitle": "Gerçekçi alev hareketiyle canlı taş şömine döngüsü",
      "visualType": "VIDEO",
      "visualUri": "videos/fireplace_loop_01.mp4",
      "thumbnailUri": "thumbs/fireplace_loop_01.webp",
      "ambienceAudioUri": "asset:///media/audio/ambience_fire.m4a",
      "ambienceLabel": "Ateş Çıtırtısı",
      "defaultAmbienceVolume": 0.75,
      "defaultMusicVolume": 0.55,
      "defaultAudioMode": "BOTH",
      "accentHex": "#FF9A4A",
      "translations": {
        "en": ["Winter Stone Fireplace (Live)", "Cozy looping fireplace flames on a quiet winter evening"],
        "de": ["Winter-Steinkamin (Live)", "Gemütliche Kaminflammen in ruhiger Winternacht"]
      }
    }
  ],
  "extraMusicTracks": [
    {
      "categoryIds": ["warm_fire", "romantic"],
      "id": "suno_hearth_ember",
      "title": "Şömine Közü (Suno)",
      "assetUri": "audio/suno_hearth_ember.m4a",
      "translations": {
        "en": "Hearth Embers (Suno)",
        "de": "Kaminglut (Suno)"
      }
    }
  ]
}
```

Değişikliği yaptıktan sonra `git push origin main` yapmanız yeterlidir; TV'deki uygulamalar bir sonraki açılışta yeni sahneleri, videoları ve müzikleri otomatik olarak çeker.
