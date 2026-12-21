// Player layouts inspired by Mochy Music (GPL-3.0), redrawn for Mochord.
package com.music.bitchord.ui.player

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.delay

internal var mochordStyle by mutableIntStateOf(1)
private val mochordNames = listOf("BitChord", "Flagship", "Turntable", "Full vision", "iPod", "Bedside", "Poster", "Timeline")

private fun Modifier.plate(shape: Shape) = clip(shape)
    .background(Color.White.copy(alpha = 0.04f))
    .border(1.dp, Color.White.copy(alpha = 0.55f), shape)

private fun mochordTime(ms: Long) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

@Composable
internal fun MochordStylePill() {
    Text(
        mochordNames[mochordStyle] + "  ›", color = Color.White, fontSize = 13.sp,
        modifier = Modifier.plate(RoundedCornerShape(50))
            .clickable { mochordStyle = (mochordStyle + 1) % mochordNames.size }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun Btn(label: String, size: Dp = 60.dp, onClick: () -> Unit) {
    Box(Modifier.size(size).plate(CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Text(label, color = Color.White, fontSize = 18.sp)
    }
}

@Composable
internal fun MochordPlayer(
    song: Song, art: String?, playing: Boolean, pos: Long, duration: Long, lyrics: List<LyricLine>?,
    onPlayPause: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit,
    onSeek: (Float) -> Unit, onMenu: () -> Unit,
) {
    val frac = if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        var last = withFrameNanos { it }
        while (playing) {
            val now = withFrameNanos { it }
            angle = (angle + (now - last) / 1e9f * 30f) % 360f
            last = now
        }
    }
    var clock by remember { mutableStateOf(java.util.Calendar.getInstance()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); clock = java.util.Calendar.getInstance() } }

    val cover: @Composable (Modifier) -> Unit = { AsyncImage(art, null, it, contentScale = ContentScale.Crop) }
    val controls: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            Btn("◀◀", onClick = onPrevious)
            Btn(if (playing) "❚❚" else "▶", 76.dp, onPlayPause)
            Btn("▶▶", onClick = onNext)
        }
    }
    val title: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(song.artist, color = Color.LightGray, fontSize = 15.sp, maxLines = 1)
            }
            Btn("⋯", 40.dp, onMenu)
        }
    }
    val bar: @Composable () -> Unit = {
        var drag by remember { mutableStateOf<Float?>(null) }
        Slider(
            value = drag ?: frac, onValueChange = { drag = it },
            onValueChangeFinished = { drag?.let(onSeek); drag = null },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
        )
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(mochordTime(pos), color = Color.LightGray, fontSize = 12.sp)
            Text(mochordTime(duration), color = Color.LightGray, fontSize = 12.sp)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        cover(Modifier.fillMaxSize().blur(60.dp).alpha(if (mochordStyle == 3) 1f else 0.4f))
        if (mochordStyle == 3) cover(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MochordStylePill()
            Spacer(Modifier.height(12.dp))
            when (mochordStyle) {
                1 -> {
                    Spacer(Modifier.weight(1f))
                    cover(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)))
                    Spacer(Modifier.weight(1f))
                    title(); bar(); controls()
                }
                2 -> {
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.fillMaxWidth().aspectRatio(1f), Alignment.Center) {
                        Box(Modifier.fillMaxSize().graphicsLayerRotate(angle).clip(CircleShape).background(Color(0xFF0C0C0C)), Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                for (k in 0..8) drawCircle(Color.White.copy(alpha = 0.08f), size.minDimension / 2 * (0.62f + k * 0.04f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                            }
                            cover(Modifier.fillMaxSize(0.56f).clip(CircleShape))
                            Box(Modifier.size(14.dp).background(Color.LightGray, CircleShape))
                        }
                        Canvas(Modifier.fillMaxSize()) {
                            val pivot = Offset(size.width * 0.93f, size.height * 0.05f)
                            val tip = Offset(size.width * if (playing) 0.76f else 0.95f, size.height * 0.6f)
                            drawLine(Color.LightGray, pivot, tip, 8.dp.toPx(), StrokeCap.Round)
                            drawCircle(Color.Gray, 16.dp.toPx(), pivot)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    title(); bar(); controls()
                }
                3 -> { Spacer(Modifier.weight(1f)); title(); bar(); controls() }
                4 -> {
                    Column(Modifier.fillMaxWidth().background(Color(0xFFEDEDED), RoundedCornerShape(12.dp)).padding(14.dp)) {
                        Row {
                            cover(Modifier.size(110.dp))
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(song.title, color = Color.Black, fontWeight = FontWeight.Bold, maxLines = 2)
                                Text(song.artist, color = Color.DarkGray, maxLines = 1)
                            }
                        }
                        Text(mochordTime(pos) + " / " + mochordTime(duration), color = Color.Black, fontSize = 12.sp)
                        Box(Modifier.fillMaxWidth(frac).height(6.dp).background(Color(0xFF2F7BE5)))
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(270.dp).plate(CircleShape)) {
                        Box(Modifier.align(Alignment.TopCenter).padding(8.dp)) { Btn("≡", onClick = onMenu) }
                        Box(Modifier.align(Alignment.CenterStart).padding(8.dp)) { Btn("◀◀", onClick = onPrevious) }
                        Box(Modifier.align(Alignment.CenterEnd).padding(8.dp)) { Btn("▶▶", onClick = onNext) }
                        Box(Modifier.align(Alignment.Center)) { Btn(if (playing) "❚❚" else "▶", 96.dp, onPlayPause) }
                    }
                    Spacer(Modifier.weight(1f))
                }
                5 -> {
                    title(); controls()
                    Spacer(Modifier.weight(1f))
                    for (n in listOf(java.util.Calendar.HOUR_OF_DAY, java.util.Calendar.MINUTE)) {
                        Text("%02d".format(clock.get(n)), color = Color.White, fontSize = 130.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.weight(1f))
                }
                6 -> {
                    cover(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(20.dp)))
                    Spacer(Modifier.weight(1f))
                    val line = lyrics?.lastOrNull { it.timeMs <= pos }?.text
                    Text(line?.takeIf { it.isNotBlank() } ?: song.title, color = Color.White, fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.weight(1f))
                    title(); controls()
                }
                else -> {
                    title()
                    Box(
                        Modifier.weight(1f).fillMaxWidth().plate(RoundedCornerShape(24.dp))
                            .pointerInput(Unit) { detectTapGestures { onSeek((it.y / size.height).coerceIn(0f, 1f)) } },
                    ) {
                        Box(Modifier.fillMaxWidth().fillMaxHeight(frac).background(Color(0x668FB0AC)))
                        Column(Modifier.padding(20.dp)) {
                            Text(mochordTime(pos), color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Black)
                            Text(mochordTime(duration), color = Color.LightGray, fontSize = 56.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    controls()
                }
            }
        }
    }
}

private fun Modifier.graphicsLayerRotate(deg: Float) = rotate(deg)
