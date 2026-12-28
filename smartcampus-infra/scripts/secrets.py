#!/usr/bin/env python3
"""Apply Secret templates without writing their values to disk."""

import json
import os
from pathlib import Path
import re
import subprocess
import sys

root = Path(sys.argv[1])
context = os.environ.get("KUBE_CONTEXT", "kind-smartcampus")
templates = sorted((root / "k8s").glob("*/secret.yaml"))
pattern = re.compile(r"([\"'])\$\{([A-Za-z_][A-Za-z0-9_]*)\}\1")
required = set()
sources = []

if {path.parent.name for path in templates} != {"backend", "frontend", "postgres"}:
    sys.exit("Expected backend, frontend and postgres Secret templates.")

for template in templates:
    source = template.read_text()
    if "${" in pattern.sub("", source):
        sys.exit(f"Unsupported placeholder in {template.relative_to(root)}")
    variables = pattern.findall(source)
    required.update(name for _, name in variables)
    sources.append((template, source))

missing = sorted(name for name in required if not os.environ.get(name))
if missing:
    sys.exit("Missing values in .env: " + ", ".join(missing))
if os.environ.get("POSTGRES_PASSWORD") != os.environ.get("DB_PASSWORD"):
    sys.exit("POSTGRES_PASSWORD and DB_PASSWORD must match.")

rendered = []
for template, source in sources:
    output = pattern.sub(lambda match: json.dumps(os.environ[match.group(2)]), source)
    rendered.append(output)

if sys.argv[2:] == ["--check"]:
    print("Secret templates and .env are valid.")
    sys.exit(0)
if sys.argv[2:]:
    sys.exit("Usage: secrets.sh [--check]")

kubectl = ["kubectl", "--context", context]
subprocess.run(kubectl + ["apply", "-f", str(root / "k8s/namespace/namespace.yaml")], check=True)
for output in rendered:
    subprocess.run(kubectl + ["apply", "-f", "-"], input=output, text=True, check=True)
