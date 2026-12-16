package net.edwin.ncfissiontweaker;

import nc.tile.fission.TileSolidFissionSink;

public interface SinkGroupChecks {
    boolean deferGroupCheck(TileSolidFissionSink sink, boolean accepted);
}
