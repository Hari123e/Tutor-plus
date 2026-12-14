<div align="center">🎓 Bindu's Academy

Smart Tuition & Academy Management for Android

Manage students, batches, attendance, homework, fees and classroom activities — all in one place.

""Platform" (https://img.shields.io/badge/Platform-Android-green?logo=android)" (https://developer.android.com/)
""Language" (https://img.shields.io/badge/Language-Kotlin-purple?logo=kotlin)" (https://kotlinlang.org/)
""UI" (https://img.shields.io/badge/UI-Jetpack%20Compose-blue)" (https://developer.android.com/compose)
""Database" (https://img.shields.io/badge/Database-Room-orange)" (https://developer.android.com/training/data-storage/room)

Repository: "Hari123e/Tutor-plus" (https://github.com/Hari123e/Tutor-plus)

</div>---

📖 About the Project

Bindu's Academy is an Android-based tuition and academy management application designed to simplify everyday academic administration.

The application provides tutors with tools to organize students, manage tuition batches, record attendance, track homework, maintain fee records and synchronize classroom information with students through Firebase.

Built using Kotlin and Jetpack Compose, the application combines local database storage with cloud-powered classroom functionality.

✨ Features

🏫 Academy Management

- Academy dashboard with activity overview.
- Create and manage tuition batches.
- Organize batches by subject and class information.
- Manage student records.
- Maintain monthly fee information.

📅 Attendance & Classroom

- Record and review student attendance.
- Maintain class session records.
- Track topics covered during classes.
- Manage class schedules and meeting links.
- Record cancelled classes and related notes.

📝 Homework Management

- Create and manage homework assignments.
- Allow students to submit homework through the student portal.
- Support text and image-based submissions.
- Review submitted homework.
- Add tutor remarks and feedback.
- Image compression and preview support.

💰 Fees & Reports

- Maintain monthly fee records.
- Track payment status.
- View academy reports and summaries.
- Support student payment claims through the cloud portal.

☁️ Student Portal & Cloud Classroom

- Join an academy using an academy code.
- Google sign-in using Firebase Authentication.
- Synchronize classroom information through Firebase Cloud Firestore.
- Access batches, attendance, class updates and homework.
- Submit homework and payment claims.
- Receive tutor feedback and remarks.

💾 Local Storage & Backup

- Local database using Android Room.
- Repository-based data management.
- Backup and restore data models.
- Support for batches, students, attendance, class sessions, homework and fee records.

---

🛠️ Technology Stack

Technology| Purpose
Kotlin| Primary programming language
Jetpack Compose| Android UI development
Material 3| UI components and design
ViewModel| UI state management
Kotlin Coroutines| Asynchronous operations
Kotlin Flow| Reactive data handling
Room Database| Local data storage
Firebase Firestore| Cloud database
Firebase Authentication| User authentication
Google Credential Manager| Google sign-in
Moshi| JSON serialization
KSP| Kotlin symbol processing
Gradle Kotlin DSL| Build system

---

📂 Project Structure

Tutor-plus/
│
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/example/
│       │   │   ├── data/
│       │   │   │   ├── auth/
│       │   │   │   ├── backup/
│       │   │   │   ├── cloud/
│       │   │   │   ├── local/
│       │   │   │   └── repository/
│       │   │   │
│       │   │   ├── ui/
│       │   │   │   ├── components/
│       │   │   │   ├── screens/
│       │   │   │   └── theme/
│       │   │   │
│       │   │   ├── util/
│       │   │   ├── viewmodel/
│       │   │   └── MainActivity.kt
│       │   │
│       │   └── res/
│       │
│       ├── test/
│       └── androidTest/
│
├── gradle/
│   └── libs.versions.toml
│
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── README.md

---

📱 Requirements

Before building the project, make sure you have:

- Android Studio.
- Compatible JDK for the configured Gradle version.
- Android SDK.
- Android device or emulator.
- Firebase project for cloud functionality.

Android Compatibility

Configuration| Version
Minimum Android| Android 7.0
Minimum SDK| 24
Target SDK| 36
Compile SDK| 36

---

🚀 Installation & Setup

1. Clone the repository

git clone https://github.com/Hari123e/Tutor-plus.git

2. Navigate to the project

cd Tutor-plus

3. Open in Android Studio

1. Launch Android Studio.
2. Select Open Project.
3. Select the "Tutor-plus" directory.
4. Allow Gradle synchronization to complete.
5. Install any missing SDK components if requested.

4. Configure Firebase

The cloud classroom and authentication features require Firebase configuration.

1. Open the "Firebase Console" (https://console.firebase.google.com/).
2. Create or select an authorized Firebase project.
3. Register the Android application using the configured application ID:

com.aistudio.tutorpulse.vrqkmn

4. Download the "google-services.json" configuration file.
5. Place it inside the "app/" directory.
6. Configure the required Firebase Authentication providers.
7. Configure Cloud Firestore.
8. Apply appropriate Firestore security rules.

Important: Use only Firebase configuration and credentials that you are authorized to access. Never publish service-account keys, signing keys or private credentials.

5. Build the application

For Linux, macOS or Termux environments with a compatible Android build setup:

./gradlew assembleDebug

For Windows:

gradlew.bat assembleDebug

6. Run the application

Connect an Android device or start an emulator, then select Run ▶ in Android Studio.

---

🧪 Testing

The project includes unit tests and Android instrumentation tests.

Run unit tests:

./gradlew test

Run connected Android tests:

./gradlew connectedAndroidTest

A compatible Android SDK and emulator or physical device are required for instrumentation tests.

---

🔐 Security & Privacy

Security is important when handling student and academic information.

Before deploying the application for real-world use:

- Configure restrictive Firebase Firestore security rules.
- Verify authentication and academy membership permissions.
- Protect student information and payment-related records.
- Avoid exposing private API keys and credentials.
- Avoid logging sensitive information.
- Test backup and restore functionality.
- Use a private release-signing keystore.
- Verify cloud synchronization and access control.

---

🖼️ Screenshots

Screenshots will be added here as the project documentation develops.

Suggested screenshots:

- Academy Dashboard
- Student Management
- Batch Management
- Attendance
- Homework Management
- Fee Management
- Student Portal

You can add screenshots inside a "screenshots/" directory and display them using:

![Dashboard](screenshots/dashboard.png)

---

🗺️ Future Improvements

Potential improvements for future releases:

- Additional cloud synchronization tests.
- Improved onboarding experience.
- Better offline and synchronization error handling.
- Enhanced accessibility.
- Additional classroom management features.
- Improved tablet and multi-screen support.

These are potential development areas, not claims that the features are already implemented.

---

🤝 Contributing

Contributions, suggestions and bug reports are welcome.

1. Fork this repository.
2. Create a new branch.

git checkout -b feature/your-feature

3. Make your changes.
4. Test your implementation.
5. Commit your changes.

git add .
git commit -m "Add your feature"

6. Push your branch.

git push origin feature/your-feature

7. Open a Pull Request.

---

📄 License

No license file is currently specified in the supplied project documentation.

Until an explicit license is added, do not assume that the source code, branding or other project assets are licensed for reuse or redistribution.

---

<div align="center">🎓 Bindu's Academy

Organize Classes. Track Progress. Stay Connected.

Developed with ❤️ using Kotlin and Jetpack Compose.

GitHub: "@Hari123e" (https://github.com/Hari123e)

</div>
