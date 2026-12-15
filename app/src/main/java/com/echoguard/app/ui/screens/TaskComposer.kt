package com.echoguard.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoguard.app.core.domain.ExtractedTaskCandidate
import com.echoguard.app.core.domain.TaskCategory
import com.echoguard.app.core.domain.WatchTask
import com.echoguard.app.state.EchoGuardRepository
import com.echoguard.app.ui.theme.EchoTheme

internal val TaskCategory.shortLabel: String
    get() = when (this) {
        TaskCategory.QUEUE_NUMBER -> "排号"
        TaskCategory.STATION_GATE -> "车站"
        TaskCategory.PERSONAL_NAME -> "姓名"
        TaskCategory.CUSTOM -> "自定义"
    }

private val TaskCategory.hint: String
    get() = when (this) {
        TaskCategory.QUEUE_NUMBER -> "例如 A38 或 208"
        TaskCategory.STATION_GATE -> "例如 12B检票口"
        TaskCategory.PERSONAL_NAME -> "输入要听的姓名"
        TaskCategory.CUSTOM -> "输入关键词"
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val c = EchoTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.cardBg
    ) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "取消") }
            }
            content()
        }
    }
}

/** 首页、编辑和识票共用同一套输入规则。多项识票只保留未确认的候选项。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskComposer(
    state: EchoGuardRepository.UiState,
    initial: WatchTask? = null,
    candidates: List<ExtractedTaskCandidate> = emptyList(),
    rawText: String = "",
    inline: Boolean = false,
    focusOnOpen: Boolean = false,
    onSaveAndContinue: ((String, TaskCategory, Int?) -> Unit)? = null,
    onSave: (String, TaskCategory, Int?) -> Unit
) {
    val c = EchoTheme.colors
    val first = candidates.firstOrNull()
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var done by rememberSaveable { mutableStateOf(intArrayOf()) }
    val remaining = candidates.indices.filterNot { it in done }
    var keyword by rememberSaveable { mutableStateOf(initial?.keyword ?: first?.keyword.orEmpty()) }
    var category by rememberSaveable {
        mutableStateOf(initial?.category ?: first?.category ?: TaskCategory.QUEUE_NUMBER)
    }
    var minutes by rememberSaveable {
        mutableStateOf((initial?.expiresAtMs?.let { remainingMinutesForEditor(it, System.currentTimeMillis()) }
            ?: first?.suggestedTtlMinutes ?: category.defaultTtlMinutes ?: 60).toString())
    }
    var customTime by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showRaw by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val input = remember { FocusRequester() }
    LaunchedEffect(focusOnOpen) { if (focusOnOpen) input.requestFocus() }

    fun select(index: Int) {
        val candidate = candidates[index]
        selected = index
        keyword = candidate.keyword
        category = candidate.category
        minutes = candidate.suggestedTtlMinutes.toString()
        customTime = false
    }

    val permanent = category == TaskCategory.PERSONAL_NAME
    val ttl = if (permanent) null else minutes.toIntOrNull()?.takeIf { it in 1..1440 }
    val allowed = state.scenarioControl.allows(category)
    val duplicate = state.tasks.any { it.id != initial?.id && it.keyword.equals(keyword.trim(), true) }
    val valid = keyword.isNotBlank() && (permanent || ttl != null)
    val submit: () -> Unit = {
        if (valid) {
            focus.clearFocus()
            onSave(keyword.trim(), category, ttl)
            if (inline) keyword = ""
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (remaining.size > 1) {
            Text("选中要监听的内容，再核对下方信息", color = c.textSecondary, fontSize = 14.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                remaining.forEach { index ->
                    FilterChip(selected = selected == index, onClick = { select(index) },
                        label = { Text(candidates[index].keyword) })
                }
            }
        } else if (candidates.isEmpty() && rawText.isNotBlank()) {
            Text("没找到号码，可以直接输入。", color = c.textSecondary)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth < 276.dp || LocalDensity.current.fontScale > 1.25f) 2 else 4
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TaskCategory.entries.chunked(columns).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        group.forEach { option ->
                            val chosen = category == option
                            Surface(
                                selected = chosen,
                                onClick = {
                                    if (!chosen) {
                                        category = option
                                        if (initial == null && option.defaultTtlMinutes != null) {
                                            minutes = option.defaultTtlMinutes.toString()
                                            customTime = false
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) c.accentSoft else c.cardBg,
                                border = if (chosen) BorderStroke(1.dp, c.accent) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(option.shortLabel, color = if (chosen) c.accent else c.textSecondary,
                                        fontSize = 15.sp, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }
        }
        OutlinedTextField(
            value = keyword,
            onValueChange = { keyword = it.take(40) },
            modifier = Modifier.fillMaxWidth().focusRequester(input),
            label = { Text("监听内容") },
            placeholder = { Text(category.hint, fontSize = 18.sp) },
            textStyle = TextStyle(fontSize = if (keyword.length <= 8) 27.sp else 18.sp,
                fontWeight = FontWeight.SemiBold, color = c.textPrimary),
            singleLine = true,
            trailingIcon = if (keyword.isEmpty()) null else {
                { IconButton(onClick = { keyword = "" }) { Icon(Icons.Rounded.Clear, "清空输入") } }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = if (category == TaskCategory.QUEUE_NUMBER) KeyboardCapitalization.Characters
                    else KeyboardCapitalization.None,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            shape = RoundedCornerShape(14.dp)
        )
        if (permanent) {
            Text("姓名会一直保留，直到手动结束。", fontSize = 14.sp, color = c.textSecondary)
        } else {
            Box {
                TextButton(onClick = { showMenu = true }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Icon(Icons.Rounded.Schedule, null, Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (ttl == null) "自定义时长" else "$ttl 分钟后结束", fontSize = 15.sp)
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    listOf(15, 30, 60, 120, 180).forEach { preset ->
                        DropdownMenuItem(text = { Text("$preset 分钟") }, onClick = {
                            minutes = preset.toString()
                            customTime = false
                            showMenu = false
                        })
                    }
                    DropdownMenuItem(text = { Text("自定义时长") }, onClick = {
                        customTime = true
                        showMenu = false
                    })
                }
            }
            if (customTime) OutlinedTextField(
                value = minutes, onValueChange = { minutes = it.filter(Char::isDigit).take(4) },
                label = { Text("分钟数（1–1440）") }, isError = ttl == null, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }), modifier = Modifier.fillMaxWidth()
            )
        }
        if (duplicate) Text("已有相同内容，保存会合并任务并更新时长。", color = c.textSecondary, fontSize = 14.sp)
        if (!allowed) Text("此类别的提醒已关闭。保存后请到设置开启。", color = c.amber, fontSize = 14.sp)
        Button(onClick = submit, enabled = valid, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(15.dp)) {
            val start = initial == null && !state.isMonitoring && state.areModelsReady && allowed
            if (start) {
                Icon(Icons.Rounded.Mic, null, Modifier.size(21.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(when {
                initial != null -> "保存修改"
                start -> "保存并开始监听"
                state.isMonitoring && allowed -> "加入监听"
                else -> "保存监听词"
            }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        if (remaining.size > 1 && onSaveAndContinue != null) {
            TextButton(enabled = valid, onClick = {
                onSaveAndContinue(keyword.trim(), category, ttl)
                done = done + selected
                select(remaining.first { it != selected })
            }) { Text("保存并核对下一项") }
        }
        if (rawText.isNotBlank()) {
            TextButton(onClick = { showRaw = !showRaw }) { Text(if (showRaw) "收起原文" else "查看票据原文") }
            if (showRaw) SelectionContainer { Text(rawText, color = c.textSecondary, fontSize = 14.sp) }
        }
    }
}
