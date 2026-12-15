package com.phoneuse.ui.chat

import com.phoneuse.i18n.tr
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import com.phoneuse.chat.MessageRole
import com.phoneuse.chat.RunCheckpoint
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import com.phoneuse.app.ChatCard
import com.phoneuse.app.Diagnostics
import com.phoneuse.app.FailureAction
import com.phoneuse.chat.Attachment
import com.phoneuse.files.AttachmentStore
import com.phoneuse.phone.NotificationStore
import com.phoneuse.proactive.ProactiveSystem
import com.phoneuse.today.TodayLoader
import com.phoneuse.today.TodayLayout
import com.phoneuse.today.TodaySummary
import com.phoneuse.today.TodayTile
import com.phoneuse.ui.home.runNudgeAction
import com.phoneuse.service.AccessibilityKeeper
import com.phoneuse.ui.settings.PermissionKey
import com.phoneuse.ui.settings.Permissions
import com.phoneuse.ui.theme.FastTag
import com.phoneuse.ui.theme.IconBtn
import com.phoneuse.ui.theme.PuButton
import com.phoneuse.ui.theme.PuIcons
import com.phoneuse.ui.theme.pu
import com.phoneuse.ui.fold.FoldLayoutPolicy

/** Where the chat pane sits in the fold layouts (FoldLayoutPolicy). */
enum class ChatPaneLayout {
    NORMAL,

    /** Beside the unfolded result pane: the pane's card is not repeated in the conversation. */
    BESIDE_RESULT,

    /** A small window beside the app being operated (board UnfoldedSplit): progress header and the current request only. */
    PROGRESS,
}

/**
 * The chat screen: top bar (☰, model chip, 새 대화), the home screen or the conversation,
 * a question card when the agent asks, and the composer. Lays itself out above the keyboard.
 * The composer draft ([input]) is owned by the caller so it survives moving between layouts (fold/unfold).
 */
