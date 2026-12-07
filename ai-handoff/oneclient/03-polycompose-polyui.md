# 03 - PolyCompose + "PolyUI" (Polyfrost) - full inventory and deep notes

Sources read (read-only, nothing built or run):
- `oneclient-src/PolyCompose` - 380 files, Polyfrost's library mod that runs Compose Multiplatform inside Minecraft with **no Skia**. Version 3.1.1, LGPL-3.0.
- `oneclient-src/PolyUI` - 26 files. Despite the folder name this is **PolyIO 0.1.0** (a tiny Java download/cache-store library by xtrm), not the old PolyUI rendering library.

Total covered: **406 files** (every file listed below, binaries included).

License note: LGPL-3.0 (+ Polyfrost additional terms). Everything here is described as *ideas*; no code was copied, and the "Ideas for TurtMod" section is phrased as designs to re-implement from scratch.

---

## Part 1 - Complete file inventory

### 1.1 PolyCompose - repo root and build (22 files)

| File | What it does |
|---|---|
| `.gitattributes` | Line-ending/binary rules for the repo. |
| `.github/workflows/build.yml` | CI: builds every Stonecutter version on push/PR to main (ignores README/LICENSE). |
| `.gitignore` | Standard Gradle/IDE ignores (large template). |
| `CHANGELOG.md` | Release notes 3.0.0 -> 3.1.1 (split out of OneConfig; HUD perf, item icons, controllers, faces). |
| `LICENSE` | LGPL-3.0 full text plus Polyfrost additional terms. |
| `README.md` | Player-facing readme: library mod, Controlify support, F9 profiler, `-Dpolycompose.ui.disable`, supported versions (1.8.9 Ornithe; 1.21.1/4/5/8/10/11 and 26.1-26.3 Fabric). |
| `build.gradle.kts` | Main mod build: Loom per version, nests Compose runtime/UI jars, includes LWJGL-STB, TwelveMonkeys image IO, strips unused shaders per version, excludes Skiko. |
| `compose-ui/build.gradle.kts` | Re-publishes JetBrains `ui-desktop` with all Skiko references remapped to PolyCompose classes and Skiko deps stripped from the POM. |
| `config/checkstyle/checkstyle.xml` | Checkstyle rules for the Java mixins. |
| `config/detekt/detekt.yml` | Detekt (Kotlin lint) overrides. |
| `core/api/core.api` | Binary-compatibility API dump of the `core` module (3199 lines; used by the Kotlin BCV plugin to catch breaking changes). |
| `core/build.gradle.kts` | Builds `polycompose-core` (pure-Kotlin, MC-independent renderer + Compose backend). |
| `gradle.properties` | Gradle JVM args (5 GB), parallel, configure-on-demand. |
| `gradle/skiko-remap.gradle.kts` | Gradle artifact transform using ASM: rewrites `androidx.compose.ui.graphics.SkiaGraphicsContext` and `text.platform.FontLoader` references to PolyCompose's replacements, fails the build if any reference survives (string/reflection). Lists Skiko-only classes that become unreachable. |
| `gradle/wrapper/gradle-wrapper.jar` | Gradle wrapper binary. |
| `gradle/wrapper/gradle-wrapper.properties` | Wrapper distribution URL/version. |
| `gradlew` | Unix wrapper script. |
| `gradlew.bat` | Windows wrapper script. |
| `mappings/feather-overrides.tiny` | Tiny v2 mapping overrides for 1.8.9 Feather names (e.g. `Formatting`). |
| `settings.gradle.kts` | Plugin repos, Stonecutter 0.9.8 with 10 targets (26.3 ... 1.8.9-ornithe), `vcsVersion = 26.3-fabric`, includes `:core` and `:compose-ui`. |
| `stonecutter.gradle.kts` | Stonecutter controller: constants (`fabric`/`ornithe`, `sdl` for 26.3/1.8.9), string replacements (`GuiGraphics` -> `GuiGraphicsExtractor` for >=26.1, classTweaker `official` vs `named`). |
| `stonecutter.properties.toml` | Per-version deps: Kotlin 2.4.21, Compose 1.13.0-alpha02, fabric API and Controlify per MC version, 1.8.9 OSL/Pylon/Argentum. |


### 1.2 PolyCompose - `core/src/main/kotlin/org/polyfrost/compose` (122 files)

