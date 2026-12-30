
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                BubbleShooterApp()
            }
        }
    }
}

@Composable
fun BubbleShooterApp() {
    var gameStarted by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF26105C),
                        Color(0xFF49209A),
                        Color(0xFF171044)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {

        BubbleBackground()

        if (!gameStarted) {

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp)
            ) {

                Text(
                    text = "🫧",
                    fontSize = 65.sp
                )

                Text(
                    text = "BUBBLE",
                    fontSize = 49.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFE45C)
                )

                Text(
                    text = "SHOOTER",
                    fontSize = 43.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Pop • Match • Have Fun!",
                    color = Color(0xFFE4D8FF),
                    fontSize = 17.sp
                )

                Spacer(modifier = Modifier.height(55.dp))

                Button(
                    onClick = { gameStarted = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFB52E)
                    )
                ) {
                    Text(
                        text = "▶  PLAY GAME",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF54216D)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "⭐  2D CARTOON ADVENTURE  ⭐",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

        } else {

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = "🎯 GAME READY!",
                    fontSize = 32.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Your Bubble Adventure Starts Here!",
                    color = Color.White,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(35.dp))

                Button(
                    onClick = { gameStarted = false }
                ) {
                    Text("BACK TO HOME")
                }
            }
        }
    }
}

@Composable
fun BubbleBackground() {

    Canvas(modifier = Modifier.fillMaxSize()) {

        val bubbles = listOf(
            Triple(Offset(55f, 130f), 28f, Color(0xFFFF5D8F)),
            Triple(Offset(size.width - 65f, 180f), 35f, Color(0xFF45D8FF)),
            Triple(Offset(80f, size.height - 180f), 24f, Color(0xFFFFD447)),
            Triple(Offset(size.width - 75f, size.height - 220f), 30f, Color(0xFF7DFF9A)),
            Triple(Offset(size.width / 2, 100f), 17f, Color(0xFFB88CFF))
        )

        bubbles.forEach { (position, radius, color) ->

            drawCircle(
                color = color,
                radius = radius,
                center = position
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = radius * 0.22f,
                center = Offset(
                    position.x - radius * 0.32f,
                    position.y - radius * 0.32f
                )
            )
        }
    }
}
