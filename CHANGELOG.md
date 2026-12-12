# One iBar v0.3.0-alpha02

> Experimental prerelease for visual and firmware compatibility testing.

## Visual renderer
- Standardized the iOS 27 indicator geometry: cellular 24 × 18 dp, Wi-Fi 24 × 18 dp, and battery 34 × 18 dp.
- Refined four stepped cellular bars with rounded corners and active/inactive levels.
- Refined Wi-Fi into three rounded arcs and a filled lower glyph.
- Reworked battery as a filled horizontal capsule with a separate right terminal and left-to-right charge fill.
- Added explicit low-battery red, charging green, and optional percentage states.
- Removed the previous animated glyph reveal so icons no longer appear partially transparent whenever a view is recreated.

## Companion app
- Rebuilt the settings screen with a purple gradient identity, stronger typography, consistent cards and spacing.
- Added dark and light status-bar previews using the same Canvas glyph renderer.
- Reorganized settings into Status Bar, Network & Appearance, Geometry, Motion, and Profiles.
- Restyled switches, sliders, profile actions, and permission feedback.
- Kept existing secure-setting keys and JSON profile compatibility.

## Build and release
- Version updated to 0.3.0-alpha02.
- Version code line advanced to 4000 + GitHub run number.
- Added CI for the dedicated iOS 27 remake branch.
- Added automatic GitHub prerelease publishing with changelog and generated APK assets after successful build.
- Debug APK is published when no stable signing keystore is configured. Configure all four signing secrets for repeatable in-place-upgrade release APKs.

## Compatibility
- Android 12+ (minSdk 31), libxposed API 102, module scope com.android.systemui.
- Compilation does not validate Samsung's private SystemUI hook mapping or device-specific alignment.
- One UI 8 / 8.5 firmware and target-device verification is still required.
