#!/usr/bin/env python3
"""Bikin app/src/main/assets/ratings.json (label umur: SU, 13+, 16+, 17+, 18+) sebelum APK dibuat.

Dipanggil otomatis oleh Gradle (task generateRatings). Data di-bake ke dalam APK, jadi app gak
perlu request apa-apa ke internet buat label umur (hemat kuota). Gagal = diem aja, build jalan terus.
Cuma ngambil judul yang belum ada di file, dan dilewat kalau file masih baru (< 20 jam).
"""
import json
import os
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

BASE = "https://api.themoviedb.org/3"
MAX_AGE = 20 * 3600
DEADLINE = time.time() + 240

LISTS = {
    "m": [("movie/popular", 10), ("movie/top_rated", 10), ("movie/now_playing", 3),
          ("movie/upcoming", 3), ("trending/movie/week", 3)],
    "t": [("tv/popular", 10), ("tv/top_rated", 10), ("tv/on_the_air", 3),
          ("tv/airing_today", 2), ("trending/tv/week", 3)],
}

_US = {"G": "SU", "TV-Y": "SU", "TV-G": "SU", "TV-Y7": "SU", "PG": "13+", "TV-PG": "13+",
       "PG-13": "13+", "TV-14": "16+", "R": "17+", "NC-17": "18+", "TV-MA": "18+"}


def label(cert):
    """Ubah sertifikasi (gaya Indonesia atau AS) jadi label ala Netflix. None kalau gak dikenal."""
    c = (cert or "").strip().upper()
    if not c:
        return None
    if c == "SU":
        return "SU"
    if c.endswith("+") and c[:-1].isdigit():
        return "18+" if int(c[:-1]) >= 18 else c
    return _US.get(c)


def pick(entries):
    """entries: list of (negara, sertifikasi). Utamakan Indonesia, lalu AS."""
    for country in ("ID", "US"):
        for c, cert in entries:
            if c == country and label(cert):
                return label(cert)
    return None


def fetch(key, path, **params):
    query = "&".join(["api_key=" + key] + ["%s=%s" % (k, v) for k, v in params.items()])
    url = "%s/%s?%s" % (BASE, path, query)
    for attempt in range(3):
        if time.time() > DEADLINE:
            return None
        try:
            with urllib.request.urlopen(url, timeout=10) as r:
                return json.loads(r.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            if e.code == 429:
                time.sleep(2 + attempt * 2)
                continue
            return None
        except Exception:
            time.sleep(1)
    return None


def collect_ids(key, kind):
    jobs = [(path, page) for path, pages in LISTS[kind] for page in range(1, pages + 1)]
    ids = set()

    def one(job):
        data = fetch(key, job[0], page=job[1])
        return [x["id"] for x in (data or {}).get("results", []) if "id" in x]

    with ThreadPoolExecutor(8) as pool:
        for found in pool.map(one, jobs):
            ids.update(found)
    return ids


def rating_for(key, kind, tmdb_id):
    if kind == "m":
        data = fetch(key, "movie/%d/release_dates" % tmdb_id)
        if data is None:
            return None  # gagal ambil: nanti dicoba lagi
        entries = [(r.get("iso_3166_1"), d.get("certification"))
                   for r in data.get("results", []) for d in r.get("release_dates", [])]
    else:
        data = fetch(key, "tv/%d/content_ratings" % tmdb_id)
        if data is None:
            return None
        entries = [(r.get("iso_3166_1"), r.get("rating")) for r in data.get("results", [])]
    return pick(entries) or ""  # "" = sudah dicek tapi gak ada label


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/assets/ratings.json"
    key = os.environ.get("TMDB_KEY", "").strip()
    if not key or key == "null":
        print("ratings: API key kosong, dilewat")
        return
    data = {"updated": 0, "m": {}, "t": {}}
    try:
        with open(out, encoding="utf-8") as f:
            old = json.load(f)
        data.update({k: old.get(k, data[k]) for k in data})
    except Exception:
        pass
    known = len(data["m"]) + len(data["t"])
    if known > 0 and time.time() - float(data.get("updated") or 0) < MAX_AGE and not os.environ.get("FORCE_RATINGS"):
        print("ratings: masih baru, dilewat (%d judul)" % known)
        return
    added = 0
    for kind in ("m", "t"):
        ids = [i for i in collect_ids(key, kind) if str(i) not in data[kind]]
        print("ratings: %s -> %d judul baru" % (kind, len(ids)))
        with ThreadPoolExecutor(8) as pool:
            for tmdb_id, value in zip(ids, pool.map(lambda i: rating_for(key, kind, i), ids)):
                if value is not None:
                    data[kind][str(tmdb_id)] = value
                    added += 1
    if added == 0 and known == 0:
        print("ratings: gak ada data baru, file gak diubah")
        return
    data["updated"] = int(time.time())
    tmp = out + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(data, f, separators=(",", ":"))
    os.replace(tmp, out)
    print("ratings: tersimpan, %d judul baru (total %d)" % (added, len(data["m"]) + len(data["t"])))


if __name__ == "__main__":
    try:
        main()
    except Exception as e:  # jangan pernah bikin build gagal
        print("ratings: dilewat (%s)" % e)
