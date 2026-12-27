# Privacy Policy — GlossMark

**Effective Date:** December 27, 2026  
**Developer / Data Controller:** Northfield Software LTD (Maani Singh)  
**Address:** 89 Queens Head Road, Birmingham, UK  
**Support & Privacy Contact:** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**Hosted Policy URL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. Local-First Garage Architecture
GlossMark is engineered to operate 100% offline inside detailing bays and mobile vans. Vehicle walkarounds, 16-zone paint thickness micrometer readings, defect pin logs, shop hourly rates, ceramic coating SKU margins, and customer sign-off strokes are stored locally on your device in an encrypted Android app-private SQLite database (Room) and Jetpack DataStore preferences. We do not require account registration, do not embed ad SDKs, and do not run behavioral tracking.

## 2. Optional Cloud Sync & Authentication
If you voluntarily choose to sign in via Google Credential Manager on the Studio Settings screen:
- Authentication is processed via Google Identity Services and tenant-isolated Firebase Authentication (`gloss-mark-83way`).
- Your shop walkarounds and studio rate settings are synced strictly under your authenticated user namespace (`/users/{uid}/...`) in our named Cloud Firestore database (`gloss-mark`), protected by strict tenant-locked Firestore Security Rules.
- You may sign out at any time or stop syncing immediately while retaining full offline local functionality.

## 3. Photos, Camera & AI Defect Analysis
- **CameraX Swirl-Finder Torch:** Camera permission is requested only if you open the optional torch inspection camera to capture a walkaround photo inside app-private cache storage (`FileProvider`).
- **System Photo Picker:** When selecting existing walkaround photos, GlossMark uses Android's privacy-preserving Photo Picker (`PickMultipleVisualMedia`) and never requests broad gallery storage permissions (`READ_MEDIA_IMAGES`).
- **Gemini 2.5 Flash Defect Analyzer:** Only the up to 4 panel photos you explicitly submit when pressing **Analyze Panel & Estimate Stage** are transmitted securely to Firebase AI Logic (`gemini-2.5-flash`) to generate structured JSON defect tags, correction stage estimates, and customer care notes. When offline, GlossMark uses its deterministic on-device estimator instead.

## 4. Payments & Google Play Billing
Optional Pro subscriptions (`glossmark_pro_monthly`, `glossmark_pro_yearly`) and lifetime unlocks (`glossmark_pro_lifetime`) are processed exclusively by Google Play Billing Library v8. Northfield Software LTD never receives or stores your credit card or payment instrument details.

## 5. Exports & Data Control
CSV inspection reports, plain-text quotes, JSON backups, and branded PDF certificates are generated locally on your device and shared only when you initiate Android's system share sheet or Storage Access Framework (`CreateDocument`). CSV outputs apply RFC-4180 formula-injection escaping (`=`, `+`, `-`, `@`) to protect spreadsheets.

## 6. Children's Privacy & Contact
GlossMark is a commercial B2B automotive detailing tool not directed at children under 13. For data deletion requests or privacy questions, email `maanindersinghsidhu@gmail.com`.
