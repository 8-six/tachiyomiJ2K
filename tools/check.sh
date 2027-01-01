#!/usr/bin/env bash
#
# check.sh - The checks of this repository, with only the failures on screen.
#
# Usage: check.sh :module... | text | quick | full
#   :feature:library :core:ui   tests, detekt, ktlint and Android Lint of both, then compiles :app
#   text    docs, formatting, shell scripts, and secrets in the last commit
#   quick   text, and the tests and linters of every module but :app, which only compiles; Gradle skips what did not
#           change
#   full    quick, the tests and linters of :app, secrets in the whole history, Compose stability, the release and
#           benchmark builds, the APK size and the names extensions use
#
# Each log stays in build/check/log. TIMEOUT is Gradle's limit in seconds: 600 for modules, 3600 for the rest.
#

set -euo pipefail
IFS=$'\n\t'

readonly LOG=build/check/log
failed=0

# step NAME COMMAND...: runs the command and shows the end of its output only when it fails.
step() {
    local name=$1
    shift

    if "$@" >"${LOG}/${name}" 2>&1; then
        echo "${name}: ok"
    else
        echo "${name}: FAILED, full output in ${LOG}/${name}"
        tail -n 40 "${LOG}/${name}"
        return 1
    fi
}

gradle() {
    local code=0

    timeout -k 20 "${TIMEOUT:-3600}" ./gradlew --continue "$@" >"${LOG}/gradle" 2>&1 || code=$?
    grep -E '^e:|^w:|^> [^TR]|FAILED|^BUILD|\.kt:[0-9]+' "${LOG}/gradle" | sort -u | cut -c1-300 | head -60 || true

    if [[ ${code} -ne 0 ]]; then
        failed=1
        echo "gradle: exit ${code}, full output in ${LOG}/gradle"
    fi
}

text() {
    local pids=()
    local scripts tests pid
    mapfile -t scripts < <(git ls-files '*.sh' scripts/hooks)
    mapfile -t tests < <(git ls-files '*.bats')

    step docs python3 -B .github/scripts/check_docs.py &
    pids+=($!)
    step docs-tests python3 -B -m unittest discover -s .github/scripts/test &
    pids+=($!)
    step dprint dprint check &
    pids+=($!)
    step shellcheck shellcheck "${scripts[@]}" "${tests[@]}" &
    pids+=($!)
    step shfmt shfmt --diff --indent 4 "${scripts[@]}" &
    pids+=($!)
    step secrets gitleaks git --redact --no-banner "--log-opts=$1" . &
    pids+=($!)

    if command -v bats >/dev/null; then
        step bats bats .github/scripts/test &
        pids+=($!)
    else
        echo "bats: NOT CHECKED, it is not installed"
    fi

    for pid in "${pids[@]}"; do
        wait "${pid}" || failed=1
    done
}

usage() {
    echo "usage: tools/check.sh :module... | text | quick | full" >&2
    exit 2
}

main() {
    local tasks=()
    local module

    [[ $# -gt 0 ]] || usage
    mkdir -p "${LOG}"

    case $1 in
    text) text "-1 HEAD" ;;
    quick)
        text "-1 HEAD"
        # Any change to a feature runs all of :app again, half of the time of a commit, so that waits for the push.
        gradle unitTest quality :app:compileDebugUnitTestKotlin -x :app:unitTest -x :app:quality
        ;;
    full)
        text "--full-history HEAD"
        gradle unitTest quality
        # The reports change the arguments of the compiler, so this compiles every screen again.
        gradle checkComposeStability -Ptachi.composeReports=true
        gradle :app:assembleRelease :app:checkReleaseApkSize :benchmark:assembleBenchmarkRelease
        step extension-names .github/scripts/check-extension-names.sh app/build/outputs/apk/release/*.apk || failed=1
        ;;
    :*)
        for module in "$@"; do
            tasks+=("${module}:unitTest" "${module}:quality")
        done

        TIMEOUT=${TIMEOUT:-600} gradle "${tasks[@]}" :app:compileDebugKotlin
        ;;
    *) usage ;;
    esac

    exit "${failed}"
}

main "$@"
