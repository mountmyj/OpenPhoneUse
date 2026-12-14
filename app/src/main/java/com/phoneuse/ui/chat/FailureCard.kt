package com.phoneuse.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.app.FailureAction
import com.phoneuse.app.FailureRules
import com.phoneuse.app.RunFailure
import com.phoneuse.i18n.tr
import com.phoneuse.service.PhoneUseAccessibilityService
import com.phoneuse.ui.theme.MonoStyle
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.pu

/**
 * One failed run: a one-line cause, the technical detail folded away, the next action, and Copy diagnostics.
 * The action follows the live accessibility state, so a "turn it on" card stops asking the moment the service is
 * back. It never shows screen text or the model's message.
 */
@Composable
internal fun FailureCard(
    failure: RunFailure,
    onAction: (FailureAction) -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = pu
    val connected by PhoneUseAccessibilityService.connected.collectAsState()
    val actions = FailureRules.actions(failure.kind, connected)
    val title = FailureRules.title(failure.kind, connected)
    var open by rememberSaveable(failure.kind) { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.dangerSoft)
            .border(1.dp, c.dangerBorder, shape)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(PuIcons.Alert, null, tint = c.danger, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                Modifier
                    .weight(1f)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (open) tr("Hide details", "상세 접기", "收起详情") else tr("Show details", "상세 보기", "展开详情"),
                    ) { open = !open }
                    .padding(vertical = 4.dp),
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text,
            )
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (open) tr("Hide details", "상세 접기", "收起详情") else tr("Show details", "상세 보기", "展开详情"),
                    ) { open = !open },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (open) PuIcons.ChevronUp else PuIcons.ChevronDown,
                    null,
                    tint = c.textSub,
                    modifier = Modifier.size(18.dp),
                )
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = tr("Dismiss", "닫기", "关闭"),
                        onClick = onDismiss,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(PuIcons.Close, null, tint = c.textSub, modifier = Modifier.size(18.dp))
            }
        }
        AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
            Column(Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((label, value) in failure.detail) {
                    Row {
                        Text(label, Modifier.width(88.dp), fontSize = 12.5.sp, color = c.textSub)
                        Text(value, Modifier.weight(1f), style = MonoStyle, fontSize = 12.5.sp, color = c.text2)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            actions.firstOrNull()?.let { action ->
                PuButton(
                    actionLabel(action),
                    { onAction(action) },
                    height = 40.dp,
                    radius = 12.dp,
                    fontSize = 14,
                )
            }
            Box(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClickLabel = tr("Copy diagnostics", "진단 정보 복사", "复制诊断信息"), onClick = onCopy)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    tr("Copy diagnostics", "진단 정보 복사", "复制诊断信息"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textSub,
                )
            }
        }
    }
}

internal fun actionLabel(action: FailureAction): String = when (action) {
    FailureAction.RETRY -> tr("Retry", "다시 시도", "重试")
    FailureAction.OPEN_ACCESSIBILITY -> tr("Turn on accessibility", "접근성 켜기", "去开无障碍")
    FailureAction.OPEN_SETTINGS -> tr("Open settings", "설정 열기", "去设置")
}
