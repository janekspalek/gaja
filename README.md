<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/brand/gaja-wordmark.png">
    <img src="docs/brand/gaja-wordmark-on-light.png" alt="Gaja" width="300">
  </picture>
</p>

<h3 align="center">가자 · let's go</h3>

<p align="center"><b>Seoul subway and bus directions in English, with live arrivals.</b></p>

Gaja ("let's go" in Korean) is an Android app for getting around Seoul on public transport. Korean
transit apps such as Naver Map and KakaoMap work well, but they are built for people who read Korean.
Gaja uses Seoul's open transit data and puts it in an English, map-first interface that is easy to read.

![Gaja: Seoul transit, live.](docs/screenshots/github-banner.png)

> All screenshots are from the app running on an Android emulator with **live data**: real routes, real bus
> arrivals and real crowding, located near Gangnam Station.

---

## What works today

### Explore: map and nearby departures

<table>
<tr>
<td width="33%"><img src="docs/screenshots/explore.png" alt="Explore screen"></td>
<td width="33%"><img src="docs/screenshots/network-map.png" alt="Subway network on the map"></td>
<td width="33%"><img src="docs/screenshots/search.png" alt="English search"></td>
</tr>
<tr>
<td><b>Home.</b> A dark 3D Mapbox map with your location. The <i>Nearby</i> sheet shows live bus arrivals
at the closest stops, with the next bus, the one after it and how crowded each is. Shortcuts for Home,
Work and saved places show the travel time.</td>
<td><b>Subway network.</b> Every Seoul subway line, Korail line and extension is drawn in its official
colour. Lines meet at shared dots at transfer stations, like on Naver Map. Bundled data covers
560+ stations (690 platforms).</td>
<td><b>English search.</b> Type in English ("dankook", "seoul stat") and Gaja finds the station and lists
its lines. Places and addresses come from Mapbox Search.</td>
</tr>
</table>

### Plan a trip

<table>
<tr>
<td width="33%"><img src="docs/screenshots/route-options.png" alt="Route options"></td>
<td width="33%"><img src="docs/screenshots/route-detail-bus.png" alt="Route detail"></td>
<td width="33%"><img src="docs/screenshots/route-detail-next-buses.png" alt="Next buses with crowding"></td>
</tr>
<tr>
<td><b>Route options.</b> Real routes from the Seoul Metropolitan Government's transit API, with a
<i>Best / Subway / Bus</i> filter. Each card shows total time, arrival time, walking, line chips, the
fare and, for buses, a live <i>in N min</i> countdown.</td>
<td><b>Route detail.</b> A step-by-step timeline. Walks are dotted and rides are drawn in the line's
colour. Each step shows its time, transfers ("Walk 3 min to the Line 9 platform") and which way the
train goes ("Toward Sinsa", "Inner circle" on the Line 2 loop). Every stop can be expanded, and the
route can be shared.</td>
<td><b>Live next buses.</b> For each bus leg: minutes and stops away, crowding (<i>Not crowded /
Getting busy / Crowded</i>), seats left on red express buses, low-floor and last-bus tags, and later
departures from the timetable.</td>
</tr>
</table>

### Travel, tickets and saved places

<table>
<tr>
<td width="25%"><img src="docs/screenshots/live-trip.png" alt="Live trip"></td>
<td width="25%"><img src="docs/screenshots/tab-tickets.png" alt="Tickets"></td>
<td width="25%"><img src="docs/screenshots/tab-saved.png" alt="Saved"></td>
<td width="25%"><img src="docs/screenshots/tab-routes.png" alt="Recent routes"></td>
</tr>
<tr>
<td><b>Live trip.</b> GPS-tracked guidance: the current step, the arrival time, and a progress rail
(<i>Now → Board → Get off → Arrive</i>). A notification warns you before your stop, and you can
share your arrival time.</td>
<td><b>Tickets.</b> A monthly T-money summary from your ride history: estimated spend, rides, time on
transit and average fare. Includes a plain-English guide to Seoul fares.</td>
<td><b>Saved.</b> Home, Work, and your own places and stations, which can be renamed or removed.
Popular Seoul destinations are one tap away.</td>
<td><b>Routes.</b> Recent searches, to plan the same trip again with one tap.</td>
</tr>
</table>

### Clear error states

<img src="docs/screenshots/error-offline.png" width="25%" align="right" alt="Offline error">

