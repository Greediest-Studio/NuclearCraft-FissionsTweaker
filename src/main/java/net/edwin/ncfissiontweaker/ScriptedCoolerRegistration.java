package net.edwin.ncfissiontweaker;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.annotations.ZenRegister;
import nc.Global;
import nc.block.fission.BlockSolidFissionSink;
import nc.block.item.NCItemBlock;
import nc.init.NCBlocks;
import nc.integration.crafttweaker.CTRegistration;
import nc.multiblock.fission.FissionPlacement;
import nc.tile.fission.TileSolidFissionSink;
import nc.util.InfoHelper;
import nc.util.Lazy;
import net.edwin.ncfissiontweaker.zen.NCOFissionCoolerChecker;
import net.edwin.ncfissiontweaker.zen.NCOFissionCoolerRate;
import net.edwin.ncfissiontweaker.zen.IFissionCooler;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@ZenRegister
@ZenClass("mods.nuclearcraft.CoolerRegistration")
public final class ScriptedCoolerRegistration {
    private static final Map<String, Definition> DEFINITIONS = new LinkedHashMap<>();
    private static final Set<String> REQUIRED_COOLERS = new LinkedHashSet<>();
    private static boolean referencesValidated;

    private ScriptedCoolerRegistration() {
    }

    @ZenMethod
    public static void register(String id, int cooling, NCOFissionCoolerChecker checker, String tooltip) {
        add(id, cooling, null, checker, tooltip, false);
    }

    @ZenMethod
    public static void register(String id, int cooling, NCOFissionCoolerChecker checker, String tooltip,
            boolean neutronSource) {
        add(id, cooling, null, checker, tooltip, neutronSource);
    }

    @ZenMethod
    public static void register(String id, NCOFissionCoolerRate rate, NCOFissionCoolerChecker checker,
            String tooltip) {
        add(id, 0, rate, checker, tooltip, false);
    }

