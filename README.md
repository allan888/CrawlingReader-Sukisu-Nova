# CrawlingReader for SukiSU Nova

适配 **Redmi K20 Pro（raphael）· Android 16 / API 36 · SukiSU Nova**。内置 [CrawlingReader v1.0.9](https://github.com/allan888/CrawlingReader/releases/tag/v1.0.9) 的正式签名 APK。支持新建文本和 Office 文件，可编辑 DOCX、PPTX 文字和 XLSX 单元格，旧版 DOC、PPT、XLS 需转换后另存副本。

[下载模块 ZIP](https://github.com/allan888/CrawlingReader-Sukisu-Nova/releases/download/v1.2.1/CrawlingReader-SukiSU-Nova-v1.2.1.zip) · [校验值](https://github.com/allan888/CrawlingReader-Sukisu-Nova/releases/download/v1.2.1/SHA256SUMS) · [更新日志](CHANGELOG.md)

## 模块更新

从 v1.1.1 起，Nova 可通过 [update.json](https://raw.githubusercontent.com/allan888/CrawlingReader-Sukisu-Nova/main/update.json) 检查模块新版本。旧版没有该地址，需手动下载上方 ZIP，在 Nova 中覆盖安装并重启一次，无需先卸载。仅更新阅读器 APK 不会更新模块。

发布新版本时，请递增 module/module.prop 中的 versionCode，同步版本号、update.json、CHANGELOG.md 和下载链接。构建会核对清单与 ZIP 名称。发布后请从线上清单回下载并核对安装包。

## 安装与使用

1. 保留现有同签名 CrawlingReader，并备份重要文件。若想保留当前各格式的其他默认应用，请先记下选择。模块将尝试更改主用户的文档默认应用。
2. 在 SukiSU Nova 的模块页面从本地选择发行版 ZIP。请使用 Releases 的安装包，GitHub 自动生成的 Source code 源码包缺少 APK 和 DEX。
3. 重启手机，解锁主用户后等几秒。首次成功后不会在每次开机时重设。若开机后 15 分钟内未解锁、安装了其他阅读器或手动清除了默认值，可在模块页点击「操作」重新应用。
4. 在文件管理器直接点文档测试。显式的「打开方式」菜单、应用内预览、指定其他包名的请求仍可绕过系统默认项。

## 行为与边界

- 安装过程检查设备、系统版本、APK 和辅助程序摘要，在独立挂载命名空间预检。若已有阅读器，还会核对签名。需要支持只读 OverlayFS、BusyBox unshare 和 Nova 启动脚本。
- 开机在 `/system_ext/app` 增加一层只读挂载。CrawlingReader 是普通系统应用，不申请特权白名单、平台签名或应用内 root。原有同签名版本可能以更新后的系统应用保留在 /data/app。应用内升级后，模块里的基础 APK 仍是 v1.0.9。
- 由独立的 root 辅助程序通过 Android 16 包管理服务写入普通首选应用规则。只处理用户 0 的 `ACTION_VIEW` 和 `content://`。不直接编辑系统 XML。ROM 若修改内部接口，可能无法设置，需查看日志。
- 支持 Word（DOC、DOCX）、PowerPoint（PPT、PPTX）、Excel（XLS、XLSX）只读预览及常见文本、Markdown、PDF、配置、日志、JSON、XML、YAML、CSV 和源码等。按 39 种明确 MIME 类型及 47 种扩展名测试。空类型、缺失类型和 application/octet-stream 只对指定文件后缀匹配，不设全局二进制文件默认值。若 URI 没有文件名且类型也不明确，系统无法判断扩展名。
- 首选项会受到现有默认值、第三方候选应用和 ROM 策略影响。状态日志会列出未生效的规则。不同文件管理器传递的 URI 和 MIME 可能不同。

## 检查

在已授权 root 的 ADB shell 中执行以下命令。

```sh
pm list packages -s io.github.allan888.reader
cd /data/adb/modules/crawlingreader_nova
cat mount.log status.log
CLASSPATH="$PWD/reader.jar" app_process / ReaderDefaults check
cmd package resolve-activity --brief -a android.intent.action.VIEW -d content://example/test.conf -t ""
```

系统应用列表应包含 `io.github.allan888.reader`。检查结果中的 `system=true` 表示系统身份已确认，`Unresolved total: 0` 表示本轮测试请求均直接解析到阅读器。运行 check 不会调用写入接口。

## 停用和还原

在 Nova 停用或卸载模块并重启，即可移除本模块的挂载。单独保留原版 APK，若系统移除阅读器，可重新安装同签名 APK。停用不会自动恢复旧的首选项，也不会删除你的文档。需要撤销时，在阅读器应用信息中清除默认打开设置，或使用以下命令。这会同时清除以前手动设给 CrawlingReader 的首选项，其他应用的默认项需要重新选择。

```sh
cmd package clear-package-preferred-activities io.github.allan888.reader
```

## 构建

使用 Python 3.10+、JDK 21、Android SDK Platform 36 和 Build Tools 36.0.0。设置 JAVA_HOME、ANDROID_HOME 后运行 `python build.py`，也可运行 `python build.py /path/to/CrawlingReader.apk` 指定同版本正式包。构建脚本固定 APK 的 SHA-256，输出在 build 目录。

## 验证范围

在 raphael 真机上通过独立命名空间的挂载预检和签名检查。Android 16 模拟器中用临时内存层承载 APK，重启 Android 框架后确认 SYSTEM 和 UPDATED_SYSTEM_APP 标志。安装第二个候选阅读器后验证了首选项写入、框架重启后的匹配及清除操作。尚未在真机全局安装并重启验证。

v1.1.0 在 Android 16 模拟器中验证了 47 种扩展名和 39 种明确 MIME 类型。通过未指定目标应用的系统打开请求，六种 Office 样例均由模块中的正式签名版 v1.0.7 打开。
