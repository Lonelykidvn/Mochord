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
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.shape.CornerBasedShape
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

/** Filled in by the app: marks the player's background as the thing glass samples. Null = no glass. */
val LocalMochordRecord = staticCompositionLocalOf<((Modifier) -> Modifier)?> { null }

/** Filled in by the app: liquid glass over that background. Null = a plain translucent plate. */
val LocalMochordGlass = staticCompositionLocalOf<(@Composable (Modifier, CornerBasedShape) -> Modifier)?> { null }
private val mochordNames = listOf("BitChord", "Neumorphic", "Arc", "Card")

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
    shuffle: Boolean = false, repeatMode: Int = 0, onShuffle: () -> Unit = {}, onRepeat: () -> Unit = {},
) {
    val frac = if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f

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

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0B0F))) {
        val record = LocalMochordRecord.current
        Box(Modifier.fillMaxSize().then(if (record != null && !preview) record(Modifier) else Modifier)) {
            cover(Modifier.fillMaxSize().blur(90.dp).alpha(0.65f))
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), center = Offset(300f, 200f), radius = 1100f)))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)))))
        }
        Column(
            Modifier.fillMaxSize().then(if (style == 1 || style == 2) Modifier else Modifier.statusBarsPadding()).navigationBarsPadding()
                .padding(start = if (style == 1) 0.dp else 24.dp, end = if (style == 1) 0.dp else 24.dp, bottom = 24.dp, top = if (style == 1 || style == 2) 0.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (style != 1 && style != 2) Spacer(Modifier.height(12.dp))
            when (style) {
                1 -> {
                    var rendered by remember(song.videoId) { mutableStateOf(false) }
                    val isMv = !preview && showsMusicVideo(song)
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                            .graphicsLayer { shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp); clip = true }
                            .background(Color.Black),
                    ) {
                        cover(Modifier.fillMaxSize())
                        if (isMv) MusicVideoSurface(videoId = song.videoId, modifier = Modifier.fillMaxSize(), onRenderedChanged = { rendered = it })
                        Box(Modifier.fillMaxWidth().height(72.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent))))
                    }
                    Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        LyricsView(Modifier.weight(1f).fillMaxWidth().padding(start = 24.dp), lyrics, pos)
                        Text(song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(song.artist, color = Color(0xCCFFFFFF), fontSize = 14.sp, maxLines = 1)
                        WavyBar(frac, pos, duration, playing, onSeek)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            val hot = Color(0xFFFF7A3D)
                            GlassBtn("⇄", 38.dp, !preview, onShuffle, labelColor = if (shuffle) hot else Color.White)
                            GlassBtn(if (repeatMode == 1) "↻¹" else "↻", 38.dp, !preview, onRepeat, labelColor = if (repeatMode != 0) hot else Color.White)
                            GlassBtn("◀◀", 54.dp, !preview, onPrevious)
                            GlassBtn(if (playing) "❚❚" else "▶", 74.dp, !preview, onPlayPause, Color(0xFFFF5A1F).copy(alpha = 0.40f))
                            GlassBtn("▶▶", 54.dp, !preview, onNext)
                            GlassBtn("⋯", 38.dp, !preview, onMenu)
                        }
                    }
                }
                2 -> {
                    var d by remember { mutableStateOf<Float?>(null) }
                    Box(Modifier.fillMaxWidth().aspectRatio(0.88f)) {
                        cover(Modifier.align(Alignment.TopCenter).fillMaxWidth(0.74f).fillMaxHeight(0.86f)
                            .clip(RoundedCornerShape(topStartPercent = 0, topEndPercent = 0, bottomEndPercent = 50, bottomStartPercent = 50)))
                        Canvas(Modifier.matchParentSize().pointerInput(Unit) {
                            val cw = size.width * 0.74f; val cx = size.width / 2f; val cy = size.height * 0.86f - cw / 2f
                            detectDragGestures(onDragEnd = { d?.let(onSeek); d = null }) { ch, _ ->
                                val dx = ch.position.x - cx; val dy = ch.position.y - cy
                                d = if (dy < 0f) (if (dx < 0f) 0f else 1f) else ((PI - atan2(dy, dx)) / PI).toFloat().coerceIn(0f, 1f)
                            }
                        }) {
                            val cw = size.width * 0.74f; val cx = size.width / 2f; val cy = size.height * 0.86f - cw / 2f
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
                3 -> {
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
            }
        }
        if (!preview) MochordRail(style, Modifier.align(Alignment.CenterStart))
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
    val st = rememberPagerState(current - 1) { 3 }
    Column(Modifier.fillMaxSize().background(Color(0xF2000000)).pointerInput(Unit) { detectTapGestures {} }
        .statusBarsPadding().navigationBarsPadding().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Kiểu giao diện", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(mochordNames[st.currentPage + 1], color = Color.LightGray, fontSize = 13.sp)
        HorizontalPager(st, Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 64.dp), pageSpacing = 16.dp) { i ->
            Box(Modifier.fillMaxSize().padding(vertical = 16.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF111111))) {
                BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
                    val sc = minOf(maxWidth.value / 360f, maxHeight.value / 760f)
                    Box(Modifier.requiredSize(360.dp, 760.dp).graphicsLayer { scaleX = sc; scaleY = sc; transformOrigin = TransformOrigin(0.5f, 0f) }) { preview(i + 1) }
                }
                Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures {} })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Đóng", color = Color.White, modifier = Modifier.plate(RoundedCornerShape(50)).clickable(onClick = onClose).padding(horizontal = 32.dp, vertical = 12.dp))
            Text("Đặt", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.background(Color.White, RoundedCornerShape(50)).clickable { onSet(st.currentPage + 1) }.padding(horizontal = 40.dp, vertical = 12.dp))
        }
    }
}

