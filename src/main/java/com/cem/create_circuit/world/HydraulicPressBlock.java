package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlock;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Create's Press on wires: ten items with one stroke, for ten times the stress. */
public final class HydraulicPressBlock extends MechanicalPressBlock {

    /** Items, or recipes in a basin, with one stroke. */
    public static final int BATCH = 10;
    /** Create's Press needs 8 for each RPM. */
    public static final double STRESS = 8 * 10;

    public HydraulicPressBlock(Properties properties) {
        super(properties);
    }

    /** The terminals point away from the player and the speed towards them. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, Aim.around(context, context.getHorizontalDirection().getOpposite()).getOpposite());
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return false;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        PowerGrids.removed(state, level, pos, now, moved);
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public BlockEntityType<? extends MechanicalPressBlockEntity> getBlockEntityType() {
        return Reg.HYDRAULIC_PRESS_ENTITY.get();
    }

    public static final class Entity extends MechanicalPressBlockEntity implements ElectricMachine {
        /** Made in {@link #addBehaviours}, which the constructor above this one calls. */
        private ElectricDrive drive;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.HYDRAULIC_PRESS_ENTITY.get(), pos, state);
        }

        @Override
        public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
            super.addBehaviours(behaviours);
            drive = new ElectricDrive(this, STRESS);
            drive.addTo(behaviours, new DriveSlot(9, (state, side) -> side == state.getValue(HORIZONTAL_FACING).getOpposite()));
        }

        @Override
        public ElectricDrive drive() {
            return drive;
        }

        @Override
        public boolean busy() {
            return pressingBehaviour.running;
        }

        @Override
        public void tick() {
            int before = pressingBehaviour.runningTicks;
            super.tick();
            int now = pressingBehaviour.runningTicks, down = PressingBehaviour.CYCLE / 2;
            if (!level.isClientSide && pressingBehaviour.running && before < down && now >= down) {
                level.playSound(null, worldPosition.below(), Reg.SOUND_PRESS.get(), SoundSource.BLOCKS, 1, 0.94f + level.random.nextFloat() * 0.12f);
            }
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return Electric.spin(new Vec3(index == 0 ? 4.5 / 16 : 11.5 / 16, 9 / 16.0, -1 / 16.0), state.getValue(HORIZONTAL_FACING));
        }

        @Override
        protected void applyBasinRecipe() {
            for (int i = 0; i < BATCH && (i == 0 || matchBasinRecipe(currentRecipe)); i++) {
                super.applyBasinRecipe();
            }
        }

        @Override
        public boolean tryProcessInWorld(ItemEntity item, boolean simulate) {
            if (simulate || canProcessInBulk()) {
                return super.tryProcessInWorld(item, simulate);
            }
            ItemStack shown = item.getItem().copyWithCount(1);
            boolean pressed = false;
            for (int left = Math.min(BATCH, item.getItem().getCount()); left > 0 && super.tryProcessInWorld(item, false); left--) {
                pressed = true;
            }
            show(shown);
            return pressed;
        }

        /** On a belt or depot. Create takes the last item off the stack itself, or the whole stack if only one is left. */
        @Override
        public boolean tryProcessOnBelt(TransportedItemStack input, List<ItemStack> out, boolean simulate) {
            if (simulate || canProcessInBulk()) {
                return super.tryProcessOnBelt(input, out, simulate);
            }
            ItemStack shown = input.stack.copyWithCount(1);
            int count = Math.min(BATCH, input.stack.getCount());
            for (int i = 0; i < count; i++) {
                List<ItemStack> one = new ArrayList<>();
                if (!super.tryProcessOnBelt(input, one, false)) {
                    return false;
                }
                one.forEach(stack -> ItemHelper.addToList(stack, out));
            }
            input.stack.shrink(count - 1);
            show(shown);
            return true;
        }

        /** Crumbs of one item are enough. */
        private void show(ItemStack stack) {
            pressingBehaviour.particleItems.clear();
            pressingBehaviour.particleItems.add(stack);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            PowerGrids.join(this);
        }

        @Override
        public float getTheoreticalSpeed() {
            return drive.rpm();
        }

        @Override
        protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.write(tag, registries, clientPacket);
            drive.write(tag);
        }

        @Override
        protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            drive.read(tag);
            super.read(tag, registries, clientPacket);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            drive.tooltip(tooltip);
            return true;
        }
    }
}
