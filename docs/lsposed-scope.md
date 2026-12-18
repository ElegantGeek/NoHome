# LSPosed 推荐作用域（Scope）读取规则核实报告

> 调研对象：legacy Xposed 模块（`assets/xposed_init` + Manifest `xposedminversion`）与 Modern（libxposed）模块。
> 核实方式：直接读 LSPosed 源码（v1.4.1 / v1.9.2 / archive/master 三个版本）、libxposed 示例工程、Xposed-Modules-Repo 提交机器人源码与 README。
> 结论日期：2026-12-18。每条结论后附可核对出处；查不到的条目明确标注「未证实」。

## 一句话结论

**对 legacy 模块，LSPosed 既不读 `assets/xposed_scope` 也不读 `assets/xposed_scope.txt`；legacy 唯一被识别的推荐作用域通道是 Manifest 的 `<meta-data android:name="xposedscope">`（字符串数组资源或分号分隔字符串）。Modern 格式才用 `META-INF/xposed/scope.list`。Manager 不会把推荐清单静默写进已保存作用域：推荐项只置顶并加「Recommended」角标，仅在「从未保存过作用域」时预填进待勾选列表，最终是否勾选/保存仍由用户决定（1.x 与 2.x 行为一致）。**

---

## 0. 两种模块格式的判定基线

| 维度 | Legacy（XposedBridge 旧 API） | Modern（libxposed API 102） |
|---|---|---|
| 入口清单 | `assets/xposed_init`（每行一个入口类） | `META-INF/xposed/java_init.list`（每行一个入口类） |
| 版本/描述 | Manifest meta-data：`xposedminversion`、`xposeddescription`、`xposedmodule` | `META-INF/xposed/module.prop`（`minApiVersion` / `targetApiVersion` / `staticScope` / `autoHotReload`） |
| 推荐作用域 | Manifest meta-data `xposedscope`（见 §1） | `META-INF/xposed/scope.list`（见 §1） |
| 判定依据（Manager） | APK 内存在 `xposedminversion` 且无 modern 入口 | APK 内存在 `META-INF/xposed/java_init.list` |

> 注：legacy 判定只看 Manifest 是否含 `xposedminversion`（`ModuleUtil.isLegacyModule()`，`ModuleUtil.java#L121-L123`）；`xposedmodule` 这个布尔 meta-data 在 LSPosed 源码中**未被读取**，仅为原始 Xposed 惯例保留，不影响模块识别。

出处：
- 现代判定（Manager 侧）：`ModuleUtil.java` `getModernModuleApk()` 仅以 `META-INF/xposed/java_init.list` 是否存在为 modern 依据。
  - v1.9.2：https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L100-L123
  - archive/master：https://github.com/LSPosed/LSPosed/blob/archive/master/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L100-L123
- 判定依据（daemon 侧）：`ConfigFileManager.loadModule()` 先读 `java_init.list`，非空即 modern；为空才回退 legacy 读 `assets/xposed_init` / `assets/native_init`。
  - v1.9.2：https://github.com/LSPosed/LSPosed/blob/v1.9.2/daemon/src/main/java/org/lsposed/lspd/service/ConfigFileManager.java#L380-L396
  - archive/master：https://github.com/LSPosed/LSPosed/blob/archive/master/daemon/src/main/java/org/lsposed/lspd/service/ConfigFileManager.java#L388-L396
- 现代三文件示例（libxposed/example）：
  - https://github.com/libxposed/example/tree/HEAD/app/src/main/resources/META-INF/xposed
  - `module.prop` 内容：`minApiVersion=101` / `targetApiVersion=102` / `staticScope=true` / `autoHotReload=true`；`scope.list` 仅一行 `com.android.settings`；`java_init.list` 为入口类。

---

## 1. 推荐作用域：文件名、路径、格式

### 1.1 Legacy 模块：没有 assets 作用域文件

**结论：** 在 LSPosed v1.4.1、v1.9.2、archive/master 全量源码中，legacy 模块的推荐作用域**只**从 Manifest meta-data `xposedscope` 读取；不存在 `assets/xposed_scope`、也不存在 `assets/xposed_scope.txt` 这一被框架读取的文件。

读取代码（`ModuleUtil.getScopeList()`）：
1. 先按**资源 ID** 取 `xposedscope`：`app.metaData.getInt("xposedscope")`，非 0 时用 `getResourcesForApplication(app).getStringArray(...)`；
2. 否则按**字符串**取：`app.metaData.getString("xposedscope")`，按 `;` 拆分；
3. 两者都没有，再回退在线仓库 `OnlineModule.getScope()`（见 §3.3）。

