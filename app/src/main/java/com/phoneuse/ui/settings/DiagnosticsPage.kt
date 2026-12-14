package com.phoneuse.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.app.CompatibleEndpoints
import com.phoneuse.app.Diagnostics
import com.phoneuse.i18n.tr
import com.phoneuse.ui.chat.copyToClipboard
import com.phoneuse.ui.theme.IconBtn
import com.phoneuse.ui.theme.MonoStyle
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.pu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Settings → Diagnostics: the report the Copy button puts on the clipboard. It holds app/device facts, permission
 * state, the provider and model names, and recent events; never screen text, chat messages or API keys.
 */
@Composable
internal fun DiagnosticsPage(account: AccountInfo, model: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = pu
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        text = withContext(Dispatchers.IO) {
            val extra = buildList {
                add("auth=${account.mode.name}")
                if (account.compatibleBaseUrl.isNotBlank()) {
                    add("server=${CompatibleEndpoints.displayHost(account.compatibleBaseUrl)}")
                }
                if (model.isNotBlank()) add("model=$model")
                for (p in Permissions.check(context)) {
                    add("permission ${p.key.name}=${if (p.granted) "granted" else "missing"}")
                }
            }
            Diagnostics.snapshot(extra)
        }
    }
    Column(modifier.fillMaxSize().background(c.bg)) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 6.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(PuIcons.Back, tr("Back", "뒤로", "返回"), onBack)
            Text(
                tr("Diagnostics", "진단 정보", "诊断信息"),
                Modifier.weight(1f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text,
                textAlign = TextAlign.Center,
            )
            IconBtn(
                PuIcons.Copy,
                tr("Copy diagnostics", "진단 정보 복사", "复制诊断信息"),
                { copyToClipboard(context, text) },
                enabled = text.isNotBlank(),
                tint = c.textSub,
            )
        }
        Text(
            tr(
                "App and device facts, permissions, provider and recent events. No screen text, chats or API keys.",
                "앱·기기 정보, 권한, 제공자와 최근 기록이에요. 화면 내용, 대화, API 키는 들어가지 않아요.",
                "包含应用和设备信息、权限、服务商及最近记录。不含屏幕内容、聊天记录或 API 密钥。",
            ),
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = c.textSub,
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text(text.ifBlank { "…" }, style = MonoStyle, fontSize = 12.sp, lineHeight = 17.sp, color = c.text2)
        }
    }
}
