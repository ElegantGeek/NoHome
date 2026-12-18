# NoHome

[![Version](https://img.shields.io/badge/version-1.0.6-blue.svg)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3ddc84.svg)](#兼容性)
[![Framework](https://img.shields.io/badge/LSPosed-legacy%20API%2082-8a2be2.svg)](#安装lsposed--root)
[![Size](https://img.shields.io/badge/APK-~9.5%20KB-lightgrey.svg)](#变更)

让第三方桌面（launcher）在自己的进程里认为**自己就是系统默认桌面**，从此不再弹「设为默认桌面」「欢迎回来，请选择主屏幕应用」这类提示。

不写死包名，不碰 `system_server`，不修改系统真实默认桌面——按 Home 仍然打开你系统里真正设置的那个桌面。

> 典型场景：你用 Niagara / Lawnchair / Nova 当日常桌面，但系统每次回桌面都弹一次默认应用选择框；而系统设置里真正被设为默认的又是另一个桌面，来回切很烦。

## 特性

- **通用**：一个模块覆盖所有桌面，运行时用当前进程包名自检，不维护包名白名单。
- **只影响桌面**：进程内找不到自己的 HOME Activity 就直接 no-op，普通 App 即使被误勾选也不会被伪造。
- **覆盖 13 个 Hook 点**：`RoleManager` 角色查询、`ApplicationPackageManager` 的 `resolve*` / `queryIntentActivities*` / `getHomeActivities`（含 API 33+ 的 `ResolveInfoFlags` 重载与 `*AsUser` 变体）、`Settings.Secure` 的 `home` 键。
- **LSPosed 推荐作用域**：Manifest 里声明 `xposedscope` 指向 `@array/xposed_scope`，内置主流**第三方**桌面（Nova / Niagara / Lawnchair / Smart / Kvaesitso 等）的包名，LSPosed 会把它们置顶标「Recommended」。（内置 53 个包名，不收系统自带 / ROM 内置桌面，见[推荐作用域](#推荐作用域)。）
- **小**：R8 压缩 + v1 签名，APK 约 9.5 KB。

## 覆盖的 Hook

| 方法 | 行为 |
|---|---|
| `RoleManager.isRoleHeld(String)` | 参数为 `android.app.role.HOME` 时返回 `true` |
| `RoleManager.getRoleHolders(String)` | 参数为 HOME 时返回 `[当前包名]` |
| `ApplicationPackageManager.resolveActivity(Intent, int)` | HOME Intent 时返回伪造的自身 `ResolveInfo` |
| `resolveActivity(Intent, ResolveInfoFlags)` | API 33+ 重载，同上 |
| `queryIntentActivities(Intent, int)` | HOME Intent 时只返回自身，避免桌面因「还装着别的桌面」判定失败 |
| `queryIntentActivities(Intent, ResolveInfoFlags)` | API 33+ 重载，同上 |
| `getHomeActivities(List)` | 清空传入列表只放自身，并把返回值改成自身 `ComponentName` |
| `resolveActivityAsUser` / `queryIntentActivitiesAsUser`（int 与 Flags 两套） | 与上同规则 |
| `Settings.Secure.getString(ContentResolver, String)` / `getStringForUser(…, int)` | 键为 `home` 时返回自身 `ComponentName` 的扁平字符串（`包名/Activity`） |

伪造的 `ActivityInfo` / `ResolveInfo` 先复制真实对象再覆盖包名与组件名，保住 `icon`、`label`、`targetActivity`；`exported=true`、`enabled=true`、`isDefault=true`。

## 安装（LSPosed / root）

1. 下载并安装 `nohome-1.0.6.apk`（[Releases](../../releases)）。
2. 在 LSPosed 里启用模块。作用域里勾选要伪装的桌面——已内置主流桌面的推荐勾选，选你的桌面即可，多桌面可多选。
3. 强制停止该桌面，再重新打开。

这是 legacy 模块（`assets/xposed_init` + `xposedminversion=82`），没有 `staticScope`：作用域由你选，模块只在你选中的进程里加载，再用运行时自检确认「这个进程真的是桌面」才动手。

## 安装（LSPatch / 免 root）

LSPatch 通过给目标 APK 打补丁加载模块。

```bash
./patch.sh /path/to/launcher.apk
```

脚本会自动把 LSPatch CLI 下载到 `tools/lspatch.jar`（内置 SHA-256，校验不过直接失败），输出 `dist/patched/*-lspatched.apk`。也可以手动：

```bash
java -jar lspatch.jar launcher.apk -m nohome-1.0.6.apk -o out -f
adb uninstall <包名>
adb install out/*-lspatched.apk
```

**补丁包签名变了，必须先卸载原桌面再装，会清掉该桌面的布局和图标排列，先备份。** 这是免 root 补丁的硬代价；root + LSPosed 不需要重装。

每个目标桌面要单独打补丁；没有一个免 root 包能同时覆盖多个桌面。

## 推荐作用域

推荐作用域走的是 **legacy 模块唯一被 LSPosed 读取的通道**：Manifest 的 `<meta-data android:name="xposedscope" android:resource="@array/xposed_scope"/>`，数组本体在 [`res/values/arrays.xml`](res/values/arrays.xml)。

> 注意：`assets/xposed_scope` 这类「放在 assets 里的作用域文件」对 legacy 模块**无效**——LSPosed 只从 Manifest 的 `xposedscope`（资源数组或分号串）和现代格式的 `META-INF/xposed/scope.list` 读。

内置 53 个包名，**只收第三方桌面**（Nova、Niagara、Lawnchair、Smart、Kvaesitso、Neo、Total、Apex、ADW、Evie、KISS、AIO、Microsoft、GO、TSF、Solo、APUS、Holo、Atom、CM、Next、Ratio、Before、Stario、Hyperion、Action、Pear、Yandex、Shade、OpenLauncher 等）。系统自带桌面（AOSP / Pixel / MIUI / ColorOS / One UI 等 ROM 内置）已全部移除——模块只针对用户自己安装的第三方桌面。逐条来源见 [`docs/launcher-scope.md`](docs/launcher-scope.md)。

LSPosed 的表现：推荐项在作用域列表里置顶并标「Recommended」，如果你**从未保存过**这个模块的作用域，会预填进待勾选列表；保存过就只高亮，不会覆盖你的选择——所以它只是省一次点击，不是替你决定。

想加自己用的桌面：在 `res/values/arrays.xml` 的 `xposed_scope` 数组里加一行包名重新构建；或者干脆不管，在 LSPosed 里手动勾选。

## 兼容性

- 最低 Android 8.0（API 26）；`targetSdk 29`、v1-only 签名（为最小体积做的取舍，不影响 LSPosed / LSPatch 加载；不适合上 Google Play）。
- 在 OnePlus 13 / Android 17 / LSPosed 2.2.2 上定位并修复过 1.0.1 的加载失败（日志 `InstantiationException: has no zero argument constructor`）；1.0.2 起的修复版尚未在该机回传验证日志，装好后 `logcat` 出现 `NoHome: loaded in <桌面包名>` 才算生效。不同 OEM、不同桌面可能走私有判定路径，弹窗还在就带日志提 issue。
- 隐藏 API（`getHomeActivities`、`*AsUser`）在部分 ROM 上可能装不上 Hook，日志里会有 `hook ... failed`，主路径（`resolveActivity` / `queryIntentActivities`）不受影响。

## 构建

要求 JDK 17、Android SDK（build-tools 34.0.0、platform android-34）。

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/Android/Sdk
./build.sh
```

产物：`dist/nohome-1.0.6.apk`。构建确定性：`TZ=UTC`、固定 `SOURCE_DATE_EPOCH`、`zip -X`，同输入同 SHA-256。

签名密钥不入库：`build.sh` 读 `keystore.properties`，没有就要求环境变量 `KEY_STORE_PASSWORD`。

资源用 `aapt2 compile res/ → aapt2 link` 编译，`@array/xposed_scope` 被编译进 `resources.arsc`，不额外增加包内条目。

## 校验

```bash
./verify.sh dist/nohome-1.0.6.apk
```

检查项：v1 签名且 v2/v3/v4 关闭、zipalign、badging（包名/版本/minSdk 26/targetSdk 29/非 debuggable/无权限）、包内 7 个条目白名单、legacy 入口 `assets/xposed_init`、`xposedscope` 指向资源数组、从 `resources.arsc` 里捞出的包名合法且无重复无自身、dex 只有 2 个类且入口类保留 `public <init>()`、9 个方法引用齐全、无硬编码包名与发布口令。

`<init>` 那条是硬门禁：框架用 `Class.newInstance()` 实例化入口类，R8 一旦裁掉无参构造，模块就「装了但完全没效果」。1.0.1 就是这么翻车的。

## 目录

```text
src/                模块源码（单类 + Hooker 内部类）
stubs/              Xposed API 82 的编译期声明，不打进 dex
assets/             xposed_init（入口类清单）
res/values/          arrays.xml：xposed_scope 推荐作用域数组
test/fake-launcher  自建假桌面，用于 LSPatch 注入链路自测
build.sh            编译 → R8 → aapt2 → zipalign → apksigner
verify.sh           发版门禁
patch.sh            免 root：LSPatch 注入
docs/               作用域清单来源与历史审查
```

## 安全

- 不申请权限、不联网、没有导出组件、没有 native 代码。
- 不进入 `system_server`，只在自己被加载的进程里改包管理器返回值。
- 源码包不含 `keystore/`、`keystore.properties` 或 `.jks`；`test/fake-launcher` 用独立测试签名。
- `patch.sh` 下载的 LSPatch CLI 会做 SHA-256 校验，校验失败即删除并退出。

## 变更

见 [CHANGELOG.md](CHANGELOG.md)。1.0.6 补上 `Settings.Secure` 的 `home` 键 Hook；1.0.5 把推荐作用域收窄为只含第三方桌面；功能相关改动与已知问题见 [docs/REVIEW-1.0.2.md](docs/REVIEW-1.0.2.md)。

## 声明

`stubs/` 下的 Xposed API 声明来自 Xposed / LSPosed 项目，遵循 [LICENSE-XposedAPI.txt](LICENSE-XposedAPI.txt)（Apache-2.0）。模块本身仅供个人在自有设备上使用；伪造默认桌面状态可能违反某些桌面或 ROM 的使用条款，请自行判断。