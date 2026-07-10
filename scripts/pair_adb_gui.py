#!/usr/bin/env python3
#
# pair_adb_gui.py —— 无线 ADB 配对 / 连接（浏览器 GUI，零依赖，扫码配对需 qrencode）
#
# 运行：  python3 scripts/pair_adb_gui.py
# 然后浏览器打开终端里提示的地址（默认 http://127.0.0.1:8765）
#
# 功能：
#   - 扫码配对：生成 WIFI:T:ADB;S:..;P:..;; 二维码，手机扫后用 mdns 自动 adb pair + connect
#   - 手动配对 / 连接 / 一键重连所有设备 / 查看 adb devices
# 依赖：仅 Python 标准库；二维码图片需要系统已装 qrencode（brew install qrencode）。
#
import base64
import json
import os
import random
import re
import string
import subprocess
import threading
import time
import urllib.parse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ADB = os.environ.get("ADB", "adb")
QRENCODE = os.environ.get("QRENCODE", "qrencode")
CONFIG_DIR = os.path.expanduser("~/.config/fileobserverskm")
STORE = os.path.join(CONFIG_DIR, "adb-devices.txt")
PORT = int(os.environ.get("ADB_GUI_PORT", "8765"))
os.makedirs(CONFIG_DIR, exist_ok=True)

# 扫码配对的状态日志（供前端轮询）
QR_STATUS = []
QR_LOCK = threading.Lock()
QR_THREAD = None


def adb(args, timeout=60):
    try:
        proc = subprocess.run(
            [ADB] + args, capture_output=True, text=True, timeout=timeout
        )
        out = (proc.stdout or "") + (proc.stderr or "")
        return proc.returncode, out.strip()
    except FileNotFoundError:
        return 1, f"❌ 找不到 adb：{ADB}\n请安装 Android SDK 平台工具，或 export ADB=/path/to/adb"
    except subprocess.TimeoutExpired:
        return 1, f"⏱ adb 命令超时：{' '.join(args)}"


def qr_log(msg):
    with QR_LOCK:
        QR_STATUS.append(msg)


def get_qr_status():
    with QR_LOCK:
        return "\n".join(QR_STATUS)


def save_addr(addr):
    if not addr:
        return
    try:
        with open(STORE, "r") as f:
            existing = {line.strip() for line in f if line.strip()}
    except FileNotFoundError:
        existing = set()
    if addr not in existing:
        with open(STORE, "a") as f:
            f.write(addr + "\n")


def load_addrs():
    try:
        with open(STORE) as f:
            return [line.strip() for line in f if line.strip()]
    except FileNotFoundError:
        return []


def gen_qr_data_uri(text):
    try:
        proc = subprocess.run(
            [QRENCODE, "-t", "PNG", "-o", "-", text],
            capture_output=True,
            timeout=20,
        )
        if proc.returncode != 0:
            raise RuntimeError(proc.stderr.decode("utf-8", "replace") or "qrencode 执行失败")
        b64 = base64.b64encode(proc.stdout).decode("ascii")
        return "data:image/png;base64," + b64
    except FileNotFoundError:
        raise RuntimeError("未找到 qrencode，请先安装：brew install qrencode")


def rand_name():
    a = "".join(random.choices(string.ascii_letters + string.digits, k=14))
    b = "".join(random.choices(string.ascii_letters + string.digits, k=6))
    return f"ADB_WIFI_{a}-{b}"


def rand_password():
    return "".join(random.choices(string.ascii_letters + string.digits, k=21))


def find_mdns(ip_port_re, timeout=90, interval=2):
    """轮询 adb mdns services，返回第一个匹配的 ip:port（超时返回 None）。"""
    deadline = time.time() + timeout
    while time.time() < deadline:
        rc, out = adb(["mdns", "services"])
        m = ip_port_re.search(out)
        if m:
            return m.group(1)
        time.sleep(interval)
    return None


def qr_pair_worker(name, password):
    qr_log(f"二维码已生成（服务名={name}）")
    qr_log("请在手机上：设置 → 开发者选项 → 无线调试 → 「配对设备用二维码」，扫描下方二维码")
    qr_log("（手机与电脑需在同一 WiFi；保持手机亮屏）")

    pairing = find_mdns(re.compile(r"_adb-tls-pairing\._tcp[^\n]*?(\d+\.\d+\.\d+\.\d+:\d+)"), timeout=90)
    if not pairing:
        qr_log("❌ 超时：未在 mdns 中发现配对服务。请确认手机已扫码、同一 WiFi、无线调试已开启。")
        return
    qr_log(f"✅ 发现配对服务 {pairing}，执行 adb pair ...")
    rc, out = adb(["pair", pairing, password], timeout=30)
    qr_log(out)

    conn = find_mdns(re.compile(r"_adb-tls-connect\._tcp[^\n]*?(\d+\.\d+\.\d+\.\d+:\d+)"), timeout=60)
    if not conn:
        qr_log("❌ 未发现连接端口（_adb-tls-connect._tcp）。可在手机无线调试主页查看端口后手动 adb connect。")
        return
    qr_log(f"✅ 发现连接地址 {conn}，执行 adb connect ...")
    rc, out = adb(["connect", conn])
    qr_log(out)
    save_addr(conn)
    qr_log("🎉 配对并连接完成！现在可在 VSCode 里跑 Android 安装任务了。")


