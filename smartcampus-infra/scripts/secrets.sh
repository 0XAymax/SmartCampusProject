#!/usr/bin/env bash
set -euo pipefail

root_dir="$(cd "$(dirname "$0")/.." && pwd)"
env_file="${root_dir}/.env"

if [[ ! -f "$env_file" ]]; then
  echo "Missing .env; copy .env.example and fill in the values." >&2
  exit 1
fi

set -a
source "$env_file"
set +a

exec python3 "${root_dir}/scripts/secrets.py" "$root_dir" "$@"
