# HuntTrail

**Create. Explore. Discover.**

HuntTrail is an Android app for creating, organizing and playing scavenger hunts around your city. You add points of interest with an address and a task to complete. You can tag, rate and search them, see them on a Google Map, get directions to them, and share them with your team.

Built for **COMP3074 – Mobile Application Development I**, George Brown Polytechnic.

---

## Features

### Hunt List
- See every hunt point with a live count of how many there are
- Search points by name
- Filter by tag with tag chips (for example "easy" or "outdoor")
- Sort A–Z by name, or by rating

### Add / Edit Point
- One form for both adding a new point and editing an existing one
- Name, address, task and tags
- Checks the address with Android's **Geocoder**, then formats it and saves its latitude and longitude

### Point Details
- Rate a point from 1 to 5 stars (saved right away)
- Open the point on the full-screen map
- Get **directions** from your current location in Google Maps
- Share the point by **email**, **Facebook** or **X**
- Edit or delete the point (delete asks for confirmation first)

### Map
- Full-screen **Google Map** with a marker for every point
- Opened from a point's details, it zooms to that point
- Shows your current location (asks for location permission) and the distance from you to the selected point

### Team Contacts
- Add, edit and delete team members
- Call, text (SMS) or email a member with one tap
- Form validation: name is required, the phone number needs at least 10 digits, and the email must be a valid format (for example `name@example.com`). Errors show under the field and the dialog stays open until they're fixed.

### Other
- Splash screen and an About screen with the team
- All data is stored on the device with a **Room** database, and sample points and contacts are added on first launch
- Bottom navigation between Hunt, Map, Team and About

---

## Tech stack

- Kotlin
- Android SDK: min SDK 24, target/compile SDK 37
- Room (local database)
- Jetpack Navigation (single activity + fragments)
- Material Components
- Google Maps SDK for Android and Fused Location Provider

---

## How to run

### 1. Requirements
- The latest version of **Android Studio**
- An Android emulator **with Google Play Services**, or a real Android device
- A **Google Maps API key** (needed for the Map screen)

### 2. Clone the project
```bash
git clone https://github.com/Sayuni07/Hunt-Trail.git
```
Then open the `Hunt-Trail` folder in Android Studio and let Gradle sync.

### 3. Add your Google Maps API key
The key is **not** stored in GitHub. You need to add it to `local.properties` yourself.

1. Get a key from the [Google Cloud Console](https://console.cloud.google.com/). Create or pick a project, enable **Maps SDK for Android**, then go to **APIs & Services → Credentials → Create credentials → API key**.
2. Open `local.properties` in the **root** of the project (the same folder as `settings.gradle.kts`). Android Studio creates this file when the project first syncs.
3. Add this line at the bottom, replacing the text with your key:
   ```properties
   MAPS_API_KEY=AIzaSyDNBfFtmws_MO5MIjL5D8jA2n6o0ap_Cdc
   ```
4. Click **Sync Project with Gradle Files**.

Gradle reads `MAPS_API_KEY` from `local.properties` and puts it into `AndroidManifest.xml` for you, so you don't need to change any code. `local.properties` is listed in `.gitignore`, so your key is never pushed to GitHub.

> If the map shows up blank or grey, the key is missing, wrong, or "Maps SDK for Android" isn't enabled for it.

### 4. Run
Select an emulator or device and click **Run ▶**.

On the Map screen, allow the location permission so the app can show your position and distances. To set a location on an emulator, go to **Extended controls (⋯) → Location**.

---

## Team members – Team P11

| Name |
|------|
| Daviti Sidana |
| Tanzeem Shaikh |
| Sayuni Wimaladharma |
| Noela Bilonda Kabundi |
