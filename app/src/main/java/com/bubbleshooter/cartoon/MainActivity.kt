
package com.bubbleshooter.cartoon

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                BubbleShooterGame()
            }
        }
    }
}

private val bubbleColors = listOf(
    Color(0xFFFF5252),
    Color(0xFF40C4FF),
    Color(0xFFFFD740),
    Color(0xFF69F0AE),
    Color(0xFFE040FB),
    Color(0xFFFF9100)
)

private const val COLS = 8
private const val ROWS = 9

private fun createBoard(level: Int): List<List<Int>> {
    val filledRows = (3 + (level - 1) / 2).coerceAtMost(7)
    val colorCount = (3 + (level - 1) / 2).coerceAtMost(6)

    return List(ROWS) { row ->
        List(COLS) { col ->
            if (row < filledRows) {
                (row + col / 2 + level - 1) % colorCount
            } else {
                -1
            }
        }
    }
}

private fun findGroup(
    board: List<List<Int>>,
    startRow: Int,
    startCol: Int,
    color: Int
): List<Pair<Int, Int>> {

    val found = mutableSetOf<Pair<Int, Int>>()
    val queue = ArrayDeque<Pair<Int, Int>>()
    queue.add(startRow to startCol)

    val directions = listOf(
        0 to 1, 0 to -1, 1 to 0, -1 to 0
    )

    while (queue.isNotEmpty()) {
        val (r, c) = queue.removeFirst()

        if (r !in 0 until ROWS || c !in 0 until COLS) continue
        if (board[r][c] != color || (r to c) in found) continue

        found.add(r to c)

        directions.forEach { (dr, dc) ->
            queue.add((r + dr) to (c + dc))
        }
    }

    return found.toList()
}

