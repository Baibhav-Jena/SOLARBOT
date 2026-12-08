package com.example.solarbot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.solarbot.ui.theme.SOLARBOTTheme
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SOLARBOTTheme {
                SolarbotApp()
            }
        }
    }
}

private enum class Screen(val title: String, val symbol: String) {
    Dashboard("Dashboard", "▦"),
    Manual("Manual", "✥"),
    Autonomous("Autonomous", "◎"),
    Sensors("Sensors", "◉"),
    Connectivity("Connectivity", "")
}

private enum class Direction(val label: String, val rotation: Float, val vector: Offset) {
    Forward("Forward", 0f, Offset(0f, -1f)),
    Right("Right", 90f, Offset(1f, 0f)),
    Backward("Backward", 180f, Offset(0f, 1f)),
    Left("Left", 270f, Offset(-1f, 0f))
}

private data class DemoState(
    val autonomous: Boolean = false,
    val stopLatched: Boolean = false
) {
    val mode: String
        get() = when {
            stopLatched -> "Stop latched"
            autonomous -> "Autonomous"
            else -> "Manual"
        }
}

private data class DemoTelemetry(
    val frontCm: Int = 42,
    val secondCm: Int = 24,
    val buzzerActive: Boolean = true,
    val servoCommandDegrees: Int = 90
)

@Composable
private fun SolarbotApp() {
    var screen by remember { mutableStateOf(Screen.Dashboard) }
    var state by remember { mutableStateOf(DemoState()) }
    val telemetry = remember { DemoTelemetry() }
    val tabs = listOf(Screen.Dashboard, Screen.Manual, Screen.Autonomous, Screen.Sensors)
    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.background,
        contentColor = scheme.onBackground,
        bottomBar = {
            NavigationBar(containerColor = scheme.surface) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = screen == tab,
                        onClick = { screen = tab },
                        icon = {
                            Text(
                                tab.symbol,
                                modifier = Modifier.clearAndSetSemantics {},
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        label = { Text(tab.title, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = scheme.primary.copy(alpha = 0.15f),
                            selectedIconColor = scheme.primary,
                            selectedTextColor = scheme.primary
                        )
                    )
                }
            }
        }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            CommandHeader(
                state = state,
                showConnection = screen != Screen.Connectivity,
                onConnection = {
                    screen = if (screen == Screen.Connectivity) {
                        Screen.Dashboard
                    } else {
                        Screen.Connectivity
                    }
                },
                onStop = { state = DemoState(stopLatched = true) },
                onReset = { state = DemoState() }
            )

            key(screen) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (screen) {
                        Screen.Dashboard -> Dashboard(state, telemetry) {
                            screen = Screen.Manual
                        }
                        Screen.Manual -> ManualScreen(state)
                        Screen.Autonomous -> AutonomousScreen(state) { enabled ->
                            if (!state.stopLatched) {
                                state = state.copy(autonomous = enabled)
                            }
                        }
                        Screen.Sensors -> SensorsScreen(telemetry)
                        Screen.Connectivity -> ConnectivityScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandHeader(
    state: DemoState,
    showConnection: Boolean,
    onConnection: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "DEMO MODE",
                color = scheme.primary,
                style = MaterialTheme.typography.labelLarge
            )
            TextButton(onClick = onConnection) {
                Text(if (showConnection) "Connectivity" else "Dashboard")
            }
        }

        if (state.stopLatched) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Reset demo stop")
            }
        } else {
            Button(
                onClick = onStop,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.error,
                    contentColor = scheme.onError
                )
            ) {
                Text("STOP DEMO")
            }
        }
    }
}

@Composable
private fun Dashboard(state: DemoState, telemetry: DemoTelemetry, openManual: () -> Unit) {
    Heading("SOLARBOT")
    Panel {
        Readout("Robot connection", "Disconnected")
        Readout("Demo operating mode", state.mode)
    }

    RobotScanner(active = !state.stopLatched)

    Panel {
        Readout("Front obstacle sensor", "${telemetry.frontCm} cm · simulated")
    }

    OutlinedButton(onClick = openManual, modifier = Modifier.fillMaxWidth()) {
        Text("Open manual controls")
    }
}

