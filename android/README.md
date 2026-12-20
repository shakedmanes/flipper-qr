# Bus QR — Galaxy Watch companion apps

Two tiny native Android apps that let the **Flipper QR** PWA show a saved bus QR on a
**Galaxy Watch (Wear OS)**. A web page can't push to a watch, so the watch runs its own app
and a small phone "relay" carries the value across.

## The chain
```
PWA  --busqr://show?v=<val>&b=<0-1> / busqr://close-->  Relay app (phone)
Relay app  --Wearable Data Layer, path /busqr/cmd, {cmd,v,b}-->  Watch app  -->  full-screen QR
```

## Open contract
- **URI (PWA → relay):** `busqr://show?v=<value>&b=<0..1>`, `busqr://close`, or `busqr://hopon` (relay opens the HopOn app `co.hopon.client`, falling back to its store page)
- **Data Layer (relay → watch):** path `/busqr/cmd`, UTF-8 JSON `{"cmd":"show","v":"…","b":0.4}` or `{"cmd":"close"}`
  - `/busqr/show` (raw value string) is also accepted for back-compat.
- Watch default brightness: **40%** (floor 5%). Add new fields/commands to the JSON without reinstalling plumbing.

## Modules
- `mobile/` — `RelayActivity` (translucent, no UI): catches the deep link or shared text, forwards over the Data Layer. Label "Bus QR Relay".
- `wear/` — `DisplayActivity` (full-screen QR via ZXing, keep-screen-on, remote close) + `ShowService` (WearableListenerService). Label "Bus QR".

Both share applicationId **`com.flipperqr.busqr`** and must be signed with the **same key**
(the Data Layer requires this) — debug builds satisfy it automatically.

## Wear Tile
The watch app provides a **Tile** (`QrTileService`) — swipe to it for a zero-tap QR. It shows the
last code sent from the phone (persisted in SharedPreferences), or the default bus pass. `ShowService`
refreshes the tile on each new code.

## Build
Requires Android SDK (platform 31, build-tools 33), JDK 11+, Gradle 7.3.x.
Create `local.properties` with `sdk.dir=/path/to/Android/sdk`, then:
```
gradle :mobile:assembleDebug :wear:assembleDebug
```
APKs land in `*/build/outputs/apk/debug/`. Prebuilt copies are in `dist/`.

## Install
- **Phone relay:** tap `dist/BusQR-relay-phone.apk` (allow "install unknown apps").
- **Watch:** push `dist/BusQR-watch.apk` with **Bugjaeger** (phone-side ADB over Wireless Debugging) or ADB.
- Phone & watch must be paired in Galaxy Wearable (carries the Data Layer).

## Test without the PWA
Share the text `10000000000002064501015` to **"Bus QR Relay"**, or open
`busqr://show?v=10000000000002064501015` — the watch should show the QR.
