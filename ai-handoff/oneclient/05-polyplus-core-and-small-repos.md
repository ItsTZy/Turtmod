# 05 - PolyPlus core (non-GUI) + OneClient + VanillaHUD + MediaSession

Read-only research of the cloned sources. Nothing was built or run. Licences: PolyPlus, OneClient and VanillaHUD are GPL-3.0 (ideas only, no code copying into TurtMod); MediaSession is Apache-2.0 (may be reused with attribution and a NOTICE).

Scope of this file:
- **PolyPlus**: every file except the `gui/`, `ui/`, `screen(s)/`, `preview/`, `wardrobe/`, `menu/` and `onboarding/` folders (covered in `04-polyplus-gui.md`). That leaves 1,205 files: 824 main Java/Kotlin sources (incl. 317 Java mixins and accessors), 128 test files, 237 resources and build files, plus tools.
- **OneClient**: 39 files. **VanillaHUD**: 114 files. **MediaSession**: 28 files.
- **Total covered: 1,386 files.** The full file list, one line per file, is at the end (Part B).

Part A has the detailed notes. Part B is the inventory. Part C ranks 20 ideas for TurtMod.

---

# Part A - Detailed notes

## A1. PolyPlus: what it is

PolyPlus is the companion mod for the OneClient launcher. It adds the "online" layer: a backend account, cosmetics, a friends list and chat, parties with voice chat, world hosting without port forwarding, pings, emotes, pets, a live 3D lobby behind the main menu, crash and performance telemetry, and many quality-of-life extras. It uses Stonecutter to build one codebase for 1.8.9 (Ornithe), 1.21.x and 26.x (Fabric, with a NeoForge branch in places). Fabric entrypoints (`fabric.mod.json`):

- `preLaunch` → `PolyPlusPreLaunch`: marks the game thread for Sentry, starts Sentry, and applies `ModConfigDefaults` before other mods read their configs.
- `client` → `PolyPlusEntrypoint` → `PolyPlusClient.initialize()`.
- `voicechat` → `P2PVoicechatPlugin`: Simple Voice Chat works over the P2P tunnel.
- `debugify` → `DebugifyBannableFixes`; `mixinsquared` → `RrlsMixinCanceller`; a `languageAdapters` entry `polyplus-early` → `EarlyConfigAdapter`, a trick for running code before other mods initialise.
- It declares that it breaks `auto-reauth` and `wwaypoints < 0.8.0`, and conflicts with `rrls`.

`PolyPlusClient` is the composition root. It holds one shared Ktor HTTP client (relocated under `org.polyfrost.polyplus.libs.ktor`), one kotlinx `Json`, and one coroutine `SCOPE`. Every subsystem starts inside `step(name) { ... }`, which catches and logs failures, so one broken feature cannot stop the others. `refresh()` resets auth and caches; `refreshCosmetics()` refetches cosmetics only.

### Backend, auth and networking
- **Base URLs** (`BackendUrl`): production `https://plus.polyfrost.org`, staging, and `localhost:8080`. The user can change it in config ("API URL").
- **Login without passwords** (`PolyAuthorization`):
  1. The client makes a random 32-letter `serverId` and calls Mojang's `sessionService.joinServer(profile, accessToken, serverId)`. This is the same handshake a real server uses.
  2. It sends `POST /account/login?server_id&username&client_version&minecraft_version&loader&os&os_version&java_version`. The backend calls Mojang `hasJoined` to prove the client owns the account.
  3. The backend returns a bearer token. The client caches it per profile for 2 h, minus a 5 min margin.

  Extra handling around this:
  - A single `Mutex` plus a lazily started `Deferred` makes concurrent callers share one login.
  - `InvalidCredentialsException` (an offline or expired account) records the access token as "rejected". PolyPlus then waits for a new token instead of looping.
  - `MinecraftLoginGate` serialises PolyPlus's own `joinServer` against a real server login, so the two never overwrite each other's pending join. Retries up to 3 times within 30 s.
  - After the first login, it sends the installed-mods list once (`PUT /account/mods`; only mods loaded from a path, not jar-in-jar).
- **REST endpoints** found in the source:
  - Account: `/account/login`, `link-puid`, `links/{provider|discord}`, `mods`, `perf`, `perf/profile`, `status`, `shared-emote-privacy`.
  - Cosmetics and shop: `/asset/{id}`, `/cosmetics`, `/cosmetics/definitions|player|search|view/{id}`, `/bundles/search|view/{id}`, `/bonuses/discovered|preview`, `/v1/checkout/create`, `/transactions/player`.
  - Chat and groups: `/chat/global`, `/groups...` (DMs, members, messages, read markers, claim, delegations), `/special-chat`.
  - Auth for EOS: `/oidc/authorize`, `/oidc/token`.
  - Players: `/players/by-username/{name}`, `/players/resolve`.
  - World sessions: `/sessions`, `/sessions/{id}`, `/sessions/{id}/invites/{player}`, `/sessions/invites/{id}/accept|decline`, `/sessions/invites/incoming`.
  - Social: `/social/friends|blocked|requests...`, `/v1/social/...`.
  - Parties and events: `/v1/party`, `/v1/events`, `/v1/events/{id}/claim/...`.
- **Live channel** (`PolyConnection`): one authenticated WebSocket at `ws(s)://<api>/websocket`.
  - Outgoing messages go into an unlimited `Channel` drained by a sender coroutine. Incoming frames are decoded into the sealed `ClientboundPacket` and posted on the OneConfig `EventManager`.
  - Reconnects use exponential backoff with jitter, capped at 1 min (`ReconnectBackoff`). A 401 triggers exactly one token refresh before the next retry.
  - 5xx or IO handshake errors count as transient, and the user only sees a toast after 3 of them.
  - The "Lost connection" toast only appears once the outage has lasted 15 s. It adds a hint from `status.polyfrost.org` (`StatusPage`, polled every 5 min).
  - Unknown packet types are logged once (at most 64 tracked) instead of crashing. An older client keeps working when the server adds packets.
- **Packet vocabulary**:
  - Server → client (about 45 types): `CosmeticsInfo`, `SubscriptionSnapshot` (emotes, shared emotes, particle colours, saved colours, pet prefs, server time), `PlayerPresence`, `PlayerCosmeticEquipped`, colour change and save acknowledgements, bonuses, emotes started/stopped, shared (duo) emote request/resolve/start/stop, `OwnershipUpdated`, `CatalogUpdated`, friend requests, group messages (received/edited/deleted), session invites, party (updated, member state, left, invite), `PlayTogether*`, `HostedJoin*`, `PartyPing*`.
  - Client → server: `GetActiveCosmetics`, `Subscribe/UnsubscribePlayers`, `SetEquippedCosmetic`, `SetParticleColor`, `SetCosmeticColors`, `SetPetPreferences`, `PlayEmote`/`StopEmote`, `SharedEmote*`, `SetPartyState`, `Start/CancelPlayTogether`, `PlayTogetherResponse`, `SendPing`/`ClearPing`/`ReplyPing`.
  - Request ids pair acknowledgements with requests. `server_time` lets emotes start in sync (`EmoteServerClock`).
- **Server API** (`ServerApiProtocol`, `OneClientServerApi`): a plugin channel `oneclient:api`, version 1. The client sends a hello (protocol version, client version, MC version). The server can answer `Welcome` and `LobbyScenes(ALLOW|DENY)`, which lets a server forbid the lobby from capturing its world. It uses a tiny hand-written varint/string codec with a 256-byte string cap.
- **Brand**: `MixinClientBrandRetriever` reports `oneclient (fabric)`. A comment notes that some 1.8.9 servers block plain "fabric" because of ViaFabricPlus.

### World hosting without port forwarding (how it works)

Friends join your singleplayer world through Epic Online Services (EOS) peer-to-peer sockets, which do NAT punch-through with relay fallback. Minecraft's own networking still runs, but over a fake Netty channel.

1. **EOS identity.** `EosSdkBridge` wraps the EOS SDK (`gg.sona.eos`; native DLL/SO/DYLIB bundled under `natives/`).
   - It runs on its own tick thread, with a call queue, per-call timeouts and stall detection.
   - `EosConnectAuth` logs in with OpenID: the client asks the PolyPlus backend for an OIDC code (PKCE S256), swaps it for an access token, and passes that to `EOS_Connect_Login`. The result is an EOS ProductUserId (PUID), which is linked to the account through `POST /account/link-puid`.
   - EOS auth expires after an hour, so the client renews the login every 50 min (`P2PSessionManager.authenticate`). `EosNativeSupport` checks CPU features before loading the native. `EosFailureDiagnosis` explains common failures, such as too many open file descriptors.
   - The product, sandbox, deployment and client ids/secret for production and testing are hard-coded in `EosConstants`. EOS treats these as public client credentials.
2. **Hosting.** "Host a world" (`HostWorldManager.hostViaP2P`, or the button that replaces "Open to LAN") works like this:
   - The client calls `SessionsApi.create()`. The session id becomes an EOS socket name (dashes stripped, max 32 characters), and the socket name is reported back to the backend.
   - A pending P2P listener is bound when the integrated server starts. `MixinServerConnectionListener` makes the integrated server also accept an `EosP2PServerChannel`.
   - Game mode, cheats, inviting friends, groups or the whole party, and "private relay" (force relays so peers never see your IP) are options.
3. **Joining.**
   - The guest accepts an invite (from a toast, the social menu, a launch argument `-Dpolyplus.joinInvite=<id>` from the launcher, or a party Play Together).
   - `P2PSessionManager` resolves the host PUID and socket and stores a pending join target.
   - It then opens Minecraft's normal `ConnectScreen` to the placeholder address `127.6.6.6:2`, which "leads to nothing".
   - `MixinConnection` swaps Netty's channel class for `EosP2PChannel` and uses the pending target instead of the IP.
   - If the host does not accept within 15 s, it retries once on the advertised socket. Each join uses a socket with a random suffix, so a quick rejoin never collides with the old connection.
4. **Transport details** (`EosP2PChannel`):
   - A Netty `AbstractChannel` chops the byte stream into 1,169-byte reliable-ordered EOS packets (the EOS MTU is about 1,170).
   - Any gap fails the stream, because a missing byte would desync Minecraft's decoder.
   - Read timeout is 60 s. A host that goes quiet gets a 10 s grace period. Congestion back-pressure comes from the bridge's 16 MB queue with a 4 MB threshold.
   - `MixinServerGamePacketListenerImpl` alerts the host when a guest times out.
5. **Resource pack sharing** (`/polyplus sharepack`):
   - The host zips its packs with fixed entry timestamps, so the SHA-1 stays deterministic. Packs are capped at 100 MB each and 150 MB in total, measured before reading.
   - Joining players are offered the pack (`MixinPlayerManager`) through the URL `http://polyplus-p2p.invalid/polyplus/pack/<sha1>`.
   - On the guest, `MixinClientCommonPacketListenerImpl` rewrites that URL to a local `PackHttpBridge` on `127.0.0.1:<port>`, which streams the file over P2P from the host (`P2PPackTransport`).
6. **Voice and scenes reuse the tunnel.** Simple Voice Chat traffic is bridged through `EosVoicechat*` sockets, and party scene transfers also use P2P. `setVoiceRelay` and `setSceneRelay` force relays for privacy ("Hide My IP in Voice").

### Social, friends, groups, chat
- **Data sources.** `FriendsRepository`, `GroupsRepository` (DMs and group chats with cursor paging, a 200-message cache, optimistic pending ids, mark-read with backoff, toasts), `HiddenConversations`, `PlayerNamesRepository` (UUID → name cache), `PlayerStatusRepository` (online/presence), `SessionsRepository` (world invites and rejoin), `SpecialChatRepository`, and `DiscordLink` (account linking).
- **Global chat** exists but is disabled in code ("global chat is disabled for now").
- **The social overlay** opens with Shift+P. Push events arrive over the WebSocket: `FriendRequestReceived/Updated`, `FriendRemoved`, `GroupMessage*`, `SessionInvite*`.
- **Emoji** (`emoji/`):
  - `:shortcode:` text maps to private-use-area codepoints rendered by a custom font (`font/emoji.json` plus a 1.8 MB atlas).
  - Outgoing chat is converted back to shortcodes (`MixinClientPacketListener`), so servers only ever see ASCII.
  - Display lines are changed only on screen, never in the stored message, so chat-compacting mods still match duplicates (`MixinChatComponent`, `MixinGuiMessage`).
  - There is a picker beside the chat box plus recents.
- **PolyPlus badge** (`PolyPlusBadge`):
  - A private-use glyph from a custom font (`font/badge.json`) is put in front of names in nametags and the tab list for known PolyPlus users. The backend reports who those users are through cosmetics lookups (`CosmeticCatalog.isPolyPlusUser`).
  - Hypixel SkyBlock-style fake-UUID tab entries are matched by name, through a 256-entry LRU.
  - A "badge_gap" font reserves space when the nameplate renderer places the badge itself.

### Party, voice and pings
- **Party** (`PartyRepository`, `Parties`, `PartyPresence`, `PartyJoin`, `PartyNotices`, `PartyErrors`): party state lives on the backend (`/v1/party` plus WebSocket updates). Members publish their location (`SetPartyState`), so others can follow them.
- **Play Together** (`PlayTogether`):
  - The leader picks a destination (a server or a hosted world).
  - Members run a compatibility check: Minecraft version and up to 300 mod ids.
  - A 5 s countdown runs, then everyone joins, with 2 retries and a 45 s timeout.
- **Follow the leader** (`LeaderFollow`, `HostJoinRequests`): cards offer to join the leader's server, or send a join request to a host (60 s lifetime, 15 s cooldown).
- **Voice**: 48 kHz mono, 20 ms frames (960 samples), Opus at 24 kbps through the pure-Java Concentus codec, and a jitter buffer that conceals up to 3 lost frames (`PartyAudio`). There are two transports:
  - `PartyMesh`: P2P over EOS with HELLO/AUDIO/STATE packets. Membership is proven by a backend-signed voice pass (a JWT checked against a JWKS in `VoicePassVerifier`) that is refreshed before it expires.
  - `RtcVoice`: EOS RTC rooms, with exponential backoff and per-peer volume through the RTC API.

  Audio processing on top:
  - Echo cancellation (`EchoCanceller`): hand-written in Kotlin. A partitioned-block frequency-domain adaptive filter (512-point FFT, 240-sample blocks, 20 to 600 ms tail) with foreground and background filters, leak estimation and residual-echo gain.
  - Noise suppression (`NoiseSuppressor`): RNNoise through rnnoise4j, with a dry/wet strength blend. Its speech probability feeds voice-activity detection (VAD), which has a 400 ms hangover and an automatic threshold.
  - Input modes: voice activity, push-to-talk or push-to-mute. Volume per member, input and output gain, a mic monitor (`LocalMonitor`), and spoken join announcements through the game's narrator (`VoiceAnnouncer`).
  - **Proximity mode** (`PartyProximity`): full volume within 4 blocks, linear falloff to the chosen range, and an equal-power stereo pan from the angle relative to the listener's yaw.
  - A soundboard (`party/soundboard`) decodes mp3 and FLAC (`SoundDecoder`), streams clips to the party, and has its own wheel keybind.
  - Linux EOS voice is experimental, and Java Sound can be used instead of OpenAL.
- **Pings** (`ping/`):
  - Middle-click pings a block, a player or a dropped item. A double tap is a second gesture; holding for 350 ms or dragging 7 px opens a ping wheel with ping kinds and reply kinds. Sounds use different pitches for send, receive and reply.
  - On-screen markers are projected with edge clamping (`PingMarkers`, `PingProjection`).
  - Pings travel over the WebSocket to the party: 8 s lifetime, at most 3 per sender, a send limit of 6 per 4 s, and labels and coordinates are sanitised on receipt.

### Cosmetics system and API
- **Types**: capes, wings, gloves, head, feet, back, tails, shoulders, auras, nameplates, effects, event effects, pets, emotes, plus colour palettes and "sets" with bonus effects. For each type the user chooses whose cosmetics to see: everyone, friends, only me, or nobody.
- **Catalog** (`CosmeticCatalog`): definitions are fetched lazily in batches (up to 100 ids, collected for 500 ms). `CatalogUpdated` pushes a version, and the client refetches after random jitter (up to 5 s) so thousands of clients do not hit the backend at once. Unknown ids are retried every 60 s. Variants carry slim/wide skin-model keys.
- **Sync** (`CosmeticSync`):
  - The client subscribes to the players it can see (at most 512 subscriptions, 64 per request), reconciles every 20 ticks and resubscribes every 600 ticks.
  - It applies equip, colour and emote events, then trims caches 1 s after closing the cosmetics screen and 5 s after a player leaves.
  - Asset loads run in the background, one per cosmetic at a time, and the next reconcile applies whatever has finished.
- **Assets** (`CosmeticAssetCache`, `assets/*`):
  - Bundles are zips containing Blockbench/Bedrock geometry, animations, textures, sounds and a manifest. They are addressed by an asset hash and cached on disk, then in memory.
  - Up to 8 parallel downloads, with retries backing off from 5 s to 5 min. A bundle that failed to parse is not retried for the same hash.
  - `AssetArchive` caps the entry count, each entry's size and the total extracted size. It rejects paths that escape the folder (zip-slip) and turns "no space left" errors into an out-of-disk-space message.
  - Capes can be animated vertical sheets. Frame counts come from the PNG height, frame time is clamped to 50 ms to 5 s, and frames are capped at 1024x512.
  - Static capes are uploaded to the GPU once, and the decoded copy is dropped afterwards.
- **Rendering** (`render/*`):
  - Models render through Polyfrost's own `plusrenderer` (a native renderer, `PlusRendererNatives`) per `CosmeticScene`, which handles attachment, animation, colouring and sounds.
  - Physics, motion and sound can each be toggled.
  - Cosmetic sounds go into a dedicated OpenAL pool (`CosmeticSoundPlayer`) with limits and stereo-to-mono downmix.
  - **Adaptive detail** (`DetailBudget`): a smoothed per-frame cost is compared to a 1.5 ms budget. After 15 frames over budget, a "pressure" level rises, which halves the number of full-detail players per step. After 120 frames under 60% of budget, it falls again. Anyone beyond 64 blocks is always minimal detail.
  - Hide head cosmetics when wearing a helmet, and feet cosmetics with boots. First-person hand and effect rendering. Compatibility with WaveyCapes, Iris, Sodium and Entity Model Features.
- **Moments and signals** (`moments/`, `signals/`): event-triggered effects (join, respawn, kill) with a 10 s cooldown. Player state flags (sneaking, sprinting, swimming, in rain, on fire, gliding...) drive animation conditions.
- **Real Mojang skin and cape** (`MojangSkinService`, `MojangCapeService`, `SkinLibrary`, `OutfitLibrary`, `LocalSkinOverride`):
  - They change the actual account skin and cape through the session token.
  - The library remembers the skins each account has worn.
  - A local override shows the new skin until Mojang's texture refreshes.
  - `CapeResolver` decides per `getSkin` call whether a PolyPlus cape or the vanilla cape shows, with a cheap fast path on the render thread.
- **Store** (`BillingService`, `BundleCatalog`, `CosmeticStore`): the marketplace (UI in file 04), checkout through `/v1/checkout/create`, sales, and featured bundles.
- **Emotes** (`emotes/`):
  - An emote wheel; emotes start in sync with the server clock.
  - Duo emotes (request, accept, a placement solver, a "marker ghost" preview of where the partner stands, notices).
  - Context emotes that walk the player to a ledge or anchor before playing.
  - Props attached to the model, and a custom poser, scene and clock.
- **Pets** (`pets/`, modern versions only): a full client-side AI.
  - Behaviour: a brain with goals and steering, senses, A*-like path queue, collision raycasts against the world, owner-relative poses, interactions between pets (pair rules, shared roles, play permissions per friend), and a footprint grid.
  - Rendering: a render hook, plus previews.

### Lobby (the live 3D main menu) - how the "good spot" is captured and shown

This is the most distinctive PolyPlus feature. While you play, it saves small snapshots of nice places. Behind the main menu, it rebuilds one as a real client world and stages your player and party in it.

**1. When to capture** (`LobbyCapture.onClientTick`, `LobbyCaptureGate`, `LobbyCaptureOptions`):
- **Frequency** is configurable (OFF, normal, often). Each setting has a rest period between captures and a first delay of 200 ticks after joining.
- **Singleplayer**: a capture is queued right after the world saves (`MixinMinecraftServer.saveEverything` → `onWorldSaved`), provided the player has been settled for 60 ticks. "Often" also captures on a timer.
- **Multiplayer**: opening the pause screen is the hint ("early screen"). Otherwise a countdown runs.
- **The gate only says "calm"** when:
  - the player has not been in combat for 200 ticks,
  - they are not moving fast (more than 10 blocks over a 20-tick window counts as fast),
  - FPS is at least 20 and has not dropped by 40%.
- **Work is spread across frames.** Each tick spends at most 0.3 ms surveying (`STEP_NANOS`) and only while calm. A job stalled for 600 ticks is abandoned.
- **Blocked** when:
  - the server sent `LobbyScenes DENY`,
  - the user turned capture off for that server,
  - a server resource pack is active. In that case all scenes from this session are deleted, so a server's custom textures never leak into the menu.
- **Manual mode**: "Check this spot" and "Capture this spot" buttons show live progress states (Surveying, Saving, Done with a checklist report).

**2. Survey** (main thread, incremental):
- **Early rejections**: the wrong dimension type (an overworld with a ceiling, no skylight or fixed time, or a non-vanilla dimension), a height outside the world (-64..320 in the overworld, 0..256 elsewhere), or standing above the Nether roof (y > 127).
- **Outdoor survey** (`LobbySurvey`), used when sky light at the feet is at least 10 or in the End:
  - A grid with radius 32 and a step of 2 blocks around the player.
  - Each cell records:
    - the ground height (`MOTION_BLOCKING_NO_LEAVES`, so tree canopies are ignored),
    - the top height (`WORLD_SURFACE`),
    - the surface block identity,
    - whether it is lit,
    - a kind: VOID, WATER, LAVA, BUILT or NATURAL.
  - "BUILT" means a crafted block: planks, stairs, slabs, walls, fences, doors, trapdoors, wool, beds, bricks, glass, stone bricks, cobblestone, lanterns or torches.
- **Room survey** (`LobbyRoom`), used indoors, in caves and in the Nether, or as a retry when the outdoor verdict was CEILING:
  - A grid with radius 20 and a step of 1. For each column it finds the floor (dropping up to 6 blocks or rising 3) and measures headroom up to 16 blocks, light, crafted blocks and a "beauty" score.
  - Pretty cave blocks score: moss 2, azalea 4-5, spore blossom 8, glow lichen 3, dripleaf 3, dripstone 1-3, amethyst 2-5.
  - In the Nether: glowstone and shroomlight 3, fungi 3, vines 2-3, soul fire 3, crying obsidian 2.

**3. Judge** (`LobbySceneScore`, on a low-priority worker thread):
- **Candidate stand spots** sit on a 3-cell step within 20 cells of the player, at most 10 blocks above or below the player's feet.
- **Each candidate must pass**:
  - a "stage" (radius 4) that is at least 55% flat and has at least 40% open sky,
  - a "pad" (radius 8) that is at least 40% flat,
  - a view area (radius 16) that is at least 60% loaded, with at most 8% void, 65% water and 5% lava, and a height standard deviation ("relief") of at most 26.
  - In the End, the spot must also be at least 10 cells from any void edge.
- **Score** (outdoor):
  - flat 30 × flat share
  - \+ sky 15 × sky share
  - \+ variety 20 × min(1, distinct blocks / 14)
  - \+ relief 10 × min(1, relief / 5)
  - \+ builds 20 × min(1, built share / 0.12)
  - \+ lights 8 × min(1, lights / 8)
  - − water 10 × water share
  - − 0.2 per cell of distance from the player.

  The minimum is 34 raw ("DULL" below that), shown to the user as 0-100. Interior and room profiles have their own requirement lists: big enough room, room for the camera, bright enough, not flooded.
- **Picking a view**: the best candidate wins in "BEST" mode. Otherwise `choose()` picks among the accepted candidates at random, weighted by `exp((score - best) / 8)`, so scenes vary without being bad.
- **A human-readable report** lists each requirement as passed, failed or not checked (for example "Open sky", "Solid ground all around", "Scene score of at least N", "Better than your saved scenes here").

**4. Keep or drop** (`LobbySceneStore`):
- At most 4 scenes per world and 16 MB in total.
- A spot within 48 blocks of an existing scene replaces it only if it scores higher ("WEAKER" otherwise). A manual capture keeps a weaker spot as an extra scene.
- Rank = score × 0.5^(age in days / 14), with a floor of 0.3, so fresh scenes are favoured but good old ones survive.
- File names are a SHA-1 of world, x, z, packs, kind and data version. Scenes record the resource pack stack and game version. A scene whose packs are missing, or whose data version is older, is "unusable".
- Favourites, rename, delete, an automatic limit, a choice per server, and party scenes (`SceneTransfer` over P2P, "Share My Captured Scenes With My Party").

**5. Copy** (`LobbySnapshot`):
- The chunks within `min(6, render distance)` of the anchor (at least 4, otherwise "Raise your render distance") are copied section by section. The copy covers 16 blocks below to 48 above the anchor and includes the block palettes, block light, sky light, biomes and block entities. Format version 4; NBT is capped at 64 MB on read.
- **Privacy filter on block entities** (`LobbyPrivacy`): only whitelisted NBT keys are kept.
  - In your own worlds, sign text (`front_text`/`back_text`) is kept.
  - On servers, sign text is dropped, and only geometry-relevant keys remain (patterns, sherds, facing, piston progress).
  - Container contents, names and other data are never saved.
- Encoding and gzip run on the worker thread.
- If you are on the pause or death screen when a capture finishes, the decoded root is handed over in memory, so the menu can show the new scene instantly when you quit.

**6. Show** (`LobbyScene`, `LobbyStage`, `LobbyEntrance`, `LobbySky`, `LobbyMood`, `LobbyTime`, `LobbyPipelines`, `shader/*`, `compat/iris/*`):
- **The world is real, but offline.**
  - `LobbyScene.enter/build` creates a real `ClientLevel` with a dummy `ClientPacketListener` on an offline connection, at Peaceful difficulty.
  - It populates the level by building `LevelChunk`s from the saved sections, then relights them.
  - The vanilla world renderer draws it (`terrainActive()` = "swapped in"), so Sodium, Iris shader packs and Distant Horizons can also apply, each with a dedicated compat mixin.
- **Staging** (`LobbyStage`):
  - It solves where the player and friends stand ("slots") and where the camera goes: it tries 24 yaw candidates, scores backdrop reach up to 72 blocks, and searches open areas within 18 blocks.
  - Foreground plants that block the camera are cleared.
  - Seasonal props are placed: an advent calendar board and gifts in December, plus snow.
- **Avatars** (`LobbyAvatar`, `LobbyFriends`, `PartyScene`):
  - Your player, wearing your cosmetics, runs or drops in along an entrance path (`LobbyEntrance`, with acceleration, braking, jumps and stuck detection).
  - Online friends or party members appear next to you, and their gaze follows the mouse (`LobbyGaze`, a spring).
  - Hovering an avatar shows its name label. You can grab and drop entities (`LobbyGrab`).
- **Life in the scene**: ambience and music per biome and time of day (`LobbyAmbience`, `sounds/lobby/*.ogg`; it mutes while system media is playing via the MediaSession integration, or when the window is unfocused). Cats wander in villages (30% chance), Herobrine appears as a 4% easter egg (`LobbyHerobrine`), plus holograms, particles, flares and a celebration effect.
- **Look**:
  - Custom core shaders (`lobby_terrain` adds a wave reveal), and a post chain with sky, blur, depth of field and a final grade with vignette.
  - Reveal styles (`LobbyReveal`, `LobbyRevealGlsl` rewrites shader-pack GLSL to inject the reveal), plus time-of-day override (`LobbyTime`).
  - Shader-pack bridges keep the reveal working under Iris and Sodium.
- **Fallback and control**:
  - Bundled scenes (`lobby/scenes/*.nbt.gz`: cherry grove, desert village, lush cave, snowy village; 1.8.9 has its own set) are used until you have your own.
  - The main menu FPS limit is configurable; it is unlimited while the lobby is animating.
  - A public `LobbyApi` (`api/lobby`) lets other mods start a session, drive inputs and read state.

### Privacy, consent and security handling
- **Consent gate** (`PrivacyConsent`, `PrivacyGate`, `PrivacyEnforcement`):
  - Every online call first checks `allowsOnlineServices()`. If the ToS or Privacy Policy is declined, the WebSocket, P2P, Sentry, featured servers and cosmetics stay off.
  - Consent is versioned (terms and privacy document versions) and stored in its own JSON during preLaunch.
  - When launched from the OneClient launcher, `LauncherEnvironment` walks up to 6 directories to find the launcher's `settings.json`, `auth.json` and `clusters`, and inherits `accepted_tos_version`.
- **Anti-fingerprinting** (`RichTextPrivacy` plus mixins on `AbstractSignEditScreen`, `AnvilScreen`, `ClientLanguage`):
  - Servers can detect mods by putting translation keys on signs or anvil names and seeing whether the client resolves them.
  - PolyPlus collects every key from the `en_us.json` of risky bundled mods (Debugify and wWaypoints, including their jar-in-jar mods) and shows them unresolved. Where another pack, such as a server pack, also defines the key, it shows that pack's translation, exactly like a client without the mod.
  - It steps aside when ExploitPreventer or OpSec already do this.
