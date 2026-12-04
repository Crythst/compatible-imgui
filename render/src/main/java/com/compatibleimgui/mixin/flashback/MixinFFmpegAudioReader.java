package com.compatibleimgui.mixin.flashback;

import com.compatibleimgui.CompatibleImGuiMod;
import com.compatibleimgui.Reflect;
import com.compatibleimgui.audio.PureAudio;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.sound.sampled.AudioFormat;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

@Mixin(targets = "com.moulberry.flashback.sound.FFmpegAudioReader", remap = false)
public abstract class MixinFFmpegAudioReader {

    private static volatile Class<?> compatibleimgui$rawAudioDataType;

    @Inject(method = "read", at = @At("HEAD"), cancellable = true, remap = false)
    private static void compatibleimgui$read(InputStream inputStream, CallbackInfoReturnable<Object> cir) {
        if (!CompatibleImGuiMod.usePureJavaExport()) {
            return;
        }
        PureAudio.Decoded decoded = PureAudio.decode(inputStream);
        if (decoded == null) {
            return;
        }
        try {
            Class<?> type = compatibleimgui$rawAudioDataType;
            if (type == null) {
                type = Class.forName(
                    "com.moulberry.flashback.sound.FFmpegAudioReader$RawAudioData",
                    false,
                    MixinFFmpegAudioReader.class.getClassLoader());
                compatibleimgui$rawAudioDataType = type;
            }
            ByteBuffer buffer = ByteBuffer.allocateDirect(decoded.pcm().length).order(ByteOrder.LITTLE_ENDIAN);
            buffer.put(decoded.pcm());
            buffer.flip();
            AudioFormat format = new AudioFormat(
                decoded.sampleRate(), decoded.bits(), decoded.channels(), true, false);
            Object raw = Reflect.construct(type, new Class<?>[]{ByteBuffer.class, AudioFormat.class}, buffer, format);
            cir.setReturnValue(raw);
        } catch (Throwable t) {
            CompatibleImGuiMod.LOGGER.warn("Unable to construct Flashback RawAudioData", t);
        }
    }
}
