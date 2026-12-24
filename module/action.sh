#!/system/bin/sh
mod=${0%/*}
cd "$mod" || exit 1
[ -r /system_ext/app/CrawlingReader/CrawlingReader.apk ] || { echo "未挂载，请重启后检查 mount.log"; exit 1; }
[ ! -e disable ] && [ ! -e remove ] || exit 1
[ "$(/system/bin/cmd activity get-started-user-state 0)" = RUNNING_UNLOCKED ] || { echo "请先解锁主用户"; exit 1; }
echo "正在设置并检查主用户的文档默认打开方式…"
CLASSPATH="$PWD/reader.jar" /system/bin/app_process / ReaderDefaults apply > status.log 2>&1
result=$?
cat status.log
if [ "$result" = 0 ]; then
  rm -f "$PWD/pending"
  echo "已完成。应用自带选择菜单不受系统默认设置控制。"
else
  echo "部分设置未生效，请查看 status.log"
fi
exit "$result"
