# -*- coding: utf-8 -*-
"""Fase 1 — Agent 1: bangun inventory gabungan + statistik dari 3 katalog.

Membaca SELURUH entri (tidak ada yang dilewati diam-diam):
- docs/DATA_PUBLIC_API.json (3.542)
- docs/DATA_PUBLIC_API_AUTH.json (2.100)
- docs/DATA_PUBLIC_API_INDONESIA_NONE.json (102)

Keluaran:
- _work/01-merged-inventory.json  (satu baris per entri katalog, terindeks)
- 01-API-INVENTORY.md             (dokumen inventory, digenerate)
- Statistik tercetak ke stdout untuk dokumen analisis lain.
"""
import json, re, html, os
from collections import Counter, defaultdict
from urllib.parse import urlparse

BASE = "/home/hatch/workspace/harimu/docs"
OUT = "/home/hatch/workspace/harimu/docs/public-api-expansion"
WORK = os.path.join(OUT, "_work")
os.makedirs(WORK, exist_ok=True)

def load(p):
    with open(p, encoding="utf-8") as f:
        return json.load(f)

main = load(f"{BASE}/DATA_PUBLIC_API.json")
auth = load(f"{BASE}/DATA_PUBLIC_API_AUTH.json")
indo = load(f"{BASE}/DATA_PUBLIC_API_INDONESIA_NONE.json")
M, A, I = main["apis"], auth["apis"], indo["apis"]

def nc(c):
    return html.unescape((c or "").strip())
def nn(n):
    return re.sub(r"\s+", " ", (n or "").strip().lower())
def esc(s):
    return (s or "").replace("|", "\\|").replace("\n", " ").strip()
def trunc(s, n=140):
    s = esc(s)
    return s if len(s) <= n else s[:n - 1] + "…"

# ---- Klasifikasi sapuan Indonesia 2026-11-26 (docs/PUBLIC_API_STATUS.md) ----
# Kunci = documentationUrl persis dari DATA_PUBLIC_API_INDONESIA_NONE.json.
IN_USE = {
    "http://data.bmkg.go.id/tentang",
    "https://github.com/emsifa/api-wilayah-indonesia",
    "https://github.com/yogski/indonesia-public-static-api#api-pahlawan-nasional-indonesia-apiheroes",
    "https://github.com/yogski/indonesia-public-static-api#api-gunung-berapi-indonesia-apivolcanoes",
    "https://doa-doa-api-ahmadramadhan.fly.dev",
    "https://alamat.thecloudalert.com",
    "https://github.com/wanrabbae/api-sekolah-indonesia",
    "https://github.com/hiberin/hibersunda",
    "https://github.com/nasrul21/kunci-tts-api",
    "https://github.com/renomureza/quran-api-id",
    "https://github.com/azharimm/football-standings-api",
    "https://github.com/nasrul21/data-pesantren-indonesia",
}
CANDIDATE = {
    "https://github.com/ikhsan-rfl/api-sekolah",
    "https://github.com/azharimm/song-lyrics-api",
    "https://github.com/bachors/Al-Quran-ID-API",
    "https://github.com/lakuapik/jadwalsholatorg",
    "https://nbc.vanmason.web.id/service/kodepos/42173",
    "https://github.com/azharimm/api-translate",
    "https://www.mediawiki.org/wiki/API:Tutorial",
}
ALIVE_UNUSED = {
    "https://github.com/soudayonee/kotonogi-api",
    "https://github.com/febriadj/lk21-api",
    "https://github.com/devnazir/api-lk21",
    "https://github.com/arufars/api-blue-archive",
    "https://dekontaminasi.com/api/id/covid19/hospitals",
    "https://z4nr.github.io/WhatGeo/",
    "https://github.com/bachors/apiapi#kode-pos-api",
    "https://github.com/feri-irawan/lambang-daerah-seluruh-indonesia",
    "https://github.com/azharimm/twitter-trends-api",
    "https://github.com/azharimm/google-play-api",
    "https://statically.io",
}
DEAD = {
    "https://github.com/tomorisakura/unofficial-masakapahariini-api",
    "https://api.rekeningku.com/#introduction",
    "https://github.com/azharimm/kbbi-api",
    "https://github.com/azharimm/phone-specs-api",
    "https://github.com/azharimm/currency-exchange-api",
    "https://github.com/azharimm/google-trends-api",
    "https://github.com/renomureza/cuaca-gempa-rest-api",
    "https://apicovid19indonesia-v2.vercel.app/api",
    "https://github.com/renomureza/api-berita-indonesia",
    "https://github.com/satyawikananda/berita-indo-api",
    "https://indo-news-api.vercel.app/api-berita-indonesia",
    "https://dayoffapi.vercel.app",
    "https://github.com/sooluh/kodepos",
    "https://booking.kai.id/api/stations2",
    "https://nusantara.clowdlab.com/docs",
    "https://api.kyio.web.id/docs",
    "https://github.com/febryardiansyah/manga-api",
    "https://ibnux.github.io/BMKG-importer/#pakai-langsung",
    "https://api.puasa-sunnah.granitebps.com/swagger/index.html",
}
NON_HOSTED = {
    "https://github.com/dyazincahya/KBBI-SQL-database",
    "https://github.com/IlhamriSKY/PDDIKTI-kemdikbud-API",
    "https://github.com/fityannugroho/idn-area",
    "https://github.com/fdciabdul/WhatsApp-Cloud-API-Wrapper",
    "https://developers.facebook.com/docs/whatsapp",
}
def indo_bucket(url):
    if url in IN_USE: return "IN_USE"
    if url in CANDIDATE: return "CANDIDATE"
    if url in ALIVE_UNUSED: return "ALIVE_UNUSED"
    if url in DEAD: return "DEAD"
    if url in NON_HOSTED: return "NON_HOSTED"
    return "UNPROVEN"

