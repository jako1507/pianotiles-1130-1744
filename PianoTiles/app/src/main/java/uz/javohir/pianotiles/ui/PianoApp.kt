package uz.javohir.pianotiles.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.javohir.pianotiles.ads.AdManager
import uz.javohir.pianotiles.data.AppState
import uz.javohir.pianotiles.game.GameEngine
import uz.javohir.pianotiles.game.Phase
import uz.javohir.pianotiles.game.Songs

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun PianoApp(engine: GameEngine, state: AppState, ads: AdManager) {
    val context = LocalContext.current
    val phase = engine.phase

    BackHandler(enabled = phase != Phase.Menu) {
        engine.toMenu()
    }

    LaunchedEffect(phase) {
        if (phase == Phase.Playing) {
            var last = withFrameNanosCompat()
            while (true) {
                val now = withFrameNanosCompat()
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                engine.update(dt)
            }
        }
    }

    val startGame: () -> Unit = {
        engine.song = Songs.all[state.songIndex]
        val activity = context.findActivity()
        if (activity != null && state.consumeAdSlot()) {
            ads.show(activity) { engine.start() }
        } else {
            engine.start()
        }
    }

    val shareScore: () -> Unit = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "I scored ${state.lastScore} in Piano Tiles! Can you beat me?"
            )
        }
        context.startActivity(Intent.createChooser(intent, "Share your score"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Palette.BgTop, Palette.BgBottom)))
    ) {
        GameCanvas(engine)
        when (phase) {
            Phase.Menu -> MenuOverlay(state = state, onPlay = startGame)
            Phase.Playing -> Hud(engine = engine, best = state.best)
            Phase.Over -> GameOverOverlay(
                state = state,
                onReplay = startGame,
                onHome = { engine.toMenu() },
                onShare = shareScore
            )
        }
    }
}

private suspend fun withFrameNanosCompat(): Long {
    return androidx.compose.runtime.withFrameNanos { it }
}

@Composable
private fun GameCanvas(engine: GameEngine) {
    val measurer = rememberTextMeasurer()

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                engine.width = size.width.toFloat()
                engine.height = size.height.toFloat()
            }
            .pointerInput(engine) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            if (change.changedToDown()) {
                                change.consume()
                                engine.tapAt(change.position.x)
                            }
                        }
                    }
                }
            }
    ) {
        if (engine.frame == Long.MIN_VALUE) return@Canvas

        val w = size.width
        val h = size.height
        val laneW = w / GameEngine.LANES
        val th = h / GameEngine.ROWS
        val pad = 4.dp.toPx()
        val radius = CornerRadius(14.dp.toPx(), 14.dp.toPx())

        // Lane flash when a tile is hit
        for (i in 0 until GameEngine.LANES) {
            val f = engine.laneFlash[i]
            if (f > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Palette.Accent.copy(alpha = 0.30f * f)),
                        startY = 0f,
                        endY = h
                    ),
                    topLeft = Offset(i * laneW, 0f),
                    size = Size(laneW, h)
                )
            }
        }

        // Wrong lane highlight
        if (engine.wrongLane >= 0) {
            drawRect(
                color = Palette.Danger.copy(alpha = 0.18f),
                topLeft = Offset(engine.wrongLane * laneW, 0f),
                size = Size(laneW, h)
            )
        }

        // Lane dividers
        for (i in 1 until GameEngine.LANES) {
            drawLine(
                color = Color(0x22FFFFFF),
                start = Offset(i * laneW, 0f),
                end = Offset(i * laneW, h),
                strokeWidth = 2f
            )
        }

        // Decorative tiles on the menu
        if (engine.phase == Phase.Menu) {
            val pattern = intArrayOf(1, 3, 0, 2, 3)
            for (i in pattern.indices) {
                val y = i * th - th * 0.4f
                drawTile(
                    x = pattern[i] * laneW + pad,
                    y = y + pad,
                    w = laneW - pad * 2,
                    h = th - pad * 2,
                    top = Palette.Accent.copy(alpha = 0.16f),
                    bottom = Palette.Indigo.copy(alpha = 0.10f),
                    radius = radius,
                    glow = null
                )
            }
        }

        // Game tiles
        var firstUnhitDrawn = false
        for (i in engine.tiles.indices) {
            val tile = engine.tiles[i]
            if (tile.y >= h || tile.y + th <= 0f) continue
            val x = tile.lane * laneW + pad
            val y = tile.y + pad
            val tw = laneW - pad * 2
            val tH = th - pad * 2
            when {
                tile === engine.missedTile -> drawTile(
                    x, y, tw, tH,
                    Color(0xFFFCA5A5), Palette.Danger, radius,
                    Palette.Danger.copy(alpha = 0.25f)
                )
                tile.hit -> drawTile(
                    x, y, tw, tH,
                    Color(0x331E293B), Color(0x22334155), radius, null
                )
                else -> {
                    drawTile(
                        x, y, tw, tH,
                        Palette.Accent, Palette.Indigo, radius,
                        Palette.Accent.copy(alpha = 0.18f)
                    )
                    if (!firstUnhitDrawn && engine.score == 0 && engine.phase == Phase.Playing) {
                        val layout = measurer.measure(
                            text = "TAP",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 4.sp
                            )
                        )
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(
                                x + (tw - layout.size.width) / 2f,
                                y + (tH - layout.size.height) / 2f
                            )
                        )
                    }
                    firstUnhitDrawn = true
                }
            }
        }
    }
}

