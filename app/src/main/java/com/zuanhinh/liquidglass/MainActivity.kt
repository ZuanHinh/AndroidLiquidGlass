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
        // Nền phía sau để kính lỏng khúc xạ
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

        // Thanh Dock Liquid Glass đặt dưới cùng
        InteractiveLiquidBottomTabs(
            selectedTabIndex = { selectedTab },
            onTabSelected = { selectedTab = it },
            backdrop = backdrop,
            tabsCount = tabs.size,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth()
        ) { currentIndicatorPos, pressScale ->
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
                            scaleX = pressScale
                            scaleY = pressScale
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flight,
                        contentDescription = title,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp)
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
    content: @Composable RowScope.(currentIndicatorPos: Float, pressScale: Float) -> Unit
) {
    val isLightTheme = !isSystemInDarkTheme()
    val containerColor = if (isLightTheme) {
        Color(0xFFFAFAFA).copy(alpha = 0.35f)
    } else {
        Color(0xFF121212).copy(alpha = 0.42f)
    }
    val scope = rememberCoroutineScope()

    val tabPosition = remember { Animatable(selectedTabIndex().toFloat()) }
    val pressProgress = remember { Animatable(0f) }
    val panelOffset = remember { Animatable(0f) }

    LaunchedEffect(selectedTabIndex()) {
        tabPosition.animateTo(
            targetValue = selectedTabIndex().toFloat(),
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f)
        )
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

        val itemScale = lerp(1f, 1.12f, pressProgress.value)

        // 1. Khung kính nền của thanh dock
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = currentPanelOffset
                    val scale = lerp(1f, 1f + with(density) { 14f.dp.toPx() } / size.width.coerceAtLeast(1f), pressProgress.value)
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
                    onDrawSurface = { drawRect(containerColor) }
                )
                .height(68.dp)
                .fillMaxWidth()
        )

        // 2. Viên kính trượt có thể chạm giữ phồng lên và kéo ngang giữa các tab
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
                    scaleX = itemScale
                    scaleY = itemScale
                }
                .pointerInput(tabsCount, tabWidthPx, isLtr) {
                    detectTapGestures(
                        onPress = {
                            scope.launch {
                                pressProgress.animateTo(1f, spring(0.65f, 400f))
                            }
                            tryAwaitRelease()
                            scope.launch {
                                pressProgress.animateTo(0f, spring(0.75f, 350f))
                            }
                        }
                    )
                }
                .pointerInput(tabsCount, tabWidthPx, isLtr) {
                    var dragStartTab = tabPosition.value
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragStartTab = tabPosition.value
                            scope.launch {
                                pressProgress.animateTo(1f, spring(0.65f, 400f))
                            }
                        },
                        onDragEnd = {
                            val nearestIndex = tabPosition.value
                                .roundToInt()
                                .coerceIn(0, tabsCount - 1)
                            onTabSelected(nearestIndex)
                            scope.launch {
                                pressProgress.animateTo(0f, spring(0.75f, 350f))
                                panelOffset.animateTo(0f, spring(0.7f, 320f))
                                tabPosition.animateTo(
                                    nearestIndex.toFloat(),
                                    spring(0.7f, 340f)
                                )
                            }
                        },
                        onDragCancel = {
                            val nearestIndex = tabPosition.value
                                .roundToInt()
                                .coerceIn(0, tabsCount - 1)
                            scope.launch {
                                pressProgress.animateTo(0f, spring(0.75f, 350f))
                                panelOffset.animateTo(0f, spring(0.7f, 320f))
                                tabPosition.animateTo(
                                    nearestIndex.toFloat(),
                                    spring(0.7f, 340f)
                                )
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
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        lens(
                            14f.dp.toPx() * (0.25f + 0.75f * pressProgress.value),
                            14f.dp.toPx() * (0.25f + 0.75f * pressProgress.value),
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        Highlight.Default.copy(alpha = 0.35f + 0.65f * pressProgress.value)
                    },
                    shadow = {
                        Shadow(alpha = 0.2f + 0.8f * pressProgress.value)
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 4f.dp * (0.3f + 0.7f * pressProgress.value),
                            alpha = 0.25f + 0.75f * pressProgress.value
                        )
                    },
                    onDrawSurface = {
                        drawRect(
                            if (isLightTheme) Color.White.copy(alpha = 0.45f * (1f - pressProgress.value * 0.45f))
                            else Color.White.copy(alpha = 0.18f * (1f - pressProgress.value * 0.45f))
                        )
                    }
                )
                .height(60.dp)
                .width(with(density) { tabWidthPx.toDp() })
        )

        // 3. Hàng đề mục (icon + tên tab) nằm trên cùng để không bị viên kính che mất
        Row(
            modifier = Modifier
                .graphicsLayer { translationX = currentPanelOffset }
                .height(68.dp)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content(tabPosition.value, itemScale)
        }
    }
}
