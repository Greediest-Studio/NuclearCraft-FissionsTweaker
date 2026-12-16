package net.edwin.ncfissiontweaker.mixin;

import nc.multiblock.fission.FissionReactor;
import nc.tile.fission.IFissionPart;
import nc.tile.fission.TileSolidFissionSink;
import net.edwin.ncfissiontweaker.ScriptedSinkRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

@Mixin(value = FissionReactor.class, remap = false)
public abstract class FissionReactorMixin {
    @Unique
    private Map<TileSolidFissionSink, Boolean> ncfissiontweaker$sinks;

    @Unique
    private long ncfissiontweaker$nextCheck;

    @Inject(method = "onBlockAdded(Lnc/tile/fission/IFissionPart;)V", at = @At("RETURN"))
    private void ncfissiontweaker$trackSink(IFissionPart part, CallbackInfo callback) {
        if (!(part instanceof TileSolidFissionSink)) return;
        TileSolidFissionSink sink = (TileSolidFissionSink) part;
        if (!(sink.placementRule instanceof ScriptedSinkRule) || sink.getWorld().isRemote) return;
        if (ncfissiontweaker$sinks == null) {
            ncfissiontweaker$sinks = new IdentityHashMap<>();
            ncfissiontweaker$nextCheck = sink.getWorld().getTotalWorldTime()
                    + Math.floorMod(sink.getPos().hashCode(), 20);
        }
        ncfissiontweaker$sinks.put(sink, null);
    }

    @Inject(method = "onBlockRemoved(Lnc/tile/fission/IFissionPart;)V", at = @At("RETURN"))
    private void ncfissiontweaker$untrackSink(IFissionPart part, CallbackInfo callback) {
        if (ncfissiontweaker$sinks != null) ncfissiontweaker$sinks.remove(part);
    }

    @Inject(method = "updateServer", at = @At("HEAD"))
    private void ncfissiontweaker$checkSinks(CallbackInfoReturnable<Boolean> callback) {
        if (ncfissiontweaker$sinks == null || ncfissiontweaker$sinks.isEmpty()) return;
        FissionReactor reactor = (FissionReactor) (Object) this;
        if (!reactor.isAssembled() || reactor.refreshFlag) return;

        long tick = reactor.WORLD.getTotalWorldTime();
        if (tick < ncfissiontweaker$nextCheck) return;
        ncfissiontweaker$nextCheck = tick + 20;

        Iterator<Map.Entry<TileSolidFissionSink, Boolean>> iterator =
                ncfissiontweaker$sinks.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<TileSolidFissionSink, Boolean> entry = iterator.next();
            TileSolidFissionSink sink = entry.getKey();
            if (sink.isInvalid() || sink.getMultiblock() != reactor
                    || !(sink.placementRule instanceof ScriptedSinkRule)) {
                iterator.remove();
                continue;
            }
            boolean accepts = ((ScriptedSinkRule) sink.placementRule).check(sink, reactor.isSimulation);
            Boolean previous = entry.setValue(accepts);
            boolean changed = previous == null ? accepts != sink.isInValidPosition : accepts != previous;
            if (changed || (!accepts && sink.isInValidPosition && sink.getCluster() != null)) {
                reactor.refreshFlag = true;
            }
        }
    }
}
