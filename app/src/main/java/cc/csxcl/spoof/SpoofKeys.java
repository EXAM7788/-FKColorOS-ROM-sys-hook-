package cc.csxcl.spoof;

import java.util.HashSet;
import java.util.Set;

/**
 * 要隐藏的属性清单 —— 与 miui_props/keys.txt 第 1 组保持一致。
 *
 * 只对 cc.csxcl.fkcoloros（ColorOS 美化插件）进程生效：
 * 该进程内读取这些属性时返回空字符串，其他进程（小米相册/账号/钱包/系统）
 * 仍然读到真实值，全局属性完全不动。
 */
public final class SpoofKeys {

    /** 读成空字符串（等价于“该属性不存在”） */
    public static final Set<String> BLANK = new HashSet<>();

    static {
        // —— 唯一默认隐藏的一组：MIUI 版本号 ——
        // 就是它让美化插件把本机判成 MIUI_816 / ROM 冲突
        BLANK.add("ro.miui.ui.version.name");
        BLANK.add("ro.miui.ui.version.code");
    }

    private SpoofKeys() {}
}