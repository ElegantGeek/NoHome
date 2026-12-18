# Changelog

## [1.0.6] - 2026-12-18

补上最后一条未覆盖的默认桌面判定路径（`Settings.Secure` 的 `home` 键），并修正 review 发现的文档与门禁问题。推荐作用域仍为 53 个第三方桌面，未变。

### 新增

- **Hook `Settings.Secure.getString(ContentResolver, String)` / `getStringForUser(ContentResolver, String, int)`**：部分桌面直接读系统设置里的 `home` 键判断默认桌面（普通 App 可读），返回值为 `ComponentName` 扁平串（`包名/Activity`）。现在键为 `home` 时返回自身，其余键原样放行；失败写入 `NoHome: hook ... failed` 日志。Hook 点共 13 个（Role 2 + PackageManager 9 + Settings 2）。

### 文档修正

- README「兼容性」：原写「已在 OnePlus 13 / Android 17 / LSPosed 2.2.2 上验证模块加载与桌面识别」，实际该机日志只证实过 1.0.1 加载失败；改为准确表述（定位并修复过 1.0.1，1.0.2+ 待真机日志确认）。
- README：「覆盖 21 条判定路径」与实际 Hook 点不符，改为「13 个 Hook 点」并补 `Settings.Secure` 表格行；方法引用数 7 → 9。
- `docs/launcher-scope.md`：删掉不存在的「清单文件 `xposed_scope.txt`」，改为描述 `res/values/arrays.xml` 的 `xposed_scope` 数组。
- `docs/lsposed-scope.md`：版本引用 1.0.4/code 5 → 1.0.6/code 7，tag 示例 `7-1.0.6`。

### 校验加固（verify.sh）

- `xposedmodule`、`xposedminversion`、`xposeddescription` 改为按 meta-data 节点精确断言（原来 `grep -q "82"` 太宽，manifest 任意位置出现 82 就过）。
- 发布口令扫描从只扫 dex 扩到 dex + AndroidManifest + resources.arsc。
- 方法引用检查加入 `getString` / `getStringForUser`。

### 体积 / 校验

- APK 9,696 B（1.0.5 为 9,489 B），versionCode 7 / versionName 1.0.6，SHA-256 `2dd8f9c841f87c6e9fb84e427db31bc017224e75e3ceba235c6f71852defe58d`；v1 签名、zipalign、入口 `public <init>`、`xposedscope -> android:resource=@array/xposed_scope`、53 条包名合法；连续构建哈希一致。
- 与 1.0.5 同签名可覆盖安装。

## [1.0.5] - 2026-12-18

推荐作用域只保留第三方桌面：移除了 31 个系统自带 / ROM 内置桌面，数组从 84 条降到 53 条。Hook 逻辑与 1.0.4 相同。

### 变更

- **`res/values/arrays.xml`**：删掉 AOSP / 类原生 5（`com.android.launcher2`、`com.android.launcher3`、`com.google.android.apps.nexuslauncher`、`org.lineageos.trebuchet`、`com.google.android.launcher`）、国产 ROM 19（MIUI/POCO、华为、荣耀、OPPO、一加、realme、vivo/iQOO、魅族、中兴/努比亚、传音、联想、TCL、金立、锤子等）、海外厂商 7（三星、索尼、LG、华硕、Nothing、摩托罗拉、诺基亚）。
- 保留第三方桌面 53 个：Nova、Niagara、Lawnchair 各变体、Smart Launcher 免费/付费、Kvaesitso、Neo、Total、Apex、ADW、Evie、Olauncher、Unlauncher、KISS、AIO、Ruthless、Microsoft、GO、TSF、Solo、Zero、APUS、KK、Holo、Atom、CM、Next、Ratio、Before、Stario、Posidon、Hyperion、Action、Pear、Yandex、Shade、OpenLauncher、Lucid 等。模块本身仍不写死包名，手动勾选任何桌面都生效，这个列表只是 LSPosed 的推荐项。
- `verify.sh` 作用域条目下限从 ≥20 提到 ≥50。
- `docs/launcher-scope.md` 保留 84 条核实记录，注明当前推荐只取第三方 53 条。

### 体积 / 校验

