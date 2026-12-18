# NoHome 发布规则（Release Runbook）

每次发新版照这份清单走一遍即可。顺序固定：**改版本 → 改文档 → 构建 → 打包 → 三处发布 → 回读校验**。

## 0. 一句话速查

| 项目 | 值 |
|---|---|
| 模块包名（Application ID） | `io.github.elegantgeek.nohome` |
| 入口类 | `io.github.elegantgeek.nohome.NoHome`（`assets/xposed_init`） |
| GitHub 源码仓库 | `https://github.com/ElegantGeek/NoHome`（分支 `main`） |
| GitHub Release tag | `v<versionName>`，如 `v1.0.5` |
| LSPosed 模块仓库 | `Xposed-Modules-Repo/io.github.elegantgeek.nohome` |
| LSPosed Release tag | `<versionCode>-<versionName>`，如 `6-1.0.5`（机器人也会自动改成这个格式） |
| 私有云（WebDAV） | `https://webdav.123pan.cn/webdav/versions/<versionName>/` |
| 私有云索引 | `https://webdav.123pan.cn/webdav/README.md`（根目录，永远只写最新版） |
| 签名 | `keystore/nohome.jks` + `keystore.properties`（**只在本地，永不入库/入源码包**） |

凭据（`GITHUB_TOKEN`、WebDAV 账号口令）只放本机环境变量或配置里，**不要写进任何仓库文件、提交信息、issue 或源码包**。

## 1. 版本号

改 `version.properties`：

```properties
versionCode=7        # 每次 +1，只增不减
versionName=1.0.6    # 语义化三段，与 tag、文件名、README 保持一致
```

versionCode 从 1 起算：1=1.0.0，3=1.0.2，4=1.0.3，5=1.0.4，6=1.0.5。

## 2. 改文档（和代码同一个提交）

- `CHANGELOG.md`：顶部新增 `## [x.y.z] - YYYY-MM-DD`，写清「修复 / 新增 / 变更 / 体积 / 校验」；后面三处发布说明都从这一段截取。
- `README.md`：版本徽章、下载文件名 `nohome-<versionName>.apk`、体积表、最新版说明、`docs/RELEASE.md` 不用动。
- `docs/launcher-scope.md`：只有增删推荐作用域包名时才改。
- 版本号变化后全文搜一遍旧版本号，确认没有残留。

## 3. 构建与校验

```bash
export JAVA_HOME=/home/user/jdk-17.0.13+11
export ANDROID_HOME=/home/user/Android/Sdk
export BUILD_TOOLS=$ANDROID_HOME/build-tools/34.0.0
./build.sh          # javac → R8 → aapt2 compile/link → zip → zipalign → apksigner(v1) → verify.sh
```

`build.sh` 结尾自动跑 `verify.sh`，必须全绿。手动复查：

```bash
./verify.sh dist/nohome-<versionName>.apk
sha256sum dist/nohome-<versionName>.apk
```

**必须过的门禁**（缺一个都不许发）：

1. 签名只有 v1（v2/v3/v4 关闭），targetSdk 29，minSdk 26，非 debuggable、无权限，7 个条目。
2. `assets/xposed_init` 指向入口类；dex 只有 2 个类。
3. 入口类有 **public 无参构造 `<init>`**（1.0.1 就是被 R8 裁掉它，模块直接 `InstantiationException`）。
4. `xposedscope` 是 **`android:resource="@array/xposed_scope"`**（写 `android:value` 会被 PackageParser 丢弃，LSPosed 读不到，1.0.3 踩过）。
5. 推荐作用域条目合法、无重复、不含自身；只收第三方桌面（当前 53 条，`verify.sh` 下限 ≥50）。
6. 连续构建两次 SHA-256 相同（确定性构建：`TZ=UTC`、固定 `SOURCE_DATE_EPOCH`、`zip -X`）。

## 4. 打包（`dist/` 四件套）

```bash
cp CHANGELOG.md dist/CHANGELOG-<versionName>.md
tar czf dist/nohome-src-<versionName>.tar.gz \
  --exclude=./dist --exclude=./build --exclude=./.git \
  --exclude=./keystore --exclude=./keystore.properties --exclude='*.apk' .
cd dist && sha256sum nohome-<versionName>.apk nohome-src-<versionName>.tar.gz CHANGELOG-<versionName>.md > SHA256SUMS
```

打包后自查源码包**不含** `keystore/`、`keystore.properties`、`.git/`、`dist/`、`build/`、`*.apk`，也不含口令字符串：

```bash
tar tzf dist/nohome-src-<versionName>.tar.gz | grep -E 'keystore|\.git/|dist/|build/' && echo 有泄露，停
```

## 5. 发布三处

### 5.1 GitHub 源码仓库 + Release

