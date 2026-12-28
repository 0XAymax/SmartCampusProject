#!/usr/bin/env python3
"""Restart workloads only when their image, ConfigMap or Secret changes."""

import hashlib
import json
import os
import subprocess

context = os.environ.get("KUBE_CONTEXT", "kind-smartcampus")
kubectl = ["kubectl", "--context", context, "-n", "smartcampus"]
annotation = "smartcampus.local/inputs-sha256"


def get(kind, name):
    return json.loads(subprocess.check_output(kubectl + ["get", kind, name, "-o", "json"]))


def update(kind, name, image=None):
    config = get("configmap", name + "-config")
    secret = get("secret", name + "-secret")
    inputs = {"config": config.get("data", {}), "secret": secret.get("data", {})}
    if image:
        inputs["image"] = subprocess.check_output(
            ["docker", "image", "inspect", "--format", "{{.Id}}", image], text=True
        ).strip()
    digest = hashlib.sha256(json.dumps(inputs, sort_keys=True).encode()).hexdigest()
    workload = get(kind, name)
    annotations = workload.get("spec", {}).get("template", {}).get("metadata", {}).get("annotations", {})
    if annotations.get(annotation) == digest:
        print(f"{kind}/{name} inputs unchanged")
        return
    patch = {"spec": {"template": {"metadata": {"annotations": {annotation: digest}}}}}
    subprocess.run(kubectl + ["patch", kind, name, "--type=merge", "-p", json.dumps(patch)], check=True)


update("statefulset", "postgres")
update("deployment", "backend", "smartcampus/backend:latest")
update("deployment", "frontend", "smartcampus/frontend:latest")