- **Untrusted downloads**: the zip limits and zip-slip checks above; size-limited HTTP bodies (`readLimited`); MediaSession-style scheme whitelists; a featured-servers catalogue capped at 1 MB.
- **Crash and telemetry**, all consent-gated:
  - `PolyPlusSentry`: fingerprints by the top 8 frames with mixin hashes normalised, 5 events per signature, 500 tracked signatures, and stalled-thread reports.
  - `PolyPlusCrashLogUploader`: uploads up to 5 logs from earlier runs, from the last 30 days, at most 512 KiB each, deduplicated.
  - `PerfTelemetry`: an opt-in frame-time histogram reported every 5 min.
  - `AfkProfiler`: an opt-in 60 s Spark profile after 3 min AFK in singleplayer. The home path and VM args are scrubbed from the bytes before upload.
- **Session robustness**:
  - `SessionRefresh` and `MixinClientHandshakePacketListenerImpl` catch "invalid session" during a server join, refresh the token and retry automatically ("Automatically Refresh Session").
  - `MicrosoftAuth` is a full in-game Microsoft login for the alt manager: a loopback redirect or device code → Xbox Live → XSTS → `login_with_xbox` → entitlements and profile.
  - `LauncherAccountStore` and `OneLauncherAccounts` read launcher accounts. `CredentialsStore` keeps the stored tokens.
- **Compat that is version-gated** (`PolyPlusMixinPlugin`): compat mixins only apply when the target mod is present and its version starts with the tested prefix. A mod update therefore disables the patch instead of crashing the game.

### Mixins (what they change), grouped
- **client root** (about 60 files):
  - Main menu and title replacement, the in-game screens and pause menu, the LAN → Host World swap (including 26.3 World Options).
  - Server list: featured servers, folders, ping, "recent servers"; connect and disconnect screens with rejoin.
  - Chat emoji and the chat screen picker; tab list badge; window title; screen watermark; framerate limit in menus.
  - Narrator off while muted; the language loader survives malformed lang files in packs; key-capture hooks for keybind UIs.
  - Loading and level-loading screen progress; crash and system report enrichment (failing detail suppliers print stack traces).
  - Resource pack folder and name fixes; options and controls buttons (raw input, sensitivity converter).
