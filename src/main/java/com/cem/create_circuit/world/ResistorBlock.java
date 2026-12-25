package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.cem.create_circuit.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** A resistor as in a kit of parts, only a block in size: its value is on the rings and written below them. */
public final class ResistorBlock extends ElectricBlock.Lying {

    /** So much heat it gives off for ever. */
    public static final double MAX_WATTS = 500;

    public ResistorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            Net.client.openResistor(pos, e.code());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Part {
        private ColorCode code = ColorCode.DEFAULT;
        private int element;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.RESISTOR_ENTITY.get(), pos, state);
        }

        public ColorCode code() {
            return code;
        }

        public void setCode(ColorCode code) {
            this.code = code;
            Ports.changed(this);
        }

        /** For the W scenes, which have no server to ask. */
        public void show(ColorCode code) {
            this.code = code;
        }

        @Override
        public String label(boolean back) {
            return code.toString();
        }

        @Override
        public boolean polar() {
            return false;
        }

        /** The voltage at which it gets as hot as it may. */
        @Override
        public double maxVolts(int terminal) {
            return Math.min(PowerMath.HIGH_VOLTAGE, Math.sqrt(MAX_WATTS * code.ohms()));
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            element = grid.resistor(node[0], node[1], code.ohms());
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = Math.abs(grid.seen(node[0], node[1])), amps = grid.heatingAmps(element);
            ports().measure(volts, amps, volts * amps);
            ports().share();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Code", code.pack());
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            ColorCode before = code;
            code = ColorCode.unpack(tag.getInt("Code"));
            if (level != null && level.isClientSide && !code.equals(before)) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE); // the rings are part of the model
            }
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.literal(code.toString()).withStyle(ChatFormatting.GOLD));
            line(tooltip, Component.translatable("goggles.create_circuit.resistor.heat", Math.round(ports().watts()), (int) MAX_WATTS)
                    .withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
