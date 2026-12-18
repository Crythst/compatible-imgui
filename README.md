# Compatible ImGui（compatible-imgui）

面向 **Minecraft 26.4.1 / Fabric** 的兼容层，为 **Flashback** 与 **Axiom** 提供跨平台重建的 Dear ImGui native 库，并用纯 Java 实现替代 FFmpeg / zstd 依赖。

## 功能

- **Dear ImGui native**
  - Flashback：`imgui.moulberry90`（Dear ImGui 1.90）
  - Axiom：`imgui.moulberry92`（Dear ImGui 1.92.7）
  - 覆盖 Windows / Linux / macOS（x86_64、arm64）与 Android aarch64
  - binding 按运行平台自动加载对应 native，无需修改 Flashback / Axiom
- **纯 Java 视频导出**
  - JCodec H.264 / MP4
  - 内置 PNG 序列写出器
  - WAV / Ogg Vorbis / MP3 解码
- **纯 Java zstd**
  - Aircompressor 压缩 / 解压
  - 兼容 Axiom 使用的字典接口
- **Android GLES 兼容**
  - 资源重载期间 atlas 未初始化保护
  - MobileGlues / ANGLE 的 GLSL ES shader 输出
  - OIT fragment output 常量索引修正
  - Flashback 中文字体图集尺寸控制

## 模块

### `imgui/`

只负责交叉编译 Dear ImGui JNI native 库，不包含 Minecraft / Fabric Java 代码。

- `generated/90`：Flashback 1.90 JNI + Dear ImGui + TextEditor
- `generated/92`：Axiom 1.92.7 JNI + Dear ImGui + TextEditor
- `build.sh`：交叉编译所有可用目标
- `generate.sh`：按 `upstream.lock.json` 重新生成 JNI 源码

产物：

```
imgui/build/native/resources/compatibleimgui/native/<platform>/...
imgui/build/libs/compatible-imgui-natives-<version>.jar
```

### `render/`

Fabric 模组本体：

- native 加载重定向（90 / 92）
- Minecraft atlas / shader / 字体兼容 Mixin
- Flashback 导出与字体兼容 Mixin
- Axiom 兼容 Mixin
- 纯 Java 视频、音频、PNG、zstd 实现

构建时自动把 `imgui` 的 native 产物打进模组 jar。

产物：

```
render/build/libs/compatible-imgui-<version>.jar
```

## 环境要求

- JDK 25
- Minecraft 26.4.1 + Fabric Loader 0.20+
- 构建 native 库：
  - Zig 0.14+（桌面交叉编译，包含 macOS / Windows 目标）
  - Android NDK r26+（Android aarch64）
- 运行时可选安装：
  - Flashback
  - Axiom

## 构建

```bash
# Android NDK（需要构建 Android native 时）
./imgui/install-ndk.sh

# 只构建 native
./gradlew buildNatives

# 构建 native + 模组
./gradlew build
```

也可以直接调用 native 脚本：

```bash
./imgui/build.sh
./imgui/build.sh linux-x86_64 windows-aarch64
./imgui/build.sh android-aarch64
```

构建产物：

```
imgui/build/libs/compatible-imgui-natives-<version>.jar
render/build/libs/compatible-imgui-<version>.jar
```

## 运行

```bash
./gradlew runClient
```

开发运行目录为项目根目录下的 `run/`。

## 安装

1. 安装 Fabric Loader、Fabric API 与 Minecraft 26.4.1。
2. 将 `compatible-imgui-<version>.jar` 放入 `mods/`。
3. 按需安装 Flashback / Axiom。

本模组不添加游戏内容，仅提供 ImGui 与导出依赖的兼容实现。

## 配置

| 系统属性 | 说明 |
|---|---|
| `-Dcompatibleimgui.export=java` | 使用纯 Java 导出（默认） |
| `-Dcompatibleimgui.export=native` | 使用原始 FFmpeg 导出 |
| `-Dcompatibleimgui.export=auto` | 根据平台自动选择 |
| `-Dcompatibleimgui.selftest=true` | 启动时运行 zstd / 导出自检 |
| `-Dcompatibleimgui.selftest.imgui=true` | 自检中额外运行 ImGui 测试 |
| `-Dcompatibleimgui.screenshot.ticks=<n>` | 第 n tick 截取游戏 framebuffer |
| `-Dcompatibleimgui.screenshot.axiom=true` | 截图前启用 Axiom 编辑器 |
| `-Dcompatibleimgui.screenshot.raise=true` | 截图前置顶游戏窗口 |
| `-Dcompatibleimgui.shaderPatch.disable=true` | 关闭 Android shader 兼容补丁 |
| `-Dcompatibleimgui.shader.esVersion=300/310/320` | 覆盖 GLSL ES 版本 |

## 目录

```
imgui/
  build.gradle                      native 模块构建
  build.sh                          交叉编译脚本
  generate.sh                       重新生成 JNI 源码
  upstream.lock.json                上游版本锁定
  compat/                           JNI 平台头文件
  generated/90/                     Flashback 1.90 native 源码
  generated/92/                     Axiom 1.92.7 native 源码

render/
  build.gradle                      Fabric 模组构建
  src/main/java/com/compatibleimgui/
    CompatibleImGuiMod.java         入口
    Platform.java                   平台检测
    bridge/                         native 资源定位
    mixin/nativebridge/             binding 加载重定向
    mixin/minecraft/                atlas / shader 兼容
    mixin/flashback/                Flashback 导出与字体兼容
    mixin/axiom/                    Axiom 兼容
    export/                         视频与 PNG 导出
    audio/                          音频解码
    zstd/                           zstd 实现
  src/main/resources/               fabric.mod.json / Mixin 配置 / shader 补丁
  src/stubs/java/                   可选第三方 API 的 compile-only stub
```

## 许可

本模组代码使用 MIT 协议。内嵌或重建的依赖：

- Dear ImGui — MIT
- imgui-java / Moulberry fork — MIT
- ImGuiColorTextEdit — MIT
- Aircompressor — Apache-2.0
- JCodec — BSD-2-Clause
- JOrbis — LGPL-2.1
- JLayer — LGPL-2.1

Flashback 与 Axiom 的代码与资源版权归各自作者所有；本模组不重新分发它们。
