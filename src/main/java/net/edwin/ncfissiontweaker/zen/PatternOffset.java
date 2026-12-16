package net.edwin.ncfissiontweaker.zen;

import crafttweaker.annotations.ZenRegister;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenGetter;
import stanhebben.zenscript.annotations.ZenOperator;

import javax.annotation.Nullable;

@ZenRegister
@ZenClass("mods.nuclearcraft.PatternOffset")
public final class PatternOffset {
    private static final PatternOffset[] OFFSETS = new PatternOffset[EnumFacing.VALUES.length];

    static {
        for (EnumFacing facing : EnumFacing.VALUES) {
            OFFSETS[facing.ordinal()] = new PatternOffset(facing);
        }
    }

    private final EnumFacing facing;

    private PatternOffset(EnumFacing facing) {
        this.facing = facing;
    }

    @Nullable
    static PatternOffset between(BlockPos from, BlockPos to) {
        int x = to.getX() - from.getX();
        int y = to.getY() - from.getY();
        int z = to.getZ() - from.getZ();
        for (EnumFacing facing : EnumFacing.VALUES) {
            if (facing.getXOffset() == x && facing.getYOffset() == y && facing.getZOffset() == z) {
                return OFFSETS[facing.ordinal()];
            }
        }
        return null;
    }

    @ZenGetter("name")
    public String getName() {
        return facing.getName();
    }

    @ZenOperator(OperatorType.NOT)
    public PatternOffset opposite() {
        return OFFSETS[facing.getOpposite().ordinal()];
    }

    @ZenOperator(OperatorType.EQUALS)
    public boolean sameDirection(@Nullable PatternOffset other) {
        return this == other;
    }
}
