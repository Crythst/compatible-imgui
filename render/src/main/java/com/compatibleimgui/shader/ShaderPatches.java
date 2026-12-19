package com.compatibleimgui.shader;

import com.compatibleimgui.CompatibleImGuiMod;
import com.compatibleimgui.Platform;
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shader-source compatibility patches for the MobileGlues/ANGLE GLES stack.
 *
 * <p>MobileGlues' GLSL-to-ESSL fallback scans for the literal substring
 * {@code uniform} without checking token boundaries. SPIRV-Cross-generated
 * identifiers such as {@code _uniform_instance_00_00} therefore get rewritten
 * into invalid declarations, producing {@code '_uniform' : undeclared identifier}
 * and {@code '_instance_00_00' : syntax error}. On the direct GLSL ES path this
 * converter is not used, so identifiers are only rewritten when the fallback
 * path is actually required.</p>
 *
 * <p>The OIT transmittance includes live as complete files under
 * {@code compatibleimgui/shaders/} for Minecraft 26.3 and 26.4+ because the
 * shader signature and output layout changed between those releases.</p>
 */
public final class ShaderPatches {

    private static final boolean ENABLED =
        !Boolean.getBoolean("compatibleimgui.shaderPatch.disable")
            && (Platform.isAndroid()
                || Boolean.getBoolean("compatibleimgui.debug.shaderPatch"));

    private static final int UNKNOWN_ES_VERSION = Integer.MIN_VALUE;
    private static final Pattern GLSL_VERSION = Pattern.compile("(\\d+)\\.(\\d+)");

    private static final AtomicBoolean glInfoCaptured = new AtomicBoolean();
    private static final AtomicBoolean warned = new AtomicBoolean();

    private static volatile int capturedEsVersion = UNKNOWN_ES_VERSION;
    private static volatile String oitAddTransmittance263;
    private static volatile String oitAddTransmittance264;
    private static volatile Identifier oitAddTransmittanceId;

    private ShaderPatches() {
    }

