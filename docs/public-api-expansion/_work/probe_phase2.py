#!/usr/bin/env python3
"""Phase 2 live endpoint probes — HariMu Public API Expansion.
One read-only GET per endpoint. No credentials. Saves raw bodies + summary JSON.
Run: python3 probe_phase2.py
"""
import json, os, time, urllib.request, urllib.error

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "02-raw")
os.makedirs(OUT, exist_ok=True)

UA_VERIF = "HariMu-Verification/1.0 (Phase-2 API verification, 2026-12-01; read-only)"

# (id, label, url, headers)
PROBES = [
    # ---- Indonesia IN_USE (12 tools, 16 probes) ----
    ("IN01-bmkg-autogempa", "BMKG autogempa", "https://data.bmkg.go.id/DataMKG/TEWS/autogempa.json", {}),
    ("IN02-bmkg-gempaterkini", "BMKG gempaterkini", "https://data.bmkg.go.id/DataMKG/TEWS/gempaterkini.json", {}),
    ("IN03-bmkg-gempadirasakan", "BMKG gempadirasakan", "https://data.bmkg.go.id/DataMKG/TEWS/gempadirasakan.json", {}),
    ("IN04-bmkg-prakiraan", "BMKG prakiraan cuaca", "https://api.bmkg.go.id/publik/prakiraan-cuaca?adm4=31.71.01.1001", {}),
    ("IN05-emsifa-provinces", "emsifa provinces", "https://www.emsifa.com/api-wilayah-indonesia/api/provinces.json", {}),
    ("IN06-heroes", "Pahlawan Nasional", "https://indonesia-public-static-api.vercel.app/api/heroes", {}),
    ("IN07-volcanoes", "Gunung Berapi", "https://indonesia-public-static-api.vercel.app/api/volcanoes", {}),
    ("IN08-doa", "Doa Harian", "https://doa-doa-api-ahmadramadhan.fly.dev/api", {}),
    ("IN09-alamat", "Alamat/KodePos thecloudalert", "https://alamat.thecloudalert.com/api/cari/index/?keyword=jakarta", {}),
    ("IN10-sekolah-nus07", "Sekolah Indonesia (NUS-07)", "https://api-sekolah-indonesia.vercel.app/sekolah?nama=sman%201&page=1", {}),
    ("IN11-hibersunda", "Hibersunda", "https://hibersunda.vercel.app/undakusukbasa/lebet", {}),
    ("IN12-kunci-tts", "Kunci TTS", "https://kunci-tts-api.vercel.app/api/answers?question=tidak", {}),
    ("IN13-quran-api-id", "Quran API ID surah 18", "https://quran-api-id.vercel.app/surah/18", {}),
    ("IN14-football-leagues", "Football standings leagues", "https://football-standings-api-azharimm.vercel.app/leagues", {}),
    ("IN15-pesantren-provinsi", "Pesantren provinsi", "https://api-pesantren-indonesia.vercel.app/provinsi.json", {}),
    ("IN16-myquran-jadwal", "MyQuran jadwal sholat 1301", "https://api.myquran.com/v2/sholat/jadwal/1301/2026-12-01", {}),
    # ---- Indonesia CANDIDATE (7) ----
    ("C01-sekolah-devapi", "Sekolah Seluruh Indonesia", "https://sekolah.devapi.id/sekolah?nama=madani", {}),
    ("C02-lirik-search", "Lirik lagu search", "https://song-lyrics-api-azharimm.vercel.app/search?q=Kala%20cinta%20menggoda", {}),
    ("C03-alquran-firebaseio", "Alquran ID firebaseio", "https://al-quran-8d642.firebaseio.com/data.json", {}),
    ("C04-jadwal-sholat-2026-11", "Jadwal sholat statically 2026/11", "https://cdn.statically.io/gh/lakuapik/jadwalsholatorg/master/adzan/semarang/2026/11.json", {}),
    ("C04b-jadwal-sholat-2026-12", "Jadwal sholat statically 2026/12", "https://cdn.statically.io/gh/lakuapik/jadwalsholatorg/master/adzan/semarang/2026/12.json", {}),
    ("C05-kodepos-vanmason", "Kode Pos vanmason 42173", "https://nbc.vanmason.web.id/service/kodepos/42173", {}),
    ("C06-translate-azharimm", "Translasi azharimm root", "https://api-translate-azharimm.vercel.app/", {}),
    ("C07-wikipedia-id", "Wikipedia ID search Jakarta", "https://id.wikipedia.org/w/api.php?action=query&list=search&srsearch=Jakarta&format=json&srlimit=1", {}),
    # ---- Global P0 (8) ----
    ("G01-open-meteo", "Open-Meteo forecast Jakarta", "https://api.open-meteo.com/v1/forecast?latitude=-6.2&longitude=106.8&current=temperature_2m,relative_humidity_2m&timezone=Asia%2FJakarta", {}),
    ("G02-frankfurter", "Frankfurter latest EUR-USD", "https://api.frankfurter.dev/v1/latest?from=EUR&to=USD", {}),
    ("G03-currency-api", "Currency-api EUR", "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/eur.json", {}),
    ("G04-free-dictionary", "Free Dictionary hello", "https://api.dictionaryapi.dev/api/v2/entries/en/hello", {}),
    ("G05-libretranslate", "LibreTranslate languages", "https://libretranslate.de/languages", {}),
    ("G06-nominatim", "Nominatim search Jakarta", "https://nominatim.openstreetmap.org/search?q=Jakarta&format=json&limit=1", {"User-Agent": UA_VERIF}),
    ("G07-rest-countries", "REST Countries Indonesia", "https://restcountries.com/v3.1/name/indonesia", {}),
    ("G08-sunrise-sunset", "Sunrise-Sunset Jakarta", "https://api.sunrise-sunset.org/json?lat=-6.2&lng=106.8", {}),
    # ---- Flagged-verify (2) ----
    ("F01-quran-cloud", "Quran Cloud surah 1", "https://api.alquran.cloud/v1/surah/1", {}),
    ("F02-quran-api-cdn", "Quran-api editions.json (jsDelivr)", "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions.json", {}),
    # ---- P1 (20 live; P1-9 AQI + P1-19 Indonesia Dictionary: no testable endpoint) ----
    ("P01-wiktionary", "Wiktionary search hello", "https://en.wiktionary.org/w/api.php?action=query&list=search&srsearch=hello&format=json&srlimit=1", {}),
    ("P02-languagetool", "LanguageTool languages", "https://api.languagetool.org/v2/languages", {}),
    ("P03-lyrics-ovh", "Lyrics.ovh Coldplay Yellow", "https://api.lyrics.ovh/v1/Coldplay/Yellow", {}),
    ("P04-radio-browser", "Radio Browser topclick 5", "https://www.radio-browser.info/webservice/json/stations/topclick/5", {}),
    ("P05-musicbrainz", "MusicBrainz artist Coldplay", "https://musicbrainz.org/ws/2/artist/?query=artist:Coldplay&fmt=json&limit=1", {"User-Agent": UA_VERIF}),
    ("P06-open-trivia", "Open Trivia amount=1", "https://opentdb.com/api.php?amount=1", {}),
    ("P07-open-food-facts", "Open Food Facts Nutella", "https://world.openfoodfacts.org/api/v2/product/3017620422003.json", {}),
    ("P08-usgs", "USGS earthquakes limit=1", "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&limit=1&orderby=time", {}),
    ("P10-open-topo-data", "Open Topo Data SRTM90m Jakarta", "https://api.opentopodata.org/v1/srtm90m?locations=-6.2,106.8", {}),
    ("P11-eurorates", "EuroRates EUR-USD", "https://euroratesapi.dev/exchange-rate?base=EUR&target=USD", {}),
    ("P12-ergast", "Ergast F1 2024", "https://ergast.com/api/f1/2024.json?limit=1", {}),
    ("P13-openligadb", "OpenLigaDB BL1 2024 MD1", "https://api.openligadb.de/getmatchdata/bl1/2024/1", {}),
    ("P14-balldontlie", "balldontlie players", "https://api.balldontlie.io/nba/v1/players?per_page=1", {}),
    ("P15-inshorts", "Inshorts news all", "https://inshortsapi.vercel.app/news?category=all", {}),
    ("P16-bigdatacloud", "BigDataCloud reverse-geocode Jakarta", "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=-6.2&longitude=106.8&localityLanguage=id", {}),
    ("P17-us-weather-nws", "NWS points", "https://api.weather.gov/points/39.7456,-97.0892", {"User-Agent": UA_VERIF}),
    ("P18-rainviewer", "RainViewer weather-maps", "https://api.rainviewer.com/public/weather-maps.json", {}),
    ("P20-datamuse", "Datamuse ml=ringing in the ears", "https://api.datamuse.com/words?ml=ringing+in+the+ears", {}),
    ("P21-opensky", "OpenSky states bbox ID", "https://opensky-network.org/api/states/all?lamin=-7&lomin=105&lamax=-5&lomax=108", {}),
    ("P22-universities", "Universities Indonesia", "https://universities.hipolabs.com/search?country=Indonesia", {}),
    # ---- Gateway (read-only public route only) ----
    ("GW01-health", "AI Gateway /v1/health", "https://harimu-ai-gateway.njirlah.workers.dev/v1/health", {}),
]

