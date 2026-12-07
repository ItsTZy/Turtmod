# Punchy Guys Studios: UI research (for TurtMod)

Researched 6 Dec 2026 using the Modrinth API (v2/v3), the Jacaranda gallery and README images at full resolution, the Jacaranda 1.0.7 and 1.0.8 changelogs, and frames from the Punchy! Studio gallery videos. Colour values are pixel samples from the 2000x1121 Jacaranda editor screenshot. They are close but not exact, because the image is a lossy webp.

## 0. Licence and source (read this first)

- **None of the 8 projects publishes its source.** No `source_url` is set on any of them. The only GitHub links point to a wiki (`punchy-mod/punchy-wiki`, `punchy-guys/punchy-wiki`).
- **Every project is All Rights Reserved.**
- **Jacaranda's jar has a long ARR licence notice** (`assets/jacaranda/.notice`, (c) 2026 Tixul and Godku). It forbids decompiling, reverse engineering and analysing the code. I opened the jar only to look at its file list. When I found the notice, I stopped, deleted the downloaded jar and the extracted files, and did not inspect any classes. **Nothing was cloned into `punchy-src/`**, because there is no public repository; that folder is empty.
- **So everything below comes from public material only:** screenshots, videos, descriptions and changelogs. Treat it as ideas only. Do not copy their assets, their fonts, or the "Jacaranda" or "Punchy" names.
- One thing is visible in any screenshot: the Jacaranda editor uses its own **pixel bitmap fonts**, a heavy display font for titles and a lighter, rounded pixel font for body text. Neither is the vanilla font. In Minecraft you get this with a resource `font/*.json` that has a `bitmap` provider, then draw with `Text.literal(..).setStyle(Style.EMPTY.withFont(id))`. That is standard vanilla font-provider usage, not something taken from their code.

## 1. The organization's mods

Download counts are from Modrinth on 6 Dec 2026.

| Mod (slug) | What it does | MC versions | Loaders | Downloads | Licence | Source |
|---|---|---|---|---|---|---|
| **Punchy!** (`punchy-fpa`) | First-person animations: visible hands with held items, lantern physics, combo swings, inspect animations. The studio's flagship. Site: punchymod.com. Ko-fi: modinpunchy | 1.20.1, 1.21.1, 1.21.5, 1.21.11, 26.1–26.3, 26.4-snap | Fabric, Forge, NeoForge | **7,655,567** (4,032 followers) | ARR | none |
| **Punchy! Moves** (`punchymoves`) | Third-person animations and a dynamic third-person camera (digging, elytra, dancing to music). Brother mod of Punchy! | 1.20.1, 1.21.1, 1.21.11, 26.2, 26.3 | F/Fo/NeoF | 375,820 | ARR | none (wiki.punchymod.com) |
| **Punchy! x Tiny Takeover** (`tiny-takeover-x-punchy`) | Hold baby mobs in first person with animations; whistle to call a baby wolf | 1.20.1 to 26.3 | F/Fo/NeoF | 362,743 | ARR | wiki only |
| **Enchanted Fishing Line** (`enchanted-fishing-line`) | A physics-simulated fishing line that bends and collides with blocks. Client-side only | 1.20.1, 1.21.1, 1.21.11, 26.x | F/Fo/NeoF | 270,048 | ARR | none |
| **Better Fishing** (`better-fishing-system`) | "Immersive and enjoyable fishing experience" | 1.20.1, 1.21.1, 26.2, 26.3 | F/Fo/NeoF | 72,873 | ARR | none |
| **Jacaranda - Enchantment Outlines** (`jacaranda`) | Outlines, glow, auras, particles, light, swing trails, afterimages and arm outlines on enchanted items, armour and chosen items, with a full editor GUI. Made for use with Punchy!. Published 9 Nov 2026; latest 1.0.8 (3 Dec 2026). Requires Fabric API | 1.20.1, 1.21.1, **1.21.11**, 26.1.2, 26.2, 26.3 | F/Fo/NeoF | 62,827 (221 followers) | ARR (custom licence, authors Tixul and Godku) | none |
| **Punchy! Studio** (`punchystudio`) | In-game animation editor for Punchy! and Moves (press F6): dope sheet and timeline, 3D rig viewport, live camera preview, Bindings and rules, Model workspace (shape, UV, paint), and export to a resource pack | 1.20.1, 1.21.1, 1.21.5, 1.21.11, 26.2–26.4 | F/Fo/NeoF | 25,031 | ARR (modpacks allowed) | none |
| **Punchy! - Shuba Totem** (`punchy-shuba-totem`) | Resource pack that uses Punchy's model-parts system to bring back the dancing Shuba Duck totem with fall animations | 1.20.1 to 26.3 | resource pack | 24,161 | ARR | wiki only |

