# GlossMark (`gloss-mark`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #5 of 150 (Wave 1 · Position #5/30)
- **Package ID:** `com.northfield.glossmark`
- **Google Play Title (`<= 30` chars):** `GlossMark: Auto Detail Quote`
- **Cluster & Pillar:** `A3` — Mobile Field Services, Property Inspection, Cleaning & Specialty Technicians (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **93/100**
- **Firebase Blaze Project:** `fleet-02-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `gloss-mark-83way`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `gloss-mark`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Tap panels, log paint microns, and quote ceramic packages offline in 60 seconds.
- **Competitor Gap Verified:** Play Store incumbents like Mobile Tech RX, Urable, and QuoteIQ lock basic vehicle inspection diagrams and watermark-free quotes behind $29-$120/mo CRM subscriptions, lag or crash during underground garage offline walkarounds, and force multi-screen forms when quoting ceramic coatings.
- **Primary ASO Keyword:** `auto detailing quote app`
- **Secondary ASO Keywords:** `vehicle inspection diagram`, `paint thickness log`, `ceramic coating estimator`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Interactive SVG Vehicle Zone Map & Floating Package Rail**
- **Design Archetype:** Darkroom Studio
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F4F5F7` · Dark Surface: `#0C0E12`
  - Primary Accent: `#00C2FF` · Secondary Accent: `#FF5E3A`
- **Typography Pairing:** Space Grotesk (Display) + JetBrains Mono (Paint microns & pricing tnum) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Custom Compose Canvas top-down sedan/SUV/truck silhouette where techs tap panels to drop color-coded defect pins and scrub a tactile micrometer slider with clearcoat warning haptics.
- **Native Android Superpower:** Static & Dynamic App Shortcuts (New Sedan Walkaround, Quick Paint Depth Log, Last Open Quote) plus Quick Settings Tile for instant garage flashlight + CameraX inspection launch.
- **Permissions Policy:** `android.permission.CAMERA`

## 3. Core Pure-Kotlin Domain Engine
16-zone vehicle panel diagram state machine (hood, roof, trunk, 4 doors, 4 fenders, 2 bumpers, 2 rockers, glass/trim) storing per-panel paint depth readings in mils/microns (clearcoat threshold alerts <3.0 mil / <75 um), defect markers (swirl, RIDS, chip, oxidation, overspray), and tiered package pricing calculator (1-step/2-step paint correction hours x shop rate + ceramic coat SKU margin + add-ons).

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline 16-zone interactive vehicle damage & swirl-mark SVG diagram with zero login wall
- Per-panel paint thickness (mils/um) logger with automatic thin-clearcoat caution thresholds
- 3-tier ceramic & paint-correction instant package builder (Good / Better / Best)
- Unlimited plain-text & CSV inspection summary export for SMS or email sharing

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`glossmark_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`glossmark_pro_yearly`): `$34.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`glossmark_pro_lifetime`): `$59.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) walkaround photo defect classifier & correction-stage JSON estimator
- Firebase Auth Google Sign-In & multi-device Named Cloud Firestore sync across shop tablets and phones
- Branded client-ready PDF vehicle condition & ceramic warranty certificate with shop logo and signature
- Unlimited customer vehicle history, custom correction labor-rate matrices, and before/after comparison sheets
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal panel defect & paint-correction stage analyzer via Firebase AI Logic (gemini-2.5-flash): analyzes up to 4 walkaround photos selected via Photo Picker or CameraX to output structured JSON damage tags, recommended correction stage (1-step vs 2-step), and suggested customer-facing care notes.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`detail_profiles`, `vehicle_inspections`, `ceramic_packages`, `quote_templates`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-vehicle-diagram-pin-and-paint-depth.yaml`
- `.maestro/02-ceramic-package-quote-and-csv-share.yaml`
- `.maestro/03-pro-preview-and-pdf-preview-sheet.yaml`
