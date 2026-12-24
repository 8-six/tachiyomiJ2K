#!/usr/bin/env bats
#
# Tests for the CI scripts in .github/scripts. No network, no Gradle.
#

# bats runs each @test in a subshell, so exports in a test are meant to stay local to it.
# shellcheck disable=SC2030,SC2031

setup() {
    SCRIPTS="${BATS_TEST_DIRNAME}/.."
    export GIT_CONFIG_GLOBAL=/dev/null
    export GIT_CONFIG_NOSYSTEM=1
    export GIT_AUTHOR_NAME=test GIT_AUTHOR_EMAIL=test@example.com
    export GIT_COMMITTER_NAME=test GIT_COMMITTER_EMAIL=test@example.com

    cd "${BATS_TEST_TMPDIR}" || return 1
}

make_apks() {
    local build_type="$1"
    local suffix="$2"
    local dir="app/build/outputs/apk/${build_type}"
    local abi

    mkdir -p "${dir}"
    for abi in arm64-v8a armeabi-v7a x86_64 x86 universal; do
        printf '%s' "${abi}" >"${dir}/app-${abi}-${build_type}${suffix}.apk"
    done
}

@test "collect-apks names release APKs tachi-<version>-<abi> and tachi-<version>-universal" {
    make_apks release ""

    run "${SCRIPTS}/collect-apks.sh" release v1.14.2

    [ "${status}" -eq 0 ]
    [ -f dist/tachi-v1.14.2-arm64-v8a.apk ]
    [ -f dist/tachi-v1.14.2-armeabi-v7a.apk ]
    [ -f dist/tachi-v1.14.2-x86_64.apk ]
    [ -f dist/tachi-v1.14.2-x86.apk ]
    [ "$(cat dist/tachi-v1.14.2-universal.apk)" = "universal" ]
    [ "$(wc -l <dist/SHA256SUMS)" -eq 5 ]
}

@test "collect-apks strips -unsigned and names nightly APKs with the nightly label" {
    make_apks nightly "-unsigned"

    run "${SCRIPTS}/collect-apks.sh" nightly nightly-20261215-abc1234

    [ "${status}" -eq 0 ]
    [ -f dist/tachi-nightly-20261215-abc1234-arm64-v8a.apk ]
    [ -f dist/tachi-nightly-20261215-abc1234-universal.apk ]
}

@test "collect-apks publishes the compile profile once, with its checksum" {
    make_apks nightly ""
    mkdir -p app/build/outputs/apk/nightly/baselineProfiles/0
    printf profile >app/build/outputs/apk/nightly/baselineProfiles/0/app-universal-nightly.dm
    printf profile >app/build/outputs/apk/nightly/baselineProfiles/0/app-x86-nightly.dm

    run "${SCRIPTS}/collect-apks.sh" nightly nightly-20261215-abc1234

    [ "${status}" -eq 0 ]
    [ "$(cat dist/tachi-nightly-20261215-abc1234.dm)" = "profile" ]
    [ "$(wc -l <dist/SHA256SUMS)" -eq 6 ]
    grep -q 'tachi-nightly-20261215-abc1234.dm$' dist/SHA256SUMS
}

@test "decode-keystore --optional skips without secrets" {
    export RUNNER_TEMP="${BATS_TEST_TMPDIR}" GITHUB_ENV="${BATS_TEST_TMPDIR}/env"

    run "${SCRIPTS}/decode-keystore.sh" --optional

    [ "${status}" -eq 0 ]
    [[ "${output}" == *"debug key"* ]]
    [ ! -s "${GITHUB_ENV}" ]
}

@test "decode-keystore fails and names the missing secret" {
    export RUNNER_TEMP="${BATS_TEST_TMPDIR}" GITHUB_ENV="${BATS_TEST_TMPDIR}/env"
    export ANDROID_KEYSTORE_BASE64="a2V5"

    run "${SCRIPTS}/decode-keystore.sh"

    [ "${status}" -ne 0 ]
    [[ "${output}" == *"ANDROID_KEYSTORE_PASSWORD is not set"* ]]
}

@test "decode-keystore writes the keystore and exports its path" {
    export RUNNER_TEMP="${BATS_TEST_TMPDIR}" GITHUB_ENV="${BATS_TEST_TMPDIR}/env"
    export ANDROID_KEYSTORE_BASE64="a2V5" ANDROID_KEYSTORE_PASSWORD=p ANDROID_KEY_ALIAS=a ANDROID_KEY_PASSWORD=k

    run "${SCRIPTS}/decode-keystore.sh"

    [ "${status}" -eq 0 ]
    [ "$(cat "${RUNNER_TEMP}/release.jks")" = "key" ]
    [ "$(cat "${GITHUB_ENV}")" = "ANDROID_KEYSTORE_PATH=${RUNNER_TEMP}/release.jks" ]
}

@test "release-notes groups commits by type" {
    git init --quiet --initial-branch=next repo
    cd repo || return 1
    git commit --quiet --allow-empty -m "chore: start"
    git commit --quiet --allow-empty -m "feat(app): add library"
    git commit --quiet --allow-empty -m "fix: crash on rotate"
    git commit --quiet --allow-empty -m "feat!: drop api v1"

    run "${SCRIPTS}/release-notes.sh" HEAD~3..HEAD

    [ "${status}" -eq 0 ]
    [[ "${output}" == *"### Breaking changes"*"- drop api v1"* ]]
    [[ "${output}" == *"### Features"*"- add library"* ]]
    [[ "${output}" == *"### Fixes"*"- crash on rotate"* ]]
    [[ "${output}" != *"start"* ]]
}

make_dex_apk() {
    printf '%s' "$2" >classes.dex
    python3 -m zipfile -c "$1" classes.dex
}

@test "check-extension-names passes an APK that kept the names" {
    make_dex_apk app.apk "x headers\$delegate y"

    run "${SCRIPTS}/check-extension-names.sh" app.apk

    [ "${status}" -eq 0 ]
}

@test "check-extension-names fails when one APK lost a name" {
    make_dex_apk good.apk "headers\$delegate"
    make_dex_apk bad.apk 'headers'

    run "${SCRIPTS}/check-extension-names.sh" good.apk bad.apk

    [ "${status}" -eq 1 ]
    [[ "${output}" == *"is not in bad.apk"* ]]
    [[ "${output}" != *"good.apk"* ]]
}
