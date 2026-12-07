import json, sys, collections, os
# usage: jfr_agg.py <dir> name...   (reads <dir>/<name>.json made by `jfr print --json`)
def tm(t):
    return t.startswith('com.turtmod') or t.startswith('com/turtmod')
for name in sys.argv[2:]:
    p = os.path.join(sys.argv[1], name + '.json')
    if not os.path.exists(p):
        print('missing', name); continue
    d = json.load(open(p, encoding='utf-8-sig'))
    ev = d['recording']['events']
    exe = [e for e in ev if e['type'] == 'jdk.ExecutionSample' and 'Render' in ((e['values'].get('sampledThread') or {}).get('javaName') or '')]
    alloc = [e for e in ev if e['type'] == 'jdk.ObjectAllocationSample']
    gcs = [e for e in ev if e['type'] == 'jdk.GarbageCollection']
    incl = collections.Counter(); n = len(exe); inT = 0
    for e in exe:
        fr = (e['values'].get('stackTrace') or {}).get('frames') or []
        seen = set(); hit = False
        for f in fr:
            t = f['method']['type']['name']
            if tm(t):
                hit = True
                k = t.split('.')[-1].split('/')[-1] + '.' + f['method']['name']
                if k not in seen: incl[k] += 1; seen.add(k)
        inT += hit
    aw = collections.Counter(); total = 0; turt = 0
    for e in alloc:
        w = e['values'].get('weight') or 0
        total += w
        fr = (e['values'].get('stackTrace') or {}).get('frames') or []
        for f in fr:
            t = f['method']['type']['name']
            if tm(t):
                turt += w
                aw[t.split('.')[-1].split('/')[-1] + '.' + f['method']['name'] + ' <' + e['values']['objectClass']['name'].split('.')[-1] + '>'] += w
                break
    gcms = 0
    for g in gcs:
        dur = g['values'].get('duration', 'PT0S')
        try: gcms += float(dur.replace('PT', '').replace('S', '')) * 1000
        except: pass
    print(f'== {name}: {n} render samples, {100*inT/max(1,n):.0f}% in TurtMod | alloc sampled {total/1e6:.1f} MB, TurtMod {turt/1e6:.1f} MB ({100*turt/max(1,total):.0f}%) | GC {len(gcs)} runs {gcms:.0f} ms')
    for k, c in incl.most_common(10): print(f'   cpu {100*c/max(1,n):5.1f}%  {k}')
    for k, c in aw.most_common(8): print(f'   mem {c/1e6:6.2f} MB  {k}')
