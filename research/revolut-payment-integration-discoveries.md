# Revolut Android payment integration — research findings

**Date:** 10 December 2026 (updated 11 December 2026 with APK decompilation findings)  
**Status:** A working handoff exists: an EPC QR (GiroCode) imported through Revolut's scanner fills in recipient, IBAN, amount and reference. No deep link can carry payment details. See [Decision](#decision).

## Objective

Build an Android application that reads Slovenian UPN QR codes and Croatian HUB3 PDF417 barcodes, extracts payment details, and transfers them to the Revolut personal Android application. The user should review and explicitly confirm the payment in Revolut.

## Payment formats

- Slovenia: UPN QR (QR code).
- Croatia: HUB3 (PDF417 barcode).
- Potential intermediate format: EPC QR (GiroCode), intended for SEPA credit transfers.
- Common data model: recipient name, IBAN, amount, currency (EUR), payment reference and payment description. Preserve national reference formats and validate their compatibility with the destination payment flow.

## Revolut application inspected

- Android package: `com.revolut.revolut`.
- Version reported by the package dump: `10.159` (version code `1030159101`).
- Android registers the generic `revolut://` scheme and the HTTPS prefix `https://www.revolut.com/app/`.
- External routing activity: `com.revolut.feature.deeplink.impl.ui.external.ExternalDeeplinkRoutingActivity`.
- The generic scheme registration does not establish that every URI path or query parameter is supported.
- Other registered integrations include UPI, Qvik, Revolut Pay and Open Banking-related links. These do not establish support for arbitrary SEPA payment prefilling.
- No incoming image/PDF sharing intent was identified in the earlier package-dump review.

## Device-tested deep links

All paths below use the prefix `revolut://app/`. Results are based on the user's actual Android device tests, rather than assumptions about route names.

| Path | Observed behavior | Relevance |
|---|---|---|
| `bank-transfer` | Opens home screen | Not useful |
| `bank-transfers` | Opens list of previous transfers | History only |
| `send-transfer` | Opens home screen | Not useful |
| `send-payment` | Opens **Who to pay**, selecting a recipient from contacts | Limited |
| `payments/new-transfer` | Opens **New payment** | Useful entry point |
| `payments/new-transfer/more` | Opens **More ways to pay**, including local providers such as bKash | Limited |
| `payments-qr-scan` | Opens camera scanner | Format support limited |
| `payments` | Works; exact screen not further documented | General navigation |
| `transfers` | Works; exact screen not further documented | General navigation |
| `transfer` | Opens home screen | Not useful |

The New payment screen offers Revolut, Bank, Card, Group, Link, International, Crypto and More. No parameters were required to open the three screens initially classified as requiring parameters. No direct route to the Bank option has yet been confirmed.

## QR scanner tests

Using `revolut://app/payments-qr-scan`:

- Croatian HUB3 PDF417: not recognized.
- Slovenian UPN QR: recognized, but Revolut reports that the code is unsupported.
- **EPC QR: supported.** Scanning it opens the add-recipient screen with the name and IBAN filled in. After saving the recipient, Revolut offers to send money **with amount and reference prefilled** (confirmed on device).
- The scanner has a pay/receive switch at the top and an **upload button at the bottom**, so a QR image can be imported from storage instead of using the camera (confirmed on device).

A same-device handoff is therefore possible: generate an EPC QR image, save it to the gallery, open the scanner, and upload the image.

## APK investigation and limitations

Earlier discussion reported candidate strings such as `payments/new-transfer`, `bank-transfers`, `beneficiary/account-fields`, `beneficiary/validate`, `payments/drafts`, `payments/quote`, `bank-transfer/available-types` and `mobile/payments/giro`. Most of these are internal API endpoints, not routes. `mobile/payments/giro` relates to the `feature/giro` module, which is Singapore-style GIRO direct debit and not relevant here.

The APK was later decompiled with jadx 1.5.7. The findings are in the next section. `iban`, `amount`, `currency`, `reference`, `recipientName`, `type` and `paymentType` are **not** accepted by any payment deep link, apart from `amount` on the remittance route.

## APK decompilation findings (Revolut 10.159)

Method: static analysis of the decompiled output only. Class names such as `fq12`, `qek0` and `pgf` are obfuscated and change between versions, so use them as a map for version 10.159, not as stable names. Package names under `com.revolut.*` are mostly readable. Strings in the manifest are reliable; behaviour described below is inferred from code and, where stated, confirmed on a device.

