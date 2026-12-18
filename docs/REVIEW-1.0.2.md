# NoHome 代码审查

> **2026-12-18 追记（1.0.2 复查）**：1.0.1 存在一个运行时阻断性缺陷，本文原结论「没有运行时阻断性缺陷」不成立。
> `r8-rules.pro` 只 keep 了 `handleLoadPackage`，R8 把入口类 `NoHome` 的默认构造 `<init>()` 当作无用代码裁掉；框架用
> `Class.newInstance()` 实例化入口类，直接抛 `InstantiationException: has no zero argument constructor`，模块从未加载。
> 真机日志（LSPosed 2.2.2 / bitpit.launcher）已确认。1.0.2 修复方式见 `CHANGELOG.md`。
> 教训：R8 压缩的模块必须把入口类 `<init>` 写进 keep 规则，并把「dex 里入口类带 public `<init>`」做成构建门禁。

# NoHome 1.0.0 代码审查（1.0.2 追记见文首）

## 结论

- 架构成立，用户真机反馈可用；没有运行时阻断性缺陷。
- 发现并修掉 1 个供应链安全问题：源码包的测试壳泄露发布密钥口令。APK 本身干净，问题只在源码包。
- 还有 3 个建议在后续版本修的模块健壮性问题；工具链与校验门禁已修。
- 1.0.1 已做体积优化（R8 + targetSdk 29 + v1-only，6,106 B），模块核心代码未动。
- “合并包 / 注入模式”可行：`patch.sh` 已经把模块、LSPatch loader、原 APK 和 4 个 ABI 的 so 合成一个自包含 APK。但免 root 只能逐个桌面 APK 打补丁，不存在一个包全局覆盖所有桌面。

## 审查范围

- 静态：`NoHome.java`、`AndroidManifest.xml`、`stubs/`、`build.sh`、`verify.sh`、`patch.sh`、README、CHANGELOG。
- 动态：`verify.sh` 实跑；`patch.sh` 对自建假桌面 APK 打补丁，并抽取补丁包内模块做字节比对；源码包重建 APK 哈希比对。
- 未覆盖：多 OEM / 多 Android 版本矩阵、split APK / App Bundle、系统签名桌面、带签名校验的桌面、LSPatch 在 Android 14/15 的全部机型。

## 做得好的

- 不写死包名，运行时用“自己包名 + `setPackage(自己)`”找 HOME Activity；普通 App 自动 no-op。
- `ThreadLocal` 递归守卫，避免 `isLauncher()` 内部查询再次触发自己的 Hook。
- 只伪造 HOME 相关查询，不碰普通 Intent。
- 模块 APK 无权限、无网络、无导出组件；dex 只有 2 个类；v2-only 签名，可复现构建。
- `queryIntentActivities` 只返回自己，避免“还装着别的桌面”导致默认判定失败。

## 已修问题

### P1 源码包泄露发布密钥口令（已修）

- 位置：`test/fake-launcher/build.sh` 曾用 `--ks-pass pass:<发布口令>` 引用发布密钥；`verify.sh` 也硬编码了同一个口令做扫描。
- 影响：源码包会发给别人/上传云盘；口令泄露后，只要再拿到 keystore 就能签同名包。APK 本身不含口令，但源码包是供应链风险。
- 修复：
  - 测试壳改用独立测试签名：`test/fake-launcher/build/test.jks`，口令是测试口令，和发布密钥无关。
  - `verify.sh` 改为从 `keystore.properties` 动态读取发布口令再扫描，源码包里不再出现明文。
  - 重新打包源码包，并做 `grep`/`tar -xzO | grep` 双重确认无发布口令。
- 验证：新源码包不再包含发布口令；测试壳可以独立构建并被 LSPatch 正常打补丁。

### P2 patch.sh 工程问题（已修）

- 原来默认模块 APK 写死 `nohome-1.0.0.apk`，升版本后 `patch.sh` 会找不到包。
- 原来优先用 `JAVA_HOME`，如果指向 Java 11，LSPatch 直接 `UnsupportedClassVersionError`。
- 原来用 `ls | tail -1` 选输出，目录里有旧补丁时会报错文件。
- 原来不校验补丁包内模块，嵌错文件也能“成功”。
- 修复后：从 `version.properties` 推导 APK；强制 Java 17；按时间取最新输出；抽取 `assets/lspatch/modules/<pkg>.apk` 与源 APK 做 `cmp` 字节比对。

### P3 verify.sh 门禁缺口（已修）