@Composable
private fun ManualScreen(state: DemoState) {
    Heading("Manual control")

    val inputs = remember { Direction.entries.associateWith { MutableInteractionSource() } }
    val forward by inputs.getValue(Direction.Forward).collectIsPressedAsState()
    val right by inputs.getValue(Direction.Right).collectIsPressedAsState()
    val backward by inputs.getValue(Direction.Backward).collectIsPressedAsState()
    val left by inputs.getValue(Direction.Left).collectIsPressedAsState()

    val enabled = !state.stopLatched && !state.autonomous
    val held = listOfNotNull(
        Direction.Forward.takeIf { forward },
        Direction.Right.takeIf { right },
        Direction.Backward.takeIf { backward },
        Direction.Left.takeIf { left }
    )
    val activeDirection = if (enabled) held.singleOrNull() else null
    val status = when {
        state.stopLatched -> "Demo stop latched"
        state.autonomous -> "Manual controls paused in autonomous mode"
        held.size > 1 -> "Stopped · conflicting directions"
        activeDirection != null -> "${activeDirection.label} · simulated"
        else -> "Stopped · simulated"
    }

    Panel {
        ManualMotionPreview(activeDirection)
        Readout("Movement", status)

        Text(
            "Hold a direction to move",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.bodyMedium
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DirectionKey(
                Direction.Forward, inputs.getValue(Direction.Forward),
                activeDirection, enabled
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Direction.Left, Direction.Backward, Direction.Right).forEach { direction ->
                    DirectionKey(direction, inputs.getValue(direction), activeDirection, enabled)
                }
            }
        }
    }
}

