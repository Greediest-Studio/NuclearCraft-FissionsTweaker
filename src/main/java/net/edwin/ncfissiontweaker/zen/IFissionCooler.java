package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import nc.multiblock.fission.FissionReactor;
import nc.tile.fission.TileSolidFissionSink;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionCooler")
public final class IFissionCooler extends IFissionSink {
    public IFissionCooler(TileSolidFissionSink sink, boolean simulate, boolean duringPlacement) {
        super(sink, simulate, duringPlacement);
    }

    IFissionCooler(FissionReactor reactor, BlockPos position, boolean simulate) {
        super(reactor, position, simulate);
    }
}
