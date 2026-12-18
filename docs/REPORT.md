# Gaja: project report

---

## Contents

1. [Introduction](#1-introduction)
2. [Application overview](#2-application-overview)
3. [Design](#3-design)
4. [User flow and screens](#4-user-flow-and-screens)
5. [Implemented functions](#5-implemented-functions)
6. [Data sources and APIs](#6-data-sources-and-apis)
7. [Testing](#7-testing)
8. [Use of AI tools](#8-use-of-ai-tools)
9. [Limitations](#9-limitations)
10. [Running the project](#10-running-the-project)

---

## 1. Introduction

The map app most commonly used in Korea is Naver Map. In my own experience it is not convenient to use:

- **It is buggy and laggy.** The app is slow to respond, often freezes and sometimes crashes.
- **It shows buses that no longer run.** Late at night, buses that have already finished for the day
  still appear in the results, so you can plan a trip around a bus that never comes.
- **It shows buses with no seats available.**

Gaja is an Android app for Seoul's subway and buses that takes you from "where to?" to "get off here":

- search for a destination in English or Korean,
- compare real route options with times and fares,
- see live bus arrivals and how crowded they are,
- follow the trip on the map and get an alert before your stop.

It tries to answer the three complaints above directly: a smooth, native interface; honest results (for
example a "No route right now" page late at night, when the subway is closed, instead of buses that
are not running); and visible crowding on buses.

## 2. Application overview

![Gaja: Seoul transit, live. Explore, Plan trip and Route details](screenshots/github-banner.png)

Main flow (details in [section 4](#4-user-flow-and-screens)):

```
Splash (first launch only)
   │
   ▼
Explore ── "Where to?" ──► Search ──► Route options ──► Route details ──► Live trip
   │                                        ▲                  │
   │                                        │                  │ tap a stop
   ├── tabs: Routes · Tickets · Saved ──────┘                  ▼
   │   (tap a recent trip or saved place)                   Station
   │                                                           ▲
   └── Nearby header ──────────────────────────────────────────┘
```

| Item | Value |
|---|---|
| Platform | Android (min SDK 26, target SDK 37) |
| Language / UI | Kotlin, Jetpack Compose |
| Map | Mapbox Maps SDK |
| Data | Seoul open data (data.go.kr), Mapbox Search |
| Version | 0.1 |

## 3. Design

The screens were designed first as mockups in Claude Design and then built in Jetpack Compose to match.
The app has one dark "night" theme, because it is mostly used outside and at night, and a dark map
makes the coloured subway lines and live times easy to see.

**Brand.** 가자 means "let's go" in Korean. The logo is a lowercase *g* drawn as a route: the bowl is the
loop of a line and the tail ends in a station dot.

![Gaja brand: app icon, wordmark and colours](design/brand.png)

**Colours and type.**

| Role | Value |
|---|---|
| Background | `#0A0C10` |
| Sheets and cards | `#12161D`, `#1A1F28` |
| Text | `#F3F5F8`, secondary `#B7BEC9` |
| Accent (buttons, live times, your location) | `#3DDC97` |
| Fonts | Inter for the interface, Space Grotesk for the wordmark and large numbers |

**Map.** The map uses the Mapbox Standard style with its night preset, 3D buildings and a 55° camera
pitch. Gaja draws the subway network on top: every line in its official colour with a soft glow,
placed above the roads and below the labels.

![Night map style](design/night-map-style.png)

**Design and app side by side.** Mockup on the left of each pair, the finished app on the right.

<table>
<tr>
<td width="16%"><img src="design/explore.png" alt="Explore mockup"></td>
<td width="16%"><img src="screenshots/explore.png" alt="Explore in the app"></td>
<td width="16%"><img src="design/route-options.png" alt="Route options mockup"></td>
<td width="16%"><img src="screenshots/route-options.png" alt="Route options in the app"></td>
<td width="16%"><img src="design/live-trip.png" alt="Live trip mockup"></td>
<td width="16%"><img src="screenshots/live-trip.png" alt="Live trip in the app"></td>
</tr>
<tr>
<td colspan="2" align="center">Explore</td>
<td colspan="2" align="center">Route options</td>
<td colspan="2" align="center">Live trip</td>
</tr>
</table>

## 4. User flow and screens

All screenshots are from the current app on an Android emulator with **live data**. The example trip
goes from Gangnam Station to the High School Attached to Dankook University.

### 4.1 First launch

<table>
<tr>
<td width="33%"><img src="screenshots/splash.png" alt="Splash"></td>
<td width="33%"><img src="screenshots/permission.png" alt="Location permission"></td>
<td width="33%"></td>
</tr>
<tr>
<td><b>Splash.</b> Shown only on first launch. <i>Get started</i> moves on.</td>
<td><b>Location.</b> Says why Gaja needs location before Android asks. <i>Not now</i> still opens
the app.</td>
<td></td>
</tr>
</table>

### 4.2 Explore

<table>
<tr>
<td width="33%"><img src="screenshots/explore.png" alt="Explore"></td>
<td width="33%"><img src="screenshots/nearby-expanded.png" alt="Nearby sheet expanded"></td>
<td width="33%"><img src="screenshots/network-map.png" alt="Subway network"></td>
</tr>
<tr>
<td><b>Home.</b> 3D night map around you, with <i>Where to?</i> and shortcuts for Home, Work and saved
places with travel times.</td>
<td><b>Nearby.</b> Pull the sheet up for live buses at the closest stop: minutes, the next bus and
crowding. Filter by Subway or Bus.</td>
<td><b>Subway network.</b> Zoom out to see every line in its official colour. Station dots and names
appear as you zoom in.</td>
</tr>
</table>

### 4.3 Plan a trip

<table>
<tr>
<td width="33%"><img src="screenshots/search.png" alt="Search"></td>
<td width="33%"><img src="screenshots/route-options.png" alt="Route options"></td>
<td width="33%"><img src="screenshots/route-detail-bus.png" alt="Route details"></td>
</tr>
<tr>
<td><b>Search.</b> Type in English ("dankook") or Korean. Stations, places and addresses come up as
you type.</td>
<td><b>Route options.</b> <i>Best / Subway / Bus</i> filters. Each card shows time, line chips, fare
and a live countdown for the first bus.</td>
<td><b>Route details.</b> Step-by-step timeline: walk to the stop, board bus 340, 7 stops, get off,
walk. Tap a stop to open its station.</td>
</tr>
</table>

### 4.4 On the way

<table>
<tr>
<td width="33%"><img src="screenshots/route-detail-next-buses.png" alt="Next buses"></td>
<td width="33%"><img src="screenshots/live-trip.png" alt="Live trip"></td>
<td width="33%"></td>
</tr>
<tr>
<td><b>Next buses.</b> Minutes and stops away, crowding, low-floor tag and later buses from the
timetable.</td>
<td><b>Live trip.</b> <i>Start trip</i> follows you by GPS: the current step on top and a rail of
<i>Now → Board → Get off → Arrive</i>. Arrival time can be shared.</td>
<td></td>
</tr>
</table>

### 4.5 Station

<table>
<tr>
<td width="33%"><img src="screenshots/station.png" alt="Station departures"></td>
<td width="33%"><img src="screenshots/station-exits.png" alt="Station exits"></td>
<td width="33%"></td>
</tr>
<tr>
<td><b>Departures.</b> Trains per line and direction with crowding, then live buses outside. Train
times are sample data for now (see section 9).</td>
<td><b>Exits.</b> Exit map and list, sorted by walking distance, with the closest exit highlighted.</td>
<td></td>
</tr>
</table>

### 4.6 Routes, Tickets and Saved

<table>
<tr>
<td width="33%"><img src="screenshots/tab-routes.png" alt="Routes"></td>
<td width="33%"><img src="screenshots/tab-tickets.png" alt="Tickets"></td>
<td width="33%"><img src="screenshots/tab-saved.png" alt="Saved"></td>
</tr>
<tr>
<td><b>Routes.</b> Recent trips. One tap plans the same trip again.</td>
<td><b>Tickets.</b> Monthly T-money estimate from ride history, a short guide to fares and past rides.</td>
<td><b>Saved.</b> Home, Work, your own places and stations, and popular Seoul destinations.</td>
</tr>
</table>

### 4.7 Errors and About

<table>
<tr>
<td width="33%"><img src="screenshots/error-offline.png" alt="Offline"></td>
<td width="33%"><img src="screenshots/about.png" alt="About"></td>
<td width="33%"></td>
</tr>
<tr>
<td><b>Offline.</b> A clear page with <i>Try again</i> instead of a blank screen. Other states: no
route found, no route right now (night), outside Seoul, daily API limit reached.</td>
<td><b>About.</b> Opened from the 가 button. Version, data status and data sources with links.</td>
<td></td>
</tr>
</table>

## 5. Implemented functions

- **Map and location:** 3D map of Seoul with the subway network drawn as coloured lines.
  A "My location" button shows your position with a pulsing marker and a direction beam from the compass.
- **Nearby:** The closest stops with live bus arrivals, waiting times and how crowded each bus is.
- **Search:** Find a destination in English or Korean, with recent searches.
- **Route options:** Several routes by bus and subway with duration, fare, transfers and live bus
  waits, tagged "Fastest" or "Fewest transfers".
- **Route details:** Step-by-step legs with every stop on the way, including subway stations, and the
  next buses at your stop. Bus routes follow the real street path on the map.
- **Live trip:** Follows you by GPS, shows progress along the route and alerts you before your stop.
- **Stations:** Departures for each line and direction (train times are sample data for now), and the
  station exits sorted by distance with the closest one highlighted.
- **Saved places and history:** Home and Work shortcuts with travel time, saved places and stations,
  recent trips and ride history.
- **Error handling:** Clear messages when you are offline, no route is found, the destination is
  outside Seoul or the daily data limit is reached.

### 5.1 Examples

**Live bus arrival (sample data):** An excerpt of a real answer from Seoul's bus arrival service for
the stop at Gangnam Station Exit 8:

```json
{
  "stNm": "강남역8번출구",
  "rtNm": "340",
  "arrmsg1": "6분후[2번째 전]",
  "arrmsg2": "19분후[8번째 전]",
  "busType1": "1",
  "isLast1": "0"
}
```

`arrmsg1` means "in 6 minutes, 2 stops away" and `busType1 = 1` means a low-floor bus. The app shows this
as bus 340 arriving in 6 min, then 19 min, and marks it low-floor in route details.

**Subway route (sample data):** The routing service answers a trip from Gangnam to Samseong with only
the two ends (shortened):

```json
{ "time": "20", "distance": "4034",
  "pathList": [ { "routeNm": "2호선", "fname": "강남역", "tname": "삼성역" } ] }
```

The app fills in the stations in between from its own subway network data, so the trip shows
Gangnam → Yeoksam → Seolleung → Samseong.

**Fare estimate (code):** From `domain/Models.kt`:

```kotlin
val estimatedFareWon: Int get() {
    if (transitLegs.isEmpty()) return 0
    val buses = transitLegs.mapNotNull { if (it.mode == Mode.BUS) it.line?.bus ?: BusType.SEOUL_CITY else null }
    val base = maxOf(buses.maxOfOrNull { it.baseFareWon } ?: 0, if (transitLegs.any { it.mode == Mode.SUBWAY }) 1550 else 0)
    val baseKm = if (buses.any { it.isExpress }) 30.0 else 10.0
    val rideKm = transitLegs.sumOf { it.distanceMeters } / 1000.0
    val extra = if (rideKm <= baseKm) 0 else kotlin.math.ceil((rideKm - baseKm) / 5.0).toInt() * 100
    return base + extra
}
```

The highest base fare of the vehicles used, plus 100 won for every started 5 km beyond the base
distance, as in Seoul's integrated transfer system.

**Get-off alert (code):** From `ui/trip/TripSimulation.kt` (shortened):

```kotlin
fun alertFor(step: Int, destinationName: String, pos: LatLng? = null): TripAlert? {
    if (isArrived(step)) return TripAlert("arrived", "You've arrived", destinationName)
    val leg = leg(step)
    if (leg.mode == Mode.WALK) return null
    val due = if (leg.stopsKnown) leg.stopCount - steps[step].stopIndex == 1
        else pos != null && Geo.distanceMeters(pos, leg.to.location) <= GET_OFF_ALERT_METERS
    if (!due) return null
    return TripAlert("getoff-${steps[step].legIndex}", "Get off at the next stop", leg.to.name)
}
```

The alert fires one stop before the place to get off. When the stops in between are not known, it
waits until GPS puts you close to the stop instead.

## 6. Data sources and APIs

**Seoul open data (data.go.kr):** Routes and live bus data come from services run by the Seoul
Metropolitan Government, published on Korea's open data portal and licensed under KOGL Type 1.

| Service | Used for |
|---|---|
| `getLocationInfo` | Search with Korean text |
| `getPathInfoByBusNSub`, `getPathInfoBySubway` | Route options ("Best" and "Subway") |
| `getStationByPos`, `getStationByUid` | Nearby: stops around you and buses arriving there |
| `getArrInfoByRouteAll` | Live waiting times on route cards and next buses in route details |
| `getStaionByRoute`, `getRoutePath` | Stops along a bus route and its street path on the map |

**Mapbox:** The map itself (Mapbox Maps SDK, © Mapbox, © OpenStreetMap contributors) and search with
English text (Mapbox Search Box).

**Subway stations:** Station names and coordinates from Seoul Metro and the Korea Rail Information
Center, converted by a script (`tools/gensubway.py`) into a file bundled with the app. The routing
service only returns where you board and get off; this file fills in the stations in between and draws
the subway network on the map.

**Limits and keys:** Each Seoul service allows about 1,000 calls a day with a free key. When the limit
is used up, the app says that live data is paused instead of showing an empty screen. The API keys are
kept in `local.properties`, which is not committed to the repository.

## 7. Testing

**Unit tests:** 64 JVM unit tests, all passing (`./gradlew testDebugUnitTest`):

| Test class | What it checks | Tests |
|---|---|---|
| `SubwayNetworkTest` | Stations between two stops on every line, branches, Line 2 loop, English names, directions | 26 |
| `TripTrackingTest` | Progress along a trip and when the get-off alert fires | 8 |
| `WaitMinutesTest` | Reading bus waiting times from the live feed | 7 |
| `PathParserTest` | Reading the Seoul routing answers into routes, including "no route" and the daily limit | 5 |
| `PlaceNamesTest` | Writing Korean place and stop names in Latin letters | 4 |
| `CurveTest` | Curved subway lines pass through every station | 4 |
| `HeadingTest` | Compass angles for the location marker | 4 |
| `FareTest` | Fare estimate | 3 |
| `RouteShapeTest` | Cutting a bus route's stops and street path to the part you ride | 3 |

## 8. Use of AI tools

**Tool:** Claude Code (Anthropic)

**How it was used:** I worked by prompting Claude. I described what I wanted (a feature, a design
change or a fix), and Claude wrote or changed the code for that request. Claude did not do anything I
did not ask for: I decided what to build, how it should look and when a change was finished. Changes
were only committed and pushed when I asked for it.

**How the results were checked:** Every change was built, the unit tests were run, and the app was
checked on the Android emulator and compared with my design mockups before I accepted it.

## 9. Limitations

- **Seoul only:** the app plans trips within Seoul; other cities are not supported.
- **Live subway times not connected:** train departures use sample data.
- **Outside Seoul:** the map shows Seoul, without a location marker.

## 10. Running the project

1. Open the project in Android Studio.
2. Add keys to `local.properties` (`SEOUL_API_KEY`, `MAPBOX_ACCESS_TOKEN`; optional `USE_MOCK=true`).
3. Run the `app` configuration. Tests: `./gradlew testDebugUnitTest`.

<!--
Exporting to PDF (pick one):
  - VS Code: install "Markdown PDF", right-click the file, "Markdown PDF: Export (pdf)".
  - Pandoc:  pandoc docs/REPORT.md -o Gaja-report.pdf --resource-path=docs
  - Browser: open the rendered file on GitHub and print to PDF.
-->
