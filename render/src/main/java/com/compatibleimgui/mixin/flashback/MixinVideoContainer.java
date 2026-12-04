package com.compatibleimgui.mixin.flashback;

import com.compatibleimgui.CompatibleImGuiMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Array;

@Mixin(targets = "com.moulberry.flashback.combo_options.VideoContainer", remap = false)
public abstract class MixinVideoContainer {

    private static final String VIDEO_CODEC = "com.moulberry.flashback.combo_options.VideoCodec";
    private static final String AUDIO_CODEC = "com.moulberry.flashback.combo_options.AudioCodec";
    private static final String VIDEO_CONTAINER = "com.moulberry.flashback.combo_options.VideoContainer";

    @Inject(method = "getSupportedVideoCodecs", at = @At("HEAD"), cancellable = true, remap = false)
    private void compatibleimgui$getSupportedVideoCodecs(boolean transparency, CallbackInfoReturnable<Object> cir) {
        if (!CompatibleImGuiMod.usePureJavaExport()) {
            return;
        }
        String name = ((Enum<?>) (Object) this).name();
        if (name.equals("PNG_SEQUENCE")) {
            cir.setReturnValue(enumArray(VIDEO_CODEC, "PNG"));
        } else if (name.equals("MP4") && !transparency) {
            cir.setReturnValue(enumArray(VIDEO_CODEC, "H264"));
        } else {
            cir.setReturnValue(enumArray(VIDEO_CODEC));
        }
    }

    @Inject(method = "getSupportedAudioCodecs", at = @At("HEAD"), cancellable = true, remap = false)
    private void compatibleimgui$getSupportedAudioCodecs(CallbackInfoReturnable<Object> cir) {
        if (CompatibleImGuiMod.usePureJavaExport()) {
            cir.setReturnValue(enumArray(AUDIO_CODEC));
        }
    }

    @Inject(method = "findSupportedContainers", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatibleimgui$findSupportedContainers(boolean transparency, CallbackInfoReturnable<Object> cir) {
        if (CompatibleImGuiMod.usePureJavaExport()) {
            cir.setReturnValue(transparency
                ? enumArray(VIDEO_CONTAINER, "PNG_SEQUENCE")
                : enumArray(VIDEO_CONTAINER, "MP4", "PNG_SEQUENCE"));
        }
    }

    @Inject(method = "isImageSequence", at = @At("HEAD"), cancellable = true, remap = false)
    private void compatibleimgui$isImageSequence(CallbackInfoReturnable<Boolean> cir) {
        if (CompatibleImGuiMod.usePureJavaExport()) {
            cir.setReturnValue(((Enum<?>) (Object) this).name().equals("PNG_SEQUENCE"));
        }
    }

    private static Object enumArray(String className, String... names) {
        try {
            Class<?> type = Class.forName(className, false, MixinVideoContainer.class.getClassLoader());
            Object[] values = (Object[]) Array.newInstance(type, names.length);
            for (int i = 0; i < names.length; i++) {
                values[i] = Enum.valueOf(type.asSubclass(Enum.class), names[i]);
            }
            return values;
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }
}