# ---- Gabung info AUTH ke MAIN berdasarkan link katalog ----
auth_by_link = {}
for e in A:
    auth_by_link.setdefault(e["link"], e)

rows = []
# MAIN
for i, e in enumerate(M, 1):
    a = auth_by_link.get(e["link"])
    rows.append({
        "uid": f"M-{i:04d}",
        "name": e["name"], "name_norm": nn(e["name"]),
        "category": nc(e["category"]),
        "description": e.get("description") or "",
        "catalog_link": e["link"], "site": e["site"],
        "sources": ["DATA_PUBLIC_API.json"] + (["DATA_PUBLIC_API_AUTH.json"] if a else []),
        "auth_main": e.get("auth"),
        "auth_merged": (a.get("auth") if a else e.get("auth")),
        "auth_type": (a.get("auth_type") if a else None),
        "https_main": e.get("https"),
        "https_merged": e.get("https"),  # AUTH tidak menambah info https (null semua utk publicapis.dev)
        "cors_main": e.get("cors"),
        "cors_merged": (a.get("cors") if a else e.get("cors")),
        "scrape_status": (a.get("scrape_status") if a else None),
        "indo_bucket": None,
    })
# AUTH-only (3 link)
n_auth_only = 0
for j, e in enumerate(A, 1):
    if e["link"] not in {r["catalog_link"] for r in rows}:
        n_auth_only += 1
        rows.append({
            "uid": f"A-{j:04d}",
            "name": e["name"], "name_norm": nn(e["name"]),
            "category": nc(e["category"]),
            "description": e.get("description") or "",
            "catalog_link": e["link"], "site": e["site"],
            "sources": ["DATA_PUBLIC_API_AUTH.json"],
            "auth_main": None, "auth_merged": e.get("auth"), "auth_type": e.get("auth_type"),
            "https_main": e.get("https"), "https_merged": e.get("https"),
            "cors_main": e.get("cors"), "cors_merged": e.get("cors"),
            "scrape_status": e.get("scrape_status"),
            "indo_bucket": None,
        })
# INDONESIA
buckets = Counter()
for k, e in enumerate(I, 1):
    b = indo_bucket(e["documentationUrl"])
    buckets[b] += 1
    rows.append({
        "uid": f"ID-{k:03d}",
        "name": e["apiName"], "name_norm": nn(e["apiName"]),
        "category": e["_category"],
        "description": e.get("description") or "",
        "catalog_link": e["documentationUrl"], "site": "farizdotid.github.io/DAFTAR-API-LOKAL-INDONESIA",
        "sources": ["DATA_PUBLIC_API_INDONESIA_NONE.json"],
        "auth_main": "none" if e.get("authentication") is False else None,
        "auth_merged": "none" if e.get("authentication") is False else None,
        "auth_type": "None (filter katalog)",
        "https_main": None, "https_merged": None,
        "cors_main": None, "cors_merged": None,
        "scrape_status": None,
        "indo_bucket": b,
        "indo_status_flag": e.get("status"),
        "indo_developer": (e.get("developer") or {}).get("name"),
    })