出处：
- v1.9.2：https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L354-L387
- archive/master：https://github.com/LSPosed/LSPosed/blob/archive/master/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L354-L387
- v1.4.1 同构（resource 数组 → 分号串 → 在线回退）：https://github.com/LSPosed/LSPosed/blob/v1.4.1/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L255-L279

**两种合法写法（Legacy）：**

写法 A — 字符串数组资源（资源名惯例叫 `xposed_scope`，注意它在 `res/values/arrays.xml`，**不是 assets）：**
```xml
<application ...>
    <meta-data android:name="xposedminversion" android:value="82" />
    <meta-data android:name="xposedscope" android:resource="@array/xposed_scope" />
</application>
```
```xml
<!-- res/values/arrays.xml -->
<resources>
    <string-array name="xposed_scope">
        <item>com.android.launcher3</item>
        <item>com.google.android.apps.nexuslauncher</item>
    </string-array>
</resources>
```

写法 B — 分号分隔字符串（无需资源文件）：
```xml
<meta-data android:name="xposedscope"
           android:value="com.android.launcher3;com.google.android.apps.nexuslauncher" />
```

> 名称辨析：第三方模块常见的资源数组名 `xposed_scope`（如 `res/values/arrays.xml` 里的 `<string-array name="xposed_scope">`）是 **res 资源名**，由 Manifest `xposedscope=@array/xposed_scope` 引用；它**不是** assets 下的文件。把它放进 `assets/` 框架不会读。

### 1.2 Modern 模块：`META-INF/xposed/scope.list`

**结论：** Modern 模块的推荐作用域文件是 `META-INF/xposed/scope.list`（在 APK 的 `META-INF/xposed/` 下，不在 assets）。读取代码：`modernModuleApk.getEntry("META-INF/xposed/scope.list")`，`reader.lines().collect(...)` 原样收集。

出处：
- v1.9.2：https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L304-L311
- archive/master：https://github.com/LSPosed/LSPosed/blob/archive/master/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L304-L311
- 模板实物：https://github.com/libxposed/example/blob/HEAD/app/src/main/resources/META-INF/xposed/scope.list

**注意：`module.prop` 里没有 scope 列表字段。** 源码只从 `module.prop` 读 `minApiVersion`、`targetApiVersion`、`staticScope` 三个键（archive/master `ModuleUtil.java#L296-L303`），作用域清单一律走 `scope.list`。

### 1.3 格式规则（两种格式通用）

| 规则 | 核实结论 | 出处 |
|---|---|---|
| 每行一个包名 | 是。匹配为整串相等：`scopeList.contains(packageName)` | ScopeAdapter 匹配行，见 §2.2 |
| 是否支持 `包名/Activity` | **不支持。** 匹配链路只拿 `packageName` 与清单做 `contains`，代码中没有任何按 `/` 拆分 Activity 的逻辑 | `ScopeAdapter.java#L535`（`scopeList.contains(packageName)`）；全树无 `split("/")` 作用域拆分 |
| 注释 `#` | **读取代码不做注释过滤。** 入口清单 `xposed_init`/`java_init.list` 的解析器会跳过 `#` 开头与空行（`ConfigFileManager.readName()`），但作用域清单解析器不做 trim/注释/空行剔除 | 入口解析：`ConfigFileManager.java#L363-L377`；作用域解析：`ModuleUtil.java#L306-L307`（modern `lines().collect`）、`#L358-L364`（legacy 数组/`split(";")`） |
| 空行 / 行尾空格 | 读取代码不剔除。建议清单里不要留空行、注释、行尾空格，避免产生不匹配的字面条目 | 同上 |
| 大小写 / 包名合法性 | 比较区分大小写；包名应符合 `[a-z][a-z0-9_]*(\.[a-z0-9_]+)+` 规范 | 取值见 NoHome `verify.sh` 既有校验；框架侧仅做相等比较 |

**补充历史兼容：** legacy 清单里写 `android` 会被框架按历史原因与 `system` 互换（`android`↔`system`，对应 system_server）。出处：`ModuleUtil.java#L375-L383`（v1.9.2 / archive/master 同名）。

---

## 2. Manager 表现：自动勾选还是推荐高亮？

### 2.1 两套独立集合

