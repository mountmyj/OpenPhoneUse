package com.phoneuse.app

import com.phoneuse.agent.FailureReason
import com.phoneuse.i18n.tr

/** What ended a run, in the terms the chat's error card speaks: a short cause and the next action. */
enum class FailureKind {
    SERVICE_MISSING,
    SERVICE_LOST,
    OVERLAY_FAILED,
    NOT_SIGNED_IN,
    AUTH,
    RATE_LIMIT,
    QUOTA,
    NETWORK,
    CONTEXT_OVERFLOW,
    STEP_LIMIT,
    UNKNOWN,
}

/** A button on the error card. Copy diagnostics is offered on every card and is not listed here. */
enum class FailureAction { RETRY, OPEN_ACCESSIBILITY, OPEN_SETTINGS }

/**
 * One run's failure as the chat shows it. [detail] holds only technical facts (error code, provider, HTTP status,
 * steps, exception class): never the model's message, screen text or an API key, because the card's copy button
 * becomes the diagnostics report.
 */
data class RunFailure(
    val conversationId: Long,
    val kind: FailureKind,
    val detail: List<Pair<String, String>>,
)

/** The pure rules behind [RunFailure]: kind, buttons and detail rows; unit-tested without Android. */
internal object FailureRules {
    /** [accessibilityConnected] decides whether a service failure means "missing" or "dropped while running". */
    fun kind(reason: FailureReason?, accessibilityConnected: Boolean): FailureKind = when (reason) {
        FailureReason.SERVICE ->
            if (accessibilityConnected) FailureKind.SERVICE_LOST else FailureKind.SERVICE_MISSING
        FailureReason.AUTH -> FailureKind.AUTH
        FailureReason.RATE_LIMIT -> FailureKind.RATE_LIMIT
        FailureReason.QUOTA -> FailureKind.QUOTA
        FailureReason.NETWORK -> FailureKind.NETWORK
        FailureReason.CONTEXT_OVERFLOW -> FailureKind.CONTEXT_OVERFLOW
        FailureReason.STEP_LIMIT -> FailureKind.STEP_LIMIT
        FailureReason.UNKNOWN, null -> FailureKind.UNKNOWN
    }

    /**
     * The next step for [kind], with the live accessibility state: a card that says "turn it on" must disappear
     * as soon as the service is back, and a live service is never asked to be turned on.
     */
    fun actions(kind: FailureKind, accessibilityConnected: Boolean): List<FailureAction> = when (kind) {
        FailureKind.SERVICE_MISSING, FailureKind.SERVICE_LOST ->
            if (accessibilityConnected) listOf(FailureAction.RETRY) else listOf(FailureAction.OPEN_ACCESSIBILITY)
        FailureKind.OVERLAY_FAILED -> listOf(FailureAction.RETRY)
        FailureKind.NOT_SIGNED_IN, FailureKind.AUTH, FailureKind.QUOTA -> listOf(FailureAction.OPEN_SETTINGS)
        FailureKind.RATE_LIMIT, FailureKind.NETWORK, FailureKind.STEP_LIMIT, FailureKind.UNKNOWN ->
            listOf(FailureAction.RETRY)
        // Starting over in a new chat is the only fix; the title says so.
        FailureKind.CONTEXT_OVERFLOW -> emptyList()
    }

    fun title(kind: FailureKind, accessibilityConnected: Boolean = false): String = when (kind) {
        FailureKind.SERVICE_MISSING ->
            // The card stays while the user goes to Settings; once the service is back it must not still say "off".
            if (accessibilityConnected) tr(
                "The accessibility service is back. Try again",
                "접근성 서비스가 다시 연결됐어요. 다시 시도해 주세요",
                "无障碍服务已连接，可以重试",
            ) else tr(
                "The accessibility service is off",
                "접근성 서비스가 꺼져 있어요",
                "无障碍服务没有开启",
            )
        FailureKind.SERVICE_LOST -> tr(
            "The accessibility connection dropped during the task",
            "작업 중 접근성 서비스 연결이 끊겼어요",
            "任务运行时无障碍服务断开了",
        )
        FailureKind.OVERLAY_FAILED -> tr(
            "Couldn't show the control panel, but the accessibility service is still on",
            "조작 패널을 띄우지 못했어요. 접근성 서비스는 켜져 있어요.",
            "无法显示操作浮窗，但无障碍服务仍在运行",
        )
        FailureKind.NOT_SIGNED_IN -> tr(
            "Sign in or add an API key in Settings",
            "설정에서 로그인하거나 API 키를 넣어 주세요",
            "请在设置中登录或添加 API 密钥",
        )
        FailureKind.AUTH -> tr(
            "The model refused the sign-in or API key",
            "모델이 로그인이나 API 키를 거부했어요",
            "模型拒绝了登录或 API 密钥",
        )
        FailureKind.RATE_LIMIT -> tr(
            "The model is busy (rate limited)",
            "모델 요청이 너무 많아요(속도 제한)",
            "模型请求过多（速率限制）",
        )
        FailureKind.QUOTA -> tr(
            "The model's usage limit is used up",
            "모델 사용 한도에 도달했어요",
            "模型额度已用尽",
        )
        FailureKind.NETWORK -> tr(
            "Couldn't reach the model",
            "모델에 연결하지 못했어요",
            "无法连接模型服务",
        )
        FailureKind.CONTEXT_OVERFLOW -> tr(
            "The conversation is too long for the model. Start a new chat",
            "대화가 너무 길어 모델이 처리할 수 없어요. 새 대화에서 다시 시도해 주세요",
            "对话太长，模型无法处理。请新开一个对话",
        )
        FailureKind.STEP_LIMIT -> tr(
            "Stopped at the task step limit",
            "작업 단계 한도에서 멈췄어요",
            "已达到任务步数上限",
        )
        FailureKind.UNKNOWN -> tr(
            "Something went wrong",
            "오류가 발생했어요",
            "出错了",
        )
    }

    /** Technical rows only; [provider] is a host or provider name, [exception] a class name. */
    fun details(
        kind: FailureKind,
        provider: String?,
        model: String?,
        httpStatus: Int?,
        steps: Int,
        exception: String?,
    ): List<Pair<String, String>> = buildList {
        add(tr("Code", "코드", "错误码") to kind.name)
        if (!provider.isNullOrBlank()) {
            add(tr("Provider", "제공자", "服务商") to listOfNotNull(provider, model?.takeIf { it.isNotBlank() }).joinToString(" · "))
        }
        httpStatus?.let { add("HTTP" to it.toString()) }
        if (steps > 0) add(tr("Steps done", "진행한 단계", "已完成步骤") to steps.toString())
        if (!exception.isNullOrBlank()) add(tr("Exception", "예외", "异常") to exception)
    }
}
