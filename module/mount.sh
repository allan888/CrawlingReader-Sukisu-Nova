#!/system/bin/sh
set -eu
mod=${0%/*}
base=$mod/payload/app
target=/system_ext/app
apk=CrawlingReader/CrawlingReader.apk
if [ "${1:-}" = test ]; then
  /data/adb/ksu/bin/busybox mount --make-rprivate /
  if [ -e "$target/$apk" ]; then
    # An upgrade may already have the previous module mounted.
    grep -F "lowerdir=/data/adb/modules/crawlingreader_nova/payload/app:$target" /proc/self/mountinfo >/dev/null || exit 1
    /system/bin/umount "$target"
  fi
fi
[ -s "$base/$apk" ] && [ ! -e "$target/CrawlingReader" ] || exit 1
before=$(ls -A "$target")
/system/bin/mount -t overlay -o "ro,lowerdir=$base:$target" overlay "$target"
if [ -r "$target/$apk" ] && [ "$(ls -A "$target" | grep -Fxv CrawlingReader)" = "$before" ] &&
   ls -Z "$target/$apk" | grep -Fq 'u:object_r:system_file:s0'; then
  echo "Verified $target/$apk"
  exit 0
fi
/system/bin/umount "$target"
echo "Mount check failed" >&2
exit 1
