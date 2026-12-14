"""TurtMod share of the main render thread, from a JFR recording printed as JSON.

usage:  python jfr_turt.py <file.json> [more.json ...]
make the json:  jfr print --json rec.jfr > rec.json   (jfr.exe is in the JDK bin folder)

A sample counts as TurtMod when any frame's class OR method name contains "turtmod"
(mixin handlers look like handler$abc$turtmod$foo inside vanilla classes).
"own"   = the top TurtMod frame is the topmost frame, or everything above it is TurtMod/JDK helpers
          (cost of our code itself).
"inside" = vanilla work running inside our hook (e.g. a redirect that calls the original) - not our cost.
"""
import json, sys, collections

def is_turt(f):
    m = f['method']
    return 'turtmod' in m['type']['name'].lower() or 'turtmod' in m['name'].lower()

def label(f):
    m = f['method']
    t = m['type']['name'].replace('/', '.').split('.')[-1]
    return t + '.' + m['name']

def helper(f):
    t = f['method']['type']['name'].replace('/', '.')
    return t.startswith(('java.', 'jdk.', 'sun.', 'it.unimi', 'com.google.gson', 'org.joml'))

for path in sys.argv[1:]:
    d = json.load(open(path, encoding='utf-8-sig'))
    ev = d['recording']['events']
    exe = [e for e in ev if e['type'] == 'jdk.ExecutionSample'
           and (((e['values'].get('sampledThread') or {}).get('javaName')) or '') == 'Render thread']
    n = max(1, len(exe))
    incl = collections.Counter(); entry = collections.Counter()
    hit = own = inside = 0
    # split: samples drawn while a screen (menu / inventory) is open vs plain in-game frames
    def in_screen(fr):
        return any(f['method']['name'] == 'method_25394' or f['method']['name'] == 'method_47413' for f in fr)
    split = {'game': [0, 0], 'screen': [0, 0]}   # [samples, own]
    for e in exe:
        fr = (e['values'].get('stackTrace') or {}).get('frames') or []   # frames[0] = top of stack
        idx = [i for i, f in enumerate(fr) if is_turt(f)]
        grp = 'screen' if in_screen(fr) else 'game'
        split[grp][0] += 1
        if idx and all(is_turt(f) or helper(f) for f in fr[:idx[0]]):
            split[grp][1] += 1
        if not idx:
            continue
        hit += 1
        seen = set()
        for i in idx:
            k = label(fr[i])
            if k not in seen:
                incl[k] += 1; seen.add(k)
        entry[label(fr[idx[-1]])] += 1          # outermost TurtMod frame = entry point
        top = idx[0]
        if all(is_turt(f) or helper(f) for f in fr[:top]):
            own += 1
        else:
            inside += 1
    alloc = [e for e in ev if e['type'] == 'jdk.ObjectAllocationSample']
    total = turt = 0; aw = collections.Counter()
    for e in alloc:
        w = e['values'].get('weight') or 0
        total += w
        for f in (e['values'].get('stackTrace') or {}).get('frames') or []:
            if is_turt(f):
                turt += w
                aw[label(f) + ' <' + e['values']['objectClass']['name'].split('.')[-1] + '>'] += w
                break
    print(f'== {path}')
    print(f'   render samples {len(exe)} | TurtMod inclusive {100*hit/n:.2f}% | own code {100*own/n:.2f}% | vanilla inside our hooks {100*inside/n:.2f}%')
    print(f'   alloc sampled {total/1e6:.1f} MB, TurtMod {turt/1e6:.1f} MB ({100*turt/max(1,total):.2f}%)')
    for g, (c, o) in split.items():
        print(f'   {g:6s}: {c} samples ({100*c/n:.0f}% of time), TurtMod own code {100*o/max(1,c):.2f}% of those')
    print('   entry points (outermost TurtMod frame):')
    for k, c in entry.most_common(15): print(f'     {100*c/n:5.2f}%  {k}')
    print('   inclusive:')
    for k, c in incl.most_common(15): print(f'     {100*c/n:5.2f}%  {k}')
    print('   allocation:')
    for k, c in aw.most_common(10): print(f'     {c/1e6:6.2f} MB  {k}')
