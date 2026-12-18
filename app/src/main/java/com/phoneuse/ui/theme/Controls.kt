package com.phoneuse.ui.theme

import com.phoneuse.i18n.tr
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Apple-style press feedback: no Material ripple, a quick spring scale-down while held, optional light haptic.
 * Keep it before `clip`/`background` in the modifier chain so the whole shape scales together.
 */
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    haptic: Boolean = false,
    scaleTo: Float = 0.96f,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) scaleTo else 1f,
        spring(dampingRatio = 0.68f, stiffness = 650f),
        label = "pressScale",
    )
    val view = LocalView.current
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
        ) {
            if (haptic) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        }
}

/** A 44dp round transparent icon button. */
@Composable
fun IconBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = pu.text,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(44.dp)
            .pressable(onClick = onClick, enabled = enabled, onClickLabel = label)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** iOS plain text button: label only, spring press, light haptic. */
@Composable
fun PuTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = pu.accent,
    fontSize: Int = 15,
    fontWeight: FontWeight = FontWeight.Medium,
    enabled: Boolean = true,
) {
    val fg = if (enabled) color else pu.textSub.copy(alpha = 0.5f)
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .pressable(onClick = onClick, enabled = enabled, haptic = true)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = fontSize.sp, fontWeight = fontWeight, maxLines = 1)
    }
}

/** Blue filled circle, 44dp: send. */
@Composable
fun SendCircle(onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier
            .size(size)
            .pressable(onClick = onClick, enabled = enabled, haptic = true)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(pu.primary)
            .semantics { contentDescription = tr("Send", "보내기", "发送") },
        contentAlignment = Alignment.Center,
    ) {
        Icon(PuIcons.Send, null, tint = pu.onPrimary, modifier = Modifier.size(if (size < 44.dp) 18.dp else 20.dp))
    }
}

/** Dark filled circle with a white rounded square: stop. */
@Composable
fun StopCircle(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = pu
    Box(
        modifier
            .size(44.dp)
            .pressable(onClick = onClick, haptic = true)
            .clip(CircleShape)
            .background(c.text)
            .semantics { contentDescription = tr("Stop", "중단", "停止") },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(c.bg))
    }
}

/** iOS switch: 51×31 capsule, white knob, green when on, spring travel. */
@Composable
fun PuSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    width: Dp = 51.dp,
    height: Dp = 31.dp,
    enabled: Boolean = true,
) {
    val c = pu
    val knob = height - 4.dp
    val bg by animateColorAsState(if (checked) c.success else c.switchOff, label = "switchBg")
    val x by animateDpAsState(
        if (checked) width - knob - 2.dp else 2.dp,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "switchKnob",
    )
    val interaction = remember { MutableInteractionSource() }
    val view = LocalView.current
    Box(
        modifier
            .size(width, height)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(bg)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onCheckedChange(it)
            }
            .semantics { contentDescription = label },
    ) {
        Box(
            Modifier
                .offset(x = x, y = 2.dp)
                .size(knob)
                .shadow(1.5.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/** iOS radio dot: a neutral ring that thickens into the system blue when selected. */
@Composable
fun PuRadio(selected: Boolean, modifier: Modifier = Modifier) {
    val color by animateColorAsState(if (selected) pu.accent else pu.radioOff, label = "radioColor")
    Box(
        modifier
            .size(22.dp)
            .border(if (selected) 6.5.dp else 2.dp, color, CircleShape),
    )
}

/** iOS segmented control: rounded track, white thumb that slides with a spring, tinted selected label. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = pu
    val count = options.size.coerceAtLeast(1)
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val track = RoundedCornerShape(10.dp)
    val thumbShape = RoundedCornerShape(8.dp)
    val view = LocalView.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(track)
            .background(c.segmentBg)
            .padding(2.dp),
    ) {
        val itemWidth = (maxWidth - 2.dp) / count
        val x by animateDpAsState(
            itemWidth * index,
            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "segmentThumb",
        )
        Box(
            Modifier
                .offset(x = x)
                .width(itemWidth)
                .fillMaxHeight()
                .shadow(2.dp, thumbShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(thumbShape)
                .background(c.segmentOn),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, (value, label) ->
                val on = value == selected
                val interaction = remember(i) { MutableInteractionSource() }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(thumbShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.RadioButton,
                        ) {
                            if (!on) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelect(value)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        fontSize = 13.5.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) c.text else c.text2,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** The "Fast" tag next to the model name. */
@Composable
fun FastTag(modifier: Modifier = Modifier) {
    Text(
        tr("Fast", "빠름"),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(pu.accentSoft)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = pu.accentText,
    )
}

enum class ButtonKind { PRIMARY, OUTLINE, DANGER }

/** 48dp iOS-style buttons: filled blue, tinted blue, or filled red, with spring press feedback. */
@Composable
fun PuButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    height: Dp = 48.dp,
    radius: Dp = 14.dp,
    enabled: Boolean = true,
    loading: Boolean = false,
    fontSize: Int = 15,
    maxLines: Int = 1,
) {
    val shape = RoundedCornerShape(radius)
    val (bg, fg) = when (kind) {
        ButtonKind.PRIMARY -> pu.primary to pu.onPrimary
        ButtonKind.OUTLINE -> pu.accentSoft to pu.accentText
        ButtonKind.DANGER -> pu.danger to Color.White
    }
    Box(
        modifier
            .then(if (maxLines == 1) Modifier.height(height) else Modifier.heightIn(min = height))
            .pressable(onClick = onClick, enabled = enabled && !loading, haptic = true)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(bg)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = fg, strokeWidth = 2.dp)
        } else {
            Text(text, fontSize = fontSize.sp, fontWeight = FontWeight.SemiBold, color = fg, textAlign = TextAlign.Center, maxLines = maxLines)
        }
    }
}

/** Two equal buttons side by side. */
@Composable
fun ButtonPair(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

/** The accent brush used for AI touches. */
val PuColors.accentGradient: Brush
    get() = Brush.linearGradient(listOf(accent, accentEnd))

/** iOS inset-grouped card: flat rounded surface, hairline edge, no heavy drop shadow. */
@Composable
fun PuCard(
    modifier: Modifier = Modifier,
    radius: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .clip(shape)
            .background(pu.surface)
            .border(0.5.dp, if (pu.dark) pu.line.copy(alpha = 0.7f) else Color(0x14000000), shape),
        content = content,
    )
}

/** A softly pulsing accent dot for "AI is working / watching" states. */
@Composable
fun PulseDot(modifier: Modifier = Modifier, color: Color = pu.accent, size: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "pulseDot")
    val halo by t.animateFloat(0.15f, 0.35f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "halo")
    Box(modifier.size(size * 2.2f), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size * 2.2f).clip(CircleShape).background(color.copy(alpha = halo)))
        Box(Modifier.size(size).clip(CircleShape).background(color))
    }
}
