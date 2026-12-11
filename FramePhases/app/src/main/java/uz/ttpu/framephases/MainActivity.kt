package uz.ttpu.framephases

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { DemoMenu() } } }
    }
}

@Composable
private fun DemoMenu() {
    var selected by remember { mutableStateOf("Q4 — First frame") }
    val demos = listOf(
        "Q4 — First frame", "Q5 — Composition read", "Q6 — Layout read",
        "Q7 — Drawing read", "Q9 — Parallax", "Q10 — derivedStateOf",
        "Q11 — Skipping", "Q13 — Cyclic layout", "Q14 — Custom layout"
    )
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Jetpack Compose Phases", style = MaterialTheme.typography.headlineSmall)
        Text("Select a practice demonstration. Use Logcat filters shown in each question.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            var expanded by remember { mutableStateOf(false) }
            Box {
                Button(onClick = { expanded = true }) { Text(selected) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    demos.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { selected = item; expanded = false }) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        when (selected) {
            "Q4 — First frame" -> LectureTree()
            "Q5 — Composition read" -> PaddingDemo()
            "Q6 — Layout read" -> OffsetDemo()
            "Q7 — Drawing read" -> ColorDemo()
            "Q9 — Parallax" -> ParallaxComparison()
            "Q10 — derivedStateOf" -> ScrollToTopDemo()
            "Q11 — Skipping" -> ParentDemo()
            "Q13 — Cyclic layout" -> CyclicComparison()
            "Q14 — Custom layout" -> StackBelowDemo()
        }
    }
}

/** Logs measurement, placement and drawing for the element this modifier is applied to. */
fun Modifier.logPhases(name: String): Modifier = this
    .then(Modifier.layout { measurable, constraints ->
        Log.d("Phases", "$name: layout/measure")
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            Log.d("Phases", "$name: layout/place")
            placeable.place(0, 0)
        }
    })
    .drawBehind { Log.d("Phases", "$name: draw") }

@Composable
fun LectureTree() {
    SideEffect { Log.d("Phases", "LectureTree: composition") }
    Row(Modifier.logPhases("Row")) {
        Box(Modifier.size(40.dp).background(Color.Gray).logPhases("Image"))
        Column(Modifier.logPhases("Column")) {
            Text("Title text", Modifier.logPhases("Text A"))
            Text("Subtitle", Modifier.logPhases("Text B"))
        }
    }
}

@Composable
fun PaddingDemo() {
    var padding by remember { mutableStateOf(8.dp) }
    SideEffect { Log.d("Phases", "PaddingDemo: composition") }
    Column {
        Button(onClick = { padding = if (padding == 8.dp) 32.dp else 8.dp }) { Text("Toggle padding") }
        Text("Padding demo", Modifier.padding(padding).logPhases("padding demo"))
    }
}

@Composable
fun OffsetDemo() {
    var offsetX by remember { mutableStateOf(0.dp) }
    SideEffect { Log.d("Phases", "OffsetDemo: composition") }
    Column {
        Button(onClick = { offsetX = if (offsetX == 0.dp) 80.dp else 0.dp }) { Text("Move") }
        Text("Offset demo", Modifier.offset { IntOffset(offsetX.roundToPx(), 0) }.logPhases("offset demo"))
    }
}

@Composable
fun ColorDemo() {
    var color by remember { mutableStateOf(Color.Red) }
    SideEffect { Log.d("Phases", "ColorDemo: composition") }
    Column {
        Button(onClick = { color = if (color == Color.Red) Color.Blue else Color.Red }) { Text("Change color") }
        Canvas(Modifier.size(120.dp).logPhases("color demo")) { drawRect(color) }
        Text("Compare with a composition-time background read:")
        Box(Modifier.size(60.dp).background(color).logPhases("background overload"))
    }
}

@Composable
fun ParallaxComparison() {
    Column {
        Text("Scroll each list and compare tag:Parallax in Logcat.")
        ParallaxList("slow")
        Spacer(Modifier.height(12.dp))
        ParallaxList("fast")
    }
}

@Composable
private fun ParallaxList(label: String) {
    val listState = rememberLazyListState()
    val compositions = remember { intArrayOf(0) }
    SideEffect { Log.d("Parallax", "$label: composition #${++compositions[0]}") }
    Box(Modifier.height(230.dp).fillMaxWidth()) {
        val density = LocalDensity.current
        if (label == "slow") {
            val y = with(density) { (listState.firstVisibleItemScrollOffset / 2).toDp() }
            Box(Modifier.fillMaxWidth().height(42.dp).offset(y = y).background(Color(0xFF6650A4)))
        } else {
            Box(Modifier.fillMaxWidth().height(42.dp).offset { IntOffset(0, listState.firstVisibleItemScrollOffset / 2) }.background(Color(0xFF008577)))
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(100) { index -> Text("$label — Item $index", Modifier.fillMaxWidth().background(Color.White.copy(alpha = .88f)).padding(8.dp)) }
        }
    }
}

