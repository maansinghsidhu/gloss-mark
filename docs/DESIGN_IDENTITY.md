# GlossMark — Design Identity (`docs/DESIGN_IDENTITY.md`)

## 1. Visual Archetype: Darkroom Studio
**GlossMark** is built for automotive paint correction specialists, ceramic coating installers, and mobile detailers inspecting clearcoat under bright swirl-finder LEDs or sunlit driveways. Its **Darkroom Studio** aesthetic pairs OLED-true darkroom surfaces (`#0C0E12`) for glare-free bay inspections with a high-contrast **Driveway Light** mode (`#F4F5F7`) for outdoor sunlight readability.

## 2. Color System (WCAG AA `>= 4.5:1` Verified)
- **Dark Theme (Default Studio Mode):**
  - `background` / `surface`: `#0C0E12` · `surfaceContainer`: `#151922` · `surfaceContainerHigh`: `#1E2430`
  - `onSurface`: `#F2F5FA` (16.5:1 contrast) · `onSurfaceVariant`: `#A5B0C4` (8.5:1 contrast)
  - `primary` (Inspection Cyan): `#00C2FF` · `onPrimary`: `#001B26` (10.8:1)
  - `secondary` (Clearcoat Caution Coral): `#FF5E3A` · `onSecondary`: `#140400` (6.3:1)
  - `tertiary` (Healthy Clearcoat Emerald): `#2CE69B` · `onTertiary`: `#002617` (11.2:1)
  - `error`: `#FF6B6B` · `onError`: `#290000`
- **Light Theme (Sunlit Driveway Mode):**
  - `background` / `surface`: `#F4F5F7` · `surfaceContainer`: `#FFFFFF` · `surfaceContainerHigh`: `#E9ECF2`
  - `onSurface`: `#0F131A` (16.5:1) · `onSurfaceVariant`: `#485264` (7.3:1)
  - `primary` (High-Contrast Cobalt Cyan): `#006B94` · `onPrimary`: `#FFFFFF` (5.8:1)
  - `primaryContainer`: `#CBEFFF` · `onPrimaryContainer`: `#00293B`
  - `secondary` (High-Contrast Alert Vermilion): `#C43414` · `onSecondary`: `#FFFFFF` (5.4:1)
  - `tertiary` (High-Contrast Clearcoat Jade): `#007046` · `onTertiary`: `#FFFFFF` (6.1:1)
  - `error`: `#BA1A1A` · `onError`: `#FFFFFF`
- **Material You Dynamic Color:** Optional toggle in Studio Settings (defaults to `false` so GlossMark's Darkroom Studio palette is unmistakable out of the box).

## 3. Typography Pairing
- **Display & Headings:** `Space Grotesk` (`res/font/space_grotesk.ttf`, variable weight axis `400..700`).
- **Numeric Metrics, Paint Microns & Currency:** `JetBrains Mono` (`res/font/jetbrains_mono.ttf`, variable weight axis `400..700`) with `fontFeatureSettings = "tnum"` on every numeric readout, gauge tick, and pricing calculator line.
- **Font Scaling:** Tested up to `150%` (`fontScale = 1.5f`) using fluid layouts, `FlowRow`, and scrollable containers so zero text clips or overlaps.

## 4. Navigation Paradigm
**Interactive SVG Vehicle Zone Map & Floating Package Rail**:
- Zero generic 4-tab bottom bar.
- Cold start lands directly on the live 16-zone top-down vehicle walkaround workspace with a persistent floating 3-tier package rail (`Good · 1-Step`, `Better · 2-Step`, `Best · Ceramic Pro`) anchored cleanly above system navigation bars.

## 5. Signature Custom Compose `Canvas` & Tactile Haptics
1. **Top-Down Vehicle Silhouette (`VehicleSilhouetteCanvas`):** Vector top-down Sedan, SUV, and Truck geometry divided into 16 independently hit-testable body zones with semantic clearcoat heat shading, live thickness badges, and color-coded defect pins (`SWIRL`, `RIDS`, `CHIP`, `OXIDATION`, `OVERSPRAY`).
2. **Tactile Micrometer Gauge (`MicrometerScrubber`):** Custom Compose `Canvas` vernier caliper track (`1.0–8.0 mil` / `25–203 µm`) with `HapticFeedbackType.TextHandleMove` step ticks and `HapticFeedbackType.LongPress` warning pulse when dipping below `< 3.0 mil` (`< 75 µm`) thin-clearcoat threshold.

## 6. Native Android Superpowers
- **Static & Dynamic App Shortcuts (`shortcuts.xml` + `ShortcutManagerCompat`):**
  - *New Sedan Walkaround*
  - *Quick Paint Depth Log*
  - *Last Open Quote* (dynamically updated with the active customer vehicle)
- **Quick Settings Tile (`GarageInspectionTileService`):** Launches CameraX live walkaround inspection with garage flashlight/torch pre-armed.