private fun DrawScope.drawTile(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    top: Color,
    bottom: Color,
    radius: CornerRadius,
    glow: Color?
) {
    if (glow != null) {
        drawRoundRect(
            color = glow,
            topLeft = Offset(x - 6f, y - 6f),
            size = Size(w + 12f, h + 12f),
            cornerRadius = CornerRadius(radius.x + 6f, radius.y + 6f)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(top, bottom),
            startY = y,
            endY = y + h
        ),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = radius
    )
}

@Composable
private fun Hud(engine: GameEngine, best: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 28.dp, start = 20.dp, end = 20.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = engine.score.toString(),
                color = Color.White,
                fontSize = 72.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "LEVEL ${engine.level}",
                color = Palette.TextSecondary,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = Palette.Gold,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = maxOf(best, engine.score).toString(),
                color = Palette.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MenuOverlay(state: AppState, onPlay: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        GlassIconButton(
            icon = if (state.soundOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
            description = "Sound",
            onClick = { state.toggleSound() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(20.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(listOf(Palette.Accent, Palette.Violet))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(60.dp)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Piano Tiles",
                color = Palette.TextPrimary,
                fontSize = 40.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap the tiles. Play the melody.",
                color = Palette.TextSecondary,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(32.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Songs.all.forEachIndexed { index, song ->
                    SongChip(
                        label = song.name,
                        selected = index == state.songIndex,
                        onClick = { state.selectSong(index) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            StatCard(
                label = "BEST SCORE",
                value = state.best.toString(),
                icon = Icons.Rounded.EmojiEvents,
                tint = Palette.Gold
            )
            Spacer(modifier = Modifier.height(36.dp))
            GradientButton(
                text = "PLAY",
                icon = Icons.Rounded.PlayArrow,
                onClick = onPlay
            )
        }
    }
}

@Composable
private fun GameOverOverlay(
    state: AppState,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    onShare: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC050816))
    ) {
        val shape = RoundedCornerShape(32.dp)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
                .clip(shape)
                .background(Palette.Surface)
                .border(1.dp, Color(0x33FFFFFF), shape)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "GAME OVER",
                color = Palette.Danger,
                fontSize = 14.sp,
                letterSpacing = 4.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = state.lastScore.toString(),
                color = Color.White,
                fontSize = 84.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "SCORE",
                color = Palette.TextSecondary,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (state.newRecord) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Palette.Gold.copy(alpha = 0.18f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Palette.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NEW RECORD!",
                        color = Palette.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            StatCard(
                label = "BEST",
                value = state.best.toString(),
                icon = Icons.Rounded.EmojiEvents,
                tint = Palette.Gold
            )
            Spacer(modifier = Modifier.height(24.dp))
            GradientButton(
                text = "PLAY AGAIN",
                icon = Icons.Rounded.Refresh,
                onClick = onReplay
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GlassIconButton(
                    icon = Icons.Rounded.Share,
                    description = "Share",
                    onClick = onShare
                )
                GlassIconButton(
                    icon = Icons.Rounded.Home,
                    description = "Menu",
                    onClick = onHome
                )
            }
        }
    }
}