Manager 适配器里推荐集合与已勾选集合是分开的：
- `recommendedList` —— 来自 `module.getScopeList()`（推荐作用域）；
- `checkedList` —— 来自 `ConfigManager.getModuleScope(module.packageName)`（**用户已保存**的作用域）。

出处：
- v1.9.2：https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L103-L104
- archive/master：https://github.com/LSPosed/LSPosed/blob/archive/master/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L103-L104

### 2.2 加载时的预填逻辑

```
tmpChkList = 已保存作用域（ConfigManager.getModuleScope）
emptyCheckedList = tmpChkList 为空
遍历已安装应用：
    若在推荐清单 scopeList.contains(packageName)：
        加入 recommendedList
        若 emptyCheckedList（从未保存过作用域）：同时预填进 tmpChkList
```

出处：
- v1.9.2：https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L510-L560
- archive/master：https://github.com/LSPosed/LSPosed/blob/archive/master/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L510-L560

**含义（关键）：**
- **首次安装 / 从未保存过作用域**：推荐目标在界面上被**预打勾**，但这只是内存里的待勾选状态；持久化要靠启用模块主开关或勾选时的 `setModuleScope`（`ScopeAdapter.java#L138-L139`、`#L569-L589`）。
- **已有保存选择**：推荐项**不会**自动勾选，只是排到列表顶部并加「Recommended」角标（`ScopeAdapter.java#L206-L213` 排序、`#L421-L432` 角标文案 `requested_by_module`）。
- 框架**不会**把推荐清单静默写入配置库；生效作用域始终以用户已保存的勾选为准。

### 2.3 「使用推荐」动作

- 仅当存在推荐清单时，菜单才出现 `Recommended`（`use_recommended`）项；清单为空则移除该菜单项。
  - 出处：`ScopeAdapter.java#L343-L347`（v1.9.2 / archive/master 同名）。
- 点「Recommended」→ `checkRecommended()`：把 `recommendedList` 合并进 `checkedList`，再调 `ConfigManager.setModuleScope(...)` **写入已保存作用域**。这是用户主动动作，不是自动行为。
  - v1.9.2：https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L228-L241
  - archive/master：https://github.com/LSPosed/LSPosed/blob/archive/master/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L228-L241
- 字符串资源：`use_recommended`（Recommended）、`requested_by_module`（Recommended）、`no_scope_selected_has_recommended`（未选应用，是否选用推荐？）。
  - v1.9.2 `res/values/strings.xml#L143-L153`。

### 2.4 1.x / 2.x 版本差异

对比 v1.9.2（1.x 最新）与 archive/master（2.x 重构）：`recommendedList/checkedList` 分离、空保存时预填、推荐置顶角标、`use_recommended` 菜单、`checkRecommended` 写入路径——**两套版本逻辑一致**，未发现「1.x 自动勾选、2.x 仅推荐」这类行为分叉。

> 备注：archive/master 的 `checkRecommended()` 在合并推荐前会先移除本用户自身旧选择（`tmpChkList.removeIf(i -> i.userId == module.userId)`），再 `addAll(recommendedList)`，其余语义不变。

---

## 3. 新旧格式优先级、共存与误判风险

### 3.1 现代/legacy 判定只看入口清单

- Manager：`getModernModuleApk()` 只在 APK 找到 `META-INF/xposed/java_init.list` 时才判为 modern（`ModuleUtil.java#L107-L118`）。
- daemon：`loadModule()` 读 `java_init.list`；非空 → `legacy=false`，读 `META-INF/xposed/native_init.list`；为空 → `legacy=true`，回退读 `assets/xposed_init`、`assets/native_init`（`ConfigFileManager.java#L388-L396`）。
- 仅凭 `META-INF/xposed/scope.list` 或 `module.prop` 存在，**不足以**判为 modern；缺 `java_init.list` 仍按 legacy 处理。

### 3.2 作用域来源优先级

按 `getScopeList()` 实际取值顺序：
1. **modern**：`META-INF/xposed/scope.list`（构造时已读入 `scopeList`，`ModuleUtil.java#L304-L311`）；
2. **legacy**：Manifest `xposedscope`（资源数组 → 分号串，`ModuleUtil.java#L358-L364`）；
3. **回退**：在线仓库 `RepoLoader.getOnlineModule(packageName).getScope()`（`ModuleUtil.java#L368-L373`；v1.4.1 同构 `#L270-L276`）。

`module.prop` 不承载 scope 列表（见 §1.2）。

