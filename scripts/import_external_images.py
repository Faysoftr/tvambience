"""
Imports high-resolution 16:9 images from an external directory (default: G:\tvambience_images)
into TV Ambience assets (1920x1080 Full HD + 480x270 thumbs) and appends new scenes to
app/src/main/assets/catalog.json idempotently.

Usage:
    python scripts/import_external_images.py [source_dir]
"""

import json
import sys
from pathlib import Path
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parent.parent
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
IMAGE_DIR = ASSETS_DIR / "media" / "image"
THUMBS_DIR = ASSETS_DIR / "media" / "thumbs"
CATALOG_PATH = ASSETS_DIR / "catalog.json"

TARGET_W, TARGET_H = 1920, 1080
THUMB_W, THUMB_H = 480, 270
IMAGE_EXTS = {".jpg", ".jpeg", ".png", ".webp"}

PREFIX_TO_CATEGORY = [
    ("yilbasi_noel_", "christmas"),
    ("christmas_", "christmas"),
    ("uzay_", "space"),
    ("space_", "space"),
    ("yanardag_", "volcano"),
    ("volcano_", "volcano"),
    ("manzara_", "landscapes"),
    ("landscapes_", "landscapes"),
    ("sevimli_hayvanlar_", "cute_animals"),
    ("cute_animals_", "cute_animals"),
    ("yirtici_hayvanlar_", "wild_predators"),
    ("wild_predators_", "wild_predators"),
    ("yirtici_kuslar_", "birds_of_prey"),
    ("birds_of_prey_", "birds_of_prey"),
    ("sevimli_kuslar_", "cute_birds"),
    ("cute_birds_", "cute_birds"),
    ("fantastik_alemler_", "fantasy_realms"),
    ("fantasy_realms_", "fantasy_realms"),
    ("sicak_ve_somine_", "warm_fire"),
    ("warm_fire_", "warm_fire"),
    ("kis_ve_kar_", "winter_snow"),
    ("winter_snow_", "winter_snow"),
    ("deniz_ve_yaz_", "sea_summer"),
    ("sea_summer_", "sea_summer"),
    ("bahar_ve_doga_", "spring_nature"),
    ("spring_nature_", "spring_nature"),
    ("sarap_ve_lounge_", "wine_lounge"),
    ("wine_lounge_", "wine_lounge"),
    ("romantik_", "romantic"),
    ("romantic_", "romantic"),
    ("dans_ve_parti_", "dance_party"),
    ("dance_party_", "dance_party"),
]

