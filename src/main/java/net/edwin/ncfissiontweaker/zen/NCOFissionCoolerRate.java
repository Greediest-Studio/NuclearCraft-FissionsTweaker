package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.ZenClass;

@ZenRegister
@ZenClass("mods.nuclearcraft.NCOFissionCoolerRate")
@FunctionalInterface
public interface NCOFissionCoolerRate {
    int getCooling(IFissionCooler cooler);
}
