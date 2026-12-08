#!/usr/bin/env bash
set -euo pipefail
OUT_DIR="${1:-static-review}"
mkdir -p "$OUT_DIR"
REPORT="$OUT_DIR/static-review.txt"
: > "$REPORT"

echo "# Static review hints (informational)" | tee -a "$REPORT"
echo "Generated: $(date -u +%Y-%m-%dT%H:%M:%SZ)" | tee -a "$REPORT"
echo | tee -a "$REPORT"

echo "## Potentially risky API usage" | tee -a "$REPORT"
# Heuristic grep only - informational, never a pass/fail gate.
PATTERN='(AsyncTask|Thread\.sleep\(|System\.gc\(|runBlocking\s*\{|GlobalScope\b|StrictMode\.permit)'
if grep -RInE "$PATTERN" app/src/main/java 2>/dev/null | tee -a "$REPORT"; then
  echo | tee -a "$REPORT"
  echo "Review the matches above manually." | tee -a "$REPORT"
else
  echo "No matches for heuristic patterns." | tee -a "$REPORT"
fi

echo | tee -a "$REPORT"
echo "## TODO/FIXME markers" | tee -a "$REPORT"
if grep -RInE '\b(TODO|FIXME)\b' app/src/main/java 2>/dev/null | head -200 | tee -a "$REPORT"; then
  true
else
  echo "None." | tee -a "$REPORT"
fi

echo | tee -a "$REPORT"
echo "Done (informational only)." | tee -a "$REPORT"