CURATED_METADATA = {
    "fantastik_alemler_01_yuzen_kutuphane": (
        "Yüzen Kütüphane",
        "Güneş ışığı süzülen dev mağarada mermer merdivenler, şelaleler ve uçan fenerler",
        "#FFD180",
    ),
    "fantastik_alemler_02_lav_ve_yildizlar": (
        "Lav ve Yıldızlar Diyarı",
        "Samanyolu altında parlayan lav nehirleri ve biyolüminesan kristaller",
        "#FF8A65",
    ),
    "fantastik_alemler_03_denizalti_sehri": (
        "Cam Kubbeli Denizaltı Şehri",
        "Derin okyanus tabanında altın ışıklı cam kubbeler ve deniz canlıları",
        "#40E0D0",
    ),
    "fantastik_alemler_04_ruya_treni": (
        "Rüya Treni ve Bulut Denizi",
        "Gün batımı bulutları üzerinde kristal raylarda süzülen büyülü tren",
        "#FFAB91",
    ),
    "fantastik_alemler_05_kristal_orman": (
        "Biyolüminesan Kristal Orman",
        "Parlayan turkuaz ve mor dev kristaller, ateşböcekleri ve büyülü sis",
        "#5CE0D2",
    ),
    "fantastik_alemler_06_aurora_katedrali": (
        "Kuzey Işıkları Katedrali",
        "Donmuş fiyort üzerinde aurora ışıkları altında yükselen buz katedrali",
        "#B388FF",
    ),
    "sicak_ve_somine_01_iskandinav_evi": (
        "İskandinav Şömine Evi",
        "Kış gecesinde taş şömine ve mum ışığıyla aydınlanan sıcak ahşap salon",
        "#FF9A4A",
    ),
    "sicak_ve_somine_02_mum_kosesi": (
        "Sıcak Mum Köşesi",
        "Ahşap şömine köşesinde altın bokeh ve sıcak mum ışıkları",
        "#FFB366",
    ),
    "deniz_ve_yaz_01_biyoluminesans_kumsal": (
        "Biyolüminesan Gece Kumsalı",
        "Yıldızlı yaz gecesinde mavi ışıkla parlayan sakin tropik dalgalar",
        "#4CC9F0",
    ),
    "kis_ve_kar_01_kuzey_isiklari": (
        "Kuzey Işıkları ve Buzlu Göl",
        "Karlı zirveler arasında donmuş göle yansıyan zümrüt ve mor aurora",
        "#68F0C4",
    ),
    "kis_ve_kar_02_pencereden_kar": (
        "Pencereden Kar Yağışı",
        "Sıcak ahşap kulübeden mavi alacakaranlıktaki karlı ormana bakış",
        "#78B8FF",
    ),
    "kis_ve_kar_03_karli_koy_fenerleri": (
        "Karlı Orman Fenerleri",
        "Sessiz karlı sedir ormanı patikasında parlayan sıcak taş fenerler",
        "#89C4FF",
    ),
    "kis_ve_kar_04_buzlu_alp_golu": (
        "Alp Gölü Kış Şafağı",
        "Gün doğumunda pastel pembe zirveleri yansıtan cam gibi donmuş göl",
        "#A8D4FF",
    ),
    "bahar_ve_doga_01_kiraz_cicekleri": (
        "Kiraz Çiçekleri Göleti",
        "Sakin ayna gölet kıyısında altın bahar ışığında açan sakura ağaçları",
        "#FF99C8",
    ),
    "bahar_ve_doga_02_lavanta_tarlasi": (
        "Lavanta Tarlaları Gün Batımı",
        "Provence tepelerinde sıcak gün batımına uzanan mor lavanta sıraları",
        "#C38FFF",
    ),
    "bahar_ve_doga_03_bambu_ormani": (
        "Sisli Bambu Ormanı",
        "Yüksek yeşil bambular arasından süzülen altın sabah ışığı ve yosunlu patika",
        "#78D88A",
    ),
    "bahar_ve_doga_04_zumrut_selale": (
        "Zümrüt Şelale Lagünü",
        "Bahar çiçekleri ve eğrelti otları arasında berrak lagüne dökülen şelale",
        "#5CE09C",
    ),
    "sarap_ve_lounge_01_toskana_mahzeni": (
        "Toskana Taş Şarap Mahzeni",
        "Yıllanmış meşe fıçılar ve sıcak kehribar duvar ışıklarıyla taş mahzen",
        "#D9607A",
    ),
    "sarap_ve_lounge_02_caz_kulubu": (
        "Loş Caz Kulübü",
        "Kadife koltuklar, sıcak spot ışıkları ve kuyruklu piyano köşesi",
        "#E08A5E",
    ),
    "sarap_ve_lounge_03_speakeasy_kose": (
        "Amber Speakeasy Köşesi",
        "Edison ampuller, deri koltuk ve ceviz masada şarap karafı",
        "#C8506B",
    ),
    "sarap_ve_lounge_04_bag_evi_aksami": (
        "Bağ Evi Akşam Şarabı",
        "Toskana bağlarına bakan mum ışıklı taş terasta gün batımı ve şarap",
        "#FF8C66",
    ),
    "dans_ve_parti_01_synthwave_ufuk": (
        "Retro Synthwave Ufku",
        "80'ler neon gün batımı ızgarası, magenta ve turkuaz lazer ışınları",
        "#FF4FD8",
    ),
    "dans_ve_parti_02_disko_kuresi": (
        "Kristal Disko Işıkları",
        "Gece yarısı dans salonunda altın, mor ve cyan ışık saçan disko küresi",
        "#52D1FF",
    ),
    "dans_ve_parti_03_neon_tokyo_yagmuru": (
        "Yağmurlu Neon Sokak",
        "Yağmur sonrası ıslak zemine yansıyan pembe ve elektrik mavisi neonlar",
        "#7C8BFF",
    ),
    "romantik_01_mum_isigi_balkon": (
        "Mum Işıklı Gece Balkonu",
        "Yıldızlı Akdeniz koyuna bakan ince perdeli ve mum ışıklı teras",
        "#FF99B8",
    ),
    "romantik_02_paris_terasi": (
        "Alacakaranlık Çatı Terası",
        "Sıcak peri ışıkları, güller ve pastel mor gün batımı altında çatı terası",
        "#F58FB0",
    ),
    "fantastik_alemler_07_altin_ejderha_vadisi": (
        "Altın Ejderha Vadisi",
        "Altın saatlerde dev ejderha heykelleri ve zümrüt bulutlara dökülen şelaleler",
        "#FFD180",
    ),
    "fantastik_alemler_08_zaman_saati_kulesi": (
        "Zaman Saati Kulesi",
        "Yıldız tozları arasında dönen dev altın çarklar ve büyülü vitray ışığı",
        "#FFC166",
    ),
    "fantastik_alemler_09_dev_mantar_koyu": (
        "Dev Mantar Köyü",
        "Parlayan dev mantarlar içine kurulmuş ışıklı masal köyü ve ateşböcekleri",
        "#5CE0D2",
    ),
    "sicak_ve_somine_03_col_kamp_atesi": (
        "Çöl Kanyonu Kamp Ateşi",
        "Samanyolu altında kızıl kumtaşı kanyonunu aydınlatan sıcak kamp ateşi",
        "#FF8A47",
    ),
    "sicak_ve_somine_04_kutuphane_sominesi": (
        "Kütüphane Şöminesi",
        "Ahşap kitaplıklar, deri koltuk ve mermer şömine başında gece sıcaklığı",
        "#FF9A4A",
    ),
    "sicak_ve_somine_05_modern_cam_somine": (
        "Modern Cam Şömine",
        "Yağmurlu şehir manzarasına karşı geniş camlı çağdaş şömine alevleri",
        "#FFB366",
    ),
    "kis_ve_kar_05_buz_magarasi": (
        "Mavi Buz Mağarası",
        "İzlanda buzul mağarasında yarı saydam turkuaz ışık ve kristal kemerler",
        "#66D9FF",
    ),
    "kis_ve_kar_06_karli_dag_koyu": (
        "Karlı Alp Köyü Akşamı",
        "Alacakaranlıkta karlı dağ eteğinde ışıkları yanan sıcak dağ evleri",
        "#78B8FF",
    ),
    "kis_ve_kar_07_fiyort_alacakaranlik": (
        "Norveç Fiyordu Kış Gecesi",
        "Karlı sarp kayalıklar arasında ayna gibi suya yansıyan fiyort ışıkları",
        "#89C4FF",
    ),
    "deniz_ve_yaz_02_ege_koyu_terasi": (
        "Ege Koyu ve Begonviller",
        "Pembe begonvillerle çevrili taş terastan turkuaz Ege koyuna bakış",
        "#4CD4C0",
    ),
    "deniz_ve_yaz_03_deniz_feneri_gun_batimi": (
        "Deniz Feneri Gün Batımı",
        "Kızıl gün batımında kayalık burundan okyanusa ışık saçan beyaz fener",
        "#FF9A62",
    ),
    "deniz_ve_yaz_04_maldivler_iskelesi": (
        "Tropik Okyanus İskelesi",
        "Pastel gün doğumunda cam gibi turkuaz lagüne uzanan ahşap iskele",
        "#5CE0D2",
    ),
    "bahar_ve_doga_05_nilufer_goleti": (
        "Nilüfer Göleti Sabahı",
        "Söğüt dalları altında pembe nilüfer çiçekleriyle kaplı durgun gölet",
        "#8FE09C",
    ),
    "bahar_ve_doga_06_cicekli_yayla": (
        "Çiçekli Dağ Yaylası",
        "Sisli yeşil tepeler altında rengarenk kır çiçekleriyle bezeli bahar yaylası",
        "#78D88A",
    ),
    "bahar_ve_doga_07_yosunlu_dere": (
        "Yosunlu Orman Deresi",
        "Zümrüt orman içinde yosunlu taşlar üzerinden akan ipeksi bahar deresi",
        "#5CE09C",
    ),
    "sarap_ve_lounge_05_penthouse_yagmur": (
        "Yağmurlu Penthouse Lounge",
        "Yağmurlu cam ardında gece şehir ışıkları ve mum ışığında şarap kadehleri",
        "#D9607A",
    ),
    "sarap_ve_lounge_06_plak_kosesi": (
        "Vintage Plak & Şarap Köşesi",
        "Sıcak lambalı tüplü amfi, dönen plak ve kehribar ışıklı dinlenme köşesi",
        "#E08A5E",
    ),
    "sarap_ve_lounge_07_yagmurlu_kafe": (
        "Yağmurlu Gece Kafesi",
        "Yağmurlu sokak lambalarına bakan sıcak pirinç avizeli akşam kafesi",
        "#C8506B",
    ),
    "romantik_03_sahilde_gun_batimi": (
        "Kumsalda Altın Gün Batımı",
        "Pastel pembe gökyüzünü yansıtan sakin kumsalda iki sıcak fener",
        "#FF99B8",
    ),
    "romantik_04_yildizli_gol_kayigi": (
        "Yıldızlı Gölde Gece Kayığı",
        "Samanyolu altında ayna gibi dağ gölünde fenerli ahşap kayık",
        "#B388FF",
    ),
    "romantik_05_atesbocegi_ormani": (
        "Ateşböcekleri Ormanı",
        "Derin lacivert yaz alacakaranlığında yüzlerce altın ateşböceği",
        "#FFD180",
    ),
    "dans_ve_parti_04_lazer_kulup": (
        "Lazer Işıklı Gece Kulübü",
        "Sisli elektronik müzik salonunda cyan, mor ve magenta lazer şöleni",
        "#52D1FF",
    ),
    "dans_ve_parti_05_neon_tunel": (
        "Sonsuz Neon Tünel",
        "Islak zemine yansıyan turkuaz ve pembe geometrik neon ışık halkaları",
        "#FF4FD8",
    ),
    "dans_ve_parti_06_festival_gecesi": (
        "Gece Festival Işıkları",
        "Yıldızlı yaz gecesinde altın, magenta ve cyan festival sahne ışıkları",
        "#A970FF",
    ),
    "yilbasi_noel_01_somine_ve_agac": (
        "Yılbaşı Ağacı & Şömine",
        "Işıklı çam ağacı, taş şömine ve dışarıda yağan kar eşliğinde sıcak yılbaşı gecesi",
        "#E63946",
    ),
    "yilbasi_noel_02_karli_yilbasi_koyu": (
        "Karlı Yılbaşı Köyü",
        "Mavi alacakaranlıkta dev yılbaşı ağacı ve ışıl ışıl ahşap pazar kulübeleri",
        "#FFB703",
    ),
    "yilbasi_noel_03_pencereden_kar_ve_isik": (
        "Yılbaşı Penceresi & Kar",
        "Çam çelenkleri ve altın ışıklar arasından karlı kış ormanına sıcak bakış",
        "#E63946",
    ),
    "yilbasi_noel_04_kuzey_kutbu_kulubesi": (
        "Kuzey Kutbu Kulübesi",
        "Çam ormanı içinde altın yılbaşı ışıklarıyla süslü karlı kütük evi",
        "#F4A261",
    ),
    "yilbasi_noel_05_altin_yilbasi_sofrasi": (
        "Altın Yılbaşı Işıkları",
        "Kırmızı-altın mumlar, çam dalları ve yumuşak yılbaşı ağacı bokeh ışıkları",
        "#FFD166",
    ),
    "yilbasi_noel_06_yilbasi_havai_fisek": (
        "Yılbaşı Gecesi Havai Fişek",
        "Karlı göl kasabası üzerinde gece yarısı altın yılbaşı havai fişek gösterisi",
        "#FFB703",
    ),
    "sevimli_hayvanlar_01_somine_kedi": (
        "Şömine Başında Uyuyan Kedi",
        "Yumuşak battaniye üzerinde şömine ışığında uyuyan tatlı sarman kedi",
        "#FFB37A",
    ),
    "sevimli_hayvanlar_02_golden_yavrusu": (
        "Çiçeklerde Golden Yavrusu",
        "Gün batımı ışığında bahar çiçekleri arasında dinlenen sevimli yavru köpek",
        "#FFC470",
    ),
    "sevimli_hayvanlar_03_tavsan_bahcesi": (
        "Papatyalı Bahçe Tavşanı",
        "Sabah güneşinde papatyalar arasında oturan pamuk yavrusu tavşan",
        "#B5EAD7",
    ),
    "sevimli_hayvanlar_04_kizil_panda": (
        "Bambu Dalında Kızıl Panda",
        "Yeşil bambu yaprakları arasında huzurla dinlenen sevimli kızıl panda",
        "#FF9B71",
    ),
    "yirtici_hayvanlar_01_savana_aslani": (
        "Savana Kralı Aslan",
        "Altın gün batımında Afrika savanasına bakan görkemli erkek aslan",
        "#FF9E44",
    ),
    "yirtici_hayvanlar_02_bengal_kaplani": (
        "Orman Deresinde Bengal Kaplanı",
        "Zümrüt yağmur ormanı içinde dere kenarında yürüyen heybetli kaplan",
        "#FF8833",
    ),
    "yirtici_hayvanlar_03_kar_leopari": (
        "Himalaya Kar Leoparı",
        "Mavi alacakaranlıkta karlı dağ sırtında bekleyen nadir kar leoparı",
        "#8ECAE6",
    ),
    "yirtici_hayvanlar_04_gece_kurdu": (
        "Ay Işığında Kutup Kurdu",
        "Yıldızlı kış vadisine bakan karlı uçurumda asil beyaz kurt",
        "#A2D2FF",
    ),
    "yirtici_kuslar_01_altin_kartal": (
        "Zirvede Kaya Kartalı",
        "Güneşli bulut denizine bakan sarp kayalıklarda görkemli altın kartal",
        "#E0B060",
    ),
    "yirtici_kuslar_02_kar_baykusu": (
        "Karlar İçinde Kutup Baykuşu",
        "Lapa lapa kar altında altın gözleriyle bekleyen bembeyaz kar baykuşu",
        "#BDE0FE",
    ),
    "yirtici_kuslar_03_gok_dogani": (
        "Kanyonda Süzülen Gökdoğan",
        "Altın kanyon göğünde kanatlarını açmış süzülen hızlı gökdoğan",
        "#F4A261",
    ),
    "yirtici_kuslar_04_orman_puhusu": (
        "Alacakaranlık Orman Puhusu",
        "Sisli meşe dalında parlayan turuncu gözleriyle heybetli puhu kuşu",
        "#DDA15E",
    ),
    "sevimli_kuslar_01_sinek_kusu": (
        "Zümrüt Sinek Kuşu",
        "Sabah güneşinde pembe çiçeklerin yanında havada süzülen minik sinek kuşu",
        "#6EE7B7",
    ),
    "sevimli_kuslar_02_yalicapkini": (
        "Gölet Kenarı Yalıçapkını",
        "Sakin orman göleti üzerinde turkuaz tüyleriyle duran zarif yalıçapkını",
        "#4CC9F0",
    ),
    "sevimli_kuslar_03_cennet_papaganlari": (
        "Renkli Cennet Papağanları",
        "Bahar dalında yan yana sokulmuş iki sevimli renkli cennet papağanı",
        "#FFAFCC",
    ),
    "sevimli_kuslar_04_kizilgerdan_bahar": (
        "Kiraz Çiçeğinde Kızılgerdan",
        "Gün doğumunda beyaz kiraz çiçeği dalında duran sevimli kızılgerdan",
        "#FFB4A2",
    ),
    "sevimli_hayvanlar_05_kedi_yavrulari": (
        "Sepette Uyuyan Yavru Kediler",
        "Sabah güneşinde hasır sepet içinde birbirine sokulmuş iki minik yavru kedi",
        "#FFB37A",
    ),
    "sevimli_hayvanlar_06_corgi_sonbahar": (
        "Sonbaharda Sevimli Corgi",
        "Altın sonbahar yaprakları arasında gülümseyerek oturan neşeli yavru Corgi",
        "#FFA95E",
    ),
    "sevimli_hayvanlar_07_su_samuru": (
        "Göl Kenarı Sevimli Su Samuru",
        "Durgun orman gölünde patilerini birleştirmiş dinlenen tatlı su samuru",
        "#80D8D0",
    ),
    "sevimli_hayvanlar_08_bebek_geyik": (
        "Çayırda Benekli Yavru Geyik",
        "Sabah sisinde kır çiçekleri arasında duran sevimli benekli karaca yavrusu",
        "#B5EAD7",
    ),
    "yirtici_hayvanlar_05_kara_panter": (
        "Yağmur Ormanında Kara Panter",
        "Gece yağmurunda parlak zümrüt gözleriyle ağaç dalında bekleyen kara panter",
        "#6C8EAD",
    ),
    "yirtici_hayvanlar_06_kutup_ayisi": (
        "Kuzey Işıklarında Kutup Ayısı",
        "Zümrüt aurora ışıkları altında buzullarda yürüyen heybetli kutup ayısı",
        "#7FD8BE",
    ),
    "yirtici_hayvanlar_07_cita_savana": (
        "Gün Batımında Savana Çitası",
        "Altın Afrika bozkırında rüzgarlı tepeden ufku izleyen zarif çita",
        "#FF9E44",
    ),
    "yirtici_hayvanlar_08_boz_ayi": (
        "Nehir Kenarında Boz Ayı",
        "Sisli dağ nehrinde sonbahar ışığında duran güçlü Alaska boz ayısı",
        "#D48C46",
    ),
    "yirtici_kuslar_05_kel_kartal": (
        "Göl Üzerinde Kel Kartal",
        "Sisli dağ gölü üzerinde kanatlarını açmış süzülen görkemli kel kartal",
        "#90C2E7",
    ),
    "yirtici_kuslar_06_pece_baykusu": (
        "Ay Işığında Peçeli Baykuş",
        "Gece sessizliğinde beyaz kanatlarıyla süzülen zarif peçeli baykuş",
        "#CBD5E1",
    ),
    "yirtici_kuslar_07_kizil_sahin": (
        "Sonbahar Zirvesinde Kızıl Şahin",
        "Kızıl sonbahar vadisine bakan yaşlı sedir dalında keskin bakışlı şahin",
        "#E09145",
    ),
    "yirtici_kuslar_08_balik_kartali": (
        "Fiyort Üzerinde Balık Kartalı",
        "Turkuaz fiyort sularının üzerinde süzülen keskin gözlü balık kartalı",
        "#68BBE3",
    ),
    "sevimli_kuslar_05_mavi_alkus": (
        "Bahar Dalında Mavi Baştankara",
        "Sarı-mavi tüyleriyle taze bahar tomurcukları arasında duran sevimli baştankara",
        "#72EFDD",
    ),
    "sevimli_kuslar_06_tukan_ormani": (
        "Tropik Ormanda Renkli Tukan",
        "Zümrüt tropik yapraklar arasında parlak gagasıyla neşeli tukan kuşu",
        "#FFD166",
    ),
    "sevimli_kuslar_07_kardinal_kar": (
        "Karlı Dalda Kırmızı Kardinal",
        "Taze karla kaplı çam dalında parlayan parlak kırmızı sevimli kardinal kuşu",
        "#FF6B6B",
    ),
    "sevimli_kuslar_08_uzun_kuyruk_bastankara": (
        "Pamuk Gibi Japon Baştankarası",
        "Kış güneşinde pembe çiçek tomurcuğunda duran bembeyaz pamuk topu kuş",
        "#FDE2E4",
    ),
    "manzara_01_pukaki_golu_zirve": (
        "Pukaki Gölü ve Alp Zirvesi",
        "Cam gibi turkuaz dağ gölüne yansıyan karlı yüksek Alp zirveleri",
        "#68BBE3",
    ),
    "manzara_02_glacier_vadisi_gun_batimi": (
        "Buzul Vadisi Altın Gün Batımı",
        "Kızıl gün batımı bulutları altında uzanan derin buzul gölü ve vadi",
        "#FF9A62",
    ),
    "manzara_03_atesli_bulutlar_golu": (
        "Kızıl Bulutlar ve Çam Gölü",
        "Turuncu alacakaranlık bulutlarını yansıtan sakin dağ gölü ve çamlar",
        "#FF7B54",
    ),
    "manzara_04_yesil_kanyon_selalesi": (
        "Zümrüt Kanyon Şelaleleri",
        "Yeşil doğa içinde sarp kayalıklardan dökülen görkemli şelaleler",
        "#52B788",
    ),
    "manzara_05_sonbahar_granit_zirveler": (
        "Sonbahar Granit Zirveleri",
        "Altın sonbahar ağaçları ve berrak dağ deresi ardında yükselen granit dağlar",
        "#E9C46A",
    ),
    "manzara_06_buyuk_kanyon_safagi": (
        "Büyük Kanyon Gün Doğumu",
        "Uçsuz bucaksız kanyon vadisi üzerinde doğan sıcak sabah güneşi",
        "#F4A261",
    ),
    "manzara_07_ayna_golu_gun_batimi": (
        "Pastel Ayna Gölü Gün Batımı",
        "Pembe, turuncu ve mavi gökyüzünü ayna gibi yansıtan uçsuz sakin göl",
        "#FFA69E",
    ),
    "manzara_08_altin_kumullar_nehir": (
        "Altın Kumullar ve Nehir",
        "Sıcak gün batımı ışığında parlayan altın kum tepeleri ve vadi nehri",
        "#FFB703",
    ),
    "manzara_09_sisli_fiyort_daglari": (
        "Sisli Fiyort Dağları",
        "Durgun fiyort suları üzerinde süzülen beyaz sisler ve yeşil dağlar",
        "#68BBE3",
    ),
    "manzara_10_selale_ve_dag_golu": (
        "Şelale ve Dağ Gölü",
        "Yemyeşil dağ yamacından adacıklı sakin göle dökülen şelale",
        "#52B788",
    ),
    "uzay_01_mavi_mor_galaksi": (
        "Mavi & Mor Galaksi",
        "Derin uzayın sonsuzluğunda parlayan mavi ve mor kozmik galaksi",
        "#7C8BFF",
    ),
    "uzay_02_samanyolu_kusagi": (
        "Samanyolu Kuşağı",
        "Karanlık gökyüzünü boydan boya saran yoğun yıldızlı Samanyolu",
        "#90A8FF",
    ),
    "uzay_03_derin_bulutsu": (
        "Derin Uzay Bulutsusu",
        "Renkli gaz ve yıldız tozu bulutlarından oluşan görkemli nebula",
        "#B388FF",
    ),
    "uzay_04_rocky_daglari_samanyolu": (
        "Zirveler Üstünde Samanyolu",
        "Yüksek dağ silüetlerinin üzerinden yükselen parlak Samanyolu galaksisi",
        "#68D8FF",
    ),
    "uzay_05_kizil_yildiz_bulutu": (
        "Kızıl Yıldız Bulutu",
        "Koyu uzay boşluğunda kızıl parıltılar saçan uzak yıldız kümesi",
        "#FF758F",
    ),
    "uzay_06_parlak_yildiz_denizi": (
        "Sonsuz Yıldız Denizi",
        "Milyonlarca ışıl ışıl yıldızın oluşturduğu derin gökyüzü manzarası",
        "#A2D2FF",
    ),
    "uzay_07_daglar_ustunde_samanyolu": (
        "Dağ Gecesi & Samanyolu",
        "Sessiz dağ zirvelerinin üzerinde parlayan berrak gece gökyüzü",
        "#7C8BFF",
    ),
    "uzay_08_kozmik_toz_galaksi": (
        "Kozmik Yıldız Sarmalı",
        "Mor ve altın tonlarda uzanan derin uzay yıldız ve nebula alanı",
        "#C77DFF",
    ),
    "uzay_09_gece_gogu_yildizlar": (
        "Kristal Yıldızlı Gece",
        "Tertemiz gece gökyüzünde parlayan binlerce yıldız ve Samanyolu",
        "#8ECAE6",
    ),
    "uzay_10_renkli_kozmik_gok": (
        "Renkli Kozmik Gök",
        "Turkuaz, mor ve altın ışıklarla bezeli derin evren manzarası",
        "#5CE0D2",
    ),
    "yanardag_01_izlanda_lav_akintisi": (
        "İzlanda Lav Akıntısı",
        "Karanlık volkanik kayalar arasından süzülen kızgın erimiş lav nehri",
        "#FF5722",
    ),
    "yanardag_02_gece_volkan_patlamasi": (
        "Gece Volkan Patlaması",
        "Gece karanlığında dağ yamacından aşağı akan parlak kırmızı lavlar",
        "#FF6D3B",
    ),
    "yanardag_03_okyanusa_akan_lav": (
        "Okyanusa Dökülen Lav",
        "Kızgın lavların okyanus suyuyla buluştuğu noktada yükselen buharlar",
        "#FF8A47",
    ),
    "yanardag_04_kizgin_krater_patlamasi": (
        "Kızgın Krater Püskürmesi",
        "Aktif yanardağ kraterinden gökyüzüne fışkıran parlak ateş ve lav",
        "#FF5252",
    ),
    "yanardag_05_gunduz_volkan_dumani": (
        "Yanardağ Duman Bulutu",
        "Aktif volkan zirvesinden gökyüzüne yükselen dev kül ve duman sütunu",
        "#E07A5F",
    ),
    "yanardag_06_gece_lav_fiskiyesi": (
        "Gece Lav Fıskiyesi",
        "Yıldızlı gece göğüne doğru yükselen akkor halindeki lav püskürmesi",
        "#FF6B35",
    ),
    "yanardag_07_gun_batimi_volkan": (
        "Gün Batımında Yanardağ",
        "Alacakaranlık gökyüzü altında parlayan sıcak lav ve volkan silüeti",
        "#F77F00",
    ),
    "yanardag_08_dag_lav_nehri": (
        "Siyah Kayalarda Lav Nehri",
        "Siyah bazalt yamaçlardan parlayarak inen kızgın magma akıntısı",
        "#FF5722",
    ),
    "yanardag_09_kor_lav_zemini": (
        "Korlaşmış Lav Zemini",
        "Kızgın çatlaklar arasından parlayan erimiş kor magma dokusu",
        "#E63946",
    ),
    "yanardag_10_volkanik_krater_zirvesi": (
        "Krater Zirvesi Alevleri",
        "Karanlık krater ağzından gece göğünü aydınlatan yoğun lav ateşi",
        "#FF7B54",
    ),
    "yilbasi_noel_07_isikli_dev_agac": (
        "Işıltılı Yılbaşı Ağacı",
        "Yüzlerce sıcak altın ışıkla parlayan görkemli yılbaşı çam ağacı",
        "#FFB703",
    ),
    "yilbasi_noel_08_kardan_adam_isiklari": (
        "Kardan Adam & Sıcak Bokeh",
        "Yılbaşı ışıkları önünde sıcak gülümsemeli sevimli kardan adam",
        "#A8D4FF",
    ),
    "yilbasi_noel_09_karli_gece_agaci": (
        "Karlı Parkta Yılbaşı Ağacı",
        "Karla kaplı gece parkında parlayan ışıklı yılbaşı ağacı",
        "#E63946",
    ),
    "yilbasi_noel_10_suslu_yilbasi_bokeh": (
        "Kırmızı Toplar & Çam Dalı",
        "Yeşil çam dalları arasında parlayan klasik kırmızı yılbaşı süsleri",
        "#E63946",
    ),
    "sicak_ve_somine_06_alevli_somine": (
        "Canlı Şömine Alevleri",
        "Koyu odunlar arasında çıtırdayarak yanan sıcak şömine alevi",
        "#FF8A47",
    ),
    "sicak_ve_somine_07_orman_kamp_atesi": (
        "Orman İçi Kamp Ateşi",
        "Akşam karanlığında ağaçlar arasında yanan huzurlu kamp ateşi",
        "#FF9A4A",
    ),
    "sicak_ve_somine_08_ahsap_kulube_soba": (
        "Ahşap Kulübe Odun Sobası",
        "Sıcak ahşap dağ evi içinde camından alevler görünen klasik soba",
        "#FFB366",
    ),
    "kis_ve_kar_08_gece_parlayan_kulube": (
        "Karlı Ormanda Işıklı Kulübe",
        "Gece kar örtüsü ortasında sıcak ışıkları yanan sevimli orman kulübesi",
        "#78B8FF",
    ),
    "kis_ve_kar_09_karli_vadi_koyu": (
        "Karlı Vadi Dağ Köyü",
        "Karlı çam ağaçları ve yüksek dağlar arasına kurulmuş kış köyü",
        "#8ECAE6",
    ),
    "deniz_ve_yaz_05_altin_saat_kumsali": (
        "Altın Saat Dalgaları",
        "Gün batımı sıcaklığında kıyıya vuran sakin turkuaz yaz dalgaları",
        "#4CC9F0",
    ),
    "deniz_ve_yaz_06_mor_gok_dalgalar": (
        "Mor Gök & Okyanus Kıyısı",
        "Pembe ve mor gün batımı göğü altında parlayan sakin sahil",
        "#FF8FA3",
    ),
    "deniz_ve_yaz_07_palmiye_gun_batimi": (
        "Palmiye & Tropik Gün Batımı",
        "Tropik sahilde gün batımı renkleriyle silüetleşen palmiye ağacı",
        "#FF9A62",
    ),
    "bahar_ve_doga_08_cicek_tarlasi_gun_batimi": (
        "Çiçek Tarlası Gün Batımı",
        "Sıcak bahar akşamında gün batımıyla parlayan renkli çiçek tarlası",
        "#FF99C8",
    ),
    "bahar_ve_doga_09_lale_bahcesi_sabah": (
        "Bahar Laleleri Sabah Işığı",
        "Sabah güneşinin aydınlattığı pembe lale bahçesi",
        "#F58FB0",
    ),
    "sarap_ve_lounge_08_mese_fici_mahzeni": (
        "Loş Meşe Fıçı Mahzeni",
        "Loş ışıklar altında sıralanmış geleneksel şarap fıçıları",
        "#C8506B",
    ),
    "sarap_ve_lounge_09_mum_isigi_sarap_sofrasi": (
        "Mum Işıklı Akşam Sofrası",
        "Şık kadehler, karaf ve sıcak mum ışıklarıyla akşam lounge masası",
        "#D9607A",
    ),
    "romantik_06_fenerli_iskele_gecesi": (
        "Fenerli Gece İskelesi",
        "Durgun gece gölüne uzanan sıcak fenerlerle aydınlatılmış ahşap iskele",
        "#A2D2FF",
    ),
    "romantik_07_sehir_manzarali_mum_isigi": (
        "Şehre Karşı Mum Işığı",
        "Gece şehir manzarasına karşı sıcak mumlar eşliğinde romantik akşam",
        "#FF80A8",
    ),
    "romantik_08_pembe_alacakaranlik_fener": (
        "Pembe Gök & Çift Fener",
        "Pembe mavi alacakaranlık gökyüzüne karşı iki sıcak sokak feneri",
        "#F58FB0",
    ),
    "dans_ve_parti_07_disko_kuresi_isiklari": (
        "Dönen Disko Küresi Işıkları",
        "Karanlıkta altın ve kırmızı ışık izleri saçan parlak disko küresi",
        "#FFD166",
    ),
    "dans_ve_parti_08_mavi_lazer_show": (
        "Mavi Lazer Işık Şovu",
        "Sahne merkezinden yayılan yoğun elektrik mavisi lazer ışınları",
        "#52D1FF",
    ),
    "dans_ve_parti_09_neon_lazer_konser": (
        "Mavi & Yeşil Lazer Konseri",
        "Gece konserinde gökyüzüne uzanan parlak mavi ve yeşil lazer ışınları",
        "#52D1FF",
    ),
    "sevimli_hayvanlar_09_uyuyan_yavru_kopekler": (
        "Çimende Uyuyan Yavru Köpekler",
        "Yeşil çimenlerin üzerinde birbirine sokulmuş uyuyan üç sevimli yavru köpek",
        "#FFC470",
    ),
    "sevimli_hayvanlar_10_cayirda_minik_tavsan": (
        "Yeşil Çayırda Minik Tavşan",
        "Taze yeşil çimenlerin arasında oturan pofuduk kahverengi tavşan",
        "#B5EAD7",
    ),
    "yirtici_hayvanlar_09_savana_aslanlari": (
        "Savana Aslanları",
        "Doğal ortamlarında yeşillikler arasında dinlenen heybetli aslanlar",
        "#FF9E44",
    ),
    "yirtici_hayvanlar_10_karli_kurt": (
        "Karlı Doğada Vahşi Kurt",
        "Taze beyaz karlar üzerinde yürüyen asil ve keskin bakışlı vahşi kurt",
        "#8ECAE6",
    ),
    "yirtici_kuslar_09_daglarda_suzen_kartal": (
        "Mavi Dağlarda Süzülen Kartal",
        "Uzak mavi dağ silsilelerinin üzerinde kanat açmış görkemli kartal",
        "#90C2E7",
    ),
    "yirtici_kuslar_10_turuncu_gozlu_baykus": (
        "Keskin Bakışlı Baykuş",
        "Parlak turuncu gözleri ve detaylı tüyleriyle heybetli gece baykuşu",
        "#E0B060",
    ),
    "sevimli_kuslar_09_tropik_papagan_ucusu": (
        "Tropik Ormanda Papağan",
        "Yeşil yapraklar arasında turkuaz kanatlarını açmış uçan renkli papağan",
        "#4CC9F0",
    ),
    "sevimli_kuslar_10_renkli_bahar_kusu": (
        "Dalda Renkli Sinek Kuşu",
        "Pembe ve yeşil pastel bokeh önünde ince dalda duran parlak sinek kuşu",
        "#6EE7B7",
    ),
}


