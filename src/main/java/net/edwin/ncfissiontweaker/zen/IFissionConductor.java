package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import nc.multiblock.fission.FissionReactor;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionConductor")
public final class IFissionConductor extends IFissionPattern {
    IFissionConductor(FissionReactor reactor, BlockPos position, boolean simulate) {
        super(reactor, position, simulate);
    }
}