@Composable
fun BubbleShooterGame() {

    val sound = remember {
        ToneGenerator(AudioManager.STREAM_MUSIC, 70)
    }

    DisposableEffect(Unit) {
        onDispose { sound.release() }
    }

    var level by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var shots by remember { mutableIntStateOf(0) }

    var board by remember { mutableStateOf(createBoard(1)) }
    var currentColor by remember { mutableIntStateOf(0) }

    var gameOver by remember { mutableStateOf(false) }
    var levelComplete by remember { mutableStateOf(false) }
    var aiming by remember { mutableStateOf(false) }
    var aimPoint by remember { mutableStateOf(Offset.Zero) }

    var popCenter by remember { mutableStateOf(Offset.Zero) }
    var popEvent by remember { mutableIntStateOf(0) }

    val popAnimation = remember { Animatable(0f) }

    LaunchedEffect(popEvent) {
        if (popEvent > 0) {
            popAnimation.snapTo(0f)
            popAnimation.animateTo(
                1f,
                animationSpec = tween(
                    durationMillis = 450,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "launcher")

    val launcherPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "launcherPulse"
    )

    fun restartLevel() {
        board = createBoard(level)
        shots = 0
        currentColor = (level - 1) % bubbleColors.size
        gameOver = false
        levelComplete = false
        aiming = false
    }

    fun nextLevel() {
        level++
        restartLevel()
    }

    LaunchedEffect(levelComplete) {
        if (levelComplete) {
            delay(1500)
            nextLevel()
        }
    }

    fun shoot(column: Int) {
        if (gameOver || levelComplete) return

        val col = column.coerceIn(0, COLS - 1)

        val row = (0 until ROWS).firstOrNull {
            board[it][col] == -1
        }

        if (row == null) {
            gameOver = true
            sound.startTone(ToneGenerator.TONE_PROP_NACK, 400)
            return
        }

        sound.startTone(ToneGenerator.TONE_PROP_BEEP, 80)

        val updated = board.map { it.toMutableList() }.toMutableList()
        updated[row][col] = currentColor

        val group = findGroup(updated, row, col, currentColor)

        if (group.size >= 3) {
            group.forEach { (r, c) ->
                updated[r][c] = -1
            }

            score += group.size * 10
            sound.startTone(ToneGenerator.TONE_PROP_ACK, 180)

            popCenter = Offset(
                (col + 0.5f) / COLS,
                (row + 0.5f) / (ROWS + 2)
            )
            popEvent++
        }

        board = updated.map { it.toList() }
        shots++
        highScore = maxOf(highScore, score)

        val noBubblesLeft = board.all { line ->
            line.all { it == -1 }
        }

        if (noBubblesLeft) {
            levelComplete = true
            aiming = false
            sound.startTone(
                ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,
                500
            )
        } else if (board.last().any { it != -1 }) {
            gameOver = true
            sound.startTone(ToneGenerator.TONE_PROP_NACK, 400)
        }

        currentColor = (currentColor + 1) % bubbleColors.size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF07143D),
                        Color(0xFF142B70),
                        Color(0xFF30145C)
                    )
                )
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // LOGO
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF263DAD),
                            Color(0xFF673AB7),
                            Color(0xFF263DAD)
                        )
                    ),
                    RoundedCornerShape(22.dp)
                )
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "🫧 BUBBLE 🫧",
                    color = Color(0xFFFFD740),
                    fontSize = 29.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "SHOOTER",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // SCORE PANEL
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Color(0xFF263DAD).copy(alpha = 0.8f),
                    RoundedCornerShape(16.dp)
                )
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            GameInfo("LEVEL", "$level")
            GameInfo("SCORE", "$score")
            GameInfo("BEST", "$highScore")
        }

        Spacer(Modifier.height(10.dp))

        Text(
            "CLEAR ALL BUBBLES!",
            color = Color(0xFFFFD740),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(8.dp))

        // PLAYING AREA
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF102D75),
                            Color(0xFF10194C)
                        )
                    ),
                    RoundedCornerShape(20.dp)
                )
                .padding(8.dp)
        ) {

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(
                        board,
                        currentColor,
                        gameOver,
                        levelComplete
                    ) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false
                            )

                            aimPoint = down.position
                            aiming = true

                            var released = false

                            while (!released) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull()

                                if (change != null) {
                                    aimPoint = change.position
                                    released = !change.pressed
                                } else {
                                    released = true
                                }
                            }

                            if (!gameOver && !levelComplete) {
                                val column = (
                                    aimPoint.x /
                                        (size.width.toFloat() / COLS)
                                    ).toInt()

                                shoot(column)
                            }

                            aiming = false
                        }
                    }
            ) {

                val cellWidth = size.width / COLS
                val cellHeight = size.height / (ROWS + 2)
                val radius = minOf(cellWidth, cellHeight) * 0.48f

                // BOARD BUBBLES WITH GLOSSY EFFECT
                for (r in 0 until ROWS) {
                    for (c in 0 until COLS) {
                        val colorIndex = board[r][c]

                        if (colorIndex >= 0) {
                            val center = Offset(
                                c * cellWidth + cellWidth / 2,
                                r * cellHeight + cellHeight / 2
                            )

                            drawCircle(
                                color = Color.Black.copy(alpha = 0.2f),
                                radius = radius * 1.02f,
                                center = Offset(
                                    center.x,
                                    center.y + radius * 0.08f
                                )
                            )

                            drawCircle(
                                color = bubbleColors[colorIndex],
                                radius = radius,
                                center = center
                            )

                            drawCircle(
                                color = Color.White.copy(alpha = 0.48f),
                                radius = radius * 0.24f,
                                center = Offset(
                                    center.x - radius * 0.3f,
                                    center.y - radius * 0.3f
                                )
                            )

                            drawCircle(
                                color = Color.White.copy(alpha = 0.14f),
                                radius = radius * 0.78f,
                                center = center,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 2f
                                )
                            )
                        }
                    }
                }

                // BUBBLE POP GLOW RING
                if (popEvent > 0) {
                    val center = Offset(
                        popCenter.x * size.width,
                        popCenter.y * size.height
                    )

                    drawCircle(
                        color = Color.White.copy(
                            alpha = (1f - popAnimation.value) * 0.8f
                        ),
                        radius = radius * (0.5f + popAnimation.value * 2.5f),
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 4f * (1f - popAnimation.value) + 1f
                        )
                    )
                }

                // SHOOTER
                val shooter = Offset(
                    size.width / 2,
                    size.height - cellHeight * 0.8f
                )

                // AIM LINE
                if (aiming && !gameOver && !levelComplete) {
                    val aim = Offset(
                        aimPoint.x.coerceIn(0f, size.width),
                        aimPoint.y.coerceIn(0f, shooter.y - 20f)
                    )

                    val dx = aim.x - shooter.x
                    val dy = aim.y - shooter.y

                    val length = sqrt(
                        dx * dx + dy * dy
                    ).coerceAtLeast(1f)

                    val endPoint = Offset(
                        shooter.x + dx / length * size.height * 0.55f,
                        shooter.y + dy / length * size.height * 0.55f
                    )

                    drawLine(
                        color = Color.White,
                        start = shooter,
                        end = endPoint,
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }

                // LAUNCHER BASE
                drawCircle(
                    color = Color(0xFF90CAF9),
                    radius = radius * 1.65f * launcherPulse,
                    center = shooter
                )

                drawCircle(
                    color = Color(0xFF263DAD),
                    radius = radius * 1.4f * launcherPulse,
                    center = shooter
                )

                drawCircle(
                    color = bubbleColors[currentColor],
                    radius = radius * 1.12f,
                    center = shooter
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = radius * 0.3f,
                    center = Offset(
                        shooter.x - radius * 0.3f,
                        shooter.y - radius * 0.3f
                    )
                )
            }

            if (levelComplete) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(
                                Color(0xFF263DAD),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(22.dp)
                    ) {
                        Text(
                            "🏆 LEVEL $level COMPLETE!",
                            color = Color(0xFFFFD740),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Next Level Starting...",
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            if (gameOver) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(
                                Color(0xFF263DAD),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(22.dp)
                    ) {
                        Text(
                            "GAME OVER!",
                            color = Color(0xFFFF5252),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Try Again!",
                            color = Color.White,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            "TOUCH • DRAG TO AIM • RELEASE TO SHOOT",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = { restartLevel() },
            enabled = gameOver,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFF9800)
            )
        ) {
            Text(
                "RETRY LEVEL",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun GameInfo(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            color = Color(0xFFB3D5FF),
            fontSize = 12.sp
        )
        Text(
            value,
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