@Composable
private fun GlassBtn(label: String, size: Dp, glassOn: Boolean, onClick: () -> Unit, tint: Color = Color.Unspecified, labelColor: Color = Color.White) {
    val glass = LocalMochordGlass.current
    val base = Modifier.size(size)
    val surface = if (glassOn && glass != null) glass(base, CircleShape) else base.plate(CircleShape)
    Box(surface.then(if (tint != Color.Unspecified) Modifier.background(tint, CircleShape) else Modifier).clip(CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Text(label, color = labelColor, fontSize = (size.value * 0.34f).coerceIn(15f, 24f).sp)
    }
}

@Composable
private fun WavyBar(frac: Float, pos: Long, dur: Long, playing: Boolean, onSeek: (Float) -> Unit) {
    var d by remember { mutableStateOf<Float?>(null) }
    val ph by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "phase",
    )
    Column(Modifier.padding(vertical = 6.dp)) {
        Canvas(
            Modifier.fillMaxWidth().height(40.dp)
                .pointerInput(Unit) { detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) } }
                .pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { d?.let(onSeek); d = null }) { c, _ -> d = (c.position.x / size.width).coerceIn(0f, 1f) } },
        ) {
            val w = size.width; val cy = size.height / 2f; val x = w * (d ?: frac)
            val amp = (if (playing) 7.dp else 2.dp).toPx(); val len = 30.dp.toPx(); val step = 3.dp.toPx()
            val k = (2 * PI).toFloat() / len
            drawLine(Color(0x44FFFFFF), Offset(x, cy), Offset(w, cy), 4.dp.toPx(), StrokeCap.Round)
            val path = Path(); path.moveTo(0f, cy + amp * sin(ph))
            var px = 0f
            while (px < x) { px = (px + step).coerceAtMost(x); path.lineTo(px, cy + amp * sin(px * k + ph)) }
            drawPath(path, Brush.horizontalGradient(listOf(Color(0xFFFF4D12), Color(0xFFF5B93A))),
                style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            val ky = cy + amp * sin(x * k + ph)
            drawCircle(Color.White, 10.dp.toPx(), Offset(x, ky)); drawCircle(Color(0xFFF5B93A), 5.dp.toPx(), Offset(x, ky))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(mochordTime(pos), color = Color(0xCCFFFFFF), fontSize = 12.sp); Text(mochordTime(dur), color = Color(0xCCFFFFFF), fontSize = 12.sp)
        }
    }
}

/** Three players, one tap each, down the left edge (replaces the long-press switcher). */
@Composable
private fun MochordRail(style: Int, modifier: Modifier) {
    Column(modifier.padding(start = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("◉", "◠", "▣").forEachIndexed { i, glyph ->
            val on = style == i + 1
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(if (on) Color.White else Color(0x44FFFFFF)).clickable { mochordStyle = i + 1 },
                Alignment.Center,
            ) { Text(glyph, color = if (on) Color.Black else Color.White, fontSize = 15.sp) }
        }
    }
}
