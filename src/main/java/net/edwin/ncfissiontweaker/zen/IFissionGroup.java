package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import nc.multiblock.fission.FissionCluster;
import nc.multiblock.fission.FissionReactor;
import nc.tile.fission.IFissionComponent;
import nc.tile.fission.IFissionPart;
import nc.tile.fission.TileFissionConductor;
import nc.tile.fission.TileFissionIrradiator;
import nc.tile.fission.TileFissionShield;
import nc.tile.fission.TileSolidFissionCell;
import nc.tile.fission.TileSolidFissionSink;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionGroup")
public final class IFissionGroup {
    private final FissionReactor reactor;
    private final List<FissionCluster> clusters;
    private final TileSolidFissionSink candidate;

    IFissionGroup(FissionReactor reactor, FissionCluster cluster) {
        this(reactor, Collections.singletonList(cluster), null);
    }

    private IFissionGroup(FissionReactor reactor, List<FissionCluster> clusters, @Nullable TileSolidFissionSink candidate) {
        this.reactor = reactor;
        this.clusters = clusters;
        this.candidate = candidate;
    }

    @Nullable
    static IFissionGroup forCheckedSink(FissionReactor reactor, TileSolidFissionSink sink) {
        List<FissionCluster> clusters = new ArrayList<>(EnumFacing.VALUES.length);
        FissionCluster own = sink.getCluster();
        if (isCurrent(reactor, own)) clusters.add(own);
        Long2ObjectMap<IFissionComponent> components = reactor.getPartMap(IFissionComponent.class);
        BlockPos pos = sink.getTilePos();
        for (EnumFacing direction : EnumFacing.VALUES) {
            IFissionComponent neighbor = components.get(pos.offset(direction).toLong());
            if (neighbor == null) continue;
            FissionCluster cluster = neighbor.getCluster();
            if (isCurrent(reactor, cluster) && !clusters.contains(cluster)) clusters.add(cluster);
        }
        return clusters.isEmpty() ? null : new IFissionGroup(reactor, clusters, sink);
    }

    @ZenMethod
    public boolean hasPattern(@Nullable IFissionPattern pattern) {
        if (pattern == null || pattern.reactor != reactor || !reactor.isAssembled()) return false;
        IFissionPart part = pattern.part();
        if (!(part instanceof IFissionComponent)) return false;
        IFissionComponent component = (IFissionComponent) part;
        for (FissionCluster cluster : clusters) {
            if (isCurrent(reactor, cluster) && (component == candidate || (component.getCluster() == cluster
                    && cluster.getComponentMap().get(pattern.position.toLong()) == component))) return true;
        }
        return false;
    }

    @ZenMethod
    public int getSinkCount(@Optional String id) {
        return count(TileSolidFissionSink.class, id);
    }

    @ZenMethod
    public int getCellCount(@Optional String id) {
        return count(TileSolidFissionCell.class, id);
    }

    @ZenMethod
    public int getShieldCount(@Optional String id) {
        return count(TileFissionShield.class, id);
    }

    @ZenMethod
    public int getConductorCount(@Optional String id) {
        return count(TileFissionConductor.class, id);
    }

    @ZenMethod
    public int getIrradiatorCount(@Optional String id) {
        return count(TileFissionIrradiator.class, id);
    }

    private static boolean isCurrent(FissionReactor reactor, @Nullable FissionCluster cluster) {
        return cluster != null && reactor.getClusterMap().get(cluster.getId()) == cluster;
    }

    private int count(Class<? extends IFissionComponent> type, @Nullable String id) {
        if (!reactor.isAssembled()) return 0;

        boolean namespaced = id != null && id.indexOf(':') >= 0;
        int count = 0;
        boolean current = false;
        for (FissionCluster cluster : clusters) {
            if (!isCurrent(reactor, cluster)) continue;
            current = true;
            for (IFissionComponent component : cluster.getComponentMap().values()) {
                if (component != candidate && component.getCluster() == cluster
                        && type.isInstance(component) && matchesId(component, id, namespaced)) {
                    count++;
                }
            }
        }
        if (current && type.isInstance(candidate) && matchesId(candidate, id, namespaced)) count++;
        return count;
    }

    private static boolean matchesId(IFissionComponent component, @Nullable String id, boolean namespaced) {
        if (id == null) return true;
        if (component instanceof TileSolidFissionSink && id.equals(((TileSolidFissionSink) component).sinkType)) {
            return true;
        }

        ResourceLocation name = component.getTileBlockType().getRegistryName();
        return name != null && id.equals(namespaced ? name.toString() : name.getPath());
    }
}
