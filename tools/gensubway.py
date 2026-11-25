# Regenerates app/src/main/assets/subway/stations.json from two open station files:
#  1. Seoul Metro lines 1-8 (data.go.kr dataset 15099316, "서울교통공사_1_8호선 역사 좌표(위경도) 정보").
#  2. The national urban railway station file from the Korea Rail Information Center, for Line 9,
#     Shinbundang, AREX, Ui-Sinseol and Sillim (data.go.kr dataset 15093755, file at
#     https://data.kric.go.kr/rips/M_01_01/detail.do?id=32, "전체_도시철도역사정보_YYYYMMDD.xlsx").
#     The same file gives the Korail sections: Line 1 beyond Seoul Station and Cheongnyangni, the
#     Line 3/4/7/8 extensions, Suin-Bundang, Gyeongui-Jungang, Gyeongchun, Gyeonggang and Seohae.
# Both are free to use without restrictions.
# Run: python3 tools/gensubway.py <lines1-8.csv> <kric.xlsx> app/src/main/assets/subway/stations.json
# (the .xlsx needs openpyxl: pip install openpyxl)
import csv, json, sys, os, re

src, kric, out = sys.argv[1], sys.argv[2], sys.argv[3]
raw = open(src, "rb").read()
try:
    text = raw.decode("utf-8-sig")
except UnicodeDecodeError:
    text = raw.decode("cp949")  # the portal serves CP949
rows = list(csv.DictReader(text.splitlines()))

# The 2025-08-14 file has five stations with wrong coordinates. Approximate positions; replace
# when the source file is corrected.
FIXES = {
    "2515": (37.560183, 126.825419),  # 마곡 (file: same as 발산)
    "2516": (37.558598, 126.837668),  # 발산
    "217": (37.511687, 127.086162),   # 잠실새내 (file: same as 잠실나루)
    "244": (37.5621, 127.0509),       # 용답 (file: near City Hall); from the KRIC file
    "245": (37.5698, 127.0470),       # 신답 (file: 용답's position); from the KRIC file
}

stations = {}
for r in rows:
    code = r["고유역번호(외부역코드)"].strip()
    lat, lng = FIXES.get(code, (float(r["위도"]), float(r["경도"])))
    stations[code] = {"name": r["역명"].strip(), "line": r["호선"].strip(), "lat": lat, "lng": lng}

def run(a, b):
    return [str(c) for c in range(a, b + 1)]

# Track order per line. Consecutive codes in a chain are neighbours; branches are extra chains.
chains = {
    "1": [["150", "151", "152", "153", "154", "155", "159", "156", "157", "158"]],
    "2": [
        run(201, 243) + ["201"],                 # the loop
        ["211", "244", "245", "250", "246"],     # Seongsu branch: 성수-용답-신답-용두-신설동
        ["234", "247", "248", "249", "200"],     # Sinjeong branch: 신도림-도림천-양천구청-신정네거리-까치산
    ],
    "3": [run(309, 342)],
    "4": [run(409, 434)],
    "5": [
        run(2511, 2554) + run(2562, 2566),       # 방화 - 상일동 - 하남검단산
        ["2549"] + run(2555, 2561),              # Macheon branch from 강동
    ],
    "6": [
        ["2611", "2612", "2613", "2614", "2616", "2617", "2611"],  # Eungam loop
        ["2611"] + run(2618, 2648) + ["2615", "2649"],           # 응암 - 봉화산 - 신내
    ],
    "7": [run(2711, 2752)],
    "8": [run(2811, 2821) + ["2828"] + run(2822, 2827)],
}

# Lines from the KRIC file: app line key -> the file's 노선번호. Station codes sort in track order
# on each of these (AREX's later infill stations are A042, A071, A072 and sort into place).
KRIC_LINES = {"9": "S1109", "신분당": "I11D1", "공항철도": "I28A1", "우이신설": "L11UI", "신림": "L11SL"}

def short(name):
    return re.sub(r"\(.*?\)", "", name).strip()  # "양재(서초구청)" -> "양재", as the routing API names it

import openpyxl
rows = list(openpyxl.load_workbook(kric, read_only=True).active.iter_rows(values_only=True))
col = {h: i for i, h in enumerate(rows[0])}
for key, route_no in KRIC_LINES.items():
    codes = []
    for r in rows[1:]:
        if r[col["노선번호"]] != route_no:
            continue
        code = str(r[col["역번호"]]).strip()
        assert code not in stations, f"code {code} on line {key} clashes with line {stations[code]['line']}"
        stations[code] = {"name": short(r[col["역사명"]]), "line": key,
                          "lat": round(float(r[col["역위도"]]), 6), "lng": round(float(r[col["역경도"]]), 6)}
        codes.append(code)
    assert len(codes) >= 10, f"line {key}: only {len(codes)} stations"
    chains[key] = [sorted(codes)]

