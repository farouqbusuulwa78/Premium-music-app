package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DbPlaylist
import com.example.data.DbSong
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

// Theme helper classes and palette configurations
object PremiumThemes {
    data class ThemePalette(
        val bgStart: Color,
        val bgEnd: Color,
        val surfaceColor: Color,
        val primaryColor: Color,
        val accentColor: Color,
        val label: String
    )

    val ElegantDark = ThemePalette(
        bgStart = Color(0xFF1C1B1F),
        bgEnd = Color(0xFF121114),
        surfaceColor = Color(0xFF2B2930),
        primaryColor = Color(0xFFE6E1E5),
        accentColor = Color(0xFFD0BCFF),
        label = "Elegant Dark"
    )

    val OnyxMidnight = ThemePalette(
        bgStart = Color(0xFF0F1215),
        bgEnd = Color(0xFF1B2026),
        surfaceColor = Color(0xFF232B35),
        primaryColor = Color(0xFFE5E9F0),
        accentColor = Color(0xFF88C0D0),
        label = "Onyx Midnight"
    )

    val NeonCyberpunk = ThemePalette(
        bgStart = Color(0xFF0B0014),
        bgEnd = Color(0xFF1E002B),
        surfaceColor = Color(0xFF330046),
        primaryColor = Color(0xFFFF007F),
        accentColor = Color(0xFF00F5FF),
        label = "Neon Cyberpunk"
    )

    val NordicForest = ThemePalette(
        bgStart = Color(0xFF151D1A),
        bgEnd = Color(0xFF26332E),
        surfaceColor = Color(0xFF2E4039),
        primaryColor = Color(0xFFD8DEE9),
        accentColor = Color(0xFF8FBCBB),
        label = "Nordic Forest"
    )

    val SunsetBoulevard = ThemePalette(
        bgStart = Color(0xFF1E0D13),
        bgEnd = Color(0xFF321E19),
        surfaceColor = Color(0xFF452B24),
        primaryColor = Color(0xFFFFA07A),
        accentColor = Color(0xFFFF4500),
        label = "Sunset Boulevard"
    )

    fun getThemePalette(name: String): ThemePalette {
        return when (name) {
            "ELEGANT" -> ElegantDark
            "ONYX" -> OnyxMidnight
            "CYBER" -> NeonCyberpunk
            "FOREST" -> NordicForest
            "SUNSET" -> SunsetBoulevard
            else -> ElegantDark
        }
    }
}

@Composable
fun PremiumMusicApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val offlineError by viewModel.offlinePlayError.collectAsStateWithLifecycle()
    LaunchedEffect(offlineError) {
        offlineError?.let { msg ->
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearOfflinePlayError()
        }
    }

    var activeTab by remember { mutableStateOf("player") }

    val activeThemeName by viewModel.activeTheme.collectAsStateWithLifecycle()
    val palette = PremiumThemes.getThemePalette(activeThemeName)

    val animatedBgStart by animateColorAsState(palette.bgStart, animationSpec = tween(600), label = "bgStart")
    val animatedBgEnd by animateColorAsState(palette.bgEnd, animationSpec = tween(600), label = "bgEnd")

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("premium_music_app_scaffold"),
        bottomBar = {
            PremiumBottomNavigation(
                activeTab = activeTab,
                onTabSelected = { activeTab = it },
                palette = palette
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(animatedBgStart, animatedBgEnd)
                    )
                )
                .padding(innerPadding)
        ) {
            when (activeTab) {
                "player" -> PlayerTab(viewModel = viewModel, palette = palette)
                "library" -> LibraryTab(viewModel = viewModel, palette = palette)
                "fx" -> FxEqualizerTab(viewModel = viewModel, palette = palette)
                "studio" -> CreatorStudioTab(viewModel = viewModel, palette = palette)
            }
        }
    }
}

@Composable
fun PremiumBottomNavigation(
    activeTab: String,
    onTabSelected: (String) -> Unit,
    palette: PremiumThemes.ThemePalette
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        color = palette.surfaceColor.copy(alpha = 0.95f),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple("player", "Player", Icons.Default.MusicNote),
                Triple("library", "Library", Icons.Default.LibraryMusic),
                Triple("fx", "Equalizer", Icons.Default.GraphicEq),
                Triple("studio", "Studio", Icons.Default.LogoDev)
            )

            tabs.forEach { (tabId, label, icon) ->
                val isSelected = activeTab == tabId
                val tintColor by animateColorAsState(
                    targetValue = if (isSelected) palette.accentColor else palette.primaryColor.copy(alpha = 0.5f),
                    animationSpec = tween(250),
                    label = "tintColor"
                )

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTabSelected(tabId) }
                        .padding(vertical = 8.dp, horizontal = 16.dp)
                        .testTag("nav_tab_$tabId"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(26.dp),
                        tint = tintColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        color = tintColor,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }
        }
    }
}

// ======================== PLAYER TAB ========================

