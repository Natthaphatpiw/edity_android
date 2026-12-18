# How the Android app is put together

Follow the [Edity UX/UI plan](https://github.com/Natthaphatpiw/edity/blob/feat/redesign-float/docs/UX_UI_Phone_plan.md) in the web repository for Phase 1 results, the feature audit checklist, sign-in and push setup, and the shared progress log.

One activity, one Gradle module, Compose without Material. `docs/APPS.md` in the web repo decides what is built, `DESIGN.md` how it looks, `edity_backend/docs/MOBILE_API.md` what the server says. The exact Thai wording comes from the web page that does the same job.

## Packages and owners

| Package under `com.edity.app` | What | Owner in APPS.md |
|---|---|---|
| `core/` | server, session, small store, pictures, uploads, formats, screen state | base |
| `design/` | every colour, size, text style, icon and component | base |
| `nav/` | routes, tabs, stacks, links, sign-in gate | base; each owner adds to their own `…Route.kt` |
| `start/` | welcome, sign in and up, code, forgotten password, update | A (done) |
| `make/` | home (done), tools, studio, images, templates, openings, Lemon8 | B |
| `editor/` | projects, editor, export; `editor/cloud` keeps the projects in step with the account (below). **Other areas call only `editor/EditorApi.kt`** (`Editor.take`, `make`, `adopt`, `save`, `export`, `nav.openEditor`) | C |
| `market/` | jobs, hire, checkout, chats, order room, review room, deal link | D |
| `hub/`, `employer/` | the creator's and the employer's side | E |
| `account/` | me, credits, memory, settings, legal texts | F |
| `safety/` | report and block: `SafetyMenu` (the dots), `ReportFlag`, the two sheets, the blocked list, `Order.closed`. Use these on anything another person wrote; `more` puts a line before them where the bar has no room for a button. `Removed.kt`: what an admin took down reaches only its owner, with `RemovedNote` or `RemovedTag` beside it. Ask `.removed`, not `status`. `Notices` tells that owner on top of both workspaces until they say they read it; show it while `Waiting.notices > 0` | D |
| `shared/` | pieces two areas need: `PickField`, `DayField`, `TimeField`, `NumberField`, `LinesField`, `PictureField`, `askBeforeLeaving`, `PlanWall` and `CallError`, `PlatformMarks`, `RatingText`, `Facts`, `QrPicture`, `ComplianceHints`, `ClipLibrary`, `Checks`, `PasswordMeter`, `Photos` (one to four pictures of a post, opened in full), `ShareLink(path, title)` for the bar of a page that everybody may open, and `siteLink`. Look here before writing one | everybody, one file per piece |

Stay in your package. If `core` or `design` lacks something, add it there in its own small file only when a second owner needs it too; otherwise keep it at home. Never change a signature others use without telling them. No colour, size or text style as a literal in a feature.

**Generated, never edit by hand.** Run these in the web repo:

| Files | Written by |
|---|---|
| `core/generated/ApiModels.kt`, `Labels.kt`, `assets/editor-catalog.json` | `npx tsx scripts/build-app-models.mjs` |
| `res/font/*.ttf` (Noto Sans Thai for the interface, seven faces for text on a video) | `node scripts/build-app-fonts.mjs` |
| `design/DuoIconData.kt` | `node scripts/build-icons.mjs` |

## Add a screen

Every screen of APPS.md already has a route and a file that says `Building(…)`. Replace that line. For a new one: a `@Serializable` route in your `…Route.kt` (ids and short texts only, it is saved as JSON), a line in your `…Screens.kt`, and a line in `nav/Links.kt` and the manifest if the website links to it.

```kotlin
@Composable
fun VideosScreen() {
    val nav = LocalNav.current
    val videos = pages("videos", key = CreatorVideo::id, on = "videos") { page<CreatorVideo>(it, "/v1/hub/videos") }
    Page("คลังวิดีโอ", onRefresh = videos::refresh, bottom = { PillButton("เพิ่มวิดีโอ", { … }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) {
        loaded(videos) { v ->
            if (v.items.isEmpty()) item { EdityCard { EmptyState("ยังไม่มีวิดีโอ", text = "…", icon = DuoIcon.Video) } }
            else items(v.items, key = { it.id }) { … }
        }
    }
}
```

- `Page` is a lazy list of cards, `FormPage` the same for forms. Both know whether they are a tab's root (large title, room for the tabs) or pushed (back button, bottom action), and keep clear of bars and keyboard.
- A route marked `NeedsAccount` opens only after signing in. A tab's root never is: show guests an `EmptyState` with the button "เข้าสู่ระบบ".
- Go places with `nav.open(route)`, `replace`, `back()`, `backTo { it is … }`, `openLink(uri)`. A tab's root calls `ToTopOnTap(list)`; `HideTabBar()` takes the tabs away.
- A flow that must ask before leaving uses `BackHandler(dirty) { ask = true }` from `design`.

## State

`remember` is gone when another page covers this one. What has to last: `rememberSaveable` for typed text and choices, `retain("name", keys…) { scope -> Model(scope) }` for a model, `resource("name", …)` for something loaded, `action("name")` for a call behind a button. Names are yours, each once per screen. All of them live through rotation and end with the screen; only `rememberSaveable` and the stacks survive the system closing the app.

`Changes.tell("videos")` after a change reloads every `resource(…, on = "videos")` that is on the stack. Small settings: `var tier by Store.text("studio.tier", "pro")`.

## Talk to the server

`Api.get/post/put/patch/delete<Answer>("/v1/…", json("title" to title))`. The session goes along by itself. Whatever fails is an `ApiException` with a Thai `message` to show as it is; ask it `needsCredits`, `needsPlan`, `needsProfile`, `suspended`, `offline`, or look at `code`. A null in `json()` is left out. Addresses in answers may be relative: `NetImage` and `Video` know, elsewhere use `Hosts.absolute(url)`. Calls to the sign-in host: `Auth.withSession("POST", "/change-password", json(…))`.

**Lists that come in pages.** The server sends every long list as `{ items, total, nextCursor }`, so a screen never has all of it. `pages("name", keys…, key = …, on = …) { page<Row>(it, path, filters…) }` gives a `PagedList`: it shows with `loaded` like a resource, and `moreRows(list)` after the rows in a `Page`, or `MoreRows(list)` at the end of a card, a sheet or a form, reads the next page when its place comes near and offers "โหลดต่อไม่ได้ ลองใหม่" after a failure. When the filters change while the old rows stay, call `restart()`. A first page that came inside another answer goes on with `pagesAfter(…)`. The rules: the number a heading shows is `total` or a count of the server, never the rows on screen; filter, sum and average on the server; a row that may lie further down is read by its id; what needs all rows uses `toTheEnd` (the year's file) or `everyRow`, after a page that came inside another answer (the planner's orders). The paging itself is `Pager`, plain Kotlin with tests in `PagerTest`. The messages of an order work the same way backwards (`market/order/Chat.kt`).

**Loading, empty, error.** `loaded(resource)` in a `Page`, `Loaded(resource)` elsewhere: skeleton, then the content, or the reason with "ลองใหม่" (or "เข้าสู่ระบบ"). Old data stays while it loads again. Pass a `skeleton` shaped like the content when it is not plain rows. Empty is your job: `EmptyState` with one action.

**A button that calls.** `val save = action("save")`, then `save.run { Api.put<Unit>(…); nav.back() }`; `PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", …, busy = save.busy)`; `save.error?.let { Notice(it.message, tone = NoticeTone.Bad) }` above it.

**Text fields that check.** `EdityTextField(check = Checks.link)` says what is wrong when the field is left, and takes it back while the person types. Pass `asked = true` once the button was pressed, so that empty fields speak too. A new rule goes into `Checks`, with the website's words.

**After orders or credits change.** `Waiting.refresh(now = true)` for the red counts, `Session.refreshCredits()` for the balance.

**Upload.** `val pick = pickMedia(PickVisualMedia.VideoOnly) { files -> send.run { url = Uploads.send(files.first(), UploadFor.Video) { progress = it } } }`. Cancelling the coroutine stops it. Over 50 MB it goes in parts by itself, read from the disk part by part; with an `UploadNote` kept on the disk it goes on where it was cut short. Photos first through `smallJpeg(photo)`. A picked address is readable only while the app runs: the editor copies with `picked.copyTo(file)`.

**AI edits outlive the app.** `Cut` and `EditorChat` write each request down as a `HeldCut` in the account's `drafts/…/held` folder: one for the studio, one per project. Opening the app or the project goes on with it. Every AI call names its step (MOBILE_API 5.5), and the server does and charges a step of a run once, so going on means asking the same steps again under the same run id. Two rules keep it from charging twice: a new request always gets a new `AiRun`, and whatever a step returned is put in `CutWork.Kept` before the next one starts. `HeldState` holds the wording for every place that shows it.

**The smaller AI tools outlive it too.** A picture, a template and the openings of a clip use `HeldTool`: one request at a time, kept as a small file in the account's `drafts/…/tools` folder (`ToolShelf`) and asked again under its run when the tool opens. What came back but was not used yet (a laid-out template, picked openings, filmed takes) lies in the same folder; a media file named there is not thrown away. `ToolStopped`, `ToolWorking` and `MayClose` show how it stands. What was heard in a clip is kept under the clip's own run, so it is paid for once whoever needs it.

**Selling.** Hide what `AppConfig.now.features` says: `payments` every buy button, `digitalSales` credits, Pro, paid templates, style packs and boosts.

## Projects of the editor and the account

The rules are in the website's `docs/EDITOR_FORMAT.md`, 7.7, and are the same in the iPhone app. `AccountProjects` is the shelf of one person, or of the guest. `ProjectSync` compares it with `/v1/projects` in rounds: after signing in, when the app comes to the front, when the list is opened, and shortly after a save. `ProjectFiles` carries the footage, `ServerProjects` the calls; the tests put an account of their own in its place (`editor/cloud` in the test folder, one test for every rule).

- Two timelines are never merged. The newer version takes the place of one nobody touched; work made on an older version is kept beside it as a copy that says in its name why it is one (`copyName`, `savedName`).
- Every call names the person the projects belong to (`X-Edity-Account`), because that person may change while a round is on its way. A new call in `ServerProjects` needs it too.
- Every save has an id and says which version it was made from. Two editors may have the same project open (two tabs of the app): each remembers its own version, writes wait for each other, and an editor nobody touched follows the newer row.
- What a newer Edity wrote and this app does not know goes back where it was with every save.
- Footage goes up and down only for a project whose files are kept, piece by piece from and to the disk, over Wi-Fi unless the person allows mobile data. `standing` has the words for how far a project has come.

## What answers the finger

One piece each, so the whole app reacts alike. With "Remove animations" on they stand still or change at once, and each gesture has a button or a line of a menu that does the same.

| Piece | What it does |
|---|---|
| `Modifier.press`, `pressRow` | the ink of a touch; every pill, row and tile has it |
| `PillButton(done = save.done)` | a tick for a second, where the screen stays |
| `SwitchRow(saved = …)`, `SavedWord` | a switch that saves by itself moves at once and says "บันทึกแล้ว" |
| `CopyButton`, `CopyIconButton` | say "คัดลอกแล้ว" on the spot |
| `HoldButton`, `Modifier.holds` | the ring of 900 ms, for what does not come back. Whoever cannot hold gets the question instead (`onAsk`) |
| `nav.offerUndo` | takes something away at once; "เลิกทำ" for five seconds, then the server is told. If the same thing can be put in again, its form calls `Undo.settle()` when it opens and its save begins with `Undo.settled()` |
| `SwipeRow(listOf(SwipeAction(…)))` | commands behind a row, one row open at a time. They are in the row's menu too |
| `StepperRow` | a small count between minus and plus; money is typed in a `NumberField` |
| `CountBadge`, `CountMark` | a waiting number; it jumps only when it goes up, never on the first answer (null until then) |
| `Page(onRefresh = …)`, `BottomSheet(onRefresh = …)` | pull down to load again; a screen reader has it as an action |
| `Figure` | น้อง Edity, drawn as vectors, walking along a card (`make/home/Stroll.kt`) |
| `feelSwitch`, `feelHeld`, `feelReady` | the three moments the phone taps back |
| `WhiteBarMarks()` | the clock and the battery in white while something black fills the screen |

What is drawn frame by frame, and not by an animation of Compose, has to ask `standsStill()`.

## A wide window

One line decides, `WIDE` in `design/WindowSize.kt`: a window of 840dp or more, whatever the device is and however it is held. Below it nothing of this shows. A window is pulled over the line while the app is open (split screen, a fold), so whatever is different on the two sides keeps its state in `rememberSaveable`, `retain` or above the branch.

- **Tabs.** `TabRail` at the left edge takes the place of the floating bar. `PageFrame` tells every page how much room which of them takes; a page that places things at the edge itself asks it too.
- **Cards side by side.** `Page("…", wide = true)` may be 1120dp wide. Its items stay in the reading column; only what goes through `whole` uses the width: `cards(items, cardsAcross(), …)` for cards (at least 300dp each, three at most), `coversAcross(…)` for upright covers (at least 180dp). Both leave more room for larger text. `HoldPlace` keeps what was at the top of the list there when the number in a row changes. A card beside another one has no `SwipeRow`: its commands are in its menu.
- **Reading stays readable.** Job posts, forms, settings and legal pages are plain `Page`s and need nothing.
- **Home** is `HomeDesk` with the box for the clips, and the next jobs beside it (`HomePair`).
- **Chats.** The list and the open chat are one page. The stack is the same as on a phone (`Chats`, then `OrderRoom`); `nav.front` is what fills the window, `nav.room` the chat beside the list, and `TwoPanes` in `NavHost` lays them out. A page moves between the two places as it is, without starting again. Inside the pane `fitsTwoColumns` measures the pane, and `LocalPageFrame.current.onBack` is null because there is nowhere to go back to.
- **Words in a line** that may need two use `Wrap`, not `FlowRow`: `FlowRow` tells a row of equal cards the wrong height.

Look at a new screen at 1280, 841 and 839dp and with the largest text: `adb shell wm size 1682x1800` at a density of 320 is 841dp.

## Sheets, dialogs, the sign-in gate

Write them in the screen, next to the state that opens them; they are drawn above everything.

```kotlin
var picked by remember { mutableStateOf<ServiceCard?>(null) }
val service = kept(picked)          // still there while the sheet slides away
BottomSheet(picked != null, { picked = null }, title = service?.title) { … }
AskDialog(ask, { ask = false }, "ลบคลิปนี้", "ลบคลิป", ::delete, kind = ButtonKind.Delete)
nav.offerUndo("ลบ “${clip.title}” แล้ว", back = { … }) { Api.delete<Unit>(…) }
```

A step that needs an account: `nav.withAccount("บันทึกครีเอเตอร์ไว้ดูทีหลัง") { model.save() }`. The text finishes the sentence "ใช้บัญชี Edity เพื่อ…". The block runs after the sign-in, so it may touch `nav` and retained models, not `remember`ed state. Sign out with `nav.signOut()`. When the server ends a session the shell asks by itself and the screen stays.

## Look at it

`edity://gallery` (or a long press on the logo, debug builds) shows every component in its states, the gate, an upload and the player. Start there before writing a new one.

```sh
emulator -avd edity_api36 -port 5580 -gpu host -no-snapshot     # add -no-window; a second copy: other port, -read-only
export EDITY_DEVICE=emulator-5580
tools/see.py link edity://hub/videos; tools/see.py shot /tmp/videos.png
tools/see.py list; tools/see.py tap "บันทึก"; tools/see.py errors
```

Check each screen at 360dp and 411dp (`adb shell wm size 1080x1920; wm density 480`), with `settings put system font_scale 1.3`, sideways, signed out and with the network off. Judge smoothness only with `-gpu host` and a `-Pedity.local` release build: the software renderer is slow for every app.

Several people in this folder: your build fails when somebody's file is half written. Build from a copy: `rsync -a --delete --exclude build --exclude .gradle --exclude .kotlin edity_android/ /tmp/me/` and run Gradle there.

## Libraries

No new library without the owner's yes. The app uses Compose foundation, ui and animation, `activity-ktx`, `core-ktx`, `core-splashscreen`, `lifecycle`, coroutines, kotlinx-serialization, OkHttp, and Credential Manager for Google sign-in. The build has to work with `--offline`, which explains some odd lines:

| What | Why |
|---|---|
| `androidx/customview/poolingcontainer/PoolingContainer.kt` | the library was not in the cache; Compose needs its few functions, so they are written here. To drop it: add the library and delete the file and the `exclude` |
| `graphics-path` left out | only `Path.iterator()` uses it. Do not call that; `PathMeasure` works |
| `lifecycle-process` left out, two start-up entries removed in the manifest | only the downloadable emoji font needed them |
| three `-ktx` libraries left out, versions forced | empty shells, and versions that are in the cache |
| no `activity-compose` | its parts are written here: `forResult`, `pickMedia`, `BackHandler`, `PredictiveBack` |
| no Material | buttons, sheets and ripples are ours |
| no Media3 | `Video` uses the system's MediaPlayer; the editor and export use MediaCodec, MediaMuxer and OpenGL |
| Credential Manager and `googleid` | Google sign-in only (`core/session/GoogleSignIn.kt`). The owner agreed to them on 2026-12-16. The button shows when `/v1/app/config` gives `google.webClientId` |

Refer to fonts and pictures as `R.font.kanit_bold`, never by name at run time: the release build drops what no code mentions.
