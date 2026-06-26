# BoardConnect - Student Boarding House Locator

BoardConnect is a Kotlin Android mobile application for helping students find boarding houses near major Zambian universities (Mulungushi University MU, Copperbelt University CBU, University of Zambia UNZA and University of Lusaka UNILUS). The app was built as a Mobile Programming final project and includes student, landlord, and administrator workflows in one Android application.

## Project Information

- Course: Mobile Programming
- Platform: Android
- Language: Kotlin
- Minimum SDK: 23
- Target SDK: 35
- Backend: Firebase, with sample in-app data
- Play Store URL: Not published
- Project video: 

## Features

- Student account flow with login and account creation screens.
- Boarding house discovery by university, city, price, availability, and amenities.
- List view and custom map-style pin view for browsing listings.
- Property details with photos, price, address, amenities, house rules, landlord contact, reviews, and favorite saving.
- Google Maps integration using `geo:` intents and browser fallback.
- Landlord dashboard for adding listings and changing availability.
- Administrator dashboard for approving landlords and removing listings.
- Firebase Authentication, Firestore, and Storage integration layer with sample in-app data support.

## Test Accounts

Use any password with at least 6 characters.

| Role | Email |
| --- | --- |
| Student | `student@boardconnect.com` |
| Landlord | `landlord@boardconnect.com` |
| Admin | `admin@boardconnect.com` |

You can also create a new account from the app. If Firebase is unavailable, the app can still be tested using the selected role.

## Screens and Workflows

### Student

1. Log in as a student.
2. Search for boarding houses by campus, city, price, and amenities.
3. Switch between listing view and map-style view.
4. Open a boarding house to view details.
5. Save a favorite, add a review, call/SMS the landlord, or open directions in Google Maps.

### Landlord

1. Log in as a landlord.
2. View existing listings.
3. Add a new property with price, address, university, room count, amenities, and rules.
4. Toggle property availability.

### Administrator

1. Log in as an admin.
2. Review landlord accounts.
3. Approve pending landlords.
4. Remove inappropriate or unavailable listings.

## Technologies Used

- Kotlin
- Android SDK
- Gradle Kotlin DSL
- Firebase Authentication
- Cloud Firestore
- Firebase Storage
- Android intents for Google Maps, phone calls, and SMS
- Custom native Android views

## Project Structure

```text
app/src/main/java/com/mulungushi/boardinglocator/
  MainActivity.kt                         Main Android activity and UI workflows
  data/BoardingRepository.kt              Sample in-app data and app operations
  data/FirebaseBoardConnectService.kt     Firebase authentication/data integration
  model/Models.kt                         App data models
  ui/PinMapView.kt                        Custom map-style listing preview

app/src/main/res/
  drawable/                               App icon and boarding house photos
  values/                                 App strings and theme
```

## How to Run

1. Open the project folder in Android Studio.
2. Let Android Studio sync the Gradle project.
3. Connect an Android device or start an emulator.
4. Run the `app` configuration.

You can also build a debug APK from the terminal:

```bash
./gradlew assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Firebase Notes

The project includes Firebase Authentication, Cloud Firestore, and Firebase Storage. Authentication is used for account creation and login. Firestore is used to save and load application data. Firebase Storage is used for landlord house photo uploads.

Firestore collections used by the app:

- `users` stores student, landlord, and administrator profiles.
- `properties` stores boarding house listings.
- `reviews` stores student property reviews.
- `favorites` stores saved listings for each student.

Firebase Storage path used by the app:

- `property_photos/{landlordId}/{photoId}.jpg` stores boarding house photos uploaded by landlords.

The app also includes sample in-app data so the main project workflows still work if Firebase is not reachable or if the Firebase project is not configured on another machine.

For production use, configure your own Firebase project, add the correct `google-services.json`, and secure Firestore/Storage rules before publishing.

## Suggested 2-Minute Project Video Flow

1. Show the app launching and the BoardConnect login screen.
2. Log in using `student@boardconnect.com`.
3. Search/filter boarding houses and switch to the map-style view.
4. Open a listing, show details, favorite/review actions, and Google Maps directions.
5. Log out or return, then show the landlord dashboard adding/toggling a listing.
6. Log in as admin and approve a landlord or remove a listing.

## Presentation Notes

BoardConnect solves a common student problem: finding safe, affordable, and nearby accommodation. The project includes the full marketplace idea with three roles:

- Students search and compare accommodation.
- Landlords manage boarding house listings.
- Administrators moderate the platform.

The current version is suitable for a final project presentation and can be extended into a production app by completing Firebase persistence, adding real verification workflows, and publishing through the Google Play Console.
