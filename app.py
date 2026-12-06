from datetime import datetime, timezone
from pathlib import Path
import json
import os
from typing import Any

from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel, Field

ROOT = Path(__file__).resolve().parent
DATA_DIR = ROOT / "data"
DATA_DIR.mkdir(exist_ok=True)
LABELS_FILE = DATA_DIR / "labels.json"
JOBS_FILE = DATA_DIR / "jobs.json"

app = FastAPI(
    title="Hanshow Nebula Lab",
    version="0.1.0",
    description="Local development scaffold. No verified Hanshow radio protocol is implemented.",
)

def read_json(path: Path, fallback: Any):
    if not path.exists():
        return fallback
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (json.JSONDecodeError, OSError):
        return fallback

def write_json(path: Path, value: Any):
    path.write_text(json.dumps(value, indent=2), encoding="utf-8")

class LabelRecord(BaseModel):
    label_id: str = Field(min_length=1, max_length=100)
    model: str = "Nebula 346Y-N"
    notes: str = ""

class DisplayJob(BaseModel):
    label_id: str = Field(min_length=1, max_length=100)
    title: str = Field(default="", max_length=80)
    price: str = Field(default="", max_length=30)
    subtitle: str = Field(default="", max_length=100)

@app.get("/", response_class=HTMLResponse)
def dashboard():
    return HTML

@app.get("/health")
def health():
    return {
        "ok": True,
        "service": "Hanshow Nebula Lab",
        "version": app.version,
        "time": datetime.now(timezone.utc).isoformat(),
        "mode": "local-development-only",
        "hardware_transport": "not-configured",
    }

@app.get("/api/config")
def get_config():
    return {
        "name": "Hanshow Nebula Lab",
        "target_model": "Nebula 346Y-N",
        "server_mode": "local",
        "job_mode": "queue-only",
        "transmitter_connected": False,
        "protocol_implemented": False,
    }

@app.get("/api/labels")
def get_labels():
    return read_json(LABELS_FILE, [])

@app.post("/api/labels")
def save_label(label: LabelRecord):
    labels = read_json(LABELS_FILE, [])
    labels = [x for x in labels if x.get("label_id") != label.label_id]
    labels.append(label.model_dump())
    write_json(LABELS_FILE, labels)
    return {"saved": True, "label": label.model_dump()}

@app.get("/api/jobs")
def get_jobs():
    return read_json(JOBS_FILE, [])

@app.post("/api/jobs")
def queue_job(job: DisplayJob):
    labels = read_json(LABELS_FILE, [])
    if not any(x.get("label_id") == job.label_id for x in labels):
        raise HTTPException(status_code=404, detail="Unknown label. Add it to the inventory first.")
    jobs = read_json(JOBS_FILE, [])
    record = {
        "job_id": f"job-{int(datetime.now(timezone.utc).timestamp() * 1000)}",
        **job.model_dump(),
        "created_at": datetime.now(timezone.utc).isoformat(),
        "status": "queued-not-transmitted",
        "warning": "No label communication protocol or gateway is configured.",
    }
    jobs.insert(0, record)
    write_json(JOBS_FILE, jobs[:500])
    return record

