# NoHome 推荐作用域清单 — 包名核实来源表

- 模块包名：`io.github.elegantgeek.nohome`（自身不进入清单）
- 清单文件：`res/values/arrays.xml` 的 `xposed_scope` 字符串数组（APK 内通过 Manifest meta-data `xposedscope` 的 `android:resource` 引用；LSPosed 从 `resources.arsc` 读取）。每个条目是合法 Java 包名，无重复。
- 收录范围：仅 HOME / 桌面类 launcher；不含普通 App、系统设置、皮肤包、图标包、小组件包。
- 核实口径：Google Play 安装页、F-Droid / IzzyOnDroid、APKMirror、AOSP / ROM 源码、XDA、LSPosed 模块仓库；查不到明确证据的候选包名见文末「剔除清单」。
- 统计：核实过 84 个（AOSP/类原生 5 · 国产 ROM 19 · 海外厂商 7 · 第三方桌面 53）。
- **当前推荐作用域只收「四、第三方桌面」的 53 个**；第一、二、三类共 31 个系统自带 / ROM 内置桌面已从 `res/values/arrays.xml` 移除（保留在下文仅作来源归档；按需求：模块只针对用户自己安装的第三方桌面）。

## 一、AOSP / 类原生 ROM

| 包名 | 桌面名称 | 厂商 / 归属 | 核实来源链接 |
|---|---|---|---|
| com.android.launcher2 | AOSP Launcher2（旧版 AOSP 桌面） | Google AOSP | https://android.googlesource.com/platform/packages/apps/Launcher2/+/master/AndroidManifest.xml |
| com.android.launcher3 | AOSP Launcher3（GrapheneOS、Nokia/HMD Quickstep 等均复用此包名） | Google AOSP | https://android.googlesource.com/platform/packages/apps/Launcher3/+/refs/heads/master/Android.bp |
| com.google.android.apps.nexuslauncher | Pixel Launcher | Google LLC | https://play.google.com/store/apps/details?id=com.google.android.apps.nexuslauncher |
| org.lineageos.trebuchet | Trebuchet（LineageOS 桌面） | LineageOS | https://www.apkmirror.com/?s=org.lineageos.trebuchet |
| com.google.android.launcher | Google Now Launcher | Google LLC | https://www.apkmirror.com/?s=com.google.android.launcher |

## 二、国产 ROM

