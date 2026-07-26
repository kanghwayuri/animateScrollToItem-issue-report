# LazyList `animateScrollToItem` item animator repro

Minimal Android project that demonstrates stale `LazyLayoutItemAnimator`
bookkeeping after `LazyListState.animateScrollToItem(0)`.

## Environment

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

## Source-level hypothesis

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

This explanation is a hypothesis inferred from the implementation and the
workaround behavior, not a claim that the index math itself is incorrect.

## Build

```shell
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