### 3.3 「纯 legacy 加一个 `assets/xposed_scope` 会不会被当成新格式而加载失败？」

**不会误判，也不会加载失败——但该文件被完全静默忽略，推荐作用域不生效。**

- 现代/legacy 检测器只认 `java_init.list` / `xposed_init`（§3.1），一个多出的 `assets/xposed_scope` 不改变任何判定分支；
- 作用域读取器也不读这个 assets 文件（§1.1），所以它既不进 `recommendedList`，也不触发任何报错；
- 风险是**隐性**的：打包流程以为「内置了推荐作用域」，但 Manager 里看不到任何推荐项，且无错误提示。

> 反向同理：legacy 模块额外带 `META-INF/xposed/scope.list`，只要没有 `java_init.list`，Manager 仍按 legacy 走 Manifest `xposedscope`，该 `scope.list` 被忽略。

### 3.4 在线仓库回退（OnlineModule.scope）

`ModuleUtil` 在本地无作用域时回退在线仓库模块的 scope。该在线 JSON 由 Xposed-Modules-Repo 私有后端（Cloudflare Pages）构建，公开的 `modules` 仓库只做镜像搬运与标签改写，**公开代码中看不到 scope 字段的抽取规则**。此项标注：**未证实**（不影响本地 Manifest / scope.list 的主结论）。

---

## 4. Xposed-Modules-Repo 上架流程（条款复核）

来源：`Xposed-Modules-Repo/submission` README + 提交机器人/索引脚本 `Xposed-Modules-Repo/modules/src/index.ts`。

### 4.1 提交动作

| 条款 | 核实结论 | 出处 |
|---|---|---|
| 提交流程 | 开一个 issue，标题 `[submission] packagename`，`packagename` 为模块 application ID；机器人自动建仓并邀请作者为 maintainer | submission README「How to」https://github.com/Xposed-Modules-Repo/submission/blob/HEAD/README.md |
| 应用 ID 要求 | 反向域名需使用自有域名；需在根域加 TXT 记录 `lsposed-modules-repo-verification=your_github_username`；无域名可用 `io.github.{username}` 前缀（需把 GitHub 账号/组织成员关系设为公开） | submission README「Application ID requirement」 |
| 转移已有仓 | issue 标题 `[transfer] packagename`，并把原仓所有权转给该组织 | submission README「Transfer」 |

### 4.2 仓库内容要求

| 条款 | 核实结论 | 出处 |
|---|---|---|
| `SUMMARY` | 必须。模块一句话摘要，展示在仓库首页/列表页；**无扩展名纯文本**（实测样例即一行英文短句） | submission README「Repository content」；样例：https://github.com/Xposed-Modules-Repo/io.github.lsposed.disableflagsecure/blob/HEAD/SUMMARY |
| `README.md` | 必须。模块完整说明（Markdown） | submission README「Repository content」；样例同上 README.md |
| 源码 | **不要**提交源码，仓库只放分发材料 | submission README「Repository content」："Please do not upload your source code here" |
| 仓库不完整 | 缺 SUMMARY / README / release 等则不会在 Manager 列表展示 | submission README「Important notes 1」："If your repository is incomplete, it won't be shown" |
| 生效时效 | 仓库更新自动触发构建，**3 个工作日**内展示 | submission README「Important notes 2」 |

### 4.3 Release 与标签规则

| 条款 | 核实结论 | 出处 |
|---|---|---|
| 至少一个 release | 必须有 release；release 必须携带有效 APK 资产，否则标签校验把 release 置为 draft / 失败 | `modules/src/index.ts#L62-L70`（release/APK 缺失 `setFailed`）；README「Important notes 3」 |
| Release Title | = versionName | submission README「Repository structure」 |
| Release Content | = changelog | 同上 |
| Release Tag | 规则 `[versionCode]-[versionName]`；机器人据 APK manifest 自动改写标签。versionName 中的空格会被替换为下划线 | `modules/src/index.ts#L301`：`` `${androidManifest.versionCode}-${androidManifest.versionName.replace(" ", "_")}` ``；README「Release Tag」 |
| 仅换 APK 不改标签 | 若只编辑 release 替换 APK、不动标签，GitHub webhook 无法感知，标签不会更新；最佳实践是每次带有效 APK 提交 release | submission README「Important notes 3」 |
| Home Page | 支持链接 | submission README「Home Page」 |

