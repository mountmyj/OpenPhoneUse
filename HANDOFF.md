# OpenPhoneUse 交接文档

> 用途：新开对话继续开发。最后更新：2026-12-14。
> 仓库：`G:\PhoneApp\openphone`（`joungminsung/OpenPhoneUse`，MIT）
> 当前提交：以 `git log -1` 为准；第 4 项功能提交 `9ebe42f`；第 5 项见 `git log` 的 `feat: keep accessibility on...`；第 6 项见 `feat: docs, clipboard and faster text input`；基线 `bb6aec9`；上游基线 `474af3d`。

---

## 0. 当前状态（先看这里）

- 已完成：第 1 项一键授权、第 2 项步数上限、第 3 项断点续跑（含完整续跑验收）、第 4 项详细错误信息与诊断、第 5 项自动维持无障碍、第 6 项文字/代码输入加速（Docs、剪贴板、fill_fields、append/observe）。
- 工作区干净；真机已安装 **0.0.11 debug**。
- 真机：vivo V1916A / Android 11（SDK 30），USB `a0d33cc1`；无障碍已开启；“自动维持无障碍”开关为开。
- 模型：OpenAI 兼容 · `dashscope.aliyuncs.com` · `deepseek-v4.1-flash-1017`。**不要改配置，不要动已保存的 key。**
- 下一项：**第 7 项 中文主界面**（第 4 节）。
- 第 4 项唯一未真机复现的分支：`OVERLAY_FAILED`（服务在线但系统拒绝浮窗），由单测和代码审查覆盖。

---

## 1. 环境与构建

- 本机 JDK：`E:\ACM\jdk-21.0.11`（Gradle 用 JDK 21；`java` 在 PATH 里是 17，也能用）
- Android SDK：`G:\PhoneApp\androidsdk`
  - 已安装 `platforms;android-37.0`、`build-tools;37.0.0`（本次新装）
  - `local.properties` 已写好：`sdk.dir=G\:\\PhoneApp\\androidsdk`（被 gitignore）
- 首次构建可能较慢；Gradle wrapper `9.9.3` 已在缓存。

常用命令（PowerShell）：

```powershell
cd G:\PhoneApp\openphone
$env:JAVA_HOME='E:\ACM\jdk-21.0.11'
.\gradlew.bat :app:testDebugUnitTest --rerun-tasks
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat :app:assembleRelease
```

测试注意：Gradle 的 test filter 不算 task input，跑过 `--tests` 后全量测试可能显示 UP-TO-DATE；要全量请加 `--rerun-tasks`。

每个大项的收尾关卡：全量单测（`--rerun-tasks`）和 `assembleRelease` 都通过，才进入下一项。

---

## 2. 已完成的内容

### 2.1 一键授权（Shizuku）

- 设置 → 手机权限 → **Onetap setup / 一键设置**：无障碍、通知读取、电池优化例外、运行时权限一次写入。
- 新文件：
  - `app/src/main/java/com/phoneuse/auth/ShizukuGrant.kt`
  - `app/src/main/java/com/phoneuse/auth/UserService.kt`
  - `app/src/main/java/com/phoneuse/auth/ShizukuCommands.kt`
  - `app/src/main/aidl/com/phoneuse/auth/IUserService.aidl`
  - `app/src/test/java/com/phoneuse/auth/ShizukuCommandsTest.kt`
- 依赖：`dev.rikka.shizuku:api/provider 13.1.5`；Manifest 注册 provider；`proguard-rules.pro` 保留 Shizuku。
- 已验证：真机一次授权后四项全部生效；重复授权幂等。

### 2.2 任务步数上限

- 设置 → 手机控制 → **任务步数上限**：150 / 400（默认）/ 800 / 不限制。
- 到限弹确认卡继续，不重来；不限制仍有 2,000 步安全线；`delegate` 上限 30 → 60。
- 改动：`AgentLoop.kt`、`Helper.kt`、`ScreenToolSpecs.kt`、`AgentRunner.kt`、`SettingsStore.kt`、`SettingsScreen.kt`、`ToolSpecsPinTest` 哈希。