- APK 9,489 B（1.0.4 为 10,755 B），versionCode 6 / versionName 1.0.5，SHA-256 `fb4fcbcb9078b5e4448187f388410acea1d1d335026e1f59c69d1e7896111bc0`；v1 签名、zipalign、入口 `public <init>`、`xposedscope -> android:resource=@array/xposed_scope`、53 条包名合法。
- 与 1.0.4 同签名可覆盖安装；装完重进作用域页即可看到新推荐列表（已保存的作用域不会被覆盖，点菜单「使用推荐作用域」会按新列表覆盖勾选）。

## [1.0.4] - 2026-12-18

修 1.0.3 推荐作用域不生效。Hook 逻辑、包名表与 1.0.3 完全相同，只改 Manifest 一个属性。

### 修复（阻断性）

- **推荐作用域在 LSPosed 里不出现 / 不预勾选**：1.0.3 的 Manifest 写的是 `<meta-data android:name="xposedscope" android:value="@array/xposed_scope" />`，应为 `android:resource="@array/xposed_scope"`。
  - LSPosed `ModuleUtil.Module.getScopeList()` 读的是 `app.metaData.getInt("xposedscope")`；而 AOSP `PackageParser.parseMetaData()` 只在 `android:resource` 时写 `Bundle.putInt(name, resId)`，`android:value` 指向资源数组时 `TypedValue` 是 `TYPE_REFERENCE`，落进 `else` 分支直接丢弃——`metaData` 里根本没有 `xposedscope` 这个 key，读出来是 0 / null。
  - 对照：`io.github.lmk26.neteasemailhook`、`com.fkzhang.wechatxposed` 等已上架 legacy 模块的 APK 里，`xposedscope` 都是 `android:resource(0x01010025)`。
  - 修复：Manifest 改为 `android:resource`；`verify.sh` 门禁改为要求 `android:resource(0x01010025)=@<array id>`，并禁止出现 `android:value(0x01010024)`（之前那条门禁反而把错误的 `android:value` 当通过条件）。
- LSPosed 端表现（读 manager 源码确认）：`getScopeList()` 非空时才会把包名放进推荐集合，在作用域列表置顶、条目下方显示「由模块推荐」，菜单出现「使用推荐作用域」。

### 关于「预勾选」的边界

- 只有该模块**保存过的作用域为空**时才会自动预勾选推荐包（`ScopeAdapter.refresh()` 的 `emptyCheckedList`）。你之前给 NoHome 保存过作用域（`bitpit.launcher` 已勾选），LSPosed 不会覆盖已有勾选，只会高亮推荐项；此时点右上角菜单 →「使用推荐作用域」即可一次勾上 84 个。
- 想回到纯预勾选状态：把模块作用域全部取消保存一次，重新进入作用域页即可。

### 体积 / 校验

| 版本 | APK | 说明 |
|---|---|---|
| 1.0.3 | 10,737 B | `android:value`，推荐作用域静默失效 |
| 1.0.4 | 10,755 B | `android:resource`，其余不变 |

- `verify.sh` 全绿：v1 签名 / zipalign / 1.0.4 (code 5) / SDK 26-29 / 7 条目 / 入口 `public <init>` / 84 条包名 / `xposedscope -> android:resource=@array/xposed_scope (0x7f010000)`。
- 与 1.0.3 同签名，可直接覆盖安装。

## [1.0.3] - 2026-12-18

只加推荐作用域，Hook 逻辑与 1.0.2 完全相同。

### 新增

- **LSPosed 推荐作用域**：Manifest 增加 `<meta-data android:name="xposedscope" android:value="@array/xposed_scope"/>`，数组本体在 `res/values/arrays.xml`，内置 84 个主流桌面包名（AOSP / 类原生 5、国产 ROM 19、海外厂商 7、第三方桌面 53）。装完模块打开 LSPosed，作用域列表里这些包会置顶标「Recommended」；从未保存过作用域时还会预填，省掉逐个找桌面的麻烦。
- 为什么不用 `assets/xposed_scope`：LSPosed 对 legacy 模块**不读** assets 下的作用域文件，只认 Manifest 的 `xposedscope`（资源数组或分号串）。走错通道的话文件打进去了也不生效，参考 `docs/launcher-scope.md` 与 LSPosed `ModuleUtil.getScopeList()`。
- `build.sh` 增加 `aapt2 compile res/`，`@array/xposed_scope` 编译进 `resources.arsc`，包内条目仍是 7 个。
- `verify.sh` 新增作用域门禁：`xposedscope` 必须指向资源数组，并从 APK 的 `resources.arsc` 反解数组逐条校验包名合法、无重复、不含模块自身。

