package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import nc.multiblock.fission.FissionReactor;
import nc.tile.fission.IFissionComponent;
import nc.tile.fission.IFissionPart;
import nc.tile.fission.TileSolidFissionSink;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenGetter;

import java.util.Arrays;
import javax.annotation.Nullable;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionSink")
public class IFissionSink extends IFissionPattern {
    protected final TileSolidFissionSink checkedSink;
    protected final boolean duringPlacement;
    private boolean queriedGroup;

    public IFissionSink(TileSolidFissionSink sink, boolean simulate, boolean duringPlacement) {
        super(sink.getMultiblock(), sink.getPos(), simulate);
        checkedSink = sink;
        this.duringPlacement = duringPlacement;
        groupObserver = this;
    }

    IFissionSink(FissionReactor reactor, BlockPos position, boolean simulate) {
        super(reactor, position, simulate);
        checkedSink = null;
        duringPlacement = false;
    }

    @Override
    @Nullable
    protected IFissionGroup groupFor(IFissionComponent component) {
        if (component != checkedSink) return super.groupFor(component);
        if (!duringPlacement) {
            IFissionGroup group = super.groupFor(component);
            if (group != null) return group;
        }
        return IFissionGroup.forCheckedSink(reactor, checkedSink, simulate);
    }

    public boolean queriedGroup() {
        return queriedGroup;
    }

    void markGroupQueried() {
        queriedGroup = true;
    }

    @ZenGetter("type")
    public String getType() {
        IFissionPart part = part();
        return part instanceof TileSolidFissionSink ? ((TileSolidFissionSink) part).sinkType : null;
    }

    @ZenGetter("neighbor")
    public IFissionPattern[] getNeighbor() {
        IFissionPattern[] neighbors = new IFissionPattern[EnumFacing.VALUES.length];
        int count = 0;
        for (EnumFacing side : EnumFacing.VALUES) {
            IFissionPattern neighbor = at(reactor, position.offset(side), simulate);
            if (neighbor != null) {
                neighbor.groupObserver = groupObserver;
                neighbors[count++] = neighbor;
            }
        }
        return count == neighbors.length ? neighbors : Arrays.copyOf(neighbors, count);
    }
}