# Korail-run sections (한국철도공사, plus the Line 4/7/8 extensions run by others). Their codes don't
# sort in track order and the same code can sit on two lines (금정 1708 on Lines 1 and 4), so the
# order is written out and each station is stored as "<line>:<code>". "K…" is a code from the KRIC
# file; a bare code is a Seoul Metro station above, where the extension joins it.
KRIC_FIXES = {"1204": (37.606596, 127.107654)}  # 양원: the file has a namesake in Gyeongbuk
LINE1_GYEONGBU = ("K1701 K1702 K1714 K1703 K1704 K1705 K1706 K1707 K1708 K1709 K1729 K1710 K1711 K1712 K1713 "
                  "K1715 K1716 K1717 K1718 K1719 K1720 K1721 K1722 K1723 K1724 K1725 K1726 K1727 K1728 "
                  "K1401 K1402 K1403 K1404 K1405 K1407 K1408")
JUNGANG = ("K1014 K1015 K1201 K1202 K1203 K1204 K1205 K1206 K1207 K1208 K1209 K1210 K1211 K1212 K1213 K1214 "
           "K1215 K1216 K1217 K1218 K1219 K1220")
KORAIL = {
    "1": [
        "150 K1002 K1003 K1004 K1005 K1032 K1006 K1007 K1701",           # 서울역 - 구로
        LINE1_GYEONGBU,                                                   # 구로 - 신창
        "K1701 K1813 K1801 K1802 K1821 K1803 K4804 K1804 K1822 K1805 K1815 K1806 K1807 K1808 K1816 "
        "K1809 K1823 K1810 K1817 K1811 K1812",                            # 구로 - 인천
        "K1703 K1750",                                                    # 금천구청 - 광명
        "K1716 K1749",                                                    # 병점 - 서동탄
        "158 K1015 K1016 K1017 K1018 K1019 K1020 K1021 K1022 K1901 K1902 K1903 K1904 K1905 K1906 "
        "K1907 K1908 K1909 K1910 K1911 K1912 K1913 K1914 K1915 K1916 K1917 K1918 K1919",  # 청량리 - 연천
    ],
    "3": ["K1958 K1957 K1956 K1955 K1954 K1953 K1952 K1951 K1948 K1950 309"],           # 대화 - 지축
    "4": [
        "409 K0408 K0406 K0405",                                          # 당고개 - 진접
        "434 K1450 K1451 K1452 K1453 K1454 K1455 K1456 K1457 K1708 K1751 K1763 K1752 K1753 K1754 "
        "K1755 K1756 K1757 K1758 K1759 K1760 K1761 K1762",                # 남태령 - 오이도
    ],
    "7": ["2752 K3753 K3754 K3755 K3756 K3757 K3758 K3759 K3760 K3761 K3762 K3763"],     # 온수 - 석남
    "8": ["2811 K0809 K808 K807 K806 K805 K804"],                                        # 암사 - 별내
    "수인분당": [
        "K1014 K1013 K1847 K1848 K1849 K1850 K1023 K1024 K1025 K1026 K1027 K1028 K1030 K1031 K1851 "
        "K1852 K1853 K1854 K1860 K1855 K1856 K1857 K1858 K1859 K1862 K1861 K1863 K1864 K1865 K1866 "
        "K1867 K1868 K1869 K1870 K1871 K1872 K1846 K1873 K1874 K1875 K1876 K1877 K1755 K1756 K1757 "
        "K1758 K1759 K1760 K1761 K1762 K1878 K1879 K1880 K1881 K1882 K1883 K1884 K1885 K1886 K1888 "
        "K1889 K1890 K1891",                                              # 청량리 - 수원 - 인천
    ],
    "경의중앙": [
        "K1286 K1285",                                                    # 운천 - 임진강
        "K1284 K1286",
        "K1284 K1283 K1282 K1280 K1279 K1278 K1277 K1276 K1275 K1274 K1273 K1272 K1953 K1271 K1270 "
        "K1269 K1268 K1267 K1266 K1265 K1264 K1263 K1262 K1261 K1003 K1008 K1009 K1010 K1011 K1012 "
        "K1013 " + JUNGANG,                                               # 문산 - 용산 - 지평
        "K1265 K1252 K1251",                                              # 가좌 - 서울역
    ],
    "경춘": [
        "K1014 K1015 K1201 K1202 K1203 K1311 K1312 K1313 K1314 K1315 K1316 K1317 K1318 K1319 K1320 "
        "K1321 K1322 K1323 K1324 K1325 K1326 K1327 K1328 K1329",          # 청량리 - 춘천
        "K1019 K1202",                                                    # 광운대 - 상봉
    ],
    "경강": ["K1501 K1512 K1502 K1503 K1504 K1505 K1506 K1507 K1508 K1509 K1510 K1511"],  # 판교 - 여주
    "서해": ["K1275 K1274 K1273 K1272 K1953 K1271 K1980 K1981 K1982 K4804 K4805 K4806 K4807 K4808 "
             "K4809 K4810 K4811 K4812 K4813 K4814 K4815"],              # 일산 - 원시
}

