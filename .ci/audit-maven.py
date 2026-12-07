#!/usr/bin/env python3
"""Query OSV only with public Maven coordinates. Report matches, not exploitability."""
import json
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

def call(queries):
    request = urllib.request.Request("https://api.osv.dev/v1/querybatch",
        data=json.dumps({"queries": queries}).encode(), headers={"Content-Type":"application/json"})
    for attempt in range(4):
        try:
            with urllib.request.urlopen(request, timeout=45) as response:
                results = json.load(response)["results"]
            if len(results) != len(queries):
                raise ValueError("Incomplete OSV batch")
            return results
        except (urllib.error.URLError, TimeoutError) as exc:
            if attempt == 3:
                raise
            time.sleep(2 ** attempt)

def scan(name, coordinates):
    if not coordinates:
        raise ValueError("Empty dependency inventory")
    findings = []
    for i in range(0, len(coordinates), 50):
        batch = coordinates[i:i+50]
        results = call([{"package":{"name": c["package"],"ecosystem":"Maven"},"version":c["version"]} for c in batch])
        for c, result in zip(batch, results):
            ids = sorted({v["id"] for v in result.get("vulns", [])})
            if result.get("next_page_token"):
                raise ValueError("OSV pagination not handled; refusing incomplete result")
            if ids:
                findings.append({**c, "advisories": ids})
    print(json.dumps({"inventory":name,"packages":len(coordinates),"matched_packages":len(findings),
                      "advisory_ids":len({v for f in findings for v in f["advisories"]}),
                      "findings":findings}, ensure_ascii=False), flush=True)
    return findings

baseline = json.loads(Path(sys.argv[1]).read_text())["dependencies"]
candidate = {}
for line in Path(sys.argv[2]).read_text().splitlines():
    match = re.search(r"^\s*[| +\\-]+([\w.-]+):([\w.-]+):jar:(?:([\w.-]+):)?([\w.+-]+):(compile|runtime|test|provided|system)\s*$",line)
    if match:
        g,a,_,v,scope=match.groups()
        candidate[g+":"+a+":"+v]={"package":g+":"+a,"version":v,"scope":scope}
if len(candidate)<30:
    raise ValueError("Unexpectedly small dependency graph")
scan("baseline",baseline)
scan("candidate",sorted(candidate.values(),key=lambda x:x["package"]))
print("OSV QUERY COMPLETE — advisory matches require applicability review; not a zero-CVE certification.")
