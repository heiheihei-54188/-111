package com.echoguard.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoguard.app.core.domain.AlertEvent
import com.echoguard.app.core.domain.MatchLevel
import com.echoguard.app.ui.theme.EchoTheme

/** 广播变更直接进入确认框，其余提醒进入详情页。 */
@Composable
fun DynamicCapsuleBanner(
    event: AlertEvent?,
    onReplayEnhanced: (String) -> Unit,
    onOpen: () -> Unit,
    onApplySuggestedChange: (String) -> Unit,
    onDismiss: () -> Unit,
    activePlaybackTag: String?
) {
    if (event == null) return
    val c = EchoTheme.colors
    val tint = when (event.level) {
        MatchLevel.HIGH_CONFIDENCE -> c.accentSoft
        MatchLevel.FUZZY_SUSPECT -> c.amberSoft
        MatchLevel.HAZARD_SIREN -> c.roseSoft
    }
    val change = !event.suggestedNextKeyword.isNullOrBlank() && event.feedbackGiven == null
    val action = if (change) "查看广播变更" else "查看详情"
    val playing = activePlaybackTag == "${event.id}:enh"
    Surface(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        color = tint, shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(start = 12.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClickLabel = action) {
                if (change) onApplySuggestedChange(event.id) else onOpen()
            }.padding(vertical = 10.dp)) {
                Text(event.title, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${event.provenance.tag} · $action", color = c.textSecondary, fontSize = 13.sp)
            }
            if (event.hasCachedAudio || playing) IconButton(onClick = { onReplayEnhanced(event.id) }) {
                Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.Replay,
                    if (playing) "停止回放" else "重听增强版", tint = c.accent)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, "收起提醒", tint = c.textSecondary)
            }
        }
    }
}
