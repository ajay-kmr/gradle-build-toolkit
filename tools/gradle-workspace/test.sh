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
called() { grep -qF -- "$1" "$CALLS"; }

wrapper() {
  mkdir -p "$1/gradle/wrapper"
  touch "$1/build.gradle" "$1/settings.gradle" "$1/gradle/wrapper/gradle-wrapper.jar"
  cat >"$1/gradlew" <<'GRADLEW'
#!/usr/bin/env bash
name=$(basename "$PWD")
echo "$name $*" >>"$CALLS"
[[ "$name" != "${FAIL_IN:-}" ]]
GRADLEW
  chmod +x "$1/gradlew"
}

workspace_conf() { printf '%s\n' "$@" >"$WS/workspace.conf"; }

mkdir -p "$(dirname "$TOOL")" "$WS/scripts"
cp "$SOURCE" "$TOOL"
wrapper "$TOOLKIT"
for name in bom core app checks; do wrapper "$WS/$name"; done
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
