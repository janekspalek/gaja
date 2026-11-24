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

# Stations: sample exits, facilities and departures for the Station screen (no live data in the routing API).
import math
def exits(lat, lng, n, landmarks, radius=130):
    out_ = []
    for k in range(n):
        a = math.radians(90 - k * 360 / n)          # exit 1 north, then clockwise
        r = radius * (0.8 + 0.4 * ((k * 7) % 5) / 4)
        out_.append({"number": str(k + 1), "lat": round(lat + r * math.sin(a) / 111000, 6),
                     "lng": round(lng + r * math.cos(a) / (111000 * math.cos(math.radians(lat))), 6),
                     "landmark": landmarks.get(k + 1, "")})
    return out_
def dep(line, headsign, direction, crowd, minutes, nxt):
    return {"line": line, "headsign": headsign, "direction": direction, "crowding": crowd, "minutes": minutes, "next": nxt}
stations = [
 {"id":"gangnam","name":"Gangnam","nameKo":"강남","code":"Station 222 · D07","lines":["2","신분당"],"lat":37.4979,"lng":127.0276,
  "exits":exits(37.4979,127.0276,12,{11:"Gangnam Stn. bus stop",10:"CGV Gangnam",2:"Teheran-ro",5:"Gangnam-daero",9:"Seocho-daero"}),
  "facilities":["elevator","restroom","lockers","wifi"],
  "departures":[dep("2","Yeoksam · Samseong","Inner circle","busy",2,[9]),dep("2","Gyodae · Seocho","Outer circle","moderate",1,[5]),
                dep("신분당","Sinnonhyeon · Sinsa","Northbound","quiet",4,[12]),dep("신분당","Yangjae · Gwanggyo","Southbound","moderate",6,[14])]},
 {"id":"yeoksam","name":"Yeoksam","nameKo":"역삼","code":"Station 221","lines":["2"],"lat":37.5006,"lng":127.0364,
  "exits":exits(37.5006,127.0364,8,{3:"GS Tower",8:"Yeoksam-dong"}),"facilities":["elevator","restroom"],
  "departures":[dep("2","Seolleung · Samseong","Inner circle","moderate",3,[8]),dep("2","Gangnam · Gyodae","Outer circle","busy",2,[6])]},
 {"id":"seolleung","name":"Seolleung","nameKo":"선릉","code":"Station 220 · K215","lines":["2","수인분당"],"lat":37.5045,"lng":127.0490,
  "exits":exits(37.5045,127.0490,10,{8:"Seolleung and Jeongneung"}),"facilities":["elevator","restroom","lockers"],
  "departures":[dep("2","Samseong · Jamsil","Inner circle","moderate",1,[6]),dep("2","Yeoksam · Gangnam","Outer circle","moderate",4,[9]),
                dep("수인분당","Gangnam-gu Office · Wangsimni","Northbound","quiet",5,[15]),dep("수인분당","Seonjeongneung · Suwon","Southbound","quiet",8,[18])]},
 {"id":"samseong","name":"Samseong","nameKo":"삼성","code":"Station 219","lines":["2"],"lat":37.5088,"lng":127.0631,
  "exits":exits(37.5088,127.0631,8,{5:"COEX Mall",6:"COEX Mall",4:"Hyundai Dept. Store"}),"facilities":["elevator","restroom","lockers","wifi"],
  "departures":[dep("2","Sports Complex · Jamsil","Inner circle","busy",2,[7]),dep("2","Seolleung · Gangnam","Outer circle","moderate",3,[8])]},
 {"id":"jamsil","name":"Jamsil","nameKo":"잠실","code":"Station 216 · 814","lines":["2","8"],"lat":37.5133,"lng":127.1001,
  "exits":exits(37.5133,127.1001,12,{2:"Lotte World",1:"Lotte World Tower",4:"Lotte World Mall"}),"facilities":["elevator","restroom","lockers","wifi"],
  "departures":[dep("2","Seongnae · Gangbyeon","Inner circle","busy",1,[5]),dep("2","Sports Complex · Gangnam","Outer circle","busy",3,[7]),
                dep("8","Mongchontoseong · Amsa","Northbound","moderate",4,[11]),dep("8","Seokchon · Moran","Southbound","quiet",6,[13])]},
 {"id":"hongdae","name":"Hongik Univ.","nameKo":"홍대입구","code":"Station 239 · A03 · K314","lines":["2","공항철도","경의중앙"],"lat":37.5572,"lng":126.9245,
  "exits":exits(37.5572,126.9245,9,{9:"Hongdae street",8:"Yeonnam-dong",3:"Gyeongui Line Forest Park"}),"facilities":["elevator","restroom","lockers","wifi"],
  "departures":[dep("2","Sinchon · City Hall","Inner circle","busy",2,[6]),dep("2","Hapjeong · Dangsan","Outer circle","moderate",4,[9]),
                dep("공항철도","Incheon Airport","Westbound","moderate",7,[19]),dep("공항철도","Gongdeok · Seoul Stn.","Eastbound","quiet",5,[17])]},
 {"id":"seoulstn","name":"Seoul Station","nameKo":"서울역","code":"Station 133 · 426 · A01","lines":["1","4","공항철도"],"lat":37.5547,"lng":126.9707,
  "exits":exits(37.5547,126.9707,15,{1:"Seoul Square",2:"Namdaemun",12:"KTX station"},radius=170),"facilities":["elevator","restroom","lockers","wifi"],
  "departures":[dep("1","City Hall · Jongno","Northbound","busy",3,[8]),dep("4","Hoehyeon · Myeongdong","Northbound","moderate",2,[7]),
                dep("4","Sookmyung Women's Univ. · Sadang","Southbound","moderate",5,[11]),dep("공항철도","Gongdeok · Incheon Airport","Westbound","quiet",6,[18])]},
 {"id":"myeongdong","name":"Myeongdong","nameKo":"명동","code":"Station 424","lines":["4"],"lat":37.5609,"lng":126.9863,
  "exits":exits(37.5609,126.9863,10,{6:"Myeongdong street",8:"Myeongdong Cathedral",3:"N Seoul Tower cable car"}),"facilities":["elevator","restroom","lockers"],
  "departures":[dep("4","Chungmuro · Dongdaemun","Northbound","busy",1,[5]),dep("4","Hoehyeon · Seoul Stn.","Southbound","moderate",3,[8])]},
 {"id":"gyeongbokgung","name":"Gyeongbokgung","nameKo":"경복궁","code":"Station 327","lines":["3"],"lat":37.5757,"lng":126.9735,
  "exits":exits(37.5757,126.9735,7,{5:"Gyeongbokgung Palace",4:"National Palace Museum",2:"Seochon village"}),"facilities":["elevator","restroom"],
  "departures":[dep("3","Anguk · Jongno 3-ga","Southbound","moderate",2,[9]),dep("3","Dongnimmun · Gupabal","Northbound","quiet",5,[12])]},
 {"id":"yeouido","name":"Yeouido","nameKo":"여의도","code":"Station 526 · 915","lines":["5","9"],"lat":37.5216,"lng":126.9243,
  "exits":exits(37.5216,126.9243,6,{3:"IFC Mall",5:"Yeouido Park"}),"facilities":["elevator","restroom","lockers"],
  "departures":[dep("5","Yeouinaru · Gwanghwamun","Northbound","busy",2,[6]),dep("9","Noryangjin · Gangnam","Express · Eastbound","busy",3,[10]),
                dep("9","Gimpo Airport","Westbound","moderate",4,[12])]},
]
dump("stations.json", stations)
print(sorted(os.listdir(out)))
