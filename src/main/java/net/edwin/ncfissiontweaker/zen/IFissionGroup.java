package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import nc.multiblock.fission.FissionCluster;
import nc.multiblock.fission.FissionReactor;
import nc.tile.fission.IFissionComponent;
import nc.tile.fission.IFissionPart;
import nc.tile.fission.TileFissionCasing;
import nc.tile.fission.TileFissionGlass;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionGroup")
public final class IFissionGroup {
    private final FissionReactor reactor;
    private final List<FissionCluster> clusters;
    private final TileSolidFissionSink candidate;
    private final boolean simulate;

    IFissionGroup(FissionReactor reactor, FissionCluster cluster, boolean simulate) {
        this(reactor, Collections.singletonList(cluster), null, simulate);
    }

    private IFissionGroup(FissionReactor reactor, List<FissionCluster> clusters,
            @Nullable TileSolidFissionSink candidate, boolean simulate) {
        this.reactor = reactor;
        this.clusters = clusters;
        this.candidate = candidate;
        this.simulate = simulate;
    }

    @Nullable
    static IFissionGroup forCheckedSink(FissionReactor reactor, TileSolidFissionSink sink, boolean simulate) {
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
        // Keep a provisional group even before either endpoint has entered a
        // committed cluster; optimistic coolers are discovered from this seed.
        return new IFissionGroup(reactor, clusters, sink, simulate);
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
    public int getCoolerCount(@Optional String id) {
        return count(TileSolidFissionSink.class, id);
    }

    @ZenMethod
    public IFissionCooler[] getCoolers(@Optional String id) {
        if (!reactor.isAssembled()) return new IFissionCooler[0];
        List<IFissionCooler> coolers = new ArrayList<>();
        boolean namespaced = id != null && id.indexOf(':') >= 0;
        Set<Long> visited = new HashSet<>();
        ArrayDeque<BlockPos> pending = new ArrayDeque<>();

        // Seed with the committed group and the component being evaluated.
        for (FissionCluster cluster : clusters) {
            if (!isCurrent(reactor, cluster)) continue;
            for (IFissionComponent component : cluster.getComponentMap().values()) {
                if (component.getCluster() == cluster && visited.add(component.getTilePos().toLong())) {
                    pending.add(component.getTilePos());
                }
            }
        }
        if (candidate != null && visited.add(candidate.getTilePos().toLong())) {
            pending.add(candidate.getTilePos());
        }

        // Traverse the would-be cluster using already valid conductors plus casing-
        // complete flashite/overlaite candidates. This is the optimistic provisional
        // set needed to admit their mutually supporting fixed point.
        Long2ObjectMap<IFissionComponent> components = reactor.getPartMap(IFissionComponent.class);
        while (!pending.isEmpty()) {
            BlockPos position = pending.removeFirst();
            for (EnumFacing direction : EnumFacing.VALUES) {
                BlockPos neighborPos = position.offset(direction);
                long neighborKey = neighborPos.toLong();
                if (visited.contains(neighborKey)) continue;
                IFissionComponent component = components.get(neighborKey);
                if (component == null) continue;
                boolean committed = false;
                FissionCluster componentCluster = component.getCluster();
                for (FissionCluster cluster : clusters) {
                    if (isCurrent(reactor, cluster) && componentCluster == cluster) {
                        committed = true;
                        break;
                    }
                }
                if (!committed && !component.isFunctional(simulate)
                        && !(component instanceof TileFissionConductor)
                        && !isOptimisticMutualCooler(component)) {
                    continue;
                }
                visited.add(neighborKey);
                pending.addLast(neighborPos);
            }
        }

        for (long key : visited) {
            IFissionComponent component = components.get(key);
            if (component instanceof TileSolidFissionSink && matchesId(component, id, namespaced)) {
                coolers.add(new IFissionCooler(reactor, component.getTilePos(), simulate));
            }
        }
        return coolers.toArray(new IFissionCooler[0]);
    }

    private boolean isOptimisticMutualCooler(IFissionComponent component) {
        if (!(component instanceof TileSolidFissionSink)) return false;
        String id = ((TileSolidFissionSink) component).sinkType;
        if (!"flashite".equals(id) && !"overlaite".equals(id)) return false;
        int casings = 0;
        for (EnumFacing direction : EnumFacing.VALUES) {
            if (reactor.WORLD.getTileEntity(component.getTilePos().offset(direction))
                    instanceof TileFissionCasing
                    || reactor.WORLD.getTileEntity(component.getTilePos().offset(direction))
                    instanceof TileFissionGlass) {
                casings++;
            }
        }
        return casings == 2;
    }

    @ZenMethod
    public int getFunctionalCellCount() {
        if (!reactor.isAssembled()) return 0;
        int count = 0;
        for (FissionCluster cluster : clusters) {
            if (!isCurrent(reactor, cluster)) continue;
            for (IFissionComponent component : cluster.getComponentMap().values()) {
                if (component != candidate && component.getCluster() == cluster
                        && component instanceof nc.tile.fission.IFissionFuelComponent
                        && component.isFunctional(simulate)) {
                    count++;
                }
            }
        }
        return count;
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
                        && component.isFunctional(simulate)
                        && type.isInstance(component) && matchesId(component, id, namespaced)) {
                    count++;
                }
            }
        }
        // A candidate belongs to the group being tested and may satisfy a self-reference.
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
