package com.phoneuse.ui.docs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.files.DocsStore
import com.phoneuse.i18n.tr
import com.phoneuse.ui.chat.copyToClipboard
import com.phoneuse.ui.theme.MonoStyle
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.IconBtn
import com.phoneuse.ui.theme.pu

/**
 * The app's documents (filesDir/docs): the same files the agent reads and writes with list_docs/read_doc/
 * write_doc. Long text and code are easier to compose here than in another app's field; Copy puts a doc on the
 * clipboard, ready to paste anywhere. A doc's name is its file name (no path, no extension).
 */
@Composable
fun DocsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = pu
    val context = LocalContext.current
    val store = remember { DocsStore.app(context) }
    var docs by remember { mutableStateOf(store.list()) }
    var edit by remember { mutableStateOf<Edit?>(null) }

    val current = edit
    if (current != null) {
        Editor(
            initial = current,
            onSave = { name, text ->
                store.write(name, text)
                edit = null
                docs = store.list()
            },
            onBack = {
                edit = null
                docs = store.list()
            },
            modifier = modifier,
        )
        return
    }

    Column(
        modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom)),
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 6.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(PuIcons.Back, tr("Back", "뒤로"), onBack)
            Text(tr("Docs", "문서"), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconBtn(PuIcons.Plus, tr("New doc", "새 문서"), onClick = { edit = Edit("", "", isNew = true) })
        }
        if (docs.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("No docs yet", "아직 문서가 없어요"), fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = c.text)
                Text(
                    tr(
                        "Keep long text or code here and paste it into any app. The assistant can write and read the same docs.",
                        "긴 글·코드를 여기 저장하고 다른 앱에 붙여 넣어요. 도우미도 같은 문서를 쓰고 읽어요.",
                    ),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = c.textSub,
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                items(docs, key = { it.name }) { doc ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { edit = Edit(doc.name, store.read(doc.name).orEmpty(), isNew = false) }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(doc.name, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            tr("${doc.chars} characters", "${doc.chars}자"),
                            fontSize = 12.5.sp,
                            color = c.textSub,
                            style = MonoStyle,
                        )
                    }
                }
            }
        }
    }
}

private data class Edit(val name: String, val text: String, val isNew: Boolean)

@Composable
private fun Editor(initial: Edit, onSave: (String, String) -> Unit, onBack: () -> Unit, modifier: Modifier) {
    val c = pu
    val context = LocalContext.current
    var name by remember(initial.name) { mutableStateOf(initial.name) }
    var text by remember(initial.text) { mutableStateOf(TextFieldValue(initial.text)) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom)),
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 10.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(PuIcons.Back, tr("Back", "뒤로"), onBack)
            Text(
                if (initial.isNew) tr("New doc", "새 문서") else tr("Edit doc", "문서 편집"),
                Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                tr("Copy", "복사"),
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { copyToClipboard(context, text.text) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.textSub,
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicTextField(
                value = name,
                onValueChange = { name = it; error = null },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 15.sp),
                cursorBrush = SolidColor(c.accentText),
                decorationBox = { inner ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.sunken).padding(horizontal = 12.dp, vertical = 12.dp)) {
                        Text(tr("Name", "이름"), fontSize = 11.5.sp, color = c.textSub)
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            BasicTextField(
                value = text,
                onValueChange = { text = it; error = null },
                textStyle = MonoStyle.copy(color = c.text, fontSize = 14.sp),
                cursorBrush = SolidColor(c.accentText),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.sunken)
                    .padding(12.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            error?.let { Text(it, Modifier.weight(1f), fontSize = 12.5.sp, color = c.danger, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            Spacer(Modifier.weight(1f))
            PuButton(
                tr("Save", "저장"),
                onClick = {
                    val n = name.trim()
                    val bad = runCatching { onSave(n, text.text) }
                    if (bad.isFailure) error = bad.exceptionOrNull()?.message ?: tr("Couldn't save", "저장하지 못했어요")
                },
                enabled = name.isNotBlank(),
                height = 40.dp,
                radius = 12.dp,
                fontSize = 14,
            )
        }
    }
}