Credits on the Punchy! Studio page: "Punchy Guys Studios", "Godku", Jaredlll08's MultiLoader template, and Lunggolfs' social icon pack.

## 2. Jacaranda: gallery and description, image by image

The Modrinth gallery has 7 images, none with a caption or alt text. The README body is made of image banners plus an "Accessibility" `<details>` block that repeats the text. There is no trailer video. Their Modrinth pages use a recurring art direction:

- **README banners** (the "ABOUT" and "FEATURES" images):
  - Pure black background.
  - Large white pixel text with a dark drop shadow.
  - Headings are chunky italic pixel caps in a **purple vertical gradient**, from about #9c86f0 at the top to #6a45c8 at the bottom.
  - Headings have a dark 3D extrusion, and small purple diamond "brackets" either side: `‹ ABOUT ›`.
  - Item art is blown up to huge pixel size, with a **pale lavender 1-px outline** (#d8ccf5) around each sprite.
- **Logo banner:** "JACARANDA" set in huge blocky pixel caps.
  - Lavender-to-violet gradient fill with a white inner highlight on the top-left edges.
  - Thick near-black outline and a deep purple extruded drop.
  - Below it, "ENCHANTMENT OUTLINES" in white pixel caps with grey extrusion.

Gallery images:

1. **Featured thumbnail (350 px card):** five enchanted tools (pickaxe, shovel, axe, hoe, sword) in a row on near-black. Each has a thin white outline and a soft violet radial glow. This is effectively the "icon language" of the mod: outline plus bloom.
2. **Third person, night, cherry/jacaranda grove:**
   - The player wears diamond armour and holds a purple shield.
   - Each piece has a crisp **white inner outline** and a wide **lavender bloom** (a feathered glow of about 15–20 px).
   - The boots carry a separate gold rim.
   - Pale enchanting-table glyph particles drift around the player.
   - Shows per-piece colours.
3. **First person, night:** a netherite pick in hand with a thick white outline and violet bloom fading into the scene. Cyan glyph particles float in the world. The hotbar is a simplified flat style (grey square slots, the selected slot outlined in green).
4. **First person, dual wield:** the trident in the offhand has a white outline but **no glow**, while the mainhand mace has a pink-lilac bloom. This shows **per-item styles**. A purple ambient light tint falls on the nearby leaves (the "lighting" feature).
5. **First person:** a diamond pickaxe with a **pale purple light spilling onto the nearby flowers**. This is the dynamic coloured light (brightness, colour and range settings).
6. **Daytime, third person, cherry grove:** the same armour set. The outline and glow still read well in daylight because the white core and bloom are lightened, not darkened.
7. **The editor GUI (the key image).** The rest of this section describes it.

### The Jacaranda editor (image 7), in concrete detail

**Frame and window**
- The world is behind, heavily darkened: the outer area is about #1b1827, with no blur visible.
- One large **light-theme** window covers about 95% of the screen. Corners are **square** (0 px radius, pixel-perfect), with a thin dark outline.
- The window is not translucent. There is no glass or blur; the whole design is flat pixel-art "paper".

**Title bar** (white, #ffffff, about 28 GUI px tall)
- On the left, a 16x16 **logo tile**: a white flower on a violet square (#8a6fe0), followed by "JACARANDA" in the heavy pixel display font in near-black (#211930).
- On the right, a **tab segmented control**: `Items | Armor` (1.0.8 adds `Arms`).
  - The selected tab is lavender-filled (#ede4fe) with violet text.
  - The unselected tab is white with dark text.
  - All tabs share a dark 1-px border.
- A 2-px lavender divider (#dad4eb) sits under the bar.

**Three-column body**
1. **Left sidebar** (about 28% width, background #efebf6, a light lilac grey)
   - Section headings "WHAT GETS EFFECTS" and "YOUR ITEMS" in the bold pixel display font, uppercase, muted purple-grey (#655c78), each with a hairline divider under it.
   - **List rows** are about 2 lines tall:
     - A 16-px item icon (enchanted book, totem, torch, helmet).
     - A title line in violet if active, grey if not.
     - A dimmer subtitle line ("jacaranda default co…" truncated with an ellipsis, "Changed style", "Off").
     - A **pill-less two-cell toggle** on the right.
   - The **selected row** has a pale violet fill (#f6ebff) and a 1-px dark navy border (#4d4364). It is a "card selected" look, not a highlight bar.
   - At the bottom, a full-width outlined button: "+ Add an item or a group".

2. **Centre editor** (background #fdf9ff, near-white)
   - Header "ENCHANTED ITEMS" in the display font, with a one-line grey description under it ("Anything with the enchantment shine."). **Every page explains itself in a sentence.**
   - Then "STYLE" and a **3-column grid of preset chips**: Jacaranda, Minimal, Radiant / Classic glint, Bedrock, Arcane / Ember, Frost, Prism / Soft halo, *your custom one*, "+ New style".
   - Each chip:
     - About 22 px tall, white fill (#fefbff), 1-px dark border.
     - A **2-px light-grey bottom bevel** (#c3bbd4), which gives a "pressable key" look.
     - A dark square icon well on the left with a diamond sword in it.
     - **Along the bottom of the icon well, a 2-px colour stripe in the preset's signature colour.** Examples: orange #f8a03c for Ember, ice blue #b5e3fd for Frost, purple for Classic glint, a rainbow for Prism.
     - The selected chip gets a violet border and lavender fill. A user preset shows two lines ("jacaranda de… / yours").
   - Helper sentence under the grid: "Your style. Changes below update it everywhere it is used." Then small outlined buttons `Rename` and `Delete`.
   - A **"FINE TUNE" card**: a white panel with a light border.
     - Its section label is small caps in the light font (#7a7488).
     - Rows are label on the left, **segmented two-option controls** on the right ("Which items: Any shine | Enchanted only", "Colors: Set below | Item's own"). The selected segment is lavender with violet text.
     - Then **effect lines** (Outline, Glow, Particles…). Each line has:
       - A toggle on the left.
       - A name with a one-line plain-English subtitle ("A line round it").
       - A **colour swatch button** (a flat rectangle; the Glow swatch shows a **gradient** from white to violet).
       - A **thin slider**: a 4-px track (#e6dff1) with a filled part, and a square white thumb with a dark outline and a tick mark above it.
       - A "More ▾" disclosure that expands the advanced options.
     - Lines are separated by hairlines.
   - The centre column scrolls. Its scrollbar is a slim 4-px grey bar (#a59fb1) with no track chrome.

3. **Right preview column** (about 22%)
   - A dark **preview viewport** (#251c38, with a subtle radial vignette lighter in the centre) showing the selected item (a diamond sword) **live-rendered with its current effect**: outline, glow and floating glyph particles.
   - Under it, a segmented control `Hand | Ground | Slot` for the preview context, and an item cycler `‹ Diamond Sword ›` with square arrow buttons.
   - 1.0.8 adds a live 3D preview of the player's own arms (in their skin) for the Arms tab.

**Footer bar**
- `Options` on the left, then a status text "Not saved yet" in violet. That is an **explicit unsaved state**.
- On the right, `Cancel` (white) and **`Save`**. Save is the primary button, filled solid violet (#9883ec) with white text and a dark border.

**Toggles (a signature element)**
- A 2-cell rectangle about 30x14 px.
- ON: the left cell is violet (#9781eb) with a white "I" glyph, and the right cell is a raised white knob.
- OFF: the knob sits on the left and the right cell shows an "O".
- This is the **I/O power-switch** metaphor, square-cornered, with a 1-px dark border and the same bottom bevel as the buttons.

**Typography and spacing**
- Two custom pixel fonts: a heavy uppercase display font for headings and the wordmark, and a lighter regular-weight body font.
- Generous padding: about 8 GUI px inside cards and about 6 px between chips.
- Strict alignment to the left gutter. There are almost no icons beyond item sprites; meaning is carried by text and small glyphs (`+`, `‹ ›`, `▾`).

**Behaviour, from the 1.0.8 changelog**
- **Options** uses a layout with a section list on the left, each entry with a picture and a one-line description, and every page states what it holds.
- **Overview** shows "every place effects appear as a card with its own switch".
- **Presets** are **two lists like the vanilla resource-pack screen**: you drag from *Available* into *In use*, and order decides priority.
- Presets can be shared with one "Copy" (clipboard), opened from a file, or **dragged onto the game window**.
- When sharing you choose the scope (everything, items, armour or arms).
- "Replace everything" and "start over" are hidden under "More options", which keeps destructive actions out of the way.
- There are no animated transitions to see in the stills. There is no main-menu or title-screen change and no HUD editor; Jacaranda has neither.

### Related: Punchy! Studio UI (same studio, different style)

A dark desktop-app look like Blender:
- Background #1e1e1e to #2a2a2a; a smooth sans-serif UI font (not pixel); one blue accent (about #2f6fd8).
- **Top bar:** a menu bar (File, Edit, View, Key, Playback, Clip, Help), then **workspace tabs** (Animation, Model, Bindings, Library), with the file name, a dirty-dot, Save and **Export** on the right.
- **Body:**
  - Collapsible sections with ▾ chevrons.
  - Right-aligned property labels with value fields.
  - Segmented controls such as `Once | Loop | Hold` and `Default | On | Off`, the selected one blue-filled.
  - An outliner tree with icons, and a dope-sheet timeline with a scrubber.
- **Bottom:** a **status bar with key hints** (`Enter Confirm · Esc Cancel · Tab Next Field`; `Ctrl Z Undo`), and a green-check **toast** ("Rules updated for 1 targets…").
- Footer `Cancel` and a blue `Apply` button. A right panel shows the "Effective" rules with grey explanations under each row.

## 3. Rendering approach

**There is no public source**, and the jar's licence prohibits analysis, so I did not inspect the code. From the outside:
- **The Jacaranda GUI looks like plain `DrawContext` work:** axis-aligned `fill` rectangles, 1-px borders, square corners, bitmap-font text, and item sprites (`drawItem`).
- **No rounded corners, no blur, no NanoVG or Skia look.** Everything visible is reproducible with vanilla 1.21.11 `DrawContext` plus a custom bitmap font.
- **The preview pane is the only "special" part.** It renders the item with its effect into a dark viewport; TurtMod would do this with `drawItem` or an entity/item render inside a scissor.
- **Punchy! Studio is a full custom desktop-style UI** (3D viewport, timeline). That is far beyond what TurtMod needs.

## 4. What TurtMod should copy (as ideas)

Ranked by value for effort. All are feasible with `DrawContext` on Fabric 1.21.11. Use TurtMod's own colours and names, not Jacaranda's purple and wording.

1. **A one-line description under every page and section header.** Example: "Anything with the enchantment shine." It costs one `drawText` and makes the menu self-explanatory.
2. **A plain-English subtitle under every setting name** ("Outline / A line round it", "Off", "Changed style"). It replaces tooltips for the common case. Render it as a dimmer second line in the module and setting rows.
3. **An explicit save model in the footer:** a "Not saved yet" status, plus `Cancel` and a filled-accent `Save` as the primary button. It also fixes the "did my change apply?" doubt. Alternatively, keep auto-save but show a "Saved" status.
4. **Segmented controls instead of cycling buttons** for 2–3 options (`Any shine | Enchanted only`, `Hand | Ground | Slot`). The selected segment gets an accent tint and accent text. One reusable `TurtSegmented` widget.
5. **A preset chip grid with a signature-colour stripe.** Show each style or theme preset as a card with an icon well, plus a 2-px stripe in the preset's colour and a "+ New" chip. Fits TurtMod's hitbox, crosshair and colour presets.
6. **A live preview pane on the right of editing pages.** A dark vignette box rendering the actual thing being edited (an item with glint or outline, a crosshair, a hitbox, a block outline), with a context switch and a `‹ item ›` cycler.
7. **Selected-row-as-card:** a pale accent fill plus a 1-px dark border around the selected list row, instead of a coloured side bar. It is clean and readable.
8. **Pressable bottom bevel** on buttons and chips: a 1–2 px darker strip on the bottom edge. It gives depth with zero blur or shader cost, and pairs with a 1-px offset when pressed.
9. **An "effect line" pattern for complex modules:** `[toggle] Name / subtitle  [swatch] [slider] More ▾`. Advanced options stay collapsed under "More ▾" so the default view stays simple, which matches the user's "clean, simple, no gimmicks" rule.
10. **Gradient colour swatches:** where a colour is a gradient, draw the swatch as the gradient (`fillGradient`), so users see at a glance what is set. TurtMod already has gradients everywhere and the TurtColorPicker.
11. **Two-list preset management** (Available → In use, drag to reorder priority), like the vanilla resource-pack screen. A good fit for HUD profiles and kit or skin presets.
12. **Share presets via one "Copy" to the clipboard,** plus paste or import, and accept a **file dragged onto the game window** (`Screen.onFilesDropped`). Let the user choose the share scope.
13. **An "Overview" page:** every feature area as a card with its own switch, so users can turn whole areas on or off from one screen.
14. **A distinctive heading font:** add one bundled bitmap display font (your own, made with a free pixel-font tool, or an OFL-licensed pixel font) for page titles only. Keep the vanilla font for body text so `textWidth` stays predictable.
15. **A status bar with key hints and toasts** (the Punchy! Studio idea): a slim bottom line in editors (HUD editor, screenshot editor) showing `Esc Cancel · Ctrl+Z Undo · Shift Snap`, and a small ✓ toast when an action is applied. Hide destructive actions ("reset everything") behind "More options" plus a confirm popup.
