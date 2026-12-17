package com.echoguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoguard.app.core.domain.TaskCategory
import com.echoguard.app.core.domain.WatchTask
import com.echoguard.app.state.EchoGuardRepository
import com.echoguard.app.ui.components.EchoCard
import com.echoguard.app.ui.components.EchoSectionHeader
import com.echoguard.app.ui.components.Motif
import com.echoguard.app.ui.components.PixelIcon
import com.echoguard.app.ui.components.DayNightButton
import com.echoguard.app.ui.components.PixelFrame
import com.echoguard.app.ui.components.RiverScene
import com.echoguard.app.ui.theme.EchoTheme
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    state: EchoGuardRepository.UiState,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    notificationsEnabled: Boolean = true,
    microphoneDenied: Boolean = false,
    onOpenMicrophoneSettings: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onToggleMonitoring: () -> Unit,
    onReplay5s: () -> Unit,
    onCameraOcrClick: () -> Unit,
    onGalleryOcrClick: () -> Unit,
    onDismissOcrResult: () -> Unit,
    onAddTask: (String, TaskCategory, Int?) -> Unit,
    onUpdateTask: (String, String, TaskCategory, Int?) -> Unit = { _, kw, cat, ttl -> onAddTask(kw, cat, ttl) },
    onToggleTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onRetryModels: () -> Unit = {},
    onResetTaskReview: (String) -> Unit = {},
) {
    val c = EchoTheme.colors
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = state.tasks.firstOrNull { it.id == editingId }
    var confirmStop by rememberSaveable { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val targets = listeningTargets(state.tasks, state.scenarioControl, now)
    val firstTask = state.tasks.isEmpty()
    val largeText = LocalDensity.current.fontScale > 1.25f
    val listening = state.isMonitoring
    val showOcr = !state.isOcrRunning && (state.pendingOcrCandidates.isNotEmpty() || state.lastOcrRawText.isNotBlank())
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val add: (String, TaskCategory, Int?) -> Unit = { word, category, minutes ->
        onAddTask(word, category, minutes)
        scope.launch { list.scrollToItem(0) }
    }
    val toggle: () -> Unit = {
        if (listening && state.recentEvents.isNotEmpty()) confirmStop = true else onToggleMonitoring()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(), state = list,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (largeText) 8.dp else 14.dp)
        ) {
            item("header") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PixelIcon(Motif.Lantern, modifier = Modifier.size(30.dp, 36.dp))
                    PixelIcon(Motif.Seal, modifier = Modifier.size(58.dp, 28.dp), description = "听界")
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End)) {
                        val micColor = if (listening) c.emerald else c.textSecondary
                        Icon(if (listening) Icons.Rounded.Mic else Icons.Rounded.MicOff, null,
                            Modifier.size(17.dp), tint = micColor)
                        val micStatus = if (listening) "麦克风已开启" else "麦克风已关闭"
                        Text(if (largeText) micStatus.removePrefix("麦克风") else micStatus,
                            modifier = Modifier.clearAndSetSemantics { contentDescription = micStatus },
                            color = micColor, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    DayNightButton(isDarkTheme, onToggleTheme)
                }
            }
            if (microphoneDenied && !listening) item {
                ActionNotice("需要麦克风权限才能监听", "打开权限设置", onOpenMicrophoneSettings)
            }
            if (!state.areModelsReady) item("models") {
                if (state.modelLoadFailed) {
                    ActionNotice(state.modelStatusMessage, "重新加载", onRetryModels)
                } else {
                    val percent = state.modelInstallPercent.coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("正在准备离线识别 · $percent%　可先保存监听词", fontSize = 13.sp, color = c.textSecondary)
                        LinearProgressIndicator(progress = { percent / 100f },
                            modifier = Modifier.fillMaxWidth(), color = c.accent, trackColor = c.divider)
                    }
                }
            }
            if (listening && !notificationsEnabled) item {
                ActionNotice("通知已关闭，锁屏时可能错过提醒", "开启通知", onOpenNotificationSettings)
            }
            if (targets.blocked.isNotEmpty()) item {
                ActionNotice("有 ${targets.blocked.size} 个监听词的类别已关闭", "去设置", onOpenSettings)
            }
            item("monitor") {
                MonitorPanel(state, targets.active.size, firstTask)
            }
            if (firstTask) {
                item("import") {
                    TicketImport(state.isOcrRunning, onCameraOcrClick, onGalleryOcrClick)
                }
                item("compose") {
                    EchoCard(contentPadding = PaddingValues(14.dp)) {
                        TaskComposer(state = state, inline = true, onSave = add)
                    }
                }
            } else {
                item("tasks") {
                    EchoSectionHeader(title = "监听词", trailing = {
                        if (!state.isOcrRunning) {
                            IconButton(onClick = onCameraOcrClick) {
                                PixelIcon(Motif.Camera, c.accent, Modifier.size(22.dp), "拍照识别")
                            }
                            IconButton(onClick = onGalleryOcrClick) {
                                PixelIcon(Motif.Gallery, c.accent, Modifier.size(22.dp), "相册导入")
                            }
                        }
                        TextButton(onClick = { editingId = null; showEditor = true }) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(20.dp))
                            Text("添加", fontSize = 15.sp)
                        }
                    })
                }
                if (state.isOcrRunning) item("import") {
                    TicketImport(true, onCameraOcrClick, onGalleryOcrClick)
                }
                items(state.tasks, key = { "task:${it.id}" }) { task ->
                    TaskTicket(task, listening, task in targets.active, task in targets.blocked,
                        prominent = task == targets.active.firstOrNull(),
                        onEdit = { editingId = task.id; showEditor = true },
                        onToggle = { onToggleTask(task.id) },
                        onReset = { onResetTaskReview(task.id) },
                        onFinish = { onRemoveTask(task.id) })
                }
            }
            if (firstTask && !listening) item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(enabled = state.areModelsReady, onClick = toggle) {
                        Text("仅收听环境声")
                    }
                }
            }
        }
        if (listening || !firstTask) {
            ListeningControls(state, targets.active.size, toggle, onReplay5s)
        }
    }

    if (confirmStop && listening) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("停止监听？") },
            text = { Text("本次提醒和回放音频会清空，监听词会保留到设定的结束时间。") },
            confirmButton = { TextButton(onClick = { confirmStop = false; onToggleMonitoring() }) { Text("停止并清空") } },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text("继续监听") } }
        )
    }
    LaunchedEffect(editingId, editing == null, listening) {
        if (editingId != null && editing == null) showEditor = false
        if (!listening) confirmStop = false
    }
    if (showEditor && (editingId == null || editing != null)) {
        TaskSheet(if (editing == null) "添加监听词" else "修改监听词", onDismiss = { showEditor = false }) {
            TaskComposer(state, initial = editing, focusOnOpen = editing == null) { word, category, ttl ->
                if (editing == null) add(word, category, ttl)
                else onUpdateTask(editing.id, word, category, ttl)
                showEditor = false
            }
        }
    } else if (showOcr) {
        TaskSheet("核对票据", onDismiss = onDismissOcrResult) {
            TaskComposer(state, candidates = state.pendingOcrCandidates, rawText = state.lastOcrRawText,
                onSaveAndContinue = add) { word, category, ttl ->
                add(word, category, ttl)
                onDismissOcrResult()
            }
        }
    }
}

