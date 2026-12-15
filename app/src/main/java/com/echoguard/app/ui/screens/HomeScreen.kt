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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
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
import com.echoguard.app.ui.components.EchoStatusDot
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
    val orderedTasks = targets.active + state.tasks.filterNot { it in targets.active }
    val firstTask = state.tasks.isEmpty()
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item("header") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.GraphicEq, null, Modifier.size(28.dp), tint = c.accent)
                    Text("听界", fontSize = 23.sp, color = c.textPrimary, fontWeight = FontWeight.Bold)
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                        if (listening) EchoStatusDot(c.emerald, 8.dp)
                        Text(if (listening) "麦克风已开启" else "麦克风已关闭",
                            color = c.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            if (isDarkTheme) "浅色模式" else "深色模式", tint = c.textSecondary)
                    }
                }
            }
            if (microphoneDenied && !listening) item {
                ActionNotice("需要麦克风权限才能监听", "打开权限设置", onOpenMicrophoneSettings)
            }
            if (!state.areModelsReady) item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(progress = { (state.modelInstallPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(), color = c.accent, trackColor = c.divider)
                    ActionNotice(state.modelStatusMessage, "重新加载", onRetryModels)
                }
            }
            if (listening && !notificationsEnabled) item {
                ActionNotice("通知已关闭，锁屏时可能错过提醒", "开启通知", onOpenNotificationSettings)
            }
            if (targets.blocked.isNotEmpty()) item {
                ActionNotice("有 ${targets.blocked.size} 个监听词的类别已关闭", "去设置", onOpenSettings)
            }
            if (listening) item("live") {
                LiveInput(state, targets.active.size)
            }
            if (firstTask) {
                item("compose") {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(if (listening) "添加监听词" else "想听到什么？", color = c.textPrimary,
                            fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        EchoCard(contentPadding = PaddingValues(16.dp)) {
                            TaskComposer(state = state, inline = true, onSave = add)
                        }
                    }
                }
            } else {
                item("tasks") {
                    EchoSectionHeader(title = "监听词", trailing = {
                        TextButton(onClick = { editingId = null; showEditor = true }) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(20.dp))
                            Text("添加", fontSize = 15.sp)
                        }
                    })
                }
                items(orderedTasks, key = { "task:${it.id}" }) { task ->
                    TaskTicket(task, listening, task in targets.active, task in targets.blocked,
                        prominent = task == targets.active.firstOrNull(),
                        onEdit = { editingId = task.id; showEditor = true },
                        onToggle = { onToggleTask(task.id) },
                        onReset = { onResetTaskReview(task.id) },
                        onFinish = { onRemoveTask(task.id) })
                }
            }
            item("import") {
                TicketImport(state.isOcrRunning, onCameraOcrClick, onGalleryOcrClick)
            }
            if (firstTask && !listening) item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(enabled = state.areModelsReady, onClick = toggle) {
                        Text("只听环境声，暂不添加监听词")
                    }
                    Text("声音只在本机保留最近 15 秒", color = c.textMuted, fontSize = 13.sp)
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
    Surface(shape = RoundedCornerShape(14.dp), color = c.amberSoft) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, Modifier.weight(1f).padding(vertical = 10.dp), fontSize = 14.sp, color = c.textPrimary)
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun LiveInput(state: EchoGuardRepository.UiState, count: Int) {
    val c = EchoTheme.colors
    val subtitle = state.livePartialSubtitle.ifBlank { state.subtitles.firstOrNull()?.text.orEmpty() }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (count == 0) "仅收听环境声" else "正在监听 $count 个目标", color = c.accent,
                fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Canvas(Modifier.weight(1f).height(28.dp)) {
                val bars = state.waveformBars
                val step = size.width / bars.size.coerceAtLeast(1)
                bars.forEachIndexed { index, value ->
                    val x = (index + .5f) * step
                    val h = size.height * .45f * value.coerceIn(.04f, 1f)
                    drawLine(c.accent.copy(alpha = .4f + .6f * index / bars.size),
                        Offset(x, center.y - h), Offset(x, center.y + h),
                        strokeWidth = minOf(3.dp.toPx(), step * .55f), cap = StrokeCap.Round)
                }
            }
        }
        SelectionContainer {
            Text(subtitle.ifBlank {
                if (count == 0) "还没有启用的监听词。" else "等待广播…"
            }, color = if (subtitle.isBlank()) c.textSecondary else c.textPrimary,
                fontSize = 18.sp, lineHeight = 26.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Text(listOf(state.inputRouteLabel, state.bluetoothStatus.deviceName.takeIf { state.bluetoothStatus.connected })
            .filterNotNull().filter { it.isNotBlank() }.joinToString(" · "),
            color = c.textMuted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
    val mark = if (enabled && listening) c.accent else c.textMuted
    Surface(Modifier.fillMaxWidth(), color = if (prominent && listening) c.accentSoft else c.cardBg,
        shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, c.cardBorder)) {
        Column {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("${task.category.shortLabel} · $status", Modifier.weight(1f), color = mark,
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Rounded.MoreHoriz, "管理 ${task.keyword}", tint = ink)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("编辑内容和时长") }, onClick = { menu = false; onEdit() })
                        DropdownMenuItem(text = { Text(if (task.isActive) "暂停这个词" else "启用这个词") },
                            onClick = { menu = false; onToggle() })
                        if (task.manualReviewOnly) DropdownMenuItem(text = { Text("恢复自动提醒") },
                            onClick = { menu = false; onReset() })
                    }
                }
            }
            val large = prominent && task.keyword.length <= 7 && LocalDensity.current.fontScale <= 1.3f
            Text(task.keyword, Modifier.fillMaxWidth().clickable(onClickLabel = "编辑监听词", onClick = onEdit)
                .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                fontSize = if (large) 46.sp else 25.sp, lineHeight = if (large) 54.sp else 34.sp,
                fontWeight = FontWeight.Bold, color = ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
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
                TextButton(onClick = onFinish, modifier = Modifier.semantics { contentDescription = "结束 ${task.keyword}" }) {
                    Icon(Icons.Rounded.Done, null, Modifier.size(18.dp))
                    Text("完成", fontWeight = FontWeight.Bold)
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
            listOf(Triple("拍照识别", Icons.Rounded.PhotoCamera, camera),
                Triple("相册导入", Icons.Rounded.Image, gallery)).forEach { (label, icon, action) ->
                OutlinedButton(onClick = action, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(6.dp),
                    border = BorderStroke(1.dp, c.textMuted.copy(alpha = .42f))) {
                    Icon(icon, null, Modifier.size(20.dp))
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
            val buttons: @Composable (Modifier) -> Unit = { size ->
                if (state.isMonitoring) {
                    Button(onClick = replay, enabled = playing || state.bufferedSeconds > 0f,
                        shape = RoundedCornerShape(16.dp), modifier = size.heightIn(min = 52.dp),
                        contentPadding = PaddingValues(8.dp)) {
                        Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.Replay, null, Modifier.size(21.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (playing) "停止回放" else "重听 5 秒", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = toggle, modifier = size.heightIn(min = 52.dp),
                        contentPadding = PaddingValues(8.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.Stop, null, Modifier.size(20.dp))
                        Text("停止监听", fontSize = 16.sp)
                    }
                } else {
                    Button(onClick = toggle, enabled = state.areModelsReady, modifier = size.heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.Mic, null, Modifier.size(21.dp))
                        Text(if (count > 0) "开始监听" else "仅开启环境拾音", fontSize = 16.sp)
                    }
                }
            }
            if (state.isMonitoring && (maxWidth < 276.dp || LocalDensity.current.fontScale > 1.35f)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { buttons(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { buttons(Modifier.weight(1f)) }
            }
        }
    }
}
