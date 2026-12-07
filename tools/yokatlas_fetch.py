#!/usr/bin/env python3
"""YÖK Atlas tercih kılavuzundaki tüm LİSANS programlarını indirir.

Kullanım:  python3 tools/yokatlas_fetch.py build/yokatlas_lisans.json

Kaynak: https://yokatlas.yok.gov.tr/api/tercih-kilavuz/search (sitenin kendi kullandığı API).
Uzun açıklama metinleri (kosulList) atılır; geri kalan alanlar olduğu gibi saklanır.
"""
import json
import sys
import time
import urllib.request

API = "https://yokatlas.yok.gov.tr/api/tercih-kilavuz/search"
LISANS = 46
PAGE_SIZE = 500
DELAY_S = 1.0


def fetch_page(page: int) -> dict:
    body = json.dumps({
        "filters": {"birimTuruId": LISANS},
        "page": page, "size": PAGE_SIZE,
        "sortBy": "basariSirasi", "direction": "ASC",
    }).encode()
    req = urllib.request.Request(API, data=body, headers={
        "Content-Type": "application/json",
        "User-Agent": "YourFuturePosition-dataset-builder",
    })
    for attempt in range(4):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return json.load(r)
        except Exception as e:  # ağ hatası: bekle ve tekrar dene
            if attempt == 3:
                raise
            print(f"  sayfa {page} hata: {e}; tekrar deneniyor", file=sys.stderr)
            time.sleep(2 ** (attempt + 1))
    raise RuntimeError("unreachable")


def main(out_path: str) -> None:
    first = fetch_page(0)
    total_pages, year = first["totalPages"], first.get("yil")
    rows = list(first["content"])
    for page in range(1, total_pages):
        time.sleep(DELAY_S)
        rows.extend(fetch_page(page)["content"])
        print(f"  {page + 1}/{total_pages} sayfa, {len(rows)} kayıt", file=sys.stderr)
    for r in rows:
        r.pop("kosulList", None)
    assert len(rows) == first["totalElements"], (len(rows), first["totalElements"])
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump({"yil": year, "kaynak": API, "programlar": rows}, f, ensure_ascii=False)
    print(f"{len(rows)} program kaydı ({year}) -> {out_path}", file=sys.stderr)


if __name__ == "__main__":
    main(sys.argv[1])
