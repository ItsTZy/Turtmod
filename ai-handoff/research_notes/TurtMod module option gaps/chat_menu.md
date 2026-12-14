# TurtMod module option gaps: chat, social and menu modules

Checked against `modules.txt` (TurtMod's current option labels). Each item below is something TurtMod does NOT already have. Format: **Option**: what it does (mod, link).

## Which popular mods cover each module, and what options do they have that TurtMod lacks?

### Takeaway
The most useful gaps are in CHAT_TWEAKS (Chat Patches has a lot: session divider, message drafting, block server deletions, chat size, chat search), SHULKER_TOOLTIPS (ShulkerBoxTooltip: preview key/always-on, lock tooltip, window position, max row size, abbreviate counts, vanilla theme), DISCORD_RPC (LuminRPC: custom text templates, buttons, elapsed time, server IP/game mode toggles, image hover text, update rate), SERVER_TOOLS (configurable reconnect attempt list, message/command after reconnect) and TURT_BUTTONS (hide individual title/pause buttons, from Minimal Menu). TAB_TWEAKS, RESOURCE_PACKS and NICK_HIDER have a few good gaps each. I found nothing sourced for THEME_SETTINGS, and very little for MENU_BACKGROUND.

### Cited Findings

**CHAT_TWEAKS** (TurtMod already has: history, keep chat, save between sessions, hover buttons, copy, tabs, heads, smooth chat, image preview, stacking, timestamps)
- **Session Divider**: draws a divider line in chat when you leave and rejoin a world or server, and can show the world name. (Chat Patches `boundary`, `boundaryFormat`, `boundaryColor`) — [Chat Patches en_us.json](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Timestamp Format + Color**: lets you set the date format pattern and colour of the timestamp. TurtMod only has an on/off. (Chat Patches `timeDate`, `timeFormat`, `timeColor`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Timestamp Hover (full date/time)**: hovering a timestamp shows the full date and time in a tooltip. (Chat Patches `hover*`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Stack Counter Format/Color**: sets the text and colour of the "(x3)" duplicate counter. (Chat Patches `counterFormat`, `counterColor`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Block Server Message Deletion**: ignores server packets that try to delete chat messages. (Chat Patches `chatHidePacket`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Chat Width / Chat Height override (0 = vanilla)**: sizes the chat box past the vanilla slider limits. (Chat Patches `chatWidth`, `chatHeight`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Max Stored Messages**: raises the vanilla limit of 100 stored chat lines. (Chat Patches `chatMaxMessages`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Player Name Format**: changes how sender names look, for example `<$>` to `$:`, with a colour. (Chat Patches `chatNameFormat`, `chatNameColor`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Shift Chat Up**: moves chat up so it doesn't cover the armor and health bars. (Chat Patches `shiftChat`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Message Drafting (+ Only When Closed Unexpectedly)**: keeps unsent text when chat closes. The second option limits this to closes caused by a server GUI, a dimension change or death. This matters a lot in PvP, where you die mid-typing. (Chat Patches `messageDrafting`, `onlyInvasiveDrafting`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Chat Search (case-sensitive / formatting codes / regex)**: a search bar in the chat screen that filters messages. (Chat Patches `search.*`, `hideSearchButton`, `searchDrafting`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Reply Button (in the copy menu)**: inserts a reply template such as `/msg $ ` for the sender of the clicked message. (Chat Patches `copyReplyFormat`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Chat Log Save Interval / Clear Log / Clear Sent History / Backup / Open Folder**: buttons to manage the saved chat log. (Chat Patches `chatlog*`) — [same](https://raw.githubusercontent.com/mrbuilder1961/ChatPatches/1.21/src/main/resources/assets/chatpatches/lang/en_us.json)
- **Chat Heads sender detection mode ("Heuristic only")**: picks how the mod finds a message's sender on servers with custom chat formats. — [Chat Heads Modrinth](https://modrinth.com/mod/chat-heads)

**TAB_TWEAKS** (TurtMod already has: ping number/colours, hide heads/header/footer, me on top, max players, colours, size, move)
- **Ping Format String (`%dms`)**: sets the text template for the numeric ping. (Better Ping Display `pingTextFormatString`) — [GitHub](https://github.com/vladmarica/better-ping-display-fabric)
- **Show Bars Too**: draws the vanilla ping bars next to the number. (Better Ping Display `renderPingBars`) — [GitHub](https://github.com/vladmarica/better-ping-display-fabric)
- **Scrollable List + Rows/Columns count**: scrolls long lists and sets rows per column (vanilla allows 20 rows and 4 columns). (Better Tab Info) — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/bettertabinfo)
- **Estimated TPS In Footer (coloured)**: estimates server TPS from client packets and shows it in the footer. (Better Tab Info) — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/bettertabinfo)
- **Tab In Singleplayer**: shows the tab list in singleplayer worlds. (Better Tab Info) — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/bettertabinfo)
- **Sort Mode (Default / Name A-Z / Ping / Session)**: re-sorts the list. Tab+ cycles it with R. — [Tab+](https://modrinth.com/mod/tabplus)
- **Session Time per player**: shows how long each player has been online since you joined. — [Tab+](https://modrinth.com/mod/tabplus)
- **Ping Sparkline**: an 8-sample ping history bar per player. — [Tab+](https://modrinth.com/mod/tabplus)
- **Friend/Enemy tags + group by tag, Filter while holding Tab**: colours tagged names, groups them, and lets you type to filter. — [Tab+](https://modrinth.com/mod/tabplus)

**NICK_HIDER** (TurtMod already has: nickname, server nickname, default skin)
- **Hide Other Players' Names (template with [ID])**: replaces everyone else's names, for example `Player[ID]`. Useful for streaming. — [Nick Hider (Modrinth)](https://modrinth.com/mod/nick-hider)
- **Hide Other Players' Skins/Capes (source username)**: swaps everyone else's skins and capes for a chosen account's. — [Nick Hider](https://modrinth.com/mod/nick-hider)
- **Skin From Username / Cape From Username (own)**: uses another account's skin or cape for yourself, beyond the default skin. — [Nick Hider](https://modrinth.com/mod/nick-hider), [NameHider](https://modrinth.com/mod/namehider)
- **Hide Own Cape**: also hides the cape-based elytra texture. — [Nick Hider](https://modrinth.com/mod/nick-hider)
- **Random Steve/Alex skin for everyone**: a PvP anonymity option. — [Modrinth project n3SaakiE](https://modrinth.com/project/n3SaakiE)

**SERVER_TOOLS** (TurtMod already has: reconnect button, a single auto-reconnect delay)
- **Delay List / Attempts (default 3, 10, 30, 60 s) + Infinite (repeat last delay)**: a separate delay for each attempt, instead of one fixed delay. — [AutoReconnect CurseForge](https://www.curseforge.com/minecraft/mc-mods/autoreconnect), [AutoReconnect Reforged](https://modrinth.com/mod/autoreconnectrf)
- **Message/Command After Reconnect (per server)**: sends something like `/login` or `/server x` after an automatic reconnect succeeds. — [AutoReconnect Reforged](https://modrinth.com/mod/autoreconnectrf)

**RESOURCE_PACKS** (TurtMod already has: background reload, progress, own screen, sub-folders)
- **Pack Search (name + description, * wildcard)**: — [Resource Pack Organizer, via search summary](https://modrinth.com/mod/MFYWYS0q). Resource Pack Overrides also added a search box in its 1.21.11 build (seen only in a search snippet).
- **Keep Incompatible Packs Enabled**: stops Minecraft from turning off "incompatible" packs on restart. — [Resource Pack Organizer](https://modrinth.com/mod/MFYWYS0q)
- **Restore My Packs After Failed Reload**: re-applies your pack list instead of falling back to vanilla when a reload fails. — [Resource Pack Overrides](https://modrinth.com/mod/resource-pack-overrides)
- **Lock / Hide packs, Mark As Compatible**: pins a pack so it can't be disabled or moved, hides a pack, or removes the "made for older version" warning. — [Resource Pack Overrides](https://modrinth.com/mod/resource-pack-overrides)

**SHULKER_TOOLTIPS** (TurtMod already has: compact list, box colour background, hide item text, ender chest preview)
- **Preview Key / Always On**: shows the preview only while a key (default Shift) is held, or always. — [ShulkerBoxTooltip en_us.json](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Full Preview Key + Swap Modes**: a second key for the full (non-compact) view. Swap Modes exchanges the two keys. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Lock Tooltip key**: freezes the preview so you can move the mouse over it. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Window Position (Inside / Outside / Top / Bottom)**: sets where the preview sits relative to the tooltip. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Max Row Size**: sets how many items fit in each row. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Abbreviate Large Counts**: shows counts like 1.2k in compact mode. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Theme: Vanilla (bundle look)**: matches the vanilla bundle tooltip. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Compact: Same Item With Different Data (Ignore / First / Separate)**: decides whether, for example, differently enchanted swords are merged in compact mode. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Show Key Hints**: shows a "Hold Shift to preview" hint line. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)
- **Hide Shulker Lore**: hides server-added lore text on boxes. — [same](https://raw.githubusercontent.com/MisterPeModder/ShulkerBoxTooltip/1.21/common/src/main/resources/assets/shulkerboxtooltip/lang/en_us.json)

**DISCORD_RPC** (TurtMod already has: username, server name, dimension)
- **Custom Details/State text with placeholders**: `{world}`, `{serverip}`, `{username}`, `{dimension}`, `{gamemode}`, `{version}`. Separators left behind by hidden parts are removed automatically. — [LuminRPC](https://www.curseforge.com/minecraft/mc-mods/luminrpc)
- **Show Elapsed Time, Show Server IP, Show Game Mode**: on/off toggles. — [LuminRPC](https://www.curseforge.com/minecraft/mc-mods/luminrpc)
- **Up to 2 Buttons (label + URL)**: clickable buttons on your Discord profile, for example a Modrinth link. — [LuminRPC](https://www.curseforge.com/minecraft/mc-mods/luminrpc), [CraftPresence](https://modrinth.com/mod/craftpresence)
- **Auto Server Logo / Dimension Artwork + image hover text**: shows a known server's logo as the large image. — [LuminRPC](https://www.curseforge.com/minecraft/mc-mods/luminrpc)
- **Update Interval (1-60 s), Auto-Reconnect to Discord, Live Preview card**: — [LuminRPC](https://www.curseforge.com/minecraft/mc-mods/luminrpc)

**TURT_BUTTONS** (TurtMod already has: styling, skin preview)
- **Hide title-screen elements**: separate toggles for Realms, Accessibility, Language, Singleplayer, Multiplayer, splash text, "Java Edition" subtitle and copyright text. — [Minimal Menu](https://www.curseforge.com/minecraft/mc-mods/minimal-menu), [Title Menu Fix](https://modrinth.com/mod/titlemenufix)
- **Hide pause-menu Feedback / Report Bugs buttons, hide Open to LAN, hide Realms notification button**: — [Minimal Menu](https://www.curseforge.com/minecraft/mc-mods/minimal-menu)

**MENU_BACKGROUND** (TurtMod already has: pictures, random, slow zoom, darken, slideshow)
- **Capture Panorama Here + Panorama Library**: takes a 360 panorama of where you stand and uses it as the rotating menu background. — [Panorium](https://modrinth.com/mod/panorium)

### Inferences
- Best value for the effort: Chat Patches' **Message Drafting**, **Block Server Message Deletion** and **Session Divider**. ShulkerBoxTooltip's **Preview Key/Always On** and **Lock Tooltip**. **Per-attempt reconnect delays** with an after-reconnect command. Discord **custom text plus buttons**. **Hide title/pause buttons**.
- Tab+'s relationship tags and notes and Nick Hider's "mask others" are larger features. They could be cut down to simple toggles: Sort Mode, and Hide Other Names.

### Gaps
- THEME_SETTINGS: I found no sourced options from Lunar, Feather, Badlion or OneClient. Their docs didn't come up. Font choice and background blur behind menus are common ideas, but I couldn't verify them.
- Panorium's movement speed and blur options are listed only as categories, with no exact names. The same goes for Chat Heads' full option list (its lang file returned 404) and the exact keys in Resource Pack Overrides and AutoReconnect.
- No Chat Reports options weren't researched. CraftPresence's full option list (idle/AFK status, per-server icons) wasn't fetched; I only saw a changelog snippet about buttons.
