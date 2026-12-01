package com.example.todo

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.sin
import kotlin.random.Random

private val sweetWords = listOf(
    "Hari ini dunia merayakan satu hal sederhana: kamu ada. Terima kasih sudah bertahan dan terus melangkah, sekecil apa pun langkahnya.",
    "Setiap tugas yang kamu selesaikan tahun ini adalah bukti bahwa kamu lebih kuat dari yang kamu kira.",
    "Semoga hari ini kamu merasa dicintai sebesar kebaikan yang selama ini kamu bagikan ke orang lain.",
    "Kamu tidak harus sempurna untuk pantas dirayakan. Hari ini, cukup jadi dirimu sendiri.",
    "Satu tahun lagi, satu bab baru. Tulislah dengan tenang. Pelan-pelan juga tidak apa-apa."
)

private val prayers = listOf(
    "Semoga Tuhan melimpahkan kesehatan, umur yang berkah, dan hati yang selalu tenang untukmu. Amin.",
    "Semoga setiap harapan yang kamu simpan satu per satu dikabulkan pada waktu terbaiknya. Amin.",
    "Semoga rezekimu lapang, langkahmu dimudahkan, dan orang-orang baik selalu ada di sekitarmu. Amin.",
    "Semoga di usia yang baru ini kamu diberi kekuatan untuk hal yang berat dan rasa syukur untuk hal yang sederhana. Amin.",
    "Semoga semua lelahmu menjadi pahala, dan semua doamu dijawab dengan cara yang paling indah. Amin."
)

@Composable
fun BirthdayCelebration(
    name: String,
    age: Int?,
    wish: String?,
    onClose: () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val bgTop = if (dark) Color(0xFF2A1F2D) else Color(0xFFFFF3E3)
    val bgBottom = if (dark) Color(0xFF14101A) else Color(0xFFFFD9CF)
    val ink = if (dark) Color(0xFFF6EDE6) else Color(0xFF3B2A25)
    val card = if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)
    val sweet = remember { sweetWords.random() }
    val prayer = remember { prayers.random() }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
        ) {
            Confetti(Modifier.fillMaxSize())
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(16.dp))
                Text("\uD83C\uDF82", fontSize = 64.sp)
                Spacer(Modifier.height(12.dp))
                Text("Selamat ulang tahun", fontSize = 18.sp, color = ink.copy(alpha = 0.75f))
                Text(
                    if (name.isBlank()) "Sahabat" else name,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = ink
                )
                if (age != null && age > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text("yang ke-$age", fontSize = 16.sp, color = ink.copy(alpha = 0.75f))
                }
                Spacer(Modifier.height(24.dp))
                MessageCard("Untukmu", sweet, ink, card)
                Spacer(Modifier.height(14.dp))
                MessageCard(
                    title = "Doa untukmu",
                    text = prayer,
                    ink = ink,
                    container = card,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 17.sp,
                    lineHeight = 26.sp
                )
                if (wish != null) {
                    Spacer(Modifier.height(14.dp))
                    MessageCard(
                        title = "Harapan yang kamu tempel di dinding",
                        text = wish,
                        ink = ink,
                        container = card,
                        fontFamily = FontFamily.Cursive,
                        fontSize = 24.sp,
                        lineHeight = 30.sp
                    )
                }
                Spacer(Modifier.height(28.dp))
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Amin, terima kasih", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MessageCard(
    title: String,
    text: String,
    ink: Color,
    container: Color,
    fontFamily: FontFamily? = null,
    fontStyle: FontStyle = FontStyle.Normal,
    fontSize: TextUnit = 16.sp,
    lineHeight: TextUnit = 24.sp
) {
    Surface(
        color = container,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text,
                fontFamily = fontFamily,
                fontStyle = fontStyle,
                fontSize = fontSize,
                lineHeight = lineHeight,
                color = ink
            )
        }
    }
}

private class Piece(
    val x: Float,
    val cycles: Int,
    val phase: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
    val sway: Float
)

@Composable
private fun Confetti(modifier: Modifier = Modifier) {
    val pieces = remember {
        val palette = listOf(
            Color(0xFFFF6B6B), Color(0xFFFFC145), Color(0xFF4ECDC4),
            Color(0xFF6C8EF5), Color(0xFFB67CE8), Color(0xFFFF9FB2)
        )
        List(70) {
            Piece(
                x = Random.nextFloat(),
                cycles = 1 + Random.nextInt(3),
                phase = Random.nextFloat(),
                size = 6f + Random.nextFloat() * 8f,
                color = palette.random(),
                spin = 180f + Random.nextFloat() * 360f,
                sway = 6f + Random.nextFloat() * 14f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "confetti")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "t"
    )

    Canvas(modifier = modifier) {
        val twoPi = 6.2832f
        pieces.forEach { p ->
            val progress = (t * p.cycles + p.phase) % 1f
            val y = progress * (size.height + 40.dp.toPx()) - 20.dp.toPx()
            val x = p.x * size.width +
                sin(progress * twoPi * 2f + p.phase * twoPi) * p.sway.dp.toPx()
            val s = p.size.dp.toPx()
            rotate(degrees = progress * p.spin, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color,
                    topLeft = Offset(x - s / 2, y - s / 2),
                    size = Size(s, s * 0.6f)
                )
            }
        }
    }
}