@Composable
fun PlayerTab(viewModel: MainViewModel, palette: PremiumThemes.ThemePalette) {
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val currentPosSec by viewModel.currentPositionSec.collectAsStateWithLifecycle()
    val currentLyricLine by viewModel.currentLyricLine.collectAsStateWithLifecycle()
    val amplitudes by viewModel.visualizerAmplitudes.collectAsStateWithLifecycle()
    val sleepTimerMin by viewModel.sleepMinutesLeft.collectAsStateWithLifecycle()
    val activeThemeName by viewModel.activeTheme.collectAsStateWithLifecycle()

    var showThemeMenu by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Premium Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showThemeMenu = true },
                modifier = Modifier.testTag("btn_themes")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = "Themes",
                    tint = palette.primaryColor
                )
            }

            Text(
                text = "NOW SYNTHESIZING",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryColor.copy(alpha = 0.6f),
                    letterSpacing = 2.sp
                )
            )

            Box {
                IconButton(
                    onClick = { showSleepMenu = true },
                    modifier = Modifier.testTag("btn_sleep_timer")
                ) {
                    BadgedBox(
                        badge = {
                            if (sleepTimerMin > 0) {
                                Badge(
                                    containerColor = palette.accentColor,
                                    contentColor = palette.bgStart
                                ) {
                                    Text("${sleepTimerMin}m")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = "Sleep Timer",
                            tint = palette.primaryColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Center Rotating Artwork & Waveform Visualizer
        Box(
            modifier = Modifier
                .size(280.dp)
                .padding(10.dp)
        ) {
            // Spinning vinyl/ring behind
            val infiniteTransition = rememberInfiniteTransition(label = "rotating_ring")
            val rotationAngle by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(15000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "rotation"
            )

            // Pulse factor from active music waves
            val activeAmpl = amplitudes.maxOrNull() ?: 0.1f
            val pulseFactor by animateFloatAsState(
                targetValue = 1f + (activeAmpl * 0.15f),
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "pulseFactor"
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("audio_visualizer")
            ) {
                val center = Offset(size.width / 2, size.height / 2)
                val baseRadius = (size.width / 2.3f) * pulseFactor

                // Glowing outer orbit
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentColor.copy(alpha = 0.25f), Color.Transparent),
                        center = center,
                        radius = baseRadius * 1.4f
                    ),
                    radius = baseRadius * 1.3f,
                    center = center
                )

                // Outer animated ring structure
                drawCircle(
                    color = palette.accentColor.copy(alpha = 0.4f),
                    radius = baseRadius * 1.15f,
                    center = center,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(15f, 15f),
                            rotationAngle * 1.5f
                        )
                    )
                )

                // Core Vinyl circle
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.surfaceColor, palette.bgStart)
                    ),
                    radius = baseRadius,
                    center = center
                )

                // Dynamic Audio Waveform drawing on inner frame edges
                val barsCount = 64
                val angleDelta = 2 * PI / barsCount
                for (b in 0 until barsCount) {
                    val ampIdx = b % amplitudes.size
                    val ampVal = amplitudes[ampIdx] * 70.dp.toPx()
                    val startAngle = b * angleDelta + (rotationAngle * PI / 180f)

                    val startX = center.x + (baseRadius - 4.dp.toPx()) * sin(startAngle).toFloat()
                    val startY = center.y + (baseRadius - 4.dp.toPx()) * cos(startAngle).toFloat()

                    val endX = center.x + (baseRadius + ampVal) * sin(startAngle).toFloat()
                    val endY = center.y + (baseRadius + ampVal) * cos(startAngle).toFloat()

                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(palette.accentColor, palette.accentColor.copy(alpha = 0.05f))
                        ),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = 3.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }

                // Inner record hole
                drawCircle(
                    color = palette.bgStart,
                    radius = baseRadius * 0.15f,
                    center = center
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Song details
        currentSong?.let { song ->
            Text(
                text = song.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryColor,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("song_title")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = song.artist + " • " + song.album,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = palette.primaryColor.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Premium Badge Indicator
            if (song.isPremiumOnly) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.accentColor.copy(alpha = 0.15f),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "Premium Badge",
                            tint = palette.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PREMIUM SYNTH ACTIVE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accentColor
                        )
                    }
                }
            }
        } ?: run {
            Text(
                text = "No Song Loaded",
                color = palette.primaryColor.copy(alpha = 0.4f),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Sync Scrolling Lyric Box
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { showLyricsSheet = true }
                .border(1.dp, palette.primaryColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
            color = palette.surfaceColor.copy(alpha = 0.4f),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE SCROLLING LYRICS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentColor,
                        letterSpacing = 1.sp
                    )
                    Icon(
                        imageVector = Icons.Default.Launch,
                        contentDescription = "Expand Lyrics",
                        tint = palette.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = currentLyricLine,
                    transitionSpec = {
                        slideInVertically { height -> height } + fadeIn() togetherWith
                                slideOutVertically { height -> -height } + fadeOut()
                    },
                    modifier = Modifier.animateContentSize(),
                    label = "scrollingLyric"
                ) { text ->
                    Text(
                        text = if (text.isEmpty()) "• Play to begin synthesizer •" else "\"$text\"",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            color = palette.primaryColor
                        ),
                        modifier = Modifier.testTag("current_lyric_line")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Progress Slider
        currentSong?.let { song ->
            val sliderPosFloat = currentPosSec.toFloat().coerceIn(0f, song.durationSeconds.toFloat())
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = sliderPosFloat,
                    onValueChange = { val valueSec = it.toInt(); viewModel.seekTo(valueSec) },
                    valueRange = 0f..song.durationSeconds.toFloat(),
                    colors = SliderDefaults.colors(
                        activeTrackColor = palette.accentColor,
                        inactiveTrackColor = palette.primaryColor.copy(alpha = 0.2f),
                        thumbColor = palette.accentColor
                    ),
                    modifier = Modifier.testTag("playback_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(currentPosSec),
                        fontSize = 11.sp,
                        color = palette.primaryColor.copy(alpha = 0.5f)
                    )
                    Text(
                        text = formatTime(song.durationSeconds),
                        fontSize = 11.sp,
                        color = palette.primaryColor.copy(alpha = 0.5f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Transport Panel
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val shuffleActive by viewModel.isShuffle.collectAsStateWithLifecycle()
            IconButton(
                onClick = { viewModel.toggleShuffle() },
                modifier = Modifier.testTag("btn_shuffle")
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (shuffleActive) palette.accentColor else palette.primaryColor.copy(alpha = 0.4f)
                )
            }

            IconButton(
                onClick = { viewModel.previousSong() },
                modifier = Modifier.testTag("btn_prev")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous Song",
                    tint = palette.primaryColor,
                    modifier = Modifier.size(36.dp)
                )
            }

            // Big pulsing Play/Pause orbit
            Surface(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable { viewModel.togglePlayback() }
                    .testTag("btn_play_pause"),
                color = palette.accentColor,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = palette.bgStart,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            IconButton(
                onClick = { viewModel.nextSong() },
                modifier = Modifier.testTag("btn_next")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next Song",
                    tint = palette.primaryColor,
                    modifier = Modifier.size(36.dp)
                )
            }

            val repeatModeVal by viewModel.repeatMode.collectAsStateWithLifecycle()
            val repeatIcon = when (repeatModeVal) {
                "ONE" -> Icons.Default.RepeatOne
                else -> Icons.Default.Repeat
            }
            IconButton(
                onClick = { viewModel.toggleRepeat() },
                modifier = Modifier.testTag("btn_repeat")
            ) {
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = "Repeat",
                    tint = if (repeatModeVal != "OFF") palette.accentColor else palette.primaryColor.copy(alpha = 0.4f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Mini status bar with favorites and synthesizer preset info
        currentSong?.let { song ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Synth Engine Profile",
                        tint = palette.accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Engine: ${song.synthType.uppercase()} SYNTH",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryColor.copy(alpha = 0.7f)
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleFavorite(song) },
                    modifier = Modifier.testTag("btn_favorite")
                ) {
                    Icon(
                        imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (song.isFavorite) palette.accentColor else palette.primaryColor.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }

    // Modal Overlays

    if (showThemeMenu) {
        ThemeSelectionDialog(
            currentTheme = activeThemeName,
            onThemeSelected = { viewModel.audioEngine.applyTheme(it); showThemeMenu = false },
            onDismiss = { showThemeMenu = false },
            palette = palette
        )
    }

    if (showSleepMenu) {
        SleepTimerDialog(
            currentMinutesLeft = sleepTimerMin,
            onTimerSelected = { viewModel.setSleepTimer(it); showSleepMenu = false },
            onDismiss = { showSleepMenu = false },
            palette = palette
        )
    }

    if (showLyricsSheet) {
        currentSong?.let { song ->
            FullLyricsBottomSheet(
                song = song,
                currentPosSec = currentPosSec,
                onDismiss = { showLyricsSheet = false },
                palette = palette
            )
        }
    }
}

// ======================== MODAL DIALOGS ========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullLyricsBottomSheet(
    song: DbSong,
    currentPosSec: Int,
    onDismiss: () -> Unit,
    palette: PremiumThemes.ThemePalette
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceColor,
        contentColor = palette.primaryColor,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.accentColor) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Text(
                text = song.title,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryColor
            )
            Text(
                text = "FULL SYNCHRONIZED LYRIC TRACK",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accentColor,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            val lines = song.lyricData.split("|")
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(lines) { line ->
                    val trim = line.trim()
                    if (trim.startsWith("[")) {
                        val closeIdx = trim.indexOf("]")
                        if (closeIdx != -1) {
                            val timeStr = trim.substring(1, closeIdx)
                            val lineTime = timeStr.toIntOrNull() ?: 0
                            val text = trim.substring(closeIdx + 1).trim()

                            // Check if this is the active line
                            // A line is considered active if the playback pos is >= this line's time, and there are no later lines <= pos.
                            val isActive = lineTime <= currentPosSec &&
                                    lines.find { other ->
                                        val otherTrim = other.trim()
                                        if (otherTrim.startsWith("[")) {
                                            val otherCloseIdx = otherTrim.indexOf("]")
                                            if (otherCloseIdx != -1) {
                                                val otherTime = otherTrim.substring(1, otherCloseIdx).toIntOrNull() ?: 0
                                                otherTime in (lineTime + 1)..currentPosSec
                                            } else false
                                        } else false
                                    } == null

                            val fontSize by animateFloatAsState(targetValue = if (isActive) 19f else 15f, label = "fontSize")
                            val opacity by animateFloatAsState(targetValue = if (isActive) 1.0f else 0.4f, label = "opacity")

                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = fontSize.sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isActive) palette.accentColor else palette.primaryColor.copy(alpha = opacity)
                                )
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentColor, contentColor = palette.bgStart),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text("Back to Player")
            }
        }
    }
}

@Composable
fun ThemeSelectionDialog(
    currentTheme: String,
    onThemeSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    palette: PremiumThemes.ThemePalette
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AESTHETIC STUDIO SKINS", color = palette.primaryColor, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val themes = listOf(
                    "ELEGANT" to PremiumThemes.ElegantDark,
                    "ONYX" to PremiumThemes.OnyxMidnight,
                    "CYBER" to PremiumThemes.NeonCyberpunk,
                    "FOREST" to PremiumThemes.NordicForest,
                    "SUNSET" to PremiumThemes.SunsetBoulevard
                )
                themes.forEach { (themeId, themePal) ->
                    val isCurrent = currentTheme == themeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) palette.primaryColor.copy(alpha = 0.1f) else Color.Transparent)
                            .clickable { onThemeSelected(themeId) }
                            .padding(12.dp)
                            .testTag("theme_option_$themeId"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(themePal.accentColor, themePal.surfaceColor)
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = themePal.label,
                                color = palette.primaryColor,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = "Aesthetic premium visual mapping",
                                fontSize = 11.sp,
                                color = palette.primaryColor.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = palette.accentColor)) {
                Text("Dismiss")
            }
        },
        containerColor = palette.surfaceColor,
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun SleepTimerDialog(
    currentMinutesLeft: Int,
    onTimerSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
    palette: PremiumThemes.ThemePalette
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PREMIUM SLEEP TIMER", color = palette.primaryColor, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val times = listOf(
                    0 to "Turn Off Timer",
                    1 to "1 Minute (Demo)",
                    15 to "15 Minutes",
                    30 to "30 Minutes",
                    45 to "45 Minutes",
                    60 to "60 Minutes"
                )
                times.forEach { (min, label) ->
                    val isActive = currentMinutesLeft == min
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTimerSelected(min) }
                            .padding(12.dp)
                            .testTag("sleep_option_$min"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isActive,
                            onClick = { onTimerSelected(min) },
                            colors = RadioButtonDefaults.colors(selectedColor = palette.accentColor, unselectedColor = palette.primaryColor.copy(0.4f))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = label, color = palette.primaryColor, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = palette.accentColor)) {
                Text("Dismiss")
            }
        },
        containerColor = palette.surfaceColor,
        shape = RoundedCornerShape(24.dp)
    )
}

