package cc.csxcl.spoof;

import android.os.Build;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * LSPosed 模块：只在 cc.csxcl.fkcoloros 进程里隐藏 MIUI 属性。
 *
 * 目标：该插件检测到 ro.miui.ui.version.name=V816 / ro.miui.ui.version.code=816
 *       就判“ROM 相互冲突”并暂停加载。在本进程内让它读到空即可。
 *
 * 作用域之外完全不干预：全局 getprop 仍是 V816/816，小米应用功能不受影响。
 */
public class HookEntry implements IXposedHookLoadPackage {

    private static final String TAG = "FkSpoof";
    private static final String TARGET = "cc.csxcl.fkcoloros";

    /** 调试日志：排查插件还读了什么，正式用可改 false */
    private static final boolean VERBOSE = true;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!TARGET.equals(lp.packageName)) {
            return;
        }
        log("attach " + lp.packageName + " process=" + lp.processName
                + " pid=" + android.os.Process.myPid());

        hookProps("android.os.SystemProperties", lp.classLoader);
        hookProps("com.oplus.wrapper.os.SystemProperties", lp.classLoader);
        watchFileAccess();
        watchExec();

        log("ready, hiding " + SpoofKeys.BLANK.size() + " key(s)");
    }

    // ------------------------------------------------------------ 属性 hook
    private void hookProps(String className, ClassLoader cl) {
        Class<?> cls;
        try {
            cls = XposedHelpers.findClass(className, cl);
        } catch (Throwable t) {
            log("skip " + className + " (" + t.getClass().getSimpleName() + ")");
            return;
        }

        int hooked = 0;
        for (Method m : cls.getDeclaredMethods()) {
            if (!Modifier.isStatic(m.getModifiers())) continue;
            String name = m.getName();
            if (!"get".equals(name) && !"getString".equals(name)
                    && !"getInt".equals(name) && !"getLong".equals(name)
                    && !"getBoolean".equals(name)) continue;
            Class<?>[] ps = m.getParameterTypes();
            if (ps.length < 1 || ps[0] != String.class) continue;

            final String sig = className + "." + name + "/" + ps.length;
            try {
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        String key = (String) param.args[0];
                        if (key != null && SpoofKeys.BLANK.contains(key)) {
                            param.setResult(blankValue(m));
                        }
                    }

                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (!VERBOSE) return;
                        String key = (String) param.args[0];
                        if (key == null) return;
                        if (key.contains("miui") || key.contains("fingerprint")
                                || key.contains("brand") || key.contains("market")
                                || key.contains("xiaomi")) {
                            log("read " + key + " = " + param.getResult()
                                    + "   [" + sig + "]");
                        }
                    }
                });
                hooked++;
            } catch (Throwable t) {
                log("hook fail " + sig + ": " + t);
            }
        }
        log("hooked " + hooked + " method(s) in " + className);
    }

    /** 按返回类型给出“空值” */
    private static Object blankValue(Method m) {
        Class<?> r = m.getReturnType();
        if (r == String.class) return "";
        if (r == int.class) return 0;
        if (r == long.class) return 0L;
        if (r == boolean.class) return false;
        return null;
    }

    // ------------------------------------------------------ 诊断：文件/命令
    private void watchFileAccess() {
        if (!VERBOSE) return;
        try {
            XposedHelpers.findAndHookConstructor(FileInputStream.class, File.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            String p = String.valueOf(param.args[0]);
                            if (p.endsWith(".prop") || p.contains("/prop")) {
                                log("open file " + p);
                            }
                        }
                    });
        } catch (Throwable t) {
            log("file watch fail: " + t);
        }
    }

    private void watchExec() {
        if (!VERBOSE) return;
        try {
            XposedHelpers.findAndHookMethod(Runtime.class, "exec", String.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            log("exec " + param.args[0]);
                        }
                    });
        } catch (Throwable t) {
            log("exec watch fail: " + t);
        }
    }

    private static void log(String msg) {
        XposedBridge.log(TAG + ": " + msg);
    }
}