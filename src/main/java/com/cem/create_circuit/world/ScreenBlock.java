package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.net.Net;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Shows the terminal or pixel part of a board on the same network. Screens that form a full
 * rectangle join into one large picture.
 */
public final class ScreenBlock extends BaseEntityBlock implements BusNetwork.Conductor, IWrenchable {

    public static final MapCodec<ScreenBlock> CODEC = simpleCodec(ScreenBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final int MAX = 8;

    public ScreenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, Aim.around(context, context.getHorizontalDirection().getOpposite()));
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((Entity) be).serverTick();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        BusNetwork.changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        BusNetwork.changed(level, pos);
    }

    /** An empty hand switches to the next screen part on the network. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            e.controller().nextSource(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static final class Entity extends BlockEntity {
        /** Offset to the upper left block and size of the joined screen. */
        private BlockPos origin;
        private int columns = 1;
        private int rows = 1;
        private int source;
        private boolean pixels;
        private byte[] content = new byte[0];
        private byte[] sent = new byte[0];
        /** Text from a display link, in the layout of terminal memory; shown while no board supplies a picture. */
        private byte[] linked = new byte[0];
        private int age;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.SCREEN_ENTITY.get(), pos, state);
            origin = pos;
        }

        public boolean isController() {
            return origin.equals(worldPosition);
        }

        public Entity controller() {
            return level.getBlockEntity(origin) instanceof Entity e ? e : this;
        }

        public int columns() {
            return columns;
        }

        public int rows() {
            return rows;
        }

        public boolean pixels() {
            return pixels;
        }

        public byte[] content() {
            return content;
        }

        private boolean same(BlockPos p) {
            return level.isLoaded(p) && level.getBlockState(p) == getBlockState();
        }

        /** Finds the rectangle of equal screens around this one; anything irregular stays single. */
        private void join() {
            Direction right = Side.right(getBlockState().getValue(FACING), Direction.UP);
            int l = run(worldPosition, right.getOpposite());
            int u = run(worldPosition, Direction.UP);
            BlockPos corner = worldPosition.relative(right, -l).above(u);
            int w = run(corner, right) + 1;
            int h = run(corner, Direction.DOWN) + 1;
            boolean full = w <= MAX && h <= MAX;
            // every row and column must have the same length, otherwise the group is not a rectangle
            for (int y = 0; y < h && full; y++) {
                BlockPos start = corner.below(y).relative(right, 0);
                full = same(start) && run(start, right) == w - 1 && run(start, right.getOpposite()) == 0;
            }
            for (int x = 0; x < w && full; x++) {
                BlockPos start = corner.relative(right, x);
                full = run(start, Direction.DOWN) == h - 1 && run(start, Direction.UP) == 0;
            }
            BlockPos o = full ? corner : worldPosition;
            int c = full ? w : 1;
            int r = full ? h : 1;
            if (!o.equals(origin) || c != columns || r != rows) {
                origin = o;
                columns = c;
                rows = r;
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }

        private int run(BlockPos from, Direction d) {
            int n = 0;
            while (n <= MAX && same(from.relative(d, n + 1))) {
                n++;
            }
            return n;
        }

        void serverTick() {
            if (age++ % 10 == 0) {
                join();
            }
            if (!isController() || age % 2 != 0) {
                return;
            }
            Sim.Cell cell = cell();
            byte[] now = cell == null ? linked : cell.memory();
            boolean px = cell != null && cell.type().equals("pixels");
            if (!Arrays.equals(now, sent) || px != pixels) {
                sent = now.clone();
                content = sent;
                pixels = px;
                Net.sendScreen(this);
            }
        }

        private List<Sim.Cell> sources() {
            List<Sim.Cell> all = new ArrayList<>();
            for (BoardRunner r : BusNetwork.at(level, worldPosition).runners(level)) {
                if (r.running()) {
                    all.addAll(r.screens());
                }
            }
            return all;
        }

        private Sim.Cell cell() {
            List<Sim.Cell> all = sources();
            return all.isEmpty() ? null : all.get(Math.floorMod(source, all.size()));
        }

        void nextSource(Player player) {
            List<Sim.Cell> all = sources();
            if (all.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.create_circuit.no_screen"), true);
                return;
            }
            source = Math.floorMod(source + 1, all.size());
            setChanged();
            String label = all.get(source).part().label;
            player.displayClientMessage(Component.translatable("message.create_circuit.screen_source",
                    source + 1, all.size(), label), true);
        }

        /** Replaces one line of the linked text. */
        public void print(int line, String text) {
            byte[] next = linked.length == 0 ? new byte[Sim.COLS * Sim.ROWS] : linked.clone();
            for (int x = 0; x < Sim.COLS; x++) {
                char c = x < text.length() ? text.charAt(x) : ' ';
                next[line * Sim.COLS + x] = (byte) (c < 32 || c > 255 ? '?' : c);
            }
            if (!Arrays.equals(next, linked)) {
                linked = next;
                setChanged();
            }
        }

        public void accept(boolean px, byte[] data) {
            pixels = px;
            content = data;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Source", source);
            tag.putByteArray("Linked", linked);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            source = tag.getInt("Source");
            linked = tag.getByteArray("Linked").length == Sim.COLS * Sim.ROWS ? tag.getByteArray("Linked") : new byte[0];
            if (tag.contains("Origin")) {
                origin = BlockPos.of(tag.getLong("Origin"));
                columns = Math.clamp(tag.getInt("Columns"), 1, MAX);
                rows = Math.clamp(tag.getInt("Rows"), 1, MAX);
                pixels = tag.getBoolean("Pixels");
                content = tag.getByteArray("Content");
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Origin", origin.asLong());
            tag.putInt("Columns", columns);
            tag.putInt("Rows", rows);
            tag.putBoolean("Pixels", pixels);
            tag.putByteArray("Content", content);
            return tag;
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
