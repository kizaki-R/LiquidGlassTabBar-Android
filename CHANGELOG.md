# Changelog

## 0.4.0

0.3.1 was not published on its own. Its fixes, listed below, are part of this release.

Changed, check these when you update:

- `LiquidGlassTab` no longer needs `onClick`. A click from an accessibility service now goes through the bar's `onTabSelected` and `onTabReselected`, like a tap. The old form still compiles, with a deprecation warning, and works as before; to move over, delete the `onClick` argument.
- Below Android 12, where nothing can be blurred, the bar is 95% opaque by default. It was 80% in the light style and 90% in the dark one, and `clearStyle` was 50% and 76%. Set `colors.panelColor` to get the old look back.
- `backgroundColor` comes before `content` in `LiquidGlassScaffold`. Only a call that passes all three old arguments by position, inside the parentheses, has to be changed.
- Two of the fixes under 0.3.1 change behavior too: `onTabSelected` is no longer called when your app changes `selectedIndex` itself, and the pill goes back when `selectedIndex` does not change.

New components. Every field is listed in [docs/CONTROLS.md](docs/CONTROLS.md).

- `LiquidGlassSlider`, `LiquidGlassSwitch` and `LiquidGlassSegmentedControl` for use inside a page. They are solid at rest, and the thumb lifts into a glass lens while it is touched. They bend only their own track, so they need no `LiquidGlassScaffold`.
- `LiquidGlassButton`, `LiquidGlassIconButton` and `LiquidGlassSurface` for things that float over the page. They go in the `bar` slot of `LiquidGlassScaffold`.

New for the tab bar. The first two are off unless you turn them on.

- `LiquidGlassStyle.legibility` limits how dark or bright the glass may get behind the labels. The selected tab counts as well: only the glass under its pill is adjusted to the accent color.
- `style.adaptedTo(rememberLiquidGlassSystemSettings())` follows the system's contrast and "remove animations" settings.
- `LiquidGlassScaffold` has a `backgroundColor`, for screens that draw no background of their own.

The library now brings a baseline profile, a list of the code to compile when an app is installed. The slider, the switch and the segmented control build their lens at the first touch, not when the page opens. Both make the frame that opens a new page shorter; the pill stands still for as long as that frame takes. Measured together in the release build of the sample, on one Android 16 phone at 120 Hz, 30 taps on tabs each: taps with skipped frames went from 12 to 7, and the longest gap between two frames from 50 to 25 ms. A page that is heavy by itself still holds the pill up, and a debug build is much worse than a release build.

There is a `sample` app, in English and in Traditional and Simplified Chinese, with the bar over a list and a page with the new components. The README shows every component, with examples and the tables of everything that can be adjusted.

Fixed in the tab bar:

- While the pill glided to a tapped tab it could jump to its narrowest for a frame or two and back. It took frames 16 ms apart or more, so a 60 Hz screen, or a slow frame at 120 Hz. All earlier versions do this. The stretch now follows the speed of the spring itself; a tap stretches the pill slightly longer than before.
- After a drag that ended with the finger held still, the lens could stay a little out of shape.
- Pressing the pill again while it was still gliding could take the glass away under the finger.
- Where the screen drew no background, sharp text showed through the blurred bar.
- A drag picked the wrong tab if the bar's width changed under the finger, for example on rotation.
- `lens.liftScaleX` and `liftScaleY` changed at runtime were ignored by the next drag.
- `tabsCount = 0` crashed. The bar now draws nothing.
- With `clearStyle` on Android 12, a pressed bar was up to about 0.7 dp off at its right end.
- The edge lines that `clearStyle` turns on are drawn with a gradient that no longer trips a fault in the Android emulator's software renderer (`-gpu swiftshader_indirect`). It took the emulator down while the new slider and switch were dragged; 100 drags of the bar did not.

Run on one phone, with Android 16, and on the Android 13 emulator. Not tested: TalkBack, other phones, and the look below Android 13. The tab bar and the segmented control do not support a keyboard yet.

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