> NoHome 当前 `versionCode=5` / `versionName=1.0.4`（`version.properties`），对应首发 tag 应为 **`5-1.0.4`**；版本号升级后标签随之变为 `新versionCode-新versionName`。

### 4.4 仓库 Description

- **Description 只能在 GitHub 网页上修改，无法通过 API/机器人更新**（README 明示："YOU CANNOT UPDATE REPOSITORY THROUGH API DUE TO LIMITATION, PLEASE INSTRUCT YOUR MASTER UPDATE IT IN BROWSER"）。
- 建仓时 Description 即模块名（示例 `Example Xposed Module`）；后续维护者需手动在浏览器编辑。
- 出处：submission README「Repository structure → Description」。

---

## 5. 空作用域 / 未勾选时的行为

### 5.1 不存在「空作用域 = 作用全部应用」

daemon 的作用域缓存完全由数据库 `scope` 表（模块 ↔ 应用的成对记录）构建：
- `cacheScopes()` 遍历 `scope JOIN modules WHERE enabled=1`，按进程把模块挂进 `cachedScope`；
- `getModulesForProcess(processName, uid)` 对未缓存进程返回 **空列表**（`getOrDefault(..., emptyList())`）；
- `shouldSkipProcess(scope)`：未在 `cachedScope` 中且非 Manager 进程即跳过。

出处（v1.9.2）：
- 缓存构建：https://github.com/LSPosed/LSPosed/blob/v1.9.2/daemon/src/main/java/org/lsposed/lspd/service/ConfigManager.java#L634-L736
- 进程取模块 / 跳过判定：https://github.com/LSPosed/LSPosed/blob/v1.9.2/daemon/src/main/java/org/lsposed/lspd/service/ConfigManager.java#L738-L750

**结论：**
- 模块未勾选任何目标应用 → 该模块不向其它应用进程注入；代码里**没有**「清单为空则注入全部应用」的回退分支。
- 模块对**自身进程**仍会加载（self-inject，`cacheScopes()` 中模块包名与应用包名相等时的自挂逻辑，`ConfigManager.java#L700-L708`）。
- 模块总开关未启用、或作用域未保存时，目标进程里不会进入该模块的 `handleLoadPackage`。

### 5.2 与 NoHome 语义的对应

NoHome 代码不在运行时按包名白名单拦截，而是「被加载进某进程后，自检该进程是否为桌面，不是则 no-op」。但**是否进入该进程仍由 LSPosed 作用域决定**：未勾选目标 = 模块根本不进入普通 App 进程。推荐作用域（桌面包名）只是减少用户勾选成本，不是加载前提。

---

## 6. NoHome 落地检查清单（可执行）

### 6.1 现状核对（基于 `NoHome-1.0.4/`）

- 包名：`io.github.elegantgeek.nohome`；入口：`assets/xposed_init = io.github.elegantgeek.nohome.NoHome`；legacy `xposedminversion=82`。
- Manifest **当前没有** `xposedscope` meta-data；`assets/` 下**只有** `xposed_init`，并无 `xposed_scope`。
- 但 `README.md`（L19/L67/L69/L106）与 `verify.sh`（L21/L59/L64-L76/L82-L83）整套假设「推荐作用域走 `assets/xposed_scope`」。**按 §1/§3 核实，该文件渠道不被 LSPosed 读取，现状下推荐作用域不会出现。** 这是需要修正的核心问题。

### 6.2 修正方案（二选一）

**方案 A — 保持 legacy，改用 Manifest meta-data（改动最小）**

1. Manifest 增加：
   ```xml
   <meta-data android:name="xposedscope" android:resource="@array/xposed_scope" />
   ```
   （或分号串写法，见 §1.1 写法 B。）
2. 新建 `res/values/arrays.xml`，把已核实的 62 个桌面包名（`staging/xposed_scope.txt`）逐条填入 `<string-array name="xposed_scope">`；**不含模块自身包名**。
3. 移除 `verify.sh` 中对 `assets/xposed_scope` 的断言（L59/L65-L76），改为校验 Manifest 是否含 `xposedscope` 及数组内容合法（LF、无空行/注释/重复、无自身、包名合法）。
4. 更正 `README.md`：删除「APK 内置 `assets/xposed_scope`」表述，改为「Manifest `xposedscope` 声明推荐桌面清单」。

**方案 B — 迁移 Modern（libxposed，改动较大，面向新模块推荐路径）**

