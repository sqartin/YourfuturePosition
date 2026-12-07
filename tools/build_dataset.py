#!/usr/bin/env python3
"""YÖK Atlas ham verisinden uygulamanın veri setini üretir.

Kullanım:
  python3 tools/yokatlas_fetch.py build/yokatlas_lisans.json
  python3 tools/build_dataset.py build/yokatlas_lisans.json app/src/main/assets

Üretilen dosyalar:
  universities.json  Türkiye'deki devlet ve vakıf üniversiteleri (KKTC/yurt dışı hariç)
  departments.json   Bölümler (YÖK program grupları) + alan profilleri (tahmini mezun modeli)
  programs.json      Hangi üniversitede hangi bölüm var; kontenjan, taban puan, başarı sırası, ücret

Seçicilik düzeyi (tier 1–4): bir programın en iyi başarı sırasının, aynı bölümü açan tüm
programlar içindeki yüzdelik dilimi. Üniversite düzeyi: programlarının medyan yüzdelik dilimi.
"""
import collections
import datetime
import json
import os
import re
import statistics
import sys

sys.path.insert(0, os.path.dirname(__file__))
import field_profiles as fp  # noqa: E402

TR_UPPER_TO_LOWER = {"I": "ı", "İ": "i"}
LOWER_WORDS = {"ve", "ile"}
# Türkiye dışındaki kampüsler (seçicilik ve ana şehir hesabına katılmaz, varyant olarak gösterilir)
FOREIGN_CAMPUS = {"KIBRIS", "BOSNA-HERSEK"}
KEEP_UPPER = {"ODTÜ", "KKTC", "(KKTC-GÜZELYURT)", "İTÜ", "TOBB", "MEF", "TED", "KTO", "OSTİM", "SANKO", "THK", "AİBÜ"}


def tr_lower(s):
    return "".join(TR_UPPER_TO_LOWER.get(c, c.lower()) for c in s)


def tr_title(s):
    """'İSTANBUL TEKNİK ÜNİVERSİTESİ' -> 'İstanbul Teknik Üniversitesi'."""
    def word(w, first):
        if w in KEEP_UPPER:
            return w
        parts = w.split("-")
        out = []
        for p in parts:
            low = tr_lower(p)
            if (not first and low in LOWER_WORDS) or (out and len(low) == 1):  # "Bezm-i Âlem"
                out.append(low)
            elif low:
                lead = 0
                while lead < len(low) and not low[lead].isalpha():
                    lead += 1
                head = low[lead:lead + 1]
                head = "İ" if head == "i" else head.upper()
                out.append(low[:lead] + head + low[lead + 1:])
            else:
                out.append(low)
        return "-".join(out)
    words = s.split()
    return " ".join(word(w, i == 0) for i, w in enumerate(words))


def tier_of(p, cuts):
    for t, c in enumerate(cuts, start=1):
        if p < c:
            return t
    return len(cuts) + 1


