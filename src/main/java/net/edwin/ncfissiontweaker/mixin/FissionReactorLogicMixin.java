package net.edwin.ncfissiontweaker.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import nc.multiblock.fission.FissionCluster;
import nc.multiblock.fission.FissionReactor;
import nc.multiblock.fission.FissionReactorLogic;
import nc.recipe.BasicRecipe;
import nc.recipe.NCRecipes;
import nc.recipe.RecipeHelper;
import nc.config.NCConfig;
import nc.tile.fission.IFissionComponent;
import nc.tile.fission.IFissionFuelComponent;
import nc.tile.fission.TileSolidFissionSink;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.edwin.ncfissiontweaker.ScriptedPlacementCheck;
import net.edwin.ncfissiontweaker.ScriptedSinkRule;
import net.edwin.ncfissiontweaker.SinkGroupChecks;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Mixin(value = FissionReactorLogic.class, remap = false)
public abstract class FissionReactorLogicMixin implements SinkGroupChecks {
    @Unique
    private boolean ncfissiontweaker$searchingRoots;

    @Unique
    private Set<TileSolidFissionSink> ncfissiontweaker$groupChecks;

    @Unique
    private boolean ncfissiontweaker$refreshing;

    @Unique
    private Map<TileSolidFissionSink, Boolean> ncfissiontweaker$failedSinks;

    @Inject(method = "refreshReactor", at = @At("HEAD"))
    private void ncfissiontweaker$beginRefresh(boolean simulate, CallbackInfo callback) {
        ncfissiontweaker$refreshing = true;
        ncfissiontweaker$failedSinks = null;
    }

    @Inject(method = "refreshReactor", at = @At("RETURN"))
    private void ncfissiontweaker$endRefresh(boolean simulate, CallbackInfo callback) {
        ncfissiontweaker$refreshing = false;
        ncfissiontweaker$failedSinks = null;
    }

    /**
     * Scripted neutron-producing coolers prime through every face. This runs before
     * NuclearCraft's directional sources and uses the same primed-fuel set, so a
     * fuel component is never primed twice in one refresh.
     */
    @Inject(method = "distributeFlux", at = @At("HEAD"))
    private void ncfissiontweaker$distributeCoolerNeutrons(ObjectSet<IFissionFuelComponent> primedCache,
            Long2ObjectMap<IFissionFuelComponent> primedFailCache, boolean simulate, CallbackInfo callback) {
        FissionReactorLogic logic = (FissionReactorLogic) (Object) this;
        for (TileSolidFissionSink sink : logic.getParts(TileSolidFissionSink.class)) {
            if (!net.edwin.ncfissiontweaker.ScriptedCoolerRegistration.isNeutronSource(sink.sinkType)) {
                continue;
            }
            for (EnumFacing side : EnumFacing.VALUES) {
                ncfissiontweaker$primeAlongFace(logic, sink.getPos(), side, primedCache, primedFailCache, simulate);
            }
        }
    }

    @Unique
    private static void ncfissiontweaker$primeAlongFace(FissionReactorLogic logic, BlockPos origin, EnumFacing side,
            ObjectSet<IFissionFuelComponent> primedCache, Long2ObjectMap<IFissionFuelComponent> primedFailCache,
            boolean simulate) {
        FissionReactor reactor = logic.multiblock;
        for (int distance = 1; distance <= NCConfig.fission_max_size; distance++) {
            BlockPos position = origin.offset(side, distance);
            if (!reactor.WORLD.isBlockLoaded(position) || !reactor.isInInterior(position)) return;
            BasicRecipe reflector = RecipeHelper.blockRecipe(NCRecipes.fission_reflector, reactor.WORLD, position);
            if (reflector != null && reflector.getFissionReflectorReflectivity() >= 1D) return;
            IFissionComponent component = reactor.getPartMap(IFissionComponent.class).get(position.toLong());
            if (component == null) continue;
            if (component.isNullifyingSources(side, simulate)) return;
            if (!(component instanceof IFissionFuelComponent)) continue;
            IFissionFuelComponent fuel = (IFissionFuelComponent) component;
            if (!fuel.isAcceptingFlux(side, simulate)) return;
            if (primedFailCache.containsKey(position.toLong())) return;
            fuel.setSourceEfficiency(1D, true);
            fuel.tryPriming(reactor, true, simulate);
            if (fuel.isPrimed(simulate)) primedCache.add(fuel);
            return;
        }
    }

    @Inject(method = "refreshClusters", at = @At("HEAD"))
    private void ncfissiontweaker$beginSearch(boolean simulate, CallbackInfo callback) {
        ncfissiontweaker$searchingRoots = true;
        ncfissiontweaker$groupChecks = null;
        FissionReactorLogic logic = (FissionReactorLogic) (Object) this;
        for (TileSolidFissionSink sink : logic.getParts(TileSolidFissionSink.class)) {
            if (net.edwin.ncfissiontweaker.ScriptedCoolerRegistration.isRegistered(sink.sinkType)) {
                logic.iterateClusterSearch(sink, simulate);
            }
        }
    }

    @Override
    public boolean deferGroupCheck(TileSolidFissionSink sink, boolean accepted) {
        if (!ncfissiontweaker$searchingRoots && (accepted || ncfissiontweaker$groupChecks == null)) return false;
        if (ncfissiontweaker$groupChecks == null) ncfissiontweaker$groupChecks = new LinkedHashSet<>();
        ncfissiontweaker$groupChecks.add(sink);
        return ncfissiontweaker$searchingRoots;
    }