### Two deep-link routers

All routes use `revolut://app/<path>` or `https://www.revolut.com/app/<path>`, handled by `ExternalDeeplinkRoutingActivity`.

1. **Legacy router (`fq12` plus 246 other handlers).** Matches the first path segments `bank-transfers`, `transfers`, `payments`, `request-money-list`, `send-money-list`, `request-payment`, `push-to-card`, `bank-accounts`, `contacts`, `pago-pa-option`, `accept-payment-link`, `payment-links`.
2. **Path-template router (`kdk0`, 142 handlers).** Uses templates such as `remittance/select-destination/{countryCode}` and reads named query parameters.

The route enum `qek0` lists the legacy paths. Payment-relevant ones:

| Route | Takes data? |
|---|---|
| `payments/new-transfer` | None. Only checks path segment 2, reads no query parameters. |
| `payments?scope=group_bills` or `recurring_payments` | `scope` only. |
| `bank-accounts/add` | None. Opens the add-beneficiary screen with an all-empty `DefaultCreation`. |
| `send-payment?scope=<scope>` | `scope` only. |
| `payment-links/<code>`, `payment-profiles/<username>`, `money-requests/<id>`, `checkout/bank-transfer/<transferId>`, `p2p-transfer/<id>` | IDs of objects that already exist on Revolut's servers. |
| `create-money-request/{recipientCode}?amount=&currency=&note=` | Requests money from a Revolut user. Not usable for paying an IBAN. |
| `wero?wero-url=<url>`, `qvik/azonnalifizetes.hu` | Regional instant-payment request links, handed to those schemes. |
| `remittance/select-destination/{countryCode}?amount=<integer>&show_transfer_methods=true` | **Country and amount.** The country is preselected (for example `SI`, `HR`) and the transfer methods are listed. The amount is parsed as a positive `Long`, probably in minor units; unverified. No IBAN, name, reference or currency. |

`https` links registered in the manifest: `www.revolut.com/app/`, `revolut.me`, `pay.revolut.com`, `oba.revolut.com`, `azonnalifizetes.hu` (also NFC), plus Revolut Pay merchant hosts. `revolut.me` and `pay.revolut.com` links are rewritten to the routes above and are account-based, not IBAN-based.

### No deep link prefills a beneficiary

- Of the 246 legacy handlers only `fq12` builds a beneficiary-creation screen, with constants.
- None of the 142 template handlers builds one.
- Exported activities: only `ExternalDeeplinkRoutingActivity` receives external data for payments. There is no `ACTION_SEND` or image share target in the manifest.
- `BeneficiaryCreationKompotInputData.CreationConfiguration` has `DefaultCreation` (name, account-field map, country), `LockedCountryCurrency`, `PaymentVendor`, `Edit`, `QrScan` and others. These are passed in memory from inside the app and cannot be populated from a URI.

### Payment-code parser behind the scanner

- `PaymentCodeType` has exactly two entries: `EUROPEAN("BCD")`, the EPC QR header, and `SWISS("SPC")`, the Swiss QR-bill. This explains why UPN and HUB3 are rejected.
- `EuropeanPaymentCodeV1` holds the recipient name and address, IBAN and BIC, a `double` amount, a currency string and several reference and remittance strings.
- A scan produces a `QrScanResult` (beneficiary, amount, reference fields, code type). It opens beneficiary creation in `QrScan` mode with finish mode `NavigateToTransfer.QrResult`, which continues into a transfer after the recipient is saved.
- The apm QR flow (`feature/apm/core/qr`) also has a file-upload path with a "barcode not found" error. This is probably the same upload button you confirmed in the scanner.

### Clipboard feature ("Send from clipboard")

- The row appears only when the `paymentsFromClipboard` remote flag is on **and** the clipboard holds `text/plain` or `text/html`. With an empty clipboard it is hidden (confirmed on device).
- Text is POSTed as a single string to `pay-with-clipboard`; the result is polled by task ID. Recognition can return `BankTransferFields` (account-field map, country, amount with currency, strings, address, account type), `ExistingBeneficiary`, Revtag, P2P, Pix, UPI and PayID types.
- The remote flag `paymentsFromClipboardLLM` switches to LLM extraction. If it is off, or the request fails, a local extractor (`i1v2.d()`) runs instead.
- **Observed on device:** with several formats (plain text, JSON, raw EPC) only the IBAN was extracted, so the account was on the local fallback. The flags are per account and set by Revolut, so this route is not dependable for an app.

