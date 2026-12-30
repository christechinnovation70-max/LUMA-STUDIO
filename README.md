# Luma Studio

A native Android photo editor inspired by Apple's Photos editing experience.
Built with Kotlin, Jetpack Compose, Material 3, Android Photo Picker and Android
Bitmap processing — with a pure-Kotlin pixel engine that runs the same recipe at
preview and full export resolution.

## Features

- **Import from gallery** via the Android Photo Picker (no broad storage read
  permission on modern Android). The picked file is copied into app-private
  storage so the gallery original is never touched.
- **Nine live adjustments**: Exposure, Brightness, Contrast, Highlights,
  Shadows, Saturation, Warmth, Tint and Sharpness, each on an iOS-style
  relative-drag slider.
- **Crop, rotate and straighten**: interactive drag/resize crop overlay with
  rule-of-thirds grid, aspect presets (Original, Square, Widescreen, Tall),
  90° rotations, horizontal/vertical flips, and ±45° straightening.
- **15 professional photographic filters** (Vivid, Dramatic, Mono, Silvertone,
  Noir, Warm, Cool, Vivid Warm, Vivid Cool, Fade, Golden, Arctic, Mauve, Ink
  and None) with live thumbnails rendered from the current photo, plus
  **custom presets** saved as reusable recipes.
- **Before / after comparison**: hold the *Original* button for an instant
  side-by-side switch against the untouched preview.
- **Undo / redo / reset**: every slider drag or crop gesture collapses into a
  single undo step (60-step bounded history).
- **High-quality export**: full-resolution original + saved recipe → quality-95
  JPEG written to `Pictures/Luma Studio` via MediaStore on Android 10+, with a
  legacy public-directory path below Android 10.
- **Non-destructive editing**: the recipe is stored as a tiny `LUMA1` text file
  per photo and restored when the photo is reopened.
- **Memory conscious**: `inSampleSize`-bounded preview decode (max 1600 px),
  full-resolution decode only at export, off-main-thread rendering with
  debouncing and cancellation, and explicit bitmap recycling.

## Architecture

```
app/                     Android / Compose layer (MVVM)
 ├─ ui/theme/            Dark Material 3 palette and typography
 ├─ ui/components/       Sliders, top chrome, mode bar, crop overlay, panels
 ├─ ui/screens/          Welcome/import screen and editor screen
 ├─ viewmodel/           EditorViewModel + EditorUiState (StateFlow)
 ├─ processing/          (rendering lives in :core and is driven by the VM)
 ├─ gallery/             PhotoImporter (Photo Picker URI -> private copy)
 ├─ export/              ImageExporter (full-res render + MediaStore JPEG)
 ├─ filter/              CustomPresetRepository
 ├─ edit/                RecipeRepository
 ├─ bitmap/              BitmapCodec (bounded decode, EXIF, conversions)
 ├─ di/AppGraph.kt       Small service locator wiring dependencies
 └─ MainActivity.kt      Photo Picker + single-activity Compose host

core/                    Pure Kotlin/JVM image engine (no Android imports)
 ├─ image/               PixelImage, GaussianBlur, ImageScaler
 ├─ color/               ColorMath (linear-light sRGB), ColorMatrix4
 ├─ adjust/              Adjustments, ToneCurve, AdjustmentPipeline
 ├─ filter/              FilterPreset, FilterRepository, FilterEngine
 ├─ geometry/            Rotation, CropRect, Geometry, Transform
 └─ edit/                EditState, EditStack, EditRecipeCodec
```

Why a pure-Kotlin `:core` module? It keeps the pixel pipeline free of Android
SDK dependencies so all adjustments, matrices, geometry and history logic are
unit-tested on the host JVM with fast, deterministic tests.

### Processing pipeline

1. `Transform` applies crop → straighten → rotate → flip (all geometry is
   normalised, so a crop chosen on a 1600 px preview is pixel-accurate at 4000 px
   export).
2. Exposure, brightness and contrast collapse into a single 256-entry LUT in
   linear light (`ToneCurve`).
3. Saturation, warmth, tint and optional preset colour grade collapse into one
   4×5 `ColorMatrix4`.
4. Highlights and shadows are applied as luma-weighted offsets.
5. Sharpness is a single unsharp-mask pass, skipped entirely at 0.

Identity edits short-circuit to a copy, so neutral filters stay bit-exact.

### Editing model

`EditState` is an immutable value object holding `Adjustments` and `Geometry`.
`EditStack` stores snapshots; a drag calls `beginStroke` → `updateDuringStroke`
→ `endStroke` so a continuous gesture is one undo entry. `EditRecipeCodec`
encodes/decodes the same `EditState` as `LUMA1` text, used both for restoring
an edit and for custom presets.

## Permissions

| Permission | When | Purpose |
| --- | --- | --- |
| Android Photo Picker | Android 13+ | No storage permission needed; scoped URI grant |
| `READ_EXTERNAL_STORAGE` (`maxSdkVersion=32`) | Android ≤ 12 | Legacy export path |
| `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion=28`) | Android ≤ 9 | Writing to public `Pictures/Luma Studio` |
| `READ_MEDIA_IMAGES` | *Not requested* | The Photo Picker removes the need for it |

On Android 10+ the export goes through `MediaStore.Images.Media` with
`RELATIVE_PATH = "Pictures/Luma Studio"` and no permission at all.

## Setup & build

Requirements:

- **JDK 17**
- **Android Studio Ladybug (2024.2) or newer** with Android SDK platform 35 and
  build-tools 35.0.0
- Android device or emulator running **API 26+** (Android 8.0 Oreo)

The Gradle wrapper is checked in (`./gradlew`), so no separate Gradle install
is required.

```bash
# Clone and open in Android Studio, or build from the command line:
./gradlew :core:test :app:testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Install on a connected device/emulator:

```bash
./gradlew installDebug
```

Run the instrumented storage tests (requires a device or emulator):

```bash
./gradlew connectedDebugAndroidTest
```

Common tasks:

```bash
./gradlew :core:test          # pure-JVM engine unit tests (78 tests)
./gradlew :app:assembleDebug  # debug APK
./gradlew :app:assembleRelease # minified release APK (unsigned)
./gradlew lint                # Android lint
```

### CI

`.github/workflows/android.yml` runs on pushes to `main`, pull requests and
manual dispatch: JDK 17, Android SDK 35, cache via `gradle/actions/setup-gradle`,
`:core:test`, `:app:testDebugUnitTest`, `:app:assembleDebug`, and uploads the
debug APK as a workflow artifact.

## Design decisions

- **Bounded previews, full-res export only**: decoding a 48 MP photo into
  `ARGB_8888` costs ~192 MB. The editor decodes with `inSampleSize` to a
  1600 px preview (~10 MB), then decodes the untouched original once on export.
- **Copy the picked URI**: Photo Picker grants are temporary. Copying to
  `filesDir/originals` gives durable access, guarantees the original is never
  modified, and keeps export permission-free on Android 10+.
- **Recipes instead of flattened bitmaps**: presets and sliders compose through
  `FilterEngine.effectiveAdjustments`, so filters never overwrite manual edits,
  and custom presets are a few dozen bytes on disk.
- **Gesture-aware undo**: sliders and crop drags update the preview continuously
  while pushing only one snapshot on gesture end.
- **No DI framework**: `AppGraph` wires three small repositories; this keeps the
  dependency graph explicit and the ViewModel easy to construct in tests.