def main(raw_path, out_dir):
    raw = json.load(open(raw_path, encoding="utf-8"))
    year = raw["yil"]
    rows = [r for r in raw["programlar"]
            if r["universiteTuru"] in ("DEVLET", "VAKIF") and r.get("ogrenimTuruAdi") == "Örgün Öğretim"]

    # --- Üniversiteler
    unis, campus_cities = {}, collections.defaultdict(collections.Counter)
    for r in rows:
        if r["uniIlAdi"] not in FOREIGN_CAMPUS:
            campus_cities[r["universiteId"]][r["uniIlAdi"]] += 1
    for r in rows:
        uid = r["universiteId"]
        if uid not in unis:
            # YÖK bazı adların sonuna şehir ekler: "BOĞAZİÇİ ÜNİVERSİTESİ (İSTANBUL)"
            m = re.search(r"\(([^)]*)\)\s*$", r["universiteAdi"])
            name = tr_title(re.sub(r"\s*\([^)]*\)\s*$", "", r["universiteAdi"]))
            city = m.group(1) if m else campus_cities[uid].most_common(1)[0][0]
            unis[uid] = {"id": fp.slug(name), "yokId": uid, "name": name,
                         "city": tr_title(city), "type": r["universiteTuru"]}
    assert len({u["id"] for u in unis.values()}) == len(unis), "üniversite id çakışması"

    # --- Bölümler
    by_group = collections.defaultdict(list)
    for r in rows:
        by_group[r["birimGrupAdi"]].append(r)
    departments, stats = [], collections.Counter()
    for gname, rs in sorted(by_group.items(), key=lambda kv: fp.slug(kv[0])):
        score_type = collections.Counter(r["puanTuru"] for r in rs).most_common(1)[0][0]
        group, profile, roles, how = fp.classify(gname, score_type)
        stats[how] += 1
        d = {
            "id": fp.slug(gname),
            "yokGroupId": next((r["birimGrupId"] for r in rs if r.get("birimGrupId")), None),
            "name": gname,
            "faculty": tr_title(collections.Counter(r["fymkAdi"] for r in rs).most_common(1)[0][0]),
            "group": group,
            "years": collections.Counter(r["ogrenimSuresi"] for r in rs).most_common(1)[0][0],
            "scoreType": score_type,
        }
        if gname in fp.DEPARTMENT_ALIASES:
            d["aliases"] = fp.DEPARTMENT_ALIASES[gname]
        if profile:
            d["profile"] = profile
        if roles:
            d["roles"] = roles
        departments.append(d)
    dep_id = {d["name"]: d["id"] for d in departments}

    # --- Programlar (üniversite x bölüm), varyantlar: dil, burs, fakülte/kampüs
    progs = collections.defaultdict(list)
    for r in rows:
        progs[(r["universiteId"], r["birimGrupAdi"])].append(r)

    def typical_rank(rs):
        """Programın seçiciliği: en iyi başarı sırası ile kontenjan ağırlıklı medyanın geometrik ortalaması."""
        pairs = sorted((r["basariSirasi"], max(r.get("kontenjan") or 1, 1)) for r in rs
                       if r.get("basariSirasi") and r.get("ilAdi") not in FOREIGN_CAMPUS
                       and "Uyruklu" not in r["birimAdi"])
        if not pairs:
            return None
        half, acc, median = sum(w for _, w in pairs) / 2, 0, pairs[-1][0]
        for rank, w in pairs:
            acc += w
            if acc >= half:
                median = rank
                break
        # En iyi kontenjan (program kalitesi) ile tipik kontenjanın geometrik ortalaması
        return (pairs[0][0] * median) ** 0.5

    # Bölüm içinde seçicilik yüzdeliği
    pct = {}
    for gname in by_group:
        keyed = [(typical_rank(progs[k]), k) for k in progs if k[1] == gname]
        ranked = sorted(x for x in keyed if x[0] is not None)
        n = len(ranked)
        for i, (_, k) in enumerate(ranked):
            pct[k] = i / (n - 1) if n > 1 else 0.5

    PROGRAM_CUTS = (0.10, 0.35, 0.70)
    UNI_CUTS = (0.10, 0.33, 0.62)
    uni_pcts = collections.defaultdict(list)
    for k, p in pct.items():
        uni_pcts[k[0]].append(p)
    for uid, u in unis.items():
        ps = uni_pcts.get(uid)
        u["tier"] = tier_of(statistics.median(ps), UNI_CUTS) if ps else 4

    programs = []
    for (uid, gname), rs in sorted(progs.items(), key=lambda kv: (unis[kv[0][0]]["id"], dep_id[kv[0][1]])):
        u = unis[uid]
        domestic = [r for r in rs if r.get("ilAdi") not in FOREIGN_CAMPUS] or rs
        faculty = collections.Counter(r["fymkAdi"] for r in domestic).most_common(1)[0][0]
        variants = []
        for r in sorted(rs, key=lambda r: (r.get("basariSirasi") or 10**9)):
            v = {"code": r["kilavuzKodu"], "name": r["birimAdi"], "language": r.get("ogrenimDiliAdi"),
                 "quota": r.get("kontenjan") or 0}
            if r.get("bursOraniAdi"):
                v["scholarship"] = r["bursOraniAdi"]
            if r["fymkAdi"] != faculty:
                v["faculty"] = tr_title(r["fymkAdi"])
            city = tr_title(r.get("ilAdi") or r["uniIlAdi"])
            if city != u["city"]:
                v["city"] = city
            if r.get("minPuan"):
                v["minScore"] = round(float(r["minPuan"]), 2)
            if r.get("basariSirasi"):
                v["rank"] = r["basariSirasi"]
            if r.get("ucret"):
                v["fee"] = r["ucret"]
            variants.append(v)
        p = pct.get((uid, gname))
        programs.append({
            "university": u["id"], "department": dep_id[gname], "faculty": tr_title(faculty),
            "years": collections.Counter(r["ogrenimSuresi"] for r in rs).most_common(1)[0][0],
            "scoreType": collections.Counter(r["puanTuru"] for r in rs).most_common(1)[0][0],
            "tier": tier_of(p, PROGRAM_CUTS) if p is not None else u["tier"],
            "variants": variants,
        })

    # --- Kısaltmalar
    aliases = json.load(open(os.path.join(os.path.dirname(__file__), "university_aliases.json"), encoding="utf-8"))
    by_id = {u["id"]: u for u in unis.values()}
    missing = [k for k in aliases if k not in by_id]
    if missing:
        print("UYARI: kısaltması tanımlı ama YÖK Atlas'ta bulunamayan:", missing, file=sys.stderr)
    universities = []
    for u in sorted(unis.values(), key=lambda u: u["id"]):
        a = aliases.get(u["id"], {})
        out = {"id": u["id"], "yokId": u["yokId"], "name": u["name"]}
        out.update(a)
        out.update({"city": u["city"], "type": u["type"], "tier": u["tier"]})
        universities.append(out)

    today = datetime.date.today().isoformat()
    meta = {
        "version": 2, "referenceYear": year, "currency": "TRY", "eurTry": 50.0,
        "dataQuality": "KARMA",
        "source": f"YÖK Atlas {year} tercih kılavuzu (yokatlas.yok.gov.tr), {today} tarihinde alındı",
        "note": ("Üniversite, bölüm, kontenjan, taban puan, başarı sırası ve ücretler YÖK Atlas'tan alınmıştır. "
                 "Mezunların çalışma durumu ve maaşları ise TAHMİNİDİR: alan bazlı kamuya açık göstergelerden "
                 "türetilmiş bir modelle hesaplanır ve programın seçicilik düzeyine (başarı sırası) göre ayarlanır. "
                 "YÖK Atlas program bazında mezun istihdam/maaş verisi yayımlamamaktadır."),
    }
    dump = lambda name, obj: json.dump(obj, open(os.path.join(out_dir, name), "w", encoding="utf-8"),
                                       ensure_ascii=False, separators=(",", ":"))
    dump("universities.json", universities)
    dump("departments.json", {"meta": meta, "groups": fp.groups, "departments": departments})
    dump("programs.json", programs)
    print(f"{len(universities)} üniversite, {len(departments)} bölüm, {len(programs)} program, "
          f"{sum(len(p['variants']) for p in programs)} varyant; eşleşme: {dict(stats)}", file=sys.stderr)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
