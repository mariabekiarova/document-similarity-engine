#!/usr/bin/env bash
set -euo pipefail

scanner=${1:-gitleaks}
cd "$(git rev-parse --show-toplevel)"
if [[ $(git rev-parse --is-shallow-repository) != false ]]; then
  echo 'Full history required for secret detection' >&2
  exit 1
fi
git rev-parse --verify HEAD
export_dir=$(mktemp -d)
git checkout-index --all --prefix="$export_dir/"
test -s "$export_dir/pom.xml"

scan() {
  local status messages
  # Treat scanner warnings (including incomplete reads) as a failed check.
  if messages=$("$scanner" "$@" --redact=100 --no-banner --no-color --exit-code 23 2>&1); then
    if [[ "$messages" =~ (WRN|ERR|FTL) || "$messages" != *"no leaks found"* ||
          ! "$messages" =~ scanned\ ~[1-9][0-9]*\ bytes ]]; then
      echo 'Gitleaks warned or did not confirm a complete nonempty scan.' >&2
      exit 1
    fi
    echo "Completed Gitleaks $1 scan"
  else
    status=$?
    if [[ $status == 23 ]]; then
      echo 'Gitleaks detected potential credentials. Review locally with redaction.' >&2
    else
      echo "Gitleaks execution failed (exit $status)" >&2
    fi
    exit "$status"
  fi
}

scan dir .
scan dir "$export_dir"
scan git --log-opts="--all --full-history HEAD" .
echo 'Gitleaks completed working directory, index and history checks.'
