# InterPay

InterPay is an Android app for paying bills with Revolut. It reads the payment code printed on a Slovenian
(UPN QR) or Croatian (HUB3) bill and hands the recipient, IBAN, amount and reference to Revolut, so you do not
have to type them. Revolut cannot read these codes itself.

## Using InterPay

You need Android 8 or later, the Revolut app, and a bill in euro.

### 1. Get the bill into InterPay

Any of these works:

- **Camera:** open InterPay and point the camera at the code on the bill. The UPN code is a square QR code; the
  HUB3 code is a wide, flat barcode.
- **PDF or picture on the phone:** in InterPay tap **From PDF** to pick the bill, or **From gallery** to pick a photo or screenshot of it.
- **PDF attached to an email:** tap the attachment and choose **InterPay** from the list of apps. Tap
  **Just once**, not **Always**, so other PDFs still open in your normal viewer.
- **Share:** from another app, share the PDF or picture and choose InterPay.

InterPay looks through up to 10 pages of a PDF and stops at the first payment code it finds.

### 2. Check the payment

The review screen shows what was read. You can change any field before paying.

- **Recipient** and **IBAN** must be filled in. The IBAN is checked and marked red if it is wrong.
- **Amount** may be left empty; you then enter it in Revolut.
- **Reference** is sent to the recipient exactly as shown, for example `SI00 1234-56` or `HR01 1234567-89`.
  Billers often match payments by it, so change it only if you know it is wrong.
- **Description** is not sent. It is used as the reference only when the bill has no reference.

The QR code at the bottom is what Revolut will read.

### 3. Pay in Revolut

1. Tap **Open in Revolut**. InterPay saves the QR code as a picture and opens Revolut's QR scanner.
2. In Revolut, tap the **upload** button at the bottom of the scanner and choose the newest picture,
   `interpay-payment-qr`.
3. Revolut offers to save the recipient. Save it.
4. Revolut then opens the payment with the amount and reference filled in. Check it and confirm.

When you go back to InterPay, the saved picture is deleted, because it contains the IBAN. InterPay keeps no
payment details.

### If something goes wrong

| Message or problem | What to do |
|---|---|
| "This is not a Slovenian UPN QR code or a Croatian HUB3 barcode" | The code is something else, for example a web link. Look for the payment code on the bill. |
| "No payment code found in this file" | The PDF or picture has no readable code. Try the camera on a printout or a sharper screenshot. |
| "This file could not be read" | The PDF is damaged or password protected. Open it in a PDF viewer and take a screenshot of the code. |
| "The IBAN in this code is not valid" | The code is damaged or wrong. Check the IBAN printed on the bill and type it in. |
| "Only payments in euro are supported" | The bill is in another currency, which a SEPA transfer cannot pay. |
| "Revolut is not installed" | Install Revolut with **Get Revolut**, then try again. |
| Revolut does not recognise the picture | Make sure you picked `interpay-payment-qr`, the newest picture. |
| Every PDF now opens in InterPay | You chose **Always**. In Android Settings open Apps, InterPay, Open by default, and clear the defaults. |

On Android 8 and 9, InterPay asks once for permission to save pictures. It needs it to hand the payment to
Revolut.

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
adb connect 192.168.88.101:41893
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
