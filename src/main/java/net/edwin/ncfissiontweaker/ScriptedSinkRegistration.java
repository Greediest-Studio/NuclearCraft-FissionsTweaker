package net.edwin.ncfissiontweaker;

import com.google.common.collect.ImmutableSet;
import crafttweaker.CraftTweakerAPI;
import nc.Global;
import nc.NCInfo;
import nc.block.fission.BlockSolidFissionSink;
import nc.block.item.NCItemBlock;
import nc.init.NCBlocks;
import nc.integration.crafttweaker.CTRegistration;
import nc.multiblock.fission.FissionPlacement;
import nc.tile.fission.TileSolidFissionSink;
import nc.util.InfoHelper;
import nc.util.Lazy;
import net.edwin.ncfissiontweaker.zen.NCOFissionChecker;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class ScriptedSinkRegistration extends CTRegistration.TileBlockRegistrationInfo {
    // CraftTweaker can register sinks before NCO loads the config used by its heat sink enums.
    private static final Set<String> BUILTIN_SINK_IDS = ImmutableSet.of(
            "water", "iron", "redstone", "quartz", "obsidian", "nether_brick", "glowstone", "lapis",
            "gold", "prismarine", "slime", "end_stone", "purpur", "diamond", "emerald", "copper",
            "tin", "lead", "boron", "lithium", "magnesium", "manganese", "aluminum", "silver",
            "fluorite", "villiaumite", "carobbiite", "arsenic", "liquid_nitrogen", "liquid_helium",
            "enderium", "cryotheum");

    private final String id;
    private final int cooling;
    private final String tooltip;
    private final ScriptedSinkRule rule;

    private ScriptedSinkRegistration(String id, int cooling, NCOFissionChecker checker, String tooltip) {
        super(new Lazy<Block>(() -> NCBlocks.withName(Global.MOD_ID, "solid_fission_sink_" + id,
                new BlockSolidFissionSink() {
                    @Override
                    public TileEntity createNewTileEntity(World world, int metadata) {
                        return new TileSolidFissionSink(id, cooling, id + "_sink");
                    }
                })));
        this.id = id;
        this.cooling = cooling;
        this.tooltip = tooltip;
        this.rule = new ScriptedSinkRule(id, checker);
    }

    public static void register(String id, int cooling, NCOFissionChecker checker, String tooltip) {
        if (id == null || !id.matches("[a-z0-9_.-]+") || id.equals("any")) {
            throw new IllegalArgumentException("Invalid fission sink ID: " + id);
        }
        Objects.requireNonNull(checker, "checker");
        validateAvailableId(id);
        CTRegistration.INFO_LIST.add(new ScriptedSinkRegistration(id, cooling, checker, tooltip));
        CraftTweakerAPI.logInfo("Registered scripted fission heat sink " + id + " (" + cooling + " H/t)");
    }

    @Override
    public void registerBlock() {
        Block sink = block.get();
        requireFreeBlockName(sink.getRegistryName());
        NCBlocks.registerBlock(sink, new NCItemBlock(sink, TextFormatting.BLUE,
                NCInfo.coolingRateInfo(cooling, "solid_fission_sink"), TextFormatting.AQUA, InfoHelper.NULL_ARRAY));
    }

    @Override
    public void init() {
        String ruleId = id + "_sink";
        requireFreeRule(id, ruleId);
        TileSolidFissionSink.DYN_COOLING_RATE_MAP.put(id, cooling);
        TileSolidFissionSink.DYN_RULE_ID_MAP.put(id, ruleId);
        FissionPlacement.RULE_MAP.put(ruleId, rule);
        FissionPlacement.recipe_handler.addRecipe(block.get(), ruleId);
    }

    public static void validateAvailableId(String id) {
        if (id != null && BUILTIN_SINK_IDS.contains(id.toLowerCase(Locale.ROOT))) throw duplicateId(id);
        for (CTRegistration.RegistrationInfo entry : CTRegistration.INFO_LIST) {
            if (entry instanceof ScriptedSinkRegistration
                    && ((ScriptedSinkRegistration) entry).id.equalsIgnoreCase(id)) {
                throw duplicateId(id);
            }
            if (entry instanceof CTRegistration.FissionSinkRegistrationInfo
                    && ((CTRegistration.FissionSinkRegistrationInfo) entry).sinkID.equalsIgnoreCase(id)) {
                throw duplicateId(id);
            }
        }
        requireFreeRule(id, id + "_sink");
        requireFreeBlockName(new ResourceLocation(Global.MOD_ID, "solid_fission_sink_" + id));
    }

    private static void requireFreeRule(String id, String ruleId) {
        if (FissionPlacement.RULE_MAP.containsKey(ruleId)
                || TileSolidFissionSink.DYN_RULE_ID_MAP.containsKey(id)
                || TileSolidFissionSink.DYN_COOLING_RATE_MAP.containsKey(id)) {
            throw duplicateId(id);
        }
    }

    private static void requireFreeBlockName(ResourceLocation name) {
        if (ForgeRegistries.BLOCKS.containsKey(name) || ForgeRegistries.ITEMS.containsKey(name)) {
            throw new IllegalArgumentException("Fission sink registry name is already in use: " + name);
        }
    }

    private static IllegalArgumentException duplicateId(String id) {
        return new IllegalArgumentException("Fission sink ID is already in use: " + id);
    }

    @Override
    public void postInit() {
        // NCO builds its placement tooltips before this registration callback.
        String ruleId = id + "_sink";
        if (tooltip != null && !tooltip.isEmpty()) {
            FissionPlacement.TOOLTIP_MAP.put(ruleId, tooltip);
        } else {
            FissionPlacement.TOOLTIP_MAP.remove(ruleId);
        }
    }
}
