# imgui

Cross-compiles the Dear ImGui JNI native libraries used by **Flashback** and **Axiom** for Minecraft 26.4.1.

| Consumer | Binding package | Dear ImGui | Upstream tag |
|---|---|---|---|
| Flashback 0.43.6 | `imgui.moulberry90` | 1.90 | `v1.90.0` (`c8055286`) |
| Axiom 6.1.5 | `imgui.moulberry92` | 1.92.7 | `v1.92-moulberry.2` (`4a281343`) |

The two builds pin their upstream submodules through `upstream.lock.json`.

## Layout

```
imgui/
  upstream.lock.json       pinned upstream tags/commits
  generate.sh              regenerate generated/{90,92}
  build.sh                 cross-compile all targets
  install-ndk.sh           install the Android NDK
  compat/win32/jni_md.h    target JNI definitions
  compat/darwin/jni_md.h
  generated/90/            committed JNI wrappers + ImGui + TextEditor
  generated/92/
```

Only these components are compiled:

- Dear ImGui core (`imgui.cpp`, `imgui_draw.cpp`, `imgui_tables.cpp`, `imgui_widgets.cpp`)
- `ImGuiColorTextEdit`
- the Moulberry JNI glue

ImPlot, ImNodes, ImGuizmo, FileDialog, Knobs, node-editor and the LWJGL3 GLFW backend are not included. If a future Axiom or Flashback release starts using one of them, add the corresponding submodule source in `generate.sh` and regenerate.

FreeType is not linked; Dear ImGui uses its bundled `stb_truetype` rasterizer.

## Requirements

- **Zig 0.14+** for desktop cross builds. Zig supplies libc/libc++ and macOS system stubs, so one Linux host can produce Linux, Windows and macOS binaries.
- **Android NDK r26+** for `android-aarch64`.
- A JDK is needed only for `generate.sh`; `build.sh` uses the JNI headers from the local JDK.

An extracted Zig package under `tools/zigpkg/usr/bin/zig` is detected automatically and its LLVM libraries are added to `LD_LIBRARY_PATH`.

### Android NDK install

```bash
./imgui/install-ndk.sh
./imgui/build.sh android-aarch64
```

The helper installs NDK r27c (`27.2.12479018`) into `${ANDROID_HOME:-$HOME/Android/Sdk}/ndk/27.2.12479018`. To use a different location:

```bash
ANDROID_NDK_HOME=/path/to/ndk ./imgui/build.sh android-aarch64
```

## Build

```bash
./imgui/build.sh                 # all targets with an installed toolchain
./imgui/build.sh linux-x86_64 windows-aarch64
./imgui/build.sh android-aarch64

# or through Gradle from the repository root:
./gradlew buildNatives
```

Output:

```
imgui/build/native/resources/compatibleimgui/native/<platform>/<library>
imgui/build/libs/compatible-imgui-natives-<version>.jar
```

Targets:

| Target | Compiler |
|---|---|
| `linux-x86_64` | `zig c++ -target x86_64-linux-gnu.2.17` |
| `linux-aarch64` | `zig c++ -target aarch64-linux-gnu.2.17` |
| `windows-x86_64` | `zig c++ -target x86_64-windows-gnu` |
| `windows-aarch64` | `zig c++ -target aarch64-windows-gnu` |
| `macos-x86_64` | `zig c++ -target x86_64-macos.10.15` |
| `macos-aarch64` | `zig c++ -target aarch64-macos.11.0` |
| `android-aarch64` | NDK `aarch64-linux-android24-clang++` |

`-s` is passed to the linker; debug sections and Zig's Windows `.pdb` / `.lib` side artifacts are not shipped.

## Regenerating JNI sources

```bash
# Update upstream.lock.json first, then:
./imgui/generate.sh
```

The script downloads the pinned `imgui-java`, `imgui` and `ImGuiColorTextEdit` sources, runs the upstream JNI generator, prunes unused extensions and writes `generated/{90,92}`. The generated tree is committed, so normal builds do not need network access.

## Licensing

The generated tree keeps upstream licenses in `generated/*/LICENSES/`:

- Dear ImGui — MIT
- imgui-java / Moulberry fork — MIT
- ImGuiColorTextEdit — MIT