| 包名 | 桌面名称 | 厂商 / 归属 | 核实来源链接 |
|---|---|---|---|
| com.miui.home | MIUI / HyperOS 系统桌面（小米 / 红米 / POCO） | Xiaomi Inc. | https://play.google.com/store/apps/details?id=com.miui.home |
| com.huawei.android.launcher | EMUI / HarmonyOS Home | HUAWEI | https://www.apkmirror.com/?s=com.huawei.android.launcher |
| com.hihonor.android.launcher | MagicOS 荣耀桌面 | HONOR | https://modules.lsposed.org/module/io.github.rdcjed.honorduox/ |
| com.oppo.launcher | ColorOS System Launcher | OPPO | https://www.apkmirror.com/?s=com.oppo.launcher |
| com.android.launcher | OnePlus System Launcher / realme UI 桌面（OxygenOS 12+、ColorOS 系 realme 复用） | OnePlus Ltd. | https://www.apkmirror.com/?s=com.android.launcher |
| net.oneplus.launcher | OnePlus Launcher（legacy OxygenOS 7–11） | OnePlus Ltd. | https://www.apkmirror.com/?s=net.oneplus.launcher |
| com.bbk.launcher2 | vivo / iQOO System launcher（OriginOS、FuntouchOS） | vivo | https://www.apkmirror.com/?s=com.bbk.launcher2 |
| com.meizu.flyme.launcher | Flyme 系统桌面 | 魅族 | https://www.apkmirror.com/?s=com.meizu.flyme.launcher |
| com.zte.mifavor.launcher | 中兴 / 努比亚 / 红魔 MyOS · RedMagic 桌面 | ZTE / nubia | https://bbs.nga.cn/read.php?page=e&tid=35692065 |
| com.transsion.hilauncher | Tecno HiOS Launcher | Transsion Holdings | https://play.google.com/store/apps/details?id=com.transsion.hilauncher |
| com.transsion.itel.launcher | itel OS Launcher | Transsion Holdings | https://www.apkmirror.com/?s=com.transsion.itel.launcher |
| com.lenovo.xlauncher | Lenovo Launcher（legacy 联想桌面） | Lenovo Inc. | https://www.apkmirror.com/?s=com.lenovo.xlauncher |
| com.tblenovo.launcher | Lenovo Smart Launcher（联想平板 / 手机） | Lenovo Inc. | https://www.apkmirror.com/?s=com.tblenovo.launcher |
| com.zui.launcher | 联想 ZUI 桌面（含 ZUK、moto Z3 国行） | Lenovo / ZUK | https://club.lenovo.com.cn/archiver/tid-7914210.html |
| com.tcl.android.launcher | TCL / Alcatel Smart Launcher | TCL Communication | https://www.apkmirror.com/?s=com.tcl.android.launcher |
| com.tct.simplelauncher | Simple Launcher（简易模式 / 大图标桌面） | TCL Communication | https://play.google.com/store/apps/details?id=com.tct.simplelauncher |
| com.mi.android.globallauncher | POCO Launcher 2.0（独立于 MIUI 桌面） | Xiaomi Inc. | https://www.apkmirror.com/?s=com.mi.android.globallauncher |
| com.gionee.launcher | Gionee Amigo OS 桌面（legacy） | Gionee | https://forum.turkdevs.com/konu/jb-build-prop-kodlari-ne-nedir.5/ |
| com.smartisanos.home | 锤子桌面（Smartisan OS 九宫格 / 十六宫格） | Smartisan Technology | https://m.cr173.com/x/200189 |

## 三、海外厂商

| 包名 | 桌面名称 | 厂商 / 归属 | 核实来源链接 |
|---|---|---|---|
| com.sec.android.app.launcher | One UI Home（含旧 TouchWiz Home） | Samsung Electronics | https://www.apkmirror.com/?s=com.sec.android.app.launcher |
| com.sonymobile.launcher | Xperia Home | Sony Mobile Communications | https://www.apkmirror.com/?s=com.sonymobile.launcher |
| com.lge.launcher3 | LG Home | LG Electronics | https://www.apkmirror.com/?s=com.lge.launcher3 |
| com.asus.launcher | ZenUI Launcher | ASUSTek Computer Inc. | https://www.apkmirror.com/?s=com.asus.launcher |
| com.nothing.launcher | Nothing Launcher | NOTHING TECHNOLOGY LIMITED | https://www.apkmirror.com/?s=com.nothing.launcher |
| com.motorola.launcher3 | Moto App Launcher | Motorola Mobility LLC. | https://www.apkmirror.com/?s=com.motorola.launcher3 |
| com.nokia.z | Nokia Z Launcher（legacy 手写检索桌面） | Nokia Apps Distribution LLC | https://www.apkmirror.com/?s=com.nokia.z |

## 四、第三方桌面

