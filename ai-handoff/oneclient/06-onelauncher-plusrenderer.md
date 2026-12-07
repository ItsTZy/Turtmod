# 06 - OneLauncher (OneClient launcher) + plusrenderer: full inventory and feature notes

Sources (read-only, nothing was built or run):
`OneLauncher/` (Polyfrost monorepo for the OneClient launcher, GPL-3.0) and `plusrenderer/` (Polyfrost player/cosmetic renderer, GPL-3.0).
Everything here is description and ideas. **No code may be copied into TurtMod** (GPL-3.0; TurtMod should only take ideas).

Coverage: **1258 files** (OneLauncher 1017, plusrenderer 241). Every file is listed in Part 3 with one line.
File mix: 701 Rust, 206 JSON (120 of them `.sqlx` query caches, ~60 renderer test fixtures), 155 SVG icons, 28 SQL migrations, 24 PNG, 22 TOML, 18 YAML, 13 TTF + 5 OTF fonts, 12 Java, 10 JS, plus build/CI/packaging files.

Important framing: OneLauncher is **not** a JavaScript/Tauri launcher any more. It is a pure Rust desktop app drawn with **Freya** (a Skia-based Rust GUI library, React-like components with hooks). The launcher talks to the in-game mod (**Poly+**, Polyfrost's cosmetics/social mod) through the Poly+ backend, and shares one renderer (plusrenderer) with the game, the website and the launcher.

---

## Part 1 - Architecture in one page

Crates (OneLauncher/packages):

| Crate | Role |
|---|---|
| `oneclient_app` | The whole UI (Freya). Routes, pages, popups, hooks, theme, i18n, IPC, updater, tray. |
| `oneclient_core` | Composition root: launch, crash diagnosis, mod bisect, cloud sync, share codes, launcher import, versions catalog, storage, recovery, settings. |
| `oneclient_content` | Modrinth + CurseForge providers, package store (content-addressed artifact cache), curated "bundles", modpacks (mrpack/CF/own format), updates, dependency resolution, bad-mod lists. |
| `oneclient_cluster` | A "cluster" = an instance. Folders, naming rules, settings profiles (sparse overrides on a global profile), logs, screenshots, worlds. |
| `oneclient_mc` | Mojang version metadata, download planner (assets/libraries/natives), JVM + game argument builder, Mojang profile (skin/cape) fetch. |
| `oneclient_java` | Find, probe, rank and download Java from 7 vendors (Adoptium, Corretto, GraalVM, Liberica, Microsoft, Mojang, Zulu). |
| `oneclient_auth` | Microsoft login (device code / browser), token refresh, credential store, offline accounts (only allowed if a Microsoft account exists), friendly XErr guidance. |
| `oneclient_net` | HTTP client: retries, Retry-After throttling, ETag cache, ranged parallel downloads, mid-body retry, connectivity/status probes, TLS-interception detection. |
| `oneclient_db` | SQLite via sqlx; 28 migrations; DAOs; pre-migration snapshots; a SQL console for the Debug page. |
| `oneclient_events` | Leaf crate: one event bus carrying progress, notifications, prompts (typed choices) and crash events, so ordering is preserved. |
| `oneclient_polyplus` | Poly+ backend: REST + websocket session, cosmetics, colors, chat, parties, instance sync. |
| `oneclient_discord` | Discord Rich Presence worker thread. |
| `oneclient_macro`, `oneclient_common`, `polyio` | Icon derive macro; leaf utilities (paths, search scoring, memory/cpu, consent); file/zip/hash IO. |

Design rules repeated in comments everywhere:
- Leaf crates must not depend on the DB or network ("or the dependency graph cycles back into a monolith").
- Ports instead of concrete handles (`JavaStore` trait so the Java crate can be tested with an in-memory store).
- All UI state is split into per-concern channels so an event only wakes components that read it (a single watch channel "woke every consumer and deep-cloned the inbox on every event").
- Long work never runs on the UI thread; zip inflation is pushed off the executor.
- Every prompt has a fallback renderer (`generic_prompt.rs`) so an unrendered prompt can never leave the core blocked waiting for an answer.

plusrenderer: Rust core (`crates/core`) that reads Bedrock `.geo.json` / `.animation.json`, evaluates MoLang, attaches cosmetics exactly like the in-game Poly+ mod does, and outputs either 2D vertex buffers sorted back-to-front (for UI previews) or posed 3D quads (`build_mesh`, for the game). Hosts: WebGL2 via wasm (`packages/renderer`), JNI jar for Java 8+ (`java/`), C ABI for JNA/FFM (`crates/ffi`), Skia (`crates/skia`, used by the launcher).

---

## Part 2 - Feature notes (deep read)

### 2.1 Launcher UI pages and UX

Routes (`routes.rs`):
- `/` Startup (progress bar that advances **one step per boolean gate** cleared - "Startup is a sequence of boolean gates, not measurable work"; if the DB fails, a recovery card offers Open data folder / Restore latest snapshot / Reset / Retry).
- `/moving` Relocating (moving the data folder, with copy progress and failure/back states).
- Onboarding (10 steps, own shell with progress bar and parallax dot grid): Welcome (write-on title animation) -> Location (data folder; warns if inside OneDrive because syncing thousands of small files breaks installs; low-space check) -> Terms (ToS + Privacy tabs, declining gates network hosts) -> Migration (import from OneClient v1 / vanilla .minecraft) -> Language -> Account -> Preferences (style + theme pickers shared with Settings so they "stay identical") -> Bundle picker -> Bundles (pick mods inside each curated bundle) -> Summary (what will be installed per version, failure notice, art prefetch).
- App shell: Home, Clusters, per-cluster tabs (Overview, Logs, Process (live console), Screenshots, Mods, Shaders, Textures, Worlds, Data packs, Settings), Browser + package page, Wardrobe, Stats, Debug, Settings (Appearance, Theme editor, Minecraft, Accounts, Launcher, Java, Storage, APIs, Language, Developer, Changelog; Feedback is commented out).

Notable UX patterns:
- **Splash curtain**: the app stays hidden behind a curtain until Home reports its content has settled, so the user never sees a half-populated home. A fallback timer force-reveals it if the ready signal never comes.
- **Home is a two-page vertical stack** (Home <-> Versions) driven by a damped spring (tunable omega/damping, physics sub-steps so it is frame-rate independent), wheel gain, "settle after the wheel goes quiet", switch threshold, macOS touchpad momentum swallowed after finger lift. Only the visible page stays mounted so Tab focus never lands off-screen.
- **Recents row**: last-played cluster cards that fit the window width, overflow into a "more" tile.
- **Active cluster panel** with the big Launch button; launch button disabled with a reason when another cluster shares the same game dir and is running.
- **Toasts** top-right under the navbar: three variants (progress, action, message), TTL that **pauses while any toast is hovered**, slide-in travel. Plus a **notification center** (inbox) where toasts end up, with actions (View changes, Update, Launch).
- **Status bar** at the bottom (amber) only when a service is down: offline, Mojang auth down, Polyfrost down.
- **Settings search** across every page: each page registers `SearchItem {id, icon, title, description, keywords, route}` with an `inventory::submit!` at the bottom of its file, so the index is built automatically. Ranking tiers: exact > prefix > word-prefix > substring > subsequence > typo (typo only for 4+ chars); a title hit always outranks a keyword/description hit. Ctrl/Cmd+F focuses the newest search field on screen.
- **Link confirm**: every external link asks "Open this link?" unless first-party; only allowed URL schemes open.
- **Hold-to-confirm** (5 s countdown button) before disabling/removing an "essential" mod (Poly+), and before the Microsoft Java prompt choice.
- **Tooltips** have show delay, hover slack and are suppressed after a click until the pointer leaves (so a dialog opened by the click isn't covered).
- **Reduce animations** setting slows the animation clock; components read it from the setting, not the clock.
- **Escape** exits the current section; popups claim Escape while open (overlay claims stack).
- **Drag and drop anywhere**: dropped files are accumulated (one event per file), type-detected (mod, resource pack, shader, modpack, world) and confirmed in one dialog with a per-file type dropdown.
- **Desktop shortcuts** per cluster (Windows .lnk / macOS .app / Linux .desktop), `oneclient://` URL scheme, and IPC so a second launch hands its command to the running instance.
- **Close to background / tray**, "While playing" behaviour (keep open / minimize / hide).
- **Themes**: JSON theme families (PolyGlass Dark/Light, Minecraft Dark/Light with Minecraft font and a full set of pixel-art icons). A theme editor edits both light/dark variants: colors, border opacities, corner radius, fonts, icon style. Text drawn over art follows the theme.
- **i18n**: 2734 English keys; other languages are fetched from a Crowdin distribution at runtime (TTL + retry), so translations update without a release.
- **Debug page** (dev builds): previews of every popup variant with fake data, SQL console, simulated auto-update. Rationale in comments: "so the UI can be reviewed without a cluster that has migratable packages".

### 2.2 Instance / modpack management

- A **cluster** is an instance. Two kinds: shared (all shared clusters launch into one shared `.minecraft`, the launcher swaps in each cluster's mods/packs on launch) and dedicated (own game dir). Only one game per shared dir may run; any number of dedicated ones may.
- Content is **content-addressed**: every jar/pack lives once in an artifact cache keyed by hash; clusters get hard links (Windows) or copies. `shared_dir.rs` (4k lines) materializes, stashes hand-dropped files back into the cluster instead of deleting them, and keeps manifests to tell launcher files from user files. GC evicts unused artifacts with a grace period (an in-flight download looks like an orphan).
- **Bundles**: Polyfrost-curated mod sets per version/loader (e.g. "PvP", "SkyBlock"), with optional mods off by default. Before launch an "Optional mods available" popup asks once; anything not picked is never asked again. The SkyBlock bundle shows a loud banner: "YOUR FPS WILL BE SIGNIFICANTLY WORSE WITH SKYBLOCK MODS. DO NOT INSTALL UNLESS YOU PLAY HYPIXEL SKYBLOCK."
- **Bundle updates** are owned by one flow, browser-installed package updates by another; the code explicitly prevents both flows claiming the same file.
- **Create-instance wizard** with a left rail: type -> version/loader -> bundles -> details (name, tags, preset tags, cover art from a gallery) or import (from Prism/MultiMC/Modrinth App/archives, modpack files).
- **Import from other launchers**: Prism/MultiMC (INI dialects), Modrinth App (SQLite `app.db`, two schemas), zip exports. Imports screen every mod against a remote **bad-mods list** and an **improvements list** (mods worth swapping for a OneClient alternative), and flag "unpublished" files that can't be linked to a provider.
- **Modpacks**: .mrpack, CurseForge zip, own "polymrpack" share format; screening for flagged files; duplicate detection keeps the newest copy enabled; removing a modpack restores files it disabled.
- **Share codes**: export an instance (content as links when it exists on Modrinth, files otherwise, settings files, icon) to a short code; codes forgive case, dashes and look-alike characters. Linked shares can be updated and show "changes since".
- **Cloud sync** of instances through the Poly+ backend with a ledger, tombstones, debounce, "full sync every N", and an exit delay.
- **Release migration**: move a cluster's mods to a newer Minecraft release; re-resolves each package against the new version, shows what migrates/skips, waitlists packages without a build yet and offers them later.
- **Reset / verify / repair**: verify re-hashes files and re-downloads mismatches; reset reinstalls content and blocks launch until done (a DB flag survives a crash mid-reset).
- **Settings profiles**: global profile + named profiles; a profile is a sparse override (`None` = inherit), `Patch::Clear` means "inherit again".
- **Sync settings files** between clusters (options.txt, config folders) with a file picker.
- **Storage page**: disk usage per category, reclaimable leftovers from older launcher versions.
- **Screenshots** grid + viewer (copy image to clipboard, open folder, delete), **worlds** list/grid, **data packs** per world.

### 2.3 Mod install / update (Modrinth + CurseForge)

- Provider trait with Modrinth (v2 + v3 APIs) and CurseForge (API key, game id 432, fingerprint lookup with CF's whitespace-stripping murmur hash). Local provider for unknown jars.
- Browser page: category sidebar, grid/list cards with install button that becomes an "Installed" pill, skeleton loading cards with pulse, loader override modal, pagination, package page with About (markdown with embedded YouTube/Vimeo cards and inline SVG badges), Gallery, Versions, sidebar (links, provider tag).
- **Dependency resolution** walks required deps transitively with a depth cap ("a provider serving a cycle can't spin forever"), version window, pre-release handling, Fabric's own version ordering ported.
- **Dependents**: disabling a mod that others need shows "Other packages need this one" and offers to disable them together.
- **Disable warnings**: per-mod custom messages fetched from the bundles repo shown before disabling.
- **Flagged mods**: installing a mod on the bad list shows "Flagged mod - not recommended" with alternatives and "Install anyway".
- **Update popup**: per package Update / Skip for now / Skip this version, "View changelog" link, multi-cluster grouping, "Don't show again". Update checks run on launch (6 concurrent), only a check that actually reached the provider can mark something up to date ("an offline run is a no-op rather than all up to date"). Settings has a Browser Package Updates mode (ask / auto / never).
- **Undo**: removing/disabling keeps enough to undo; jars without provider data are scanned via their own manifest (fabric.mod.json etc.) to know what they need.
- Loader auto-update policy per cluster, offered before launch.

### 2.4 Account handling

- Microsoft login: device-code and browser flows, progress events, cancel. Token refresh; if Microsoft rejects the refresh token the entry stays listed but cannot launch until re-signed ("expired" state with a Sign in button on that exact account).
- **Friendly auth errors**: XErr codes mapped to human guidance with numbered steps (UK age verification, suspended, child account needs Family permission, no Xbox profile / doesn't own Minecraft) - adapted from Modrinth.
- Offline accounts only if a Microsoft account exists; offline UUID uses vanilla's algorithm.
- Credentials file locked to the current OS user (changelog: "Saved sign in tokens can no longer be read by other users").
- Account names and the OS username are registered for **log censoring**.
- Accounts page hero shows the 3D player model of the selected account.

### 2.5 Java management

- Locate: scans system paths + recorded runtimes, probes each with a tiny `JavaInfo` class (timeout so a stuck JVM can't block listing), ranks "fixed build first, native arch second, JDK third", numeric version compare (21.0.12 > 21.0.9; legacy 1.8.0_412).
- Download from 7 vendors with per-vendor platform naming and checksum handling (Liberica = SHA-1, others SHA-256, missing checksum installs unverified rather than failing).
- "Java required" prompt: Download / Choose folder. macOS 10.x: offers Java 21 instead of 22+ (AWT needs macOS 11).
- Microsoft OpenJDK offer for the main cluster (Install / Never ask) with background install.
- Bundle can override the Java major per cluster.
- Changelog: Java 25 builds older than 25.0.5 replaced because of G1 heap corruption.

### 2.6 Game launch and performance tricks

- Launch checks: cluster stage lock (a click while preparing is refused, not queued), reset-in-progress, bisect switching, shared-dir neighbour running.
- Prepare: download plan with high concurrency for tiny asset objects ("latency-bound, throughput scales with requests in flight"), library concurrency, natives.
- **JVM flags** (`arguments.rs`): `-Xms` = min(Xmx, 512 MB); **ZGC (generational)** only when Java >= 21, 64-bit, >= 12 CPU cores, heap >= 8 GB and RAM/3 >= heap (matches "Poly+'s JvmAdvisor"), with SoftMaxHeapSize = Xmx/2; otherwise **G1** with ParallelRefProcEnabled, MaxGCPauseMillis=50, ExplicitGCInvokesConcurrent; `UseCompactObjectHeaders` on Java 24+; `--add-modules=jdk.incubator.vector` on 21+. If the user's custom args choose a collector, none is added.
- Default heap: 2 GB under 8 GB RAM, 3 GB under 12 GB, 4 GB above. Memory presets go up to half of RAM; input validates against installed RAM.
- GPU selection (Windows GPU preference / Linux PRIME offload env with Vulkan ICD detection).
- Game spawned **detached** (own process group, output to a file not a pipe) so it survives the launcher closing; sessions are re-adopted on next start (pid + start time to beat pid reuse).
- Stop button: terminate first (shutdown hooks save the world), kill after a short grace.
- Thread dump via `jcmd` beside the java binary.
- Launch log scrubs access tokens and secret env values.
- Discord RPC: Idle / "Playing Minecraft" with cluster + version, localized.

### 2.7 Crash dialog and diagnosis (most transferable part)

Pipeline (`diagnosis.rs`, `crashdata.rs`, `mod_problems.rs`, `crash_dialog/*`):
1. While the game runs, every output line is fed to a watcher that keeps a rolling 96 KiB document (lines clamped to 8 KiB).
2. Line markers classify the crash, in priority order: corrupt jar (ZipException, ClassFormatError...) > shutdown watchdog > OutOfMemory > wrong Java (UnsupportedClassVersionError) > mod-load failure (Fabric/Forge messages) > linkage (NoSuchMethod/Field/AbstractMethodError) > graphics (GLFW 65542, pixel format) > native crash (EXCEPTION_ACCESS_VIOLATION, SIGSEGV...; then reads the "Problematic frame:" line to name the DLL). A named mod problem outranks an earlier generic cause.
3. Each diagnosis has a human **title**, **body**, and a **one-click remedy**: Verify files / Raise memory (opens cluster settings) / Open Java settings / Open mods. Graphics and watchdog have no remedy on purpose ("Verifying re-downloads the game and fixes nothing here").
4. "Suspected Mods:" from the crash report (max 6, ignoring minecraft/unknown).
5. Mod-load errors are parsed into structured problems: missing dependency with version range, wrong version present, incompatible pair; each row gets an inline **Install / Enable** button; advice text per kind.
6. Community fixes: Polyfrost's `crashes.json` (171 rules, bundled + refreshed from GitHub with ETag). A rule matches only if **all** its causes match (contains / contains_not / regex). Native module lists are excluded from matching. Solutions outrank Recommendations; Info never shows; Recommendations alone are "not worth a dialog". Placeholders like `%profileroot%/mods/` become the real path; links become chips.
7. Excerpt: 2 lines before / 24 after the trigger, mono font, horizontal scroll.
8. Dialog layout: alert icon + title, "cluster · exit code · after 12m played", then Suspects, Cause or Mods-involved, Fixes, Excerpt, a Discord help card ("Still stuck? Ask us on Discord"), and actions: Upload to mclo.gs (with confirm + truncation notice), View logs, remedy button, Close. Heights are pre-measured per block so the dialog sizes itself exactly and caps at 92% of the window.

Log viewer: crash reports are surfaced at the top of the file picker ("A crash report buried among thirty rotated .log.gz files is one nobody finds"); level filter keeps original line numbers; jump-to-line flashes the row for 1 s; virtualized rows; mclo.gs upload caps at 25k lines / 10 MB keeping the head 10k lines + tail with a marker; censoring of tokens, JWTs, session ids, usernames.

### 2.8 Mod diagnostics ("bisect")

A guided problem-mod finder per cluster:
- Start: needs >= 2 enabled mods; estimated launches = ceil(log2(n)) + 1, shown as "test N of about M".
- Each round turns a half off (respecting dependencies: helpers needed by a tested mod stay on, "Always on" and "Kept off" choices per mod), you launch, play until the problem appears or you're sure, close, then answer **Broken / Works / Unsure**. Undo last answer, skip, start over, stop and restore everything.
- Finds single culprits and **multi-mod conflicts** ("only happens when all of these are on together") via complement + verification plans; can continue to look for another problem with found mods kept off.
- Hidden dependency finder; mods that can't load are set aside as "Can't load".
- Resumes after a launcher crash (state in DB, finish recorded before switching back). Launches are refused while mods are being switched.
- Per-mod roles shown in a virtualized list: Testing, Off this round, Needed by a tested mod, Cleared, Found, Always on, Kept off, Left out, Can't load.

### 2.9 Changelog page and "news"

- CI (`changelog_publish.yml`) collects the last 50 GitHub release bodies into `changelog.json` and attaches it to the latest release. The core fetches it with an ETag cache (works offline from cache).
- Settings > Changelog: one collapsible card per version, newest open by default, chevron rotates 180 ms cubic, the installed version tagged "(current)", body rendered as markdown with a custom style. **Opening the page marks the latest version as seen** (`seen_changelog_version` in settings).
- Release notes are written as knope change files, one line each, with the PR author credited ("by [name]").
- There is **no news feed** in this codebase; the closest things are the changelog, notifications inbox, and per-package "View changelog" links.

### 2.10 Skins, player model, wardrobe (plusrenderer)

Launcher side:
- `use_player_skin`: Mojang profile -> skin URL + slim flag -> cached image; fallback Steve/Alex chosen like vanilla (`String.hashCode(uuid) & 1`). Profiles are served from cache without revalidating so the first avatar paints instantly.
- `Avatar`: head face + hat overlay cut from the skin, drawn pixel-exact for the window scale factor.
- `PlayerModel` widget: drag to orbit (pitch clamped), wheel zoom 0.7-3x, cape, cosmetics per body slot, pets (shoulder pets attach, walking/flying pets roam beside), emotes that replay after a 1 s pause, particle effects split into "behind" and "in front of" the body (no depth buffer), nameplate framing (camera moves back/up), "solo" mode to frame just a cosmetic, animation at ~30 fps and the last frame reused when nothing changed.
- Wardrobe: categories, owned vs store under separate labels, variant chips per hand ("Left/Right/Both"), slim/wide variants treated as one pick, recolor palette slots with a color picker, animated WebP on card hover, search with live store dropdown, cart.

plusrenderer core:
- Player as Bedrock geometry (13 bones, outer layer = inflated cubes), wide/slim arms, vanilla cape (6 degree lean), elytra with Standing/Crouching/Flying(fall) poses copied from vanilla's ElytraModel.
- Back-to-front sorted 2D output, so the translucent outer skin layer is exact without a depth buffer; light follows the camera; vanilla light curve `f/(4-3f)`.
- `build_mesh` for the game: hosts feed vanilla part poses in (`setGamePart`) and get cosmetic quads out in a render-layer space (Y down, origin at neck, blocks).
- MoLang compiled once, slot-interned, zero allocations per frame, loops rejected, step budgets.
- 23 **wearer signals** (sneaking, sprinting, swimming, in water/rain/snow, on fire, hurt, gliding, flying, falling, on ground, riding, sleeping, emoting, **in combat**, moving, ground/vertical speed, time of day, biome temperature, ocean, dimension) drive animation controllers and "reactions".
- Spring bones (tails/ears) with capsule colliders, water drag, teleport reset; reduced motion halves spring motion.
- **Budgets**: textures 1024 px, 2000 quads per wearer, 64 bones per item, 128 particles per cosmetic, CPU units per wearer; **LOD**: full detail within 24 blocks and for the nearest 32 wearers, minimal beyond 64 blocks at 10 Hz animation.
- Animated nameplates: layered sprites/material graphs compiled to GLSL/SkSL or CPU, text contrast forced to WCAG 4.5:1 via OKLCH adjustment, and a **photosensitivity validator** that simulates frames and rejects > 3 flashes/s over 64 px.
- Validation reports with issue codes, cost accounting and export/convert reports with loss severity.
- Java jar extracts its native lib to a configurable folder because "antivirus heuristics distrust DLLs loaded from temp".

### 2.11 Settings (launcher)

Minecraft: memory, JVM args, game args (quoting rules explained), force fullscreen, GPU, pre-launch / wrapper / post-exit commands, browser package update mode. Launcher: while playing, when closed, data folder (move with progress), Discord RPC, crash reporting (Sentry, opt-in, "Applies on restart"; log calls can opt out per event). Accounts, Java, Storage, APIs (custom API base URLs), Language, Developer (log console window, debug tools), Appearance, Changelog. Any setting can be overridden by env `ONECLIENT_SETTING_<KEY>`.

### 2.12 Stats / analytics

Sessions are recorded per launch (start, end, server joins parsed from the log). Stats page: playtime chart by day/range, tiles (total, longest session, streak), servers pie chart, and up to 6 playful **personas**: Veteran (500 h), Marathoner (8 h session), Regular (7-day streak), Loyalist (70% on one server), Explorer (10 servers), Night Owl (35% at 22-05h), Early Bird, Weekend Warrior (55%), Gamer (5 h/day), Sprinter (many short sessions).

### 2.13 Social (Poly+)

Chat (DMs, groups, emoji shortcodes and picker, paging), friends roster, parties with invite policy and "join my server" invites that launch the right cluster with a JVM arg to auto-join. Docked chat overlay or separate window.

### 2.14 Other notable design decisions

- Every async UI op goes through one `Actions` dispatcher (`hooks/actions.rs`), always `spawn_global` (Freya's `spawn` would cancel the task when the component unmounts).
- Notifications reuse one id across retries "instead of opening a fresh UI entry per attempt".
- Network errors are unwrapped to the real cause and detect TLS interception (antivirus/proxies) for a useful message.
- DB busy timeout raised because "5 s failed real installs" on slow disks/antivirus; snapshots before each migration.
- Startup recovery reconstructs DB rows from disk if needed.
- Lenient parsing of every remote list: a malformed entry is skipped with a warning, never fails the whole list.
- Tests are named as sentences (e.g. `a_mod_removed_in_the_launcher_stays_removed_before_the_first_launch`).

---

## Ideas for TurtMod (ranked, ideas only - no code from these GPL repos)

TurtMod is a Fabric 1.21.11 PvP/QoL client mod, so these are the parts that translate into an in-game mod.

1. **Next-launch crash report screen.** On a crash, write a small marker; on the next start show a TurtMod screen with a plain-English title, cause, "suspected mods" (from the crash report), the relevant log excerpt and one-click actions (open mods folder, open crash report, copy report, upload to mclo.gs). Classify with a priority-ordered marker table (corrupt jar > OOM > wrong Java > mod-load > NoSuchMethod > GL/driver > native crash) and give each class one concrete remedy.
2. **Mod-load error translator.** Parse Fabric's "X requires Y, which is missing!" / wrong version / incompatible messages into rows ("Sodium needs Fabric API >= 0.110"), with a Modrinth link per missing mod. Very high value for players who install TurtMod into packs.
3. **What's New screen after updates.** Store `lastSeenVersion`; when the mod version changes, show a one-time overlay/toast "TurtMod updated to X - see what's new" opening a changelog screen: collapsible card per version, newest open, "(current)" tag, short one-line bullets. Bundle the changelog in the jar (works offline) and optionally refresh from GitHub releases with an ETag cache.
4. **Global settings search with tiers.** Every module/option registers title + keywords + target; search ranks exact > prefix > word-prefix > substring > fuzzy, title hits above keyword hits, Ctrl+F focuses it from anywhere in the TurtMod menu.
5. **Guided "find the conflicting mod" helper.** An in-game screen that, at next restart, disables half of the non-required mods (by renaming jars to `.disabled`) and asks "Did the problem happen? Broken / Works / Unsure", with undo, "test N of about M" (ceil(log2 n)+1), dependency awareness, and a big "Restore everything" button. Fits players running large FPS modpacks.
6. **Known-bad-mod warnings.** A small bundled (optionally remote) list keyed by mod id/hash with explanation + alternatives; on startup show a dismissible notice like "VulkanMod is known to break X; consider Sodium". Lenient parsing, never crash on a bad entry.
7. **Toast system polish.** Three toast kinds (progress, action with button, message), TTL that pauses while hovered, stack under a fixed top offset, and an inbox/history in the menu so missed toasts are still readable.
8. **Hold-to-confirm for destructive actions.** Reset config, delete preset, remove HUD layout: a button that counts down (or must be held) before it fires.
9. **3D skin preview polish** for the Skin Changer/presets: drag to orbit with pitch clamp, wheel zoom range, Steve/Alex fallback via UUID hash like vanilla, crisp head avatars from the skin at the GUI scale, cape/elytra preview poses, and reuse the last rendered frame when nothing changed.
10. **Cosmetic/effect LOD and budgets.** For any TurtMod visuals on other players (hit colors, nametag extras, particles): full detail only within ~24 blocks / nearest N players, reduced update rate far away, hard caps per player. Invisible perf work (matches the user's "no low-end mode" rule).
11. **Readable nametags and photosensitivity guard.** When users pick custom nametag/HUD colors, auto-adjust text color to reach ~4.5:1 contrast against the background, and cap any flashing/rainbow effect to <= 3 flashes per second.
12. **Log + share tools in-game.** A "Copy/upload latest.log" button that censors access tokens, session ids, JWTs and the OS username before uploading to mclo.gs, with head/tail truncation for huge logs.
13. **Smart performance hints (not a low-end mode).** Read the JVM's max heap, GC and core count at startup; if the heap is tiny or a non-G1/ZGC collector with many mods, show a one-time tip with the recommended heap (2/3/4 GB by RAM) and flags. Pure advice, no switch.
14. **Playtime stats + fun personas.** Track sessions and server joins locally; a Stats page with playtime per day, longest session, streak, top servers (pie), and playful badges ("Night Owl", "Marathoner", "PvP Regular").
15. **First-run onboarding inside the mod.** A short 3-4 step welcome (pick theme/style, pick a preset bundle of modules like "PvP" / "Clean QoL", keybind check), sharing the same picker widgets as the real settings so they never drift, plus a "Discord / help" card on error screens.

---

## Part 3 - Every file (1258), one line each

Format: `path` [lines for code] - description. Descriptions for core files were written by hand after reading; the rest combine the file's own doc comment, its path role and its main items.

### OneLauncher (repo root, CI, distribution) (45 files)

- `OneLauncher/.cargo/config.toml` - Cargo build config (linker/rustflags/aliases).
- `OneLauncher/.editorconfig` - Editor formatting rules.
- `OneLauncher/.gitattributes` - Git attributes (line endings).
- `OneLauncher/.github/CODEOWNERS` - Code ownership for reviews.
- `OneLauncher/.github/ISSUE_TEMPLATE/bug_report.yml` - GitHub bug report form.
- `OneLauncher/.github/ISSUE_TEMPLATE/config.yml` - Issue template chooser config (links to Discord etc.).
- `OneLauncher/.github/ISSUE_TEMPLATE/enhancement.yml` - GitHub feature request form.
- `OneLauncher/.github/PULL_REQUEST_TEMPLATE.md` - PR template.
- `OneLauncher/.github/actions/install-cargo-tool/action.yml` - Composite CI action: install a cargo tool binary.
- `OneLauncher/.github/actions/setup-rust/action.yml` - Composite CI action: set up Rust toolchain + cache.
- `OneLauncher/.github/crowdin/build_distribution.py` - Builds the Crowdin translation distribution the app downloads at runtime (translations.rs).
- `OneLauncher/.github/media/RepoBanner.png` - README banner image.
- `OneLauncher/.github/scripts/install-sentry-cli.sh` - CI helper: installs sentry-cli to upload debug symbols.
- `OneLauncher/.github/scripts/upload-release-assets.sh` - CI helper: uploads built installers to the GitHub release.
- `OneLauncher/.github/workflows/aur_publish.yml` - CI: publish AUR packages on release.
- `OneLauncher/.github/workflows/changelog_publish.yml` - CI: on release publish, builds changelog.json (last 50 release bodies, tag prefix stripped) and uploads it to the latest release; the in-app Changelog page reads it.
- `OneLauncher/.github/workflows/changeset_check.yml` - CI: requires a knope change file on PRs.
- `OneLauncher/.github/workflows/copr_publish.yml` - CI: publish Fedora COPR RPM.
- `OneLauncher/.github/workflows/crowdin.yml` - CI: sync translations with Crowdin.
- `OneLauncher/.github/workflows/flatpak_publish.yml` - CI: build/publish the Flatpak.
- `OneLauncher/.github/workflows/nix-updater.yml` - CI: bump the nix package on release.
- `OneLauncher/.github/workflows/oneclient_nightly.yml` - CI: nightly builds for all platforms.
- `OneLauncher/.github/workflows/oneclient_release.yml` - CI: release build, signing (SignPath), updater manifest, installers.
- `OneLauncher/.gitignore` - Git ignore rules.
- `OneLauncher/.signpath/oneclient-binary.artifact-configuration.xml` - SignPath code-signing config for the raw binary.
- `OneLauncher/.signpath/oneclient.artifact-configuration.xml` - SignPath code-signing config for the installer.
- `OneLauncher/ATTRIBUTION.md` - Third-party attribution (code adapted from other launchers, icon sets, fonts).
- `OneLauncher/CHANGELOG.md` - Human changelog generated by knope from change files; "## x.y.z (date)" sections with Features/Fixes bullets, each crediting the PR author.
- `OneLauncher/CODE_OF_CONDUCT.md` - Code of conduct.
- `OneLauncher/CONTRIBUTING.md` - Contributor guide (change files via knope, code style, PR flow).
- `OneLauncher/Cargo.lock` - Locked dependency graph for the whole workspace.
- `OneLauncher/Cargo.toml` - Workspace manifest: lists all oneclient_* crates + polyio, shared dependency versions (freya, sqlx, tokio, reqwest, plusrenderer...).
- `OneLauncher/LICENSE` - GPL-3.0 license text.
- `OneLauncher/README.md` - Repo readme: OneClient = 100% open-source Minecraft launcher/client with pre-configured mod bundles; install matrix (Win/macOS/Linux, AUR, COPR, Flatpak).
- `OneLauncher/crowdin.yml` - Crowdin translation sync config (source en_us.json -> translated lang files).
- `OneLauncher/distribution/aur/oneclient-bin/PKGBUILD` - AUR binary package build script.
- `OneLauncher/distribution/aur/oneclient/PKGBUILD` - AUR source package build script.
- `OneLauncher/distribution/copr/oneclient-bin.spec` - RPM spec for COPR.
- `OneLauncher/distribution/flatpak/org.polyfrost.OneClient.metainfo.xml` - AppStream metainfo for Flatpak/software centers.
- `OneLauncher/distribution/flatpak/org.polyfrost.OneClient.yml` - Flatpak manifest.
- `OneLauncher/distribution/windows/bundle-crt.py` - Windows packaging helper: bundles the MSVC C runtime DLLs.
- `OneLauncher/flake.lock` - Nix flake lock.
- `OneLauncher/flake.nix` - Nix flake for building/developing OneClient.
- `OneLauncher/knope.toml` - knope release tool config: changelog template "- summary by [author]", PrepareRelease / CreateChangeFile workflows.
- `OneLauncher/nix/package.nix` - Nix package derivation for OneClient.

### OneLauncher/.sqlx (120 files)

- `OneLauncher/.sqlx/query-001a994c740f7a015152319eb16fc113954af25ebd2a44d55e95833adda53268.json` - sqlx offline query metadata: `INSERT OR IGNORE INTO cluster_bundle_choices (cluster_id, bundle_name, accepted) SELECT ?, bundle_name, accept...`
- `OneLauncher/.sqlx/query-011448f2ce79e981700ee75c8cd5db5e0fcb793b72671c20a925b73ee6fb9456.json` - sqlx offline query metadata: `UPDATE cluster_artifacts SET seen_status = ? WHERE seen_status <> ?`
- `OneLauncher/.sqlx/query-058598c87188c91a3b35a0fee5fd01ee7f74c4995894e28dd0577b60d0aee543.json` - sqlx offline query metadata: `SELECT 1 FROM cluster_artifacts WHERE cluster_id = ? AND bundle_name IS NOT NULL LIMIT 1`
- `OneLauncher/.sqlx/query-071d02aba0d2eb073b8ca1e6488087101255147c064612fad99500d3c993f61f.json` - sqlx offline query metadata: `SELECT cluster_id, hash, cluster_file_name, enabled, seen_status FROM cluster_artifacts WHERE cluster_id = ? A...`
- `OneLauncher/.sqlx/query-07450861d48b3bff106b7c06e958665f6be44e7937deffb921ddb6a5450805ab.json` - sqlx offline query metadata: `SELECT id FROM applied_migrations WHERE id = ?`
- `OneLauncher/.sqlx/query-0c13ec99c2157d0f8fe60a159807e23cd24ddea07917d5f77b7c0d01cc617ccb.json` - sqlx offline query metadata: `SELECT started_at, ended_at FROM game_sessions WHERE ended_at IS NOT NULL ORDER BY started_at ASC`
- `OneLauncher/.sqlx/query-0c3651cf175cb900c2466f0e97beca338b95637d43d9d067b974327f7720637b.json` - sqlx offline query metadata: `SELECT absolute_path, major, version, vendor, os_arch, is_jdk as "is_jdk: bool", probe_version FROM java_versi...`
- `OneLauncher/.sqlx/query-0fa6a144689ecd95fc076d340645a3417d56b455c6bb2a9ef3e027a3e1915813.json` - sqlx offline query metadata: `SELECT cluster_id, hash, cluster_file_name, enabled, bundle_name, bundle_version_id, package_id, installed_at ...`
- `OneLauncher/.sqlx/query-124445edf051ffd80609e92baca1aecdd3343818f91a60f63e5290be8370aacb.json` - sqlx offline query metadata: `UPDATE clusters SET stage = ? WHERE id = ? RETURNING id, name, folder_name, setting_profile_name, mc_version, ...`
- `OneLauncher/.sqlx/query-14ab205c5b8d4c1c435814e4b7a155acbae41a67925b6b179b82dea1758d621a.json` - sqlx offline query metadata: `SELECT absolute_path, major, version, vendor, os_arch, is_jdk as "is_jdk: bool", probe_version FROM java_versi...`
- `OneLauncher/.sqlx/query-15dc690e91fe0bc7e1932a5051f8edd855deaeb31e52209ae436680962dea954.json` - sqlx offline query metadata: `SELECT target_cluster_id, provider, project_id, content_type, source_hash, display_name, expires_at, enabled F...`
- `OneLauncher/.sqlx/query-1655617d9147395700f7d745651d9d2aa93dc08dd28672491ef97649f3242839.json` - sqlx offline query metadata: `SELECT from_hash, to_hash, kind FROM cluster_bisect_edges WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-166b5853946208c774b2c97812e56595ad4ad8e77f668ac77cdd43d250b6d0e9.json` - sqlx offline query metadata: `UPDATE cluster_artifacts SET cluster_file_name = ?, enabled = 0 WHERE cluster_id = ? AND hash = ? RETURNING cl...`
- `OneLauncher/.sqlx/query-171c6771d06656c2fe375f6a0da889f828f400e950f103f0ed44f5f98a48dc50.json` - sqlx offline query metadata: `SELECT bundle_name, accepted FROM cluster_bundle_choices WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-19bbb9dc8d8e84a2d92ecf07ec95b634ab68d0eb3804c82c9758b052d7b69ead.json` - sqlx offline query metadata: `UPDATE provider_releases SET dependencies_synced_at = datetime('now') WHERE provider = ? AND project_id = ? AN...`
- `OneLauncher/.sqlx/query-1e43f93b56bb495e13826c734fe5fb64515cf1d7c28bc6a1bf1fb1645fdba2a1.json` - sqlx offline query metadata: `DELETE FROM release_migration_waitlist WHERE target_cluster_id = ? AND provider = ? AND project_id = ?`
- `OneLauncher/.sqlx/query-1f0b5e466773838f6b800f9d5afe5b84ad8ece01b56b9e22d595271db2c5c202.json` - sqlx offline query metadata: `DELETE FROM setting_profiles WHERE name = ?`
- `OneLauncher/.sqlx/query-2005ac6f15d4c5fe36d5bfa87191e6be22264a2ca3e91155cb01f2debd39b319.json` - sqlx offline query metadata: `SELECT cluster_id, hash, provider as "provider!: i64", project_id, installed_version_id, installed_version_nam...`
- `OneLauncher/.sqlx/query-207a9d88155e296fe6e22080f374d6244b8874b9769fbfce95fd2438b7a22d3f.json` - sqlx offline query metadata: `DELETE FROM cluster_bisect_mods WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-25259e9d6eda7f5113e0d88f00b24b28b98de1eda40a1e25d48bbcf212af42b5.json` - sqlx offline query metadata: `INSERT INTO cluster_artifacts (cluster_id, hash, cluster_file_name, enabled) VALUES (?, ?, ?, 1) ON CONFLICT(c...`
- `OneLauncher/.sqlx/query-25f4eb2e9040bb8f1c9a38ca41a773225099f150c3fc8a41d31fd40c09711d0c.json` - sqlx offline query metadata: `SELECT DISTINCT ca.cluster_id, ca.hash, ca.cluster_file_name, ca.enabled, ca.seen_status FROM cluster_artifact...`
- `OneLauncher/.sqlx/query-26faf03500344e939addc574799459bb3294907c8fdf0727c0ef503e4b7bdf2c.json` - sqlx offline query metadata: `UPDATE cluster_artifacts SET bundle_name = ?, bundle_version_id = ?, package_id = ?, installed_at = ? WHERE cl...`
- `OneLauncher/.sqlx/query-271e5a3e03861f3699e3b32dc4a9bb0c0dcb880fcff67a096fa94b236fbe6107.json` - sqlx offline query metadata: `SELECT cluster_id, hash, provider as "provider!: i64", project_id, installed_version_id, installed_version_nam...`
- `OneLauncher/.sqlx/query-2fc8a78c3e707824ffb3e1a9754d38b66ae67c1b0b75c9a9e4e4d73159bede5e.json` - sqlx offline query metadata: `DELETE FROM cluster_bisect_edges WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-331bee3da454f39a8a2cc8ed4e5338b743a7cd033fdef023c4b3b93827248be1.json` - sqlx offline query metadata: `SELECT absolute_path, major, version, vendor, os_arch, is_jdk as "is_jdk: bool", probe_version FROM java_versi...`
- `OneLauncher/.sqlx/query-3ab373a6f0167df9b2fa3a6a2f2c6ee2a9a36d8ae0948b71369897c014acae77.json` - sqlx offline query metadata: `SELECT session_started_at, address, port, joined_at, disconnected_at FROM game_session_servers ORDER BY joined...`
- `OneLauncher/.sqlx/query-3b87531a1231c467072ec4d1f9afd3c93114777031250c7f9e74f6b9eef4ab9f.json` - sqlx offline query metadata: `INSERT INTO cluster_optional_mods (cluster_id, bundle_name, package_id, bundle_version_id, seen_status) VALUES...`
- `OneLauncher/.sqlx/query-3dc8ccbe400bb686df417f18e9a9eca81805cc4e48772d1d7c8af201b4535bcf.json` - sqlx offline query metadata: `SELECT id, name, folder_name, setting_profile_name, mc_version, mc_loader, stage, mc_loader_version, created_a...`
- `OneLauncher/.sqlx/query-3e7c6bd3fb8ae1fef20f83fcf130ee06beeefb53b9cf5b967e631c8c5ce5b0be.json` - sqlx offline query metadata: `UPDATE cluster_bisect_sessions SET finishing = 1 WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-42c26d63ca860840c0e8e75bf1a46218b16c849301fa3db250e24ec81d15d1c7.json` - sqlx offline query metadata: `SELECT session_started_at, address, port, joined_at, disconnected_at FROM game_session_servers WHERE session_s...`
- `OneLauncher/.sqlx/query-43521070cb5de5b2fe5e25c88e683b933c2f6788e2d2482ca9fd7d71ee67381a.json` - sqlx offline query metadata: `DELETE FROM cluster_bundle_overrides WHERE cluster_id = ? AND package_id = ? AND override_type IN ('disabled',...`
- `OneLauncher/.sqlx/query-439e74ae2697056b206fc346749b190781cf0aac8ae6b4e1a333608d29946919.json` - sqlx offline query metadata: `SELECT hash, content_type, path, file_name, size_bytes FROM artifacts WHERE hash = ?`
- `OneLauncher/.sqlx/query-44e40c724779e5e1cffbbbcf857223cac28f59431933ffefea04e59b62deab3a.json` - sqlx offline query metadata: `UPDATE game_sessions SET ended_at = ?, exit_code = ? WHERE started_at = ? AND ended_at IS NULL`
- `OneLauncher/.sqlx/query-4613d2e78e763cb2f0cd1810148dcab2afae04ee79b4c23d31b705de4d41b7e0.json` - sqlx offline query metadata: `UPDATE cluster_bisect_sessions SET search = ? WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-472a614b1f1484e839f373fcfecf338462888518de3307bdab3db0b419a82be9.json` - sqlx offline query metadata: `UPDATE browser_package_updates SET skipped = ? WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-4803784ce8aa7fae7e697345c9b9d64e4447a3415bfe1c95e6c1eaa9e3ef4534.json` - sqlx offline query metadata: `SELECT ca.hash, pr.provider as "provider!: i64", prd.dependency_project_id, prd.dependency_version_id, prd.kin...`
- `OneLauncher/.sqlx/query-4a602069969239a9dab3456301d736e0cec59e2ea81f3e510303beb7aa55714a.json` - sqlx offline query metadata: `SELECT cluster_id FROM cluster_bisect_sessions WHERE search IS NULL AND finishing = 0`
- `OneLauncher/.sqlx/query-4abee4221c84df19a8bb2eb3d03ab2e7e211d3f9e46546edac29b6430b8cdf24.json` - sqlx offline query metadata: `INSERT INTO cluster_bisect_sessions (cluster_id, search) VALUES (?, ?)`
- `OneLauncher/.sqlx/query-4d14a10baba86d0d63f6b172873f4fffe319a5de18e34f5f190366a113a8831c.json` - sqlx offline query metadata: `SELECT cluster_id, hash, cluster_file_name, enabled, bundle_name, bundle_version_id, package_id, installed_at ...`
- `OneLauncher/.sqlx/query-5183d452802d8bbec7f2a52ceba7ffe26960fdc25855f6cc993d6ab5deb84c02.json` - sqlx offline query metadata: `INSERT INTO browser_package_updates ( cluster_id, hash, provider, project_id, installed_version_id, installed_...`
- `OneLauncher/.sqlx/query-53373194f104bdefd553ff6669b53d367c52a142b7afdae2f1bf8c07444d9e30.json` - sqlx offline query metadata: `SELECT s.session_started_at, s.address, s.port, s.joined_at, s.disconnected_at FROM game_session_servers s JOI...`
- `OneLauncher/.sqlx/query-54da501aee46ee04b6f3c628737cece742d6ce62a230335e56e987b6b1d0996a.json` - sqlx offline query metadata: `DELETE FROM clusters WHERE id = ?`
- `OneLauncher/.sqlx/query-56a95ce1cf65b5628481aeb2c6bbd20f083308b702a51c3e490409c37d0e8549.json` - sqlx offline query metadata: `INSERT INTO cluster_bundle_overrides (cluster_id, bundle_name, package_id, override_type) VALUES (?, ?, ?, ?) ...`
- `OneLauncher/.sqlx/query-57e6f0e1b420ec3eb7d468037257ae850c73b2a7c888748e156fe3593fbccd45.json` - sqlx offline query metadata: `UPDATE setting_profiles SET java_path = NULL WHERE java_path = ?`
- `OneLauncher/.sqlx/query-599b09b8ae7bc7871aebb8167f0d1131ca35cdc088f89d6670b842e71f95ce22.json` - sqlx offline query metadata: `INSERT INTO cluster_bisect_suggestions (cluster_id, from_hash, to_hash) VALUES (?, ?, ?)`
- `OneLauncher/.sqlx/query-59a29c97c422e8721c29b9517ae834ea97776c57bb129a9d67007cdd979ae841.json` - sqlx offline query metadata: `INSERT OR IGNORE INTO cluster_bundle_type_opt_outs (cluster_id, bundle_name, content_type) VALUES (?, ?, ?)`
- `OneLauncher/.sqlx/query-5b3dd7940a9bd6f0067fac7b5f21e83f8d9eeceda6b1c53c5ce5b735a8fe2a71.json` - sqlx offline query metadata: `SELECT id, cluster_id, bundle_name, package_id, bundle_version_id, seen_status, queued_at FROM cluster_optiona...`
- `OneLauncher/.sqlx/query-5c51104ad11fd39178c9eb43f8c3a9b4f796753ab1fbb28efcbf71562b3fafa1.json` - sqlx offline query metadata: `INSERT INTO bundles ( remote_path, mc_version, mc_loader, file_name, name, version_id, category, loader_versio...`
- `OneLauncher/.sqlx/query-5f45ecf4e5ac27ad3a7ef4e5f9c2e6466ef51af11c332a2e6089c90759b9871f.json` - sqlx offline query metadata: `SELECT bundle_name, content_type FROM cluster_bundle_type_opt_outs WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-628245048eb9791987e8d1ac5a97c8364fda672d92ba43b641edf8c028e25186.json` - sqlx offline query metadata: `SELECT remote_path, mc_version, mc_loader, file_name, name, version_id, category, loader_version, disk_path, h...`
- `OneLauncher/.sqlx/query-663b6f590d4016ddda83182daf5765a9a6ea34f40a0b2de92cb96a22cca66286.json` - sqlx offline query metadata: `INSERT INTO clusters ( name, folder_name, mc_version, mc_loader, mc_loader_version, setting_profile_name, stag...`
- `OneLauncher/.sqlx/query-6958540e32c1c6f44e2098ffda769320ee96cd3511f89ea6c1fd753122de7f72.json` - sqlx offline query metadata: `SELECT cluster_file_name, bundle_name, package_id FROM cluster_artifacts WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-6c4518b6e29605c7699e12aa80e8202b0de13f77c7dc9ef0c4a967fab8135e02.json` - sqlx offline query metadata: `UPDATE game_session_servers SET disconnected_at = ? WHERE joined_at = ? AND disconnected_at IS NULL`
- `OneLauncher/.sqlx/query-6d040e573e3aad321586dc0a3c491135f4d469c5931292f4b440fe68fcb0a46c.json` - sqlx offline query metadata: `SELECT cluster_id FROM cluster_bisect_sessions WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-71fbe674b85a1fd6dc07a062e96a35888bb3b6a5a4fda5df3c662ca16b1d801e.json` - sqlx offline query metadata: `UPDATE game_sessions SET pid = ?, pid_started_at = ? WHERE started_at = ?`
- `OneLauncher/.sqlx/query-72f0e07ae19159522a4659394baf001a58771939d5becb3b7f1dc3c6a817b475.json` - sqlx offline query metadata: `INSERT INTO cluster_bisect_mods (cluster_id, hash, name) VALUES (?, ?, ?)`
- `OneLauncher/.sqlx/query-730835501835bfef71e766be64524f685adcabf6c6d54e0cacc0b494efcf89bc.json` - sqlx offline query metadata: `INSERT INTO provider_release_dependencies ( provider, project_id, version_id, dependency_project_id, dependenc...`
- `OneLauncher/.sqlx/query-747b417e8d9d060fd97279d3b9c158b79c4971f19cf0d877c3539532dbed2616.json` - sqlx offline query metadata: `DELETE FROM cluster_bisect_suggestions WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-75c1402bbb2988a5344463f6a5b493f36f135ae86bd40d180bd4bd1e1a58dfa5.json` - sqlx offline query metadata: `SELECT ca.hash AS "hash!: String", ca.cluster_file_name AS "cluster_file_name!: String", ca.enabled AS "enable...`
- `OneLauncher/.sqlx/query-77933b30e81eecd82a74241edae1f0d8ad501ef486c278ba5968e698ae88c94e.json` - sqlx offline query metadata: `UPDATE clusters SET name = ?, setting_profile_name = ?, mc_loader_version = ?, linked_modpack_hash = ?, descri...`
- `OneLauncher/.sqlx/query-79a040f851d761d0b3cace1510e226076ee4efba04fe0e248d9041cbf39e04ba.json` - sqlx offline query metadata: `UPDATE clusters SET overall_played = COALESCE(overall_played, 0) + ?, last_played = ? WHERE id = ? RETURNING i...`
- `OneLauncher/.sqlx/query-7b38277566bcce325b2132510309ef5a1ba507e55ffd2236cdb1a86023f3c199.json` - sqlx offline query metadata: `UPDATE cluster_bisect_mods SET disable_on_finish = 1 WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-7d5011427a55581c66ea9d8ade35b33ced5913589907d80f4b20159150e1d1f1.json` - sqlx offline query metadata: `SELECT cluster_id, started_at, ended_at, exit_code, ram_allocated_mb, mods_enabled, java_vendor, java_version ...`
- `OneLauncher/.sqlx/query-80e69ca0c87bb70e0fcf7bf6c0aefc092f51300c10ad8776815637fc4616d12b.json` - sqlx offline query metadata: `UPDATE cluster_artifacts SET bundle_name = NULL, bundle_version_id = NULL, package_id = NULL, installed_at = N...`
- `OneLauncher/.sqlx/query-836429d5d4054d1605d7de4cbcf3703ba78d72f39b3090734bb3e69c2b72d50c.json` - sqlx offline query metadata: `INSERT OR IGNORE INTO applied_migrations (id, applied_at) VALUES (?, ?)`
- `OneLauncher/.sqlx/query-8a5fd1eaccf08066a189b07410883f905d315085420ed4ccfbbccd784a61c493.json` - sqlx offline query metadata: `SELECT id, name, folder_name, setting_profile_name, mc_version, mc_loader, stage, mc_loader_version, created_a...`
- `OneLauncher/.sqlx/query-8c629168ace376e9779ba4a648a07fa36304361bed66a8f4bc0ccd9d35c12eb1.json` - sqlx offline query metadata: `SELECT name, java_path, resolution, force_fullscreen, mem_max, launch_args, game_args, launch_env, hook_pre, h...`
- `OneLauncher/.sqlx/query-8efa8fcf00c6aca1714253c35f3850f3bf1f02bebabd8239716c2b3f2853dfcd.json` - sqlx offline query metadata: `INSERT INTO package_metadata (provider, project_id, name, summary, author, icon_url, updated_at) VALUES (?, ?,...`
- `OneLauncher/.sqlx/query-94b2db5d9c2475a779bbb861c48a1e4c19ee965e08d5068cdf40e266661fd094.json` - sqlx offline query metadata: `SELECT id, name, folder_name, setting_profile_name, mc_version, mc_loader, stage, mc_loader_version, created_a...`
- `OneLauncher/.sqlx/query-968efdce37d30ac18897c64536707be05abf1a8a20b730075288e20d6166044f.json` - sqlx offline query metadata: `SELECT provider as "provider!: i64", project_id, version_id, hash, display_name, display_version, published_at...`
- `OneLauncher/.sqlx/query-9882797c904aa209f9cd6504ddb938a45c3a1dde7fe82f61aa78012f372a3263.json` - sqlx offline query metadata: `SELECT s.address AS "address!", COUNT(*) AS "joins!: i64" FROM game_session_servers s JOIN game_sessions g ON ...`
- `OneLauncher/.sqlx/query-9a25f3f2dd100e910e061fb8422df22c480015f7e23055f9c05092bdcf038954.json` - sqlx offline query metadata: `DELETE FROM provider_release_dependencies WHERE provider = ? AND project_id = ? AND version_id = ?`
- `OneLauncher/.sqlx/query-9bfee5de82d1cabae626107cb7624aaf74c43aac8af7578ec5e27b7d5e47cff7.json` - sqlx offline query metadata: `SELECT from_hash, to_hash FROM cluster_bisect_suggestions WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-a03afb31a1f1520598126d5568430c66c9dc255b30fffa5583a6db4f056786a2.json` - sqlx offline query metadata: `SELECT cluster_id, pending_exit, started_at, retry_note, finishing, search FROM cluster_bisect_sessions WHERE ...`
- `OneLauncher/.sqlx/query-a3e39365050e1d5928ed25174333fbff86020ba73ef90d09633aa6d82cb6ead3.json` - sqlx offline query metadata: `INSERT INTO setting_profiles ( name, java_path, resolution, force_fullscreen, mem_max, launch_args, game_args,...`
- `OneLauncher/.sqlx/query-a5b7826e41c36b5c781d9e6c012a32dce67133c35f44119a81996f3fc9145a4e.json` - sqlx offline query metadata: `SELECT started_at, ended_at FROM game_sessions WHERE cluster_id = ? AND ended_at IS NOT NULL ORDER BY started_...`
- `OneLauncher/.sqlx/query-a68c066d19000056ed56251834ecf6d83ed846b9b65132a46ccb14de5abe9391.json` - sqlx offline query metadata: `SELECT remote_path, mc_version, mc_loader, file_name, name, version_id, category, loader_version, disk_path, h...`
- `OneLauncher/.sqlx/query-a733137c0307847d039a3f5ea67e85792a1b1714ce715d1c5b5ea0f0e8b05c9d.json` - sqlx offline query metadata: `SELECT cluster_id FROM cluster_bisect_sessions WHERE finishing = 1`
- `OneLauncher/.sqlx/query-aafa4c0c7af5dbb64cd5c9e9da9d0583b6e3480e8a15cb04d0fd2ba0c211bc2e.json` - sqlx offline query metadata: `SELECT cluster_id, hash, testing, name, disable_on_finish FROM cluster_bisect_mods WHERE cluster_id = ? ORDER ...`
- `OneLauncher/.sqlx/query-ab6dcea84a9502d5f8396a207ae613a4c41eb729ca22249f15eb45e6c6030094.json` - sqlx offline query metadata: `SELECT 1 FROM cluster_artifacts WHERE cluster_id = ? AND bundle_name IS NOT NULL AND package_id = ? LIMIT 1`
- `OneLauncher/.sqlx/query-acc70c11f3a6143d970e4cf3c52c6df2a7e94f0294fcb2ab905ebdc1b65d71e8.json` - sqlx offline query metadata: `SELECT cluster_id FROM cluster_bisect_sessions LIMIT 1`
- `OneLauncher/.sqlx/query-ade5a33ae1812b878e1ad43f6e2758d1103037947f14aeff5794511f1c002d55.json` - sqlx offline query metadata: `DELETE FROM java_versions WHERE absolute_path = ?`
- `OneLauncher/.sqlx/query-ae99263bd7a5173b2db9a89fab846903386a3373e967274f68dbd7bed2d148f2.json` - sqlx offline query metadata: `INSERT INTO cluster_bundle_overrides (cluster_id, bundle_name, package_id, override_type) VALUES (?, ?, ?, ?) ...`
- `OneLauncher/.sqlx/query-af0567c14b689a3f53207179ba9ee2e369b99542369fa5401aa4057d0b326b86.json` - sqlx offline query metadata: `DELETE FROM cluster_bundle_overrides WHERE cluster_id = ? AND package_id = ? AND override_type = 'disabled'`
- `OneLauncher/.sqlx/query-b115456078000751a19d915b122c489501629742786fd6e00d96650c9f2404b2.json` - sqlx offline query metadata: `INSERT INTO artifacts (hash, content_type, path, file_name, size_bytes) VALUES (?, ?, ?, ?, ?) ON CONFLICT(has...`
- `OneLauncher/.sqlx/query-b3efd73103b328839f3bee42d28ec159a56b489bff3eb64aae2fd17362dab117.json` - sqlx offline query metadata: `SELECT name, java_path, resolution, force_fullscreen, mem_max, launch_args, game_args, launch_env, hook_pre, h...`
- `OneLauncher/.sqlx/query-b42a04c7b073b6cceff8fbd48a7b55f9beddb045bc43eaef851da89b3e547933.json` - sqlx offline query metadata: `DELETE FROM game_session_servers WHERE session_started_at = ?`
- `OneLauncher/.sqlx/query-b68194fc40d9fdd508ab6cc354fff662ba4b7ca17c1c4be3e51e30fcb3d0cb16.json` - sqlx offline query metadata: `UPDATE cluster_artifacts SET cluster_file_name = ?, enabled = ? WHERE cluster_id = ? AND hash = ? RETURNING cl...`
- `OneLauncher/.sqlx/query-badd10f03ec07fe0bc041f2438d991e8275749ac1850501fd8239495d33bc3a0.json` - sqlx offline query metadata: `UPDATE cluster_bisect_sessions SET retry_note = ? WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-c00501007159b9ecf905524a45680399c70c83f85012d3871ebadad112e83b55.json` - sqlx offline query metadata: `SELECT dependency_project_id, dependency_version_id, kind FROM provider_release_dependencies WHERE provider = ...`
- `OneLauncher/.sqlx/query-c06af5530a824d31e6e18a3a52cd57639b74e7e4d2ae30e29a6c49fda9521b4d.json` - sqlx offline query metadata: `INSERT OR REPLACE INTO cluster_bundle_choices (cluster_id, bundle_name, accepted) VALUES (?, ?, ?)`
- `OneLauncher/.sqlx/query-c3f6c0105273939636dd0a7c7895a90e1e0902bde48eea1ced6d89ea6dbb4555.json` - sqlx offline query metadata: `DELETE FROM browser_package_updates WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-c49ab599ef0aa31813f2a84d86f79235e2470eeec5b10f1e768fcf54d37d57fe.json` - sqlx offline query metadata: `SELECT cluster_id, started_at, pid, pid_started_at FROM game_sessions WHERE ended_at IS NULL ORDER BY started_...`
- `OneLauncher/.sqlx/query-c975a1fddfa0442fc400fefd6c0a110da6fb1628894dcecf5ec1c8f9e648cd38.json` - sqlx offline query metadata: `SELECT id, cluster_id, bundle_name, package_id, override_type FROM cluster_bundle_overrides WHERE cluster_id =...`
- `OneLauncher/.sqlx/query-ca0367a88edcf0cb8b1652e6ae02f68f0165b8ddd4d91d5c3226b9bb6404672d.json` - sqlx offline query metadata: `DELETE FROM cluster_bisect_edges WHERE cluster_id = ? AND kind = ?`
- `OneLauncher/.sqlx/query-caadff7aec8bda1adf38f7eb572a254b21d865175669c985322a7c773c8c202a.json` - sqlx offline query metadata: `INSERT INTO game_sessions ( cluster_id, started_at, ram_allocated_mb, mods_enabled, java_vendor, java_version ...`
- `OneLauncher/.sqlx/query-caf65db8daf7fd11d9bdaa74b5de8d96ea46be6570ea9c7bdb92cc7cd0274892.json` - sqlx offline query metadata: `DELETE FROM cluster_artifacts WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-cd9609d707fa11bc4c246cd69c879159d23af897bdcb0bd9f04df73a7805a713.json` - sqlx offline query metadata: `UPDATE cluster_artifacts SET seen_status = ? WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-d3f362f121a59d687a1eec2081bfd547c020ff6487b9eb5bd304c4e99937c5d7.json` - sqlx offline query metadata: `INSERT INTO cluster_bisect_mods (cluster_id, hash, name, testing) VALUES (?, ?, ?, 1)`
- `OneLauncher/.sqlx/query-d42c733a00378ac46a00da496a307605d3ebf0951f7196241acb0694d1714eec.json` - sqlx offline query metadata: `DELETE FROM cluster_bisect_sessions WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-d5cfe04a1efe86513c7f3a6bdd6352f1ca512d7ea2ef4ed48c2dd7c44eb11854.json` - sqlx offline query metadata: `SELECT DISTINCT mc_version, mc_loader FROM bundles WHERE hidden = 0 ORDER BY mc_version, mc_loader`
- `OneLauncher/.sqlx/query-d65f796abbe812627bbd8fced4413e500253b2aff1b0fde8dc19ca8a4e940397.json` - sqlx offline query metadata: `UPDATE cluster_bisect_mods SET testing = ? WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-d8f7a2449206fc3a455dd2f160bb2ca937a6f93f75b4d0266c08998351f79865.json` - sqlx offline query metadata: `SELECT id, name, folder_name, setting_profile_name, mc_version, mc_loader, stage, mc_loader_version, created_a...`
- `OneLauncher/.sqlx/query-da7349c8fe12f92abb661dd986914caee3a8cb31d7bd5ba6faf7d081be94ce8c.json` - sqlx offline query metadata: `INSERT INTO provider_releases ( provider, project_id, version_id, hash, display_name, display_version, publish...`
- `OneLauncher/.sqlx/query-da8d5343c7925f4ac40699705a0507b71db3b1fbf3317dcc911bb9023c64a20a.json` - sqlx offline query metadata: `INSERT INTO cluster_bisect_edges (cluster_id, from_hash, to_hash, kind) VALUES (?, ?, ?, ?) ON CONFLICT(cluste...`
- `OneLauncher/.sqlx/query-dbda0f8a130c1aac17d97299c773b3b3603f554553447b0b4d6076adad911f70.json` - sqlx offline query metadata: `UPDATE cluster_bisect_sessions SET search = ?, pending_exit = ?, retry_note = NULL WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-dff3f2fe8e50eaa7ffebab7490306bc40e846ad708975991346aab83870e0968.json` - sqlx offline query metadata: `DELETE FROM cluster_bundle_type_opt_outs WHERE cluster_id = ? AND bundle_name = ? AND content_type = ?`
- `OneLauncher/.sqlx/query-e03d85ee97b3a632d5946019865d9efb5d665e521519d05b16a4b66b066987ca.json` - sqlx offline query metadata: `UPDATE cluster_optional_mods SET seen_status = ? WHERE cluster_id = ? AND package_id = ?`
- `OneLauncher/.sqlx/query-e12409b04c8a3eea09a4bfc1014bca6fe5fbc1256b3537ed37195ed20075f944.json` - sqlx offline query metadata: `INSERT INTO release_migration_waitlist ( target_cluster_id, provider, project_id, content_type, source_hash, d...`
- `OneLauncher/.sqlx/query-e2ee6fbe534dd47ce658d547c2bfc3a4e86dfce86da3a4ffe35d25d1fa412d13.json` - sqlx offline query metadata: `DELETE FROM cluster_optional_mods WHERE cluster_id = ? AND package_id = ?`
- `OneLauncher/.sqlx/query-e36fff618611a8fb6d7fa6e7745af3f2c7b9b6cd5727816704793d3723195dee.json` - sqlx offline query metadata: `INSERT INTO game_session_servers (session_started_at, address, port, joined_at) VALUES (?, ?, ?, ?)`
- `OneLauncher/.sqlx/query-e3e64f25ed2a809b4db3addfbac4a8de960a0671a62049a0b5c5e6f38ea2a34c.json` - sqlx offline query metadata: `UPDATE cluster_bisect_mods SET name = ? WHERE cluster_id = ? AND hash = ?`
- `OneLauncher/.sqlx/query-e9fceeb38ba1df37e7713046653944691cece457a493bd67c52f399e35bf1501.json` - sqlx offline query metadata: `SELECT provider as "provider!: i64", project_id, version_id, hash, display_name, display_version, published_at...`
- `OneLauncher/.sqlx/query-ef9989d0aa48403332d0c3ae545cbc2856c201ddcb32a52030e17dfb369f5ac1.json` - sqlx offline query metadata: `UPDATE cluster_bisect_sessions SET pending_exit = ? WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-f050a2d799f838b8fffca63c8ca0c758fc8787e982a2587b0a6f3c91abdcb3ec.json` - sqlx offline query metadata: `DELETE FROM browser_package_updates WHERE cluster_id = ?`
- `OneLauncher/.sqlx/query-f2a54203a624bd086d3a42f82b7abe9cbe31fcfe919b841aa022a353e08cf1ed.json` - sqlx offline query metadata: `DELETE FROM cluster_bundle_overrides WHERE cluster_id = ? AND bundle_name = ? AND package_id = ?`
- `OneLauncher/.sqlx/query-f5dbcf7798afb495efe228a4ba7d1ddd9904cc25f34bef3c16f29cfb141158f0.json` - sqlx offline query metadata: `INSERT INTO java_versions (absolute_path, major, version, vendor, os_arch, is_jdk, probe_version) VALUES (?, ?...`
- `OneLauncher/.sqlx/query-f92620faa2bae008556f8d049ade9d689e971fbe525a5a66c7ba72b69c808073.json` - sqlx offline query metadata: `SELECT remote_path, mc_version, mc_loader, file_name, name, version_id, category, loader_version, disk_path, h...`
- `OneLauncher/.sqlx/query-fdc04bf11551836313c20bd93c75aa0d1ea74c60af1909959c4e11c0bad5628f.json` - sqlx offline query metadata: `SELECT DISTINCT pr.provider as "provider!: i64", pr.project_id, pr.version_id FROM cluster_artifacts ca JOIN p...`
- `OneLauncher/.sqlx/query-ff07b78c0e97f1f38a6900092391d22e475471578b5ef73927e5427c2c0abc77.json` - sqlx offline query metadata: `DELETE FROM release_migration_waitlist WHERE expires_at <= ?`

### OneLauncher/packages/oneclient_app (495 files) - Freya desktop UI of the launcher

- `OneLauncher/packages/oneclient_app/Cargo.toml` - App crate manifest: Freya (Skia-based Rust GUI) app; deps incl. plusrenderer, pulldown-cmark, cargo-packager-updater, arboard, rfd.
- `OneLauncher/packages/oneclient_app/assets/alex.png` - Default Alex skin, used when a profile has no skin and the UUID hash is odd (slim).
- `OneLauncher/packages/oneclient_app/assets/backgrounds/CavesAndCliffs.jpg` - Fallback home/version background art.
- `OneLauncher/packages/oneclient_app/assets/fonts/JetBrainsMono/AUTHORS.txt` - Font authors list.
- `OneLauncher/packages/oneclient_app/assets/fonts/JetBrainsMono/JetBrainsMonoVariable.ttf` - Bundled font file (JetBrainsMonoVariable).
- `OneLauncher/packages/oneclient_app/assets/fonts/JetBrainsMono/OFL.txt` - SIL Open Font License for the bundled font.
- `OneLauncher/packages/oneclient_app/assets/fonts/Minecraft/Minecraft-Bold.otf` - Bundled font file (Minecraft-Bold).
- `OneLauncher/packages/oneclient_app/assets/fonts/Minecraft/Minecraft-Regular.otf` - Bundled font file (Minecraft-Regular).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/OFL.txt` - SIL Open Font License for the bundled font.
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-Bold.ttf` - Bundled font file (Poppins-Bold).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-BoldItalic.ttf` - Bundled font file (Poppins-BoldItalic).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-ExtraBold.ttf` - Bundled font file (Poppins-ExtraBold).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-ExtraBoldItalic.ttf` - Bundled font file (Poppins-ExtraBoldItalic).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-Italic.ttf` - Bundled font file (Poppins-Italic).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-Light.ttf` - Bundled font file (Poppins-Light).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-LightItalic.ttf` - Bundled font file (Poppins-LightItalic).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-Medium.ttf` - Bundled font file (Poppins-Medium).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-MediumItalic.ttf` - Bundled font file (Poppins-MediumItalic).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-Regular.ttf` - Bundled font file (Poppins-Regular).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-SemiBold.ttf` - Bundled font file (Poppins-SemiBold).
- `OneLauncher/packages/oneclient_app/assets/fonts/Poppins/Poppins-SemiBoldItalic.ttf` - Bundled font file (Poppins-SemiBoldItalic).
- `OneLauncher/packages/oneclient_app/assets/icons/alert-circle.svg` - UI line icon "alert circle".
- `OneLauncher/packages/oneclient_app/assets/icons/alert-triangle.svg` - UI line icon "alert triangle".
- `OneLauncher/packages/oneclient_app/assets/icons/announcement-01.svg` - UI line icon "announcement 01".
- `OneLauncher/packages/oneclient_app/assets/icons/arrow-left.svg` - UI line icon "arrow left".
- `OneLauncher/packages/oneclient_app/assets/icons/arrow-right.svg` - UI line icon "arrow right".
- `OneLauncher/packages/oneclient_app/assets/icons/bar-chart-square-02.svg` - UI line icon "bar chart square 02".
- `OneLauncher/packages/oneclient_app/assets/icons/bell-01.svg` - UI line icon "bell 01".
- `OneLauncher/packages/oneclient_app/assets/icons/brush-01.svg` - UI line icon "brush 01".
- `OneLauncher/packages/oneclient_app/assets/icons/calendar.svg` - UI line icon "calendar".
- `OneLauncher/packages/oneclient_app/assets/icons/check-circle.svg` - UI line icon "check circle".
- `OneLauncher/packages/oneclient_app/assets/icons/check.svg` - UI line icon "check".
- `OneLauncher/packages/oneclient_app/assets/icons/chevron-down.svg` - UI line icon "chevron down".
- `OneLauncher/packages/oneclient_app/assets/icons/chevron-right.svg` - UI line icon "chevron right".
- `OneLauncher/packages/oneclient_app/assets/icons/chevrons-left.svg` - UI line icon "chevrons left".
- `OneLauncher/packages/oneclient_app/assets/icons/chevrons-right.svg` - UI line icon "chevrons right".
- `OneLauncher/packages/oneclient_app/assets/icons/clipboard-check.svg` - UI line icon "clipboard check".
- `OneLauncher/packages/oneclient_app/assets/icons/clock-rewind.svg` - UI line icon "clock rewind".
- `OneLauncher/packages/oneclient_app/assets/icons/code-snippet-02.svg` - UI line icon "code snippet 02".
- `OneLauncher/packages/oneclient_app/assets/icons/colors.svg` - UI line icon "colors".
- `OneLauncher/packages/oneclient_app/assets/icons/copy-01.svg` - UI line icon "copy 01".
- `OneLauncher/packages/oneclient_app/assets/icons/cube-01.svg` - UI line icon "cube 01".
- `OneLauncher/packages/oneclient_app/assets/icons/curseforge.svg` - UI line icon "curseforge".
- `OneLauncher/packages/oneclient_app/assets/icons/database-01.svg` - UI line icon "database 01".
- `OneLauncher/packages/oneclient_app/assets/icons/discord.svg` - UI line icon "discord".
- `OneLauncher/packages/oneclient_app/assets/icons/dots-grid.svg` - UI line icon "dots grid".
- `OneLauncher/packages/oneclient_app/assets/icons/dots-vertical.svg` - UI line icon "dots vertical".
- `OneLauncher/packages/oneclient_app/assets/icons/download-01.svg` - UI line icon "download 01".
- `OneLauncher/packages/oneclient_app/assets/icons/download-cloud-02.svg` - UI line icon "download cloud 02".
- `OneLauncher/packages/oneclient_app/assets/icons/eye.svg` - UI line icon "eye".
- `OneLauncher/packages/oneclient_app/assets/icons/fabric.png` - Loader logo for fabric in version/loader pickers.
- `OneLauncher/packages/oneclient_app/assets/icons/face-smile.svg` - UI line icon "face smile".
- `OneLauncher/packages/oneclient_app/assets/icons/file-02.svg` - UI line icon "file 02".
- `OneLauncher/packages/oneclient_app/assets/icons/file-plus-02.svg` - UI line icon "file plus 02".
- `OneLauncher/packages/oneclient_app/assets/icons/file-x-02.svg` - UI line icon "file x 02".
- `OneLauncher/packages/oneclient_app/assets/icons/folder-check.svg` - UI line icon "folder check".
- `OneLauncher/packages/oneclient_app/assets/icons/folder-download.svg` - UI line icon "folder download".
- `OneLauncher/packages/oneclient_app/assets/icons/folder.svg` - UI line icon "folder".
- `OneLauncher/packages/oneclient_app/assets/icons/forge.png` - Loader logo for forge in version/loader pickers.
- `OneLauncher/packages/oneclient_app/assets/icons/github.svg` - UI line icon "github".
- `OneLauncher/packages/oneclient_app/assets/icons/globe-01.svg` - UI line icon "globe 01".
- `OneLauncher/packages/oneclient_app/assets/icons/help-circle.svg` - UI line icon "help circle".
- `OneLauncher/packages/oneclient_app/assets/icons/icon-logo.svg` - UI line icon "icon logo".
- `OneLauncher/packages/oneclient_app/assets/icons/info-circle.svg` - UI line icon "info circle".
- `OneLauncher/packages/oneclient_app/assets/icons/key-01.svg` - UI line icon "key 01".
- `OneLauncher/packages/oneclient_app/assets/icons/layers-three-01.svg` - UI line icon "layers three 01".
- `OneLauncher/packages/oneclient_app/assets/icons/layout-right.svg` - UI line icon "layout right".
- `OneLauncher/packages/oneclient_app/assets/icons/layout-top.svg` - UI line icon "layout top".
- `OneLauncher/packages/oneclient_app/assets/icons/line-chart-up-01.svg` - UI line icon "line chart up 01".
- `OneLauncher/packages/oneclient_app/assets/icons/link-03.svg` - UI line icon "link 03".
- `OneLauncher/packages/oneclient_app/assets/icons/link-external-01.svg` - UI line icon "link external 01".
- `OneLauncher/packages/oneclient_app/assets/icons/loading-02.svg` - UI line icon "loading 02".
- `OneLauncher/packages/oneclient_app/assets/icons/lock-01.svg` - UI line icon "lock 01".
- `OneLauncher/packages/oneclient_app/assets/icons/log-out-01.svg` - UI line icon "log out 01".
- `OneLauncher/packages/oneclient_app/assets/icons/maximize-01.svg` - UI line icon "maximize 01".
- `OneLauncher/packages/oneclient_app/assets/icons/message-text-square-01.svg` - UI line icon "message text square 01".
- `OneLauncher/packages/oneclient_app/assets/icons/minus.svg` - UI line icon "minus".
- `OneLauncher/packages/oneclient_app/assets/icons/modrinth.svg` - UI line icon "modrinth".
- `OneLauncher/packages/oneclient_app/assets/icons/moon-01.svg` - UI line icon "moon 01".
- `OneLauncher/packages/oneclient_app/assets/icons/neo-forge.png` - Loader logo for neo-forge in version/loader pickers.
- `OneLauncher/packages/oneclient_app/assets/icons/onboarding-account.svg` - UI line icon "onboarding account".
- `OneLauncher/packages/oneclient_app/assets/icons/onboarding-complete.svg` - UI line icon "onboarding complete".
- `OneLauncher/packages/oneclient_app/assets/icons/onboarding-folder.svg` - UI line icon "onboarding folder".
- `OneLauncher/packages/oneclient_app/assets/icons/onboarding-language.svg` - UI line icon "onboarding language".
- `OneLauncher/packages/oneclient_app/assets/icons/onboarding-migration.svg` - UI line icon "onboarding migration".
- `OneLauncher/packages/oneclient_app/assets/icons/onboarding-preferences.svg` - UI line icon "onboarding preferences".
- `OneLauncher/packages/oneclient_app/assets/icons/onboarding-terms.svg` - UI line icon "onboarding terms".
- `OneLauncher/packages/oneclient_app/assets/icons/paint-pour.svg` - UI line icon "paint pour".
- `OneLauncher/packages/oneclient_app/assets/icons/paragraph-wrap.svg` - UI line icon "paragraph wrap".
- `OneLauncher/packages/oneclient_app/assets/icons/pencil-01.svg` - UI line icon "pencil 01".
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/alert-circle.svg` - Pixel-art icon "alert circle" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/alert-triangle.svg` - Pixel-art icon "alert triangle" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/announcement-01.svg` - Pixel-art icon "announcement 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/arrow-left.svg` - Pixel-art icon "arrow left" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/arrow-right.svg` - Pixel-art icon "arrow right" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/bar-chart-square-02.svg` - Pixel-art icon "bar chart square 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/bell-01.svg` - Pixel-art icon "bell 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/brush-01.svg` - Pixel-art icon "brush 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/calendar.svg` - Pixel-art icon "calendar" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/check-circle.svg` - Pixel-art icon "check circle" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/check.svg` - Pixel-art icon "check" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/chevron-down.svg` - Pixel-art icon "chevron down" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/chevron-right.svg` - Pixel-art icon "chevron right" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/chevrons-left.svg` - Pixel-art icon "chevrons left" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/chevrons-right.svg` - Pixel-art icon "chevrons right" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/clipboard-check.svg` - Pixel-art icon "clipboard check" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/clock-rewind.svg` - Pixel-art icon "clock rewind" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/code-snippet-02.svg` - Pixel-art icon "code snippet 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/colors.svg` - Pixel-art icon "colors" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/copy-01.svg` - Pixel-art icon "copy 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/database-01.svg` - Pixel-art icon "database 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/dots-grid.svg` - Pixel-art icon "dots grid" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/dots-vertical.svg` - Pixel-art icon "dots vertical" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/download-01.svg` - Pixel-art icon "download 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/download-cloud-02.svg` - Pixel-art icon "download cloud 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/eye.svg` - Pixel-art icon "eye" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/face-smile.svg` - Pixel-art icon "face smile" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/file-02.svg` - Pixel-art icon "file 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/file-plus-02.svg` - Pixel-art icon "file plus 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/file-x-02.svg` - Pixel-art icon "file x 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/folder-check.svg` - Pixel-art icon "folder check" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/folder-download.svg` - Pixel-art icon "folder download" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/folder.svg` - Pixel-art icon "folder" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/globe-01.svg` - Pixel-art icon "globe 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/help-circle.svg` - Pixel-art icon "help circle" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/icon-logo.svg` - Pixel-art icon "icon logo" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/info-circle.svg` - Pixel-art icon "info circle" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/key-01.svg` - Pixel-art icon "key 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/layout-right.svg` - Pixel-art icon "layout right" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/layout-top.svg` - Pixel-art icon "layout top" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/line-chart-up-01.svg` - Pixel-art icon "line chart up 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/link-03.svg` - Pixel-art icon "link 03" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/link-external-01.svg` - Pixel-art icon "link external 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/loading-02.svg` - Pixel-art icon "loading 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/log-out-01.svg` - Pixel-art icon "log out 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/maximize-01.svg` - Pixel-art icon "maximize 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/message-text-square-01.svg` - Pixel-art icon "message text square 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/minus.svg` - Pixel-art icon "minus" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/moon-01.svg` - Pixel-art icon "moon 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/paint-pour.svg` - Pixel-art icon "paint pour" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/paragraph-wrap.svg` - Pixel-art icon "paragraph wrap" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/pencil-01.svg` - Pixel-art icon "pencil 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/play.svg` - Pixel-art icon "play" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/plus.svg` - Pixel-art icon "plus" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/refresh-ccw-02.svg` - Pixel-art icon "refresh ccw 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/refresh-cw-01.svg` - Pixel-art icon "refresh cw 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/rocket-02.svg` - Pixel-art icon "rocket 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/search-md.svg` - Pixel-art icon "search md" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/send-01.svg` - Pixel-art icon "send 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/settings-01.svg` - Pixel-art icon "settings 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/settings-02.svg` - Pixel-art icon "settings 02" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/settings-04.svg` - Pixel-art icon "settings 04" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/sliders-04.svg` - Pixel-art icon "sliders 04" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/square.svg` - Pixel-art icon "square" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/terminal.svg` - Pixel-art icon "terminal" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/trash-01.svg` - Pixel-art icon "trash 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/users-01.svg` - Pixel-art icon "users 01" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/x-close.svg` - Pixel-art icon "x close" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/pixel/x.svg` - Pixel-art icon "x" (Minecraft-style theme).
- `OneLauncher/packages/oneclient_app/assets/icons/play.svg` - UI line icon "play".
- `OneLauncher/packages/oneclient_app/assets/icons/plus.svg` - UI line icon "plus".
- `OneLauncher/packages/oneclient_app/assets/icons/refresh-ccw-02.svg` - UI line icon "refresh ccw 02".
- `OneLauncher/packages/oneclient_app/assets/icons/refresh-cw-01.svg` - UI line icon "refresh cw 01".
- `OneLauncher/packages/oneclient_app/assets/icons/rocket-02.svg` - UI line icon "rocket 02".
- `OneLauncher/packages/oneclient_app/assets/icons/search-md.svg` - UI line icon "search md".
- `OneLauncher/packages/oneclient_app/assets/icons/send-01.svg` - UI line icon "send 01".
- `OneLauncher/packages/oneclient_app/assets/icons/settings-01.svg` - UI line icon "settings 01".
- `OneLauncher/packages/oneclient_app/assets/icons/settings-02.svg` - UI line icon "settings 02".
- `OneLauncher/packages/oneclient_app/assets/icons/settings-04.svg` - UI line icon "settings 04".
- `OneLauncher/packages/oneclient_app/assets/icons/share-01.svg` - UI line icon "share 01".
- `OneLauncher/packages/oneclient_app/assets/icons/sliders-04.svg` - UI line icon "sliders 04".
- `OneLauncher/packages/oneclient_app/assets/icons/square.svg` - UI line icon "square".
- `OneLauncher/packages/oneclient_app/assets/icons/terminal.svg` - UI line icon "terminal".
- `OneLauncher/packages/oneclient_app/assets/icons/trash-01.svg` - UI line icon "trash 01".
- `OneLauncher/packages/oneclient_app/assets/icons/users-01.svg` - UI line icon "users 01".
- `OneLauncher/packages/oneclient_app/assets/icons/vanilla.png` - Loader logo for vanilla in version/loader pickers.
- `OneLauncher/packages/oneclient_app/assets/icons/x-close.svg` - UI line icon "x close".
- `OneLauncher/packages/oneclient_app/assets/icons/x.svg` - UI line icon "x".
- `OneLauncher/packages/oneclient_app/assets/logo.svg` - Vector logo/icon asset (logo).
- `OneLauncher/packages/oneclient_app/assets/steve.png` - Default Steve skin fallback (wide arms).
- `OneLauncher/packages/oneclient_app/assets/themes/dark.json` - "PolyGlass Dark" theme: page/page_elevated/card/component/border/text/text_secondary/accent colors.
- `OneLauncher/packages/oneclient_app/assets/themes/light.json` - "PolyGlass Light" theme colors.
- `OneLauncher/packages/oneclient_app/assets/themes/minecraft-dark.json` - Minecraft-styled dark theme (pairs with the Minecraft font).
- `OneLauncher/packages/oneclient_app/assets/themes/minecraft-light.json` - Minecraft-styled light theme.
- `OneLauncher/packages/oneclient_app/build.rs` [21 lines] - Build script (embeds Windows resources/icon, build metadata).
- `OneLauncher/packages/oneclient_app/distribution/App.entitlements` - macOS hardened-runtime entitlements (JIT for the JVM etc.).
- `OneLauncher/packages/oneclient_app/distribution/Info.plist` - macOS app bundle Info.plist (bundle id, URL scheme).
- `OneLauncher/packages/oneclient_app/distribution/dmg-background.png` - macOS DMG installer background.
- `OneLauncher/packages/oneclient_app/distribution/dmg-background.tiff` - macOS DMG installer background.
- `OneLauncher/packages/oneclient_app/distribution/dmg-background@2x.png` - macOS DMG installer background.
- `OneLauncher/packages/oneclient_app/distribution/linux/org.polyfrost.oneclient.template` - Linux .desktop entry template.
- `OneLauncher/packages/oneclient_app/icons/128x128.png` - App/installer icon (128x128.png).
- `OneLauncher/packages/oneclient_app/icons/128x128@2x.png` - App/installer icon (128x128@2x.png).
- `OneLauncher/packages/oneclient_app/icons/32x32.png` - App/installer icon (32x32.png).
- `OneLauncher/packages/oneclient_app/icons/512x512.png` - App/installer icon (512x512.png).
- `OneLauncher/packages/oneclient_app/icons/64x64.png` - App/installer icon (64x64.png).
- `OneLauncher/packages/oneclient_app/icons/OneClient.icon/Assets/oneclient-mark.svg` - Vector logo/icon asset (oneclient-mark).
- `OneLauncher/packages/oneclient_app/icons/OneClient.icon/icon.json` - macOS 26 Icon Composer bundle file (icon.json).
- `OneLauncher/packages/oneclient_app/icons/StoreLogo.png` - App/installer icon (StoreLogo.png).
- `OneLauncher/packages/oneclient_app/icons/icon.icns` - App/installer icon (icon.icns).
- `OneLauncher/packages/oneclient_app/icons/icon.ico` - App/installer icon (icon.ico).
- `OneLauncher/packages/oneclient_app/icons/icon.png` - App/installer icon (icon.png).
- `OneLauncher/packages/oneclient_app/icons/tray.png` - App/installer icon (tray.png).
- `OneLauncher/packages/oneclient_app/lang/en_us.json` - Source English strings (~2734 keys) for the whole launcher UI; other languages are downloaded from Crowdin at runtime.
- `OneLauncher/packages/oneclient_app/src/assets.rs` [16 lines] - rust-embed bundle of app assets (fonts, icons, themes, skins).
- `OneLauncher/packages/oneclient_app/src/chat.rs` [1722 lines] - Social chat state: conversation paging, emoji shortcode expansion, who may chat (needs Poly+ account), visibility.
- `OneLauncher/packages/oneclient_app/src/cli.rs` [120 lines] - Command-line parsing (launch a cluster by folder, open a share code).
- `OneLauncher/packages/oneclient_app/src/components/account_switcher.rs` [290 lines] - Account switcher dropdown/panel in the navbar.
- `OneLauncher/packages/oneclient_app/src/components/active_cluster_panel.rs` [172 lines] - UI component (active cluster panel): `ActiveClusterPanel`, `launch_button`, `cluster_settings_button`.
- `OneLauncher/packages/oneclient_app/src/components/asset_image.rs` [42 lines] - UI component (asset image): `AssetImage`.
- `OneLauncher/packages/oneclient_app/src/components/avatar.rs` [152 lines] - Pixel-crisp head avatar cut from the skin (face + hat overlay), cached per scale factor.
- `OneLauncher/packages/oneclient_app/src/components/blocked_downloads_popup.rs` [550 lines] - UI component (blocked downloads popup): `DIALOG_W`, `DIALOG_PAD`, `LIST_MAX_H`, `ROW_H`, `BlockedDownloadsPopup`.
- `OneLauncher/packages/oneclient_app/src/components/bundle_choices_popup.rs` [162 lines] - UI component (bundle choices popup): `DIALOG_W`, `LIST_MAX_H`, `BundleChoicesPopup`.
- `OneLauncher/packages/oneclient_app/src/components/bundled_install_warning.rs` [172 lines] - UI component (bundled install warning): `PendingBundledInstall`, `bundled_install_body`, `BundledInstallWarning`, `pending`, `the_body_names_both_versions`.
- `OneLauncher/packages/oneclient_app/src/components/button.rs` [520 lines] - UI component (button): Accessible name for icon-only buttons which have no label to read out. Key items: `ButtonVariant`, `ButtonSize`, `ButtonColors`, `Button`.
- `OneLauncher/packages/oneclient_app/src/components/charts.rs` [576 lines] - UI component (charts): Fraction of the radius. Key items: `ValueUnit`, `format`, `DEFAULT_HEIGHT`, `Y_AXIS_WIDTH`.
- `OneLauncher/packages/oneclient_app/src/components/checkbox.rs` [134 lines] - UI component (checkbox): `BOX_SIZE`, `MARK_SIZE`, `TIME`, `checkbox_labeled`, `Check`.
- `OneLauncher/packages/oneclient_app/src/components/cluster_menu.rs` [148 lines] - UI component (cluster menu): `ClusterMenuTarget`, `for_cluster`, `cluster_title`, `cluster_menu_entries`, `shows_entry`.
- `OneLauncher/packages/oneclient_app/src/components/cluster_update_popup.rs` [408 lines] - UI component (cluster update popup): Multi-cluster stand-in for the footer's "Open cluster" shortcut. Key items: `DIALOG_W`, `DIALOG_H`, `MetaMap`, `UpdateTab`.
- `OneLauncher/packages/oneclient_app/src/components/code_block.rs` [108 lines] - UI component (code block): Fixes the block's height and scrolls the code inside it. Key items: `CodeBlock`, `color`, `background`, `font_family`.
- `OneLauncher/packages/oneclient_app/src/components/color_picker.rs` [396 lines] - HSV color picker popup (SV square + hue) used by theme editor/wardrobe.
- `OneLauncher/packages/oneclient_app/src/components/context_menu.rs` [277 lines] - UI component (context menu): Panel padding and border on both axes, which the measured list sits inside of. Key items: `PANEL_INSET`, `Entry`, `separator`, `ContextMenu`.
- `OneLauncher/packages/oneclient_app/src/components/control_center.rs` [646 lines] - Control center side panel (account, active cluster, quick toggles).
- `OneLauncher/packages/oneclient_app/src/components/cosmetic_bundle.rs` [463 lines] - Loads a Poly+ cosmetic bundle (geometry/textures/nameplate images) into renderer engine assets.
- `OneLauncher/packages/oneclient_app/src/components/crash_dialog/markup.rs` [286 lines] - Renders fix text: clamps line width, resolves %pathindicator%/%profileroot% placeholders, extracts links into chips.
- `OneLauncher/packages/oneclient_app/src/components/crash_dialog/mod.rs` [746 lines] - Crash dialog: title + exit code + played time, Suspected Mods card, cause or Mods-involved card, community Fix cards, log excerpt (mono, h-scroll), Discord help card, actions (Upload to mclo.gs, View logs, one-click remedy, Close). Height pre-measured per block.
- `OneLauncher/packages/oneclient_app/src/components/crash_dialog/mods.rs` [443 lines] - "Mods involved" card: rows per mod problem with icon, version range and an inline Install/Enable button.
- `OneLauncher/packages/oneclient_app/src/components/date_range_picker.rs` [428 lines] - UI component (date range picker): `CELL`, `CELL_GAP`, `WEEKS`, `POPUP_WIDTH`, `POPUP_OFFSET`.
- `OneLauncher/packages/oneclient_app/src/components/disable_dependents_popup.rs` [219 lines] - UI component (disable dependents popup): "Other packages need this one" — the confirmation in front of a disable that would take more than one package with it. //!. Key items: `DIALOG_W`, `LIST_MAX_H`, `ROW_H`, `HEADING_H`.
- `OneLauncher/packages/oneclient_app/src/components/dropdown.rs` [328 lines] - UI component (dropdown): `OPTION_HEIGHT`, `OPTION_SPACING`, `MAX_VISIBLE_OPTIONS`, `Dropdown`, `width`.
- `OneLauncher/packages/oneclient_app/src/components/dynamic_art.rs` [220 lines] - UI component (dynamic art): Stand in with a smaller cached variant until the full-size art downloads. Key items: `ART_PREVIEW_EDGE`, `DynamicArt`, `for_version`, `for_cluster`.
- `OneLauncher/packages/oneclient_app/src/components/essential_confirm.rs` [189 lines] - Hold-to-confirm (5 s countdown) overlay before disabling/removing an essential mod.
- `OneLauncher/packages/oneclient_app/src/components/file_drop.rs` [702 lines] - Drag-and-drop import: accumulates dropped files, detects type (mod/pack/shader/modpack), type dropdown, confirm.
- `OneLauncher/packages/oneclient_app/src/components/filter_menu.rs` [250 lines] - UI component (filter menu): `PANEL_W`, `BUTTON_W`, `FilterOption`, `FilterSection`, `FilterMenu`.
- `OneLauncher/packages/oneclient_app/src/components/flagged_install_popup.rs` [287 lines] - "Flagged mod" warning before installing a known-bad mod, with alternatives and "Install anyway".
- `OneLauncher/packages/oneclient_app/src/components/generic_prompt.rs` [196 lines] - UI component (generic prompt): Fallback renderer for prompts no dedicated overlay claims Without it an unrendered prompt leaves the core blocked on `ask()` blocking all later prompts. Key items: `claimed_elsewhere`, `GenericPromptOverlay`, `prompt`, `the_rich_overlays_keep_their_own_prompts`.
- `OneLauncher/packages/oneclient_app/src/components/home_stack.rs` [81 lines] - UI component (home stack): Home renders the home page and the versions page as one vertical stack. This state lives on `AppShell` so the navbar and the outlet backdrop can follow it too, and so coming back to Home (e.g. Key items: `HomeStack`, `set_open`, `publish_progress`, `use_provide_home_stack`.
- `OneLauncher/packages/oneclient_app/src/components/icons.rs` [184 lines] - UI component (icons): Degrees clockwise. Key items: `IconTint`, `Icon`, `size`, `color`.
- `OneLauncher/packages/oneclient_app/src/components/incompatible_install_popup.rs` [46 lines] - UI component (incompatible install popup): `IncompatibleInstallPopup`.
- `OneLauncher/packages/oneclient_app/src/components/instance_row.rs` [175 lines] - UI component (instance row): `ROW_HEIGHT_PX`, `THUMB_PX`, `InstanceRow`, `menu`, `for_line`.
- `OneLauncher/packages/oneclient_app/src/components/invite_join_popup.rs` [174 lines] - UI component (invite join popup): `DIALOG_WIDTH_PX`, `InviteJoinPopup`, `oneclient_cluster`, `dialog`.
- `OneLauncher/packages/oneclient_app/src/components/java_install_manager.rs` [310 lines] - UI component (java install manager): Calls `on_install` with the chosen `(vendor, major)`. Key items: `providers`, `JavaInstallManager`, `suggested`, `on_install`.
- `OneLauncher/packages/oneclient_app/src/components/java_prompt.rs` [153 lines] - UI component (java prompt): `JavaPromptOverlay`.
- `OneLauncher/packages/oneclient_app/src/components/link_confirm.rs` [125 lines] - "Open external link?" confirmation; first-party hosts skip it.
- `OneLauncher/packages/oneclient_app/src/components/lobby/dialogs.rs` [506 lines] - Party/lobby UI (dialogs): `ConfirmKind`, `Confirm`, `kick`, `promote`, `leave`.
- `OneLauncher/packages/oneclient_app/src/components/lobby/mod.rs` [738 lines] - Party/lobby UI: module root re-exporting `dialogs`, `panel`, `widgets`, `FRIENDS_STALE`, `Snapshot`.
- `OneLauncher/packages/oneclient_app/src/components/lobby/panel.rs` [931 lines] - Party/lobby UI (panel): `Dialog`, `PartyTab`, `section_label`, `section_header`, `header`.
- `OneLauncher/packages/oneclient_app/src/components/lobby/widgets.rs` [77 lines] - Party/lobby UI (widgets): `STACK_OVERLAP`, `avatar_stack`, `LobbyHeroChip`.
- `OneLauncher/packages/oneclient_app/src/components/local_image.rs` [144 lines] - UI component (local image): `LocalImage`, `picked`, `retained`, `skeleton`, `decode`.
- `OneLauncher/packages/oneclient_app/src/components/log_viewer.rs` [701 lines] - Virtualized log viewer: line numbers, level colors, overscan rows, tab expansion, jump-to-line with 1 s flash highlight, filter keeps original numbers.
- `OneLauncher/packages/oneclient_app/src/components/markdown/embed.rs` [401 lines] - Markdown renderer part (embed): Rich embeds (videos) found in markdown. //!. Key items: `Provider`, `name`, `Embed`, `from_url`.
- `OneLauncher/packages/oneclient_app/src/components/markdown/embed_card.rs` [174 lines] - Markdown renderer part (embed card): Draw the provider preview natively and use the existing link confirmation to open playback. Key items: `MAX_WIDTH`, `MIN_HEIGHT`, `EmbedCard`, `render_key`.
- `OneLauncher/packages/oneclient_app/src/components/markdown/image.rs` [609 lines] - Markdown renderer part (image): An svg recorded as drawing commands, so it is drawn straight onto the window's pixel grid instead of being resampled from a bitmap. Key items: `MAX_EDGE`, `MarkdownImage`, `ImageContent`, `SvgPicture`.
- `OneLauncher/packages/oneclient_app/src/components/markdown/mod.rs` [123 lines] - Markdown renderer part: module root re-exporting `embed`, `embed_card`, `image`, `svg_compat`, `MarkdownStyle`.
- `OneLauncher/packages/oneclient_app/src/components/markdown/parse.rs` [792 lines] - Markdown renderer part (parse): A video or similar from a known provider, drawn as a card rather than played. Key items: `Block`, `List`, `ListItem`, `Inline`.
- `OneLauncher/packages/oneclient_app/src/components/markdown/render.rs` [282 lines] - Markdown renderer part (render): `render_block`, `styled_span`, `render_spans`, `render_content`, `render_list`.
- `OneLauncher/packages/oneclient_app/src/components/markdown/svg_compat.rs` [435 lines] - Markdown renderer part (svg compat): Rewrites the parts of an svg Skia's svg module can't read. //!. Key items: `XLINK_NS`, `MAX_INLINED_SVG`, `MAX_INLINED_IMAGES`, `PLACEMENT`.
- `OneLauncher/packages/oneclient_app/src/components/memory_field.rs` [57 lines] - Memory allocation field with preset chips (up to half of RAM).
- `OneLauncher/packages/oneclient_app/src/components/microsoft_java_prompt.rs` [163 lines] - UI component (microsoft java prompt): `HOLD_SECONDS`, `MicrosoftJavaPromptOverlay`.
- `OneLauncher/packages/oneclient_app/src/components/microsoft_login.rs` [445 lines] - Microsoft sign-in flow UI (browser/device code), cancel, error guidance display.
- `OneLauncher/packages/oneclient_app/src/components/mod.rs` [171 lines] - UI component: module root re-exporting `account_switcher`, `active_cluster_panel`, `asset_image`, `avatar`, `blocked_downloads_popup`.
- `OneLauncher/packages/oneclient_app/src/components/modpack_confirm_popup.rs` [969 lines] - Modpack install confirmation: facts (loader, version, size), flagged files, choices.
- `OneLauncher/packages/oneclient_app/src/components/navbar/app_navbar.rs` [461 lines] - Navbar UI (app navbar): Home's art is only behind the navbar while the home page (not the versions page it scrolls into) is in view. Key items: `NAVBAR_INTRO_MS`, `LOGO_HIDE_NAVBAR_W`, `NAVBAR_SIDE_PADDING_PX`, `NAV_LINK_SPACING_PX`.
- `OneLauncher/packages/oneclient_app/src/components/navbar/mod.rs` [70 lines] - Navbar UI: module root re-exporting `app_navbar`, `onboarding_navbar`, `navbar_button`, `window_controls`, `close_launcher`.
- `OneLauncher/packages/oneclient_app/src/components/navbar/onboarding_navbar.rs` [48 lines] - Navbar UI (onboarding navbar): `OnboardingNavbar`, `logo`.
- `OneLauncher/packages/oneclient_app/src/components/notifications.rs` [545 lines] - Notification center panel (bell) listing inbox entries with actions.
- `OneLauncher/packages/oneclient_app/src/components/onedrive_warning.rs` [93 lines] - UI component (onedrive warning): Asked before the data folder goes into OneDrive, which syncs every file the launcher writes. `on_dismiss` only closes the popup, `on_back` picks another folder. Key items: `onedrive_warning`.
- `OneLauncher/packages/oneclient_app/src/components/optional_mods_popup.rs` [421 lines] - Before launch: pick which off-by-default bundle mods to turn on; unpicked ones are never asked again.
- `OneLauncher/packages/oneclient_app/src/components/overlay_popup.rs` [204 lines] - Base modal: scrim alpha, slide-in panel, overlay levels for stacking.
- `OneLauncher/packages/oneclient_app/src/components/package_delete_dialog.rs` [148 lines] - UI component (package delete dialog): `use_shared_delete`, `SharedPackageDeleteDialog`.
- `OneLauncher/packages/oneclient_app/src/components/package_row.rs` [1328 lines] - UI component (package row): Tint and outline of a selected card. Key items: `CARD_H`, `CARD_GRID_H`, `GRID_GAP`, `GRID_MIN_W`.
- `OneLauncher/packages/oneclient_app/src/components/package_update_popup.rs` [627 lines] - "Updates available" dialog: per-package Update / Skip for now / Skip this version, View changelog, "Don't show again".
- `OneLauncher/packages/oneclient_app/src/components/pagination.rs` [182 lines] - UI component (pagination): Greys out controls without unmounting the pager. Key items: `page_window`, `Pagination`, `window`, `enabled`.
- `OneLauncher/packages/oneclient_app/src/components/pill_switch.rs` [81 lines] - UI component (pill switch): `RADIUS_PX`, `INSET_PX`, `inset_border`, `pill_switch`, `SwitchSide`.
- `OneLauncher/packages/oneclient_app/src/components/player_model.rs` [1135 lines] - 3D player preview widget on plusrenderer: drag to orbit (pitch clamp), wheel zoom, emote replay, cape, cosmetics, pets, effects split behind/in front of body, nameplate framing, 30 fps animation, cached frame when idle.
- `OneLauncher/packages/oneclient_app/src/components/progress_track.rs` [22 lines] - UI component (progress track): The app's one progress meter: a pill-shaped track with a filled portion. `pct` is 0-100 and is clamped here, so callers can hand over a raw ratio without guarding against a denominator that grew mid-flight. Key items: `progress_track`.
- `OneLauncher/packages/oneclient_app/src/components/recents_row.rs` [587 lines] - UI component (recents row): `n` cards occupy `n` gaps (n-1 between cards one before the tile) so `n * (MIN + GAP) + MORE` must fit Always returns at least 1 the card carries no `min_width` and just renders narrower. Key items: `ROW_HEIGHT_PX`, `CARD_GAP_PX`, `MORE_TILE_WIDTH_PX`, `MIN_CARD_WIDTH_PX`.
- `OneLauncher/packages/oneclient_app/src/components/release_migration_popup.rs` [1470 lines] - Large dialog that moves a cluster's mods to a newer Minecraft release, showing which packages migrate/skip.
- `OneLauncher/packages/oneclient_app/src/components/screenshot_viewer.rs` [410 lines] - UI component (screenshot viewer): The screenshot menu shown both by the grid and by this viewer, so the two cannot drift apart. Key items: `ScreenshotViewer`, `screenshot_context_menu`, `fitted_size`, `fitted_size_keeps_aspect`.
- `OneLauncher/packages/oneclient_app/src/components/scrollview.rs` [960 lines] - Custom scroll area: wheel normalization across platforms, lazy virtualized lists with overscan, edge chaining.
- `OneLauncher/packages/oneclient_app/src/components/segmented_control.rs` [233 lines] - UI component (segmented control): `Segment`, `disabled`, `tooltip`, `icon`, `SegmentedControl`.
- `OneLauncher/packages/oneclient_app/src/components/settings_files.rs` [494 lines] - File picker list for syncing settings files (options.txt, config) between clusters.
- `OneLauncher/packages/oneclient_app/src/components/spinner.rs` [54 lines] - UI component (spinner): `SPIN_TIME`, `Spinner`, `centered_spinner`.
- `OneLauncher/packages/oneclient_app/src/components/splash_curtain.rs` [80 lines] - Splash curtain hiding the app until home content is ready, with a fallback force-reveal timer.
- `OneLauncher/packages/oneclient_app/src/components/status_bar.rs` [272 lines] - Bottom status bar for service issues (offline, Mojang auth down, Polyfrost down) in amber.
- `OneLauncher/packages/oneclient_app/src/components/tab_bar.rs` [256 lines] - UI component (tab bar): `TabItem`, `count_text`, `accent`, `on_press`, `TabBar`.
- `OneLauncher/packages/oneclient_app/src/components/text_input.rs` [647 lines] - Text input with validation (e.g. memory MB vs installed RAM).
- `OneLauncher/packages/oneclient_app/src/components/toasts.rs` [499 lines] - Top-right toasts: progress / action / message variants, TTL that pauses while any toast is hovered, slide travel animation.
- `OneLauncher/packages/oneclient_app/src/components/toggle.rs` [249 lines] - UI component (toggle): `WIDTH`, `HANDLE_SIZE`, `TIME`, `use_switch_transition`, `toggle`.
- `OneLauncher/packages/oneclient_app/src/components/tooltip.rs` [336 lines] - Tooltip with show delay, hover slack, fade; suppressed after a press until the pointer leaves.
- `OneLauncher/packages/oneclient_app/src/components/unpublished_import_popup.rs` [252 lines] - UI component (unpublished import popup): `DIALOG_W`, `DIALOG_PAD`, `SECTION_GAP`, `BODY_MAX_H`, `UnpublishedImportPopup`.
- `OneLauncher/packages/oneclient_app/src/components/update_prompt.rs` [114 lines] - UI component (update prompt): `UpdatePromptOverlay`.
- `OneLauncher/packages/oneclient_app/src/components/upload_mclogs.rs` [131 lines] - "Upload to mclo.gs" button with confirmation and truncation notice.
- `OneLauncher/packages/oneclient_app/src/components/version_art_gallery.rs` [312 lines] - UI component (version art gallery): `DIALOG_WIDTH`, `DIALOG_HEIGHT`, `PANE_PADDING`, `TILE_W`, `TILE_H`.
- `OneLauncher/packages/oneclient_app/src/components/version_card.rs` [194 lines] - UI component (version card): `CARD_HEIGHT_PX`, `VersionCard`, `menu`, `for_instance`.
- `OneLauncher/packages/oneclient_app/src/components/warning_card.rs` [90 lines] - UI component (warning card): `warning_card`, `caution_card`, `tinted_card`, `warning_list`, `list_row`.
- `OneLauncher/packages/oneclient_app/src/constants.rs` [8 lines] - Window app id/title, updater public key + endpoint, releases URL.
- `OneLauncher/packages/oneclient_app/src/disable.rs` [293 lines] - Turning a package off and everything that has to go off with it (dependents), with bundle-aware requests.
- `OneLauncher/packages/oneclient_app/src/essential.rs` [57 lines] - "Essential" packages (Poly+) that warn with a hold-to-confirm before disable/remove.
- `OneLauncher/packages/oneclient_app/src/events.rs` [661 lines] - Event pump: drains the core EventBus on the UI executor, batches/coalesces events (game log flush budget) so one write doesn't wake every subscriber.
- `OneLauncher/packages/oneclient_app/src/file_content.rs` [245 lines] - Generates .desktop entries, URL handler entries and shell scripts (quoting helpers).
- `OneLauncher/packages/oneclient_app/src/hooks/actions.rs` [3388 lines] - Central Actions dispatcher (~3.4k lines): every user operation (launch, install, repair, settings, dismiss crash...) spawned on the UI-thread executor via spawn_global.
- `OneLauncher/packages/oneclient_app/src/hooks/actions/cloud_sync.rs` [598 lines] - Action module (cloud sync): `CHANGE_DEBOUNCE`, `EXIT_DELAY`, `FULL_SYNC_EVERY`, `BEFORE_LAUNCH_LIMIT`, `ENGINE`.
- `OneLauncher/packages/oneclient_app/src/hooks/actions/external_import.rs` [806 lines] - Action module (external import): Instances go one at a time: each can pull a whole modpack and hash hundreds of files, and running them side by side only fights over disk. Key items: `MAX_LISTED`, `ReviewedInstance`, `QUEUE`, `queue`.
- `OneLauncher/packages/oneclient_app/src/hooks/actions/modpacks.rs` [1240 lines] - Action module (modpacks): `JobSlot`, `JOB`, `WAITING`, `waiting`, `REVIEWED`.
- `OneLauncher/packages/oneclient_app/src/hooks/actions/release_migration.rs` [941 lines] - Action module (release migration): Debug only: opens the popup on a hand-built plan, so the UI can be reviewed without a cluster that has migratable packages. Key items: `release_key`, `SourcePlan`, `classify`, `SourcePlans`.
- `OneLauncher/packages/oneclient_app/src/hooks/actions/share.rs` [954 lines] - Action module (share): `UPDATE_CHECK_LIMIT`, `MAX_PREVIEW_FILES`, `PENDING_LINKS`, `pending_links`, `UpdateAnswer`.
- `OneLauncher/packages/oneclient_app/src/hooks/active_cluster.rs` [266 lines] - UI hook (active cluster): Startup curtain stays up past the Startup route until home content settles so the app never reveals a half-populated home. Key items: `ActiveClusterState`, `use_provide_active_cluster`, `use_active_cluster_id`, `SplashState`.
- `OneLauncher/packages/oneclient_app/src/hooks/chat.rs` [1829 lines] - UI hook (chat): A screen or two of chats; the next page is fetched once the list is scrolled to its end. Key items: `PAGE_SIZE`, `RESYNC_FLOOR`, `ROSTER_FLOOR`, `RESYNC_RUNNING`.
- `OneLauncher/packages/oneclient_app/src/hooks/debounce.rs` [29 lines] - UI hook (debounce): Trailing-edge debounce updates only after `delay` with no further change. Key items: `use_debounced`.
- `OneLauncher/packages/oneclient_app/src/hooks/hold_countdown.rs` [42 lines] - UI hook (hold countdown): `use_hold_countdown`.
- `OneLauncher/packages/oneclient_app/src/hooks/mod.rs` [358 lines] - UI hook (mod): Wakes its component only when that channel is written so a toast tick does not re-render a component reading only `data_dir`. Key items: `actions`, `active_cluster`, `chat`, `debounce`.
- `OneLauncher/packages/oneclient_app/src/hooks/overlay_claims.rs` [102 lines] - UI hook (overlay claims): The claiming components around the current one. Key items: `OverlayClaims`, `EnclosingOverlays`, `on_top`, `any`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/analytics.rs` [59 lines] - Query hook (cached async data) (analytics): `GlobalAnalyticsKeys`, `GlobalAnalyticsQuery`, `use_global_analytics`, `try_global_analytics`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/auth.rs` [480 lines] - Query hook (cached async data) (auth): Keyed by the session's CSRF state token. Key items: `SIGN_OUT_LEAVE_LIMIT`, `login_page_copy`, `HANDLED_LOGIN_CODE`, `login_code_already_handled`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/bisect.rs` [249 lines] - Query hook (cached async data) (bisect): `BisectKeys`, `BisectQuery`, `use_bisect`, `bisect_report`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/bundles.rs` [457 lines] - Query hook (cached async data) (bundles): True once anything visible in the bundle was taken including one opted-in extra that would otherwise lose its dependencies. Key items: `BundleOverrides`, `BundleChoices`, `ClusterBundles`, `OnboardingBundlesQuery`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/changelog.rs` [37 lines] - Query hook for the remote changelog.json.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/cluster_content.rs` [217 lines] - Query hook (cached async data) (cluster content): `ClusterContentQuery`, `ClusterContentKeys`, `use_cluster_content`, `FolderPacksQuery`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/clusters.rs` [94 lines] - Query hook (cached async data) (clusters): A lookup not a fetch there is no per-cluster query the list is always loaded and small A hook because it subscribes to the list. Key items: `ListClustersQuery`, `ListClustersKeys`, `SharedGroupsQuery`, `SharedGroupsKeys`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/disable_warnings.rs` [35 lines] - Query hook (cached async data) (disable warnings): `DisableWarningsKeys`, `DisableWarningsQuery`, `use_disable_warnings`, `disable_warnings`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/external_launchers.rs` [30 lines] - Query hook (cached async data) (external launchers): `None` while the first scan is still running. Key items: `ExternalLaunchersQuery`, `ExternalLaunchersKeys`, `use_external_launchers`, `external_launchers`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/folder_watch.rs` [116 lines] - Query hook (cached async data) (folder watch): `WATCH_QUIET`, `use_folder_watch`, `watch_folder`, `sync_children`, `quiet_period`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/image.rs` [59 lines] - Query hook (cached async data) (image): Returns the url alongside the bytes callers key their image handle on it and a stale url with fresh bytes renders the wrong picture for a frame. Key items: `IMAGE_STALE`, `IMAGE_CLEAN`, `CachedImageQuery`, `CachedImageKeys`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/import_screening.rs` [92 lines] - Query hook (cached async data) (import screening): `ImportScreeningQuery`, `ImportScreeningKeys`, `keys_for`, `use_import_screening`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/java.rs` [69 lines] - Query hook (cached async data) (java): `ListJavaRuntimesQuery`, `ListJavaRuntimesKeys`, `use_java_runtimes`, `java_runtimes`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/logs.rs` [159 lines] - Query hook (cached async data) (logs): `ClusterLogsKeys`, `ClusterLogsQuery`, `LogContentKeys`, `LogContentQuery`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/migration.rs` [56 lines] - Query hook (cached async data) (migration): `MigrationQuery`, `MigrationKeys`, `use_migration`, `migration_detection`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/mod.rs` [141 lines] - Query hook (cached async data): module root re-exporting `use_meta_url_key`, `analytics`, `auth`, `bisect`, `bundles`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/mutations.rs` [998 lines] - Query hook (cached async data) (mutations): Split out of [`invalidate_cluster_queries`] so an install can wait for just this before dropping its busy flag. Key items: `timed`, `invalidate_cluster_queries`, `invalidate_cluster_content_queries`, `invalidate_enabled_flag_queries`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/package_updates.rs` [51 lines] - Query hook (cached async data) (package updates): Reads the cache table only rendering a package list must never talk to a provider The check itself runs on launch. Key items: `PackageUpdatesQuery`, `PackageUpdatesKeys`, `use_package_updates`, `package_updates`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/packages.rs` [404 lines] - Query hook (cached async data) (packages): Project pages straight from the provider a page url rarely changes so it isn't cached on disk. Key items: `BROWSE_PAGE_SIZE`, `VERSIONS_PAGE_SIZE`, `ALL_VERSIONS`, `VERSIONS_STALE`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/player_profile.rs` [58 lines] - Query hook (cached async data) (player profile): `PROFILE_STALE`, `PROFILE_CLEAN`, `FetchPlayerProfileQuery`, `PlayerProfileQueryKeys`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/screenshots.rs` [194 lines] - Query hook (cached async data) (screenshots): `RETAINED_IMAGE_TIME`, `LOCAL_IMAGE_SEMAPHORE`, `ClusterScreenshotsKeys`, `ClusterScreenshotsQuery`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/settings_profiles.rs` [137 lines] - Query hook (cached async data) (settings profiles): `ListNamedProfilesQuery`, `ListNamedProfilesKeys`, `use_named_profiles`, `GameProfileQuery`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/skin.rs` [33 lines] - use_player_skin: Mojang profile -> cached skin bytes; falls back to Steve/Alex using Java String.hashCode(uuid)&1 like vanilla.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/state.rs` [54 lines] - Query hook (cached async data) (state): Query state readers The useful cases straddle two `QueryStateData` variants a refetch still holds the previous value the UI wants to show. Key items: `settled_or_loading`, `query_error`, `query_is_loading`, `query_is_busy`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/storage.rs` [151 lines] - Query hook (cached async data) (storage): `StorageReportKeys`, `StorageReportQuery`, `STORAGE_STALE_TIME`, `use_storage_report`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/tos.rs` [40 lines] - Query hook (cached async data) (tos): `TermsKeys`, `TermsQuery`, `use_terms`, `terms_document`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/version_metadata.rs` [238 lines] - Query hook (cached async data) (version metadata): `pick_version_metadata`, `use_version_metadata`, `VersionArtCandidates`, `use_version_art`, `refresh_version_art_gallery`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/versions.rs` [310 lines] - Query hook (cached async data) (versions): A failed fetch reads as an empty list rather than `None` so callers that block on this don't wait forever when the network is down. Key items: `VersionsMetadataQuery`, `VersionsMetadataKeys`, `use_versions`, `VersionArtsQuery`.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/wardrobe.rs` [1691 lines] - Wardrobe data: owned/store cosmetics, saved palettes vs cosmetic colors, profile cache, equip records.
- `OneLauncher/packages/oneclient_app/src/hooks/queries/worlds.rs` [204 lines] - Query hook (cached async data) (worlds): `ClusterWorldsKeys`, `ClusterWorldsQuery`, `WorldSizeKeys`, `WorldSizeQuery`.
- `OneLauncher/packages/oneclient_app/src/hooks/search_targets.rs` [273 lines] - UI hook (search targets): The search fields on screen, so Ctrl/Cmd+F and Ctrl/Cmd+L can focus one from anywhere. The newest wins: a page's search mounts after the shell's, a popup's after the page's. Key items: `SearchTargets`, `Targets`, `Target`, `register`.
- `OneLauncher/packages/oneclient_app/src/hooks/selection.rs` [129 lines] - UI hook (selection): `Selection`, `use_selection`, `held_after`, `track_modifiers`, `modifier_held`.
- `OneLauncher/packages/oneclient_app/src/hooks/shortcut_actions.rs` [135 lines] - UI hook (shortcut actions): `shared` is every other cluster in the shared game dir when this one launches there too see [`crate::state::GameState::launch_block`]. Key items: `request_launch_by_folder`, `request_share_import`, `take_pending_share`, `take_pending_launch`.
- `OneLauncher/packages/oneclient_app/src/hooks/sync_actions.rs` [279 lines] - UI hook (sync actions): `sync_from_shared_dir`, `sync_launch_block`, `ShownSync`, `start`, `newer_shared_versions`.
- `OneLauncher/packages/oneclient_app/src/hooks/view_state.rs` [120 lines] - UI hook (view state): `PersistedView`, `use_view_state`, `apply_view_changes`, `view_changes_preserve_settings_written_since_mount`.
- `OneLauncher/packages/oneclient_app/src/i18n.rs` [191 lines] - Translation lookup t()/tf() with en_us fallback and a revision counter so a language switch re-renders.
- `OneLauncher/packages/oneclient_app/src/install.rs` [593 lines] - Builds install/update summaries + notifications for clusters and bundle files.
- `OneLauncher/packages/oneclient_app/src/invite_join.rs` [299 lines] - Party/invite join: plans which cluster to launch and passes a JVM arg so the game auto-joins the host's server.
- `OneLauncher/packages/oneclient_app/src/ipc.rs` [377 lines] - Local IPC socket: second launches/desktop shortcuts hand commands to the running instance (timeouts so a stalled client can't block).
- `OneLauncher/packages/oneclient_app/src/keyboard_shortcuts.rs` [101 lines] - App-wide keyboard shortcuts (Ctrl/Cmd+F search etc.) read the same in every window.
- `OneLauncher/packages/oneclient_app/src/launcher.rs` [37 lines] - Global LauncherState handle + helpers to run core work off the UI thread.
- `OneLauncher/packages/oneclient_app/src/layout/animated_outlet.rs` [324 lines] - Page transition outlet; Escape exits a section; sidebar stays still while content animates.
- `OneLauncher/packages/oneclient_app/src/layout/app_shell.rs` [618 lines] - Main shell: navbar, animated outlet, overlays (crash dialog, prompts, toasts, chat), warms home art behind the splash.
- `OneLauncher/packages/oneclient_app/src/layout/cluster_shell.rs` [459 lines] - Per-cluster header (art, name, launch button + icon buttons) and tab bar.
- `OneLauncher/packages/oneclient_app/src/layout/ipc_commands.rs` [80 lines] - Layout shell (ipc commands): The open main window's router, `None` while it's closed to the background. Key items: `ROUTER`, `PENDING_LOGS`, `window_router`, `use_ipc_commands`.
- `OneLauncher/packages/oneclient_app/src/layout/mod.rs` [19 lines] - Layout shell: module root re-exporting `animated_outlet`, `app_shell`, `cluster_shell`, `ipc_commands`, `onboarding_shell`.
- `OneLauncher/packages/oneclient_app/src/layout/onboarding_shell.rs` [145 lines] - Layout shell (onboarding shell): `OnboardingShell`, `progress_bar`, `copyright`.
- `OneLauncher/packages/oneclient_app/src/layout/pending_launch.rs` [175 lines] - Layout shell (pending launch): The other clusters that launch into the shared game dir empty when this cluster has a dedicated one. Key items: `PendingLaunchDriver`, `launch_shortcut`, `shared_dir_neighbours`, `blocker_name`.
- `OneLauncher/packages/oneclient_app/src/layout/root_layout.rs` [74 lines] - Layout shell (root layout): `RootLayout`.
- `OneLauncher/packages/oneclient_app/src/layout/settings_shell.rs` [668 lines] - Settings layout: left sidebar + global settings search (inventory-registered SearchItems; title hits outrank keyword hits).
- `OneLauncher/packages/oneclient_app/src/lib.rs` [49 lines] - Crate module list for the app.
- `OneLauncher/packages/oneclient_app/src/loader_update.rs` [128 lines] - Offers a Fabric loader update before launch.
- `OneLauncher/packages/oneclient_app/src/main.rs` [374 lines] - App entry: single-instance/IPC claim, CLI args, logger/Sentry, builds LauncherState, opens the Freya main window (OneClientApp root with router).
- `OneLauncher/packages/oneclient_app/src/microsoft_java.rs` [383 lines] - Offers Microsoft's OpenJDK build for the main cluster ("Install"/"Never ask"), auto-installs in background.
- `OneLauncher/packages/oneclient_app/src/motion.rs` [30 lines] - Reduce-animations setting -> animation clock speed; components re-render when toggled.
- `OneLauncher/packages/oneclient_app/src/notifications.rs` [1742 lines] - Notification inbox model: entries, levels, actions (View changes, Update, Launch), grouped package updates, optional-mod outcomes, toast TTL.
- `OneLauncher/packages/oneclient_app/src/platform.rs` [848 lines] - Window management: main window open/close-to-tray, reopen, allowed URL schemes for opening links.
- `OneLauncher/packages/oneclient_app/src/protocol/linux.rs` [55 lines] - URL-scheme (oneclient://) registration (linux): `ICON`, `handler_name`, `applications_dir`, `register`, `announce`.
- `OneLauncher/packages/oneclient_app/src/protocol/macos.rs` [12 lines] - URL-scheme (oneclient://) registration (macos): `register`, `is_registered`.
- `OneLauncher/packages/oneclient_app/src/protocol/mod.rs` [149 lines] - URL-scheme (oneclient://) registration (mod): Accepts a single folder name, never a path. Key items: `linux`, `macos`, `registry`, `windows`.
- `OneLauncher/packages/oneclient_app/src/protocol/registry.rs` [108 lines] - URL-scheme (oneclient://) registration (registry): `check`, `close`, `name_ptr`, `write_string`, `read_string`.
- `OneLauncher/packages/oneclient_app/src/protocol/windows.rs` [37 lines] - URL-scheme (oneclient://) registration (windows): `root_key`, `command_key`, `register`, `is_registered`.
- `OneLauncher/packages/oneclient_app/src/recovery.rs` [81 lines] - Startup DB recovery actions: open data folder, restore latest snapshot, reset, retry.
- `OneLauncher/packages/oneclient_app/src/routes.rs` [207 lines] - Router: Startup, Relocating, 10 onboarding steps, Home, Clusters, per-cluster tabs (overview/logs/process/screenshots/mods/shaders/textures/worlds/datapacks/settings), Browser, Wardrobe, Stats, Debug, 11 Settings pages.
- `OneLauncher/packages/oneclient_app/src/shortcut/linux.rs` [38 lines] - Desktop shortcut writer (linux): GNOME shows a desktop file without this attribute as plain text rather than launching it. Key items: `EXTENSION`, `ICON`, `write`, `trust`.
- `OneLauncher/packages/oneclient_app/src/shortcut/macos.rs` [111 lines] - Desktop shortcut writer (macos): `EXTENSION`, `EXECUTABLE`, `write`, `build`, `cluster_icon`.
- `OneLauncher/packages/oneclient_app/src/shortcut/mod.rs` [242 lines] - Desktop shortcut writer: module root re-exporting `linux`, `macos`, `windows`, `MAX_STEM`, `FALLBACK_STEM`.
- `OneLauncher/packages/oneclient_app/src/shortcut/windows.rs` [36 lines] - Desktop shortcut writer (windows): `EXTENSION`, `write`, `cluster_icon`.
- `OneLauncher/packages/oneclient_app/src/state.rs` [955 lines] - AppState split into per-concern AppChannels (social tab, invites, share progress) so events only wake interested components.
- `OneLauncher/packages/oneclient_app/src/theme/colors.rs` [462 lines] - Theme (colors): The text colour of the active theme family's dark or light variant, so text drawn on top of art, media or the accent follows custom themes instead of the built-in palette. Key items: `MODRINTH_COLOR`, `CURSEFORGE_COLOR`, `GHOST_ALPHA`, `REVISION`.
- `OneLauncher/packages/oneclient_app/src/theme/mod.rs` [650 lines] - Theme (mod): Whether an ID names an installed theme or a complete system pair. Key items: `colors`, `NAVBAR_HEIGHT_PX`, `HOME_PADDING_PX`, `DEFAULT_FONT`.
- `OneLauncher/packages/oneclient_app/src/transfer.rs` [115 lines] - Download speed meter with exponential smoothing (bursty downloads).
- `OneLauncher/packages/oneclient_app/src/translations.rs` [387 lines] - Downloads Crowdin distribution manifest + language files at runtime with TTL/retry.
- `OneLauncher/packages/oneclient_app/src/ui.rs` [288 lines] - Small UI helpers: borders, tinted note strips, path blocks, date formatting.
- `OneLauncher/packages/oneclient_app/src/updater.rs` [245 lines] - Self-updater: checks endpoint, prompts (or auto-installs), progress; debug-only simulated update to test the UX.
- `OneLauncher/packages/oneclient_app/src/utils.rs` [654 lines] - Groups clusters by release line (1.21.x / 26.x), pretty names, duration formatting.
- `OneLauncher/packages/oneclient_app/src/view/app/analytics/charts.rs` [425 lines] - Stats/analytics page part (charts): `PlaytimeMode`, `PlaytimeChart`, `from_stats`, `Range`, `days`.
- `OneLauncher/packages/oneclient_app/src/view/app/analytics/mod.rs` [241 lines] - Stats/analytics page part (mod): `force_all` keeps the normally-hidden sections (session length servers) on screen. Key items: `charts`, `servers`, `tiles`, `analytics_body`.
- `OneLauncher/packages/oneclient_app/src/view/app/analytics/servers.rs` [489 lines] - Stats/analytics page part (servers): A Component not a builder mounting its `ScrollArea` conditionally would change the caller's hook count and panic Freya. Key items: `MAX_SLICES`, `ServerMetric`, `of`, `unit`.
- `OneLauncher/packages/oneclient_app/src/view/app/analytics/tiles.rs` [264 lines] - Stats/analytics page part (tiles): `tiles_row`, `TILE_GAP`, `TILE_MIN_W`, `TILE_H`, `TilesRow`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/index/cards.rs` [612 lines] - Content browser page part (cards): Height of the install control, matched by the installed pill that replaces it. Key items: `InstalledMap`, `INSTALL_BUTTON_H`, `CardInstalled`, `installed_for`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/index/mod.rs` [933 lines] - Content browser page part (mod): How far the package icon drops past the banner into the card body. Key items: `cards`, `override_modal`, `sidebar`, `skeletons`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/index/override_modal.rs` [208 lines] - Content browser page part (override modal): `LOADERS`, `LIST_H`, `summary`, `OverrideButton`, `OverrideModal`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/index/sidebar.rs` [132 lines] - Content browser page part (sidebar): `CategorySidebar`, `CategoryRow`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/index/skeletons.rs` [111 lines] - Content browser page part (skeletons): `skeleton_block`, `use_skeleton_pulse`, `SkeletonCard`, `SkeletonListRow`, `skeleton_grid_row`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/mod.rs` [958 lines] - Content browser page part (mod): Projects shipping both a mod and a data pack tag the mod files with a loader. Key items: `index`, `package`, `modpack_prompt`, `world_prompt`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/modpack_prompt.rs` [687 lines] - Content browser page part (modpack prompt): `ROW_H`, `ROW_GAP`, `VISIBLE_ROWS`, `MinecraftChoice`, `minecraft_choices`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/package/gallery.rs` [358 lines] - Content browser page part (gallery): Remote images behind the shared image cache a tile and the opened view ask for the same url at two different sizes. Key items: `MAX_COL_W`, `GRID_GAP`, `TILE_PREVIEW_H`, `TILE_EDGE`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/package/mod.rs` [466 lines] - Content browser page part: module root re-exporting `gallery`, `panels`, `sidebar`, `SIDEBAR_W`, `SCROLLBAR_GUTTER`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/package/panels.rs` [411 lines] - Content browser page part (panels): A bundle pin with nothing linked leaves nothing to press no artifact to remove and installing by hand would duplicate it. Key items: `loading_body`, `tabs`, `about_panel`, `escape_link_destination`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/package/sidebar.rs` [480 lines] - Content browser page part (sidebar): Plain text when the provider has no page so a local package doesn't look clickable. Key items: `BUTTON_NAME_CHARS`, `sidebar`, `ProviderTag`, `card`.
- `OneLauncher/packages/oneclient_app/src/view/app/browser/world_prompt.rs` [115 lines] - Content browser page part (world prompt): `WorldInstallPrompt`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/bisect.rs` [1469 lines] - Mod diagnostics (bisect) UI: banner with "test N of about M", answer buttons (broken/works/unsure), undo, continue, restore, virtualized per-mod role list.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/cluster_settings.rs` [2205 lines] - Cluster page (cluster settings): `SYNC_FILES_WIDTH`, `GAME_OPTIONS_WIDTH`, `GAME_OPTIONS_LIST_HEIGHT`, `GAME_OPTIONS_ROW_HEIGHT`, `GAME_OPTIONS_INPUT_HEIGHT`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/datapacks.rs` [341 lines] - Cluster page (datapacks): `WORLD_PICKER_W`, `ClusterDataPacks`, `pick_and_add`, `browse`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/folder_list.rs` [502 lines] - Cluster page (folder list): `CONTROL_H`, `SEARCH_W`, `IMAGE_EDGE`, `FIRST_DATAPACK_MAJOR`, `RowHeights`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/imported_modpacks.rs` [228 lines] - Cluster page (imported modpacks): `MODPACK_EXTENSIONS`, `MODPACK_BROWSE_TYPE`, `PACK_ICON`, `pick_modpack`, `browse_modpacks`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/logs.rs` [863 lines] - Cluster logs page: file picker (latest / crash reports / rotated .log.gz) with crash reports surfaced, level filter, search, upload/delete.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/mod.rs` [50 lines] - Cluster page: module root re-exporting `logs`, `overview`, `package_manager`, `bisect`, `cluster_settings`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/modpack_settings.rs` [183 lines] - Cluster page (modpack settings): `UpdateCheck`, `load_release`, `run_check`, `update_description`, `ModpackUpdateRow`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/mods.rs` [165 lines] - Cluster page (mods): `ClusterMods`, `ModsFolderSync`, `render_key`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/overview.rs` [77 lines] - Cluster page (overview): `ClusterOverview`, `overview_header`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/package_manager/mod.rs` [1339 lines] - Mods/packs manager: grid/list cards, provider ids, stale (update available) markers, bundle-hidden deps.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/package_manager/views.rs` [1391 lines] - Package manager views: sort modes, filters, show hidden bundle dependencies, bulk selection.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/process_logs.rs` [224 lines] - Live game console of the running process with filter.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/screenshots.rs` [642 lines] - Cluster page (screenshots): `THUMB_EDGE`, `MAX_COL_W`, `GRID_GAP`, `TILE_PREVIEW_H`, `ClusterScreenshots`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/shaders.rs` [67 lines] - Cluster page (shaders): `ClusterShaders`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/textures.rs` [109 lines] - Cluster page (textures): `ClusterTextures`, `PacksFolderWatch`, `render_key`.
- `OneLauncher/packages/oneclient_app/src/view/app/cluster/worlds.rs` [340 lines] - Cluster page (worlds): `LIST_ICON`, `GRID_ICON`, `LIST_PAD`, `GRID_PAD`, `WORLD_ROWS`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/cluster_picker.rs` [314 lines] - Clusters page part (cluster picker): `DIALOG_W`, `DIALOG_PADDING_X`, `INLINE_SEARCH_MIN_W`, `MAX_COLUMNS`, `CARD_MIN_W`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/delete_instance.rs` [141 lines] - Clusters page part (delete instance): `DIALOG_WIDTH`, `DeleteInstanceModal`, `stay_on_page`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/export_files.rs` [234 lines] - Clusters page part (export files): `LIST_MAX_HEIGHT`, `ICON_SIZE`, `ICON_DECODE_EDGE`, `OFF_OPACITY`, `ROW_HEIGHT`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/export_instance.rs` [1710 lines] - Clusters page part (export instance): `DIALOG_WIDTH`, `CODE_FONT_SIZE`, `TEAM_LIST_MIN_HEIGHT`, `TILE_SIZE`, `ROW_TILE_SIZE`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/cards.rs` [388 lines] - Create/edit instance wizard part (cards): `CARD_RADIUS`, `VERSION_ROW_H`, `VERSION_ROW_SPACING`, `LOADER_MARK_SIZE`, `BUNDLE_COLUMNS`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/copy.rs` [318 lines] - Create/edit instance wizard part (copy): `heading`, `footer_note`, `screening_note`, `step_value`, `review_parts`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/create.rs` [530 lines] - Create/edit instance wizard part (create): `MODPACK_BROWSE_TYPE`, `MODPACK_EXTENSIONS`, `IMPORT_EXTENSIONS`, `create_action`, `wizard_rail`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/data.rs` [779 lines] - Create/edit instance wizard part (data): `VersionPicks`, `LoaderPicks`, `BundlePicks`, `taken`, `picked_keys`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/details.rs` [597 lines] - Create/edit instance wizard part (details): `CARD_RADIUS`, `TAG_ROW_H`, `PREVIEW_W`, `PREVIEW_H`, `PRESET_TAGS`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/edit.rs` [158 lines] - Create/edit instance wizard part (edit): `InstanceFacts`, `EditInstanceModal`, `name_limit`, `kind_label`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/import.rs` [369 lines] - Create/edit instance wizard part (import): Its own component so the disk scan only runs once this step is shown Fills the wizard body (the shell leaves scrolling to it) so the loading and empty states sit in the middle of the pane. Key items: `ImportStep`, `nothing_found`, `not_listed_row`, `choose_folder_button`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/mod.rs` [100 lines] - Create/edit instance wizard part: module root re-exporting `cards`, `copy`, `create`, `data`, `details`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/model.rs` [397 lines] - Create/edit instance wizard part (model): Instances ticked on the import step, in the order they were ticked. Key items: `version_kinds`, `kind_bit`, `TypeChoice`, `ImportSource`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/rail.rs` [206 lines] - Create/edit instance wizard part (rail): `HAIRLINE`, `CHIP_BG`, `sub`, `muted`, `RowState`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/shell.rs` [233 lines] - Create/edit instance wizard part (shell): `DIALOG_WIDTH`, `DIALOG_HEIGHT`, `RAIL_WIDTH`, `PANE_PADDING`, `Shell`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/instance/steps.rs` [1133 lines] - Create/edit instance wizard part (steps): The files a bundle card lists: the picked ones once the bundle is taken, otherwise its defaults. Key items: `MOD_COLUMNS`, `body`, `type_step`, `modpack_step`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/mod.rs` [18 lines] - Clusters page part: module root re-exporting `cluster_picker`, `delete_instance`, `export_files`, `export_instance`, `instance`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/page.rs` [1063 lines] - Clusters page part (page): `PAGE_PADDING`, `COLUMN_GAP_PX`, `CARD_GAP_PX`, `ROW_GAP_PX`, `CARD_HEIGHT_PX`.
- `OneLauncher/packages/oneclient_app/src/view/app/clusters/reset_instance.rs` [136 lines] - Clusters page part (reset instance): `DIALOG_WIDTH`, `ResetInstanceModal`.
- `OneLauncher/packages/oneclient_app/src/view/app/debug.rs` [1949 lines] - View (debug): Each preset pins one variation plural copy empty category tab single- vs multi-cluster footer grouping header overflow. Key items: `SqlResult`, `Debug`, `SAMPLE_PLAYER`, `SAMPLE_GROUP`.
- `OneLauncher/packages/oneclient_app/src/view/app/home/index.rs` [377 lines] - Home: two-page vertical stack (Home <-> Versions) with spring-physics scroll, touchpad momentum handling, keyboard paging.
- `OneLauncher/packages/oneclient_app/src/view/app/home/mod.rs` [4 lines] - Home page: module root re-exporting `index`.
- `OneLauncher/packages/oneclient_app/src/view/app/mod.rs` [82 lines] - View (mod): Whether another shared cluster is starting or running in the shared game dir dedicated clusters never collide so any number of them may run alongside. Key items: `analytics`, `clusters`, `debug`, `home`.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/accounts.rs` [732 lines] - Accounts page: hero with 3D player model, account list (Microsoft/offline), sign in/out, expired-token state.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/apis.rs` [194 lines] - Settings page (apis): `normalize`, `SettingsApis`.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/appearance.rs` [478 lines] - Appearance: theme families, light/dark/system, create/edit custom theme.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/appearance_picker.rs` [899 lines] - Settings page (appearance picker): Style and theme (System / Dark / Light) pickers, shared by the onboarding Appearance step and Settings > Appearance so the two stay identical. Key items: `Mode`, `RadioGroup`, `use_options`, `id`.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/changelog.rs` [187 lines] - Changelog page: fetches release notes, marks latest as seen on open, collapsible ReleaseCards (first open, chevron rotates), "current" tag on installed version, markdown bodies.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/developer.rs` [162 lines] - Settings page (developer): `SettingsDeveloper`.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/feedback.rs` [56 lines] - Settings page (feedback): `SettingsFeedback`, `feedback_box`.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/java.rs` [439 lines] - Java page: runtimes table (vendor, version, path, managed), add/remove, install manager.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/language.rs` [103 lines] - Settings page (language): `SettingsLanguage`, `language_row`.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/launcher.rs` [629 lines] - Launcher settings: while-playing behaviour, close-to-background, data folder move, Discord RPC, crash reporting.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/minecraft.rs` [487 lines] - Minecraft settings: memory, JVM/game args, fullscreen, GPU choice, pre/post commands, browser update mode.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/mod.rs` [195 lines] - Settings page (mod): For destructive actions, tinted red like the other danger notices. Key items: `accounts`, `appearance`, `appearance_picker`, `apis`.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/storage.rs` [444 lines] - Storage page: disk usage bars per category, reclaimable leftovers, scan.
- `OneLauncher/packages/oneclient_app/src/view/app/settings/theme_editor.rs` [328 lines] - Theme editor: per-variant colors, border opacities, corner radius, fonts, icons.
- `OneLauncher/packages/oneclient_app/src/view/app/stats.rs` [71 lines] - Stats page wrapper around analytics (playtime, personas, servers).
- `OneLauncher/packages/oneclient_app/src/view/app/wardrobe/mod.rs` [6 lines] - Wardrobe: module root re-exporting `page`, `parts`, `preview`.
- `OneLauncher/packages/oneclient_app/src/view/app/wardrobe/page.rs` [3252 lines] - Wardrobe (~3.2k lines): cosmetic categories, owned vs store, variants per hand/slot ("Both" chips), search with live store dropdown, equip/unequip, cart.
- `OneLauncher/packages/oneclient_app/src/view/app/wardrobe/parts.rs` [1326 lines] - Wardrobe cards: animated WebP on hover, cape zoom, front/back yaw thumbnails.
- `OneLauncher/packages/oneclient_app/src/view/app/wardrobe/preview.rs` [1811 lines] - Wardrobe preview panel: 3D model, palette recolor pickers per slot, status chips.
- `OneLauncher/packages/oneclient_app/src/view/app/wardrobe/preview_fixture.webp` - Animated WebP fixture used by wardrobe card tests.
- `OneLauncher/packages/oneclient_app/src/view/chat/common.rs` [254 lines] - Social chat UI (common): `LIST_WIDTH_PX`, `ROW_RADIUS_PX`, `CARD_RADIUS_PX`, `CHIP_RADIUS_PX`, `popup_shadow`.
- `OneLauncher/packages/oneclient_app/src/view/chat/list.rs` [1993 lines] - Social chat UI (list): Requests the next page of conversations each time it renders with a new count: it sits at the end of a list, so it only renders once that end scrolls into view (or the filtered list is empty). Key items: `CHAT_ROW_HEIGHT_PX`, `FRIEND_ROW_HEIGHT_PX`, `SECTION_HEADING_HEIGHT_PX`, `LIST_ROW_GAP_PX`.
- `OneLauncher/packages/oneclient_app/src/view/chat/mod.rs` [13 lines] - Social chat UI: module root re-exporting `common`, `list`, `overlay`, `panel`, `people`.
- `OneLauncher/packages/oneclient_app/src/view/chat/overlay.rs` [145 lines] - Social chat UI (overlay): `DOCKED_WIDTH_PX`, `DOCKED_EDGE_PX`, `DOCKED_INSET_PX`, `docked_panel_height`, `SocialOverlay`.
- `OneLauncher/packages/oneclient_app/src/view/chat/panel.rs` [296 lines] - Social chat UI (panel): `SWITCH_HEIGHT_PX`, `PanelMode`, `PanelView`, `PanelTab`, `SocialPanel`.
- `OneLauncher/packages/oneclient_app/src/view/chat/people.rs` [345 lines] - Social chat UI (people): `DIALOG_WIDTH_PX`, `DIALOG_HEIGHT_PX`, `MEMBER_ROW_GAP_PX`, `member_list`, `NewGroupDialog`.
- `OneLauncher/packages/oneclient_app/src/view/chat/thread.rs` [1381 lines] - Social chat UI (thread): Rounded up, so it only reaches 0 once the cooldown has actually ended. Key items: `PAGE_TRIGGER_PX`, `ROW_WINDOW`, `ROW_WINDOW_STEP`, `EMOJI_CELL_PX`.
- `OneLauncher/packages/oneclient_app/src/view/chat/window.rs` [207 lines] - Social chat UI (window): `WINDOW_WIDTH_PX`, `WINDOW_HEIGHT_PX`, `WINDOW_GAP_PX`, `EXPANDED_MIN_WIDTH_PX`, `CHAT_WINDOW`.
- `OneLauncher/packages/oneclient_app/src/view/console.rs` [337 lines] - Separate "log console" window streaming the launcher's own tracing output with raisable log level.
- `OneLauncher/packages/oneclient_app/src/view/mod.rs` [14 lines] - View: module root re-exporting `not_found`, `single_window`, `relocating`, `startup`, `app`.
- `OneLauncher/packages/oneclient_app/src/view/not_found.rs` [38 lines] - View (not found): `NotFound`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/account.rs` [139 lines] - Onboarding step (account): `OnboardingAccount`, `account_preview`, `sign_in_card`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/bundle_picker.rs` [692 lines] - Onboarding step (bundle picker): (cluster id, minecraft version, archive), one per instance offering this bundle. Key items: `MetaMap`, `FPS_WARNING_BUNDLE`, `MOD_COLUMNS`, `fps_warning_runs`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/bundles/mod.rs` [301 lines] - Onboarding step (mod): `(cluster_id, bundle_name)` pairs this mod is available from. Key items: `MetaMap`, `row`, `MOD_GRID_COLS`, `OptionalMod`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/bundles/row.rs` [175 lines] - Onboarding step (row): `CARD_GRID_H`, `GRID_GAP`, `OnboardingModCard`, `placeholder_icon`, `icon_box`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/language.rs` [140 lines] - Onboarding step (language): `LIST_MAX_H`, `OnboardingLanguage`, `language_row`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/location.rs` [266 lines] - Onboarding step (location): `OnboardingLocation`, `browse`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/migration.rs` [453 lines] - Onboarding step (migration): Needed for the "dedicated dir" import option to have a target. Key items: `migrated_categories`, `matching_new_cluster_id`, `OnboardingMigration`, `import_body`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/mod.rs` [466 lines] - Onboarding step (mod): Narrow windows drop the illustration column (see `onboarding_page`). Key items: `account`, `bundle_picker`, `bundles`, `language`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/parallax_grid.rs` [124 lines] - Onboarding step (parallax grid): Peak drift in px at the window edge; a touch stronger than the home art so the effect reads at a glance on a small preview. Key items: `SPACING`, `DOT_RADIUS`, `DRIFT`, `PEAK_ALPHA`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/preferences.rs` [143 lines] - Onboarding step (preferences): `OnboardingPreferences`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/selection.rs` [216 lines] - Onboarding step (selection): `is_default_bundle`, `is_default_file`, `default_selection`, `category_opted_in`, `set_archive_selected`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/summary/mod.rs` [469 lines] - Onboarding step (mod): `(bundle_name, package_id, override)` for every file whose fate differs from the manifest default. Key items: `view`, `ClusterPlan`, `OnboardingSummary`, `build_plans`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/summary/view.rs` [333 lines] - Onboarding step (view): A run is in flight both buttons stay down until it settles. Key items: `SummaryView`, `summary_view`, `failure_notice`, `prefetch_art`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/terms.rs` [402 lines] - Onboarding step (terms): `LegalTab`, `OnboardingTerms`, `panel`, `loading_body`, `tab_switcher`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/test_support.rs` [82 lines] - Onboarding step (test support): `file`, `archive`, `cluster`.
- `OneLauncher/packages/oneclient_app/src/view/onboarding/welcome.rs` [87 lines] - Onboarding step (welcome): `SOFT_EDGE`, `TITLE_SHARE`, `OnboardingWelcome`, `write_on`.
- `OneLauncher/packages/oneclient_app/src/view/relocating.rs` [183 lines] - View (relocating): `Relocating`, `copying`, `moved`, `failed`, `back_button`.
- `OneLauncher/packages/oneclient_app/src/view/single_window.rs` [77 lines] - View (single window): `WindowState`, `Claim`, `SingleWindow`, `state`, `claim`.
- `OneLauncher/packages/oneclient_app/src/view/startup.rs` [260 lines] - Startup screen: progress bar that steps once per boolean gate cleared; DB recovery actions on failure.

### OneLauncher/packages/oneclient_auth (10 files) - Microsoft/offline account auth (device code + XBL/XSTS/MC tokens, credential store)

- `OneLauncher/packages/oneclient_auth/Cargo.toml` - Crate manifest: Microsoft/offline account auth (device code + XBL/XSTS/MC tokens, credential store).
- `OneLauncher/packages/oneclient_auth/src/data.rs` [100 lines] - Auth (data): Microsoft rejected the refresh token the entry stays listed but cannot launch until the user signs in to it again. Key items: `AccountKind`, `MinecraftAccount`, `default_account_kind`, `is_microsoft`.
- `OneLauncher/packages/oneclient_auth/src/diagnostics.rs` [350 lines] - Maps Xbox XErr codes / service errors to friendly guidance with steps (age verification, suspended, child account, no profile) - adapted from Modrinth (GPL).
- `OneLauncher/packages/oneclient_auth/src/error.rs` [148 lines] - Auth (error): Retrying cannot fix this only a fresh interactive sign-in can. Key items: `MinecraftAuthStep`, `MinecraftAuthError`, `friendly_xbox_error`, `AuthResult`.
- `OneLauncher/packages/oneclient_auth/src/lib.rs` [23 lines] - Auth (lib): Construct [`AuthService`] in the composition layer and pass it down nothing in here reaches for a global or a database Accounts persist to `auth.json`. Key items: `data`, `diagnostics`, `error`, `msa`.
- `OneLauncher/packages/oneclient_auth/src/msa.rs` [858 lines] - Auth (msa): `invalid_grant` covers expired revoked and password-changed tokens `interaction_required` is MFA or consent neither can be answered silently. Key items: `DEVICE_CODE_URL`, `AUTHORIZE_URL`, `TOKEN_URL`, `AUTH_STEPS`.
- `OneLauncher/packages/oneclient_auth/src/offline.rs` [54 lines] - Auth (offline): `offline_uuid`, `validate_offline_username`, `offline_account`.
- `OneLauncher/packages/oneclient_auth/src/service.rs` [586 lines] - Auth (service): Stable id for the Microsoft login's progress so a front-end can recognise it among everything else on the bus. Key items: `MICROSOFT_LOGIN_PROGRESS`, `PendingLogin`, `AuthService`, `load`.
- `OneLauncher/packages/oneclient_auth/src/store.rs` [221 lines] - Auth (store): Keeps the entry and its default slot so the UI can offer a sign-in for this exact account The refresh token is kept too Microsoft sometimes rejects a good one and the next renewal retries it. Key items: `CredentialsStore`, `load`, `save`, `has_microsoft_account`.
- `OneLauncher/packages/oneclient_auth/tests/offline.rs` [150 lines] - Integration tests: isolate launcher dir; fake microsoft account; offline uuid matches vanilla algorithm; offline account blocked without microsoft.

### OneLauncher/packages/oneclient_cluster (18 files) - cluster (= instance) model: folders, naming, settings profiles, logs, screenshots, worlds

- `OneLauncher/packages/oneclient_cluster/Cargo.toml` - Crate manifest: cluster (= instance) model: folders, naming, settings profiles, logs, screenshots, worlds.
- `OneLauncher/packages/oneclient_cluster/src/cluster.rs` [237 lines] - Cluster model (cluster): `DirTarget`, `remove_mods_link`, `MODPACK_ICON_FILE`, `encode_tags`, `Cluster`.
- `OneLauncher/packages/oneclient_cluster/src/error.rs` [106 lines] - Error types (`ClusterResult`, `ClusterError`).
- `OneLauncher/packages/oneclient_cluster/src/identity.rs` [57 lines] - Cluster model (identity): `InstanceIdentity`, `read`, `write`.
- `OneLauncher/packages/oneclient_cluster/src/lib.rs` [28 lines] - Cluster model (lib): Launch prep catalog provisioning and version migrations stay in `oneclient_core` they need Java MC metadata and the package store No event bus here the network client exists only for mclo.gs uploads. Key items: `cluster`, `error`, `manager`, `options`.
- `OneLauncher/packages/oneclient_cluster/src/logs/error.rs` [20 lines] - Error types (`LogsError`).
- `OneLauncher/packages/oneclient_cluster/src/logs/manage.rs` [160 lines] - Cluster logs (manage): Restricted to cluster dirs the launcher's own logs belong to the live console and must not be readable deletable or uploadable from a cluster page. Key items: `ensure_allowed`, `push_file`, `collect_dir`, `list_cluster_logs`.
- `OneLauncher/packages/oneclient_cluster/src/logs/mclogs.rs` [285 lines] - Uploads logs to mclo.gs with caps (25k lines / 10 MB; keep head 10k lines + tail with a truncation marker).
- `OneLauncher/packages/oneclient_cluster/src/logs/mod.rs` [163 lines] - Cluster logs (mod): No launcher variant on purpose the launcher's own logs live in the log console. Key items: `error`, `manage`, `mclogs`, `LogKind`.
- `OneLauncher/packages/oneclient_cluster/src/logs/parse.rs` [111 lines] - Log censoring: access tokens, session ids, JWTs, OS username and account names -> [censored]; log level parsing.
- `OneLauncher/packages/oneclient_cluster/src/manager.rs` [1237 lines] - Cluster model (manager): Serialises creation so two concurrent creates cannot resolve to the same folder name and race each other onto disk. Key items: `COVER_STEM`, `COVER_MAX_EDGE`, `shrink_cover`, `ClusterManager`.
- `OneLauncher/packages/oneclient_cluster/src/naming.rs` [141 lines] - Cluster model (naming): Letters and digits from any script: "Świat" and "世界" are names too. Key items: `MAX_NAME_CHARS`, `MAX_TAG_CHARS`, `MAX_FOLDER_CHARS`, `NameProblem`.
- `OneLauncher/packages/oneclient_cluster/src/options.rs` [99 lines] - Cluster model (options): `CreateClusterOptions`, `mem_max`, `loader_version`, `kind`, `user_created`.
- `OneLauncher/packages/oneclient_cluster/src/profile.rs` [239 lines] - Cluster model (profile): Never applies to bundle content. Key items: `GLOBAL_PROFILE_NAME`, `GameSettingsProfile`, `SettingsOsExtra`, `default_global_profile`.
- `OneLauncher/packages/oneclient_cluster/src/profiles.rs` [171 lines] - Cluster model (profiles): A profile is a sparse override on the global baseline a `None` field inherits so `Patch::Clear` means "inherit again" not "set to nothing" The baseline is passed in so this crate needn't depend on launcher config. Key items: `get_profile_or_default`, `resolve_cluster_profile`, `upsert_named_profile`, `create_profile_from_global`.
- `OneLauncher/packages/oneclient_cluster/src/screenshots/mod.rs` [176 lines] - Cluster model: module root re-exporting `ScreenshotsError`, `ScreenshotInfo`, `is_image`, `ensure_in_clusters`, `list_cluster_screenshots`.
- `OneLauncher/packages/oneclient_cluster/src/stage.rs` [31 lines] - Cluster model (stage): `ClusterStage`, `is_busy`.
- `OneLauncher/packages/oneclient_cluster/src/worlds/mod.rs` [327 lines] - Cluster model: module root re-exporting `SAVES_DIR`, `DATAPACKS_DIR`, `LEVEL_DAT`, `WORLD_ICON`, `PACK_META`.

### OneLauncher/packages/oneclient_common (15 files) - leaf crate: paths, constants, domain types, search scoring, memory/cpu, consent

- `OneLauncher/packages/oneclient_common/Cargo.toml` - Crate manifest: leaf crate: paths, constants, domain types, search scoring, memory/cpu, consent.
- `OneLauncher/packages/oneclient_common/src/consent.rs` [128 lines] - Common (consent): Hosts that are out of bounds for someone who didn't accept TOS. Key items: `GATED_DOMAINS`, `ALLOWED_HOSTS`, `DECLINED`, `init`.
- `OneLauncher/packages/oneclient_common/src/constants.rs` [63 lines] - API endpoints and ids: Modrinth, CurseForge (game 432), meta.polyfrost.org, mclo.gs, CrashData URL, Discord, Plus backend, Sentry DSN, platform consts.
- `OneLauncher/packages/oneclient_common/src/cpu.rs` [9 lines] - Common (cpu): Logical CPUs, the same count a JVM reports as available processors. Key items: `total_cpu_cores`, `CORES`.
- `OneLauncher/packages/oneclient_common/src/domain.rs` [363 lines] - Common (domain): Applies to browser-installed packages and the Fabric loader bundles have their own update flow The check always runs regardless of variant so "out of date" markers stay populated. Key items: `ContentType`, `modrinth_type`, `folder_name`, `from_folder_name`.
- `OneLauncher/packages/oneclient_common/src/error.rs` [9 lines] - Common (error): Kept separate from the launcher-wide error so this crate stays a leaf. Key items: `PathsResult`, `PathsError`.
- `OneLauncher/packages/oneclient_common/src/lib.rs` [30 lines] - Common (lib): Leaf crate must never depend on the database network stack or any launcher subsystem or the dependency graph cycles back into a monolith. Key items: `consent`, `constants`, `cpu`, `domain`.
- `OneLauncher/packages/oneclient_common/src/markup.rs` [23 lines] - Common (markup): Escapes text for an HTML or XML body or attribute value. Key items: `escape_markup`, `escapes_markup_without_double_escaping`.
- `OneLauncher/packages/oneclient_common/src/memory.rs` [56 lines] - Default heap: 2 GB (<8 GB RAM), 3 GB (<12 GB), 4 GB otherwise.
- `OneLauncher/packages/oneclient_common/src/os_ext.rs` [54 lines] - Common (os ext): `OsExt`, `native`, `native_arch`, `get_os`, `native`.
- `OneLauncher/packages/oneclient_common/src/patch.rs` [56 lines] - Common (patch): `Patch`, `is_unchanged`, `apply_to_option`, `into_db_patch`, `apply_to_command_option`.
- `OneLauncher/packages/oneclient_common/src/paths.rs` [346 lines] - Common (paths): Presence marks a cluster folder as its own game dir instead of the shared `.minecraft`. Key items: `QUALIFIER`, `ORGANIZATION`, `APPLICATION`, `APPLICATION`.
- `OneLauncher/packages/oneclient_common/src/process.rs` [55 lines] - Common (process): `no_window`, `CREATE_NO_WINDOW`, `APPIMAGE_ENV`, `strip_appimage_env`.
- `OneLauncher/packages/oneclient_common/src/search.rs` [353 lines] - Local fuzzy search scoring: tiers exact > prefix > word-prefix > substring > subsequence > typo, bonus within tier.
- `OneLauncher/packages/oneclient_common/src/version.rs` [133 lines] - Common (version): `ParsedMcVersion`, `key`, `VersionKey`, `parse_mc_version`, `format_mc_version`.

### OneLauncher/packages/oneclient_content (54 files) - content: Modrinth/CurseForge providers, package store, bundles, modpacks, updates

- `OneLauncher/packages/oneclient_content/Cargo.toml` - Crate manifest: content: Modrinth/CurseForge providers, package store, bundles, modpacks, updates.
- `OneLauncher/packages/oneclient_content/src/bundles/error.rs` [20 lines] - Error types (`BundleError`).
- `OneLauncher/packages/oneclient_content/src/bundles/install.rs` [2336 lines] - Mod bundles (install): Searches all bundles a package's `bundle_name` is rewritten on every install so a choice filed under its old bundle still counts `Removed` outranks `Disabled` `Enabled` never suppresses. Key items: `is_base62`, `takes_bundle`, `takes_manifest`, `wanted_bundle_files`.
- `OneLauncher/packages/oneclient_content/src/bundles/manager.rs` [552 lines] - Mod bundles (manager): Defers the ETag commit bundles download after the catalog so an early ETag would 304 past bundles that never arrived `sync` commits it once all land. Key items: `Bundle`, `try_from_row`, `BundlesManager`, `StagedBundle`.
- `OneLauncher/packages/oneclient_content/src/bundles/manifest.rs` [44 lines] - Mod bundles (manifest): `RemoteBundleEntry`, `BundleManifest`, `remote_paths`, `RemoteBundleRef`.
- `OneLauncher/packages/oneclient_content/src/bundles/mod.rs` [40 lines] - Mod bundles: module root re-exporting `error`, `install`, `manager`, `manifest`, `optional`.
- `OneLauncher/packages/oneclient_content/src/bundles/optional.rs` [126 lines] - Mod bundles (optional): `PendingOptionalMod`, `pending_optional_mods`, `find_shipped`, `skip_optional_mods`, `resolve_optional_mods`.
- `OneLauncher/packages/oneclient_content/src/bundles/overrides.rs` [1739 lines] - Mod bundles (overrides): `ALWAYS_UPDATE_GLOBS`, `OVERRIDES_PREFIX`, `LOCK_REL_PATH`, `MERGED_DIR`, `MERGED_BASE`.
- `OneLauncher/packages/oneclient_content/src/bundles/polymrpack.rs` [261 lines] - Mod bundles (polymrpack): `PolyMrpackMeta`, `PolyMrpackManifest`, `PolyMrpackFile`, `PolyMrpackFileOverrides`, `PolyMrpackHashes`.
- `OneLauncher/packages/oneclient_content/src/bundles/types.rs` [280 lines] - Mod bundles (types): `None` for external/local files. Key items: `BundleArchive`, `BundleManifest`, `BundleFile`, `BundleFileType`.
- `OneLauncher/packages/oneclient_content/src/bundles/updates.rs` [1853 lines] - Mod bundles (updates): Longer launch budget for an instance with no bundle files yet, so it doesn't start with an empty mods folder. Key items: `CLUSTER_UPDATE_LOCKS`, `SharedPrefetch`, `Prefetches`, `BUNDLE_APPLY_BUDGET`.
- `OneLauncher/packages/oneclient_content/src/ctx.rs` [40 lines] - Content (ctx): `db` is taken directly not behind a port these tables are shared relational state with cross-entity joins used from four subsystems. Key items: `ContentCtx`.
- `OneLauncher/packages/oneclient_content/src/error.rs` [67 lines] - Error types (`ContentResult`, `ContentError`, `is_transient`).
- `OneLauncher/packages/oneclient_content/src/lib.rs` [11 lines] - Content: module root re-exporting `bundles`, `modpacks`, `packages`, `ctx`, `error`.
- `OneLauncher/packages/oneclient_content/src/modpacks/checker.rs` [308 lines] - Modpack import/export (checker): `CHECKER_CONFIG`, `CURSEFORGE_HOST`, `CheckerEntry`, `add_checker_mods`, `checker_config`.
- `OneLauncher/packages/oneclient_content/src/modpacks/curseforge.rs` [486 lines] - Modpack import/export (curseforge): `MANIFEST_ENTRY`, `MODPACK_MANIFEST_TYPE`, `LOOKUP_CHUNK`, `CfManifest`, `CfMinecraft`.
- `OneLauncher/packages/oneclient_content/src/modpacks/duplicates.rs` [214 lines] - Modpack import/export (duplicates): `Copy`, `DisabledCopy`, `newer`, `keeper`, `recheck_duplicates`.
- `OneLauncher/packages/oneclient_content/src/modpacks/install.rs` [815 lines] - Modpack import/export (install): `LOOSE_CONCURRENCY`, `ModpackInstallReport`, `absorb`, `store_modpack_archive`, `InstallContext`.
- `OneLauncher/packages/oneclient_content/src/modpacks/mod.rs` [401 lines] - Modpack import/export: module root re-exporting `checker`, `curseforge`, `duplicates`, `install`, `mrpack`.
- `OneLauncher/packages/oneclient_content/src/modpacks/mrpack.rs` [326 lines] - Modpack import/export (mrpack): `INDEX_ENTRY`, `OVERRIDES`, `CLIENT_OVERRIDES`, `MrpackManifest`, `MrpackFileEntry`.
- `OneLauncher/packages/oneclient_content/src/modpacks/remove.rs` [212 lines] - Modpack import/export (remove): `remove_modpack_files`, `retrack_file`, `restore_disabled`, `remove_tracked_packages`, `IMPORTED_LIST`.
- `OneLauncher/packages/oneclient_content/src/modpacks/screen.rs` [260 lines] - Modpack import/export (screen): `FlaggedPackFile`, `Candidate`, `bundled_mods`, `screen_modpack`, `candidates`.
- `OneLauncher/packages/oneclient_content/src/modpacks/settings.rs` [218 lines] - Modpack import/export (settings): `MAX_SETTING_FILE_BYTES`, `MAX_SETTINGS_BYTES`, `MAX_SETTING_FILES`, `SETTING_DIRS`, `SETTING_FILES`.
- `OneLauncher/packages/oneclient_content/src/modpacks/share.rs` [1520 lines] - Modpack import/export (share): `SHARE_ENTRY`, `SHARE_FORMAT`, `SHARE_EXTENSION`, `INDEX_ENTRY`, `OVERRIDES`.
- `OneLauncher/packages/oneclient_content/src/modpacks/unlisted.rs` [372 lines] - Modpack import/export (unlisted): `CURSEFORGE_HOSTS`, `UnlistedMod`, `UnlistedReport`, `Candidate`, `find_unlisted_mods`.
- `OneLauncher/packages/oneclient_content/src/modpacks/update.rs` [242 lines] - Modpack import/export (update): `VERSIONS_LIMIT`, `ModpackRelease`, `ModpackUpdateStatus`, `from_row`, `identify_modpack`.
- `OneLauncher/packages/oneclient_content/src/packages/activity.rs` [254 lines] - Packages (activity): `cluster_artifacts` is unique on `(cluster_id, hash)` so duplicate versions of one package are legal rows the newest stays enabled the rest are switched off rather than unlinked. Key items: `Copy`, `reconcile_duplicate_activity`, `duplicates_to_disable`, `group_duplicates`.
- `OneLauncher/packages/oneclient_content/src/packages/bad_modpacks.rs` [161 lines] - Packages (bad modpacks): `EXPLANATIONS_DIR`, `BadModpackFile`, `fetch_bad_modpacks`, `BAD_MODPACKS`, `refresh_bad_modpacks`.
- `OneLauncher/packages/oneclient_content/src/packages/bad_mods.rs` [806 lines] - Remote "bad mods" + "improvements" lists (by hash or Modrinth/CF id) with explanation and alternatives; lenient parsing skips malformed entries.
- `OneLauncher/packages/oneclient_content/src/packages/dependencies.rs` [897 lines] - Packages (dependencies): Caps the transitive walk so a provider serving a cycle can't spin forever. Key items: `MAX_DEPTH`, `VERSION_WINDOW`, `PRERELEASE_TAGS`, `ResolvedDependency`.
- `OneLauncher/packages/oneclient_content/src/packages/dependents.rs` [641 lines] - Packages (dependents): Who in a cluster depends on a package. //!. Key items: `BACKFILL_CONCURRENCY`, `DependencyKey`, `DependentEdges`, `DependentPackage`.
- `OneLauncher/packages/oneclient_content/src/packages/error.rs` [39 lines] - Error types (`PackageError`, `PackageResult`).
- `OneLauncher/packages/oneclient_content/src/packages/fabric_version.rs` [168 lines] - Packages (fabric version): Version ordering as Fabric Loader does it, ported from its `VersionParser`,. Key items: `Semantic`, `friendly`, `is_dot_separated_id`, `is_unsigned_integer`.
- `OneLauncher/packages/oneclient_content/src/packages/file_identity.rs` [55 lines] - Packages (file identity): `FileIdentity`, `from_sha1`, `curseforge_fingerprint`, `MULTIPLIER`, `is_cf_whitespace`.
- `OneLauncher/packages/oneclient_content/src/packages/local_manifest.rs` [1164 lines] - Packages (local manifest): Some older jars put it above the mod list rather than inside it. Key items: `MAX_DESCRIPTION`, `MAX_DESCRIPTION_WINDOW`, `FABRIC`, `QUILT`.
- `OneLauncher/packages/oneclient_content/src/packages/markdown.rs` [458 lines] - Packages (markdown): An iframe the author wrote into a description. Key items: `BREAK`, `BREAK_MARKDOWN`, `BREAK_IN_TABLE`, `normalize_markdown`.
- `OneLauncher/packages/oneclient_content/src/packages/metadata_cache.rs` [265 lines] - Packages (metadata cache): `CachedPackageMeta`, `read_cached_package_meta`, `cached_project_detail`, `get_version_cached`, `cached_version_detail`.
- `OneLauncher/packages/oneclient_content/src/packages/mod.rs` [67 lines] - Packages: module root re-exporting `activity`, `bad_modpacks`, `bad_mods`, `dependencies`, `dependents`.
- `OneLauncher/packages/oneclient_content/src/packages/provider/curseforge.rs` [1018 lines] - Package provider (curseforge): relationType is a bare number a mismap quietly turns required libraries into optional ones. Key items: `CurseForgeProvider`, `CfCategory`, `fetch_categories`, `api_url`.
- `OneLauncher/packages/oneclient_content/src/packages/provider/http.rs` [51 lines] - Package provider (http): `fetch_json`, `fetch_json_with_headers`, `download_url`.
- `OneLauncher/packages/oneclient_content/src/packages/provider/mod.rs` [94 lines] - Package provider (mod): Populates [`ProjectDetail::body`] Costs an extra request on providers that serve descriptions separately so install paths should stay on `get_project`. Key items: `curseforge`, `http`, `modrinth`, `registry`.
- `OneLauncher/packages/oneclient_content/src/packages/provider/modrinth.rs` [955 lines] - Package provider (modrinth): Original upload `url` is Modrinth's re-encoded copy and looks soft when scaled up. Key items: `ModrinthProvider`, `v2`, `v3`, `fetch_json`.
- `OneLauncher/packages/oneclient_content/src/packages/provider/registry.rs` [185 lines] - Package provider (registry): `PackageProviderRegistry`, `register`, `remote_ids`, `remote`, `lookup_versions`.
- `OneLauncher/packages/oneclient_content/src/packages/release_migration.rs` [1083 lines] - Packages (release migration): Re-resolves the selected packages against current links. The caller holds the package mutation guard from this check through application of the plan. Key items: `MIGRATED_CONTENT_TYPES`, `DEPENDENCY_DEPTH`, `SOURCE_CONCURRENCY`, `DEPENDENCY_CONCURRENCY`.
- `OneLauncher/packages/oneclient_content/src/packages/store/download.rs` [198 lines] - Package store (artifact cache) (download): `ensure_artifact_file`, `download_version_file`, `record_release`, `store_release_dependencies`, `download_external`.
- `OneLauncher/packages/oneclient_content/src/packages/store/gc.rs` [285 lines] - Package store (artifact cache) (gc): A download lands in the cache before its row is inserted so an in-flight fetch looks exactly like an orphan. Key items: `RECENT_GRACE`, `GcReport`, `evict_if_unused`, `collect_unused_artifacts`.
- `OneLauncher/packages/oneclient_content/src/packages/store/link.rs` [546 lines] - Package store (artifact cache) (link): What a live add actually did, so a caller can say so instead of promising. Key items: `STAGING_SUFFIX`, `shares_content`, `sharing_cluster_ids`, `sharing_with`.
- `OneLauncher/packages/oneclient_content/src/packages/store/manifest.rs` [197 lines] - Package store (artifact cache) (manifest): The cluster check is what makes deleting out of the shared game directory safe. Key items: `MANIFEST_NAME`, `MODS_MANIFEST_NAME`, `GLOBAL_MANIFEST_NAME`, `MANIFEST_VERSION`.
- `OneLauncher/packages/oneclient_content/src/packages/store/mod.rs` [1050 lines] - Package store (artifact cache) (mod): One bad file in a selection must not sink the rest so failures ride along with the successes instead of replacing them. Key items: `download`, `gc`, `link`, `manifest`.
- `OneLauncher/packages/oneclient_content/src/packages/store/paths.rs` [52 lines] - Package store (artifact cache) (paths): `cache_file_path`, `safe_file_name`, `artifact_absolute_path`, `relative_cache_path`.
- `OneLauncher/packages/oneclient_content/src/packages/store/undo.rs` [655 lines] - Package store (artifact cache) (undo): A manually installed or unsynced jar may declare requirements that have no provider records. Use the jar manifests if they can prove it is unrelated. Key items: `local_mods_may_need`, `LocalDependencyCheck`, `could_need`, `has_unknown_jar`.
- `OneLauncher/packages/oneclient_content/src/packages/types.rs` [392 lines] - Packages (types): Providers rank the raw string so " sodium " and "sodium" score differently. Key items: `DEFAULT_PAGE_SIZE`, `SearchFilters`, `SearchSide`, `modrinth_facets`.
- `OneLauncher/packages/oneclient_content/src/packages/updates.rs` [785 lines] - Browser-installed package update check (6 concurrent); cache only narrowed by successful provider checks so offline isn't "all up to date".
- `OneLauncher/packages/oneclient_content/tests/file_identity.rs` [16 lines] - Integration tests: curseforge fingerprint ignores padding whitespace; curseforge fingerprint differs for content.

### OneLauncher/packages/oneclient_core (117 files) - launcher core: launch, crash diagnosis, bisect, sync, sharing, migration, versions, settings

- `OneLauncher/packages/oneclient_core/.gitignore` - Git ignore for this crate.
- `OneLauncher/packages/oneclient_core/Cargo.toml` - Crate manifest: launcher core: launch, crash diagnosis, bisect, sync, sharing, migration, versions, settings.
- `OneLauncher/packages/oneclient_core/assets/crashes.json` - Bundled snapshot of Polyfrost CrashData (171 fixes; fix types Info/Solution/Recommendations/Disconnect Solution; causes use contains / contains_not / regex).
- `OneLauncher/packages/oneclient_core/examples/auth_msa.rs` [62 lines] - Dev example binary (auth msa).
- `OneLauncher/packages/oneclient_core/examples/bundles_sync.rs` [33 lines] - Dev example binary (bundles sync).
- `OneLauncher/packages/oneclient_core/examples/cluster_manage.rs` [48 lines] - Dev example binary (cluster manage).
- `OneLauncher/packages/oneclient_core/examples/detect_v1.rs` [28 lines] - Dev example binary (detect v1).
- `OneLauncher/packages/oneclient_core/examples/download_game.rs` [54 lines] - Dev example binary (download game).
- `OneLauncher/packages/oneclient_core/examples/import_launcher.rs` [122 lines] - Dev example binary: Detects Prism / MultiMC / Modrinth App installs and imports every instance into a throwaway launcher dir under `target/` //! `cargo run -p oneclient_core --example import_launcher [launcher folder]` (`PRISM_DIR` / `MODRI
- `OneLauncher/packages/oneclient_core/examples/launch_game.rs` [49 lines] - Dev example binary (launch game).
- `OneLauncher/packages/oneclient_core/examples/notifications.rs` [31 lines] - Dev example binary (notifications).
- `OneLauncher/packages/oneclient_core/examples/package_project.rs` [60 lines] - Dev example binary (package project).
- `OneLauncher/packages/oneclient_core/examples/package_search.rs` [57 lines] - Dev example binary (package search).
- `OneLauncher/packages/oneclient_core/src/bisect/imcs.rs` [439 lines] - Search state machine (rounds, stable set, candidate stack, Fail/Good/Unsure answers, Complement and Verification plans) that finds single culprits and multi-mod conflicts.
- `OneLauncher/packages/oneclient_core/src/bisect/meta.rs` [563 lines] - Mod bisect engine part (meta): `Ranges`, `ModMeta`, `library`, `bare`, `forget`.
- `OneLauncher/packages/oneclient_core/src/bisect/mod.rs` [2303 lines] - Mod diagnostics ("bisect") engine: start/answer/undo/skip/continue/reset/finish, roles per mod, dependency-aware, resumes after crashes, report text.
- `OneLauncher/packages/oneclient_core/src/bisect/resolve.rs` [871 lines] - Mod bisect engine part (resolve): `Set`, `IMPLICIT`, `is_implicit`, `Provider`, `Catalog`.
- `OneLauncher/packages/oneclient_core/src/bisect/version.rs` [503 lines] - Mod bisect engine part (version): `WILDCARD`, `Version`, `Semantic`, `parse_with`, `compare`.
- `OneLauncher/packages/oneclient_core/src/changelog.rs` [27 lines] - Fetches changelog.json from the latest GitHub release with ETag cache -> Vec<{version, body}>.
- `OneLauncher/packages/oneclient_core/src/clusters/java_override.rs` [164 lines] - Cluster core op (java override): `apply_bundle_java_override`, `bundle_java_major`, `effective_java_major`.
- `OneLauncher/packages/oneclient_core/src/clusters/loader_update.rs` [100 lines] - Cluster core op (loader update): `loader_update_policy`, `set_loader_update_policy`, `available_loader_update`, `apply_loader_update`, `auto_update_loader`.
- `OneLauncher/packages/oneclient_core/src/clusters/migrate.rs` [634 lines] - Cluster core op (migrate): `apply_remote_migrations`, `apply_rule`, `target_loader_supports`, `target_has_bundles`, `migrate_cluster`.
- `OneLauncher/packages/oneclient_core/src/clusters/mod.rs` [52 lines] - Cluster core op: module root re-exporting `java_override`, `loader_update`, `migrate`, `modpack`, `modpack_import`.
- `OneLauncher/packages/oneclient_core/src/clusters/modpack.rs` [788 lines] - Cluster core op (modpack): `FALLBACK_NAME`, `MODPACK_ICON_EDGE`, `ModpackSource`, `ModpackCluster`, `PreparedModpack`.
- `OneLauncher/packages/oneclient_core/src/clusters/modpack_import.rs` [1061 lines] - Cluster core op (modpack import): `IMPORTED_MODPACKS_FILE`, `ImportedModpack`, `FlaggedPackMod`, `ExistingPack`, `LoaderPlan`.
- `OneLauncher/packages/oneclient_core/src/clusters/prepare.rs` [469 lines] - Cluster core op (prepare): Bytes the game install still needs Falls back to the manifest's full size when the asset index isn't cached which is also when nothing is on disk. Key items: `prepare_cluster_locked`, `prepare_cluster`, `JRE_ESTIMATE_BYTES`, `game_download_bytes`.
- `OneLauncher/packages/oneclient_core/src/clusters/provision.rs` [141 lines] - Cluster core op (provision): `ensure_from_bundles`, `ensure_from_versions`.
- `OneLauncher/packages/oneclient_core/src/clusters/release_migration.rs` [509 lines] - Cluster core op (release migration): `ReleaseMigrationOffer`, `OfferLookup`, `version_order`, `source_rank`, `can_migrate_manually`.
- `OneLauncher/packages/oneclient_core/src/clusters/reset.rs` [332 lines] - Cluster core op (reset): Why reinstalling the content failed, the cluster stays blocked from launching until a later reset finishes. Key items: `KEPT_DIRS`, `GLOBAL_TYPES`, `OVERRIDE_LOCK`, `RESETTING`.
- `OneLauncher/packages/oneclient_core/src/clusters/share.rs` [919 lines] - Cluster core op (share): `MAX_ICON_BYTES`, `SharedCluster`, `summary`, `planned_bundle_content`, `count_content`.
- `OneLauncher/packages/oneclient_core/src/clusters/unlink_legacy.rs` [199 lines] - Cluster core op (unlink legacy): Writes a manifest so later launches can tell adopted content from user files. Key items: `SWEPT_TYPES`, `SWEPT_TYPES_REDIRECTED`, `swept_types`, `SweepReport`.
- `OneLauncher/packages/oneclient_core/src/dev.rs` [346 lines] - Core (dev): `GroupedSessionUi`, `spawn_notification_handler`, `refresh_grouped_parent`, `initialize`, `ephemeral_root`.
- `OneLauncher/packages/oneclient_core/src/disable_warnings.rs` [183 lines] - Core (disable warnings): `MESSAGES_DIR`, `Manifest`, `Entry`, `DisableWarnings`, `body_for`.
- `OneLauncher/packages/oneclient_core/src/error.rs` [285 lines] - Core (error): Not something to report the dialog is already gone by the time it lands. Key items: `LauncherError`, `auth_guidance`, `is_login_cancelled`, `is_cancelled`.
- `OneLauncher/packages/oneclient_core/src/game/analytics.rs` [688 lines] - Playtime analytics: per-day playtime, streaks, server stats, fun "personas" (Night Owl, Marathoner, Veteran...).
- `OneLauncher/packages/oneclient_core/src/game/crashdata.rs` [536 lines] - Rule engine for community crash fixes: bundled + remote (ETag cached) crashes.json, all causes must match, ranks Solution > Recommendations, ignores native module lists, regex-safe.
- `OneLauncher/packages/oneclient_core/src/game/diagnosis.rs` [1667 lines] - Streaming crash diagnosis over game output: marker tables for corrupt jar, OOM, wrong Java, mod-load failure, NoSuchMethod linkage, GL/driver, native crash (+problematic frame), shutdown watchdog; suspected mods; excerpt capture; 96 KiB rolling document.
- `OneLauncher/packages/oneclient_core/src/game/error.rs` [102 lines] - Error types (`GameError`, `wrapper_spawn`).
- `OneLauncher/packages/oneclient_core/src/game/fabric.rs` [196 lines] - Game runtime (fabric): `MODS_FOLDER_PROPERTY`, `MIN_LOADER_VERSION`, `Version`, `parse_version`, `uses_cluster_mods_folder`.
- `OneLauncher/packages/oneclient_core/src/game/folder_packs.rs` [465 lines] - Game runtime (folder packs): `STASH_DIR`, `SHADER_STASH_DIR`, `STASH_DIRS`, `PACK_META`, `FolderPack`.
- `OneLauncher/packages/oneclient_core/src/game/game_options.rs` [169 lines] - Game runtime (game options): The game's own `options.txt` is the source of truth for the settings the launcher exposes, so the game's crash fallback can still rewrite them. Key items: `OPTIONS_NAME`, `GRAPHICS_BACKEND_KEY`, `NOT_ONLY_BOOLEAN`, `read_graphics_backend`.
- `OneLauncher/packages/oneclient_core/src/game/gpu/linux.rs` [283 lines] - GPU detection (linux): `Driver`, `from_name`, `vulkan_icd`, `Card`, `offload_env`.
- `OneLauncher/packages/oneclient_core/src/game/gpu/mod.rs` [76 lines] - GPU detection: module root re-exporting `linux`, `Gpu`, `WINDOWS_PREFERENCES`, `DEFAULT`, `detect`.
- `OneLauncher/packages/oneclient_core/src/game/heal.rs` [206 lines] - Game runtime (heal): `PROBE_LEN`, `MAX_PROBE_BYTES`, `BULK_NAMES`, `NEVER_PROBED`, `SWEPT_DIRS`.
- `OneLauncher/packages/oneclient_core/src/game/launch.rs` [1394 lines] - Launch pipeline: stage/lock checks, prepare, Java pick, args, detached spawn with log file, session pinning, graceful terminate then kill, token censoring.
- `OneLauncher/packages/oneclient_core/src/game/log_replay.rs` [289 lines] - Game runtime (log replay): Minecraft logs a bare local wall-clock time (`[12:29:00]`) no date no offset Absolute timestamps must be rebuilt by anchoring at the session start and walking forward. Key items: `ROLLOVER_SLACK_SECS`, `LEAVE_MARKERS`, `STOP_MARKER`, `parse_log_time`.
- `OneLauncher/packages/oneclient_core/src/game/mod.rs` [67 lines] - Game runtime: module root re-exporting `analytics`, `error`, `fabric`, `folder_packs`, `game_options`.
- `OneLauncher/packages/oneclient_core/src/game/mod_problems.rs` [1789 lines] - Parses Fabric/Forge/NeoForge dependency errors ("X requires Y, which is missing!", wrong version, incompatible) into structured problems with version ranges and advice.
- `OneLauncher/packages/oneclient_core/src/game/natives.rs` [78 lines] - Game runtime (natives): `native_java_ok`, `default_java_arch`, `natives_dir`, `cached_version_name`, `natives_holder`.
- `OneLauncher/packages/oneclient_core/src/game/process.rs` [467 lines] - Game runtime (process): Unix seconds Pids get recycled so this is what pins process identity. Key items: `probe`, `process_start_time`, `is_process_alive`, `kill_process`.
- `OneLauncher/packages/oneclient_core/src/game/reattach.rs` [444 lines] - Game runtime (reattach): Games are spawned detached so sessions can outlive the launcher they are settled on the next start (rows with no `ended_at`). Key items: `LIVENESS_POLL`, `recover_sessions`, `classify`, `close_untraceable`.
- `OneLauncher/packages/oneclient_core/src/game/session.rs` [245 lines] - Session recorder: start/stop rows, server joins parsed from log markers.
- `OneLauncher/packages/oneclient_core/src/game/shared_dir.rs` [4011 lines] - Shared .minecraft directory model (~4k lines): materializes each cluster's mods/packs from the artifact cache via links/copies, stashes hand-dropped files, manifests.
- `OneLauncher/packages/oneclient_core/src/game/tail.rs` [322 lines] - Game runtime (tail): Stops only after one last pass the lines explaining why the game exited are written moments before it does. Key items: `POLL_INTERVAL`, `LogTail`, `stop`, `spawn_log_tail`.
- `OneLauncher/packages/oneclient_core/src/game/thread_dump.rs` [144 lines] - Game runtime (thread dump): `JCMD_TIMEOUT`, `is_java`, `find_java`, `find_java_in`, `jcmd_beside`.
- `OneLauncher/packages/oneclient_core/src/images/mod.rs` [461 lines] - Core (mod): Image urls come from untrusted remote descriptions, so cap what is fetched and decoded. Key items: `DEFAULT_IMAGE_EDGE`, `PREVIEW_IMAGE_EDGE`, `BACKGROUND_IMAGE_EDGE`, `MAX_IMAGE_BYTES`.
- `OneLauncher/packages/oneclient_core/src/java_store.rs` [80 lines] - Core (java store): The adapter lives here rather than in `oneclient_java` so that crate builds without sqlx and can test against `MemoryJavaStore`. Key items: `SqlJavaStore`, `row_to_runtime`, `upsert`, `get_by_path`.
- `OneLauncher/packages/oneclient_core/src/lib.rs` [113 lines] - Core: module root re-exporting `dev`, `bisect`, `changelog`, `clusters`, `disable_warnings`.
- `OneLauncher/packages/oneclient_core/src/logger.rs` [259 lines] - Core (logger): The launcher's own crates given an explicit directive rather than falling back to the base level. Key items: `console`, `APP_TARGETS`, `NOISY_TARGETS`, `UI_TARGETS`.
- `OneLauncher/packages/oneclient_core/src/logger/console.rs` [122 lines] - Core (console): Capture is gated on the broadcast channel's receiver count rather than a flag we maintain so a dropped receiver can never leave capture switched on. Key items: `CAPACITY`, `CHANNEL`, `ConsoleLine`, `ConsoleSubscription`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/archive.rs` [251 lines] - Launcher import (Prism/MultiMC/Modrinth App) (archive): `INSTANCE_CONFIG`, `WORKDIR_PREFIX`, `STALE_AFTER`, `SPACE_MARGIN`, `PACK_CONFIG`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/import.rs` [1564 lines] - Launcher import (Prism/MultiMC/Modrinth App) (import): Content the package store manages; copied through the store rather than as plain files so it shows up (and updates) like anything else installed. Key items: `CONTENT_FOLDERS`, `COPY_EXCLUDE_TOP`, `MODS_SKIP`, `COPY_SKIP_FILES`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/ini.rs` [139 lines] - Launcher import (Prism/MultiMC/Modrinth App) (ini): Reads the INI files MultiMC-family launchers write (`instance.cfg`, `prismlauncher.cfg`) //! Two dialects show up in the wild: the old MultiMC format (bare `key=value` lines, backslash escapes) and the QSettings format n. Key items: `Ini`, `flag`, `number`, `unescape`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/java.rs` [90 lines] - Launcher import (Prism/MultiMC/Modrinth App) (java): Which Java major an instance ran on in its old launcher //! Its JVM arguments were written for that Java; flags from a newer one stop an older JVM from starting at all ("Unrecognized VM option"), so the import needs to k. Key items: `major_from_version`, `major_from_install`, `reads_both_version_schemes`, `finds_the_release_file_from_the_executable_or_the_root`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/mod.rs` [240 lines] - Launcher import (Prism/MultiMC/Modrinth App) (mod): Imports instances from third-party launchers (Prism and its MultiMC relatives, the Modrinth App) //! Unlike the onboarding migration these never map onto OneClient's curated clusters: every imported instance becomes its . Key items: `archive`, `import`, `ini`, `java`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/modrinth_app.rs` [599 lines] - Launcher import (Prism/MultiMC/Modrinth App) (modrinth app): The Modrinth App keeps everything in `app.db` (SQLite) next to a `profiles/` folder holding each instance's game directory //! Two schemas are in circulation: the `profiles` table every release up to mid 2026 used, and t. Key items: `DB_FILE`, `PROFILES_DIR`, `ICON_EXTENSIONS`, `default_root`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/prism.rs` [618 lines] - Launcher import (Prism/MultiMC/Modrinth App) (prism): Prism Launcher and the MultiMC family share one on-disk format: a global `<launcher>.cfg`, an `instances/` folder (relocatable through `InstanceDir`) holding `instance.cfg` + `mmc-pack.json` per instance, and `instgroups. Key items: `ICON_EXTENSIONS`, `config_file`, `default_roots`, `looks_like_root`.
- `OneLauncher/packages/oneclient_core/src/migration/launchers/screen.rs` [534 lines] - Launcher import (Prism/MultiMC/Modrinth App) (screen): `FlaggedImportMod`, `ImportAlternative`, `UnpublishedFile`, `ScreenedInstance`, `UnpublishedCheck`.
- `OneLauncher/packages/oneclient_core/src/migration/mod.rs` [171 lines] - Migration source (mod): Source-local identifier (v1 the cluster row id) Purely informational. Key items: `launchers`, `oneclient_v1`, `vanilla`, `MigrationSource`.
- `OneLauncher/packages/oneclient_core/src/migration/oneclient_v1.rs` [197 lines] - Migration source (oneclient v1): `IMPORT_EXCLUDE_TOP`, `old_root`, `category_from_bundle_name`, `detect`, `detect_inner`.
- `OneLauncher/packages/oneclient_core/src/migration/vanilla.rs` [205 lines] - Migration source (vanilla): `ROOT_INSTANCE_NAME`, `IMPORT_EXCLUDE_TOP`, `old_root`, `detect`, `import_game_dir`.
- `OneLauncher/packages/oneclient_core/src/recovery.rs` [573 lines] - Core (recovery): Files are taken into the artifact cache not indexed in place the cache is the only place content is materialized from so in-place rows break on tidy-up. Key items: `FILE_CONTENT_TYPES`, `RecoveryReport`, `did_recover`, `reconstruct_from_disk`.
- `OneLauncher/packages/oneclient_core/src/relocate.rs` [978 lines] - Core (relocate): `on_copied` is handed the bytes written and the total to write, throttled to one call per [`REPORT_EVERY`] bytes plus a final one when the tree lands. Key items: `IN_PROGRESS_MARKER`, `IN_PROGRESS`, `in_progress`, `InProgress`.
- `OneLauncher/packages/oneclient_core/src/reporting.rs` [92 lines] - Core (reporting): `before_send` hook drops events whose log call set `sentry = false` ```ignore tracing::error!(sentry = false, "handled MSA failure, don't report as a crash"); ```. Key items: `PANIC_FLUSH_TIMEOUT`, `TRACING_FIELDS_CONTEXT`, `ENVIRONMENT`, `drop_opted_out_events`.
- `OneLauncher/packages/oneclient_core/src/settings/data_dir.rs` [332 lines] - Settings core (data dir): Whether `path` sits inside a Windows OneDrive folder, where syncing thousands of small files and locked game files tends to break installs and eat cloud storage. Key items: `FOLDER_NAME`, `LOW_SPACE_BYTES`, `PROBE_NAME`, `OS_CLUTTER`.
- `OneLauncher/packages/oneclient_core/src/settings/launcher.rs` [166 lines] - Settings core (launcher): Windows only: `None` detects whether the GPU needs the frame-style workaround, `Some(true)`/`Some(false)` forces it on or off. Key items: `ViewLayout`, `LaunchBehaviour`, `ALL`, `ViewState`.
- `OneLauncher/packages/oneclient_core/src/settings/mod.rs` [28 lines] - Settings core (mod): Pushed down by the composition layer on every settings change so the HTTP client never reaches back into global settings (and thus into its own owner). Key items: `launcher`, `data_dir`, `store`, `net_config`.
- `OneLauncher/packages/oneclient_core/src/settings/store.rs` [340 lines] - Settings core (store): Any `settings.json` key can be overridden with `ONECLIENT_SETTING_<KEY>`. Key items: `SETTINGS_WRITE`, `load_settings`, `env_overrides`, `ENV_PREFIX`.
- `OneLauncher/packages/oneclient_core/src/sharing/code.rs` [118 lines] - Instance sharing (share codes) (code): `CODE_LENGTH`, `SHARE_LINK_BASE`, `SHARE_LINK_HOSTS`, `APP_LINK_HOST`, `APP_SCHEMES`.
- `OneLauncher/packages/oneclient_core/src/sharing/http.rs` [459 lines] - Instance sharing (share codes) (http): `PUBLIC`, `Remote`, `ApiError`, `ErrorBody`, `Reserved`.
- `OneLauncher/packages/oneclient_core/src/sharing/ledger.rs` [124 lines] - Instance sharing (share codes) (ledger): `PushState`, `LedgerEntry`, `ShareLedger`, `at`, `path`.
- `OneLauncher/packages/oneclient_core/src/sharing/linked.rs` [552 lines] - Instance sharing (share codes) (linked): `MAX_NAMED`, `LinkedShare`, `ShareChanges`, `between`, `is_empty`.
- `OneLauncher/packages/oneclient_core/src/sharing/local.rs` [223 lines] - Instance sharing (share codes) (local): `PAYLOAD_EXTENSION`, `RECORD_EXTENSION`, `MAX_CODE_ATTEMPTS`, `LocalRecord`, `first_revision`.
- `OneLauncher/packages/oneclient_core/src/sharing/mod.rs` [544 lines] - Instance sharing (share codes): module root re-exporting `code`, `http`, `ledger`, `linked`, `local`.
- `OneLauncher/packages/oneclient_core/src/sharing/store.rs` [186 lines] - Instance sharing (share codes) (store): `MAX_SHARE_BYTES`, `MAX_NAME_CHARS`, `SharingError`, `ShareMeta`, `PublishedShare`.
- `OneLauncher/packages/oneclient_core/src/simulate.rs` [358 lines] - Core (simulate): Spread across shards rather than taken from one so the verify pass has to walk the whole tree. Key items: `SimulationReport`, `summary`, `push`, `Damage`.
- `OneLauncher/packages/oneclient_core/src/state.rs` [222 lines] - Core (state): Both fields are refcounted handles so building this per call is cheap. Key items: `LauncherServices`, `LauncherState`, `content`, `mc`.
- `OneLauncher/packages/oneclient_core/src/storage.rs` [618 lines] - Core (storage): Content is materialized from the cache now so anything in a cluster's own folder is an inert leftover from an older launcher space not correctness. Key items: `LEGACY_TYPES`, `STORAGE_SCAN_PROGRESS`, `StorageEntry`, `ReclaimableEntry`.
- `OneLauncher/packages/oneclient_core/src/sync/http.rs` [264 lines] - Cloud sync (http): `PRIVATE`, `MAX_PAGES`, `Page`, `HttpSyncStore`, `account`.
- `OneLauncher/packages/oneclient_core/src/sync/ledger.rs` [260 lines] - Cloud sync (ledger): `SyncStatus`, `SyncEntry`, `PendingPush`, `Tombstone`, `SyncLedger`.
- `OneLauncher/packages/oneclient_core/src/sync/local.rs` [256 lines] - Cloud sync (local): `MAX_ID_ATTEMPTS`, `LOCK`, `LocalSyncStore`, `root`, `account_dir`.
- `OneLauncher/packages/oneclient_core/src/sync/mod.rs` [1040 lines] - Cloud sync: module root re-exporting `http`, `ledger`, `local`, `settings`, `store`.
- `OneLauncher/packages/oneclient_core/src/sync/settings.rs` [64 lines] - Cloud sync (settings): `SyncSettings`, `at`, `load`, `left_out`.
- `OneLauncher/packages/oneclient_core/src/sync/store.rs` [104 lines] - Cloud sync (store): `SyncAccount`, `SyncError`, `SyncRecord`, `SyncUpload`, `SyncStore`.
- `OneLauncher/packages/oneclient_core/src/tos.rs` [116 lines] - Core (tos): `TermsDocument`, `terms_url`, `privacy_url`, `privacy_version`, `privacy_body`.
- `OneLauncher/packages/oneclient_core/src/verify.rs` [676 lines] - Core (verify): Mismatched files also deleted from disk. Key items: `VERIFYING`, `VerifyClaim`, `take`, `is_verifying`.
- `OneLauncher/packages/oneclient_core/src/versions/arts.rs` [249 lines] - Version catalog (arts): `DEFAULT_ART_KEY`, `ArtsManifest`, `VersionArts`, `is_empty`, `gallery`.
- `OneLauncher/packages/oneclient_core/src/versions/manager.rs` [177 lines] - Version catalog (manager): Seeds from the last synced copy on disk so the UI renders stale metadata immediately instead of blocking on a request that usually 304s. Key items: `VersionsManager`, `from_cache`, `cached_arts`, `cached_manifest`.
- `OneLauncher/packages/oneclient_core/src/versions/manifest.rs` [678 lines] - Version catalog (manifest): `None` for the synthetic cluster-level row which has no minor version. Key items: `VersionsManifest`, `RemoteCluster`, `RemoteEntry`, `EntryFlags`.
- `OneLauncher/packages/oneclient_core/src/versions/mod.rs` [14 lines] - Version catalog: module root re-exporting `arts`, `manager`, `manifest`, `prefetch`.
- `OneLauncher/packages/oneclient_core/src/versions/prefetch.rs` [68 lines] - Version catalog (prefetch): `PREFETCH_CONCURRENCY`, `PREFETCH_EDGES`, `prefetch_version_art`.
- `OneLauncher/packages/oneclient_core/tests/bisect.rs` [258 lines] - Integration tests: cluster with mods; finishing puts every mod back the way it was; a problem from an earlier round stays off after finishing.
- `OneLauncher/packages/oneclient_core/tests/bundle_updates.rs` [3908 lines] - Integration tests: BUNDLE, MC_VERSION, PROJECT_ID, VERSION_ID, HASH.
- `OneLauncher/packages/oneclient_core/tests/cloud_sync.rs` [471 lines] - Integration tests: game dir.
- `OneLauncher/packages/oneclient_core/tests/cluster_share.rs` [1098 lines] - Integration tests: an exported instance imports with its content and details; a cached modrinth mod is exported as a link; a jar from the modrinth cache is linked without asking modrinth; a cached jar that changed on disk stays out of the modrinth index.
- `OneLauncher/packages/oneclient_core/tests/clusters.rs` [149 lines] - Integration tests: cluster lifecycle with settings profile; cleared profile fields inherit from global.
- `OneLauncher/packages/oneclient_core/tests/common/mod.rs` [52 lines] - Integration tests: link modrinth cached jar.
- `OneLauncher/packages/oneclient_core/tests/download_verify.rs` [348 lines] - Integration tests: sha1 file matches sha1 bytes; sha1 file handles empty file; serve flaky; download to path never writes an error response to disk.
- `OneLauncher/packages/oneclient_core/tests/instance_archive.rs` [484 lines] - Integration tests: write archive; a prism export zip imports as an instance; instance pack; commands from an instance file are not imported.
- `OneLauncher/packages/oneclient_core/tests/mods_folder_sync.rs` [166 lines] - Integration tests: hand edits to the mods folder reach the database; a mod removed in the launcher stays removed before the first launch; loose packs are listed until the launch import takes them.
- `OneLauncher/packages/oneclient_core/tests/package_updates.rs` [67 lines] - Integration tests: checking one package keeps the other packages updates.
- `OneLauncher/packages/oneclient_core/tests/packs_folder.rs` [527 lines] - Integration tests: packs survive hand edits and dedicated clusters keep their own; a renamed pack already in the cache keeps its name; a dropped copy of a switched off pack is left alone.
- `OneLauncher/packages/oneclient_core/tests/patch.rs` [34 lines] - Integration tests: patch apply to option; patch command empty string clears; patch into db patch.
- `OneLauncher/packages/oneclient_core/tests/providers.rs` [161 lines] - Integration tests: registry get unknown provider errors; modrinth search returns hits; modrinth get project and versions; curseforge search returns hits.
- `OneLauncher/packages/oneclient_core/tests/reinstall.rs` [71 lines] - Integration tests: reinstalling a disabled mod switches it on.
- `OneLauncher/packages/oneclient_core/tests/shared_groups.rs` [275 lines] - Integration tests: each shared folder holds only its own clusters packs.
- `OneLauncher/packages/oneclient_core/tests/sharing.rs` [567 lines] - Integration tests: generated codes parse back; typed codes forgive case dashes and lookalikes; bad codes are refused; links carry the code.

### OneLauncher/packages/oneclient_db (66 files) - SQLite (sqlx) schema, migrations, DAOs, backups

- `OneLauncher/packages/oneclient_db/.env` - sqlx DATABASE_URL for compile-time query checks (.env).
- `OneLauncher/packages/oneclient_db/.env.template` - sqlx DATABASE_URL for compile-time query checks (.env.template).
- `OneLauncher/packages/oneclient_db/.gitignore` - Git ignore for this crate.
- `OneLauncher/packages/oneclient_db/Cargo.toml` - Crate manifest: SQLite (sqlx) schema, migrations, DAOs, backups.
- `OneLauncher/packages/oneclient_db/migrations/20260525104022_initial_migration.sql` - SQLite migration: initial migration.
- `OneLauncher/packages/oneclient_db/migrations/20260715120000_applied_migrations.sql` - SQLite migration: applied migrations.
- `OneLauncher/packages/oneclient_db/migrations/20260716120000_session_process_tracking.sql` - SQLite migration: session process tracking.
- `OneLauncher/packages/oneclient_db/migrations/20260801120000_browser_package_updates.sql` - SQLite migration: browser package updates.
- `OneLauncher/packages/oneclient_db/migrations/20260802120000_java_is_jdk.sql` - SQLite migration: java is jdk.
- `OneLauncher/packages/oneclient_db/migrations/20260803140000_package_dependencies.sql` - SQLite migration: package dependencies.
- `OneLauncher/packages/oneclient_db/migrations/20260806120000_repair_orphaned_bundle_disables.sql` - SQLite migration: repair orphaned bundle disables.
- `OneLauncher/packages/oneclient_db/migrations/20260809120000_java_probe_version.sql` - SQLite migration: java probe version.
- `OneLauncher/packages/oneclient_db/migrations/20260817120000_optional_mod_queue.sql` - SQLite migration: optional mod queue.
- `OneLauncher/packages/oneclient_db/migrations/20260817130000_cluster_artifact_seen_status.sql` - SQLite migration: cluster artifact seen status.
- `OneLauncher/packages/oneclient_db/migrations/20260914120000_repair_duplicate_disable_overrides.sql` - SQLite migration: repair duplicate disable overrides.
- `OneLauncher/packages/oneclient_db/migrations/20260918120000_release_migration_waitlist.sql` - SQLite migration: release migration waitlist.
- `OneLauncher/packages/oneclient_db/migrations/20260918130000_release_migration_waitlist_enabled.sql` - SQLite migration: release migration waitlist enabled.
- `OneLauncher/packages/oneclient_db/migrations/20260921120000_cluster_instances.sql` - SQLite migration: cluster instances.
- `OneLauncher/packages/oneclient_db/migrations/20260930120000_dismissed_provisions.sql` - SQLite migration: dismissed provisions.
- `OneLauncher/packages/oneclient_db/migrations/20261001120000_cluster_bundle_type_opt_outs.sql` - SQLite migration: cluster bundle type opt outs.
- `OneLauncher/packages/oneclient_db/migrations/20261002120000_setting_profile_game_args.sql` - SQLite migration: setting profile game args.
- `OneLauncher/packages/oneclient_db/migrations/20261005120000_cluster_bundle_choices.sql` - SQLite migration: cluster bundle choices.
- `OneLauncher/packages/oneclient_db/migrations/20261009120000_cluster_bisect.sql` - SQLite migration: cluster bisect.
- `OneLauncher/packages/oneclient_db/migrations/20261010120000_cluster_bisect_edges.sql` - SQLite migration: cluster bisect edges.
- `OneLauncher/packages/oneclient_db/migrations/20261011120000_cluster_bisect_suggestions.sql` - SQLite migration: cluster bisect suggestions.
- `OneLauncher/packages/oneclient_db/migrations/20261012120000_cluster_bisect_confirm.sql` - SQLite migration: cluster bisect confirm.
- `OneLauncher/packages/oneclient_db/migrations/20261013120000_setting_profile_graphics_backend.sql` - SQLite migration: setting profile graphics backend.
- `OneLauncher/packages/oneclient_db/migrations/20261024120000_cluster_flags.sql` - SQLite migration: cluster flags.
- `OneLauncher/packages/oneclient_db/migrations/20261026120000_cluster_artifacts_added_at.sql` - SQLite migration: cluster artifacts added at.
- `OneLauncher/packages/oneclient_db/migrations/20261108120000_setting_profile_copy_mod_files.sql` - SQLite migration: setting profile copy mod files.
- `OneLauncher/packages/oneclient_db/migrations/20261112120000_cluster_takes_bundles.sql` - SQLite migration: cluster takes bundles.
- `OneLauncher/packages/oneclient_db/migrations/20261117120000_cluster_bisect_imcs.sql` - SQLite migration: cluster bisect imcs.
- `OneLauncher/packages/oneclient_db/src/backup.rs` [272 lines] - Database (backup): Snapshots taken before a migration. Key items: `KEEP`, `SIDECARS`, `dir`, `stem`.
- `OneLauncher/packages/oneclient_db/src/console.rs` [173 lines] - Database (console): sqlx requires the SQL string to be `'static` interning stops repeated runs of the same text from leaking. Key items: `intern`, `CACHE`, `ConsoleQueryResult`, `run_console_query`.
- `OneLauncher/packages/oneclient_db/src/dao/applied_migration.rs` [44 lines] - DB access (DAO) (applied migration): `is_applied`, `mark_applied`, `forget`, `forget_prefix`.
- `OneLauncher/packages/oneclient_db/src/dao/artifact.rs` [1236 lines] - DB access (DAO) (artifact): `provider_releases` cascades the cached file is the caller's to delete this layer does not touch the disk. Key items: `get_artifact_by_hash`, `insert_artifact`, `delete_artifact_if_unused`, `list_global_artifacts`.
- `OneLauncher/packages/oneclient_db/src/dao/browser_package_update.rs` [247 lines] - DB access (DAO) (browser package update): Re-upserting the same `latest_version_id` keeps `skipped` a different one resets it since it is a new question for the user. Key items: `list_for_cluster`, `list_all`, `upsert`, `set_skipped`.
- `OneLauncher/packages/oneclient_db/src/dao/bundle.rs` [243 lines] - DB access (DAO) (bundle): `upsert_bundle`, `hide_bundles_not_in`, `list_delisted_names_for_version_loader`, `list_visible_for_version_loader`, `get_by_remote_path`.
- `OneLauncher/packages/oneclient_db/src/dao/cluster.rs` [639 lines] - DB access (DAO) (cluster): `get_by_id`, `get_by_folder_name`, `list_all`, `find_by_version_loader`, `dismiss_provision`.
- `OneLauncher/packages/oneclient_db/src/dao/cluster_bisect.rs` [480 lines] - DB access (DAO) (cluster bisect): Recorded before any mod is switched back so an interrupted finish can be completed at the next startup. Key items: `BisectModState`, `get_session`, `list_mods`, `is_active`.
- `OneLauncher/packages/oneclient_db/src/dao/cluster_bundle.rs` [397 lines] - DB access (DAO) (cluster bundle): Opt-in (`enabled`) rows are left alone they say the opposite thing. Key items: `track_bundle_artifact`, `clear_bundle_tracking`, `list_bundle_tracked`, `get_bundle_tracked`.
- `OneLauncher/packages/oneclient_db/src/dao/cluster_flag.rs` [85 lines] - DB access (DAO) (cluster flag): Set from the first destructive step until the content is back, so a reset that failed or was cut short by a crash still keeps the half-emptied cluster from launching. Key items: `ClusterFlag`, `is_set`, `clear`.
- `OneLauncher/packages/oneclient_db/src/dao/cluster_optional_mod.rs` [134 lines] - DB access (DAO) (cluster optional mod): `queue`, `list_pending`, `mark_skipped`, `resolve`, `retain`.
- `OneLauncher/packages/oneclient_db/src/dao/game_session.rs` [301 lines] - DB access (DAO) (game session): For exit times inferred from the game's log rather than observed live. Key items: `insert_session`, `finish_session`, `finish_session_at`, `set_session_process`.
- `OneLauncher/packages/oneclient_db/src/dao/java.rs` [156 lines] - DB access (DAO) (java): `insert`, `get_by_path`, `get_latest_by_major`, `delete_by_path`, `list_all`.
- `OneLauncher/packages/oneclient_db/src/dao/mod.rs` [15 lines] - DB access (DAO): module root re-exporting `applied_migration`, `artifact`, `browser_package_update`, `bundle`, `cluster`.
- `OneLauncher/packages/oneclient_db/src/dao/package_metadata.rs` [64 lines] - DB access (DAO) (package metadata): `get_package_metadata_batch`, `upsert_package_metadata`.
- `OneLauncher/packages/oneclient_db/src/dao/release_migration_waitlist.rs` [89 lines] - DB access (DAO) (release migration waitlist): `upsert`, `list_all`, `delete`, `delete_expired`.
- `OneLauncher/packages/oneclient_db/src/dao/setting_profile.rs` [113 lines] - DB access (DAO) (setting profile): `GLOBAL_PROFILE_NAME`, `is_reserved_global_name`, `list_all`, `get_by_name`, `upsert`.
- `OneLauncher/packages/oneclient_db/src/error.rs` [22 lines] - Error types (`DbError`, `DbResult`).
- `OneLauncher/packages/oneclient_db/src/lib.rs` [12 lines] - Database: module root re-exporting `error`, `migrate`, `pool`, `backup`, `console`.
- `OneLauncher/packages/oneclient_db/src/migrate.rs` [137 lines] - Database (migrate): False on a fresh database, where there is nothing yet worth snapshotting. Key items: `MAX_ATTEMPTS`, `has_pending`, `migrated`, `migrates_a_fresh_database`.
- `OneLauncher/packages/oneclient_db/src/models/artifact.rs` [131 lines] - DB row model (artifact): One entry of a release's declared dependency list. Either id may be empty: the providers pin a project, a version, or both. Key items: `ArtifactRow`, `ProviderReleaseRow`, `SeenStatus`, `ClusterArtifactRow`.
- `OneLauncher/packages/oneclient_db/src/models/browser_package_update.rs` [19 lines] - DB row model (browser package update): `hash` is the artifact currently linked into the cluster so a row can never be attached to a file the cluster no longer has. Key items: `BrowserPackageUpdateRow`.
- `OneLauncher/packages/oneclient_db/src/models/bundle.rs` [33 lines] - DB row model (bundle): `BundleRow`, `NewBundle`.
- `OneLauncher/packages/oneclient_db/src/models/cluster.rs` [100 lines] - DB row model (cluster): `ClusterId`, `ClusterKind`, `is_isolated`, `uses_bundles`, `ClusterRow`.
- `OneLauncher/packages/oneclient_db/src/models/cluster_bisect.rs` [73 lines] - DB row model (cluster bisect): `BisectExit`, `BisectEdgeKind`, `ClusterBisectSessionRow`, `pending_exit`.
- `OneLauncher/packages/oneclient_db/src/models/cluster_bundle.rs` [50 lines] - DB row model (cluster bundle): Opt-in install a file the bundle manifest ships with `enabled: false`. Key items: `OverrideType`, `ClusterBundleOverrideRow`, `BundleTrackedArtifactRow`.
- `OneLauncher/packages/oneclient_db/src/models/cluster_optional_mod.rs` [40 lines] - DB row model (cluster optional mod): `OptionalModStatus`, `ClusterOptionalModRow`, `status`.
- `OneLauncher/packages/oneclient_db/src/models/game_session.rs` [54 lines] - DB row model (game session): `GameSessionId`, `GameSessionRow`, `NewGameSession`, `UnfinishedSession`, `GameSessionServerRow`.
- `OneLauncher/packages/oneclient_db/src/models/java.rs` [13 lines] - DB row model (java): `JavaVersionRow`.
- `OneLauncher/packages/oneclient_db/src/models/mod.rs` [34 lines] - DB row model: module root re-exporting `artifact`, `browser_package_update`, `bundle`, `cluster`, `cluster_bisect`.
- `OneLauncher/packages/oneclient_db/src/models/package_metadata.rs` [12 lines] - DB row model (package metadata): `PackageMetadataRow`.
- `OneLauncher/packages/oneclient_db/src/models/release_migration_waitlist.rs` [14 lines] - DB row model (release migration waitlist): `ReleaseMigrationWaitlistRow`.
- `OneLauncher/packages/oneclient_db/src/models/setting_profile.rs` [21 lines] - DB row model (setting profile): `PackageUpdateMode::as_str` NULL inherits the global setting. Key items: `SettingProfileRow`.
- `OneLauncher/packages/oneclient_db/src/pool.rs` [46 lines] - Database (pool): Bundle updates write from several installs at once and on a slow disk or under antivirus a single write can take seconds; 5s failed real installs. Key items: `DbPool`, `BUSY_TIMEOUT`, `connect`.

### OneLauncher/packages/oneclient_discord (3 files) - Discord Rich Presence

- `OneLauncher/packages/oneclient_discord/Cargo.toml` - Crate manifest: Discord Rich Presence.
- `OneLauncher/packages/oneclient_discord/examples/rpc.rs` [34 lines] - Dev example binary (rpc).
- `OneLauncher/packages/oneclient_discord/src/lib.rs` [259 lines] - Discord Rich Presence worker thread: Idle / Playing {cluster, version}, localized strings, 60 s reconnect backoff.

### OneLauncher/packages/oneclient_events (7 files) - event bus, progress sessions, prompts, notifications (leaf crate)

- `OneLauncher/packages/oneclient_events/Cargo.toml` - Crate manifest: event bus, progress sessions, prompts, notifications (leaf crate).
- `OneLauncher/packages/oneclient_events/src/bus.rs` [327 lines] - Event system (bus): Cheap to clone every clone feeds the same channel Hand clones to subsystems rather than wrapping this in an `Arc`. Key items: `EventBus`, `EventReceiver`, `channel`, `emit`.
- `OneLauncher/packages/oneclient_events/src/error.rs` [13 lines] - Event system (error): A wrong answer rather than a missing one so it must not be read as "dismissed". Key items: `EventResult`, `EventError`.
- `OneLauncher/packages/oneclient_events/src/event.rs` [301 lines] - Event system (event): One channel carries all of it so ordering between a progress update and the notification that follows it is preserved Nothing here names a screen or a surface rendering is entirely the front-end's call. Key items: `Event`, `Notification`.
- `OneLauncher/packages/oneclient_events/src/lib.rs` [26 lines] - Event system (lib): This crate is a leaf It must not learn what a Java vendor a package provider or a cluster is prompts carry caller-defined values through [`Prompt<T>`] and [`TaskCategory`] holds display labels rather than types. Key items: `bus`, `error`, `event`, `progress`.
- `OneLauncher/packages/oneclient_events/src/progress.rs` [547 lines] - Event system (progress): Both handles are RAII dropping the last one ends the session or finishes the child so an early return on an error path cannot leave the UI showing a task that will never complete. Key items: `GroupedProgressEvent`, `TaskPhase`, `TaskCategory`, `is_minecraft`.
- `OneLauncher/packages/oneclient_events/src/prompt.rs` [191 lines] - Event system (prompt): A prompt carries its own [`Choice`] list The wire format is untyped (a choice id plus optional collected input) but [`Prompt<T>`] pairs each choice with a caller-defined value keeping this crate free of any dependency on. Key items: `ChoiceStyle`, `ChoiceInput`, `InputValue`, `Choice`.

### OneLauncher/packages/oneclient_java (25 files) - Java runtime discovery, probing and vendor downloads

- `OneLauncher/packages/oneclient_java/Cargo.toml` - Crate manifest: Java runtime discovery, probing and vendor downloads.
- `OneLauncher/packages/oneclient_java/assets/java/JavaInfo.class` - Precompiled JavaInfo probe (bundled so probing needs no compiler).
- `OneLauncher/packages/oneclient_java/assets/java/JavaInfo.java` [104 lines] - Tiny Java probe program run with each candidate JVM to print version/vendor/arch properties.
- `OneLauncher/packages/oneclient_java/assets/java/README.md` - Explains how/why JavaInfo.class is compiled (old target so any JVM can run it).
- `OneLauncher/packages/oneclient_java/examples/install_provider.rs` [73 lines] - Dev example binary: Downloads and probes one vendor's JDK then records it in an in-memory store
- `OneLauncher/packages/oneclient_java/examples/list_providers.rs` [56 lines] - Dev example binary: Lists the JDK packages each vendor currently publishes
- `OneLauncher/packages/oneclient_java/src/checker.rs` [224 lines] - Java management (checker): A probe that outlives this is treated as a broken install so a stuck executable or wrapper cannot block runtime listing. Key items: `JAVA_INFO_CLASS`, `PROBE_TIMEOUT`, `JavaCheckInfo`, `check_java_runtime`.
- `OneLauncher/packages/oneclient_java/src/data.rs` [80 lines] - Java management (data): Algorithm varies per vendor `None` when vendor metadata omitted or malformed it installs unverified rather than failing. Key items: `JavaRuntime`, `JavaPackage`, `with_checksum`, `PackageArchive`.
- `OneLauncher/packages/oneclient_java/src/error.rs` [120 lines] - Java management (error): Whether this is an expected outcome or the user's environment rather than a launcher bug Callers decide what to do with that (e.g. suppress error reporting). Key items: `JavaResult`, `JavaError`, `is_invalid_installation`, `is_transient`.
- `OneLauncher/packages/oneclient_java/src/install.rs` [448 lines] - Java management (install): The directory this crate extracted for `executable`, or `None` when the runtime sits outside the launcher's java dir which is where a folder the user added themselves points. Key items: `install_package`, `INSTALLS`, `managed_install_root`, `is_launcher_managed`.
- `OneLauncher/packages/oneclient_java/src/lib.rs` [30 lines] - Java management (lib): [`JavaService`] takes a [`JavaStore`] rather than a database handle so this crate has no schema dependency. Key items: `checker`, `data`, `error`, `install`.
- `OneLauncher/packages/oneclient_java/src/locate.rs` [314 lines] - Java management (locate): Best first. Key items: `LocatedJava`, `locate_java`, `best_for_major`, `compare_candidates`.
- `OneLauncher/packages/oneclient_java/src/platform.rs` [622 lines] - Java management (platform): Host detection is shared here but the *naming* stays per-vendor each API spells the same platform differently (e.g. Adoptium `mac`/`alpine-linux`/`x32`). Key items: `HostArch`, `HostOs`, `HostTarget`, `CURRENT`.
- `OneLauncher/packages/oneclient_java/src/resolve.rs` [64 lines] - Java management (resolve): `resolve_java_executable`, `validate_executable`.
- `OneLauncher/packages/oneclient_java/src/service.rs` [964 lines] - Java management (service): Choice ids for the "Java required" prompt front-ends match on these. Key items: `JAVA_CHOICE_DOWNLOAD`, `JAVA_CHOICE_FOLDER`, `JAVA_VENDOR_HINT`, `LEGACY_MACOS_CHOICE_DOWNGRADE`.
- `OneLauncher/packages/oneclient_java/src/store.rs` [89 lines] - Java management (store): A port rather than a concrete database handle so this crate does not depend on the launcher's schema. Key items: `StoreError`, `StoreResult`, `JavaStore`, `upsert`.
- `OneLauncher/packages/oneclient_java/src/vendors/adoptium.rs` [179 lines] - Java vendor provider (adoptium): Always SHA-256 the API has no algorithm field. Key items: `AdoptiumRuntimeProvider`, `AdoptiumAvailableReleases`, `AdoptiumRelease`, `AdoptiumVersionData`.
- `OneLauncher/packages/oneclient_java/src/vendors/corretto.rs` [126 lines] - Java vendor provider (corretto): Corretto publishes no separate musl build so Alpine gets the glibc one. Key items: `CorrettoRuntimeProvider`, `INDEX_URL`, `vendor`, `list_arch_packages`.
- `OneLauncher/packages/oneclient_java/src/vendors/graalvm.rs` [170 lines] - Java vendor provider (graalvm): `GraalVmRuntimeProvider`, `INSTALL_PREFIX`, `GRAALVM_MAJORS`, `MAJOR_LOOKUP_CONCURRENCY`, `vendor`.
- `OneLauncher/packages/oneclient_java/src/vendors/liberica.rs` [151 lines] - Java vendor provider (liberica): Liberica is the one vendor that publishes SHA-1 rather than SHA-256. Key items: `LibericaRuntimeProvider`, `LibericaRelease`, `vendor`, `list_arch_packages`.
- `OneLauncher/packages/oneclient_java/src/vendors/microsoft.rs` [296 lines] - Java vendor provider (microsoft): Microsoft publishes no metadata API at all only static `aka.ms` vanity links so the majors it still builds have to be listed here. Key items: `MicrosoftRuntimeProvider`, `MICROSOFT_MAJORS`, `MICROSOFT_ALPINE_MAJORS`, `MAJOR_LOOKUP_CONCURRENCY`.
- `OneLauncher/packages/oneclient_java/src/vendors/mod.rs` [235 lines] - Java vendor provider (mod): Vendors list builds in arbitrary order, so always show the newest major first. Key items: `adoptium`, `corretto`, `graalvm`, `liberica`.
- `OneLauncher/packages/oneclient_java/src/vendors/mojang.rs` [337 lines] - Java vendor provider (mojang): `MojangRuntimeProvider`, `INDEX_URL`, `FILE_CONCURRENCY`, `INSTALL_PREFIX`, `IndexEntry`.
- `OneLauncher/packages/oneclient_java/src/vendors/zulu.rs` [126 lines] - Java vendor provider (zulu): Only present because `include_fields` asks for it. Key items: `ZuluRuntimeProvider`, `ZuluPackage`, `vendor`, `list_arch_packages`.
- `OneLauncher/packages/oneclient_java/tests/vendor_checksums.rs` [96 lines] - Integration tests: every vendor publishes a usable checksum; liberica publishes sha1 and the rest publish sha256.

### OneLauncher/packages/oneclient_macro (4 files) - proc macros (IconNamed derive for Freya icons)

- `OneLauncher/packages/oneclient_macro/.gitignore` - Git ignore for this crate.
- `OneLauncher/packages/oneclient_macro/Cargo.toml` - Crate manifest: proc macros (IconNamed derive for Freya icons).
- `OneLauncher/packages/oneclient_macro/src/freya.rs` [65 lines] - Macro (freya): `expand_icon_named`, `path`, `to_kebab_case`.
- `OneLauncher/packages/oneclient_macro/src/lib.rs` [13 lines] - Macro: module root re-exporting `freya`, `derive_icon_named`.

### OneLauncher/packages/oneclient_mc (9 files) - Minecraft version metadata, download planner, JVM/game arguments, Mojang profiles

- `OneLauncher/packages/oneclient_mc/Cargo.toml` - Crate manifest: Minecraft version metadata, download planner, JVM/game arguments, Mojang profiles.
- `OneLauncher/packages/oneclient_mc/src/arguments.rs` [1348 lines] - JVM/game argument builder: auto GC (ZGC when Java>=21, 12+ cores, >=8 GB heap and RAM/3; else tuned G1), compact object headers on Java 24+, Xms 512, vector module, custom args respected.
- `OneLauncher/packages/oneclient_mc/src/download.rs` [58 lines] - Minecraft metadata/launch args (download): The progress child is created before the request goes out otherwise small files dominated by header wait never appear in the UI. Key items: `download_to_path`, `fetch_bytes_verified`.
- `OneLauncher/packages/oneclient_mc/src/error.rs` [109 lines] - Minecraft metadata/launch args (error): A Mojang response was well-formed JSON but not what the API documents. Key items: `McResult`, `McError`, `is_transient`, `http_status`.
- `OneLauncher/packages/oneclient_mc/src/install.rs` [2285 lines] - Minecraft metadata/launch args (install): Asset objects are tiny (median ~10 KiB) and latency-bound so throughput scales with how many are in flight not with bandwidth. Key items: `ASSET_DOWNLOAD_CONCURRENCY`, `LIBRARY_DOWNLOAD_CONCURRENCY`, `NativesMode`, `PlannedLibrary`.
- `OneLauncher/packages/oneclient_mc/src/lib.rs` [40 lines] - Minecraft metadata/launch args (lib): No database here this crate works against paths so the download planner is testable on its own. Key items: `McCtx`, `arguments`, `download`, `error`.
- `OneLauncher/packages/oneclient_mc/src/manifest.rs` [489 lines] - Minecraft metadata/launch args (manifest): `MetadataStore`, `MetadataInner`, `get_vanilla_or_fetch`, `get_modded_or_fetch`, `get_vanilla`.
- `OneLauncher/packages/oneclient_mc/src/profile.rs` [645 lines] - Minecraft metadata/launch args (profile): Served without revalidating so cold start doesn't wait on a Mojang round trip before the first avatar paints. Key items: `MojangPlayerProfile`, `PlayerProfileView`, `placeholder`, `SkinVariant`.
- `OneLauncher/packages/oneclient_mc/src/rules.rs` [70 lines] - Minecraft metadata/launch args (rules): `validate_rules`, `validate_rule`, `validate_os_rule`.

### OneLauncher/packages/oneclient_net (10 files) - HTTP client: retries, throttling, ETag cache, ranged downloads, connectivity status

- `OneLauncher/packages/oneclient_net/Cargo.toml` - Crate manifest: HTTP client: retries, throttling, ETag cache, ranged downloads, connectivity status.
- `OneLauncher/packages/oneclient_net/src/cache.rs` [139 lines] - Network layer (cache): Hands the ETag back on [`Fetched::etag`] Use when work downstream of the body can still fail so an interrupted run retries instead of getting 304. Key items: `EtagPolicy`, `Fetched`, `json`, `text`.
- `OneLauncher/packages/oneclient_net/src/config.rs` [193 lines] - Network layer (config): Never has a trailing slash. Key items: `NetConfig`, `with_overrides`, `modrinth_headers`, `allows_host`.
- `OneLauncher/packages/oneclient_net/src/download.rs` [1088 lines] - Network layer (download): [`RequestClient::send`] only retries failures before the response headers land this covers failures mid-body which would otherwise silently leave an install incomplete. Key items: `MAX_DOWNLOAD_ATTEMPTS`, `DOWNLOAD_TIMEOUT`, `SINGLE_STREAM_TIMEOUT`, `RANGED_MIN_SIZE`.
- `OneLauncher/packages/oneclient_net/src/error.rs` [252 lines] - Network layer (error): `reqwest::Error`'s own `Display` stops at "error sending request for url" the fact that names the failure lives further down the `source()` chain. Key items: `error_chain`, `RequestError`, `NetworkFailure`, `user_message`.
- `OneLauncher/packages/oneclient_net/src/lib.rs` [18 lines] - Network layer: module root re-exporting `cache`, `config`, `download`, `error`, `request`.
- `OneLauncher/packages/oneclient_net/src/request.rs` [49 lines] - Network layer (request): `HttpRequest`, `RequestOptions`, `use_semaphore`, `with_retries`, `own_connection`.
- `OneLauncher/packages/oneclient_net/src/response.rs` [157 lines] - Network layer (response): Pins the standalone notification id so a retried request keeps updating one notification instead of opening a fresh UI entry per attempt. Key items: `PROGRESS_INTERVAL`, `ResponseOptions`, `ResponseNotifyOptions`, `grouped`.
- `OneLauncher/packages/oneclient_net/src/service.rs` [377 lines] - Network layer (service): Shared across every clone so a settings save is visible to in-flight handles `ArcSwap` rather than a lock which would serialise requests. Key items: `MAX_THROTTLE_RETRIES`, `MAX_INFLIGHT_REQUESTS`, `retry_after`, `backoff_delay`.
- `OneLauncher/packages/oneclient_net/src/status.rs` [160 lines] - Network layer (status): While set probe results are never published so the forced status survives a recheck. Key items: `CONNECTIVITY_URL`, `MC_AUTH_URL`, `POLYFROST_STATUS_URL`, `PROBE_TIMEOUT`.

### OneLauncher/packages/oneclient_polyplus (10 files) - Poly+ backend: cosmetics API, websocket session, chat/party, colors, instance sync

- `OneLauncher/packages/oneclient_polyplus/Cargo.toml` - Crate manifest: Poly+ backend: cosmetics API, websocket session, chat/party, colors, instance sync.
- `OneLauncher/packages/oneclient_polyplus/src/api.rs` [1150 lines] - Poly+ backend client (api): The colorway or nameplate variant this picks from a shared bundle. Key items: `TOKEN_LIFETIME`, `DOWNLOAD_TIMEOUT`, `CLIENT`, `CachedTokens`.
- `OneLauncher/packages/oneclient_polyplus/src/colors.rs` [215 lines] - Poly+ backend client (colors): Custom cosmetic colors. The backend only offers them over the websocket, so requests go through the live session: a second connection would show the player as online. Key items: `REPLY_TIMEOUT`, `QUEUE`, `Palette`, `AURA_SLOT`.
- `OneLauncher/packages/oneclient_polyplus/src/instances.rs` [200 lines] - Poly+ backend client (instances): `TRANSFER_TIMEOUT`, `COMMIT_TIMEOUT`, `COMMIT_ATTEMPTS`, `MAX_RETRY_WAIT`, `INSTANCES_PATH`.
- `OneLauncher/packages/oneclient_polyplus/src/lib.rs` [296 lines] - Poly+ backend client: module root re-exporting `api`, `colors`, `instances`, `models`, `packets`.
- `OneLauncher/packages/oneclient_polyplus/src/models.rs` [262 lines] - Poly+ backend client (models): `MAX_MESSAGE_LENGTH`, `MAX_PAGE_SIZE`, `MAX_RESOLVE_BATCH`, `MAX_CURSOR_PAGE_SIZE`, `GroupKind`.
- `OneLauncher/packages/oneclient_polyplus/src/packets.rs` [151 lines] - Poly+ backend client (packets): `ClientboundPacket`, `ServerboundPacket`, `subscribing_matches_the_server_shape`, `parses_a_group_message`, `cosmetic_packets_do_not_break_the_stream`.
- `OneLauncher/packages/oneclient_polyplus/src/party.rs` [357 lines] - Poly+ backend client (party): `MAX_PARTY_SIZE`, `EVENTS`, `Party`, `PartySettings`, `InvitePolicy`.
- `OneLauncher/packages/oneclient_polyplus/src/rest.rs` [357 lines] - Poly+ backend client (rest): One page of conversations, most recently active first; pass the returned cursor back for the next page. Key items: `groups_page`, `open_direct_message`, `create_group`, `rename_group`.
- `OneLauncher/packages/oneclient_polyplus/src/session.rs` [899 lines] - Poly+ backend client (session): `MOJANG_JOIN_URL`, `PING_INTERVAL`, `RECONNECT_DELAY`, `MAX_RECONNECT_DELAY`, `MAX_PLAYERS_PER_PACKET`.

### OneLauncher/packages/polyio (9 files) - async file IO, zip archives, hashing helpers

- `OneLauncher/packages/polyio/.gitignore` - Git ignore for this crate.
- `OneLauncher/packages/polyio/Cargo.toml` - Crate manifest: async file IO, zip archives, hashing helpers.
- `OneLauncher/packages/polyio/src/archive.rs` [630 lines] - IO helper (archive): Inflating an archive is CPU work sitting between short async writes, and installs are driven from freya's UI-thread executor, so a large extraction run inline stalls rendering for as long as it takes. Key items: `FileZipReader`, `open_zip`, `open_zip_file`, `entry_name`.
- `OneLauncher/packages/polyio/src/error.rs` [43 lines] - Error types (`PolyIOResult`, `IOError`).
- `OneLauncher/packages/polyio/src/file.rs` [1315 lines] - IO helper (file): HTTP chunks already arrive at ~16 KiB. Key items: `MIN_WRITE_BUFFER`, `MAX_WRITE_BUFFER`, `DEFAULT_WRITE_BUFFER`, `write_buffer_size`.
- `OneLauncher/packages/polyio/src/hash.rs` [295 lines] - IO helper (hash): Upper bound only smaller files get a buffer sized to fit. Key items: `MAX_HASH_BUFFER`, `Sha1Stream`, `update`, `finish`.
- `OneLauncher/packages/polyio/src/lib.rs` [16 lines] - IO helper: module root re-exporting `archive`, `error`, `file`, `hash`, `system`.
- `OneLauncher/packages/polyio/src/system.rs` [18 lines] - IO helper (system): Like [`std::fs::canonicalize`] but on Windows emits the most compatible path form instead of UNC. Key items: `env_path`, `canonicalize`.
- `OneLauncher/packages/polyio/src/testing.rs` [45 lines] - IO helper (testing): A uniquely-named directory under the system temp dir removed when dropped. Key items: `ScratchDir`, `COUNTER`, `path`, `join`.

### plusrenderer (root, java, scripts) (32 files)

- `plusrenderer/.editorconfig` - Editor config.
- `plusrenderer/.gitattributes` - Git attributes.
- `plusrenderer/.github/workflows/ci.yml` - CI: Rust tests, wasm build, Java tests.
- `plusrenderer/.github/workflows/release.yml` - Release CI: attaches jar, npm tarball, wasm, native libs per platform; publishes jar to Reposilite.
- `plusrenderer/.gitignore` - Git ignore.
- `plusrenderer/Cargo.lock` - Dependency lock.
- `plusrenderer/Cargo.toml` - Workspace manifest: crates core, ffi, skia.
- `plusrenderer/LICENSE` - GPL-3.0 license.
- `plusrenderer/README.md` - plusrenderer readme: universal renderer for players, cosmetics, emotes; Rust core reads Bedrock geo/animation + MoLang, emits back-to-front buffers; hosts: WebGL2, JNI/JNA, Skia.
- `plusrenderer/java/build.gradle.kts` - Gradle build for the Java 8+ JNI wrapper jar.
- `plusrenderer/java/gradle.properties` - Gradle properties (version, group).
- `plusrenderer/java/gradle/wrapper/gradle-wrapper.jar` - Gradle wrapper jar.
- `plusrenderer/java/gradle/wrapper/gradle-wrapper.properties` - Gradle wrapper version pin.
- `plusrenderer/java/gradlew` - Gradle wrapper script (Unix).
- `plusrenderer/java/gradlew.bat` - Gradle wrapper script (Windows).
- `plusrenderer/java/settings.gradle.kts` - Gradle settings.
- `plusrenderer/java/src/main/java/org/polyfrost/plusrenderer/CosmeticAsset.java` [203 lines] - Java view of a validated cosmetic asset (status/issues/cost).
- `plusrenderer/java/src/main/java/org/polyfrost/plusrenderer/MolangEnv.java` [70 lines] - Shared MoLang environment (variables/queries) for Java hosts.
- `plusrenderer/java/src/main/java/org/polyfrost/plusrenderer/MolangRuntime.java` [62 lines] - Compiles and evaluates MoLang expressions from Java.
- `plusrenderer/java/src/main/java/org/polyfrost/plusrenderer/NameplateAsset.java` [156 lines] - Java view of a nameplate asset.
- `plusrenderer/java/src/main/java/org/polyfrost/plusrenderer/Nameplates.java` [343 lines] - Nameplate rasterizer/animator API for Java hosts.
- `plusrenderer/java/src/main/java/org/polyfrost/plusrenderer/Renderer.java` [701 lines] - JNI scene API: loadPlayer/Cosmetic/Cape/Elytra/Animation/Controllers, play/stop emotes, setGamePart (feed vanilla part poses), setQuery, pose(seconds), buildMesh(space) -> positions/uvs; extracts natives to a configurable dir (antivirus distrusts temp DLLs).
- `plusrenderer/java/src/test/java/org/polyfrost/plusrenderer/AllocationTest.java` [145 lines] - Tests that the JNI path doesn't allocate per frame.
- `plusrenderer/java/src/test/java/org/polyfrost/plusrenderer/CosmeticAssetTest.java` [176 lines] - Tests cosmetic validation via JNI.
- `plusrenderer/java/src/test/java/org/polyfrost/plusrenderer/MolangTest.java` [134 lines] - Tests MoLang via JNI.
- `plusrenderer/java/src/test/java/org/polyfrost/plusrenderer/NameplatesTest.java` [255 lines] - Tests nameplates via JNI.
- `plusrenderer/java/src/test/java/org/polyfrost/plusrenderer/RendererTest.java` [175 lines] - Tests the Renderer scene via JNI (load, pose, mesh).
- `plusrenderer/package.json` - Root npm scripts (dev, build, preview, wasm, test).
- `plusrenderer/pnpm-lock.yaml` - pnpm lockfile for the JS demo/renderer packages.
- `plusrenderer/pnpm-workspace.yaml` - pnpm workspace definition.
- `plusrenderer/scripts/build-native.sh` - Builds the ffi native library for Rust targets into a resources dir (for the jar).
- `plusrenderer/scripts/build-wasm.sh` - Builds the wasm package (pinned cargo +1.97).

### plusrenderer/crates/core (170 files)

- `plusrenderer/crates/core/Cargo.toml` - Crate manifest: core.
- `plusrenderer/crates/core/assets/cape.geo.json` - Vanilla cape geometry (6 degree lean).
- `plusrenderer/crates/core/assets/elytra.geo.json` - Vanilla elytra geometry.
- `plusrenderer/crates/core/assets/player.geo.json` - Vanilla player as Bedrock geometry (13 bones, outer layer = inflated cubes).
- `plusrenderer/crates/core/examples/bench.rs` [48 lines] - Dev example binary: Per-frame cost of the player with the demo emote and a hat: `cargo run --release --example bench`.
- `plusrenderer/crates/core/examples/dump_svg.rs` [72 lines] - Dev example binary: Renders the core to SVG as flat triangles in draw order: `cargo run --example dump_svg -- slim > out.svg`. Top row: four yaws at rest.
- `plusrenderer/crates/core/src/animation.rs` [1354 lines] - Renderer core (animation): Bedrock `.animation.json`: keyframes, interpolation and blending into a `Pose`. `relative_to` is ignored, not rejected. Key items: `Loop`, `Lerp`, `Handles`.
- `plusrenderer/crates/core/src/asset.rs` [1810 lines] - Renderer core (asset): `MANIFEST_KEYS`, `EMOTE_KEYS`, `MODELS_DIR`, `GEOMETRY_EXT`, `ANIMATIONS_DIR`.
- `plusrenderer/crates/core/src/attach.rs` [508 lines] - Renderer core (attach): `RigKind`, `ALL`, `index`, `from_index`, `is_vehicle`.
- `plusrenderer/crates/core/src/bedrock.rs` [629 lines] - Renderer core (bedrock): Bedrock `.geo.json` (1.12+ and legacy 1.8.0) -> [`Model`], with box UV and `mirror` resolved. File space becomes IR space here: Z is negated (see `to_ir`), so the front lands on +Z. Key items: `Fault`, `FaultKind`, `Parsed`, `report_faults`.
- `plusrenderer/crates/core/src/build.rs` [653 lines] - Posed geometry -> lit 2D screen buffers sorted back-to-front (no depth buffer; translucent outer layer), orbit camera, vanilla light curve.
- `plusrenderer/crates/core/src/bundle.rs` [143 lines] - Renderer core (bundle): Picks which files of an uploaded bundle mean what, by name, as PolyPlus `DiskAssetReader` does. Key items: `Parts`, `parts`, `is_controller_file`, `controllers`.
- `plusrenderer/crates/core/src/container.rs` [1123 lines] - Renderer core (container): `zipread`, `FORMAT`, `CAPABILITIES`, `ENGINE_CAPABILITIES`, `MANIFEST`.
- `plusrenderer/crates/core/src/container/zipread.rs` [226 lines] - Cosmetic container (zip) (zipread): `LOCAL_SIGNATURE`, `CENTRAL_SIGNATURE`, `END_SIGNATURE`, `ZIP64_LOCATOR_SIGNATURE`, `LOCAL_LEN`.
- `plusrenderer/crates/core/src/controller.rs` [3358 lines] - Renderer core (controller): `MAX_STATES`, `MAX_CONTROLLERS`, `MAX_TRANSITIONS_PER_FRAME`, `SLOTS_PER_CONTROLLER`, `CATCH_UP_SECONDS`.
- `plusrenderer/crates/core/src/cosmetic.rs` [536 lines] - Renderer core (cosmetic): Prepares a parsed geometry as a cosmetic, as PolyPlus `AttachedCosmeticParser` does: `attach` reparents attachment roots onto the slot's player bone. `prepare` adds texture and glow. Key items: `prepare`, `auto_mirror`, `glow_level`, `frame_count`.
- `plusrenderer/crates/core/src/cost.rs` [742 lines] - Renderer core (cost): `ROUNDING_SLACK`, `Geometry`, `Texture`, `Record`, `Expression`.
- `plusrenderer/crates/core/src/effects/events.rs` [2138 lines] - Cosmetic effects (events): `FIRST_FRAME_SECONDS`, `HELD_BY_REACTION`, `REACTION_BITS`, `REBUILD_STEPS_PER_LAP`, `RUN_SLACK`.
- `plusrenderer/crates/core/src/effects/format.rs` [2034 lines] - Cosmetic effects (format): `MANIFEST_KEYS`, `MOMENTS`, `VANILLA_SOUNDS`, `VANILLA_PARTICLES`, `ROOT_KEYS`.
- `plusrenderer/crates/core/src/effects/geometry.rs` [666 lines] - Cosmetic effects (geometry): `PIXELS_PER_BLOCK`, `BLEND_ALPHA`, `BLEND_ADDITIVE`, `UP`, `TINY`.
- `plusrenderer/crates/core/src/effects/mod.rs` [584 lines] - Cosmetic effects: module root re-exporting `events`, `format`, `geometry`, `moments`, `particles`.
- `plusrenderer/crates/core/src/effects/moments.rs` [850 lines] - Cosmetic effects (moments): `OGG_HEADER`, `OGG_CONTINUED`, `OGG_FIRST`, `OGG_LAST`, `OGG_NO_GRANULE`.
- `plusrenderer/crates/core/src/effects/particles.rs` [874 lines] - Cosmetic effects (particles): `VAR_NAMES`, `VAR_COUNT`, `PARTICLE_AGE`, `PARTICLE_LIFETIME`, `PARTICLE_RANDOM`.
- `plusrenderer/crates/core/src/effects/ring.rs` [611 lines] - Cosmetic effects (ring): `RING_STEP_SECONDS`, `RING_SPAN_SECONDS`, `NO_TURN`, `STEP_SLACK`, `JUMP_SPEED`.
- `plusrenderer/crates/core/src/effects/trail.rs` [285 lines] - Cosmetic effects (trail): `MAX_POINTS`, `MAX_WINDOWS`, `SAME_TIME`, `SAME_PLACE`, `TrailPoint`.
- `plusrenderer/crates/core/src/export/elements.rs` [443 lines] - Model export (elements): `Mat3`, `Turn`, `FLIP`, `EXACT`, `BOUNDS_SLACK`.
- `plusrenderer/crates/core/src/export/mod.rs` [456 lines] - Model export: module root re-exporting `elements`, `report`, `MODEL_MIN`, `MODEL_MAX`, `MODEL_SPAN`.
- `plusrenderer/crates/core/src/export/report.rs` [74 lines] - Model export (report): `LossKind`, `Severity`, `Loss`, `ConversionReport`, `push`.
- `plusrenderer/crates/core/src/export/tests.rs` [171 lines] - Model export (tests): `uv`, `every_face`, `cube`, `bone`, `item`.
- `plusrenderer/crates/core/src/ir.rs` [211 lines] - Renderer core (ir): Backend-agnostic model IR. Box UV and `mirror` are resolved at parse time. Key items: `Face`, `ALL`, `from_name`, `FaceUv`.
- `plusrenderer/crates/core/src/issues.rs` [889 lines] - Renderer core (issues): `Mode`, `Level`, `IssueCode`, `ALL`, `ENGINE`.
- `plusrenderer/crates/core/src/java.rs` [136 lines] - Renderer core (java): Java Edition model space: game parts in, emote deltas out (as PolyPlus `ModelPoseApplicator`). Key items: `MODEL`, `Part`, `FLIP`, `part_transform`.
- `plusrenderer/crates/core/src/lib.rs` [45 lines] - Renderer core (lib): Minecraft player, cosmetic and emote renderer core, independent of any graphics API. Hosts drive a `Scene` and draw the ordered vertex buffers it returns. Key items: `animation`, `asset`, `attach`, `bedrock`.
- `plusrenderer/crates/core/src/limits.rs` [515 lines] - Hard caps: texture 1024, 2000 quads per wearer, bones, springs, particles, MoLang AST/steps, CPU units; LOD (full detail <24 blocks / nearest 32 wearers, minimal >64 blocks at 10 Hz); photosensitive flash limits (3/s).
- `plusrenderer/crates/core/src/math.rs` [119 lines] - Renderer core (math): 3x4 row-major affine transforms. Key items: `Affine`, `IDENTITY`, `translation`, `scale`.
- `plusrenderer/crates/core/src/mesh.rs` [246 lines] - Renderer core (mesh): Posed 3D quads, for hosts with their own camera, lighting and depth buffer (the game). Key items: `MeshRun`, `Mesh`, `build`, `Skin`.
- `plusrenderer/crates/core/src/molang.rs` [2928 lines] - MoLang compiler/evaluator: compiled once, names interned to slots, zero-allocation per frame; loops rejected; step budgets.
- `plusrenderer/crates/core/src/nameplate/abi.rs` [307 lines] - Nameplate (abi): `TAG_INTS`, `TAG_ASSET`, `TAG_VARIANT`, `TAG_FLAGS`, `TAG_DETAIL`.
- `plusrenderer/crates/core/src/nameplate/anim/channels.rs` [474 lines] - Nameplate animation (channels): `Sampler`, `shown`, `rank`, `beats`, `winner`.
- `plusrenderer/crates/core/src/nameplate/anim/clock.rs` [70 lines] - Nameplate animation (clock): `FRAME_LIMIT`, `millis`, `absolute_frame`, `wrap_period`, `engine_frame`.
- `plusrenderer/crates/core/src/nameplate/anim/mod.rs` [358 lines] - Nameplate animation: module root re-exporting `channels`, `clock`, `particles`, `path`, `repeat`.
- `plusrenderer/crates/core/src/nameplate/anim/particles.rs` [638 lines] - Nameplate animation (particles): `MOTION_UNIT`, `SALT_TIME`, `SALT_LIFE`, `SALT_X`, `SALT_Y`.
- `plusrenderer/crates/core/src/nameplate/anim/path.rs` [535 lines] - Nameplate animation (path): `UNIT`, `PathPose`, `Progress`, `Leg`, `Timing`.
- `plusrenderer/crates/core/src/nameplate/anim/repeat.rs` [141 lines] - Nameplate animation (repeat): `edge_length`, `edge_point`, `copies`, `copies_along`, `positions`.
- `plusrenderer/crates/core/src/nameplate/anim/schedule.rs` [89 lines] - Nameplate animation (schedule): `ScheduledEvent`, `PICK_BITS`, `PICK_MASK`, `scaled`, `roll`.
- `plusrenderer/crates/core/src/nameplate/anim/speed.rs` [562 lines] - Nameplate animation (speed): `EPISODE_FLOATS`, `Episode`, `running`, `ended`, `steps`.
- `plusrenderer/crates/core/src/nameplate/anim/tracks.rs` [131 lines] - Nameplate animation (tracks): `Channel`, `clamp`, `convert`, `snap`, `key_at`.
- `plusrenderer/crates/core/src/nameplate/anim/triggers.rs` [684 lines] - Nameplate animation (triggers): `UNSEEN_SLACK`, `Edges`, `edge`, `has_speed`, `speed_count`.
- `plusrenderer/crates/core/src/nameplate/anim/walker.rs` [175 lines] - Nameplate animation (walker): `Lag`, `Heading`, `lag`, `heading`, `frames`.
- `plusrenderer/crates/core/src/nameplate/cache.rs` [173 lines] - Nameplate (cache): `DEFAULT_CACHE_BYTES`, `ImageCache`, `budget`, `bytes`, `len`.
- `plusrenderer/crates/core/src/nameplate/color.rs` [187 lines] - Nameplate (color): `BACKDROP_GRAY`, `SRGB_KNEE`, `SRGB_SLOPE`, `GAMUT_EPSILON`, `GAMUT_STEPS`.
- `plusrenderer/crates/core/src/nameplate/constants.rs` [750 lines] - Nameplate (constants): `CONSTANTS`, `constants`, `SettingKind`, `Setting`, `CostBy`.
- `plusrenderer/crates/core/src/nameplate/flag.rs` [257 lines] - Nameplate (flag): `CIRCLE_MIN_ROWS`, `fit`, `fit_symmetric`, `weights`, `band_rows`.
- `plusrenderer/crates/core/src/nameplate/format/anim.rs` [961 lines] - Nameplate file format (anim): `ANIMATION_KEYS`, `SCHEDULE_KEYS`, `TRIGGER_KEYS`, `CYCLE_KEYS`, `DEFAULT_APPEAR_SECONDS`.
- `plusrenderer/crates/core/src/nameplate/format/layers.rs` [1969 lines] - Nameplate file format (layers): `UNIT`, `MAX_WIDTH`, `MAX_SPACING`, `BODY_KEYS`, `SPRITE_LAYER_KEYS`.
- `plusrenderer/crates/core/src/nameplate/format/mod.rs` [1301 lines] - Nameplate file format: module root re-exporting `anim`, `layers`, `palette`, `read`, `style`.
- `plusrenderer/crates/core/src/nameplate/format/palette.rs` [467 lines] - Nameplate file format (palette): `PALETTE_KEYS`, `SLOT_KEYS`, `FLAGS_KEYS`, `FLAG_KEYS`, `BAND_KEYS`.
- `plusrenderer/crates/core/src/nameplate/format/read.rs` [91 lines] - Nameplate file format (read): `Loc`, `key`, `index`, `path`, `error`.
- `plusrenderer/crates/core/src/nameplate/format/style.rs` [538 lines] - Nameplate file format (style): `TEXT_KEYS`, `BADGE_KEYS`, `PLACEMENT_KEYS`, `OWNED_OUTPUTS`, `Fields`.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/layers/plate.json` - Test fixture for the nameplate format: sample "atlas_plate", file layers/plate.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/layers/rim.json` - Test fixture for the nameplate format: sample "atlas_plate", file layers/rim.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/layers/sheen.json` - Test fixture for the nameplate format: sample "atlas_plate", file layers/sheen.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/manifest.json` - Test fixture for the nameplate format: sample "atlas_plate", file manifest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/materials/planks.json` - Test fixture for the nameplate format: sample "atlas_plate", file materials/planks.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/materials/rim.json` - Test fixture for the nameplate format: sample "atlas_plate", file materials/rim.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/materials/sheen.json` - Test fixture for the nameplate format: sample "atlas_plate", file materials/sheen.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/atlas_plate/palettes.json` - Test fixture for the nameplate format: sample "atlas_plate", file palettes.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/dome_plate/layers/inner_dome.json` - Test fixture for the nameplate format: sample "dome_plate", file layers/inner_dome.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/dome_plate/layers/outer_dome.json` - Test fixture for the nameplate format: sample "dome_plate", file layers/outer_dome.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/dome_plate/layers/outer_plate.json` - Test fixture for the nameplate format: sample "dome_plate", file layers/outer_plate.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/dome_plate/manifest.json` - Test fixture for the nameplate format: sample "dome_plate", file manifest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/dome_plate/palettes.json` - Test fixture for the nameplate format: sample "dome_plate", file palettes.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/layers/crest.json` - Test fixture for the nameplate format: sample "material_plate", file layers/crest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/layers/halo.json` - Test fixture for the nameplate format: sample "material_plate", file layers/halo.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/layers/plate.json` - Test fixture for the nameplate format: sample "material_plate", file layers/plate.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/manifest.json` - Test fixture for the nameplate format: sample "material_plate", file manifest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/materials/crest.json` - Test fixture for the nameplate format: sample "material_plate", file materials/crest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/materials/halo.json` - Test fixture for the nameplate format: sample "material_plate", file materials/halo.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/materials/tide.json` - Test fixture for the nameplate format: sample "material_plate", file materials/tide.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/palettes.json` - Test fixture for the nameplate format: sample "material_plate", file palettes.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/material_plate/textures/crest.png` - Test fixture for the nameplate format: sample "material_plate", file textures/crest.png.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/layers/body.json` - Test fixture for the nameplate format: sample "reaction_plate", file layers/body.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/layers/embers.json` - Test fixture for the nameplate format: sample "reaction_plate", file layers/embers.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/layers/gem.json` - Test fixture for the nameplate format: sample "reaction_plate", file layers/gem.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/layers/runner.json` - Test fixture for the nameplate format: sample "reaction_plate", file layers/runner.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/layers/spark.json` - Test fixture for the nameplate format: sample "reaction_plate", file layers/spark.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/manifest.json` - Test fixture for the nameplate format: sample "reaction_plate", file manifest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/palettes.json` - Test fixture for the nameplate format: sample "reaction_plate", file palettes.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/sprites/ember.json` - Test fixture for the nameplate format: sample "reaction_plate", file sprites/ember.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/sprites/gem.json` - Test fixture for the nameplate format: sample "reaction_plate", file sprites/gem.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/sprites/runner.json` - Test fixture for the nameplate format: sample "reaction_plate", file sprites/runner.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/reaction_plate/sprites/spark.json` - Test fixture for the nameplate format: sample "reaction_plate", file sprites/spark.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/layers/body.json` - Test fixture for the nameplate format: sample "sample_plate", file layers/body.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/layers/eye.json` - Test fixture for the nameplate format: sample "sample_plate", file layers/eye.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/layers/fan.json` - Test fixture for the nameplate format: sample "sample_plate", file layers/fan.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/layers/lamp.json` - Test fixture for the nameplate format: sample "sample_plate", file layers/lamp.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/layers/tail.json` - Test fixture for the nameplate format: sample "sample_plate", file layers/tail.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/manifest.json` - Test fixture for the nameplate format: sample "sample_plate", file manifest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/palettes.json` - Test fixture for the nameplate format: sample "sample_plate", file palettes.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/sprites/blades.json` - Test fixture for the nameplate format: sample "sample_plate", file sprites/blades.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/sprites/glow.json` - Test fixture for the nameplate format: sample "sample_plate", file sprites/glow.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/sprites/lid.json` - Test fixture for the nameplate format: sample "sample_plate", file sprites/lid.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/sample_plate/sprites/wisp.json` - Test fixture for the nameplate format: sample "sample_plate", file sprites/wisp.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/test_plate/layers/body.json` - Test fixture for the nameplate format: sample "test_plate", file layers/body.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/test_plate/layers/gem.json` - Test fixture for the nameplate format: sample "test_plate", file layers/gem.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/test_plate/layers/spark.json` - Test fixture for the nameplate format: sample "test_plate", file layers/spark.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/test_plate/manifest.json` - Test fixture for the nameplate format: sample "test_plate", file manifest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/test_plate/palettes.json` - Test fixture for the nameplate format: sample "test_plate", file palettes.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/test_plate/sprites/gem.json` - Test fixture for the nameplate format: sample "test_plate", file sprites/gem.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/test_plate/sprites/spark.json` - Test fixture for the nameplate format: sample "test_plate", file sprites/spark.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/wardrobe_plate/layers/body.json` - Test fixture for the nameplate format: sample "wardrobe_plate", file layers/body.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/wardrobe_plate/layers/gem.json` - Test fixture for the nameplate format: sample "wardrobe_plate", file layers/gem.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/wardrobe_plate/layers/spark.json` - Test fixture for the nameplate format: sample "wardrobe_plate", file layers/spark.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/wardrobe_plate/manifest.json` - Test fixture for the nameplate format: sample "wardrobe_plate", file manifest.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/wardrobe_plate/palettes.json` - Test fixture for the nameplate format: sample "wardrobe_plate", file palettes.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/wardrobe_plate/sprites/gem.json` - Test fixture for the nameplate format: sample "wardrobe_plate", file sprites/gem.json.
- `plusrenderer/crates/core/src/nameplate/format/testdata/wardrobe_plate/sprites/spark.json` - Test fixture for the nameplate format: sample "wardrobe_plate", file sprites/spark.json.
- `plusrenderer/crates/core/src/nameplate/format/tests.rs` [702 lines] - Nameplate file format (tests): `Kit`, `minimal`, `file`, `edit`, `bytes`.
- `plusrenderer/crates/core/src/nameplate/frame.rs` [3429 lines] - Nameplate (frame): `BIT_PALETTE`, `BIT_LETTERS`, `BIT_BADGE`, `BIT_PLATE`, `LAYER_BITS`.
- `plusrenderer/crates/core/src/nameplate/geom.rs` [314 lines] - Nameplate (geom): `GLYPH_HEIGHT`, `LINE_PITCH`, `MAX_LINES`, `BADGE_WIDTH`, `BADGE_HEIGHT`.
- `plusrenderer/crates/core/src/nameplate/image.rs` [200 lines] - Nameplate (image): `REF_KIND_SHIFT`, `REF_SLOT`, `REF_FIXED`, `REF_BLEND`, `REF_PAYLOAD`.
- `plusrenderer/crates/core/src/nameplate/layout.rs` [631 lines] - Nameplate (layout): `REFERENCE_WIDTHS`, `MAX_BLOCK_WIDTH`, `BADGE_ROUTE_LAYER`, `Part`, `at`.
- `plusrenderer/crates/core/src/nameplate/material/cpu.rs` [1254 lines] - Nameplate material graph (cpu): `V4`, `ZERO`, `NO_REF`, `POS`, `FRAME`.
- `plusrenderer/crates/core/src/nameplate/material/glsl.rs` [2912 lines] - Nameplate material graph (glsl): `UNIFORM_BLOCK`, `AREA_UNIFORM`, `BODY_UNIFORM`, `CLOCK_UNIFORM`, `LANES_UNIFORM`.
- `plusrenderer/crates/core/src/nameplate/material/graph.rs` [2551 lines] - Nameplate material graph (graph): `GraphContext`, `MAX_PERIOD`, `MAX_CELL_SIZE`, `MAX_DIRECTION`, `MAX_LITERAL`.
- `plusrenderer/crates/core/src/nameplate/material/ir.rs` [575 lines] - Nameplate material graph (ir): `UNIFORM_AREA`, `UNIFORM_BODY`, `UNIFORM_CLOCK`, `UNIFORM_LANES`, `UNIFORM_ATLAS`.
- `plusrenderer/crates/core/src/nameplate/material/mod.rs` [7 lines] - Nameplate material graph: module root re-exporting `cpu`, `glsl`, `graph`, `ir`, `nodes`.
- `plusrenderer/crates/core/src/nameplate/material/nodes.rs` [302 lines] - Nameplate material graph (nodes): `Accepts`, `SocketDefault`, `Socket`, `TONE_COST`.
- `plusrenderer/crates/core/src/nameplate/material/uniforms.rs` [234 lines] - Nameplate material graph (uniforms): `write`, `SKSL_COLOR_WORDS`, `SKSL_SCREEN_WORDS`, `sksl_words`, `write_sksl`.
- `plusrenderer/crates/core/src/nameplate/mod.rs` [348 lines] - Nameplate: module root re-exporting `abi`, `anim`, `cache`, `color`, `constants`.
- `plusrenderer/crates/core/src/nameplate/paint.rs` [1049 lines] - Nameplate (paint): `FNV_OFFSET`, `FNV_PRIME`, `CanvasPainter`, `paint`, `paint_layer`.
- `plusrenderer/crates/core/src/nameplate/palette.rs` [547 lines] - Nameplate (palette): `EASE_UNITS`, `blend_ref`, `clip`, `custom_variant`, `base_frame`.
- `plusrenderer/crates/core/src/nameplate/queries.rs` [321 lines] - Nameplate (queries): `MolangUse`, `NameplateQuery`, `ALL`, `name`, `only`.
- `plusrenderer/crates/core/src/nameplate/raster.rs` [2470 lines] - Nameplate (raster): `MAX_SCALE`, `FOREVER`, `INFO_WIDTH`, `INFO_HEIGHT`, `INFO_X`.
- `plusrenderer/crates/core/src/nameplate/route.rs` [695 lines] - Nameplate (route): `ROUTE_CACHE_ENTRIES`, `PARTS`, `Facing`, `opposite`, `of_step`.
- `plusrenderer/crates/core/src/nameplate/schema.rs` [1812 lines] - Nameplate (schema): `schema_of`, `schemas`, `file_schema`, `shapes`, `MAX_WIDTH`.
- `plusrenderer/crates/core/src/nameplate/text.rs` [647 lines] - Nameplate text contrast: WCAG 4.5:1 target, OKLCH lightness adjustment by bisection, outline/shadow decorations.
- `plusrenderer/crates/core/src/nameplate/types.rs` [863 lines] - Nameplate (types): `MAX_LAYERS`, `MAX_LETTERS`, `PALETTE_TONES`, `SPRITE_CLEAR`, `CHANCE_ONE`.
- `plusrenderer/crates/core/src/nameplate/validate/budget.rs` [1119 lines] - Nameplate validator (budget): `STATE_CAP`, `MARGIN_EVALS`, `Span`, `take`, `plus`.
- `plusrenderer/crates/core/src/nameplate/validate/checks.rs` [258 lines] - Nameplate validator (checks): `lanes`, `edge`, `ParamSet`, `param_sets`, `material_loops`.
- `plusrenderer/crates/core/src/nameplate/validate/cover.rs` [288 lines] - Nameplate validator (cover): `OFF_SAMPLE`, `BOOL_SAMPLES`, `TIME_SAMPLES`, `value_samples`, `Lane`.
- `plusrenderer/crates/core/src/nameplate/validate/flash.rs` [1352 lines] - Photosensitivity check for animated nameplates: simulates frames and measures relative-luminance changes over area (WCAG-style max 3 flashes/s).
- `plusrenderer/crates/core/src/nameplate/validate/mod.rs` [62 lines] - Nameplate validator: module root re-exporting `budget`, `checks`, `cover`, `flash`, `review`.
- `plusrenderer/crates/core/src/nameplate/validate/review.rs` [954 lines] - Nameplate validator (review): `SAMPLED_FRAMES`, `FADED_BELOW`, `COVERED_PERCENT`, `COVERAGE_PERCENT`, `SOLID_ALPHA`.
- `plusrenderer/crates/core/src/nameplate/validate/sim.rs` [1107 lines] - Nameplate validator (sim): `Source`, `Event`, `Scenario`, `idle`, `time`.
- `plusrenderer/crates/core/src/nameplate/validate/tests.rs` [796 lines] - Nameplate validator (tests): `kit`, `plate`, `check`, `value`, `Shows`.
- `plusrenderer/crates/core/src/palette.rs` [346 lines] - Renderer core (palette): `MAX_SLOTS`, `MAX_TONES`, `Slot`, `SlotOverride`, `Colorway`.
- `plusrenderer/crates/core/src/pet.rs` [1285 lines] - Renderer core (pet): `PET_VARIABLES`, `Archetype`, `ALL`, `PetMode`, `PetAction`.
- `plusrenderer/crates/core/src/player.rs` [291 lines] - Vanilla player/cape/elytra models; wide/slim arms; ElytraPose Standing/Crouching/Flying{fall}.
- `plusrenderer/crates/core/src/pose.rs` [291 lines] - Renderer core (pose): Bone hierarchy to world transforms, the only place animation touches rendering. Key items: `BonePose`, `Pose`, `rest`, `reset`.
- `plusrenderer/crates/core/src/reactions.rs` [1284 lines] - Renderer core (reactions): `MAX_REACTIONS`, `PALETTE_SHOT_SECONDS`, `APPEAR`, `EQUIP`, `FLOATS_PER_REACTION`.
- `plusrenderer/crates/core/src/roles.rs` [483 lines] - Renderer core (roles): `MIN_SCALE`, `ROLE_KEYS`, `PET_ROLE_KEYS`, `PET_ROLE_IDS`, `ROLES_PER_PET`.
- `plusrenderer/crates/core/src/scene.rs` [5142 lines] - Scene (~5.1k lines): numbered slots (= texture ids), player + cosmetics + emotes + pets + effects; per frame pose then build/build_mesh.
- `plusrenderer/crates/core/src/signals.rs` [423 lines] - 23 wearer signals (sneaking, sprinting, swimming, hurt, gliding, in combat, ground speed, time of day, biome temp, dimension...) that drive cosmetic reactions.
- `plusrenderer/crates/core/src/springs.rs` [912 lines] - Spring-bone physics (tails/ears) with capsule colliders, water drag/gravity, teleport reset, reduced-motion scaling.
- `plusrenderer/crates/core/src/test_alloc.rs` [52 lines] - Renderer core (test alloc): `Counting`, `COUNTING`, `ALLOCATIONS`, `note`, `GLOBAL`.
- `plusrenderer/crates/core/src/texture.rs` [272 lines] - Renderer core (texture): `TEXTURE_DIR`, `COLOR_EXT`, `INDEX_EXT`, `IndexedTexture`, `pixels`.
- `plusrenderer/crates/core/src/wearer.rs` [964 lines] - Renderer core (wearer): `WEARER_RECORD_BUDGET_BYTES`, `WEARER_IDLE_SECONDS`, `MAX_VARIABLE_SLOTS`, `MAX_ONE_SHOTS`, `SPRING_BONE_FLOATS`.
- `plusrenderer/crates/core/tests/data/sample_spark/manifest.json` - Test fixture for the cosmetic format: sample "sample_spark", file manifest.json.
- `plusrenderer/crates/core/tests/data/sample_spark/particles/spark.json` - Test fixture for the cosmetic format: sample "sample_spark", file particles/spark.json.
- `plusrenderer/crates/core/tests/data/sample_spark/sounds/pop.ogg` - Test fixture for the cosmetic format: sample "sample_spark", file sounds/pop.ogg.
- `plusrenderer/crates/core/tests/data/sample_spark/textures/particle/spark.png` - Test fixture for the cosmetic format: sample "sample_spark", file textures/particle/spark.png.
- `plusrenderer/crates/core/tests/data/sample_spark/textures/ribbon.png` - Test fixture for the cosmetic format: sample "sample_spark", file textures/ribbon.png.
- `plusrenderer/crates/core/tests/data/sample_wings/animation_controllers/wings.animation_controllers.json` - Test fixture for the cosmetic format: sample "sample_wings", file animation_controllers/wings.animation_controllers.json.
- `plusrenderer/crates/core/tests/data/sample_wings/animations/wings.animation.json` - Test fixture for the cosmetic format: sample "sample_wings", file animations/wings.animation.json.
- `plusrenderer/crates/core/tests/data/sample_wings/manifest.json` - Test fixture for the cosmetic format: sample "sample_wings", file manifest.json.
- `plusrenderer/crates/core/tests/data/sample_wings/models/wings.geo.json` - Test fixture for the cosmetic format: sample "sample_wings", file models/wings.geo.json.
- `plusrenderer/crates/core/tests/data/sample_wings/palettes.json` - Test fixture for the cosmetic format: sample "sample_wings", file palettes.json.
- `plusrenderer/crates/core/tests/data/sample_wings/textures/wings.idx.png` - Test fixture for the cosmetic format: sample "sample_wings", file textures/wings.idx.png.
- `plusrenderer/crates/core/tests/data/sample_wings/textures/wings.png` - Test fixture for the cosmetic format: sample "sample_wings", file textures/wings.png.

### plusrenderer/crates/ffi (8 files)

- `plusrenderer/crates/ffi/Cargo.toml` - Crate manifest: ffi.
- `plusrenderer/crates/ffi/src/cosmetic.rs` [2010 lines] - Renderer FFI (cosmetic): `STATUS_ASSET`, `STATUS_DRAFT`, `STATUS_SKIPPED`, `STATUS_INVALID`, `STATUS_LEGACY`.
- `plusrenderer/crates/ffi/src/cosmetic_jvm.rs` [847 lines] - Renderer FFI (cosmetic jvm): `ILLEGAL_ARGUMENT`, `ILLEGAL_STATE`, `throw`, `string_out`, `text`.
- `plusrenderer/crates/ffi/src/jvm.rs` [1106 lines] - JNI bindings for org.polyfrost.plusrenderer.Renderer (strings in, arrays copied out).
- `plusrenderer/crates/ffi/src/lib.rs` [1311 lines] - C ABI over the core Scene for wasm and native hosts (JNA, FFM).
- `plusrenderer/crates/ffi/src/molang_jvm.rs` [369 lines] - Renderer FFI (molang jvm): `SharedEnv`, `Runtime`, `ILLEGAL_ARGUMENT`, `ILLEGAL_STATE`, `read`.
- `plusrenderer/crates/ffi/src/nameplate.rs` [2411 lines] - Renderer FFI (nameplate): `STATUS_ASSET`, `STATUS_DRAFT`, `STATUS_SKIPPED`, `STATUS_INVALID`, `RASTER_INFO_INTS`.
- `plusrenderer/crates/ffi/src/nameplate_jvm.rs` [786 lines] - Renderer FFI (nameplate jvm): `ILLEGAL_ARGUMENT`, `ILLEGAL_STATE`, `JvmNameplates`, `throw`, `string_out`.

### plusrenderer/crates/skia (3 files)

- `plusrenderer/crates/skia/Cargo.toml` - Crate manifest: skia.
- `plusrenderer/crates/skia/examples/freya_viewer.rs` [147 lines] - Example: the core inside a Freya app window.
- `plusrenderer/crates/skia/src/lib.rs` [165 lines] - Skia backend: draws a Scene::build frame on any Skia canvas (Freya canvas, GPU or raster surface).

### plusrenderer/packages/demo (6 files)

- `plusrenderer/packages/demo/index.html` - Demo page shell (canvas + drop zone).
- `plusrenderer/packages/demo/package.json` - Demo package manifest (Vite).
- `plusrenderer/packages/demo/public/emote.json` - JSON data file.
- `plusrenderer/packages/demo/public/skin.png` - Demo default skin.
- `plusrenderer/packages/demo/src/main.js` [241 lines] - Web demo: orbit drag; drop a cosmetic zip / .geo.json+png, emote, cape or skin to load it.
- `plusrenderer/packages/demo/src/zip.js` [54 lines] - Minimal zip reader for dropped bundles in the demo.

### plusrenderer/packages/renderer (22 files)

- `plusrenderer/packages/renderer/cosmetic.js` [244 lines] - JS API for cosmetic assets over wasm.
- `plusrenderer/packages/renderer/examples/material_plate/layers/crest.json` - Example nameplate asset (material_plate) file layers/crest.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/layers/halo.json` - Example nameplate asset (material_plate) file layers/halo.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/layers/plate.json` - Example nameplate asset (material_plate) file layers/plate.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/manifest.json` - Example nameplate asset (material_plate) file manifest.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/materials/crest.json` - Example nameplate asset (material_plate) file materials/crest.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/materials/halo.json` - Example nameplate asset (material_plate) file materials/halo.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/materials/tide.json` - Example nameplate asset (material_plate) file materials/tide.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/palettes.json` - Example nameplate asset (material_plate) file palettes.json for the JS examples.
- `plusrenderer/packages/renderer/examples/material_plate/textures/crest.png` - Example nameplate asset (material_plate) file textures/crest.png for the JS examples.
- `plusrenderer/packages/renderer/examples/nameplate.html` - Example page: animated nameplate.
- `plusrenderer/packages/renderer/examples/preview.html` - Example page: player preview.
- `plusrenderer/packages/renderer/index.js` [437 lines] - WebGL2 host: loads wasm core, uploads textures, draws runs back-to-front.
- `plusrenderer/packages/renderer/nameplate-gl.js` [1158 lines] - WebGL nameplate renderer using generated GLSL materials.
- `plusrenderer/packages/renderer/nameplate-gl.test.js` [298 lines] - Tests for nameplate-gl.js.
- `plusrenderer/packages/renderer/nameplate.d.ts` [487 lines] - TypeScript types for nameplate.js.
- `plusrenderer/packages/renderer/nameplate.js` [1095 lines] - JS nameplate rasterizer (canvas) over wasm.
- `plusrenderer/packages/renderer/nameplate.test.js` [236 lines] - Tests for nameplate.js.
- `plusrenderer/packages/renderer/package.json` - npm package manifest for the WebGL renderer.
- `plusrenderer/packages/renderer/preview.d.ts` [512 lines] - TypeScript types for preview.js.
- `plusrenderer/packages/renderer/preview.js` [2840 lines] - Embeddable player preview (WebGL).
- `plusrenderer/packages/renderer/preview.test.js` [612 lines] - Tests for preview.js.
