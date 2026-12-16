package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import nc.multiblock.fission.FissionReactor;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.nuclearcraft.IFissionReflector")
public final class IFissionReflector extends IFissionPattern {
    IFissionReflector(FissionReactor reactor, BlockPos position, boolean simulate) {
        super(reactor, position, simulate);
    }
}