### 2.3 断点续跑

- 数据库 v10 新增 `run_checkpoints`（7 天保留）。
- 每步保存 + 流式回答每 2 秒保存草稿；进程被杀/停止/无障碍掉线后，启动时自动打开该会话并显示 **Resume / Discard**。
- 续跑不重复写用户消息，注入开发者备注（已完成步骤 + 计划 + 半截回答）；如果中断前出现过确认卡，续跑前会再次确认。
- 新文件：
  - `app/src/main/java/com/phoneuse/chat/RunCheckpoint.kt`
  - `app/src/main/java/com/phoneuse/app/CheckpointSink.kt`
  - `app/src/main/java/com/phoneuse/app/ResumeNote.kt`
  - `app/src/test/java/com/phoneuse/app/ResumeNoteTest.kt`
- 改动：`ChatDbSchema.kt`、`ChatRepository.kt`、`SqliteChatRepository.kt`、`AgentRunner.kt`、`RunSteps.kt`、`ChatViewModel.kt`、`ChatScreen.kt`、`MainActivity.kt`、`ConversationStart.kt`、`ChatDbSchemaTest.kt`。
- 已验证：真机横幅、续跑步骤累加（5→9→13→21）、force-stop 后冷启动提示、Discard 删除断点。
- **完整端到端已通过**（第 5 项之后）：长任务跑到第 4 步时停掉 Shizuku 并删除无障碍 → 任务以 `SERVICE_LOST` 停下并留下断点 → 横幅“Task interrupted after 4 steps” → 重新启动 Shizuku 点 **Resume** → 从当前 Settings 屏幕继续、自动恢复无障碍、跑到 `FINISHED`（5 步）；用户消息只有一条，答案正确（“最后一项是 帐号与同步”）。

### 2.4 代理、Qwen 配置与中文（本次新增）

- 代理：
  - 默认跟随手机 HTTP 代理（`AppProxy`），设置 → 手机控制 → **使用手机的 HTTP 代理** 可关闭。
  - 当前真机设置：**关闭**（直连）。
  - 新文件 `app/src/main/java/com/phoneuse/app/AppProxy.kt`；`SettingsStore` 新增 `use_system_proxy`。
- Qwen：
  - Settings 的 OpenAI-compatible 预设新增 **Qwen (China)**：`https://dashscope.aliyuncs.com/compatible-mode/v1/`
  - 兼容服务器不返回模型列表时给建议：`CompatibleModels.kt`（Qwen/DeepSeek/Moonshot/SiliconFlow）。
  - 当前真机配置（2026-12-14 第 4 项验证时观察到；第 4 项没有改动任何配置）：
    - 模式：Other（OpenAI-compatible）
    - Base URL：`https://dashscope.aliyuncs.com/compatible-mode/v1/`（诊断页只显示 host）
    - Model：`deepseek-v4.1-flash-1017`（已不是 `qwen-plus`，以真机为准）
    - API key：已加密保存（**不要写进任何文档/提交**）
  - 已验证：China 端点 `/models` 200；聊天正常返回。
  - International 端点对该 key 返回 401，不要切回 `dashscope-intl`。
- 中文：
  - 设置、模型选择、权限页已中文；其他页面未翻译时回落英文。
  - 新文件：`i18n/Zh.kt`（字典）、`i18n/LanguagePrefs.kt`。
  - `Lang` 增加 `AppLanguage { SYSTEM, ENGLISH, KOREAN, CHINESE }`、`Lang.chinese`、`tr(en, ko, zh)`。
  - 设置 → 显示与语音 → **语言**：跟随系统 / English / 한국어 / 中文，切换后 `recreate()`。
  - 当前真机语言：**中文**。