@Composable
private fun ActionNotice(message: String, action: String, onAction: () -> Unit) {
    val c = EchoTheme.colors
    Surface(shape = PixelFrame, color = c.amberSoft) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, Modifier.weight(1f).padding(vertical = 10.dp), fontSize = 14.sp, color = c.textPrimary)
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun MonitorPanel(state: EchoGuardRepository.UiState, count: Int, firstTask: Boolean) {
    val c = EchoTheme.colors
    val listening = state.isMonitoring
    val title = when {
        listening && count > 0 -> "监听中 · $count 项"
        listening -> "仅听环境声"
        firstTask -> "想听到什么？"
        count == 0 -> "监听词未启用"
        else -> "$count 项待监听"
    }
    val subtitle = state.livePartialSubtitle.ifBlank { state.subtitles.firstOrNull()?.text.orEmpty() }
    Surface(Modifier.fillMaxWidth(), shape = PixelFrame, color = c.console,
        border = BorderStroke(1.dp, c.cardBorder)) {
        Column {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val scale = LocalDensity.current.fontScale
                val compact = maxWidth < (320 * scale).dp
                if (!firstTask || listening || maxWidth < (245 * scale).dp) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(if (compact && listening && count > 0) "监听 $count 项" else title,
                                color = c.onConsole, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
                            if (listening) SignalTrace(state.waveformBars, c.signal, compact)
                            else Text(when {
                                firstTask -> "本机缓存 15 秒"
                                count == 0 -> "请启用或添加监听词"
                                else -> "点击下方开始监听"
                            }, color = c.consoleMuted, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                        if (this@BoxWithConstraints.maxWidth >= (180 * scale).dp) {
                            RiverScene(Modifier.fillMaxWidth(if (compact) .38f else .46f).aspectRatio(2.4f))
                        }
                    }
                } else {
                    RiverScene(Modifier.fillMaxWidth().aspectRatio(200f / 76f))
                    Column(Modifier.padding(start = if (compact) 10.dp else 14.dp, top = if (compact) 5.dp else 9.dp)) {
                        Text(title, color = c.textPrimary, fontSize = if (compact) 16.sp else 20.sp,
                            lineHeight = if (compact) 20.sp else 25.sp, fontWeight = FontWeight.Bold)
                        Text(if (compact) "本机缓存 15 秒" else "离线识别 · 缓存 15 秒", color = c.textSecondary,
                            fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }
            if (listening) {
                Column(Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    SelectionContainer {
                        Text(subtitle.ifBlank { "等待语音…" }, maxLines = 3, overflow = TextOverflow.Ellipsis,
                            color = if (subtitle.isBlank()) c.consoleMuted else c.onConsole,
                            fontSize = 17.sp, lineHeight = 24.sp)
                    }
                    LinearProgressIndicator(
                        progress = { (state.bufferedSeconds / 15f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = c.signal, trackColor = c.onConsole.copy(alpha = .15f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(listOfNotNull(state.inputRouteLabel, state.bluetoothStatus.deviceName.takeIf {
                            state.bluetoothStatus.connected
                        }).filter(String::isNotBlank).joinToString(" · "), Modifier.weight(1f),
                            color = c.consoleMuted, fontSize = 13.sp, lineHeight = 19.sp)
                        Text("已缓存 ${state.bufferedSeconds.toInt().coerceIn(0, 15)} 秒",
                            fontSize = 13.sp, color = c.signal)
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalTrace(samples: List<Float>, color: androidx.compose.ui.graphics.Color, compact: Boolean = false) {
    Canvas(Modifier.width(if (compact) 88.dp else 108.dp).height(if (compact) 12.dp else 18.dp)) {
        val step = size.width / samples.size.coerceAtLeast(1)
        samples.forEachIndexed { i, value ->
            val h = size.height * value.coerceIn(.1f, 1f)
            drawRect(color, Offset(i * step, center.y - h/2), Size(step * .7f, h))
        }
    }
}

@Composable
private fun TaskTicket(
    task: WatchTask, listening: Boolean, enabled: Boolean, blocked: Boolean, prominent: Boolean,
    onEdit: () -> Unit, onToggle: () -> Unit, onReset: () -> Unit, onFinish: () -> Unit
) {
    val c = EchoTheme.colors
    var menu by remember { mutableStateOf(false) }
    val expiry = remember(task.expiresAtMs, java.time.LocalDate.now()) {
        task.expiresAtMs?.let { formatDeadline(it) } ?: "长期有效"
    }
    val status = when {
        task.isExpired() -> "已到期"
        blocked -> "类别已关闭"
        !task.isActive -> "已暂停"
        !listening -> "等待开始"
        task.manualReviewOnly -> "仅提示核对"
        else -> "监听中"
    }
    val ink = if (enabled) c.textPrimary else c.textSecondary
    val mark = when {
        blocked || (enabled && listening && task.manualReviewOnly) -> c.amber
        enabled && listening -> c.emerald
        else -> c.textMuted
    }
    Surface(Modifier.fillMaxWidth(), color = c.cardBg,
        shape = PixelFrame, border = BorderStroke(1.dp, if (prominent && listening) c.emerald else c.cardBorder)) {
        Column {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PixelIcon(task.category.motif, mark, Modifier.size(18.dp))
                Text(task.category.shortLabel, Modifier.weight(1f).padding(horizontal = 6.dp),
                    color = c.textSecondary, fontSize = 14.sp)
                Surface(shape = PixelFrame, color = mark.copy(alpha = .09f)) {
                    Text(status, Modifier.padding(horizontal = 9.dp, vertical = 4.dp), color = mark,
                        fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Rounded.MoreHoriz, "管理 ${task.keyword}", tint = ink)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("编辑内容和时长") }, onClick = { menu = false; onEdit() })
                        if (task.manualReviewOnly) DropdownMenuItem(text = { Text("恢复自动提醒") },
                            onClick = { menu = false; onReset() })
                    }
                }
            }
            val large = prominent && task.keyword.length <= 7 && LocalDensity.current.fontScale <= 1.3f
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(onClickLabel = "编辑监听词", onClick = onEdit)
                .padding(start = 18.dp, end = 18.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(task.keyword, Modifier.weight(1f),
                    fontSize = if (large) 46.sp else 25.sp, lineHeight = if (large) 54.sp else 34.sp,
                    fontWeight = FontWeight.Bold, color = ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (large && task.keyword.length <= 3 && LocalDensity.current.fontScale <= 1.1f) {
                    PixelIcon(Motif.Cloud, c.cardBorder, Modifier.size(70.dp, 26.dp))
                }
            }
            Canvas(Modifier.fillMaxWidth().height(12.dp)) {
                drawLine(mark.copy(alpha = .32f), Offset(12.dp.toPx(), center.y),
                    Offset(size.width - 12.dp.toPx(), center.y), strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                drawCircle(c.bgBase, size.height / 2, Offset(0f, center.y))
                drawCircle(c.bgBase, size.height / 2, Offset(size.width, center.y))
            }
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, null, Modifier.size(17.dp), tint = c.textSecondary)
                Text(expiry, Modifier.weight(1f).padding(start = 6.dp), color = c.textSecondary, fontSize = 14.sp)
                TextButton(onClick = onToggle, modifier = Modifier.semantics {
                    contentDescription = (if (task.isActive) "暂停 " else "启用 ") + task.keyword
                }) {
                    Text(if (task.isActive) "暂停" else "启用", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onFinish, modifier = Modifier.semantics {
                    contentDescription = "结束 " + task.keyword
                }) {
                    Text("结束", color = c.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun TicketImport(busy: Boolean, camera: () -> Unit, gallery: () -> Unit) {
    val c = EchoTheme.colors
    if (busy) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("正在本机识别票据…", color = c.textSecondary)
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple("拍照识别", Motif.Camera, camera),
                Triple("相册导入", Motif.Gallery, gallery)).forEach { (label, icon, action) ->
                OutlinedButton(onClick = action, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = PixelFrame, contentPadding = PaddingValues(6.dp),
                    border = BorderStroke(1.dp, c.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = c.cardBg)) {
                    PixelIcon(icon, c.accent, Modifier.size(21.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(label, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun ListeningControls(
    state: EchoGuardRepository.UiState, count: Int, toggle: () -> Unit, replay: () -> Unit
) {
    val c = EchoTheme.colors
    val playing = state.activePlaybackTag == "last5s"
    Surface(color = c.surfaceNav) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            val scale = LocalDensity.current.fontScale
            val stacked = state.isMonitoring && maxWidth < (170 * scale + 40).dp
            val showIcons = stacked || maxWidth >= (150 * scale + 96).dp
            val buttons: @Composable (Modifier) -> Unit = { size ->
                if (state.isMonitoring) {
                    Button(onClick = replay, enabled = playing || state.bufferedSeconds > 0f,
                        shape = PixelFrame, modifier = size.heightIn(min = 52.dp),
                        contentPadding = PaddingValues(8.dp)) {
                        if (showIcons) {
                            Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.Replay, null, Modifier.size(21.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(replayLabel(playing, state.bufferedSeconds), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = toggle, modifier = size.heightIn(min = 52.dp),
                        contentPadding = PaddingValues(8.dp), shape = PixelFrame) {
                        if (showIcons) {
                            Icon(Icons.Rounded.Stop, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("停止监听", fontSize = 16.sp)
                    }
                } else {
                    Button(onClick = toggle, enabled = state.areModelsReady, modifier = size.heightIn(min = 52.dp),
                        shape = PixelFrame) {
                        Icon(Icons.Rounded.Mic, null, Modifier.size(21.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (count > 0) "开始监听" else "仅开启环境拾音", fontSize = 16.sp)
                    }
                }
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { buttons(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { buttons(Modifier.weight(1f)) }
            }
        }
    }
}
