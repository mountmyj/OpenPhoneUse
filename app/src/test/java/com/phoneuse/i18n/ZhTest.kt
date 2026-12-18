package com.phoneuse.i18n

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.phoneuse.proactive.BriefingText
import com.phoneuse.proactive.NudgeAction
import com.phoneuse.proactive.NudgeKind
import com.phoneuse.routine.RoutineText
import com.phoneuse.understand.ParcelStage
import java.time.DayOfWeek
import java.time.ZoneId

/**
 * The main screens in Chinese: a string that is missing from the dictionary falls back to English, so these are
 * the ones a user sees on the home screen, in a chat, in the drawer, on the overlay and in a notification.
 */
class ZhTest {
    @After
    fun reset() {
        Lang.setOverride(AppLanguage.SYSTEM)
    }

    private fun check(english: String, chinese: String) {
        assertEquals(english, chinese, tr(english, "번역"))
        assertNotEquals(english, tr(english, "번역"))
    }

    @Test
    fun homeAndDrawerAreChinese() {
        Lang.setOverride(AppLanguage.CHINESE)
        for ((en, zh) in listOf(
            "New chat" to "新对话",
            "No chats yet" to "还没有对话",
            "Chats pile up here once you ask for something." to "你交代事情后，对话会攒在这里。",
            "Delete this chat?" to "删除这个对话？",
            "Docs" to "文档",
            "Routines" to "例行任务",
            "Today" to "今天",
            "Upcoming" to "即将到来",
            "Needs reply" to "待回复",
            "Parcels" to "包裹",
            "Unread alerts" to "未读提醒",
            "Add event" to "添加日程",
            "Ask me anything" to "问我任何事",
        )) check(en, zh)
    }

    @Test
    fun chatAndComposerAreChinese() {
        Lang.setOverride(AppLanguage.CHINESE)
        for ((en, zh) in listOf(
            "Message or task" to "发消息或交代任务",
            "Stop" to "停止",
            "Thinking" to "思考中",
            "Resume" to "继续",
            "Discard" to "丢弃",
            "Continue from the current screen; finished steps are not repeated." to "从当前屏幕接着做；已完成的步骤不会重来。",
            "You can do that when the current task finishes" to "当前任务结束后就能做",
            "Working in another chat" to "正在另一个对话里工作",
            "Collapsed" to "已收起",
        )) check(en, zh)
    }

    @Test
    fun overlayIsChinese() {
        Lang.setOverride(AppLanguage.CHINESE)
        for ((en, zh) in listOf(
            "Operating the phone" to "正在操作手机",
            "Operating another app" to "正在操作另一个 App",
            "Screen touch is locked while I work" to "我操作时屏幕触控已锁定",
            "Add instruction…" to "补充指令…",
            "Show the panel" to "显示面板",
            "Fold the panel" to "收起面板",
            "Waiting for your answer" to "等你回答",
            "Wrapping up" to "收尾中",
            "Tell me if you want it different" to "想改就告诉我",
        )) check(en, zh)
    }

    @Test
    fun cardsAndNotificationsAreChinese() {
        Lang.setOverride(AppLanguage.CHINESE)
        for ((en, zh) in listOf(
            "Copy" to "复制",
            "Sources" to "来源",
            "Send as text" to "作为短信发送",
            "Save as note" to "存为备注",
            "Allow" to "允许",
            "Deny" to "拒绝",
            "Approve" to "允许",
            "Review" to "查看",
            "Your turn" to "该你了",
            "Needs your OK" to "需要你确认",
            "Question for you" to "有个问题问你",
            "Reply queued: sends when the current task ends" to "回复已排队：当前任务结束后发送",
            "Ask a follow-up" to "继续追问",
            "Accessibility service was turned off" to "无障碍服务已断开",
            "Tap to turn it back on." to "点此重新开启。",
            "Retry" to "重试",
            "Turn on accessibility" to "去开无障碍",
            "Open settings" to "打开设置",
            "Show details" to "展开详情",
            "Copy diagnostics" to "复制诊断信息",
        )) check(en, zh)
    }

    @Test
    fun routinesAreChinese() {
        Lang.setOverride(AppLanguage.CHINESE)
        for ((en, zh) in listOf(
            "New routine" to "新例行任务",
            "When" to "何时",
            "Conditions" to "条件",
            "What to do" to "做什么",
            "Save routine" to "保存例行任务",
            "Every day" to "每天",
            "Weekdays" to "工作日",
            "Mon" to "周一",
            "Charger, earphones, car" to "充电、耳机、车载",
            "Morning briefing" to "早晨简报",
            "Notification access" to "通知读取",
        )) check(en, zh)
        // Dynamic lines take the Chinese branch, including the weekday list and minutes.
        assertEquals("提前 30 分钟", tr("30 min before", "30분 전", "提前 30 分钟"))
        assertEquals("每天", RoutineText.days(emptySet()))
        assertEquals("星期一", RoutineText.days(setOf(DayOfWeek.MONDAY)))
        assertEquals("周一、周三", RoutineText.days(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)))
        assertEquals("30 分钟", RoutineText.minutes(30))
    }

    @Test
    fun proactiveHelpIsChinese() {
        Lang.setOverride(AppLanguage.CHINESE)
        fun isChinese(s: String) = s.any { it.code in 0x4e00..0x9fff }
        val labels = listOf(
            NudgeKind.BRIEFING to "早晨简报",
            NudgeKind.LEAVE to "该出发了",
            NudgeKind.REPLY to "还没回复",
            NudgeKind.ANNIVERSARY to "纪念日",
            NudgeKind.DELIVERY to "快递 · 支付",
            NudgeKind.UNUSUAL_PAYMENT to "异常支付",
            NudgeKind.TODO to "待办到期",
            NudgeKind.ROUTINE to "重复请求 → 例行任务建议",
        )
        for ((kind, zh) in labels) {
            assertEquals(zh, kind.label)
            assertTrue(kind.sub, isChinese(kind.sub))
        }
        assertEquals("稍后", NudgeAction.later().label)
        assertEquals("早上好", BriefingText.TITLE)
        assertEquals("已揽收", ParcelStage.RECEIVED.label())
        assertTrue(isChinese(BriefingText.WEATHER_INSTRUCTIONS))
        assertEquals(
            "今天没有剩下的日程。 今天有 1 个快递送达。 夜间有 2 条消息需要回复。",
            BriefingText.body(emptyList(), 1, 2, ZoneId.of("Asia/Shanghai")),
        )
    }

    @Test
    fun proactiveHelpStaysEnglishByDefault() {
        Lang.setOverride(AppLanguage.ENGLISH)
        assertEquals("Morning briefing", NudgeKind.BRIEFING.label)
        assertEquals("Later", NudgeAction.later().label)
        assertEquals("Good morning", BriefingText.TITLE)
        assertEquals("Received", ParcelStage.RECEIVED.label())
    }
}
