# FK 属性隐藏 — LSPosed 模块

**作用域只有 `cc.csxcl.fkcoloros`（ColorOS 美化插件）。**
只在该插件进程内隐藏 MIUI 属性，全局 `getprop` 与小米相册/账号/钱包/系统完全不受影响。

## 隐藏了哪些属性

见 `SpoofKeys.java`，与 `miui_props/keys.txt` 第 1 组一致，仅 2 条：

```
ro.miui.ui.version.name   → 读成 ""
ro.miui.ui.version.code   → 读成 ""
```

为什么只这两条：插件 APK 的 dex 里只出现 `ro.miui.ui.version.name` / `ro.miui.ui.version.code`
各 1 次（外加 28 个 "ColorOS"、4 个 "HyperOS"），所以它判定 `MIUI_816` 只看这两个键。
其它 Xiaomi 品牌/机型/指纹属性是小米 App 功能判断要用的，不动。

## 构建

- 方案 A：推到 GitHub 空仓库 → Actions 里点 `Run workflow` → Artifacts 下载 `fkspoof-debug-apk`
- 方案 B：Android Studio Open 本目录 → Build → Build APK(s)
- 方案 C：`gradle assembleDebug`（JDK 17、Android SDK 35）

## 安装

1. 安装 APK
2. LSPosed 管理器 → 模块 → 启用「FK 属性隐藏」
3. 作用域确认只有 `cc.csxcl.fkcoloros`（manifest 已预置，一般自动勾选）
4. 强制停止美化插件再打开，看「关于」页是否还报冲突

## 验证

```bash
su -c 'logcat -s LSPosed-Bridge | grep FkSpoof'
```

期望：
```
FkSpoof: attach cc.csxcl.fkcoloros process=cc.csxcl.fkcoloros pid=...
FkSpoof: hooked N method(s) in android.os.SystemProperties
FkSpoof: hooked N method(s) in com.oplus.wrapper.os.SystemProperties
FkSpoof: ready, hiding 2 key(s)
FkSpoof: read ro.miui.ui.version.name = （空）
```

全局确认没变：
```bash
su -c 'getprop ro.miui.ui.version.name'   # 仍是 V816
```

## 如果还报冲突（模块自带诊断）

| 日志 | 含义 | 处理 |
| --- | --- | --- |
| `open file /odm/etc/build.prop` | 插件直接解析 build.prop 文件 | 需要在 `HookEntry` 加文件读取替换，告诉我 |
| `exec getprop` / `exec su -c` | 走 shell/Shizuku 读属性 | 进程内 hook 无效，需换 Zygisk 方案 |
| `read xxx = yyy` 缺某个键 | 还有别的键要隐藏 | 把日志里所有 `read` 行发我，补进 `SpoofKeys.BLANK` |

## 已弃用

之前的 KernelSU 全局模块（`fk_prop_spoof`）已从 `/data/adb/modules{, _update}/fk_prop_spoof` 删除，
相关全局属性（`ro.miui.ui.version.name=V816`、`.code=816`）已恢复，小米 App 不受影响。