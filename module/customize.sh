#!/system/bin/sh
[ "$(getprop ro.product.device)" = raphael ] || abort "! 仅适用于 raphael"
[ "$(getprop ro.build.version.sdk)" = 36 ] || abort "! 需要 Android 16 API 36"
bb=/data/adb/ksu/bin/busybox
[ -x "$bb" ] && [ -x /data/adb/ksud ] || abort "! 请通过 SukiSU Nova 安装"
grep -qw overlay /proc/filesystems || abort "! 缺少 OverlayFS"
[ -d /system_ext/app ] || abort "! 缺少 /system_ext/app"
(cd "$MODPATH" && "$bb" sha256sum -c SHA256SUMS) || abort "! 模块文件校验失败"
set_perm_recursive "$MODPATH/payload" 0 0 0755 0644 u:object_r:system_file:s0
set_perm "$MODPATH/reader.jar" 0 0 0444
for s in "$MODPATH"/*.sh; do set_perm "$s" 0 0 0755; done
if /system/bin/pm path io.github.allan888.reader | grep -q '^package:'; then
  CLASSPATH="$MODPATH/reader.jar" /system/bin/app_process / ReaderDefaults verify || abort "! 无法验证已安装的 CrawlingReader 签名"
fi
ui_print "- 在隔离挂载空间检查系统目录"
"$bb" unshare -m /system/bin/sh "$MODPATH/mount.sh" test || abort "! 挂载预检失败"
touch "$MODPATH/pending"
ui_print "- 重启后将设置主用户的文档默认打开方式"
ui_print "- 请保留同签名独立 APK，停用后如有需要可重新安装"