### 修复（发布前加固）

- `patch.sh` 下载的 LSPatch CLI 增加 SHA-256 固定校验（`c179d884…c3540`），不符即删包退出——这个 JAR 会在目标桌面进程里执行，原来裸下载是供应链口子。
- `verify.sh` 的口令扫描不再假绿：同时比对 `KEY_STORE_PASSWORD` 与 `KEY_KEY_PASSWORD`；没有 `keystore.properties` 时显式提示跳过，而不是静默通过。

### 体积

| 版本 | APK | 说明 |
|---|---|---|
| 1.0.2 | 6,868 B | 无推荐作用域 |
| 1.0.3 | 10,737 B（+3,869 B） | 84 条包名进 `resources.arsc`，其余不变 |

### 校验

- `verify.sh` 全绿：v1 签名 / zipalign / badging 1.0.3 (code 4) / SDK 26-29 / 7 个包内条目 / legacy 入口 / `xposedscope` → `@array/xposed_scope` / 84 条包名合法 / dex 2 个类 / 入口 `public <init>` / 方法引用齐全 / 无口令。
- 连续两次构建 SHA-256 一致：`ce91cb12bdeb7970ed6deba93cec06ab04a4ca8d2ac1bd4b82af8e6ac47f9891`。
- 与 1.0.2 同签名，可直接覆盖安装；装完在 LSPosed 里重新确认作用域勾选（旧版本保存过的选择不会被推荐列表覆盖）。

## [1.0.2] - 2026-12-18

修复 1.0.1 的失效根因（R8 裁掉入口类无参构造），并补齐默认桌面判定链路。

### 修复（阻断性）

- **入口类无参构造被 R8 删除**：`r8-rules.pro` 只 keep 了 `handleLoadPackage`，`NoHome` 的默认构造 `<init>()` 被当作无用代码裁掉。框架用 `Class.newInstance()` 实例化入口类，直接抛 `InstantiationException: has no zero argument constructor`，模块一行 Hook 都没装上——表现就是「装了但完全没效果」。
  - 现场日志（LSPosed 2.2.2，`bitpit.launcher`）：`Failed to load class io.github.elegantgeek.nohome.NoHome` / `java.lang.InstantiationException: ... has no zero argument constructor`，栈顶在 `XposedInit.initModule`。
  - 修复：源码显式写 `public NoHome()`，R8 规则加 `public <init>();`；`verify.sh` 增加门禁，dex 里入口类缺 `<init>` 直接构建失败。
- **`getHomeActivities(List)` 只改了出参、没改返回值**：Android 该方法返回 `ComponentName`（当前默认桌面）。只塞列表不改返回值，桌面读返回值仍判自己不是默认。现在同时 `setResult(new ComponentName(自身包名, 自身 HOME Activity))`。
- **`getHomeActivities` 未防异常**：先判 `param.getThrowable()`，列表读写包 `try/catch`，不可变列表不再抛 `UnsupportedOperationException`。

### 增强

- 每条 Hook 独立 `try`，单条失败只影响自己；失败原因写 `XposedBridge.log`（`NoHome: ` 前缀）。
- 关键节点日志：加载到哪个进程、是否识别为桌面、命中哪个包/Activity、哪条 Hook 装失败。
- 补 Hook：`resolveActivityAsUser` / `queryIntentActivitiesAsUser`（int 与 `ResolveInfoFlags` 两套重载），共 10 个方法。
- 伪造 `ResolveInfo` / `ActivityInfo` 改为先复制真实对象再覆盖包名/组件名，保住 `icon`、`label`、`targetActivity` 等字段。
- 识别失败不再永久缓存（只在成功时缓存），静态字段加 `volatile`；`isHome()` 同时比对显式 `ComponentName`。

### 体积

