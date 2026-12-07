# AI handoff: Hotwire + test tooling + research (from the TurtMod sessions)

Written 1 Dec 2026 for any AI (or person) working on **Fabric client mods**, especially Minecraft 1.21.x.
Everything here was actually used and tested on TurtMod (Fabric 1.21.11, Windows 10, plain JDK 21).
Tools are in `tools/`. Nothing here contains tokens or account data.

---

## 1. Hotwire: what it is

Hotwire is a hot-reload mod for Fabric dev clients (by dearIrene). You recompile, and the running game swaps in
the new code without a restart. It also ships an **MCP server**, so an AI agent can push builds, read crash
reports and roll back from its own tools.

- Mod: Modrinth project `irenehotwire`. Source/releases: github.com/dearIrene/hotwire-public
- MCP add-on: `hotwire-mcp-1.0.0.jar` (GitHub release tagged "MCP")
- Version used: `hotwire-0.9.6.3-beta+mc1.21.1-1.21.11.jar`
- License: **PolyForm Strict**. Use it as a dev tool only. Never bundle it in your mod jar, never copy its code,
  never ship it to players.

### Is it useful? (honest verdict)

**Yes, for UI and feature iteration. It saved a lot of time.**

- Good for:
  - Changes to method bodies, new methods, new fields and new classes. Mixins reload too.
  - Iterating menus, previews and HUD layout: edit, about 50 s compile, look, repeat, without a 2-3 minute game restart.
  - `roll_back` to a previous build when a change breaks something.
- Not good for (needs a real restart):
  - New enum values, a changed superclass, or changes to `onInitializeClient`.
  - Event listeners registered at init: registering again can happen twice. We saw duplicate buttons from this.
  - **New config fields read by Gson/reflection**: they keep their defaults until a restart.
  - New mixin classes or mixin json entries: mostly fine, but restart before the final test.
- **Biggest lesson:** a full restart before the final test is still mandatory. Hotwire reloads hid a startup crash
  (see section 4) that only showed on a fresh launch.

### Setup (Fabric, Loom)

1. Put both jars in the **dev run's** mods folder only, e.g. `run/mods/` (it's gitignored). Never put them in `src` or the release.
2. Every Hotwire build needs **Fabric Loader >= 0.19.3**. Bump `loader_version` in `gradle.properties` (back it up first).
   Your `fabric.mod.json` can still say a lower minimum, so the release jar isn't affected.
3. Start the dev client normally: `./gradlew :<version>:runClient`, run in the background.
4. Wait for the log line `[Hotwire MCP] serving http://127.0.0.1:47101/mcp`.
   The bearer token is written to `run/config/hotwire-mcp.json`. Never print or commit it.
5. In game, press `H` or type `/hotwire` to open Hotwire's window.

### Pushing a change (the loop we used)

```
edit code
./gradlew :<version>:classes -q          # compile only, ~50 s on a slow PC (no jar, no remap)
python tools/hotwire_mcp.py run/config/hotwire-mcp.json call wait_for_build '{"mod":"<modid>"}'
#  -> "what": "IN"  (build N is running) | failed | needs-restart, plus a report of changed methods
```

- If the agent's working directory isn't the mod repo, the MCP tools won't load natively. Use
  `tools/hotwire_mcp.py` instead: plain JSON-RPC over HTTP, and it reads the token itself.
  Or start the agent inside the repo and run `claude mcp add --transport http hotwire http://127.0.0.1:47101/mcp --header "Authorization: Bearer <token>"`.
- MCP tools: `status, builds, build_report, wait_for_build, roll_back, ab, restore, code, undo_restore,
  merge_preview, merge, save_jar, pin, rename, copy_build, crashes, history, mixins, reload_now, restart_mod,
  set_watching, game_log`.
- `builds` shows which build is running. `roll_back {mod, build}` was tested and works.
- `wait_for_build` can hang if no new build arrives. Wrap it in `timeout 100`.

---

## 2. Other test tooling that made autonomous testing possible

