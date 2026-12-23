#!/usr/bin/env bash
# Runs ./start and ./release in fresh copies of the project, and checks the apps they make.
#
#   tests/commands.sh            Everything
#   tests/commands.sh release    One part: release, names or mistakes
set -uo pipefail
project=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "${work:?}"' EXIT
failed=0

check() {
  if [ "$2" = "$3" ]; then echo "ok    $1"; else
    failed=1
    printf 'FAIL  %s\n      expected: %s\n      got:      %s\n' "$1" "$2" "$3"
  fi
}
has() { case $2 in *"$3"*) echo "ok    $1" ;; *) failed=1 && printf 'FAIL  %s\n      "%s" is not in:\n%s\n' "$1" "$3" "$2" ;; esac; }

copy() {
  mkdir -p "$work/$1"
  (cd "$project" && tar cf - --exclude=./.git --exclude=build --exclude=.gradle --exclude=.kotlin --exclude=./signing --exclude=./builds .) | tar xf - -C "$work/$1"
  cd "$work/$1" || exit 1
}
setting() { sed -n "s/^$1=//p" app.properties; }
about() { "$(ls "$sdk"/build-tools/*/aapt2 | sort -V | tail -n 1)" dump badging "$1"; }
label() { about "$1" | sed -n "s/^application-label:'\(.*\)'$/\1/p" | sed 's/\\"/"/g'; }
package() { about "$1" | sed -n "s/^package: name='\([^']*\)' versionCode='\([^']*\)' versionName='\([^']*\)'.*/\1 \2 \3/p"; }
signer() { "$(ls "$sdk"/build-tools/*/apksigner | sort -V | tail -n 1)" verify --print-certs "$1" | sed -n 's/.*SHA-256 digest: //p' | head -n 1; }

sdk=$(cd "$project" && . scripts/tools.sh && find_sdk && echo "$ANDROID_HOME")
JAVA_HOME=$(cd "$project" && . scripts/tools.sh && find_java && echo "$JAVA_HOME")
export JAVA_HOME
dev=app/build/outputs/apk/dev/debug/app-dev-debug.apk

test_release() {
  copy release
  cp store/icon.png "$work/my logo.png"
  # Typed in another folder, with a picture next to it.
  (cd "$work" && release/start "Ma's \"Best\" & <Co> @50%" in.mycompany.fun --color "#ffeb3b" --icon "my logo.png" --no-open >start.log 2>&1)
  check "start works with symbols in the name" 0 $?
  check "the test version has its own ID" "in.mycompany.fun.dev 1 1.0.0-dev" "$(package $dev)"
  check "the name is right" "Ma's \"Best\" & <Co> @50% Dev" "$(label $dev)"

  cp app.properties "$work/kept"
  sed -i.bak 's|^api.live=.*|api.live=http://10.0.2.2:8000/|' app.properties && rm app.properties.bak
  check "a server on your own computer is not released" "1 yes" "$(./release >"$work/local.log" 2>&1; echo $?) $(grep -q 'starts with https://' "$work/local.log" && echo yes)"
  cp "$work/kept" app.properties

  first=$(./release 2>&1)
  check "the first release works" 0 $?
  has "it says where the file is" "$first" "builds/Ma-s-Best-Co-50-1.0.0-1.aab"
  apk=builds/Ma-s-Best-Co-50-1.0.0-1.apk
  check "the first release is build 1 of 1.0.0" "in.mycompany.fun 1 1.0.0" "$(package $apk)"
  check "the store version has the plain name" "Ma's \"Best\" & <Co> @50%" "$(label $apk)"
  check "only you can read the signing key" "-rw-------" "$(ls -l signing/upload.p12 | cut -c1-10)"
  git init -q . && check "Git ignores the signing key and builds" "" "$(git status --porcelain --untracked-files=all | grep -E 'signing/|builds/')"

  before=$(cat app.properties)
  older=$(./release 0.9.0 2>&1)
  has "an older version is refused" "$older" "not newer than 1.0.0"
  echo "broken" >>app/src/main/kotlin/in/mycompany/fun/MainActivity.kt
  broken=$(./release 2>&1)
  check "a broken app is not released" 1 $?
  has "it shows the line that is broken" "$broken" "MainActivity.kt"
  check "the version stays the same after a problem" "$before" "$(cat app.properties)"
  sed -i.bak '$d' app/src/main/kotlin/in/mycompany/fun/MainActivity.kt

  ./release >/dev/null 2>&1
  check "the second release is build 2 of 1.0.1" "in.mycompany.fun 2 1.0.1" "$(package builds/Ma-s-Best-Co-50-1.0.1-2.apk)"
  check "both have the same signature" "$(signer $apk)" "$(signer builds/Ma-s-Best-Co-50-1.0.1-2.apk)"
}

test_names() {
  copy names
  ./start "আমার দোকান" com.mycompany.dokan --no-open >/dev/null 2>&1
  check "a Bengali name works" "আমার দোকান Dev" "$(label $dev)"
  ./start "@Shop?" com.mycompany --color "#000000" --no-open >/dev/null 2>&1
  check "it can be renamed again" "com.mycompany.dev 1 1.0.0-dev" "$(package $dev)"
  check "a name can start with @" "@Shop? Dev" "$(label $dev)"
  check "no old code is left" "" "$(grep -rl 'dokan\|com\.example' app/src app/schemas; ls app/schemas | grep -v '^com\.mycompany\.data')"
}

test_mistakes() {
  copy mistakes
  files() { find . -type f -not -path '*/.gradle/*' -not -path '*/.kotlin/*' -not -path '*/build/*' -exec cksum {} + | sort; }
  files >"$work/before"
  mistake() {
    local said
    said=$("${@:3}" 2>&1)
    check "$1: stops" 1 $?
    has "$1: says why" "$said" "$2"
  }
  mistake "no package ID" "package ID is missing" ./start "My Shop"
  mistake "name without quotes" "quotes around the name" ./start My Shop com.mycompany.shop
  mistake "one-word ID" "at least two parts" ./start "My Shop" shop
  mistake "Java word in the ID" "reserved word" ./start "My Shop" com.new.shop
  mistake "wrong colour" "like #2563eb" ./start "My Shop" com.mycompany.shop --color blue
  mistake "missing picture" "no picture" ./start "My Shop" com.mycompany.shop --icon nothing.png
  mistake "unknown option" "no option --colour" ./start "My Shop" com.mycompany.shop --colour "#ffffff"
  mistake "option without a value" "needs a value" ./start "My Shop" com.mycompany.shop --icon
  mistake "release with the example ID" "refuses" ./release
  rm -f local.properties
  mistake "no Android SDK" "Android SDK is missing" env -u ANDROID_HOME -u ANDROID_SDK_ROOT HOME="$work" ./start
  [ -f "$project/local.properties" ] && cp "$project/local.properties" .
  check "mistakes change no files" "" "$(files | diff "$work/before" -)"
}

for part in ${1:-mistakes names release}; do "test_$part"; done
exit $failed