- 错误提示：
  - 代理不可达时提示具体代理地址；模型列表 401/403 时提示“已保存模型仍可用，可手动输入 ID”。

### 2.5 详细错误信息与诊断（第 4 项）

- 错误卡（聊天输入框上方）：
  - 一句原因 + 可展开详情（错误码、服务商 host、模型、HTTP 状态、已完成步骤、异常类名）+ 主操作（去开无障碍 / 去设置 / 重试）+ 复制诊断 + 关闭。
  - 只保留在本次进程内；失败文字仍保存为回复，重启后只失去详情和按钮。
- 无障碍误报修复：
  - `OverlaySession.engage()` 返回 `EngageResult { ENGAGED, SERVICE_OFF, OVERLAY_REFUSED }`；只有 SERVICE_OFF 才提示开无障碍。
  - 服务恢复在线后，卡片标题改为“无障碍服务已连接，可以重试”，按钮从“去开无障碍”变成“重试”。
  - 任务中途掉线（有断点）只显示 Resume 横幅，不再叠加错误卡。
- 重试：
  - 有步骤的失败 → 复用断点续跑。
  - 纯聊天失败 → 重发最后一条用户消息，不重复插入气泡（`storeMessage=false`）。
- 诊断：
  - 设置 → 关于 → **诊断信息**；复制内容含版本、机型、语言、权限、auth 模式、服务商 host、模型、最近 500 条事件。
  - 不含屏幕文字、聊天内容、API key；`Diagnostics.redact()` 再兜底。
  - 日志落在 `filesDir/diagnostics.log`（约 200KB 上限），崩溃经 `Thread.setDefaultUncaughtExceptionHandler` 记录。
- 新增文件：`app/RunFailure.kt`、`app/Diagnostics.kt`、`ui/chat/FailureCard.kt`、`ui/settings/DiagnosticsPage.kt`。
- 测试：`RunFailureTest.kt`、`DiagnosticsTest.kt`；`AgentLoopTest` 增加 AUTH/QUOTA/NETWORK/SERVICE/STEP_LIMIT 断言。
- 已验证（真机）：
  - 断网 → NETWORK 卡，详情显示 host/model/exception；恢复后重试成功且用户气泡只有一条。
  - 关闭无障碍 → SERVICE_MISSING 卡 + 去开无障碍；开启后标题和按钮自动切换为“可以重试”。
  - 任务中途关闭无障碍 → 只显示 Resume 横幅（3 steps），诊断记录 `failure=SERVICE_LOST`。
  - 诊断页内容无 key/消息/屏幕文字。
- **未真机复现**：`OVERLAY_FAILED`（服务在线但系统拒绝浮窗）只能靠映射单测和代码审查覆盖。
- **未做**：错误卡“复制诊断”的剪贴板回读；诊断页展示的内容已逐项核对（无 key/消息/屏幕文字）。

### 2.6 自动维持无障碍（第 5 项）

- 运行中掉线自动恢复：
  - 任务运行时前台服务（`RunForegroundService`，`specialUse`）保活进程；掉线后 Watchdog 等 2 秒，Shizuku 可用就重写 `enabled_accessibility_services`（已列出时先移除再写回以强制重绑）+ `accessibility_enabled 1`，最多等 2 秒校验。
  - 任务不再因短暂掉线直接失败：运行中的连接监视器给 8 秒恢复窗口，恢复后重建浮窗（`OverlaySession.reattach`）；掉线期间正在执行的步骤会最多等 6 秒（`ToolExecutor.serviceBack`），服务回来后给模型一个 ERROR 结果并继续，而不是结束整个任务；需要设备时 `engage()` 会先尝试修复。
  - 真机实测：掉线后 0.4–2.3 秒恢复；两次长任务中途掉线均继续跑完（`FINISHED`，无失败卡）。