| 包名 | 桌面名称 | 厂商 / 归属 | 核实来源链接 |
|---|---|---|---|
| com.teslacoilsw.launcher | Nova Launcher | TeslaCoil Software | https://play.google.com/store/apps/details?id=com.teslacoilsw.launcher |
| bitpit.launcher | Niagara Launcher | Bitpit | https://play.google.com/store/apps/details?id=bitpit.launcher |
| app.lawnchair | Lawnchair（release 正式版） | LawnchairLauncher | https://apt.izzysoft.de/fdroid/index/apk/app.lawnchair |
| app.lawnchair.debug | Lawnchair（Debug 开发变体） | LawnchairLauncher | https://www.apkmirror.com/?s=app.lawnchair.debug |
| app.lawnchair.nightly | Lawnchair（Nightly 夜间构建） | LawnchairLauncher | https://www.apkmirror.com/?s=app.lawnchair.nightly |
| ch.deletescape.lawnchair | Lawnchair legacy（旧版 1.x） | deletescape | https://www.apkmirror.com/?s=ch.deletescape.lawnchair |
| ch.deletescape.lawnchair.plah | Lawnchair Legacy 2（旧版 2.x） | deletescape | https://www.apkmirror.com/?s=ch.deletescape.lawnchair.plah |
| ginlemon.flowerfree | Smart Launcher 6（免费版） | ginlemon | https://play.google.com/store/apps/details?id=ginlemon.flowerfree |
| ginlemon.flowerpro | Smart Launcher Pro 3（付费版） | ginlemon | https://play.google.com/store/apps/details?id=ginlemon.flowerpro |
| de.mm20.launcher2.release | Kvaesitso | MM2-0 | https://f-droid.org/en/packages/de.mm20.launcher2.release/ |
| com.saggitt.omega | Neo Launcher | NeoApplications | https://apt.izzysoft.de/fdroid/index/apk/com.saggitt.omega |
| com.ss.launcher2 | Total Launcher | SS Launcher | https://play.google.com/store/apps/details?id=com.ss.launcher2 |
| com.anddoes.launcher | Apex Launcher | Android Does Team | https://play.google.com/store/apps/details?id=com.anddoes.launcher |
| org.adw.launcher | ADW Launcher 1 / 2 | AnderWeb | https://f-droid.org/en/packages/org.adw.launcher/ |
| is.shortcut | Evie Launcher | Evie Labs Inc. | https://www.apkmirror.com/?s=is.shortcut |
| app.olauncher | Olauncher（极简 AF Launcher） | tanujr | https://f-droid.org/en/packages/app.olauncher/ |
| com.jkuester.unlauncher | Unlauncher | jkuester | https://f-droid.org/en/packages/com.jkuester.unlauncher/ |
| fr.neamar.kiss | KISS Launcher | Neamar | https://f-droid.org/en/packages/fr.neamar.kiss/ |
| ru.execbit.aiolauncher | AIO Launcher | AIO Mobile Soft | https://play.google.com/store/apps/details?id=ru.execbit.aiolauncher |
| shubh.ruthless | Ruthless Launcher（基于 Shade） | Shubbyy / shubhchan | https://aapks.com/apk/ruthless-launcher/ |
| com.microsoft.launcher | Microsoft Launcher | Microsoft | https://play.google.com/store/apps/details?id=com.microsoft.launcher |
| com.bllocosn | Ratio Launcher | Blloc | https://play.google.com/store/apps/details?id=com.bllocosn |
| com.beforesoft.launcher | Before Launcher | BeforeSoft | https://play.google.com/store/apps/details?id=com.beforesoft.launcher |
| com.stario.launcher | Stario Launcher | Stario | https://play.google.com/store/apps/details?id=com.stario.launcher |
| posidon.launcher | Posidon Launcher | posidon | https://f-droid.org/en/packages/posidon.launcher/ |
| projekt.launcher | Hyperion Launcher | prjkt.io | https://www.apkmirror.com/?s=projekt.launcher |
| com.actionlauncher.playstore | Action Launcher | Action Launcher | https://play.google.com/store/apps/details?id=com.actionlauncher.playstore |
| com.pearlauncher.pearlauncher | Pear Launcher | Yajat Kumar | https://play.google.com/store/apps/details?id=com.pearlauncher.pearlauncher |
| com.yandex.launcher | Yandex Launcher | Intertech Services AG / Yandex | https://www.apkmirror.com/?s=com.yandex.launcher |
| amirz.shade | Shade Launcher | Amir Zaidi | https://apt.izzysoft.de/fdroid/index/apk/amirz.shade |
| amirz.rootless.nexuslauncher | Rootless Launcher（Rootless Pixel Launcher） | Amir Zaidi | https://www.apkmirror.com/?s=amirz.rootless.nexuslauncher |
| com.benny.openlauncher | OpenLauncher（Benny 版） | OpenLauncherTeam | https://f-droid.org/en/packages/com.benny.openlauncher/ |
| io.github.bonfiglioalessio.openlauncher | OpenLauncher（新版，Niagara 风） | bonfiglioalessio | https://play.google.com/store/apps/details?id=io.github.bonfiglioalessio.openlauncher |
| com.buzzpia.aqua.launcher | Buzz Launcher | Homepack Buzz Team | https://play.google.com/store/apps/details?id=com.buzzpia.aqua.launcher |
| com.powerpoint45.launcher | Lucid Launcher | powerpoint45 | https://play.google.com/store/apps/details?id=com.powerpoint45.launcher |
| com.powerpoint45.launcherpro | Lucid Launcher Pro | powerpoint45 | https://play.google.com/store/apps/details?id=com.powerpoint45.launcherpro |
| com.gau.go.launcherex | GO Launcher EX / Z | go live llc / GOMO | https://www.apkmirror.com/?s=com.gau.go.launcherex |
| com.gau.go.launcherex.s | GO Launcher S | go live llc | https://www.apkmirror.com/?s=com.gau.go.launcherex.s |
| com.tsf.shell | TSF Launcher 3D Shell | Launcher 3D Pro / TSF UI | https://play.google.com/store/apps/details?id=com.tsf.shell |
| home.solo.launcher.free | Solo Launcher | newborntown | https://www.malavida.com/en/soft/solo-launcher/android/ |
| com.zeroteam.zerolauncher | Zero Launcher | Zero Team | https://zero-launcher.freedown.io/android |
| com.apusapps.launcher | APUS Launcher（APUS System） | APUS Group | https://www.apkmirror.com/?s=com.apusapps.launcher |
| com.kk.launcher | KK Launcher（Lollipop / KitKat 风） | KK App Team | https://appchive.net/apk/com.kk.launcher/kk-launcher/140 |
| com.mobint.hololauncher | Holo Launcher | Mobint Software | https://www.apkmirror.com/?s=com.mobint.hololauncher |
| com.dlto.atom.launcher | Atom Launcher | DLTO | https://appchive.net/apk/com.dlto.atom.launcher/atom-launcher/87 |
| com.hola.launcher | Hola Launcher | Holaverse | https://www.apkmirror.com/?s=com.hola.launcher |
| com.gtp.nextlauncher | Next Launcher 3D | GOMO Limited | https://www.apkmirror.com/?s=com.gtp.nextlauncher |
| com.ksmobile.launcher | CM Launcher 3D | Cheetah Mobile Inc. | https://www.apkmirror.com/?s=com.ksmobile.launcher |
| com.tul.aviate | Yahoo Aviate Launcher | Yahoo (ThumbsUp Labs) | https://www.apkmirror.com/?s=com.tul.aviate |
| com.yahoo.launcher | Yahoo Launcher（2025–2026 新版） | Yahoo | https://www.apkmirror.com/?s=com.yahoo.launcher |
| org.zeam | Zeam Launcher（轻量极简） | Strigate | https://www.apkmirror.com/?s=org.zeam |
| com.jiubang.go.mini.launcher | Mini Launcher（GO 系轻量桌面） | Home Plus / jiubang | https://www.apkmirror.com/?s=com.jiubang.go.mini.launcher |
| com.avatarrom.bazooka | Bazooka Launcher（Trebuchet fork，legacy） | Avatar ROM | https://4pda.to/forum/index.php?showtopic=540394 |