新增检查：

- APK 非 `debuggable`、非 `testOnly`、无 `uses-permission`。
- APK 条目白名单：只允许 `AndroidManifest.xml`、`resources.arsc`、`classes.dex`、`assets/xposed_init`。
- dex 不包含发布口令。
- 原有 v2 签名、zipalign、legacy 元数据、2 个类、方法引用、无硬编码包名保留。

## 建议后续版本（1.0.2）修的模块健壮性问题

当前 1.0.0 在用户设备上正常，以下不是阻断性问题；如果目标是“尽量适配所有第三方桌面”，建议修。

### P2-1 getHomeActivities 直接 clear/add，没防异常和不可变列表

- `afterHookedMethod` 里直接 `out.clear(); out.add(ri);`。
- 某些 OEM 的 `PackageManager` 返回不可变列表，或原方法抛异常后 after hook 仍执行，会抛 `UnsupportedOperationException` / 空指针。
- 建议：先 `if (param.getThrowable() != null) return;`，再 `try/catch` 包住 clear/add；失败只记日志，不 crash。

### P2-2 Hook 安装分组 try，一个方法缺失会拖累同组

- `hookRole` 里 `isRoleHeld` 和 `getRoleHolders` 在同一个 try；`hookPackageManager` 里 `resolveActivity` 和 `queryIntentActivities` 也在同一个 try。
- 某个 OEM 改了一个方法签名，另一个本来能挂的 Hook 也不会挂。
- 建议：每个 `findAndHookMethod` 单独 try/catch，失败只影响自己。

### P2-3 伪造的 ResolveInfo / ActivityInfo 字段过少

- 现在只填 `packageName`、`name`、`applicationInfo`、`exported`、`enabled`、`isDefault`。
- 有的桌面会读 `icon`、`labelRes`、`nonLocalizedLabel`、`targetActivity`、`resolvePackageName`；字段为空可能被判无效或显示空白。
- 建议：用 `new ResolveInfo(realResolveInfo)` 和 `new ActivityInfo(realActivityInfo)` 复制真实对象，再覆盖包名/组件名/exported/enabled/isDefault。Android 的这两个 copy constructor 在 API 26 可用。

### P3 其他小项

- `sIsLauncher`、`sPkg`、`sActivity` 是普通静态字段，多线程下建议加 `volatile`；当前竞态是良性的。
- `isHome(Intent)` 只看 `getPackage()`；显式 `setComponent()` 指向别的桌面时，`getPackage()` 可能为 null，建议同时检查 `getComponent()`。
- `app()` 的 `ActivityThread` 回退用模块 classloader 的 `Class.forName`；目前 `AndroidAppHelper` 是主路径，回退路径未在异常进程验证。

## 需要确认：版本号

当前 NoHome 是 `versionCode 1 / versionName 1.0.0`，新包名从 1 起算。你之前提过 `102102` 和 libxposed API 102：

- 如果要 NoHome 的 `versionCode` 也用 `102102`，需要明确；这会改 APK、源码包和所有哈希。
- NoHome 当前用 legacy API 82，是为了同一 APK 能进 LSPatch；Niagara 那版仍是 libxposed API 102。两者不是同一套 API 路线。

## 合并包 / 注入模式结论

`patch.sh` 就是注入模式，产物是自包含的：

```text
AndroidManifest.xml
assets/lspatch/config.json
assets/lspatch/loader.dex
assets/lspatch/modules/io.github.elegantgeek.nohome.apk
assets/lspatch/origin.apk
assets/lspatch/so/{arm64-v8a,armeabi-v7a,x86,x86_64}/liblspatch.so
classes.dex
resources.arsc
```

- 不需要再单独安装 NoHome 模块；装补丁包即可。
- 每个目标桌面 APK 单独打补丁；签名会变，必须先卸载原桌面，数据/布局会清。
- root + LSPosed 才能一个模块多桌面共用；免 root 没有全局方案。
- 已验证：补丁包内模块与源 APK 字节一致；测试壳可正常构建、打补丁。

## 建议下一步

1. 保持 1.0.0 APK 不动（用户已验证可用），只用已修过的源码包和工具链。
2. 如果要“尽量适配所有桌面”，在 1.0.2 修 P2-1 / P2-2 / P2-3，`versionCode 3`，重跑 `verify.sh` 与 `patch.sh`。
3. 如果要合并某个具体桌面，把该桌面的 APK 发我，直接跑 `patch.sh` 出补丁包。