kric_by_code = {}
for r in rows[1:]:
    code = str(r[col["역번호"]]).strip()
    if code in kric_by_code:
        continue
    lat, lng = KRIC_FIXES.get(code, (float(r[col["역위도"]]), float(r[col["역경도"]])))
    name = short(r[col["역사명"]])
    kric_by_code[code] = {"name": name[:-1] if name.endswith("역") and len(name) > 2 else name,
                          "lat": round(lat, 6), "lng": round(lng, 6)}

for line, specs in KORAIL.items():
    for spec in specs:
        chain = []
        for tok in spec.split():
            if tok.startswith("K"):
                code = tok[1:]
                assert code in kric_by_code, f"line {line}: {code} not in the KRIC file"
                key = f"{line}:{code}"
                stations.setdefault(key, {**kric_by_code[code], "line": line})
                chain.append(key)
            else:
                chain.append(tok)
        chains.setdefault(line, []).append(chain)

# Official English names (영문역사명), matched by bare Korean name so Seoul Metro's stations get
# theirs too. Lines outside the capital area are skipped: their names can clash (시청 in Busan).
NON_CAPITAL = ("S26", "L26", "I26", "S27", "I27", "S29", "S30", "L48")
def bare(name):
    n = short(name)
    return n[:-1] if n.endswith("역") and len(n) > 2 else n
EN_FIXES = {  # missing (renamed stations) or misspelt in the file
    "당고개": "Danggogae", "뚝섬유원지": "Ttukseom Resort", "한대앞": "Hanyang Univ. at Ansan",
    "북한산우이": "Bukhansan Ui", "서울": "Seoul Station", "서울지방병무청": "Seoul Regional Military Manpower Office",
}
def clean_en(en):
    en = re.sub(r"\s+", " ", str(en)).strip().replace("\u2018", "'").replace("\u2019", "'")
    en = re.sub(r"\s+(Station|Stn\.?)$", "", en, flags=re.I)
    en = re.sub(r"(\d)\(\w+\)ga\b", r"\1-ga", en)       # "Euljiro 1(il)ga" -> "Euljiro 1-ga"
    en = re.sub(r"\s*\(.*?\)\s*", " ", en).strip()      # drop subtitles: "Ichon (National Museum…)"
    en = re.sub(r"([a-z])([A-Z])", r"\1 \2", en)         # "PyeongtaekJije" -> "Pyeongtaek Jije"
    return en[:1].upper() + en[1:]
english = {}
for r in rows[1:]:
    en = r[col["영문역사명"]]
    if en and not str(r[col["노선번호"]]).startswith(NON_CAPITAL):
        english.setdefault(bare(r[col["역사명"]]), clean_en(en))
english.update(EN_FIXES)
missing = sorted({v["name"] for v in stations.values() if bare(v["name"]) not in english})
for v in stations.values():
    if bare(v["name"]) in english:
        v["en"] = english[bare(v["name"])]
print("no English name:", missing)

for line, cs in chains.items():
    for c in cs:
        for code in c:
            assert code in stations, f"line {line}: unknown code {code}"
            assert stations[code]["line"] == line, f"code {code} is on line {stations[code]['line']}, not {line}"

os.makedirs(os.path.dirname(out), exist_ok=True)
with open(out, "w", encoding="utf-8") as f:
    json.dump({
        "source": "data.go.kr 15099316 (Seoul Metro lines 1-8) and 15093755 (KRIC national station file, incl. Korail)",
        "stations": stations,
        "chains": chains,
    }, f, ensure_ascii=False, separators=(",", ":"))
print(f"{len(stations)} stations -> {out}")