- 无 Shizuku / 修复失败：
  - 固定 id 通知“无障碍服务已断开 / 点此重新开启”，点击直接进系统无障碍页；聊天页底部横条“无障碍已断开：任务会中途停下 · 去开启”。恢复后通知和横条自动消失。
- 后台与开机检查：
  - WorkManager 每 15 分钟检查一次（不调模型）；系统列表里仍启用但没连接就修复，用户从系统设置关掉的不再自动打开。
  - `MY_PACKAGE_REPLACED` / 开机后等 10 秒检查，只发“一键恢复”通知（不静默修复，重启后 Shizuku 通常没启动）。
- 设置：手机控制 → **自动维持无障碍**（默认开）；关闭后不修复、不发通知。
- 权限页底部新增“让系统不要杀掉 OpenPhoneUse”：vivo/小米/华为/OPPO/三星自启动路径 + “打开自启动设置”（按品牌尝试，失败回落应用详情页）。
- 新文件：
  - `app/src/main/java/com/phoneuse/service/AccessibilityKeeper.kt`
  - `app/src/main/java/com/phoneuse/service/AccessibilityKeeperWorker.kt`
  - `app/src/main/java/com/phoneuse/app/RunForegroundService.kt`
  - `app/src/test/java/com/phoneuse/service/AccessibilityKeeperTest.kt`
- 改动：`ShizukuGrant.kt`（`repairAccessibility`）、`ShizukuCommands.kt`（`without`）、`AgentRunner.kt`、`OverlaySession.kt`、`ToolExecutor.kt`、`SettingsStore.kt`、`SettingsScreen.kt`、`Permissions.kt`、`Notifier.kt`、`RoutineScheduler.kt`、`AppGraph.kt`、`PhoneUseApp.kt`、`AndroidManifest.xml`。
- 已验证（真机）：
  - Shizuku 运行时删除无障碍设置：0.4–2.3 秒内自动恢复并重新绑定。
  - 任务中途删除无障碍：任务继续并跑完；诊断记录 `accessibility lost; repairing` → `accessibility repaired`。
  - 停掉 Shizuku 后删除无障碍：通知出现，点击进入系统无障碍页；恢复后通知与聊天横条自动消失。
  - 关闭“自动维持无障碍”后删除无障碍：10 秒内不恢复、不通知；重新打开后恢复。
  - 任务期间 `dumpsys activity services` 显示 `RunForegroundService isForeground=true foregroundId=4101`，任务结束即停止。
- 未真机验证：重启手机后的开机通知（`BOOT_COMPLETED` 分支；逻辑与失败通知相同，`AccessibilityKeeperTest` 覆盖规则）。

### 2.7 文字/代码输入加速（第 6 项）

- 文档（Docs）：
  - 抽屉 → **Docs**：列表、编辑器（名称 + 正文）、Copy、Save；每个文档存成 `filesDir/docs` 下的一个 `.md` 文件，不需要存储权限。
  - 工具 `write_doc` / `append_doc` / `read_doc` / `list_docs`；读取上限 12,000 字符，单个文档上限 200,000 字符；名字不能带路径。
  - 文档是用户自己的文字，读取不会把本次运行标记为“读过第三方内容”。