## 五、剔除清单（查不到明确证据 / 不符合验收规则 / 非 HOME 本体）

| 候选包名 | 状态 / 剔除原因 |
|---|---|
| com.transsion.XOSLauncher | Infinix XOS 桌面；包名段含大写字母（XOSLauncher），不符合验收正则 `^[a-z][a-z0-9_]*(\.[a-z0-9_]+)+$`，未纳入 txt。 |
| Flick Launcher | 未检索到可核实的官方包名，宁可不写。 |
| com.nubia.launcher | 仅见第三方克隆 APK / 旧权限串，非努比亚官方 MyOS 桌面；官方桌面为 `com.zte.mifavor.launcher`。 |
| com.realme.launcher | 未发现独立包名；realme UI 桌面复用 `com.android.launcher` / `com.oppo.launcher`。 |
| com.iqoo.launcher / com.iqoo.launcher2 | 未发现独立包名；iQOO 桌面复用 `com.bbk.launcher2`。 |
| com.saggitt.omega.dev | Neo Launcher dev 变体，仅第三方论坛（4PDA）列名，官方仓库 / F-Droid 未核实，未纳入。 |
| com.sonyericsson.home / com.sonymobile.home | 旧版 Xperia Home 历史包名；现代 Xperia Home 为 `com.sonymobile.launcher`，未纳入。 |
| com.honor.launcher | 2016 旧版 EMUI 荣耀包名；现代 MagicOS 为 `com.hihonor.android.launcher`。 |
| com.lenovo.launcherhdmarket | 平板 HD 变体，第三方署名，非主流桌面。 |
| com.zui.desktoplauncher | 桌面装载容器（SDK / loader），非 HOME 本体。 |
| com.evanheller.unlauncher | 旧误传包名；实际为 `com.jkuester.unlauncher`。 |
| com.neamar.kiss | 旧误传包名；实际为 `fr.neamar.kiss`。 |
| com.bitspin.titan | 旧误传包名；实际为 `bitpit.launcher`。 |
| com.giniteam.gos / com.giniteam.gospro | 旧版 Smart Launcher 误传包名；实际为 `ginlemon.flowerfree` / `ginlemon.flowerpro`。 |
| com.ruthless.nexuslauncher | 2018 旧版 Pixel 2 移植包（XDA 存档）；现代 Ruthless 为 `shubh.ruthless`。 |
| ch.deletescape.lawnchair.ci | 已停止维护的 CI alpha 变体，未纳入。 |
| com.ksmobile.pro.launcher | CM Launcher Pro 授权钥匙应用，非 HOME 本体，未纳入。 |
| com.pearlauncher.pearlauncherpro | Pear Launcher Pro 授权钥匙应用，非 HOME 本体，未纳入。 |
| com.mobint.hololauncher.froyo / com.mobint.hololauncher.hd | Holo Launcher 旧平台变体（Android 2.2 Froyo / ICS HD），未纳入。 |
| com.npi.wearminilauncher | Wear OS 手表桌面，非手机 HOME，未纳入。 |
| cm.komect.aqb.android.launcher | 中国移动 TV / 云电脑盒子桌面，非手机 HOME，未纳入。 |
| com.cmobile.indian.launcher | 同名第三方随机 App，非厂商定制桌面，未纳入。 |
| com.bazooka.bazooka | 与旧 Bazooka Launcher（`com.avatarrom.bazooka`）归属不明、包名冲突，未纳入。 |
| com.smartisanos.launcher | 与 `com.smartisanos.home` 说法冲突，仅单一低质来源，未纳入。 |
| 海信 Hisense / 酷派 Coolpad / 乐视 LeEco EUI 官方桌面 | 未检索到可核实的手机系统桌面包名，未纳入。 |
| Kvaesitso debug 变体 | 官方仅 release 包 `de.mm20.launcher2.release`，未发现独立 debug 包名。 |
| 三星 One UI 7/8、索尼新版、HMD/Nokia 新版、摩托罗拉 My UX 新版、Nothing OS 3 | 包名与旧版一致（见上表），未发现新包名。 |

## 六、备注

- GrapheneOS、现代 Nokia / HMD 无独立桌面包名，系统桌面复用 AOSP `com.android.launcher3`（已纳入）；legacy Nokia Z Launcher 为独立包 `com.nokia.z`。
- OnePlus 13（dodge）所跑 OxygenOS 15（ColorOS 基底）系统桌面为 `com.android.launcher`；legacy OxygenOS 7–11 的 `net.oneplus.launcher` 一并纳入以覆盖旧机型。
- 同一款桌面的免费版 / 付费版 / debug / nightly 为不同包名，已分别列出；LSPosed 按包名勾选即可。
- POCO Launcher（`com.mi.android.globallauncher`）与国行 MIUI/HyperOS 桌面（`com.miui.home`）是两个独立包，均已纳入；小米平板桌面复用 `com.miui.home`，无独立包名。
