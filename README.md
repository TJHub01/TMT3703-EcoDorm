# EcoDorm (TMT3703 Mobile Application Development)

An Android application built with **Kotlin** and **Firebase Cloud Firestore** for managing dormitory sustainability and reports.

## Tech Stack
* **IDE:** Android Studio
* **Language:** Kotlin with XML layouts and AndroidX AppCompat
* **Database:** Firebase Cloud Firestore

## Getting Started (For Teammates)
1. **Clone the repository:**
   * Open Android Studio -> **Get from VCS** -> paste the repository URL.
2. **Sync Gradle:**
   * Wait for Android Studio to download dependencies and finish building.
   * *Note:* The shared `google-services.json` file is already included in the `app/` folder, so you do **not** need to create a new Firebase project.
3. **Run the App:**
   * Connect an Android device or start an emulator and click **Run**.

## Prototype report workflow

- Students can retry saved text reports from **My Reports**. A report stays on the device while it shows **Pending Upload**.
- The Felo reviews reports in order from **Pending** to **In Progress** to **Done**.
- Review and test [the included Firestore rules](firestore.rules) in a test Firebase project before applying them to the demo project. The rules protect Felo actions at the backend and expect the designated Felo account to be provisioned in Firebase Authentication.
- See the [prototype report and evaluation plan](docs/final-report.md) for test cases and current limitations.

## Team Git Workflow (Important!)
To avoid overwriting each other's code, **do not push directly to `master`**:
1. **Create a new branch** for your task (e.g., `feature-your name`) before making edits.
2. **Commit and push** your changes to **your own branch**.
3. Open a **Pull Request (PR)** on GitHub when your feature is ready to be reviewed and merged into `master`.

## Team Members
* **TJHub01** – Project Lead / Repository Owner
* **Nazario11**
* **afiqahAzhri**
* **sarah21syawal-art**
* **Shahrewan**
