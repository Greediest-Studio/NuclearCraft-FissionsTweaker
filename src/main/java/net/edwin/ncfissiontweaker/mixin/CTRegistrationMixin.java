package net.edwin.ncfissiontweaker.mixin;

import nc.integration.crafttweaker.CTRegistration;
import net.edwin.ncfissiontweaker.ScriptedSinkRegistration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CTRegistration.class, remap = false)
public abstract class CTRegistrationMixin {
    @Inject(method = "registerFissionSink(Ljava/lang/String;ILjava/lang/String;)V", at = @At("HEAD"))
    private static void ncfissiontweaker$validateSinkId(String id, int cooling, String rule, CallbackInfo callback) {
        ScriptedSinkRegistration.validateAvailableId(id);
    }

}
