#!/usr/bin/env bash
# Builds, tests and runs the Gradle repositories of a workspace in dependency order, and runs a Git command in all of them.
# The Gradle Build Toolkit comes first: every repository takes its plugins from the workspace's local repository.
# What belongs to a project is in its workspace.conf and repositories.conf: see README.md.
set -euo pipefail

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

# The toolkit is the one this script is in.
SCRIPT_DIR="$(cd "$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")" && pwd)"
TOOLKIT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"
TOOLKIT_NAME="gradle-build-toolkit"
TOOLKIT_GROUP_PATH="dev/gradle/toolkit"
# The name in the help text: that of the project's own script, if it has one that calls this
COMMAND_NAME=${WORKSPACE_COMMAND:-$(basename "$0")}

# The options before the command. --workspace: the directory that holds the repositories. --config: the directory of
# workspace.conf and repositories.conf. One that is missing is the same as the other.
ROOT=""
CONFIG_DIR=""
while [[ "${1:-}" == --workspace || "${1:-}" == --config ]]; do
  [[ $# -ge 2 ]] || fail "$1 needs a directory"
  [[ -d "$2" ]] || fail "$1: directory not found: $2"
  if [[ $1 == --workspace ]]; then ROOT="$(cd "$2" && pwd)"; else CONFIG_DIR="$(cd "$2" && pwd)"; fi
  shift 2
done
# Without both: the nearest directory with a workspace.conf, from the current one upwards
if [[ -z "$ROOT$CONFIG_DIR" ]]; then
  directory=$PWD
  while [[ ! -f "$directory/workspace.conf" && "$directory" != / ]]; do
    directory=$(dirname "$directory")
  done
  [[ ! -f "$directory/workspace.conf" ]] || ROOT=$directory
fi
ROOT=${ROOT:-$CONFIG_DIR}
CONFIG_DIR=${CONFIG_DIR:-$ROOT}
CONF="$CONFIG_DIR/repositories.conf"
WORKSPACE_CONFIG="$CONFIG_DIR/workspace.conf"

# The project's values, from workspace.conf
GROUP=""
GROUP_PATH=""
LOCAL_REPOSITORY_NAME=".repository"
RUN_TASK="bootRun"

# Reads workspace.conf: lines of NAME=value. It is not run as a script.
load_workspace_config() {
  [[ -n "$CONFIG_DIR" ]] || fail "no workspace.conf in this directory or above it. Go to a workspace, or use --workspace and --config."
  [[ -f "$WORKSPACE_CONFIG" ]] || fail "workspace configuration not found: $WORKSPACE_CONFIG"
  local key value
  while IFS='=' read -r key value || [[ -n "$key" ]]; do
    [[ -z "$key" || "$key" == \#* ]] && continue
    case $key in
      GROUP) GROUP=$value ;;
      LOCAL_REPOSITORY) LOCAL_REPOSITORY_NAME=$value ;;
      RUN_TASK) RUN_TASK=$value ;;
      *) fail "$WORKSPACE_CONFIG: unknown name '$key'. The names are: GROUP, LOCAL_REPOSITORY, RUN_TASK." ;;
    esac
  done <"$WORKSPACE_CONFIG"
  [[ "$GROUP" =~ ^[A-Za-z0-9_-]+(\.[A-Za-z0-9_-]+)*$ ]] || fail "$WORKSPACE_CONFIG: GROUP must be the Maven group of the repositories, such as com.example, not '$GROUP'"
  [[ "$RUN_TASK" =~ ^[A-Za-z0-9:_-]+$ ]] || fail "$WORKSPACE_CONFIG: RUN_TASK must be one Gradle task, not '$RUN_TASK'"
  # 'clean-all' deletes this directory, so it can be neither the workspace, nor outside it, nor a repository
  [[ "$LOCAL_REPOSITORY_NAME" =~ ^\.[A-Za-z0-9_-]+$ && "${LOCAL_REPOSITORY_NAME,,}" != .git ]] ||
    fail "$WORKSPACE_CONFIG: LOCAL_REPOSITORY must be a hidden directory directly in the workspace, such as .repository, not '$LOCAL_REPOSITORY_NAME'"
  GROUP_PATH=${GROUP//.//}
  LOCAL_REPOSITORY="$ROOT/$LOCAL_REPOSITORY_NAME"
  [[ ! -L "$LOCAL_REPOSITORY" ]] || fail "$LOCAL_REPOSITORY must not be a symbolic link"
}
# For the help text, which is also shown outside a workspace
LOCAL_REPOSITORY="${ROOT:+$ROOT/}$LOCAL_REPOSITORY_NAME"

# The settings a user can keep for every run (see 'config set'), in a file next to workspace.conf that Git should
# ignore, so that each checkout has its own. Each is also an environment variable, and the environment wins over the file.
SETTINGS=(WORKSPACE_TOOLKIT_DIR WORKSPACE_ONLY WORKSPACE_GIT_URL WORKSPACE_TEST_FORKS JAVA_HOME)
USER_CONFIG="${CONFIG_DIR:+$CONFIG_DIR/}workspace.local.conf"

known_setting() {
  local setting
  for setting in "${SETTINGS[@]}"; do
    [[ "$setting" == "$1" ]] && return 0
  done
  return 1
}

# Reads the user's file: lines of NAME=value. It is not run as a script. Sets SOURCE_<NAME> to where a value is from.
load_user_config() {
  local key value
  for key in "${SETTINGS[@]}"; do
    printf -v "SOURCE_$key" '%s' ""
    [[ -z "${!key:-}" ]] || printf -v "SOURCE_$key" '%s' "environment"
  done
  [[ -n "$CONFIG_DIR" && -f "$USER_CONFIG" ]] || return 0
  while IFS='=' read -r key value || [[ -n "$key" ]]; do
    [[ -z "$key" || "$key" == \#* ]] && continue
    if ! known_setting "$key"; then
      echo "WARNING: $USER_CONFIG: unknown setting '$key' is ignored" >&2
      continue
    fi
    [[ -z "${!key:-}" ]] || continue
    export "$key=$value"
    printf -v "SOURCE_$key" '%s' "$USER_CONFIG"
  done <"$USER_CONFIG"
}
load_user_config

VERBOSE=0
GRADLE_ARGS=()
NAMES=()
TYPES=()

# One row per step that ran, for the summary table printed at the end.
SUMMARY=1
STEP_LABEL=""
STEP_BEGAN=0
STEP_MARKER=""
STEP_LOG=""
ROW_NAME=()
ROW_STEP=()
ROW_TESTS=()
ROW_PASSED=()
ROW_FAILED=()
ROW_SKIPPED=()
ROW_SECONDS=()
ROW_STATUS=()
ROW_NOTE=()
# The findings of the static analysis and the coverage, for the steps that run them; empty for the others.
ROW_CHECKSTYLE=()
ROW_PMD=()
ROW_SPOTBUGS=()
ROW_COVERAGE=()

usage() {
  cat <<USAGE
Usage: $COMMAND_NAME <command> [-v|--verbose] [--fresh] [Gradle arguments]
       $COMMAND_NAME config set <NAME> <value>
       $COMMAND_NAME config unset <NAME>
       $COMMAND_NAME git clone [<base URL>] [git clone options]
       $COMMAND_NAME git <any Git command and its arguments>
       $COMMAND_NAME exec <any command and its arguments>

Before the command: --workspace <directory of the repositories> and --config <directory of workspace.conf>. Without
them, the workspace is the nearest directory with a workspace.conf, from the current one upwards.

Commands:
  build       Build and publish the Gradle Build Toolkit, then the BOM and the libraries in dependency order, then the service, then run the checks
  test        Publish the toolkit, then run the tests of all repositories, then the checks
  clean       Clean the service and all libraries (not the toolkit)
  run         Publish the toolkit, the BOM and any library that is not in the local repository yet, then run the service
  build-all   Build every repository in repositories.conf, including the service
  test-all    Publish the toolkit, then run the tests of every repository in repositories.conf
  clean-all   Clean every repository and delete the local repository ($LOCAL_REPOSITORY)
  check       Publish the toolkit, then run only the checks: the repositories of type 'checks' (over the whole workspace) and 'script' (their own checks.sh)
  status      Show branch, working tree and build configuration of each repository
  config      Show the settings this run would use: directories, settings, Gradle arguments
  config set <NAME> <value>   Keep a setting for every run from this checkout, in $USER_CONFIG (not committed)
  config unset <NAME>         Remove a setting from that file
  git clone [<base URL>]      Clone every repository that is not in the workspace yet, from <base URL>/<name>.git.
                              Without the URL: WORKSPACE_GIT_URL
  git <command> [arguments]   Run 'git <command> [arguments]' in every repository, for example pull, push, fetch,
                              switch <branch>, switch -c <new branch>. {name} in an argument is the repository's name.
  exec <command> [arguments]  Run any command in the directory of every repository, for example ls, ./gradlew tasks,
                              sh -c '<a line of shell>'. {name} in an argument is the repository's name.
  help        Show this text

Options:
  -v, --verbose   Print each command before it runs
  --fresh         Run every Gradle task again and take nothing from the build cache, in the toolkit too
                  (passes --no-build-cache --rerun-tasks to Gradle)
  Other arguments are passed to Gradle, for example --info, --offline or -PtestHeap=2g.

Settings (${SETTINGS[*]}), each an environment variable for one run, or kept with
'config set' for every run. The environment wins over the kept value.
  WORKSPACE_ONLY         Space-separated repository names: run the command for these only
  WORKSPACE_TOOLKIT_DIR  The Gradle Build Toolkit, for a project's own script that looks for this one. This script uses
                         the toolkit it is in: $TOOLKIT_DIR
  WORKSPACE_GIT_URL      Where 'git clone' finds the repositories, without the name: git@github.com:<owner>
  WORKSPACE_TEST_FORKS   How many JVMs run the tests of a repository at the same time (passes
                         -PtestMaxParallelForks=<number> to Gradle). Without it: half the processors, here $(($(nproc) / 2 > 0 ? $(nproc) / 2 : 1)) of $(nproc).
                         Each JVM may take the heap in testHeap of gradle.properties.
  JAVA_HOME              The JDK that runs Gradle

The toolkit comes first in every command. 'build' builds it with its tests and publishes it, unless WORKSPACE_ONLY is
set. 'test', 'test-all', 'check' and 'run', and 'build' with WORKSPACE_ONLY, publish it again without its tests.
'clean' and 'clean-all' publish it only if it is not in the local repository yet.

'git' goes through every repository in repositories.conf, also those that are not built, and does not stop at a
failure: it ends with a table of what happened in each, and fails if any failed. It does not include the toolkit.
  pull, push, fetch   A repository without a remote is skipped. So is 'pull' on a branch without an upstream.
  push                Without arguments, a branch that has no upstream yet is pushed with '-u <remote> HEAD'.

'exec' goes through the same repositories in the same way, with any command: it runs in the repository's directory,
with WORKSPACE_NAME set to the repository's name. A repository that is not in the workspace is skipped.

Examples:
  $COMMAND_NAME build
  $COMMAND_NAME build --info
  $COMMAND_NAME build --fresh
  $COMMAND_NAME test -v
  WORKSPACE_ONLY="my-library" $COMMAND_NAME test
  $COMMAND_NAME run --args='--server.port=9090'
  $COMMAND_NAME config set WORKSPACE_TOOLKIT_DIR /path/to/gradle-build-toolkit
  WORKSPACE_TEST_FORKS=4 $COMMAND_NAME test
  $COMMAND_NAME config set WORKSPACE_TEST_FORKS 4
  $COMMAND_NAME git clone git@github.com:<owner>
  $COMMAND_NAME git pull
  $COMMAND_NAME git switch -c feature/x
  $COMMAND_NAME git switch main
  $COMMAND_NAME git push
  $COMMAND_NAME git remote add origin 'git@github.com:<owner>/{name}.git'
  $COMMAND_NAME exec ls -la
  $COMMAND_NAME exec sh -c 'echo "\$WORKSPACE_NAME: \$(git log --oneline | wc -l) commits"'
USAGE
}

banner() {
  STEP_LABEL=${1%% *}
  echo
  echo "==> [$1] $2"
}

step_begin() {
  [[ -n "$STEP_MARKER" ]] || STEP_MARKER=$(mktemp)
  [[ -n "$STEP_LOG" ]] || STEP_LOG=$(mktemp)
  touch "$STEP_MARKER"
  : >"$STEP_LOG"
  STEP_BEGAN=$SECONDS
}

# $1: repository, $2: OK or FAILED, $3 $4 $5: tests run, failed and skipped ('-' when the step runs no tests), $6: note,
# $7: what quality_counts printed, for a step that runs the static analysis
step_end() {
  local checkstyle="" pmd="" spotbugs="" coverage=""
  [[ -z "${7:-}" ]] || read -r checkstyle pmd spotbugs coverage <<<"$7"
  ROW_CHECKSTYLE+=("$checkstyle")
  ROW_PMD+=("$pmd")
  ROW_SPOTBUGS+=("$spotbugs")
  ROW_COVERAGE+=("$coverage")
  local tests=$3 failed=$4 skipped=$5 passed=-
  [[ "$tests" == - ]] || passed=$((tests - failed - skipped))
  ROW_NAME+=("$1")
  ROW_STEP+=("$STEP_LABEL")
  ROW_STATUS+=("$2")
  ROW_TESTS+=("$tests")
  ROW_PASSED+=("$passed")
  ROW_FAILED+=("$failed")
  ROW_SKIPPED+=("$skipped")
  ROW_SECONDS+=($((SECONDS - STEP_BEGAN)))
  ROW_NOTE+=("${6:-}")
}

# Reads the JUnit XML reports Gradle writes below $1/build/test-results.
# $2: 'fresh' counts only the reports written since step_begin. Prints: reports tests failed skipped
junit_counts() {
  local results="$1/build/test-results" newer=()
  [[ -d "$results" ]] || { echo "0 0 0 0"; return; }
  [[ "${2:-}" == fresh ]] && newer=(-newer "$STEP_MARKER")
  find "$results" -name 'TEST-*.xml' "${newer[@]}" -exec cat {} + | junit_sum
}

# The same for the toolkit, which has one build directory per module.
toolkit_junit_counts() {
  local newer=()
  [[ "${1:-}" == fresh ]] && newer=(-newer "$STEP_MARKER")
  find "$TOOLKIT_DIR" \( -name .gradle -o -name .git \) -prune -o \
    -path '*/build/test-results/*' -name 'TEST-*.xml' "${newer[@]}" -exec cat {} + | junit_sum
}

# Adds up the JUnit XML reports on standard input. Prints: reports tests failed skipped
junit_sum() {
  awk '
    function attribute(name,   text) {
      if (!match($0, " " name "=\"[0-9]+\"")) return 0
      text = substr($0, RSTART, RLENGTH)
      gsub(/[^0-9]/, "", text)
      return text + 0
    }
    /<testsuite / {
      reports++
      tests += attribute("tests")
      failed += attribute("failures") + attribute("errors")
      skipped += attribute("skipped")
    }
    END { print reports + 0, tests + 0, failed + 0, skipped + 0 }'
}

# Prints the reports named $2 in the directory $1. $3: 'fresh' leaves out those written before step_begin.
report_files() {
  local newer=()
  [[ -d "$1" ]] || return 0
  [[ "${3:-}" == fresh ]] && newer=(-newer "$STEP_MARKER")
  find "$1" -maxdepth 1 -name "$2" "${newer[@]}"
}

# Prints how often the text $1 occurs in the files named on standard input, or '-' when there is no file.
occurrences() {
  local files
  mapfile -t files
  if [[ ${#files[@]} -eq 0 ]]; then
    echo -
  else
    cat "${files[@]}" | { grep -o -- "$1" || true; } | wc -l
  fi
}

# Reads the reports of Checkstyle, PMD, SpotBugs and JaCoCo below $1/build/reports. $2: 'fresh', as in report_files.
# Prints: Checkstyle findings, PMD findings, SpotBugs findings, line coverage. '-' where there is no report.
quality_counts() {
  local reports="$1/build/reports" fresh=${2:-} checkstyle pmd spotbugs=- coverage=- files
  checkstyle=$(report_files "$reports/checkstyle" '*.xml' "$fresh" | occurrences '<error ')
  pmd=$(report_files "$reports/pmd" '*.xml' "$fresh" | occurrences '<violation ')
  # SpotBugs writes HTML only: the number is in the cell after 'Total Warnings'
  mapfile -t files < <(report_files "$reports/spotbugs" '*.html' "$fresh")
  if [[ ${#files[@]} -gt 0 ]]; then
    spotbugs=$(awk '
      FNR == 1 { seen = 0 }
      /Total Warnings/ { seen = 1; next }
      seen && match($0, /<b>[0-9]+<\/b>/) { total += substr($0, RSTART + 3, RLENGTH - 7); found = 1; seen = 0 }
      END { if (found) print total + 0; else print "-" }' "${files[@]}")
  fi
  # the last LINE counter of the JaCoCo report is the one of the whole repository
  mapfile -t files < <(report_files "$reports/jacoco/test" 'jacocoTestReport.xml' "$fresh")
  if [[ ${#files[@]} -gt 0 ]]; then
    coverage=$({ grep -o 'counter type="LINE" missed="[0-9]*" covered="[0-9]*"' "${files[0]}" || true; } | tail -1 |
      awk -F'"' 'NF { if ($4 + $6 > 0) printf "%.1f%%", 100 * $6 / ($4 + $6); else printf "-"; shown = 1 } END { if (!shown) printf "-" }')
  fi
  echo "$checkstyle $pmd $spotbugs $coverage"
}

# Reads what Python unittest printed into $STEP_LOG. Prints: tests failed skipped
unittest_counts() {
  awk '
    function number(name,   text) {
      if (!match($0, name "=[0-9]+")) return 0
      text = substr($0, RSTART, RLENGTH)
      gsub(/[^0-9]/, "", text)
      return text + 0
    }
    /^Ran [0-9]+ tests? in / { tests += $2 }
    /^(OK|FAILED) \(/ {
      gsub(/expected failures=[0-9]+/, "")
      failed += number("failures") + number("errors") + number("unexpected successes")
      skipped += number("skipped")
    }
    END { print tests + 0, failed + 0, skipped + 0 }' "$STEP_LOG"
}

duration() {
  if [[ $1 -ge 60 ]]; then
    printf '%dm%02ds' $(($1 / 60)) $(($1 % 60))
  else
    printf '%ds' "$1"
  fi
}

# The second table: the findings of the static analysis and the line coverage, of the steps that ran them.
quality_summary() {
  local i rows=0 checkstyle=0 pmd=0 spotbugs=0
  local format='%-34s %-8s %10s %7s %9s %9s\n'
  local line="------------------------------------------------------------------------------------"
  for i in "${!ROW_NAME[@]}"; do
    [[ -n "${ROW_CHECKSTYLE[$i]}" ]] && rows=$((rows + 1))
  done
  [[ $rows -gt 0 ]] || return 0
  echo
  echo "Code quality (findings, and the lines the tests cover)"
  echo "$line"
  # shellcheck disable=SC2059
  printf "$format" REPOSITORY STEP CHECKSTYLE PMD SPOTBUGS COVERAGE
  echo "$line"
  for i in "${!ROW_NAME[@]}"; do
    [[ -n "${ROW_CHECKSTYLE[$i]}" ]] || continue
    [[ ${ROW_CHECKSTYLE[$i]} == - ]] || checkstyle=$((checkstyle + ROW_CHECKSTYLE[i]))
    [[ ${ROW_PMD[$i]} == - ]] || pmd=$((pmd + ROW_PMD[i]))
    [[ ${ROW_SPOTBUGS[$i]} == - ]] || spotbugs=$((spotbugs + ROW_SPOTBUGS[i]))
    # shellcheck disable=SC2059
    printf "$format" "${ROW_NAME[$i]}" "${ROW_STEP[$i]}" "${ROW_CHECKSTYLE[$i]}" "${ROW_PMD[$i]}" "${ROW_SPOTBUGS[$i]}" "${ROW_COVERAGE[$i]}"
  done
  echo "$line"
  # shellcheck disable=SC2059
  printf "$format" "TOTAL ($rows steps)" "" "$checkstyle" "$pmd" "$spotbugs" ""
  echo "$line"
}

# Runs when the script ends, also after a failure: the table of all steps and the overall status.
summary() {
  local code=$?
  rm -f "$STEP_MARKER" "$STEP_LOG"
  [[ $SUMMARY -eq 1 && ${#ROW_NAME[@]} -gt 0 ]] || return 0
  local i tests=0 passed=0 failed=0 skipped=0 seconds=0 failed_steps=0 red="" green="" plain="" colour status
  if [[ -t 1 ]]; then
    red=$'\e[31m' green=$'\e[32m' plain=$'\e[0m'
  fi
  local format='%-34s %-8s %7s %7s %7s %7s %8s  %s\n'
  local line="------------------------------------------------------------------------------------------------"
  echo
  echo "Summary"
  echo "$line"
  # shellcheck disable=SC2059
  printf "$format" REPOSITORY STEP TESTS PASSED FAILED SKIPPED TIME STATUS
  echo "$line"
  for i in "${!ROW_NAME[@]}"; do
    colour=$green
    if [[ ${ROW_STATUS[$i]} != OK ]]; then
      colour=$red
      failed_steps=$((failed_steps + 1))
    fi
    if [[ ${ROW_TESTS[$i]} != - ]]; then
      tests=$((tests + ROW_TESTS[i]))
      passed=$((passed + ROW_PASSED[i]))
      failed=$((failed + ROW_FAILED[i]))
      skipped=$((skipped + ROW_SKIPPED[i]))
    fi
    seconds=$((seconds + ROW_SECONDS[i]))
    # shellcheck disable=SC2059
    printf "$format" "${ROW_NAME[$i]}" "${ROW_STEP[$i]}" "${ROW_TESTS[$i]}" "${ROW_PASSED[$i]}" "${ROW_FAILED[$i]}" \
      "${ROW_SKIPPED[$i]}" "$(duration "${ROW_SECONDS[$i]}")" "$colour${ROW_STATUS[$i]}$plain${ROW_NOTE[$i]:+ (${ROW_NOTE[$i]})}"
  done
  echo "$line"
  status="${green}SUCCESS$plain"
  [[ $code -eq 0 && $failed_steps -eq 0 ]] || status="${red}FAILED$plain"
  # shellcheck disable=SC2059
  printf "$format" "TOTAL (${#ROW_NAME[@]} steps)" "" "$tests" "$passed" "$failed" "$skipped" "$(duration "$seconds")" "$status"
  echo "$line"
  quality_summary
  echo "Overall status: $status"
  if [[ $code -ne 0 ]]; then
    echo "Stopped at the first failure: the steps after it were not run."
  fi
  return 0
}

load_repositories() {
  [[ -f "$CONF" ]] || fail "repository list not found: $CONF"
  local name type
  while read -r name type _; do
    [[ -z "$name" || "$name" == \#* ]] && continue
    [[ "$type" == bom || "$type" == library || "$type" == service || "$type" == checks || "$type" == script || "$type" == other ]] || fail "$CONF: '$name' must be 'bom', 'library', 'service', 'checks', 'script' or 'other', not '$type'"
    NAMES+=("$name")
    TYPES+=("$type")
  done <"$CONF"
  [[ ${#NAMES[@]} -gt 0 ]] || fail "$CONF lists no repository"
}

selected() {
  [[ -z "${WORKSPACE_ONLY:-}" ]] && return 0
  [[ " $WORKSPACE_ONLY " == *" $1 "* ]]
}

validate() {
  local name=$1 dir="$ROOT/$1"
  [[ -d "$dir" ]] || fail "$name: directory not found: $dir"
  [[ -f "$dir/build.gradle" && -f "$dir/settings.gradle" ]] || fail "$name: build.gradle or settings.gradle is missing in $dir"
  [[ -x "$dir/gradlew" ]] || fail "$name: Gradle Wrapper script is missing or not executable: $dir/gradlew"
  [[ -f "$dir/gradle/wrapper/gradle-wrapper.jar" ]] || fail "$name: $dir/gradle/wrapper/gradle-wrapper.jar is missing"
}

check_java() {
  command -v java >/dev/null || fail "java not found. Install JDK 21 or later, or set JAVA_HOME."
  local java=${JAVA_HOME:+$JAVA_HOME/bin/}java major
  major=$("$java" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1)
  [[ -n "$major" && "$major" -ge 21 ]] || fail "Gradle needs JDK 21 or later to run, but found version '${major:-unknown}'."
}

gradle() {
  local name=$1
  shift
  validate "$name"
  [[ $VERBOSE -eq 1 ]] && echo "+ (cd $ROOT/$name && ./gradlew $* ${GRADLE_ARGS[*]:-})"
  # only these tasks run tests: for any other, the reports on disk say nothing about this step
  # and only build and check run the static analysis and the coverage report
  local runs_tests=0 runs_quality=0 quality="" reports tests failed skipped fresh note=""
  [[ " $* " =~ \ (build|test|check)\  ]] && runs_tests=1
  [[ " $* " =~ \ (build|check)\  ]] && runs_quality=1
  step_begin
  if (cd "$ROOT/$name" && ./gradlew "$@" "${GRADLE_ARGS[@]}"); then
    if [[ $runs_tests -eq 1 ]]; then
      read -r reports tests failed skipped < <(junit_counts "$ROOT/$name")
      read -r fresh _ < <(junit_counts "$ROOT/$name" fresh)
      # Gradle did not run the tests again: the counts are those of the last run, of the same code
      [[ $reports -gt 0 && $fresh -eq 0 ]] && note="tests up to date"
      [[ $runs_quality -eq 0 ]] || quality=$(quality_counts "$ROOT/$name")
      step_end "$name" OK "$tests" "$failed" "$skipped" "$note" "$quality"
    else
      step_end "$name" OK - - -
    fi
  else
    if [[ $runs_tests -eq 1 ]]; then
      # an older report is of an earlier run, so only those of this run count
      read -r reports tests failed skipped < <(junit_counts "$ROOT/$name" fresh)
      [[ $reports -gt 0 ]] || note="before the tests ran"
      [[ $failed -eq 0 ]] || note="report: $ROOT/$name/build/reports/tests/test/index.html"
      [[ $runs_quality -eq 0 ]] || quality=$(quality_counts "$ROOT/$name" fresh)
      step_end "$name" FAILED "$tests" "$failed" "$skipped" "$note" "$quality"
    else
      step_end "$name" FAILED - - -
    fi
    fail "$name: './gradlew $*' failed. Stopping."
  fi
}

toolkit_published() {
  compgen -G "$LOCAL_REPOSITORY/$TOOLKIT_GROUP_PATH/settings/*/settings-*.jar" >/dev/null
}

# Runs Gradle tasks in the toolkit and publishes it to the local repository, where every repository reads its plugins.
# $@: the tasks to run before 'publish' (none: publish only, without the tests)
toolkit() {
  [[ -d "$TOOLKIT_DIR" ]] || fail "$TOOLKIT_NAME: directory not found: $TOOLKIT_DIR"
  [[ -x "$TOOLKIT_DIR/gradlew" ]] || fail "$TOOLKIT_NAME: Gradle Wrapper script is missing or not executable: $TOOLKIT_DIR/gradlew"
  local tasks=("$@" publish "-PtoolkitPublishUrl=file://$LOCAL_REPOSITORY")
  [[ $VERBOSE -eq 1 ]] && echo "+ (cd $TOOLKIT_DIR && ./gradlew ${tasks[*]} ${GRADLE_ARGS[*]:-})"
  local reports tests failed skipped fresh note=""
  step_begin
  if (cd "$TOOLKIT_DIR" && ./gradlew "${tasks[@]}" "${GRADLE_ARGS[@]}"); then
    if [[ $# -gt 0 ]]; then
      read -r reports tests failed skipped < <(toolkit_junit_counts)
      read -r fresh _ < <(toolkit_junit_counts fresh)
      [[ $reports -gt 0 && $fresh -eq 0 ]] && note="tests up to date"
      step_end "$TOOLKIT_NAME" OK "$tests" "$failed" "$skipped" "$note"
    else
      step_end "$TOOLKIT_NAME" OK - - -
    fi
  else
    if [[ $# -gt 0 ]]; then
      read -r reports tests failed skipped < <(toolkit_junit_counts fresh)
      [[ $reports -gt 0 ]] || note="before the tests ran"
      step_end "$TOOLKIT_NAME" FAILED "$tests" "$failed" "$skipped" "$note"
    else
      step_end "$TOOLKIT_NAME" FAILED - - -
    fi
    fail "$TOOLKIT_NAME: './gradlew ${tasks[*]}' failed. Stopping."
  fi
}

# Publishes the toolkit again, without running its tests, so that a change in the toolkit takes effect.
republish_toolkit() {
  banner publish "$TOOLKIT_NAME"
  toolkit
}

# Publishes the toolkit if it is not in the local repository, without running its tests.
ensure_toolkit() {
  toolkit_published && return 0
  banner "publish (not in the local repository yet)" "$TOOLKIT_NAME"
  toolkit
}

# $1: repository, $2: its type. A BOM is published as a POM, without a JAR.
published() {
  local extension=jar
  [[ ${2:-library} == bom ]] && extension=pom
  compgen -G "$LOCAL_REPOSITORY/$GROUP_PATH/$1/*/$1-*.$extension" >/dev/null
}

# Runs Gradle tasks in each repository, in dependency order.
# $1: tasks for a library, $2: tasks for the service, $3: label, $4: tasks for a checks repository (none: it is left out)
# A checks repository is told where the workspace is; it does not look for it.
each_repository() {
  local library_tasks=$1 service_tasks=$2 label=$3 checks_tasks=${4:-} i name tasks
  for i in "${!NAMES[@]}"; do
    name=${NAMES[$i]}
    selected "$name" || continue
    # nothing to build or check: it is listed for the Git commands only
    [[ ${TYPES[$i]} != other ]] || continue
    tasks=$library_tasks
    [[ ${TYPES[$i]} == service ]] && tasks=$service_tasks
    # a BOM has no tests: its check task verifies its constraints
    [[ ${TYPES[$i]} == bom ]] && tasks=${library_tasks/#test/check}
    if [[ ${TYPES[$i]} == script ]]; then
      # not a Gradle build: its own checks.sh, told where the libraries and contracts are published
      [[ -n "$checks_tasks" && "$checks_tasks" != clean ]] || continue
      banner "$label" "$name"
      [[ -x "$ROOT/$name/checks.sh" ]] || fail "$name: checks.sh is missing or not executable in $ROOT/$name"
      [[ $VERBOSE -eq 1 ]] && echo "+ WORKSPACE_REPOSITORY=$LOCAL_REPOSITORY $ROOT/$name/checks.sh"
      local tests failed skipped
      step_begin
      # the output goes to the terminal and to a file, where the test counts are read from
      if WORKSPACE_REPOSITORY="$LOCAL_REPOSITORY" "$ROOT/$name/checks.sh" 2>&1 | tee "$STEP_LOG"; then
        read -r tests failed skipped < <(unittest_counts)
        step_end "$name" OK "$tests" "$failed" "$skipped"
      else
        read -r tests failed skipped < <(unittest_counts)
        step_end "$name" FAILED "$tests" "$failed" "$skipped"
        fail "$name: checks.sh failed. Stopping."
      fi
      continue
    fi
    if [[ ${TYPES[$i]} == checks ]]; then
      [[ -n "$checks_tasks" ]] || continue
      banner "$label" "$name"
      # shellcheck disable=SC2086
      gradle "$name" $checks_tasks "-PworkspaceDir=$ROOT"
      continue
    fi
    [[ -n "$tasks" ]] || continue
    banner "$label" "$name"
    # shellcheck disable=SC2086
    gradle "$name" $tasks
  done
}

# Publishes the BOM and the libraries that are not in the local repository, without running their tests.
ensure_libraries() {
  local i name
  for i in "${!NAMES[@]}"; do
    name=${NAMES[$i]}
    [[ ${TYPES[$i]} == library || ${TYPES[$i]} == bom ]] || continue
    if ! published "$name" "${TYPES[$i]}"; then
      banner "publish (not in the local repository yet)" "$name"
      gradle "$name" assemble publish
    fi
  done
}

# The names of the services, one on each line.
services() {
  local i
  for i in "${!NAMES[@]}"; do
    [[ ${TYPES[$i]} != service ]] || echo "${NAMES[$i]}"
  done
}

status() {
  local i name dir branch changes version wrapper plugins state
  printf '%-34s %-8s %-10s %-12s %-16s %-7s %s\n' REPOSITORY TYPE BRANCH TREE VERSION GRADLE PUBLISHED
  for i in "${!NAMES[@]}"; do
    name=${NAMES[$i]}
    dir="$ROOT/$name"
    selected "$name" || continue
    if [[ ! -d "$dir/.git" ]]; then
      printf '%-34s %s\n' "$name" "not a Git repository or missing"
      continue
    fi
    if [[ ${TYPES[$i]} == script || ${TYPES[$i]} == other ]]; then
      branch=$(git -C "$dir" rev-parse --abbrev-ref HEAD 2>/dev/null || echo '?')
      changes=$(git -C "$dir" status --porcelain 2>/dev/null | wc -l)
      state=clean
      [[ $changes -gt 0 ]] && state="$changes changed"
      printf '%-34s %-8s %-10s %-12s %-16s %-7s %s\n' "$name" "${TYPES[$i]}" "$branch" "$state" - - -
      continue
    fi
    branch=$(git -C "$dir" rev-parse --abbrev-ref HEAD 2>/dev/null || echo '?')
    changes=$(git -C "$dir" status --porcelain | wc -l)
    state=clean
    [[ $changes -gt 0 ]] && state="$changes changed"
    version=$(sed -n 's/^version=//p' "$dir/gradle.properties" 2>/dev/null)
    wrapper=$(sed -n 's/.*gradle-\(.*\)-bin.zip/\1/p' "$dir/gradle/wrapper/gradle-wrapper.properties" 2>/dev/null)
    if [[ ${TYPES[$i]} != library && ${TYPES[$i]} != bom ]]; then
      state_pub=-
    elif published "$name" "${TYPES[$i]}"; then
      state_pub=yes
    else
      state_pub=no
    fi
    printf '%-34s %-8s %-10s %-12s %-16s %-7s %s\n' "$name" "${TYPES[$i]}" "$branch" "$state" "${version:-?}" "${wrapper:-?}" "$state_pub"
    if [[ $VERBOSE -eq 1 ]]; then
      plugins=$(sed -n "s/^ *id '\(.*\)'.*/\1/p" "$dir/build.gradle" | tr '\n' ' ')
      echo "    plugins: $plugins"
      echo "    last commit: $(git -C "$dir" log -1 --format='%h %s' 2>/dev/null)"
    fi
  done
  echo
  echo "Local repository: $LOCAL_REPOSITORY"
  local toolkit_state=no
  toolkit_published && toolkit_state=yes
  echo "Gradle Build Toolkit: $TOOLKIT_DIR (published: $toolkit_state)"
}

# One row per repository that a Git command went through, for the table printed at the end.
GIT_NAME=()
GIT_BRANCH=()
GIT_RESULT=()
GIT_NOTE=()

# $1: repository, $2: OK, FAILED or SKIPPED, $3: note
git_row() {
  GIT_NAME+=("$1")
  GIT_BRANCH+=("$(git -C "$ROOT/$1" symbolic-ref --short -q HEAD 2>/dev/null || echo -)")
  GIT_RESULT+=("$2")
  GIT_NOTE+=("${3:-}")
}

# Prints the table of a Git command. Fails if it failed in any repository.
git_summary() {
  local i failed=0 red="" green="" plain="" colour
  if [[ -t 1 ]]; then
    red=$'\e[31m' green=$'\e[32m' plain=$'\e[0m'
  fi
  local line="------------------------------------------------------------------------------------------------"
  echo
  echo "Summary: $*"
  echo "$line"
  printf '%-34s %-28s %s\n' REPOSITORY BRANCH RESULT
  echo "$line"
  for i in "${!GIT_NAME[@]}"; do
    colour=$green
    [[ ${GIT_RESULT[$i]} != SKIPPED ]] || colour=""
    if [[ ${GIT_RESULT[$i]} == FAILED ]]; then
      colour=$red
      failed=$((failed + 1))
    fi
    printf '%-34s %-28s %s\n' "${GIT_NAME[$i]}" "${GIT_BRANCH[$i]}" \
      "$colour${GIT_RESULT[$i]}$plain${GIT_NOTE[$i]:+ (${GIT_NOTE[$i]})}"
  done
  echo "$line"
  if [[ $failed -gt 0 ]]; then
    echo "Overall status: ${red}FAILED$plain in $failed of ${#GIT_NAME[@]} repositories"
    return 1
  fi
  echo "Overall status: ${green}SUCCESS$plain"
}

# Clones every repository of repositories.conf that is not in the workspace yet, from <base URL>/<name>.git.
# $1: the base URL, if it is not an option (none: WORKSPACE_GIT_URL), then options for 'git clone'
git_clone() {
  local base=${WORKSPACE_GIT_URL:-} i name dir
  if [[ $# -gt 0 && "$1" != -* ]]; then
    base=$1
    shift
  fi
  [[ -n "$base" ]] || fail "git clone needs the URL the repositories are below, without the name: git clone git@github.com:<owner>. Or keep it: config set WORKSPACE_GIT_URL <base URL>"
  base=${base%/}
  for i in "${!NAMES[@]}"; do
    name=${NAMES[$i]}
    dir="$ROOT/$name"
    selected "$name" || continue
    if [[ -e "$dir/.git" ]]; then
      git_row "$name" SKIPPED "already in the workspace"
      continue
    fi
    echo
    echo "==> [git clone] $name"
    if [[ -e "$dir" ]]; then
      echo "$dir exists and is not a Git repository" >&2
      git_row "$name" FAILED "the directory exists and is not a Git repository"
    elif git clone "$@" "$base/$name.git" "$dir"; then
      git_row "$name" OK
    else
      git_row "$name" FAILED
    fi
  done
}

# Runs one Git command in every repository of repositories.conf. It does not stop at a failure.
# $@: the Git command and its arguments. {name} in an argument is replaced by the name of the repository.
git_each() {
  local command=$1 i name dir remote arguments
  for i in "${!NAMES[@]}"; do
    name=${NAMES[$i]}
    dir="$ROOT/$name"
    selected "$name" || continue
    if [[ ! -e "$dir/.git" ]]; then
      git_row "$name" SKIPPED "not in the workspace: see 'git clone'"
      continue
    fi
    arguments=("${@//\{name\}/$name}")
    if [[ $command == pull || $command == push || $command == fetch ]]; then
      remote=$(git -C "$dir" remote | { grep -x origin || git -C "$dir" remote | head -1; })
      if [[ -z "$remote" ]]; then
        git_row "$name" SKIPPED "no remote"
        continue
      fi
      if [[ $# -eq 1 && $command != fetch ]] && ! git -C "$dir" rev-parse -q --verify '@{upstream}' >/dev/null 2>&1; then
        if [[ $command == pull ]]; then
          git_row "$name" SKIPPED "the branch has no upstream"
          continue
        fi
        # the first push of a new branch: it is given its upstream
        arguments=(push -u "$remote" HEAD)
      fi
    fi
    echo
    echo "==> [git ${arguments[*]}] $name"
    if git -C "$dir" "${arguments[@]}"; then
      git_row "$name" OK
    else
      git_row "$name" FAILED
    fi
  done
}

# The command 'git': $@ is what follows it.
git_command() {
  [[ $# -gt 0 ]] || fail "git needs a Git command, for example: git pull, git switch -c <branch>, git clone <base URL>"
  command -v git >/dev/null || fail "git not found."
  if [[ $1 == clone ]]; then
    git_clone "${@:2}"
  else
    git_each "$@"
  fi
  git_summary git "$@"
}

# The command 'exec': runs $@ in the directory of every repository of repositories.conf. It does not stop at a failure.
# {name} in an argument is replaced by the name of the repository, which the command also finds in WORKSPACE_NAME.
exec_command() {
  [[ $# -gt 0 ]] || fail "exec needs a command, for example: exec ls -la, exec sh -c '<a line of shell>'"
  local i name dir arguments
  for i in "${!NAMES[@]}"; do
    name=${NAMES[$i]}
    dir="$ROOT/$name"
    selected "$name" || continue
    if [[ ! -d "$dir" ]]; then
      git_row "$name" SKIPPED "not in the workspace: see 'git clone'"
      continue
    fi
    arguments=("${@//\{name\}/$name}")
    echo
    echo "==> [${arguments[*]}] $name"
    if (cd "$dir" && WORKSPACE_NAME="$name" "${arguments[@]}"); then
      git_row "$name" OK
    else
      git_row "$name" FAILED
    fi
  done
  git_summary "$@"
}

# The value of a setting, or '(not set)'.
value() {
  echo "${1:-(not set)}"
}

config() {
  local java="not found"
  command -v java >/dev/null && java=$("${JAVA_HOME:+$JAVA_HOME/bin/}java" -version 2>&1 | head -1)
  echo "Directories"
  printf '  %-24s %s\n' "Workspace" "$ROOT"
  printf '  %-24s %s\n' "Configuration" "$WORKSPACE_CONFIG (group $GROUP, run task $RUN_TASK)"
  printf '  %-24s %s\n' "Repository list" "$CONF (${#NAMES[@]} repositories)"
  printf '  %-24s %s\n' "Local repository" "$LOCAL_REPOSITORY"
  printf '  %-24s %s\n' "Gradle Build Toolkit" "$TOOLKIT_DIR"
  echo
  echo "Settings (set one for every run with: $COMMAND_NAME config set <NAME> <value>)"
  local setting source file="none yet"
  for setting in "${SETTINGS[@]}"; do
    source="SOURCE_$setting"
    if [[ -n "${!setting:-}" ]]; then
      printf '  %-24s %s\n' "$setting" "${!setting} (from ${!source})"
    else
      printf '  %-24s %s\n' "$setting" "(not set)"
    fi
  done
  [[ -f "$USER_CONFIG" ]] && file="exists"
  printf '  %-24s %s\n' "Settings file" "$USER_CONFIG ($file)"
  echo
  echo "This run"
  printf '  %-24s %s\n' "Java that runs Gradle" "$java"
  printf '  %-24s %s\n' "Gradle arguments" "$(value "${GRADLE_ARGS[*]:-}")"
  printf '  %-24s %s\n' "Verbose" "$([[ $VERBOSE -eq 1 ]] && echo yes || echo no)"
}

# Writes or removes one setting in the user's file. $1: set or unset, $2: name, $3: value (for set)
config_change() {
  local action=$1 name=${2:-} new=${3:-} names="${SETTINGS[*]}" key value kept=""
  known_setting "$name" || fail "config $action: '$name' is not a setting. The settings are: ${names// /, }."
  if [[ $action == set ]]; then
    [[ $# -eq 3 && -n "$new" ]] || fail "config set needs a name and one value: config set $name <value>"
    [[ "$new" != *$'\n'* ]] || fail "config set: the value must be one line."
  else
    [[ $# -eq 2 ]] || fail "config unset needs only a name: config unset $name"
  fi
  if [[ -f "$USER_CONFIG" ]]; then
    while IFS='=' read -r key value || [[ -n "$key" ]]; do
      [[ "$key" == "$name" ]] || kept+="$key${value:+=$value}"$'\n'
    done <"$USER_CONFIG"
  fi
  [[ $action == unset ]] || kept+="$name=$new"$'\n'
  printf '%s' "$kept" >"$USER_CONFIG"
  if [[ $action == set ]]; then
    echo "$name=$new is kept in $USER_CONFIG"
    local source="SOURCE_$name"
    [[ "${!source}" != environment ]] || echo "NOTE: $name is also set in the environment, which wins over the file."
  else
    echo "$name is removed from $USER_CONFIG"
  fi
}

main() {
  local command=${1:-help} service
  [[ $# -gt 0 ]] && shift
  case $command in
    help | -h | --help)
      usage
      return
      ;;
  esac
  load_workspace_config
  if [[ $command == config && ( ${1:-} == set || ${1:-} == unset ) ]]; then
    config_change "$@"
    return
  fi
  if [[ $command == git ]]; then
    # every argument is Git's: none is an option of this script or of Gradle
    load_repositories
    git_command "$@"
    return
  fi
  if [[ $command == exec ]]; then
    # every argument is the command's
    load_repositories
    exec_command "$@"
    return
  fi
  # before the arguments of this run, so that a -PtestMaxParallelForks among them wins
  if [[ -n "${WORKSPACE_TEST_FORKS:-}" ]]; then
    [[ "$WORKSPACE_TEST_FORKS" =~ ^[1-9][0-9]*$ ]] || fail "WORKSPACE_TEST_FORKS must be a number from 1, not '$WORKSPACE_TEST_FORKS'."
    GRADLE_ARGS+=("-PtestMaxParallelForks=$WORKSPACE_TEST_FORKS")
  fi
  local arg
  for arg in "$@"; do
    case $arg in
      -v | --verbose) VERBOSE=1 ;;
      # every task runs again, and no result comes from the build cache
      --fresh) GRADLE_ARGS+=(--no-build-cache --rerun-tasks) ;;
      *) GRADLE_ARGS+=("$arg") ;;
    esac
  done

  load_repositories
  trap summary EXIT
  case $command in
    build | build-all)
      check_java
      # everything else takes its plugins from the toolkit, so it is built before anything
      if [[ -z "${WORKSPACE_ONLY:-}" ]]; then
        banner build "$TOOLKIT_NAME"
        toolkit build
      else
        republish_toolkit
      fi
      each_repository "build publish" "build publish" build "test"
      echo
      echo "Build finished."
      for service in $(services); do
        echo "Executable JAR: $ROOT/$service/build/libs/"
      done
      ;;
    test | test-all)
      check_java
      republish_toolkit
      [[ -z "${WORKSPACE_ONLY:-}" ]] || ensure_libraries
      each_repository "test publish" "test publish" test "test"
      ;;
    clean)
      check_java
      # Gradle needs the plugins of a repository to clean it
      ensure_toolkit
      each_repository clean clean clean clean
      ;;
    clean-all)
      check_java
      # Gradle needs the plugins of a repository to clean it
      ensure_toolkit
      each_repository clean clean clean clean
      banner clean "local repository"
      rm -rf "$LOCAL_REPOSITORY"
      ;;
    run)
      service=$(services)
      # the first, if there are several
      service=${service%%$'\n'*}
      [[ -n "$service" ]] || fail "$CONF lists no service to run"
      check_java
      republish_toolkit
      ensure_libraries
      # the service runs until it is stopped: there is no result to show after it
      SUMMARY=0
      banner run "$service"
      gradle "$service" "$RUN_TASK"
      ;;
    check)
      check_java
      republish_toolkit
      for service in $(services); do
        banner publish "$service (what the checks read from the local repository)"
        gradle "$service" publish
      done
      each_repository "" "" check "test"
      ;;
    status)
      status
      ;;
    config)
      config
      ;;
    *)
      echo "Unknown command: $command" >&2
      usage >&2
      exit 2
      ;;
  esac
}

main "$@"
