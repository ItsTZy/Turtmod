# Hitbox and block highlight mods: options and techniques

Researched 8 Dec 2026. I read the source of Custom Hitboxes (Walksy, MIT, main branch = 1.21.11 Yarn build 2.0.7) and Custom Block Highlight (Tektonikal, GPL-3 with the Minecraft linking exception, Stonecutter, active node 26.3, mod version 2.96). I also skimmed Blocky Outline (Apache-2.0) and checked the vanilla 1.21.11 `RenderPipelines` (`class_10799`) in the local loom sources jar. This report describes how they work in prose. It does not copy their code.

---

## 1. Custom Hitboxes (Walksy)

**Versions (Modrinth):** 1.21.x, 26.1.x, 26.2, 26.3. The GitHub `main` branch only has the 1.21.11 build. **Needs:** Fabric API and WalksyLib (for config, the colour picker, rainbow and teams). The codebase is small, about 770 lines.

### Options

| Group | Options |
|---|---|
| Global | Mod enabled; turn hitboxes on at game load (flips the vanilla F3+B debug entry); toggle keybind |
| Player extras | Only while gliding with an Elytra; show your own hitbox (third person) |
| Teams | Each registered player gets a team. With "Apply Team Style", a teamed player uses that team's whole style. Teams are shared by all WalksyLib mods |
| Per entity type | Each entity type has its own page with a full style. "Only Listed Entities" draws only the listed types. There is an "Other" fallback |
| Lines | On/off; width 0–10 (default 2.5); colour; **gradient** on/off plus a second colour (bottom to top) |
| Line highlights | **Damage** colour (while `hurtTime>0`), **Targeting** colour (crosshair entity), **In Range** colour (inside your entity interaction range). Priority: damage, then target, then range, then normal |
| Fill | On/off; colour; gradient plus a second colour; the same three highlights as lines |
| Rainbow | Any colour can be set to rainbow in WalksyLib's picker. The rainbow is not part of the renderer |
| Look vector | On/off; length (the setting exists, but the code uses a fixed 2.0, which is a bug); width; shaft colour; arrow head plus arrow colour |
| Eye height | A thin box at eye level (±0.01 tall), as an outline or a fill; colour; width |
| Vanish | Hide the hitbox within N blocks of the camera (0–30). Optional **fade** over the 3 blocks past that distance, done as a linear alpha ramp |
| Ender dragon | Draws each body part's box with the same style |

**Missing:** there is no through-walls mode, no corners-only mode and no animation. Hitboxes are always depth-tested.

### How it renders (1.21.11)
- **It does not use vanilla's hitbox renderer.** A `@Redirect` in `DebugRenderer.initRenderers` makes the `ENTITY_HITBOXES` debug-entry check return false, so vanilla never builds its hitbox renderer. The mod still reads that entry's on/off state as its own master switch, so F3+B keeps working.
- **Hook:** Fabric `WorldRenderEvents.AFTER_ENTITIES`. It loops over `world.getEntities()` and culls each box against a frustum. To get that frustum, a `WorldRenderer.render` mixin calls `setupFrustum` again with the same matrices and stores the result.
- **Positions:** it uses the lerped entity position to offset the bounding box, then subtracts the camera position (camera-relative coordinates, so it needs no matrix translate).
- **Lines:** `queue.submitCustom(matrices, RenderLayers.lines(), (entry, consumer) -> …)`, which goes through the 1.21.9+ ordered render command queue. Each edge gets two vertices with **per-vertex colour, a normal (the edge direction) and per-vertex `.lineWidth(w)`**. 1.21.11 lines carry width as a vertex attribute (vertex format `POSITION_COLOR_NORMAL_LINE_WIDTH`).
- **Gradient technique:** the 4 bottom edges use colour A, the 4 top edges use colour B, and the 4 vertical edges run from A to B. The GPU interpolates along each vertical edge. The gradient is static and spatial, with no animation.
- **Fill:** this is its own pipeline. It is built from `POSITION_COLOR_SNIPPET` with depth write and culling on, and wrapped in a `RenderLayer.of(name, RenderSetup.builder(pipeline).translucent().layeringTransform(VIEW_OFFSET_Z_LAYERING))`. An access widener opens `RenderLayer.of`. It draws 6 quads. The bottom face uses colour A, the top face colour B, and the side faces blend from A to B.
- **Arrow head:** four short lines from the tip, rotated with `Quaternionf.rotationTo(+X, dir)`. Head size is 10% of the length, clamped to 0.1–1.
- It has no Iris/Sodium-specific code. It uses vanilla line render layers, so it inherits whatever Iris does with lines.

---

## 2. Custom Block Highlight (Outline / Overlay), by Tektonikal

