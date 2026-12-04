package com.compatibleimgui.mixin.flashback;

import com.compatibleimgui.CompatibleImGuiMod;
import com.compatibleimgui.export.FlashbackVideoWriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.moulberry.flashback.exporting.ExportJob", remap = false)
public abstract class MixinExportJob {

    @Inject(method = "createVideoWriter", at = @At("RETURN"), cancellable = true, remap = false)
    private static void compatibleimgui$createVideoWriter(CallbackInfoReturnable<Object> cir) {
        if (!CompatibleImGuiMod.usePureJavaExport()) {
            return;
        }
        Object original = cir.getReturnValue();
        if (original == null) {
            return;
        }
        try {
            cir.setReturnValue(FlashbackVideoWriter.create(original));
        } catch (Throwable t) {
            // If Flashback changes its writer internals, keep the original writer.
            CompatibleImGuiMod.LOGGER.warn("Unable to replace Flashback video writer", t);
        }
    }
}
