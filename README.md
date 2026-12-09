# LazyList `animateScrollToItem` item animator repro

Minimal Android project that demonstrates stale `LazyLayoutItemAnimator`
bookkeeping after `LazyListState.animateScrollToItem(0)`.

## AndroidX fix

[AndroidX issue #538926819](https://issuetracker.google.com/issues/538926819)
was fixed in Compose Foundation **1.13.0-alpha02** and first shipped in a stable
release with **1.13.0**.

During an animated scroll, `measureLazyList()` could skip the entire
`itemAnimator.onMeasured()` call, leaving the animator's item state stale.
The fix passes each measurement to `onMeasured()` along with
`shouldRunItemAnimation`. This keeps the animator state current while allowing
it to skip appearance and placement animations for items entering from outside
the viewport. [AndroidX fix commit](https://android.googlesource.com/platform/frameworks/support/+/54ead3dd6928dfe98b2d5e331fc22c12acde281b)

| Milestone | Date |
| --- | --- |
| [Merged into AndroidX main](https://android.googlesource.com/superprojects/androidx/+/2fad349951dce6cd8e0a457c992d91fb8281dc5e) | August 5, 2026 |
| [First alpha release · 1.13.0-alpha02](https://developer.android.com/jetpack/androidx/releases/compose-foundation#1.13.0-alpha02) | August 26, 2026 |
| [First stable release · 1.13.0](https://developer.android.com/jetpack/androidx/releases/compose-foundation#1.13.0) | November 18, 2026 |

## Reproduction environment

- `androidx.compose.foundation:foundation:1.12.0-beta02`
- Compose BOM Alpha `2026.07.00`
- Android Gradle Plugin `9.2.1`
- Kotlin Compose plugin `2.3.21`
- Compile SDK `37`

## Reproduce

1. Launch the app and select **Affected**.
2. Tap **Run scenario**.
3. Watch the items below `c` when `c` is removed after the list reaches the top.
4. Select **Workaround** and tap **Run scenario** again.

Both screens use the same list, stable item keys, `Modifier.animateItem()`, and
start at item index 20. The only behavioral difference is:

```kotlin
// Affected
lazyListState.animateScrollToItem(0)

// Workaround
lazyListState.animateScrollToItem(0)
lazyListState.scrollToItem(0)
```

For manual reproduction, tap the floating scroll-to-top button and then delete
item `c`. The refresh action restores the list at index 20.

## Expected

After `animateScrollToItem()` returns, deleting `c` should move the following
items up by one position from their current layout positions.

## Actual

On the affected screen, items below `c` can be classified as entering from the
start bound. They overlap the first items before moving down to their final
positions. The workaround screen animates the deletion from the correct
positions.

## Emulator verification

On December 9, 2026, I ran **Affected** → **Run scenario** on the same Android
emulator with both builds. The **Affected** tab calls
`animateScrollToItem(0)` without the extra `scrollToItem(0)` used in the
**Workaround** tab. I checked the frames around the deletion of `c` in each
recording.

| Build | Compose Foundation | Observed behavior |
| --- | --- | --- |
| Before | `1.12.0-beta02` | Deleting `c` briefly brought items from the previous scroll position, including `u`, `v`, and `w`, back into view. |
| After | `1.13.0` | `c` disappeared and `d` and the following items moved up. Items from the previous scroll position did not reappear. |

The after build used the stable Compose BOM `2026.11.01`
(`androidx.compose:compose-bom`) and compile SDK `37.1`, which the updated
Compose dependencies require. The app used the same scenario code in both
builds. I verified the Foundation version in each APK.

### Before · Foundation 1.12.0-beta02

https://github.com/user-attachments/assets/6e7a40bb-997c-4ea8-8825-26177b951d18

### After · Foundation 1.13.0

https://github.com/user-attachments/assets/7a9efb10-772b-49d3-86ba-04aac36ec2d8

## Reproduction video

The original report recording shows list items briefly overlapping after an
item is deleted following a scroll to the top.
[Watch the recording (MP4)](docs/reproduction.mp4).

## Original investigation

The behavior started after AndroidX change
[`5a4bea1`](https://android.googlesource.com/platform/frameworks/support/+/5a4bea1306e47a07fd954dad16b670160b8c1fc8%5E%21/),
which disables item placement animation while an animated scroll is running.

During that period, `LazyListMeasure` skips
`LazyLayoutItemAnimator.onMeasured()`. The final forced remeasure performed by
`animateScrollToItem()` still occurs before
`skipItemPlacementAnimation` is reset to `false`. Resetting the flag does not
schedule another remeasure, so the next dataset mutation can compare against
the animator snapshot from before the scroll.

The extra `scrollToItem(0)` forces a remeasure after item placement animation
has been re-enabled. This synchronizes the animator snapshot without changing
the visible scroll position.

The investigation above describes the behavior observed in this reproduction
project on Compose Foundation 1.12.0-beta02.

## Build

```shell
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