@Composable
private fun DirectionKey(
    direction: Direction,
    interaction: MutableInteractionSource,
    activeDirection: Direction?,
    enabled: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val active = direction == activeDirection
    val shape = RoundedCornerShape(12.dp)

    val scale by animateFloatAsState(
        if (active) 0.92f else 1f,
        animationSpec = tween(100),
        label = "Key press scale"
    )
    val face by animateColorAsState(
        if (active) scheme.primary else scheme.background,
        animationSpec = tween(120),
        label = "Key face colour"
    )
    val arrow = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        active -> scheme.onPrimary
        else -> scheme.primary
    }

    Button(
        onClick = {},
        enabled = enabled,
        interactionSource = interaction,
        contentPadding = PaddingValues(0.dp),
        shape = shape,
        colors = ButtonDefaults.buttonColors(containerColor = face),
        modifier = Modifier
            .size(66.dp)
            .semantics { contentDescription = direction.label }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(1.dp, scheme.primary.copy(alpha = if (enabled) 0.65f else 0.18f), shape)
    ) {
        Canvas(
            Modifier.size(32.dp).graphicsLayer { rotationZ = direction.rotation }
        ) {
            repeat(2) { row ->
                val y = size.height * (0.20f + row * 0.32f)
                val tip = Offset(size.width * 0.5f, y)
                val edgeY = y + size.height * 0.25f
                val stroke = 2.5.dp.toPx()
                drawLine(
                    arrow, Offset(size.width * 0.18f, edgeY), tip,
                    strokeWidth = stroke, cap = StrokeCap.Round
                )
                drawLine(
                    arrow, tip, Offset(size.width * 0.82f, edgeY),
                    strokeWidth = stroke, cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun ManualMotionPreview(direction: Direction?) {
    val cyan = MaterialTheme.colorScheme.primary
    val vector = direction?.vector ?: Offset.Zero

    val x by animateFloatAsState(vector.x, tween(180), label = "Robot X")
    val y by animateFloatAsState(vector.y, tween(180), label = "Robot Y")
    val intensity by animateFloatAsState(
        if (direction == null) 0f else 1f,
        tween(180),
        label = "Command intensity"
    )

    HudFrame(height = 152) {
        Canvas(Modifier.matchParentSize()) {
            val radius = size.minDimension * 0.40f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyan.copy(alpha = 0.08f + intensity * 0.19f),
                        cyan.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = radius * 1.2f
                ),
                radius = radius * 1.2f
            )

            for (ring in 1..3) {
                drawCircle(
                    color = cyan.copy(alpha = 0.18f + intensity * 0.20f),
                    radius = radius * ring / 3f,
                    style = Stroke(1.dp.toPx())
                )
            }

            val endpoint = center + Offset(x, y) * (radius * 1.12f)
            drawLine(
                cyan.copy(alpha = intensity * 0.24f), center, endpoint,
                strokeWidth = 13.dp.toPx(), cap = StrokeCap.Round
            )
            drawLine(
                cyan.copy(alpha = intensity * 0.9f), center, endpoint,
                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
            )
            drawCircle(cyan.copy(alpha = intensity), 4.dp.toPx(), endpoint)
        }

        RobotImage(
            modifier = Modifier
                .align(Alignment.Center)
                .size(116.dp, 80.dp)
                .graphicsLayer {
                    translationX = x * 11.dp.toPx()
                    translationY = y * 9.dp.toPx()
                }
        )
    }
}

@Composable
private fun AutonomousScreen(state: DemoState, onChange: (Boolean) -> Unit) {
    Heading("Autonomous")
    val running = state.autonomous && !state.stopLatched

    RadarDisplay(running)

    Panel {
        Readout(
            "Demo operation",
            when {
                state.stopLatched -> "Stopped · reset required"
                running -> "Obstacle avoidance enabled · simulated"
                else -> "Standby"
            }
        )

        Button(
            onClick = { onChange(!running) },
            enabled = !state.stopLatched,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (running) "End autonomous demo" else "Start autonomous demo")
        }
    }
}

@Composable
private fun RadarDisplay(running: Boolean) {
    val cyan = MaterialTheme.colorScheme.primary
    val angle = if (running) {
        val transition = rememberInfiniteTransition(label = "Autonomous demo radar")
        val sweep by transition.animateFloat(
            initialValue = -90f,
            targetValue = 270f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "Radar sweep angle"
        )
        sweep
    } else {
        -90f
    }

    HudFrame(height = 234) {
        Canvas(Modifier.matchParentSize()) {
            val radius = size.minDimension * 0.42f
            val grid = cyan.copy(alpha = if (running) 0.28f else 0.12f)

            for (ring in 1..4) {
                drawCircle(grid, radius * ring / 4f, style = Stroke(1.dp.toPx()))
            }
            drawLine(grid, center - Offset(radius, 0f), center + Offset(radius, 0f))
            drawLine(grid, center - Offset(0f, radius), center + Offset(0f, radius))

            if (running) {
                val diameter = radius * 2f
                val topLeft = center - Offset(radius, radius)

                for (band in 0..11) {
                    drawArc(
                        color = cyan.copy(alpha = 0.025f + band * 0.013f),
                        startAngle = angle - 60f + band * 5f,
                        sweepAngle = 5f,
                        useCenter = true,
                        topLeft = topLeft,
                        size = Size(diameter, diameter)
                    )
                }

                val radians = Math.toRadians(angle.toDouble())
                val endpoint = center + Offset(
                    cos(radians).toFloat() * radius,
                    sin(radians).toFloat() * radius
                )
                drawLine(cyan, center, endpoint, 2.dp.toPx(), StrokeCap.Round)
                drawCircle(cyan, 4.dp.toPx(), endpoint)
            }

            drawCircle(cyan.copy(alpha = if (running) 1f else 0.36f), 4.dp.toPx())
        }
    }
}

@Composable
private fun SensorsScreen(telemetry: DemoTelemetry) {
    Heading("Sensors")

    Panel {
        DistanceGauge("Front ultrasonic", telemetry.frontCm)
        DistanceGauge("Second ultrasonic", telemetry.secondCm)
    }

    Panel {
        val scheme = MaterialTheme.colorScheme
        val indicator = if (telemetry.buzzerActive) scheme.tertiary else scheme.secondary

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(Modifier.size(20.dp)) {
                drawCircle(indicator.copy(alpha = 0.20f))
                drawCircle(indicator, radius = size.minDimension * 0.25f)
            }
            Readout(
                "Proximity buzzer",
                if (telemetry.buzzerActive) "Active · simulated" else "Silent · simulated"
            )
        }

        ServoDial(telemetry.servoCommandDegrees)
    }
}

