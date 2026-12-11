# InterPay

InterPay is an Android app built with Jetpack Compose and Material 3 for easy payments with QR and bar codes. First version will be able to read Slovenian UPN QR code and Croatian HUB3 code and will open Revolut app with prefilled data from those codes to execute the payment.

## Architecture overview

- UI: Compose + Material 3 single-activity app

## How the Revolut handoff works

Revolut has no deep link that accepts an IBAN, amount or reference (see
[research/revolut-payment-integration-discoveries.md](research/revolut-payment-integration-discoveries.md)).
Its QR scanner does read EPC QR codes and continues to a transfer with amount and reference filled in, and the
scanner has an upload button. So InterPay:

1. Reads a UPN QR or HUB3 PDF417 code with the camera, or from a PDF or picture you choose or share to the app
   (PDFs are rendered page by page with `PdfRenderer` and scanned until a payment code is found).
   InterPay is also offered when you open a PDF, such as an email attachment, and when you share a PDF or picture to it.
2. Parses it (`parser/`), validates the IBAN, and lets you correct any field.
3. Builds an EPC QR, version 002 (`epc/`), and saves it as one image in Pictures/InterPay (`storage/`).
4. Opens `revolut://app/payments-qr-scan`. In Revolut you tap upload and pick that image.
5. After you return to InterPay the image is deleted, because it contains an IBAN.

Payment details are never stored by the app. Only euro payments are supported, as SEPA requires.

Packages: `domain/` (IBAN, amounts), `parser/` (UPN, HUB3), `epc/` (payload and QR), `scan/` (ML Kit, CameraX),
`revolut/` (launch), `storage/` (gallery image), `ui/` (Compose screens).

Library versions are pinned to the newest ones that build with compileSdk 36: Compose BOM 2026.06.01, core-ktx
1.18.0 and lifecycle 2.10.0. Newer releases need compileSdk 37.

## Build requirements

- JDK 17
- Android SDK Platform 36
- Android SDK Build-Tools 36
- Android Studio latest stable or Android command-line tools

## Exact toolchain used

- AGP: 9.4.0
- Gradle wrapper: 9.6.1
- Kotlin: 2.4.20
- compileSdk / targetSdk: 36
- minSdk: 26
- Java: 17

## How to run

1. Install the Android SDK and accept the licenses.
2. Ensure `local.properties` points to your SDK directory.
3. Configure the Gradle runtime to use JDK 17 or later (see [Gradle JVM troubleshooting](#gradle-jvm-troubleshooting)).
4. Run:

```bash
./gradlew test
```
```bash
./gradlew assembleDebug
```

5. Open the generated APK in a device/emulator or run from Android Studio.

## How to install it on the phone

```bash
adb pair 192.168.88.101:34037
```
```bash
adb connect 192.168.88.101:46749
$device = adb devices | Select-String '^192.168.88.101:\d+\s+device$' | ForEach-Object { ($_.Line -split '\s+')[0] } | Select-Object -First 1
echo "Selected device $device"
```

```bash
adb devices
```
```bash
adb -s $device install 'C:\Work\github\interpay\app\build\outputs\apk\debug\app-debug.apk'
```

## Gradle JVM troubleshooting

Gradle 9.6.1 must itself run on JDK 17 or later. Setting `sourceCompatibility` and
`targetCompatibility` in the app build file does not select the JVM used to run
Gradle.

For a terminal build on Windows, set `JAVA_HOME` to your JDK 17 installation and
put its `bin` directory first on `PATH` in the same PowerShell window where you
run Gradle. This machine's JDK installation is:

```powershell
$env:JAVA_HOME = 'C:\Tools\jdk-17\jdk-17.0.20.1+1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat --version
.\gradlew.bat test
.\gradlew.bat assembleDebug
```

The environment variable assignments only apply to that PowerShell window. Check
the `JVM:` line from `.\gradlew.bat --version`; it must show 17 or later. If it
still shows Java 8, stop existing Gradle daemons with `.\gradlew.bat --stop`, then
run the version check again in the same window.

## Test instructions

```bash
./gradlew test
```

### Send deep link to revolut
```bash
adb -s $device shell am start -W -a android.intent.action.VIEW -d "revolut://app/bank-transfers" -p com.revolut.revolut
```
