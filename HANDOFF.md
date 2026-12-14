# OpenPhoneUse 交接文档

> 用途：新开对话继续开发。最后更新：2026-12-14。
> 仓库：`G:\PhoneApp\openphone`（`joungminsung/OpenPhoneUse`，基线 commit `474af3d`，MIT）
> 注意：当前改动全部**未提交**，新对话先看 `git status`，建议先提交一个基线。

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
- **未完成**：完整“续跑到任务结束”会被 vivo 后台掉无障碍打断，等第 5 项解决。

### 2.4 代理、Qwen 配置与中文（本次新增）

- 代理：
  - 默认跟随手机 HTTP 代理（`AppProxy`），设置 → 手机控制 → **使用手机的 HTTP 代理** 可关闭。
  - 当前真机设置：**关闭**（直连）。
  - 新文件 `app/src/main/java/com/phoneuse/app/AppProxy.kt`；`SettingsStore` 新增 `use_system_proxy`。
- Qwen：
  - Settings 的 OpenAI-compatible 预设新增 **Qwen (China)**：`https://dashscope.aliyuncs.com/compatible-mode/v1/`
  - 兼容服务器不返回模型列表时给建议：`CompatibleModels.kt`（Qwen/DeepSeek/Moonshot/SiliconFlow）。
  - 当前真机配置：
    - Base URL：`https://dashscope.aliyuncs.com/compatible-mode/v1/`
    - Model：`qwen-plus`
    - API key：已加密保存（**不要写进任何文档/提交**）
  - 已验证：China 端点 `/models` 200；`qwen-plus` 聊天返回 “Hello!”。
  - International 端点对该 key 返回 401，不要切回 `dashscope-intl`。
- 中文：
  - 设置、模型选择、权限页已中文；其他页面未翻译时回落英文。
  - 新文件：`i18n/Zh.kt`（字典）、`i18n/LanguagePrefs.kt`。
  - `Lang` 增加 `AppLanguage { SYSTEM, ENGLISH, KOREAN, CHINESE }`、`Lang.chinese`、`tr(en, ko, zh)`。
  - 设置 → 显示与语音 → **语言**：跟随系统 / English / 한국어 / 中文，切换后 `recreate()`。
  - 当前真机语言：**中文**。
- 错误提示：
  - 代理不可达时提示具体代理地址；模型列表 401/403 时提示“已保存模型仍可用，可手动输入 ID”。

### 2.5 验证状态

- 全量单测：通过（`testDebugUnitTest --rerun-tasks`）。
- Debug 构建/安装：通过。
- Release 构建（R8）：通过。
- 真机：vivo V1916A，Android 11（SDK 30），USB `a0d33cc1`。

---

## 3. 真机当前状态

- 安装的是**最新 debug 包**（版本 0.0.10），覆盖原版安装，数据保留。
- 无障碍服务：已启用并绑定（`com.phoneuse/com.phoneuse.service.PhoneUseAccessibilityService`）。
- 通知读取：已启用。
- Shizuku：`moe.shizuku.privileged.api` 13.6.0，服务端已启动。
- 手机全局代理：`127.0.0.1:8888`（系统里仍设置着，代理 App 可能没开）；OpenPhoneUse 当前设置为**不使用**该代理。
- 测试数据：会话列表里有 “hi”“Say hello in one word” 等测试会话；`run_checkpoints` 里可能残留旧 `FAILED` 行（7 天后清理）。可按需删除。
- **安全**：用户的 Qwen API key 已在聊天里出现过，建议轮换；换 key 后：设置 → 其他 → Qwen (China) → 粘贴新 key → 保存。

---

## 4. 剩余任务

按原计划，剩余第 4、5、6 项；第 3 项只差完整端到端验收。

### 第 4 项：详细错误信息（下一步建议先做）

已确认决策：

- 错误卡 + 可展开详情 + 操作按钮（去开无障碍 / 去设置 / 重试 / 复制诊断）。
- 诊断信息不含屏幕文字、消息内容、API key/token。
- 优先修复“无障碍/overlay 误报”：服务在线时不能提示“请开启无障碍”。

计划改动：

1. 新增 `app/RunFailure.kt`：错误码
   `SERVICE_MISSING / SERVICE_LOST / OVERLAY_FAILED / NOT_SIGNED_IN / AUTH / RATE_LIMIT / QUOTA / NETWORK / CONTEXT_OVERFLOW / STEP_LIMIT / SCREENSHOT_FAILED / TOOL_FAILED / PERMISSION / UNKNOWN`。
2. `AgentRunner.engage()` 返回带原因的结果（Ok / ServiceOff / OverlayFailed / NoConversation），只有 ServiceOff 才映射“请开启无障碍”。
3. `AgentLoop`/`AgentRunner` 的 catch 统一映射 `Failure(code, userText, detail)`；模型错误细分 401/403、429、额度、5xx、超时。
4. 聊天错误卡：一句原因 + 展开详情（provider、HTTP 状态、步骤号、工具名、异常类型）+ 动作按钮。
5. `app/Diagnostics.kt`：500 行环形日志 + 未捕获异常处理；复制时脱敏。
6. 设置页加“诊断”入口。
7. 测试：错误码映射、脱敏、`engage()` 分支；确保服务在线时不出现无障碍提示。

现有可复用：
- `AgentLoop.CODE_SERVICE_LOST`（`com.phoneuse.agent` 顶层常量）已用于标记可续跑的服务掉线。
- `NetworkError.text(e)` 已处理代理不可达与中文。
- `failureCode` 已在 `AgentRunner`/`EndOfRun` 里传递。
- `ModelException.status/code/failure` 已存在。

