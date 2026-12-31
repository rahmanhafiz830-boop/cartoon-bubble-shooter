
package com.bubbleshooter.cartoon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Bubble(
    val row: Int,
    val col: Int,
    val colorIndex: Int
)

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

@Composable
fun BubbleShooterGame() {

    val colors = listOf(
        Color(0xFFFF477E),
        Color(0xFF35C9FF),
        Color(0xFFFFD43B),
        Color(0xFF62E88B),
        Color(0xFFB47AFF)
    )

    val columns = 8
    val rows = 8

    val bubbles = remember {
        mutableStateListOf<Bubble>().apply {
            val pattern = listOf(
                listOf(0, 0, 1, 1, 2, 2, 3, 3),
                listOf(0, 0, 1, 1, 2, 2, 3, 3),
                listOf(4, 4, 0, 0, 1, 1, 2, 2),
                listOf(4, 4, 0, 0, 1, 1, 2, 2)
            )

            for (r in pattern.indices) {
                for (c in 0 until columns) {
                    add(Bubble(r, c, pattern[r][c]))
                }
            }
        }
    }

    var currentColor by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var shots by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var message by remember {
        mutableStateOf("Tap a column to shoot!")
    }

    fun resetGame() {
        bubbles.clear()

        val pattern = listOf(
            listOf(0, 0, 1, 1, 2, 2, 3, 3),
            listOf(0, 0, 1, 1, 2, 2, 3, 3),
            listOf(4, 4, 0, 0, 1, 1, 2, 2),
            listOf(4, 4, 0, 0, 1, 1, 2, 2)
        )

        for (r in pattern.indices) {
            for (c in 0 until columns) {
                bubbles.add(Bubble(r, c, pattern[r][c]))
            }
        }

        currentColor = 0
        score = 0
        shots = 0
        gameOver = false
        message = "Tap a column to shoot!"
    }

    fun shoot(column: Int) {
        if (gameOver) return

        val row = (0 until rows).firstOrNull { r ->
            bubbles.none { it.row == r && it.col == column }
        }

        if (row == null) {
            message = "Column full! Try another."
            return
        }

        val shotColor = currentColor

        bubbles.add(Bubble(row, column, shotColor))
        shots++

        val connected = mutableSetOf<Pair<Int, Int>>()
        val pending = ArrayDeque<Pair<Int, Int>>()

        pending.add(Pair(row, column))
        connected.add(Pair(row, column))

        while (pending.isNotEmpty()) {
            val point = pending.removeFirst()
            val r = point.first
            val c = point.second

            val neighbors = listOf(
                Pair(r - 1, c),
                Pair(r + 1, c),
                Pair(r, c - 1),
                Pair(r, c + 1)
            )

            for (next in neighbors) {
                val nr = next.first
                val nc = next.second

                if (nr !in 0 until rows || nc !in 0 until columns) {
                    continue
                }

                val neighbor = bubbles.firstOrNull {
                    it.row == nr && it.col == nc
                }

                if (
                    neighbor != null &&
                    neighbor.colorIndex == shotColor &&
                    next !in connected
                ) {
                    connected.add(next)
                    pending.add(next)
                }
            }
        }

        if (connected.size >= 3) {
            bubbles.removeAll { bubble ->
                Pair(bubble.row, bubble.col) in connected
            }

            score += connected.size * 10
            message = "POP! +${connected.size * 10} points!"
        } else {
            message = "Keep matching the colors!"
        }

        currentColor = (currentColor + 1) % colors.size

        if (bubbles.any { it.row >= rows - 1 }) {
            gameOver = true
            message = "GAME OVER! Final Score: $score"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF211052),
                        Color(0xFF49218B),
                        Color(0xFF160D38)
                    )
                )
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "🫧 BUBBLE SHOOTER",
            fontSize = 29.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFFFFE45C)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(
                text = "⭐ SCORE: $score",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )

            Text(
                text = "🎯 SHOTS: $shots",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = message,
            color = Color(0xFFFFE45C),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Color(0xFF160D3A),
                    RoundedCornerShape(22.dp)
                )
                .pointerInput(currentColor, bubbles.size, gameOver) {
                    detectTapGestures { tap ->
                        val radius = size.width / 17f
                        val column = (
                            (tap.x / (radius * 2f))
                                .toInt()
                            ).coerceIn(0, columns - 1)

                        shoot(column)
                    }
                }
        ) {

            val radius = size.width / 17f

            bubbles.forEach { bubble ->

                val center = Offset(
                    x = radius + bubble.col * radius * 2f,
                    y = radius + bubble.row * radius * 2f
                )

                drawCircle(
                    color = colors[bubble.colorIndex],
                    radius = radius * 0.91f,
                    center = center
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = radius * 0.20f,
                    center = Offset(
                        center.x - radius * 0.30f,
                        center.y - radius * 0.30f
                    )
                )
            }

            val cannonCenter = Offset(
                size.width / 2f,
                size.height - radius * 1.5f
            )

            drawCircle(
                color = Color(0xFFFFB52E),
                radius = radius * 1.35f,
                center = cannonCenter
            )

            drawCircle(
                color = colors[currentColor],
                radius = radius,
                center = cannonCenter
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.8f),
                radius = radius * 0.23f,
                center = Offset(
                    cannonCenter.x - radius * 0.3f,
                    cannonCenter.y - radius * 0.3f
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "NEXT BUBBLE",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        colors[currentColor],
                        RoundedCornerShape(50)
                    )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { resetGame() },
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFB52E)
            )
        ) {
            Text(
                text = "🔄 RESTART GAME",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF42165F)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