**Versions:** 1.8.9 (Ornithe), 1.19.4, 1.20.x, 1.21–1.21.8, 1.21.10–1.21.11, 26.1.x, 26.2, 26.3. One Stonecutter codebase covers them all. About 625k downloads. **Needs:** Fabric API and YACL (the config screen). ModMenu and Iris are optional.

### Options

| Group | Options |
|---|---|
| Master | Enable; also draw the vanilla outline; toggle keybind; simple mode (a reduced menu); presets (classic, fancy, sweat, trans, vanilla) plus copy/paste of the config through the clipboard |
| **3 line layers** (primary, secondary, tertiary) | Each layer has: on/off; colour (col1/col2 **gradient**, alpha, **rainbow** with speed/delay/saturation/brightness); width (0.5–15); **depth mode**; **blend mode**; expand by blocks (−2 to +1) and by percent (0–200%); face mode; shape style; **cut from centre** (0–0.99); **cut from corner**; **inner/outer thickness multipliers** (0–2); screen-space outline |
| Depth modes | `NORMAL` (normal depth test), `ALWAYS_PASS` (**through walls**), `HIDDEN_ONLY` (draw **only the parts hidden behind blocks**) |
| Blend modes | Normal, Additive, Multiply, Screen, Invert. 26.2+ adds Subtract, Lighten and Darken |
| Face mode | `ALL`, `AIR_EXPOSED` (skip faces touching another block), `CONCEALED`, `LOOKAT` (only the face you are looking at) |
| Shape style | Classic full box, collision shape, **model shape** (the outline follows the block model's geometry) |
| Fill / overlay | On/off; colour/gradient/rainbow; face mode; shape; expand; depth mode; blend mode; screen-space fill |
| Screen outline | A 2D outline around the block's projection. Sides: exact (convex hull), triangle, square, circle (32 sides). Fit: surrounding or inside. Rotation; keep on screen |
| Animation | Eased movement between blocks (speed setting); fade in and fade out; scale in and out; animate line thickness; animate line cuts; animate thickness multipliers; **rotations** (the box "rolls" toward the face you target); snap when faded out; unified quads/edges, which morph the old shape's edges into the new shape's |
| Targets | Connected blocks (chests, beds and doors merge with their other half); allow entities (entity hitbox outline); allow liquids (source blocks only, optionally); highlight barriers; only when holding the right tool; show with F1 hidden; show when interaction isn't possible |
| PvP | **Crystal helper:** a red line/fill when the targeted block is blocked for an end crystal (optionally only while holding a crystal) |
| Other | Restyle other outlines (26.2+ restyles every `ShapeOutline` submit, for example other mods' outlines); keep updating while the window is unfocused; live GUI preview of the outline (a picture-in-picture element) |

### How it renders
- **Turning off vanilla:** Fabric `BEFORE_BLOCK_OUTLINE` returns false unless "draw vanilla outline" is on. It needs no mixin.
- **1.21.5 – 26.1 (this includes 1.21.11), its own render pass:**
  - It hooks `END_MAIN` (in 1.21.11 Fabric this is `WorldRenderEvents.END_MAIN`).
  - It fills its own `BufferBuilder`s: `LINES` mode with `POSITION_COLOR_NORMAL_LINE_WIDTH` on 1.21.11+ (`POSITION_COLOR_NORMAL` before that), and `QUADS` with `POSITION_COLOR` for fills.
  - At the end it copies all the meshes into one `MappableRingBuffer`. It then opens **one** `RenderPass` on the main target's colour and depth textures, and draws each mesh with its own pipeline, the sequential index buffer and a `DynamicTransforms` uniform.
  - Before 1.21.11 that uniform also carried **LineWidth**, so every width needed its own draw. On 1.21.11+ the width is per-vertex.
- **26.2+:** it moved to the new feature renderer system, with `COLLECT_SUBMITS` and a `FeatureRendererRegistry` renderer. It submits into the `SHAPE_OUTLINES` phase, `AFTER_TERRAIN` for translucent targets, or `TRANSLUCENT_CUSTOM_GEOMETRY` when an Iris shader pack is on. Each depth/blend combination gets its own `RenderType`.
- **Pipelines:** it registers its own pipelines with `RenderPipelines.register(...)`. Line pipelines use `RenderPipelines.LINES_SNIPPET` and fill pipelines use `DEBUG_FILLED_SNIPPET`. On top of that it adds the depth function, depth write, cull, blend and depth bias. That makes 3 depth modes × 8 blend modes × lines/fill, created up front. It does **not** use the vanilla quad pipeline for fill ("so we don't break other stuff with iris").
- **Fill without z-fighting:** for faces drawn with a normal depth test it uses culled pipelines with a **depth bias**: front faces `+bias` and back faces `−bias`. On 1.21.4 and older this is `polygonOffset`. Through-walls fill turns culling off.
- **Gradient:** each of the 8 box corners gets colour `lerp(c1, c2, distance(minCorner, corner) / diagonal)`, which makes a diagonal 3D gradient. Rainbow is an HSB hue computed from time, and col2 is offset by `delay` ms.
- **Cuts and taper (this is how "corners only" works):**
  - Each edge from v1 to v2 is first shortened at both ends by `cutFromCorner/2`.
  - If `cutFromCenter > 0`, the middle part is removed and two segments remain, one growing from each corner. That gives corner brackets. The colour at the cut point is interpolated so the gradient stays continuous.
  - Each segment's two vertices get **different line widths** (`width*outerMult` at the corner and `width*innerMult` at the cut). Lines therefore taper, for example thick at the corners and thin toward the middle. This only works because line width is per-vertex on 1.21.11+.
- **Translucency:** when depth sorting matters it queues line segments and sorts them by camera distance before drawing.
- **Screen outline:** a `GameRenderer` mixin captures the projection matrix. The mod projects the shape's corners to screen space, builds a convex hull (or a fitted polygon with N sides), and draws it as lines.
- **Iris:**
  - `IrisApi.assignPipeline(pipeline, IrisProgram.LINES | BASIC)` for every custom pipeline, when Iris API minor revision is 3 or higher.
  - It skips drawing during `isRenderingShadowPass()`.
  - It changes the submit phase when a shader pack is in use.
- **26.3 gotchas:**
  - 26.2+ uses **reverse-Z**, so `HIDDEN_ONLY`/`NORMAL` swap their compare ops (`LESS` and `GREATER_OR_EQUAL` become `GREATER` and `LESS_OR_EQUAL`).
  - In 26.3, OIT (order-independent transparency) changes the depth buffer. A mixin at `LevelRenderer.executeOit` HEAD copies the opaque depth into its own target and depth-tests against that copy.

### Similar mods (short)
- **Blocky Outline** (EliteClockman, Apache-2.0, 1.21.7–26.3):
  - **Options:** outline HSV colour/opacity/width (0.5–10); rainbow plus speed; **smooth transition** (lerp between blocks, `1-exp(-k·dt)`, and it snaps if the jump is more than 5 blocks); fill with its own colour, rainbow and opacity.
  - **Technique:** this is the simplest useful pattern. Inside `BEFORE_BLOCK_OUTLINE` it calls `submitNodeCollector().submitShapeOutline(pose, shape, RenderTypes.lines(), argb, width, false)` and `submitCustomGeometry(..., RenderTypes.debugFilledBox(), ...)`, then returns false. It has no custom pipelines and no through-walls mode.
- **Block Outline Customizer** (An0mz, Fabric and NeoForge, 1.20.1–26.1):
  - **Options:** RGB colour, RGB cycle mode plus speed, opacity, width 1–10.
  - Its settings GUI opens with the `O` key.

---

## 3. Through walls and corners-only on 1.21.5+

**Vanilla 1.21.11 has no no-depth line pipeline**, which I checked in `class_10799`:
- The lines pipelines are `pipeline/lines` (`field_56833`), `pipeline/lines_translucent` (`field_64567`, with depth write off) and `pipeline/secondary_block_outline` (`field_56834`, the high-contrast outline). All three are depth-tested.
- `NO_DEPTH_TEST` appears only in GUI, text and outline-blit snippets.

**So mods build their own pipeline:**
- **Lines:** `RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)`, then `.withLocation(id)`, `.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)` and `.withDepthWrite(false)`. The blend (`TRANSLUCENT`) and `withCull(false)` come from the snippet.
- **Fill:** the same steps from `DEBUG_FILLED_SNIPPET` (position_color, QUADS), with cull off.
- **Register** with `RenderPipelines.register(builder.build())`. Before 26.2 a `RenderPipeline` can be passed to `RenderPass.setPipeline` directly. 26.3 needs `RenderSystem.getCompiledPipeline`.
- **"Hidden parts only":** `DepthTestFunction.GREATER_DEPTH_TEST`.
- **Normal mode:** `LEQUAL_DEPTH_TEST`.
- In **26.1+** the API is `DepthStencilState(CompareOp, write, biasScale, biasConst)` instead of `withDepthTestFunction`.

**Getting it on screen (two routes):**
1. **Own render pass (CBH, 1.21.5–26.1):**
   - Build the meshes with a `BufferBuilder`, upload them to a `MappableRingBuffer`/`GpuBuffer`, then call `createRenderPass(colorView, depthView)`.
   - For each draw: `setPipeline`, then `bindDefaultUniforms`, then `setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(...))`, then `drawIndexed`, using `RenderSystem.getSequentialBuffer(mode)` for indices.
   - Draw at `END_MAIN` so it lands after translucent geometry.
2. **Render layer route (Custom Hitboxes):**
   - Wrap the pipeline in `RenderLayer.of(name, RenderSetup.builder(pipeline)…build())` (needs an access widener) and `submitCustom` it on the command queue.
   - This is easier and fits 1.21.9+ batching, but you control draw order less.

**Corners only:** neither mod uses a special primitive. You emit **shorter line segments**: for each of the 12 edges, draw `[corner, corner + t·edge]` from both ends. CBH's "cut from centre" is exactly that. Gradients stay continuous if you interpolate the colour at the cut point.

**Line width gotchas:**
- Vanilla `rendertype_lines` already expands each line into a screen-space quad in the vertex shader, so `glLineWidth` is meaningless.
- **1.21.5–1.21.10:** width is a single `LineWidth` value in `DynamicTransforms`, one per draw. Batch by width.
- **1.21.11+:** width is a **per-vertex attribute** (`POSITION_COLOR_NORMAL_LINE_WIDTH`, `VertexConsumer.lineWidth(w)`, intermediary `method_75298`). You must write it on every vertex, or lines come out 0 or garbage. It also allows tapered lines.
- Every line vertex needs the **normal set to the edge direction**. The shader uses it to expand the line. A zero normal makes the line disappear.

**Sodium and Iris:**
- Sodium does not touch these pipelines, so they are fine with it.
- **Iris:**
  - Custom pipelines are either unknown to the shader pack or drawn with the wrong program. Call `IrisApi.assignPipeline(p, IrisProgram.LINES)` (or `BASIC` for fill), which needs Iris API minor revision 3 or higher. Wrap the call so the mod still runs without Iris.
  - Skip drawing during `IrisApi.isRenderingShadowPass()`.
  - With a shader pack, no-depth lines may be hidden by the pack's own deferred passes. Draw late (END_MAIN), or accept that it is a limitation.
- **VulkanMod:** custom pipelines and raw `RenderPass` use are a known source of trouble. Treat this as untested.
- **26.2+ reverse-Z:** flip `GREATER` and `LESS` in the depth compare.
- **26.3 OIT:** depth-test against a copy of the opaque depth.

---

## 4. Ideas TurtMod could adopt
1. **A through-walls option** for the block outline and for target hitboxes. Use one custom `LINES_SNIPPET` + `NO_DEPTH_TEST` pipeline wrapped in a RenderLayer (Custom Hitboxes style), and assign it to Iris.
2. **A "hidden parts only" mode** (`GREATER_DEPTH_TEST`): a ghost outline that shows only where a block or entity is behind something. It is cheap and looks distinctive.
3. **Corners only** for the block outline and hitboxes, as one "corner length" slider (0 = full edges) made by emitting shortened segments.
4. **Tapered lines** (thicker at the corners) through per-vertex `lineWidth`. This is unique to 1.21.11+ and costs nothing.
5. **Hitbox highlight states** with a clear priority: hurt, then crosshair target, then in reach, then normal. Add a **vanish-near-camera with fade** option.
6. **Face modes** for the outline and fill: all, air-exposed, only the face you are looking at.
7. **Connected blocks** (chest, bed and door halves outlined as one shape) and a **model-shape** outline.
8. **Smooth movement between blocks** using an exponential ease (`1-exp(-speed·dt)`) that snaps on big jumps, plus fade in and out. Keep this subtle, because the user dislikes gimmicks.
9. **Fill depth bias** (front +, back −, with cull) instead of an "expand by 0.002" hack, so there is no z-fighting.
10. **Blend modes** (additive or invert) for the outline, so it stays visible on any block colour. Invert is a nicer "always visible" than black or white.
11. **Crystal helper** (a red outline when a crystal can't be placed on the targeted block), which fits the PvP audience.

## 5. Sources
- Custom Hitboxes: https://modrinth.com/mod/custom-hitboxes, source at https://github.com/Walksy/Custom-Hitboxes
- HitboxChanger (a fork of Custom Hitboxes that adds a front/back split colour and an interaction-range highlight): https://modrinth.com/project/T96tmx2W
- Custom Block Highlight: https://modrinth.com/mod/custom-block-highlight, source at https://github.com/Tektonikal/CustomBlockHighlight, https://www.curseforge.com/minecraft/mc-mods/custom-block-highlight
- Blocky Outline: https://modrinth.com/mod/blocky-outline, source at https://github.com/EliteClockman-ctrl/blocky-outline
- Block Outline Customizer: https://modrinth.com/mod/block-outline-customizer, source at https://github.com/An0mz/BlockOutlineCustomizer
- Vanilla 1.21.11 `RenderPipelines` (`class_10799`): the local loom intermediary sources jar under `.gradle/loom-cache/minecraftMaven/...1.21.11...-sources.jar`
