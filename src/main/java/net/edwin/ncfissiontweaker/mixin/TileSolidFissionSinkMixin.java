package net.edwin.ncfissiontweaker.mixin;

import nc.tile.fission.TileSolidFissionSink;
import net.edwin.ncfissiontweaker.ScriptedCoolerRegistration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TileSolidFissionSink.class, remap = false)
public abstract class TileSolidFissionSinkMixin {
    @Inject(method = "getCooling", at = @At("HEAD"), cancellable = true)
    private void ncfissiontweaker$getDynamicCooling(boolean simulate, CallbackInfoReturnable<Long> callback) {
        Long cooling = ScriptedCoolerRegistration.getDynamicCooling((TileSolidFissionSink) (Object) this, simulate);
        if (cooling != null) callback.setReturnValue(cooling);
    }
}
