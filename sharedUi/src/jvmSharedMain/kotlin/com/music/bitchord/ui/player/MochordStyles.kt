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
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.delay

internal var mochordStyle by mutableIntStateOf(1)
private val mochordNames = listOf("BitChord", "Flagship", "Turntable", "Full vision", "iPod", "Bedside", "Poster", "Timeline", "Neumorphic", "Arc", "Card")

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
    style: Int = mochordStyle, preview: Boolean = false,
) {
    val frac = if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f
    var studio by remember { mutableStateOf(false) }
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

    Box(Modifier.fillMaxSize().background(if (style == 8) Color(0xFF26292D) else Color.Black).pointerInput(preview) { if (!preview) detectTapGestures(onLongPress = { studio = true }) }) {
        if (style in 1..7) cover(Modifier.fillMaxSize().blur(60.dp).alpha(if (style == 3) 1f else 0.4f))
        if (style == 3) cover(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            when (style) {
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
                8 -> {
                    Box(Modifier.fillMaxWidth(0.6f).aspectRatio(1f).clip(CircleShape).border(10.dp, Color(0xFF1A1C1F), CircleShape)) { cover(Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(12.dp))
                    Text(song.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(song.artist, color = Color.Gray, fontSize = 15.sp, maxLines = 1)
                    LyricsView(Modifier.weight(1f).fillMaxWidth(), lyrics, pos)
                    NeoBar(frac, pos, duration, onSeek, listOf(Color(0xFFFF4D12), Color(0xFFF5B93A)), true)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                        RoundBtn("◀◀", 64.dp, Color(0xFF2B2E33), onPrevious)
                        RoundBtn(if (playing) "❚❚" else "▶", 84.dp, Color(0xFFFF4D12), onPlayPause)
                        RoundBtn("▶▶", 64.dp, Color(0xFF2B2E33), onNext)
                    }
                }
                9 -> {
                    var d by remember { mutableStateOf<Float?>(null) }
                    Box(Modifier.fillMaxWidth().aspectRatio(0.95f)) {
                        cover(Modifier.align(Alignment.TopCenter).fillMaxWidth(0.62f).fillMaxHeight(0.86f)
                            .clip(RoundedCornerShape(topStartPercent = 8, topEndPercent = 8, bottomEndPercent = 50, bottomStartPercent = 50)))
                        Canvas(Modifier.matchParentSize().pointerInput(Unit) {
                            val cw = size.width * 0.62f; val cx = size.width / 2f; val cy = size.height * 0.86f - cw / 2f
                            detectDragGestures(onDragEnd = { d?.let(onSeek); d = null }) { ch, _ ->
                                val dx = ch.position.x - cx; val dy = ch.position.y - cy
                                d = if (dy < 0f) (if (dx < 0f) 0f else 1f) else ((PI - atan2(dy, dx)) / PI).toFloat().coerceIn(0f, 1f)
                            }
                        }) {
                            val cw = size.width * 0.62f; val cx = size.width / 2f; val cy = size.height * 0.86f - cw / 2f
                            val r = cw / 2f + 18.dp.toPx(); val f = d ?: frac
                            val tl = Offset(cx - r, cy - r); val sz = androidx.compose.ui.geometry.Size(2 * r, 2 * r)
                            drawArc(Color(0x33FFFFFF), 180f, -180f, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                            drawArc(Color.White, 180f, -180f * f, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                            val th = (PI * (1.0 - f)).toFloat(); val k = Offset(cx + r * cos(th), cy + r * sin(th))
                            drawCircle(Color.Black, 11.dp.toPx(), k); drawCircle(Color.White, 7.dp.toPx(), k)
                        }
                        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(song.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(song.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    Text(mochordTime(pos), color = Color.White, fontSize = 20.sp)
                    LyricsView(Modifier.weight(1f).fillMaxWidth(), lyrics, pos)
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("⇄", color = Color.White, fontSize = 22.sp)
                        Row(Modifier.background(Color(0xFF1E1E1E), RoundedCornerShape(50)).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("◀◀", color = Color.White, modifier = Modifier.clickable(onClick = onPrevious).padding(8.dp))
                            Box(Modifier.size(64.dp).background(Color.White, CircleShape).clickable(onClick = onPlayPause), Alignment.Center) { Text(if (playing) "❚❚" else "▶", color = Color.Black, fontSize = 20.sp) }
                            Text("▶▶", color = Color.White, modifier = Modifier.clickable(onClick = onNext).padding(8.dp))
                        }
                        Text("☰", color = Color.White, fontSize = 22.sp, modifier = Modifier.clickable(onClick = onMenu))
                    }
                }
                10 -> {
                    var big by remember { mutableStateOf(false) }
                    val cardBg = Color(0xFF1C1C1E); val orange = Color(0xFFFF7A3D)
                    if (!big) Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(32.dp))) {
                        cover(Modifier.fillMaxSize())
                        Box(Modifier.align(Alignment.TopEnd).padding(14.dp)) { Btn("⋯", 40.dp, onMenu) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth().background(cardBg, RoundedCornerShape(28.dp)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(song.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(song.artist, color = Color.Gray, fontSize = 14.sp, maxLines = 1)
                        NeoBar(frac, pos, duration, onSeek, listOf(orange, orange), false)
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("⇄", color = Color.White, fontSize = 20.sp)
                            RoundBtn("◀◀", 48.dp, Color(0xFF2C2C2E), onPrevious)
                            Box(Modifier.width(96.dp).height(52.dp).background(Color(0xFF2C2C2E), RoundedCornerShape(50)).clickable(onClick = onPlayPause), Alignment.Center) { Text(if (playing) "❚❚" else "▶", color = Color.White) }
                            RoundBtn("▶▶", 48.dp, Color(0xFF2C2C2E), onNext)
                            Text("↻", color = Color.White, fontSize = 20.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth().then(if (big) Modifier.weight(1f) else Modifier.height(150.dp)).background(cardBg, RoundedCornerShape(28.dp)).padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("Lyrics", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("⤢", color = Color.White, fontSize = 20.sp, modifier = Modifier.clickable { big = !big })
                        }
                        LyricsView(Modifier.weight(1f).fillMaxWidth(), lyrics, pos)
                    }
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
        if (studio && !preview) MochordStudio(style, { mochordStyle = it; studio = false }, { studio = false }) { i ->
            MochordPlayer(song, art, playing, pos, duration, lyrics, {}, {}, {}, {}, {}, style = i, preview = true)
        }
    }
}

private fun Modifier.graphicsLayerRotate(deg: Float) = rotate(deg)

@Composable
private fun LyricsView(modifier: Modifier, lyrics: List<LyricLine>?, pos: Long) {
    val ls = lyrics.orEmpty()
    if (ls.isEmpty()) { Box(modifier, Alignment.Center) { Text("Chưa có lời bài hát", color = Color.Gray, fontSize = 14.sp) }; return }
    val cur = ls.indexOfLast { it.timeMs <= pos }.coerceAtLeast(0)
    val st = rememberLazyListState()
    LaunchedEffect(cur) { st.animateScrollToItem(cur, -st.layoutInfo.viewportSize.height / 3) }
    LazyColumn(modifier, st, contentPadding = PaddingValues(vertical = 24.dp)) {
        itemsIndexed(ls) { i, l ->
            Text(l.text, color = if (i == cur) Color.White else Color(0x88FFFFFF), fontSize = if (i == cur) 22.sp else 17.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 5.dp))
        }
    }
}

@Composable
private fun RoundBtn(label: String, size: Dp, bg: Color, onClick: () -> Unit) {
    Box(Modifier.size(size).shadow(10.dp, CircleShape).background(bg, CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Text(label, color = Color.White, fontSize = 18.sp)
    }
}

@Composable
private fun NeoBar(frac: Float, pos: Long, dur: Long, onSeek: (Float) -> Unit, grad: List<Color>, ring: Boolean) {
    var d by remember { mutableStateOf<Float?>(null) }
    Column(Modifier.padding(vertical = 6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(28.dp)
            .pointerInput(Unit) { detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { d?.let(onSeek); d = null }) { c, _ -> d = (c.position.x / size.width).coerceIn(0f, 1f) } }) {
            val y = size.height / 2; val x = size.width * (d ?: frac)
            drawLine(Color(0xFF16181B), Offset(0f, y), Offset(size.width, y), 6.dp.toPx(), StrokeCap.Round)
            drawLine(Brush.horizontalGradient(grad), Offset(0f, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
            if (ring) drawCircle(Color(0xFF16181B), 11.dp.toPx(), Offset(x, y))
            drawCircle(grad.last(), 6.dp.toPx(), Offset(x, y))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(mochordTime(pos), color = Color.Gray, fontSize = 12.sp); Text(mochordTime(dur), color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MochordStudio(current: Int, onSet: (Int) -> Unit, onClose: () -> Unit, preview: @Composable (Int) -> Unit) {
    val st = rememberPagerState(current) { mochordNames.size }
    Column(Modifier.fillMaxSize().background(Color(0xF2000000)).pointerInput(Unit) { detectTapGestures {} }
        .statusBarsPadding().navigationBarsPadding().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Kiểu giao diện", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(mochordNames[st.currentPage], color = Color.LightGray, fontSize = 13.sp)
        HorizontalPager(st, Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 64.dp), pageSpacing = 16.dp) { i ->
            Box(Modifier.fillMaxSize().padding(vertical = 16.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF111111))) {
                if (i == 0) Text("BitChord\n(giao diện gốc)", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center))
                else BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
                    val sc = minOf(maxWidth.value / 360f, maxHeight.value / 760f)
                    Box(Modifier.requiredSize(360.dp, 760.dp).graphicsLayer { scaleX = sc; scaleY = sc; transformOrigin = TransformOrigin(0.5f, 0f) }) { preview(i) }
                }
                Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures {} })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Đóng", color = Color.White, modifier = Modifier.plate(RoundedCornerShape(50)).clickable(onClick = onClose).padding(horizontal = 32.dp, vertical = 12.dp))
            Text("Đặt", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.background(Color.White, RoundedCornerShape(50)).clickable { onSet(st.currentPage) }.padding(horizontal = 40.dp, vertical = 12.dp))
        }
    }
}
