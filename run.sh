#!/bin/bash
# ─────────────────────────────────────────────────────────────
#  Atomic Tracker — startup script
#  Usage:  ./run.sh [api-key]
#
#  If you pass an API key as argument it will be set for this
#  session. Otherwise the value in application.properties is used.
# ─────────────────────────────────────────────────────────────

if [ -n "$1" ]; then
  export ANTHROPIC_API_KEY="$1"
  echo "Using API key from argument."
fi

echo "Starting Atomic Tracker on http://localhost:8080 ..."
mvn spring-boot:run
