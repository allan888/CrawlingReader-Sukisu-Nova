#!/system/bin/sh
mod=${0%/*}
[ -f "$mod/pending" ] || exit 0
(
    count=0
    while [ "$count" -lt 180 ]; do
        [ ! -e "$mod/disable" ] && [ ! -e "$mod/remove" ] || exit 0
        if [ "$(/system/bin/cmd activity get-started-user-state 0 2>/dev/null)" = RUNNING_UNLOCKED ]; then
            /system/bin/sh "$mod/action.sh"
            exit $?
        fi
        count=$((count+1))
        sleep 5
    done
    echo "等待解锁超时，请解锁后点击模块操作按钮" > "$mod/status.log"
) </dev/null >/dev/null 2>&1 &
