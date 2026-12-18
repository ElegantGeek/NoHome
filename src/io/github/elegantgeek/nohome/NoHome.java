package io.github.elegantgeek.nohome;

import android.app.Application;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.robv.android.xposed.AndroidAppHelper;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

/**
 * 通用版：不写死包名。
 * 任何被 LSPosed / LSPatch 加载的桌面进程，都会在运行时识别自己的 HOME Activity。
 */
public class NoHome implements IXposedHookLoadPackage {
    private static final String ACTION_MAIN = "android.intent.action.MAIN";
    private static final String CATEGORY_HOME = "android.intent.category.HOME";
    private static final String ROLE_HOME = "android.app.role.HOME";
    private static final String TAG = "NoHome: ";

    private static final ThreadLocal<Boolean> DISCOVERING = new ThreadLocal<>();
    private static volatile Boolean sIsLauncher;
    private static volatile String sPkg;
    private static volatile String sActivity;
    private static volatile ResolveInfo sReal;

    /** 必须有公开无参构造：框架用 Class.newInstance() 实例化入口类，R8 不得删。 */
    public NoHome() {
    }

    @Override
    public void handleLoadPackage(LoadPackageParam lpparam) {
        ClassLoader cl = lpparam.classLoader;
        log("loaded in " + lpparam.packageName);
        hookRole(cl);
        hookPackageManager(cl);
        hookSettings(cl);
    }

    private static void hookRole(ClassLoader cl) {
        try {
            Class<?> role = XposedHelpers.findClass("android.app.role.RoleManager", cl);
            hook(role, "isRoleHeld", String.class, 0);
            hook(role, "getRoleHolders", String.class, 1);
        } catch (Throwable t) {
            log("RoleManager unavailable: " + t);
        }
    }

    private static void hookPackageManager(ClassLoader cl) {
        Class<?> pm;
        try {
            pm = XposedHelpers.findClass("android.app.ApplicationPackageManager", cl);
        } catch (Throwable t) {
            log("ApplicationPackageManager unavailable: " + t);
            return;
        }
        hook(pm, "resolveActivity", Intent.class, int.class, null, 2);
        hook(pm, "queryIntentActivities", Intent.class, int.class, null, 3);
        hook(pm, "getHomeActivities", List.class, 4);
        hook(pm, "resolveActivityAsUser", Intent.class, int.class, int.class, 5);
        hook(pm, "queryIntentActivitiesAsUser", Intent.class, int.class, int.class, 6);

        // API 33+ 的 ResolveInfoFlags 重载：拿不到 flags 类就跳过，不影响 int 重载
        Class<?> flags;
        try {
            flags = XposedHelpers.findClass("android.content.pm.PackageManager$ResolveInfoFlags", cl);
        } catch (Throwable t) {
            return;
        }
        hook(pm, "resolveActivity", Intent.class, flags, null, 7);
        hook(pm, "queryIntentActivities", Intent.class, flags, null, 8);
        hook(pm, "resolveActivityAsUser", Intent.class, flags, int.class, 9);
        hook(pm, "queryIntentActivitiesAsUser", Intent.class, flags, int.class, 10);
    }

    /** 桌面若直接读 Settings.Secure 的 home 键判默认桌面（普通 App 可读），把 "home" 伪造成自己。 */
    private static void hookSettings(ClassLoader cl) {
        try {
            Class<?> secure = XposedHelpers.findClass("android.provider.Settings$Secure", cl);
            hook(secure, "getString", ContentResolver.class, String.class, null, 11);
            hook(secure, "getStringForUser", ContentResolver.class, String.class, int.class, 12);
        } catch (Throwable t) {
            log("Settings.Secure unavailable: " + t);
        }
    }

    /** 单参数 Hook：最后一个参数是 mode。 */
    private static void hook(Class<?> clazz, String name, Class<?> type, int mode) {
        try {
            XposedHelpers.findAndHookMethod(clazz, name, type, new Hooker(mode));
        } catch (Throwable t) {
            log("hook " + name + " failed: " + t);
        }
    }

    /** 双参数 / 三参数 Hook（t3 为 null 表示只有两个参数类型）。单条失败只影响自己。 */
    private static void hook(Class<?> clazz, String name, Class<?> t1, Class<?> t2, Class<?> t3, int mode) {
        try {
            if (t3 == null) {
                XposedHelpers.findAndHookMethod(clazz, name, t1, t2, new Hooker(mode));
            } else {
                XposedHelpers.findAndHookMethod(clazz, name, t1, t2, t3, new Hooker(mode));
            }
        } catch (Throwable t) {
            log("hook " + name + " failed: " + t);
        }
    }

