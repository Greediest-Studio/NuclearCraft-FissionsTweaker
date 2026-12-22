package net.edwin.ncfissiontweaker;

import crafttweaker.api.minecraft.CraftTweakerMC;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import nc.multiblock.PlacementRule;
import nc.multiblock.fission.FissionReactor;
import nc.multiblock.fission.FissionReactorLogic;
import nc.tile.fission.IFissionPart;
import nc.tile.fission.TileSolidFissionSink;
import net.edwin.ncfissiontweaker.zen.IFissionSink;
import net.edwin.ncfissiontweaker.zen.NCOFissionChecker;
import net.minecraft.world.World;

import java.util.Collections;

public final class ScriptedSinkRule extends PlacementRule<FissionReactor, IFissionPart> implements ScriptedPlacementCheck {
    private final String id;
    private final NCOFissionChecker checker;
    private boolean loggedFailure;

    ScriptedSinkRule(String id, NCOFissionChecker checker) {
        super(null, Collections.emptyList(), true);
        this.id = id;
        this.checker = checker;
    }

    @Override
    public void checkIsRuleAllowed(String ruleId) {
    }

    @Override
    public boolean isCycle(Object2BooleanMap<String> dependencies) {
        return false;
    }

    @Override
    public boolean satisfied(IFissionPart part, boolean simulate) {
        return part instanceof TileSolidFissionSink && check((TileSolidFissionSink) part, simulate, true);
    }

    @Override
    public boolean check(TileSolidFissionSink sink, boolean simulate) {
        return check(sink, simulate, false);
    }

    private boolean check(TileSolidFissionSink sink, boolean simulate, boolean duringPlacement) {
        World world = sink.getWorld();
        FissionReactor reactor = sink.getMultiblock();
        if (world == null || world.isRemote || reactor == null) {
            return false;
        }
        try {
            IFissionSink scriptSink = new IFissionSink(sink, simulate, duringPlacement);
            boolean valid = checker.check(CraftTweakerMC.getIWorld(world),
                    CraftTweakerMC.getIBlockPos(sink.getPos()), scriptSink);
            FissionReactorLogic logic = reactor.getLogic();
            if (duringPlacement && scriptSink.queriedGroup() && logic instanceof SinkGroupChecks
                    && ((SinkGroupChecks) logic).deferGroupCheck(sink, valid)) {
                return false;
            }
            return valid;
        } catch (RuntimeException exception) {
            if (!loggedFailure) {
                loggedFailure = true;
                NCFissionTweaker.LOGGER.error("Scripted fission sink {} failed at {}", id, sink.getPos(), exception);
            }
            return false;
        }
    }
}
