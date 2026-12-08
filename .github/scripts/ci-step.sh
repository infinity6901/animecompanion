#!/usr/bin/env bash
# ci-step.sh - run a named step, record PASS/FAIL, and keep going.
# Usage:
#   source .github/scripts/ci-step.sh
#   ci_step <id> "<description>" <command...>
#   ci_record <id> PASS|FAIL|NOT_RUN "<description>"
# Environment:
#   CI_FAIL_IF_LOG_MATCHES  - optional grep -E pattern; if matched, step FAILs

mkdir -p ci-status ci-logs

ci_record() {
  local id="$1" status="$2" desc="$3" rc="${4:-0}"
  printf '%s\t%s\t%s\t%s\n' "$id" "$status" "$rc" "$desc" > "ci-status/${id}.tsv"
  echo "[${status}] ${id}: ${desc}"
}

ci_step() {
  local id="$1"; shift
  local desc="$1"; shift
  local log="ci-logs/${id}.log"
  echo "::group::${desc}"
  set +e
  "$@" 2>&1 | tee "$log"
  local rc=${PIPESTATUS[0]}
  set -e
  echo "::endgroup::"
  if [ "$rc" -ne 0 ]; then
    ci_record "$id" FAIL "$desc (exit $rc)" "$rc"
    return 0
  fi
  if [ -n "${CI_FAIL_IF_LOG_MATCHES:-}" ] && grep -E "$CI_FAIL_IF_LOG_MATCHES" "$log" > /dev/null 2>&1; then
    ci_record "$id" FAIL "$desc (log matched: $CI_FAIL_IF_LOG_MATCHES)" 1
    return 0
  fi
  ci_record "$id" PASS "$desc" 0
  return 0
}
