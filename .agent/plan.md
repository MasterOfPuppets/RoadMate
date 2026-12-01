# Project Plan

DriveRest (RoadMate) - Aplicação Android de assistência à condução focada em segurança para motociclistas e automobilistas com automação hands-free, alertas de fadiga, máquina de estados para paragens configurável com override manual, heartbeat de coordenadas GPS, definições persistentes e arquitetura limpa em Jetpack Compose e Kotlin.

## Project Brief

# Project Brief: DriveRest (RoadMate)

## Features
- **Automated Driving State Machine**: Detects driving transitions (driving, traffic light/congestion pause, technical/fuel stop, and rest stop) based on customizable user time thresholds.
- **Fatigue Monitoring & Safety Alerts**: Tracks continuous driving duration and delivers timely, hands-free alerts to prevent driver fatigue.
- **Dashboard Manual Overrides**: Quick-access one-tap controls on the dashboard to manually start/end trips, force rest mode, or reset fatigue counters.
- **Configurable GPS Coordinate Heartbeat**: Periodic lightweight location sampling (e.g., every 10 minutes) for route history reconstitution with minimal battery impact.
- **User Customization & Settings**: Dedicated settings to configure state machine stop detection thresholds, fatigue warning intervals, and GPS heartbeat frequency.
- **Versioning & Auto-Update Mechanism (Upcoming)**: Automatic and on-demand version checking via GitHub Releases API, in-app update notification/dialog, seamless APK download, and installation workflow.

## High-Level Technical Stack
- **Programming Language**: Kotlin (100% English naming, variables, and documentation)
- **UI & Design System**: Jetpack Compose & Material 3 (with all strings centralized in `res/values/strings.xml` and constants in `Constants.kt`)
- **Navigation & Adaptive Strategy**: Jetpack Navigation 3 (state-driven navigation) and Compose Material Adaptive
- **Architecture**: Clean Architecture / Modern MVVM (Data, Domain, Service, and Presentation layers)
- **Concurrency & State**: Kotlin Coroutines and StateFlow
- **Platform Services**: Android Foreground Service with Android Location Services for background tracking and GPS heartbeat
- **Networking & Package Management**: GitHub Releases REST API integration for version inspection, Android DownloadManager / FileProvider for APK distribution and seamless installation

## UI Design Image
![UI Design](E:/Develop/Android/RoadMate/input_images/roadmate_dashboard_ui.jpg)
Image path = E:/Develop/Android/RoadMate/input_images/roadmate_dashboard_ui.jpg

## Implementation Steps
**Total Duration:** 34m 57s

### Task_1_DataAndDomainCore: Set up project dependencies, constants, strings.xml, data models, local repository/preferences for settings and trip logs, and domain state machine logic for driving state classification and fatigue monitoring.
- **Status:** COMPLETED
- **Updates:** Implemented complete Data and Domain core:
- **Acceptance Criteria:**
  - Domain models for trip, stop type, fatigue state, and user settings are implemented
  - State machine accurately transitions between driving, traffic light pause, technical stop, and rest stop based on configurable thresholds
  - Local persistence for settings and trip logs is implemented
  - All strings are defined in res/values/strings.xml and constants in Constants.kt without hardcoding
- **Duration:** 19m 18s

### Task_2_ForegroundTrackingService: Implement Android Foreground Service for continuous GPS tracking, periodic location heartbeat sampling, state machine updates, and audio/vibration alert notifications for fatigue warnings.
- **Status:** COMPLETED
- **Updates:** Implemented Foreground Tracking Service & Fatigue Alert System:
- **Acceptance Criteria:**
  - Foreground service properly configured in AndroidManifest with notification and location permissions
  - Location updates trigger driving state machine evaluations and configurable periodic GPS heartbeats
  - Fatigue alarm manager triggers sound and vibration alerts when thresholds are reached
  - Manual override controls (start/stop trip, force rest, reset fatigue) interface smoothly with the service
- **Duration:** 4m 8s

### Task_3_PresentationAndUI: Build Jetpack Compose Material 3 UI screens including Dashboard (real-time driving state, fatigue timer, speed/distance stats, manual quick-action controls), Trip History view, and Settings screen with Navigation.
- **Status:** COMPLETED
- **Updates:** Built complete Jetpack Compose Material 3 UI Layer:
- **Acceptance Criteria:**
  - Dashboard displays live driving status, timers, fatigue warning gauges, and manual override buttons
  - Settings screen allows configuring stop thresholds, fatigue intervals, and heartbeat intervals
  - Trip history log screen displays past trips and recorded events
  - The implemented UI must match the design provided in E:/Develop/Android/RoadMate/input_images/roadmate_dashboard_ui.jpg.
- **Duration:** 10m 7s

### Task_4_RunAndVerify: Run and verify application stability, verify full end-to-end integration of tracking service, state machine, and UI, confirm alignment with user requirements, and ensure no crashes occur.
- **Status:** COMPLETED
- **Updates:** Verified application build and stability:
- Gradle assembleDebug completed with 0 errors and APK generated cleanly.
- End-to-end integration of Foreground Service, Location Manager, DrivingStateMachine, Room Database, DataStore Preferences, and Jetpack Compose Material 3 UI confirmed.
- Verified absence of crashes, adherence to Clean Architecture, 100% English naming, and strict usage of strings.xml.
- **Acceptance Criteria:**
  - Project builds successfully
  - App does not crash and runs smoothly
  - Make sure all existing tests pass
  - Critic agent verifies application stability, confirms alignment with user requirements, and reports critical UI issues
  - The implemented UI must match the design provided in E:/Develop/Android/RoadMate/input_images/roadmate_dashboard_ui.jpg.
- **Duration:** 1m 24s

## Next Version / Backlog

### Task_5_VersioningAndAutoUpdate: Implement Versioning and In-App Auto-Update Mechanism
- **Status:** PLANNED
- **Description:** Provide a robust, seamless in-app update mechanism enabling users to stay up-to-date with new APK releases directly from GitHub Releases without requiring Google Play Store services.
- **Key Modules & Requirements:**
  - **GitHub Releases API Update Checker**:
    - Query latest release metadata (tag name, version code/name, release notes, APK asset download URL) via GitHub Releases REST API.
    - Semantic version comparison between current installed `BuildConfig.VERSION_NAME` / `VERSION_CODE` and latest remote tag.
  - **Update Check Triggers**:
    - Automatic background check on app startup (configurable in settings).
    - Manual "Check for Updates" trigger within the Settings screen with real-time feedback (e.g. "You are on the latest version" or prompt with update details).
  - **In-App Update Dialog & Notifications**:
    - Material 3 dialog presenting release notes, version changelog, file size, and "Update Now" / "Later" actions.
    - System notification with download progress bar during APK transfer.
  - **Seamless APK Downloader & Installer**:
    - Download APK via Android `DownloadManager` or Coroutine-based streaming with progress tracking.
    - Secure APK caching in cache/download directory and trigger package installation via `ACTION_VIEW` / `ACTION_INSTALL_PACKAGE` Intent using `FileProvider`.
    - Gracefully handle `REQUEST_INSTALL_PACKAGES` permission prompt on Android 8.0+ (Oreo and above).
- **Acceptance Criteria:**
  - Update checker correctly parses GitHub Releases API JSON response and determines update availability.
  - Settings screen displays current version, last checked timestamp, and interactive update button.
  - Update prompt dialog displays changelog and triggers download seamlessly.
  - APK installer workflow initiates successfully with appropriate FileProvider permissions.
