#!/usr/bin/env bash
set -euo pipefail

mkdir -p target

echo ">>> Installing RWA dependencies"
(cd RWA && GIT_CEILING_DIRECTORIES="$(pwd)/.." npm ci --legacy-peer-deps --no-audit --no-fund)

echo ">>> Clearing previous Maven test outputs"
mvn -B -ntp clean
mkdir -p target

echo ">>> Starting RWA application"
(cd RWA && exec setsid npm start) > target/app.log 2>&1 &
APP_PID=$!

stop_app() {
  kill -TERM -- "-${APP_PID}" 2>/dev/null || true
}
trap stop_app EXIT

wait_for() {
  local url=$1
  for _ in $(seq 1 120); do
    if curl --silent --output /dev/null "$url"; then
      echo "Ready: $url"
      return 0
    fi
    sleep 2
  done
  echo "Timed out waiting for $url" >&2
  tail -n 50 target/app.log >&2
  return 1
}

wait_for http://localhost:3001
wait_for http://localhost:3000

echo ">>> Installing Playwright Chromium"
mvn -B -ntp exec:java \
  -Dexec.mainClass=com.microsoft.playwright.CLI \
  -Dexec.args="install --with-deps chromium"

echo ">>> Running Cucumber scenarios"
test_rc=0
mvn -B -ntp -Pcucumber-ci test -Dheadless=true || test_rc=$?

echo ">>> Generating the Allure report"
allure generate target/allure-results -o target/allure-report --clean --single-file

exit "$test_rc"
