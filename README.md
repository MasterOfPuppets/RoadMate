# 🏍️ RoadMate

<div align="center">

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Android Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Android Target SDK](https://img.shields.io/badge/Target%20SDK-35%2B%20(Android%2015)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Navigation 3](https://img.shields.io/badge/Navigation-Jetpack%20Nav%203-00C853?style=for-the-badge)](https://developer.android.com/guide/navigation)
[![Clean Architecture](https://img.shields.io/badge/Architecture-Clean%20%2F%20MVI%2BMVVM-FF6F00?style=for-the-badge)](https://developer.android.com/topic/architecture)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg?style=for-the-badge)](LICENSE)

**An intelligent, hands-free driving fatigue monitoring & automatic trip classification assistant engineered for motorcyclists and long-distance drivers.**

[Features](#-core-features) • [State Machine Architecture](#-state-machine-architecture--decision-flow) • [Architecture & Tech Stack](#-architecture--tech-stack) • [Project Structure](#-project-structure) • [Getting Started](#-getting-started) • [Roadmap](#-future-roadmap)

---

</div>

## 📖 Overview & Philosophy

Long-distance highway cruising and motorcycle touring present unique cognitive and physical challenges:

1. **Rider Constraints**: Wearing heavy riding gloves makes touch-screen interactions impossible or hazardous while in motion.
2. **Environmental Noise**: High wind noise and engine rumble render standard system notifications completely inaudible without intercom-optimized Text-to-Speech (TTS).
3. **Fatigue Blindness**: Drivers often underestimate continuous saddle time, leading to micro-sleeps and reduced reaction times.
4. **False Stop Detection**: Red lights, toll booths, and fuel fill-ups should not accidentally reset long-term fatigue timers, while genuine rest breaks must be automatically recognized.

**RoadMate** solves these challenges through a **zero-touch, deterministic State Machine engine** paired with an **always-on Android Foreground Service**. It automatically detects when you begin driving, filters out short red lights and gas stops, enforces crucial rest intervals, and broadcasts urgent audio/vibration alerts directly into helmet intercoms (Sena, Cardo, FreedConn) or car audio systems.

---

## ✨ Core Features

### 1. 🔄 Automated Driving & Stop Classification State Machine
* **Zero-Touch Auto-Start**: Trips automatically initialize as soon as vehicle speed exceeds the configurable threshold (default `15 km/h`).
* **Intelligent Multi-Tier Stop Hierarchy**:
  * **Traffic Stop (`STOP_TRAFFIC`)**: Brief halts at intersections or red lights ($< 3\text{ min}$). Driving fatigue timer continues counting.
  * **Short / Technical Stop (`STOP_TECHNICAL`)**: Fuel fill-ups, toll plazas, or chain lubing ($3\text{ min} - 15\text{ min}$). Fatigue accumulation pauses without resetting.
  * **Rest Break (`STOP_REST`)**: Genuine rest ($> 15\text{ min}$). Automatically resets the continuous driving counter and opens a new trip leg upon resuming.
* **Manual Override Affordances**: Explicit controls to start/end trips, force a rest state, or reset fatigue counters at any point.

### 2. 🚨 Proactive Fatigue Alert Management
* **Dual-Channel High-Priority Warning**: When continuous saddle time breaches the threshold (default `120 minutes`), RoadMate triggers an insistent, high-priority Heads-Up Notification.
* **Helmet Intercom TTS & Voice Engine**: Integrated `TextToSpeech` engine announces spoken voice alerts directly over Bluetooth intercom profiles (`STREAM_VOICE_CALL` / `STREAM_MUSIC`).
* **Multi-Stage Vibration Patterns**: Escalating haptic feedback (`longArrayOf(0, 500, 200, 500, 200, 500)`) guarantees tactile recognition even through heavy jackets and bar-mounted phone cradles.
* **Quick Snooze & Rest Actions**: 15-minute quick-snooze and instantaneous rest triggers straight from notifications or lock screen.

### 3. 📍 Battery-Efficient GPS Heartbeat Logging
* **Dynamic Adaptive Location Polling**: High-accuracy `FusedLocationProviderClient` operating at 2-5s intervals during active transit, automatically throttling to 15s when stationary.
* **Periodic GPS Heartbeat**: Records persistent breadcrumb coordinates (default every `10 minutes`) into Room database for long-term route reconstruction with minimal battery drain.

### 4. 🧤 Glove-Friendly High-Contrast Compose Dashboard
* **Ultra-Readable Typography & Contrast**: Built with Material 3 dynamic theming, high-contrast dark accents, and expansive typography readable at arm's length on handlebar mounts.
* **Generous Touch Targets**: Oversized, spaced buttons with touch target areas exceeding $>64\text{ dp}$ for effortless operation with winter or leather motorcycle gloves.
* **Real-Time Telemetry Gauges**: Live speed ($km/h$), remaining fatigue countdown bar with color-coded safety thresholds, active stop duration timer, total distance, and leg/stop counters.

### 5. ⚙️ Reactive Preferences via Jetpack DataStore
* Fine-tune speed thresholds, traffic stop timeouts, technical stop limits, rest break triggers, fatigue warning intervals, and GPS heartbeat cadence.
* Real-time settings propagation directly into the running State Machine without requiring service restarts.

### 6. 📊 Event-Driven Trip History & Aggregated Analytics
* **Relational Trip Model**: Structured trip logs with individual sub-legs (`TripLegEntity`), categorized stop events (`StopEventEntity`), and periodic coordinate snapshots (`LocationHeartbeatEntity`).
* **Historical Daily Summaries**: Aggregated total distance, saddle duration, rest time, and average travel speeds grouped by date.

---

## 🔄 State Machine Architecture & Decision Flow

The core intelligence of RoadMate is governed by a deterministic, pure Kotlin State Machine (`DrivingStateMachine`) running inside a background Foreground Service.

```
                                  ┌────────────────────────┐
                                  │          IDLE          │
                                  └───────────┬────────────┘
                                              │
                               Speed >= 15 km/h (or Manual Start)
                                              │
                                              ▼
                    ┌──────────────────────────────────────────────────┐
     ┌─────────────►│                     DRIVING                      │◄─────────────┐
     │              │     (Continuous driving timer accumulating)      │              │
     │              └─────────────────────────┬────────────────────────┘              │
     │                                        │                                       │
     │                               Speed < 15 km/h                                  │
     │                                        │                                       │
     │                                        ▼                                       │
     │              ┌──────────────────────────────────────────────────┐              │
     │              │                   STOP_TRAFFIC                   │              │
     │              │    (Red lights / Intersections: 0 - 3 mins)      │              │
     │              │   * Continuous fatigue timer STILL increases *   │              │
     │              └────────────┬─────────────────────────▲───────────┘              │
     │                           │                         │                          │
Speed >= 15 km/h                 │ Duration >= 3 mins      │ Speed >= 15 km/h         │ Speed >= 15 km/h
(No fatigue reset)               ▼                         │ (No fatigue reset)       │ (Resets Fatigue Timer &
     │              ┌──────────────────────────────────────┴───────────┐              │  Starts New Trip Leg)
     │              │                  STOP_TECHNICAL                  │              │
     │              │     (Fuel / Tolls / Quick Stop: 3 - 15 mins)     │              │
     │              │    * Continuous fatigue timer PAUSED *           │              │
     │              └────────────┬─────────────────────────────────────┘              │
     │                           │                                                    │
     │                           │ Duration >= 15 mins (or Force Rest)                │
     │                           ▼                                                    │
     │              ┌──────────────────────────────────────────────────┐              │
     └──────────────┤                    STOP_REST                     ├──────────────┘
                    │            (Rest Break: > 15 mins)               │
                    │      * Fatigue counter RESET to max *            │
                    └──────────────────────────────────────────────────┘
```

### Detailed Transition Matrix

| Current State | Event / Trigger | Next State | Effects & Actions |
| :--- | :--- | :--- | :--- |
| **`IDLE`** | `Speed >= 15 km/h` *(Auto)* or `ManualStartTrip` | **`DRIVING`** | Initialize new Trip & Leg 1; start location updates; activate fatigue countdown. |
| **`DRIVING`** | `Speed < 15 km/h` | **`STOP_TRAFFIC`** | Log stop start location; start stop stopwatch. Continuous driving timer keeps ticking. |
| **`DRIVING`** | `Continuous Driving >= Fatigue Threshold` | **`DRIVING`** | Trigger high-priority notification, TTS voice warning, and repeating vibration alert. |
| **`STOP_TRAFFIC`** | `Speed >= 15 km/h` | **`DRIVING`** | Close traffic stop event; resume active driving telemetry. |
| **`STOP_TRAFFIC`** | `Stop Duration >= 3 min` | **`STOP_TECHNICAL`** | Escalate stop type to Technical; pause continuous fatigue accumulation. |
| **`STOP_TECHNICAL`** | `Speed >= 15 km/h` | **`DRIVING`** | Close technical stop; resume driving timer from paused value. |
| **`STOP_TECHNICAL`** | `Stop Duration >= 15 min` | **`STOP_REST`** | Escalate stop to Rest Break; reset continuous driving timer to 0; clear fatigue alerts. |
| **`STOP_REST`** | `Speed >= 15 km/h` | **`DRIVING`** | Close rest break; start **new Leg ($N+1$)**; full fatigue timer restored. |
| **Any Active** | `ManualEndTrip` | **`IDLE`** | Finalize open leg/stop; persist trip summary stats to Room; release service wakelock. |
| **Any Active** | `ManualForceRest` | **`STOP_REST`** | Immediately enter Rest Break and reset fatigue alert counters. |

---

## 🏛️ Architecture & Tech Stack

RoadMate is architected in adherence to **Modern Android Architecture & Clean Architecture** principles, prioritizing strict separation of concerns, testability, and reactive unidirectional data flow.

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION / UI LAYER                         │
│  • Jetpack Compose & Material 3 (Expressive Components)                │
│  • Jetpack Navigation 3 (NavDisplay, NavBackStack, Serializable Keys)  │
│  • MVI / MVVM (DashboardViewModel, TripHistoryViewModel, SettingsVM)   │
└───────────────────────────────────▲────────────────────────────────────┘
                                    │ StateFlow / UI Events
┌───────────────────────────────────┴────────────────────────────────────┐
│                        SERVICE & HARDWARE LAYER                        │
│  • DrivingTrackingService (Foreground Service + Partial WakeLock)      │
│  • FatigueAlertManager (NotificationManager + TTS + VibratorManager)   │
│  • Google Play Services FusedLocationProviderClient                    │
└───────────────────────────────────▲────────────────────────────────────┘
                                    │ State Machine Events / DAOs
┌───────────────────────────────────┴────────────────────────────────────┐
│                             DOMAIN LAYER                               │
│  • DrivingStateMachine (Pure Kotlin Deterministic FSM)                 │
│  • DrivingEvent, StateMachineState, StateTransitionEffect              │
│  • Domain Models: Trip, TripLeg, StopEvent, UserSettings               │
└───────────────────────────────────▲────────────────────────────────────┘
                                    │ Flow / Coroutines
┌───────────────────────────────────┴────────────────────────────────────┐
│                           DATA & LOCAL STORAGE                         │
│  • TripRepository & SettingsRepository                                 │
│  • Room Persistence Library (SQLite DB: Trips, Legs, Stops, Heartbeat) │
│  • Jetpack DataStore Preferences (Reactive configuration store)        │
└────────────────────────────────────────────────────────────────────────┘
```

### Technology Highlights

| Component | Library / Framework | Purpose |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.0+ | Coroutines, StateFlow, Serialization, Null-Safety |
| **UI Toolkit** | Jetpack Compose (BOM) | Declarative UI, Material 3 Expressive theming |
| **Navigation** | Jetpack Navigation 3 | Type-safe `@Serializable` backstack navigation |
| **Background Ops** | Android Foreground Service | Uninterrupted GPS tracking & state machine execution |
| **Location** | Play Services Location | `FusedLocationProviderClient` with balanced power accuracy |
| **Database** | Room SQLite Persistence | Structured storage of trips, legs, stops, and GPS logs |
| **Settings** | DataStore Preferences | Asynchronous, transactional local preference storage |
| **Speech** | Android `TextToSpeech` | Direct voice alerts routed to Bluetooth headsets/intercoms |
| **Concurrency** | Kotlin Coroutines & Flows | Asynchronous pipeline & reactive state management |

---

## 📂 Project Structure

```
E:/Develop/Android/RoadMate/
├── app/
│   ├── build.gradle.kts                   # Module build configuration & dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml        # Permissions, Foreground Service & Activity declarations
│       │   ├── java/com/masterofpuppets/roadmate/
│       │   │   ├── MainActivity.kt        # Single Activity host with Edge-to-Edge support
│       │   │   ├── RoadMateApplication.kt # Application class initializing DB & singletons
│       │   │   │
│       │   │   ├── core/                  # Core constants & geometric calculation utilities
│       │   │   │   ├── Constants.kt       # System thresholds, notification IDs, action strings
│       │   │   │   └── LocationUtils.kt   # Haversine distance, speed conversion helpers
│       │   │   │
│       │   │   ├── data/                  # Data layer: Room DB, DAOs, Entities, Repositories
│       │   │   │   ├── local/
│       │   │   │   │   ├── RoadMateDatabase.kt
│       │   │   │   │   ├── dao/          # TripDao, TripLegDao, StopEventDao, LocationHeartbeatDao
│       │   │   │   │   └── entity/       # TripEntity, TripLegEntity, StopEventEntity, HeartbeatEntity
│       │   │   │   └── repository/        # TripRepositoryImpl, SettingsRepositoryImpl
│       │   │   │
│       │   │   ├── domain/                # Business logic, Models & State Machine
│       │   │   │   ├── model/             # DrivingState, StopType, Trip, TripLeg, UserSettings
│       │   │   │   └── statemachine/
│       │   │   │       ├── DrivingEvent.kt          # Input events (Speed, Location, Tick, Manual)
│       │   │   │       ├── DrivingStateMachine.kt    # Core FSM implementation & transition logic
│       │   │   │       ├── StateMachineState.kt      # Immutable state snapshot
│       │   │   │       └── StateTransitionEffect.kt # Side-effects (LegStarted, FatigueAlert, etc.)
│       │   │   │
│       │   │   ├── service/               # Background execution & Alert systems
│       │   │   │   ├── DrivingTrackingService.kt # Foreground service, wake lock, location loop
│       │   │   │   └── FatigueAlertManager.kt    # TTS voice generator & vibration manager
│       │   │   │
│       │   │   └── ui/                    # Compose Presentation Layer
│       │   │       ├── RoadMateApp.kt     # Top-level scaffold & Navigation 3 entry provider
│       │   │       ├── DashboardScreen.kt # High-contrast cockpit screen with telemetry & controls
│       │   │       ├── TripHistoryScreen.kt # Trip logs, leg breakdowns & daily statistics
│       │   │       ├── SettingsScreen.kt  # User-configurable thresholds & toggles
│       │   │       ├── theme/             # Material 3 Color tokens, Typography & Themes
│       │   │       ├── util/              # String formatters for distance, duration & timestamps
│       │   │       └── viewmodel/         # DashboardViewModel, TripHistoryViewModel, SettingsViewModel
│       │   └── res/                       # Vectors, strings, mipmaps, and XML resources
│       └── test/                          # Unit test suite (StateMachine, DAOs, Repositories)
├── gradle/                                # Gradle wrapper and version catalog (libs.versions.toml)
├── build.gradle.kts                       # Root project build configuration
├── settings.gradle.kts                    # Project settings & dependency resolution management
└── README.md                              # Project documentation
```

---

## 🚀 Getting Started

### Prerequisites
* **Android Studio**: Android Studio Ladybug (2024.2.1) or Meerkat (2024.3.1+)
* **JDK**: OpenJDK 17 or 21
* **Android SDK**: Minimum SDK 26 (Android 8.0 Oreo), Target SDK 35/37 (Android 15+)
* **Physical Device Recommended**: A physical Android device with GPS hardware and Bluetooth intercom/headset is recommended to test real-time location updates and TTS.

### Build & Run Instructions

1. **Clone the repository**:
   ```bash
   git clone https://github.com/masterofpuppets/RoadMate.git
   cd RoadMate
   ```

2. **Open in Android Studio** or build via command line:
   ```bash
   # Assemble the Debug APK
   ./gradlew assembleDebug

   # Run all Unit Tests
   ./gradlew testDebugUnitTest
   ```

3. **Install on connected device**:
   ```bash
   ./gradlew installDebug
   ```

4. **Permissions Required**:
   When launching RoadMate for the first time, grant the following permissions:
   * `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION` (Foreground & Background location tracking)
   * `POST_NOTIFICATIONS` (Foreground service & high-priority fatigue alerts on Android 13+)
   * `WAKE_LOCK` (Prevents CPU sleep while actively recording rides)

---

## 🗺️ Future Roadmap

- [ ] **🏍️ Bluetooth Intercom Remote Control**: Map handlebar/headset media buttons (AVRCP single/double clicks) to quickly acknowledge or snooze fatigue alerts without touching the phone.
- [ ] **🚗 Android Auto Companion**: Extend dashboard telemetry to in-dash automotive screens using Android for Cars App Library.
- [ ] **🗺️ Offline Route Replay & Elevation Telemetry**: Render interactive OpenStreetMap / Mapbox polylines with speed heatmaps and altitude profiles for completed trips.
- [ ] **🌦️ Weather & Wind Advisory Integration**: Integrate Open-Meteo API to adjust fatigue warning intervals automatically during heavy rain, high winds, or extreme heat.
- [ ] **🚨 Crash Detection & Emergency SOS Beacon**: Accelerometer-driven incident detection with automated SMS location broadcasting to emergency contacts.
- [ ] **⌚ Wear OS Companion App**: Haptic pulse reminders and quick heart-rate monitoring on smartwatches.

---

## 📄 License

```text
Copyright 2025 RoadMate Contributors

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

<div align="center">
  <sub>Engineered with ❤️ for the open road. Ride safe.</sub>
</div>