print("== bucket Indonesia (harus 12/7/11/48/19/5) ==", dict(buckets), "total:", sum(buckets.values()))
assert sum(buckets.values()) == 102, "bucket Indonesia tidak berjumlah 102"
assert buckets["IN_USE"] == 12 and buckets["CANDIDATE"] == 7 and buckets["ALIVE_UNUSED"] == 11
assert buckets["DEAD"] == 19 and buckets["NON_HOSTED"] == 5 and buckets["UNPROVEN"] == 48

# ---- Grup duplikat berdasarkan nama ternormalisasi ----
byg = defaultdict(list)
for r in rows:
    byg[r["name_norm"]].append(r["uid"])
for r in rows:
    g = byg[r["name_norm"]]
    r["dup_group_size"] = len(g)
    r["dup_group"] = g if len(g) > 1 else []
    # kunci tautan yang sama (duplikat baris katalog yang sama persis)
bylink = defaultdict(list)
for r in rows:
    bylink[r["catalog_link"]].append(r["uid"])
for r in rows:
    r["same_link_group"] = bylink[r["catalog_link"]] if len(bylink[r["catalog_link"]]) > 1 else []

json.dump(rows, open(f"{WORK}/01-merged-inventory.json", "w", encoding="utf-8"),
          ensure_ascii=False, indent=1)
print("total baris inventory:", len(rows), "| file:", f"{WORK}/01-merged-inventory.json")

# ---- Statistik inti ----
def pct(a, b): return f"{100*a/b:.1f}%" if b else "-"
n_main = len(M); n_auth = len(A); n_indo = len(I)
auth_known = [r for r in rows if r["auth_merged"] is not None]
auth_unknown = [r for r in rows if r["auth_merged"] is None]
print(f"\n== STAT INTI ==\nbaris katalog: MAIN={n_main} AUTH={n_auth} INDO={n_indo} total={n_main+n_auth+n_indo}")
print(f"baris unik sesudah gabung (per link+indo): {len(rows)}")
print(f"auth diketahui (merged): {len(auth_known)} | auth TIDAK diketahui: {len(auth_unknown)}")
print(f"  unknown: MAIN-publicapis.dev residual = {sum(1 for r in rows if r['auth_merged'] is None and r['site']=='publicapis.dev')}")
print(f"  unknown: AUTH-only = {sum(1 for r in rows if r['auth_merged'] is None and r['uid'].startswith('A-'))}")
print(f"  unknown: INDONESIA https/cors tidak ada di katalog = {sum(1 for r in rows if r['uid'].startswith('ID-'))} (auth diketahui none, https/cors tidak tercatat)")
print(f"auth=none (merged): {sum(1 for r in rows if r['auth_merged']=='none')} | apiKey: {sum(1 for r in rows if str(r['auth_merged']).lower() in ('apikey','api key'))} | OAuth: {sum(1 for r in rows if r['auth_merged']=='OAuth')}")
print(f"https=yes: {sum(1 for r in rows if r['https_merged']=='yes')} | https=no: {sum(1 for r in rows if r['https_merged']=='no')} | https UNKNOWN: {sum(1 for r in rows if r['https_merged'] is None)}")
print(f"  https=no & auth=none: {sum(1 for r in rows if r['https_merged']=='no' and r['auth_merged']=='none')}")
print(f"  https=yes & auth=none: {sum(1 for r in rows if r['https_merged']=='yes' and r['auth_merged']=='none')}")
print(f"  https=yes & auth=none & bukan INDO: {sum(1 for r in rows if r['https_merged']=='yes' and r['auth_merged']=='none' and not r['uid'].startswith('ID-'))}")
print(f"cors=yes: {sum(1 for r in rows if r['cors_merged']=='yes')} | cors=no: {sum(1 for r in rows if r['cors_merged']=='no')} | cors UNKNOWN: {sum(1 for r in rows if r['cors_merged'] is None or r['cors_merged']=='unknown')}")
print(f"nama ternormalisasi berbeda (semua baris): {len(byg)}")
print(f"nama muncul >1x: {sum(1 for v in byg.values() if len(v)>1)} grup | baris dalam grup duplikat-nama: {sum(len(v) for v in byg.values() if len(v)>1)}")
print(f"grup same-link (>1 baris): {sum(1 for v in bylink.values() if len(v)>1)} | baris terlibat: {sum(len(v) for v in bylink.values() if len(v)>1)}")