- 剪贴板：`copy_text` 写系统剪贴板；`paste_text` 对可编辑元素执行 ACTION_PASTE（先 copy_text）。粘贴失败时提示改用 type_text。
- `type_text`：`mode: replace|append`（append 保留字段原有内容）；`observe: false` 跳过输入后的读屏（需要时再 get_screen）。
- `fill_fields`：一次读屏填多个字段（`index` 或可见标签），拒绝密码/卡号/证件字段，不按回车；发送或保存仍需单独确认。
- 新文件：`files/DocsStore.kt`、`agent/DocsModule.kt`、`agent/ClipboardModule.kt`、`ui/docs/DocsScreen.kt`；测试 `DocsStoreTest.kt`。
- 改动：`ScreenToolSpecs.kt`、`ToolExecutor.kt`、`DeviceController.kt`、`AccessibilityDeviceController.kt`、`OverlaySession.kt`、`ToolRegistry.kt`、`DrawerContent.kt`、`MainActivity.kt`、`ToolSpecsPinTest.kt`（新哈希）、`ToolExecutorTest.kt`。
- 已验证（真机）：
  - Docs 页新建并保存 `demo`，`files/docs/demo.md` 内容正确，列表显示字符数。
  - 任务“写 agentnote、读回并复制到剪贴板”：文件写入正确，任务 `FINISHED`。
  - 任务“打开设置搜索框并用 paste_text 粘贴剪贴板”：paste_text 直接成功（4 步），答案确认搜索框显示剪贴板内容。
  - 单测：fill_fields 一次填两个字段；type_text append + observe:false；paste_text 路由；文档名路径穿越被拒。
- 未真机验证：`append_doc` / `list_docs` 只经单测与代码审查（与 write/read 共用 `DocsStore`）。

### 2.8 验证状态

- 第 6 项收尾：全量单测（`testDebugUnitTest --rerun-tasks`，含 `DocsStoreTest`、fill_fields/append/paste_text 测试）通过；`assembleRelease`（R8）通过。
- 第 5 项收尾：全量单测（`testDebugUnitTest --rerun-tasks`，含新增 `AccessibilityKeeperTest`、`ShizukuCommands.without`）通过；`assembleRelease`（R8）通过。
- 第 4 项收尾（commit `9ebe42f`）：全量单测（`testDebugUnitTest --rerun-tasks`）通过；`assembleRelease`（R8）通过。
- Debug 构建/安装：通过（0.0.11）。
- 真机：vivo V1916A，Android 11（SDK 30），USB `a0d33cc1`。

---

## 3. 真机当前状态

- 安装的是**最新 debug 包**（版本 0.0.11），覆盖原版安装，数据保留。
- 无障碍服务：已启用并绑定（`com.phoneuse/com.phoneuse.service.PhoneUseAccessibilityService`）。
- “自动维持无障碍”：**开**（设置 → 手机控制）。
- 通知读取：已启用。
- Shizuku：`moe.shizuku.privileged.api` 13.6.0，服务端已启动；本机是用 adb 手动拉起的（`adb shell "nohup /data/local/tmp/shizuku >/dev/null 2>&1 &"`），重启后不自动运行。
- 手机全局代理：`127.0.0.1:8888`（系统里仍设置着，代理 App 可能没开）；OpenPhoneUse 当前设置为**不使用**该代理。
- 模型：OpenAI 兼容 · `dashscope.aliyuncs.com` · `deepseek-v4.1-flash-1017`（第 5 项未改动）。
- 测试数据：会话列表里新增第 3/5/6 项验收用的 “Open Settings…” “Write a doc…” 等会话（conv 15–24）；可按需删除。第 6 项的测试文档已删除；`run_checkpoints` 只剩 conv 8 的旧 `FAILED` 行（7 天后清理）。
- Docs：`files/docs` 为空（测试文档已删），抽屉 → Docs 可新建。
- **安全**：用户的模型 API key 已在聊天里出现过，建议轮换；换 key 后：设置 → 其他 → 粘贴新 key → 保存。

---

## 4. 剩余任务

第 1–6 项已完成；剩余第 7 项中文主界面。

### 第 6 项：文字/代码输入加速（已完成）

已完成，见 2.7。文件工作区/文件浏览器（第 5 条可选）未做。

### 第 7 项：中文主界面

已确认决策：

- 首页、聊天页、抽屉、输入框、消息列表、结果卡、浮窗/进度条、通知文案全部中文。
- 沿用 `tr(en, ko)` + `Zh` 字典，动态文案用 `tr(en, ko, zh)`；不复制 strings.xml。
- 设置/模型/权限/诊断页已中文，作为基准。

计划改动：