def pair(pair_addr, code, conn_addr):
    if not pair_addr:
        return "⚠ 请填写配对地址"
    rc, out = adb(["pair", pair_addr], timeout=30)
    if code:
        try:
            proc = subprocess.run(
                [ADB, "pair", pair_addr],
                input=code + "\n",
                capture_output=True,
                text=True,
                timeout=30,
            )
            out = (proc.stdout or "") + (proc.stderr or "")
        except Exception as e:
            out += f"\n({e})"
    if conn_addr:
        rc2, out2 = adb(["connect", conn_addr])
        out += "\n" + out2
        save_addr(conn_addr)
    return out


def connect(addr):
    if not addr:
        return "⚠ 请填写连接地址"
    rc, out = adb(["connect", addr])
    save_addr(addr)
    return out


def connect_all():
    addrs = load_addrs()
    if not addrs:
        return "⚠ 没有已保存的设备，先配对一次。"
    lines = []
    for a in addrs:
        rc, out = adb(["connect", a])
        lines.append(f"[{a}] {out}")
    return "\n".join(lines)


def devices():
    rc, out = adb(["devices", "-l"])
    return out


HTML = """<!doctype html>
<html lang="zh">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>无线 ADB 配对工具</title>
<style>
  :root { color-scheme: dark; }
  body { font-family: -apple-system, system-ui, "PingFang SC", sans-serif;
         background:#0f1115; color:#e6e6e6; margin:0; padding:24px; }
  .wrap { max-width:720px; margin:0 auto; }
  h1 { font-size:20px; margin:0 0 4px; }
  .sub { color:#8b93a1; font-size:13px; margin-bottom:20px; }
  .card { background:#171a21; border:1px solid #262b36; border-radius:12px;
          padding:16px; margin-bottom:16px; }
  label { display:block; font-size:12px; color:#9aa3b2; margin:10px 0 4px; }
  input { width:100%; box-sizing:border-box; padding:9px 10px; border-radius:8px;
          border:1px solid #2c3340; background:#0f1218; color:#e6e6e6; font-size:14px; }
  .row { display:flex; gap:10px; }
  .row > div { flex:1; }
  button { margin-top:14px; padding:9px 14px; border:none; border-radius:8px;
           background:#3b82f6; color:#fff; font-size:14px; cursor:pointer; }
  button.ghost { background:#262b36; }
  button.green { background:#22c55e; }
  button:hover { filter:brightness(1.1); }
  pre { background:#0b0e13; border:1px solid #20242e; border-radius:8px;
        padding:12px; white-space:pre-wrap; word-break:break-all; font-size:13px;
        min-height:60px; margin:0; }
  .hint { font-size:12px; color:#6b7280; margin-top:6px; }
  #qr { display:block; margin:12px auto; background:#fff; padding:8px; border-radius:8px; max-width:260px; }
</style>
</head>
<body>
<div class="wrap">
  <h1>无线 ADB 配对 / 连接</h1>
  <div class="sub">手机「无线调试」界面有两个地址：配对页的 IP:端口 用于配对；主页顶部的 IP:端口 用于日常连接。</div>

  <div class="card">
    <h3 style="margin:0 0 4px">扫码配对（和 Android Studio 一样）</h3>
    <div class="hint">点下面的按钮生成二维码 → 手机「配对设备用二维码」扫描 → 自动完成配对与连接。</div>
    <button class="green" onclick="doQrPair()">生成二维码并开始配对</button>
    <div id="qrBox"></div>
    <div style="margin-top:12px"><pre id="qrStatus">—</pre></div>
  </div>

  <div class="card">
    <div class="row">
      <div>
        <label>配对地址（手机“配对码”页的 IP:端口）</label>
        <input id="pairAddr" placeholder="如 192.168.1.5:37000">
      </div>
      <div>
        <label>配对码（6 位）</label>
        <input id="code" placeholder="如 123456">
      </div>
    </div>
    <label>连接地址（无线调试主页的 IP:端口，可留空）</label>
    <input id="connAddr" placeholder="如 192.168.1.5:40000">
    <div class="row">
      <button onclick="doPair()">配对并连接</button>
      <button class="ghost" onclick="doConnect()">仅连接</button>
    </div>
  </div>

  <div class="card">
    <button class="ghost" onclick="doConnectAll()">一键重连所有已保存设备</button>
    <button class="ghost" onclick="doDevices()">刷新 adb devices</button>
    <div style="margin-top:12px"><pre id="out">—</pre></div>
  </div>
</div>

<script>
async function post(path, body) {
  const r = await fetch(path, {
    method: "POST",
    headers: {"Content-Type": "application/json"},
    body: JSON.stringify(body || {})
  });
  return await r.text();
}
function setOut(t){ document.getElementById("out").textContent = t; }
let qrTimer = null;
async function doQrPair(){
  setOut("生成二维码中...");
  const r = await fetch("/api/qr-pair", {method:"POST", headers:{"Content-Type":"application/json"}, body:"{}"});
  const data = await r.json();
  const box = document.getElementById("qrBox");
  if (data.qr) {
    box.innerHTML = '<img id="qr" src="'+data.qr+'" alt="pairing qr">';
  } else {
    box.innerHTML = '<div class="hint">无法生成图片二维码：'+ (data.error||"") +
      '<br>原始内容（可用其他工具生成二维码）：<br><code>'+ (data.raw||"") +'</code></div>';
  }
  if (qrTimer) clearInterval(qrTimer);
  qrTimer = setInterval(refreshQrStatus, 1500);
  refreshQrStatus();
}
async function refreshQrStatus(){
  const r = await fetch("/api/qr-status");
  document.getElementById("qrStatus").textContent = await r.text();
}
async function doPair(){
  setOut("处理中...");
  const t = await post("/api/pair", {
    pair_addr: document.getElementById("pairAddr").value.trim(),
    code: document.getElementById("code").value.trim(),
    conn_addr: document.getElementById("connAddr").value.trim()
  });
  setOut(t); doDevices();
}
async function doConnect(){
  setOut("处理中...");
  const t = await post("/api/connect", { conn_addr: document.getElementById("connAddr").value.trim() });
  setOut(t); doDevices();
}
async function doConnectAll(){ setOut("处理中..."); setOut(await post("/api/connect_all")); doDevices(); }
async function doDevices(){
  const r = await fetch("/api/devices"); setOut(await r.text());
}
doDevices();
</script>
</body>
</html>"""