# sinyal self-host / berbayar / kunci di deskripsi
def sig(pat):
    return sum(1 for r in rows if re.search(pat, r["description"] or "", re.I))
print("\n== sinyal deskripsi (semua baris) ==")
for label, pat in [("self-host", r"self-host"), ("paid/berbayar", r"\bpaid\b|subscription|pricing|paywall"),
                   ("API key required", r"api key (is )?required|requires (an? )?api key|api key needed"),
                   ("sign up / daftar", r"sign ?up|register (for|an? )|create (an? )?account"),
                   ("free tier", r"free tier|free plan|freemium"),
                   ("rate limit", r"rate ?limit"),
                   ("NSFW/dewasa", r"\bnsfw\b|adult content|porn")]:
    print(f"  {label}: {sig(pat)}")
print("  deskripsi kosong:", sum(1 for r in rows if not (r["description"] or "").strip()))

# ---- Kandidat P2: AUTH apiKey per kategori HIGH ----
HIGH = ["Weather","Geocoding","Currency Exchange","Dictionaries","News","Books","Music",
        "Photography","Video","Documents & Productivity","Food & Drink","Health","Government",
        "Open Data","Sports & Fitness","Calendar","Text Analysis","AI","Machine Learning",
        "Science & Math","Transportation","Events","Environment"]
print("\n== P2 pool: AUTH apiKey per kategori HIGH (nama) ==")
for c in HIGH:
    names = sorted({r["name"] for r in rows if r["category"] == c and str(r["auth_merged"]).lower() in ("apikey", "api key")})
    print(f"  [{c}] {len(names)}: {', '.join(names[:14])}{' …' if len(names) > 14 else ''}")

# ---- Ekstraksi field kandidat shortlist ----
WANT = ["Open-Meteo","Frankfurter","Currency-api","Free Dictionary","Wiktionary","LibreTranslate",
        "LanguageTool","Nominatim","REST Countries","Quran Cloud","Sunrise and Sunset",
        "USGS Earthquake Hazards Program","Open Food Facts","Lyrics.ovh","Radio Browser",
        "Open Trivia","Air Quality Index","BigDataCloud's Free API","Open Topo Data","EuroRates",
        "Ergast F1","OpenLigaDB","balldontlie","MusicBrainz","Inshorts News","Advice Slip",
        "Zen Quotes","Quotable Quotes","JokeAPI","Official Joke","icanhazdadjoke","NASA",
        "SpaceX","World Bank","arXiv","Universities List","OpenSky Network","MetaWeather",
        "US Weather","RainViewer","Quran-api","Quran","Indonesia Dictionary","Datamuse",
        "Cat Facts","Dog Facts","FishWatch","Spaceflight News","Songsterr","iTunes Search",
        "Open Disease","City Bikes","Postcodes.io","HelloSalut","FunTranslations","HackerNews",
        "Wikipedia","The Null Pointer","Pantry","File.io","QR code","Qrcode Monkey","QuickChart",
        "Image-Charts","Statically","RSS feed to JSON","Postman Echo","Nominatim"]
print("\n== FIELD KANDIDAT (dari katalog) ==")
for w in WANT:
    hits = [r for r in rows if nn(r["name"]) == nn(w)]
    for r in hits:
        print(f"  {r['uid']} | {r['name']} | {r['category']} | auth={r['auth_merged']} | https={r['https_merged']} | cors={r['cors_merged']} | src={','.join(r['sources'])} | {trunc(r['description'],110)}")
# cek nama yang dicari tapi tidak ada
for w in ["Aladhan","TheMealDB","Quotable","ZenQuotes","Open Trivia DB","TheCocktailDB","ExchangeRate-API","OpenWeatherMap","WeatherAPI","Mapbox","WordsAPI","Oxford Dictionaries","Merriam-Webster","Twinword","AirVisual","IQAir","HERE","TomTom","CurrencyLayer","Fixer"]:
    hits = [r for r in rows if nn(w) in nn(r["name"]) or nn(w) in nn(r["description"])]
    print(f"  CHECK {w}: {len(hits)} -> {[(r['name'],r['category'],r['auth_merged'],r['https_merged']) for r in hits[:3]]}")