@Composable
fun ScrollToTopDemo() {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var useDerived by remember { mutableStateOf(true) }
    val compositions = remember { intArrayOf(0) }
    SideEffect { Log.d("Derived", "${if (useDerived) "derived" else "naive"}: composition #${++compositions[0]}") }
    val showButton = if (useDerived) {
        remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }.value
    } else listState.firstVisibleItemIndex > 0
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("derivedStateOf")
            Switch(checked = useDerived, onCheckedChange = { useDerived = it })
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(state = listState) { items(200) { index -> Text("Item $index", Modifier.fillMaxWidth().padding(16.dp)) } }
            if (showButton) Button(onClick = { scope.launch { listState.animateScrollToItem(0) } }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) { Text("Top") }
        }
    }
}

@Composable
fun ParentDemo() {
    var count by remember { mutableIntStateOf(0) }
    var deferred by remember { mutableStateOf(true) }
    SideEffect { Log.d("Skip", "Parent: composition") }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Defer state read") ; Switch(checked = deferred, onCheckedChange = { deferred = it }) }
        Button(onClick = { count++ }) { Text("Add") }
        if (deferred) ChildDeferred { count } else ChildValue(count)
        Sibling()
    }
}

@Composable
private fun ChildValue(count: Int) {
    SideEffect { Log.d("Skip", "Child: composition") }
    Text("Count: $count")
}

@Composable
private fun ChildDeferred(count: () -> Int) {
    SideEffect { Log.d("Skip", "Child: composition") }
    Text("Count: ${count()}")
}

@Composable
private fun Sibling() {
    SideEffect { Log.d("Skip", "Sibling: composition") }
    Text("I never change")
}

@Composable
fun CyclicComparison() {
    var fixed by remember { mutableStateOf(true) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Use fixed Column layout") ; Switch(checked = fixed, onCheckedChange = { fixed = it }) }
        if (fixed) CyclicFixed() else CyclicDemo()
    }
}

@Composable
fun CyclicDemo() {
    var imageHeightPx by remember { mutableIntStateOf(0) }
    val heightInThisComposition = imageHeightPx
    val compositions = remember { intArrayOf(0) }
    SideEffect { Log.d("Cycle", "composition #${++compositions[0]}: imageHeightPx=$heightInThisComposition") }
    Box {
        Box(Modifier.fillMaxWidth().height(120.dp).background(Color(0xFF6650A4)).onSizeChanged { size ->
            Log.d("Cycle", "onSizeChanged: height=${size.height}")
            imageHeightPx = size.height
        })
        Text("I'm below the image", Modifier.padding(top = with(LocalDensity.current) { heightInThisComposition.toDp() }))
    }
}

@Composable
fun CyclicFixed() {
    val compositions = remember { intArrayOf(0) }
    SideEffect { Log.d("Cycle", "fixed: composition #${++compositions[0]}") }
    Column {
        Box(Modifier.fillMaxWidth().height(120.dp).background(Color(0xFF6650A4)))
        Text("I'm below the image")
    }
}

@Composable
fun StackBelowDemo() {
    Column {
        Text("Custom Layout — inspect tag:StackBelow in Logcat")
        StackBelow(Modifier.fillMaxWidth(), spacing = 8.dp) {
            Box(Modifier.fillMaxWidth().height(120.dp).background(Color(0xFF6650A4)))
            Text("I'm below the image")
        }
    }
}

@Composable
fun StackBelow(modifier: Modifier = Modifier, spacing: Dp = 8.dp, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { measurable ->
            Log.d("StackBelow", "measure child")
            measurable.measure(loose)
        }
        val spacingPx = spacing.roundToPx()
        val width = placeables.maxOfOrNull { it.width } ?: 0
        val height = placeables.sumOf { it.height } + spacingPx * (placeables.size - 1).coerceAtLeast(0)
        layout(constraints.constrainWidth(width), constraints.constrainHeight(height)) {
            Log.d("StackBelow", "place children")
            var y = 0
            placeables.forEach { placeable ->
                placeable.place(0, y)
                y += placeable.height + spacingPx
            }
        }
    }
}
