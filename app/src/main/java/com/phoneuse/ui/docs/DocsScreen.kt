package com.phoneuse.ui.docs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.files.DocsStore
import com.phoneuse.i18n.tr
import com.phoneuse.ui.chat.DeleteDialog
import com.phoneuse.ui.chat.copyToClipboard
import com.phoneuse.ui.theme.IconBtn
import com.phoneuse.ui.theme.MonoStyle
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuCard
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.pu

/**
 * The app's documents (filesDir/docs): the same files the agent reads and writes with list_docs/read_doc/
 * write_doc. Long text and code are easier to compose here than in another app's field; Copy puts a doc on the
 * clipboard, ready to paste anywhere. A doc's name is its file name (no path, no extension); changing it in the
 * editor renames the file, and the trash button deletes it after a confirmation.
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
                val renaming = !current.isNew && name != current.name
                if ((current.isNew || renaming) && store.list().any { it.name == name }) {
                    throw IllegalStateException(tr("A doc named “$name” already exists", "‘$name’ 문서가 이미 있어요", "已有名为“$name”的文档"))
                }
                store.write(name, text, from = if (current.isNew) null else current.name)
                edit = null
                docs = store.list()
            },
            onDelete = {
                store.delete(current.name)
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

    val listState = rememberLazyListState()
    val collapsed by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 } }
    val barTitleAlpha by animateFloatAsState(if (collapsed) 1f else 0f, label = "docsBarTitle")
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
            Text(
                tr("Docs", "문서"),
                Modifier.weight(1f).graphicsLayer { alpha = barTitleAlpha },
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text,
                textAlign = TextAlign.Center,
            )
            IconBtn(PuIcons.Plus, tr("New doc", "새 문서"), onClick = { edit = Edit("", "", isNew = true) })
        }
        if (docs.isEmpty()) {
            Text(
                tr("Docs", "문서"),
                Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 6.dp),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = c.text,
            )
            PuCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), radius = 12.dp) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(c.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(PuIcons.File, null, tint = c.accent, modifier = Modifier.size(22.dp))
                    }
                    Text(tr("No docs yet", "아직 문서가 없어요"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    Text(
                        tr(
                            "Keep long text or code here and paste it into any app. The assistant can write and read the same docs.",
                            "긴 글·코드를 여기 저장하고 다른 앱에 붙여 넣어요. 도우미도 같은 문서를 쓰고 읽어요.",
                        ),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = c.textSub,
                    )
                    PuButton(
                        tr("New doc", "새 문서"),
                        { edit = Edit("", "", isNew = true) },
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        height = 44.dp,
                        radius = 12.dp,
                        fontSize = 14,
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "__title") {
                    Text(
                        tr("Docs", "문서"),
                        Modifier.padding(start = 4.dp, top = 2.dp, bottom = 6.dp),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = c.text,
                    )
                }
                items(docs, key = { it.name }) { doc ->
                    PuCard(Modifier.fillMaxWidth(), radius = 12.dp) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { edit = Edit(doc.name, store.read(doc.name).orEmpty(), isNew = false) }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(PuIcons.File, null, tint = c.accent, modifier = Modifier.size(20.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    doc.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    tr("${doc.chars} characters", "${doc.chars}자", "${doc.chars} 字符"),
                                    fontSize = 12.sp,
                                    color = c.textSub,
                                    style = MonoStyle,
                                )
                            }
                            Box(
                                Modifier.clip(RoundedCornerShape(8.dp)).background(c.sunken).padding(6.dp),
                            ) {
                                Icon(PuIcons.ChevronRight, null, tint = c.textSub, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Edit(val name: String, val text: String, val isNew: Boolean)

/** Turns DocsStore's validation messages into a readable line. */
private fun saveError(e: Throwable?): String {
    val m = e?.message.orEmpty()
    return when {
        m.startsWith("name is empty") -> tr("Enter a doc name", "문서 이름을 입력해 주세요", "请输入文档名")
        m.startsWith("name is longer") -> tr("Name is longer than 80 characters", "이름은 80자까지 가능해요", "名称不能超过 80 个字符")
        m.startsWith("name must not") -> tr(
            "Name must not contain / \\ : * ? \" < > |",
            "이름에 / \\ : * ? \" < > | 는 쓸 수 없어요",
            "名称不能包含 / \\ : * ? \" < > |",
        )
        m.startsWith("a doc named") -> tr("A doc with that name already exists", "같은 이름의 문서가 이미 있어요", "已有同名文档")
        m.startsWith("no doc named") -> tr("The original doc no longer exists", "원래 문서가 더 이상 없어요", "原文档已不存在")
        m.isNotBlank() -> m
        else -> tr("Couldn't save", "저장하지 못했어요", "保存失败")
    }
}

@Composable
private fun Editor(
    initial: Edit,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val c = pu
    val context = LocalContext.current
    var name by remember(initial.name) { mutableStateOf(initial.name) }
    var text by remember(initial.text) { mutableStateOf(TextFieldValue(initial.text)) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to c.accentSoft.copy(alpha = if (c.dark) 0.55f else 0.7f),
                    0.28f to c.bg,
                    1f to c.bg,
                ),
            )
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom)),
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 6.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(PuIcons.Back, tr("Back", "뒤로"), onBack)
            Text(
                if (initial.isNew) tr("New doc", "새 문서") else tr("Edit doc", "문서 편집"),
                Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text,
                textAlign = TextAlign.Center,
            )
            Text(
                tr("Copy", "복사"),
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { copyToClipboard(context, text.text) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.textSub,
            )
            if (initial.isNew) {
                Spacer(Modifier.width(6.dp))
            } else {
                IconBtn(PuIcons.Trash, tr("Delete doc", "문서 삭제"), { confirmDelete = true }, tint = c.textSub)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PuCard(Modifier.fillMaxWidth(), radius = 12.dp) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("Name", "이름"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.textSub)
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = com.phoneuse.ui.theme.PlexSans, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(c.accentText),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            PuCard(Modifier.fillMaxWidth().weight(1f), radius = 12.dp) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    textStyle = MonoStyle.copy(color = c.text, fontSize = 14.sp),
                    cursorBrush = SolidColor(c.accentText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(c.sunken)
                        .padding(14.dp),
                )
            }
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
                    if (bad.isFailure) error = saveError(bad.exceptionOrNull())
                },
                enabled = name.isNotBlank(),
                height = 40.dp,
                radius = 12.dp,
                fontSize = 14,
            )
        }
    }
    if (confirmDelete) {
        DeleteDialog(
            title = tr("Delete this doc?", "이 문서를 지울까요?"),
            body = tr(
                "“${initial.name}” will be deleted. This can't be undone.",
                "‘${initial.name}’ 문서가 삭제돼요. 되돌릴 수 없어요.",
                "“${initial.name}”将被删除，无法恢复。",
            ),
            confirm = tr("Delete", "삭제"),
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
