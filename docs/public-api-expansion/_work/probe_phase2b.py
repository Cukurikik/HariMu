#!/usr/bin/env python3
"""Phase 2 probe round 2: P1-watchlist (18) + follow-ups (Jolpica, translate real endpoint, REST Countries v5)."""
import json, os, time, urllib.request, urllib.error

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "02-raw")
UA_VERIF = "HariMu-Verification/1.0 (Phase-2 API verification, 2026-12-01; read-only)"

PROBES = [
    ("W01-spacex", "SpaceX latest launch", "https://api.spacexdata.com/v4/launches/latest", {}),
    ("W02-worldbank", "World Bank country ID", "https://api.worldbank.org/v2/country/ID?format=json", {}),
    ("W03-arxiv", "arXiv query electron", "https://export.arxiv.org/api/query?search_query=all:electron&max_results=1", {}),
    ("W04-advice-slip", "Advice Slip random", "https://api.adviceslip.com/advice", {}),
    ("W05-zen-quotes", "Zen Quotes random", "https://zenquotes.io/api/random", {}),
    ("W06-quotable", "Quotable random", "https://api.quotable.io/quotes/random", {}),
    ("W07-jokeapi", "JokeAPI safe-mode", "https://v2.jokeapi.dev/joke/Any?safe-mode", {}),
    ("W08-official-joke", "Official Joke random", "https://official-joke-api.appspot.com/random_joke", {}),
    ("W09-dad-joke", "icanhazdadjoke", "https://icanhazdadjoke.com/", {"Accept": "application/json", "User-Agent": UA_VERIF}),
    ("W10-cat-facts", "Cat Facts", "https://catfact.ninja/fact", {}),
    ("W11-dog-facts", "Dog Facts", "https://dogapi.dog/api/v2/facts?limit=1", {}),
    ("W12-fishwatch", "FishWatch species", "https://www.fishwatch.gov/api/species", {}),
    ("W13-songsterr", "Songsterr search Beatles", "https://www.songsterr.com/a/ra/songs.json?pattern=Beatles", {}),
    ("W14-itunes", "iTunes Search Coldplay", "https://itunes.apple.com/search?term=coldplay&limit=1", {}),
    ("W15-spaceflight-news", "Spaceflight News articles", "https://api.spaceflightnewsapi.net/v4/articles/?limit=1", {}),
    ("W16-city-bikes", "City Bikes networks", "https://api.citybik.es/v2/networks?fields=id,name,location", {}),
    ("W17-metaweather", "MetaWeather search Jakarta", "https://www.metaweather.com/api/location/search/?query=jakarta", {}),
    ("W18-nasa-demo", "NASA APOD (no key, expect error payload)", "https://api.nasa.gov/planetary/apod", {}),
    # follow-ups
    ("X01-jolpica", "Jolpica F1 2024 (Ergast successor)", "https://api.jolpi.ca/ergast/f1/2024.json?limit=1", {}),
    ("X02-translate-real", "Translate azharimm real endpoint", "https://api-translate.azharimm.site/translate?engine=google&text=Welcome&to=id", {}),
    ("X03-restcountries-v5", "REST Countries v5 name Indonesia", "https://restcountries.com/v5/name/indonesia", {}),
    ("X04-restcountries-v5b", "REST Countries v5 alpha IDN", "https://restcountries.com/v5/alpha/IDN", {}),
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
            try:
                parsed = json.loads(body.decode("utf-8", "replace"))
                is_json = True
                keys = list(parsed.keys())[:8] if isinstance(parsed, dict) else f"list[{len(parsed)}]"
            except Exception:
                is_json = False
                keys = None
            return {"id": pid, "label": label, "url": url, "final_url": r.geturl(),
                    "status": r.status, "seconds": dt, "content_type": r.headers.get("Content-Type", ""),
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

with open(os.path.join(OUT, "probe_summary2.json"), "w") as f:
    json.dump({"date": "2026-12-01", "probes": results}, f, indent=1, ensure_ascii=False)
ok = sum(1 for r in results if r["status"] == 200)
print(f"\nTOTAL {len(results)} probes, HTTP 200: {ok}, non-200/error: {len(results)-ok}")