### Dead ends and rejected ideas

- **Regional schemes** (`feature/apm/*`: Wero, Qvik, Iris, Bizum, BLIK, Swish, PayID, PayTo, Multibanco, UPI, Bre-B and others) are country-gated and use their own request formats.
- **`feature/giro`** is Singapore GIRO direct debit, not German GiroCode.
- **Fake or virtual camera.** Android has no public API for an ordinary app to register a system-wide camera. Hooking the camera needs root, would trip Revolut's tamper detection and cannot be shipped. Importing an image through the upload button gives the same result.
- **Overlays** do not help, because the scanner reads camera frames, not the screen.
- **Passing a QR image or its text to the scanner by deep link** is not possible.
  - `payments-qr-scan` is handled by `yb12`, which checks only the first path segment and always opens the fixed `PaymentProfileFeatureConfig(QR_SCANNER)`. No query parameters are read. (The scanner belongs to the "payment profile" feature, hence its pay/receive switch.)
  - The scanner's input types (`QrScannerInputData`, `QrFlowInputData`) hold only labels, a permission explanation and the starting tab, with no image, file or code text.
  - `ExternalDeeplinkRoutingActivity` reads only the link, action, flags and `EXTRA_NOTIFICATION_TAG`, so attached data is ignored.
  - Tapping upload and picking the image is therefore the shortest path.

## Other apps checked

### On the test phone (registered link handlers read with `dumpsys package`, APKs not decompiled)

- **UniCredit Bank Slovenia** (`hr.asseco.android.jimba.mUCI.si` 26.6.102.0, Asseco JIMBA platform). Its only links are `https://www.unicreditbank.si/psd2/paymentID/<id>` and `/psd2/consentID/<id>` (verified app links), plus a token-activation action. These are PSD2 redirects for payments or consents already created by a licensed third-party provider, so they carry an ID and no payment data. No custom scheme and no share target. The app scans UPN QR codes itself but not HUB3.
- **Flik** (`si.bankart.flik` 4.3.1). It has a custom scheme `si.bankart.flik://` with no host or path filter, Flik Pay links on `https://flikpay.mobilebankart.si/`, and Firebase sign-in callbacks. No share target. It does not pay to IBANs, and its scanner rejects UPN QR codes as incorrect (confirmed on device), so it cannot pay bills regardless of its links. Not decompiled.

### Competitors (web research only, December 2026; not tested)

None documents a deep link that prefills IBAN, amount and reference, and none was found to accept a shared image or PDF.

| App | What it reads instead |
|---|---|
| N26 | EPC QR codes, including from a screenshot or photo |
| Trade Republic | "Scannen" in transfers: photo of an invoice, an existing document, or a QR code (rolling out gradually) |
| Wise | "Upload screenshot": PDF, PNG or JPEG, with AI filling in recipient and amount |
| bunq | Invoice scanning from camera or gallery, possibly only on paid plans |
| Vivid | EPC QR codes |

N26, Vivid and bunq should accept the EPC image InterPay generates. Wise and Trade Republic may read a bill directly, but it is unknown whether they handle HUB3 and keep the reference exact.