def probe(pid, label, url, headers):
    req = urllib.request.Request(url, headers=headers or {"User-Agent": UA_VERIF})
    t0 = time.time()
    try:
        with urllib.request.urlopen(req, timeout=20) as r:
            body = r.read()
            dt = round(time.time() - t0, 2)
            with open(os.path.join(OUT, pid + ".body"), "wb") as f:
                f.write(body)
            ctype = r.headers.get("Content-Type", "")
            try:
                parsed = json.loads(body.decode("utf-8", "replace"))
                is_json = True
                keys = list(parsed.keys())[:8] if isinstance(parsed, dict) else f"list[{len(parsed)}]"
            except Exception:
                is_json = False
                keys = None
            return {"id": pid, "label": label, "url": url, "final_url": r.geturl(),
                    "status": r.status, "seconds": dt, "content_type": ctype,
                    "bytes": len(body), "is_json": is_json, "top_keys": keys,
                    "snippet": body[:400].decode("utf-8", "replace"), "error": None}
    except urllib.error.HTTPError as e:
        dt = round(time.time() - t0, 2)
        body = e.read()
        with open(os.path.join(OUT, pid + ".body"), "wb") as f:
            f.write(body)
        return {"id": pid, "label": label, "url": url, "final_url": url,
                "status": e.code, "seconds": dt, "content_type": e.headers.get("Content-Type", ""),
                "bytes": len(body), "is_json": False, "top_keys": None,
                "snippet": body[:400].decode("utf-8", "replace"), "error": f"HTTPError {e.code}"}
    except Exception as e:
        dt = round(time.time() - t0, 2)
        return {"id": pid, "label": label, "url": url, "final_url": url,
                "status": None, "seconds": dt, "content_type": "", "bytes": 0,
                "is_json": False, "top_keys": None, "snippet": "",
                "error": f"{type(e).__name__}: {e}"}

