# TurtPet — your own skin as a living desktop pet (plan, 13 Dec 2026)

Your Minecraft skin lives on TurtMod's menus like a desktop pet: it walks, sits on panels, reacts when
you poke, grab or throw it, has moods, falls asleep, and guides you through the setup wizard.
Inspiration (ideas only, nothing copied): Shimeji, Desktop Mate, VPet, Desktop Goose, Menu Companions.

## Rules
- Own code, own names. No copying from any of those apps or mods.
- Never in the way: it never covers what you are about to click, steps aside, and you can always turn it off
  (wizard Look step, Appearance > TurtPet, or right-click > "Go away").
- Costs nothing in game: it only exists on menu screens. In a world it is gone. One model draw per frame.
- Works in both styles (Pixel / Smooth) and every theme.

## What makes it feel alive (research)
- The four every pet has: follow the mouse, fall, get dragged, get thrown (Shimeji's required set).
- Reacting to *you* beats a long list of tricks. Desktop Mate: head pats, follows the cursor, sits on windows.
- Moods and routines (VPet) keep it interesting. A pet that loops 5 moves gets old fast.
- Breathing is the biggest single "alive" cue. Inhale slower than exhale. Each part reacts a little late
  (overlapping action). Every pet gets its own rhythm, so it never looks robotic.
- Don't be a prank (Goose): presence without interrupting.

## Personality first (user + extra direction, 13 Dec)
- A character, not a list of animations. Each action has intent: anticipation, then the move, then
  follow-through, then a pause. Small secondary movements (fingers of breath, a head tilt, a weight shift).
- No predictable loops. Behaviour picks are weighted, remember what was done recently (no repeats), and change
  with mood and time. Sometimes it changes its mind halfway (starts walking, stops, looks back, sits instead).
- Little surprises: it notices things on screen (a new toast, a hovered button, a server going online, the
  cursor resting nearby), gets curious, walks over to look, then loses interest. Sometimes just looks at you.
- Every interaction gets a clear, satisfying reaction: hover (notices), poke (flinch then giggle), pet (leans
  into it, hearts), grab (surprised, then dangles and kicks), throw (tumble, bounce, squash, dizzy stars, gets up
  and dusts itself off), double-click (emote).
- Part of TurtMod: it reacts to real UI events (module toggled, setting saved, pack applied, joining a world)
  but quietly. It never blocks a click and never talks too much.
- Discovered, not explained: no tutorial. Hidden details people find on their own (it yawns if you idle late at
  night, it hides behind the play card if you throw it too much, it waves when you come back after a while,
  rare celebrations on milestones).
- Belongs in the interface: soft contact shadow, correct depth (in front of or behind cards on purpose),
  scale that matches the UI size, theme-neutral (no colours of its own except your skin, effects use the
  theme accent).
- Memorable without bloat: a few deep systems (brain, moods, reactions, stage) instead of many shallow features.

## Tech (verified on 1.21.11)
- `class_332.method_70854(model, skin, scale, rotX, rotY, pivotY, x0, y0, x1, y1)` draws **our own**
  `class_591` player model. It renders the model's current part transforms as they are, so we set every joint
  ourselves each frame: head, hat, body, jacket, arms, sleeves, legs, pants (pivot, pitch/yaw/roll, scale, visible).
  No caching (`class_11239.method_72113` = false). Build the model the way the vanilla skin widget does
  (`class_8765`): `new class_591(loader.method_32072(class_5602.field_27577 / field_27581), slim)`.
- **Gotcha:** the render texture is re-made whenever the box SIZE changes. Keep one fixed box size per pet
  and move only its position. Rotating the whole body = rotX/rotY.
- No elbow/knee bends (that needs a library with no 1.21.11 build). Squash and stretch through part scale.
- Cape: render the cape the Cape Changer chose as a flat quad behind the body, swinging with momentum.

## Building blocks
1. **TurtPetModel**: wide/slim model, current skin (Wardrobe preset or account skin), cape. Part handles.
2. **Rig + Pose**: a pose = angles per part + body offset/rotation. Poses blend (ease 120–150 ms, the
   same speed as the rest of the UI).
3. **Clips**: small keyframe tables written in code: walk, run, idle (3 variants), look around,
   sit (legs dangling), lie down + sleep, stretch, yawn, wave, point, clap, cheer, dance (2), jump, land,
   trip, fall, dangle, flail, tumble, dizzy, shrug, think (hand on chin), peek, facepalm, flex, sneak.
4. **Procedural layers on top**:
   - breathing (own rhythm);
   - head and eyes follow the mouse, with limits;
   - weight shifts;
   - momentum lean when walking or thrown;
   - cape and arm follow-through;
   - squash on landing.
5. **Physics**: position, velocity, gravity, bounce, friction.
   - **Ground** = bottom of the screen.
   - **Perches** = top edges of the screen's panels and cards, reported by each screen through a small
     `PetStage` interface, so it can sit on the play card or walk along the menu's top edge.
6. **Brain (behaviour picker)**: weighted behaviours with conditions, like a Shimeji config but in code:
   wander, sit on a perch, look at the mouse, follow the mouse, emote, nap, explore the edge, peek from behind a panel.
7. **Input**:
   - **hover**: it notices you;
   - **poke** (click): flinch, then laugh;
   - **drag**: grab by the head, legs dangle like a pendulum, kicking;
   - **throw**: speed taken from the mouse's last moves;
   - **pet**: wiggle the mouse on its head for hearts;
   - **double-click**: random emote;
   - **right-click menu**: emotes, Sit, Sleep, Follow me, Size S/M/L, Go away.
8. **Moods**: energy, happiness and boredom.
   - **Time of day:** sleepy late at night (your clock), sunny in the morning.
   - **Events:** happy after you play; bored in long menu sessions; excited when a watched server comes
     online; sad on the disconnected screen.
9. **Bubbles and particles**: short speech bubbles in the UI font (Pixel/Smooth); hearts, Zz, sparkles,
   sweat drops and music notes, using the new outline glyphs (HEART, MOON, SPARKLES, MUSIC...).
10. **Sounds**: very soft vanilla sounds, low volume, with an off switch.
11. **Saved**: name, size, position per screen, mood, favourite emote.

## Where it lives
- **Home (the main stage)**: the centre stops being empty. The pet stands on a soft ground line with a
  shadow, and the play card, profile and what's-new cards sit around it like furniture it can climb on.
  The background gets a slow drift, a soft dark fade under the cards, and crossfades between pictures.
- **Setup wizard (guide)**:
  - **Arrives:** it walks in and waves on the welcome step.
  - **Guides:** it points at each choice as the step explains it.
  - **Reacts:** tries the accent colour you pick (cheers), stretches when you pick Pixel or Smooth,
    nods at the module switches, and throws confetti on Done.
- **TurtMod menu**: sits on the panel's top edge, legs dangling. Peeks in when you open a module.
- **Loading / joining**: runs along the progress bar, then jumps when it is done.
- **Pause screen**: sits on the side panel.
- **Servers**: sits on a server card and cheers when a watched server comes back online.
- **Wardrobe**: the pet *is* the preview. It tries on the preset you hover.
- **Gallery**: holds up the picture you open.
- **Disconnected**: sits sadly. Poke it to make it smile.

## Fix list for the same pass (user, 13 Dec)
- Smooth font looks blurry. Check the oversample per density level and the half-pixel shift.
- Server logos and pictures glitch and change every second (Servers screen). Find the texture swap or reload loop.
- **One shared panel size for EVERY panel screen** (user, 13 Dec). Wardrobe, Gallery, Mods and Resource Packs
  don't match. Audit all of them: TurtMod menu, Settings, Mods, Wardrobe, Gallery, Packs, Profiles, What's new,
  Keybinds, Servers, Worlds, Kits, Hitbox colours, Command keys, Crosshair editor, Registry picker, Skins,
  Modrinth packs. One helper `PanelSize.of(sw, sh)` = min(sw-48, 920) x min(sh-48, 520), and every screen uses it.
- **Settings + Sodium** (user, 13 Dec): with Sodium installed, "Video Settings" should open Sodium's own pages
  *inside* the TurtMod Settings panel, not jump to Sodium's separate screen. Read Sodium's option pages through
  its public config API (reflection, so there is no hard dependency) and draw them as TurtMod rows. If anything
  is unknown, fall back to opening Sodium's screen as now. Do the same for any mod config that exposes plain options.

## Phases (one build + one dev run per phase, kill the dev client after)
1. **Model + rig + 6 clips** (idle, walk, sit, wave, dangle, fall) on Home. Drag, throw, gravity and ground.
   Fixed-size box (test the texture gotcha). Off switch.
2. **Brain + moods + mouse look + poke/pet + bubbles/particles + perches** (Home cards, menu edge).
3. **All remaining clips + right-click menu + sleep/time of day + sounds + saved state.**
4. **Home layout redesign around the stage** + background drift/fade/crossfade.
5. **Wizard guide** script per step + reactions.
6. **Other screens** (menu, loading, pause, servers, wardrobe, gallery, disconnected).
7. **Fix list** (font blur, server icon flicker, wardrobe/gallery size). Then a full screenshot pass in
   both styles. Install with a backup.

## Sources
- Shimeji-ee: https://github.com/gil/shimeji-ee
- Desktop Mate: https://store.steampowered.com/app/3301060/Desktop_Mate/
- Desktop pet roundups: https://desksprite.com/desktop-pets-for-windows/, https://pets-therapy.com/desktop-goose-alternatives.html
- Idle animation layers: https://forums.unrealengine.com/t/araz-creates-idle-weaver-procedural-npc-motion-and-behaviour-system/2839748
- Animation principles in robots: https://arxiv.org/pdf/1904.02898
- Menu Companions: https://www.curseforge.com/minecraft/mc-mods/menu-companions
- PolyPlus lobby (studied, not copied): https://github.com/Polyfrost/PolyPlus