All of these live in the dev client only. Ship none of it.

### a) A dev "command file" hook (the most useful trick)
The mod checks a text file in the run folder every client tick (`run/<mod>_devopen.txt`). If it holds a command,
the mod runs it and clears the file. A script can then drive the game without stealing focus. Commands we had:

- `home`, `play`, `menu`, `module:<Title>`: open screens.
- `world:<folder>`: open a singleplayer world (`mc.method_41735().method_57784(folder, ...)`).
- `join:<addr>`, `leave`: join a server / save and quit.
- `cmd:<command>` / `say:<text>`. **Careful: `method_45730` sends a COMMAND, `method_45729` sends CHAT.** Easy to swap.
- `gui:N`: set the GUI scale, then call `method_15993`.
- `win:WxH`: resize the window (`GLFW.glfwSetWindowSize`).
- `fps:LABEL`: write the current FPS to the log.
- `fb:on/off`, `pingstate`: feature-specific debug.

Guard it so it only runs in dev, e.g. `FabricLoader.isDevelopmentEnvironment()`.
**Gotcha:** clear the file before launching. A leftover `leave` got stuck on "Saving world" at startup.

### b) `tools/bg.ps1`: input + screenshots without focus (Windows)
- Sends keys, clicks, chars and the mouse wheel to the dev window with `PostMessage`. Can also take `PrintWindow` captures.
- Set `$env:MCPID` to the dev client's PID first.
- We mostly used `bg.ps1 key F2` (vanilla screenshot), then copied the newest file from `run/screenshots`.

### c) `tools/sheet.py`: contact sheets
- Puts many screenshots into one image. You then review 15 screens with one image read instead of 15.

### d) JFR profiling (`tools/jfr_agg.py`)
```
jcmd <pid> JFR.start name=x settings=profile filename=x.jfr
... 15 s on the screen you want to measure ...
jcmd <pid> JFR.stop name=x
jfr print --json --events jdk.ExecutionSample,jdk.ObjectAllocationSample,jdk.GarbageCollection x.jfr > x.json
python tools/jfr_agg.py <dir> x
```
- The JSON has a BOM, so read it as `utf-8-sig`.
- The script prints the % of render-thread CPU in your mod, top methods, top allocators and GC time.
- It found real hot spots: icons drawn as a dozen fills each, and a `new Vector3f` per vertex.

### e) A local vanilla test server
```
cd <scratch>/srv ; java -Xmx1G -jar ~/.gradle/caches/fabric-loom/<mc>/minecraft-server.jar nogui
```
- In `server.properties`, set **`server-ip=127.0.0.1`** so only this PC can join. Without it, LAN devices could
  join while it runs. Use `online-mode=false` and a custom port.
- Always stop it after the test. A leftover server locked the world files, and the next server failed with
  "another process has locked a portion of the file".

---

## 3. Mixin / 1.21.x facts that cost time (verified on 1.21.11 intermediary)

- **Verify names in the loom sources jar**: `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-*/<ver>-*intermediary*/*-sources.jar`.
  Extract single classes with `unzip -o -q "$JAR" net/minecraft/class_XXXX.java`. Never guess `method_/field_` names.
- `class_1041` (window): `method_4486/method_4502` = **scaled** GUI size. `method_4489/method_4506` = raw framebuffer size.
- `class_310.method_18096` (disconnect) clears chat **before** Fabric's DISCONNECT event. Save chat at its HEAD.
- The lightmap (`class_765`) only updates on tick, so it freezes while singleplayer is paused. Set its dirty flag `field_4135` if you need it live.
- **GUI entity rendering** (works with no world, so in the main menu too):
  - Call `ctx.method_70856(EntityRenderState, scale, Vector3f, Quaternionf, null, x1, y1, x2, y2)` with a hand-built state.
    For a player: `class_10055`, `field_53520` = skin textures.
  - Held items: `mc.method_65386().method_65598(state.field_55305 /*right hand*/, stack, class_811.field_4320, null, null, 0)`.
  - **Nametags are NOT drawn by the GUI entity renderer.** Draw the label text yourself above the head.
