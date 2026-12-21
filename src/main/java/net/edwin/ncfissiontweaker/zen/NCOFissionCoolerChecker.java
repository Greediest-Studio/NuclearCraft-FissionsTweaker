package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.world.IBlockPos;
import crafttweaker.api.world.IWorld;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.nuclearcraft.NCOFissionCoolerChecker")
@FunctionalInterface
public interface NCOFissionCoolerChecker {
    boolean check(IWorld world, IBlockPos position, IFissionCooler cooler);
}