CATEGORY_DEFAULTS = {
    "christmas": {
        "title": "Yılbaşı & Noel",
        "subtitle": "Sıcak yılbaşı ışıkları, şömine ve kar büyüsü",
        "iconKey": "CHRISTMAS",
        "accentHex": "#E63946",
        "visibleFromMonthDay": "11-15",
        "visibleUntilMonthDay": "01-02",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_fire.m4a",
            "ambienceLabel": "Şömine & Kış",
            "defaultAmbienceVolume": 0.75,
            "musicTracks": [
                {"id": "warm_piano", "title": "Sıcak Piyano", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
                {"id": "romantic_soft", "title": "Romantik Melodi", "assetUri": "asset:///media/audio/music_romantic.m4a"},
            ],
            "defaultMusicVolume": 0.55,
            "defaultAudioMode": "BOTH",
        },
    },
    "landscapes": {
        "title": "Manzara",
        "subtitle": "Gerçek 2K dağ, göl, şelale ve doğa manzaraları",
        "iconKey": "LANDSCAPE",
        "accentHex": "#52B788",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_forest.m4a",
            "ambienceLabel": "Doğa & Rüzgar",
            "defaultAmbienceVolume": 0.7,
            "musicTracks": [
                {"id": "warm_piano", "title": "Sıcak Piyano", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
                {"id": "chill_summer", "title": "Sakin Akustik", "assetUri": "asset:///media/audio/music_chill_summer.m4a"},
            ],
            "defaultMusicVolume": 0.5,
            "defaultAudioMode": "BOTH",
        },
    },
    "space": {
        "title": "Uzay & Kozmos",
        "subtitle": "Galaksiler, bulutsular, Samanyolu ve derin uzay",
        "iconKey": "SPACE",
        "accentHex": "#7C8BFF",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_wind_snow.m4a",
            "ambienceLabel": "Kozmik Derinlik",
            "defaultAmbienceVolume": 0.45,
            "musicTracks": [
                {"id": "romantic_soft", "title": "Kozmik Melodi", "assetUri": "asset:///media/audio/music_romantic.m4a"},
                {"id": "warm_piano", "title": "Yıldız Piyanosu", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
            ],
            "defaultMusicVolume": 0.65,
            "defaultAudioMode": "BOTH",
        },
    },
    "volcano": {
        "title": "Yanardağ & Lav",
        "subtitle": "Kızgın lav akıntıları, kraterler ve ateşin gücü",
        "iconKey": "VOLCANO",
        "accentHex": "#FF5722",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_fire.m4a",
            "ambienceLabel": "Lav & Ateş",
            "defaultAmbienceVolume": 0.8,
            "musicTracks": [
                {"id": "romantic_soft", "title": "Epik Melodi", "assetUri": "asset:///media/audio/music_romantic.m4a"},
                {"id": "warm_piano", "title": "Derin Piyano", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
            ],
            "defaultMusicVolume": 0.5,
            "defaultAudioMode": "BOTH",
        },
    },
    "cute_animals": {
        "title": "Sevimli Hayvanlar",
        "subtitle": "Kedi, köpek, tavşan ve sıcacık dostlar",
        "iconKey": "PETS",
        "accentHex": "#FFB37A",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_fire.m4a",
            "ambienceLabel": "Sıcak Ortam",
            "defaultAmbienceVolume": 0.55,
            "musicTracks": [
                {"id": "warm_piano", "title": "Sıcak Piyano", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
                {"id": "chill_summer", "title": "Yumuşak Akustik", "assetUri": "asset:///media/audio/music_chill_summer.m4a"},
            ],
            "defaultMusicVolume": 0.55,
            "defaultAudioMode": "BOTH",
        },
    },
    "wild_predators": {
        "title": "Yırtıcı Hayvanlar",
        "subtitle": "Aslan, kaplan, kar leoparı ve vahşi doğa",
        "iconKey": "PREDATOR",
        "accentHex": "#FF9E44",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_wind_snow.m4a",
            "ambienceLabel": "Vahşi Rüzgar",
            "defaultAmbienceVolume": 0.6,
            "musicTracks": [
                {"id": "romantic_soft", "title": "Epik Melodi", "assetUri": "asset:///media/audio/music_romantic.m4a"},
                {"id": "warm_piano", "title": "Derin Piyano", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
            ],
            "defaultMusicVolume": 0.5,
            "defaultAudioMode": "BOTH",
        },
    },
    "birds_of_prey": {
        "title": "Yırtıcı Kuşlar",
        "subtitle": "Kartal, baykuş, doğan ve gökyüzü hakimleri",
        "iconKey": "EAGLE",
        "accentHex": "#E0B060",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_wind_snow.m4a",
            "ambienceLabel": "Zirve Rüzgarı",
            "defaultAmbienceVolume": 0.65,
            "musicTracks": [
                {"id": "warm_piano", "title": "Yüksek Piyano", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
                {"id": "romantic_soft", "title": "Sakin Melodi", "assetUri": "asset:///media/audio/music_romantic.m4a"},
            ],
            "defaultMusicVolume": 0.45,
            "defaultAudioMode": "BOTH",
        },
    },
    "cute_birds": {
        "title": "Sevimli Kuşlar",
        "subtitle": "Kuş cıvıltıları ve renkli bahar kuşları",
        "iconKey": "SONGBIRD",
        "accentHex": "#6EE7B7",
        "template": {
            "ambienceAudioUri": "asset:///media/audio/ambience_forest.m4a",
            "ambienceLabel": "Kuş Sesleri",
            "defaultAmbienceVolume": 0.85,
            "musicTracks": [
                {"id": "chill_summer", "title": "Bahar Chill", "assetUri": "asset:///media/audio/music_chill_summer.m4a"},
                {"id": "warm_piano", "title": "Sabah Piyanosu", "assetUri": "asset:///media/audio/music_warm_piano.m4a"},
            ],
            "defaultMusicVolume": 0.45,
            "defaultAudioMode": "BOTH",
        },
    },
}


