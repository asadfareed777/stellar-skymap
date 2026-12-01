<p align="center">
  <img src="docs/banner.png" alt="Cobaltdusk: live sky map for Android" width="100%"/>
</p>

<h1 align="center">Cobaltdusk: Live Sky Map for Android</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white"/>
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Canvas-7C8CFF?logo=jetpackcompose&logoColor=white"/>
  <img src="https://img.shields.io/badge/Sensors-Rotation%20vector-FFE9A8"/>
  <img src="https://img.shields.io/badge/Offline-100%25-4ADE80"/>
  <img src="https://img.shields.io/badge/minSdk-26-05070F"/>
</p>

<p align="center">
  <a href="https://github.com/asadfareed777/cobaltdusk-skymap/releases/latest">
    <img src="https://img.shields.io/badge/Download-APK-7C8CFF?style=for-the-badge&logo=android&logoColor=white" alt="Download APK"/>
  </a>
  &nbsp;
  <a href="https://github.com/asadfareed777/cobaltdusk-skymap/actions/workflows/android.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/asadfareed777/cobaltdusk-skymap/android.yml?branch=main&style=for-the-badge&label=CI" alt="CI status"/>
  </a>
</p>

Point your phone at the sky and Cobaltdusk shows what's there: stars, constellations, the Moon and the planets, in real time. Everything is computed on the device from published astronomical algorithms. There's no network, no API keys and no data downloads.

## Demo

<p align="center"><img src="docs/demo.gif" alt="Cobaltdusk demo" width="320"/></p>

## Screens

| Live sky | Planet details | Time travel (+6 h) | Tonight |
|:---:|:---:|:---:|:---:|
| <img src="docs/screens/sky.png" width="190"/> | <img src="docs/screens/planet.png" width="190"/> | <img src="docs/screens/time-travel.png" width="190"/> | <img src="docs/screens/tonight.png" width="190"/> |

The screenshots show the real sky over Lahore on 26 November 2026. The time-travel frame shows Jupiter and Mars together beside Regulus in Leo, positions predicted by the app's own engine.

## Features

- **Live sky:** the rotation-vector sensor is fused into a camera pointing direction and phone roll. The sky follows your hand with low-pass smoothing and no jumps at north.
- **Custom renderer:** a stereographic projection drawn with Compose `Canvas`. Stars are sized by magnitude, with constellation figures, a horizon and ground, compass points, a Moon disc showing the correct phase, and Saturn's rings.
- **Solar system:** positions for the Sun, the Moon and seven planets, plus rise and set times and the Moon's phase and illumination.
- **Time travel:** move ±12 hours to watch the sky turn and planets rise.
- **Tonight:** moonrise, moonset, sunset and sky condition, which planets are up now or when they rise, and bright stars overhead. Tap any item to point the sky at it.
- **Manual mode:** drag to look around and pinch to zoom (25°–120° field of view), on any device including emulators.
- **Smart labels:** collision-aware placement keeps close pairs such as a planetary conjunction readable.

## How the astronomy works

All of it lives in `:astro`, a pure Kotlin module with no Android dependencies.

| What | Method | Accuracy |
|---|---|---|
| Sidereal time | Meeus eq. 12.4 | < 0.0001° |
| Sun | Meeus ch. 25 (low precision) | ≈ 0.01° |
| Moon | Meeus ch. 47, principal periodic terms | ≈ 0.3° |
| Planets | JPL Keplerian elements (Standish, 1800–2050) + Kepler's equation | ≈ 0.1°–0.5° |
| Stars | ~110 bright stars, J2000 (Yale BSC / Hipparcos, public domain) | catalogue |
| Rise/set | 10-min altitude sampling + bisection, refraction-corrected horizon | ≈ 1 min |

## Architecture

```
cobaltdusk/
├── astro/                 # pure Kotlin: time, coordinates, Sun/Moon/planets, catalogue, projection
│   └── src/test/          # verified against worked examples from Meeus, "Astronomical Algorithms"
└── app/
    ├── sensors/           # OrientationSensor (rotation vector → Pointing), LocationProvider (no Play Services)
    └── ui/
        ├── SkyViewModel   # 1 Hz sky snapshot · sensor/manual pointing · time travel · Tonight state
        ├── sky/           # SkyCanvas renderer + overlays + object details sheet
        └── tonight/       # Tonight dashboard
```

- **Unidirectional data flow:** a ticker, location, time offset and pointing are combined into `StateFlow`s, and the heavy work runs on `Dispatchers.Default`.
- **Sensor-to-sky maths:** the camera's view vector is −Z of the rotation matrix and the phone's up vector is +Y. Roll is measured against the local zenith tangent. This maths is a pure function with its own unit tests.
- **Gesture handling:** pinch and pan read the latest state, so the 1 Hz sky refresh never cancels a gesture in progress.
- **Hilt** for DI. Only coarse location is used, and the app falls back to a default location when permission is denied.

## Tests

```bash
./gradlew :astro:test :app:testDebugUnitTest
```

- **AstronomyTest:** Julian Day and sidereal time (Meeus 12.a); Sun (25.a), Moon (47.a) and Venus (33.a) positions; Venus and Mercury never stray far from the Sun over 10 years; Polaris's altitude equals your latitude; equinox sunrise and sunset; a 14-hour solstice day in Lahore; catalogue integrity.
- **SkyProjectorTest:** the view centre maps to the screen centre, orientation conventions, the field-of-view edge, and culling of points behind the viewer.
- **PointingMathTest:** azimuth, altitude and roll from sensor vectors.

## Getting started

```bash
git clone https://github.com/asadfareed777/cobaltdusk-skymap.git
cd cobaltdusk-skymap
./gradlew assembleDebug
```

Open the project in Android Studio (JDK 17) and run the `app` configuration on a phone with a gyroscope for live mode. Emulators open in manual mode.

## Roadmap

- Camera passthrough (AR overlay) with CameraX
- Deep-sky objects (Messier catalogue) and meteor showers
- ISS passes from TLE orbital elements (SGP4)
- Night-vision red mode and Wear OS "what's overhead" tile

## Credits

Algorithms: Jean Meeus, *Astronomical Algorithms*; E. M. Standish (JPL), *Keplerian Elements for Approximate Positions of the Major Planets*. Star positions: Yale Bright Star Catalogue / Hipparcos (public domain).

## License

MIT. See [LICENSE](LICENSE).

---

<p align="center">Built by <a href="https://github.com/asadfareed777"><b>Asad Fareed</b></a>, Senior Android & Flutter Engineer</p>
