# Changelog

All notable changes to OpenPhoneUse are listed here, newest first. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). The Android package id is `com.phoneuse`.

## [0.0.13] - 2026-12-15

Merged `upstream/main` (158 commits) on top of 0.0.12: routes, web search with a sources sheet, the Today widget board, more OpenAI-compatible providers, and the fixes below. Chinese UI, the full-control gate, resume and the Docs screen are unchanged.

- OpenCode Go and Zen work as an **Other (OpenAI-compatible)** server. A chat request now carries the per-conversation `x-opencode-session` header those gateways require, so it answers instead of failing with `400 MissingSessionID`.
- Under an answer that used web search, a line such as "2 web searches 路 3 sources cited" counts the searches and the distinct pages the answer cited. Tap it to see each page's site and title under the queries that found it. Searches that repeat the same queries share a heading, with each page listed once under it. Pages no search is known to have found are listed under "Sources cited", and the other searches' queries follow. When the answer cites no page, the line shows only the search count, and tapping it shows the queries if the provider reported them. (#36)
- Choose which tiles appear on Today and where they sit. Hold and drag a tile to move it, or drag a corner to resize it. Other tiles shift to make room. In the editor, TalkBack move actions and Alt + arrow keys can swap tiles even on a full board. Today remembers your layout between launches. (#47)
- In an answer that used web search, a source reference the model put in the middle of a line, for example between two sentences, no longer leaves a double space.
- A route is no longer saved, or replayed, when two buttons on the screen differ only in spacing or capitals (for example "Ann A" and "Anna"). Before, the replay could tap the wrong one and report it as done. (#63)
- Routines with a time window no longer disappear after the phone's language changes to one with its own digits, such as Arabic. The time is now saved in plain digits, and routines saved the old way are read again. (#62)

## [0.0.12] - 2026-12-15

Chinese-improved build: signed release of the localized fork (see README).

- **Chinese main screens**: the home screen, chat, composer, drawer, message list and step cards, result cards, the control overlay, notifications, the failure card and the resume banner are now in Simplified Chinese, values included (a count or a time uses a Chinese template, not the English one). The Docs screen from the previous item is translated too.

- **Faster text and code input**: `fill_fields` fills several fields in one call with one screen read; `type_text` can append to what a field already holds and skip the screen read afterwards; `copy_text` and `paste_text` use the phone's clipboard for long text; and a **Docs** screen keeps long text or code in the app, where the assistant can write, append, read and list it (`write_doc`, `append_doc`, `read_doc`, `list_docs`). Docs live in the app's own folder, need no storage permission, and are never treated as third-party content.

- **Accessibility stays on**: while a task runs, a foreground service keeps the app alive, and if the system drops the accessibility service a keeper turns it back on through Shizuku within seconds, so the task continues instead of stopping. Without Shizuku, a notification and a chat banner offer one tap to restore; the app checks again after a reboot and every 15 minutes. **Settings › Phone control › Keep accessibility on** (on by default) turns the automatic part off. The permissions screen now shows how to allow autostart on vivo, Xiaomi, Huawei, OPPO and Samsung.

- **Clearer failures**: a run that stops now shows a card with a one-line reason, expandable technical details (code, provider, model, HTTP status, steps done, exception) and the next action: turn on accessibility, open settings, or retry. Retrying a task with steps resumes its checkpoint; retrying a chat re-runs the last message without adding it twice. A live accessibility service is never reported as off, including when only the control overlay was refused. **Settings → About → Diagnostics** copies a report with app/device facts, permissions, provider and recent events, without screen text, chats or API keys.

- **Proxy and model setup**: the app follows the phone's HTTP proxy by default, so a local relay keeps working; **Settings → Phone control → Use the phone's HTTP proxy** turns it off for a direct connection, and a proxy that is down is named in the error. A second Qwen preset covers the China platform (`dashscope.aliyuncs.com`), and Qwen/DeepSeek model suggestions appear when a compatible server does not list its models.
- **Simplified Chinese** for Settings, the model picker and the permissions screen. Choose **Settings → Display and voice → Language**: follow system, English, 한국어 or 中文. Untranslated screens stay in English until they are covered.
- **Resume an interrupted task** instead of starting over: after a crash, a Stop, or the accessibility service going away, the chat shows how many steps were done and offers **Resume**. The run continues from the current screen with the finished steps and plan in view; **Discard** removes the checkpoint. Progress is kept for seven days.
- **Task step limit** under **Settings → Phone control**: 150, 400 (default) or 800 steps, or no limit. At the limit the run asks whether to continue the same task instead of stopping with an error, and the helper model's own budget can now go to 60 steps.
- **One-tap setup** on **Settings → Phone permissions** with Shizuku: accessibility, notification access, the battery exemption and the app's permissions (location, microphone, calendar, photos, notifications) are granted together, without touching the accessibility services you already had. Set up Shizuku once with adb or wireless debugging; its own permission is asked the first time. Without Shizuku, the per-permission settings links stay.

- Tap an action in a live or saved chat to see what the phone did. When OpenPhoneUse couldn't confirm the outcome it says so, and the assistant's own sentence about the following screen can appear below, marked "The assistant saw:". Link steps can name the intended action in plain language and show the destination's host. Volume steps name the control and show the level the phone reported. Each plan update appears where it happened among the steps. Expand it to see the checklist recorded at that point. (#36)
- Routes: a task that worked is saved as a route the next run can replay in one step, so a request done before (for example searching an app for articles about something) skips most model calls. Each step is found by its label on screen, and what you typed is kept as a blank to fill, never saved. A replay that gets stuck hands over to the agent, which finishes the task and learns the way again; a route that fails twice in a row is dropped. Routes are kept with the app tips, under the same memory switch, and never include steps that pay, send, delete or change settings.

- The agent no longer goes round in circles. When the same step on the same screen leads back to the same screen, the next result says so, and a third try is not run: the agent has to do something different, ask you, or stop. For example, tapping the home screen's page indicator back and forth while tidying folders.
- A tap the app reports as done but that changes nothing is touched once more for real, and a step that leaves the screen exactly as it was says "no visible change", so the agent stops repeating it. A step that only changes a number, like a quantity going up, counts as a change.
- The agent opens an app fresh only the first time in a task, checks results on the screen it is on instead of leaving and reopening, and asks when the screen cannot show which item you meant.

- The default model is GPT-6.2 Sol, in place of GPT-6.1 Terra, for the ChatGPT plan and an OpenAI API key. A model you picked yourself stays as it is; with **Auto**, the app moves to GPT-6.2 Sol.

- More AI providers under **Other (OpenAI-compatible)**: Cerebras, Fireworks, Kimi, Z.ai (GLM), Qwen, MiniMax, Hugging Face, NVIDIA, SambaNova, DeepInfra, Nebius, SiliconFlow, Cohere, Upstage and CLOVA Studio online, and vLLM, llama.cpp and Jan on the phone. Settings shows online services and servers on the phone as two groups.
- A server that refuses the usage request in the stream (CLOVA Studio, SambaNova) is asked again without it instead of failing.
- With Kimi, MiniMax and DeepSeek's thinking models, the model's reasoning goes back with its tool calls, which those servers require to continue a task.
- The send confirmation shows the whole message with its line breaks. Before, it cut the text after 60 characters, so a long message could not be checked before it went out. A message over 2,000 characters says how much more there is. (#39)
- The panel shown while the agent works can be folded to one line with the status and **Stop** (the arrow next to Stop), so the app underneath stays visible, in landscape above all. Tap the line to open it again. A confirmation or a question opens it by itself. (#18)
- Two benchmark tasks: setting a 5-minute timer (`set_timer`) and putting the media volume at half (`set_volume`). The graded suite now has 33 tasks. (#7, #8)
- With Ollama, a model that does not support thinking now answers instead of failing: the request is sent again without the reasoning setting. (#48)

## [0.0.10] - 2026-12-03

- The in-app microphone waits 6 seconds for your first word and through a pause, instead of stopping after a second or two. What you say before and after a pause becomes one message. Choose 3, 6 or 10 seconds under **Settings → Display and voice → Dictation wait time**. **Done** and **Cancel** end the wait at once. Where your words are sent without a tap (the voice sheet for the assistant, the tabletop voice button), the wait covers only the time before your first word, and the request goes out as soon as it did before. One tap keeps the microphone open for a minute at most. (#25)
- The microphone closes when the screen turns off while the voice sheet is listening, and when you leave the tabletop voice button while it is listening. Before, it stayed open until the speech service stopped by itself. (#25)

## [0.0.9] - 2026-12-02

- When Gemini, Grok or an OpenAI-compatible server refuses the API key, the message adds the server's own reason and the HTTP status, and says when no key was sent at all. The key is masked out of the reason. (#45)
- The default assistant shows its input and microphone as soon as the sheet opens. With “Talk right away” selected, the sheet listens at once when the phone is unlocked, microphone permission is granted and an in-app recognizer is available. Tap the text field to switch to typing; words already heard stay in the field. Turning the screen off stops the listening and keeps them the same way. “Ideas for this screen” stays the default. (#37)
- The microphone in the chat box works again after you have used the assistant's voice sheet. Before, it showed "No connection for voice input" on every tap until you sent a message or restarted the app. (#42)
- ChatGPT sign-in no longer fails when the phone blocks the app's network while the browser is in front. The app keeps trying for about 90 seconds, so returning to it finishes the sign-in. A network error now names its kind, and the browser page says to go back to the app. (#34)
- In a batch, the step right after a two-finger rotation or swipe checks screen capture again even when the screen looks unchanged, and a two-finger gesture makes one capture check before it starts instead of two.

## [0.0.8] - 2026-11-23

- Dictation in the floating panel fills its input so you can edit a follow-up before pressing Send. When the task ends, the chat keeps any unsent words from the panel. (#24, #23)
- Photos and files finish importing into the conversation where you attached them, even if you switch chats. (#24)
- The agent can adjust its finger spacing to rotate small objects, or swipe two fingers side by side to pan a canvas or tilt a 3D map. (#27, #26)
- When Android reports a failed display capture check, the agent withholds the screen and stops actions aimed at it, including in text-only mode and during a batch. A temporary failure prompts a fresh screen read. A failed retry on the same app produces a protection notice. (#31)
- **Enter a PIN during handoff.** A compact bar shows what the agent needs you to do and leaves room for the app’s keypad. Tap the instructions to read more, **Move** to uncover a control, or **Done, continue** when you finish. (#33, #32)
- **The app speaks English on phones not set to Korean.** Cards, routine messages, notification summaries, parcel and payment lines, permission notes, errors and the instructions sent to the model follow the app language. Before, many of them stayed in Korean. (#19, #20, #21, #22)
- **Voice input follows the device language by default.** Before, it always listened for Korean, so speech in other languages came out as Korean text. You can still pick a language under **Speak by voice**. (#35)
- **Notifications are understood by the model.** Payments, parcels and replies are read from notification text by your model instead of fixed patterns, which works across apps and languages and checks amounts against the original text. It runs in the background and is on by default. A first-run notice explains it, and **Analyze notification content** in Settings turns it off. Requests appear in Usage as Notification analysis.
- The routine card keeps the place line and map inside their space, the trash card no longer crashes on a very large count, and the notification digest uses the singular for one item.

## [0.0.7] - 2026-11-15

- **Any OpenAI-compatible server.** A new "Other" provider takes a base URL and an API key. Presets fill in OpenRouter, Groq, Mistral, Together, DeepSeek, Ollama and LM Studio, or you can enter any server that speaks Chat Completions, then pick a model from the list it offers. A local server may need no key. The model must support tool calling. Plain http works only for a server on the phone itself; anything else needs https.
- **Routines follow the app language.** The message a routine sends when it starts on its own used Korean for its fixed lines, so an English phone saw Korean at the start and end of the routine's conversation. Those lines now follow the app language.
- **Choose how soon a routine may run again.** Routines that start on a place, a notification, a device or a calendar event have a "Run again after" choice: every time, 5 minutes, 15 minutes, 1 hour or once a day. Before, it was always one hour. Running a routine by hand with "Run now" no longer starts the wait. A routine that starts on a notification or a device and calls the model still waits at least 5 minutes, so a busy app cannot start runs back to back.

## [0.0.6] - 2026-11-13

- **No texts, calls, call log or contacts permissions.** Galaxy phones refused to install the app as a suspected phishing app ("악성 앱으로 의심"), and those permissions next to accessibility are what phishing apps ask for. The APK now leaves them out. Calls, texts and contacts go through the phone's own Phone, Messages and Contacts apps on screen, and the `call`, `send_sms`, `sms_search`, `find_contact`, `recent_calls` and `add_contact` tools are offered only in a build that declares those permissions.

## [0.0.5] - 2026-11-13

- **An even smaller download.** The APK is about 6 MB. R8 now also shrinks the Anthropic SDK, using the rules the SDK ships for it; Claude requests, streamed replies, thinking and tool calls were checked on a shrunk build.

## [0.0.4] - 2026-11-12

- **A smaller download.** The APK is about 13 MB instead of 75 MB. Release builds are now shrunk with R8 and their code is stored compressed. Nothing changes in what the app does.

## [0.0.3] - 2026-11-11

- **The default model follows new releases.** The model sheet has an "Auto · always the newest" choice at the top. While it is on, the default moves to the highest-numbered model of the same family in your provider's own list (for example GPT-6.1 Terra to GPT-6.2 Terra), and the lighter model used for routine steps follows the same way. Tiers, previews and dated snapshots never replace one another. Picking a model by hand keeps it until you choose Auto again. With an OpenAI key, the list now shows only chat models.
- **Updated libraries.** Jetpack Compose, the Android Gradle Plugin 9.5, Kotlin 2.4.21, OkHttp 5 and the Anthropic SDK 3.6 are updated, and the app now compiles against Android 37. It still targets Android 36, so nothing changes in how it behaves on your phone.

## [0.0.2] - 2026-11-11

- **A calmer look.** The side-button sheet rises from the bottom with a plain shadow instead of a blue glow, shows three suggestions for the screen, and has one button that is the mic while the box is empty and send once you type. "Continue" is a text toggle at the top. The six home-screen widgets are redrawn, and the widget list now shows what each one looks like. Accents are down to one orange: the blue edge glow, purple memory and security cards, amber payment cards and green checks are gone. The other screens are unchanged.
- **The basics, done directly.** Calls, texts, alarms and timers no longer go through the screen. A new `call` tool calls a number or a contact by name. `send_sms` takes a name too and no longer shows a draft card before its confirmation. `set_alarm` takes repeat days, and a new `set_timer` starts a countdown. Each has its own confirmation card; a call, alarm or timer you asked for in your own message goes ahead without it, and so does a contact whose name and number you typed yourself. More direct tools: `flashlight`, `set_volume` (with ringer mode), `media_control`, `device_status`, `recent_calls` and `add_contact`. The app asks for the phone-call, call-log and write-contacts permissions when these are first used, and silent mode needs Do Not Disturb access. An alarm or timer the app could not check afterwards is reported as requested, not as set.
- **Tidying a large folder.** A new `move_files` tool moves every file matching a name pattern in one call, `list_dir` pages through long folders and counts what they hold by type, and the agent now sorts a folder by kind instead of asking for a scope. Before, a Download folder with hundreds of files ended in "please narrow it down". File steps also show plain words instead of tool names.
- **Back to the chat after a task.** A run that worked inside another app now returns to the chat when it ends, unless media is playing or a call is active. Before, a finished game, a filled form or a photo could leave you in that app.
- **What leaves the phone, stated correctly.** The READMEs and landing page now list what a task can send to the model provider and to OpenStreetMap, and the routine map credits OpenStreetMap.
- **Open-source licences in the app.** Settings → About lists every bundled library and its licence, generated at build time. The sign-in notice now says routines can use your plan in the background. The install notes explain the Google Play Protect warnings.

## [0.0.1] - 2026-11-04

First release.

- **Operates the phone like a person.** The agent reads each screen through Android's accessibility service, as an element list and a numbered screenshot, then taps, types, scrolls and moves between apps. It runs on the phone, with no PC, ADB or root.
- **Your choice of model.** Sign in with a ChatGPT plan, or use an OpenAI, Claude, Grok or Gemini API key. GPT-6.1 Terra with fast mode is the default.
- **Asks before it matters.** Money and security actions always ask first, and bulk or permanent deletes do too. The model never types passwords, and keys stay in the Android Keystore.
- **A full chat app.** Memory, web search with sources, voice input, routines, a Today brief, home-screen widgets and notifications that can act.
- **Plan limits handled honestly.** A ChatGPT plan sign-in reports no usage data, so the app links to "Manage usage" in ChatGPT settings. After a usage limit, automatic requests stop for an hour while what you type still goes through.
- **Benchmark suite** in `bench/`, with graded rubrics, blind judge packets and a score report.

Anyone with an earlier test build must uninstall it first: those were signed with a different key and carry a higher version code.

[0.0.3]: https://github.com/joungminsung/openphoneuse/releases/tag/v0.0.3
[0.0.2]: https://github.com/joungminsung/openphoneuse/releases/tag/v0.0.2
[0.0.1]: https://github.com/joungminsung/openphoneuse/releases/tag/v0.0.1
