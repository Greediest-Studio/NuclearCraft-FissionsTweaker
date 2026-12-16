package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import nc.multiblock.fission.FissionReactor;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionManager")
public final class IFissionManager extends IFissionPattern {
    IFissionManager(FissionReactor reactor, BlockPos position, boolean simulate) {
        super(reactor, position, simulate);
    }
}
