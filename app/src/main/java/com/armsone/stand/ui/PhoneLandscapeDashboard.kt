package com.armsone.stand.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.armsone.stand.model.ClockFontChoice
import com.armsone.stand.model.ClockHourMode
import com.armsone.stand.model.ClockVisualPolicy
import com.armsone.stand.model.PpabangCategory
import com.armsone.stand.model.PpabangPlaybackState
import com.armsone.stand.model.PpabangPolicy
import com.armsone.stand.model.StandControlKind
import com.armsone.stand.platform.InternetRadioState
import com.armsone.stand.ui.components.flipTextSplitMask
import com.armsone.stand.ui.components.standFocusable
import com.armsone.stand.ui.components.standPanelSurface
import com.armsone.stand.ui.theme.fontFamily
import com.armsone.stand.ui.theme.fontWeight
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow

/**
 * 3-row, 2-column landscape dashboard matching approved iPhone PHONE landscape default home.
 *
 * Left fraction default .48 with draggable divider.
 * Top row: Large live existing video or selected radio (left) | Date above two flip clock plates HH:mm (right).
 * Middle row: Playback / Next / Category (left) | Wide single line live weather icon, temp, summary, feels-like, location (right).
 * Bottom row: 빠방넷 | 라디오 source toggle (left) | 잠소리 | 설정 (right).
 * Bottoms aligned with comfortable spacing, no overlays or duplicate controls.
 */
