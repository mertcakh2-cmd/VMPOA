# VMPOA

VMPOA is an Android starter app built with Kotlin and Material 3 Jetpack Compose.

## Current features

- Light interface, first-launch tutorial, and timestamped activity console.
- Separate **Android**, **PC**, and **Fetcher** categories.
- Catalog cards with descriptions for Ubuntu, Debian, Fedora, Android-x86, Windows, and macOS.
- Fetch direct ISO downloads from the catalog into Android's app-specific Downloads folder using `DownloadManager`; Windows and macOS cards open their official information/download pages.
- Select existing files with Android's document picker.

## Build

Open in Android Studio with JDK 17 and Android SDK 35 installed, sync Gradle, and run the `app` configuration. The project uses Gradle Kotlin DSL. The repository does not currently include a Gradle wrapper.

## Important limitations

**Fetching images is not the same as booting them.** This version downloads some listed ISOs, but it does not include a hypervisor/emulator, so it cannot boot or run guest operating systems. A real guest needs a compatible, architecture-specific VM backend and device/display/input integration; support will vary by host device and guest image.

Android-x86 is an image intended for compatible PC hardware/emulators. It is not an Android phone system partition. VMPOA does not repartition the host phone. `.tar.gz` files are archives, not directly bootable images. Windows and macOS image acquisition is not provided by VMPOA; use their publishers' official resources and applicable license terms.

Catalog download links can become outdated. Check publisher pages and verify image checksums/signatures before use. Large ISO downloads consume storage and may use mobile data.
