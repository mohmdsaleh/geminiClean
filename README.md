# VaultClean — Smart Storage & AI Media Manager (Android / Kotlin)

**VaultClean** is a modern Material 3 Jetpack Compose Android application designed for fast, intelligent storage cleanup, on-device AI media organization, swipe-to-clean triage, quick-tap grid deletion, folder management, and batch photo/video compression.

## Key Features

- **Storage Dashboard**: Visual breakdown of total/used/free storage across Photos, Videos, Documents, Screenshots, and Large Files, plus instant folder browsing.
- **Swipe Triage (Swipe Right to Keep / Left to Delete)**: Full-screen gesture card deck for full storage or any specific folder, with customizable swipe direction, undo history, haptic feedback, and safe trash confirmation.
- **Quick-Tap Delete Mode**: Switch any photo/video/document grid into one-tap deletion mode to rapidly mark unwanted items and see real-time reclaimable space.
- **Customizable Layouts**: Switch between Grid (2–5 columns), Staggered Masonry, and Detailed List views; sort by date, size, or name; toggle file size overlays.
- **Batch Move to Folder**: Select multiple photos, videos, or documents and move them cleanly to existing or newly created folders.
- **On-Device AI Smart Categorizer (ML Kit)**: Scan any folder or your entire library locally (100% offline) to classify photos into *People & Faces*, *Documents & Text*, *Cars & Vehicles*, *Buildings & Architecture*, *Food & Drink*, *Nature & Landscape*, *Animals & Pets*, *Screenshots*, and *Other* — plus smart grouping for Videos and Documents.
- **Batch Photo & Video Compression**: Reduce photo size with configurable JPEG/WebP quality (30–95%) and resolution caps, or transcode videos (480p / 720p / 1080p H.264) using AndroidX Media3 Transformer, with optional original replacement or copy creation.
- **Deep Customization**: Light, Dark, and True Black AMOLED themes, 5 curated accent palettes, swipe direction swap, safe Trash vs. permanent deletion, and saved compression presets.

## Build APK Automatically on GitHub

1. Create a new repository on [GitHub](https://github.com/new).
2. Unzip `VaultClean-Android-Kotlin.zip` and upload all files (including the hidden `.github/workflows/build-apk.yml` folder) to your repository's `main` branch.
3. Open the **Actions** tab in your GitHub repository — the **Build VaultClean Android APK** workflow will start automatically.
4. Once the build succeeds (usually 2–4 minutes), click the workflow run and download **VaultClean-Debug-APK** from the **Artifacts** section.
5. Unzip the artifact and install the `.apk` on your Android device (Android 8.0 / API 26+).

## Local Build (Android Studio)

- Open the project folder in **Android Studio Ladybug (2024.2)** or newer with **JDK 17**.
- Let Gradle sync dependencies, then run `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