    private static boolean isLauncher() {
        Boolean cached = sIsLauncher;
        if (cached != null) return cached;
        if (DISCOVERING.get() != null) return false;
        Application app = app();
        if (app == null) return false;
        DISCOVERING.set(Boolean.TRUE);
        try {
            String pkg = app.getPackageName();
            Intent home = new Intent(ACTION_MAIN).addCategory(CATEGORY_HOME).setPackage(pkg);
            List<ResolveInfo> list = app.getPackageManager().queryIntentActivities(home, 0);
            if (list == null || list.isEmpty()) {
                log("no HOME activity declared, no-op");
                return false;
            }
            ResolveInfo ri = list.get(0);
            if (ri == null || ri.activityInfo == null || ri.activityInfo.name == null) {
                log("HOME activity unresolved, no-op");
                return false;
            }
            String name = ri.activityInfo.name;
            if (name.startsWith(".")) name = pkg + name;
            sPkg = pkg;
            sActivity = name;
            sReal = ri;
            sIsLauncher = Boolean.TRUE;
            log("launcher detected: " + pkg + "/" + name);
            return true;
        } catch (Throwable t) {
            log("detect failed: " + t);
            return false;
        } finally {
            DISCOVERING.remove();
        }
    }

    private static Application app() {
        try {
            Application a = AndroidAppHelper.currentApplication();
            if (a != null) return a;
        } catch (Throwable ignored) {
        }
        try {
            Object at = XposedHelpers.callStaticMethod(
                    Class.forName("android.app.ActivityThread"),
                    "currentActivityThread");
            Object a = XposedHelpers.callMethod(at, "getApplication");
            if (a instanceof Application) return (Application) a;
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean isHome(Intent intent) {
        if (intent == null) return false;
        if (!ACTION_MAIN.equals(intent.getAction())) return false;
        if (!intent.hasCategory(CATEGORY_HOME)) return false;
        String pkg = sPkg;
        if (pkg == null) return false;
        ComponentName cn = intent.getComponent();
        if (cn != null) return pkg.equals(cn.getPackageName());
        String p = intent.getPackage();
        return p == null || p.equals(pkg);
    }

    private static ResolveInfo fake() {
        Application app = app();
        String pkg = sPkg;
        String activity = sActivity;
        if (app == null || pkg == null || activity == null) return null;
        ResolveInfo real = sReal;
        ActivityInfo ai;
        ResolveInfo ri;
        if (real != null && real.activityInfo != null) {
            // 复制真实对象，保住 icon / label / targetActivity 等字段
            ai = new ActivityInfo(real.activityInfo);
            ri = new ResolveInfo(real);
        } else {
            ai = new ActivityInfo();
            ri = new ResolveInfo();
        }
        ai.packageName = pkg;
        ai.name = activity;
        ai.applicationInfo = app.getApplicationInfo();
        ai.exported = true;
        ai.enabled = true;
        ri.activityInfo = ai;
        ri.isDefault = true;
        return ri;
    }

    private static void log(String msg) {
        XposedBridge.log(TAG + msg);
    }

    /** 0 isRoleHeld / 1 getRoleHolders / 2 resolve* / 3 query* / 4 getHomeActivities / 5-10 asUser 与 Flags 重载 / 11-12 Settings.Secure home 键 */
    private static final class Hooker extends XC_MethodHook {
        private final int mode;

        Hooker(int mode) {
            this.mode = mode;
        }

        private static boolean isResolve(int mode) {
            return mode == 2 || mode == 5 || mode == 7 || mode == 9;
        }

        private static boolean isQuery(int mode) {
            return mode == 3 || mode == 6 || mode == 8 || mode == 10;
        }

        @Override
        protected void beforeHookedMethod(MethodHookParam param) {
            if (param.args == null || param.args.length == 0) return;
            if (!isLauncher()) return;
            if (mode == 0) {
                if (ROLE_HOME.equals(param.args[0])) param.setResult(Boolean.TRUE);
                return;
            }
            if (mode == 1) {
                if (ROLE_HOME.equals(param.args[0])) {
                    param.setResult(new ArrayList<>(Collections.singletonList(sPkg)));
                }
                return;
            }
            if (mode == 11 || mode == 12) {
                if (param.args.length > 1 && "home".equals(param.args[1])) {
                    String pkg = sPkg;
                    String activity = sActivity;
                    if (pkg != null && activity != null) {
                        param.setResult(new ComponentName(pkg, activity).flattenToString());
                    }
                }
                return;
            }
            if (!(param.args[0] instanceof Intent)) return;
            if (!isHome((Intent) param.args[0])) return;
            ResolveInfo ri = fake();
            if (ri == null) return;
            if (isResolve(mode)) {
                param.setResult(ri);
            } else if (isQuery(mode)) {
                ArrayList<ResolveInfo> out = new ArrayList<>(1);
                out.add(ri);
                param.setResult(out);
            }
        }

        @Override
        protected void afterHookedMethod(MethodHookParam param) {
            if (mode != 4) return;
            if (param.getThrowable() != null) return;
            if (param.args == null || param.args.length == 0) return;
            if (!isLauncher()) return;
            ResolveInfo ri = fake();
            if (ri == null) return;
            Object arg = param.args[0];
            if (arg instanceof List) {
                try {
                    @SuppressWarnings("unchecked")
                    List<ResolveInfo> out = (List<ResolveInfo>) arg;
                    out.clear();
                    out.add(ri);
                } catch (Throwable t) {
                    log("getHomeActivities list not writable: " + t);
                }
            }
            // 返回值是当前默认桌面：不改它，桌面读返回值就会仍判自己不是默认
            param.setResult(new ComponentName(sPkg, sActivity));
        }
    }
}