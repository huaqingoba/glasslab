package com.glasslab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GlassLabApp() }
    }
}

private val PanelBg = Color(0xCC0F1116)
private val PanelText = Color(0xFFEEEEEE)

@Composable
fun GlassLabApp() {
    val state = remember { GlassLabState() }
    val root = remember { RootInfo() }
    var menuOpen by remember { mutableStateOf(false) }
    var dialogOpen by remember { mutableStateOf(false) }
    var floatSel by remember { mutableStateOf(0) }
    var navSel by remember { mutableStateOf(0) }
    var sw1 by remember { mutableStateOf(false) }
    var sw2 by remember { mutableStateOf(true) }
    val scroll = rememberScrollState()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    CompositionLocalProvider(LocalRootInfo provides root) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0D12))
                .onGloballyPositioned {
                    root.size = it.size
                    root.pos = it.positionInRoot()
                }
        ) {
            // 切换皮肤 / 引擎时整屏交叉淡入淡出（保留滚动位置），配合缩放微动
            Crossfade(targetState = state.skin to state.engine, animationSpec = tween(420), label = "skinCrossfade") { pair ->
                CompositionLocalProvider(LocalSkin provides pair.first) {
                    Box(Modifier.fillMaxSize()) {
            // 整屏背景
            Canvas(Modifier.fillMaxSize()) {
                drawScene(size.width, size.height)
            }

            // 主滚动内容
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 14.dp)
                    .padding(top = 12.dp, bottom = 250.dp)
            ) {
                TopBar(state, onMenu = { menuOpen = !menuOpen })
                Spacer(Modifier.height(16.dp))
                HeroCard(state)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("基础列表", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("打开对话框", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp,
                        modifier = Modifier.clickable { dialogOpen = true }.padding(6.dp))
                }
                Spacer(Modifier.height(10.dp))
                AnimatedItem(entered, index = 0) {
                    ListCard(state, "✈️", "飞行模式", "关闭后恢复蜂窝与 Wi-Fi") { Switch(sw1, { sw1 = it }) }
                }
                Spacer(Modifier.height(12.dp))
                AnimatedItem(entered, index = 1) {
                    ListCard(state, "🌙", "深色模式", "跟随系统") { Switch(sw2, { sw2 = it }) }
                }
                Spacer(Modifier.height(12.dp))
                AnimatedItem(entered, index = 2) {
                    ListCard(state, "🔔", "通知与状态栏", "横幅、锁屏通知、图标") {
                        Text("›", color = Color(0xFF33383F), fontSize = 22.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "悬浮工具条",
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
                FloatingBar(state, floatSel) { floatSel = it }
                Spacer(Modifier.height(18.dp))
                ReorderableCard(state)
                Spacer(Modifier.height(18.dp))
                MotionCard(state)
                Spacer(Modifier.height(18.dp))
                ControlPanel(state)
            }

            // 底部 dock：迷你条 + 底栏 + 搜索
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniPlayer(state)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassBox(
                        modifier = Modifier.weight(1f).height(76.dp),
                        radius = LocalSkin.current.radius.dp,
                        state = state,
                        surface = Surface.NavBar
                    ) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val items = listOf("首页" to "home", "云端" to "cloud", "本地" to "music")
                            items.forEachIndexed { i, (label, icon) ->
                                val on = navSel == i
                                val tint = if (on) LocalSkin.current.accentColor else Color(0xFF1D1D22)
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(999.dp))
                                        .background(if (on) LocalSkin.current.accentColor.copy(alpha = 0.16f) else Color.Transparent)
                                        .clickable { navSel = i }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    IconGlyph(icon, tint, Modifier.size(22.dp))
                                    Spacer(Modifier.height(3.dp))
                                    Text(label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    GlassBox(
                        modifier = Modifier.size(76.dp),
                        radius = 999.dp,
                        state = state,
                        surface = Surface.Search
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            IconGlyph("search", Color(0xFF111111), Modifier.size(26.dp))
                        }
                    }
                }
            }

            // 弹出菜单（从按钮位置弹性长出）
            AnimatedVisibility(
                visible = menuOpen,
                enter = scaleIn(
                    initialScale = 0.85f, transformOrigin = TransformOrigin(1f, 0f),
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f)
                ) + fadeIn(tween(140)),
                exit = scaleOut(
                    targetScale = 0.9f, transformOrigin = TransformOrigin(1f, 0f),
                    animationSpec = tween(130)
                ) + fadeOut(tween(120)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    Modifier.fillMaxSize().clickable { menuOpen = false }
                ) {
                    GlassBox(
                        modifier = Modifier.align(Alignment.TopEnd)
                            .padding(top = 64.dp, end = 14.dp)
                            .width(200.dp),
                        radius = 20.dp,
                        state = state,
                        surface = Surface.Menu
                    ) {
                        Column(Modifier.fillMaxWidth().padding(8.dp)) {
                            listOf("📋  复制链接", "⭐  收藏", "🔗  分享", "🗑  删除").forEach {
                                Text(
                                    it, color = Color(0xFF111111), fontSize = 14.sp,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                        .clickable { menuOpen = false }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 对话框（弹性缩放 + 淡入淡出）
            AnimatedVisibility(
                visible = dialogOpen,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    Modifier.fillMaxSize().background(Color(0x47000000)).clickable { dialogOpen = false },
                    contentAlignment = Alignment.Center
                ) {
                    val dialogScale by animateFloatAsState(
                        targetValue = if (dialogOpen) 1f else 0.88f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
                        label = "dialogScale"
                    )
                    GlassBox(
                        modifier = Modifier.width(310.dp).graphicsLayer {
                            scaleX = dialogScale
                            scaleY = dialogScale
                        },
                        radius = 26.dp,
                        state = state,
                        surface = Surface.Dialog
                    ) {
                        Column(Modifier.fillMaxWidth().padding(22.dp)) {
                            Text("启用材质实验", color = Color(0xFF111111), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "切换皮肤、引擎与参数会实时生效。这是浮层对话框，在注入场景下会降级为纯色表面。",
                                color = Color(0xFF3E4654), fontSize = 13.sp, lineHeight = 20.sp
                            )
                            Spacer(Modifier.height(18.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    Modifier.weight(1f).clip(RoundedCornerShape(999.dp))
                                        .background(Color(0x2E787880)).clickable { dialogOpen = false }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text("取消", color = Color(0xFF111111), fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                                Box(
                                    Modifier.weight(1f).clip(RoundedCornerShape(999.dp))
                                        .background(LocalSkin.current.accentColor).clickable { dialogOpen = false }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text("好", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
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
}

/* ————————————————— 组件 ————————————————— */

@Composable
private fun TopBar(state: GlassLabState, onMenu: () -> Unit) {
    GlassBox(
        modifier = Modifier.fillMaxWidth().height(60.dp),
        radius = 999.dp,
        state = state,
        surface = Surface.TopBar
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(LocalSkin.current.accentColor),
                contentAlignment = Alignment.Center
            ) { Text("E", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("材质实验室", color = Color(0xFF111111), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("${LocalSkin.current.title} · 晴 22°", color = Color(0xFF3E4654), fontSize = 11.sp)
            }
            Box(
                Modifier.clip(RoundedCornerShape(999.dp)).background(LocalSkin.current.accentColor)
                    .clickable { onMenu() }.padding(horizontal = 12.dp, vertical = 7.dp)
            ) { Text("菜单 ▾", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun HeroCard(state: GlassLabState) {
    GlassBox(
        modifier = Modifier.fillMaxWidth().height(142.dp),
        radius = LocalSkin.current.radius.dp,
        state = state,
        surface = Surface.Card
    ) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
            Text("GLASS MATERIAL LAB", color = Color(0xFF3E4654), fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("把每个表面当旋钮来调", color = Color(0xFF111111), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "皮肤 / 引擎 / 表面 / 参数 四条轴独立。选皮肤、换引擎，点任意表面拖滑杆看它单独变化。",
                color = Color(0xFF3E4654), fontSize = 12.sp, lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun ListCard(
    state: GlassLabState,
    icon: String,
    title: String,
    sub: String,
    trailing: @Composable () -> Unit,
) {
    GlassBox(
        modifier = Modifier.fillMaxWidth().height(74.dp),
        radius = LocalSkin.current.radius.dp,
        state = state,
        surface = Surface.Card
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                    .background(LocalSkin.current.accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) { Text(icon, fontSize = 20.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color(0xFF111111), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(sub, color = Color(0xFF3E4654), fontSize = 12.sp)
            }
            trailing()
        }
    }
}

@Composable
private fun FloatingBar(state: GlassLabState, sel: Int, onSel: (Int) -> Unit) {
    GlassBox(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        radius = 999.dp,
        state = state,
        surface = Surface.Floating
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
            val itemW = (maxWidth - 0.dp) / 4
            val pillOffset by animateDpAsState(
                targetValue = itemW * sel,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                label = "pillOffset"
            )
            // 滑动的选中胶囊
            Box(
                Modifier
                    .offset(x = pillOffset)
                    .width(itemW)
                    .height(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LocalSkin.current.accentColor.copy(alpha = 0.55f))
            )
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                listOf("全部", "设计", "动效", "组件").forEachIndexed { i, label ->
                    val on = sel == i
                    Box(
                        Modifier.weight(1f).height(44.dp).clickable { onSel(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (on) Color.White else Color(0xFF111111), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** 入场动画包装：淡入 + 上滑 */
@Composable
private fun AnimatedItem(visible: Boolean, index: Int, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260, delayMillis = index * 70)) +
            slideInVertically(tween(300, delayMillis = index * 70)) { it / 4 },
    ) { content() }
}

/**
 * 开源库 Reorderable（sh.calvin.reorderable）演示：长按右侧把手拖动排序，
 * 行跟随手指、其余行弹性让位，并带触感反馈。
 */
@Composable
private fun ReorderableCard(state: GlassLabState) {
    val items = remember { mutableStateListOf("✈️ 飞行模式", "🌙 深色模式", "🔔 通知", "🎨 主题") }
    val lazyListState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        items.add(to.index, items.removeAt(from.index))
        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }
    Column {
        Text(
            "拖动排序（Reorderable 开源库）",
            color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )
        GlassBox(
            modifier = Modifier.fillMaxWidth().height(228.dp),
            radius = LocalSkin.current.radius.dp,
            state = state,
            surface = Surface.Card
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(items, key = { it }) { item ->
                    ReorderableItem(reorderState, key = item) { isDragging ->
                        val scale by animateFloatAsState(
                            targetValue = if (isDragging) 1.03f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                            label = "dragScale"
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDragging) LocalSkin.current.accentColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.35f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item, color = Color(0xFF111111), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(
                                "≡",
                                color = Color(0xFF3E4654), fontSize = 20.sp,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .draggableHandle(
                                        onDragStarted = { haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                                        onDragStopped = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 动画类展示：按压回弹按钮、液态玻璃持续波动（高光扫过 + 折射呼吸）、
 * 弹性开关与滑动标签。
 */
@Composable
private fun MotionCard(state: GlassLabState) {
    val infinite = rememberInfiniteTransition(label = "liquid")
    val shift by infinite.animateFloat(
        initialValue = 0f, targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "specShift"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "breathe"
    )
    val liveParams = state.params(Surface.Card).copy(
        refraction = (state.params(Surface.Card).refraction * (0.85f + 0.3f * breathe)).roundToInt().coerceIn(0, 200)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "动效 Demo（弹簧 / 波动）",
            color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        GlassBox(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            radius = LocalSkin.current.radius.dp,
            state = state,
            surface = Surface.Card,
            specShift = shift,
            paramsOverride = liveParams
        ) {
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text("液态玻璃持续波动", color = Color(0xFF111111), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "高光滑过 + 折射率呼吸。真实玻璃的折射会随厚度和曲率变化，" +
                        "这里用无限循环动画驱动画面里的玻璃重新采样。",
                    color = Color(0xFF3E4654), fontSize = 12.sp, lineHeight = 17.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PressBounceButton("按压回弹", LocalSkin.current.accentColor) { }
                    Spacer(Modifier.width(10.dp))
                    Text("按住看缩放", color = Color(0xFF3E4654), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun PressBounceButton(label: String, color: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    Box(
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .background(color)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MiniPlayer(state: GlassLabState) {
    GlassBox(
        modifier = Modifier.fillMaxWidth().height(70.dp),
        radius = LocalSkin.current.radius.dp,
        state = state,
        surface = Surface.Mini
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(brush = Brush.linearGradient(listOf(Color(0xFF9B5CFF), Color(0xFFFF7A59))))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("正在播放", color = Color(0xFF111111), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Glass Lab · 材质演示", color = Color(0xFF3E4654), fontSize = 11.sp)
            }
            IconGlyph("play", Color(0xFF111111), Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            IconGlyph("next", Color(0xFF111111), Modifier.size(24.dp))
        }
    }
}

/* ————————————————— 控制面板 ————————————————— */

@Composable
private fun ControlPanel(state: GlassLabState) {
    val p = state.current()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(PanelBg)
            .padding(16.dp)
    ) {
        SectionLabel("皮肤 Skin")
        Chips(Skin.entries.map { it.title to (state.skin == it) }) { idx -> state.skin = Skin.entries[idx] }

        SectionLabel("材质引擎 Engine")
        Chips(Engine.entries.map { it.title to (state.engine == it) }) { idx -> state.engine = Engine.entries[idx] }

        SectionLabel("目标表面 Surface")
        Chips(Surface.entries.map { it.title to (state.target == it) }) { idx -> state.target = Surface.entries[idx] }

        Spacer(Modifier.height(6.dp))
        PanelSlider("通透度", p.translucencyPosition(), 0..100) { v -> state.set(p.withTranslucency(v)) }

        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("高级参数模式", color = PanelText, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Switch(checked = state.advanced, onCheckedChange = { state.advanced = it })
        }

        AnimatedVisibility(
            visible = state.advanced,
            enter = expandVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
        ) {
            Column {
                if (state.advanced) {
                    PanelSlider("模糊度", p.blur, 0..100) { state.set(p.copy(blur = it)) }
                    PanelSlider("背景不透明度", p.opacity, 0..100) { state.set(p.copy(opacity = it)) }
                    PanelSlider("折射强度", p.refraction, 0..200) { state.set(p.copy(refraction = it)) }
                    PanelSlider("玻璃厚度", p.thickness, 0..200) { state.set(p.copy(thickness = it)) }
                    PanelSlider("边缘高光", p.highlight, 0..200) { state.set(p.copy(highlight = it)) }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("色散", color = PanelText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Switch(checked = p.dispersion, onCheckedChange = { state.set(p.copy(dispersion = it)) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("内容一起折射", color = PanelText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Switch(checked = p.refractContent, onCheckedChange = { state.set(p.copy(refractContent = it)) })
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0x33FFFFFF))
                    .clickable { state.resetTarget() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text("恢复该表面默认", color = PanelText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.width(10.dp))
            Text(
                state.target.title + if (state.target == Surface.Global || !state.isOverridden(state.target)) " · 跟随全局" else " · 独立参数",
                color = Color(0xFF9AA4B2), fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "原理：每个控件里各有一层「背景副本」，用 AGSL 着色器按形状（圆角矩形 SDF）计算法线与边缘衰减，" +
                "以位移后的坐标重新采样，再叠染色、高光与边缘环。折射强度 = 位移像素，厚度 = 折射带宽，色散 = 三通道不同位移量。",
            color = Color(0xFF8C97A6), fontSize = 11.sp, lineHeight = 16.sp
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text, color = Color(0x99EEEEEE), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
    )
}

@Composable
private fun Chips(items: List<Pair<String, Boolean>>, onClick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(3).forEachIndexed { rowIdx, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEachIndexed { colIdx, (label, on) ->
                    val idx = rowIdx * 3 + colIdx
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(if (on) Color.White else Color.Transparent)
                            .clickable { onClick(idx) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(label, color = if (on) Color(0xFF111111) else PanelText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelSlider(title: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Column(Modifier.padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = PanelText, fontSize = 12.sp, modifier = Modifier.width(96.dp))
            Slider(
                value = value.toFloat(),
                onValueChange = { onChange(it.roundToInt()) },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                modifier = Modifier.weight(1f)
            )
            Text(value.toString(), color = Color(0xCCEEEEEE), fontSize = 12.sp, modifier = Modifier.width(34.dp))
        }
    }
}

/* ————————————————— 图标 ————————————————— */

@Composable
private fun IconGlyph(kind: String, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (kind) {
            "home" -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.06f)
                    lineTo(w * 0.04f, h * 0.46f)
                    lineTo(w * 0.18f, h * 0.46f)
                    lineTo(w * 0.18f, h * 0.94f)
                    lineTo(w * 0.43f, h * 0.94f)
                    lineTo(w * 0.43f, h * 0.62f)
                    lineTo(w * 0.57f, h * 0.62f)
                    lineTo(w * 0.57f, h * 0.94f)
                    lineTo(w * 0.82f, h * 0.94f)
                    lineTo(w * 0.82f, h * 0.46f)
                    lineTo(w * 0.96f, h * 0.46f)
                    close()
                }
                drawPath(p, tint)
            }
            "cloud" -> {
                drawCircle(tint, radius = w * 0.20f, center = Offset(w * 0.34f, h * 0.52f))
                drawCircle(tint, radius = w * 0.26f, center = Offset(w * 0.56f, h * 0.44f))
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.76f, h * 0.58f))
                drawRect(tint, topLeft = Offset(w * 0.30f, h * 0.58f), size = Size(w * 0.50f, h * 0.26f))
            }
            "music" -> {
                drawCircle(tint, radius = w * 0.15f, center = Offset(w * 0.30f, h * 0.78f))
                drawRect(tint, topLeft = Offset(w * 0.41f, h * 0.14f), size = Size(w * 0.09f, h * 0.66f))
                drawRect(tint, topLeft = Offset(w * 0.41f, h * 0.14f), size = Size(w * 0.36f, h * 0.10f))
                drawRect(tint, topLeft = Offset(w * 0.68f, h * 0.14f), size = Size(w * 0.09f, h * 0.24f))
            }
            "play" -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.10f)
                    lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.24f, h * 0.90f)
                    close()
                }
                drawPath(p, tint)
            }
            "next" -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.14f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.14f, h * 0.86f)
                    close()
                }
                drawPath(p, tint)
                drawRect(tint, topLeft = Offset(w * 0.68f, h * 0.14f), size = Size(w * 0.12f, h * 0.72f))
            }
            "search" -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.28f,
                    center = Offset(w * 0.44f, h * 0.44f),
                    style = Stroke(width = w * 0.10f)
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.66f, h * 0.66f),
                    end = Offset(w * 0.92f, h * 0.92f),
                    strokeWidth = w * 0.10f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