- **access/** (73 accessors and invokers) open private fields for the above.
- **cosmetics/** (17): player renderer and model hooks (`MixinAvatarRenderer`, `MixinPlayerModel`, cape layer, model-part scale, first-person arms), cosmetic sound pools, wearer jump sync, emote layer pose.
- **lobby/** (37): camera FOV and pose, fog, sky colour, light texture, shader manager and pipelines, the chunk renderer, the loading overlay, music manager, sound engine gating, and overrides with priority to beat VulkanMod's `@Overwrite` of `RenderType.draw`.
- **nameplate/** (20): custom nameplate materials and shader-pack interop, deferred name tags, sneak alpha, text display tags.
- **network/** (6): the P2P channel swap, the server listener, pack URL rewrite, pack offer and timeout alerts.
- **pause/** (4): the pause-screen player preview camera, culling, hand and renderer.
- **pets/** (3), **ping/** (6), **privacy/** (3), **signals/** (2), **emotes/** (1).
- **compat/** (about 50) for Argentum/Celeritas, BetterF3, Blur, Cloth Config (null-file fix), ConfirmDisconnect, Distant Horizons, DynamicFPS, EntityCulling, Essential partner button, EuphoriaPatcher, EvergreenHUD media, Fabric networking, Fullbright, Hotwire, Iris, LambDynLights, MountOpacity, OneConfig, PolyBlur, PolyHitbox, PolyTime, Polytone, RenderScale, Sodium, SoundFix, SpatialGUI, Simple Voice Chat, WaveyCapes and wWaypoints.
  - Example: the wWaypoints compat forces Hypixel's opt-out from waypoint features on the client, because Hypixel does not send it.

### Other features (non-GUI)
- **Mod health**:
  - `BadMods`: a curated remote list matched by Modrinth hash or id, with alternatives suggested.
  - `JvmAdvisor`: RAM analysis covering heap vs host RAM, live set, GC spikes, swap and pressure signals per OS. Thresholds: 2 GB reserved for the system, ZGC only with at least 12 cores and 8 GB heap.
  - `StartupTimeNotice`, and `ModpackDiff` against the OneClient Modrinth pack. It never downloads the .mrpack, because that would inflate download counts.
- **First-launch defaults**: `DefaultSettings`, `ModConfigDefaults`, `DefaultModOrder`, `GenericModNames` (renames confusing mod names in the list), `BlockHighlightPresets`, and `AdaptiveBlurDefaults` (measures FPS for 5 s and sets blur quality from the headroom over the monitor refresh rate).
- **Input**: `SensitivityConverter` reads the Windows pointer speed from the registry and computes the equivalent raw-input sensitivity. `PylonRawInput` covers 1.8.9.
- **Replays** (`compat/replay`): lists Replay Mod and Flashback recordings, with recording state, for the lobby Replays page.
- **Stats** (`stats/`): local play sessions (where and how long, kept for 14 days) and vanilla stat tallies for the stats page.
- **Events** (`events/`): seasonal events with daily slots, streaks and rewards, and a themed accent.
- **Featured servers** (`featured/`): a remote campaign list with outline styles (solid or rainbow), a cache envelope and dismissals, and server folders in the multiplayer list.

## A2. OneClient (title screen only)
OneClient is a tiny mod with only the PolyPlus menu, for users who do not install PolyPlus. It targets 26.3 Fabric and needs OneConfig and FLK.

- **Replacement mechanism** (three layers):
  - `MixinGui` wraps `setScreen`, so any request for `TitleScreen` (or `null` with no player) opens `OneClientMenuScreen` instead, unless that menu is already open.
  - `MixinTitleScreen` wraps `init` to catch a TitleScreen that was created anyway.
  - `MixinGameRenderer` forces a background blur radius of 7 only while the menu is open.
  - One config switch, "Vanilla Main Menu", and a corner button turn the replacement off.
- **Layout** (Compose through PolyCompose and OneConfig UI components):
  - Designed on a 1240×720 canvas. Scale = min(guiScale / 2 × 0.88, contain-fit), and a custom `LocalDensity` scales everything.
  - Centre column, 440 dp wide: a 96 dp logo and the "ONECLIENT" wordmark (Outfit Bold, 42 sp, 2.5 sp letter spacing), each with a 3 dp offset shadow at 20% alpha.
  - Glass-style pill buttons, 14 dp apart: Singleplayer, Multiplayer, Realms (only if `allowsRealms()`), and Settings plus Mods side by side.
  - Top right: glass icon buttons for the vanilla menu, fullscreen (hidden on macOS) and Quit (red "danger" style) with tooltips.
  - Footer: the logo and "ONECLIENT   Fabric <mc version>" on the left; "Copyright Mojang AB. Do not distribute!" on the right at 60% alpha with a text shadow.
  - Pixel-art icon swaps come from OneConfig's Minecraft icon set.
- **Background** (`MenuBackgroundPass`): a vanilla panorama, then a 10% dark flat tint, a bottom gradient up to 25%, and four soft blue (#1878F1) radial glows at fixed relative positions with smoothstep falloff. The menu renders continuously and does not close on Escape.

## A3. VanillaHUD (every element, settings, demo data)
VanillaHUD makes each part of the vanilla HUD a movable, scalable OneConfig HUD element. It supports 1.8.9 (Ornithe) and 1.21.1 to 26.3 (Fabric).

**Core trick: capture and replay instead of reimplementing.**
- `DrawCaptureMixin` wraps every `GuiGraphics` primitive: sprites, blits, nine-slice, tiled, fills, scissor, items and text.
- While a vanilla element (for example `renderHotbar`) runs, its draws are recorded into a per-element layer (`HudCapture`). Then they are replayed inside the element's Compose HUD box with the user's position, scale, rotation and background.
- Because vanilla code still runs, other mods' injections into it keep working. A draw that cannot be replayed passes through normally.
- `ForeignTransform` and `ForeignAttribution` detect when another mod moves or scales a HUD element, name that mod from the mixins merged into the draw, and cancel it so the user's box wins. "Ignore position/scale from other mods" switches are on each element.
- Per-element caches (`measureOnce` keyed by content hashes) and "redraw only when content changes" gave the large speed-ups in 3.5.14 and 3.5.15.
- There are compat hooks for Gnetum (HUD split into passes), Noxesium, SkyHanni and SkyCubed tab lists, Polytone XP colour and SoundFix captions.

**Base options on every element** (`VanillaHud`/`HudStyle`): position, scale, text style, background (colour, radius, padding, border), shadow, the two "ignore other mods" switches, default anchors (status bars follow the hotbar, the subtitle follows the title), rotation by quarter turns, and mirroring for rotatable elements.

**Elements and their own settings:**
- **Hotbar** (rotatable): Side (Top/Bottom/Left/Right dock; Left and Right rotate a quarter turn with icons kept upright), Reverse Direction, Animation (the selection highlight slides between slots).
- **Health**: Alignment, Animation (damage/heal flash), Hardcore Hearts (Default / Always Hardcore / Always Regular).
- **Armor**: Alignment.
- **Hunger**: Alignment, Animation (shake). Mount health shows in place of hunger.
- **Air**: Alignment.
- **Experience Bar** (rotatable): Overlay Locator Bar (draw waypoints over the bar instead of replacing it).
- **Experience Level** (rotatable): text options; the colour follows Polytone.
- **Action Bar**: Use Jukebox Rainbow Timer Color.
- **Held Item Tooltip**: Fade Out, Instant Fade, plus an included text/background group.
- **Title** and **Subtitle** (separate elements; `TitlePass` runs the vanilla draw once per element): Instant Fade, Auto Scale (shrink to the screen width).
- **Scoreboard**:
  - Show Score Points (always, or hidden when consecutive), Hide Repeating Scores, Score Points Color.
  - Scoreboard Title, Persistent Scoreboard Title, Title Background Color.
  - Image background (a PNG file) with Stretch/Fill/Fit/Crop, and Keep Background Colour.
- **Tab List**:
  - Tab Player Limit, Mode (Held/Toggle), Animation and Animation Duration, Fix TabList Entry Width.
  - Show Header, Show Footer, Show Self At Top, Show Player's Head, Show 3D Heads, Show Player's Ping.
  - Use Number Ping, Ping Text (Small/Full), Hide False Ping (0/1 on Hypixel).
  - Six ping colours: 0-75, 75-145, 145-200, 200-300, 300-400, 400+.
  - Tab Widget Color, Header and Footer Background Color.
  - Heads are cached as one image per player.
- **Boss Bar**: Render Text, Render Health, Smooth Health and Lerp Speed (1-1000 ms), Bar Position (0-100 under wide text).
- **Status Effects** (Fabric only): the box sizes from the count of beneficial and harmful effects. Rows re-centre by screen third, and timer mods follow the moved rows.
- **Closed Captioning**: a text colour with chroma, a background (default 0xCC000000), a shadow, sized from the widest caption; supports SoundFix on 1.8.9.

**Demo data used in the editor** (`DemoData`, shown only when an element has nothing live to show):
- Scoreboard "VanillaHUD" in yellow: Kills 7 (green), Deaths 2 (red), K/D 3 (aqua), Coins 1337 (gold), Rank 1 (light purple).
- Effects: Regeneration, Fire Resistance, Night Vision, Water Breathing, Poison.
- Hotbar: diamond sword, diamond pickaxe, bow, apple.
- Boss bar: "Boss Bar", pink, 67%.
- Five subtitles placed around the player: Skeleton rattles, Zombie groans, Footsteps, Squid swims, Splashing.
- 1.8.9 tab header "Tab List" and footer "VanillaHUD".

**Other**:
- `HudConfigMigrator` upgrades old configs per profile.
- `ForceDefaultPosition` resets stranded bars once.
- `VanillaHudApi` lets a mod opt an element out ("draw as vanilla").
- `MixinTest` audits all mixins without launching the game. `TitlePositionTest` (2,700 lines) checks placement maths.

## A4. MediaSession (Apache-2.0, reusable with attribution)
A small JVM library that reads and controls the operating system's "now playing" session without a helper exe. Its dependencies are Gson and JNA.

- **API**:
  - `MediaService.acquire()`/`release()` (reference-counted).
  - `current: MediaInfo?` and `art: ByteArray?`.
  - `send(Previous|Toggle|Next)`.
  - `sources` (substring filter on the player id), `isSupported()`.
- **Polling**: once a second on one daemon thread. A "generation" counter discards results that arrive after `release()`. Commands run on the same thread and trigger an immediate re-poll.
- `MediaInfo.positionAt(now)` extrapolates the position from `sampledAtMs`, so the UI ticks smoothly between polls. `displayTitle` strips "Artist - " from video-style titles. `playerName` maps ids (Spotify, Edge, Chrome, Firefox, Brave, VLC, foobar2000, AIMP...; Chromium/CEF hosts map to "").
- **Backends**:
  - **Windows**: WinRT `GlobalSystemMediaTransportControlsSessionManager`, called directly from JNA by COM vtable slot index.
    - It uses `RoInitialize`, `RoGetActivationFactory`, HSTRING helpers and `CreateStreamOverRandomAccessStream` for thumbnails.
    - Async operations are polled until they complete (2 ms sleeps, 2 s timeout).
    - Thumbnails are read in 64 KB chunks up to 4 MiB and cached per (title|artist|album), with 5 attempts.
    - Timeline positions are extrapolated from the WinRT `LastUpdatedTime` (FILETIME).
    - It picks the playing session first, otherwise the last active one.
  - **Linux**: its own minimal D-Bus client over `UnixDomainSocketAddress`, with AUTH EXTERNAL using the hex uid and full marshalling.
    - It reads the MPRIS `org.mpris.MediaPlayer2.*` players, rediscovering every 30 s or on `NameOwnerChanged`.
    - It calls `GetAll` and maps the xesam metadata.
  - **macOS**: bundles ungive's `mediaremote-adapter` (a Perl script and a framework zip), extracts it once to a SHA-256-keyed folder in `~/Library/Caches`, and streams JSON from `/usr/bin/perl adapter stream --micros --debounce=100`. It merges partial updates and decodes base64 artwork. It gives up after 3 failed streams, with a backoff from 1 s to 60 s.
- **Cover art**: http, https and file URLs only, 3 s timeout, 4 MiB cap, retry backoff from 2 s to 60 s, and the `ByteArray` identity stays stable so it can key a texture cache.
- **Colour extraction** (`ArtColors`):
  - `averageColor()`: the plain mean.
  - `vividColor()`: samples a 24×24 grid. Each pixel is weighted by (saturation as max−min)², so colourful pixels dominate.
  - If the total weight is below 2 (a mostly grey cover), it falls back to the plain average.
  - The result is scaled up until its brightest channel is 170, so text on it stays readable.
- **Lyrics** (`LyricsService`):
  - Fetched in the background, keyed by title + artist + length, and cheap to call every tick. Failures retry after 30 s.
  - Providers, in order: **lrc.red** (search → ISRC → `.lyricsfile.yaml`), **lrclib.net** (scored search), **KuGou** (search, then download a KRC file that is XOR-decrypted with a fixed key and inflated).
  - **Ranking**:
    - If the title says "clean", "edited" or "radio edit", clean lyrics are preferred; otherwise explicit or word-synced ones.
    - A perfect result (preferred and word-synced) ends the search early.
    - lrclib scoring: synced +1000, word-sync +2000, artist match +300, exact title +100, −20 per second of duration difference; anything more than 8 s off is rejected.
  - **Query cleanup**: `cleanTitle()` strips "(Official Video)", "[Remastered 2011]", "- Radio Edit", "feat." and similar. Artists are split on ", ", " & ", " x ", " feat. ". "- Topic" and "VEVO" suffixes are removed. "A - B" titles are also tried as (title B, artist A).
  - **Parsers**: LRC (with enhanced `<mm:ss.xx>` word tags), KuGou KRC (credit and header lines filtered), and Lyricsfile YAML.
  - **Word-timing estimation** (`LyricsTiming`) when only line timing exists:
    - Syllables are counted from vowel groups. Commas add 0.8 of a beat of pause, full stops 1.3, and the last word is held for 1 extra beat.
    - The song's pace is the 30th-percentile beat length across lines, clamped to 110-650 ms.
    - Singing fills at most 92% of the line, and 35% of any extra time is spread over the words.
- **Tests** cover LRC/KRC/YAML parsing, MediaInfo, and the Linux and macOS parsing.

## A5. Notable design decisions (all four repos)
1. **One codebase across versions with Stonecutter comments** (`//? if >= 1.21.10 {`). TurtMod already does this.
2. **Fail-soft everywhere**: `step{}` init, `runCatching` per backend, version-gated compat mixins, unknown packets tolerated, and a malformed lang file in a pack does not break loading.
3. **Consent before any network use**, enforced at a single gate, and inheritable from the launcher.
4. **Reuse vanilla's own code paths** instead of reimplementing them: VanillaHUD replays vanilla draws, the lobby uses a real `ClientLevel` and world renderer, and hosting reuses `ConnectScreen` with a fake address.
5. **Budgets and back-pressure**: 0.3 ms survey slices, a 1.5 ms cosmetic detail budget, capture only when "calm", and capped queues.
6. **Privacy by construction**: a whitelist for scene NBT, sign text dropped on servers, scenes purged when a server pack is used, relays to hide IPs, home paths scrubbed from profiles, emoji sent as ASCII shortcodes.
7. **Explain rejections to users**: the scene checklist report, `EosFailureDiagnosis`, the status-page hint on disconnect, and toasts only after 15 s.

---

# Part C - Ideas for TurtMod (ranked, ideas only)

TurtMod context: a Fabric 1.21.11 PvP/QoL mod with about 60 modules, a HUD editor, a media player on a helper exe, a skin/cape changer and a server list.

1. **Replace (or back up) the media helper exe with MediaSession.** It is Apache-2.0 and pure JVM (WinRT via JNA, D-Bus, macOS adapter). That removes the exe from the Modrinth review problem and adds Linux and macOS support. Keep the exe as a fallback; add a NOTICE file.
2. **Album-art accent colour** for the media player and HUD gradients. Use the "vivid colour" approach: saturation²-weighted grid sampling, a grey fallback, and a lift to a readable brightness. It matches the user's "gradients everywhere" taste.
3. **Synced lyrics line in the media HUD**, with providers lrclib and lrc.red, and syllable-estimated word highlighting when only line timing exists. Make it optional and off by default, and cache per track.
4. **Position extrapolation** (`positionAt(now)` from a sampled timestamp) so the progress bar is smooth even with 1 s polling.
5. **HUD editor demo data**: show realistic sample content (a scoreboard with K/D and coins, effects, a boss bar, a hotbar) only for elements that are empty right now. This fixes "I can't see where my HUD goes" without faking live data.
6. **Vanilla HUD elements as movable modules** (hotbar, health, hunger, armour, XP, title, subtitle, action bar, scoreboard, tab list, boss bar, effects). Do it the clean way: wrap the vanilla render call in a pose transform. Reimplementing is fragile and breaks other mods.
7. **Tab list upgrades** for PvP: number ping with six colour ranges, hide fake 0/1 ping, self at top, player limit, hold/toggle mode, and an open/close animation.
8. **Scoreboard options**: hide red numbers (always, or when consecutive or all the same), a persistent title, background colour or image with Fit/Fill/Crop, and a text shadow.
9. **Detect other mods moving the same HUD** and tell the user which mod it is (attribute through the mixin owner), with an "ignore other mods' position" switch per element.
10. **Version-gated compat mixins**: apply a compat mixin only when the target mod's version matches the tested prefix, so updates degrade gracefully. That would have prevented past VulkanMod-style crashes.
11. **Anti-fingerprint translation guard**: render TurtMod's own translation keys unresolved on signs and anvils, so servers cannot detect the mod through translatable text. This is very relevant for PvP servers that ban clients.
12. **Session auto-refresh on "invalid session"** when joining a server: refresh and retry instead of a disconnect screen. It pairs with the existing account and skin features.
13. **Skin library per account**: remember every skin applied through the skin changer, with one-click re-apply and a local override until Mojang refreshes. TurtMod already has presets; add the "history" view.
14. **Problematic-mod warning list**: a small curated JSON of known-bad mods for the FPS modpack (VulkanMod conflicts and others), matched by Modrinth hash, with alternatives. TurtMod already diagnosed this pain point.
15. **RAM and JVM advisor toast**: warn if -Xmx is too low or too high for the machine's RAM, or if GC spikes appear. It is invisible performance help, which fits "no low-end mode".
16. **Calm-gated background work**: run heavy tasks (skin/texture baking, gallery thumbnails) in time slices of a few hundred microseconds, and only when the player is not in combat or moving fast. This removes stutter mid-fight.
17. **Adaptive detail budget** for expensive visuals (cape physics, particles, nametag effects): measure milliseconds per frame and step detail down or up with hysteresis instead of a user setting.
18. **Sensitivity converter**: read the Windows pointer speed and suggest the matching Minecraft sensitivity for raw-input users. Small, PvP-relevant, no networking.
19. **Main-menu FPS limit and a better title screen**: cap FPS on the menu, and give the menu a clean branded layout (logo, wordmark with a soft shadow, glass pill buttons, corner window buttons, a soft radial glow over the panorama). The ideas fit the planned OneClient-style redesign; build it with TurtMod's own UI code.
20. **Optional "scene capture" main-menu backdrop**: a lightweight version of the lobby. Save a screenshot-style panorama (not chunks) of a nice spot, chosen with a few simple rules (open sky, flat ground, not in combat, server pack not active), and show it behind the TurtMod menu. Bigger effort; only if the user wants it.

---

# Part B - Every file, one line each (1,386 files)

Format: `path` (line count where useful) - what it does. Paths are relative to each repo root. PolyPlus GUI packages are excluded here (see 04-polyplus-gui.md).

## B1. OneClient, VanillaHUD, MediaSession (181 files)


**OneClient/**

- `.gitignore` - Git ignore rules.
- `build.gradle.kts` - Build script: loom/ornithe setup, dependencies, shading/relocation, publishing.
- `CHANGELOG.md` - Release changelog.
- `CONTRIBUTING.md` - Contribution guidelines.

**OneClient/gradle/wrapper/**

- `gradle-wrapper.jar` - Gradle wrapper bootstrap jar.
- `gradle-wrapper.properties` - Gradle wrapper version/distribution URL.

**OneClient/**

- `gradle.properties` - Gradle/mod properties (version, JVM args).
- `gradlew` - Gradle wrapper launcher (POSIX).
- `gradlew.bat` - Gradle wrapper launcher (Windows).
- `LICENSE.md` - License text (GPL-3.0).

**OneClient/mappings/**

- `feather-overrides.tiny` - Mapping overrides for 1.8.9 Feather mappings.

**OneClient/**

- `README.md` - Project readme / feature list.
- `settings.gradle.kts` - Gradle settings: plugin repos, Stonecutter version matrix include.

**OneClient/src/main/java/org/polyfrost/oneclient/mixin/**

- `MixinGameRenderer.java` (35 lines) - Forces menu background blur radius 7 while the OneClient menu screen is open (ModifyExpressionValue on Options.getMenuBackgroundBlurriness).
- `MixinGui.java` (41 lines) - Wraps Gui/Minecraft.setScreen: any request to open TitleScreen (or null with no player) is swapped for OneClientMenuScreen unless already open.
- `MixinTitleScreen.java` (49 lines) - Wraps TitleScreen.init so the vanilla title screen immediately replaces itself with the OneClient menu; 1.8.9 branch also clears the default framebuffer (Argentum compat).

**OneClient/src/main/kotlin/org/polyfrost/oneclient/gui/**

- `MainMenuReplacement.kt` (30 lines) - Small facade: enabled() = !useVanillaMainMenu, alreadyOpen(), create(), open() via OneConfigScreens.
- `MenuBackgroundPass.kt` (90 lines) - Draws the panorama overlay on a canvas: 10% dark flat tint, bottom vertical gradient, four soft blue radial "glow spots" with smoothstep falloff (12 stops).
- `OneClientMenuScreen.kt` (443 lines) - The Compose (PolyCompose) title screen: logo + ONECLIENT wordmark with drop shadow, glass pill buttons (Singleplayer/Multiplayer/Realms/Settings/Mods), top-right window buttons (vanilla menu, fullscreen, quit), footer with platform label and Mojang copyright; scales to a 1240x720 design canvas by GUI scale.

**OneClient/src/main/kotlin/org/polyfrost/oneclient/**

- `OneClientConfig.kt` (17 lines) - OneConfig config with one switch: "Vanilla Main Menu".
- `OneClientEntrypoint.kt` (9 lines) - Client entrypoint; just preloads OneClientConfig.

**OneClient/src/main/resources/assets/oneclient/mainmenu/font/**

- `Outfit-Bold.ttf` - Outfit Bold font for the branded wordmark.

**OneClient/src/main/resources/assets/oneclient/mainmenu/**

- `footer-logo.svg` - UI icon (footer-logo).
- `globe-01.svg` - UI icon (globe-01).
- `logo.svg` - UI icon (logo).
- `maximize-02.svg` - UI icon (maximize-02).

**OneClient/src/main/resources/assets/oneclient/mainmenu/minecraft/**

- `minecraft-block.svg` - UI icon (minecraft-block).
- `user-01.svg` - UI icon (user-01).

**OneClient/src/main/resources/assets/oneclient/mainmenu/**

- `minecraft-block.svg` - UI icon (minecraft-block).
- `settings-02.svg` - UI icon (settings-02).
- `settings-04.svg` - UI icon (settings-04).
- `user-01.svg` - UI icon (user-01).
- `users-01.svg` - UI icon (users-01).
- `x-close.svg` - UI icon (x-close).

**OneClient/src/main/resources/**

- `fabric.mod.json` - Mod metadata; depends on OneConfig v1 and FLK; breaks PolyPlus (which has the same menu).
- `icon.png` - Mod icon.
- `mixins.oneclient.json` - Mixin config listing the three OneClient mixins.

**OneClient/**

- `stonecutter.gradle.kts` - Stonecutter multi-version controller (active version, chiseled tasks).
- `stonecutter.properties.toml` - Per-Minecraft-version properties (mappings, deps versions) for Stonecutter.

**VanillaHUD/.github/images/**

- `hotbar.gif` - README demo GIF.
- `hud-editor.gif` - README demo GIF.
- `scoreboard.gif` - README demo GIF.
- `tab-list.gif` - README demo GIF.

**VanillaHUD/.github/workflows/**

- `gradle.yml` - CI build workflow.
- `mod_project_integration.yml` - CI workflow that adds issues/PRs to the org project board.

**VanillaHUD/**

- `.gitignore` - Git ignore rules.
- `build.gradle.kts` - Build script: loom/ornithe setup, dependencies, shading/relocation, publishing.
- `CHANGELOG.md` - Release changelog.

**VanillaHUD/config/detekt/**

- `detekt.yml` - Detekt (Kotlin lint) config.

**VanillaHUD/gradle/wrapper/**

- `gradle-wrapper.jar` - Gradle wrapper bootstrap jar.
- `gradle-wrapper.properties` - Gradle wrapper version/distribution URL.

**VanillaHUD/**

- `gradle.properties` - Gradle/mod properties (version, JVM args).
- `gradlew` - Gradle wrapper launcher (POSIX).
- `gradlew.bat` - Gradle wrapper launcher (Windows).
- `LICENSE` - License text.

**VanillaHUD/mappings/**

- `feather-overrides.tiny` - Mapping overrides for 1.8.9 Feather mappings.

**VanillaHUD/**

- `README.md` - Project readme / feature list.
- `settings.gradle.kts` - Gradle settings: plugin repos, Stonecutter version matrix include.

**VanillaHUD/src/main/java/org/polyfrost/vanillahud/mixin/access/**

- `IAnimatedTexture.java` (29 lines) - Mixin into net.minecraft.client.renderer.texture.SpriteContents$AnimatedTexture | Accessor:frames,frameRowSize,interpolateFrames | declares IAnimatedTexture
- `IAnimationState.java` (26 lines) - Mixin into net.minecraft.client.renderer.texture.SpriteContents$AnimationState | Accessor:frame,subFrame | declares IAnimationState
- `IBossHealthOverlay.java` (29 lines) - Mixin into BossHealthOverlay.class | Accessor:events | 1.8.9 drives its single boss bar from static state on BossBar rather than a map of events, | declares IBossHealthOverlay
- `IFrameInfo.java` (24 lines) - Mixin into net.minecraft.client.renderer.texture.SpriteContents$FrameInfo | Accessor:index,time | declares IFrameInfo
- `IGui.java` (73 lines) - Mixin into Hud.class | Accessor:title,subtitle,titleTime,overlayMessageString,overlayMessageTime,toolHighlightTimer,lastToolHighlight,subtitle | declares IGui
- `IPlayerTabOverlay.java` (44 lines) - Mixin into PlayerTabOverlay.class | Accessor:header,footer,PLAYER_ORDERING; Invoker:getPlayerInfos,getNameForDisplay | declares IPlayerTabOverlay
- `ISubtitle.java` (24 lines) - Mixin into net.minecraft.client.gui.components.SubtitleOverlay$Subtitle | Accessor:text | 1.8.9 has no subtitles, so this has no target there | declares ISubtitle
- `ISubtitleOverlay.java` (29 lines) - Mixin into SubtitleOverlay.class | Accessor:audibleSubtitles,subtitles | 1.8.9 has no subtitles, so this has no target there | declares ISubtitleOverlay
- `IWindow.java` (23 lines) - Mixin into Window.class | Accessor:guiScaledWidth,guiScaledHeight | declares IWindow

**VanillaHUD/src/main/java/org/polyfrost/vanillahud/mixin/**

- `CaptureColorMixin.java` (41 lines) - Mixin into GlStateManager.class | Inject:color4f,enableBlend,disableBlend,matrixMode | only 1.8.9 needs this hook, see DrawCaptureMixin | declares CaptureColorMixin
- `CaptureFontMixin.java` (62 lines) - Mixin into Font.class | ModifyVariable:draw; Inject:draw; ModifyReturnValue:width | declares CaptureFontMixin
- `CaptureItemMixin.java` (35 lines) - Mixin into ItemRenderer.class | WrapMethod:renderGuiItem,renderGuiItemDecorations | only 1.8.9 needs this hook, see DrawCaptureMixin | declares CaptureItemMixin
- `CaptureSwapMixin.java` (55 lines) - Mixin into Gui.class | Inject:extractRenderState,extractGui,render | declares CaptureSwapMixin
- `CaptureTextureMixin.java` (33 lines) - Mixin into TextureManager.class | Inject:bind,reload | only 1.8.9 needs this hook, see DrawCaptureMixin | declares CaptureTextureMixin

**VanillaHUD/src/main/java/org/polyfrost/vanillahud/mixin/compat/soundfix/**

- `ISubtitleEntry.java` (14 lines) - Mixin into io.github.moehreag.soundfix.subtitles.SubtitlesHud$Subtitle | Accessor:text | declares ISubtitleEntry
- `ISubtitlesHud.java` (31 lines) - Mixin into io.github.moehreag.soundfix.subtitles.SubtitlesHud | Accessor:audibleSubtitles,subtitles,showSubtitles; Invoker:onPlaySound | declares ISubtitlesHud
- `SubtitlesHudMixin.java` (59 lines) - Mixin into io.github.moehreag.soundfix.subtitles.SubtitlesHud | WrapMethod:render; ModifyExpressionValue:render | declares SubtitlesHudMixin

**VanillaHUD/src/main/java/org/polyfrost/vanillahud/mixin/**

- `DrawCaptureMixin.java` (392 lines) - Wraps every GuiGraphics draw primitive (blitSprite, innerBlit, nine-slice, tiled, fill, scissor, item, text) to feed HudCapture while an element is recording.

**VanillaHUD/src/main/java/org/polyfrost/vanillahud/mixin/editor/**

- `GuiEditorMixin.java` (629 lines) - Swaps live values for demo values while the HUD editor is open (health, food, hotbar, xp, boss bars, selected item name) so empty HUDs preview.
- `PlayerTabOverlayMixin.java` (83 lines) - Mixin into PlayerTabOverlay.class | ModifyReturnValue:getPlayerInfos; ModifyExpressionValue:render | out from a method of its own, so the demo list goes in where that sorted copy is produced. | declares PlayerTabOverlayMixin
- `SubtitleOverlayMixin.java` (86 lines) - Mixin into SubtitleOverlay.class | WrapMethod; ModifyExpressionValue | declares SubtitleOverlayMixin

**VanillaHUD/src/main/java/org/polyfrost/vanillahud/mixin/elements/**

- `BossHealthOverlayMixin.java` (237 lines) - Mixin into BossHealthOverlay.class | Inject; WrapMethod:render,renderBossBars; WrapOperation:renderBossBars; ModifyExpressionValue | declares BossHealthOverlayMixin
- `GuiMixinActionBar.java` (204 lines) - Mixin into Hud.class | Inject:render; WrapMethod:renderOverlayMessage; ModifyExpressionValue:render; WrapOperation:render | declares GuiMixinActionBar
- `GuiMixinAir.java` (71 lines) - Mixin into Hud.class | Inject:renderPlayerHealth; WrapMethod:renderAirBubbles | declares GuiMixinAir
- `GuiMixinArmor.java` (41 lines) - Mixin into Hud.class | WrapMethod:renderArmor | declares GuiMixinArmor
- `GuiMixinClosedCaptions.java` (171 lines) - Mixin into SubtitleOverlay.class | WrapMethod:render; Inject; ModifyExpressionValue; WrapOperation | declares GuiMixinClosedCaptions
- `GuiMixinExperienceBar.java` (79 lines) - Mixin into Hud.class | WrapMethod:renderExperienceBar; WrapOperation:renderXpBar | replaces it while riding, so each draw gets its own transform to let the two elements | declares GuiMixinExperienceBar
- `GuiMixinExperienceLevel.java` (40 lines) - Mixin into Hud.class | WrapMethod:renderExperienceLevel | declares GuiMixinExperienceLevel
- `GuiMixinHealth.java` (91 lines) - Mixin into Hud.class | WrapMethod; ModifyVariable; ModifyExpressionValue:renderStatusBars | declares GuiMixinHealth
- `GuiMixinHeldItemTooltip.java` (179 lines) - Mixin into Hud.class | WrapMethod:renderSelectedItemName; ModifyExpressionValue:renderSelectedItemName; WrapOperation:renderSelectedItemName | ~ if >=26.2 'Gui' -> 'Hud' | declares GuiMixinHeldItemTooltip
- `GuiMixinHotbar.java` (273 lines) - Hotbar element: wraps renderHotbar into the HUD transform, animated selection highlight, side docking with upright icons, demo items.
- `GuiMixinHunger.java` (61 lines) - Mixin into Hud.class | WrapMethod:renderFood; ModifyExpressionValue | 1.8.9 shakes the food icons from inside renderStatusBars, where the call cannot be told | declares GuiMixinHunger
- `GuiMixinLocatorBar.java` (160 lines) - Mixin into Hud.class | WrapOperation; ModifyExpressionValue:nextContextualInfoState | if (bar instanceof LocatorBarRenderer && !HudCapture.locatorDrawn) HudCapture.skipped(hud, 1); | declares GuiMixinLocatorBar
- `GuiMixinMountHealth.java` (39 lines) - Mixin into Hud.class | WrapMethod:renderVehicleHealth | declares GuiMixinMountHealth
- `GuiMixinScoreboard.java` (439 lines) - Scoreboard element: hide/colour score numbers (always/consecutive/same), title toggles, persistent title, background colour/image, shadow.
- `GuiMixinStatBars.java` (156 lines) - Mixin into Hud.class | ModifyExpressionValue; ModifyVariable; ModifyArg | declares GuiMixinStatBars
- `GuiMixinStatusEffects.java` (93 lines) - Mixin into Hud.class | Inject:extractEffects; WrapMethod:renderEffects | declares GuiMixinStatusEffects
- `GuiMixinTabList.java` (131 lines) - Mixin into Hud.class | WrapMethod:renderTabList; ModifyExpressionValue:render; WrapOperation:render | declares GuiMixinTabList
- `GuiMixinTitle.java` (357 lines) - Title/subtitle as two separate elements (TitlePass runs vanilla draw once per element), instant fade, auto-scale to screen width.
- `LerpingBossEventMixin.java` (39 lines) - Mixin into LerpingBossEvent.class | Inject:getProgress; ModifyExpressionValue:getProgress | declares LerpingBossEventMixin
- `LocatorBarMixin.java` (46 lines) - Mixin into LocatorBar.class | Inject:extractRenderState,render | @Inject(method = "render", at = @At("HEAD")) | declares LocatorBarMixin
- `PlayerTabOverlayMixin.java` (682 lines) - Tab list rework: player limit, self-at-top, number ping with 6 colour ranges, hide fake ping, hide header/footer/heads/ping, 3D hat heads, cached head images, background colours, width fix, animation.
- `TextShadowMixin.java` (78 lines) - Mixin into GuiGraphicsExtractor.class | ModifyVariable:text,drawString | argument rather than a context flag, so the option has no effect there yet | declares TextShadowMixin

**VanillaHUD/src/main/java/org/polyfrost/vanillahud/mixin/**

- `GuiFrameMixin.java` (43 lines) - Mixin into Hud.class | Inject:render,extractRenderState | 1.8.9 starts the frame in GuiEditorMixin's render wrapper | declares GuiFrameMixin
- `ScoreboardRevisionMixin.java` (97 lines) - Mixin into Scoreboard.class | Inject:onObjectiveAdded,addPlayerToTeam,onObjectiveCreated,removeMemberFromTeam,addMemberToTeam,getScore | removeMemberFromTeam has a boolean returning overload, so it needs its own callback. | declares ScoreboardRevisionMixin
- `SpriteAnimationMixin.java` (50 lines) - Mixin into SpriteContents.class | Inject:createAnimatedTexture,createAnimationState,createTicker | @Inject(method = "createTicker", at = @At("RETURN")) | declares SpriteAnimationMixin
- `UprightIconMixin.java` (140 lines) - Mixin into GuiGraphicsExtractor.class | WrapMethod:blitSprite,innerBlit; WrapOperation:renderStatusBars,renderHotbar; Inject:renderStatusBars | ~ if >=1.21.6 'Ljava/util/function/Function;' -> 'Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;' | declares UprightIconMixin
- `WindowScaleMixin.java` (34 lines) - Mixin into Window.class | ModifyReturnValue:getGuiScaledWidth,getGuiScaledHeight | must run after the handlers of mods that rescale the window, to replace what they returned | declares WindowScaleMixin

**VanillaHUD/src/main/kotlin/org/polyfrost/vanillahud/api/**

- `VanillaHudApi.kt` (26 lines) - Public API: elements() lists HUD ids; setDrawnAsVanilla(id) lets another mod opt an element out so it draws exactly as vanilla.

**VanillaHUD/src/main/kotlin/org/polyfrost/vanillahud/compat/**

- `ForeignAttribution.kt` (82 lines) - Names the mod behind a change to a HUD, from the mixins merged into the draw that made it. | declares MixinOwner, ForeignAttribution
- `HudElementCompat.kt` (147 lines) - whether the experience bar's foreground is its own Fabric element, which Gnetum runs only on the passes it draws it | declares HudElementCompat
- `LegacyDrawContext.kt` (95 lines) - Stands in for the draw context the HUD render path hands around on the newer versions. | declares LegacyDrawContext, LegacyPose, GuiGraphicsExtractor
- `LegacyIconBatch.kt` (69 lines) - Batches the rotated hotbar's icons, turning each back upright. | declares LegacyIconBatch
- `PolytoneXpColor.kt` (51 lines) - Whether a resource pack sets the experience level colour through Polytone, which beats the colour picked in this mod. | declares PolytoneXpColor
- `SoundFixCaptions.kt` (81 lines) - declares SoundFixCaptions
- `TabListCompat.kt` (166 lines) - ~ if = 1.8.9 'network.chat.Component' -> 'text.Text as Component' | declares TabListCompat, Bounds, Provider, SkyCubed, SkyHanni

**VanillaHUD/src/main/kotlin/org/polyfrost/vanillahud/hook/**

- `TextShadowHook.kt` (22 lines) - declares TextShadowHook

**VanillaHUD/src/main/kotlin/org/polyfrost/vanillahud/hud/**

- `BackdropHud.kt` (89 lines) - The box holds the letters alone, without the font's trailing advance or descender row, and the shadow sits in the default padding. | declares BackdropHud
- `Elements.kt` (1763 lines) - All HUD element classes and their settings: ActionBar, BossBar, RotatableHud base, Hotbar, StatBarHud base (Health/Armor/Hunger/Air), ExperienceBar, ExperienceLevel, HeldItemTooltip, Scoreboard, TabList, TitleLineHud (Title/Subtitle), StatusEffects, ClosedCaptions, and the Huds registry.
- `HudInternals.kt` (10 lines) - declares HudInternals
- `StatRows.kt` (76 lines) - How far vanilla pushes the status bars up once the hearts or a mount's hearts take another row. | declares StatRows
- `VanillaHud.kt` (1066 lines) - Abstract base HUD on OneConfig's HUD API: natural/measured size, vanilla origin per element, quarter-turn rotation and mirroring, default anchors (status bars follow hotbar), stale-default repositioning, "ignore position/scale from other mods", demo/preview switch, HudStyle cache.

**VanillaHUD/src/main/kotlin/org/polyfrost/vanillahud/render/**

- `AnimatedSprite.kt` (6 lines) - declares AnimatedSprite
- `BackgroundFit.kt` (26 lines) - declares BackgroundRect | key funs: fit
- `ForeignTransform.kt` (335 lines) - Detects and cancels what other mods do to a HUD element (pose, fake screen size, coordinate shifts) so the user's box wins, with tolerance and reporting.
- `HeldTooltipBounds.kt` (104 lines) - declares HeldTooltipBounds
- `HudCapture.kt` (1463 lines) - Core trick: records the game's own HUD draw calls (sprites, fills, text, items, scissor) per element and replays them inside the movable/scalable Compose HUD box, so other mods' injections into vanilla HUD code still work; item atlas, rounded background merging, text runs, Gnetum part caching.
- `HudTransform.kt` (434 lines) - Per-element pose transform: moves/scales/rotates vanilla draws into the HUD box, keeps icons upright when rotated, mirroring, resolves the live configured HUD instance.
- `ScoreboardBackground.kt` (134 lines) - Scoreboard background colours and PNG image background with Stretch/Fill/Fit/Crop scaling.
- `TextBackdrop.kt` (263 lines) - Builds rounded backgrounds that hug multi-line text (runs of equal inset merged into one rounded shape).
- `TitlePass.kt` (39 lines) - Vanilla draws the title and subtitle in one call under one transform, so the call runs once per element under that element's transform and each run only draws its own line. | declares TitlePass

**VanillaHUD/src/main/kotlin/org/polyfrost/vanillahud/util/**

- `DemoData.kt` (203 lines) - Editor preview data: scoreboard "VanillaHUD" (Kills 7, Deaths 2, K/D 3, Coins 1337, Rank 1), five effects (Regen, Fire Res, Night Vision, Water Breathing, Poison), hotbar (diamond sword, diamond pickaxe, bow, apple), pink 67% "Boss Bar", 5 directional subtitles, 1.8.9 tab header/footer.
- `ForceDefaultPosition.kt` (152 lines) - One-shot per-profile reset of HUDs stranded in wrong spots (bars not anchored to another HUD go back to default once).
- `HudConfigMigrator.kt` (617 lines) - Migrates old HUD configs per profile folder: moves legacy folder, merges/splits the hotbar cluster, re-centres tab list, adopts designer options, resets positions; listens for profile changes.
- `TabListManager.kt` (106 lines) - Tab list open/close state: hold vs toggle mode and the slide animation progress.

**VanillaHUD/src/main/kotlin/org/polyfrost/vanillahud/**

- `VanillaHUDClient.kt` (86 lines) - Client init: runs the config migrator before OneConfig loads HUDs, registers HUDs, Gnetum/compat hooks.

**VanillaHUD/src/main/resources/assets/vanillahud/**

- `icon.png` - Mod icon.
- `vanillahud_dark.svg` - UI icon (vanillahud_dark).

**VanillaHUD/src/main/resources/**

- `fabric.mod.json` - Fabric mod metadata (entrypoints, deps, mixins).
- `mixins.vanillahud.json` - Mixin config for VanillaHUD.
- `mixins.vanillahud.soundfix.json` - Mixin config for the SoundFix (1.8.9 captions) compat.

**VanillaHUD/src/test/kotlin/org/polyfrost/vanillahud/test/**

- `ForeignPlacementTest.kt` (248 lines) - Unit test. declares ForeignPlacementTest, HotbarLikeHud
- `HeldTooltipBoundsTest.kt` (33 lines) - Unit test. declares HeldTooltipBoundsTest
- `HudPositionTest.kt` (228 lines) - Unit test. declares HudPositionTest, EmptyHud, MeasureCountHud, ProbeHud | key funs: uninitialisedGraphics
- `HudResizeTest.kt` (380 lines) - Unit test. what drawing a frame does to a hud whose content changed size | declares HudResizeTest, Cluster
- `HudStyleDefaultsTest.kt` (241 lines) - Unit test. LegacyBootstrap.once() | declares HudStyleDefaultsTest
- `LegacyBootstrap.kt` (26 lines) - Unit test. Ornithe runs registry bootstrap through OSL's entrypoints, and OSL throws on a second pass, so every test class shares this one shot. | declares LegacyBootstrap
- `MixinTest.kt` (43 lines) - Unit test. Audits mixins without launching a full Minecraft client inspired by Skyblocker(https://github.com/SkyblockerMod/Skyblocker) | declares MixinTest
- `StrandedBarsTest.kt` (30 lines) - Unit test. declares StrandedBarsTest
- `TabRecentreTest.kt` (118 lines) - Unit test. declares TabRecentreTest, ProbeTab
- `TitlePositionTest.kt` (2738 lines) - Unit test. LegacyBootstrap.once() | declares TitlePositionTest, AutoAnchorHud, SchemaGrowthHud, FutureDrawHud, CornerHud, CentredHud, CountingHud, StrayHud, ForcedAn | key funs: drag

**VanillaHUD/src/test/resources/**

- `log4j2.xml` - Test logging config.

**VanillaHUD/**

- `stonecutter.gradle.kts` - Stonecutter multi-version controller (active version, chiseled tasks).
- `stonecutter.properties.toml` - Per-Minecraft-version properties (mappings, deps versions) for Stonecutter.
- `tablist_uuids.json` - Sample UUID list used for tab list demo/testing.

**MediaSession/.github/workflows/**

- `update-mediaremote-adapter.yml` - CI job that rebuilds/refreshes the bundled mediaremote-adapter from upstream and opens a PR.

**MediaSession/**

- `.gitignore` - Git ignore rules.
- `build.gradle.kts` - Build script: loom/ornithe setup, dependencies, shading/relocation, publishing.

**MediaSession/gradle/wrapper/**

- `gradle-wrapper.jar` - Gradle wrapper bootstrap jar.
- `gradle-wrapper.properties` - Gradle wrapper version/distribution URL.

**MediaSession/**

- `gradle.properties` - Gradle/mod properties (version, JVM args).
- `gradlew` - Gradle wrapper launcher (POSIX).
- `gradlew.bat` - Gradle wrapper launcher (Windows).
- `LICENSE` - License text.
- `settings.gradle.kts` - Gradle settings: plugin repos, Stonecutter version matrix include.

**MediaSession/src/main/kotlin/org/polyfrost/mediasession/**

- `ArtColors.kt` (64 lines) - Cover colour extraction: averageColor() mean RGB; vividColor() samples a 24x24 grid, weights pixels by saturation squared, falls back to plain mean for grey art, lifts dark results so the brightest channel reaches 170.

**MediaSession/src/main/kotlin/org/polyfrost/mediasession/internal/backend/linux/**

- `DBus.kt` (377 lines) - Minimal pure-Java D-Bus client: Unix domain socket to session bus, AUTH EXTERNAL with hex uid, message marshalling/unmarshalling, method calls and signal dispatch.
- `LinuxMedia.kt` (118 lines) - MPRIS backend: lists org.mpris.MediaPlayer2.* names (rediscover every 30 s or on NameOwnerChanged), GetAll player properties, maps xesam metadata, PlayPause/Next/Previous.

**MediaSession/src/main/kotlin/org/polyfrost/mediasession/internal/backend/macos/**

- `MacMedia.kt` (208 lines) - macOS backend: extracts bundled mediaremote-adapter (Perl script + framework zip, SHA-256-keyed cache under ~/Library/Caches) and streams JSON from "/usr/bin/perl adapter stream", merges partial updates, decodes base64 artwork, sends commands; backoff and give-up after 3 failed streams.

**MediaSession/src/main/kotlin/org/polyfrost/mediasession/internal/backend/**

- `MediaBackend.kt` (52 lines) - Backend interface (poll/send/close), OS picker (Linux MPRIS / Windows GSMTC / macOS MediaRemote), pickActive() prefers a playing player then the last active, runProcess() helper with timeout.

**MediaSession/src/main/kotlin/org/polyfrost/mediasession/internal/backend/windows/**

- `WindowsMedia.kt` (288 lines) - Windows 10+ backend calling WinRT GlobalSystemMediaTransportControlsSessionManager directly through JNA COM vtable slots (no helper exe): reads sessions, metadata, thumbnail stream (cached per title|artist|album, 5 attempts), timeline with FILETIME extrapolation, playback controls.

**MediaSession/src/main/kotlin/org/polyfrost/mediasession/internal/lyrics/**

- `LyricsProviders.kt` (170 lines) - HTTP clients for lrclib.net (scored search: synced, word-sync, artist match, duration within 8 s), lrc.red (search -> ISRC -> .lyricsfile.yaml), KuGou (search+download, KRC XOR-key decrypt + inflate); 5 s timeouts, configurable User-Agent.
- `LyricsTiming.kt` (100 lines) - Builds final Lyrics from raw lines; when only line timing exists it estimates per-word timing from syllable counts, punctuation pauses and the song's measured pace (30th percentile, clamped 110-650 ms per beat).

**MediaSession/src/main/kotlin/org/polyfrost/mediasession/**

- `Lyrics.kt` (266 lines) - Lyric data model (LyricWord/LyricLine/Lyrics, lineAt, explicit flag), LyricsService (background fetch keyed by title+artist+length, provider order lrc.red -> lrclib -> KuGou, ranking prefer clean/explicit + word-sync, 30 s retry), parsers for LRC (incl. enhanced word tags), KuGou KRC, Lyricsfile YAML; cleanTitle() strips "(Official Video)" etc.
- `Media.kt` (122 lines) - MediaInfo snapshot (player id, title, artist, art, playing, position sampled-at, length, can-prev/next/toggle) with positionAt(now) extrapolation, pretty player names map, displayTitle strips "Artist - " prefix; MediaCommand enum.
- `MediaService.kt` (139 lines) - Public singleton: ref-counted acquire()/release() polling (1 s, daemon single-thread scheduler), current MediaInfo + cover bytes (http/https/file only, 4 MiB cap, 3 s timeout, exponential retry 2 s->60 s), send(command), sources filter, generation counter to drop stale results.

**MediaSession/src/main/resources/org/polyfrost/mediasession/macos/**

- `mediaremote-adapter.LICENSE` - License of the bundled mediaremote-adapter.
- `mediaremote-adapter.pl` - Third-party (ungive/mediaremote-adapter) Perl launcher that loads the private MediaRemote framework adapter.
- `MediaRemoteAdapter.framework.zip` - Bundled third-party macOS framework used by the Perl adapter.

**MediaSession/src/test/kotlin/org/polyfrost/mediasession/internal/backend/linux/**

- `LinuxMediaTest.kt` (98 lines) - Unit test. declares LinuxMediaTest

**MediaSession/src/test/kotlin/org/polyfrost/mediasession/internal/backend/macos/**

- `MacMediaTest.kt` (67 lines) - Unit test. declares MacMediaTest

**MediaSession/src/test/kotlin/org/polyfrost/mediasession/**

- `LyricsParseTest.kt` (156 lines) - Unit test. declares LyricsParseTest
- `MediaInfoTest.kt` (27 lines) - Unit test. declares MediaInfoTest


## B2. PolyPlus core, non-GUI (1,205 files)


**PolyPlus/**

- `.gitattributes` - Git attributes (line endings).

**PolyPlus/.github/workflows/**

- `build.yml` - CI build workflow.
- `mod_project_integration.yml` - CI workflow that adds issues/PRs to the org project board.

**PolyPlus/**

- `.gitignore` - Git ignore rules.
- `build.gradle.kts` - Build script: loom/ornithe setup, dependencies, shading/relocation, publishing.
- `CHANGELOG.md` - Release changelog.

**PolyPlus/config/checkstyle/**

- `checkstyle.xml` - Checkstyle (Java lint) config.

**PolyPlus/config/detekt/**

- `detekt.yml` - Detekt (Kotlin lint) config.

**PolyPlus/**

- `CONTRIBUTING.md` - Contribution guidelines.

**PolyPlus/gradle/wrapper/**

- `gradle-wrapper.jar` - Gradle wrapper bootstrap jar.
- `gradle-wrapper.properties` - Gradle wrapper version/distribution URL.

**PolyPlus/**

- `gradle.properties` - Gradle/mod properties (version, JVM args).
- `gradlew` - Gradle wrapper launcher (POSIX).
- `gradlew.bat` - Gradle wrapper launcher (Windows).
- `LICENSE.md` - License text (GPL-3.0).
- `README.md` - Project readme / feature list.
- `settings.gradle.kts` - Gradle settings: plugin repos, Stonecutter version matrix include.

**PolyPlus/src/main/java/org/polyfrost/polyplus/client/cosmetics/access/**

- `AvatarEmoteRenderAccess.java` (12 lines) - declares AvatarEmoteRenderAccess
- `ModelPartScaleAccess.java` (11 lines) - declares ModelPartScaleAccess
- `PlayerCosmeticsAccess.java` (8 lines) - declares PlayerCosmeticsAccess
- `PlayerEmotesAccess.java` (8 lines) - declares PlayerEmotesAccess
- `PlayerModelRootAccess.java` (21 lines) - declares PlayerModelRootAccess

**PolyPlus/src/main/java/org/polyfrost/polyplus/client/featured/**

- `FeaturedServerEntryAccess.java` (6 lines) - declares FeaturedServerEntryAccess
- `FeaturedServerListAccess.java` (20 lines) - declares FeaturedServerListAccess
- `FeaturedServerRowRegistry.java` (349 lines) - declares FeaturedServerRowRegistry, Row, Box, Header, FolderHeader
- `FeaturedServerVanillaRenderer.java` (500 lines) - declares FeaturedServerVanillaRenderer

**PolyPlus/src/main/java/org/polyfrost/polyplus/client/lobby/**

- `UiAmbienceAccess.java` (6 lines) - declares UiAmbienceAccess

**PolyPlus/src/main/java/org/polyfrost/polyplus/client/party/**

- `EosRenderNative.java` (75 lines) - declares EosRenderNative
- `EosRenderTap.java` (46 lines) - declares EosRenderTap, Sink
- `FfmRenderTap.java` (92 lines) - declares FfmRenderTap
- `LwjglRenderTap.java` (82 lines) - declares LwjglRenderTap

**PolyPlus/src/main/java/org/polyfrost/polyplus/client/privacy/**

- `UnblockedTranslationsAccess.java` (6 lines) - what a blocked key translates to without the blocked mods' own translations, or null if nothing else translates it | declares UnblockedTranslationsAccess

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/access/**

- `AbstractSelectionListAccessor.java` (26 lines) - Mixin into AbstractSelectionList.class | Accessor:children,itemHeight,defaultEntryHeight; Invoker:swap | declares AbstractSelectionListAccessor
- `AbstractWidgetAccessor.java` (14 lines) - Mixin into AbstractWidget.class | Accessor:tooltip | declares AbstractWidgetAccessor
- `ButtonAccessor.java` (13 lines) - Mixin into Button.class | Accessor:onPress | declares ButtonAccessor
- `CameraAccessor.java` (20 lines) - Mixin into Camera.class | Accessor:position,eyeHeight,eyeHeightOld | declares CameraAccessor
- `ChannelAccessor.java` (17 lines) - Mixin into Channel.class | Accessor:source,initialized | declares ChannelAccessor
- `ChannelHandleAccessor.java` (14 lines) - Mixin into ChannelAccess.ChannelHandle.class | Accessor:channel | declares ChannelHandleAccessor
- `ClientCommonPacketListenerAccessor.java` (25 lines) - Mixin into ClientCommonPacketListenerImpl.class | Accessor:connection | declares ClientCommonPacketListenerAccessor
- `ClientHandshakePacketListenerAccessor.java` (25 lines) - Mixin into ClientHandshakePacketListenerImpl.class | Accessor:connection | declares ClientHandshakePacketListenerAccessor
- `ClientPacketListenerAccessor.java` (28 lines) - Mixin into ClientPacketListener.class | Accessor:registryAccess,scoreboard | declares ClientPacketListenerAccessor
- `ConnectionAccessor.java` (12 lines) - Mixin into Connection.class | Accessor:address | declares ConnectionAccessor
- `ConnectionConnectScreenAccessor.java` (32 lines) - Mixin into ConnectScreen.class | Accessor:parent,status,connection,channelFuture,aborted | declares ConnectionConnectScreenAccessor
- `ConnectionDisconnectedScreenAccessor.java` (22 lines) - Mixin into DisconnectedScreen.class | Accessor:parent,details,buttonText | declares ConnectionDisconnectedScreenAccessor
- `GameRendererAccessor.java` (52 lines) - Mixin into GameRenderer.class | Accessor:lightmapRenderStateExtractor,fogRenderer,resourcePool,renderBlockOutline; Invoker:extractCamera | declares GameRendererAccessor
- `GuiElementInvoker.java` (13 lines) - Mixin into GuiElement.class | Invoker:fillGradient | declares GuiElementInvoker
- `ImageButtonAccessor.java` (14 lines) - Mixin into ImageButton.class | Accessor:sprites | declares ImageButtonAccessor
- `JoinMultiplayerScreenAccessor.java` (14 lines) - Mixin into JoinMultiplayerScreen.class | Accessor:serverSelectionList | declares JoinMultiplayerScreenAccessor
- `LegacyConnectScreenAccessor.java` (21 lines) - Mixin into ConnectScreen.class | Accessor:parent,connection,aborted | declares LegacyConnectScreenAccessor
- `LegacyDisconnectedScreenAccessor.java` (21 lines) - Mixin into DisconnectedScreen.class | Accessor:parent,title,reason | declares LegacyDisconnectedScreenAccessor
- `LevelChunkInvoker.java` (13 lines) - Mixin into WorldChunk.class | Invoker:populateHeightMapOnly | declares LevelChunkInvoker
- `LightingInvoker.java` (23 lines) - Mixin into Lighting.class | Invoker:updateBuffer | declares LightingInvoker
- `MinecraftAccessor.java` (91 lines) - Mixin into Minecraft.class | Accessor:missTime,attackCooldown,user,profileFuture,userApiService,userPropertiesFuture,profileKeyPairManager,session,p | declares MinecraftAccessor
- `MinecraftRealmsAccessor.java` (16 lines) - Mixin into Minecraft.class | Accessor:realmsDataFetcher | declares MinecraftRealmsAccessor
- `MinecraftServerAccessor.java` (13 lines) - Mixin into MinecraftServer.class | Accessor:thread | declares MinecraftServerAccessor
- `OnlineServerEntryInvoker.java` (35 lines) - Mixin into ServerSelectionList.OnlineServerEntry.class | Invoker:<init> | declares OnlineServerEntryInvoker
- `OptionsAccessor.java` (13 lines) - Mixin into Options.class | Accessor:serverRenderDistance | declares OptionsAccessor
- `PackEntryAccessor.java` (13 lines) - Mixin into net.minecraft.client.gui.screens.packs.PackSelectionModel$EntryBase | Accessor:pack | declares PackEntryAccessor
- `PackFileSupplierAccessor.java` (13 lines) - Mixin into net.minecraft.server.packs.FilePackResources$FileResourcesSupplier | Accessor:content | declares PackFileSupplierAccessor
- `PackModelAccessor.java` (33 lines) - Mixin into PackSelectionModel.class | Accessor:repository,output,onListChanged; Invoker:updateRepoSelectedList | declares PackModelAccessor
- `PackPathSupplierAccessor.java` (13 lines) - Mixin into net.minecraft.server.packs.PathPackResources$PathResourcesSupplier | Accessor:content | declares PackPathSupplierAccessor
- `PackResourcePacksScreenAccessor.java` (14 lines) - Mixin into ResourcePacksScreen.class | Accessor:parent | declares PackResourcePacksScreenAccessor
- `PackResourcesAccessor.java` (13 lines) - Mixin into Pack.class | Accessor:resources | declares PackResourcesAccessor
- `PackSelectionScreenAccessor.java` (35 lines) - Mixin into PackSelectionScreen.class | Accessor:model,packDir,ticksToReload; Invoker:closeWatcher,copyPacks | declares PackSelectionScreenAccessor
- `PackUnopenedPackAccessor.java` (19 lines) - Mixin into ResourcePacks.UnopenedPack.class | Accessor:file,icon | declares PackUnopenedPackAccessor
- `ParticleAccessor.java` (13 lines) - Mixin into Particle.class | Accessor:lifetime | declares ParticleAccessor
- `ParticleEngineAccessor.java` (14 lines) - Mixin into ParticleEngine.class | Accessor:resourceManager | declares ParticleEngineAccessor
- `PauseScreenAccessor.java` (14 lines) - Mixin into PauseScreen.class | Accessor:disconnectButton | declares PauseScreenAccessor
- `PostChainAccessor.java` (20 lines) - Mixin into PostChain.class | Accessor:passes | declares PostChainAccessor
- `PostPassAccessor.java` (27 lines) - Mixin into PostPass.class | Accessor:customUniforms,shader | declares PostPassAccessor
- `PrimaryLevelDataAccessor.java` (19 lines) - Mixin into PrimaryLevelData.class | Accessor:settings | declares PrimaryLevelDataAccessor
- `RealmsAvailabilityAccessor.java` (16 lines) - Mixin into RealmsAvailability.class | Accessor:future | declares RealmsAvailabilityAccessor
- `RealmsClientAccessor.java` (15 lines) - Mixin into RealmsClient.class | Accessor:realmsClientInstance | declares RealmsClientAccessor
- `RealmsMainScreenAccessor.java` (14 lines) - Mixin into RealmsMainScreen.class | Accessor:lastScreen | declares RealmsMainScreenAccessor
- `RealmsVisitUrlAccessor.java` (21 lines) - Mixin into RealmsNotification.VisitUrl.class | Accessor:url | declares RealmsVisitUrlAccessor
- `RenderPipelinesAccessor.java` (32 lines) - Mixin into RenderPipelines.class | Accessor:ENTITY_SNIPPET,TERRAIN_SNIPPET,MULTIDRAW_TERRAIN_SNIPPET | declares RenderPipelinesAccessor
- `ScreenAccessor.java` (35 lines) - Mixin into Screen.class | Invoker:addRenderableWidget,addRenderableOnly,buttonClicked; Accessor:buttons | declares ScreenAccessor
- `ScreenBindAccessor.java` (18 lines) - Mixin into Screen.class | Accessor:minecraft,font | declares ScreenBindAccessor
- `SettingsGeneralChatAccessor.java` (17 lines) - Mixin into ChatOptionsScreen.class | Invoker:options | declares SettingsGeneralChatAccessor
- `SettingsGeneralMouseAccessor.java` (17 lines) - Mixin into MouseSettingsScreen.class | Invoker:options | declares SettingsGeneralMouseAccessor
- `SettingsGeneralOnlineAccessor.java` (39 lines) - Mixin into OnlineOptionsScreen.class | Invoker:applyFriendSettings; Accessor:FRIENDS_CONFIRM_TITLE,FRIENDS_CONFIRM_MESSAGE,FRIENDS_CONFIRM_TURN_ON,FRIENDS_CONFIRM_TURN_OFF | declares SettingsGeneralOnlineAccessor
- `SettingsInputAccessibilityAccessor.java` (17 lines) - Mixin into AccessibilityOptionsScreen.class | Invoker:options | declares SettingsInputAccessibilityAccessor
- `SettingsInputControlsAccessor.java` (17 lines) - Mixin into ControlsScreen.class | Invoker:options | declares SettingsInputControlsAccessor
- `SettingsInputFontAccessor.java` (17 lines) - Mixin into FontOptionsScreen.class | Invoker:options | declares SettingsInputFontAccessor
- `SettingsLegacyOptionsAccessor.java` (14 lines) - Mixin into OptionsScreen.class | Accessor:parent | declares SettingsLegacyOptionsAccessor
- `SettingsLegacyVideoAccessor.java` (14 lines) - Mixin into VideoOptionsScreen.class | Accessor:parent | declares SettingsLegacyVideoAccessor
- `SettingsOptionInstanceAccessor.java` (21 lines) - Mixin into OptionInstance.class | Accessor:toString,tooltip,caption | declares SettingsOptionInstanceAccessor
- `SettingsOptionsScreenAccessor.java` (14 lines) - Mixin into OptionsScreen.class | Accessor:lastScreen | declares SettingsOptionsScreenAccessor
- `SettingsOptionsSubScreenAccessor.java` (14 lines) - Mixin into OptionsSubScreen.class | Accessor:lastScreen | declares SettingsOptionsSubScreenAccessor
- `SettingsTooltipAccessor.java` (14 lines) - Mixin into Tooltip.class | Accessor:message | declares SettingsTooltipAccessor
- `SettingsVideoAccessor.java` (34 lines) - Mixin into VideoSettingsScreen.class | Invoker:displayOptions,qualityOptions,preferenceOptions,options | declares SettingsVideoAccessor
- `SimplePreparableReloadListenerInvoker.java` (18 lines) - Mixin into SimplePreparableReloadListener.class | Invoker:prepare,apply | declares SimplePreparableReloadListenerInvoker
- `SpriteIconButtonAccessor.java` (30 lines) - Mixin into SpriteIconButton.class | Accessor:sprite,spriteWidth,spriteHeight | declares SpriteIconButtonAccessor
- `TitleScreenInvoker.java` (13 lines) - Mixin into TitleScreen.class | Invoker:drawBackground | declares TitleScreenInvoker
- `TooltipAccessor.java` (14 lines) - Mixin into Tooltip.class | Accessor:message | declares TooltipAccessor
- `TranslatableContentsInvoker.java` (16 lines) - Mixin into TranslatableContents.class | Invoker:decomposeTemplate | declares TranslatableContentsInvoker
- `UserAccessor.java` (30 lines) - Mixin into User.class | Accessor:name,uuid,accessToken,type | declares UserAccessor
- `WorldAlertAccessor.java` (20 lines) - Mixin into AlertScreen.class | Accessor:messageText,okButton,callback | declares WorldAlertAccessor
- `WorldConfirmAccessor.java` (32 lines) - Mixin into ConfirmScreen.class | Accessor:message,yesButtonComponent,yesButton,noButtonComponent,noButton,callback | declares WorldConfirmAccessor
- `WorldCreateScreenAccessor.java` (24 lines) - Mixin into CreateWorldScreen.class | Accessor:recreated; Invoker:onCreate,openDataPackSelectionScreen,openExperimentsScreen | declares WorldCreateScreenAccessor
- `WorldDirectJoinAccessor.java` (18 lines) - Mixin into DirectJoinServerScreen.class | Accessor:callback,serverData | declares WorldDirectJoinAccessor
- `WorldEditScreenAccessor.java` (26 lines) - Mixin into EditWorldScreen.class | Accessor:callback,levelAccess,nameEdit; Invoker:onRename | declares WorldEditScreenAccessor
- `WorldLegacyCreateAccessor.java` (59 lines) - Mixin into CreateWorldScreen.class | Accessor:parent,worldName,seed,gameModeName,structures,allowCommands,generatorType,cheatsEnabled,bonusChest,hardcore | declares WorldLegacyCreateAccessor
- `WorldLegacyEditAccessor.java` (17 lines) - Mixin into EditWorldScreen.class | Accessor:parent,worldName | declares WorldLegacyEditAccessor
- `WorldRendererAccessor.java` (15 lines) - Mixin into WorldRenderer.class | Accessor:dirtyChunks | declares WorldRendererAccessor

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/cosmetics/**

- `EntityRenderDispatcherAccessor.java` (33 lines) - Mixin into EntityRenderDispatcher.class | Accessor:playerRenderers,renderers | declares EntityRenderDispatcherAccessor
- `LivingEntityPoseInvoker.java` (56 lines) - Mixin into LivingEntityRenderer.class | Invoker:setupRotations,scale,getBob,getAttackAnim,getAttackAnimationProgress,getRotatedAngle | declares LivingEntityPoseInvoker
- `LivingEntityRendererInvoker.java` (37 lines) - Mixin into LivingEntityRenderer.class | Invoker:addLayer; Accessor:layers | declares LivingEntityRendererInvoker
- `MixinAbstractClientPlayer.java` (203 lines) - Mixin into AbstractClientPlayer.class | Inject:tick,getFovModifier; ModifyReturnValue:getSkin,getCapeTextureLocation,getSkinTextureLocation,getModelType | ~ if >= 1.21.10 'getId' -> 'id' | declares MixinAbstractClientPlayer
- `MixinAvatarRenderer.java` (292 lines) - Mixin into AvatarRenderer.class | Inject:<init>,extractRenderState,setupRotations,renderNameTag,renderHand,renderRightArm,renderLeftArm,applyRotation | declares MixinAvatarRenderer
- `MixinAvatarRenderState.java` (61 lines) - Mixin into AvatarRenderState.class | declares MixinAvatarRenderState
- `MixinCapeLayer.java` (44 lines) - Mixin into CapeLayer.class | WrapMethod:submit,render | declares MixinCapeLayer
- `MixinCosmeticEffectsRender.java` (144 lines) - Mixin into LevelRenderer.class | Inject:submitEntities,renderLevel,renderEntities,renderEntity; WrapOperation:renderLevel | declares MixinCosmeticEffectsRender
- `MixinCosmeticSoundPool.java` (20 lines) - Mixin into SoundManager.class | WrapMethod:get | declares MixinCosmeticSoundPool
- `MixinCosmeticSounds.java` (62 lines) - Mixin into SoundBufferLibrary.class | WrapMethod:getCompleteBuffer,getSoundUrl; Inject:clear,play | declares MixinCosmeticSounds
- `MixinCustomGeometryPose.java` (40 lines) - Mixin into SubmitNodeCollection.class | WrapOperation | declares MixinCustomGeometryPose
- `MixinEmoteLayerPose.java` (65 lines) - Mixin into LivingEntityRenderer.class | Inject:submit,render | declares MixinEmoteLayerPose
- `MixinLivingEntityRenderer.java` (122 lines) - Mixin into LivingEntityRenderer.class | WrapMethod:render; ModifyReturnValue:getBob,getAttackAnim,getAttackAnimationProgress; ModifyExpressionValue:render; Inject:render | declares MixinLivingEntityRenderer
- `MixinModelPartScale.java` (82 lines) - Mixin into ModelPart.class | WrapOperation:render; Inject:transform | declares MixinModelPartScale
- `MixinPlayerModel.java` (257 lines) - Mixin into PlayerModel.class | Inject:<init>,setupAnim,setupAnimation | implements PlayerModelRootAccess | declares MixinPlayerModel
- `MixinWearerJumpSync.java` (30 lines) - Mixin into ClientPacketListener.class | Inject:handleEntityPositionSync | declares MixinWearerJumpSync
- `PlayerRendererPoseInvoker.java` (25 lines) - Mixin into PlayerRenderer.class | Invoker:setModelProperties,setModelStatus | declares PlayerRendererPoseInvoker

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/emotes/**

- `MixinMarkerGhostRender.java` (55 lines) - Mixin into GameRenderer.class | Inject:extract,renderLevel,render | declares MixinMarkerGhostRender

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/lobby/**

- `MixinCamera.java` (75 lines) - Mixin into Camera.class | ModifyReturnValue:calculateFov,getFov; Inject:calculateFov,getFov; ModifyExpressionValue:createProjectionMatrixForCulling,getProjectionMatrixForCulling,renderLevel | declares MixinCamera
- `MixinChannel.java` (18 lines) - Mixin into Channel.class | Inject:play | declares MixinChannel
- `MixinChunkSectionLayer.java` (28 lines) - Mixin into ChunkSectionLayer.class | ModifyReturnValue:pipeline | declares MixinChunkSectionLayer
- `MixinClientLevel.java` (27 lines) - Mixin into ClientLevel.class | ModifyReturnValue:getSkyColor | declares MixinClientLevel
- `MixinClientWorld.java` (18 lines) - Mixin into ClientWorld.class | Inject:disconnect | declares MixinClientWorld
- `MixinCompositeRenderType.java` (22 lines) - Mixin into net.minecraft.client.renderer.RenderType$CompositeRenderType | Overwrite; ModifyArg:draw | outranks VulkanMod's default-priority @Overwrite of draw, which otherwise rejects INVOKE injectors | declares MixinCompositeRenderType
- `MixinDebugRenderer.java` (32 lines) - Mixin into DebugRenderer.class | Inject:emitGizmos,render | declares MixinDebugRenderer
- `MixinDebugScreenOverlay.java` (18 lines) - Mixin into DebugScreenOverlay.class | Inject:render3dCrosshair | declares MixinDebugScreenOverlay
- `MixinDeltaTrackerTimer.java` (19 lines) - Mixin into DeltaTracker.Timer.class | Inject:getGameTimeDeltaPartialTick | declares MixinDeltaTrackerTimer
- `MixinEntityRenderDispatcher.java` (71 lines) - Mixin into EntityRenderDispatcher.class | ModifyExpressionValue:render; ModifyReturnValue:shouldRenderHitBoxes | declares MixinEntityRenderDispatcher
- `MixinEntityRenderer.java` (61 lines) - Mixin into EntityRenderer.class | ModifyExpressionValue:extractShadow,extractRenderState,postRender; ModifyReturnValue:getPackedLightCoords | declares MixinEntityRenderer
- `MixinEnvironmentAttributeSystem.java` (26 lines) - Mixin into EnvironmentAttributeSystem.class | Inject:getValue | declares MixinEnvironmentAttributeSystem
- `MixinFogRenderer.java` (92 lines) - Mixin into FogRenderer.class | Inject:setupFog,setupColor; ModifyReturnValue:setupFog,computeFogColor; ModifyExpressionValue:computeFogColor | declares MixinFogRenderer
- `MixinGameGui.java` (23 lines) - Mixin into GameGui.class | Inject:render | declares MixinGameGui
- `MixinGameRenderer.java` (249 lines) - Mixin into GameRenderer.class | ModifyExpressionValue:extract; Inject:extract,render,renderLevel,renderItemInHand,reloadShaders,reload,renderAxisIndicators,applyViewBobbing,updateL; ModifyReturnValue:getFov | declares MixinGameRenderer
- `MixinInitialScreens.java` (35 lines) - Mixin into Gui.class | ModifyExpressionValue:addInitialScreens; Inject:setOverlay | declares MixinInitialScreens
- `MixinLevelChunkLobby.java` (28 lines) - Mixin into LevelChunk.class | Inject:createBlockEntity | declares MixinLevelChunkLobby
- `MixinLevelRenderer.java` (38 lines) - Mixin into LevelRenderer.class | Inject:extractVisibleBlockEntities,render | declares MixinLevelRenderer
- `MixinLevelRendererSections.java` (50 lines) - Mixin into LevelRenderer.class | ModifyExpressionValue:renderSectionLayer; Inject:renderSectionLayer | declares MixinLevelRendererSections
- `MixinLightTexture.java` (90 lines) - Mixin into LightTexture.class | ModifyArg:updateLightTexture; Inject:updateLightTexture; ModifyVariable:updateLightTexture; ModifyExpressionValue:updateLightTexture | declares MixinLightTexture
- `MixinLoadingOverlay.java` (133 lines) - Mixin into LoadingOverlay.class | Inject:<init>,extractRenderState,render; WrapMethod:extractRenderState,render | declares MixinLoadingOverlay
- `MixinLobbyCamera.java` (60 lines) - Mixin into Camera.class | Inject:update,setup | declares MixinLobbyCamera
- `MixinLobbyHand.java` (33 lines) - Mixin into FirstPersonHandsAndItemsRenderer.class | Inject:submitHandsWithItems,renderHandsWithItems,renderInFirstPerson | declares MixinLobbyHand
- `MixinMinecraft.java` (202 lines) - Mixin into Minecraft.class | Inject:<init>,runTick,tick,setLevel,disconnect,updateLevelInEngines,pauseGame,runGame,setWorld; ModifyExpressionValue:runTick,runGame; WrapOperation:handleGuiKeyBindings; WrapWithCondition:handleGuiKeyBindings | declares MixinMinecraft
- `MixinMinecraftServer.java` (27 lines) - Mixin into MinecraftServer.class | Inject:saveEverything,saveWorlds | declares MixinMinecraftServer
- `MixinMinecraftStartup.java` (24 lines) - Mixin into Minecraft.class | Inject:renderLoadingScreen,init | declares MixinMinecraftStartup
- `MixinMusicManager.java` (20 lines) - Mixin into MusicManager.class | Inject:tick | declares MixinMusicManager
- `MixinPlayerRenderer.java` (23 lines) - Mixin into PlayerRenderer.class | Inject:applyScale | declares MixinPlayerRenderer
- `MixinRenderStateShard.java` (19 lines) - Mixin into RenderStateShard.class | Inject:setupRenderState | declares MixinRenderStateShard
- `MixinRenderSystem.java` (73 lines) - Mixin into GameRenderer.class | ModifyReturnValue:getRendertypeSolidShader,getRendertypeCutoutMippedShader,getRendertypeCutoutShader,getRendertypeTranslucentSha; ModifyVariable:setShader | declares MixinRenderSystem
- `MixinRenderTypeHologram.java` (37 lines) - Mixin into PreparedRenderType.class | Overwrite; ModifyArg:draw,drawFromBuffer | outranks VulkanMod's default-priority @Overwrite of draw, which otherwise rejects INVOKE injectors | declares MixinRenderTypeHologram
- `MixinScreen.java` (30 lines) - Mixin into Screen.class | Inject:extractPanorama,renderPanorama | declares MixinScreen
- `MixinShaderConfigsLobby.java` (47 lines) - Mixin into net.minecraft.client.renderer.ShaderManager$Configs | ModifyReturnValue:getShader,getShaderSource | declares MixinShaderConfigsLobby
- `MixinShaderManagerLobby.java` (68 lines) - Mixin into ShaderManager.class | WrapWithCondition:getPostChain,getProgram; ModifyReturnValue:getShader; WrapOperation:apply | declares MixinShaderManagerLobby
- `MixinSoundEngine.java` (25 lines) - Mixin into SoundEngine.class | WrapOperation:play | declares MixinSoundEngine
- `MixinWorld.java` (19 lines) - Mixin into World.class | ModifyReturnValue:getSkyColor | declares MixinWorld
- `MixinWorldRenderer.java` (32 lines) - Mixin into WorldRenderer.class | Inject:render; WrapWithCondition:renderEntities | declares MixinWorldRenderer

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/**

- `MixinAbstractSelectionList.java` (163 lines) - Mixin into AbstractSelectionList.class | WrapMethod; WrapOperation:render; WrapWithCondition:render | declares MixinAbstractSelectionList
- `MixinChatComponent.java` (77 lines) - Mixin into ChatComponent.class | ModifyArg:addMessageToDisplayQueue,addMessage; WrapMethod | emoji are applied to the display lines only, so the stored message stays comparable for chat compacting mods | declares MixinChatComponent
- `MixinChatListener.java` (28 lines) - Mixin into ChatListener.class | ModifyVariable:handleSystemMessage | declares MixinChatListener
- `MixinChatScreen.java` (457 lines) - Mixin into ChatScreen.class | Inject:init,render,keyPressed,mouseClicked,handleMouse; WrapMethod:mouseScrolled | declares MixinChatScreen
- `MixinClientBrandRetriever.java` (17 lines) - Reports client brand as "oneclient (fabric)".
- `MixinClientHandshakePacketListenerImpl.java` (159 lines) - Holds the login gate during server auth and refreshes an expired session then retries.
- `MixinClientLanguage.java` (46 lines) - Mixin into ClientLanguage.class | WrapOperation:appendFrom | vanilla only catches IOException here, so a single malformed file in any pack aborts loading the whole language | declares MixinClientLanguage
- `MixinClientLanguageServerPacks.java` (73 lines) - Mixin into ClientLanguage.class | WrapMethod:loadFrom; WrapOperation:appendFrom | servers often relabel pause menu buttons with glyphs from their own font, which only the vanilla screen can draw, so | declares MixinClientLanguageServerPacks
- `MixinClientPacketListener.java` (184 lines) - Mixin into ClientPacketListener.class | ModifyVariable:sendChat,sendCommand,sendPacket; Inject:handleRespawn,handleMovePlayer,handleTeleportEntity,handleAddEntity,closeWorld,handleCustomPayload,handlePlaye | declares MixinClientPacketListener
- `MixinConnectScreen.java` (153 lines) - Mixin into ConnectScreen.class | Inject:startConnecting,<init>,connect; WrapWithCondition:startConnecting,<init> | declares MixinConnectScreen
- `MixinControlsListWidget.java` (26 lines) - Mixin into ControlsListWidget.class | Inject:<init> | declares MixinControlsListWidget
- `MixinControlsOptionsScreen.java` (54 lines) - Mixin into ControlsOptionsScreen.class | Inject:init,buttonClicked | declares MixinControlsOptionsScreen
- `MixinCubeMap.java` (32 lines) - Mixin into CubeMap.class | WrapOperation:render | declares MixinCubeMap
- `MixinDisconnectedScreen.java` (134 lines) - Mixin into DisconnectedScreen.class | Inject:init,buttonClicked | declares MixinDisconnectedScreen
- `MixinEffect.java` (32 lines) - Mixin into Effect.class | Inject:clear | declares MixinEffect
- `MixinEmojiTextRenderer.java` (52 lines) - Mixin into TextRenderer.class | Inject:drawLayer,drawGlyph,getWidth | declares MixinEmojiTextRenderer
- `MixinEntityRenderer.java` (70 lines) - Mixin into EntityRenderer.class | ModifyReturnValue:getNameTag; ModifyVariable:renderNameTag; Inject:renderNameTag; ModifyExpressionValue:renderNameTag | declares MixinEntityRenderer
- `MixinFramerateLimitTracker.java` (40 lines) - Main-menu FPS limit (configurable, or unlimited while the lobby needs it).
- `MixinGameNarrator.java` (55 lines) - Disables the narrator (and its failure dialog) while game sound is muted.
- `MixinGameOptions.java` (38 lines) - Mixin into GameOptions.class | Inject:<init> | declares MixinGameOptions
- `MixinGameRenderer.java` (42 lines) - Mixin into GameRenderer.class | Inject:render | declares MixinGameRenderer
- `MixinGameRendererShellScene.java` (62 lines) - Mixin into GameRenderer.class | Inject:extract,render | declares MixinGameRendererShellScene
- `MixinGenericMessageScreen.java` (44 lines) - Mixin into GenericMessageScreen.class | Inject | declares MixinGenericMessageScreen
- `MixinGui.java` (91 lines) - Mixin into Gui.class | WrapMethod:setScreen,openScreen | on 26.3+ the LAN controls live inside World Options, so MixinWorldOptionsScreen handles them instead | declares MixinGui
- `MixinGuiMessage.java` (26 lines) - Mixin into GuiMessage.class | ModifyArg:splitLines | emoji are applied to the display lines only, so the stored message stays comparable for chat compacting mods | declares MixinGuiMessage
- `MixinIntegratedServer.java` (30 lines) - Mixin into IntegratedServer.class | WrapMethod:updatePermissionAndChatAbilities | import net.minecraft.server.integrated.IntegratedServer; | declares MixinIntegratedServer
- `MixinIntegratedServerStop.java` (44 lines) - Mixin into IntegratedServer.class | WrapOperation:stop | declares MixinIntegratedServerStop
- `MixinInventoryMenuScreen.java` (31 lines) - Mixin into InventoryMenuScreen.class | ModifyExpressionValue:keyPressed; Inject:mouseClicked,mouseReleased | declares MixinInventoryMenuScreen
- `MixinJoinMultiplayerScreen.java` (427 lines) - Mixin into JoinMultiplayerScreen.class | Inject:init,repositionElements,tick,deleteCallback,onSelectedChange,addButtons,buttonClicked,confirmResult,moveToServ; WrapOperation:confirmResult | declares MixinJoinMultiplayerScreen
- `MixinKeyBindCaptureChar.java` (18 lines) - Mixin into KeyboardHandler.class | Inject:charTyped | declares MixinKeyBindCaptureChar
- `MixinKeyBindCaptureKeyboard.java` (20 lines) - Mixin into Keyboard.class | Inject:next | declares MixinKeyBindCaptureKeyboard
- `MixinKeyBindCaptureMouse.java` (20 lines) - Mixin into Mouse.class | Inject:next | declares MixinKeyBindCaptureMouse
- `MixinLevelLoadingProgress.java` (53 lines) - Mixin into LevelLoadingScreen.class | Inject:<init>,render | declares MixinLevelLoadingProgress
- `MixinLevelLoadingScreen.java` (164 lines) - Mixin into LevelLoadingScreen.class | Inject:<init>,onClose,render | declares MixinLevelLoadingScreen
- `MixinManageServerScreen.java` (231 lines) - Mixin into ManageServerScreen.class | Inject:init,onAdd,tick,keyPressed,mouseClicked,render,buttonClicked | declares MixinManageServerScreen
- `MixinMinecraft.java` (72 lines) - Mixin into Minecraft.class | Inject:<init>,runTick,runGame; ModifyExpressionValue:tick,renderFrame,runTick,runGame | declares MixinMinecraft
- `MixinMinecraftStartGame.java` (50 lines) - Mixin into Minecraft.class | Inject:setWorld,startGame | declares MixinMinecraftStartGame
- `MixinMinecraftSystemReport.java` (63 lines) - Mixin into Minecraft.class | WrapMethod:fillReport,populateCrashReport | declares MixinMinecraftSystemReport
- `MixinMinecraftTitle.java` (27 lines) - Mixin into Minecraft.class | ModifyReturnValue:createTitle; ModifyArg:initDisplay | declares MixinMinecraftTitle
- `MixinMinecraftWorldLoad.java` (66 lines) - Mixin into Minecraft.class | Inject:doWorldLoad,startGame; WrapOperation:doWorldLoad | declares MixinMinecraftWorldLoad
- `MixinMouseHandler.java` (33 lines) - Mixin into MouseHandler.class | Inject:onButton,onPress | Tracks the mouse buttons while a screen is open, which MouseHandler.isLeftPressed doesn't, for dragging the vanilla pause menu's player preview. | declares MixinMouseHandler
- `MixinOnlineServerEntry.java` (477 lines) - Mixin into ServerSelectionList.OnlineServerEntry.class | Inject:render,renderContent,extractContent,mouseClicked,keyPressed,swap,updateServerList,getNarration; ModifyVariable:render,renderContent,extractContent; ModifyExpressionValue:render,renderContent,extractContent; WrapOperation:keyPressed,mouseClicked,render,swap | declares MixinOnlineServerEntry
- `MixinOptionsScreen.java` (89 lines) - Mixin into OptionsScreen.class | ModifyExpressionValue:render; Inject:init | declares MixinOptionsScreen
- `MixinOptionsScreenButton.java` (25 lines) - Mixin into OptionsScreen.class | Inject:init,buttonClicked | declares MixinOptionsScreenButton
- `MixinPanorama.java` (48 lines) - Mixin into Panorama.class | ModifyExpressionValue | declares MixinPanorama
- `MixinPauseScreen.java` (81 lines) - Mixin into PauseScreen.class | ModifyExpressionValue:createPauseMenu; Inject:init,buttonClicked | Renames the pause menu's dedicated LAN button, and on 1.8.9 adds the player panel's buttons (see PauseMenuPanel). | declares MixinPauseScreen
- `MixinPlayerTabOverlay.java` (188 lines) - Mixin into PlayerTabOverlay.class | WrapOperation:render; WrapMethod:render | declares MixinPlayerTabOverlay
- `MixinProgressRenderer.java` (39 lines) - Mixin into ProgressRenderer.class | ModifyExpressionValue:progressStagePercentage; Inject:progressStagePercentage | declares MixinProgressRenderer
- `MixinRealmsConnect.java` (18 lines) - Mixin into RealmsConnect.class | Inject:connect | declares MixinRealmsConnect
- `MixinRenderTarget.java` (17 lines) - Mixin into RenderTarget.class | declares MixinRenderTarget
- `MixinScreen.java` (213 lines) - Mixin into Screen.class | Inject:renderBackground,render,drawBackgroundTexture; WrapMethod | declares MixinScreen
- `MixinScreenWatermark.java` (55 lines) - Mixin into Screen.class | Inject:render | declares MixinScreenWatermark
- `MixinServerSelectionList.java` (409 lines) - Mixin into ServerSelectionList.class | Inject:refreshEntries,setServers,size,getEntry | declares MixinServerSelectionList
- `MixinSession.java` (35 lines) - Caches UUID parsing of the session profile.
- `MixinTabButton.java` (47 lines) - Mixin into TabButton.class | WrapMethod | declares MixinTabButton
- `MixinTitleScreen.java` (62 lines) - Mixin into TitleScreen.class | WrapMethod:init; Inject:drawBackground,buttonClicked | argentum skips clearing the default framebuffer, which the panorama blur draws into, clear it manually | declares MixinTitleScreen
- `MixinUnopenedPack.java` (43 lines) - Mixin into ResourcePacks.UnopenedPack.class | ModifyArg:bindIcon | declares MixinUnopenedPack
- `MixinWatermarkMouse.java` (32 lines) - Mixin into MouseHandler.class | Inject:onButton,onPress | declares MixinWatermarkMouse
- `MixinWorldOptionsScreen.java` (43 lines) - Mixin into WorldOptionsScreen.class | WrapMethod:multiplayerOptions | 26.3 moved the Open to LAN flow into World Options, so that screen's Multiplayer section is swapped for the PolyPlus host flow. | declares MixinWorldOptionsScreen

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/nameplate/**

- `MixinNameplateMaterialDraw.java` (58 lines) - Mixin into PreparedRenderType.class | WrapOperation:draw,drawFromBuffer | declares MixinNameplateMaterialDraw
- `MixinNameplateOwnTag.java` (37 lines) - Mixin into LivingEntityRenderer.class | ModifyReturnValue:shouldShowName,shouldRenderNameTag | declares MixinNameplateOwnTag
- `MixinNameplatePackEncoder.java` (67 lines) - Mixin into com.mojang.renderpearl.backend.opengl.GlCommandEncoder | Inject:setupDraw,applyPipelineState,trySetup,executeDraw,submitRenderPass,finishRenderPass | declares MixinNameplatePackEncoder
- `MixinNameplatePackPipeline.java` (18 lines) - Mixin into GlRenderPipeline.class | Inject:bind | declares MixinNameplatePackPipeline
- `MixinNameplatePackVertexBuffer.java` (53 lines) - Mixin into VertexBuffer.class | Inject:drawWithShader,_drawWithShader | declares MixinNameplatePackVertexBuffer
- `MixinNameplatePreparedType.java` (19 lines) - Mixin into RenderType.class | Inject:prepare | declares MixinNameplatePreparedType
- `NameplateDeviceBackendAccessor.java` (14 lines) - Mixin into GpuDevice.class | Accessor:backend | declares NameplateDeviceBackendAccessor
- `NameplateGlPipelinesAccessor.java` (16 lines) - Mixin into com.mojang.blaze3d.opengl.GlDevice | Accessor:pipelineCache | declares NameplateGlPipelinesAccessor
- `NameplatePipelineCacheAccessor.java` (21 lines) - Mixin into RenderSystem.class | Accessor:currentPipelineCache,fallbackPipelineCache | declares NameplatePipelineCacheAccessor
- `NameplatePipelineCacheMapAccessor.java` (17 lines) - Mixin into PipelineCache.class | Accessor:cache | declares NameplatePipelineCacheMapAccessor
- `NameplateVulkanPipelinesAccessor.java` (17 lines) - Mixin into VulkanDevice.class | Accessor:pipelineCache | declares NameplateVulkanPipelinesAccessor

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/nameplate/render/**

- `MixinDisplayTag.java` (298 lines) - Mixin into DisplayRenderer.TextDisplayRenderer.class | Inject:extractRenderState,renderInner; ModifyArg:submitInner,renderInner; WrapOperation:submitInner,renderInner; WrapWithCondition:submitInner; ModifyExpressionValue:renderInner | declares MixinDisplayTag
- `MixinDisplayTagState.java` (25 lines) - Mixin into TextDisplayEntityRenderState.class | declares MixinDisplayTagState
- `MixinNameTagCapture.java` (159 lines) - Mixin into SubmitNodeCollection.class | ModifyExpressionValue:submitNameTag,add; WrapOperation:renderNameTag | declares MixinNameTagCapture
- `MixinNameTagEntity.java` (135 lines) - Mixin into EntityRenderer.class | WrapOperation:submitNameDisplay,renderNameTag; Inject:renderNameTag; ModifyArg:renderNameTag | declares MixinNameTagEntity
- `MixinNameTagFrame.java` (110 lines) - Mixin into LevelRenderer.class | Inject:submitFeatures,submitEntities,render; WrapOperation:render | declares MixinNameTagFrame
- `MixinNameTagFrameEnd.java` (48 lines) - Mixin into DynamicGpuData.class | Inject:reset,flipFrame | declares MixinNameTagFrameEnd
- `MixinNameTagPlayer.java` (223 lines) - Mixin into AvatarRenderer.class | Inject:extractRenderState; WrapOperation:submitNameTag,renderNameTag | declares MixinNameTagPlayer
- `MixinNameTagSneak.java` (69 lines) - Mixin into LivingEntityRenderer.class | WrapOperation:renderNameTag; Inject:renderNameTag; ModifyArg:renderNameTag | declares MixinNameTagSneak
- `MixinNameTagState.java` (33 lines) - Mixin into AvatarRenderState.class | declares MixinNameTagState

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/network/**

- `MixinClientCommonPacketListenerImpl.java` (45 lines) - Rewrites the P2P placeholder resource-pack URL to the local PackHttpBridge.
- `MixinConnection.java` (34 lines) - Swaps Netty's channel class for EosP2PChannel when connecting to the P2P placeholder address.
- `MixinPlayerManager.java` (20 lines) - Offers the host's shared resource pack to each joining player.
- `MixinServerConnectionListener.java` (113 lines) - Makes the integrated server also listen on an EOS P2P server channel (and redirects the local address) when hosting.
- `MixinServerGamePacketListenerImpl.java` (55 lines) - Alerts the host when a P2P guest times out.
- `ServerCommonPacketListenerAccessor.java` (25 lines) - Mixin into ServerCommonPacketListenerImpl.class | Accessor:connection | declares ServerCommonPacketListenerAccessor

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/**

- `PackFolderRepositorySourceMixin.java` (139 lines) - Mixin into FolderRepositorySource.class | Inject:loadPacks | declares PackFolderRepositorySourceMixin
- `PackResourcePacksMixin.java` (71 lines) - Mixin into ResourcePacks.class | Inject:discoverAvailablePacks | declares PackResourcePacksMixin
- `PackUnopenedPackMixin.java` (46 lines) - Mixin into ResourcePacks.UnopenedPack.class | Inject:getName,toString | declares PackUnopenedPackMixin

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/pause/**

- `MixinPauseCamera.java` (75 lines) - Mixin into Camera.class | Inject:alignWithEntity,setup | declares MixinPauseCamera
- `MixinPauseCulling.java` (38 lines) - Mixin into SectionOcclusionGraph.class | Inject:update,setupRender | declares MixinPauseCulling
- `MixinPauseHand.java` (49 lines) - Mixin into FirstPersonHandsAndItemsRenderer.class | Inject:submitHandsWithItems,renderHandsWithItems,renderInFirstPerson | declares MixinPauseHand
- `MixinPauseRenderer.java` (107 lines) - Mixin into GameRenderer.class | Inject:render,bobHurt,applyHurtCam,getFov,transformCamera | declares MixinPauseRenderer

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/pets/**

- `MixinPetExtract.java` (39 lines) - Mixin into LevelExtractor.class | Inject:extractVisibleEntities | declares MixinPetExtract
- `MixinPetOwnerParts.java` (58 lines) - Mixin into PlayerModel.class | Inject:setupAnim,setupAnimation | declares MixinPetOwnerParts
- `MixinPetRender.java` (106 lines) - Mixin into LevelRenderer.class | Inject:submitEntities,collectVisibleEntities,renderEntities,renderLevel | declares MixinPetRender

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/ping/**

- `MixinPingHud.java` (63 lines) - Mixin into Hud.class | Inject:extractRenderState,render | declares MixinPingHud
- `MixinPingPick.java` (22 lines) - Mixin into Minecraft.class | Inject:pickBlockOrEntity,pickBlock,doPick | declares MixinPingPick
- `MixinPingWheelKeys.java` (69 lines) - Mixin into KeyboardHandler.class | Inject:keyPress; WrapWithCondition:tick; ModifyExpressionValue:tick | declares MixinPingWheelKeys
- `MixinPingWheelMouse.java` (67 lines) - Mixin into MouseHandler.class | Inject:turnPlayer,onScroll,onButton,onPress; WrapWithCondition:render | declares MixinPingWheelMouse
- `PingFovInvoker.java` (13 lines) - Mixin into GameRenderer.class | Invoker:getFov | declares PingFovInvoker
- `PingPickInvoker.java` (17 lines) - Mixin into Minecraft.class | Invoker:pickBlockOrEntity,pickBlock,doPick | declares PingPickInvoker

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/privacy/**

- `MixinAbstractSignEditScreen.java` (50 lines) - Prevents sign text from resolving blocked translation keys (anti-fingerprint).
- `MixinAnvilScreen.java` (24 lines) - Prevents anvil item names from resolving blocked translation keys.
- `MixinClientLanguage.java` (58 lines) - Tracks what blocked keys translate to in other packs so the unblocked value can be shown.

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/client/signals/**

- `MixinLivingEntitySwing.java` (62 lines) - Mixin into LivingEntity.class | Inject:swing,swingArm | declares MixinLivingEntitySwing
- `SignalsTimerAccessor.java` (14 lines) - Mixin into Minecraft.class | Accessor:timer | declares SignalsTimerAccessor

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/argentum/**

- `MixinArgentumOptionPages.java` (51 lines) - Mixin into dev.rdh.argentum.impl.gui.ArgentumOptionPages | ModifyReceiver:general | declares MixinArgentumOptionPages
- `MixinCeleritasBlockEntityLobby.java` (30 lines) - Mixin into dev.rdh.argentum.impl.render.terrain.ArgentumWorldRenderer | WrapWithCondition:renderBlockEntityList | declares MixinCeleritasBlockEntityLobby
- `MixinCeleritasShaderChunkRendererLobby.java` (106 lines) - Mixin into org.embeddedt.embeddium.impl.render.chunk.ShaderChunkRenderer | Inject:compileProgram,begin,delete | declares MixinCeleritasShaderChunkRendererLobby
- `MixinCeleritasShaderLoaderLobby.java` (29 lines) - Mixin into org.embeddedt.embeddium.impl.render.shader.ShaderLoader | Inject:getShaderSource | declares MixinCeleritasShaderLoaderLobby
- `MixinTextBatcher.java` (67 lines) - Mixin into dev.rdh.argentum.impl.render.gui.TextBatcher | ModifyArg:layout,vertex; ModifyExpressionValue:layout | Argentum tints every glyph with the text color; draw the badge and emoji untinted and without a shadow, | declares MixinTextBatcher

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/betterf3/**

- `MixinBetterF3Bossbar.java` (30 lines) - Mixin into BossHealthOverlay.class | ModifyExpressionValue:@MixinSquared:Handler | declares MixinBetterF3Bossbar

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/blur/**

- `MixinBlurRenderer.java` (19 lines) - Mixin into eu.midnightdust.blur.BlurRenderer | Inject:shouldBlur | declares MixinBlurRenderer

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/clothconfig/**

- `MixinGsonConfigSerializer.java` (34 lines) - Mixin into me.shedaniel.autoconfig.serializer.GsonConfigSerializer | WrapOperation:deserialize | Gson returns null for a 0 byte file causing AutoConfig to crash | declares MixinGsonConfigSerializer

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/confirmdisconnect/**

- `MixinConfirmDisconnectPauseScreen.java` (66 lines) - Mixin into PauseScreen.class | ModifyExpressionValue:@MixinSquared:Handler; ModifyArg:@MixinSquared:Handler | declares MixinConfirmDisconnectPauseScreen
- `MixinConfirmDisconnectScreen.java` (30 lines) - Mixin into dev.microcontrollers.confirmdisconnect.ConfirmDisconnectScreen | ModifyExpressionValue:lambda$init$1 | declares MixinConfirmDisconnectScreen

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/distanthorizons/**

- `MixinDhClientApi.java` (45 lines) - Mixin into com.seibel.distanthorizons.core.api.internal.ClientApi | Inject:renderLods,renderDeferredLodsForShaders,renderFadeOpaque,renderFadeTransparent | declares MixinDhClientApi
- `MixinDhClientWorlds.java` (39 lines) - Mixin into com.seibel.distanthorizons.core.world.DhClientWorld | Inject:getOrLoadLevel | declares MixinDhClientWorlds
- `MixinDhSharedApi.java` (32 lines) - Mixin into com.seibel.distanthorizons.core.api.internal.SharedApi | Inject:applyChunkUpdate | declares MixinDhSharedApi
- `MixinDhVanillaFog.java` (28 lines) - Mixin into com.seibel.distanthorizons.common.commonMixins.MixinVanillaFogCommon | Inject:cancelFog | declares MixinDhVanillaFog

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/dynamicfps/**

- `MixinDynamicFPSMod.java` (33 lines) - Mixin into dynamic_fps.impl.DynamicFPSMod | Inject:powerState,checkForRender,isDisabled | declares MixinDynamicFPSMod

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/entityculling/**

- `MixinNMSCullingHelper.java` (17 lines) - Mixin into dev.tr7zw.entityculling.NMSCullingHelper | Inject:ignoresCulling | declares MixinNMSCullingHelper

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/essential/**

- `MixinEssentialPartner.java` (17 lines) - Mixin into gg.essential.partnermod.EssentialPartner | WrapMethod:createButton | declares MixinEssentialPartner
- `MixinModalManager.java` (19 lines) - Mixin into gg.essential.partnermod.modal.ModalManager | WrapMethod:registerEvents,setModal | declares MixinModalManager
- `MixinPartnerModConfig.java` (15 lines) - Mixin into gg.essential.partnermod.PartnerModConfig | ModifyReturnValue:shouldHideButtons | declares MixinPartnerModConfig

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/euphoria/**

- `MixinSodiumConsole.java` (23 lines) - Mixin into com.euphoriapatches.euphoria_patcher.integration.sodium.SodiumConsole | WrapMethod:logMessage | SodiumConsole moved from `integration` to `integration.sodium` in EuphoriaPatcher 1.10.0; keep both. | declares MixinSodiumConsole

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/evergreenhud/**

- `MixinEvergreenMediaHud.java` (19 lines) - Mixin into org.polyfrost.evergreenhud.client.hud.media.MediaHud | Inject:click | declares MixinEvergreenMediaHud

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/fabric/**

- `MixinClientPlayNetworkAddon.java` (19 lines) - Mixin into net.fabricmc.fabric.impl.networking.client.ClientPlayNetworkAddon | Inject:invokeInitEvent | declares MixinClientPlayNetworkAddon

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/fullbright/**

- `MixinLegacyLight.java` (28 lines) - Mixin into org.polyfrost.fullbright.legacy.LegacyLight | Inject:shouldBrighten | declares MixinLegacyLight

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/hotwire/**

- `MixinHotwireClientWarning.java` (21 lines) - Mixin into dev.moon.hotwire.fabric.ClientWarning | ModifyExpressionValue:openWhenReady | Hotwire opens its own screen over the main menu on every launch until its owner note is dismissed, which is meant for modified clients but also hits every new player. | declares MixinHotwireClientWarning

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/iris/**

- `MixinIrisCommonUniforms.java` (24 lines) - Mixin into net.irisshaders.iris.uniforms.CommonUniforms | Inject:addDynamicUniforms | declares MixinIrisCommonUniforms
- `MixinIrisDHCompat.java` (42 lines) - Mixin into net.irisshaders.iris.compat.dh.DHCompat | ModifyExpressionValue:<init>; Inject:checkFrame,hasRenderingEnabled | declares MixinIrisDHCompat
- `MixinIrisFinalPass.java` (17 lines) - Mixin into net.irisshaders.iris.pipeline.IrisRenderingPipeline | Inject:finalizeLevelRendering | declares MixinIrisFinalPass
- `MixinIrisPipelineManager.java` (20 lines) - Mixin into net.irisshaders.iris.pipeline.PipelineManager | ModifyVariable:preparePipeline | declares MixinIrisPipelineManager
- `MixinIrisTransformPatcher.java` (36 lines) - Mixin into net.irisshaders.iris.pipeline.transform.TransformPatcher | ModifyVariable:patchSodium | declares MixinIrisTransformPatcher

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/lambdynlights/**

- `MixinLambDynLights.java` (39 lines) - Mixin into dev.lambdaurora.lambdynlights.LambDynLights | Inject:onEndLevelTick,addLightSource,getDynamicLightLevel | declares MixinLambDynLights

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/mountopacity/**

- `MixinEntityHook.java` (45 lines) - Mixin into dev.microcontrollers.mountopacity.hook.EntityHook | ModifyExpressionValue:setRenderLayer,<clinit> | the static field would otherwise pin the first player, and with it that player's level, for the whole session | declares MixinEntityHook

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/oneconfig/**

- `MixinComposeScreen.java` (36 lines) - Mixin into ComposeScreen.class | Inject:render | declares MixinComposeScreen
- `MixinEventManager.java` (26 lines) - Mixin into EventManager.class | Inject:post | declares MixinEventManager
- `MixinExternalSounds.java` (40 lines) - Mixin into org.polyfrost.oneconfig.internal.ui.sound.ExternalSounds | WrapOperation:* | declares MixinExternalSounds
- `MixinGlHost.java` (33 lines) - Mixin into org.polyfrost.compose.minecraft.render.gl.GlHost | Inject:draw | declares MixinGlHost
- `MixinUiSounds.java` (47 lines) - Mixin into org.polyfrost.oneconfig.internal.ui.sound.UiSounds | Inject:startAmbienceIfEnabled | declares MixinUiSounds

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/polyblur/**

- `MixinPolyBlurConfigLobby.java` (17 lines) - Mixin into org.polyfrost.polyblur.client.PolyBlurConfig | Inject:isEnabled | declares MixinPolyBlurConfigLobby

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/polyhitbox/**

- `MixinPolyHitboxRenderer.java` (17 lines) - Mixin into org.polyfrost.polyhitbox.render.HitboxRenderer | Inject:beginFrame | declares MixinPolyHitboxRenderer

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/polytime/**

- `MixinPolyTimeClockInstance.java` (21 lines) - Mixin into ClientClockManager.ClientClockInstance.class | Inject:totalTicks | declares MixinPolyTimeClockInstance
- `MixinPolyTimeClockManager.java` (27 lines) - Mixin into ClientClockManager.class | Inject:getTotalTicks | declares MixinPolyTimeClockManager
- `MixinPolyTimeLevelData.java` (21 lines) - Mixin into ClientLevel.ClientLevelData.class | Inject:getDayTime | declares MixinPolyTimeLevelData
- `MixinPolyTimeWorldData.java` (21 lines) - Mixin into WorldData.class | Inject:getTimeOfDay | declares MixinPolyTimeWorldData
- `PolyTimeClockInstanceAccessor.java` (12 lines) - Mixin into net.minecraft.client.ClientClockManager$ClockInstance | Accessor:totalTicks | declares PolyTimeClockInstanceAccessor

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/polytone/**

- `MixinPolytoneFabric.java` (16 lines) - Mixin into net.mehvahdjukaar.polytone.platform.PolytoneFabric | Inject:addToProfiles | declares MixinPolytoneFabric

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/renderscale/**

- `MixinRenderScaleLobby.java` (48 lines) - Mixin into dev.zelo.renderscale.RenderScale | Inject:getRenderScaleFactor,setShouldScale,updateDynamicScale | declares MixinRenderScaleLobby

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/sodium/**

- `MixinDefaultChunkRendererLobby.java` (66 lines) - Mixin into net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer | Inject:prepare,render; WrapOperation:render | declares MixinDefaultChunkRendererLobby
- `MixinRenderSectionManager.java` (18 lines) - Mixin into net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager | Inject:getSearchDistance | declares MixinRenderSectionManager
- `MixinShaderChunkRendererLobby.java` (140 lines) - Mixin into net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer | Inject:compileProgram,begin,delete | declares MixinShaderChunkRendererLobby
- `MixinShaderChunkRendererPipelineLobby.java` (203 lines) - Mixin into net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer | Inject:compileProgram; ModifyExpressionValue; ModifyArg | declares MixinShaderChunkRendererPipelineLobby
- `MixinShaderLoaderLobby.java` (59 lines) - Mixin into net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader | ModifyVariable:loadShader; Inject:getShaderSource | declares MixinShaderLoaderLobby
- `MixinSodiumConfigBuilder.java` (51 lines) - Mixin into net.caffeinemc.mods.sodium.client.gui.SodiumConfigBuilder | ModifyExpressionValue:buildGeneralPage | declares MixinSodiumConfigBuilder
- `MixinSodiumWorldRendererLobby.java` (22 lines) - Mixin into net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer | Inject:extractBlockEntities | declares MixinSodiumWorldRendererLobby

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/soundfix/**

- `MixinSoundBufferLibrary.java` (90 lines) - Mixin into io.github.moehreag.soundfix.sounds.SoundBufferLibrary | Inject:<init>,clear; WrapOperation:* | declares MixinSoundBufferLibrary
- `SoundBufferAccessor.java` (14 lines) - Mixin into io.github.moehreag.soundfix.b3d_audio.SoundBuffer | Accessor:hasAlBuffer | declares SoundBufferAccessor

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/spatialgui/**

- `MixinSpatialGUIClient.java` (19 lines) - Mixin into org.tastytrash.spatialGUI.client.SpatialGUIClient | Inject:shouldHookScreen | declares MixinSpatialGUIClient

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/voicechat/**

- `MixinClientManager.java` (20 lines) - Mixin into de.maxhenkel.voicechat.voice.client.ClientManager | WrapMethod:resolveAddress | declares MixinClientManager

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/waveycapes/**

- `MixinCustomCapeRenderer.java` (36 lines) - Mixin into dev.tr7zw.waveycapes.render.CustomCapeRenderer | WrapMethod:modifyPoseStack | declares MixinCustomCapeRenderer
- `MixinCustomCapeRenderLayer.java` (22 lines) - Mixin into dev.tr7zw.waveycapes.renderlayers.CustomCapeRenderLayer | Inject:submit | declares MixinCustomCapeRenderLayer
- `MixinPlayerWrapper.java` (33 lines) - Mixin into dev.tr7zw.transition.mc.entitywrapper.PlayerWrapper | ModifyReturnValue:getCapeTexture | declares MixinPlayerWrapper

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/compat/wwaypoints/**

- `MixinLocalPlayer.java` (30 lines) - Mixin into LocalPlayer.class | WrapMethod:isShiftKeyDown | wWaypoints forces this on as soon as its toggle flips at the end of the client tick, but vanilla crouches off the | declares MixinLocalPlayer
- `MixinServerFeaturePolicy.java` (32 lines) - Mixin into com.wwaypoints.client.ServerFeaturePolicy | ModifyReturnValue:disabledMask,allows | Hypixel doesn't send wWaypoints' server-side opt-out, so it has to be enforced on the client | declares MixinServerFeaturePolicy
- `MixinSharingLiveConnection.java` (20 lines) - Mixin into com.wwaypoints.client.sharing.SharingLiveConnection | Inject:announceConnected | the backend connection only matters to users with Patreon-powered waypoint sharing | declares MixinSharingLiveConnection
- `MixinToggleSneakService.java` (24 lines) - Mixin into com.wwaypoints.client.ToggleSneakService | WrapOperation:forceDisable | 0.8.0's forceDisable runs every tick while sneak modifications are disallowed, and releasing the vanilla sneak key | declares MixinToggleSneakService
- `MixinUiToast.java` (23 lines) - Mixin into com.wwaypoints.client.screen.UiToast | ModifyArg:post* | the short post overload already titles its toasts wWaypoints | declares MixinUiToast
- `ServerFeaturePolicyInvoker.java` (18 lines) - Mixin into com.wwaypoints.client.ServerFeaturePolicy | Invoker:notifyListeners | declares ServerFeaturePolicyInvoker

**PolyPlus/src/main/java/org/polyfrost/polyplus/mixin/**

- `MixinCrashReport.java` (42 lines) - Mixin into CrashReport.class | Inject:<init>; ModifyReturnValue | declares MixinCrashReport
- `MixinSystemReport.java` (57 lines) - Mixin into SystemReport.class | WrapMethod:setDetail | declares MixinSystemReport
- `PolyPlusMixinPlugin.java` (88 lines) - Mixin plugin that only applies compat mixins when the target mod is present and its version matches the tested version prefix.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/api/lobby/**

- `LobbyApi.kt` (47 lines) - declares LobbyApi
- `LobbyTypes.kt` (78 lines) - declares LobbyPhase, LobbyMode, AvatarRole, Avatar, LobbyState, LobbyListener, LobbyInputs, LobbyHandle

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/api/pause/**

- `PauseWidget.kt` (47 lines) - declares PauseWidget, PauseWidgetContext
- `PauseWidgets.kt` (35 lines) - declares PauseWidgets

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/**

- `BackendUrl.kt` (18 lines) - Backend base URLs: production https://plus.polyfrost.org, staging, localhost:8080.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/bedrock/**

- `BedrockConstants.kt` (7 lines) - declares BedrockConstants

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/bedrock/geometry/**

- `PlayerModelBone.kt` (103 lines) - import org.polyfrost.polyplus.compat.OverflowAnimationsCompat | declares PlayerModelBone

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/bedrock/render/**

- `BedrockAttachedModelRenderer.kt` (42 lines) - Two-sided, as cosmetics are modelled. | declares BedrockAttachedModelRenderer

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/**

- `CosmeticCommands.kt` (443 lines) - Reports progress and the outcome of the action on the main thread. | declares CosmeticCommands, Source, commands
- `CosmeticEquipChoice.kt` (49 lines) - declares EquipChoice, Chosen, NotOwned, NoSuchVariant, Empty | key funs: lockerChips, commandNumber, equipChoice
- `CosmeticMotion.kt` (11 lines) - declares CosmeticMotion
- `CosmeticPhysics.kt` (11 lines) - declares CosmeticPhysics

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/assets/**

- `AnimationLength.kt` (48 lines) - declares AnimationLength
- `AssetArchive.kt` (130 lines) - Safe zip extraction: entry count/size/total limits, zip-slip path check, disk-full detection, vertical sprite-sheet frame detection.
- `AttachedCosmeticParser.kt` (225 lines) - plusrenderer attaches unparented Blockbench exports to the slot's body part and reads sheets off the PNG's size | declares ParsedAttachedCosmetic, AttachedCosmeticParser
- `CosmeticBundles.kt` (133 lines) - declares CosmeticBundles, Parsed, Worn, Loaded, Legacy, Rejected
- `DiskAssetReader.kt` (62 lines) - The bundle's texture (preferring one under `textures/`). | declares DiskAssetReader, Asset
- `RemoteTextures.kt` (245 lines) - the texture closes the image once it has one, until then nothing else will | declares RemoteTextures, Staged

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/**

- `AssetTrimTimer.kt` (21 lines) - declares AssetTrimTimer
- `BillingService.kt` (72 lines) - declares BillingService, AlreadyOwnedException, CheckoutOutcome
- `BundleCatalog.kt` (42 lines) - declares FeaturedBundle, BundleCatalog
- `CachedCape.kt` (169 lines) - a static cape is uploaded once, so its decoded copy is dropped after that | declares CachedCape | key funs: capeFrameIndex, capeMillisPerFrameFromName, capeFrameOffset
- `CacheEviction.kt` (11 lines) - declares CacheEviction
- `CapeResolver.kt` (180 lines) - decide() runs for every getSkin call on the render thread; a plain mirror skips the snapshot read there. | declares CapeDecision, CapeResolver, Keep, PlayerSkinCache, Entry

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/colors/**

- `ColorSaveLedger.kt` (102 lines) - declares AckSupport, SaveVerdict, Saved, Rejected, Unconfirmed, ColorSaveLedger, Entry
- `ColorSaveRules.kt` (315 lines) - declares LookChanges, ColourChoices, LookQueue, ParticleSaveBlock, AuraChanges, PaletteJobs, ColourSaveLocks, EditorSessions, Out | key funs: ownPalettes, snapshotWorn, holdUntilSettled, particleSaveBlock, auraHold, auraSwapBlocked, outfitColourLocks
- `ColourSaves.kt` (77 lines) - declares ColourSaves, Hold
- `CosmeticColors.kt` (491 lines) - declares ColorSaveException, SavedColors, CosmeticColors, PendingSave
- `CosmeticPalettes.kt` (218 lines) - declares PaletteSlot, CosmeticPalette, CosmeticPalettes, Entry
- `CustomPaletteOrder.kt` (88 lines) - declares CustomPaletteOrder, State | key funs: writeAtomically

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/**

- `CosmeticApi.kt` (21 lines) - declares CosmeticApi
- `CosmeticAssetCache.kt` (1060 lines) - Download + disk/memory cache for cosmetic bundles keyed by asset hash: 8 parallel downloads, retry 5 s->5 min, size/entry limits, zip-slip protection, disk eviction grace, cape sheets.
- `CosmeticCatalog.kt` (1005 lines) - Cosmetic definitions catalog: batched id lookups (100 per call, 500 ms batching), CatalogUpdated push with jitter, unknown-id refresh, groups/variants, PolyPlus-user set.
- `CosmeticEquipment.kt` (46 lines) - Equips into a free slot (returns false when the slot is already taken). | declares CosmeticEquipment, EquippedEntry
- `CosmeticLoadProgress.kt` (144 lines) - declares CosmeticLoadProgress, Snapshot
- `CosmeticRevision.kt` (60 lines) - declares CosmeticRevision
- `CosmeticService.kt` (237 lines) - declares CosmeticService, SkinModelUnknown
- `CosmeticStore.kt` (94 lines) - declares CosmeticStore, Sort
- `CosmeticSwatches.kt` (117 lines) - declares SwatchArt, Picture, Stripes, CosmeticSwatches
- `CosmeticSync.kt` (1132 lines) - Keeps cosmetics of visible players in sync: subscribes up to 512 players (64 per request), reconciles every 20 ticks, resubscribes every 600, applies equips/emotes/colours, trims caches after leaving.
- `DefinitionLookup.kt` (57 lines) - declares DefinitionRouteGate | key funs: requestedDefinitions, missingFromListing, definitionRouteMissing, mergeGroupVariants
- `DevBundles.kt` (243 lines) - declares DevBundles, Loaded
- `DevCrowd.kt` (189 lines) - declares DevCrowd, Spawned, Member, Pool
- `EmoteRevision.kt` (18 lines) - declares EmoteRevision
- `EquipmentSync.kt` (123 lines) - declares EquipmentRefreshTimedOut, SkinChangeGate, EquipmentSync | key funs: outfitLoadout, confirmEquipment
- `LocalAccountSkin.kt` (195 lines) - declares LocalAccountSkin, Resolved
- `LocalSkinOverride.kt` (42 lines) - declares LocalSkinOverride
- `MojangAuth.kt` (25 lines) - declares MojangAuth
- `MojangCapeService.kt` (270 lines) - Real Mojang cape switching through the session token (list owned capes, set/clear active).
- `MojangSkinService.kt` (349 lines) - Real Mojang skin upload/reset via session token, local skin override until the texture refreshes.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/moments/**

- `CosmeticMoments.kt` (250 lines) - declares CosmeticMoments, Detached, Attached
- `MomentChannel.kt` (119 lines) - declares MomentChannel
- `MomentCooldowns.kt` (27 lines) - declares MomentCooldowns
- `MomentEffects.kt` (38 lines) - declares Moment, MomentPlay, MomentEffects
- `MomentPayload.kt` (25 lines) - declares MomentPayload
- `Moments.kt` (376 lines) - declares Moments, Tracked, Pending, Seen | key funs: killVictimHidden, killPlaceKnown

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/outfits/**

- `OutfitApi.kt` (59 lines) - declares OutfitApi
- `OutfitLibrary.kt` (470 lines) - declares OutfitLibrary, Applied
- `OutfitModels.kt` (123 lines) - declares SkinModel, PlayerSkinInfo, OutfitInfo, LibraryState, Idle, Loading, Loaded, Unavailable, OutfitException, SkinResponse,  | key funs: outfitEquipment
- `SkinLibrary.kt` (655 lines) - Saved skin library: records skins worn per account, stores them, re-applies via MojangSkinService.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/**

- `ParseFailures.kt` (26 lines) - declares ParseFailures

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/render/**

- `AdditiveEffectTypes.kt` (180 lines) - declares AdditiveEffectTypes
- `CosmeticEffects.kt` (402 lines) - declares CosmeticEffects, EffectBatch, PreviewBatch, ModelBatch
- `CosmeticEquips.kt` (118 lines) - declares CosmeticEquips | key funs: bonusCueId, emptyBonusSlots, bonusCueChanges, releaseBonusSlots, claimBonusSlots
- `CosmeticOrigin.kt` (175 lines) - declares CosmeticOrigin
- `CosmeticPrepass.kt` (305 lines) - declares CosmeticPrepass
- `CosmeticRenderer.kt` (429 lines) - declares CosmeticRenderer, Draw, LegacyEmit
- `CosmeticRenderLayer.kt` (353 lines) - declares CosmeticRenderLayer | key funs: playerFor, resolveParticleColor, resolveChestplateEquipped, cosmeticEquipmentOf, isPreview, hiddenSlotsFor, slotHidden
- `CosmeticScene.kt` (1263 lines) - One cosmetic in its own plusrenderer scene, which attaches, animates and meshes it the same way every plusrenderer host does. | declares CosmeticScene, Paint, ClipPlay, MomentPlan, CosmeticRows, CustomColors, CosmeticSkin
- `CosmeticSoundPlayer.kt` (835 lines) - declares CosmeticSoundRef, CosmeticSoundLimits, RetiredBuffers, Entry, SoundReleases, StereoDownmix, CosmeticSoundLibrary, SoundF
- `CosmeticView.kt` (55 lines) - declares CosmeticView
- `CosmeticWearers.kt` (353 lines) - declares CosmeticWearers, Wearer, WearerIndex
- `DeferredPoses.kt` (26 lines) - declares PooledGeometry, DeferredPoses
- `DetailBudget.kt` (70 lines) - Adaptive LOD: smoothed per-frame cosmetic render cost vs 1.5 ms budget raises/lowers a pressure level that cuts full-detail player count, minimal beyond 64 blocks.
- `EffectColors.kt` (19 lines) - declares EffectColors
- `EquipCues.kt` (127 lines) - declares EquipCues
- `FirstPersonEffects.kt` (83 lines) - declares FirstPersonEffects
- `FirstPersonHands.kt` (119 lines) - declares FirstPersonHands, Hand
- `FirstPersonView.kt` (16 lines) - declares FirstPersonView
- `HostEffects.kt` (199 lines) - declares EffectSource, EffectMedia, HostEffects
- `PaletteTextures.kt` (280 lines) - declares PaletteTextures, Entry, Look, WornKey
- `PreviewCapeLayer.kt` (39 lines) - declares PreviewCapeLayer
- `PreviewEffects.kt` (56 lines) - declares PreviewEffects
- `WearerJumpRules.kt` (86 lines) - declares WearerJumpRules, WearerSlides, WearerJumpGate
- `WearerJumps.kt` (158 lines) - declares WearerJumps

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/**

- `RetiredTextures.kt` (30 lines) - declares RetiredTextures

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/runtime/**

- `AttachedCosmetic.kt` (49 lines) - declares AttachedCosmetic

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/sets/**

- `BonusEffects.kt` (83 lines) - declares BonusEffect, BonusEffects
- `BonusPreview.kt` (107 lines) - declares BonusPreview, Entry
- `BonusState.kt` (57 lines) - declares BonusState
- `DiscoveredBonuses.kt` (100 lines) - declares DiscoveredBonuses

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/signals/**

- `PlayerSignalRecord.kt` (224 lines) - declares PlayerSignalRecord
- `PlayerSignals.kt` (425 lines) - declares PlayerSignals
- `PlayerSignalsRenderAccess.kt` (7 lines) - declares PlayerSignalsRenderAccess

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/cosmetics/**

- `UnknownRefreshTracker.kt` (114 lines) - declares UnknownRefreshTracker, State, Pending, InFlight, Failed

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/**

- `CosmeticSounds.kt` (11 lines) - declares CosmeticSounds
- `CosmeticVisibility.kt` (13 lines) - declares CosmeticVisibility
- `CrashKind.kt` (27 lines) - declares CrashKind | key funs: markCrashKind
- `CrashOutcomeTracker.kt` (108 lines) - Outcome is read off the client because CrashPatch and NotEnoughCrashes recover further up the | declares CrashOutcomeTracker, Pending
- `DevBundleCommands.kt` (200 lines) - declares DevBundleCommands, Source, commands

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/emoji/**

- `EmojiChatPicker.kt` (407 lines) - declares PickerGraphics, EmojiChatPicker | key funs: width
- `EmojiFont.kt` (79 lines) - restored afterwards so Argentum don't flush their glyphs with the atlas bound | declares EmojiFont
- `EmojiRecents.kt` (59 lines) - declares EmojiRecents, State
- `EmojiRegistry.kt` (326 lines) - :shortcode: -> emoji mapping (PUA codepoints for an emoji font), conversion of outgoing chat back to shortcodes, suggestion search.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/emotes/conditions/**

- `EmoteConditions.kt` (32 lines) - declares EmoteConditions

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/emotes/context/**

- `ContextEmotes.kt` (263 lines) - declares ContextEmotes, Target, Found

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/emotes/duo/**

- `CancelledStarts.kt` (37 lines) - declares CancelledStarts, Entry
- `DuoEmoteHud.kt` (299 lines) - declares PixelRuns, DuoEmoteHud, Line
- `DuoEmoteRequests.kt` (13 lines) - declares DuoEmoteRequests
- `DuoEmotes.kt` (444 lines) - declares DuoEmotes, Partner, Nearby, Approach
- `DuoEmoteState.kt` (668 lines) - declares DuoEmoteState, SoloStart, Request, Ending, RequestPin, SentAsk, FailedAsk, PrivacySave
- `DuoNotices.kt` (67 lines) - declares NoticeQueue | key funs: duoNotice, othersWaiting
- `DuoPlacement.kt` (62 lines) - declares Spot, DuoPlacement
- `DuoPlayers.kt` (86 lines) - declares DuoPlayers
- `DuoStop.kt` (18 lines) - declares DuoStop
- `MarkerGhost.kt` (323 lines) - declares GhostPlayer, MarkerGhost
- `MarkerGhostRules.kt` (34 lines) - declares MarkerGhostRules

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/emotes/**

- `Emote.kt` (102 lines) - declares Emote, EmoteRequirement, EmoteRole, EmoteMark
- `EmoteApi.kt` (128 lines) - declares EmoteApi, PlayCancelled, EndedEmote
- `EmoteBundles.kt` (305 lines) - declares EmoteBundles, Clip
- `EmoteLoads.kt` (18 lines) - declares EmoteLoads, WheelSlot
- `EmotePlayGate.kt` (18 lines) - declares EmotePlayGate
- `EmotePlays.kt` (140 lines) - declares EmotePlays, Sent, Start | key funs: endsDevPlayback, snapshotSkips, snapshotSessions, snapshotActive, samePlayer
- `EmoteServerClock.kt` (38 lines) - declares EmoteServerClock
- `EmoteWheelKeybind.kt` (71 lines) - declares EmoteWheelKeybind
- `EmoteWheels.kt` (106 lines) - declares EmoteWheels, Stored

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/emotes/playback/**

- `EmoteController.kt` (435 lines) - declares EmoteClock, EmoteController, HoldStep
- `EmoteLayerPose.kt` (21 lines) - declares EmoteLayerPose
- `EmotePoser.kt` (263 lines) - declares EmotePoser
- `EmoteScene.kt` (287 lines) - declares EmoteScene
- `EmoteSceneClock.kt` (77 lines) - declares EmoteSceneClock
- `PartTransform.kt` (62 lines) - declares PartTransform

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/emotes/props/**

- `EmotePropLayer.kt` (170 lines) - declares EmotePropLayer | key funs: controllerOf
- `EmoteProps.kt` (101 lines) - declares EmotePropSkin, EmotePropDraw, EmoteProps

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/events/**

- `EventsRepository.kt` (227 lines) - declares SlotKey, EventsRepository
- `EventStreak.kt` (28 lines) - funs: eventStreak, daily
- `EventTheme.kt` (56 lines) - declares EventTheme | key funs: statusAt, stage, readyAt, runningAt

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/featured/**

- `FeaturedServerModels.kt` (274 lines) - declares OutlineStyle, Solid, Rainbow, None, Unsupported, OutlineStyleSerializer, UnknownOutlineStyles, FeaturedCampaign, Feature | key funs: normalizeServerAddress
- `FeaturedServers.kt` (362 lines) - declares FeaturedServers, CacheEnvelope, Dismissals, FeaturedServerCachePolicy
- `MainMenuFeaturedServer.kt` (44 lines) - reused across menu displays so the card keeps its ping results instead of re-pinging every time | declares MainMenuFeaturedServer
- `ServerFolders.kt` (194 lines) - declares ServerFolders, Sort, Group, State

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/features/**

- `AdaptiveBlurDefaults.kt` (155 lines) - Samples FPS for 5 s and picks PolyBlur sample counts from the headroom over the monitor refresh rate.
- `AdvancedModCards.kt` (33 lines) - declares AdvancedModCards
- `AfkProfiler.kt` (243 lines) - When AFK 3 min in singleplayer, records a 60 s Spark profile, scrubs home path/VM args, uploads (8 MB cap) for perf analysis.
- `BadMods.kt` (229 lines) - Problematic-mod warnings: fetches a curated bad-mods.json, matches installed jars by Modrinth hash/ID or name+author, suggests alternatives, dismiss/ignore.
- `BlockHighlightPresets.kt` (266 lines) - Named presets for Custom Block Highlight (depth, faces, rainbow, colours) applied through its Gson config by reflection.
- `DefaultModOrder.kt` (174 lines) - declares DefaultModOrder
- `DefaultSettings.kt` (577 lines) - First-launch defaults applied to vanilla options and bundled mods (Bobby, Controlify, ModMenu, CBH, ItemPhysic, wWaypoints...) via reflection, retried until configs exist.
- `GenericModNames.kt` (80 lines) - declares GenericModNames
- `JvmAdvisor.kt` (383 lines) - RAM analysis: compares -Xmx with host RAM, live-set, GC spikes, swap/memory pressure (Linux PSI, Windows load, macOS sysctl) and recommends heap/GC changes.
- `ModpackDiff.kt` (134 lines) - Logs differences between the installed mods and the OneClient Modrinth modpack (never downloads the .mrpack to avoid inflating counts).
- `OnboardingFeatures.kt` (956 lines) - 5: re-offered, onboarding used to seed it with CBH's own defaults instead of vanilla | declares OnboardingFeatures, ModCard
- `PerfTelemetry.kt` (295 lines) - Opt-in frame-time histogram (50 us fine buckets to 50 ms, then 1 ms), 5 min reports with p-quantiles, settings, CPU/GPU and a modpack hash.
- `PylonRawInput.kt` (44 lines) - declares PylonRawInput
- `SensitivityConverter.kt` (46 lines) - Converts Windows pointer speed (registry) to a matching Minecraft sensitivity for raw-input users.
- `StartupTimeNotice.kt` (40 lines) - declares StartupTimeNotice

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/host/**

- `HostWorldManager.kt` (342 lines) - "Host a world": lists singleplayer worlds with compat info, opens world, publishes via P2P (or LAN), game mode/cheats, binds the pending P2P listener to the integrated server, guest command handling.
- `P2PPeerAlerts.kt` (50 lines) - declares P2PPeerAlerts

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/launcher/**

- `AccountSwitch.kt` (149 lines) - declares AccountSwitch
- `LauncherAccountStore.kt` (132 lines) - declares LauncherAccountStore, StoredAccount, CredentialsStore
- `MicrosoftAuth.kt` (563 lines) - In-game Microsoft login (alt manager): loopback-redirect auth code or device code, Xbox Live -> XSTS -> Minecraft services, entitlement + profile checks.
- `MicrosoftAuthError.kt` (218 lines) - declares MsaAuthStep, MicrosoftAuthException, MicrosoftAuthErrors
- `OneLauncherAccounts.kt` (151 lines) - Store order is add order (newest last); the unsaved launch account predates all of them | declares OneLauncherAccounts, Account
- `SessionAccounts.kt` (67 lines) - declares SessionAccounts
- `SessionRefresh.kt` (421 lines) - "Automatically Refresh Session": on invalid-session login failures refreshes the account token and transparently retries the join.
- `SessionRefreshPrompt.kt` (68 lines) - import net.minecraft.client.gui.widget.ButtonWidget as Button | declares SessionRefreshPrompt, Stage

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/legal/**

- `LegalDocuments.kt` (84 lines) - declares LegalDocument, LegalDocuments

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/lobby/**

- `AdventBoard.kt` (292 lines) - declares AdventLayout, AdventDoorShape, AdventRect, AdventHinge, AdventBoardShape, AdventShapes, AdventMarkers, AdventInk, Advent
- `AmbienceQuiet.kt` (35 lines) - declares AmbienceQuiet
- `GiftLayout.kt` (725 lines) - declares GiftDoor, GiftHit, GiftPoint, GiftShape, GiftShapes, Bounds, GiftOffset, GiftDisc, GiftArc, GiftSeat, GiftChange, GiftPi
- `LobbyAdvent.kt` (432 lines) - declares DoorLook, BoardDoor, AdventFootprint, LobbyAdvent, Model, DoorTarget, Placed
- `LobbyAmbience.kt` (486 lines) - declares AmbienceSound, LobbyAmbience, Layer, Voice
- `LobbyAntics.kt` (199 lines) - declares LobbyAntics
- `LobbyAvatar.kt` (347 lines) - declares LobbyAvatar, Arrival
- `LobbyCapture.kt` (1309 lines) - declares LobbySpotAction, LobbySpotState, Idle, Blocked, Waiting, Surveying, Saving, Done, LobbySpotAccess, Hidden, Ready, LobbyC
- `LobbyCaptureGate.kt` (57 lines) - Only captures when safe: not in combat (200 ticks), not moving fast, FPS not dropping.
- `LobbyCaptureOptions.kt` (19 lines) - declares LobbyCaptureFrequency, LobbyCaptureView
- `LobbyCats.kt` (922 lines) - declares LobbyCats, Act, Playground, Kitty
- `LobbyCelebration.kt` (523 lines) - declares CelebrationBeat, CelebrationCue, CelebrationPlan, BurstBeat, BurstCue, BurstPlan, ChimeSound, ChimeNote, ChimePlan, Swir
- `LobbyCompat.kt` (302 lines) - declares LobbyContainers, LobbyCompat
- `LobbyEntities.kt` (233 lines) - declares LobbyEntities
- `LobbyEntrance.kt` (579 lines) - declares LobbyMotion, LobbyRoute, RunIn, DropIn, LobbyEntrance, View, Planner | key funs: obstacle, ground, highest
- `LobbyEvents.kt` (39 lines) - declares LobbyEvents
- `LobbyFlare.kt` (199 lines) - declares FlareCell, FlarePlan, LobbyFlare, Mode
- `LobbyFriends.kt` (150 lines) - declares LobbyFriend, LobbyCast, LobbyFriends, Retry
- `LobbyGaze.kt` (222 lines) - declares LobbyEase, LobbyGaze, Spring
- `LobbyGift.kt` (1343 lines) - declares GiftAnchor, GiftCell, GiftFigure, GiftView, GiftBox, GiftLatch, GiftSize, GiftSpot, GiftGlow, GiftSparkle, LobbyGift, Mo
- `LobbyGlass.kt` (79 lines) - declares GlassRegistry, LobbyGlass, Panel
- `LobbyGrab.kt` (378 lines) - declares LobbyGrab, Hold, Drop
- `LobbyHerobrine.kt` (733 lines) - declares LobbyHerobrine, State, Spot, Candidate, Search, Figure, Reach
- `LobbyHerobrineLayer.kt` (194 lines) - declares LobbyHerobrineLayer
- `LobbyHologram.kt` (339 lines) - declares LobbyHologram, Figure
- `LobbyLegacy.kt` (614 lines) - declares LobbyUtil, LobbyAccountSkins, Retry, LobbyMth, LobbySectionPos, LobbyBlocks, LobbyTag, LobbyBlockTags, LobbyPose, LobbyF | key funs: canBeReplaced, defaultBlockState, getFluidState, getCollisionShape, collisionTop, scale, lerp
- `LobbyLegacyGui.kt` (357 lines) - declares LobbyI18n, LobbyMotd, LobbyCommonComponents, LobbyPlayers, LobbyServerData, Type, State, ServerPackStatus, LobbyServerLi
- `LobbyLegacyRender.kt` (104 lines) - declares LobbyLegacyRender, Vec3Float
- `LobbyLog.kt` - 6L
- `LobbyMood.kt` (102 lines) - declares LobbyMood
- `LobbyMusic.kt` (17 lines) - declares LobbyMusic
- `LobbyNbt.kt` (81 lines) - funs: optCompound, optIntArray, optLongArray, optByteArray, optByte, optString, keyNames, compounds, compoundOrNull, stringOrN
- `LobbyPacks.kt` (345 lines) - declares LobbyScenePack, LobbyPacks, Local, Print, Stat
- `LobbyPipelines.kt` (426 lines) - declares LobbyPipelines
- `LobbyProps.kt` (589 lines) - declares PropLabel, Vector3d, PropScene, PropModel, LobbyProp, LobbyProps, Drawn, Text, PropDraw
- `LobbyRealm.kt` (15 lines) - declares LobbyRealm
- `LobbyRegistries.kt` (140 lines) - declares LobbyRegistries
- `LobbyReveal.kt` (38 lines) - declares LobbyReveal
- `LobbyScene.kt` (2929 lines) - declares LobbyScene, Phase, Label, Live, Sight, Driven, Saved, Binding, Loaded, Projector, LobbyFraming, Reaction, Shot
- `LobbySceneScore.kt` (665 lines) - Scores candidate capture spots (openness, sky light, headroom, interest) and rejects bad scenes (min score 34).
- `LobbySceneStore.kt` (559 lines) - declares LobbySceneEntry, SceneMode, LobbySceneStore, State
- `LobbySeason.kt` (6 lines) - declares LobbySeason
- `LobbySession.kt` (69 lines) - declares LobbySession
- `LobbySky.kt` (521 lines) - declares LobbySky
- `LobbySnapshot.kt` (424 lines) - Captures a radius-6 chunk area (16 below/48 above anchor) of blocks, biomes, light and block entities into a compact NBT scene for the 3D lobby, with privacy filtering.
- `LobbySodiumUniforms.kt` (98 lines) - declares LobbySodiumUniforms
- `LobbySodiumWave.kt` (121 lines) - declares LobbySodiumWave, Flavour
- `LobbySoundGate.kt` (117 lines) - declares LobbySoundGate, Group
- `LobbyStage.kt` (766 lines) - declares LobbySlot, LobbyShot, LobbyStage, Solver, Box, Figure, Frame, Candidate, Gathering, Crowd
- `LobbyTime.kt` (62 lines) - declares LobbyTime
- `LobbyVulkanFlip.kt` (17 lines) - declares LobbyVulkanFlip
- `LobbyWardrobe.kt` (210 lines) - declares LobbyWardrobe, Frame, Pose, Extent
- `LobbyWaveState.kt` (46 lines) - declares LobbyWaveState
- `PropGeometry.kt` (95 lines) - declares PropGeometry, PropBone, PropCube, PropFace, PropGeometryParser

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/lobby/shader/**

- `LobbyRevealGlsl.kt` (223 lines) - declares LobbyRevealGlsl, Plan, Key, Edit, Source
- `LobbyShaderBridge.kt` (52 lines) - declares Capability, DepthModel, LobbyShaderBridge, NoBridge, LobbyShaderBridges

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/lobby/**

- `StartupCanvas.kt` (259 lines) - declares StartupArt, StartupTexture, StartupTextures, StartupGraphics, StartupCanvas | key funs: openArt
- `StartupOverlay.kt` (427 lines) - declares StartupOverlay, Box, Lockup, ReloadState
- `StartupSounds.kt` (72 lines) - declares StartupSounds

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/**

- `MainMenuFpsLimitMode.kt` (7 lines) - declares MainMenuFpsLimitMode

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/nameplate/engine/**

- `EngineNameplateDrawSource.kt` (1108 lines) - declares EngineNameplateDrawSource, Meta, Parsed, Loaded, Slot
- `LegacyBlockTextures.kt` (79 lines) - declares LegacyBlockTextures
- `LongObjectMap.kt` (109 lines) - declares LongObjectMap
- `NameplateAtlas.kt` (168 lines) - declares NameplateAtlas
- `NameplateBadgeArt.kt` (71 lines) - declares NameplateBadgeArt, Texels
- `NameplateBundleInfo.kt` (72 lines) - declares NameplateBundleInfo
- `NameplateVanillaTextures.kt` (79 lines) - declares NameplateVanillaTextures, Image

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/nameplate/material/**

- `NameplateDrawBuffers.kt` (56 lines) - declares NameplateDrawBuffers
- `NameplateMaterialBackend.kt` (1710 lines) - declares NameplateMaterialBackend, Program, Texture, Slot, Sink
- `NameplateMaterialQuads.kt` (62 lines) - declares NameplateQuadSink, NameplateMaterialQuads
- `NameplateMaterials.kt` (177 lines) - declares NameplatePrograms, NameplateMaterials, Shared
- `NameplatePackGate.kt` (93 lines) - declares NameplatePackSurface, NameplateOwnedPipelines, NameplatePackGate
- `NameplateShaderPacks.kt` (133 lines) - declares NameplateShaderPacks, NameplatePackTarget
- `NameplateShaders.kt` (116 lines) - declares NameplateSampler, NameplateLooseUniform, NameplateShader, NameplateShaderSet

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/nameplate/**

- `NameplateBadges.kt` (30 lines) - declares NameplateBadges
- `NameplateBundles.kt` (76 lines) - declares NameplateBundle, NameplateEquip, NameplateBundleListener, NameplateBundles
- `NameplateEffects.kt` (11 lines) - declares NameplateEffects
- `NameplateOwnTag.kt` (101 lines) - declares NameplateOwnTag
- `NameplatePolyNametag.kt` (138 lines) - declares NameplatePolyNametag
- `NameplateWearers.kt` (51 lines) - declares NameplateWearers, Resolved, Bound

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/nameplate/render/**

- `DisplayTags.kt` (648 lines) - declares DisplayTagState, DisplayTagBinding, DisplayLineDraw, DisplayTags, Restyled
- `FrontViewPitch.kt` (8 lines) - declares FrontViewPitch
- `LegacyCeraShaders.kt` (128 lines) - declares LegacyCeraShaders, Handles
- `LegacyNameTagDeferral.kt` (285 lines) - declares LegacyNameTagDeferral, Pending, Sight, SavedState
- `LegacySneakAlpha.kt` (114 lines) - declares LegacySneakAlpha
- `NameplateDrawSource.kt` (480 lines) - declares NameplateDrawSource, NameplateDrawSources, NameplateDrawTag, NameplateDrawList
- `NameTagCanvas.kt` (435 lines) - declares NameTagCanvasEntry, NameTagImageEntry, NameTagCanvas, Batch
- `NameTagCapture.kt` (100 lines) - declares NameTagCapture
- `NameTags.kt` (1208 lines) - declares NameTagState, NameTagPending, NameTags
- `NameTagSupport.kt` (109 lines) - declares NameTagBinding, NameTagSupport
- `NameTagText.kt` (545 lines) - declares NameTagLayout, Glyph, SingleGlyph, NameTagText

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/network/eos/**

- `EosConnectAuth.kt` (45 lines) - Logs into EOS Connect using an OpenID token minted by the PolyPlus backend (PKCE S256 authorize + token exchange).
- `EosConstants.kt` (43 lines) - EOS product/sandbox/deployment/client ids for production and testing (client credentials embedded in source).
- `EosFailureDiagnosis.kt` (27 lines) - declares EosFailureDiagnosis
- `EosLogThrottle.kt` (57 lines) - declares EosLogThrottle, State
- `EosNativeSupport.kt` (110 lines) - declares EosNativeSupport
- `EosNotificationHandle.kt` (4 lines) - declares EosNotificationHandle
- `EosP2PSocketId.kt` (7 lines) - declares EosP2PSocketId
- `EosProductUserId.kt` (5 lines) - declares EosProductUserId
- `EosRtcSupport.kt` (57 lines) - declares EosRtcSupport
- `EosSdkBridge.kt` (711 lines) - Wrapper over Epic Online Services SDK (gg.sona.eos): dedicated tick thread, call queue with timeouts, P2P packet send/receive (reliability modes, 16 MB queue, congestion signal), connection request/state handlers, NAT type query, relay control.
- `EosTickHealth.kt` (16 lines) - declares EosTickHealth

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/network/http/**

- `AccountApi.kt` (58 lines) - declares LinkPuidRequest, AccountApi
- `BonusApi.kt` (30 lines) - declares BonusApi
- `CursorPaging.kt` (45 lines) - declares CursorPage | key funs: pageAuthorized, retryAfterSeconds, respectingRateLimit
- `EventsApi.kt` (16 lines) - declares EventsApi
- `GlobalChatApi.kt` (24 lines) - declares GlobalChatApi
- `GroupsApi.kt` (76 lines) - declares GroupsApi
- `MinecraftLoginGate.kt` (184 lines) - Serialises PolyPlus's own sessionserver joins against real server logins so the two never overwrite each other's pending join.
- `OidcApi.kt` (28 lines) - declares OidcApi
- `PartyApi.kt` (117 lines) - declares PartyApiException, PartyApi
- `PlayersApi.kt` (31 lines) - declares PlayersApi
- `PolyAuthorization.kt` (280 lines) - Login: Mojang sessionserver joinServer with a random 32-char serverId, then POST /account/login (backend verifies via hasJoined) -> 2 h bearer token cached per profile; offline/expired sessions remembered as rejected; one-time installed-mods report.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/network/http/responses/**

- `ActiveCosmetics.kt` (18 lines) - declares EquippedCosmetics, PartialEquippedCosmetics
- `ApiEnumSerializer.kt` (26 lines) - Serializes an API enum by its wire name. | declares ApiEnumSerializer
- `AuthResponse.kt` (6 lines) - declares AuthResponse
- `BodySlot.kt` (59 lines) - declares BodySlot, Serializer
- `BonusModels.kt` (25 lines) - declares BonusRef, BonusPreviewRequest, BonusPreviewResponse, DiscoveredBonus
- `Bundle.kt` (47 lines) - declares BundleInfo, Pagination, BundleSearchResponse, BundleViewResponse
- `Checkout.kt` (16 lines) - declares CreateCheckoutRequest, CreateCheckoutResponse
- `CosmeticDefinition.kt` (52 lines) - "slim"/"wide" or null when the variant is model-independent | declares CosmeticDefinition, EmoteDefinition
- `CosmeticGroupResponse.kt` (52 lines) - "slim"/"wide" when the client must match the player's skin model null otherwise | declares CosmeticVariant, CosmeticGroupKey, CosmeticGroupResponse
- `CosmeticList.kt` (7 lines) - declares CosmeticList
- `CosmeticStore.kt` (95 lines) - declares SaleInfo, CosmeticTags, StoreVariant, CosmeticStoreInfo, CosmeticSearchResponse, CosmeticStoreView
- `CosmeticType.kt` (56 lines) - declares CosmeticType, Serializer
- `EventModels.kt` (125 lines) - declares ApiInstantSerializer, SlotStatus, Serializer, RewardType, RequirementType, PlayerEvent, EventSlot, EventReward, EventGra
- `GlobalChatModels.kt` (17 lines) - declares GlobalChatMessage, SendGlobalChatMessageRequest
- `GroupModels.kt` (72 lines) - declares GroupKind, Serializer, GroupLastMessage, GroupSummary, GroupMessageSessionInvite, GroupMessage, CreateGroupRequest, Send
- `OidcModels.kt` (31 lines) - declares OidcAuthorizeRequest, OidcAuthorizeResponse, OidcTokenRequest, OidcTokenResponse
- `PartyModels.kt` (328 lines) - declares PartyVoiceMode, Serializer, PartyInvitePolicy, VoiceTransport, LocationKind, PartyLeftReason, PartyInviteStatus, MemberL
- `PlayerCosmetics.kt` (12 lines) - declares PlayerCosmetics
- `PlayerModels.kt` (25 lines) - declares ResolvedPlayer, ResolvePlayersRequest, ResolvePlayersResponse, PlayerLookupResponse
- `SessionModels.kt` (36 lines) - declares CreateSessionRequest, UpdateSessionRequest, SessionResponse, SessionInvite
- `SetActiveCosmeticsRequest.kt` (8 lines) - declares SetEquippedCosmeticsRequest
- `SharedEmoteModels.kt` (55 lines) - declares EmoteAnchor, SharedEmote, SharedEmoteResult, Serializer, SharedEmotePrivacy, SharedEmotePrivacyBody
- `SocialModels.kt` (69 lines) - declares RelationshipKind, Serializer, PlayerStatus, PlayerStatusBody, LinkedAccountInfo, StartLinkResponse, Friend, FriendReques
- `SpecialChatModels.kt` (11 lines) - declares SpecialChatStatus
- `Transaction.kt` (57 lines) - declares TransactionProvider, Serializer, TransactionStatus, TransactionInfo, TransactionsResponse

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/network/http/**

- `SessionsApi.kt` (48 lines) - declares SessionsApi
- `SharedEmoteApi.kt` (27 lines) - declares SharedEmoteApi
- `SocialApi.kt` (55 lines) - declares SocialApi
- `SpecialChatApi.kt` (11 lines) - declares SpecialChatApi
- `utils.kt` (102 lines) - HTTP helpers: authorized requests that auto-refresh on 401, size-limited body reads, loggable host.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/network/p2p/**

- `EosP2PAddress.kt` (9 lines) - declares EosP2PAddress
- `EosP2PChannel.kt` (274 lines) - Netty Channel implementation carrying the Minecraft TCP byte stream over EOS P2P packets (1169-byte MTU chunks, read timeout, host-interrupt grace 10 s, congestion back-pressure).
- `EosP2PServerChannel.kt` (80 lines) - declares EosP2PServerChannel
- `EosRawUdpPacket.kt` (16 lines) - declares EosRawUdpPacket
- `EosStatus.kt` (6 lines) - declares EosStatus, Connecting, Ready, Failed
- `EosVoicechatAddress.kt` (6 lines) - declares EosVoicechatAddress
- `EosVoicechatBridge.kt` (66 lines) - declares EosVoicechatBridge
- `EosVoicechatClientSocket.kt` (54 lines) - declares EosVoicechatClientSocket
- `EosVoicechatServerSocket.kt` (100 lines) - only register once bound: Simple Voice Chat abandons a socket whose open() throws without closing it | declares EosVoicechatServerSocket
- `P2PChannelRegistry.kt` (25 lines) - declares P2PChannelRegistry, Key
- `P2PConnectionContext.kt` (35 lines) - declares P2PConnectionContext
- `P2PListenContext.kt` (32 lines) - declares P2PListenContext
- `P2PSessionManager.kt` (707 lines) - World-hosting orchestration: EOS login + 50 min refresh, stall detection/restart, create session via REST, map session id -> EOS socket, invites, rejoin, relay forcing, join via placeholder IP 127.6.6.6.
- `P2PVoicechatPlugin.kt` (34 lines) - declares P2PVoicechatPlugin

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/network/**

- `ReconnectBackoff.kt` (15 lines) - exponential backoff with jitter, capped at a minute | funs: reconnectDelay

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/network/websocket/**

- `ClientboundPacket.kt` (414 lines) - Sealed kotlinx-serialization model of ~45 server->client events (cosmetics, presence, emotes, colours, friends, groups, sessions, party, play-together, hosted-join, pings).
- `PolyConnection.kt` (362 lines) - Authenticated WebSocket (wss://.../websocket, bearer token) with send queue, reconnect loop with backoff+jitter, 401 -> token refresh once, transient 5xx/IO handling, outage toast only after 15 s, unknown packet-type tolerance.
- `ServerboundPacket.kt` (161 lines) - Client->server packets: subscribe/unsubscribe players, equip, colours, pet prefs, emotes (solo/shared), party state, play-together, pings.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/**

- `OneClientWindowTitle.kt` (30 lines) - declares OneClientWindowTitle
- `ParticleCommands.kt` (105 lines) - declares ParticleCommands, Source, commands

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/party/**

- `EchoCanceller.kt` (570 lines) - Pure-Kotlin acoustic echo canceller: partitioned-block frequency-domain adaptive filter (512 FFT, 240-sample blocks, 20-600 ms tail) with foreground/background filters, leakage estimate and residual-echo suppression gain.
- `EchoReference.kt` (89 lines) - declares EchoReference
- `HostJoinRequests.kt` (117 lines) - declares HostJoinRequests, Request
- `LeaderFollow.kt` (328 lines) - Follow-the-leader: cards offering to join the leader's server or hosted world, join requests to hosts, cooldowns.
- `LocalMonitor.kt` (115 lines) - declares LocalMonitor
- `NoiseSuppressor.kt` (88 lines) - RNNoise (rnnoise4j) denoiser with dry/wet strength blend and speech-probability output for VAD.
- `OpenAlAudio.kt` (195 lines) - declares VoiceStream, OpenAlDevices, OpenAlCapture, OpenAlSpeaker
- `Parties.kt` (76 lines) - declares Parties
- `PartyAudio.kt` (330 lines) - Voice audio core: 48 kHz mono, 20 ms (960-sample) Opus frames at 24 kbps (Concentus), mic capture/speaker output via OpenAL or Java Sound, jitter buffer with concealment.
- `PartyErrors.kt` (53 lines) - declares PartyErrors
- `PartyJoin.kt` (191 lines) - declares PartyJoin, Here, Pending
- `PartyMesh.kt` (325 lines) - Peer-to-peer voice mesh over EOS P2P: HELLO/AUDIO/STATE packets, backend-signed voice pass, per-peer gain, equal-power stereo panning mix.
- `PartyNotices.kt` (39 lines) - declares PartyNotices
- `PartyPresence.kt` (141 lines) - declares PartyPresence, ServerKey
- `PartyProximity.kt` (100 lines) - Proximity voice: full volume within 4 blocks, linear falloff to the configured range, stereo pan from the angle relative to the listener's yaw; silent if same location but not visible.
- `PartyRepository.kt` (399 lines) - declares PartyRepository
- `PartyScene.kt` (328 lines) - declares PartyFigure, PartyScene
- `PartyVoice.kt` (651 lines) - declares PartyVoice, Ui
- `PartyVoiceHud.kt` (423 lines) - declares VoiceRow, PartyVoiceHud | key funs: sampleRows, liveRows, faceOf, iconStrokes, parsePath
- `PartyVoiceSettings.kt` (192 lines) - declares PartyVoiceSettings
- `PlayTogether.kt` (578 lines) - Party "Play Together": leader picks a destination, 5 s countdown, members check mods/version compatibility, auto-join with retries.
- `RtcVoice.kt` (359 lines) - declares RtcVoice, Outcome, Left, WrongTransport, Failed, Volume, Hooks
- `SceneSharing.kt` (7 lines) - declares SceneSharing
- `SceneTransfer.kt` (268 lines) - declares SceneTransfer, Download

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/party/soundboard/**

- `Soundboard.kt` (325 lines) - declares Soundboard, Sound, Decoded, Playback
- `SoundboardStream.kt` (114 lines) - declares SoundboardStream, Remote
- `SoundboardWheel.kt` (120 lines) - declares SoundboardKeybind
- `SoundDecoder.kt` (501 lines) - declares SoundException, SoundDecoder, Pcm, Mp3Frame, Bits, FlacInfo

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/party/**

- `VoiceAnnouncer.kt` (56 lines) - declares VoiceAnnouncer
- `VoiceInputMode.kt` (7 lines) - declares VoiceInputMode
- `VoiceLinks.kt` (148 lines) - declares VoicePackets, LinkQuality, VoiceLink, VoiceLinks, Stats
- `VoicePassVerifier.kt` (92 lines) - Verifies backend-signed voice passes (JWT against a JWKS) so only real party members can join the mesh.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/pets/**

- `PetAsset.kt` (169 lines) - declares PetArchetype, PetPaint, PetAsset
- `PetAssets.kt` (503 lines) - declares PetAssets, ColourSkin
- `PetBrain.kt` (1203 lines) - declares PetGoal, PetSteer, PetMind, PetBrain
- `PetClock.kt` (19 lines) - declares PetClock
- `PetCollision.kt` (426 lines) - declares PetCollision, Move, Ray
- `PetEquips.kt` (46 lines) - declares PetEquips
- `PetExtent.kt` (21 lines) - declares PetExtent
- `PetFootprint.kt` (65 lines) - declares PetFootprint, Probe
- `PetGrid.kt` (96 lines) - declares PetGrid, IntBag
- `PetInteractions.kt` (1371 lines) - declares PetInteraction, PetRoles, PetSolid, PetGround, PetPairRules, PetMeet, PetSharedRole, PetInteractions, Session, PairKey,
- `PetLongMap.kt` (116 lines) - declares PetLongMap
- `PetManager.kt` (120 lines) - declares PetManager, Pet
- `PetMarkClearance.kt` (110 lines) - declares PetMarkClearance, Candidate
- `PetOwnerParts.kt` (135 lines) - declares PetOwnerParts, Captured
- `PetPaints.kt` (103 lines) - declares PetFrames, PetPaintSlot, PetPaintEntry, PetPaintCache
- `PetPath.kt` (389 lines) - declares PetStall, PetPath, State
- `PetPathQueue.kt` (93 lines) - declares PetPathQueue, Turn, Stepper, PetPathCredit
- `PetPlay.kt` (107 lines) - declares PetPlay, PetPlaySerializer, PetPlayPermissions
- `PetPose.kt` (454 lines) - declares PetPlacement, PetPose
- `PetPreview.kt` (273 lines) - declares PetPreview, Painted, PreviewDraw
- `PetPreviewVariables.kt` (24 lines) - declares PetPreviewVariables
- `PetRenderHook.kt` (843 lines) - declares PetRenderHook, ArmPet, ArmDraw, PetDraw
- `PetScene.kt` (592 lines) - declares PetScene, EffectPaint, PetVariables
- `PetSenses.kt` (146 lines) - declares PetSight, PetSenses
- `PetSimulation.kt` (1254 lines) - declares PetOwner, PetDirective, PetStage, PetBody, PetSimulation
- `PetTextures.kt` (89 lines) - image.setPixelRGBA(x, y, toAbgr(argb)) | declares PetTextures
- `PetTimers.kt` (9 lines) - declares PetTimers
- `PetVisibility.kt` (94 lines) - declares PetVisibility, Sight

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/ping/**

- `PartyPings.kt` (338 lines) - Party pings over WebSocket: 8 s lifetime, 3 per sender, rate limit 6 per 4 s, label/coordinate sanitising, replies.
- `PingCanvas.kt` (115 lines) - declares PingGraphics, PingCanvas
- `PingFaces.kt` (38 lines) - declares PingFaces, Sampled
- `PingGlyphs.kt` (112 lines) - declares PingGlyphRects | key funs: pingGlyphRects, buildPingGlyphRects, rects, pingGlyph
- `PingInput.kt` (375 lines) - Middle-click ping input: tap = ping, double-tap, hold 350 ms / drag 7 px opens wheel, pitched sounds, hint plate.
- `PingKinds.kt` (231 lines) - declares Glyph | key funs: drawPingIcon, glyph, line, solid, drawReplyIcon, replyIconRects, drawSmoothPingIcon
- `PingMarkers.kt` (729 lines) - declares PingMarkers, Frame, Sight, Heading
- `PingModels.kt` (59 lines) - declares PingKind, PingTargetType, PingReply, PingResponse, PingTarget, Ping
- `PingProjection.kt` (240 lines) - declares ScreenPoint, PingProjection, CameraView
- `PingTargeting.kt` (260 lines) - declares PingHit, PingTargeting
- `PingWheelScreen.kt` (82 lines) - declares PingWheel, PingReplyWheel | key funs: PingReplyContent, PingWheelContent

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/**

- `PolyPlusBadge.kt` (254 lines) - PolyPlus user badge: PUA glyph from a custom font prepended to names in nametags/tab list, name-based fallback for fake-UUID tab entries (256-entry LRU).
- `PolyPlusClient.kt` (344 lines) - Central bootstrap: shared Ktor HTTP client + JSON + coroutine SCOPE, step-by-step init of every subsystem (each wrapped so one failure doesn't kill the rest), refresh()/refreshCosmetics().
- `PolyPlusCommands.kt` (108 lines) - declares PolyPlusCommands, commands
- `PolyPlusConfig.kt` (786 lines) - Gamma Utils' brightness as the mod stores it, where 100 is vanilla maximum. | declares PolyPlusConfig
- `PolyPlusControllers.kt` (56 lines) - declares PolyPlusControllers, Held
- `PolyPlusCosmeticsConfig.kt` (302 lines) - declares PolyPlusCosmeticsConfig
- `PolyPlusCrashLogUploader.kt` (341 lines) - Uploads crash logs from previous runs (max 5 per run, 30 days, 512 KiB), dedupes against live reports, extracts crash signature.
- `PolyPlusLobbyConfig.kt` (205 lines) - declares PolyPlusLobbyConfig, LobbyMediaSize
- `PolyPlusMainMenuConfig.kt` (257 lines) - declares PolyPlusMainMenuConfig, MainMenuChoice
- `PolyPlusPartyConfig.kt` (120 lines) - declares PolyPlusPartyConfig
- `PolyPlusPauseConfig.kt` (171 lines) - declares PolyPlusPauseConfig
- `PolyPlusRecentServers.kt` (211 lines) - declares RecentServer, PolyPlusRecentServers, State
- `PolyPlusScreensConfig.kt` (70 lines) - declares PolyPlusScreensConfig
- `PolyPlusSentry.kt` (619 lines) - Sentry crash/error reporting: consent-gated, per-signature rate limit (5), fingerprinting by top frames, mixin hash normalisation, stalled-thread reports.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/privacy/**

- `ExploitPreventerCompat.kt` (35 lines) - declares ExploitPreventerCompat
- `OpSecCompat.kt` (27 lines) - declares OpSecCompat
- `PrivacyEnforcement.kt` (66 lines) - Applies consent: starts/stops Sentry, WebSocket, P2P, featured servers, cosmetics bootstrap, bad-mod check.
- `PrivacyGate.kt` (32 lines) - declares OnlineServicesDisabledException | key funs: isPolyfrostHost, backendHost
- `RichTextPrivacy.kt` (146 lines) - Anti mod-detection: collects translation keys of bundled risky mods (Debugify, wWaypoints) and renders them unresolved in signs/anvils so servers cannot fingerprint the client via translatable text.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/render/**

- `DepthOrder.kt` (11 lines) - declares DepthOrder
- `PlayerRenderContext.kt` (86 lines) - declares PlayerRenderContext
- `PolyPlayerModel.kt` (39 lines) - declares PolyPlayerModel | key funs: translateAndRotate
- `PolyRender.kt` (285 lines) - !! this is to simplify the legacy branch | declares PoseStack, Pose, VertexConsumer, NativeImage, InputConstants

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/resourcepack/**

- `HostSharedPack.kt` (99 lines) - declares HostSharedPack
- `P2PPackTransport.kt` (274 lines) - declares P2PPackTransport, Download
- `PackHttpBridge.kt` (147 lines) - Local HTTP bridge: server pack URL http://polyplus-p2p.invalid/polyplus/pack/<sha1> is rewritten to 127.0.0.1:<port> which streams the pack from the host over P2P.
- `SharedResourcePack.kt` (118 lines) - /polyplus sharepack: zips the host's pack (100 MB per pack / 150 MB total caps, measured before reading), stable timestamps for a deterministic SHA-1.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/**

- `SentryEventRateLimiter.kt` (79 lines) - declares SentryEventRateLimiter

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/serverapi/**

- `OneClientServerApi.kt` (123 lines) - declares OneClientServerApi
- `ServerApiPayload.kt` (25 lines) - declares ServerApiPayload
- `ServerApiProtocol.kt` (94 lines) - oneclient:api plugin-message protocol v1: client hello (versions), server Welcome and LobbyScenes allow/deny policy; varint/string codec with 256-byte cap.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/social/**

- `ChatIdentity.kt` (46 lines) - declares ChatIdentity
- `DiscordLink.kt` (194 lines) - declares DiscordLink, Unavailable, State
- `FriendsRepository.kt` (191 lines) - declares FriendsRepository
- `GlobalChatRepository.kt` (56 lines) - declares GlobalChatRepository
- `GroupsRepository.kt` (399 lines) - Flow of loaded messages for a group. | declares ViewCounts, GroupsRepository
- `HiddenConversations.kt` (132 lines) - declares HiddenConversations, Cutoff, Stored
- `LegacyMinecraft.kt` (15 lines) - funs: execute, setScreen
- `NotificationDedup.kt` (16 lines) - declares NotificationDedup
- `PagedList.kt` (138 lines) - declares PagedList
- `PlayerNamesRepository.kt` (94 lines) - far above what any social screen shows at once | declares PlayerNamesRepository | key funs: shortId
- `PlayerStatusRepository.kt` (51 lines) - declares PlayerStatusRepository
- `SessionsRepository.kt` (115 lines) - declares SessionsRepository
- `SocialErrors.kt` (42 lines) - declares SocialErrors | key funs: toUserMessage
- `SocialOverlay.kt` (130 lines) - Explicit open, e.g. from a button - always allowed regardless of the current screen. | declares SocialOverlay, SocialRefresh
- `SpecialChatRepository.kt` (25 lines) - declares SpecialChatRepository
- `SpecialChatResponses.kt` (67 lines) - declares SpecialChatResponses, Filter

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/stats/**

- `LocalStats.kt` (114 lines) - declares RankedPlace, DayPlay, StatsReport, LocalStats
- `PlaySessions.kt` (218 lines) - declares PlaySpot, PlayLog, PlaySessions, State, Place, Session
- `VanillaStats.kt` (76 lines) - declares VanillaStat, StatTally, VanillaStats

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/status/**

- `StatusPage.kt` (150 lines) - Polls status.polyfrost.org every 5 min and adds an outage hint to disconnect toasts.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/client/utils/**

- `AnimationActivity.kt` (46 lines) - declares AnimationActivity
- `Batcher.kt` (31 lines) - reset before onBatch, not after, so a failing onBatch can't stall every later flush | declares Batcher
- `ClientPlatform.kt` (245 lines) - import org.polyfrost.polyplus.client.render.PoseStack | declares ClientPlatform | key funs: execute, setScreen, rotateBy
- `Coroutines.kt` (14 lines) - runCatching for suspending code, which rethrows a CancellationException if the calling coroutine has been cancelled. | funs: runSuspendCatching
- `CosmeticClock.kt` (9 lines) - declares CosmeticClock
- `Easing.kt` (18 lines) - declares Easing
- `HashManager.kt` (53 lines) - loaded on first use, which always happens off the main thread | declares HashManager
- `ImageUtils.kt` (29 lines) - target.setPixelRGBA(x, y, argb.toAbgr()) | funs: copyFrameInto, toAbgr
- `JsonObjectExt.kt` - 45L
- `MacSafeArea.kt` (60 lines) - declares MacSafeArea, Insets, Rect
- `PlusRendererNatives.kt` (47 lines) - declares PlusRendererNatives
- `ServerUtils.kt` (17 lines) - declares ServerUtils
- `SessionUuidCache.kt` (27 lines) - declares SessionUuidCache

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/compat/**

- `AccountSwitchCompat.kt` (38 lines) - declares AccountSwitchCompat
- `CeraCompat.kt` (33 lines) - Cera only applies resource pack lightmaps while a player exists, which the lobby never has | declares CeraCompat
- `ChattingButtonRow.kt` (71 lines) - declares ChattingButtonRow, Slot, Api
- `DebugifyBannableFixes.kt` (19 lines) - declares DebugifyBannableFixes, DebugifyCompat

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/compat/distanthorizons/**

- `DhLobbyGuard.kt` (84 lines) - declares DhLobbyGuard

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/compat/**

- `DynamicFpsCompat.kt` (57 lines) - declares DynamicFpsCompat
- `EarlyConfigAdapter.kt` (27 lines) - declares EarlyConfigAdapter
- `EntityModelFeaturesCompat.kt` (57 lines) - declares EntityModelFeaturesCompat

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/compat/iris/**

- `IrisAccess.kt` (80 lines) - declares IrisAccess
- `IrisDepthModel.kt` (151 lines) - declares IrisDepthModel, Texels
- `IrisHooks.kt` (75 lines) - declares IrisLobbyLifecycle, IrisHooks
- `IrisLobbyBridge.kt` (44 lines) - declares IrisLobbyBridge
- `IrisLobbyBuild.kt` (16 lines) - declares IrisLobbyBuild
- `IrisLobbyDh.kt` (66 lines) - declares IrisLobbyDh
- `IrisLobbyPipelines.kt` (311 lines) - declares IrisLobbyPipelines
- `IrisLobbyReveal.kt` (63 lines) - declares IrisLobbyReveal
- `IrisLobbyUniforms.kt` (43 lines) - declares IrisBuildFlag, IrisLobbyUniforms
- `IrisPackOptions.kt` (38 lines) - declares IrisPackOptions
- `IrisPackTarget.kt` (129 lines) - declares IrisPackTarget
- `IrisProbe.kt` (51 lines) - declares IrisProbe
- `IrisShadowView.kt` (12 lines) - declares IrisShadowView

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/compat/**

- `LinkedModMenus.kt` (129 lines) - declares LinkedModMenus, Entry
- `LinkedModOutfits.kt` (87 lines) - declares LinkedModOutfits, Hooks
- `ModConfigDefaults.kt` (168 lines) - declares ModConfigDefaults, Default
- `Mods.kt` (23 lines) - declares Mods
- `NotEnoughAnimationsCompat.kt` (31 lines) - declares NotEnoughAnimationsCompat
- `OverflowAnimationsCompat.kt` (25 lines) - declares OverflowAnimationsCompat
- `PictureModeCompat.kt` (44 lines) - declares PictureModeCompat
- `ReflectiveHook.kt` (48 lines) - declares Reflect, ReflectiveHook

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/compat/replay/**

- `FlashbackReplays.kt` (296 lines) - import net.minecraft.util.Util | declares FlashbackReplays, ReplayFile, Hooks, GameVersion, Session
- `KeyframeReplays.kt` (222 lines) - import net.minecraft.util.Util | declares KeyframeReplays, Hooks
- `ReplayModReplays.kt` (340 lines) - import net.minecraft.util.Util | declares ReplayModReplays, Core, Settings, Replay, Recording, Wrappers, Session
- `ReplayProviders.kt` (63 lines) - declares ReplayEntry, RecordingState, ReplayProvider, ReplayProviders

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/compat/**

- `RrlsMixinCanceller.kt` (8 lines) - declares RrlsMixinCanceller
- `SparkCompat.kt` (482 lines) - import net.minecraft.client.gui.screens.Screen | declares SparkServerStats, SparkStats, SparkProfile, Idle, Running, Uploading, Done, SparkLink, SparkCompat, Result, Url, File
- `WWaypointsCompat.kt` (28 lines) - cached once a tick since wWaypoints checks its policy several times a frame | declares WWaypointsCompat

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/events/**

- `WebSocketMessage.kt` (5 lines) - declares WebSocketMessage

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/**

- `PolyPlusConstants.kt` (40 lines) - ID/name/version, IS_TESTER flag (presence of polyplus-tester.properties), loader string, Discord URL.
- `PolyPlusEntrypoint.kt` (52 lines) - Fabric client entrypoint; calls PolyPlusClient.initialize (and 1.8.9 key remap helper).
- `PolyPlusPreLaunch.kt` (25 lines) - preLaunch entrypoint: marks the game thread for Sentry, starts Sentry, applies ModConfigDefaults before other mods read configs.

**PolyPlus/src/main/kotlin/org/polyfrost/polyplus/privacy/**

- `LauncherEnvironment.kt` (63 lines) - Detects OneClient launcher (brand property, env marker, walking up to 6 dirs for settings.json/auth.json/clusters) and reads launcher-accepted ToS version.
- `PrivacyConsent.kt` (123 lines) - ToS/Privacy consent state stored pre-launch (own JSON), versioned acceptance, launcher-managed consent; gate for every online feature.

**PolyPlus/src/main/resources/assets/minecraft/font/**

- `default.json` - Font provider definition (badge glyph / emoji PUA font / default font extension).

**PolyPlus/src/main/resources/assets/polyplus/brand/**

- `oneclient.svg` - UI icon (oneclient).

**PolyPlus/src/main/resources/assets/polyplus/emoji/**

- `shortcodes.json` - Emoji shortcode/unicode table.
- `shortcodes_extra.json` - Emoji shortcode/unicode table.
- `unicode.json` - Emoji shortcode/unicode table.

**PolyPlus/src/main/resources/assets/polyplus/font/**

- `badge.json` - Font provider definition (badge glyph / emoji PUA font / default font extension).
- `badge_gap.json` - Font provider definition (badge glyph / emoji PUA font / default font extension).
- `emoji.json` - Font provider definition (badge glyph / emoji PUA font / default font extension).

**PolyPlus/src/main/resources/assets/polyplus/ico/**

- `left-arrow.svg` - UI icon (left-arrow).
- `right-arrow.svg` - UI icon (right-arrow).
- `search.svg` - UI icon (search).
- `shopping-bag.svg` - UI icon (shopping-bag).

**PolyPlus/src/main/resources/assets/polyplus/ico/shopping-cart/**

- `0.svg` - UI icon (0).

**PolyPlus/src/main/resources/assets/polyplus/ico/**

- `stars.svg` - UI icon (stars).

**PolyPlus/src/main/resources/assets/polyplus/lang/**

- `en_us.json` - English translations (keybinds, categories).

**PolyPlus/src/main/resources/assets/polyplus/lobby/advent/board/**

- `board.animation.json` - Bedrock animation for the advent lobby prop.
- `board.geo.json` - Bedrock geometry for the advent lobby prop.
- `board.png` - Texture for the December advent-calendar lobby prop.
- `layout.json` - Layout/index data for the advent lobby props.

**PolyPlus/src/main/resources/assets/polyplus/lobby/advent/gifts/cube/**

- `blue.png` - Texture for the December advent-calendar lobby prop.
- `gift.animation.json` - Bedrock animation for the advent lobby prop.
- `gift.geo.json` - Bedrock geometry for the advent lobby prop.
- `gold.png` - Texture for the December advent-calendar lobby prop.
- `red.png` - Texture for the December advent-calendar lobby prop.
- `white.png` - Texture for the December advent-calendar lobby prop.

**PolyPlus/src/main/resources/assets/polyplus/lobby/advent/gifts/**

- `index.json` - Layout/index data for the advent lobby props.

**PolyPlus/src/main/resources/assets/polyplus/lobby/advent/gifts/tall/**

- `blue.png` - Texture for the December advent-calendar lobby prop.
- `gift.animation.json` - Bedrock animation for the advent lobby prop.
- `gift.geo.json` - Bedrock geometry for the advent lobby prop.
- `gold.png` - Texture for the December advent-calendar lobby prop.
- `red.png` - Texture for the December advent-calendar lobby prop.
- `white.png` - Texture for the December advent-calendar lobby prop.

**PolyPlus/src/main/resources/assets/polyplus/lobby/advent/gifts/wide/**

- `blue.png` - Texture for the December advent-calendar lobby prop.
- `gift.animation.json` - Bedrock animation for the advent lobby prop.
- `gift.geo.json` - Bedrock geometry for the advent lobby prop.
- `gold.png` - Texture for the December advent-calendar lobby prop.
- `red.png` - Texture for the December advent-calendar lobby prop.
- `white.png` - Texture for the December advent-calendar lobby prop.

**PolyPlus/src/main/resources/assets/polyplus/lobby/advent/tree/**

- `tree.animation.json` - Bedrock animation for the advent lobby prop.
- `tree.geo.json` - Bedrock geometry for the advent lobby prop.
- `tree.png` - Texture for the December advent-calendar lobby prop.

**PolyPlus/src/main/resources/assets/polyplus/lobby/**

- `entrance.animation.json` - Player entrance animation used when the lobby reveals.

**PolyPlus/src/main/resources/assets/polyplus/lobby/scenes/**

- `cherry_grove.nbt.gz` - Built-in default lobby scene (captured world snippet, gzipped NBT) used before the player has own captures.
- `desert_village.nbt.gz` - Built-in default lobby scene (captured world snippet, gzipped NBT) used before the player has own captures.
- `lush_cave.nbt.gz` - Built-in default lobby scene (captured world snippet, gzipped NBT) used before the player has own captures.
- `snowy_village.nbt.gz` - Built-in default lobby scene (captured world snippet, gzipped NBT) used before the player has own captures.

**PolyPlus/src/main/resources/assets/polyplus/lobby/scenes_legacy/**

- `desert_dunes.nbt.gz` - Built-in 1.8.9 lobby scene (captured world snippet, gzipped NBT).
- `lava_mineshaft_cave.nbt.gz` - Built-in 1.8.9 lobby scene (captured world snippet, gzipped NBT).
- `snowy_hills.nbt.gz` - Built-in 1.8.9 lobby scene (captured world snippet, gzipped NBT).
- `village_green.nbt.gz` - Built-in 1.8.9 lobby scene (captured world snippet, gzipped NBT).

**PolyPlus/src/main/resources/assets/polyplus/mainmenu/**

- `alert-triangle.svg` - UI icon (alert-triangle).
- `avatar.png` - Main menu image asset (avatar.png).
- `bell-01.svg` - UI icon (bell-01).
- `check-circle.svg` - UI icon (check-circle).
- `check.svg` - UI icon (check).
- `chevron-left.svg` - UI icon (chevron-left).
- `chevron-right.svg` - UI icon (chevron-right).
- `chevron-up.svg` - UI icon (chevron-up).
- `clock.svg` - UI icon (clock).
- `copy-01.svg` - UI icon (copy-01).
- `diamond-01.svg` - UI icon (diamond-01).
- `discord.svg` - UI icon (discord).
- `dots-vertical.svg` - UI icon (dots-vertical).
- `edit-02.svg` - UI icon (edit-02).

**PolyPlus/src/main/resources/assets/polyplus/mainmenu/font/**

- `Outfit-Bold.ttf` - Outfit Bold font for the branded wordmark.

**PolyPlus/src/main/resources/assets/polyplus/mainmenu/**

- `footer-logo.svg` - UI icon (footer-logo).
- `globe-01.svg` - UI icon (globe-01).
- `headphones-02.svg` - UI icon (headphones-02).
- `headphones-off-02.svg` - UI icon (headphones-off-02).
- `hypixel.png` - Main menu image asset (hypixel.png).
- `image-01.svg` - UI icon (image-01).
- `key-01.svg` - UI icon (key-01).
- `link-external-01.svg` - UI icon (link-external-01).
- `loading-02.svg` - UI icon (loading-02).
- `log-in-04.svg` - UI icon (log-in-04).
- `log-out-04.svg` - UI icon (log-out-04).
- `logo.svg` - UI icon (logo).
- `message-chat-circle.svg` - UI icon (message-chat-circle).
- `microphone-01.svg` - UI icon (microphone-01).
- `microphone-off-01.svg` - UI icon (microphone-off-01).

**PolyPlus/src/main/resources/assets/polyplus/mainmenu/minecraft/**

- `diamond-01.svg` - UI icon (diamond-01).
- `log-in-04.svg` - UI icon (log-in-04).
- `log-out-04.svg` - UI icon (log-out-04).
- `minecraft-block.svg` - UI icon (minecraft-block).
- `user-01.svg` - UI icon (user-01).
- `video-recorder.svg` - UI icon (video-recorder).

**PolyPlus/src/main/resources/assets/polyplus/mainmenu/**

- `minecraft-block.svg` - UI icon (minecraft-block).
- `moon-star.svg` - UI icon (moon-star).
- `music-note.svg` - UI icon (music-note).
- `oneconfig-icon.svg` - UI icon (oneconfig-icon).
- `package-01.svg` - UI icon (package-01).
- `pause-circle.svg` - UI icon (pause-circle).
- `play-circle.svg` - UI icon (play-circle).
- `plus.svg` - UI icon (plus).
- `refresh-cw-01.svg` - UI icon (refresh-cw-01).
- `search-lg.svg` - UI icon (search-lg).
- `server.png` - Main menu image asset (server.png).
- `settings-02.svg` - UI icon (settings-02).
- `stop-circle.svg` - UI icon (stop-circle).
- `trash-01.svg` - UI icon (trash-01).
- `user-01.svg` - UI icon (user-01).
- `user-plus-01.svg` - UI icon (user-plus-01).
- `users-01.svg` - UI icon (users-01).
- `video-recorder.svg` - UI icon (video-recorder).
- `volume-max.svg` - UI icon (volume-max).
- `volume-x.svg` - UI icon (volume-x).
- `x-close.svg` - UI icon (x-close).

**PolyPlus/src/main/resources/assets/polyplus/**

- `mod-order` - Default ordering of mods in the OneConfig mod list.

**PolyPlus/src/main/resources/assets/polyplus/modicons/**

- `betterhurtcam.svg` - Icon shown for the "betterhurtcam" mod card in onboarding/mod list.
- `betternightvision.svg` - Icon shown for the "betternightvision" mod card in onboarding/mod list.
- `betterscreens.svg` - Icon shown for the "betterscreens" mod card in onboarding/mod list.
- `blur.svg` - Icon shown for the "blur" mod card in onboarding/mod list.
- `confirmdisconnect.svg` - Icon shown for the "confirmdisconnect" mod card in onboarding/mod list.
- `countdown.svg` - Icon shown for the "countdown" mod card in onboarding/mod list.
- `crosshairtweaks.svg` - Icon shown for the "crosshairtweaks" mod card in onboarding/mod list.
- `custom-block-highlight.svg` - Icon shown for the "custom-block-highlight" mod card in onboarding/mod list.
- `droppeditemtweaks.svg` - Icon shown for the "droppeditemtweaks" mod card in onboarding/mod list.
- `fastquit.svg` - Icon shown for the "fastquit" mod card in onboarding/mod list.
- `fovchanger.svg` - Icon shown for the "fovchanger" mod card in onboarding/mod list.
- `freelook.svg` - Icon shown for the "freelook" mod card in onboarding/mod list.
- `gammautils.svg` - Icon shown for the "gammautils" mod card in onboarding/mod list.
- `hotwire.svg` - Icon shown for the "hotwire" mod card in onboarding/mod list.
- `itemphysiclite.svg` - Icon shown for the "itemphysiclite" mod card in onboarding/mod list.
- `lambdynlights.svg` - Icon shown for the "lambdynlights" mod card in onboarding/mod list.
- `lootbeams.svg` - Icon shown for the "lootbeams" mod card in onboarding/mod list.
- `mountopacity.svg` - Icon shown for the "mountopacity" mod card in onboarding/mod list.
- `numericalenchantments.svg` - Icon shown for the "numericalenchantments" mod card in onboarding/mod list.
- `overlaytweaks.svg` - Icon shown for the "overlaytweaks" mod card in onboarding/mod list.
- `polydium.svg` - Icon shown for the "polydium" mod card in onboarding/mod list.
- `polyplus.svg` - Icon shown for the "polyplus" mod card in onboarding/mod list.
- `rendertweaks.svg` - Icon shown for the "rendertweaks" mod card in onboarding/mod list.
- `sciophobia.svg` - Icon shown for the "sciophobia" mod card in onboarding/mod list.
- `scrolltweaks.svg` - Icon shown for the "scrolltweaks" mod card in onboarding/mod list.
- `shaketweaks.svg` - Icon shown for the "shaketweaks" mod card in onboarding/mod list.
- `shieldstatus.svg` - Icon shown for the "shieldstatus" mod card in onboarding/mod list.
- `simplenickhider.svg` - Icon shown for the "simplenickhider" mod card in onboarding/mod list.
- `smoothskies.svg` - Icon shown for the "smoothskies" mod card in onboarding/mod list.
- `tipper.svg` - Icon shown for the "tipper" mod card in onboarding/mod list.
- `tooltipscroll.svg` - Icon shown for the "tooltipscroll" mod card in onboarding/mod list.
- `waveycapes.svg` - Icon shown for the "waveycapes" mod card in onboarding/mod list.
- `zoomify.svg` - Icon shown for the "zoomify" mod card in onboarding/mod list.

**PolyPlus/src/main/resources/assets/polyplus/post_effect/**

- `lobby.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_program.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_uniforms.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).

**PolyPlus/src/main/resources/assets/polyplus/shaders/core/**

- `lobby_cutout.json` - Lobby shader/program definition - lobby world rendering.
- `lobby_cutout_mipped.json` - Lobby shader/program definition - lobby world rendering.
- `lobby_entity.fsh` - Lobby fragment shader - lobby world rendering.
- `lobby_entity.json` - Lobby shader/program definition - lobby world rendering.
- `lobby_entity.vsh` - Lobby vertex shader - lobby world rendering.
- `lobby_hologram.fsh` - Lobby fragment shader - lobby world rendering.
- `lobby_hologram.json` - Lobby shader/program definition - lobby world rendering.
- `lobby_hologram.vsh` - Lobby vertex shader - lobby world rendering.
- `lobby_lightmap.fsh` - Lobby fragment shader - lobby world rendering.
- `lobby_lightmap.json` - Lobby shader/program definition - lobby world rendering.
- `lobby_solid.json` - Lobby shader/program definition - lobby world rendering.
- `lobby_terrain.fsh` - Lobby fragment shader - lobby world rendering.
- `lobby_terrain.vsh` - Lobby vertex shader - lobby world rendering.
- `lobby_translucent.json` - Lobby shader/program definition - lobby world rendering.
- `lobby_tripwire.json` - Lobby shader/program definition - lobby world rendering.

**PolyPlus/src/main/resources/assets/polyplus/shaders/effect/core/**

- `lobby_cutout.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_cutout_mipped.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_entity.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_hologram.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_solid.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_translucent.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_tripwire.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).

**PolyPlus/src/main/resources/assets/polyplus/shaders/effect/**

- `lobby_chain.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).

**PolyPlus/src/main/resources/assets/polyplus/shaders/effect/program/**

- `lobby_blit.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_blur.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_dof.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_final.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_sky.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).

**PolyPlus/src/main/resources/assets/polyplus/shaders/iris/**

- `vertex_compat.glsl` - Lobby GLSL include/snippet - Iris shader-pack patch.
- `vertex_core.glsl` - Lobby GLSL include/snippet - Iris shader-pack patch.
- `wave.glsl` - Lobby GLSL include/snippet - Iris shader-pack patch.

**PolyPlus/src/main/resources/assets/polyplus/shaders/legacy/**

- `lobby_chain.json` - Lobby shader/program definition - 1.8.9 legacy.
- `lobby_hologram.fsh` - Lobby fragment shader - 1.8.9 legacy.
- `lobby_hologram.vsh` - Lobby vertex shader - 1.8.9 legacy.
- `lobby_terrain.fsh` - Lobby fragment shader - 1.8.9 legacy.
- `lobby_terrain.vsh` - Lobby vertex shader - 1.8.9 legacy.

**PolyPlus/src/main/resources/assets/polyplus/shaders/post/**

- `lobby_blit.fsh` - Lobby fragment shader - post-processing (blur/DOF/sky/final grade).
- `lobby_blit.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_blur.fsh` - Lobby fragment shader - post-processing (blur/DOF/sky/final grade).
- `lobby_blur.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_dof.fsh` - Lobby fragment shader - post-processing (blur/DOF/sky/final grade).
- `lobby_dof.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_final.fsh` - Lobby fragment shader - post-processing (blur/DOF/sky/final grade).
- `lobby_final.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).
- `lobby_quad.vsh` - Lobby vertex shader - post-processing (blur/DOF/sky/final grade).
- `lobby_sky.fsh` - Lobby fragment shader - post-processing (blur/DOF/sky/final grade).
- `lobby_sky.json` - Lobby shader/program definition - post-processing (blur/DOF/sky/final grade).

**PolyPlus/src/main/resources/assets/polyplus/shaders/sodium/**

- `gl_fragment.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.
- `gl_vertex.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.
- `pipeline_fragment.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.
- `pipeline_fragment_located.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.
- `pipeline_vertex.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.
- `pipeline_vertex_located.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.
- `wave_fragment.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.
- `wave_vertex.glsl` - Lobby GLSL include/snippet - Sodium chunk-shader patch.

**PolyPlus/src/main/resources/assets/polyplus/sounds/lobby/**

- `aurora.ogg` - Lobby ambience/music track (aurora).
- `day.ogg` - Lobby ambience/music track (day).
- `golden.ogg` - Lobby ambience/music track (golden).
- `interior_building.ogg` - Lobby ambience/music track (interior building).
- `interior_cave.ogg` - Lobby ambience/music track (interior cave).
- `nether.ogg` - Lobby ambience/music track (nether).
- `night.ogg` - Lobby ambience/music track (night).
- `startup.ogg` - Lobby ambience/music track (startup).
- `the_end.ogg` - Lobby ambience/music track (the end).

**PolyPlus/src/main/resources/assets/polyplus/**

- `sounds.json` - Sound event definitions (lobby music/ambience, startup).

**PolyPlus/src/main/resources/assets/polyplus/startup/**

- `mark_128.png` - Startup/loading screen logo art at one resolution.
- `mark_256.png` - Startup/loading screen logo art at one resolution.
- `mark_64.png` - Startup/loading screen logo art at one resolution.
- `pixel.png` - Startup/loading screen logo art at one resolution.
- `word_108.png` - Startup/loading screen logo art at one resolution.
- `word_216.png` - Startup/loading screen logo art at one resolution.
- `word_54.png` - Startup/loading screen logo art at one resolution.

**PolyPlus/src/main/resources/assets/polyplus/textures/**

- `badge.png` - PolyPlus user badge texture.
- `badge.png.mcmeta` - PolyPlus user badge texture.
- `badge_font.png` - PolyPlus user badge texture.

**PolyPlus/src/main/resources/assets/polyplus/textures/emoji/**

- `emoji_0.png` - Emoji glyph atlas texture.

**PolyPlus/src/main/resources/assets/polyplus/textures/entity/**

- `herobrine_eyes.png` - Texture (herobrine_eyes.png).

**PolyPlus/src/main/resources/assets/polyplus/textures/nameplate/**

- `badge.png` - PolyPlus user badge texture.
- `badge_outline.png` - PolyPlus user badge texture.

**PolyPlus/src/main/resources/**

- `fabric.mod.json` - Fabric mod metadata (entrypoints, deps, mixins).
- `icon.png` - Mod icon.
- `mixins.polyplus.json` - Mixin config listing all PolyPlus mixins (with plugin).

**PolyPlus/src/main/resources/natives/**

- `EOSSDK-Win64-Shipping.dll` - Native Epic Online Services SDK binary (P2P/voice transport)
- `libEOSSDK-Linux-Shipping.so` - Native Epic Online Services SDK binary (P2P/voice transport)
- `libEOSSDK-Mac-Shipping.dylib` - Native Epic Online Services SDK binary (P2P/voice transport)
- `xaudio2_9redist.dll` - Native audio redistributable (XAudio2) used by EOS RTC voice on Windows.

**PolyPlus/src/test/kotlin/org/polyfrost/polyplus/test/**

- `AccountExpiryTest.kt` (29 lines) - Unit test. declares AccountExpiryTest
- `AfkProfilerTest.kt` (32 lines) - Unit test. declares AfkProfilerTest
- `AssetArchiveLimitsTest.kt` (69 lines) - Unit test. declares AssetArchiveLimitsTest
- `AssetTrimTimerTest.kt` (78 lines) - Unit test. declares AssetTrimTimerTest
- `BadModsTest.kt` (71 lines) - Unit test. declares BadModsTest
- `BatcherTest.kt` (30 lines) - Unit test. declares BatcherTest
- `BlockHighlightStyleTest.kt` (118 lines) - Unit test. declares BlockHighlightStyleTest
- `BonusEquipCueTest.kt` (62 lines) - Unit test. declares BonusEquipCueTest
- `BonusPieceLabelsTest.kt` (73 lines) - Unit test. declares BonusPieceLabelsTest
- `CacheEvictionTest.kt` (43 lines) - Unit test. declares CacheEvictionTest
- `CancelledStartsTest.kt` (44 lines) - Unit test. declares CancelledStartsTest
- `CapeFrameCountTest.kt` (187 lines) - Unit test. declares CapeFrameCountTest | key funs: argbAt
- `CatalogUpdateRetryTest.kt` (232 lines) - Unit test. declares CatalogUpdateRetryTest
- `ColorSaveLedgerTest.kt` (178 lines) - Unit test. declares ColorSaveLedgerTest
- `ColorSaveRulesTest.kt` (686 lines) - Unit test. declares ColorSaveRulesTest
- `ConfigSplitMigrationTest.kt` (102 lines) - Unit test. One value the split config cannot read must not cost the options copied after it. | declares ConfigSplitMigrationTest
- `CosmeticCatalogResilienceTest.kt` (87 lines) - Unit test. declares CosmeticCatalogResilienceTest
- `CosmeticGroupKeyTest.kt` (93 lines) - Unit test. declares CosmeticGroupKeyTest
- `CosmeticOriginTest.kt` (47 lines) - Unit test. declares CosmeticOriginTest
- `CosmeticPaletteInterpolateTest.kt` (110 lines) - Unit test. declares CosmeticPaletteInterpolateTest
- `CosmeticRevisionTest.kt` (103 lines) - Unit test. declares CosmeticRevisionTest
- `CosmeticSceneTest.kt` (80 lines) - Unit test. declares CosmeticSceneTest
- `CosmeticSoundLimitsTest.kt` (190 lines) - Unit test. declares CosmeticSoundLimitsTest, Raw
- `CosmeticViewTest.kt` (85 lines) - Unit test. declares CosmeticViewTest
- `DefaultModOrderTest.kt` (71 lines) - Unit test. declares DefaultModOrderTest
- `DefinitionLookupTest.kt` (88 lines) - Unit test. declares DefinitionLookupTest
- `DepthOrderTest.kt` (23 lines) - Unit test. declares DepthOrderTest
- `DetailBudgetTest.kt` (81 lines) - Unit test. declares DetailBudgetTest
- `DisplayTagNameTest.kt` (30 lines) - Unit test. declares DisplayTagNameTest
- `DuoEmoteStateTest.kt` (1298 lines) - Unit test. declares DuoEmoteStateTest
- `DuoIdleAllocationTest.kt` (47 lines) - Unit test. declares DuoIdleAllocationTest
- `DuoStopTest.kt` (59 lines) - Unit test. declares DuoStopTest
- `EchoCancellerTest.kt` (314 lines) - Unit test. declares EchoCancellerTest
- `EmojiCatalogTest.kt` (96 lines) - Unit test. declares EmojiCatalogTest
- `EmoteLoadsTest.kt` (52 lines) - Unit test. declares EmoteLoadsTest
- `EmotePlayGateTest.kt` (40 lines) - Unit test. declares EmotePlayGateTest
- `EmotePlaysTest.kt` (252 lines) - Unit test. declares EmotePlaysTest, Backend
- `EmoteRevisionPinTest.kt` (74 lines) - Unit test. declares EmoteRevisionPinTest
- `EmoteSceneClockTest.kt` (178 lines) - Unit test. declares EmoteSceneClockTest, Play
- `EmoteServerClockTest.kt` (22 lines) - Unit test. declares EmoteServerClockTest
- `EosFailureDiagnosisTest.kt` (29 lines) - Unit test. declares EosFailureDiagnosisTest
- `EosLogThrottleTest.kt` (84 lines) - Unit test. declares EosLogThrottleTest
- `EosP2PAcceptTest.kt` (98 lines) - Unit test. a Stonecutter comment placed after a backtick name containing an apostrophe is not toggled, | declares EosP2PAcceptTest
- `EosP2PSendFailureTest.kt` (60 lines) - Unit test. a Stonecutter comment placed after a backtick name containing an apostrophe is not toggled, | declares EosP2PSendFailureTest
- `EosSdkBridgeShutdownTest.kt` (35 lines) - Unit test. declares EosSdkBridgeShutdownTest
- `EosTickHealthTest.kt` (58 lines) - Unit test. declares EosTickHealthTest
- `EquipCuesAllocationTest.kt` (37 lines) - Unit test. declares EquipCuesAllocationTest
- `EquipCuesTest.kt` (129 lines) - Unit test. declares EquipCuesTest
- `EquipmentSyncTest.kt` (241 lines) - Unit test. declares EquipmentSyncTest
- `FeaturedServerCatalogTest.kt` (192 lines) - Unit test. declares FeaturedServerCatalogTest
- `ForeignThreadCallbackTest.kt` (46 lines) - Unit test. declares ForeignThreadCallbackTest
- `FrontViewPitchTest.kt` (30 lines) - Unit test. declares FrontViewPitchTest
- `GenericModNamesTest.kt` (54 lines) - Unit test. declares GenericModNamesTest
- `GroupContainingTest.kt` (68 lines) - Unit test. declares GroupContainingTest
- `GroupMessagesTest.kt` (45 lines) - Unit test. declares GroupMessagesTest
- `IgnoredCrashReportTest.kt` (226 lines) - Unit test. Don't be sad. I'll do better next time, I promise! | declares IgnoredCrashReportTest
- `JitterBufferTest.kt` (51 lines) - Unit test. declares JitterBufferTest
- `JvmAdvisorTest.kt` (211 lines) - Unit test. declares JvmAdvisorTest
- `LegacyBlockTexturesTest.kt` (35 lines) - Unit test. declares LegacyBlockTexturesTest
- `LegacySneakAlphaTest.kt` (128 lines) - Unit test. declares LegacySneakAlphaTest
- `LegacyTextureVariantTest.kt` (41 lines) - Unit test. declares LegacyTextureVariantTest
- `LobbyTryOnScopeTest.kt` (88 lines) - Unit test. declares LobbyTryOnScopeTest
- `LongObjectMapTest.kt` (74 lines) - Unit test. declares LongObjectMapTest
- `MarkerGhostRulesTest.kt` (43 lines) - Unit test. declares MarkerGhostRulesTest
- `MinecraftLoginGateTest.kt` (421 lines) - Unit test. declares MinecraftLoginGateTest
- `MixinTest.kt` (56 lines) - Unit test. Audits mixins to ensure their validity without launching a full Minecraft client. | declares MixinTest
- `ModConfigDefaultsTest.kt` (132 lines) - Unit test. declares ModConfigDefaultsTest
- `ModpackDiffTest.kt` (18 lines) - Unit test. declares ModpackDiffTest
- `MojangSkinMessagesTest.kt` (42 lines) - Unit test. declares MojangSkinMessagesTest
- `MomentCooldownsTest.kt` (42 lines) - Unit test. declares MomentCooldownsTest
- `MomentKillPlaceTest.kt` (49 lines) - Unit test. declares MomentKillPlaceTest
- `NameplateDrawBuffersTest.kt` (85 lines) - Unit test. declares NameplateDrawBuffersTest
- `NameplatePackGateTest.kt` (198 lines) - Unit test. declares NameplatePackGateTest, FakeTarget, FakeSurface, Pipeline
- `NameplateWearersTest.kt` (44 lines) - Unit test. declares NameplateWearersTest
- `NameTagSneakAlphaTest.kt` (45 lines) - Unit test. declares NameTagSneakAlphaTest
- `NoiseSuppressorTest.kt` (46 lines) - Unit test. declares NoiseSuppressorTest
- `OnboardingFeaturesTest.kt` (303 lines) - Unit test. declares OnboardingFeaturesTest, LegacyOverlayConfig, LegacyOverlayHandler, ModernOverlayConfig
- `P2PConnectionArmTest.kt` (53 lines) - Unit test. declares P2PConnectionArmTest
- `PackMovePlanTest.kt` (175 lines) - Unit test. declares PackMovePlanTest
- `PaletteSyncRulesTest.kt` (100 lines) - Unit test. declares PaletteSyncRulesTest
- `ParseFailuresTest.kt` (47 lines) - Unit test. declares ParseFailuresTest
- `PerfTelemetryTest.kt` (38 lines) - Unit test. declares PerfTelemetryTest
- `PetAllocationTest.kt` (73 lines) - Unit test. declares PetAllocationTest
- `PetCatchUpTest.kt` (79 lines) - Unit test. declares PetCatchUpTest
- `PetFlightTest.kt` (50 lines) - Unit test. declares PetFlightTest, World
- `PetGreetTest.kt` (47 lines) - Unit test. declares PetGreetTest
- `PetGridTest.kt` (59 lines) - Unit test. declares PetGridTest
- `PetMarkClearanceTest.kt` (119 lines) - Unit test. declares PetMarkClearanceTest
- `PetPaintCacheTest.kt` (91 lines) - Unit test. declares PetPaintCacheTest, Paint
- `PetPairingTest.kt` (373 lines) - Unit test. declares PetPairingTest
- `PetPathQueueTest.kt` (172 lines) - Unit test. declares PetPathQueueTest, Crowd
- `PetPlayTest.kt` (200 lines) - Unit test. declares PetPlayTest
- `PetPoseTest.kt` (349 lines) - Unit test. declares PetPoseTest
- `PetPreviewVariablesTest.kt` (67 lines) - Unit test. declares PetPreviewVariablesTest
- `PetRecallTest.kt` (111 lines) - Unit test. declares PetRecallTest
- `PetRecoveryTest.kt` (207 lines) - Unit test. declares PetRecoveryTest, Candidate, Rules, Remembering
- `PetRevisionTest.kt` (76 lines) - Unit test. declares PetRevisionTest
- `PetTimersTest.kt` (37 lines) - Unit test. declares PetTimersTest
- `PingGlyphRectsTest.kt` (45 lines) - Unit test. declares PingGlyphRectsTest
- `PixelRunsTest.kt` (51 lines) - Unit test. declares PixelRunsTest
- `PrivacyGateHostTest.kt` (28 lines) - Unit test. declares PrivacyGateHostTest
- `RetiredBuffersTest.kt` (84 lines) - Unit test. declares RetiredBuffersTest
- `RichTextPrivacyTest.kt` (121 lines) - Unit test. declares RichTextPrivacyTest
- `RunSuspendCatchingTest.kt` (37 lines) - Unit test. declares RunSuspendCatchingTest
- `SensitivityConverterTest.kt` (37 lines) - Unit test. declares SensitivityConverterTest
- `SentryRateLimitTest.kt` (124 lines) - Unit test. The postmortem uploader has no throwable, only the fingerprint it derives from the file. | declares SentryRateLimitTest
- `SessionUuidCacheTest.kt` (60 lines) - Unit test. declares SessionUuidCacheTest
- `SharedCustomPaletteTest.kt` (149 lines) - Unit test. declares SharedCustomPaletteTest
- `SkinVariantTest.kt` (59 lines) - Unit test. declares SkinVariantTest
- `SnapshotEmoteDefinitionTest.kt` (77 lines) - Unit test. declares SnapshotEmoteDefinitionTest
- `SoundboardLibraryTest.kt` (83 lines) - Unit test. declares SoundboardLibraryTest
- `SoundboardStreamTest.kt` (178 lines) - Unit test. declares SoundboardStreamTest
- `SoundDecoderTest.kt` (136 lines) - Unit test. declares SoundDecoderTest
- `SpecialChatResponsesTest.kt` (49 lines) - Unit test. declares SpecialChatResponsesTest
- `StereoDownmixTest.kt` (44 lines) - Unit test. declares StereoDownmixTest
- `UnknownRefreshTrackerTest.kt` (149 lines) - Unit test. declares UnknownRefreshTrackerTest
- `UnlimitedFramerateTest.kt` (26 lines) - Unit test. declares UnlimitedFramerateTest
- `VariantChipsTest.kt` (125 lines) - Unit test. declares VariantChipsTest
- `VoiceLinksTest.kt` (242 lines) - Unit test. declares VoiceLinksTest
- `WearerJumpRulesTest.kt` (118 lines) - Unit test. declares WearerJumpRulesTest
- `WebSocketBackoffTest.kt` (89 lines) - Unit test. declares WebSocketBackoffTest

**PolyPlus/src/test/resources/cosmetics/**

- `pop.ogg` - Test fixture audio file (decoder/cosmetic sound tests).

**PolyPlus/src/test/resources/**

- `log4j2.xml` - Test logging config.

**PolyPlus/src/test/resources/soundboard/**

- `low-rate.mp3` - Test fixture audio file (decoder/cosmetic sound tests).
- `tone.flac` - Test fixture audio file (decoder/cosmetic sound tests).
- `tone.mp3` - Test fixture audio file (decoder/cosmetic sound tests).
- `tone24.flac` - Test fixture audio file (decoder/cosmetic sound tests).
- `tone8.flac` - Test fixture audio file (decoder/cosmetic sound tests).

**PolyPlus/**

- `stonecutter.gradle.kts` - Stonecutter multi-version controller (active version, chiseled tasks).
- `stonecutter.properties.toml` - Per-Minecraft-version properties (mappings, deps versions) for Stonecutter.

**PolyPlus/tools/**

- `debug-freeze.ps1` - Dev tool: PowerShell script to dump thread stacks of a frozen game.

**PolyPlus/tools/emoji-gen/**

- `.gitignore` - Git ignore rules.
- `generate.mjs` - Dev tool: Node script that generates the emoji font/atlas and shortcode tables.
- `package.json` - Node package manifest for the emoji generator.

