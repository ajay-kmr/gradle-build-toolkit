#!/usr/bin/env bash
# Tests gradle-workspace.sh in a temporary workspace. Stand-ins for the Gradle Wrapper write down how they are called.
set -euo pipefail

SOURCE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/gradle-workspace.sh"
WORK=$(cd "$(mktemp -d)" && pwd -P)
trap 'rm -rf "$WORK"' EXIT
unset "${!WORKSPACE_@}"
export CALLS="$WORK/calls"
TOOLKIT="$WORK/toolkit"
TOOL="$TOOLKIT/tools/gradle-workspace/gradle-workspace.sh"
WS="$WORK/my workspace"
FAILURES=0
OUTPUT=""
CODE=0

run() {
  : >"$CALLS"
  : >"$CALLS.ended"
  CODE=0
  OUTPUT=$(cd "$WS" && "$TOOL" "$@" 2>&1) || CODE=$?
}

# $1: what is tested, then the command that must succeed
check() {
  local name=$1
  shift
  if "$@"; then
    echo "ok      $name"
  else
    echo "FAILED  $name (exit code $CODE)"
    printf '%s\n' "$OUTPUT" | tail -15 | sed 's/^/        /'
    FAILURES=$((FAILURES + 1))
  fi
}

ok() { [[ $CODE -eq 0 ]]; }
fails_with() { [[ $CODE -ne 0 && "$OUTPUT" == *"$1"* ]]; }
prints() { [[ $CODE -eq 0 && "$OUTPUT" == *"$1"* ]]; }
calls_are() { [[ "$(sed -E "s/^([^ ]+ [^ ]+).*/\1/; s/^scripts .*/scripts/" "$CALLS" | paste -sd,)" == "$1" ]]; }
shows_row() { grep -qE -- "$1" <<<"$OUTPUT"; }
lacks() { ! grep -qF -- "$1" "$CALLS"; }
gone() { [[ -n "$1" ]] && ! kill -0 "$1" 2>/dev/null; }
# Pairs of names: the first ended before the second did
ended_before() {
  local first second
  while [[ $# -gt 0 ]]; do
    first=$(grep -nx -- "$1" "$CALLS.ended" | head -1 | cut -d: -f1)
    second=$(grep -nx -- "$2" "$CALLS.ended" | head -1 | cut -d: -f1)
    [[ -n "$first" && -n "$second" && $first -lt $second ]] || return 1
    shift 2
  done
}
called() { grep -qF -- "$1" "$CALLS"; }

wrapper() {
  mkdir -p "$1/gradle/wrapper"
  touch "$1/build.gradle" "$1/settings.gradle" "$1/gradle/wrapper/gradle-wrapper.jar"
  cat >"$1/gradlew" <<'GRADLEW'
#!/usr/bin/env bash
name=$(basename "$PWD")
echo "$name $*" >>"$CALLS"
# Runs for as long as another one that is to run at the same time has not started: at most 10 seconds
if [[ " ${MEET:-} " == *" $name "* ]]; then
  for other in $MEET; do
    for _ in {1..100}; do grep -q "^$other " "$CALLS" && break; sleep 0.1; done
    grep -q "^$other " "$CALLS" || exit 1
  done
fi
if [[ "$name" == "${HANG_IN:-}" ]]; then
  echo $$ >"$CALLS.pid"
  sleep 60
fi
[[ "$name" != "${SLOW_IN:-}" ]] || sleep 1
echo "$name" >>"$CALLS.ended"
[[ "$name" != "${FAIL_IN:-}" ]]
GRADLEW
  chmod +x "$1/gradlew"
}

# $1: repository, then the repositories it uses
uses() {
  local name=$1
  shift
  printf "implementation 'org.acme.tools:%s'\n" "$@" >"$WS/$name/build.gradle"
}

workspace_conf() { printf '%s\n' "$@" >"$WS/workspace.conf"; }

mkdir -p "$(dirname "$TOOL")" "$WS/scripts"
cp "$SOURCE" "$TOOL"
wrapper "$TOOLKIT"
for name in bom core app checks; do wrapper "$WS/$name"; done
uses app core
mkdir "$WS/docs"
printf '#!/usr/bin/env bash\necho "scripts $WORKSPACE_REPOSITORY" >>"$CALLS"\n' >"$WS/scripts/checks.sh"
chmod +x "$WS/scripts/checks.sh"
printf '%s\n' '# comment' 'bom bom' 'core library' 'app service' 'scripts script' 'checks checks' 'docs other' >"$WS/repositories.conf"
workspace_conf GROUP=org.acme.tools RUN_TASK=quarkusDev

run build
check "build succeeds" ok
check "build runs in order" calls_are "toolkit build,bom build,core build,app build,scripts,checks test"
check "the toolkit is published to the workspace" called "-PtoolkitPublishUrl=file://$WS/.repository"
check "checks are given the workspace" called "-PworkspaceDir=$WS"
check "scripts are given the local repository" called "scripts $WS/.repository"

FAIL_IN=core run build
check "build stops at the first failure" fails_with "core: './gradlew build publish' failed"
check "nothing runs after the failure" calls_are "toolkit build,bom build,core build"

mkdir -p "$WS/core/build/test-results/test" "$WS/core/build/test-results/fastTest"
echo '<testsuite name="a" tests="3" skipped="1" failures="0" errors="0">' |
  tee "$WS/core/build/test-results/test/TEST-a.xml" >"$WS/core/build/test-results/fastTest/TEST-a.xml"
run test
check "tests are counted once" shows_row "core +test +3 +2 +0 +1 "

WORKSPACE_JOBS=1 run build
check "one after another" calls_are "toolkit build,bom build,core build,app build,scripts,checks test"
check "one after another without shares of the test JVMs" lacks "testMaxParallelForks"
WORKSPACE_JOBS=0 run build
check "WORKSPACE_JOBS must be a number" fails_with "WORKSPACE_JOBS must be"

# Two libraries that do not need each other, and one that needs core only through one of them
cp "$WS/repositories.conf" "$WORK/repositories.conf"
for name in left right top; do wrapper "$WS/$name"; done
uses left core
uses right core
uses top left
uses app top right
printf '%s\n' 'bom bom' 'core library' 'left library' 'right library' 'top library' 'app service' 'checks checks' >"$WS/repositories.conf"
export WORKSPACE_JOBS=2
MEET="left right" run build
check "independent repositories run at the same time" ok
check "the others wait for what they need" ended_before core left core right left top top app right app app checks
check "the table has every step" prints "TOTAL (8 steps)"
check "repositories at the same time share the test JVMs" called "left build publish -PtestMaxParallelForks="
check "a repository that runs alone has all test JVMs" lacks "app build publish -PtestMaxParallelForks="
WORKSPACE_ONLY="core top" SLOW_IN=core run build
check "a need through a repository that is not selected counts" ended_before core top
WORKSPACE_TEST_FORKS=3 run test
check "WORKSPACE_TEST_FORKS wins over the share" lacks "-PtestMaxParallelForks=1"
MEET="left right" FAIL_IN=left SLOW_IN=right run build
check "a failure at the same time fails the build" fails_with "failed: left. Stopping."
check "what runs is finished after a failure" grep -qx right "$CALLS.ended"
check "nothing starts after a failure" lacks "app build"
check "the output of the failure is shown" fails_with "left: './gradlew build publish' failed"
MEET="bom core left right top app checks" WORKSPACE_JOBS=7 run clean
check "clean needs no order" ok

# Interrupted: what was started is ended too
: >"$CALLS"
rm -f "$WORK/calls.pid"
(cd "$WS" && HANG_IN=left exec "$TOOL" build) >"$WORK/interrupted" 2>&1 &
script=$!
for _ in {1..100}; do [[ -s "$CALLS.pid" ]] && break; sleep 0.1; done
kill -TERM "$script"
CODE=0
wait "$script" || CODE=$?
OUTPUT=$(cat "$WORK/interrupted")
check "an interrupted build fails" fails_with "Interrupted"
check "an interrupted build leaves nothing running" gone "$(cat "$CALLS.pid")"
unset WORKSPACE_JOBS
uses app core
mv "$WORK/repositories.conf" "$WS/repositories.conf"

run run
check "run uses RUN_TASK" called "app quarkusDev"
check "run publishes missing libraries" called "core assemble publish"

mkdir -p "$WS/.repository/org/acme/tools/core/1" "$WS/.repository/org/acme/tools/bom/1"
touch "$WS/.repository/org/acme/tools/core/1/core-1.jar" "$WS/.repository/org/acme/tools/bom/1/bom-1.pom"
run run
check "published libraries are found under GROUP" calls_are "toolkit publish,app quarkusDev"

WORKSPACE_ONLY=core run test
check "WORKSPACE_ONLY selects" calls_are "toolkit publish,core test"
WORKSPACE_TEST_FORKS=3 run test
check "WORKSPACE_TEST_FORKS is passed on" called "-PtestMaxParallelForks=3"

run exec sh -c 'echo "<$WORKSPACE_NAME {name}>"'
check "exec gives the name" prints "<docs docs>"

run config set WORKSPACE_ONLY bom
check "config set writes to the workspace" test -f "$WS/workspace.local.conf"
run test
check "a kept setting is used" calls_are "toolkit publish,bom check"
WORKSPACE_ONLY=core run test
check "the environment wins" calls_are "toolkit publish,core test"
run config unset WORKSPACE_ONLY

OUTPUT=$(cd "$WS/core" && "$TOOL" config 2>&1) && CODE=0 || CODE=$?
check "the workspace is found from a repository" prints "$WS/repositories.conf"
OUTPUT=$(cd "$WORK" && "$TOOL" clean-all 2>&1) && CODE=0 || CODE=$?
check "no workspace is an error" fails_with "no workspace.conf"
OUTPUT=$(cd "$WORK" && "$TOOL" help 2>&1) && CODE=0 || CODE=$?
check "help works without a workspace" prints "Usage: gradle-workspace.sh"

for unsafe in "" . .. / /tmp ../toolkit core .git .GIT .repository/x; do
  workspace_conf GROUP=org.acme.tools "LOCAL_REPOSITORY=$unsafe"
  run clean-all
  check "clean-all refuses LOCAL_REPOSITORY='$unsafe'" fails_with "LOCAL_REPOSITORY must be"
done
workspace_conf GROUP=org.acme.tools LOCAL_REPOSITORY=.link
ln -s "$WS/core" "$WS/.link"
run clean-all
check "clean-all refuses a symbolic link" fails_with "must not be a symbolic link"
check "nothing was deleted" test -d "$WS/core" -a -d "$WS/.repository" -a -d "$TOOLKIT"

workspace_conf LOCAL_REPOSITORY=.repository
run status
check "GROUP is required" fails_with "GROUP must be"

workspace_conf GROUP=org.acme.tools
run clean-all
check "clean-all deletes the local repository" test ! -e "$WS/.repository"

printf '%s\n' 'core library' 'checks checks' >"$WS/repositories.conf"
run build
check "build works without a service" ok
run check
check "check works without a service" calls_are "toolkit publish,checks test"
run run
check "run needs a service" fails_with "lists no service to run"

echo
[[ $FAILURES -eq 0 ]] || { echo "$FAILURES tests failed"; exit 1; }
echo "All tests passed"
