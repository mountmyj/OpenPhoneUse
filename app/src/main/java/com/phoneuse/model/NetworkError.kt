package com.phoneuse.model

import com.phoneuse.i18n.tr

/**
 * The user-facing text of a network failure. A blocked connection to a loopback address is almost always the
 * phone's HTTP proxy (a helper app that is not running); name the cause instead of showing only "Failed to connect".
 */
internal object NetworkError {
    private val loopback = Regex("""(127\.0\.0\.1|localhost):\d+""")

    fun text(e: Throwable): String {
        val raw = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
        val proxy = loopback.find(raw)?.value
        return if (proxy != null) {
            tr(
                "Network error: couldn't reach the phone's HTTP proxy $proxy. Start the proxy app or turn the proxy off in Settings.",
                "네트워크 오류: 휴대폰 HTTP 프록시 $proxy 에 연결하지 못했어요. 프록시 앱을 켜거나 설정에서 프록시를 끄세요.",
                "网络错误：无法连接手机 HTTP 代理 $proxy。请启动代理应用，或在设置中关闭代理。",
            )
        } else {
            tr("Network error: $raw", "네트워크 오류: $raw", "网络错误：$raw")
        }
    }
}
