"""Tiny MCP-over-HTTP client for testing Hotwire MCP. Usage: hotwire_mcp.py [path/to/hotwire-mcp.json] list | call <tool> [json-args]
Reads the token from the dev run's config; never prints it."""
import json, sys, urllib.request

CFG = sys.argv.pop(1) if len(sys.argv) > 1 and sys.argv[1].endswith(".json") else "run/config/hotwire-mcp.json"   # path to the dev run's hotwire-mcp.json
c = json.load(open(CFG, encoding="utf-8"))
URL = f"http://127.0.0.1:{c['port']}/mcp"
HDR = {"Authorization": "Bearer " + c["token"], "Content-Type": "application/json",
       "Accept": "application/json, text/event-stream"}
session = None


def rpc(method, params=None, id_=1, timeout=120):
    global session
    body = {"jsonrpc": "2.0", "method": method}
    if id_ is not None:
        body["id"] = id_
    if params is not None:
        body["params"] = params
    h = dict(HDR)
    if session:
        h["Mcp-Session-Id"] = session
    req = urllib.request.Request(URL, data=json.dumps(body).encode(), headers=h, method="POST")
    with urllib.request.urlopen(req, timeout=timeout) as r:
        session = r.headers.get("Mcp-Session-Id") or session
        raw = r.read().decode("utf-8", "replace")
    if not raw.strip():
        return None
    if raw.lstrip().startswith("event:") or raw.lstrip().startswith("data:"):
        datas = [l[5:].strip() for l in raw.splitlines() if l.startswith("data:")]
        raw = datas[-1] if datas else "{}"
    return json.loads(raw)


init = rpc("initialize", {"protocolVersion": "2025-03-26", "capabilities": {},
                          "clientInfo": {"name": "turtmod-test", "version": "1"}})
print("server:", json.dumps(init.get("result", init).get("serverInfo", init))[:200])
try:
    rpc("notifications/initialized", id_=None)
except Exception:
    pass
if sys.argv[1] == "list":
    res = rpc("tools/list", {}, 2)
    for t in res["result"]["tools"]:
        print("-", t["name"], ":", (t.get("description") or "").replace("\n", " ")[:160])
        props = (t.get("inputSchema") or {}).get("properties") or {}
        if props:
            print("     args:", ", ".join(props.keys()))
else:
    args = json.loads(sys.argv[3]) if len(sys.argv) > 3 else {}
    res = rpc("tools/call", {"name": sys.argv[2], "arguments": args}, 3, timeout=300)
    out = res.get("result", res)
    for part in out.get("content", []) if isinstance(out, dict) else []:
        print(part.get("text", part))
    if isinstance(out, dict) and not out.get("content"):
        print(json.dumps(out)[:3000])