**backend/** - the Compose platform backend that replaces Skia
| File | What it does |
|---|---|
| `backend/BackdropGlass.kt` | `DrawScope.drawBackdropGlass(...)` helper: forwards to the renderer's refracting glass op if the canvas is a PolyCanvas. |
| `backend/BitmapRenderer.kt` | CPU rasterizer subclass of the tessellator: draws tessellated triangles into a `PolyImageBitmap` (used for `Canvas(ImageBitmap)` and cached vector images); box-blur 3 passes. |
| `backend/PolyCanvas.kt` | Implements Compose `Canvas` on top of `PolyRenderer`; maps paints/shaders/clips/matrices; caches recolored/tinted bitmaps (8 per bitmap, WeakHashMap), white-mask and opaque detection. |
| `backend/PolyCompose.kt` | `PolyCompose.install()`: registers `PolyGraphics` and `PolyText` with Compose's `PlatformGraphicsRegistry`/`PlatformTextRegistry`. |
| `backend/PolyGraphics.kt` | `PlatformGraphics` implementation: Paths, ImageBitmaps (pixels never mutated in place because renderers cache textures by identity), gradient shaders, path effects. |
| `backend/PolyPathIterator.kt` | Compose `PathIterator` over PolyPath. |
| `backend/PolyPathMeasure.kt` | Compose `PathMeasure` (length/position/segment) over flattened polylines. |
| `backend/PolyPathOps.kt` | Boolean path ops (union/difference/intersect/xor) on flattened loops. |
| `backend/PolyShaders.kt` | Shader classes (linear/radial/sweep gradients with tile modes, image shader, chroma). |
| `backend/PolyText.kt` | `PlatformText` implementation: paragraphs, line breaking with prefix-sum widths, bidi via ICU4J (shipped by MC), synthetic bold (weight >= 600, 9-36 px), synthetic italic slant, no OpenType shaping. |

**composables/**
| File | What it does |
|---|---|
| `composables/BlurredImage.kt` | `BlurredImage` composable + `drawBlurredImage` (pre-blurred bitmap behind cards). |
| `composables/Composables.kt` | `PolyBox`, `PolyImage` etc. - node-API composables. |
| `composables/NodeComposables.kt` | `NodeBox`/`NodeText`... for the lightweight PolyNode tree (no Compose UI). |
| `composables/NodeMcComposables.kt` | `NodeMcText` and other Minecraft-text nodes. |
| `composables/PolyModifier.kt` | Node-API modifier (size, padding, widthIn/heightIn, fitContent). |
| `composables/RememberImage.kt` | `rememberImage(source)` -> `ImageState.Loading/Loaded/Failed`. |

**effect/** - backdrop/glass effects
| File | What it does |
|---|---|
| `effect/Backdrop.kt` | `BackdropSource` (behind UI / game frame) + `Backdrop` config objects. |
| `effect/BackdropModifier.kt` | `Modifier.backdrop(...)`: draws blurred/refracted backdrop in a shape; slot cache (8 slots, 32 draw cache), padding per refraction 1.12. |
| `effect/Effect.kt` | Sealed `Effect` + `EffectShader(key, source, paramCount)` for custom GLSL effects. |
| `effect/LiquidGlass.kt` | "Liquid glass" (Apple-style) modifier with spring press physics (press grow 0.08, stiffness 700/480, pull up to 8 dp). |
| `effect/LiquidGlassGroup.kt` | Groups liquid-glass shapes so they merge/blend when near each other. |
| `effect/LiquidMaterial.kt` | Liquid material params: thickness 20 dp, dispersion 0.1, blur 2/8 dp, frosty fill 0.6, quantized params with hysteresis to avoid redraws. |
| `effect/PolyGlass.kt` | `Modifier.polyGlass(...)`: tint, rim light, cursor glow. `PolyGlassLight` quantizes the pointer to 32 px cells so recomposition only happens per cell; presence fades with exp(-12 dt). |

**host/** - public integration API
| File | What it does |
|---|---|
| `host/BackStack.kt` | Esc/B stack: `BackStack.register { close() }`, newest closes first. |
| `host/BackdropSample.kt` | Samples average backdrop color every 250 ms (backoff up to 3 steps, hysteresis 10) to pick light/dark tint. |
| `host/ComposeHost.kt` | Global hooks: fonts changed, game input layers, overlays, `requestFramerate`. |
| `host/ComposeOptions.kt` | Per-mod options object: theme `Decorate`, reducedMotion, messages, input capture, focus ring, wheel handler, lifecycle callbacks. |
| `host/ContentScale.kt` | `LocalContentScale` composition local. |
| `host/FocusRingStyle.kt` | Focus ring style (width, gap, radius, color, halo). |
| `host/GameInputLayer.kt` | Interface to eat keys/clicks/scroll before the game; order constants ABOVE_HUD 100 / HUD 0 / BELOW -100. |
| `host/HostCallbacks.kt` | Guarded callback runner: a callback that throws 5 times in 60 s is disabled for the session. |
| `host/HostErrors.kt` | Rate-limited error logging (512 tracked). |
| `host/HostMessages.kt` | User-facing messages when UI can't open. |
| `host/InputKind.kt` | Mouse/Keyboard/Controller enum. |
| `host/LegacyInputObserver.kt` | 1.8.9 input queue observer. |
| `host/OverlayRenderer.kt` | Overlay interface (`visible`, `showWhenGuiHidden`, `prepare` returns changed, `draw`). |
| `host/OversampledSvg.kt` | SVG painter rasterized at oversampled resolution (`LocalUiOversample`), 256 rasters cached. |
| `host/WheelHandler.kt` | Pluggable scroll handling (Notched/Precise/Direct). |
| `host/controller/ControllerAction.kt` | `Modifier.controllerAction(button, label)`. |
| `host/controller/ControllerArrows.kt` | `Modifier.controllerArrows(axes)` - widget takes d-pad first. |
| `host/controller/ControllerButton.kt` | Controller buttons enum. |
| `host/controller/ControllerContext.kt` | Gameplay / Screens / Anywhere. |
| `host/controller/ControllerGuide.kt` | Button-guide placement enum. |
| `host/controller/ControllerPan.kt` | `Modifier.controllerPan` (right stick to a focused widget). |
| `host/controller/ControllerTargets.kt` | Collects reachable actions/hints for the guide. |
| `host/controller/Controllers.kt` | `Controllers.register`, `isActive`, sticks, `captureLook`, `captureGameplay`. |
| `host/controller/FocusEntry.kt` | `Modifier.focusEntry(requester)` (enter a row on the selected item). |
| `host/svg/SvgGeometry.kt` | SVG matrix/polyline geometry helpers. |
| `host/svg/SvgMask.kt` | SVG mask support. |
| `host/svg/SvgRenderer.kt` | Own SVG parser/renderer (paths, styles, paints, gradients) -> PolyRenderer. |

**layout/** (node API layout)
| File | What it does |
|---|---|
| `layout/Extensions.kt` | `.px` size extensions. |
| `layout/NodeLayoutNames.kt` | Typealiases (NodeLayoutEngine/Style). |
| `layout/PolyAlign.kt` | Alignment enum. |
| `layout/PolyInsets.kt` | Insets data class. |
| `layout/PolyLayoutEngine.kt` | Small Box/Row/Column flex layout engine with fit-content scaling (min 0.01). |
| `layout/PolyLayoutStyle.kt` | Layout style (type, size, padding, gap, align). |
| `layout/PolyPositionMode.kt` | Relative/absolute positioning. |
| `layout/PolySize.kt` | Px/Percent/Auto sizes. |
| `layout/TextAlign.kt` | Start/Center/End. |
| `layout/TextOverflow.kt` | Clip/Ellipsis. |

**mc/** (MC-agnostic MC helpers)
| File | What it does |
|---|---|
| `mc/McFontQueue.kt` | Queues MC-font glyph work for the render thread. |
| `mc/McGlyphs.kt` | `McGlyph` (bitmap region, advance, boldAdvance, shadow offset) + `McGlyphs` provider hook; width honoring `§` codes; `§k` stand-in picker. |
| `mc/McHeadBake.kt` | Bakes face+hat into one bitmap: `flat` (hat over face) and `layered` (hat 9/8 size around face). Fixes translucent hat showing face through. |

**node/** (retained lightweight node tree, alternative to Compose UI)
| File | What it does |
|---|---|
| `node/CanvasNode.kt` | Node that draws a custom lambda. |
| `node/ImageNode.kt` | Image node. |
| `node/McTextNode.kt` | MC-font text node with live text/color suppliers. |
| `node/NodeNames.kt` | Typealias BaseNode. |
| `node/PolyNode.kt` | Base node: layout, dirty tracking (`ChangeTracker`), `reportsLayoutChanges`, `liveMeasure`, notify methods to avoid full relayouts. |
| `node/RootNode.kt` | Root node. |
| `node/SpacerNode.kt` | Spacer. |
| `node/TextNode.kt` | Font text node. |

**profile/** (MC-agnostic profiler core)
| File | What it does |
|---|---|
| `profile/FrameColumns.kt` | Ring buffer of per-frame columns (frame-indexed LongArray). |
| `profile/FrameHistory.kt` | Frame history (top-N hosts per frame). |
| `profile/FrameProfiler.kt` | Global profiler: hosts, series, counters, redraw rectangles (1024 ring), history 3600 frames, recomposition tracer, `measure(phase){}` inline. |
| `profile/ProfileCapture.kt` | Captured slice of frames for export. |
| `profile/ProfileCounter.kt` | Counters: drawOps, batches, vertices, textureUploads(+bytes), layerRecords, recompositions. |
| `profile/ProfileEnvironment.kt` | Environment info keys for exports. |
| `profile/ProfileExport.kt` | Exports Chrome trace JSON (CPU pid 1 / GPU pid 2), summary text and summary JSON. |
| `profile/ProfileHost.kt` | Per-host phase stack (Compose/Layout/Record/Upload/Gpu) with nested self-time. |
| `profile/ProfileSeries.kt` | Named timing/count series (e.g. `gpu/effects`). |
| `profile/ProfileSnapshot.kt` | `ProfilePhase` and `GpuTiming` enums + snapshot. |
| `profile/ProfilerCapture.kt` | Timed capture state machine. |
| `profile/ProfilerSettings.kt` | Persisted profiler settings. |
| `profile/ProfilerSpikes.kt` | Spike detection: >8 ms host time or >2x median frame; keeps 60 frames before/30 after; culprit = host/phase/GPU category/recomposers; max 16. |
| `profile/RecompositionTracer.kt` | Compose `CompositionTracer` counting recompositions per composable. |
| `profile/SummaryStats.kt` | Percentiles/means for summaries. |

**render/** (the renderer core)
| File | What it does |
|---|---|
| `render/BidiText.kt` | `visualOrder(text)` for RTL. |
| `render/BigEndian.kt` | Byte-buffer readers for font tables. |
| `render/BitmapTextureCache.kt` | Generic bitmap->texture cache released after N idle frames. |
| `render/Chroma.kt` | Chroma (rainbow) brush/background/border. |
| `render/ColorMath.kt` | `alphaByte`. |
| `render/CustomEmoji.kt` | `CustomEmoji.register(source)`, atlas cutting. |
| `render/EmojiFace.kt` | Color emoji font reader (CBDT/sbix PNG strikes), decode cache. |
| `render/FontCheck.kt` | Validates TTF/OTF required tables before loading. |
| `render/FontManager.kt` | Font registry (keys, weights 400/500...), metric invalidation. |
| `render/ImageBlur.kt` | Blur placement math for blurred images. |
| `render/ImageFetcher.kt` | Pluggable URL fetcher interface. |
| `render/ImageLoader.kt` | Async image loader: 256 images / 128 MB cap, 2 decode + 2 fetch workers, retry 2 s -> 300 s exponential, per-owner cache clearing. |
| `render/ImageSource.kt` | Url/File/Resource/Bytes. |
| `render/PolyBitmap.kt` | RGBA byte bitmap + decode; FilterQuality enum. |
| `render/PolyColor.kt` | ARGB + chroma color type. |
| `render/PolyEffect.kt` | Effect chains (blur, tint, shadow, custom), max 8 shapes, sigma = blur*0.57735+0.5 (Skia convention). |
| `render/PolyFont.kt` | Font+size handle; measuring engine interface. |
| `render/PolyGlyphPage.kt` | Shared 1024x1024 glyph/bitmap atlas (max 4 pages, 32-row strips, dirty-row uploads, a 2x2 white texel for solid fills), 4 subpixel phases, quarter-px size buckets, "motion" detection that snaps animated text sizes to whole-px buckets. |
| `render/PolyGradient.kt` | Linear/radial/sweep gradients, stops, `colorAt`, 256x1 ramp bitmap. |
| `render/PolyImageFill.kt` | Image used as a fill (pattern). |
| `render/PolyMaskGamma.kt` | Skia-style text mask gamma/contrast tables, 8 luminance buckets (different on macOS). |
| `render/PolyPath.kt` | Path (moveTo/lineTo/tangentArcTo/close, even-odd), visitor, snapshot. |
| `render/PolyRenderer.kt` | The drawing interface everything targets (rect, rrect stroke, gradients, shadows, paths, text, MC text, images, live ops, clips, layers, blend modes, backdrops). Also `PolyFade` and `CapturingRenderer`. |
| `render/PolyShadow.kt` | Shadow (color, blur, spread, offset). |
| `render/PolyTessellator.kt` | 4798-line CPU tessellator implementing PolyRenderer as textured triangles with analytic AA fringes; clip stacks (rect, rrect, polygon, regions, holes), layers, path mesh cache, shadow masks, text. Subclasses submit batches. |
| `render/RenderContext.kt` | Wrapper with helpers around a PolyRenderer (device scale, blit). |
| `render/ShapeDrawing.kt` | `snappedRect` (snap edges to device pixels, keep at least 1 px), rounded-rect path builder, AWT Shape import. |

**runtime/**, **skiko/**, **state/**, **text/**
| File | What it does |
|---|---|
| `runtime/NodeRuntimeNames.kt` | Typealiases. |
| `runtime/PolyApplier.kt` | Compose `AbstractApplier` for PolyNode trees. |
| `runtime/PolyComposeHost.kt` | Frame clocks (`huds` clock), frame advance reporting content/size changes. |
| `runtime/PolyComposeRuntime.kt` | Runs a Compose runtime over PolyNodes (no Compose UI) - flags NONE/CONTENT_CHANGED/SIZE_CHANGED. |
| `skiko/FontLoader.kt` | Replacement for Compose's Skiko `FontLoader` (bytecode-remapped in). |
| `skiko/SkiaGraphicsContext.kt` | Replacement for Compose's `SkiaGraphicsContext`: graphics layers recorded as PolyRenderer ops (snapshot cache, draw-bounds measuring). |
| `state/TickState.kt` | `rememberTickState(cadence){ read }`: samples game state once per tick (or frame) and only commits a snapshot write when the value changed; dormant while the screen/HUD is inactive. |
| `text/Fonts.kt` | `Font(resource/file, weight, style)` factories. |
| `text/MinecraftText.kt` | `MinecraftFontFamily`, `minecraftFontSize()`, `MinecraftTextShadow` (cell 8, ascent 7, shadow color mark). |

### 1.3 PolyCompose - core tests (17 files)
| File | What it does |
|---|---|
| `core/src/test/java/androidx/compose/ui/Actuals_desktopKt.java` | Test shim replacing a Compose desktop actual (post-delayed dispatcher). |
| `core/src/test/kotlin/.../backend/ComposeBackendTest.kt` | End-to-end Compose -> Poly backend drawing tests. |
| `.../backend/ImageBitmapCanvasTest.kt` | CPU `Canvas(ImageBitmap)` rasterization tests. |
| `.../backend/PolyPathIteratorTest.kt` | Path iterator tests. |
| `.../backend/PolyPathMeasureTest.kt` | Path measure tests. |
| `.../backend/PolyPathOpsTest.kt` | Boolean path op tests. |
| `.../effect/PolyGlassTest.kt` | Glass light/cell tests. |
| `.../layout/PolyLayoutEngineTest.kt` | Node layout tests. |
| `.../mc/McGlyphsTest.kt` | MC glyph width/§ handling tests. |
| `.../mc/McHeadBakeTest.kt` | Face/hat baking tests. |
| `.../render/BidiTextTest.kt` | Bidi ordering tests. |
| `.../render/EmojiFaceTest.kt` | Emoji font parsing tests. |
| `.../render/PolyBitmapTest.kt` | Bitmap decode tests. |
| `.../render/PolyFontTest.kt` | Font metrics tests. |
| `.../render/PolyGlyphPageTest.kt` | Atlas packing/upload tests. |
| `.../render/PolyMaskGammaTest.kt` | Gamma table tests. |
| `.../render/PolyTessellatorTest.kt` | 1283-line tessellator test suite (AA, clips, shadows, text). |
| `.../runtime/PolyComposeRuntimeTest.kt` | Node runtime tests. |

### 1.4 PolyCompose - docs (6 files)
| File | What it does |
|---|---|
| `docs/README.md` | Dev intro: write `@Composable`, depend `polycompose >=3.0.0`, Kotlin compose plugin 2.4.21, compileOnly Compose, `-Dpolycompose.ui.disable`. |
| `docs/content.md` | McItemIcon / McPlayerFace / McGuiSprite / McSprite, Entity/PlayerPreview, Minecraft text, `rememberImage`, `ImageFetcher`, `BlurredImage`, chroma, custom emoji. |
| `docs/controllers.md` | Full Controlify integration spec (focus movement, A/B/X, bumpers, arrows, scopes, guide, pan, mixed input, gameplay capture). |
| `docs/hooks.md` | ComposeOptions, global hooks, GameInputLayer, `requestFramerate`, OverlayRenderer, `ScreenBlur.draw`, `PolyOffscreen`, failing-hook disable (5/min). |
| `docs/hud.md` | HudLayer API, shared vs isolated scenes, order/scale/visible/acceptsInput, perf tips, F9 + `/polycompose profiler`. |
| `docs/screens.md` | ComposeScreen, ON_DEMAND vs CONTINUOUS, overrides (blurAlpha, drawsPanorama, densityScale, retainsScene), `preventReplacement`, BackStack. |

### 1.5 PolyCompose - Java mixins and plugins `src/main/java/org/polyfrost/compose/minecraft` (60 files)

| File | What it does |
|---|---|
| `PolyComposeMixinPlugin.java` | Mixin plugin that **adds most mixins programmatically per version** (`getMixins`), tracks applied ones, warns when optional injectors silently didn't apply (scans target bytecode for calls to merged handler), checks pseudo targets. |
| `PolyComposeOptionalMixinPlugin.java` | Same plugin in "optional" mode for `mixins.polycompose.optional.json` (require 0). |
| `legacy/InputConstants.java` | 1.8.9 port of modern key constants. |
| `legacy/KeyCodes.java` | LWJGL2 <-> GLFW key code tables (1.8.9). |
| `legacy/LegacyInputDrain.java` | Flag while draining legacy input. |
| `legacy/LegacyPanoramaTracker.java` | 1.8.9 title panorama tracking. |
| `legacy/NativeImage.java` | 1.8.9 stand-in for NativeImage. |
| `mixin/Mixin_HostFrame.java` | `Minecraft.renderFrame` hooks around present -> HostEvents frame start/end. |
| `mixin/Mixin_HostReload.java` | `ReloadableResourceManager.createReload` RETURN -> resources-reloaded event. |
| `mixin/Mixin_HostTick.java` | `Minecraft.tick` TAIL -> client tick event. |
| `mixin/Mixin_MainMenuFpsUncap.java` | `FramerateLimitTracker.getFramerateLimit`: lifts the vanilla 60 fps menu cap to refresh+60 while a ComposeScreen is open with no world; applies `ComposeHost.requestFramerate` caps. |
| `mixin/blaze3d/GlDeviceAccessor.java` | 26.x GlDevice invokers (DSA, framebuffer cache). |
| `mixin/blaze3d/GpuDeviceAccessor.java` | 26.x FrontendGpuDevice backend accessor (detect GL vs Vulkan). |
| `mixin/compat/Mixin_ControlifyBack.java` | Controlify: B on ComposeScreen goes through BackStack instead of `onClose`. |
| `mixin/compat/Mixin_ControlifyGameplayBindings.java` | Controlify: suppress gameplay bindings during `captureGameplay`. |
| `mixin/compat/Mixin_ControlifyGameplayKeys.java` | Controlify: suppress key-mapping emulation during capture. |
| `mixin/compat/Mixin_GnetumOffscreenState.java` | Gnetum compat: wraps GuiRenderState add* methods so offscreen states are not redirected. |
| `mixin/compat/Mixin_LegacyGuiBlur.java` | 1.8.9 MidnightDust Blur: skip blur for Compose screens. |
| `mixin/fixes/Mixin_ComposeImageResources.java` | Routes Compose `loadImageBitmap` to PolyCompose decoder (no Skia). |
| `mixin/fixes/Mixin_ComposePostDelayedDispatcher.java` | Replaces Compose's AWT-based delayed dispatcher. |
| `mixin/fixes/Mixin_ComposeStringHelpers.java` | Replaces Skiko-backed text break helpers (preceding/following break, emoji checks). |
| `mixin/fixes/Mixin_ComposeSvgResources.java` | Routes `loadSvgPainter` to own SVG renderer. |
| `mixin/host/Mixin_HostKeyboard.java` | `KeyboardHandler.keyPress/charTyped` HEAD cancellable -> GameKeyRouter (HUD/overlay input layers eat keys). |
| `mixin/host/Mixin_HostMouse.java` | `MouseHandler.onButton/onScroll` HEAD cancellable; two scroll injectors (order 900/1100) to run before or after other mods; records raw scroll. |
| `mixin/host/Mixin_HudDrawCounter.java` | <1.21.8: counts BufferBuilder creations (HUD change detection); 1.8.9 counts text draws. |
| `mixin/profile/KeyMappingAccessor.java` | Category sort-order accessor for the profiler keybind (<1.21.9). |
| `mixin/profile/Mixin_ProfilerCommand.java` | `ClientPacketListener.sendCommand` HEAD: intercepts `/polycompose ...` client-side. |
| `mixin/profile/Mixin_ProfilerKeybind.java` | `Options.load` HEAD: registers the F9 profiler key. |
| `mixin/render/BufferBuilderAccessor.java` | Accessors vertexPointer/vertices/vertexSize/elementsToFill (to copy built vertex bytes). |
| `mixin/render/GameRendererAccessor.java` | `fogRenderer` accessor. |
| `mixin/render/GuiRenderStateBlurAccessor.java` | `firstStratumAfterBlur` accessor. |
| `mixin/render/HttpTextureAccessor.java` | 1.8.9 skin texture upload state. |
| `mixin/render/Mixin_BlitRenderStateWarp.java` | `BlitRenderState.pipeline/buildVertices`: lets item blits use a custom pipeline (clip "cut") or warped (perspective) vertices. |
| `mixin/render/Mixin_CoveredScreenOrder.java` | <1.21.8 draw-order fix for covered screens. |
| `mixin/render/Mixin_DebugOverlayAboveUi.java` | <1.21.8 keeps F3 above Compose UI. |
| `mixin/render/Mixin_EffectShaderSource.java` | Supplies generated GLSL for custom effect shaders via ShaderManager (pseudo). |
| `mixin/render/Mixin_FramePresentHooks.java` | Hook right before the frame is presented (`blitToScreen`/renderFrame). |
| `mixin/render/Mixin_GlHostPresent.java` | <1.21.8 GL present hook. |
| `mixin/render/Mixin_GuiItemAtlasPassIdentities.java` | 1.21.8-1.21.11: per-size item atlas pass returns only that size's item identities. |
| `mixin/render/Mixin_GuiItemAtlasPasses.java` | 1.21.8-1.21.11: runs `prepareItemElements` once per extra slot size with swapped atlas fields (sharp large items). |
| `mixin/render/Mixin_GuiItemAtlasSizes.java` | 26.x version of extra item atlas sizes. |
| `mixin/render/Mixin_GuiItemBlitTint.java` | Item atlas blits take the captured tint/alpha instead of -1 (fade item icons). |
| `mixin/render/Mixin_GuiItemRenderStateTint.java` | Captures static tint/warp/reserve/cut at GuiItemRenderState construction (vanilla blits later). |
| `mixin/render/Mixin_GuiRenderStateSharedBlur.java` | Merges a foreign mod's blur request into PolyCompose's (no double blur). |
| `mixin/render/Mixin_GuiRenderStateStacking.java` | `GuiRenderState.findAppropriateNode`: while "stacking", keeps non-overlapping elements in one stratum node, only `up()` on overlap or glass barriers -> far fewer draw calls. |
| `mixin/render/Mixin_GuiRendererKeptMeshes.java` | GuiRenderer `addElementToMesh`/`executeDraw`: draws PolyCompose meshes from persistent GPU vertex arenas instead of re-uploading. |
| `mixin/render/Mixin_GuiRendererLegacyTarget.java` | GuiRenderer.draw: redirect target + gui scale when drawing GUI into an offscreen target. |
| `mixin/render/Mixin_ItemAtlasScissor.java` | Maps scissor rectangles into a redirected target (clamped), before other scalers. |
| `mixin/render/Mixin_MainTargetRedirect.java` | <1.21.8 `getMainRenderTarget` redirect while drawing offscreen. |
| `mixin/render/Mixin_OverlayPass.java` | Injects BlazeOverlays (toasts/profiler) just before `applyCursor` / GuiRenderer.render - above screens. |
| `mixin/render/Mixin_OversizedItemBlitTint.java` | Same tint capture for oversized (picture-in-picture) items. |
| `mixin/render/Mixin_PreUiFrameHook.java` | `GameRenderer.render` HEAD -> `McFrameHooks.runBeforeUi` (offscreen previews render here). |
| `mixin/render/Mixin_PreviewNameTag.java` | `LivingEntityRenderer.shouldShowName` wrap: force/hide name tag in previews. |
| `mixin/render/Mixin_ProjectionOrtho.java` | 26.x `Projection.setupOrtho` z-range tweak. |
| `mixin/render/Mixin_SkiaFrame.java` | `Window.refreshFramebufferSize` TAIL -> surface recreate; (old) before-present draw. |
| `mixin/render/Mixin_UiBlur.java` | GameRenderer: wraps `processBlurEffect`'s PostChain.process to substitute UiBlur; hooks before/after GuiRenderer.render. |
| `mixin/render/PostChainAccessor.java` | PostChain `passes` accessor. |
| `mixin/render/PostPassAccessor.java` | PostPass `pipeline`/`customUniforms` accessors. |
| `mixin/render/RenderPipelinesAccessor.java` | GUI_TEXTURED / GUI_TEXT / FOG snippet accessors (build own pipelines from vanilla snippets). |
| `mixin/screen/Mixin_ScreenGuard.java` | `setScreen` HEAD cancellable -> `McScreens.preventReplacement` guards. |

### 1.6 PolyCompose - Kotlin MC layer `src/main/kotlin/org/polyfrost/compose/minecraft` (131 files)

| File | What it does |
|---|---|
| `PolyComposeClient.kt` | Client entrypoint: classpath check, install backend, register Inter fonts, MC font service, BackStack owner, profiler hooks, `Warmup.start()`. |
| `canvas/InlinePolyCanvas.kt` | `InlinePolyCanvas.draw(graphics){ canvas -> }`: immediate PolyCanvas drawing into GuiGraphics from any mod; pooled surfaces released after 120 idle frames. |
| `canvas/OffscreenReadback.kt` | Reads an offscreen target back into a PolyBitmap (async-friendly). |
| `canvas/PolyOffscreen.kt` | Public offscreen render target: `render{}`, `renderBeforeUi{}`, `renderBeforePresent{}`, `readback()`, `blit`. |
| `compat/ArgentumFramebuffer.kt` | 1.8.9 Argentum direct-rendering detection. |
| `compat/ArgentumGlyphs.kt` | 1.8.9 Argentum exact glyph widths. |
| `compat/GnetumCompat.kt` | Gnetum (HUD caching mod) offscreen-state marker. |
| `compat/controlify/ComposeGuiBindings.kt` | Registers PolyCompose GUI bindings in Controlify. |
| `compat/controlify/ComposeKeyboard.kt` | Controlify on-screen keyboard target for Compose text fields. |
| `compat/controlify/ComposeScreenProcessor.kt` | Controlify ScreenProcessor for ComposeScreen (nav, A/B/X, guide). |
| `compat/controlify/ControlifyActions.kt` | Backend implementing `Controllers` via Controlify. |
| `compat/controlify/ControllerActions.kt` | Deprecated old API. |
| `compat/controlify/ControllerBridge.kt` | Bridge between screens and controller support. |
| `compat/controlify/ControllerButton.kt` | Deprecated old enum. |
| `compat/controlify/GameplayCapture.kt` | Implements `captureGameplay` stacking handles. |
| `compat/controlify/KeyboardPreview.kt` | Draws the text field preview above the on-screen keyboard. |
| `compat/controlify/MixedInput.kt` | Mixed-input device tracking (500 ms virtual-mouse grace). |
| `compat/controlify/PolyComposeControlify.kt` | Controlify entrypoint; snap points. |
| `compat/controlify/SceneNavigation.kt` | Focus trail/restore, semantics tracking of focusables. |
| `compat/controlify/SpatialNavigation.kt` | Directional focus search (row/column preference, enter containers, scroll to reach). |
| `font/McFontService.kt` | Wires the active MC font into `McGlyphs`, reload listener. |
| `font/McResourceFont.kt` | Reads MC font JSON providers itself (bitmap, unihex, legacy_unicode, references, options uniform/jp), first provider wins, repacks sheets with 1 px edge border. |
| `font/StbFonts.kt` | TrueType engine via LWJGL STB: metrics, kerning hash (4096 slots), glyph rasterization, SDF (pad 2, edge 128, scale 32), composite glyphs. |
| `hud/GuiDrawMarker.kt` | Detects "nothing else was drawn between two HUD layer calls" by comparing GuiRenderState's current node/bounds identities (MethodHandles found by field type). |
| `hud/HudInput.kt` | Routes mouse/keys to HUD layers when a HUD-input screen is open (draw sequence ordering). |
| `hud/HudInputTarget.kt` | Pointer router interface; 250 ms input staleness. |
| `hud/HudKeys.kt` | Key translation for HUD scenes. |
| `hud/HudLayer.kt` | Public HUD layer (id, options, visible, scale, order, isolated, acceptsInput), probation after failure, shared by default (`-Dpolycompose.hud.shared`). |
| `hud/HudSceneBase.kt` | Base for HUD Compose scenes (health window 30 s, failure handling). |
| `hud/HudSlot.kt` | A layer's slot in the shared scene; base density; run linking (`runNext`). |
| `hud/HudSlotGate.kt` | Hit-testing gate (only claims pointer where the layer drew). |
| `hud/HudTextContext.kt` | Text input platform context for HUD scenes. |
| `hud/IsolatedHudScene.kt` | Own scene per layer; retry up to 60 s backoff. |
| `hud/ScreenBlur.kt` | `ScreenBlur.draw(graphics)` safe vanilla background blur. |
| `hud/SharedHudScene.kt` | One Compose scene for all layers with the same options; adjacent layers painted as one "run"; exile/probation of failing layers (rejoin 5 s, admit spacing 1 s, idle detach 10 s, max run 256). |
| `mc/McItemAtlas.kt` | Item icon handles. >=1.21.8: icons are drawn through vanilla's GUI item pass (`GuiItemRenderer.guiItem`) and only count/durability changes trigger repaints (tick check); 26.x binds item components early so icons work on the title screen. <1.21.8: own atlas render-to-texture with page sizes in 16 px steps up to 512. |
| `mc/McItemDecorations.kt` | Vanilla-exact count/durability bar/cooldown drawing (bar at 2,13 width 13; count right edge 17, top 9); cache key per stack. |
| `mc/McItemIcon.kt` | `McItemIcon` composable/node, `maxScale` reservation, default stacks. |
| `mc/McPlayerFaces.kt` | Player faces: from player list skin texture, else session-server download (4 concurrent, 8 s timeout, 6 attempts, backoff 15 s->10 min, LRU 256, max scale 8), `McHeadStyle` FACE/FLAT/LAYERED, refresh every 1 s while shown. |
| `mc/McResources.kt` | Identifier/namespace helpers. |
| `mc/McSprites.kt` | GUI sprites honoring `.mcmeta` gui scaling (stretch/tile/nine-slice), atlas sprites, mob effects, first animation frame, LRU 256 / 4096 tiles. |
| `platform/BackgroundTasks.kt` | Shared background executor (with proper context class loader). |
| `platform/ComposeClasspathCheck.kt` | Detects duplicate/old Compose jars (OneConfig <1.9, Compose MP mod). |
| `platform/GameInputOrder.kt` | Sorted snapshot of input layers by order. |
| `platform/GameKeyRouter.kt` | Central key/button/scroll router across HUD layers, overlays, screens. |
| `platform/GlassSupport.kt` | Which glass surfaces are supported on this backend. |
| `platform/HostClipboard.kt` | Clipboard via GLFW. |
| `platform/HostEvents.kt` | onClientTick/onFrameStart/onFrameEnd/afterFrames/onResourcesReloaded. |
| `platform/HostJson.kt` | Gson access. |
| `platform/HostUriHandler.kt` | Opens links (with MC confirm screen). |
| `platform/LegacyInput.kt` | 1.8.9 input listeners. |
| `platform/LoadedMods.kt` | Fabric mod presence. |
| `platform/McKeys.kt` | Key name helpers. |
| `platform/McScreens.kt` | `display(screen, frames)` thread-safe, `current()`, `preventReplacement`. |
| `platform/McWindow.kt` | Window/viewport size, pixel ratio, refresh rate, handle. |
| `platform/OperatingSystem.kt` | isMac/isLinux. |
| `platform/RenderThread.kt` | `execute`, `check`, coroutine dispatcher on render thread. |
| `platform/ScreenGuards.kt` | Guards storage for preventReplacement. |
| `platform/SystemClipboards.kt` | Compose ClipboardManager impl. |
| `platform/TextInput.kt` | IME/text input state. |
| `preview/EntityPreview.kt` | `EntityPreview`/`PlayerPreview`: extracts a `LivingEntityRenderState`, overrides body/head rot, light, scale fit (2.1 tall x 1.1 wide, name tag 0.6), smooth anchor height (exp catch-up 12/s), submits via `entityRenderDispatcher.submit` + feature dispatcher into an offscreen target with custom CameraRenderState and ENTITY_IN_UI lighting. |
| `preview/McContent.kt` | Generic offscreen MC-content slot: renders before UI, live or still, max 1024 px, fade-in 150 ms, idle 250 ms heartbeat, release target after 1 s off-screen, retry backoff 1 s -> 60 s. |
| `preview/McContentSupport.kt` | Availability checks. |
| `preview/McFrameHooks.kt` | Copy-on-write list of before-UI callbacks run from `GameRenderer.render` HEAD. |
| `preview/PreviewNameTag.kt` | Thread-local flag consulted by the name-tag mixin. |
| `profile/EffectGpuTimer.kt` | GPU timer queries per effect category (copy/blur/composite/layer), 6-frame ring, 256 stamps per frame. |
| `profile/GlGpuTimer.kt` | GL timer-query wrapper (<1.21.8). |
| `profile/ProfilerChat.kt` | Chat feedback with clickable "open folder". |
| `profile/ProfilerCommand.kt` | `/polycompose profiler on/off/capture [s]/stop/export/spikes/reset`. |
| `profile/ProfilerControl.kt` | Profiler state machine, exports to files. |
| `profile/ProfilerEnvironment.kt` | Collects mod list/GPU/versions for exports. |
| `profile/ProfilerHooks.kt` | Installs hooks/keybind; host naming. |
| `profile/ProfilerKeybind.kt` | F9 toggle. |
| `profile/ProfilerOverlay.kt` | Simple overlay renderer for profiler. |
| `profile/RenderCounters.kt` | Batch/vertex counters fed into the profiler. |
| `profile/ui/FrameGraph.kt` | Frame-time graph drawing. |
| `profile/ui/FramesTab.kt` | Frames tab (strip of totals with spikes). |
| `profile/ui/LiveSampler.kt` | Live per-host tracks for the overlay. |
| `profile/ui/ProfilerComposeOverlay.kt` | Draggable Compose overlay (is itself an OverlayRenderer + GameInputLayer). |
| `profile/ui/ProfilerOverlayContent.kt` | Overlay content composable. |
| `profile/ui/ProfilerScreen.kt` | Full profiler screen (tabs). |
| `profile/ui/ProfilerTabs.kt` | Hosts/Series/Spikes tabs. |
| `profile/ui/ProfilerTheme.kt` | Colors + ms formatting. |
| `profile/ui/ProfilerUi.kt` | Shared profiler widgets. |
| `profile/ui/RedrawHighlighter.kt` | "Paint flashing": flashes rectangles of layers that re-recorded, color by repeat count, 300 ms fade. |
| `render/ColorMath.kt` | `fadeColor` (straight vs premultiplied). |
| `render/EffectParams.kt` | Effect parameter packing. |
| `render/GpuBackend.kt` | Detects OpenGL / vanilla Vulkan / Polydium Vulkan / VulkanMod / other. |
| `render/GuiProjection.kt` | <1.21.8 GUI ortho projection setup (1000..21000 near/far). |
| `render/GuiTargetRedirect.kt` | Global target + scissor transform + item size for redirected GUI draws. |
| `render/OffscreenTarget.kt` | Lazily (re)created TextureTarget (RGBA8, optional D32), clear, `FramePresentHooks`. |
| `render/RenderTargetFbo.kt` | FBO id helpers (GL). |
| `render/blaze/BackdropSpec.kt` | Glass/backdrop mesh spec + layer effects. |
| `render/blaze/BlazeBackdrop.kt` | Blaze3D backdrop: copy the game frame region, blur, composite with custom pipelines. |
| `render/blaze/BlazeRenderer.kt` | **The >=1.21.8 renderer**: PolyTessellator subclass emitting `GuiElementRenderState` meshes into vanilla GuiRenderState; text via vanilla Font glyph quads; items via GuiItemRenderState; layer/fade/shift ops; batching "runs"; kept GPU meshes; Recording/replay; HUD/overlay passes; glyph & bitmap texture caches. |
| `render/blaze/EffectShaders.kt` | Generates/registers custom effect shader sources. |
| `render/blaze/EffectUniforms.kt` | Uniform buffer ownership for effects. |
| `render/blaze/GuiItemAtlasPasses.kt` | 1.21.8-1.21.11 extra item-atlas passes by slot size. |
| `render/blaze/GuiItemAtlasSizes.kt` | 26.x extra item atlases. |
| `render/blaze/GuiItemSlotSizes.kt` | Chooses slot sizes for items drawn larger; a size gets its own atlas only after being wanted for a few ticks (no atlas for short scale animations). |
| `render/blaze/GuiItemTint.kt` | Thread-static tint/warp/reserve/cut captured into item states; `GuiItemCut` (clip items to a polygon). |
| `render/blaze/LiquidGlass.kt` | Blaze path for liquid glass. |
| `render/blaze/PipelinePrecompile.kt` | 26.3 async pipeline compilation steps. |
| `render/blaze/UiBlur.kt` | Own UI background blur (quarter-res, separable Gaussian, reuse while paused, merges with vanilla blur). |
| `render/gl/GlBlur.kt` | Raw-GL blur (<1.21.8). |
| `render/gl/GlEffects.kt` | Raw-GL effect passes. |
| `render/gl/GlFbo.kt` | GL FBO helpers + GlTarget. |
| `render/gl/GlGlass.kt` | Raw-GL glass. |
| `render/gl/GlHost.kt` | <1.21.8 host: draws screens/HUD/overlays with raw GL, HUD cached in a texture target, VulkanMod detection, alloc retry cooldown 2 s, present fallback 120 frames. |
| `render/gl/GlRenderer.kt` | Raw-GL PolyTessellator subclass for old versions. |
| `render/gl/GlShaderJob.kt` | GL program compile job. |
| `render/gl/StoredGLState.kt` | Save/restore all GL state around foreign drawing. |
| `screen/ComposeSceneContextImpl.kt` | Compose scene platform context (input mode, key state, text input). |
| `screen/ComposeScreen.kt` | Public `ComposeScreen`: scene lifecycle with "poisoning" + rebuild (max 3), on-demand rendering, recording replay, focus ring, keyboard/mouse/scroll translation, retained scenes, Controlify hooks. |
| `screen/ComposeSupport.kt` | Availability + failure recording (`-Dpolycompose.ui.disable`). |
| `screen/GlfwKeyTable.kt` | GLFW -> Compose key table. |
| `screen/MacScrollEvent.kt` | macOS precise scroll handling. |
| `screen/MinecraftKeyboardAdapter.kt` | MC key events -> Compose KeyEvents. |
| `screen/SceneFrames.kt` | Tracks Compose invalidations; advances recomposer only when there is work. |
| `screen/SceneHandle.kt` | Creates ComposeScene + recomposer, motion duration scale (reduced motion). |
| `screen/SceneWheel.kt` | Scroll config per OS (Windows: bounds/20 * 3 lines; Linux sqrt(bounds) * 3; mac 10 dp), smooth scroll carry. |
| `screen/ScreenBackdrops.kt` | Pluggable screen backdrop (e.g. panorama). |
| `screen/ScrollMath.kt` | Scroll helpers. |
| `warmup/ClassWarmup.kt` | Background class preloading of Compose/coroutines/own classes (skips AWT/Skia/unused packages). |
| `warmup/GlyphWarmup.kt` | Pre-rasterizes ASCII glyphs at common sizes x 4 subpixel phases off-thread. |
| `warmup/GpuWarmup.kt` | Precompiles render pipelines and blur passes one step every 2 frames on the render thread. |
| `warmup/Warmup.kt` | Orchestrates the three warm-ups; logs totals. |
| `warmup/WarmupProfile.kt` | LOW/MEDIUM/HIGH by cores (2/4) and heap (1280/2560 MiB): start delay 5/2/1 s, class caps, glyph sizes. |

### 1.7 PolyCompose - resources (26 files)
| File | What it does |
|---|---|
| `assets/minecraft/shaders/core/screenquad.vsh` | Full-screen triangle vertex shader (from gl_VertexID), shipped only for 1.21.8. |
| `assets/polycompose/fonts/inter/Inter-Bold.ttf` | Inter Bold (UI font). |
| `assets/polycompose/fonts/inter/Inter-Medium.ttf` | Inter Medium. |
| `assets/polycompose/fonts/inter/Inter-Regular.ttf` | Inter Regular. |
| `assets/polycompose/fonts/inter/Inter-SemiBold.ttf` | Inter SemiBold. |
| `assets/polycompose/lang/en_us.json` | Profiler command messages, keybind, Controlify binding names. |
| `assets/polycompose/post_effect/ui_blur.json` | 3-pass post chain: down-sample main -> a, horizontal blur a -> b, vertical b -> out. |
| `assets/polycompose/shaders/core/liquid_glass.fsh` | Liquid glass fragment shader (new pipeline). |
| `assets/polycompose/shaders/core/liquid_glass_legacy.fsh` | Same for legacy pipeline. |
| `assets/polycompose/shaders/core/poly_backdrop.fsh` | Backdrop composite: clamp-sampled source, clip rect discard, `peComposite()` or `peLiquid()`. |
| `assets/polycompose/shaders/core/poly_backdrop_legacy.fsh` | Legacy variant. |
| `assets/polycompose/shaders/core/poly_blend.fsh` | Custom blend modes (dst-in, screen...) shader. |
| `assets/polycompose/shaders/core/poly_blend_legacy.fsh` | Legacy variant. |
| `assets/polycompose/shaders/core/poly_blur.fsh` | 1-D Gaussian using 4 bilinear-merged taps per side with clamped UVs (weights 0.1997/0.2973/0.0918/0.0110 at offsets 1.407/3.294/5.202). |
| `assets/polycompose/shaders/core/poly_blur_legacy.fsh` | Legacy variant. |
| `assets/polycompose/shaders/include/poly_effect.glsl` | Shared effect library (rounded-rect SDF, tint, shadow, compositing). |
| `assets/polycompose/shaders/include/poly_liquid.glsl` | Liquid glass refraction/dispersion/specular. |
| `assets/polycompose/shaders/post/ui_blur.fsh` | Post blur pass (same 7-weight Gaussian, direction uniform). |
| `assets/polycompose/shaders/post/ui_blur_down.fsh` | 4-tap box down-sample (quarter resolution). |
| `fabric.mod.json` | Client-only; kotlin entrypoints (client + controlify); two mixin configs; `provides compose-multiplatform`; `breaks oneconfig <1.9.0`; ModMenu library badge. |
| `mixins.polycompose.json` | Required config (defaultRequire 1) with plugin; lists only Compose fixes + PreUiFrameHook; rest added by plugin. |
| `mixins.polycompose.optional.json` | Optional config (defaultRequire 0): HudDrawCounter, PreviewNameTag, ScreenGuard; rest added by plugin. |
| `ornithe.mod.json` | 1.8.9 Ornithe mod metadata. |
| `polycompose.classtweaker` | Access widener with Stonecutter blocks per version (GlStateManager internals, RenderType.create, ItemStackRenderState internals, `GuiGraphics(Extractor).guiRenderState`). |

### 1.8 PolyUI folder = PolyIO (26 files)
| File | What it does |
|---|---|
| `.gitignore` | Ignores. |
| `LICENSE.md` | LGPL-3.0. |
| `README.md` | "PolyIO", import from repo.polyfrost.org, `org.polyfrost:polyio:0.1.0`. |
| `build.gradle.kts` | Java 8 library via deftu gradle tools; log4j 2.0-beta9; JUnit 5; publishing. |
| `gradle.properties` | Project name/group/version 0.1.0, Java 8. |
| `gradle/wrapper/gradle-wrapper.jar` | Wrapper binary. |
| `gradle/wrapper/gradle-wrapper.properties` | Wrapper config. |
| `gradlew` | Unix wrapper. |
| `gradlew.bat` | Windows wrapper. |
| `settings.gradle.kts` | Plugin repos, project name from properties. |
| `src/main/java/org/polyfrost/polyio/PolyIO.java` | Constants (user agent, global store name "Polyfrost") and OS-specific local storage root (APPDATA/Roaming, ~/Library/Application Support, XDG_DATA_HOME, temp fallback). |
| `src/main/java/org/polyfrost/polyio/api/Downloader.java` | Download API: URL -> Path or Store, optional hash verification (HashProvider), progress callback, Future-based. |
| `src/main/java/org/polyfrost/polyio/api/Rewriter.java` | Links a cached object to a target path (symlink, then hardlink, then copy). |
| `src/main/java/org/polyfrost/polyio/api/Store.java` | Content store API: root, getObject(name), sub-stores, object schemas (DIRECT or hashed). |
| `src/main/java/org/polyfrost/polyio/download/DownloadImpl.java` | Future wrapper with source URL. |
| `src/main/java/org/polyfrost/polyio/download/DownloaderImpl.java` | CompletableFuture download into a store, validity check by hash, then link to target. |
| `src/main/java/org/polyfrost/polyio/download/Networking.java` | URLConnection with 15 s timeouts and browser-like headers. |
| `src/main/java/org/polyfrost/polyio/store/FastHashSchema.java` | Hashed object layout `ab/abcd/<sha256>`. |
| `src/main/java/org/polyfrost/polyio/store/FileStore.java` | Filesystem store implementation (creates dirs). |
| `src/main/java/org/polyfrost/polyio/util/Architecture.java` | CPU arch detection with aliases. |
| `src/main/java/org/polyfrost/polyio/util/HashingHelper.java` | SHA-512/256/1/MD5 helpers (string/bytes/file). |
| `src/main/java/org/polyfrost/polyio/util/OperatingSystem.java` | OS detection incl. musl/Android, native lib prefix/extension. |
| `src/main/java/org/polyfrost/polyio/util/ProcessorType.java` | 32/64-bit enum. |
| `src/test/java/org/polyfrost/polyio/tests/BestTest.java` | Downloads a wallpaper into an MD5-hashed store (manual test). |
| `src/test/java/org/polyfrost/polyio/tests/Helper.java` | Temp-dir stores for tests. |
| `src/test/java/org/polyfrost/polyio/tests/StoreTests.java` | Store creation/object write tests. |

PolyIO is irrelevant to drawing; the only reusable idea is "content-addressed download cache + link to target" (could back a skin/cape image cache).

---

## Part 2 - Deep notes per feature

### 2.1 The big architectural trick: Compose without Skia
- Compose Multiplatform normally draws through Skiko (Skia native). PolyCompose ships **no native Skia at all**. A Gradle ASM transform (`skiko-remap.gradle.kts`) rewrites the two entry points (`SkiaGraphicsContext`, `FontLoader`) inside JetBrains' `ui-desktop` jar to PolyCompose classes, and mixins replace the remaining Skiko-backed helpers (string breaking, image/SVG loading, delayed dispatcher).
- `PolyCompose.install()` registers `PolyGraphics` (paths, images, shaders) and `PolyText` (paragraphs, fonts) as the platform implementations.
- Every Compose draw call ends up as a `PolyRenderer` call (rect, rrect, path, text, image, clip, layer...). `PolyTessellator` turns those into **textured, colored triangles** in CPU arrays; a backend subclass submits them:
  - `BlazeRenderer` (1.21.8+ incl. 1.21.11 and 26.x) -> vanilla `GuiRenderState` elements, i.e. it rides Mojang's own GUI pipeline.
  - `GlRenderer` (1.8.9-1.21.5) -> raw GL with saved/restored state, HUD cached in a texture.
  - `BitmapRenderer` -> CPU raster for `Canvas(ImageBitmap)`.
- Text uses STB TrueType (LWJGL ships it) for Inter/custom fonts, and the game's own glyph quads (`Font.prepareText(...).visit`) for Minecraft-font text on 1.21.11.

### 2.2 Tessellator: how they get Skia-like quality from triangles
- **One texture for almost everything**: a 1024x1024 shared atlas page holds glyphs, small bitmaps, gradient ramps, and a 2x2 white texel. Solid shapes use `WHITE_UV` so rects, rounded rects, strokes, glyphs and icons all batch in one draw.
- **Analytic AA fringe**: polygons are offset by +-0.5 device px along averaged edge normals (miter scale capped at 4). Inner ring = full color, outer ring = same RGB with alpha 0; a quad strip between them gives a 1 px linear coverage ramp. Interior is fanned (convex) or ear-clipped (concave) with holes bridged. No MSAA needed.
- **Hairlines**: strokes thinner than 1 device px are drawn 1 px wide with alpha multiplied by the real width (`alphaMul = swPx`), which looks right instead of disappearing or getting too fat.
- **Corner tessellation adapts to size**: `segments = clamp(ceil(sqrt(radiusPx) * 1.6), 2, 16)`; radius <= 0.5 px becomes a plain rect. Corner trig tables are cached per segment count; scratch arrays are pooled (no per-frame allocation).
- **Aligned-rect fast path**: a 4-point convex polygon whose corners land on whole device pixels (epsilon 1e-3) skips the AA ring entirely - crisp edges and half the vertices.
- **Shadows**: Gaussian blurred rounded-rect coverage mask computed once per (radiusPx, sigma) on the CPU (separable kernel, extent 3 sigma, sigma capped at 6 by down-scaling factor d), then drawn as a **9-slice** stretched over any size. Sigma uses Skia's `blur*0.57735+0.5`. Optional hole cut-out so the shadow doesn't darken under a translucent card.
- **Gradients**: linear -> a 256x1 ramp in the atlas sampled by projected UV; others -> a box raster (power-of-two side 16..512, LRU capped at 8 MB). Gradients therefore cost one texture lookup per vertex, still in the same batch.
- **Path mesh cache**: tessellated paths keyed by path snapshot + scale + AA flag (64 entries, max 16384 vertices); rounded-rect shapes cached too (32).
- **Culling**: anything fully outside the current clip (+2 px pad) is dropped before tessellation; text lines are culled by line bounds.
- **Clips** are done geometrically (cutting triangles against rect/rrect/polygon clips with fades), not with stencil, so they also batch.
- **Layers / alpha groups**: `saveLayerAlpha` records ops and then fades the recorded vertex colors (or hoists into a LayerOp offscreen when overlap requires true group opacity: `overlapping()` checks boxes to decide).
- **Pixel snapping helper** `snappedRect`: snap both edges to device pixels, but keep at least 1 px so thin bars never vanish.

### 2.3 Rendering pipeline into Minecraft 1.21.8 - 1.21.11 (BlazeRenderer)
1. A screen/HUD/overlay runs Compose for the frame (only if something is dirty, see 2.6).
2. `PolyCanvas(BlazeRenderer)` collects ops. `BlazeRenderer` is created with the GUI scale and applies a pose `scale(1/guiScale)` so **Compose works in physical pixels** while vanilla still thinks in GUI units. This is why their UI is sharp at any GUI scale and supports fractional positions.
3. Output is a list of "ops" `(GuiGraphics) -> Unit`: `MeshOp` (a custom `GuiElementRenderState` carrying pipeline, texture setup, pose, verts, colors, bounds, scissor), `BakedTextOp`/`LiveTextOp` (vanilla glyph quads), `ItemOp` (vanilla `GuiItemRenderState`), `LayerOp` (offscreen group), `OutlineOp` (MC text outline baked once to a texture), `LiveOp` (lambda re-run every frame).
4. Ops are **replayed** into `graphics.guiRenderState.submitGuiElement(...)` every frame. Vanilla's `GuiRenderer` then batches/uploads as usual.
5. `Runs` merges consecutive meshes with the same pipeline/texture/scissor into one `MeshRun`, even reaching back over up to 48 earlier groups as long as nothing in between overlaps the new mesh's bounds (overlap test on integer boxes). This is a safe reorder-for-batching.
6. `Mixin_GuiRenderStateStacking`: while PolyCompose replays, `findAppropriateNode` keeps adding non-overlapping elements into the current stratum and only calls `up()` on overlap or glass barriers, which stops vanilla from scattering elements into many nodes/draws.
7. `KeptMeshes`: when a mesh is drawn twice unchanged, the bytes vanilla's BufferBuilder just wrote are copied (via accessor to `vertexPointer`) into a persistent GPU buffer arena (256 KB arenas, free-list allocator, CPU mirror, dirty-range upload). Next frames, `executeDraw` is intercepted and draws from that arena - **zero re-upload for static HUD meshes**. Released after 10 frames/500 ms unused. Custom pipelines `polycompose_gui_kept(_premultiplied)` and text variants are built from vanilla's GUI snippets.
8. `GlyphAtlas`/`BitmapTextures`: atlas pages -> `DynamicTexture`, only dirty row strips uploaded; textures released after 600 idle frames. Before 1.21.11 filtering was per texture, so nearest-sampled draws get their own copy of a page.

### 2.4 Offscreen targets
- `OffscreenTarget(depth)` wraps `TextureTarget` (RGBA8 + optional D32) and recreates only on size change; `clear()` uses the command encoder's `clearColorTexture`.
- `PolyOffscreen` (public) can render at three points: normal, `renderBeforeUi` (from `GameRenderer.render` HEAD, before GUI extraction), `renderBeforePresent`; and `readback()` to a bitmap.
- `OffscreenGuiRenderers`: a pool of extra `GuiRenderState + GuiRenderer` pairs to render vanilla GUI content (text outlines, items) into offscreen targets; max 3 renders per slot per frame on <26.2 (spread over 8 slots), idle slots closed after 60 frames, one kept warm. With VulkanMod targets are top-down (V flipped).
- `LayerOp` uses an offscreen target for true group opacity/effects, pooled (4).

### 2.5 Minecraft content widgets
- **Items (1.21.11)**: icons are not rendered by PolyCompose any more; `BlazeRenderer.guiItem` emits a vanilla `GuiItemRenderState`, so vanilla's GUI item atlas, glint and animation work. Extras via mixins: alpha/tint on the atlas blit, warped (perspective) vertices, polygon clipping ("cut"), and **extra atlases per slot size** so items drawn 2x-4x are rendered at that resolution (sharp), created only after the size was wanted for a few ticks. `maxScale` reserves the largest size up front for bounce/hover animations. Decorations (count/durability) are re-implemented vanilla-exact and drawn in the same batch; a tick hook only repaints when the decoration key (count/damage) changes.
- **Player faces**: prefer the skin texture already known to the client (player list), else session-server profile -> skin URL download (4 parallel, 8 s timeout, 6 tries, 15 s -> 10 min backoff). Face and hat extracted at up to 8x skin scale, baked into one bitmap (FACE, FLAT hat-over-face, LAYERED hat at 9/8). Hat detected as present only if it has any non-transparent pixel; legacy 64x32 skins treat an opaque hat region as no hat. LRU 256.
- **Entity/player previews**: `extractEntity` -> `LivingEntityRenderState`, then override `bodyRot`, `yRot`, `xRot`, `lightCoords = full bright`, normalize `scale`, optional name tag; fit model in box (2.1 x 1.1 units); anchor height smoothed when the entity crouches; submitted with a fixed CameraRenderState into an offscreen target via `entityRenderDispatcher.submit` + feature dispatcher, lighting `ENTITY_IN_UI`. Wrapped in `McContent`, which fades in 150 ms, renders still pictures only when inputs change, and frees the target 1 s after it stops being drawn.
- **Sprites**: GUI sprites read their `.mcmeta` `gui.scaling` (stretch / tile / nine_slice with border and stretch_inner) and are drawn the vanilla way; atlas sprites and mob effect icons; animated textures use frame 0.

### 2.6 Screens
- `ComposeScreen` default `RenderMode.ON_DEMAND`: records only when Compose reports invalidation, metrics changed, pointer moved into something, or first frame; otherwise **replays the last recording**. `Recording` additionally coalesces: if the op list is identical for 1 frame (screens) / 15 frames (HUD) it merges all meshes into fewer big ones (`coalesce`).
- Scene "poisoning": an exception discards the scene and rebuilds it next frame; 3 failures without a good frame closes the screen with a message. All mod callbacks run inside `HostCallbacks.call` (5 strikes/min -> disabled).
- Density: physical pixels; `sceneDensity()` = display content scale / pixel ratio, cached and re-checked every 500 ms.
- Pointer move events only sent when the position changed; Exit sent when leaving the scene area; `PolyGlassLight` follows the cursor.
- Menu FPS: vanilla caps menus to 60 fps; with a ComposeScreen and no world it raises the cap to monitor refresh + 60 so animations are smooth.
- Esc/B handled through `BackStack` (popups close first). `preventReplacement` blocks screen switches (unsaved changes).
- Focus ring drawn by the host (halo + ring with gap and radius growing with outset).

### 2.7 HUD layers
- `HudLayer(id, options){ content }` - the mod calls `layer.draw(graphics)` from its own HUD callback; layers keep their place between vanilla HUD elements.
- All layers with the same options share **one Compose scene** (one recomposer, one layout pass). `GuiDrawMarker` checks whether vanilla drew anything between two consecutive layer draws by comparing the identity of GuiRenderState's current node and bounds fields; if not, the layers form a "run" painted in one go.
- A layer that throws is exiled to an isolated scene (probation, re-admitted one per second); `isolated = true` for layers that change every frame so they don't wake others.
- `BlazeHud` keeps two recordings: **stable** (coalesced after 15 idle frames) and **volatile** (never coalesced). Content is only re-recorded when marked dirty or GUI scale changed.
- `TickState`: read game values once per client tick and write Compose state only if changed -> a HUD whose values didn't change does no work at all.
- `InlinePolyCanvas.draw(graphics){}` lets non-Compose code draw with the same renderer.
- Overlays (`OverlayRenderer`) draw above everything incl. screens, via a mixin right before `applyCursor`; `prepare()` returns "changed" so idle overlays replay.

### 2.8 Hooks (what they inject, 1.21.11 view)
- Frame: `GameRenderer.render` HEAD (before-UI offscreen rendering), `Minecraft.renderFrame` around present (frame start/end), `Minecraft.tick` TAIL, resource reload RETURN, `Window.refreshFramebufferSize` TAIL.
- GUI: `GuiRenderState.findAppropriateNode` (stacking), `blurBeforeThisStratum` (merge blur), `GuiRenderer.addElementToMesh/executeDraw/render/prepare` (kept meshes), `GuiRenderer.enableScissor` (redirect), item atlas passes, `BlitRenderState.pipeline/buildVertices`, `GuiItemRenderState` ctor capture.
- Blur: `GameRenderer.processBlurEffect` wrap.
- Input: `KeyboardHandler.keyPress/charTyped`, `MouseHandler.onButton/onScroll` (HEAD, cancellable, priority 900).
- Misc: `setScreen` guard, `sendCommand` for `/polycompose`, `Options.load` for keybind, `LivingEntityRenderer.shouldShowName`, `FramerateLimitTracker.getFramerateLimit`.
- Mixin plugin builds the list per version and **reports optional injections that silently failed** by inspecting the transformed class - a great debugging aid when other mods (ImmediatelyFast, Gnetum) touch the same code.

### 2.9 Input handling
- A single `GameKeyRouter` sits at the very start of GLFW key/mouse/scroll callbacks and asks ordered `GameInputLayer`s (above HUD 100, HUD 0, below -100) whether to consume. HUD layers can take input when a "HUD input screen" is open (HudInput routes by draw order and hit gates so clicks go to whatever is visibly on top).
- Scroll: two injectors at different mixin orders so it can run before or after other mods' scroll handlers; raw scroll deltas recorded; per-OS wheel scaling and "precise wheel" detection (fractional 120ths).
- Keys: GLFW table to Compose keys, modifier tap detection, held-key tracking (`RawKeys`), focus loss releases held input.
- Controllers: complete spatial navigation implementation over Compose semantics (described in docs/controllers.md).

### 2.10 Text and fonts
- UI font: bundled **Inter** (Regular/Medium/SemiBold/Bold) rasterized with STB TrueType; sizes bucketed to quarter pixels, 4 horizontal subpixel phases, **mask gamma/contrast tables** chosen by the text color's luminance (8 buckets; Skia's algorithm, different on macOS) so light-on-dark and dark-on-light text both look equally weighted.
- During size animations, the atlas detects monotonic bucket changes (>= 4 steps within 300 ms) and snaps to whole-pixel buckets for 400 ms to avoid rasterizing a new glyph set every frame.
- Synthetic bold for weights >= 600 between 9 and 36 px; synthetic italic slant.
- Minecraft text: own reader of the active font providers (bitmap, unihex, legacy_unicode, references, uniform/JP options), with vanilla-identical bold offset, shadow offset and `§k` obfuscation; on 1.21.11 vanilla glyph quads are reused directly. Outlined MC text is baked once into an offscreen texture (`McOutlines`, 32-64 entries) and reused.
- `TextWidths`/measured line widths reused on 1.21.11 when only color changes.
- Emoji: color emoji font support and custom emoji atlases.

### 2.11 Blur
- `UiBlur`: request from the GUI extraction (screens ask with `blurAlpha()`); target at **1/4 resolution** (`(w+3)/4`), passes: 4-tap box down-sample -> horizontal 7-weight Gaussian -> vertical. Gaussian uses bilinear tap merging (4 fetches per side cover ~11 texels). Result is composited back as a textured quad with alpha.
- Reuse: if paused and the last blur is < 1 s old, it is reused. Targets disposed after 120 idle frames.
- Coexists with vanilla's background blur: if another element already scheduled the vanilla blur this frame, PolyCompose shares it (`mergeForeignBlur`) rather than blurring twice.
- `BlazeBackdrop`/glass: copies the region under a panel, blurs (poly_blur with clamped UVs so edges don't bleed), composites with rounded-rect SDF, tint, rim light, optional liquid refraction.

### 2.12 Warm-up (startup hitch removal)
- Class warm-up on a daemon MIN_PRIORITY thread after 1-5 s: lists classes in the Compose/coroutines/own jars and `Class.forName(name, false, loader)` (no static init) in priority order; caps 2500/4000/unlimited by machine profile; yields regularly.
- Glyph warm-up after resource reload on a background task: ASCII ' '..'~' at 12-24 px x 4 subpixel phases.
- GPU warm-up on the render thread: precompile each custom pipeline and post pass, **one step every 2 frames** so no single frame stalls; logs longest step.
- Profile chosen from cores (<=2 LOW, <=4 MEDIUM) and max heap (1280/2560 MiB).

### 2.13 Profiler
- F9 overlay + `/polycompose profiler on|off|capture [s]|stop|export|spikes on|off [ms]|reset`.
- Per "host" (each screen, HUD scene, overlay) phases Compose/Layout/Record/Upload/Gpu with self-time; counters drawOps, batches, vertices, texture uploads/bytes, layer records, recompositions (Compose `CompositionTracer`).
- GPU timing via timer queries per effect category (copy/blur/composite/layer).
- Spike capture: a frame > 8 ms host time or > 2x median frame time saves 60 frames before / 30 after with a named culprit.
- Export as **Chrome trace JSON** (open in chrome://tracing / Perfetto) + text/JSON summary.
- **Redraw highlighter**: flashes rectangles that were re-recorded this frame, colored by how often they repeat (cool/warm/hot) - a "paint flashing" tool.

### 2.14 Docs folder
Six markdown pages (see 1.4) documenting screens, HUD layers, content widgets, hooks and controllers. Notable stated rules: hooks are guarded and auto-disabled after 5 failures/min; draw HUD layers from your own HUD callback; read game state via Compose state/remember so idle HUDs cost nothing; `maxScale` for animated item icons; `ImageLoader.clear(owner)` only clears your own entries.

### 2.15 Multi-version support
- Stonecutter 0.9.8, one codebase, 10 targets (1.8.9 Ornithe/Feather, 1.21.1, .4, .5, .8, .10, .11, 26.1, 26.2, 26.3). Comment-based conditionals `//? if >= 1.21.8 {` everywhere, plus string replacements (`GuiGraphics` -> `GuiGraphicsExtractor`, `submitGuiElement` -> `addGuiElement` on 26.1+).
- Version tiers: raw GL host (<1.21.8) vs Blaze GUI-render-state host (>=1.21.8); 1.21.10 changed `buildVertices` (no z); 1.21.11 changed TextureSetup/samplers/text prepare API; 26.1 renames (GuiGraphicsExtractor, `extractRenderState`); 26.2 feature dispatcher, GpuQueryPool; 26.3 "renderpearl" package and SDL windowing.
- `core` is MC-independent (testable with JUnit; 17 test files, tessellator test alone 1283 lines).

### 2.16 Performance tricks (summary list)
1. Record once, replay ops while nothing changed; coalesce after N idle frames.
2. Persistent GPU vertex arenas for unchanged meshes (no per-frame upload).
3. Reorder-safe batching across non-overlapping groups (window 48) + stacking mixin to keep elements in one stratum.
4. Single shared atlas with a white texel so solids/text/icons batch together.
5. Dirty-row texture uploads.
6. Shadow masks precomputed + 9-slice; gradient ramps as textures.
7. Path/rrect mesh caches, scratch-array pools, state object pool (32).
8. Cull before tessellation (clip + 2 px pad).
9. Tick-sampled state with change detection; dormant when inactive.
10. Pointer glow quantized to 32 px cells.
11. Blur at quarter res, reused while paused, disposed when idle.
12. Item icons via vanilla atlas; extra sizes only after a settle delay.
13. Offscreen previews: still mode, heartbeat, release after 1 s off-screen.
14. Warm-up of classes, glyphs and pipelines spread across frames.
15. Text width caches; MC outline text baked once.
16. Failing callbacks auto-disabled; failing HUD layers exiled.
17. Menu FPS uncap only when a Compose screen is open; `requestFramerate` for others.

### 2.17 Notable constants
Atlas 1024, max 4 pages, 4 subpixel phases, WHITE_UV = 2/1024; corner segments sqrt(r)*1.6 in [2,16]; miter offset cap 4; cull pad 2 px; path cache 64 / 16384 verts; rrect cache 32; shadow sigma cap 6; box raster 16-512 px, 8 MB; ARENA 256 KB; kept-mesh release 10 frames / 0.5 s; runs window 48; HUD coalesce 15 frames, screen 1; glyph/bitmap texture release 600 frames; offscreen GUI renderer idle 60 frames; UI blur 1/4 res, reuse 1 s, dispose 120 frames; McContent max 1024 px, fade 150 ms, idle 250 ms, release 1 s; faces LRU 256, timeout 8 s; spike threshold 8 ms or 2x median; history 3600 frames; HostCallbacks 5 failures/60 s; menu FPS = refresh + 60; scroll Windows bounds/20 x 3 lines.

---

## Part 3 - Ideas for TurtMod (ranked, ideas only)

Context: Fabric 1.21.11, own GUI drawn with `DrawContext` fills/text, per-module preview boxes, HUD editor. Ordered by value/effort for drawing quality and performance.

1. **Draw the GUI at physical-pixel resolution.** Push a matrix that scales by `1/guiScale` for the whole TurtMod screen and do all layout in real pixels (multiply your design units by a TurtMod UI scale you choose). Text, 1 px borders and rounded corners stop snapping to the GUI-scale grid, and the panel looks identical at GUI scale 2, 3 or Auto. Fixes the "blurry/jagged at scale X" class of complaints at the root.

2. **Anti-aliased rounded rects with a half-pixel alpha fringe.** Replace stair-stepped `fill` corners with a small custom mesh: interior fan at full color, plus a 1 px ring whose outer vertices have alpha 0 (offset +-0.5 px along the edge normal). Choose corner segment count from the radius in pixels (about sqrt(r)*1.6, 2..16). Same trick for circles, toggle knobs and the color-picker wheel. Biggest visual upgrade per line of code.

3. **Fast path for pixel-aligned rects.** When a rect's corners land on whole pixels, draw a plain fill with no fringe. Keeps panels/dividers razor sharp and halves vertices for the most common shape.

4. **Hairline rule.** For borders thinner than one physical pixel, draw exactly one pixel and multiply alpha by the requested width instead of rounding to 0 or 1 px. Thin separators and outlines stay visible and look lighter, like in browsers.

5. **Pre-baked soft shadows as a 9-slice.** Compute a Gaussian-blurred rounded-rect mask once per (radius, blur) into a small texture and stretch it as 9 slices under cards, toasts and the module grid. Real soft shadows at the cost of 9 quads, no per-frame blur.

6. **Record-and-replay HUD.** For each HUD element, cache the list of draw commands it produced (positions, colors, strings) together with a "key" of the inputs it read (FPS value, CPS, armor durability, item stacks...). If the key is unchanged next frame, replay the cached list without recomputing text widths, formatting strings or layout. Re-run only on key change. This is the core reason their many-HUD setups are cheap.

7. **Tick-sampled HUD state.** Read slow values (armor, potion timers, coords text, ping) once per client tick into small state objects and mark the element dirty only when the value changed; frame-rate-sensitive ones (CPS, FPS graph) opt into per-frame sampling. Pairs with idea 6.

8. **Batch-friendly draw order.** Within a screen, group draws by kind (all fills, then all textures with the same texture, then all text) as long as later items don't overlap earlier ones; on 1.21.11 GuiRenderState already batches by pipeline/texture, so avoid interleaving fill/text/fill/text in overlapping areas and avoid unnecessary `nextStratum`/z-pushes. Check with a draw-call counter (idea 17).

9. **Sharp large item icons.** TurtMod's kit previews and HUD items drawn at 2x-4x come out blocky because 1.21.11 renders GUI items into an atlas at 16*guiScale px. Either draw large items through a matrix that renders the model at the target size (not scaling the blitted atlas cell), or render big icons into your own offscreen target sized to the final pixel size and cache it per stack until count/damage changes. Add a "max scale" hint for icons that animate (hover zoom) so they are rendered once at the largest size.

10. **Offscreen per-module preview boxes with lifecycle.** Render each module preview (fog, hit color, block outline, entity) into its own small render target before the UI pass, only when its settings changed (still mode) or at a throttled rate (live mode), fade it in over ~150 ms, and free the target ~1 s after the preview leaves the screen. Keeps the GUI fast with many previews open and avoids leaks (matches your earlier gallery texture-leak fix).

11. **Proper entity/player preview pipeline on 1.21.11.** Use the render-state path: extract the entity render state, override body/head rotation and light (full bright), normalize scale, fit to the box using fixed width/height units, smooth the anchor height when sneaking, and submit with a fixed camera state into the preview target with entity-in-UI lighting. Gives a stable, crisp skin/cape preview for the Skin and Cape changer without touching world rendering.

12. **Baked player heads with a layered hat.** Extract face+hat once from the skin texture at native resolution (HD skins too), composite hat over face into a single bitmap (and a "3D" variant with hat at 9/8 size), cache LRU by skin URL. Prefer the skin already in the player list before calling the session server, and back off on failure. Useful for nametag/tab/HUD-editor avatars and the skin-preset gallery.

13. **Quarter-resolution UI blur with reuse.** If you add a frosted background to TurtMod screens: down-sample to 1/4, run a separable Gaussian with bilinear-merged taps (4 fetches per side), composite with alpha. Reuse the blurred frame while the game is paused (world isn't moving) and drop the targets after ~2 s of not being used. Don't double-blur if vanilla's menu blur is already active.

14. **Text quality: per-color gamma + subpixel buckets (if you ever use a TTF UI font).** Rasterize at quarter-pixel size buckets and a few horizontal subpixel phases, apply a contrast/gamma table chosen from the text color's luminance, and snap animated font sizes to whole pixels while animating. If you stay with the MC font, at least reuse measured widths and cache "outlined text" as a baked texture instead of drawing 4-8 offset copies every frame.

15. **Gradient ramps as tiny textures.** Your per-module gradients can be a 256x1 texture lookup per vertex instead of many subdivided quads; supports multi-stop gradients and makes animated gradients (chroma) cost nothing extra. Chroma = scroll the UV.

16. **Startup and first-open warm-up.** Pre-load TurtMod GUI classes on a low-priority background thread (load without initializing, using the knot context class loader - your thread-classloader rule), pre-measure common strings, and precompile any custom pipelines one per frame after resource reload. Removes the hitch on first menu open.

17. **Built-in performance overlay + paint flashing.** A dev toggle that shows per-HUD-element time (record/replay), number of draws/vertices/texture uploads, and flashes rectangles of elements that re-recorded this frame (color by repeat count). Makes it obvious which module wastes frames, and fits your "perf must be invisible" goal because users never see it. Optional: spike capture (> 8 ms) and Chrome-trace export.

18. **Guarded module callbacks.** Wrap each module's render/HUD callback; if one throws repeatedly (e.g. 5 times in a minute), disable just that element for the session and log once, instead of spamming or breaking the whole HUD. Matches the "safeRender" hardening you did for the VulkanMod crash, but per element.

19. **Smooth menus: uncap the title-screen FPS only while your screen is open.** Vanilla limits menus to 60 fps; while the TurtMod GUI is open with no world loaded, raise the limit to monitor refresh (+ headroom) so animations and the HUD editor drag feel smooth, then restore it.

20. **HUD editor input routing and quantized hover effects.** Route mouse/scroll through one ordered "input layer" list at the start of the handlers (editor > HUD widgets > game), hit-test by what's visibly on top, and keep drag state across frames. For hover glows/highlights, quantize the cursor to a coarse grid (e.g. 32 px) for "what changed" decisions while reading the exact position at draw time, so hovering doesn't force full re-layouts.

Bonus (lower priority): nine-slice GUI sprites that honor `.mcmeta` gui scaling for resource-pack-friendly panels; a "group alpha" helper that fades a whole card (multiply recorded vertex alphas) instead of fading every child separately; a scroll handler with per-OS wheel scaling and smooth carry; a mixin-plugin check that logs when an optional injection silently didn't apply (helps diagnose conflicts with ImmediatelyFast/Sodium/VulkanMod).
