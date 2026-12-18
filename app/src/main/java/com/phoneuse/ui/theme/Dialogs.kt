package com.phoneuse.ui.theme

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phoneuse.i18n.tr

/**
 * iOS-style centered alert: ~270dp rounded card, centered 17sp title, 13sp message, hairline dividers and
 * side-by-side buttons (cancel left, bold confirm right; red when destructive). Tapping the scrim cancels.
 */
@Composable
fun PuAlert(
    title: String,
    body: String? = null,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismiss: String? = tr("Cancel", "취소", "取消"),
    onDismissClick: (() -> Unit)? = null,
    destructive: Boolean = false,
    maxWidth: androidx.compose.ui.unit.Dp = 300.dp,
    content: (@Composable () -> Unit)? = null,
) {
    val c = pu
    val view = LocalView.current
    val shape = RoundedCornerShape(14.dp)
    val outside = remember { MutableInteractionSource() }
    val inside = remember { MutableInteractionSource() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(c.scrim)
                .clickable(interactionSource = outside, indication = null, onClick = onDismiss)
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .shadow(22.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(c.surface)
                    .clickable(interactionSource = inside, indication = null, onClick = {}),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 19.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(title, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = c.text, textAlign = TextAlign.Center)
                    if (body != null) {
                        Text(
                            body,
                            Modifier.padding(top = 4.dp),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = c.textSub,
                            textAlign = TextAlign.Center,
                        )
                    }
                    content?.invoke()
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.line))
                Row(Modifier.fillMaxWidth().height(44.dp)) {
                    if (dismiss != null) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pressable(onClick = { (onDismissClick ?: onDismiss)() }, scaleTo = 1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(dismiss, fontSize = 17.sp, color = c.accent, maxLines = 1)
                        }
                        Box(Modifier.width(0.5.dp).fillMaxHeight().background(c.line))
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressable(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onConfirm()
                                },
                                scaleTo = 1f,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            confirm,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (destructive) c.danger else c.accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

data class PuAction(val label: String, val destructive: Boolean = false, val onClick: () -> Unit)

/** iOS action sheet: a rounded card of actions, a separate cancel card, sliding at the bottom over a scrim. */
@Composable
fun PuActionSheet(
    title: String? = null,
    message: String? = null,
    actions: List<PuAction>,
    onDismiss: () -> Unit,
    cancel: String = tr("Cancel", "취소", "取消"),
) {
    val c = pu
    val shape = RoundedCornerShape(14.dp)
    val outside = remember { MutableInteractionSource() }
    val inside = remember { MutableInteractionSource() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(c.scrim)
                .clickable(interactionSource = outside, indication = null, onClick = onDismiss)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = inside, indication = null, onClick = {}),
            ) {
                Column(Modifier.fillMaxWidth().clip(shape).background(c.surface)) {
                    if (!title.isNullOrBlank()) {
                        Text(
                            title,
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = c.textSub,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        if (!message.isNullOrBlank()) {
                            Text(
                                message,
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = c.textSub,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.line))
                    }
                    actions.forEachIndexed { i, action ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.line))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .pressable(
                                    onClick = {
                                        action.onClick()
                                    },
                                    scaleTo = 1f,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                action.label,
                                fontSize = 18.sp,
                                color = if (action.destructive) c.danger else c.accent,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(shape)
                        .background(c.surface)
                        .pressable(onClick = onDismiss, scaleTo = 1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(cancel, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.accent)
                }
            }
        }
    }
}
