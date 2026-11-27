#!/usr/bin/env python3
"""CVE-Scan der App-Dependencies gegen OSV (api.osv.dev) – kostenlos, ohne API-Key.

Nutzt: ./gradlew :app:dependencies --configuration releaseRuntimeClasspath  ->  OSV /v1/querybatch.
Exit-Code 1, wenn CVEs gefunden werden (als CI-Gate nutzbar). Lokal: python3 scripts/osv-scan.py
"""
import json
import re
import subprocess
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

out = subprocess.run(
    ["./gradlew", ":app:dependencies", "--configuration", "releaseRuntimeClasspath", "--console=plain"],
    cwd=ROOT, capture_output=True, text=True,
).stdout

deps = {}
for m in re.finditer(r"([a-zA-Z0-9._-]+:[a-zA-Z0-9._-]+):([^\s]+)(?:\s+->\s+([^\s]+))?", out):
    ga, v, v2 = m.group(1), m.group(2), m.group(3)
    if v.startswith("FAILED") or ga.startswith("project"):
        continue
    deps[ga] = v2 or v  # bei Versionskonflikt die aufgelöste Version nehmen

print(f"{len(deps)} Dependencies gefunden")
queries = [{"package": {"name": ga, "ecosystem": "Maven"}, "version": v} for ga, v in sorted(deps.items())]
req = urllib.request.Request(
    "https://api.osv.dev/v1/querybatch",
    data=json.dumps({"queries": queries}).encode(),
    headers={"Content-Type": "application/json"},
)
with urllib.request.urlopen(req, timeout=60) as r:
    results = json.load(r)["results"]

total = 0
for q, res in zip(queries, results):
    vulns = res.get("vulns", [])
    if vulns:
        total += len(vulns)
        sev = sorted({v.get("database_specific", {}).get("severity", "?") for v in vulns})
        ids = [v["id"] for v in vulns]
        print(f"⚠ {q['package']['name']}:{q['version']} -> {len(vulns)} CVE {sev} {ids[:8]}")
print(f"== gesamt: {total} bekannte CVEs in {len(deps)} Dependencies ==")
sys.exit(1 if total else 0)
