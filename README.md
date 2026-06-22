# ThunderMap &mdash; Hyper-Local Electrical Fault Locator

ThunderMap is a native Android app that lets users report and track electrical faults in their area — transformer failures, sparking wires, power outages, and downed lines. Reports are geotagged, stored in Firebase, and displayed as filterable markers on a Mapbox-powered dark-theme map.

---

## Features

- **Report Faults** &mdash; select an incident type (transformer issue, sparking wire, power outage, downed line), add a description, and submit with auto-detected GPS location and reverse-geocoded address
- **Live Fault Map** &mdash; Mapbox dark-theme map with color-coded markers for each fault type, address labels, and tap-to-inspect bottom sheets
- **Filter by Type** &mdash; chip-based filters to isolate transformer, sparking, outage, or downed wire faults on the map
- **Search** &mdash; find faults by reference ID, address, incident type, or description with real-time filtering as you type
- **Fault Details** &mdash; full detail view with status timeline (Reported → Investigating → Resolved), share via intent, and one-tap Google Maps navigation to the fault location
- **Community Verification** &mdash; confirm button lets other users verify reported faults
- **Reference IDs** &mdash; each report gets a unique ID for tracking and sharing
- **Animated Splash Screen** &mdash; floating logo with glow pulse and progress bar animation

---

## Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin |
| UI | Android XML Layouts, Material Design, ConstraintLayout, CardView |
| Maps | Mapbox Maps SDK 11.4 (dark theme, annotations, location puck) |
| Location | Google Play Services Location (FusedLocationProviderClient) |
| Database | Firebase Firestore (real-time fault reports collection) |
| Auth | Firebase Auth |
| Build | Gradle Kotlin DSL |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 36 |

---

## Screens

| Screen | Description |
|--------|-------------|
| **Splash** | Animated launch screen with floating logo and progress bar |
| **Home** | Dashboard with Report Fault and View Map actions, bottom navigation |
| **Report Fault** | Incident type selector, description field, auto GPS location with address |
| **Map** | Full-screen Mapbox map with fault markers, filter chips, search bar |
| **Fault Details** | Status timeline, description, share and navigate actions |

---

## Project Structure

```
app/src/main/java/com/noor/thundermap/
├── SplashActivity.kt          # Animated splash screen
├── HomeActivity.kt            # Main dashboard with navigation
├── ReportFaultActivity.kt     # Fault reporting form with GPS
├── MapActivity.kt             # Mapbox map with markers, filters, search
├── FaultDetailsActivity.kt    # Fault detail view with status timeline
├── LocationErrorActivity.kt   # Location permission error screen
├── MainActivity.kt            # Map-only view (location puck)
└── model/
    └── FaultReport.kt         # Firestore data model
```

---

## Setup

### Prerequisites

- Android Studio Hedgehog or newer
- Mapbox account with a downloads token
- Firebase project with Firestore enabled

### Configuration

1. Add your Mapbox token to `gradle.properties`:
   ```properties
   MAPBOX_DOWNLOADS_TOKEN=sk.your_mapbox_secret_token
   ```

2. Add your `google-services.json` from Firebase Console to the `app/` directory

3. Build and run:
   ```
   ./gradlew installDebug
   ```

---

## Fault Types

| Type | Icon | Description |
|------|------|-------------|
| Transformer Issue | Custom marker | Transformer malfunction, fire, or explosion |
| Sparking Wire | Custom marker | Live wires throwing sparks |
| Power Outage | Custom marker | Area-wide electricity loss |
| Downed/Fallen Line | Custom marker | Fallen or damaged power lines |

---

## Data Model

```kotlin
data class FaultReport(
    val id: String,              // Firestore document ID
    val incidentType: String,    // Fault category
    val description: String,     // User-provided details
    val location: GeoPoint,      // Latitude/longitude
    val address: String,         // Reverse-geocoded address
    val status: String,          // Reported / Investigating / Resolved
    val reportedAt: Timestamp,   // Server timestamp
    val referenceId: Int         // 5-digit tracking ID
)
```

---

## License

This project was developed for academic purposes.

---

## Author

**Noor Fatima** &mdash; [GitHub](https://github.com/noor-fati)
