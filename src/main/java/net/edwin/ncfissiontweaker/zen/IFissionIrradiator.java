package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import nc.multiblock.fission.FissionReactor;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionIrradiator")
public final class IFissionIrradiator extends IFissionPattern {
    IFissionIrradiator(FissionReactor reactor, BlockPos position, boolean simulate) {
        super(reactor, position, simulate);
    }
}
