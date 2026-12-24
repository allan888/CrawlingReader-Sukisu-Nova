#!/system/bin/sh
mod=${0%/*}
/system/bin/sh "$mod/mount.sh" > "$mod/mount.log" 2>&1
