# TurtMod performance plan (6 Dec 2026)

Rule from the user: performance must be invisible code work. No "Low-End Mode" switch, no visible downgrades.
The full audit agent was stopped before writing anything, so this plan starts with measuring.

## Step 1: measure first (one session)
- Dev client + `tools/jfr_agg.py`: record JFR in 3 scenes, 60 s each:
  1. a busy server (many players), HUD on;
  2. the TurtMod menu open (Right Shift) and the Home / Play screens;
  3. the HUD editor with every HUD on.
- Log FPS with the `fps:LABEL` dev hook before/after each fix, at the same spot and GUI scale.
- Output: a top-20 list of TurtMod methods by CPU time and allocations (MB/s). Fix only what shows up.

## Step 2: likely wins (from OneConfig / PolyPlus / plusrenderer research; confirm with step 1)
1. **HUD draw caching** (OneConfig idea): record each HUD's draw once and replay it while its inputs are unchanged.
   HUDs that change every frame (FPS, coords, CPS) are marked "volatile" and skip the cache. Text rebuilt only on change.
2. **No allocations per frame:** no `String.format`, string concatenation, `new ArrayList`, lambdas or boxed numbers
   in render paths (HUDs, nametags, hitboxes, Paint). Reuse buffers; cache formatted strings by value.
3. **Blur only while visible** (already partly done): make sure no screen runs blur when nothing uses it.
4. **Draw shadows/glows once and reuse** (OneConfig): rounded-box shadows as cached images, not per-frame passes.
5. **Menus:** cache the TurtMenu row layout and only rebuild on resize/search/scroll; icons and pictures load in
   the background (already done for pictures).
6. **Ticks:** move polling done every tick (module keys, pictures, ping pool, media) to events or lower rates
   where it doesn't change behaviour.
7. **Per-entity work** (hit colour, hitboxes, nametags, health): skip far or offscreen entities early; cache per-entity
   colour/gradient per tick, not per frame (plusrenderer caps detail by distance).
8. **Adaptive budget** (PolyPlus 1.5 ms idea) for optional work like picture capture and chat image previews: spread
   across frames, never more than N ms per frame.
9. **Config saves:** debounce and save off the render thread (already batched; check nothing calls save every tick).
10. **Startup:** lazy-load heavy classes (media, lyrics, kits, skins) on first use, not at game start.

## Step 3: verify
- Same JFR scenes again; FPS before/after table in this file.
- Dev-client smoke test of every touched feature (HUDs look identical), then install.

## When
After UI Phase 1 (the shared kit), so the kit is written allocation-free from the start. Or before the UI work if the
user prefers. Each step = one build + one smoke test.
