package com.phoneuse.ui.chat

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.i18n.tr
import com.phoneuse.today.TodayKind
import com.phoneuse.ui.theme.ButtonKind
import com.phoneuse.ui.theme.IconBtn
import com.phoneuse.ui.theme.MonoStyle
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.PuTextButton
import com.phoneuse.ui.theme.PulseDot
import com.phoneuse.ui.theme.pu

internal val todaySelectionColor: Color
    @Composable get() = pu.accent

@Composable
internal fun TodayHomeHeader(
    date: String,
    editing: Boolean,
    ready: Boolean,
    onEdit: () -> Unit,
    onAdd: () -> Unit,
    scroll: androidx.compose.foundation.ScrollState = androidx.compose.foundation.rememberScrollState(),
) {
    val c = pu
    var menu by remember { mutableStateOf(false) }
    val startEdit by rememberUpdatedState(onEdit)
    // iOS large title: as the page scrolls the date line fades away and the title shrinks.
    val collapsed by remember { androidx.compose.runtime.derivedStateOf { scroll.value > 72 } }
    val titleSize by androidx.compose.animation.core.animateFloatAsState(
        if (collapsed) 19f else 30f,
        androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 500f),
        label = "homeTitleSize",
    )
    val dateAlpha by androidx.compose.animation.core.animateFloatAsState(if (collapsed) 0f else 1f, label = "homeDateAlpha")
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val hold = if (ready && !editing) Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { startEdit() }) } else Modifier
        Column(Modifier.weight(1f).then(hold), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                Modifier.graphicsLayer { alpha = dateAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!editing) PulseDot(size = 6.dp)
                Text(if (editing) tr("Drag a tile or a corner", "위젯이나 모서리를 끌어 보세요") else date,
                    style = MonoStyle, fontSize = 12.5.sp, color = c.textSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(if (editing) tr("Edit Today", "오늘 화면 편집") else tr("Today", "오늘 챙길 것"),
                fontSize = titleSize.sp, lineHeight = (titleSize * 1.2f).sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = c.text)
        }
        if (ready && !editing) {
            Box {
                IconBtn(PuIcons.More, tr("More options for Today", "오늘 화면 더보기"), { menu = true }, Modifier.size(48.dp).rotate(90f))
                DropdownMenu(
                    expanded = menu, onDismissRequest = { menu = false },
                    shape = RoundedCornerShape(14.dp), containerColor = c.surface,
                    tonalElevation = 0.dp, shadowElevation = 10.dp,
                ) {
                    DropdownMenuItem(text = { Text(tr("Edit layout", "배치 편집"), color = c.text) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text(tr("Add widget", "위젯 추가"), color = c.text) }, onClick = { menu = false; onAdd() })
                }
            }
        }
    }
}

@Composable
internal fun TodayEditorFooter(selected: TodayKind?, onRemove: (TodayKind) -> Unit, onAdd: () -> Unit, onDone: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected != null) {
            PuTextButton(tr("Remove", "제거"), { onRemove(selected) }, color = pu.danger)
        }
        PuButton(tr("Add widget", "위젯 추가"), onAdd, Modifier.weight(1f), kind = ButtonKind.OUTLINE)
        PuButton(tr("Done", "완료"), onDone)
    }
}
