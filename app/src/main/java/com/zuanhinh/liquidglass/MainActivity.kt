package com.zuanhinh.liquidglass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LiquidGlassDockScreen()
        }
    }
}

@Composable
fun LiquidGlassDockScreen() {
    val backdrop = rememberLayerBackdrop()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tab 1", "Tab 2", "Tab 3", "Tab 4")

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF14281D),
                            Color(0xFF284B32),
                            Color(0xFF1A2F1D),
                            Color(0xFF0E1B11)
                        )
                    )
                )
        )

        InteractiveLiquidBottomTabs(
            selectedTabIndex = { selectedTab },
            onTabSelected = { selectedTab = it },
            backdrop = backdrop,
            tabsCount = tabs.size,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .fillMaxWidth()
        ) { currentIndicatorPos, scaleXVal, scaleYVal ->
            tabs.forEachIndexed { index, title ->
                val isNearIndicator = abs(currentIndicatorPos - index) < 0.5f
                val contentColor = if (isNearIndicator) Color(0xFF0088FF) else Color.White

                Column(
                    modifier = Modifier
                        .clip(Capsule())
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                            onClick = { selectedTab = index }
                        )
                        .fillMaxHeight()
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = lerp(1f, scaleXVal, 0.35f)
                            scaleY = lerp(1f, scaleYVal, 0.35f)
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flight,
                        contentDescription = title,
                        tint = contentColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = title,
                        color = contentColor,
                        fontSize = 12.sp,
                        fontWeight = if (isNearIndicator) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveLiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(currentIndicatorPos: Float, scaleX: Float, scaleY: Float) -> Unit
) {
    val isLightTheme = !isSystemInDarkTheme()
    val containerColor = if (isLightTheme) {
        Color(0xFFFAFAFA).copy(alpha = 0.4f)
    } else {
        Color(0xFF121212).copy(alpha = 0.45f)
    }
    val pressedScale = 78f / 56f
    val scope = rememberCoroutineScope()

    val tabPosition = remember { Animatable(selectedTabIndex().toFloat()) }
    val pressProgress = remember { Animatable(0f) }
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }
    val panelOffset = remember { Animatable(0f) }

    fun pressGlass() {
        scope.launch {
            launch { pressProgress.animateTo(1f, spring(1f, 1000f, 0.001f)) }
            launch { scaleXAnim.animateTo(pressedScale, spring(0.6f, 250f, 0.001f)) }
            launch { scaleYAnim.animateTo(pressedScale, spring(0.7f, 250f, 0.001f)) }
        }
    }

    fun releaseGlass() {
        scope.launch {
            launch { pressProgress.animateTo(0f, spring(1f, 1000f, 0.001f)) }
            launch { scaleXAnim.animateTo(1f, spring(0.6f, 250f, 0.001f)) }
            launch { scaleYAnim.animateTo(1f, spring(0.7f, 250f, 0.001f)) }
        }
    }

    LaunchedEffect(selectedTabIndex()) {
        val target = selectedTabIndex().toFloat()
        pressGlass()
        tabPosition.animateTo(
            targetValue = target,
            animationSpec = spring(0.55f, 320f, 0.001f)
        )
        releaseGlass()
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val maxWidthPx = constraints.maxWidth.toFloat()
        val tabWidthPx = (maxWidthPx - with(density) { 8f.dp.toPx() }) / tabsCount
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

        val currentPanelOffset by remember {
            derivedStateOf {
                val fraction = (panelOffset.value / maxWidthPx.coerceAtLeast(1f)).fastCoerceIn(-1f, 1f)
                with(density) { 4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
            }
        }

        // 1. Khung kính chính của thanh dock
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = currentPanelOffset
                    val scale = lerp(1f, 1f + with(density) { 16f.dp.toPx() } / size.width.coerceAtLeast(1f), pressProgress.value)
                    scaleX = scale
                    scaleY = scale
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(8f.dp.toPx())
                        lens(24f.dp.toPx(), 24f.dp.toPx())
                    },
                    onDrawSurface = {
                        drawRect(containerColor)
                    }
                )
                .height(64.dp)
                .fillMaxWidth()
        )

        // 2. Viên kính trượt có scaleX (0.6f, 250f) và scaleY (0.7f, 250f) chuẩn tác giả
        Box(
            modifier = Modifier
                .padding(start = 4.dp)
                .graphicsLayer {
                    val pos = tabPosition.value
                    translationX = if (isLtr) {
                        pos * tabWidthPx + currentPanelOffset
                    } else {
                        size.width - (pos + 1f) * tabWidthPx + currentPanelOffset
                    }
                    scaleX = scaleXAnim.value
                    scaleY = scaleYAnim.value
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        val p = pressProgress.value
                        lens(24f.dp.toPx() * p, 24f.dp.toPx() * p, chromaticAberration = true)
                    },
                    highlight = {
                        Highlight.Default.copy(alpha = pressProgress.value)
                    },
                    shadow = {
                        Shadow(alpha = pressProgress.value)
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 4f.dp * pressProgress.value,
                            alpha = pressProgress.value
                        )
                    },
                    onDrawSurface = {
                        val p = pressProgress.value
                        drawRect(
                            if (isLightTheme) Color.White.copy(alpha = 0.45f * (1f - p * 0.6f))
                            else Color.White.copy(alpha = 0.16f * (1f - p * 0.6f))
                        )
                    }
                )
                .height(56.dp)
                .width(with(density) { tabWidthPx.toDp() })
        )

        // 3. Lớp bắt cử chỉ nhấn giữ & kéo ngang
        Box(
            modifier = Modifier
                .height(64.dp)
                .fillMaxWidth()
                .pointerInput(tabsCount, tabWidthPx, isLtr) {
                    detectTapGestures(
                        onPress = {
                            pressGlass()
                            tryAwaitRelease()
                            releaseGlass()
                        }
                    )
                }
                .pointerInput(tabsCount, tabWidthPx, isLtr) {
                    var dragStartTab = tabPosition.value
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragStartTab = tabPosition.value
                            pressGlass()
                        },
                        onDragEnd = {
                            val nearestIndex = tabPosition.value
                                .roundToInt()
                                .coerceIn(0, tabsCount - 1)
                            onTabSelected(nearestIndex)
                            scope.launch {
                                panelOffset.animateTo(0f, spring(1f, 300f, 0.5f))
                                tabPosition.animateTo(nearestIndex.toFloat(), spring(1f, 1000f, 0.001f))
                                releaseGlass()
                            }
                        },
                        onDragCancel = {
                            val nearestIndex = tabPosition.value
                                .roundToInt()
                                .coerceIn(0, tabsCount - 1)
                            scope.launch {
                                panelOffset.animateTo(0f, spring(1f, 300f, 0.5f))
                                tabPosition.animateTo(nearestIndex.toFloat(), spring(1f, 1000f, 0.001f))
                                releaseGlass()
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val deltaTabs = dragAmount / tabWidthPx.coerceAtLeast(1f) * if (isLtr) 1f else -1f
                            val nextPos = (dragStartTab + deltaTabs).coerceIn(0f, (tabsCount - 1).toFloat())
                            dragStartTab = nextPos
                            scope.launch {
                                tabPosition.snapTo(nextPos)
                                panelOffset.snapTo(panelOffset.value + dragAmount)
                            }
                        }
                    )
                }
        )

        // 4. Nội dung các tab nằm trên cùng (không bị viên kính che mất)
        Row(
            modifier = Modifier
                .graphicsLayer { translationX = currentPanelOffset }
                .height(64.dp)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content(tabPosition.value, scaleXAnim.value, scaleYAnim.value)
        }
    }
}