HTML = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Hanshow Nebula Lab</title>
<style>
:root{color-scheme:dark;font-family:Inter,Segoe UI,Arial,sans-serif;background:#090d16;color:#e8eefb}
*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at 15% 0%,#162747 0,transparent 38%),#090d16}
main{max-width:980px;margin:auto;padding:28px 18px 60px}.top{display:flex;justify-content:space-between;gap:15px;align-items:center;flex-wrap:wrap}
h1{font-size:clamp(27px,5vw,42px);margin:4px 0}.muted{color:#93a4c3}.tag{border:1px solid #315078;border-radius:999px;padding:7px 12px;color:#9fd4ff;font-size:12px}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:16px;margin-top:22px}
section{background:#111a2b;border:1px solid #243653;border-radius:16px;padding:18px;box-shadow:0 12px 35px #0003}
h2{font-size:17px;margin:0 0 14px}label{display:block;color:#aebbd1;font-size:13px;margin:12px 0 6px}
input{width:100%;padding:12px;border-radius:9px;border:1px solid #334766;background:#0a1220;color:#fff;font-size:15px}
button{margin-top:14px;border:0;border-radius:9px;background:#69b7ff;color:#07111e;font-weight:700;padding:11px 15px;cursor:pointer}
pre{white-space:pre-wrap;word-break:break-word;background:#09111e;border-radius:9px;padding:12px;color:#b7d9ff;font-size:12px;min-height:48px}
.warning{border-left:3px solid #e4b35b;padding:10px 12px;background:#2a2114;color:#f2d9a8;border-radius:7px;font-size:13px;line-height:1.5}
small{color:#8ea0bd}.status{color:#a8e7c3}
</style></head><body><main>
<div class="top"><div><div class="muted">LOCAL DEVELOPMENT CONSOLE</div><h1>Hanshow Nebula Lab</h1><div class="muted">Nebula 346Y-N · laptop-hosted test server</div></div><span class="tag">QUEUE-ONLY MODE</span></div>
<div class="grid">
<section><h2>Server status</h2><p class="status" id="status">Checking server…</p><pre id="health"></pre><button onclick="refresh()">Refresh status</button></section>
<section><h2>Register a label</h2><label>Label ID / barcode</label><input id="labelId" placeholder="Enter the label identifier"><label>Notes (optional)</label><input id="notes" placeholder="e.g. test label on desk"><button onclick="addLabel()">Save label</button><pre id="labelResult"></pre></section>
<section><h2>Queue a display test</h2><label>Label ID</label><input id="jobLabel" placeholder="Same ID as registered above"><label>Product title</label><input id="title" placeholder="Example product"><label>Price</label><input id="price" placeholder="$4.99"><label>Subtitle</label><input id="subtitle" placeholder="Test only"><button onclick="queueJob()">Queue test job</button><pre id="jobResult"></pre></section>
<section><h2>Saved labels</h2><pre id="labels">Loading…</pre><button onclick="loadData()">Reload inventory</button></section>
<section><h2>Queued jobs</h2><pre id="jobs">Loading…</pre><button onclick="loadData()">Reload jobs</button></section>
<section><h2>Connection note</h2><div class="warning">This console stores test data only. It does not transmit anything to the electronic shelf label. A compatible Hanshow gateway and verified protocol are still required for real updates.</div><p><small>Use the laptop's Wi-Fi IPv4 address from ipconfig and port 8000 on the same permitted network.</small></p></section>
</div></main>
<script>
async function req(path,opts={}){const r=await fetch(path,{headers:{'Content-Type':'application/json'},...opts});const d=await r.json();if(!r.ok)throw new Error(d.detail||r.statusText);return d}
async function refresh(){try{const d=await req('/health');document.getElementById('status').textContent='● Server online';document.getElementById('health').textContent=JSON.stringify(d,null,2)}catch(e){document.getElementById('status').textContent='Server check failed';document.getElementById('health').textContent=e.message}}
async function loadData(){try{document.getElementById('labels').textContent=JSON.stringify(await req('/api/labels'),null,2);document.getElementById('jobs').textContent=JSON.stringify(await req('/api/jobs'),null,2)}catch(e){alert(e.message)}}
async function addLabel(){try{const d=await req('/api/labels',{method:'POST',body:JSON.stringify({label_id:document.getElementById('labelId').value,model:'Nebula 346Y-N',notes:document.getElementById('notes').value})});document.getElementById('labelResult').textContent=JSON.stringify(d,null,2);document.getElementById('jobLabel').value=d.label.label_id;loadData()}catch(e){document.getElementById('labelResult').textContent=e.message}}
async function queueJob(){try{const d=await req('/api/jobs',{method:'POST',body:JSON.stringify({label_id:document.getElementById('jobLabel').value,title:document.getElementById('title').value,price:document.getElementById('price').value,subtitle:document.getElementById('subtitle').value})});document.getElementById('jobResult').textContent=JSON.stringify(d,null,2);loadData()}catch(e){document.getElementById('jobResult').textContent=e.message}}
refresh();loadData();
</script></body></html>"""