@Composable
fun ChatScreen(
    vm: ChatViewModel,
    homeSession: Int,
    onNewChat: () -> Unit,
    todayLayout: TodayLayout?,
    todayLayoutReady: Boolean,
    onChangeTodayLayout: (TodayLayout, (TodayLayout) -> TodayLayout) -> Unit,
    current: Long?,
    attach: AttachActions,
    model: String,
    fast: Boolean,
    showMenuButton: Boolean,
    onMenu: () -> Unit,
    onModelChip: () -> Unit,
    input: TextFieldValue,
    onInput: (TextFieldValue) -> Unit,
    onAppendSpeech: (String) -> Unit,
    modifier: Modifier = Modifier,
    memoryIds: Set<Long>? = null,
    onForgetMemory: (Long) -> Unit = {},
    memoryTexts: Set<String>? = null,
    onRestoreMemory: (com.phoneuse.chat.ForgottenMemory) -> Unit = {},
    onOpenMemory: () -> Unit = {},
    layout: ChatPaneLayout = ChatPaneLayout.NORMAL,
    /** Board Digest, from the home notification tile. */
    onOpenDigest: () -> Unit = {},
    /** Scroll position and attach sheet; held by the caller so they survive flex mode, where no chat is drawn. */
    paneState: ChatPaneState = remember { ChatPaneState() },
) {
    val c = pu
    val messages by vm.messages.collectAsState()
    val conversations by vm.conversations.collectAsState()
    val live by vm.live.collectAsState()
    val running by vm.running.collectAsState()
    val runningHere by vm.runningHere.collectAsState()
    val active by vm.activeConversation.collectAsState()
    val streaming by vm.streamingText.collectAsState()
    val liveSteps by vm.liveSteps.collectAsState()
    val liveWebSearch by vm.liveWebSearch.collectAsState()
    // Only the card of the run shown here; another chat's question shows as the banner below.
    val card by vm.cardHere.collectAsState()
    val anyCard by vm.card.collectAsState()
    val pending by vm.pending.collectAsState()
    val resumable by vm.resumable.collectAsState()
    val failure by vm.failure.collectAsState()
    val accessibilityOff by AccessibilityKeeper.needsUser.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { AttachmentStore(context) }
    var attachOpen by paneState::attachOpen
    val focus = remember { FocusRequester() }
    var focusRequest by remember { mutableStateOf(0) }
    // Single-task full control: armed here, reset when the task starts or the conversation changes.
    var fullControl by remember(current) { mutableStateOf(false) }
    var armFullControl by remember { mutableStateOf(false) }
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) runCatching { focus.requestFocus() }
    }

    val home = current == null && messages.isEmpty()
    var editingToday by rememberSaveable(home, homeSession) { mutableStateOf(false) }
    // A pending question or running task keeps its composer and stop controls.
    val fullEditor = home && editingToday && !running && card == null && !attach.busy()
    val listState = paneState.listState(current)
    // Newest content is item 0 of the reversed list. The list keeps its position by item key, so a new
    // message would land below the screen: follow new messages and the start/end of a live answer.
    // Only for a change: coming back from flex mode keeps the position the user scrolled to.
    val followKey = Triple(current, messages.lastOrNull()?.id, live)
    val reveal = paneState.reveal
    LaunchedEffect(followKey, reveal) {
        if (paneState.follow.shouldFollow(followKey) && !home) listState.animateScrollToItem(0)
        // Opened from a result notification: once that conversation's answer is here, show it from its start.
        val newest = messages.lastOrNull()
        if (reveal != null && reveal == current && !live && newest?.conversationId == reveal && newest.role == MessageRole.ASSISTANT) {
            paneState.reveal = null
            withFrameNanos { }
            revealNewestStart(listState)
        }
    }

    fun submit() {
        val t = input.text
        if (t.isBlank() && pending.isEmpty()) return
        when {
            vm.send(t, fullControl = fullControl) -> {
                onInput(TextFieldValue(""))
                attachOpen = false
                fullControl = false
            }
            pending.isNotEmpty() && (running || card != null) ->
                Toast.makeText(context, tr("You can send photos and files when the current task finishes", "사진과 파일은 지금 작업이 끝나면 보낼 수 있어요"), Toast.LENGTH_SHORT).show()
            runningHere -> Toast.makeText(context, tr("Your instruction is still here. Try Send again when the task finishes.", "지시가 입력창에 남아 있어요. 작업이 끝나면 다시 보내 주세요."), Toast.LENGTH_SHORT).show()
            running -> Toast.makeText(context, tr("You can send when the task in the other chat finishes", "다른 대화의 작업이 끝나면 보낼 수 있어요"), Toast.LENGTH_SHORT).show()
        }
    }

    val progress = layout == ChatPaneLayout.PROGRESS
    Column(modifier.fillMaxSize().background(c.bg)) {
        if (progress) {
            ProgressHeader(onStop = { vm.stop() })
        } else {
            TopBar(model, fast, showMenuButton, onMenu, onModelChip, onNewChat = onNewChat)
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (home) {
                val notifications = remember { NotificationStore.get(context) }
                val notificationVersion by notifications.changes.collectAsState()
                // Board Main "오늘 챙길 것": read again whenever a notification arrives or the home is shown.
                // A burst of notifications reads once: each arrival restarts this, and only the first read is
                // immediate (the loader queries SMS, the calendar and the notification store).
                val tilesLoaded = remember { booleanArrayOf(false) }
                val tiles by produceState(emptyList<TodayTile>(), notificationVersion) {
                    if (tilesLoaded[0]) kotlinx.coroutines.delay(TILES_DEBOUNCE_MS)
                    tilesLoaded[0] = true
                    value = try {
                        val now = ZonedDateTime.now()
                        TodaySummary.build(now, TodayLoader.load(context, now))
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
                val proactive = remember { ProactiveSystem.get(context) }
                val nudgeLog by proactive.log.entries.collectAsState()
                key(homeSession) {
                    HomeContent(
                        savedLayout = todayLayout,
                        layoutReady = todayLayoutReady,
                        onLayoutChange = onChangeTodayLayout,
                        editing = editingToday,
                        onEditingChange = { editingToday = it },
                        latest = conversations.firstOrNull(),
                        onQuickAction = { qa ->
                            onInput(TextFieldValue(qa.prompt, TextRange(qa.prompt.length)))
                            focusRequest++
                        },
                        onContinue = { vm.select(it) },
                        modifier = if (fullEditor) Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)) else Modifier.fillMaxSize(),
                        tiles = tiles,
                        tileActions = TodayTileActions(
                            onParcel = {
                                onInput(TextFieldValue(TodaySummary.PARCEL_PROMPT, TextRange(TodaySummary.PARCEL_PROMPT.length)))
                                focusRequest++
                            },
                            onDigest = onOpenDigest,
                            // The event by its time only (its title may come from someone else's invitation).
                            onEvent = { item ->
                                if (!vm.startCardPrompt(tr("Show my ${item.time} event today as a card", "오늘 ${item.time} 일정 카드로 보여줘", "把今天的 ${item.time} 日程做成卡片给我看"))) {
                                    Toast.makeText(context, tr("You can do that when the current task finishes", "지금 작업이 끝나면 할 수 있어요"), Toast.LENGTH_SHORT).show()
                                }
                            },
                        ),
                        nudgeLog = nudgeLog,
                        onNudgeAction = { sent, action -> runNudgeAction(context, sent.dedupeKey, action) { vm.startCardPrompt(it) } },
                        onNudgeClose = { proactive.ignored(it.dedupeKey) },
                    )
                }
            } else {
                MessageList(
                    if (progress) FoldLayoutPolicy.latestExchange(messages) else messages,
                    live, streaming, liveSteps, listState, Modifier.fillMaxSize(),
                    liveWebSearch = liveWebSearch,
                    memoryIds = memoryIds,
                    onForgetMemory = onForgetMemory,
                    memoryTexts = memoryTexts,
                    onRestoreMemory = onRestoreMemory,
                    onOpenMemory = onOpenMemory,
                    paneCardKey = if (layout == ChatPaneLayout.BESIDE_RESULT) FoldLayoutPolicy.resultCard(messages)?.key else null,
                    // A card button that needs the agent sends its text as the next message here.
                    onCardPrompt = { text ->
                        if (!vm.sendCardPrompt(text)) Toast.makeText(context, tr("You can do that when the current task finishes", "지금 작업이 끝나면 할 수 있어요"), Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }

        if (fullEditor) return@Column
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom))
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // A run's own failure card already offers "turn on accessibility": do not say it twice.
            if (accessibilityOff && failure == null) {
                AccessibilityBanner(onOpen = { Permissions.open(context, PermissionKey.ACCESSIBILITY) })
            }
            failure?.let { f ->
                FailureCard(
                    f,
                    onAction = { action ->
                        when (action) {
                            FailureAction.RETRY -> if (!vm.retryFailure()) {
                                Toast.makeText(
                                    context,
                                    tr("The task is still running", "작업이 아직 실행 중이에요", "任务仍在运行"),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            FailureAction.OPEN_ACCESSIBILITY ->
                                Permissions.open(context, PermissionKey.ACCESSIBILITY)
                            FailureAction.OPEN_SETTINGS -> onModelChip()
                        }
                    },
                    onCopy = {
                        copyToClipboard(
                            context,
                            Diagnostics.snapshot(
                                listOf("conversation=${f.conversationId}", "failure=${f.kind}") +
                                    f.detail.map { (label, value) -> "$label: $value" },
                            ),
                        )
                    },
                    onDismiss = { vm.dismissFailure() },
                )
            }
            resumable?.let { checkpoint ->
                ResumeBanner(
                    checkpoint,
                    onResume = { vm.resume(checkpoint) },
                    onDiscard = { vm.discardResume(checkpoint) },
                )
            }
            AnimatedVisibility(
                visible = card != null,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 },
            ) {
                // Keep showing the last card while it animates out.
                var shown by remember { mutableStateOf<ChatCard?>(null) }
                card?.let { shown = it }
                shown?.let { ChatCardView(it, onAnswer = { id, text -> vm.answer(id, text) }) }
            }
            if (running && !runningHere) {
                OtherRunBanner(asking = anyCard != null && card == null, onShow = { active?.let { vm.select(it) } })
            }
            if (pending.isNotEmpty() || attach.busy()) {
                PendingAttachments(
                    pending,
                    busy = attach.busy(),
                    onRemove = { a ->
                        vm.detach(a)
                        scope.launch { store.discard(listOf(a)) }
                    },
                )
            }
            AnimatedVisibility(
                visible = attachOpen,
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut() + slideOutVertically { it / 3 },
            ) {
                AttachSheet(attach)
            }
            // Full control is armed per message: the next typed task runs without risk cards.
            if (!runningHere && card == null) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (fullControl) c.dangerSoft else c.sunken)
                            .border(1.dp, if (fullControl) c.danger else c.line, RoundedCornerShape(13.dp))
                            .clickable(role = Role.Button) {
                                if (fullControl) fullControl = false else armFullControl = true
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(PuIcons.Shield, null, tint = if (fullControl) c.danger else c.textSub, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            tr("Full control", "전권 실행", "全权执行"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (fullControl) c.danger else c.textSub,
                        )
                    }
                    if (fullControl) {
                        Spacer(Modifier.width(6.dp))
                        Text(tr("this task only", "이번 작업만", "仅本次任务"), fontSize = 11.sp, color = c.danger)
                    }
                }
            }
            Composer(
                conversationId = current,
                value = input,
                onValueChange = onInput,
                onAppendSpeech = onAppendSpeech,
                placeholder = when {
                    card is ChatCard.Confirm -> tr("Say here if you want it different", "다르게 하려면 여기에 말해요")
                    card is ChatCard.Ask -> tr("You can type another answer", "다른 답을 써도 돼요")
                    progress && runningHere -> tr("Instruct differently", "다르게 지시")
                    runningHere -> tr("You can instruct while I work", "작업 중에도 지시할 수 있어요")
                    attachOpen || pending.isNotEmpty() -> tr("Ask with the photo", "사진과 함께 물어보기")
                    home -> tr("Ask me anything", "무엇이든 말해 주세요")
                    else -> tr("Message or task", "메시지 또는 할 일")
                },
                // Stop and steering belong to the run shown here; another conversation's run has the banner.
                running = runningHere,
                showMic = card !is ChatCard.Confirm,
                onSend = { submit() },
                onStop = { vm.stop() },
                focusRequester = focus,
                attachOpen = attachOpen,
                onAttach = { attachOpen = !attachOpen },
                hasAttachments = pending.isNotEmpty(),
            )
        }
    }

    if (armFullControl) {
        AlertDialog(
            onDismissRequest = { armFullControl = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(22.dp),
            title = { Text(tr("Full control for this task?", "이번 작업을 전권으로 실행할까요?", "本次任务全权执行？"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text) },
            text = {
                Text(
                    tr(
                        "This task will not ask before sending, paying, deleting or changing security settings. Passwords and verification codes still need you; memory writes still ask.",
                        "이번 작업은 보내기·결제·삭제·보안 설정 변경 전에 묻지 않아요. 비밀번호와 인증번호는 직접 입력해야 하고, 기억 저장은 그대로 물어봐요.",
                        "本次任务在发送、付款、删除或修改安全设置前都不再询问。密码和验证码仍需你亲自输入；记忆写入仍会确认。",
                    ),
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = c.text2,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    armFullControl = false
                    fullControl = true
                }) { Text(tr("Turn on", "켜기", "开启"), color = c.danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { armFullControl = false }) { Text(tr("Cancel", "취소"), color = c.text) }
            },
        )
    }
}

@Composable
private fun TopBar(
    model: String,
    fast: Boolean,
    showMenuButton: Boolean,
    onMenu: () -> Unit,
    onModelChip: () -> Unit,
    onNewChat: () -> Unit,
) {
    val c = pu
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(start = 6.dp, end = 6.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showMenuButton) IconBtn(PuIcons.Menu, tr("Conversations", "대화 목록"), onMenu) else Spacer(Modifier.width(44.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .clickable(role = Role.Button, onClick = onModelChip)
                    .semantics { contentDescription = tr("Model: ${modelDisplayName(model)}${if (fast) ", fast mode" else ""}. Change", "모델: ${modelDisplayName(model)}${if (fast) ", 빠른 모드" else ""}. 바꾸기", "模型：${modelDisplayName(model)}${if (fast) "，快速模式" else ""}。更改") }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    modelChipName(model),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (fast) FastTag()
                Icon(PuIcons.ChevronDown, null, tint = c.textSub, modifier = Modifier.size(14.dp))
            }
        }
        IconBtn(PuIcons.Plus, tr("New chat", "새 대화"), onNewChat)
    }
}

