# VMPOA

An Android starter app for a friendly virtual-machine workspace, built with Kotlin and Material 3 Jetpack Compose.

## Included

- Light Material 3 interface
- First-launch welcome tutorial (dismissal is saved)
- Android document picker with persistent read access where supported
- Selection and basic filename recognition for ISO, IMG, QCOW2, VHD/VHDX, RAW, and TAR.GZ/TGZ files
- In-app activity console with timestamps
- Clear messaging that archives must be extracted and that guest booting needs a VM runtime

## Build

Open this repository in Android Studio (with JDK 17 and Android SDK 35 installed), allow Gradle sync, then run the `app` configuration on an Android device or emulator. The project uses Gradle Kotlin DSL; Android Studio can generate a local Gradle wrapper if needed.

## Important runtime limitation

This is the UI and file-selection foundation, not a functioning hypervisor. Android cannot boot arbitrary ISO, IMG, or TAR.GZ files by itself. A real guest-OS launcher needs a compatible virtualization/emulation backend, architecture-specific native binaries, a boot/device implementation, and careful storage and licensing work. TAR.GZ is a compressed archive rather than a directly bootable disk image. The current “Prepare virtual machine” action deliberately reports this limitation instead of pretending to start a guest.