def ensure_dynamic_categories(catalog: dict) -> None:
    categories = catalog["categories"]
    for cat_id, spec in CATEGORY_DEFAULTS.items():
        existing = next((c for c in categories if c["id"] == cat_id), None)
        if existing is None:
            cat_obj = {
                "id": cat_id,
                "title": spec["title"],
                "subtitle": spec["subtitle"],
                "iconKey": spec["iconKey"],
                "accentHex": spec["accentHex"],
                "scenes": [],
            }
            if "visibleFromMonthDay" in spec:
                cat_obj["visibleFromMonthDay"] = spec["visibleFromMonthDay"]
                cat_obj["visibleUntilMonthDay"] = spec["visibleUntilMonthDay"]
            if cat_id == "christmas":
                categories.insert(0, cat_obj)
            else:
                categories.append(cat_obj)
        elif "visibleFromMonthDay" in spec:
            existing["visibleFromMonthDay"] = spec["visibleFromMonthDay"]
            existing["visibleUntilMonthDay"] = spec["visibleUntilMonthDay"]


def resolve_category_id(stem: str) -> tuple[str | None, str]:
    lower = stem.lower()
    for prefix, cat_id in PREFIX_TO_CATEGORY:
        if lower.startswith(prefix):
            return cat_id, lower[len(prefix):]
    return None, lower


