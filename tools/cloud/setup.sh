#!/usr/bin/env bash
#
# setup.sh - Make a fresh cloud container able to build, test and lint Tachi. Run again, it only does what is missing.
#
# Usage: tools/cloud/setup.sh --accept-licenses
#   The flag accepts the licenses of the Android SDK: pass it only when the owner said yes to them.
#   ANDROID_HOME is where the SDK goes, /opt/android-sdk by default.
#

set -euo pipefail
IFS=$'\n\t'

TOOLS_VERSION=17093898
TOOLS_SHA1=004febf4fc1c08a429c3a8bb9811ce5b48c69652
INJEKT_COMMIT=91edab2317f605afcee2df94f59a49883fd5cdd0

# The versions of mise.toml.
DPRINT_VERSION=0.67.1
GITLEAKS_VERSION=8.30.1
GITLEAKS_SHA256=551f6fc83ea457d62a0d98237cbad105af8d557003051f41f3e7ca7b3f2470eb
SHELLCHECK_VERSION=0.11.0
SHELLCHECK_SHA256=8c3be12b05d5c177a04c29e3c78ce89ac86f1595681cab149b65b97c4e227198
SHFMT_VERSION=3.15.0
SHFMT_SHA256=f2492d84c0608cccadabf7b1f94f0b669352f17c5d19ecac5f1418b6835f5e41

ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
GRADLE_HOME="${GRADLE_USER_HOME:-${HOME}/.gradle}"
BIN=/usr/local/bin
WORK=""

install_sdk() {
    local manager="${ANDROID_HOME}/cmdline-tools/latest/bin/sdkmanager"

    if [[ ! -x "${manager}" ]]; then
        curl -fsS -o "${WORK}/tools.zip" \
            "https://dl.google.com/android/repository/commandlinetools-linux-${TOOLS_VERSION}_latest.zip"
        echo "${TOOLS_SHA1}  ${WORK}/tools.zip" | sha1sum --check --quiet
        unzip -q "${WORK}/tools.zip" -d "${WORK}"
        mkdir -p "${ANDROID_HOME}/cmdline-tools"
        mv "${WORK}/cmdline-tools" "${ANDROID_HOME}/cmdline-tools/latest"
    fi

    # `yes` ends with SIGPIPE, which pipefail would take for a failure.
    (yes || true) | "${manager}" "platform-tools" "platforms;android-37.1" "build-tools;37.0.0" "build-tools;36.0.0" \
        >"${WORK}/sdk.log" 2>&1 || {
            tail -20 "${WORK}/sdk.log" >&2
            return 1
        }
}

# JitPack serves Injekt, and the network of the container blocks JitPack: build the same commit from its source.
install_injekt() {
    local version="${INJEKT_COMMIT:0:10}"
    local target="${GRADLE_HOME}/injekt/com/github/mihonapp/injekt/${version}"

    if [[ -f "${target}/injekt-${version}.pom" ]]; then
        return
    fi

    git clone --quiet https://github.com/mihonapp/injekt "${WORK}/injekt"
    git -C "${WORK}/injekt" checkout --quiet "${INJEKT_COMMIT}"
    (cd "${WORK}/injekt" && ./gradlew --quiet --no-daemon :library:jar >"${WORK}/injekt.log" 2>&1) || {
        tail -20 "${WORK}/injekt.log" >&2
        return 1
    }
    mkdir -p "${target}"
    cp "${WORK}/injekt/library/build/libs/library.jar" "${target}/injekt-${version}.jar"
    cat >"${target}/injekt-${version}.pom" <<POM
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.github.mihonapp</groupId>
  <artifactId>injekt</artifactId>
  <version>${version}</version>
  <dependencies>
    <dependency>
      <groupId>uy.kohesive.injekt</groupId>
      <artifactId>injekt-core</artifactId>
      <version>1.16.1</version>
      <scope>compile</scope>
    </dependency>
  </dependencies>
</project>
POM
}

# download URL SHA256 FILE
download() {
    curl -fsSL -o "$3" "$1"
    echo "$2  $3" | sha256sum --check --quiet
}

install_linters() {
    local releases=https://github.com

    command -v dprint >/dev/null || npm install --global --silent "dprint@${DPRINT_VERSION}"

    if ! command -v gitleaks >/dev/null; then
        download "${releases}/gitleaks/gitleaks/releases/download/v${GITLEAKS_VERSION}/gitleaks_${GITLEAKS_VERSION}_linux_x64.tar.gz" \
            "${GITLEAKS_SHA256}" "${WORK}/gitleaks.tar.gz"
        tar -xzf "${WORK}/gitleaks.tar.gz" -C "${BIN}" gitleaks
    fi

    if ! command -v shellcheck >/dev/null; then
        download "${releases}/koalaman/shellcheck/releases/download/v${SHELLCHECK_VERSION}/shellcheck-v${SHELLCHECK_VERSION}.linux.x86_64.tar.xz" \
            "${SHELLCHECK_SHA256}" "${WORK}/shellcheck.tar.xz"
        tar -xJf "${WORK}/shellcheck.tar.xz" -C "${BIN}" --strip-components=1 "shellcheck-v${SHELLCHECK_VERSION}/shellcheck"
    fi

    if ! command -v shfmt >/dev/null; then
        download "${releases}/mvdan/sh/releases/download/v${SHFMT_VERSION}/shfmt_v${SHFMT_VERSION}_linux_amd64" \
            "${SHFMT_SHA256}" "${WORK}/shfmt"
        install -m 755 "${WORK}/shfmt" "${BIN}/shfmt"
    fi
}

main() {
    if [[ "${1:-}" != --accept-licenses ]]; then
        echo "usage: tools/cloud/setup.sh --accept-licenses, which accepts the licenses of the Android SDK" >&2
        exit 2
    fi

    cd "$(dirname "$0")/../.."
    WORK=$(mktemp -d)
    trap 'rm -rf "${WORK}"' EXIT

    install_sdk
    mkdir -p "${GRADLE_HOME}/init.d"
    cp tools/cloud/mirrors.init.gradle.kts "${GRADLE_HOME}/init.d/"
    install_injekt
    install_linters
    git config core.hooksPath scripts/hooks

    # Git ignores the file, and Gradle reads it where ANDROID_HOME is not set.
    grep -qs '^sdk.dir=' local.properties || echo "sdk.dir=${ANDROID_HOME}" >>local.properties

    echo "Ready. ./gradlew :app:assembleDebug builds the app."
}

main "$@"