fun parseSafeColor(colorStr: String?, fallback: Color): Color {
    if (colorStr.isNullOrBlank()) return fallback
    return try {
        var str = colorStr.trim()
        if (!str.startsWith("#")) {
            str = "#$str"
        }
        Color(android.graphics.Color.parseColor(str))
    } catch (_: Exception) {
        fallback
    }
}

// ======================== LIBRARY TAB ========================

@Composable
fun LibraryTab(viewModel: MainViewModel, palette: PremiumThemes.ThemePalette) {
    val context = LocalContext.current
    val songs by viewModel.songsList.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlistsList.collectAsStateWithLifecycle()
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let { selectedUri ->
            var filename = "imported_audio.mp3"
            try {
                context.contentResolver.query(selectedUri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        filename = cursor.getString(nameIndex)
                    }
                }
            } catch (e: Exception) {
                // fall back to default filename
            }
            viewModel.importLocalSong(selectedUri.toString(), filename)
            android.widget.Toast.makeText(context, "Successfully imported local track!", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    var activeSubTab by remember { mutableStateOf("all") }
    var showCreatePlaylistDir by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<DbPlaylist?>(null) }

    if (selectedPlaylist != null) {
        PlaylistDetailView(
            playlist = selectedPlaylist!!,
            viewModel = viewModel,
            palette = palette,
            onBack = { selectedPlaylist = null }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MUSIC STUDIO LIBRARY",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primaryColor,
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.weight(1f)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Import Device File Button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accentColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, palette.accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable {
                            try {
                                filePickerLauncher.launch("audio/*")
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }.testTag("btn_import_device_audio")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = "Import Device Music",
                                tint = palette.accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "IMPORT DEVICE",
                                color = palette.accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // Connectivity status toggle
                    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOnline) Color(0xFF4CAF50).copy(0.15f) else Color(0xFFF44336).copy(0.15f),
                        border = BorderStroke(1.dp, if (isOnline) Color(0xFF4CAF50).copy(0.5f) else Color(0xFFF44336).copy(0.5f)),
                        modifier = Modifier.clickable { viewModel.toggleOnlineStatus() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                                contentDescription = "Connection Status",
                                tint = if (isOnline) Color(0xFF4CAF50) else Color(0xFFF44336),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isOnline) "ONLINE" else "OFFLINE",
                                color = if (isOnline) Color(0xFF4CAF50) else Color(0xFFF44336),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // Sub Navigation Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val subTabs = listOf(
                    "all" to "All Synths",
                    "fav" to "Favorites",
                    "list" to "Playlists",
                    "discover" to "Discover ✨"
                )
                subTabs.forEach { (subId, label) ->
                    val isActive = activeSubTab == subId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) palette.accentColor else palette.surfaceColor.copy(alpha = 0.6f),
                        contentColor = if (isActive) palette.bgStart else palette.primaryColor,
                        modifier = Modifier
                            .clickable { activeSubTab = subId }
                            .testTag("lib_sub_tab_$subId")
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (activeSubTab) {
                "all" -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(songs) { song ->
                            SongListItem(
                                song = song,
                                isPlaying = currentSong?.id == song.id,
                                onPlay = { viewModel.playSong(song) },
                                onFavToggle = { viewModel.toggleFavorite(song) },
                                downloadProgress = downloadProgress[song.id],
                                onDownloadToggle = {
                                    if (song.isDownloaded) {
                                        viewModel.removeDownloadedSong(song.id)
                                    } else {
                                        viewModel.downloadSong(song.id)
                                    }
                                },
                                palette = palette
                            )
                        }
                    }
                }
                "fav" -> {
                    if (favorites.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(imageVector = Icons.Default.FavoriteBorder, contentDescription = "No Favorites", modifier = Modifier.size(48.dp), tint = palette.primaryColor.copy(0.3f))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Your favorites folder is empty", color = palette.primaryColor.copy(alpha = 0.5f))
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(favorites) { song ->
                                SongListItem(
                                    song = song,
                                    isPlaying = currentSong?.id == song.id,
                                    onPlay = { viewModel.playSong(song) },
                                    onFavToggle = { viewModel.toggleFavorite(song) },
                                    downloadProgress = downloadProgress[song.id],
                                    onDownloadToggle = {
                                        if (song.isDownloaded) {
                                            viewModel.removeDownloadedSong(song.id)
                                        } else {
                                            viewModel.downloadSong(song.id)
                                        }
                                    },
                                    palette = palette
                                )
                            }
                        }
                    }
                }
                "list" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PLAYLIST COLLECTION", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = palette.primaryColor.copy(alpha = 0.5f))
                        Button(
                            onClick = { showCreatePlaylistDir = true },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentColor, contentColor = palette.bgStart),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp).testTag("btn_create_playlist")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Playlist", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (playlists.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Create a custom premium playlist above", color = palette.primaryColor.copy(alpha = 0.4f))
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(playlists) { list ->
                                PlaylistItem(
                                    playlist = list,
                                    onDelete = { viewModel.removePlaylist(list.id) },
                                    onClick = { selectedPlaylist = list },
                                    palette = palette
                                )
                            }
                        }
                    }
                }
                "discover" -> {
                    val recommendedSongs by viewModel.recommendedSongs.collectAsStateWithLifecycle()
                    val recommendedArtists by viewModel.recommendedArtists.collectAsStateWithLifecycle()

                    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                    val isSearching by viewModel.isSearchingGlobal.collectAsStateWithLifecycle()
                    val searchProgress by viewModel.searchProgressMessage.collectAsStateWithLifecycle()
                    val searchResult by viewModel.searchResult.collectAsStateWithLifecycle()
                    val isAiUsed by viewModel.isAiEngineUsed.collectAsStateWithLifecycle()

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        // Global Oracle Search Engine Card
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surfaceColor.copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, palette.accentColor.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "AI Oracle Search",
                                        tint = palette.accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "GLOBAL MUSIC ORACLE SEARCH",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = palette.accentColor,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Discover or search any song or artist in the world — including Ugandan jams! We'll harness the Gemini AI matrix or standard local frequency synthesizers to generate it for you.",
                                    fontSize = 11.sp,
                                    color = palette.primaryColor.copy(alpha = 0.6f),
                                    lineHeight = 15.sp,
                                    modifier = Modifier.padding(bottom = 10.dp)
                               )

                                // Styled input field and trigger button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextField(
                                        value = searchQuery,
                                        onValueChange = { viewModel.searchQuery.value = it },
                                        placeholder = { Text("Search e.g., Eddy Kenzo, Jose Chameleone, Bobi Wine, Taylor Swift...", color = palette.primaryColor.copy(alpha = 0.4f), fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = palette.surfaceColor.copy(alpha = 0.5f),
                                            unfocusedContainerColor = palette.surfaceColor.copy(alpha = 0.2f),
                                            focusedIndicatorColor = palette.accentColor,
                                            unfocusedIndicatorColor = Color.Transparent,
                                            focusedTextColor = palette.primaryColor,
                                            unfocusedTextColor = palette.primaryColor
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).testTag("search_music_input")
                                    )
                                    
                                    IconButton(
                                        onClick = { viewModel.executeGlobalSearch(searchQuery) },
                                        enabled = searchQuery.isNotBlank() && !isSearching,
                                        modifier = Modifier
                                            .background(
                                                if (searchQuery.isNotBlank() && !isSearching) palette.accentColor else palette.surfaceColor.copy(alpha = 0.2f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .size(48.dp)
                                            .testTag("btn_trigger_search")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search",
                                            tint = if (searchQuery.isNotBlank() && !isSearching) palette.bgStart else palette.primaryColor.copy(0.4f)
                                        )
                                    }
                                }

                                // Quick suggestion chips below search bar
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val quickTags = listOf("Eddy Kenzo", "Valu Valu", "Bobi Wine", "Billie Jean")
                                    quickTags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.surfaceColor.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.1f)),
                                            modifier = Modifier.clickable {
                                                viewModel.searchQuery.value = tag
                                                viewModel.executeGlobalSearch(tag)
                                            }
                                        ) {
                                            Text(
                                                text = tag,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.primaryColor.copy(alpha = 0.7f),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Search result states
                        if (isSearching) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                        color = palette.accentColor,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = searchProgress,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentColor,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        } else if (searchResult != null) {
                            val result = searchResult!!
                            val artColor1 = parseSafeColor(result.artworkColor1, palette.accentColor)
                            val artColor2 = parseSafeColor(result.artworkColor2, palette.primaryColor.copy(alpha = 0.5f))

                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceColor.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, palette.accentColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Simulated dynamic artwork background
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.radialGradient(listOf(artColor1, artColor2))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = "Artwork",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = result.title,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = palette.primaryColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${result.artist} • ${result.album}",
                                            fontSize = 12.sp,
                                            color = palette.primaryColor.copy(0.6f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isAiUsed) Color(0xFF673AB7).copy(0.2f) else Color(0xFF00bcd4).copy(0.2f),
                                                border = BorderStroke(1.dp, if (isAiUsed) Color(0xFF673AB7).copy(0.6f) else Color(0xFF00bcd4).copy(0.6f))
                                            ) {
                                                Text(
                                                    text = if (isAiUsed) "AI ORACLE" else "SYNTH MAPPED",
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (isAiUsed) Color(0xFFD1C4E9) else Color(0xFFB2EBF2),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }

                                            Text(
                                                text = result.genre,
                                                fontSize = 10.sp,
                                                color = palette.accentColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.importOracleSong(result); viewModel.clearSearchResult() },
                                            modifier = Modifier
                                                .background(palette.accentColor, CircleShape)
                                                .size(40.dp)
                                                .testTag("btn_import_searched_song")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Play and Import",
                                                tint = palette.bgStart,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Text(
                                            text = "PLAY",
                                            fontSize = 9.sp,
                                            color = palette.accentColor,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        // Curated systems if no search is loading
                        if (!isSearching && searchResult == null) {
                            Text(
                                text = "DISCOVER NEW CURATIONS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primaryColor.copy(alpha = 0.5f),
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            if (recommendedSongs.isEmpty()) {
                                Text(
                                    text = "Play more synths or favorite tracks to feed the recommendation engine!",
                                    color = palette.primaryColor.copy(0.4f),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    items(recommendedSongs) { song ->
                                        SongListItem(
                                            song = song,
                                            isPlaying = currentSong?.id == song.id,
                                            onPlay = { viewModel.playSong(song) },
                                            onFavToggle = { viewModel.toggleFavorite(song) },
                                            downloadProgress = downloadProgress[song.id],
                                            onDownloadToggle = {
                                                if (song.isDownloaded) {
                                                    viewModel.removeDownloadedSong(song.id)
                                                } else {
                                                    viewModel.downloadSong(song.id)
                                                }
                                            },
                                            palette = palette
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "RECOMMENDED SYNTH PRODUCERS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primaryColor.copy(alpha = 0.5f),
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                              ) {
                                recommendedArtists.forEach { artist ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surfaceColor.copy(alpha = 0.4f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = "Producer",
                                                tint = palette.primaryColor.copy(0.4f),
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = artist,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.primaryColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDir) {
        CreatePlaylistDialog(
            onCreate = { title, desc -> viewModel.createPlaylist(title, desc); showCreatePlaylistDir = false },
            onDismiss = { showCreatePlaylistDir = false },
            palette = palette
        )
    }
}

@Composable
fun SongListItem(
    song: DbSong,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onFavToggle: () -> Unit,
    downloadProgress: Float? = null,
    onDownloadToggle: (() -> Unit)? = null,
    palette: PremiumThemes.ThemePalette
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onPlay() }
            .testTag("song_item_${song.id}"),
        color = palette.surfaceColor.copy(alpha = 0.5f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Visualizer indicator / Album Art Glow
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                parseSafeColor(song.artworkColor1, palette.accentColor),
                                parseSafeColor(song.artworkColor2, palette.primaryColor.copy(alpha = 0.3f))
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Playing",
                        tint = palette.primaryColor,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Loaded",
                        tint = Color.White.copy(0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = if (isPlaying) palette.accentColor else palette.primaryColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = song.artist,
                        color = palette.primaryColor.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (song.isPremiumOnly) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "Premium Item",
                            tint = palette.accentColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            if (onDownloadToggle != null) {
                IconButton(onClick = onDownloadToggle) {
                    if (downloadProgress != null) {
                        CircularProgressIndicator(
                            progress = downloadProgress,
                            modifier = Modifier.size(18.dp),
                            color = palette.accentColor,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (song.isDownloaded) Icons.Default.CloudDone else Icons.Default.CloudDownload,
                            contentDescription = if (song.isDownloaded) "Downloaded" else "Download",
                            tint = if (song.isDownloaded) Color(0xFF4CAF50) else palette.primaryColor.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            IconButton(onClick = onFavToggle, modifier = Modifier.testTag("btn_fav_item_${song.id}")) {
                Icon(
                    imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite Toggle",
                    tint = if (song.isFavorite) palette.accentColor else palette.primaryColor.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
fun PlaylistItem(
    playlist: DbPlaylist,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    palette: PremiumThemes.ThemePalette
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceColor.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.QueueMusic,
                contentDescription = "Playlist",
                tint = palette.accentColor,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    color = palette.primaryColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = playlist.description,
                    color = palette.primaryColor.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete Playlist",
                    tint = palette.primaryColor.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onCreate: (String, String) -> Unit,
    onDismiss: () -> Unit,
    palette: PremiumThemes.ThemePalette
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("NEW PREMIUM PLAYLIST", color = palette.primaryColor, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Playlist Title") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceColor,
                        unfocusedContainerColor = palette.surfaceColor,
                        focusedIndicatorColor = palette.accentColor,
                        focusedLabelColor = palette.accentColor,
                        unfocusedLabelColor = palette.primaryColor.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("playlist_title_input")
                )
                TextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Short Description") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceColor,
                        unfocusedContainerColor = palette.surfaceColor,
                        focusedIndicatorColor = palette.accentColor,
                        focusedLabelColor = palette.accentColor,
                        unfocusedLabelColor = palette.primaryColor.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("playlist_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onCreate(title, desc) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentColor)
            ) {
                Text("Compile Folder", color = palette.bgStart)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = palette.primaryColor.copy(0.6f))) {
                Text("Cancel")
            }
        },
        containerColor = palette.surfaceColor,
        shape = RoundedCornerShape(24.dp)
    )
}

// ======================== FX EQUALIZER TAB ========================

@Composable
fun FxEqualizerTab(viewModel: MainViewModel, palette: PremiumThemes.ThemePalette) {
    val selectedPreset by viewModel.selectedEqPreset.collectAsStateWithLifecycle()
    val bassBoostVal by viewModel.audioEngine.bassBoost.collectAsStateWithLifecycle()
    val virtualizerVal by viewModel.audioEngine.virtualizer.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "ACOUSTIC SOUND SYSTEM",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryColor,
                letterSpacing = 1.sp
            ),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
            text = "Dials alter synthesis waveforms directly in raw byte arrays.",
            fontSize = 11.sp,
            color = palette.primaryColor.copy(alpha = 0.5f)
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Preset collection horizontal row
        Text("SOUND PROFILES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.primaryColor.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val presets = listOf("Flat", "Sunset Lofi", "Deep Bass", "Electronic Cyber", "Vocal Booster")
            presets.forEach { preset ->
                val isSelected = selectedPreset == preset
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) palette.accentColor else palette.surfaceColor.copy(alpha = 0.5f),
                    contentColor = if (isSelected) palette.bgStart else palette.primaryColor,
                    modifier = Modifier
                        .clickable { viewModel.applyEqPreset(preset) }
                        .testTag("preset_$preset")
                ) {
                    Text(
                        text = preset,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 5-Band Sliders Vertically or Horizontally
        Text("5-BAND EQUALIZER SYSTEM", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.primaryColor.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(12.dp))

        val bandsLabels = listOf("Sub-Bass (60Hz)", "Low-Mids (230Hz)", "Vocal Core (910Hz)", "Upper Range (4kHz)", "Air Brilliance (14kHz)")
        for (idx in 0 until 5) {
            val bandVal by viewModel.audioEngine.eqBands[idx].collectAsStateWithLifecycle()
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = bandsLabels[idx], color = palette.primaryColor.copy(alpha = 0.8f), fontSize = 12.sp)
                    Text(text = String.format(Locale.getDefault(), "%.1fx", bandVal), color = palette.accentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = bandVal,
                    onValueChange = { viewModel.setEqBand(idx, it) },
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = palette.accentColor,
                        thumbColor = palette.accentColor,
                        inactiveTrackColor = palette.primaryColor.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("eq_slider_band_$idx")
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Rotary Simulation: Bass Boost and Virtual Space expander
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, palette.primaryColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceColor.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = Icons.Default.Audiotrack, contentDescription = "Bass Boost", tint = palette.accentColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("BASS PLUCK BOOST", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.primaryColor)
                    Text("${(bassBoostVal * 100f).toInt()}%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.accentColor)
                    Slider(
                        value = bassBoostVal,
                        onValueChange = { viewModel.setBassBoost(it) },
                        valueRange = 0.0f..2.0f,
                        colors = SliderDefaults.colors(activeTrackColor = palette.accentColor, thumbColor = palette.accentColor, inactiveTrackColor = palette.primaryColor.copy(0.1f)),
                        modifier = Modifier.testTag("boost_slider")
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, palette.primaryColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceColor.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = Icons.Default.SurroundSound, contentDescription = "Stereo Spacing", tint = palette.accentColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("3D SPATIALIZER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.primaryColor)
                    Text("${(virtualizerVal * 100f).toInt()}%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.accentColor)
                    Slider(
                        value = virtualizerVal,
                        onValueChange = { viewModel.setVirtualizer(it) },
                        valueRange = 0.0f..1.0f,
                        colors = SliderDefaults.colors(activeTrackColor = palette.accentColor, thumbColor = palette.accentColor, inactiveTrackColor = palette.primaryColor.copy(0.1f)),
                        modifier = Modifier.testTag("spatial_slider")
                    )
                }
            }
        }
    }
}

// ======================== CREATOR STUDIO TAB ========================

@Composable
fun CreatorStudioTab(viewModel: MainViewModel, palette: PremiumThemes.ThemePalette) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var chosenSynth by remember { mutableStateOf("LOFI") }
    var durationSec by remember { mutableStateOf(90f) }
    var rawLyrics by remember { mutableStateOf("[0] • Synths Rising •\n[5] Feeling the real-time synth play\n[15] Dynamic waves of sound\n[30] Outro vibe") }

    val activeChordsDesc = when (chosenSynth) {
        "SPACE" -> "Spacial Seventh Pads"
        "CYBER" -> "Fast Triplet Sawtooth Arp"
        "FOREST" -> "High Crystalline Bells"
        else -> "Comfy Lofi Tape Chords"
    }

    val context = LocalContext.current
    var synthesizedSuccessMsg by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "SYNTHESIZER CREATIVE STUDIO",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryColor,
                letterSpacing = 1.sp
            ),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
            text = "Compose fully custom audio profiles. Chords, parameters, and scrolling lyrics compile locally into your library.",
            fontSize = 11.sp,
            color = palette.primaryColor.copy(alpha = 0.5f)
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.primaryColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = palette.surfaceColor.copy(alpha = 0.3f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "METADATA & PARAMETERS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentColor
                )

                TextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Track Title") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceColor,
                        unfocusedContainerColor = palette.surfaceColor,
                        focusedIndicatorColor = palette.accentColor,
                        focusedLabelColor = palette.accentColor
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("studio_input_title")
                )

                TextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist Name") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceColor,
                        unfocusedContainerColor = palette.surfaceColor,
                        focusedIndicatorColor = palette.accentColor,
                        focusedLabelColor = palette.accentColor
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("studio_input_artist")
                )

                // Synth Type Chooser
                Column {
                    Text("Select Synthesis Waveform Profile", fontSize = 11.sp, color = palette.accentColor, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val synths = listOf("LOFI", "CYBER", "FOREST", "SPACE")
                        synths.forEach { synth ->
                            val isSelected = chosenSynth == synth
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) palette.accentColor else palette.surfaceColor.copy(alpha = 0.6f),
                                contentColor = if (isSelected) palette.bgStart else palette.primaryColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { chosenSynth = synth }
                                    .testTag("studio_synth_chip_$synth")
                            ) {
                                Text(
                                    text = synth,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Configures: $activeChordsDesc",
                        fontSize = 11.sp,
                        color = palette.primaryColor.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Playback duration
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Duration Limit", fontSize = 12.sp, color = palette.primaryColor)
                        Text("${durationSec.toInt()} seconds", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.accentColor)
                    }
                    Slider(
                        value = durationSec,
                        onValueChange = { durationSec = it },
                        valueRange = 30f..180f,
                        colors = SliderDefaults.colors(activeTrackColor = palette.accentColor, thumbColor = palette.accentColor, inactiveTrackColor = palette.primaryColor.copy(0.1f)),
                        modifier = Modifier.testTag("studio_duration_slider")
                    )
                }

                // Synced Lyric Scripting
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sync Lyric Book (Format: [seconds] line)", fontSize = 11.sp, color = palette.accentColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TextField(
                        value = rawLyrics,
                        onValueChange = { rawLyrics = it },
                        maxLines = 6,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = palette.surfaceColor,
                            unfocusedContainerColor = palette.surfaceColor,
                            focusedIndicatorColor = palette.accentColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("studio_input_lyrics")
                    )
                }

                Button(
                    onClick = {
                        if (title.isNotBlank() && artist.isNotBlank()) {
                            viewModel.createPremiumSong(
                                title = title,
                                artist = artist,
                                album = "Studio Compilation",
                                synthType = chosenSynth,
                                durationSec = durationSec.toInt(),
                                lyrics = rawLyrics
                            )
                            title = ""
                            artist = ""
                            synthesizedSuccessMsg = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentColor, contentColor = palette.bgStart),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_synthesize_custom")
                ) {
                    Icon(imageVector = Icons.Default.Analytics, contentDescription = "Compile & Burn", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SYNTHESIZE & CONFIGURE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Creator studio tip box
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.accentColor.copy(alpha = 0.1f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(imageVector = Icons.Default.Info, contentDescription = "Concept Tip", tint = palette.accentColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tip: Custom items are automatically injected with the premium lock tag and utilize double-channel detuned phase waves.",
                    fontSize = 11.sp,
                    color = palette.accentColor
                )
            }
        }
    }

    if (synthesizedSuccessMsg) {
        AlertDialog(
            onDismissRequest = { synthesizedSuccessMsg = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.DoneAll, contentDescription = "Success", tint = palette.accentColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SYNTHESIS SUCCESSFUL", fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
            },
            text = { Text("Your custom track has compiled to the Room schema! Go to 'Library -> All Synths' to start playing it with Equalizers and active visualizer effects.", color = palette.primaryColor.copy(alpha = 0.8f)) },
            confirmButton = {
                TextButton(
                    onClick = { synthesizedSuccessMsg = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = palette.accentColor)
                ) {
                    Text("Splendid!")
                }
            },
            containerColor = palette.surfaceColor,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

// ======================== FORMAT DATA TOOLS ========================

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.getDefault(), "%01d:%02d", m, s)
}

@Composable
fun PlaylistDetailView(
    playlist: DbPlaylist,
    viewModel: MainViewModel,
    palette: PremiumThemes.ThemePalette,
    onBack: () -> Unit
) {
    // Collect songs for this playlist
    val allSongs by viewModel.songsList.collectAsStateWithLifecycle()
    val playlistSongs by viewModel.getSongsForPlaylistSorted(playlist.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    
    var showAddSongDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 8.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = palette.primaryColor)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryColor
                    )
                )
                Text(
                    text = playlist.description,
                    color = palette.primaryColor.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Add Song & Download Playlist Buttons
            IconButton(onClick = { viewModel.downloadPlaylist(playlist.id) }) {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = "Download Playlist",
                    tint = palette.accentColor
                )
            }
            
            IconButton(onClick = { showAddSongDialog = true }) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = "Add Songs",
                    tint = palette.accentColor
                )
            }
        }

        if (playlistSongs.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("No songs in this playlist yet. Add some above!", color = palette.primaryColor.copy(0.4f), fontSize = 12.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(playlistSongs) { index, song ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Reorder controls
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutableIds = playlistSongs.map { it.id }.toMutableList()
                                        val temp = mutableIds[index]
                                        mutableIds[index] = mutableIds[index - 1]
                                        mutableIds[index - 1] = temp
                                        viewModel.reorderPlaylistSongs(playlist.id, mutableIds)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropUp,
                                    contentDescription = "Move Up",
                                    tint = if (index > 0) palette.accentColor else palette.primaryColor.copy(0.15f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (index < playlistSongs.size - 1) {
                                        val mutableIds = playlistSongs.map { it.id }.toMutableList()
                                        val temp = mutableIds[index]
                                        mutableIds[index] = mutableIds[index + 1]
                                        mutableIds[index + 1] = temp
                                        viewModel.reorderPlaylistSongs(playlist.id, mutableIds)
                                    }
                                },
                                enabled = index < playlistSongs.size - 1,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Move Down",
                                    tint = if (index < playlistSongs.size - 1) palette.accentColor else palette.primaryColor.copy(0.15f)
                                )
                            }
                        }

                        // Song item
                        Box(modifier = Modifier.weight(1f)) {
                            SongListItem(
                                song = song,
                                isPlaying = currentSong?.id == song.id,
                                onPlay = { viewModel.playSong(song) },
                                onFavToggle = { viewModel.toggleFavorite(song) },
                                downloadProgress = downloadProgress[song.id],
                                onDownloadToggle = {
                                    if (song.isDownloaded) {
                                        viewModel.removeDownloadedSong(song.id)
                                    } else {
                                        viewModel.downloadSong(song.id)
                                    }
                                },
                                palette = palette
                            )
                        }

                        // Remove from playlist button
                        IconButton(onClick = { viewModel.removeSongFromPlaylist(playlist.id, song.id) }) {
                            Icon(
                                imageVector = Icons.Default.RemoveCircleOutline,
                                contentDescription = "Remove from Playlist",
                                tint = Color(0xFFEF5350).copy(0.7f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSongDialog) {
        AddSongsToPlaylistDialog(
            playlistSongs = playlistSongs,
            allSongs = allSongs,
            onAdd = { songId ->
                viewModel.addSongToPlaylist(playlist.id, songId)
            },
            onDismiss = { showAddSongDialog = false },
            palette = palette
        )
    }
}

@Composable
fun AddSongsToPlaylistDialog(
    playlistSongs: List<DbSong>,
    allSongs: List<DbSong>,
    onAdd: (Long) -> Unit,
    onDismiss: () -> Unit,
    palette: PremiumThemes.ThemePalette
) {
    val existingIds = playlistSongs.map { it.id }.toSet()
    val availableSongs = allSongs.filter { it.id !in existingIds }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Song to Playlist", color = palette.primaryColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) },
        text = {
            if (availableSongs.isEmpty()) {
                Text("All available songs are already in this playlist!", color = palette.primaryColor.copy(0.6f), modifier = Modifier.padding(vertical = 12.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableSongs) { song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAdd(song.id)
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, color = palette.primaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(song.artist, color = palette.primaryColor.copy(0.5f), fontSize = 11.sp)
                            }
                            Icon(Icons.Default.AddCircle, contentDescription = "Add", tint = palette.accentColor)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentColor, contentColor = palette.bgStart)
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = palette.surfaceColor,
        shape = RoundedCornerShape(24.dp)
    )
}