    @ZenMethod
    public static void requireCooler(String id) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("Cooler dependency ID is empty");
        REQUIRED_COOLERS.add(id);
    }

    private static void add(String id, int cooling, NCOFissionCoolerRate rate, NCOFissionCoolerChecker checker,
            String tooltip, boolean neutronSource) {
        if (id == null || !id.matches("[a-z0-9_.-]+") || id.equals("any")) {
            throw new IllegalArgumentException("Invalid fission cooler ID: " + id);
        }
        if (checker == null) throw new NullPointerException("checker");
        validateAvailableId(id);
        Definition definition = new Definition(id, cooling, rate, checker, tooltip, neutronSource);
        DEFINITIONS.put(id, definition);
        CTRegistration.INFO_LIST.add(new RegistrationInfo(definition));
        CraftTweakerAPI.logInfo("Registered scripted fission cooler " + id);
    }

    static Definition get(String id) {
        return DEFINITIONS.get(id);
    }

    public static boolean isNeutronSource(String id) {
        Definition definition = DEFINITIONS.get(id);
        return definition != null && definition.neutronSource;
    }

    public static boolean isRegistered(String id) {
        return DEFINITIONS.containsKey(id);
    }

    public static Long getDynamicCooling(TileSolidFissionSink sink, boolean simulate) {
        Definition definition = DEFINITIONS.get(sink.sinkType);
        if (definition == null || definition.rate == null) return null;
        if (!sink.isFunctional(simulate)) return 0L;
        try {
            return (long) definition.rate.getCooling(new IFissionCooler(sink, simulate, false));
        } catch (RuntimeException exception) {
            definition.logRateFailure(exception);
            return 0L;
        }
    }

    private static void validateReferences() {
        if (referencesValidated) return;
        referencesValidated = true;
        for (String id : REQUIRED_COOLERS) {
            if (!DEFINITIONS.containsKey(id) && !TileSolidFissionSink.DYN_RULE_ID_MAP.containsKey(id)
                    && !FissionPlacement.RULE_MAP.containsKey(id + "_sink")) {
                throw new IllegalStateException("Scripted fission cooler dependency is not registered: " + id);
            }
        }
    }

    private static void validateAvailableId(String id) {
        if (DEFINITIONS.containsKey(id)
                || TileSolidFissionSink.DYN_COOLING_RATE_MAP.containsKey(id)
                || TileSolidFissionSink.DYN_RULE_ID_MAP.containsKey(id)) {
            throw new IllegalArgumentException("Fission cooler ID is already in use: " + id);
        }
        requireFreeRule(id + "_sink");
        requireFreeBlockName(new ResourceLocation(Global.MOD_ID, "solid_fission_sink_" + id));
    }

    private static void requireFreeRule(String ruleId) {
        if (FissionPlacement.RULE_MAP.containsKey(ruleId)) {
            throw new IllegalArgumentException("Fission cooler rule is already in use: " + ruleId);
        }
    }

    private static void requireFreeBlockName(ResourceLocation name) {
        if (ForgeRegistries.BLOCKS.containsKey(name) || ForgeRegistries.ITEMS.containsKey(name)) {
            throw new IllegalArgumentException("Fission cooler registry name is already in use: " + name);
        }
    }

    static final class Definition {
        final String id;
        final int cooling;
        final NCOFissionCoolerRate rate;
        final NCOFissionCoolerChecker checker;
        final String tooltip;
        final boolean neutronSource;
        boolean rateFailureLogged;

        Definition(String id, int cooling, NCOFissionCoolerRate rate, NCOFissionCoolerChecker checker,
                String tooltip, boolean neutronSource) {
            this.id = id;
            this.cooling = cooling;
            this.rate = rate;
            this.checker = checker;
            this.tooltip = tooltip;
            this.neutronSource = neutronSource;
        }

        void logRateFailure(RuntimeException exception) {
            if (rateFailureLogged) return;
            rateFailureLogged = true;
            NCFissionTweaker.LOGGER.error("Scripted fission cooler rate {} failed", id, exception);
        }
    }

    private static final class RegistrationInfo extends CTRegistration.TileBlockRegistrationInfo {
        private final Definition definition;
        private final ScriptedCoolerRule rule;

        RegistrationInfo(Definition definition) {
            super(new Lazy<Block>(() -> NCBlocks.withName(Global.MOD_ID,
                    "solid_fission_sink_" + definition.id, new BlockSolidFissionSink() {
                        @Override
                        public TileEntity createNewTileEntity(World world, int metadata) {
                            return new TileSolidFissionSink(definition.id, definition.cooling,
                                    definition.id + "_sink");
                        }
                    })));
            this.definition = definition;
            rule = new ScriptedCoolerRule(definition.id, definition.checker);
        }

        @Override
        public void registerBlock() {
            String rate = definition.rate == null ? Integer.toString(definition.cooling)
                    : "50+(N1+N2)×5";
            String info = "散热速率：" + rate + " H/t";
            boolean hasConstraint = definition.tooltip != null && !definition.tooltip.isEmpty();
            String[] lines = hasConstraint ? new String[]{info, definition.tooltip} : new String[]{info};
            NCBlocks.registerBlock(block.get(), new NCItemBlock(block.get(),
                    new TextFormatting[]{TextFormatting.BLUE, TextFormatting.GRAY}, lines,
                    TextFormatting.GRAY, InfoHelper.NULL_ARRAY));
        }

        @Override
        public void init() {
            String ruleId = definition.id + "_sink";
            requireFreeRule(ruleId);
            TileSolidFissionSink.DYN_COOLING_RATE_MAP.put(definition.id, definition.cooling);
            TileSolidFissionSink.DYN_RULE_ID_MAP.put(definition.id, ruleId);
            FissionPlacement.RULE_MAP.put(ruleId, rule);
            FissionPlacement.recipe_handler.addRecipe(block.get(), ruleId);
        }

        @Override
        public void postInit() {
            validateReferences();
            FissionPlacement.TOOLTIP_MAP.remove(definition.id + "_sink");
        }
    }
}