- Vanilla HUD pieces can be driven with sample data through invokers/accessors:
  - Sidebar: `class_329.method_1757(ctx, objective)` with your own `new class_269()` scoreboard.
  - Title: `method_55801`; action bar: `method_55800`. Set the title fields, call, then restore them.
  - Boss bars: temporarily put a `class_345` into `class_337.field_2060`, call `method_1796`, then remove it.
  - Tab list: `class_355.method_1919`. Feed entries by injecting HEAD of `method_48213`. Null-guard
    `class_640.method_2955` (it reads the world scoreboard) and the world/connection calls.
  - Chat: create a **second** `new class_338(mc)` and add sample lines. Your chat mixins then apply to it too.
  - Tooltips are deferred to the end of the frame. Use public `class_332.method_51435(font, components, x, y, positioner, null)` to draw one immediately inside a scaled box.
- Arrow hitmarker: the server tells the shooter through a game-state packet, handled in `class_634.method_11085`
  (reason `class_2668.field_25651`). A world playSound hook missed it. For hits on mobs, also read
  `class_634.method_49034`: the damage packet `class_8143` holds the attacker id and damage type.
- Server resource packs (1.20.3+):
  - Loader: `class_1066`, from `mc.method_1516()`. On disconnect, `method_55505` calls `method_55541`, which removes all packs and causes a reload.
  - Packets: `class_8673.method_52784` (send) and `method_55512` (remove).
  - Status enum: `class_2856.class_2857` = SUCCESSFULLY_LOADED `field_13017`, DECLINED `13018`, FAILED_DOWNLOAD `13015`,
    ACCEPTED `13016`, DOWNLOADED `47704`, INVALID_URL `47667`, FAILED_RELOAD `47668`, DISCARDED `47669`.
  - Pack profile: `class_3288`. `method_14464` = required, `method_14465` = fixed position. The "server" source is `class_5352.field_25350`.

---

## 4. Bugs that dev testing did NOT catch (learn from these)

1. **Thread context class loader.** Background threads created with `new Thread(r)` must call
   `t.setContextClassLoader(YourMod.class.getClassLoader())`. A TurtMod ping thread was the first to touch
   `class_6370` (address resolver, which uses a ServiceLoader). Under the real launcher it loaded with the wrong loader, failed
   class init and broke **all joining and pinging** for the session. The dev client did NOT reproduce it.
   Also touch such classes once on the main thread at init.
2. **Helper methods inside the mixin package crash at runtime.** A nested `@Mixin` class called a static
   helper on its outer class, which was in the mixin package. Result: "Mixin transformation of ... failed" at startup.
   Hotwire reloads hid it; only a fresh launch showed it. Put helpers in a normal class outside the mixin package.
3. **Never overwrite the mod jar while Minecraft runs.** It causes a LOC header crash. Check that the game is closed, back up the old jar, copy, then compare hashes.

---

## 5. Research summaries (with sources)

### a) How clients do settings previews
- **Lunar:** a live crosshair preview; most other mods only have static screenshots.
- **OneConfig (Polyfrost) and LabyMod 4:** the real HUD code draws itself with example data in the HUD/widget editor.
- **YACL:** static or animated images (GIF/WebP), which are pre-recorded clips.
- **Essential and SkinShuffle:** a live 3D player in the GUI.
- **The 1.21.6+ technique** is Picture-in-Picture: any 3D content goes into an offscreen texture inside the GUI.
  - Vanilla's version is `GuiEntityRenderState`, built from an `EntityRenderState` you create yourself. No world needed.
  - You can write your own `PictureInPictureRenderer` for block models and lines.
- **What players liked in TurtMod:** HUD modules drawn by their real renderer; world modules shown as a real world picture
  behind a 3D player model with real items, real 3D blocks and real nametags.
