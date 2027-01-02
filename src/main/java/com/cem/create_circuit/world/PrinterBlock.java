package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.cem.create_circuit.logic.PrintSize;
import com.cem.create_circuit.net.Net;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

import java.io.IOException;
import java.util.List;

public final class PrinterBlock extends ElectricBlock implements IWrenchable {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public PrinterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof Entity e) {
            e.spill();
        }
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.PAPER)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            int n = e.feed(stack.getCount());
            stack.consume(n, player);
            player.displayClientMessage(Component.translatable("message.create_circuit.printer.paper", e.paper, Entity.ROOM), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof Entity e) {
            Net.openPrinter(sp, pos, e.paper);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((Entity) be).serverTick();
    }

    public static final class Entity extends Base {
        public static final int LOWEST_VOLTS = 20, ROOM = 64, TICKS_PER_SHEET = 60;

        private static final double BUSY = 96, IDLE = 1152;

        private int paper;
        private Print job;
        private int sheets;
        private int done;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.PRINTER_ENTITY.get(), pos, state);
        }

        public int paper() {
            return paper;
        }

        public boolean busy() {
            return job != null;
        }

        public int progress() {
            return job == null ? -1 : Math.clamp(done * 100 / Math.max(1, sheets * TICKS_PER_SHEET), 0, 100);
        }

        private void sync() {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }

        public IItemHandler items() {
            return new IItemHandler() {
                @Override
                public int getSlots() {
                    return 1;
                }

                @Override
                public ItemStack getStackInSlot(int slot) {
                    return paper > 0 ? new ItemStack(Items.PAPER, paper) : ItemStack.EMPTY;
                }

                @Override
                public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                    if (stack.isEmpty() || !stack.is(Items.PAPER)) {
                        return stack;
                    }
                    int take = Math.clamp(stack.getCount(), 0, ROOM - paper);
                    if (take == 0) {
                        return stack;
                    }
                    if (!simulate) {
                        feed(take);
                    }
                    return stack.copyWithCount(stack.getCount() - take);
                }

                @Override
                public ItemStack extractItem(int slot, int amount, boolean simulate) {
                    return ItemStack.EMPTY;
                }

                @Override
                public int getSlotLimit(int slot) {
                    return ROOM;
                }

                @Override
                public boolean isItemValid(int slot, ItemStack stack) {
                    return stack.is(Items.PAPER);
                }
            };
        }

        public int feed(int count) {
            int n = Math.clamp(count, 0, ROOM - paper);
            if (n > 0) {
                paper += n;
                sync();
            }
            return n;
        }

        public String print(byte[] jpeg, int scale) throws IOException {
            int[] size = Pictures.size(jpeg);
            int need = PrintSize.paper(scale);
            if (size == null) {
                return "bad_picture";
            } else if (busy()) {
                return "busy";
            } else if (!powered()) {
                return "no_power";
            } else if (paper < need) {
                return "no_paper";
            }
            String id = Pictures.add(level.getServer(), jpeg);
            if (id == null) {
                return "full";
            }
            PrintSize blocks = PrintSize.of(size[0], size[1]).times(scale);
            job = new Print(id, blocks.width(), blocks.height());
            sheets = need;
            paper -= need;
            done = 0;
            sync();
            return "started";
        }

        void serverTick() {
            if (job == null || !powered()) {
                return;
            }
            if (done % 20 == 0) {
                level.playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.6f, 0.7f);
            }
            if (++done >= sheets * TICKS_PER_SHEET) {
                ItemStack stack = new ItemStack(Reg.PRINT.get());
                stack.set(Reg.PRINTED.get(), job);
                Vec3 out = Vec3.atCenterOf(worldPosition).relative(getBlockState().getValue(FACING), 0.7);
                ItemEntity item = new ItemEntity(level, out.x, out.y, out.z, stack);
                item.setDeltaMovement(Vec3.atLowerCornerOf(getBlockState().getValue(FACING).getNormal()).scale(0.1));
                level.addFreshEntity(item);
                job = null;
                sync();
            } else if (done % 10 == 0) {
                sync();
            } else {
                setChanged();
            }
        }

        void spill() {
            int n = paper + (job == null ? 0 : sheets);
            paper = 0;
            job = null;
            if (n > 0 && !level.isClientSide) {
                while (n > 0) {
                    int part = Math.min(n, 64);
                    popResource(level, worldPosition, new ItemStack(Items.PAPER, part));
                    n -= part;
                }
            }
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return Electric.spin(new Vec3(index == 0 ? 5 / 16.0 : 11 / 16.0, 5 / 16.0, 14 / 16.0), state.getValue(FACING));
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.LOW_VOLTAGE;
        }

        private double ohms() {
            return busy() ? BUSY : IDLE;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            grid.resistor(node[0], node[1], ohms());
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = Math.abs(grid.seen(node[0], node[1]));
            ports().measure(volts, volts / ohms(), volts * volts / ohms());
            ports().share(powered());
        }

        public boolean powered() {
            return voltage() >= LOWEST_VOLTS;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("message.create_circuit.printer.paper", paper, ROOM).withStyle(ChatFormatting.GRAY));
            if (busy()) {
                line(tooltip, Component.translatable("goggles.create_circuit.printer.printing", progress()).withStyle(ChatFormatting.GOLD));
            }
            if (!powered()) {
                line(tooltip, Component.translatable("goggles.create_circuit.printer.weak", LOWEST_VOLTS).withStyle(ChatFormatting.GRAY));
            }
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Paper", paper);
            if (job != null) {
                tag.putString("Picture", job.id());
                tag.putInt("Width", job.width());
                tag.putInt("Height", job.height());
                tag.putInt("Sheets", sheets);
                tag.putInt("Done", done);
            }
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            paper = Math.clamp(tag.getInt("Paper"), 0, ROOM);
            job = tag.contains("Picture") ? new Print(tag.getString("Picture"), tag.getInt("Width"), tag.getInt("Height")) : null;
            sheets = Math.clamp(tag.getInt("Sheets"), 1, PrintSize.LARGEST);
            done = tag.getInt("Done");
        }
    }
}