1. 入口改用 `io.github.libxposed.api.XposedModule` 实现；
2. 提供 `META-INF/xposed/java_init.list`、`META-INF/xposed/module.prop`（`minApiVersion`/`targetApiVersion`/`staticScope`/`autoHotReload`）、`META-INF/xposed/scope.list`（每行一个桌面包名）；
3. 移除 `xposedminversion` 等 legacy meta-data；按 libxposed/example 模板与 R8 规则保留入口类。

### 6.3 上架仓库材料清单（两方案通用）

- [ ] 在 `Xposed-Modules-Repo` 开 issue：标题 `[submission] io.github.elegantgeek.nohome`；确认 `io.github.elegantgeek` 前缀可用（GitHub 用户名 `elegantgeek` 账号公开）。
- [ ] 仓库根目录放 `SUMMARY`（无扩展名，一句中文/英文短摘要，对应 Manager 列表简介）。
- [ ] 仓库根目录放 `README.md`（完整说明：特性、兼容、用法、作用域说明、重启提示）。
- [ ] 不提交模块源码、`stubs/`、测试与 keystore 进仓库。
- [ ] 打至少一个 release，**附带签名 APK**；Release Title = versionName，Content = changelog；标签由机器人按 APK 自动改为 `5-1.0.4`（版本升级后同步变化）。
- [ ] 在 GitHub 网页上设置仓库 Description（模块名）；API 无法改。
- [ ] 确认 `versionCode`/`versionName` 与 APK manifest、release 标签一致。
- [ ] 提交后观察 CI，3 个工作日内确认 Manager 仓库列表出现。

---

## 7. 未证实 / 待进一步核实项

1. **在线仓库 scope 抽取规则**：`OnlineModule.scope` 在私有 Cloudflare 后端如何从发布 APK 解析（公开 `modules` 仓库不可见），未证实。本地 Manifest `xposedscope` 与 modern `scope.list` 的读取结论不受影响。
2. **`staticScope=true` 的 daemon 注入语义**：`module.prop` 的 `staticScope` 在 Manager 侧被读取（`ModuleUtil.java#L302`），但在 v1.9.2 daemon 源码中未见消费；2.x daemon 侧是否据此放宽作用域/免勾选，未在本次公开源码中证实，需另核 archive/master daemon 与 libxposed/service 规范。
3. **LSPosed 官方图文文档**：本次以源码为权威出处；未检索到单独的「模块作者指南」网页对 legacy `xposedscope` meta-data 作逐条文字说明，开发者现代格式参考以 libxposed/example 与 libxposed/api README 为准。

---

## 附录：核心证据索引

| 主题 | 文件 | 关键行 | 链接 |
|---|---|---|---|
| Modern 判定入口 | `app/.../util/ModuleUtil.java` | L100-L123 | https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L100-L123 |
| Modern scope.list 读取 | 同上 | L304-L311 | https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L304-L311 |
| Legacy xposedscope 读取 | 同上 | L354-L387 | https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/util/ModuleUtil.java#L354-L387 |
| 推荐/勾选分离 + 预填 | `app/.../adapters/ScopeAdapter.java` | L103-L104, L510-L560 | https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L510-L560 |
| 使用推荐写入 | 同上 | L228-L241, L343-L347 | https://github.com/LSPosed/LSPosed/blob/v1.9.2/app/src/main/java/org/lsposed/manager/adapters/ScopeAdapter.java#L228-L241 |
| 入口清单解析（legacy/modern） | `daemon/.../ConfigFileManager.java` | L363-L396 | https://github.com/LSPosed/LSPosed/blob/v1.9.2/daemon/src/main/java/org/lsposed/lspd/service/ConfigFileManager.java#L363-L396 |
| 空作用域不注入全部 | `daemon/.../ConfigManager.java` | L634-L750 | https://github.com/LSPosed/LSPosed/blob/v1.9.2/daemon/src/main/java/org/lsposed/lspd/service/ConfigManager.java#L634-L750 |
| 现代模块模板 | libxposed/example `META-INF/xposed/` | — | https://github.com/libxposed/example/tree/HEAD/app/src/main/resources/META-INF/xposed |
| 提交规范 | Xposed-Modules-Repo/submission `README.md` | — | https://github.com/Xposed-Modules-Repo/submission/blob/HEAD/README.md |
| 标签/APK 校验 | Xposed-Modules-Repo/modules `src/index.ts` | L62-L70, L229-L262, L301 | https://github.com/Xposed-Modules-Repo/modules/blob/master/src/index.ts |
