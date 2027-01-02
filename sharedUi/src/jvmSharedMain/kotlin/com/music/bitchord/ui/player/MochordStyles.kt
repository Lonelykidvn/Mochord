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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.Icon
import com.music.bitchord.ui.icons.BitChordIcons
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
private val mochordNames = listOf("BitChord", "Neumorphic", "Arc", "Vòng tròn")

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
    liked: Boolean = false, onLike: () -> Unit = {},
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

    // Long-press anywhere empty on the player to open the player picker.
    var picking by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B0B0F))
            .pointerInput(preview) { if (!preview) detectTapGestures(onLongPress = { picking = true }) },
    ) {
        val record = LocalMochordRecord.current
        Box(Modifier.fillMaxSize().then(if (record != null && !preview) record(Modifier) else Modifier)) {
            cover(Modifier.fillMaxSize().blur(90.dp).alpha(0.65f))
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), center = Offset(300f, 200f), radius = 1100f)))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)))))
        }
        Column(
            Modifier.fillMaxSize().then(if (style != 0) Modifier else Modifier.statusBarsPadding()).navigationBarsPadding()
                .padding(start = if (style == 2) 24.dp else 0.dp, end = if (style == 2) 24.dp else 0.dp, bottom = if (style == 3) 0.dp else 24.dp, top = if (style != 0) 0.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (style == 0) Spacer(Modifier.height(12.dp))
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
                        LyricsView(Modifier.weight(1f).fillMaxWidth(), lyrics, pos)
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
                3 -> Box(Modifier.fillMaxSize()) {
                    // Full-bleed cover; lyrics sit on top of it, the dial at the bottom.
                    cover(Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.6f), 0.18f to Color.Transparent,
                        0.38f to Color.Black.copy(alpha = 0.15f), 0.68f to Color.Black.copy(alpha = 0.75f), 1f to Color.Black,
                    )))
                    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Column(Modifier.align(Alignment.Center).padding(horizontal = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(song.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artist, color = Color(0xB3FFFFFF), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.align(Alignment.CenterEnd).size(40.dp).clip(CircleShape).clickable(onClick = onMenu), Alignment.Center) {
                            Text("⋯", color = Color.White, fontSize = 22.sp)
                        }
                    }
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                        LyricsView(Modifier.fillMaxWidth().fillMaxHeight(0.34f).padding(horizontal = 24.dp), lyrics, pos, TextAlign.Center)
                        DialControls(frac, pos, duration, playing, shuffle, repeatMode, liked, onSeek, onPlayPause, onNext, onPrevious, onShuffle, onRepeat, onLike)
                    }
                }
            }
        }
        if (picking) {
            PlayerBackHandler(enabled = true) { picking = false }
            MochordStudio(style, onSet = { mochordStyle = it; picking = false }, onClose = { picking = false }) { i ->
                MochordPlayer(
                    song, art, playing, pos, duration, lyrics,
                    onPlayPause, onNext, onPrevious, onSeek, onMenu,
                    style = i, preview = true,
                )
            }
        }
    }
}

private fun Modifier.graphicsLayerRotate(deg: Float) = rotate(deg)

