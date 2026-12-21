package net.edwin.ncfissiontweaker;

import nc.tile.fission.TileSolidFissionSink;

public interface ScriptedPlacementCheck {
    boolean check(TileSolidFissionSink sink, boolean simulate);
}