@Composable
private fun DistanceGauge(label: String, cm: Int) {
    val scheme = MaterialTheme.colorScheme
    val gaugeMax = 100
    val colour = if (cm <= 30) scheme.tertiary else scheme.primary
    val fraction by animateFloatAsState(
        (cm.toFloat() / gaugeMax).coerceIn(0f, 1f),
        tween(350),
        label = "$label distance"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Readout(label, "$cm cm · simulated")

        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val lineWidth = 6.dp.toPx()
            val inset = lineWidth / 2f
            val from = Offset(inset, center.y)
            val to = Offset(size.width - inset, center.y)
            val end = Offset(from.x + (to.x - from.x) * fraction, center.y)

            drawLine(
                scheme.onSurface.copy(alpha = 0.16f), from, to,
                lineWidth, StrokeCap.Round
            )
            drawLine(colour, from, end, lineWidth, StrokeCap.Round)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0 cm", style = MaterialTheme.typography.labelSmall)
            Text("$gaugeMax cm", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ServoDial(degrees: Int) {
    val scheme = MaterialTheme.colorScheme
    val angle by animateFloatAsState(
        degrees.coerceIn(0, 180).toFloat(),
        tween(350),
        label = "Commanded servo angle"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Readout("Commanded servo angle", "$degrees° · simulated")

        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            val radius = minOf(size.width * 0.42f, size.height * 0.80f)
            val pivot = Offset(center.x, size.height - 8.dp.toPx())
            val topLeft = pivot - Offset(radius, radius)
            val diameter = radius * 2f
            val arcSize = Size(diameter, diameter)
            val radians = Math.toRadians((180f + angle).toDouble())
            val needle = pivot + Offset(
                cos(radians).toFloat() * radius * 0.82f,
                sin(radians).toFloat() * radius * 0.82f
            )

            drawArc(
                color = scheme.primary.copy(alpha = 0.20f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(2.dp.toPx())
            )
            drawArc(
                color = scheme.primary,
                startAngle = 180f,
                sweepAngle = angle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawLine(
                scheme.primary, pivot, needle,
                strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round
            )
            drawCircle(scheme.primary, 4.dp.toPx(), pivot)
        }
    }
}

@Composable
private fun ConnectivityScreen() {
    Heading("Connectivity")
    Panel {
        Readout("Robot link", "Disconnected")
        Readout("Data source", "Built-in demo")
        Readout("ESP32 Wi-Fi", "Awaiting firmware integration")
    }
}

@Composable
private fun RobotScanner(active: Boolean) {
    val cyan = MaterialTheme.colorScheme.primary
    val scanPosition = if (active) {
        val transition = rememberInfiniteTransition(label = "Dashboard demo scanner")
        val position by transition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.84f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "Dashboard scanner position"
        )
        position
    } else {
        0f
    }

    HudFrame(height = 230) {
        Canvas(Modifier.matchParentSize()) {
            val grid = cyan.copy(alpha = 0.12f)
            for (column in 1..7) {
                val x = size.width * column / 8f
                drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            }
            for (row in 1..5) {
                val y = size.height * row / 6f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
        }

        RobotImage(Modifier.matchParentSize().padding(12.dp))

        if (active) {
            Canvas(Modifier.matchParentSize()) {
                val y = size.height * scanPosition
                val glow = 12.dp.toPx()

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(cyan.copy(alpha = 0f), cyan.copy(alpha = 0.30f)),
                        startY = y - glow,
                        endY = y
                    ),
                    topLeft = Offset(0f, y - glow),
                    size = Size(size.width, glow)
                )
                drawLine(
                    cyan.copy(alpha = 0.8f),
                    Offset(0f, y),
                    Offset(size.width, y),
                    1.dp.toPx()
                )
            }
        }
    }
}

@Composable
private fun RobotImage(modifier: Modifier) {
    Image(
        painter = painterResource(R.drawable.solarbot_robot),
        contentDescription = "SOLARBOT prototype with its raised solar panel",
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun HudFrame(height: Int, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val cyan = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(shape)
            .border(1.dp, cyan.copy(alpha = 0.28f), shape),
        content = content
    )
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)

    Surface(
        modifier = Modifier.fillMaxWidth().border(1.dp, scheme.primary.copy(alpha = 0.16f), shape),
        shape = shape,
        color = scheme.surface,
        contentColor = scheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun Heading(title: String) {
    Text(title, style = MaterialTheme.typography.headlineLarge)
}

@Composable
private fun Readout(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
        )
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun SolarbotPreview() {
    SOLARBOTTheme {
        SolarbotApp()
    }
}