    /**
     * Captures the real GL/GLSL context version from the render thread.
     *
     * <p>Shader includes are loaded on worker threads without a current GL
     * context, so querying {@code glGetString} there silently falls back to a
     * default. Calling this from the OpenGL device constructor gives us the
     * actual GLES level (3.0 / 3.1 / 3.2) before shader compilation starts.</p>
     */
    public static void captureGlInfo() {
        if (!glInfoCaptured.compareAndSet(false, true)) {
            return;
        }
        try {
            GL.getCapabilities();
            String version = GL11.glGetString(GL11.GL_VERSION);
            String renderer = GL11.glGetString(GL11.GL_RENDERER);
            String shadingLanguage = GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION);
            capturedEsVersion = parseGlslEsVersion(version, shadingLanguage);
            if (capturedEsVersion > 0) {
                CompatibleImGuiMod.LOGGER.info(
                    "Detected GLSL ES {} on {}", capturedEsVersion, renderer);
            } else {
                CompatibleImGuiMod.LOGGER.info(
                    "Detected desktop GL context ({}), keeping desktop GLSL", shadingLanguage);
            }
        } catch (Throwable ignored) {
            // Leave the version unknown; preferredGlslEsVersion() uses a safe fallback.
        }
    }

    private static int parseGlslEsVersion(String glVersion, String shadingLanguage) {
        boolean isEs = (glVersion != null && glVersion.contains("OpenGL ES"))
            || (shadingLanguage != null && shadingLanguage.contains("ES"));
        if (!isEs) {
            // Zink / GL4ES / a real desktop GL driver: keep Minecraft's GLSL 330.
            return -1;
        }
        if (shadingLanguage == null) {
            return 300;
        }
        Matcher matcher = GLSL_VERSION.matcher(shadingLanguage);
        if (!matcher.find()) {
            return 300;
        }
        int major = Integer.parseInt(matcher.group(1));
        int minor = Integer.parseInt(matcher.group(2));
        if (major > 3) {
            return 320;
        }
        if (major == 3) {
            if (minor >= 20 || minor == 2) {
                return 320;
            }
            if (minor >= 10 || minor == 1) {
                return 310;
            }
        }
        return 300;
    }

    /**
     * @return replacement source for the given include, or the original source
     *         when no Android workaround applies.
     */
    public static String patchInclude(Identifier id, String source) {
        if (!ENABLED || source == null || id == null || !id.equals(oitAddTransmittanceId())) {
            return source;
        }

        boolean modern = source.contains("deviceDepth");
        boolean legacy = source.contains("attachmentIndex");
        if (!modern && !legacy) {
            // Already patched or replaced by a resource pack / another mod.
            return source;
        }

        String replacement;
        String label;
        if (modern) {
            replacement = oitAddTransmittance264;
            if (replacement == null) {
                replacement = load("/compatibleimgui/shaders/oit_add_transmittance_264.glsl");
                if (replacement == null) {
                    return source;
                }
                oitAddTransmittance264 = replacement;
            }
            label = "26.4+";
        } else {
            replacement = oitAddTransmittance263;
            if (replacement == null) {
                replacement = load("/compatibleimgui/shaders/oit_add_transmittance_263.glsl");
                if (replacement == null) {
                    return source;
                }
                oitAddTransmittance263 = replacement;
            }
            label = "26.3";
        }

        if (warned.compareAndSet(false, true)) {
            CompatibleImGuiMod.LOGGER.info(
                "Using Android GLES shader compatibility patch for {} ({})", id, label);
        }
        return replacement;
    }

    /** Whether the Android GLES shader workarounds should be applied. */
    public static boolean isEnabled() {
        return ENABLED;
    }

    /**
     * Picks the GLSL ES version to ask SPIRV-Cross for.
     *
     * @return {@code 300}/{@code 310}/{@code 320} for a GLES context, or
     *         {@code -1} to keep Minecraft's desktop GLSL 330 output
     */
    public static int preferredGlslEsVersion() {
        Integer override = Integer.getInteger("compatibleimgui.shader.esVersion");
        if (override != null) {
            return override;
        }
        int captured = capturedEsVersion;
        if (captured != UNKNOWN_ES_VERSION) {
            return captured;
        }
        // No context information: prefer the conservative ES level over
        // emitting a #version 320 es shader that ES 3.0/3.1 devices reject.
        return Platform.isAndroid() ? 300 : -1;
    }

    /**
     * The MobileGlues identifier bug only exists on its GLSL->ESSL fallback.
     * ES 3.2 is passed through directly by MobileGlues, so generated names can
     * stay untouched there (and Sodium/Iris shader introspection keeps its
     * original names).
     */
    public static boolean shouldSanitizeNames() {
        if (!ENABLED) {
            return false;
        }
        int version = preferredGlslEsVersion();
        return version > 0 && version < 320;
    }

    /**
     * Rewrites a generated GLSL identifier so MobileGlues' fallback converter
     * cannot split it. Both the decompiler and {@code GlProgram} reflection use
     * this method, so the names stay in sync.
     */
    public static String safeName(CharSequence name) {
        if (name == null) {
            return null;
        }
        String value = name.toString();
        if (!shouldSanitizeNames() || value.indexOf("uniform") < 0) {
            return value;
        }
        // `_uniform_00_00` -> `cis_ubo_00_00`,
        // `_uniform_instance_00_00` -> `cis_ubo_instance_00_00`.
        // Names that do not contain "uniform" (interface variables, push
        // constants, ...) are left untouched so Sodium/Iris shader stages
        // keep their original generated names.
        return "cis" + value.replace("uniform", "ubo");
    }

    private static Identifier oitAddTransmittanceId() {
        Identifier id = oitAddTransmittanceId;
        if (id == null) {
            id = Identifier.fromNamespaceAndPath("minecraft", "oit_add_transmittance.glsl");
            oitAddTransmittanceId = id;
        }
        return id;
    }

    private static String load(String path) {
        try (InputStream in = ShaderPatches.class.getResourceAsStream(path)) {
            if (in == null) {
                CompatibleImGuiMod.LOGGER.warn("Missing shader compatibility resource {}", path);
                return null;
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Throwable t) {
            CompatibleImGuiMod.LOGGER.warn("Could not read shader compatibility resource {}", path, t);
            return null;
        }
    }
}
