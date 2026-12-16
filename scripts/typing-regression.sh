#!/system/bin/sh
# The typing regression test of lot L1 (ARCH-STATE-4). It runs ON the device (Android sh), so the host only needs adb:
#
#   adb -s emulator-5554 push scripts/typing-regression.sh /data/local/tmp/typing-regression.sh
#   adb -s emulator-5554 shell sh /data/local/tmp/typing-regression.sh <variant> <trials> <rest|load>
#
# variant: direct | combined | bound (the negative control, expected to fail under load; see TypingFixture.kt).
# Each trial clears the field, types a string in two bursts of `input text`, waits, reads the text of the field back
# with `uiautomator dump`, and compares it with the string. A mismatch is read again after a pause: it counts as a
# failure only if it is still there ("late" counts a mismatch that settled by itself, reported but not a failure).
# `load` starts one busy loop per CPU core for the whole run. Output: one line per failure, a progress line every 20
# trials, then a RESULT line. Exit status 0 when there is no failure, 1 otherwise, 2 when the field cannot be read.
#
# Stopping the adb client does NOT stop this script, nor its busy loops: they keep running on the device. Stop them with
#   adb -s emulator-5554 shell "pkill -f 'typing-regres[s]ion'"
# (the bracket keeps the pattern from matching its own command line).

VARIANT=${1:-direct}
TRIALS=${2:-200}
MODE=${3:-rest}
ACTIVITY=org.vndba.app/.debug.TypingFixtureActivity
UI=/data/local/tmp/typing-ui.xml
LOADPIDS=

# Letters, digits and spaces only: nothing to escape in `input text` or in the XML of the dump.
word() {
    case $(($1 % 8)) in
        0) echo "novel 2" ;;
        1) echo "steins gate" ;;
        2) echo "fate stay night" ;;
        3) echo "clannad after story" ;;
        4) echo "the 3rd birthday 99" ;;
        5) echo "umineko no naku koro ni" ;;
        6) echo "a b c d e f g h" ;;
        7) echo "higurashi when they cry 2007" ;;
    esac
}

stop_load() {
    if [ -n "$LOADPIDS" ]; then
        kill $LOADPIDS 2>/dev/null
        LOADPIDS=
    fi
}
trap stop_load EXIT INT TERM HUP

start_load() {
    cores=$(grep -c '^processor' /proc/cpuinfo)
    i=0
    while [ $i -lt "$cores" ]; do
        (while :; do :; done) &
        LOADPIDS="$LOADPIDS $!"
        i=$((i + 1))
    done
    echo "load: $cores busy loops"
}

# The node of the field in the dump (the one editable text field of the fixture), or nothing.
field_node() {
    uiautomator dump "$UI" >/dev/null 2>&1
    grep -o '<node [^>]*class="android.widget.EditText"[^>]*>' "$UI" | head -n 1
}

# The text of the field. Prints it and returns 0, or returns 1 when the field is not in the dump.
read_text() {
    node=$(field_node)
    [ -z "$node" ] && return 1
    echo "$node" | sed 's/^<node index="[0-9]*" text="\([^"]*\)".*/\1/'
    return 0
}

# Eventual retries of the read itself: a dump can fail while the window is busy. Not a trial result.
read_text_retry() {
    n=0
    while [ $n -lt 3 ]; do
        if read_text; then return 0; fi
        n=$((n + 1))
        sleep 1
    done
    return 1
}

# Backspaces for the clear: one `input keyevent` with many codes, after MOVE_END.
DELS=
i=0
while [ $i -lt 60 ]; do
    DELS="$DELS 67"
    i=$((i + 1))
done

am force-stop org.vndba.app
am start -S -W -n "$ACTIVITY" --es variant "$VARIANT" >/dev/null
sleep 2

node=$(field_node)
if [ -z "$node" ]; then
    echo "ERROR: no text field in the dump (is the debug build installed?)"
    exit 2
fi
# Focus the field once with a tap in the middle of its bounds.
set -- $(echo "$node" | sed 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/')
input tap $((($1 + $3) / 2)) $((($2 + $4) / 2))
sleep 1

[ "$MODE" = "load" ] && start_load

pass=0
fail=0
late=0
attempt=0
unreadable=0
while [ $((pass + fail)) -lt "$TRIALS" ]; do
    attempt=$((attempt + 1))
    expected=$(word $attempt)
    len=${#expected}
    half=$((len / 2))
    first=$(echo "$expected" | cut -c1-$half | sed 's/ /%s/g')
    second=$(echo "$expected" | cut -c$((half + 1))- | sed 's/ /%s/g')

    input keyevent 123 $DELS
    input text "$first"
    input text "$second"
    sleep 0.5

    actual=$(read_text_retry) || {
        unreadable=$((unreadable + 1))
        echo "unreadable at attempt $attempt"
        [ $unreadable -gt 5 ] && { echo "ERROR: too many unreadable dumps"; exit 2; }
        continue
    }
    if [ "$actual" != "$expected" ]; then
        sleep 2
        again=$(read_text_retry)
        if [ "$again" = "$expected" ]; then
            late=$((late + 1))
            pass=$((pass + 1))
            echo "late: expected '$expected' first read '$actual'"
        else
            fail=$((fail + 1))
            echo "FAIL trial $((pass + fail)): expected '$expected' got '$actual' then '$again'"
        fi
    else
        pass=$((pass + 1))
    fi
    [ $(((pass + fail) % 20)) -eq 0 ] && echo "progress: $((pass + fail))/$TRIALS fail=$fail late=$late"
done

stop_load
echo "RESULT variant=$VARIANT mode=$MODE trials=$((pass + fail)) pass=$pass fail=$fail late=$late unreadable=$unreadable"
[ $fail -eq 0 ]