1. 盘点主界面所有 `tr(...)` 英文字符串（HomeContent、TodayTiles、ChatScreen、Composer、MessageList、CardViews、DrawerContent、OverlayUi、Notifier/NotifyText、ResumeBanner、权限/确认卡文案）。
2. 静态文案补 `i18n/Zh.kt`；带变量或计数的用三参数 `tr`。
3. 新增 `ZhTest`：中文模式下主界面关键文案不得回落英文（至少首页、聊天、输入框、Resume、错误卡）。
4. 真机切中文逐页验收（首页/聊天/抽屉/输入/卡片/浮窗/通知），并检查截断与按钮宽度。

### 收尾

- 清理测试会话/断点（可选）。
- 开始第 6 项：文字/代码输入加速。

---

## 5. 已知问题与风险

1. **vivo 后台掉无障碍**：仍会发生，但第 5 项会在 0.4–2.3 秒内自动恢复（需 Shizuku 在运行），任务不再因此中断；无法恢复时通知 + 聊天横条。
2. **非 root 的 Shizuku 重启后不自动运行**：重启后只能通知 + 手动启动/一键恢复；第 5 项按此设计。本机当前 Shizuku 是用 adb 手动拉起的。
3. **自动维持默认开**：用户从系统设置主动关掉无障碍，会被自动重新打开；要彻底关掉需在 App 的“自动维持无障碍”开关里关。这是该功能的语义，但属于敏感权限自动化，后续若要更保守可改默认值。
4. **短暂掉线的重试语义**：掉线期间正在执行的步骤会最多等 6 秒；服务回来时该步骤记为 ERROR（“服务已重连，先重新看屏幕”），由模型重试。极少数已执行但结果未返回的动作（如发送）可能需要模型核对屏幕，现有确认卡仍会再次拦截。
5. **Qwen International 端点 401**：当前 key 只适用 China 端点，不要切回 `dashscope-intl`。
6. **Qwen 兼容接口可能不返回模型列表**：已有 Qwen 建议和手动输入兜底。
7. **API key 已泄露在聊天记录**：务必轮换；不要把 key 写进交接文档或提交。
8. **断点安全边界**：只用 `sawCard` 判断“中断前有确认卡”；用户授权过的发送/付款若没弹卡，续跑可能不二次确认。第 4 项未补更精确的 risk 元数据。
9. **CRLF 警告**：`ChatScreen.kt`、`ShizukuGrant.kt` 被工具写过，git 提示 CRLF→LF；不影响编译。
10. **提交状态**：基线 `bb6aec9`、第 4 项 `9ebe42f`、第 5 项待提交；`local.properties` 是 gitignored。
11. **测试数据**：真机有测试会话；release 包未安装（当前是 debug）。
12. **`OVERLAY_FAILED` 未真机复现**：服务在线但系统拒绝浮窗的分支，只有映射单测和代码审查覆盖。
13. **诊断日志无清理入口**：文件自动封顶约 200KB，暂不做“清空日志”按钮。
14. **开机通知未真机验证**：`BOOT_COMPLETED` 分支与失败通知共用同一套代码，规则由 `AccessibilityKeeperTest` 覆盖。
15. **文档在 App 私有目录**：`files/docs` 不在备份里（`allowBackup=false`），卸载或清除数据会一起删除；需要长期保留的文档请先 Copy 到别处。
16. **paste_text 依赖目标 App**：不支持 ACTION_PASTE 的输入框会失败，提示改用 type_text；复制到剪贴板时系统会显示“已复制”提示（Android 13+）。
17. **fill_fields 不提交**：只填字段，不按回车；发送/保存仍需模型单独调用并走现有确认卡。

---

## 6. 关键文件索引

新增：