- **What they disliked:** "look at the world behind the menu" mode, "needs a world" placeholders, and hand-drawn 2D scenes (flat sky and tiles look cheap).
- Sources: docs.polyfrost.org/oneconfig/huds, dev.labymod.net/pages/addon/features/hud-widgets,
  github.com/isXander/YetAnotherConfigLib (gui/image/impl), docs.neoforged.net/primer/docs/1.21.6,
  modrinth.com/mod/skinshuffle

### b) Loading screens (Minecraft and other games)
- **Best loved in Minecraft:** Seamless Loading Screen (the last screenshot fades into the game), Mod Loading Screen (real
  per-stage bars), and World Preview (draws real generated chunks).
- **From other games:**
  - League/Valorant player cards become a lobby card (server icon, MOTD, ping).
  - The Elden Ring item card becomes one real item or stat.
  - Spider-Man/Forza hide the load: skip the screen for loads under ~300 ms.
  - Hades uses one signature mark: a mascot that walks the **real** progress bar.
  - Discord-style tips only after ~2 s.
- **Avoid:** timer-driven bars, forced minimum durations, minigames, heavy particles, sounds during startup,
  pulse-only animations, and skeleton loaders on full-screen loads.
- Sources: modrinth.com/mod/seamless-loading-screen, github.com/Gaming32/mod-loading-screen,
  github.com/VoidXWalker/worldPreview, wiki.leagueoflegends.com/en-us/Loading_Screen,
  playvalorant.com (interface preview), viget.com/articles/a-bone-to-pick-with-skeleton-screens,
  gamedeveloper.com/design/game-design-rules-loading-screens

### c) Server resource packs (Modrinth downloads, 30 Nov 2026)
- **Caching / no reload is what players want:**
  - ResourcePackCached ~1.41M downloads
  - Server Resourcepack Checker ~491k
  - Keep The ResourcePack ~71k
- **Ordering:** My Resource Pack My Choice ~186k, Server Pack Unlocker(+), Pack List Features, ServerPackOverlay, NoForcedPacks.
- **Skip / bypass:** about 5-23k downloads each (Skip Server Resource Packs ~23k), with frequent complaints that the server kicked them anyway. Make it opt-in and warn.
  Faking "loaded" can be detected or punished on big servers, and custom items or GUIs then show missing textures.
- **Don't copy:** ResourcePackCached is GPL. Use these mods for ideas, not code.

### d) QoL / module improvement ideas (client-side, not cheats)
- **Most-loved mods:** Mouse Tweaks / Item Scroller, Dynamic FPS, Auto Reconnect, Status Effect Bars,
  durability tooltips/warnings, Freecam (opt-in), Hold My Items, 3D Skin Layers + WaveyCapes, Jade-lite.
- **Improving existing modules:**
  - Zoom: what Zoomify has (scroll steps, separate in/out transitions, hide HUD, spyglass overlay).
  - Freelook: Perspektive-style scroll distance.
  - Crosshair: crit-ready tint, cooldown ring.
  - Keystrokes: space bar, CPS inside the mouse keys.
  - Potion HUD: time bars, blink near the end.
  - Armor HUD: durability %, low-durability alert.
- **Lesson:** check what your mod already has before reporting research. Half of TurtMod's "missing" items already existed.
- Sources: modrinth.com/mod/zoomify, /perspektive, /cross-show, /crosshairx, /chatpatches, /betterping, /durahud,
  /mouse-tweaks, /dynamic-fps, /autoreconnect, /status-effect-bars

---

## 6. Workflow rules the user (a mod author) cared about
- Keep a visible TODO file and update it.
- Research first when unsure. For loading screens, research outside Minecraft too.
- Batch changes. Keep ONE dev client open and push through Hotwire instead of restarting for every test.
- Do one real restart and one full test pass, then install.
- No hand-drawn art: use real textures, real models and the mod's own logo.
- Real previews inside the menu, in the main menu too. No fake progress bars.
- Short status messages, and say plainly what was NOT tested.
