# Regenerates app/src/main/assets/mock. Run: python3 tools/genmock.py app/src/main/assets/mock
import json, sys, os
out = sys.argv[1]
ok = {"headerCd": "0", "headerMsg": "정상적으로 처리되었습니다.", "itemCount": "0"}

places = [
 ("gangnam","강남역","서울 강남구 강남대로 396",37.4979,127.0276),
 ("coex","코엑스몰","서울 강남구 영동대로 513 · COEX Mall",37.5116,127.0595),
 ("samseong","삼성역","서울 강남구 테헤란로 538 · Samseong Stn.",37.5088,127.0631),
 ("hongdae","홍대입구역","서울 마포구 양화로 160 · Hongik Univ. Stn.",37.5572,126.9245),
 ("gyeongbokgung","경복궁","서울 종로구 사직로 161 · Gyeongbokgung Palace",37.5796,126.9770),
 ("gwanghwamun","광화문광장","서울 종로구 세종대로 172 · Gwanghwamun Square",37.5725,126.9769),
 ("seoulstn","서울역","서울 용산구 한강대로 405 · Seoul Station",37.5547,126.9707),
 ("myeongdong","명동","서울 중구 명동길 · Myeongdong",37.5636,126.9850),
 ("cityhall","서울시청","서울 중구 세종대로 110 · Seoul City Hall",37.5663,126.9779),
 ("yeouido","여의도역","서울 영등포구 여의나루로 40 · Yeouido Stn.",37.5216,126.9243),
 ("jamsil","잠실역","서울 송파구 올림픽로 265 · Jamsil Stn.",37.5133,127.1001),
 ("lotteworld","롯데월드타워","서울 송파구 올림픽로 300 · Lotte World Tower",37.5126,127.1025),
 ("ddp","동대문디자인플라자","서울 중구 을지로 281 · DDP",37.5665,127.0092),
 ("namsan","N서울타워","서울 용산구 남산공원길 105 · N Seoul Tower",37.5512,126.9882),
 ("itaewon","이태원역","서울 용산구 이태원로 177 · Itaewon Stn.",37.5345,126.9946),
 ("seongsu","성수역","서울 성동구 아차산로 100 · Seongsu Stn.",37.5446,127.0559),
]
loc = {"msgHeader": {**ok, "itemCount": str(len(places))}, "msgBody": {"itemList": [
  {"poiId": i, "poiNm": n, "addr": a, "gpsX": str(x), "gpsY": str(y)} for i,n,a,y,x in places]}}

def S(name, y, x): return (name, y, x)
L2E = [S("강남",37.4979,127.0276),S("역삼",37.5006,127.0364),S("선릉",37.5045,127.0490),S("삼성",37.5088,127.0631),
       S("종합운동장",37.5109,127.0736),S("잠실새내",37.5115,127.0863),S("잠실",37.5133,127.1001)]
L2W = [S("홍대입구",37.5572,126.9245),S("신촌",37.5552,126.9369),S("이대",37.5567,126.9460),S("아현",37.5573,126.9560),
       S("충정로",37.5600,126.9636),S("시청",37.5642,126.9770),S("을지로입구",37.5660,126.9826),S("을지로3가",37.5663,126.9910)]
L3 = [S("을지로3가",37.5663,126.9926),S("종로3가",37.5717,126.9915),S("안국",37.5765,126.9854),S("경복궁",37.5757,126.9735)]
L5 = [S("광화문",37.5710,126.9768),S("종로3가",37.5714,126.9921)]
SBD = [S("강남",37.4966,127.0285),S("신논현",37.5045,127.0250)]
L9 = [S("신논현",37.5045,127.0250),S("언주",37.5073,127.0340),S("선정릉",37.5103,127.0436),S("삼성중앙",37.5131,127.0530),S("봉은사",37.5142,127.0602)]
L9X = [S("여의도",37.5216,126.9243),S("노량진",37.5141,126.9425),S("동작",37.5029,126.9792),S("고속터미널",37.5048,127.0049),
       S("신논현",37.5045,127.0250),S("선정릉",37.5103,127.0436),S("봉은사",37.5142,127.0602),S("종합운동장",37.5109,127.0736)]
L4 = [S("서울역",37.5536,126.9726),S("회현",37.5585,126.9782),S("명동",37.5609,126.9863)]
L1 = [S("서울역",37.5547,126.9707),S("시청",37.5657,126.9769)]
B146 = [S("강남역",37.4985,127.0282),S("역삼역",37.5004,127.0372),S("르네상스호텔",37.5032,127.0434),S("선릉역",37.5042,127.0484),
        S("포스코사거리",37.5068,127.0560),S("삼성역",37.5083,127.0622)]
