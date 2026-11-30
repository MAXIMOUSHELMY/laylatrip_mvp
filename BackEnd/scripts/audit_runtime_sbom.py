"""Query OSV using only public package identifiers from the runtime SBOM."""

import json
import sys
import urllib.request
from pathlib import Path


def main() -> int:
    components = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))["components"]
    if not components:
        raise ValueError("Runtime SBOM is empty")
    request = urllib.request.Request(
        "https://api.osv.dev/v1/querybatch",
        data=json.dumps({"queries": [{"package": {"purl": c["purl"]}} for c in components]}).encode(),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=30) as response:
        results = json.load(response)["results"]
    if len(results) != len(components):
        raise ValueError("Incomplete OSV response")
    findings = [
        (component["purl"], advisory["id"])
        for component, result in zip(components, results)
        for advisory in result.get("vulns", [])
    ]
    for component, advisory in findings:
        print(f"{component}: {advisory}")
    print(f"Checked {len(components)} runtime components. Found {len(findings)} package/advisory pairs.")
    return 1 if findings else 0


if __name__ == "__main__":
    sys.exit(main())