    @Inject(method = "refreshClusters", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnc/multiblock/fission/FissionReactorLogic;assumedValidCache:Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;"))
    private void ncfissiontweaker$checkGroupsAfterSearch(boolean simulate, CallbackInfo callback) {
        ncfissiontweaker$searchingRoots = false;
        if (ncfissiontweaker$groupChecks == null && ncfissiontweaker$failedSinks == null) return;

        FissionReactorLogic logic = (FissionReactorLogic) (Object) this;
        Set<TileSolidFissionSink> pending = ncfissiontweaker$groupChecks == null
                ? new LinkedHashSet<>() : ncfissiontweaker$groupChecks;
        pending = ncfissiontweaker$retryGroupChecks(logic, pending, simulate, false);
        if (ncfissiontweaker$failedSinks == null) return;

        // Check excluded sinks after the ordinary searches have rebuilt a topology without them.
        boolean recovering = false;
        for (Map.Entry<TileSolidFissionSink, Boolean> failure : ncfissiontweaker$failedSinks.entrySet()) {
            TileSolidFissionSink sink = failure.getKey();
            if (!failure.getValue() && logic.componentFailCache.get(sink.getTilePos().toLong()) == sink) {
                pending.add(sink);
                recovering = true;
            }
        }
        if (recovering) ncfissiontweaker$retryGroupChecks(logic, pending, simulate, true);
    }

    @Unique
    private Set<TileSolidFissionSink> ncfissiontweaker$retryGroupChecks(FissionReactorLogic logic,
            Set<TileSolidFissionSink> pending, boolean simulate, boolean recovering) {
        if (pending.isEmpty()) return pending;

        Set<TileSolidFissionSink> retry = new LinkedHashSet<>();
        try {
            boolean addedSink;
            do {
                addedSink = false;
                // NCO can encounter new sinks during this search. Queue their failures for the next pass.
                ncfissiontweaker$groupChecks = retry;
                for (TileSolidFissionSink sink : pending) {
                    if (sink.getCluster() != null || sink.getMultiblock() != logic.multiblock || sink.isInvalid()) {
                        continue;
                    }
                    long pos = sink.getTilePos().toLong();
                    IFissionComponent excluded = logic.componentFailCache.get(pos);
                    if (excluded != null) {
                        if (!recovering || excluded != sink || !Boolean.FALSE.equals(ncfissiontweaker$failedSinks.get(sink))) {
                            continue;
                        }
                        if (!ncfissiontweaker$canReachCluster(logic.multiblock, sink.getTilePos())) {
                            retry.add(sink);
                            continue;
                        }
                        logic.componentFailCache.remove(pos);
                    }

                    logic.iterateClusterSearch(sink, simulate);
                    if (sink.getCluster() == null) {
                        if (excluded != null) logic.componentFailCache.put(pos, excluded);
                        retry.add(sink);
                    } else {
                        // Only one successful readmission per refresh, even if a later merge invalidates it.
                        if (excluded != null) ncfissiontweaker$failedSinks.put(sink, true);
                        addedSink = true;
                    }
                }
                pending.clear();
                Set<TileSolidFissionSink> finished = pending;
                pending = retry;
                retry = finished;
            } while (addedSink && !pending.isEmpty());
        } finally {
            ncfissiontweaker$groupChecks = null;
        }
        return pending;
    }

    @Unique
    private static boolean ncfissiontweaker$canReachCluster(FissionReactor reactor, BlockPos pos) {
        Long2ObjectMap<IFissionComponent> components = reactor.getPartMap(IFissionComponent.class);
        for (EnumFacing side : EnumFacing.VALUES) {
            long neighbor = pos.offset(side).toLong();
            if (reactor.activeModeratorCache.contains(neighbor) || reactor.activeReflectorCache.contains(neighbor)) {
                return true;
            }
            IFissionComponent component = components.get(neighbor);
            FissionCluster cluster = component == null ? null : component.getCluster();
            if (cluster != null && reactor.getClusterMap().get(cluster.getId()) == cluster) return true;
        }
        return false;
    }

    @WrapOperation(method = "refreshClusters", at = @At(value = "INVOKE",
            target = "Lnc/tile/fission/IFissionComponent;isFunctional(Z)Z"))
    private boolean ncfissiontweaker$validateFinalGroup(IFissionComponent component, boolean simulate,
            Operation<Boolean> original) {
        boolean functional = original.call(component, simulate);
        if (!(component instanceof TileSolidFissionSink) || component.getCluster() == null) {
            return functional;
        }

        // Let NCO exclude failed components and rebuild the clusters before it totals their cooling.
        TileSolidFissionSink sink = (TileSolidFissionSink) component;
        if (!(sink.placementRule instanceof ScriptedPlacementCheck)) return functional;
        boolean accepted = functional && ((ScriptedPlacementCheck) sink.placementRule).check(sink, simulate);
        if (!accepted && ncfissiontweaker$refreshing) {
            if (ncfissiontweaker$failedSinks == null) ncfissiontweaker$failedSinks = new LinkedHashMap<>();
            ncfissiontweaker$failedSinks.putIfAbsent(sink, false);
        }
        return accepted;
    }
}
