# ScanVeda — Google Play Store Listing & Release Kit

## 1. Store Listing Copy (Ready to Paste in Play Console)

- **App Name (27/30 chars):** `ScanVeda: PDF Scanner & OCR`
- **Package ID (permanent):** `com.scanveda.app`
- **Category:** Productivity
- **Tags:** Document scanner, PDF, OCR, Productivity
- **Privacy Policy URL (LIVE):** `https://pixfix-tools.vercel.app/privacy#scanveda`
- **Support Email:** `nirbhayg759@gmail.com`

### Short Description (78/80 chars)
`Fast offline PDF scanner, ID card 2-in-1, OCR text, E-Sign & KYC watermark.`

### Full Description
`ScanVeda turns your Android phone into a fast, watermark-free document scanner and PDF toolkit — built for students, offices, and everyday paperwork.`

`**Why ScanVeda?**`
- `Zero watermarks & no forced login`
- `100% on-device local vault — your ID cards, bills & notes stay on your phone`
- `Powered by Google ML Kit Document Scanner, OCR & QR Scanner`

`**Key Features**`
- **Smart Multi-Page Scan:** Auto edge detection, perspective crop, shadow removal, and multi-page PDF export (up to 100 pages).
- **2-in-1 ID Card Mode:** Scan front and back sides onto one crisp, print-ready A4 PDF page.
- **Magic Color & Document Filters:** Original, Magic Color, B&W, Grayscale, and Lighten enhancement presets.
- **On-Device OCR (Image to Text):** Extract editable text from scans or gallery photos, copy or share in one tap.
- **E-Signature Drawer & Stamp:** Draw your signature once, save it locally, drag & resize it onto any PDF page.
- **KYC Security Watermark:** Add custom diagonal stamps like "FOR KYC ONLY" to protect Aadhaar/PAN copies.
- **Merge & Compress PDFs:** Combine multiple PDFs or shrink file size (Light / Balanced / Small File) for WhatsApp, email, and upload portals.
- **Gallery Photos → PDF:** Convert multiple photos into a clean PDF with automatic EXIF rotation.
- **QR & Barcode Scanner:** Instant scanning for URLs, UPI codes, and product barcodes.
- **Folders, Search, Star & Sort:** Organize documents with fast thumbnail previews and OCR-text search.

## 2. Play Console Assets Included
- `playstore-assets/icon-512.png` — High-res 512×512 PNG Play Store Icon
- `playstore-assets/feature-graphic-1024x500.png` — 1024×500 Feature Banner
- **Still to capture from your phone:** 2–4 clean screenshots (Home screen, Doc Detail page grid, Filter Studio, Tools tab)

## 3. Data Safety Form Answers (Exact)
- Does the app collect or share user data? **No** (while `AdConfig.ENABLE_ADS = false`; update to disclose Advertising ID if you turn on Google AdMob later!)
- Are scanned documents uploaded to your servers? **No** (stored only in app-private local storage on device).
- Does the app use encryption in transit? **Yes** (Play Services ML Kit dynamic module downloads use HTTPS).
- Note: Remember to update the Data Safety section BEFORE publishing an update with AdMob enabled.

## 4. Final 3-Step Signed Play Store `.aab` Release
1. Generate your permanent upload keystore **once** on your PC (keep `.jks` + passwords backed up safely — NEVER commit to Git!):
   ```powershell
   keytool -genkey -v -keystore "$env:USERPROFILE\scanveda-upload.jks" -keyalg RSA -keysize 2048 -validity 10000 -alias scanveda
   ```
2. Base64-encode it and add these **4 GitHub Actions Secrets** in your repo (`Settings → Secrets and variables → Actions`):
   - `ANDROID_KEYSTORE_BASE64` — `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\scanveda-upload.jks"))`
   - `KEYSTORE_PASSWORD` — your keystore password
   - `KEY_ALIAS` — `scanveda`
   - `KEY_PASSWORD` — your key password
3. Push any commit (or run **Actions → Run workflow**) → GitHub automatically outputs a **signed `ScanVeda-release.aab`** ready to drag-and-drop into **Google Play Console**!

## 5. Before Submitting to Play Store
- Switch the GitHub repository to **Private** if desired (keep Secrets safe).
- On a new personal Google Play Console account ($25 one-time fee), complete the **12 closed testers × 14 continuous days** closed-testing requirement before applying for Production access.