@Composable
private fun LyricsView(modifier: Modifier, lyrics: List<LyricLine>?, pos: Long, align: TextAlign = TextAlign.Start) {
    val ls = lyrics.orEmpty()
    if (ls.isEmpty()) { Box(modifier, Alignment.Center) { Text("Chưa có lời bài hát", color = Color.Gray, fontSize = 14.sp) }; return }
    val cur = ls.indexOfLast { it.timeMs <= pos }.coerceAtLeast(0)
    val st = rememberLazyListState()
    LaunchedEffect(cur) { st.animateScrollToItem(cur, -st.layoutInfo.viewportSize.height / 3) }
    LazyColumn(modifier, st, contentPadding = PaddingValues(vertical = 24.dp)) {
        itemsIndexed(ls) { i, l ->
            Text(l.text, color = if (i == cur) Color.White else Color(0x88FFFFFF), fontSize = if (i == cur) 22.sp else 17.sp,
                fontWeight = FontWeight.Bold, textAlign = align, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp))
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
                BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
                    val sc = minOf(maxWidth.value / 360f, maxHeight.value / 760f)
                    Box(Modifier.requiredSize(360.dp, 760.dp).graphicsLayer { scaleX = sc; scaleY = sc; transformOrigin = TransformOrigin(0.5f, 0f) }) {
                        if (i == 0) Text("BitChord\n(giao diện gốc)", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center))
                        else preview(i)
                    }
                }
                // Tapping a preview selects that player.
                Box(Modifier.matchParentSize().clickable { onSet(i) })
            }
        }
        Row {
            Text("Đóng", color = Color.White, modifier = Modifier.plate(RoundedCornerShape(50)).clickable(onClick = onClose).padding(horizontal = 32.dp, vertical = 12.dp))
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

/** Bottom dial: progress arc, like, time, shuffle/repeat and the big round play button. */
@Composable
private fun DialControls(
    frac: Float, pos: Long, dur: Long, playing: Boolean, shuffle: Boolean, repeatMode: Int, liked: Boolean,
    onSeek: (Float) -> Unit, onPlayPause: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit,
    onShuffle: () -> Unit, onRepeat: () -> Unit, onLike: () -> Unit,
) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val seek by rememberUpdatedState(onSeek)
    val blue = Color(0xFF3D4BFF)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().height(280.dp)) {
        Canvas(Modifier.matchParentSize().pointerInput(Unit) {
            fun at(p: Offset): Float {
                var a = Math.toDegrees(atan2(p.y - 230.dp.toPx(), p.x - size.width / 2f).toDouble()).toFloat()
                if (a < 0f) a += 360f
                return ((a - 210f) / 120f).coerceIn(0f, 1f)
            }
            detectDragGestures(
                onDragStart = { drag = at(it) },
                onDragEnd = { drag?.let { seek(it) }; drag = null },
                onDragCancel = { drag = null },
            ) { change, _ -> drag = at(change.position) }
        }) {
            val c = Offset(size.width / 2f, 230.dp.toPx()); val r = 210.dp.toPx(); val f = drag ?: frac
            drawCircle(Brush.radialGradient(listOf(blue.copy(alpha = 0.55f), blue.copy(alpha = 0.12f), Color.Transparent), c, r * 1.1f), r * 1.1f, c)
            val tl = Offset(c.x - r, c.y - r); val sz = androidx.compose.ui.geometry.Size(2 * r, 2 * r)
            drawArc(Color(0x40FFFFFF), 210f, 120f, false, tl, sz, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            drawArc(Color.White, 210f, 120f * f, false, tl, sz, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            val a = (210f + 120f * f) * PI.toFloat() / 180f
            drawCircle(Color.White, 7.dp.toPx(), Offset(c.x + r * cos(a), c.y + r * sin(a)))
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            DialBtn(36.dp, onLike) {
                Icon(if (liked) BitChordIcons.HeartFilled else BitChordIcons.Heart, "Thích", Modifier.size(20.dp), tint = if (liked) Color(0xFFB9A8FF) else Color.White)
            }
            Text(mochordTime(pos) + " / " + mochordTime(dur), color = Color.White, fontSize = 12.sp)
        }
        DialBtn(44.dp, onShuffle, Modifier.align(Alignment.TopStart).padding(start = 36.dp, top = 96.dp)) {
            Icon(BitChordIcons.Shuffle, "Trộn bài", Modifier.size(20.dp), tint = if (shuffle) Color(0xFF8F9BFF) else Color(0xB3FFFFFF))
        }
        DialBtn(44.dp, onRepeat, Modifier.align(Alignment.TopEnd).padding(end = 36.dp, top = 96.dp)) {
            Icon(BitChordIcons.Repeat, "Lặp lại", Modifier.size(20.dp), tint = if (repeatMode != 0) Color(0xFF8F9BFF) else Color(0xB3FFFFFF))
            if (repeatMode == 1) Text("1", color = Color.White, fontSize = 9.sp)
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            DialBtn(56.dp, onPrevious) { Text("⏮\uFE0E", color = Color.White, fontSize = 22.sp) }
            Box(
                Modifier.size(116.dp).background(Brush.radialGradient(listOf(blue, blue, Color(0xFF0A0F4D))), CircleShape)
                    .clip(CircleShape).clickable(onClick = onPlayPause),
                Alignment.Center,
            ) {
                Box(Modifier.size(70.dp).background(Color.White, CircleShape), Alignment.Center) {
                    Text(if (playing) "❚❚" else "▶", color = Color.Black, fontSize = 22.sp)
                }
            }
            DialBtn(56.dp, onNext) { Text("⏭\uFE0E", color = Color.White, fontSize = 22.sp) }
        }
    }
}

@Composable
private fun DialBtn(size: Dp, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.size(size).clip(CircleShape).clickable(onClick = onClick), Alignment.Center) { content() }
}
