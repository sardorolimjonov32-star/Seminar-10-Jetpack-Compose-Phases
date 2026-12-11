# Seminar 8 — Jetpack Compose Phases

**Project:** `FramePhases`  
**Package:** `uz.ttpu.framephases`  
**Language:** Kotlin  
**UI:** Jetpack Compose + Material 3  
**Minimum SDK:** API 24

This Android Studio project contains runnable demonstrations for the hands-on questions in the supplied *Jetpack Compose Phases — Practice Class* handout. The theoretical answers are below. The demos write diagnostic messages to Logcat; these logs are for learning only, not a pattern for production side effects.

## Open and run

1. Extract the project ZIP.
2. Open Android Studio and choose **Open**, then select the `FramePhases` folder (the folder containing `settings.gradle.kts`).
3. Allow Gradle sync to finish. Use JDK 17 if Android Studio asks for a Gradle JDK.
4. Start an emulator or connect an Android device, then press **Run**.
5. Select a demo from the dropdown at the top of the app.
6. In Logcat, filter by the tag named in the relevant question: `Phases`, `Parallax`, `Derived`, `Skip`, `Cycle`, or `StackBelow`.

The app menu contains Q4, Q5, Q6, Q7, Q9, Q10, Q11, Q13 and Q14. Q1–Q3, Q8 and Q12 are answered in this README.

## Theoretical answers

### Question 1 — The three phases of a frame

1. **Composition:** executes composable functions and produces the UI tree describing what should be shown.
2. **Layout:** measures children, determines each node's size, and places children; its output is the positioned layout geometry.
3. **Drawing:** draws the laid-out nodes to produce the visible pixels.

The two layout steps are **measurement** and **placement** (the parent also determines its own size between these operations in the algorithm described in the handout). Lazy lists are an important exception to the simple one-way picture: a `LazyColumn` needs its viewport constraints and measured layout to decide which visible items to compose. For example, a feed can compose only the rows that fit on screen plus items needed around the viewport, rather than composing thousands of feed entries at once. `BoxWithConstraints` is another API whose content composition can depend on incoming constraints. Compose stays efficient because it tracks state reads and uses **skipping / restart scopes** to rerun only affected work; unchanged composables and unaffected phases can be skipped.

### Question 2 — Walk the layout algorithm

Given Image = 48×48, Text A = 100×20, Text B = 80×20:

- Measure Row's first child (Image): 48×48.
- Measure Row's second child (Column): measure Text A (100×20), then Text B (80×20); Column becomes 100×40.
- Row becomes 148×48 (widths add; height is the maximum child height).
- Placement: Row places Image at (0, 0) and Column at (48, 0). Column places Text A at (0, 0) and Text B at (0, 20), relative to the Column. Relative to the Row, Text A is at (48, 0) and Text B at (48, 20).

Each node is measured once and each child is placed once in this simple tree. The tree is produced during **Composition**; nodes represent layout elements and contain their children/modifiers and the information needed to measure, place and draw them. Measuring nodes repeatedly at every level would multiply work as the tree grows and could approach exponential repeated traversal in a branching tree; the single-measure rule keeps layout predictable and efficient.

### Question 3 — State reads and restart scopes

The two padding snippets are equivalent with respect to the phase of the read. `remember { mutableStateOf(...) }` creates/retains the state holder; it does not itself read the state's current value. In snippet 1, `.value` is read when the modifier argument is evaluated. In snippet 2, the delegated property getter is read when `padding` is used to build the modifier. Both happen during **Composition**.

For Text A, `offsetX` is read inside the `Modifier.offset { ... }` lambda, which is invoked during **Layout placement**. A change can restart placement without recomposing the composable or remeasuring the text. For Text B, `offsetX` is converted to `offsetPx` before the `Text` call, so the state is read during **Composition**; a change restarts composition and then the required later phases. A **restart scope** is a tracked block Compose can rerun when state read inside it changes. A read directly in a composable body is associated with that composable's restart scope.

### Question 8 — Which phase re-runs?

| Read | Read phase | When the value changes |
|---|---|---|
| (a) `Modifier.padding(p)` | Composition | Composition runs; layout and drawing follow as needed. |
| (b) `Modifier.offset { IntOffset(p, 0) }` | Layout placement | Layout placement runs; drawing follows for the moved content. Composition and measurement can be skipped. |
| (c) `Modifier.offset(p)` | Composition | Composition runs; layout and drawing follow as needed. |
| (d) `drawRect(c)` inside Canvas draw block | Drawing | Drawing runs; composition and layout are skipped. |
| (e) `s` read in a `Layout` measure lambda | Layout measurement | Layout runs; drawing is needed if resulting size or position changes. Composition is skipped. |
| (f) `c` read in `drawWithContent` | Drawing | Drawing runs; composition and layout are skipped. |

For a value changing every animation frame, prefer reading it in the latest phase that can correctly apply the change—typically a drawing lambda for a purely visual property, or a layout lambda for position. This avoids unnecessary composition and measurement.

### Question 12 — Two frames for one layout

Assume the image is 360 px high. In frame 1, composition reads the initial `imageHeightPx = 0`, so the text receives 0 dp top padding. During layout, `onSizeChanged` reports 360 px and writes that value to state. That state change schedules recomposition; the first frame can therefore draw the text using the old zero-padding value. In frame 2, composition reads 360 px and converts it to dp; layout places the text below the image. `onSizeChanged` reports the same size, so assigning the unchanged value does not need to schedule another meaningful update.

The conversion from measured pixels back into a layout modifier is a warning because the UI is feeding its own measured result back into state to calculate its next layout. The risky cycle is **measure → write state → recompose/layout again**. It creates a feedback loop and can display an intermediate incorrect frame. Prefer a layout primitive such as `Column`, which is the single source of truth for the vertical relationship and places the second child after the first without storing measured size in state. This follows the principle that layout relationships should be expressed by the layout system rather than by feeding measurements back through state.

## Hands-on implementation notes

- **Q4:** `LectureTree()` logs composition, measure, placement and drawing. The gray `Box` is a visual placeholder for the Image node in the handout's tree.
- **Q5:** `PaddingDemo()` reads state while building the padding modifier.
- **Q6:** `OffsetDemo()` reads state inside the offset lambda, during placement.
- **Q7:** `ColorDemo()` reads the color inside Canvas drawing and also shows the contrasting `background(color)` overload.
- **Q9:** `ParallaxComparison()` displays slow (composition read) and fast (layout lambda read) scrolling examples.
- **Q10:** `ScrollToTopDemo()` lets you switch `derivedStateOf` on/off; the Top button animates back to item zero.
- **Q11:** `ParentDemo()` switches between passing a value and passing a lambda that defers the state read to the child.
- **Q13:** `CyclicComparison()` switches between the state-feedback Box example and the fixed Column layout.
- **Q14:** `StackBelow()` measures every child once, calculates its own size, then places children vertically with the requested gap and no state.

## Important

This is a practice/teaching project. Confirm the demonstrations in Android Studio and capture your own screenshots of the running app and Logcat if your teacher requires evidence. The log output depends on device, Compose version and exactly which demo is selected; do not submit invented Logcat screenshots.