class Handler(BaseHTTPRequestHandler):
    def _send(self, text, code=200, ctype="text/plain; charset=utf-8"):
        data = text.encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def _send_json(self, obj):
        self._send(json.dumps(obj, ensure_ascii=False), ctype="application/json; charset=utf-8")

    def do_GET(self):
        if self.path == "/" or self.path.startswith("/index"):
            self._send(HTML, ctype="text/html; charset=utf-8")
        elif self.path == "/api/devices":
            self._send(devices())
        elif self.path == "/api/qr-status":
            self._send(get_qr_status())
        else:
            self._send("not found", code=404)

    def do_POST(self):
        global QR_THREAD
        length = int(self.headers.get("Content-Length", 0))
        raw = self.rfile.read(length) if length else b"{}"
        try:
            payload = json.loads(raw or b"{}")
        except json.JSONDecodeError:
            payload = {}
        if self.path == "/api/pair":
            self._send(pair(payload.get("pair_addr", ""), payload.get("code", ""), payload.get("conn_addr", "")))
        elif self.path == "/api/connect":
            self._send(connect(payload.get("conn_addr", "")))
        elif self.path == "/api/connect_all":
            self._send(connect_all())
        elif self.path == "/api/qr-pair":
            name = rand_name()
            password = rand_password()
            raw_text = f"WIFI:T:ADB;S:{name};P:{password};;"
            try:
                qr = gen_qr_data_uri(raw_text)
                resp = {"qr": qr, "raw": raw_text, "name": name}
            except Exception as e:
                resp = {"qr": None, "error": str(e), "raw": raw_text, "name": name}
            QR_STATUS.clear()
            QR_THREAD = threading.Thread(target=qr_pair_worker, args=(name, password), daemon=True)
            QR_THREAD.start()
            self._send_json(resp)
        else:
            self._send("not found", code=404)

    def log_message(self, *args):
        pass


def main():
    server = ThreadingHTTPServer(("127.0.0.1", PORT), Handler)
    url = f"http://127.0.0.1:{PORT}"
    print("=" * 40)
    print(" 无线 ADB 配对工具已启动")
    print(f" 请在浏览器打开：{url}")
    print(" 按 Ctrl+C 退出")
    print("=" * 40)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n已退出。")


if __name__ == "__main__":
    main()
