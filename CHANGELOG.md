# Changelog

## 0.4.0

- `LiquidGlassTab` no longer needs `onClick`. A click from an accessibility service now goes through the bar's `onTabSelected` and `onTabReselected`, like a tap. The old form still compiles, with a deprecation warning, and works as before; to move over, delete the `onClick` argument.
- New `sample` app, and pictures in the README.

0.3.1 was not published on its own. Its fixes, listed below, are part of this release.

## 0.3.1

Fixed:

- Tabs added while the bar is on screen could be selected, but the pill did not reach them.
- `onTabSelected` was also called when the app changed `selectedIndex` itself. It is now called only for the user's own taps and drags.
- When the app did not accept a selection, the pill stayed on the refused tab. It now goes back after about half a second.
- The glow under the finger kept using the old positions after the bar's width or number of tabs changed.

Tests for these run on the JVM: `./gradlew :liquidglass:testDebugUnitTest`.

## 0.3.0

- New style `LiquidGlassDefaults.clearStyle(darkTheme)`, with the fields `panel.saturation` and the `edge` group.
- New callback `onTabReselected`.
- `LiquidGlassTab` reports to accessibility services whether it is selected.
- Fixed: the pill was off screen in right-to-left layouts.
- The README lists every parameter.

## 0.2.0

- No change in behavior. Records which Android versions the library was run on.

## 0.1.0

- First release.
