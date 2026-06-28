package com.example.ui.screens.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAIAccent
import com.example.ui.theme.SecondaryProfitGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onAnimationFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Animation states
    val scaleAnim = remember { Animatable(0f) }
    val alphaAnim = remember { Animatable(0f) }
    val quantLineOffset = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Run animations in parallel
        launch {
            scaleAnim.animateTo(
                targetValue = 1.1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            scaleAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(500, easing = EaseInOutQuad)
            )
        }
        
        launch {
            alphaAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(800, easing = EaseInCubic)
            )
        }

        launch {
            quantLineOffset.animateTo(
                targetValue = 1000f,
                animationSpec = infiniteRepeatable(
                    animation = tween(4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        }

        // Wait for 2.8 seconds and then proceed
        delay(2800)
        
        // Outro fade animation
        launch {
            alphaAnim.animateTo(0f, tween(500, easing = EaseOutCubic))
        }
        delay(500)
        onAnimationFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark),
        contentAlignment = Alignment.Center
    ) {
        // Animated mathematical background grid lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val lineSpacing = 60.dp.toPx()
            val offset = quantLineOffset.value

            // Draw horizontal quant grids
            var y = 0f
            while (y < height) {
                val gridY = (y + offset) % height
                drawLine(
                    color = PrimaryBlue.copy(alpha = 0.04f),
                    start = Offset(0f, gridY),
                    end = Offset(width, gridY),
                    strokeWidth = 1.dp.toPx()
                )
                y += lineSpacing
            }

            // Draw vertical quant grids
            var x = 0f
            while (x < width) {
                val gridX = (x + offset) % width
                drawLine(
                    color = PurpleAIAccent.copy(alpha = 0.04f),
                    start = Offset(gridX, 0f),
                    end = Offset(gridX, height),
                    strokeWidth = 1.dp.toPx()
                )
                x += lineSpacing
            }

            // Animated glowing quant trajectory vectors (Simulating algorithmic pricing lines)
            val pathPoints = listOf(
                Offset(width * 0.1f, height * 0.8f),
                Offset(width * 0.3f, height * 0.65f),
                Offset(width * 0.5f, height * 0.72f),
                Offset(width * 0.7f, height * 0.45f),
                Offset(width * 0.9f, height * 0.2f)
            )

            for (i in 0 until pathPoints.size - 1) {
                val start = pathPoints[i]
                val end = pathPoints[i + 1]
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(PrimaryBlue.copy(alpha = 0.15f), SecondaryProfitGreen.copy(alpha = 0.15f))
                    ),
                    start = start,
                    end = end,
                    strokeWidth = 3.dp.toPx()
                )
            }
        }

        // Center Content Container
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value)
        ) {
            // High Tech Quantitative Vector Logo
            Box(
                modifier = Modifier.size(100.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer glowing circle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = PrimaryBlue.copy(alpha = 0.1f),
                        radius = size.minDimension / 2
                    )
                    drawCircle(
                        color = PurpleAIAccent,
                        radius = size.minDimension / 2,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }

                // Innermost active vector indicator
                Text(
                    text = "HAD",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Subtitle Brand name
            Text(
                text = "QUANT SERVICES",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = SecondaryProfitGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 5.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Small technical tracker text
            Text(
                text = "ALGORITHMIC SIGNAL ENGINE V1.0",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = PurpleAIAccent.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
            )
        }
    }
}