```bash
git add -A && git commit -m "NoHome <versionName>：<一句话>"
git push origin HEAD
git tag v<versionName> && git push origin v<versionName>
awk '/^## \[<versionName>\]/{f=1} /^## \[/{if(f&&$0!~/<versionName>/)exit} f' CHANGELOG.md > /tmp/rel.md
gh release create v<versionName> -R ElegantGeek/NoHome --title "<versionName>" --notes-file /tmp/rel.md \
  dist/nohome-<versionName>.apk dist/nohome-src-<versionName>.tar.gz dist/CHANGELOG-<versionName>.md dist/SHA256SUMS
```

### 5.2 LSPosed 模块仓库（`Xposed-Modules-Repo/io.github.elegantgeek.nohome`）

投稿已通过（issue #3230），之后每个版本只做两件事：

1. 同步 `README.md`：版本号、文件名、体积、SHA-256、推荐作用域数量；`SUMMARY` 只有在模块定位/推荐范围变化时才改。
2. 发 release，**tag 必须 `<versionCode>-<versionName>`，必须带 APK 资产**：

```bash
gh release create <versionCode>-<versionName> -R Xposed-Modules-Repo/io.github.elegantgeek.nohome \
  --title "<versionName>" --notes-file /tmp/rel.md dist/nohome-<versionName>.apk
```

注意：

- 机器人靠 release + APK 自动改 tag、触发官网重索引；只改 APK 不新建 release 它感知不到。
- 官网 `modules.lsposed.org` 更新有延迟（官方口径 3 个工作日内），页面 404 不代表失败。
- 仓库 Description 我们只有 maintain 权限、API 改不了，**不是上架必需项**（有同组织 `description=null` 的模块照常收录），不用管。
- 不要往这个仓库传源码，只放 `README.md`、`SUMMARY` 和 release。

### 5.3 私有云（WebDAV）

```bash
B=https://webdav.123pan.cn/webdav
A="$WEBDAV_USER:$WEBDAV_PASS"        # 口令只在本机环境变量里
curl -u "$A" -X MKCOL "$B/versions/<versionName>/"
for f in nohome-<versionName>.apk nohome-src-<versionName>.tar.gz CHANGELOG-<versionName>.md SHA256SUMS; do
  curl -u "$A" -T "dist/$f" "$B/versions/<versionName>/$f"
done
# 回读校验
mkdir -p /tmp/wdcheck && cd /tmp/wdcheck
for f in nohome-<versionName>.apk nohome-src-<versionName>.tar.gz CHANGELOG-<versionName>.md SHA256SUMS; do
  curl -sL -u "$A" -o "$f" "$B/versions/<versionName>/$f"
done && sha256sum -c SHA256SUMS
```

再更新根目录 `README.md` 索引：最新版本、版本列表加一行（旧版本条目保留）、本版说明整段换成新版、文件列表换成新版本目录。旧版本目录不删不改。

## 6. 交付与收尾

- 把新的 `nohome-<versionName>.apk` 直接发给用户（`present_files`）。
- 三处发布全部回读确认：GitHub release 资产齐全、LSPosed release 资产只有 APK 且 tag 正确、WebDAV `sha256sum -c` 全 OK。
- 复述时给：版本号、大小、SHA-256、三处链接/路径、装完怎么验证（logcat 看 `NoHome: loaded in <包名>` 与 `launcher detected: ...`）。

## 7. 历史坑（别再踩）

| 版本 | 坑 | 现状 |
|---|---|---|
| 1.0.1 | 换 R8 后只 keep 了 `handleLoadPackage`，默认构造被裁 → 模块加载失败 | `r8-rules.pro` 加 `public <init>();`，`verify.sh` 有门禁 |
| 1.0.3 | `xposedscope` 写成 `android:value="@array/..."`，LSPosed 读不到，推荐作用域静默失效 | 必须 `android:resource`，`verify.sh` 已校验 id 且有反向断言 |
| 1.0.3 | 推荐列表混入 31 个系统/ROM 自带桌面 | 1.0.5 起只收第三方桌面（53 条） |
| 1.0.x | `patch.sh` 裸下载 LSPatch JAR | 已加固定 SHA-256 校验 |
| 1.0.x | `verify.sh` 口令扫描在缺密钥文件时假绿 | 已改为显式提示；发布前在含密钥的副本里复跑 |

## 8. 推荐作用域维护

- 清单本体：`res/values/arrays.xml` 的 `xposed_scope` 数组；来源核实记录：`docs/launcher-scope.md`。
- 只收第三方桌面；系统自带 / ROM 内置不收（第一二三类仅作归档）。
- 加新包名先在 `docs/launcher-scope.md` 补来源，再进数组；`verify.sh` 会校验格式、重复、自身包名。
- `assets/xposed_scope` 对 legacy 模块无效，别再往 assets 里放。