results = []
for pid, label, url, headers in PROBES:
    res = probe(pid, label, url, headers)
    results.append(res)
    print(f"{res['status']} {res['seconds']:>5}s {res['bytes']:>8}B {pid} {res['error'] or ''}", flush=True)
    time.sleep(0.5)

# Chained: lirik detail (needs songId from C02 search)
try:
    search = json.load(open(os.path.join(OUT, "C02-lirik-search.body")))
    sid = None
    if isinstance(search, dict):
        for k in ("data", "results", "songs"):
            v = search.get(k)
            if isinstance(v, list) and v:
                sid = v[0].get("songId") or v[0].get("id")
                break
    if sid:
        res = probe("C02b-lirik-detail", "Lirik lagu detail", f"https://song-lyrics-api-azharimm.vercel.app/lyrics/{sid}", {})
        results.append(res)
        print(f"{res['status']} {res['seconds']:>5}s {res['bytes']:>8}B C02b-lirik-detail songId={sid} {res['error'] or ''}", flush=True)
    else:
        print("C02b skipped: no songId in search response; keys=", list(search.keys()) if isinstance(search, dict) else type(search), flush=True)
except Exception as e:
    print("C02b skipped:", e, flush=True)

with open(os.path.join(OUT, "probe_summary.json"), "w") as f:
    json.dump({"date": "2026-12-01", "probes": results}, f, indent=1, ensure_ascii=False)
ok = sum(1 for r in results if r["status"] == 200)
print(f"\nTOTAL {len(results)} probes, HTTP 200: {ok}, non-200/error: {len(results)-ok}")
