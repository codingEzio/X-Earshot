# Android theme handoff

Start in [the Compose theme directory](overlay/dev/earshot/ui/theme/).
The Android packaging script copies these files over the pinned upstream
source. Edit the checked-in files directly.

| Edit | File |
| --- | --- |
| Light and dark colors, translucent card fills, backdrops, accents and control gradients | [AuroraPalette.kt](overlay/dev/earshot/ui/theme/AuroraPalette.kt) |
| Typography | [AuroraType.kt](overlay/dev/earshot/ui/theme/AuroraType.kt) |
| Shared shapes and Material theme mapping | [Theme.kt](overlay/dev/earshot/ui/theme/Theme.kt) |
| Floating tab surface, margins and rim | [GlassNavigation.kt](overlay/dev/earshot/ui/theme/GlassNavigation.kt) |

Aurora draws cached radial glows behind the screen and layers translucent
surfaces above them. Dialogs and sheets use opaque Material surfaces. For
motion, keep tab selection and navigation in the existing
`FieldNavigationBar.kt`. Its wiring is in
[presentation.patch](presentation.patch). Put new visual transitions in the
visual component that owns them and respect Android's animation settings.

**Gemini brief.** Refine Aurora's glass surfaces and motion in this directory.
Use the existing semantic colors and touch targets. Check the tab bar and
preferences in light and dark mode with Chinese and English labels.

From the repo root, run `./package-android.sh` to build
`build/X-Earshot-1.3.1-Android-preview.apk`. An existing preview can be updated
in place with the same debug signing key. On the phone, open **More → App
preferences**, choose **Aurora**, and check navigation and language switching.
