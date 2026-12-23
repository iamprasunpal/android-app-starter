# Shared by ./start and ./release: messages, finding Java and the Android SDK, and running Gradle.
set -euo pipefail

say() { printf '%s\n' "$*"; }
step() { printf '\n\033[1m%s\033[0m\n' "$*"; }
fail() {
  printf '\n\033[31m%s\033[0m\n' "$*" >&2
  exit 1
}

setting() { sed -n "s/^$1=//p" app.properties | head -n 1; }

java_works() {
  local version
  [ -n "$1" ] && [ -x "$1/bin/java" ] || return 1
  version=$("$1/bin/java" -version 2>&1 | sed -n 's/.* version "\([0-9]*\).*/\1/p' | head -n 1)
  [ "${version:-0}" -ge 17 ]
}

find_java() {
  local home on_path=""
  if command -v java >/dev/null 2>&1; then
    on_path=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java\.home = //p' || true)
  fi
  for home in \
    "${JAVA_HOME:-}" \
    "$(/usr/libexec/java_home -v 17+ 2>/dev/null || true)" \
    "$on_path" \
    "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
    "$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
    "$HOME/android-studio/jbr" /opt/android-studio/jbr /usr/local/android-studio/jbr /snap/android-studio/current/jbr; do
    if java_works "$home"; then
      export JAVA_HOME="$home"
      return
    fi
  done
  fail "Java 17 or newer is missing.
Install Android Studio, which includes it: https://developer.android.com/studio
Or install only Java: https://adoptium.net"
}

find_sdk() {
  local home saved=""
  [ -f local.properties ] && saved=$(sed -n 's/^sdk\.dir=//p' local.properties | head -n 1)
  for home in "$saved" "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do
    if [ -n "$home" ] && [ -d "$home/licenses" ]; then
      export ANDROID_HOME="$home"
      [ "$saved" = "$home" ] || printf 'sdk.dir=%s\n' "$home" >local.properties
      return
    fi
  done
  fail "The Android SDK is missing.
Install Android Studio and open it once, so it can download the SDK: https://developer.android.com/studio"
}

# Runs Gradle quietly. When it fails, shows the reason and not a page of details.
gradle() {
  local log
  log=$(mktemp)
  if ./gradlew --console=plain --quiet "$@" >"$log" 2>&1; then
    rm -f "$log"
    return
  fi
  {
    printf '\n\033[31m'
    grep '^e: ' "$log" | head -n 10 || true
    sed -n '/^\* What went wrong:/,/^\* Try:/p' "$log" |
      grep -vE '^(\* |Execution failed for task|A failure occurred while executing|$)' |
      sed -E 's/^ *> //' | head -n 15 || true
    printf '\033[0m\nEverything Gradle said is in %s\n' "$log"
  } >&2
  exit 1
}
