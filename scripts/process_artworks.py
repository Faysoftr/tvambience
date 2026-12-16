"""
Processes generated 16:9 artworks into Full HD (1920x1080) TV assets + 480x270 thumbnails
and writes app/src/main/assets/catalog.json (8 themes, 14 scenes).
"""

import json
from pathlib import Path
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parent.parent
BRAIN_DIR = Path(r"C:\Users\Faysoft\.gemini\antigravity\brain\b7d2571f-3030-4de5-afc2-a3f0ff1aca90")
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
IMAGE_DIR = ASSETS_DIR / "media" / "image"
THUMBS_DIR = ASSETS_DIR / "media" / "thumbs"

TARGET_W, TARGET_H = 1920, 1080
THUMB_W, THUMB_H = 480, 270


def center_crop_16_9_and_resize(src: Path, dst_full: Path, dst_thumb: Path):
    with Image.open(src) as raw:
        img = ImageOps.exif_transpose(raw).convert("RGB")
        w, h = img.size
        target_ratio = 16.0 / 9.0
        current_ratio = w / float(h)
        if current_ratio > target_ratio:
            new_w = int(round(h * target_ratio))
            left = (w - new_w) // 2
            img = img.crop((left, 0, left + new_w, h))
        elif current_ratio < target_ratio:
            new_h = int(round(w / target_ratio))
            top = (h - new_h) // 2
            img = img.crop((0, top, w, top + new_h))

        full = img.resize((TARGET_W, TARGET_H), Image.Resampling.LANCZOS)
        full.save(dst_full, format="JPEG", quality=88, progressive=True, optimize=True)

        thumb = full.resize((THUMB_W, THUMB_H), Image.Resampling.LANCZOS)
        thumb.save(dst_thumb, format="JPEG", quality=84, optimize=True)


