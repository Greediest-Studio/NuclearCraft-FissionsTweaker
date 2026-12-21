package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.block.IBlock;
import crafttweaker.api.minecraft.CraftTweakerMC;
import nc.multiblock.fission.FissionCluster;
import nc.multiblock.fission.FissionPlacement;
import nc.multiblock.fission.FissionReactor;
import nc.recipe.NCRecipes;
import nc.recipe.RecipeHelper;
import nc.tile.fission.*;
import nc.tile.fission.port.TileFissionIrradiatorPort;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenGetter;
import stanhebben.zenscript.annotations.ZenMethod;

import javax.annotation.Nullable;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionPattern")
public class IFissionPattern {
    protected final FissionReactor reactor;
    protected final BlockPos position;
    protected final boolean simulate;
    IFissionSink groupObserver;

    IFissionPattern(FissionReactor reactor, BlockPos position, boolean simulate) {
        this.reactor = reactor;
        this.position = position;
        this.simulate = simulate;
    }

    static IFissionPattern at(FissionReactor reactor, BlockPos pos, boolean simulate) {
        if (!reactor.WORLD.isBlockLoaded(pos)) return null;
        IFissionPart part = partAt(reactor, pos);
        if (part instanceof TileSolidFissionSink) return new IFissionSink(reactor, pos, simulate);
        if (part instanceof TileFissionSource) return new IFissionSource(reactor, pos, simulate);
        if (part instanceof TileSolidFissionCell) return new IFissionCell(reactor, pos, simulate);
        if (part instanceof TileFissionShield) return new IFissionShield(reactor, pos, simulate);
        if (part instanceof TileFissionConductor) return new IFissionConductor(reactor, pos, simulate);
        if (part instanceof TileFissionIrradiator) return new IFissionIrradiator(reactor, pos, simulate);
        if (part instanceof TileFissionCasing || part instanceof TileFissionGlass) {
            return new IFissionCasing(reactor, pos, simulate);
        }
        if (part instanceof nc.tile.fission.IFissionController) return new IFissionController(reactor, pos, simulate);
        if (part instanceof TileFissionVent) return new IFissionVent(reactor, pos, simulate);
        if (part instanceof TileFissionIrradiatorPort) return new IFissionIrradiatorPort(reactor, pos, simulate);
        if (part instanceof nc.tile.fission.port.IFissionPort || part instanceof TileFissionPowerPort
                || part instanceof TileFissionComputerPort) {
            return new IFissionPort(reactor, pos, simulate);
        }
        if (part instanceof nc.tile.fission.manager.IFissionManager) return new IFissionManager(reactor, pos, simulate);
        if (part != null) return new IFissionPattern(reactor, pos, simulate);
        if (!reactor.isInInterior(pos)) return null;

        IBlockState state = reactor.WORLD.getBlockState(pos);
        if (state.getBlock().isAir(state, reactor.WORLD, pos)) return null;
        if (RecipeHelper.blockRecipe(NCRecipes.fission_moderator, state) != null) {
            return new IFissionModerator(reactor, pos, simulate);
        }
        if (RecipeHelper.blockRecipe(NCRecipes.fission_reflector, state) != null) {
            return new IFissionReflector(reactor, pos, simulate);
        }
        return null;
    }

    protected IFissionPart part() {
        return reactor.WORLD.isBlockLoaded(position) ? partAt(reactor, position) : null;
    }

    private static IFissionPart partAt(FissionReactor reactor, BlockPos position) {
        TileEntity tile = reactor.WORLD.getTileEntity(position);
        return tile instanceof IFissionPart && ((IFissionPart) tile).getMultiblock() == reactor
                ? (IFissionPart) tile : null;
    }

    @ZenGetter("name")
    public String getName() {
        return reactor.WORLD.getBlockState(position).getBlock().getRegistryName().toString();
    }

    @ZenGetter("block")
    public IBlock getBlock() {
        return CraftTweakerMC.getBlock(reactor.WORLD, position.getX(), position.getY(), position.getZ());
    }

    @ZenGetter("activated")
    public boolean isActivated() {
        IFissionPart part = part();
        if (part instanceof IFissionComponent) return ((IFissionComponent) part).isFunctional(simulate);
        if (part instanceof TileFissionSource) return ((TileFissionSource) part).isActive;
        if (isModerator()) return reactor.activeModeratorCache.contains(position.toLong());
        if (isReflector()) return reactor.activeReflectorCache.contains(position.toLong());
        return part != null && reactor.isAssembled();
    }

    @ZenGetter("group")
    @ZenMethod("group")
    @Nullable
    public IFissionGroup getGroup() {
        if (groupObserver != null) groupObserver.markGroupQueried();
        if (!reactor.isAssembled()) return null;
        IFissionPart part = part();
        if (!(part instanceof IFissionComponent)) return null;
        return groupFor((IFissionComponent) part);
    }

    @Nullable
    protected IFissionGroup groupFor(IFissionComponent component) {
        FissionCluster cluster = component.getCluster();
        return cluster == null || reactor.getClusterMap().get(cluster.getId()) != cluster
                ? null : new IFissionGroup(reactor, cluster, simulate);
    }

    @ZenMethod
    @Nullable
    public PatternOffset getOffset(@Nullable IFissionPattern another) {
        if (another == null || reactor.WORLD != another.reactor.WORLD) return null;
        return PatternOffset.between(position, another.position);
    }

    @ZenGetter("isSink") public boolean isSink() { return this instanceof IFissionSink; }
    @ZenGetter("coolerType")
    public String getCoolerType() {
        IFissionPart part = part();
        return part instanceof TileSolidFissionSink ? ((TileSolidFissionSink) part).sinkType : null;
    }

    @ZenGetter("isSource") public boolean isSource() { return this instanceof IFissionSource; }
    @ZenGetter("isCell") public boolean isCell() { return this instanceof IFissionCell; }
    @ZenGetter("isModerator") public boolean isModerator() { return this instanceof IFissionModerator; }
    @ZenGetter("isReflector") public boolean isReflector() { return this instanceof IFissionReflector; }
    @ZenGetter("isShield") public boolean isShield() { return this instanceof IFissionShield; }
    @ZenGetter("isConductor") public boolean isConductor() { return this instanceof IFissionConductor; }
    @ZenGetter("isIrradiator") public boolean isIrradiator() { return this instanceof IFissionIrradiator; }
    @ZenGetter("isCasing") public boolean isCasing() { return this instanceof IFissionCasing; }
    @ZenGetter("isOrdinaryCasing")
    public boolean isOrdinaryCasing() {
        return part() instanceof TileFissionCasing;
    }

    @ZenGetter("isPassiveModerator")
    public boolean isPassiveModerator() {
        return isModerator() && reactor.passiveModeratorCache.contains(position.toLong());
    }

    @ZenGetter("isActiveModerator")
    public boolean isActiveModerator() {
        return FissionPlacement.isActiveModerator(reactor, position, simulate);
    }
    @ZenGetter("isController") public boolean isController() { return this instanceof IFissionController; }
    @ZenGetter("isVent") public boolean isVent() { return this instanceof IFissionVent; }
    @ZenGetter("isPort") public boolean isPort() { return this instanceof IFissionPort; }
    @ZenGetter("isIrradiatorPort") public boolean isIrradiatorPort() { return this instanceof IFissionIrradiatorPort; }
    @ZenGetter("isManager") public boolean isManager() { return this instanceof IFissionManager; }
}