@Composable
fun PhoneLandscapeDashboard(
    state: StandUiState,
    contentAlpha: Float,
    commandFlow: SharedFlow<PpabangCommand>?,
    splitFraction: Float,
    onSplitFractionChanged: (Float) -> Unit,
    onSplitFractionCommitted: (Float) -> Unit,
    onPlayPpabang: () -> Unit,
    onPausePpabang: () -> Unit,
    onNextPpabang: () -> Unit,
    onStopPpabang: () -> Unit,
    onSelectPpabangCategory: (PpabangCategory) -> Unit,
    onToggleMiniPpabangPlayback: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onPpabangStateChanged: (PpabangPlaybackState, String?) -> Unit,
    onPpabangTrackTitleChanged: (String?) -> Unit,
    webViewHolder: PpabangWebViewHolder?,
    onClosePpabang: () -> Unit = {},
    onToggleRadio: (String) -> Unit,
    onEditRadio: (String) -> Unit,
    onRegisterRadio: () -> Unit,
    onOpenRecordings: () -> Unit,
    onOpenSettings: () -> Unit,
    onMediaFrameChanged: (Rect) -> Unit = {},
    catalogNow: LocalDateTime? = null,
    modifier: Modifier = Modifier,
) {
    val selectedRadio = state.settings.internetRadioChannels.firstOrNull {
        it.id == state.settings.selectedInternetRadioId
    } ?: state.settings.internetRadioChannels.firstOrNull()

    val isRadioActive = state.internetRadioState is InternetRadioState.Playing ||
        state.internetRadioState is InternetRadioState.Loading ||
        state.internetRadioState is InternetRadioState.Reconnecting

    var selectedSourceIsRadio by remember { mutableStateOf(isRadioActive) }
    LaunchedEffect(isRadioActive) {
        if (isRadioActive) selectedSourceIsRadio = true
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalWidth = maxWidth
        val totalHeight = maxHeight
        val currentSplitFraction = splitFraction.coerceIn(
            PpabangPolicy.MINIMUM_PHONE_LANDSCAPE_SPLIT_FRACTION,
            PpabangPolicy.MAXIMUM_PHONE_LANDSCAPE_SPLIT_FRACTION,
        )
        val latestFraction by androidx.compose.runtime.rememberUpdatedState(currentSplitFraction)
        val dividerWidth = 16.dp
        val availableWidth = (totalWidth - dividerWidth).coerceAtLeast(0.dp)
        val leftColumnWidth = availableWidth * currentSplitFraction
        val rightColumnWidth = availableWidth - leftColumnWidth

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // LEFT COLUMN (Media Pane: 3 rows)
            Column(
                modifier = Modifier
                    .width(leftColumnWidth)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top row (Left): Large live video or selected radio screen
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .onGloballyPositioned { onMediaFrameChanged(it.boundsInWindow()) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectedSourceIsRadio) {
                        val radioStatusText = when (val st = state.internetRadioState) {
                            is InternetRadioState.Playing -> "재생 중"
                            is InternetRadioState.Loading -> "연결 중..."
                            is InternetRadioState.Reconnecting -> "재연결 중..."
                            is InternetRadioState.Failed -> st.message
                            else -> "대기 중"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .standPanelSurface(
                                    isDimmed = contentAlpha <= 0.2f,
                                    cornerRadius = 16.dp,
                                    splitGap = 2.dp,
                                )
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = selectedRadio?.displayName ?: "라디오 채널 없음",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = radioStatusText,
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        if (commandFlow != null) {
                            PpabangInlinePlayer(
                                state = state,
                                isTelevision = false,
                                isPortrait = false,
                                commandFlow = commandFlow,
                                onPlay = onPlayPpabang,
                                onStop = onStopPpabang,
                                onNext = onNextPpabang,
                                onSelectCategory = onSelectPpabangCategory,
                                onClose = onClosePpabang,
                                onPlaybackStateChanged = onPpabangStateChanged,
                                webViewHolder = webViewHolder,
                                onPause = onPausePpabang,
                                onOpenCategoryPicker = onOpenCategoryPicker,
                                onToggleRadio = onToggleRadio,
                                onEditRadio = onEditRadio,
                                onRegisterRadio = onRegisterRadio,
                                showControls = false,
                                mediaOnly = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF101114), RoundedCornerShape(16.dp)),
                            )
                        }
                    }
                }

                // Middle row (Left): playback/next/category controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                ) {
                    if (selectedSourceIsRadio) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .standFocusable(shape = RoundedCornerShape(12.dp))
                                .standPanelSurface(isDimmed = false, cornerRadius = 12.dp, splitGap = 2.dp)
                                .clickable {
                                    if (selectedRadio != null) {
                                        onToggleRadio(selectedRadio.id)
                                    } else {
                                        onRegisterRadio()
                                    }
                                },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 0.dp,
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (selectedRadio == null) "라디오 등록" else if (isRadioActive) "정지" else "재생",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (selectedRadio != null) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .standFocusable(shape = RoundedCornerShape(12.dp))
                                    .standPanelSurface(isDimmed = false, cornerRadius = 12.dp, splitGap = 2.dp)
                                    .clickable { onEditRadio(selectedRadio.id) },
                                color = Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 0.dp,
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "채널 편집",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    } else {
                        val isPlaying = state.ppabangPlaybackState == PpabangPlaybackState.PLAYING
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .standFocusable(shape = RoundedCornerShape(12.dp))
                                .standPanelSurface(isDimmed = false, cornerRadius = 12.dp, splitGap = 2.dp)
                                .clickable {
                                    if (isPlaying) onPausePpabang() else onPlayPpabang()
                                }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = if (isPlaying) "일시정지" else "재생"
                                },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 0.dp,
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .standFocusable(shape = RoundedCornerShape(12.dp))
                                .standPanelSurface(isDimmed = false, cornerRadius = 12.dp, splitGap = 2.dp)
                                .clickable { onNextPpabang() }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "다음 영상"
                                },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 0.dp,
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .standFocusable(shape = RoundedCornerShape(12.dp))
                                .standPanelSurface(isDimmed = false, cornerRadius = 12.dp, splitGap = 2.dp)
                                .clickable { onOpenCategoryPicker() }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "${state.ppabangCategory.title} 카테고리 선택"
                                },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 0.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = state.ppabangCategory.emoji,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = state.ppabangCategory.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Bottom row (Left): 빠방넷 | 라디오 source toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val isPpabangSelected = !selectedSourceIsRadio
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .standFocusable(shape = RoundedCornerShape(12.dp))
                            .standPanelSurface(
                                isDimmed = !isPpabangSelected,
                                cornerRadius = 12.dp,
                                splitGap = 2.dp,
                            )
                            .clickable {
                                if (selectedSourceIsRadio) {
                                    selectedSourceIsRadio = false
                                    onPlayPpabang()
                                }
                            },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 0.dp,
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "빠방넷",
                                color = if (isPpabangSelected) Color.White else Color.White.copy(alpha = 0.64f),
                                fontSize = 13.sp,
                                fontWeight = if (isPpabangSelected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .standFocusable(shape = RoundedCornerShape(12.dp))
                            .standPanelSurface(
                                isDimmed = isPpabangSelected,
                                cornerRadius = 12.dp,
                                splitGap = 2.dp,
                            )
                            .clickable {
                                if (!selectedSourceIsRadio) {
                                    if (selectedRadio == null) {
                                        onRegisterRadio()
                                    } else {
                                        onStopPpabang()
                                        selectedSourceIsRadio = true
                                        if (!isRadioActive) {
                                            onToggleRadio(selectedRadio.id)
                                        }
                                    }
                                }
                            },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 0.dp,
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "라디오",
                                color = if (!isPpabangSelected) Color.White else Color.White.copy(alpha = 0.64f),
                                fontSize = 13.sp,
                                fontWeight = if (!isPpabangSelected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Draggable divider
            Box(
                modifier = Modifier
                    .width(dividerWidth)
                    .fillMaxHeight()
                    .semantics { contentDescription = "화면 비율 조절 핸들" }
                    .pointerInput(totalWidth) {
                        var dragFraction = latestFraction
                        val widthPx = availableWidth.toPx().coerceAtLeast(1f)
                        detectHorizontalDragGestures(
                            onDragStart = { dragFraction = latestFraction },
                            onDragEnd = { onSplitFractionCommitted(dragFraction) },
                            onDragCancel = { onSplitFractionCommitted(dragFraction) },
                        ) { change, dragAmount ->
                            change.consume()
                            val updated = (dragFraction + dragAmount / widthPx).coerceIn(
                                PpabangPolicy.MINIMUM_PHONE_LANDSCAPE_SPLIT_FRACTION,
                                PpabangPolicy.MAXIMUM_PHONE_LANDSCAPE_SPLIT_FRACTION,
                            )
                            dragFraction = updated
                            onSplitFractionChanged(updated)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(44.dp)
                        .background(Color.White.copy(alpha = 0.35f), RoundedCornerShape(2.dp)),
                )
            }

            // RIGHT COLUMN (Clock, Weather, Bottom Actions: 3 rows)
            Column(
                modifier = Modifier
                    .width(rightColumnWidth)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top row (Right): Date above two flip clock plates HH:mm
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val now by produceState(initialValue = catalogNow ?: LocalDateTime.now(), catalogNow) {
                        if (catalogNow == null) {
                            while (true) {
                                value = LocalDateTime.now()
                                delay(250)
                            }
                        }
                    }
                    val dateText = now.format(
                        DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN),
                    )
                    Text(
                        text = dateText,
                        color = Color.White.copy(alpha = contentAlpha * 0.75f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )

                    LandscapeFlipClock(
                        hourMode = state.settings.clockHourMode,
                        clockFont = state.settings.landscapeClockFont,
                        contentAlpha = contentAlpha,
                        fixedNow = catalogNow,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Middle row (Right): Wide single line live weather icon, temp, summary, feels-like, location
                PhoneLandscapeWeatherStrip(
                    weather = state.weather,
                    message = state.weatherMessage,
                    contentAlpha = contentAlpha,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                )

                // Bottom row (Right): 잠소리 (Recordings) | 설정 (Settings)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .standFocusable(shape = RoundedCornerShape(12.dp))
                            .standPanelSurface(isDimmed = false, cornerRadius = 12.dp, splitGap = 0.dp)
                            .clickable(onClick = onOpenRecordings),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 0.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "♫",
                                color = Color.White,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = "잠소리",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .standFocusable(shape = RoundedCornerShape(12.dp))
                            .standPanelSurface(isDimmed = false, cornerRadius = 12.dp, splitGap = 0.dp)
                            .clickable(onClick = onOpenSettings),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 0.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "⚙",
                                color = Color.White,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = "설정",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Landscape flip clock with HH : mm cards scaled to fit the right column width comfortably.
 */
@Composable
private fun LandscapeFlipClock(
    hourMode: ClockHourMode,
    clockFont: ClockFontChoice,
    contentAlpha: Float,
    modifier: Modifier = Modifier,
    fixedNow: LocalDateTime? = null,
) {
    val now by produceState(initialValue = fixedNow ?: LocalDateTime.now(), fixedNow) {
        if (fixedNow == null) {
            while (true) {
                value = LocalDateTime.now()
                delay(250)
            }
        }
    }
    val formatter = if (hourMode == ClockHourMode.TWENTY_FOUR) {
        DateTimeFormatter.ofPattern("HHmm")
    } else {
        DateTimeFormatter.ofPattern("hhmm")
    }
    val digits = now.format(formatter)

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val availableWidth = maxWidth
        val availableHeight = maxHeight
        val gap = 8.dp
        val colonWidth = 14.dp
        val cardWidth = ((availableWidth - gap * 2f - colonWidth) / 2f).coerceAtLeast(1.dp)
        val cardAspectRatio = 164f / 116f
        val candidateHeight = cardWidth / cardAspectRatio
        val cardHeight = minOf(candidateHeight, availableHeight)
        val actualCardWidth = minOf(cardWidth, cardHeight * cardAspectRatio)
        val systemFontScale = LocalDensity.current.fontScale.coerceAtLeast(0.1f)
        val digitTextSize = (cardHeight.value * 0.70f / systemFontScale).sp
        val colonTextSize = (cardHeight.value * 0.52f / systemFontScale).sp
        val cardSplitGap = 3.dp

        Row(
            modifier = Modifier
                .width(actualCardWidth * 2 + gap * 2 + colonWidth)
                .height(cardHeight),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LandscapeFlipCard(
                value = digits.take(2),
                clockFont = clockFont,
                textSize = digitTextSize,
                contentAlpha = contentAlpha,
                width = actualCardWidth,
                height = cardHeight,
                splitGap = cardSplitGap,
            )
            Box(
                modifier = Modifier.size(width = colonWidth, height = cardHeight),
                contentAlignment = Alignment.Center,
            ) {
                val colonVisualSize = colonTextSize.value * systemFontScale
                val colonVerticalOffset = ClockVisualPolicy.verticalOffset(
                    font = clockFont,
                    fontSize = colonVisualSize,
                ).dp
                Text(
                    text = ":",
                    color = Color.White.copy(alpha = contentAlpha * 0.82f),
                    fontFamily = clockFont.fontFamily(),
                    fontSize = colonTextSize,
                    fontWeight = clockFont.fontWeight(),
                    modifier = Modifier.offset(y = colonVerticalOffset),
                )
            }
            LandscapeFlipCard(
                value = digits.takeLast(2),
                clockFont = clockFont,
                textSize = digitTextSize,
                contentAlpha = contentAlpha,
                width = actualCardWidth,
                height = cardHeight,
                splitGap = cardSplitGap,
            )
        }
    }
}

@Composable
private fun LandscapeFlipCard(
    value: String,
    clockFont: ClockFontChoice,
    textSize: TextUnit,
    contentAlpha: Float,
    width: Dp,
    height: Dp,
    splitGap: Dp,
) {
    val fontFamily = clockFont.fontFamily()
    val density = LocalDensity.current
    val visualFontSize = with(density) { textSize.toPx() / this.density }
    val verticalOffset = ClockVisualPolicy.verticalOffset(
        font = clockFont,
        fontSize = visualFontSize,
    ).dp
    val cornerRadius = if (height < 100.dp) 16.dp else 20.dp
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .standPanelSurface(
                isDimmed = contentAlpha <= 0.2f,
                cornerRadius = cornerRadius,
                splitGap = splitGap,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .flipTextSplitMask(splitGap),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = value,
                modifier = Modifier.offset(y = verticalOffset),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "landscape flip card",
            ) { displayedValue ->
                Text(
                    text = displayedValue,
                    color = Color.White.copy(alpha = contentAlpha),
                    fontFamily = fontFamily,
                    fontSize = textSize,
                    fontWeight = clockFont.fontWeight(),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Separate wide single-line live weather component:
 * Icon, Temp, Summary, Feels-like, Location in one balanced row.
 */
@Composable
fun PhoneLandscapeWeatherStrip(
    weather: WeatherUiState?,
    message: String?,
    contentAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val icon = when (weather?.weatherCode) {
        0 -> Icons.Default.WbSunny
        1, 2, 3, 45, 48 -> Icons.Default.Cloud
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Default.WaterDrop
        95, 96, 99 -> Icons.Default.Thunderstorm
        else -> Icons.Default.LocationOn
    }

    Surface(
        modifier = modifier
            .standPanelSurface(
                isDimmed = contentAlpha <= 0.2f,
                cornerRadius = 12.dp,
                splitGap = 2.dp,
            ),
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = weather?.let { weatherSummaryText(it.weatherCode) } ?: "날씨",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = contentAlpha),
                modifier = Modifier.size(20.dp),
            )

            Text(
                text = weather?.let { "${it.temperatureCelsius.roundToInt()}°" } ?: "--°",
                color = Color.White.copy(alpha = contentAlpha),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )

            val summary = weather?.let { weatherSummaryText(it.weatherCode) } ?: (message ?: "준비 중")
            Text(
                text = summary,
                color = Color.White.copy(alpha = contentAlpha * 0.88f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            weather?.let {
                Text(
                    text = "체감 ${it.apparentTemperatureCelsius.roundToInt()}°",
                    color = Color.White.copy(alpha = contentAlpha * 0.65f),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }

            Text(
                text = "·",
                color = Color.White.copy(alpha = contentAlpha * 0.40f),
                fontSize = 11.sp,
            )

            Text(
                text = weather?.locationName ?: "현재 위치",
                color = Color.White.copy(alpha = contentAlpha * 0.65f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun weatherSummaryText(code: Int): String = when (code) {
    0 -> "맑음"
    1 -> "대체로 맑음"
    2 -> "구름 조금"
    3 -> "흐림"
    45, 48 -> "안개"
    51, 53, 55, 56, 57 -> "이슬비"
    61, 63, 65, 66, 67 -> "비"
    71, 73, 75, 77 -> "눈"
    80, 81, 82 -> "소나기"
    85, 86 -> "눈 소나기"
    95, 96, 99 -> "뇌우"
    else -> "날씨 정보"
}