def main():
    IMAGE_DIR.mkdir(parents=True, exist_ok=True)
    THUMBS_DIR.mkdir(parents=True, exist_ok=True)

    piano = {"id": "warm_piano", "title": "Sıcak Piyano", "assetUri": "asset:///media/audio/music_warm_piano.m4a"}
    jazz = {"id": "wine_lounge_m", "title": "Akşam Cazı", "assetUri": "asset:///media/audio/music_wine_lounge.m4a"}
    romantic_m = {"id": "romantic_soft", "title": "Romantik Melodi", "assetUri": "asset:///media/audio/music_romantic.m4a"}
    chill_m = {"id": "chill_summer", "title": "Sahil Chill", "assetUri": "asset:///media/audio/music_chill_summer.m4a"}
    dance_m = {"id": "dance_beat", "title": "Deep House Ritim", "assetUri": "asset:///media/audio/music_dance_beat.m4a"}

    artworks = [
        # (scene_id, source_filename)
        ("warm_fire_01", "warm_fire_01_1797405050385.jpg"),
        ("warm_fire_02", "warm_fire_02_1797405057517.jpg"),
        ("winter_snow_01", "winter_snow_01_1797405051126.jpg"),
        ("sea_summer_01", "sea_summer_01_1797405049068.jpg"),
        ("sea_summer_02", "sea_summer_02_1797405059617.jpg"),
        ("sea_summer_03", "sea_summer_03_1797405071530.jpg"),
        ("spring_nature_01", "spring_nature_01_1797405051400.jpg"),
        ("wine_lounge_01", "wine_lounge_01_1797405052497.jpg"),
        ("romantic_01", "romantic_01_1797405061348.jpg"),
        ("romantic_02", "romantic_02_1797405069324.jpg"),
        ("dance_party_01", "dance_party_01_1797405053876.jpg"),
        ("fantasy_realms_01", "fantasy_realms_01_1797405058624.jpg"),
        ("fantasy_realms_02", "fantasy_realms_03_1797405071062.jpg"),
        ("fantasy_realms_03", "fantasy_realms_04_1797405091152.jpg"),
    ]

    for scene_id, src_name in artworks:
        src_path = BRAIN_DIR / src_name
        if not src_path.exists():
            raise FileNotFoundError(f"Missing generated source artwork: {src_path}")
        dst_full = IMAGE_DIR / f"{scene_id}.jpg"
        dst_thumb = THUMBS_DIR / f"{scene_id}.jpg"
        center_crop_16_9_and_resize(src_path, dst_full, dst_thumb)
        print(f"Processed {scene_id} -> {dst_full.name} ({dst_full.stat().st_size // 1024} KB)")

    def img_scene(scene_id, title, subtitle, amb_uri, amb_label, amb_vol, tracks, mus_vol, mode, accent):
        return {
            "id": scene_id,
            "title": title,
            "subtitle": subtitle,
            "visualType": "IMAGE",
            "visualUri": f"file:///android_asset/media/image/{scene_id}.jpg",
            "thumbnailUri": f"file:///android_asset/media/thumbs/{scene_id}.jpg",
            "ambienceAudioUri": amb_uri,
            "ambienceLabel": amb_label,
            "defaultAmbienceVolume": amb_vol,
            "musicTracks": tracks,
            "defaultMusicVolume": mus_vol,
            "defaultAudioMode": mode,
            "accentHex": accent,
        }

    catalog = {
        "version": 3,
        "categories": [
            {
                "id": "warm_fire",
                "title": "Sıcak & Şömine",
                "subtitle": "Odun çıtırtısı ve sıcak akşam ışığı",
                "iconKey": "FIREPLACE",
                "accentHex": "#FF9A4A",
                "scenes": [
                    img_scene(
                        "warm_fire_01",
                        "Taş Şömine Ateşi",
                        "Ahşap dağ evinde korlaşan meşe kütükleri ve sıcak alevler",
                        "asset:///media/audio/ambience_fire.m4a",
                        "Ateş Çıtırtısı",
                        0.8,
                        [piano, jazz],
                        0.45,
                        "AMBIENCE_ONLY",
                        "#FF9A4A",
                    ),
                    img_scene(
                        "warm_fire_02",
                        "Yıldızlı Gece Kamp Ateşi",
                        "Çam ormanı açıklığında yıldızların altında çıtırdayan kamp ateşi",
                        "asset:///media/audio/ambience_fire.m4a",
                        "Kamp Ateşi",
                        0.85,
                        [piano],
                        0.4,
                        "BOTH",
                        "#FF7F3F",
                    ),
                ],
            },
            {
                "id": "winter_snow",
                "title": "Kış & Kar",
                "subtitle": "Sessiz kar yağışı ve dağ evi sıcaklığı",
                "iconKey": "WINTER",
                "accentHex": "#78B8FF",
                "scenes": [
                    img_scene(
                        "winter_snow_01",
                        "Karlı Dağ Kulübesi",
                        "Mavi alacakaranlıkta yağan kar ve pencerelerden süzülen altın ışık",
                        "asset:///media/audio/ambience_wind_snow.m4a",
                        "Kış Rüzgarı",
                        0.7,
                        [piano],
                        0.55,
                        "BOTH",
                        "#78B8FF",
                    ),
                ],
            },
            {
                "id": "sea_summer",
                "title": "Deniz & Yaz",
                "subtitle": "Gün batımı dalgaları ve yaz esintisi",
                "iconKey": "SEA",
                "accentHex": "#4CD4C0",
                "scenes": [
                    img_scene(
                        "sea_summer_01",
                        "Akdeniz Altın Gün Batımı",
                        "Sakin kayalık koyda ufka vuran sıcak altın güneş ışığı",
                        "asset:///media/audio/ambience_ocean.m4a",
                        "Dalga Sesi",
                        0.85,
                        [chill_m],
                        0.45,
                        "AMBIENCE_ONLY",
                        "#FFAA5C",
                    ),
                    img_scene(
                        "sea_summer_02",
                        "Turkuaz Tropik Lagün",
                        "Beyaz kumsal, palmiye gölgeleri ve berrak turkuaz sular",
                        "asset:///media/audio/ambience_ocean.m4a",
                        "Kumsal Dalgaları",
                        0.75,
                        [chill_m],
                        0.55,
                        "BOTH",
                        "#4CD4C0",
                    ),
                    img_scene(
                        "sea_summer_03",
                        "Ay Işığında Gece Denizi",
                        "Yıldızlı yaz gecesinde sakin dalgalar üzerinde gümüş yakamoz",
                        "asset:///media/audio/ambience_ocean.m4a",
                        "Gece Dalgaları",
                        0.75,
                        [romantic_m, chill_m],
                        0.5,
                        "BOTH",
                        "#68B0FF",
                    ),
                ],
            },
            {
                "id": "spring_nature",
                "title": "Bahar & Doğa",
                "subtitle": "Yağmur sonrası orman ve doğa ferahlığı",
                "iconKey": "NATURE",
                "accentHex": "#78D88A",
                "scenes": [
                    img_scene(
                        "spring_nature_01",
                        "Yağmur Sonrası Zümrüt Orman",
                        "Yosunlu ağaçlar arasından süzülen sabah ışığı ve dere sisi",
                        "asset:///media/audio/ambience_forest.m4a",
                        "Orman & Kuşlar",
                        0.8,
                        [piano, chill_m],
                        0.45,
                        "BOTH",
                        "#78D88A",
                    ),
                ],
            },
            {
                "id": "wine_lounge",
                "title": "Şarap & Lounge",
                "subtitle": "Loş akşam atmosferi ve caz ritimleri",
                "iconKey": "WINE",
                "accentHex": "#D9607A",
                "scenes": [
                    img_scene(
                        "wine_lounge_01",
                        "Şarap & Gece Şehir Manzarası",
                        "Mum ışığında şarap kadehleri ve yağmurlu cam ardında şehir ışıkları",
                        "asset:///media/audio/ambience_rain.m4a",
                        "Camda Yağmur",
                        0.4,
                        [jazz, romantic_m],
                        0.75,
                        "BOTH",
                        "#D9607A",
                    ),
                ],
            },
            {
                "id": "romantic",
                "title": "Romantik",
                "subtitle": "Yıldızlı gece ışıkları ve dingin melodiler",
                "iconKey": "ROMANTIC",
                "accentHex": "#FF80A8",
                "scenes": [
                    img_scene(
                        "romantic_01",
                        "Dilek Fenerleri ve Göl",
                        "Alacakaranlık gökyüzüne yükselen yüzlerce sıcak ışık feneri",
                        "asset:///media/audio/ambience_rain.m4a",
                        "Sakin Gece",
                        0.35,
                        [romantic_m, piano],
                        0.7,
                        "MUSIC_ONLY",
                        "#FFB37A",
                    ),
                    img_scene(
                        "romantic_02",
                        "Dolunaylı Romantik İskele",
                        "Gül-mor bulutları yansıtan durgun dağ gölü ve ahşap iskele feneri",
                        "asset:///media/audio/ambience_ocean.m4a",
                        "Durgun Su",
                        0.45,
                        [romantic_m],
                        0.7,
                        "BOTH",
                        "#FF80A8",
                    ),
                ],
            },
            {
                "id": "dance_party",
                "title": "Dans & Parti",
                "subtitle": "Neon ritimler ve enerjik gece ambiyansı",
                "iconKey": "DANCE",
                "accentHex": "#52D1FF",
                "scenes": [
                    img_scene(
                        "dance_party_01",
                        "Neon Gökdelen Terası",
                        "Siber şehir manzarasına bakan cyan ve magenta neon teras atmosferi",
                        "",
                        "",
                        0.0,
                        [dance_m, chill_m],
                        0.8,
                        "MUSIC_ONLY",
                        "#52D1FF",
                    ),
                ],
            },
            {
                "id": "fantasy_realms",
                "title": "Fantastik Alemler",
                "subtitle": "Hayret verici büyülü ve kozmik dünyalar",
                "iconKey": "FANTASY",
                "accentHex": "#B388FF",
                "scenes": [
                    img_scene(
                        "fantasy_realms_01",
                        "Gökyüzü Adaları",
                        "Altın bulut denizi üzerinde süzülen beyaz mermer tapınaklar ve şelaleler",
                        "asset:///media/audio/ambience_forest.m4a",
                        "Gökyüzü Esintisi",
                        0.55,
                        [romantic_m, piano],
                        0.7,
                        "BOTH",
                        "#FFD180",
                    ),
                    img_scene(
                        "fantasy_realms_02",
                        "Kozmik Bulutsu Gözlemevi",
                        "Turkuaz, altın ve magenta galaksi bulutsusuna bakan yıldızlı gök hisarı",
                        "asset:///media/audio/ambience_wind_snow.m4a",
                        "Kozmik Rüzgar",
                        0.45,
                        [romantic_m, piano],
                        0.75,
                        "BOTH",
                        "#B388FF",
                    ),
                    img_scene(
                        "fantasy_realms_03",
                        "Batık Atlantis Tapınağı",
                        "Işıldayan mercanlar ve manta vatozları arasında derin deniz tapınağı",
                        "asset:///media/audio/ambience_ocean.m4a",
                        "Derin Okyanus",
                        0.6,
                        [romantic_m, chill_m],
                        0.65,
                        "BOTH",
                        "#40E0D0",
                    ),
                ],
            },
        ],
    }

    catalog_path = ASSETS_DIR / "catalog.json"
    catalog_path.write_text(json.dumps(catalog, ensure_ascii=False, indent=2), encoding="utf-8")
    total = sum(len(c["scenes"]) for c in catalog["categories"])
    print(f"Wrote catalog.json: {len(catalog['categories'])} categories, {total} scenes.")


if __name__ == "__main__":
    main()