Sources: [mobiFlip on N26](https://www.mobiflip.de/shortnews/n26-qr-codes-als-bild-importieren/amp/), [GIGA on Trade Republic](https://www.giga.de/tech/neue-funktion-bei-trade-republic-darauf-haben-viele-kunden-gewartet--01M5YFKD8FH3YS08VG1GZ28BTM), [Wise blog](https://wise.com/gb/blog/upload-screenshot-invoice), [bunq help](https://help.bunq.com/articles/how-do-i-scan-or-upload-an-invoice), [Vivid help](https://help-business.vivid.money/en/articles/14638872-pay-by-scanning-a-qr-code).

## Other European payment codes

Overview from general knowledge, not checked against current specifications. An EPC QR can only carry euro
transfers to an IBAN, so only euro formats can be converted by InterPay.

| Group | Codes |
|---|---|
| Already read by Revolut | EPC QR (`BCD`; GiroCode, common in DE, AT, NL, BE, FI); Swiss QR-bill (`SPC`; CH, LI) |
| Euro, convertible to EPC | UPN QR (SI, done); HUB3 PDF417 (HR, done); **PAY by square** (SK: QR with compressed, base32 data); **Finnish virtual barcode** (Code 128 or a 54-digit number with IBAN, amount, reference and due date) |
| Other currencies, not convertible | SPAYD / QR Platba (CZ, CZK); MNB QR (HU, HUF); Polish bank QR (PLN); Swedish payment QR and Bankgiro (SEK); NBS IPS QR (RS, RSD) |
| Not a plain IBAN transfer | pagoPA and CBILL (IT); Multibanco references (PT); Wero, Bizum, BLIK, Swish, Payconiq, iDEAL QR; tax QR codes on receipts (for example ATCUD in PT) |

### Existing apps for the Slovak and Finnish codes (web research, December 2026)

No app was found that reads either code and hands the payment to Revolut or another app. The Play Store could not be
searched directly, so a small app may have been missed.

- **PAY by square (SK).** The official "by square" app scans and archives codes but does not convert or hand them
  off. Open-source libraries decode the format (`xseman/bysquare` with a CLI, `matusf/pay-by-square`, a Python
  package), so a Kotlin port is feasible. No evidence that Revolut reads it.
- **Finnish virtual barcode.** Finnish banks (OP, Nordea) read it in their own apps or accept the pasted 54-digit
  number. No evidence that Revolut reads it. Revolut's Finnish pages describe only business-account bill scanning
  (BillPay, OCR).

Evidence about InterPay's own niche:

- A Revolut community idea asking for PDF417 (HUB3) scanning was closed without being built. A later user wrote that
  it was the only thing stopping them from moving fully to Revolut, and that they use a third-party app to read the
  barcode.
- The only UPN workaround found is a browser-based scanner that shows the details for retyping into Revolut.
- Revolut's help center describes **creating a recipient from an uploaded file or photo**, probably the extraction
  feature hinted at by `AttachExtractionTaskId` in the code. Not yet tested with a HUB3 bill; worth comparing with
  InterPay, especially whether the reference comes through exactly.

Of the two candidate formats, the Finnish virtual barcode is much simpler to add (fixed digit layout). PAY by square
needs LZMA decompression but has reference implementations. Neither is worth adding unless such bills come up.

Sources: [by square app](https://apps.apple.com/sk/app/by-square/id644318699),
[PAY by square specification 1.2.0](https://www.sbaonline.sk/wp-content/uploads/2020/03/bysquare-PAYspecifications-1.2.0.pdf),
[xseman/bysquare](https://awesome.ecosyste.ms/projects/github.com%2Fxseman%2Fbysquare),
[Finnish bank bar code guide](https://www.finanssiala.fi/wp-content/uploads/2021/03/Bank_bar_code_guide.pdf),
[OP payments](https://www.op.fi/web/aspa/ukk/laskut-ja-maksut),
[Revolut community: PDF417 scanning](https://community.revolut.com/t/enable-2d-barcode-scanning-in-pdf417-format/238219),
[Revolut community: 2D barcode scanner](https://community.revolut.com/t/2d-barcode-scanner/249424),
[Revolut community: browser-based UPN scanner](https://community.revolut.com/t/qr-codes-for-outgoing-sepa-payments/68798/10),
[Revolut help: recipient from file or photo](https://help.revolut.com/hr-HR/help/transfers/bank-transfers-getting-started/creating-beneficiary-from-file-or-photo-upload/).

## Decision

Build the handoff on the EPC QR upload route:

1. Scan a UPN QR or HUB3 PDF417 code (or read it from an image) in InterPay.
2. Parse it, let the user review it, validate the IBAN, and build an EPC QR (`BCD`, version 002, `SCT`).
3. Save the QR image to the gallery and open `revolut://app/payments-qr-scan`.
4. In Revolut the user taps upload, picks the image, saves the recipient, and reviews and confirms the transfer.

The image contains an IBAN and payment details, so InterPay overwrites a single fixed file and deletes it after use.

Confirmed on device with generated test images: Revolut's upload accepts EPC version 001 and 002, an empty BIC, accented text with or without an ECI header, and long text. The decompiled parser takes the reference from line 11 when it is filled, otherwise from line 10. Open questions: how amounts with more than two decimals are handled; and whether the upload button decodes on the device or on Revolut's servers. The `remittance/select-destination/{cc}?amount=` link is a possible fallback that prefills country and amount only.

## Reproducing tests (Windows PowerShell)

All ADB commands must include `-s $device` to select the intended Android device.

```powershell
adb -s $device shell am start -W -a android.intent.action.VIEW -d "revolut://app/payments/new-transfer" -p com.revolut.revolut
adb -s $device shell am start -W -a android.intent.action.VIEW -d "revolut://app/bank-transfers" -p com.revolut.revolut
adb -s $device shell am start -W -a android.intent.action.VIEW -d "revolut://app/payments-qr-scan" -p com.revolut.revolut
```

ADB success alone does not prove that Revolut handled the intended route. Inspect the actual screen.

### Retrieve APK and package information

```powershell
adb -s $device shell dumpsys package com.revolut.revolut > revolut-package.txt
$apk = adb -s $device shell pm path com.revolut.revolut |
    Where-Object { $_ -match '/base.apk' } |
    ForEach-Object { $_.Replace('package:', '').Trim() }
adb -s $device pull $apk revolut.apk
```

## Next steps

Done: EPC QR tested and gallery upload confirmed (see above); APK decompiled and routes mapped. The speculative `payments/new-transfer?type=bank` style URIs are pointless, because that route reads no query parameters.

Still to verify on a device with the InterPay app:

1. ~~Which Revolut field receives the reference.~~ Confirmed on device: the EPC unstructured remittance (line 11) appears as Revolut's Reference field. The reference is sent to the recipient as the SEPA remittance information, so InterPay puts only the reference from the code there and never appends the description. Confirmed end to end with a real Croatian HUB3 bill (payment model `HR01`): InterPay read the barcode, Revolut accepted the uploaded EPC image, and a 1 EUR test payment was sent with the code's reference. Still to verify: what the recipient's bank shows as the reference, a real Slovenian UPN bill (`SI00 …`; only synthetic UPN data has been tried), and an `RF` reference in line 10.
2. Amounts such as `0.10`, `1234.56` and `999999.99`, and names with accents (č, š, ž, đ).
3. The `remittance/select-destination/SI?amount=1234&show_transfer_methods=true` link: whether it lands on the Slovenia transfer methods, and whether `1234` means 12.34 or 1234.

### JADX commands

Download JADX from https://github.com/skylot/jadx/releases.

```powershell
.\jadx.bat -d .\revolut-decompiled .\revolut.apk

Get-ChildItem .\revolut-decompiled\sources -Recurse -Filter *.java |
    Select-String -SimpleMatch 'payments/new-transfer'

Get-ChildItem .\revolut-decompiled\sources -Recurse -Filter *.java |
    Select-String -SimpleMatch 'getQueryParameter(' |
    Where-Object { $_.Line -match 'iban|amount|reference|beneficiary|recipient' }
```

These searches are starting points, not exhaustive: obfuscation and custom URI parsers may hide relevant logic.

## Alternative implementation approaches

- **Direct deep link:** ruled out for payment details. Only country and amount can be passed (`remittance/select-destination/{cc}`).
- **EPC QR conversion:** chosen. Revolut parses `BCD` codes and continues to a prefilled transfer; the scanner has an upload button.
- **Clipboard:** not dependable. Needs per-account remote flags; only the IBAN was extracted on the tested account.
- **Custom Android keyboard:** not investigated further.
- **Accessibility-based navigation:** potentially fragile, subject to Android/Google Play policies and banking application restrictions; not tested.
- **Open Banking payment initiation:** investigate authorized providers and regulatory requirements; not equivalent to a public personal-app deep link.

Suggested Android stack: Kotlin, Jetpack Compose, CameraX, ML Kit Barcode Scanning (QR and PDF417), local parsers, IBAN validation and optional ZXing for QR generation. Keep payment data local where possible and require user review and confirmation.

## Conclusion

Reading both national payment formats in a custom Android application is feasible. No Revolut deep link carries IBAN, name or reference, and the decompiled code shows none could be added from outside. Revolut's own scanner does parse EPC QR codes (`BCD`) and continues to a transfer with amount and reference prefilled, and its upload button lets a QR image be imported. The InterPay handoff is therefore UPN or HUB3, then an EPC QR image, then Revolut's scanner upload.

This research record combines device-test observations with static analysis of Revolut 10.159. It is not official Revolut documentation. Revolut can change any of this in an update.