/** Board UnfoldedSplit: "● 다른 앱 조작 중 [■ 중단]" in place of the top bar. */
@Composable
private fun ProgressHeader(onStop: () -> Unit) {
    val c = pu
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(start = 18.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AgentDot()
        Spacer(Modifier.width(10.dp))
        Text(tr("Operating another app", "다른 앱 조작 중"), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1)
        Row(
            Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.dangerSoft)
                .clickable(role = Role.Button, onClickLabel = tr("Stop task", "작업 중단"), onClick = onStop)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c.danger))
            Text(tr("Stop", "중단"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.danger)
        }
    }
}

/** Shown when the agent is working in a different conversation than the one on screen. */
@Composable
private fun OtherRunBanner(asking: Boolean, onShow: () -> Unit) {
    val c = pu
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.liveBg)
            .clickable(role = Role.Button, onClick = onShow)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AgentDot()
        Spacer(Modifier.width(10.dp))
        Text(
            if (asking) tr("A question is waiting in another chat", "다른 대화에서 답을 기다리고 있어요") else tr("Working in another chat", "다른 대화에서 작업 중이에요"),
            Modifier.weight(1f),
            fontSize = 13.5.sp,
            color = c.liveText,
        )
        Text(tr("View", "보기"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.liveText)
    }
}

