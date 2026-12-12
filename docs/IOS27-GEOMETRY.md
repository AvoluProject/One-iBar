# One iBar visual geometry

This document records the implementation target from the two iOS 27 reference images supplied for One iBar. It is a measured project specification for those references, not a claim that Apple has published these exact vector dimensions.

## Reference composition

The right-side cluster is ordered:

1. Cellular signal.
2. Wi-Fi.
3. Battery.

The optional network technology label can sit immediately before cellular signal, but is disabled by default. The Samsung clock remains on the left and keeps its real time source.

## Shared base dimensions

| Element | Base width | Drawing height | Shape |
|---|---:|---:|---|
| Cellular signal | 24 dp | 18 dp | Four narrow, rounded vertical bars with increasing heights |
| Wi-Fi | 24 dp | 18 dp | Three rounded open arcs and a filled lower point |
| Battery | 34 dp | 18 dp | Filled horizontal capsule, muted remainder, separate right terminal cap |
| Network label (optional) | Content-sized | 18 dp | Compact medium-weight text |

All dimensions are authored in dp. The status-bar parent supplied by Samsung owns the camera-cutout safe area; One iBar does not stretch glyph geometry to match the punch-hole or notch.

## Cellular signal

- Four rounded rectangular columns rise from a shared baseline.
- The active signal level fills columns from left to right.
- Inactive columns use a muted tint so the glyph remains readable on both light and dark status-bar surfaces.
- The signal glyph is 24 × 18 dp at 100% scale.

## Wi-Fi

- Three open arcs use rounded stroke caps and a consistent stroke weight.
- A solid lower glyph completes the Wi-Fi silhouette.
- The full glyph is 24 × 18 dp at 100% scale.
- The tint follows connection state and the selected light/dark theme.

## Battery

- The outer silhouette is a filled capsule, not the hollow outlined shell shown in the iOS 26 comparison.
- Charge fills from left to right; the remaining right portion stays muted.
- A short terminal cap sits just beyond the capsule's right edge.
- The battery silhouette occupies 34 × 18 dp at 100% scale.
- Low charge uses a red fill. Charging uses a green fill and a compact white bolt.
- Percentage text is optional and disabled by default to preserve the clean reference silhouette.

## Calibration and safe-area rules

The control panel exposes a restrained scale range and limited X/Y offsets. Battery has its own small X offset while remaining the right-most element. These controls are for small OEM inset and status-bar-height differences, not for redesigning the proportions on every phone.

A firmware profile should only be accepted after screenshots and view-tree inspection establish the icon container. If the candidate container cannot be distinguished safely, the module restores stock visibility and skips insertion.

## Known design boundaries

- The app keeps Samsung's clock text and time source; it only adjusts selected clock TextView styling.
- Notification and other status glyphs outside the selected signal/Wi-Fi/battery cluster remain Samsung-owned.
- Quick Settings hooks animate the custom indicator group. They do not replace Samsung's Quick Settings panel or reproduce every iOS spring curve.
- The supplied raster references guide shape and relative proportions. Pixel-level matching still requires screenshots from the target firmware, because Samsung's status-bar padding, density, and icon container differ between devices.