B273 = [S("홍대입구역",37.5569,126.9235),S("신촌오거리",37.5560,126.9370),S("이대역",37.5566,126.9455),S("서대문역",37.5658,126.9665),
        S("광화문",37.5718,126.9768),S("경복궁",37.5770,126.9768)]
B402 = [S("서울역버스환승센터",37.5553,126.9729),S("숭례문",37.5596,126.9758),S("명동입구",37.5636,126.9822)]
B360 = [S("여의도환승센터",37.5253,126.9246),S("노량진역",37.5133,126.9416),S("고속터미널",37.5055,127.0050),S("신논현역",37.5047,127.0254),
        S("강남역",37.4985,127.0282),S("삼성역",37.5083,127.0622),S("잠실역",37.5131,127.1002)]

def ride(route, stops):
    f, t = stops[0], stops[-1]
    return {"fid": "", "fname": f[0], "fx": str(f[2]), "fy": str(f[1]), "routeId": "", "routeNm": route,
            "tid": "", "tname": t[0], "tx": str(t[2]), "ty": str(t[1]),
            "stops": [{"name": n, "x": str(x), "y": str(y)} for n,y,x in stops]}

def item(dist, time, *rides, kind):
    return (kind, {"distance": str(dist), "time": str(time), "pathList": list(rides)})

trips = {
 "gangnam_coex": [
   item(5200, 18, ride("2호선", L2E[0:4]), kind="subway"),
   item(5600, 24, ride("146", B146), kind="bus"),
   item(6100, 26, ride("신분당선", SBD), ride("9호선", L9), kind="subway"),
 ],
 "hongdae_gyeongbokgung": [
   item(8900, 27, ride("273", B273), kind="bus"),
   item(9800, 31, ride("2호선", L2W), ride("3호선", L3), kind="subway"),
   item(9300, 33, ride("2호선", L2W[0:5]), ride("5호선", [S("충정로",37.5600,126.9636),S("서대문",37.5657,126.9668),L5[0]]), kind="subway"),
 ],
 "seoulstn_myeongdong": [
   item(1900, 9, ride("4호선", L4), kind="subway"),
   item(2200, 12, ride("402", B402), kind="bus"),
   item(2600, 16, ride("1호선", L1), ride("2호선", L2W[5:7]), kind="subway"),
 ],
 "yeouido_jamsil": [
   item(17800, 38, ride("9호선", L9X), ride("2호선", L2E[4:7]), kind="subway"),
   item(19500, 61, ride("360", B360), kind="bus"),
 ],
}

os.makedirs(out, exist_ok=True)
def dump(name, obj):
    with open(os.path.join(out, name), "w") as f: json.dump(obj, f, ensure_ascii=False, indent=1)
dump("locations.json", loc)
for key, items in trips.items():
    for suffix, kinds in (("busnsub", {"bus","subway"}), ("subway", {"subway"}), ("bus", {"bus"})):
        lst = [it for k, it in items if k in kinds]
        if lst:
            dump(f"path_{key}_{suffix}.json", {"msgHeader": {**ok, "itemCount": str(len(lst))}, "msgBody": {"itemList": lst}})
        else:
            dump(f"path_{key}_{suffix}.json", {"msgHeader": {"headerCd": "4", "headerMsg": "결과가 없습니다.", "itemCount": "0"}, "msgBody": {"itemList": None}})
dump("error_nodata.json", {"msgHeader": {"headerCd": "4", "headerMsg": "결과가 없습니다.", "itemCount": "0"}, "msgBody": {"itemList": None}})
dump("nearby.json", [
 {"mode":"subway","line":"2","headsign":"Gyodae · Seocho","detail":"Line 2 outer circle · Platform 2","minutes":1,"next":[5,9]},
 {"mode":"subway","line":"2","headsign":"Yeoksam · Samseong","detail":"Line 2 inner circle · Platform 1","minutes":2,"next":[6,11]},
 {"mode":"bus","line":"146","headsign":"Yeoksam Stn. · Samseong Stn.","detail":"Gangnam Stn. stop · 80 m","minutes":3,"next":[14]},
 {"mode":"subway","line":"신분당","headsign":"Sinnonhyeon · Sinsa","detail":"Shinbundang Line · Platform 4","minutes":4,"next":[12]},
 {"mode":"bus","line":"3412","headsign":"Gangnam-gu Office","detail":"Gangnam Stn. stop · 120 m","minutes":6,"next":[17]},
])
print(sorted(os.listdir(out)))
