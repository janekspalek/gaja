# Regenerates app/src/main/assets/subway/stations.json from two open station files:
#  1. Seoul Metro lines 1-8 (data.go.kr dataset 15099316, "서울교통공사_1_8호선 역사 좌표(위경도) 정보").
#  2. The national urban railway station file from the Korea Rail Information Center, for Line 9,
#     Shinbundang, AREX, Ui-Sinseol and Sillim (data.go.kr dataset 15093755, file at
#     https://data.kric.go.kr/rips/M_01_01/detail.do?id=32, "전체_도시철도역사정보_YYYYMMDD.xlsx").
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

# The 2025-08-14 file has three stations with copied coordinates. Approximate positions; replace
# when the source file is corrected.
FIXES = {
    "2515": (37.560183, 126.825419),  # 마곡 (file: same as 발산)
    "2516": (37.558598, 126.837668),  # 발산
    "217": (37.511687, 127.086162),   # 잠실새내 (file: same as 잠실나루)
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

for line, cs in chains.items():
    for c in cs:
        for code in c:
            assert code in stations, f"line {line}: unknown code {code}"
            assert stations[code]["line"] == line, f"code {code} is on line {stations[code]['line']}, not {line}"

os.makedirs(os.path.dirname(out), exist_ok=True)
with open(out, "w", encoding="utf-8") as f:
    json.dump({
        "source": "data.go.kr 15099316 (Seoul Metro lines 1-8) and 15093755 (KRIC national station file)",
        "stations": stations,
        "chains": chains,
    }, f, ensure_ascii=False, separators=(",", ":"))
print(f"{len(stations)} stations -> {out}")