def fallback_title_from_slug(slug: str) -> str:
    parts = [p for p in slug.split("_") if p and not p.isdigit()]
    if not parts:
        return "Yeni Sahne"
    return " ".join(p.capitalize() for p in parts)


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
    source_dir = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(r"G:\tvambience_images")
    if not source_dir.exists():
        raise FileNotFoundError(f"Source directory not found: {source_dir}")

    IMAGE_DIR.mkdir(parents=True, exist_ok=True)
    THUMBS_DIR.mkdir(parents=True, exist_ok=True)

    catalog = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
    ensure_dynamic_categories(catalog)
    categories_by_id = {cat["id"]: cat for cat in catalog["categories"]}

    files = sorted(p for p in source_dir.iterdir() if p.is_file() and p.suffix.lower() in IMAGE_EXTS)
    imported = 0
    appended = 0

    for src_path in files:
        stem = src_path.stem.lower()
        cat_id, slug = resolve_category_id(stem)
        if cat_id is None or cat_id not in categories_by_id:
            print(f"Skipping unrecognized category prefix: {src_path.name}")
            continue

        dst_full = IMAGE_DIR / f"{stem}.jpg"
        dst_thumb = THUMBS_DIR / f"{stem}.jpg"
        center_crop_16_9_and_resize(src_path, dst_full, dst_thumb)
        imported += 1
        print(f"Processed {src_path.name} -> {dst_full.name} ({dst_full.stat().st_size // 1024} KB)")

        category = categories_by_id[cat_id]
        existing_ids = {s["id"] for s in category["scenes"]}
        if stem in existing_ids:
            continue

        template = category["scenes"][0] if category["scenes"] else CATEGORY_DEFAULTS[cat_id]["template"]
        curated = CURATED_METADATA.get(stem)
        title = curated[0] if curated else fallback_title_from_slug(slug)
        subtitle = curated[1] if curated else f"{category['title']} atmosferi"
        accent = curated[2] if curated else category.get("accentHex", "#FF9A4A")

        new_scene = {
            "id": stem,
            "title": title,
            "subtitle": subtitle,
            "visualType": "IMAGE",
            "visualUri": f"file:///android_asset/media/image/{stem}.jpg",
            "thumbnailUri": f"file:///android_asset/media/thumbs/{stem}.jpg",
            "ambienceAudioUri": template.get("ambienceAudioUri", ""),
            "ambienceLabel": template.get("ambienceLabel", ""),
            "defaultAmbienceVolume": template.get("defaultAmbienceVolume", 0.7),
            "musicTracks": template.get("musicTracks", []),
            "defaultMusicVolume": template.get("defaultMusicVolume", 0.55),
            "defaultAudioMode": template.get("defaultAudioMode", "BOTH"),
            "accentHex": accent,
        }
        category["scenes"].append(new_scene)
        appended += 1

    CATALOG_PATH.write_text(json.dumps(catalog, ensure_ascii=False, indent=2), encoding="utf-8")
    total_scenes = sum(len(c["scenes"]) for c in catalog["categories"])
    print(f"Done: processed={imported}, newly_added_to_catalog={appended}, total_scenes={total_scenes}")


if __name__ == "__main__":
    main()