### 第 5 项：自动维持无障碍

已确认决策：

- Watchdog + Shizuku 自动修复；前台服务**只在任务运行期间**显示通知。
- 重启后：通知 + 一键恢复（不做 root）。
- 新增“自动维持无障碍”开关（默认开），用户主动关闭时不自动重开。

计划改动：

1. `service/AccessibilityKeeper.kt`：观察 `PhoneUseAccessibilityService.connected`；掉线时 Shizuku 可用则重写设置并 2 秒内校验；否则发“点此恢复”通知 + 聊天横幅。
2. `isConnectionLive()==false` 时先 `reportConnectionLost()` 再修复。
3. `SettingsStore.autoKeepAlive`（默认 true）。
4. `RoutineBootReceiver` 开机检查；缺失发通知，一键恢复。
5. WorkManager 15 分钟周期检查（不调模型）。
6. `app/RunForegroundService.kt`：`foregroundServiceType="specialUse"`，任务开始/结束启停；补 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_SPECIAL_USE` 权限和 subtype property。
7. OEM 自启动/后台限制引导页。
8. 这个任务也是第 3 项“续跑到结束”真机验收的前置：vivo 在 App 切到设置页后会掉无障碍。

### 第 6 项：文字/代码输入加速

已确认决策：

- 内置编辑器（推荐落点）；接受“所有文件访问”；补剪贴板、批量填表。
- 第一阶段可先做内置编辑器，文件工作区可选。

计划改动：

1. `ui/docs/DocsScreen.kt` + `agent/DocsModule.kt`：文档存 `filesDir/docs/*.md`，工具 `write_doc/append_doc/read_doc/list_docs`；页面提供复制/插入当前 App。
2. 剪贴板工具 `copy_text` / `paste_text`。
3. `type_text` 增加 `mode: replace|append`、`observe: false`（默认 true）。
4. `fill_fields`：一次调用填多个字段，只读一次屏。
5. 可选：`read_file/write_file/append_file` + 文件浏览器（需要“所有文件访问”）。
6. 更新工具描述与 `ToolSpecsPinTest`；补测试。

### 第 3 项残留

- 等第 5 项完成后，重新做一次“中断 → 续跑 → 真正跑完”的真机验收。
- 清理测试会话/断点（可选）。

---

## 5. 已知问题与风险

1. **vivo 后台掉无障碍**：App 切到设置页后，系统会掉无障碍，导致长任务/续跑中断。第 5 项解决。
2. **非 root 的 Shizuku 重启后不自动运行**：重启后只能通知 + 手动启动；第 5 项按此设计。
3. **Qwen International 端点 401**：当前 key 只适用 China 端点，不要切回 `dashscope-intl`。
4. **Qwen 兼容接口可能不返回模型列表**：已有 Qwen 建议和手动输入兜底。
5. **API key 已泄露在聊天记录**：务必轮换；不要把 key 写进交接文档或提交。
6. **断点安全边界**：只用 `sawCard` 判断“中断前有确认卡”；用户授权过的发送/付款若没弹卡，续跑可能不二次确认。第 4 项可补更精确的 risk 元数据。
7. **CRLF 警告**：`ChatScreen.kt` 被工具写过，git 提示 CRLF→LF；不影响编译，提交前可统一换行。
8. **未提交改动**：所有改动都在工作区，没有 commit；`local.properties` 是 gitignored。
9. **测试数据**：真机有测试会话；release 包未安装（当前是 debug）。

---

## 6. 关键文件索引

新增：

- `auth/ShizukuGrant.kt`, `auth/UserService.kt`, `auth/ShizukuCommands.kt`, `aidl/.../IUserService.aidl`
- `chat/RunCheckpoint.kt`
- `app/CheckpointSink.kt`, `app/ResumeNote.kt`, `app/AppProxy.kt`, `app/CompatibleModels.kt`
- `i18n/Zh.kt`, `i18n/LanguagePrefs.kt`
- 测试：`ShizukuCommandsTest.kt`, `ResumeNoteTest.kt`, `LangTest.kt`, `CompatibleModelsTest.kt`

主要修改：

- `AgentRunner.kt`、`AgentLoop.kt`、`Helper.kt`、`ScreenToolSpecs.kt`
- `SettingsStore.kt`、`SettingsScreen.kt`、`SettingsChoices.kt`、`ModelSheet.kt`
- `ChatDbSchema.kt`、`ChatRepository.kt`、`SqliteChatRepository.kt`
- `MainActivity.kt`、`ChatViewModel.kt`、`ChatScreen.kt`
- `AppGraph.kt`、`CompatibleEndpoints.kt`、`ConversationStart.kt`, `RunSteps.kt`
- `Lang.kt`、`PhoneUseApp.kt`
- `CHANGELOG.md`、`gradle/libs.versions.toml`、`AndroidManifest.xml`、`proguard-rules.pro`

---

## 7. 新对话建议开场

> “继续 G:\PhoneApp\openphone 的 OpenPhoneUse 改进。先读 HANDOFF.md 和 git status，确认基线；然后开始第 4 项：详细错误信息。不要改 Qwen 配置，不要动已保存的 key。”

建议顺序：

1. 提交当前基线（或至少先 `git diff --check`）。
2. 第 4 项：错误卡/诊断。
3. 第 5 项：无障碍保活 → 再做第 3 项完整续跑验收。
4. 第 6 项：内置编辑器/剪贴板/批量填表。