- `auth/ShizukuGrant.kt`, `auth/UserService.kt`, `auth/ShizukuCommands.kt`, `aidl/.../IUserService.aidl`
- `chat/RunCheckpoint.kt`
- `app/CheckpointSink.kt`, `app/ResumeNote.kt`, `app/AppProxy.kt`, `app/CompatibleModels.kt`
- `app/RunFailure.kt`, `app/Diagnostics.kt`
- `ui/chat/FailureCard.kt`, `ui/settings/DiagnosticsPage.kt`
- `i18n/Zh.kt`, `i18n/LanguagePrefs.kt`
- 第 5 项：`service/AccessibilityKeeper.kt`, `service/AccessibilityKeeperWorker.kt`, `app/RunForegroundService.kt`
- 第 6 项：`files/DocsStore.kt`, `agent/DocsModule.kt`, `agent/ClipboardModule.kt`, `ui/docs/DocsScreen.kt`
- 测试：`ShizukuCommandsTest.kt`, `ResumeNoteTest.kt`, `LangTest.kt`, `CompatibleModelsTest.kt`
- 测试（第 4 项）：`RunFailureTest.kt`, `DiagnosticsTest.kt`
- 测试（第 5 项）：`AccessibilityKeeperTest.kt`
- 测试（第 6 项）：`DocsStoreTest.kt`、`ToolExecutorTest.kt`（fill_fields/append/paste_text）

主要修改：

- `AgentRunner.kt`、`AgentLoop.kt`、`Helper.kt`、`ScreenToolSpecs.kt`
- 第 6 项：`DeviceController.kt`、`AccessibilityDeviceController.kt`、`ToolRegistry.kt`、`DrawerContent.kt`、`MainActivity.kt`、`ToolSpecsPinTest.kt`
- `OverlaySession.kt`、`ToolExecutor.kt`（第 5 项：掉线等待与浮窗重建）
- `SettingsStore.kt`、`SettingsScreen.kt`、`SettingsChoices.kt`、`ModelSheet.kt`、`Permissions.kt`、`Notifier.kt`
- `ChatDbSchema.kt`、`ChatRepository.kt`、`SqliteChatRepository.kt`
- `MainActivity.kt`、`ChatViewModel.kt`、`ChatScreen.kt`
- `AppGraph.kt`、`CompatibleEndpoints.kt`、`ConversationStart.kt`, `RunSteps.kt`
- `Lang.kt`、`PhoneUseApp.kt`
- `CHANGELOG.md`、`gradle/libs.versions.toml`、`AndroidManifest.xml`、`proguard-rules.pro`

---

## 7. 开发流程（固定节奏）

1. **改代码**：只改 `G:\PhoneApp\openphone` 源码。
2. **单测**：先跑相关测试，必要时 `--tests`；至少保证 `compileDebugKotlin` 通过。
3. **debug 安装**：`assembleDebug` + `adb install -r`，真机始终用 debug 包。
4. **真机验证**：adb/uiautomator 点按、抓界面、拉数据库、看日志。
5. **发现问题的处理**：
   - 代码问题 → 回到第 1 步。
   - 纯设备/网络问题（如 API key 区域、系统代理）→ 改手机设置，不改代码。
   - 系统行为问题（如 vivo 掉无障碍）→ 记录到已知问题，归入对应任务，不在当前项硬改。
6. **每个大项结束**：
   - `gradlew.bat :app:testDebugUnitTest --rerun-tasks`
   - `gradlew.bat :app:assembleRelease`
   - release 只构建、不默认安装；装 release 前先确认签名与已装包一致。

---

## 8. 新对话建议开场

> “继续 G:\PhoneApp\openphone 的 OpenPhoneUse 改进。先读 HANDOFF.md 和 git status，确认第 3/5/6 项已完成、工作区干净；然后开始第 7 项：中文主界面。不要改模型配置，不要动已保存的 key。”

建议顺序：

1. 先跑一次 `git status` + `:app:testDebugUnitTest --rerun-tasks` 确认基线。
2. 第 7 项：中文主界面，逐页真机验收。