| 版本 | APK | 说明 |
|---|---|---|
| 1.0.1 | 6,106 B | R8 裁掉入口构造，不可用 |
| 1.0.2 | 6,868 B（+762 B） | 补日志与 asUser Hook；仍为 R8 + targetSdk 29 + v1-only |

### 校验

- `verify.sh` 全绿：v1 签名、zipalign、badging 1.0.2 (code 3) / SDK 26-29、7 个包内条目、legacy 入口、dex 2 个类、入口类 public `<init>` 存在、方法引用齐全、无硬编码包名/口令。
- SHA-256 `594964e6c11c94c6561042a8fe45f7de0dd401fff1af3675136144e759f4ec03`。
- 与 1.0.1 同一签名，可覆盖安装；装完在 LSPosed 里保持作用域 `bitpit.launcher`，强制停止 Niagara 再打开。

## [1.0.1] - 2026-11-24

体积优化版：12,556 B → 6,106 B（-51%），功能不变。

### 变更

- dex 由 d8 改为 R8 压缩：6,704 B → 5,560 B；Hooker 类被重命名，入口类和 Xposed 回调方法名保留。
- `targetSdk` 34 → 29；v2-only 改为 v1-only。Android 11 的“target 30+ 必须 v2”限制不适用于 targetSdk 29；minSdk 26 不变。
- `verify.sh` 改为校验 v1、targetSdk 29、7 个包内条目和 R8 后的 2 个类。
- `patch.sh` 从 `version.properties` 推导 APK，自动校验注入模块字节一致。

### 代价

- targetSdk 29 是旧目标，不适合上 Google Play；作为 Xposed 模块不影响 LSPosed / LSPatch 加载。
- v1-only 是 JAR 签名；只在模块安装层面，LSPatch 补丁包仍由 LSPatch 重新签名。
- 同包名同 key，可从 1.0.0 覆盖安装；免 root 的补丁桌面仍需重新打补丁并卸载重装。

### 校验

- APK 6,106 B，versionCode 2 / versionName 1.0.1，v1 签名。
- R8 后 dex 5,560 B，2 个类。
- 连续两次构建 SHA-256 一致。
- LSPatch 对假桌面 APK 补丁成功，嵌入模块与源 APK 字节一致。

## [1.0.0] - 2026-11-24

NoHome 通用版首发：不写死包名，被模块加载、声明了 HOME Activity 的第三方桌面都能被伪装成默认桌面。

### 功能

- 运行时识别当前进程：包名取 `Application.getPackageName()`，HOME Activity 用 `queryIntentActivities(MAIN + HOME, setPackage(自己))` 查找。
- 覆盖 `RoleManager.isRoleHeld` / `getRoleHolders`、`ApplicationPackageManager.resolveActivity` 两个重载、`queryIntentActivities` 两个重载、`getHomeActivities`。
- 运行时守卫：找不到 HOME Activity 的包直接 no-op，普通 App 不会被误伤。
- legacy Xposed 入口，同一 APK 兼容 LSPosed（root）与 LSPatch（免 root 补丁）。
- 提供 `patch.sh`，自动下载 LSPatch CLI 并嵌入模块。

### 审查修正（源码包，2026-11-24）

- 安全：`test/fake-launcher` 改用独立测试签名，不再引用发布密钥口令；源码包内不再包含发布口令。
- 工程：`patch.sh` 从 `version.properties` 推导模块 APK，强制 Java 17，自动校验补丁包内模块与源 APK 字节一致。
- 校验：`verify.sh` 增加非 debuggable / 非 testOnly / 无权限 / 包内条目白名单 / 发布口令扫描。

### 限制

- 只让桌面“认为自己是默认”，不改系统真实默认桌面。
- 免 root 走 LSPatch 需要重装目标桌面，签名变化会清数据。
- LSPatch v0.6 在 Android 14/15 的兼容性未做全矩阵实测；用户真机反馈可用。

### 校验

- APK 12,556 B，versionCode 1 / versionName 1.0.0，v2 签名。
- dex 只有 `NoHome` 与 `NoHome$Hooker` 两个类。
- LSPatch 对假桌面 APK 补丁成功，`patch.sh` 自动校验嵌入模块与源 APK 字节一致。
- 用户真机反馈可用；未做多 OEM / 多 Android 版本矩阵。