Gaja explains what went wrong and what to do next, instead of showing a blank screen:

- **You're offline.** Saved places and trips you've already opened still work.
- **No route found / No route right now** (late at night, when the subway is closed).
- **Destination is outside Seoul.**
- **Live data is paused** when the daily API limit is used up. You can switch to built-in demo data
  with one tap.
- Loading uses skeleton cards with a shimmer effect instead of a bare spinner.

<br clear="right">

---

## How it's built

| | |
|---|---|
| **Platform** | Android 8.0+ (minSdk 26), Kotlin, Jetpack Compose, Material 3 |
| **Map** | Mapbox Maps SDK 11, night style, 3D buildings, custom line and station layers |
| **Routes** | 서울특별시 대중교통환승경로 조회 서비스 (Seoul transit route API, data.go.kr) |
| **Live buses** | Seoul bus arrival API: arrival times, stops away, crowding, seats, low-floor |
| **Search** | Mapbox Search plus an offline English index of every subway station |
| **Subway data** | `assets/subway/stations.json`, generated by `tools/gensubway.py` from Seoul Metro and Korea Rail open data. It fills in the stations between boarding and alighting, which the API leaves out. |
| **Design** | Custom dark theme (Space Grotesk and Inter), designed first as high-fidelity mockups and matched screen by screen |
| **Tests** | JVM unit tests for fares, path parsing, place names, route shapes, the subway network, trip tracking and bus wait times |
| **API examples** | Real requests and answers from every service the app uses, with what each field means: [docs/api-examples](docs/api-examples/README.md) |

```
app/src/main/java/com/gaja/app/
├── data/        repositories, Seoul API + Mapbox clients, subway network, saved places
├── domain/      models (Route, Leg, Stop, BusArrival…) and geo helpers
├── map/         Mapbox map, subway line layers, markers, controls
└── ui/          explore, search, options, detail, trip, station, tickets, saved, theme
```

### Running it

1. Open the project in Android Studio.
2. Add your keys to `local.properties`. This file is git-ignored, so the keys are never committed:
   ```properties
   SEOUL_API_KEY=your-data.go.kr-key
   MAPBOX_ACCESS_TOKEN=your-mapbox-public-token
   # optional: run fully offline on bundled sample trips
   USE_MOCK=true
   ```
3. Run the `app` configuration. Unit tests: `./gradlew testDebugUnitTest`.

---

## Roadmap: what's missing or in progress

### In progress

<table>
<tr>
<td width="25%"><img src="docs/screenshots/station.png" alt="Station page (preview)"></td>
<td width="25%"><img src="docs/screenshots/station-exits.png" alt="Station exits (preview)"></td>
<td>

**Station page (preview).** The layout is finished, and the line and direction data is real
(neighbouring stations, line ends, "Inner circle"). However, **train times, exits and facilities
still come from sample data**, which the app labels clearly. Next steps:

- Connect the Seoul Metro real-time subway arrival API for train times.
- Load the real exit list and facilities (elevators, restrooms, lockers) for every station.
- Make the bookmark button save the station to *Saved*.

</td>
</tr>
</table>

- **Real track shapes on the map.** Subway lines are drawn as straight segments between stations.
  I'm working on a script that downloads the real track geometry from OpenStreetMap (Overpass API) so
  lines follow the actual curves, as on Naver Map. The download is large and kept timing out, so it
  needs to be split by line.
- **Live subway times in Nearby.** Buses near you are live, but trains near you use sample times until
  the subway API is connected (see above).

### Planned

- **Leave at / arrive by.** The *Leave now* chip has no time picker yet, because I still need to
  confirm that the route API supports a departure or arrival time.
- **Save routes.** Bookmark a whole trip, not only places and stations.
- **Alternative buses.** An "also stops here" card when another bus route serves the same two stops.
- **Walking hint** on the "No route" page, when the destination is close enough to walk.
- **Korean / English toggle**, so the app is also useful to Korean speakers.
- **Accessibility.** Step-free routes using elevator data, plus TalkBack labels on map markers.
- **Real T-money balance.** Tickets are estimates from ride history. Reading the card over NFC would
  show the real balance.

---

## Data and licences

- Route and bus data: Seoul Metropolitan Government, via 공공데이터포털 (data.go.kr), KOGL Type 1.
- Subway stations: Seoul Metro and the Korea Rail Information Center open data.
- Map: © Mapbox · © OpenStreetMap contributors.