/**
 * Scrolls the reversed message list so the newest item (index 0) shows from its top: an answer taller than the
 * list would otherwise show only its end. A short answer is left where it is.
 */
private suspend fun revealNewestStart(state: LazyListState) {
    val info = state.layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == 0 } ?: return
    val viewport = info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding
    if (viewport <= 0 || item.size <= viewport) return
    state.scrollToItem(0, item.size - viewport)
}

/** Notifications arriving within this of each other re-read the home tiles once. */
private const val TILES_DEBOUNCE_MS = 2_000L

/** The system turned accessibility off and the keeper could not turn it back on; tapping opens the system screen. */
@Composable
private fun AccessibilityBanner(onOpen: () -> Unit) {
    val c = pu
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.sunken)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            tr("Accessibility is off: a task will stop midway", "접근성이 꺼져 있어요: 작업이 중간에 멈춰요", "无障碍已断开：任务会中途停下"),
            Modifier.weight(1f),
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            color = c.text,
        )
        Spacer(Modifier.width(10.dp))
        Text(tr("Turn on", "켜기", "去开启"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.accentText)
    }
}

/** Offers to continue a run that stopped mid-task (process death, stop, or a lost service). */
@Composable
private fun ResumeBanner(checkpoint: RunCheckpoint, onResume: () -> Unit, onDiscard: () -> Unit) {
    val c = pu
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.sunken)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            tr(
                "Task interrupted after ${checkpoint.stepCount} steps",
                "${checkpoint.stepCount}단계에서 작업이 중단됐어요",
                "任务在第 ${checkpoint.stepCount} 步中断",
            ),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.text,
        )
        Text(
            tr(
                "Continue from the current screen; finished steps are not repeated.",
                "지금 화면에서 이어서 해요. 끝난 단계는 다시 하지 않아요.",
            ),
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = c.textSub,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PuButton(tr("Resume", "이어서 하기"), onResume, height = 40.dp, radius = 12.dp, fontSize = 14)
            Text(
                tr("Discard", "버리기"),
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onDiscard)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                fontSize = 13.5.sp,
                color = c.textSub,
            )
        }
    }
}
