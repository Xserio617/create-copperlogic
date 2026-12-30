package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.logic.Tuning;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Shows the terminal or pixel part of a board on the same network. Screens that form a full
 * rectangle join into one large picture.
 */
public final class ScreenBlock extends BaseEntityBlock implements BusNetwork.Conductor, IWrenchable {

    public static final MapCodec<ScreenBlock> CODEC = simpleCodec(ScreenBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Sides, as seen from the front, where the joined screen goes on; the others have a frame. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right"),
            UP = BlockStateProperties.UP, DOWN = BlockStateProperties.DOWN;
    /** Where a ribbon cable comes in from behind, as seen from the front; the socket is there. */
    public enum Cable implements StringRepresentable {
        NONE, DOWN, UP, LEFT, RIGHT, MIDDLE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Cable> CABLE = EnumProperty.create("cable", Cable.class);
    private static final int MAX = 8;

    public ScreenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(LEFT, false).setValue(RIGHT, false).setValue(UP, false).setValue(DOWN, false).setValue(CABLE, Cable.NONE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEFT, RIGHT, UP, DOWN, CABLE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return plugged(context.getLevel(), context.getClickedPos(),
                defaultBlockState().setValue(FACING, Aim.around(context, context.getHorizontalDirection().getOpposite())));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos from) {
        return side == state.getValue(FACING).getOpposite() ? plugged(level, pos, state) : state;
    }

    /** The same screen with its socket where the cable behind it lies. */
    private static BlockState plugged(LevelReader level, BlockPos pos, BlockState state) {
        Direction front = state.getValue(FACING);
        BlockState behind = level.getBlockState(pos.relative(front.getOpposite()));
        Cable at = Cable.NONE;
        if (behind.getBlock() instanceof CableBlock) {
            Direction lies = behind.getValue(CableBlock.SIDE);
            at = lies == Direction.DOWN ? Cable.DOWN : lies == Direction.UP ? Cable.UP : lies == front ? Cable.NONE
                    : lies == front.getOpposite() ? Cable.MIDDLE : lies == Side.right(front, Direction.UP) ? Cable.RIGHT : Cable.LEFT;
        }
        return state.setValue(CABLE, at);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        return mirror == Mirror.NONE ? turned : turned.setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT))
                .setValue(CABLE, switch (state.getValue(CABLE)) {
                    case LEFT -> Cable.RIGHT;
                    case RIGHT -> Cable.LEFT;
                    default -> state.getValue(CABLE);
                });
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
        if (!alike(state, old)) {
            BusNetwork.changed(level, pos);
            touched(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        super.onRemove(state, level, pos, now, moved);
        if (!alike(state, now)) {
            BusNetwork.changed(level, pos);
            touched(level, pos);
        }
    }

    /** Screens that can join: only the frame may differ. */
    private static boolean alike(BlockState a, BlockState b) {
        return a.is(b.getBlock()) && a.getValue(FACING) == b.getValue(FACING);
    }

    /** All screens connected to this place look for their rectangle again in the next tick. */
    private static void touched(Level level, BlockPos pos) {
        if (level.isClientSide) {
            return;
        }
        Set<BlockPos> seen = new HashSet<>(Set.of(pos));
        ArrayDeque<BlockPos> open = new ArrayDeque<>(seen);
        while (!open.isEmpty() && seen.size() < 4 * MAX * MAX) {
            BlockPos at = open.remove();
            for (Direction d : Direction.values()) {
                BlockPos p = at.relative(d);
                if (level.isLoaded(p) && level.getBlockEntity(p) instanceof Entity e && seen.add(p)) {
                    e.check = true;
                    open.add(p);
                }
            }
        }
    }

    /** An empty hand switches to the next screen part on the network; while sneaking it opens the program behind the picture. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            if (player.isShiftKeyDown() && player instanceof ServerPlayer sp) {
                e.controller().openProgram(sp, pos);
            } else {
                e.controller().nextSource(player);
            }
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
        private boolean check = true;
        /** Where the picture comes from; looked up again now and then, as the network may have changed. */
        private BoardRunner runner;
        private Sim.Cell cell;
        private int[] lit = new int[0];
        private byte[] litFrom;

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

        /** The middle of the glass of the joined screen; call it on the controller. */
        public Vec3 middle() {
            Direction front = getBlockState().getValue(FACING);
            Direction right = Side.right(front, Direction.UP);
            return Vec3.atCenterOf(worldPosition).relative(front, 0.5).relative(right, (columns - 1) / 2.0).add(0, (1 - rows) / 2.0, 0);
        }

        public boolean pixels() {
            return pixels;
        }

        public byte[] content() {
            return content;
        }

        private boolean same(BlockPos p) {
            return level.isLoaded(p) && alike(level.getBlockState(p), getBlockState());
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
            int x = l, y = u;
            BlockState framed = plugged(level, worldPosition, getBlockState()).setValue(LEFT, full && x > 0).setValue(RIGHT, full && x < w - 1)
                    .setValue(UP, full && y > 0).setValue(DOWN, full && y < h - 1);
            if (framed != getBlockState()) {
                level.setBlock(worldPosition, framed, UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
            }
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
            // changes are noticed at once; the slow check is for chunks that were loaded later
            if (check || age % 40 == 0) {
                check = false;
                join();
            }
            age++;
            if (!isController()) {
                return;
            }
            if (age % 5 == 0 || cell != null && !(runner.running() && runner.screens().contains(cell))) {
                find();
            }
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

        private void find() {
            List<Sim.Cell> all = sources();
            cell = all.isEmpty() ? null : all.get(Math.floorMod(source, all.size()));
            runner = null;
            if (cell != null) {
                for (BoardRunner r : BusNetwork.at(level, worldPosition).runners(level)) {
                    if (r.screens().contains(cell)) {
                        runner = r;
                    }
                }
            }
            if (runner == null) {
                cell = null;
            }
        }

        /** The lit pixels as few rectangles, each as x, y, width and height in one byte each. */
        public int[] lit() {
            if (litFrom != content) {
                litFrom = content;
                lit = content.length < Sim.PIXELS * Sim.PIXELS / 8 ? new int[0] : Sim.rectangles(content);
            }
            return lit;
        }

        /** Whether a board is on the network of this screen; call it on the controller. */
        public boolean reaches(BlockPos board) {
            return BusNetwork.at(level, worldPosition).runners(level).stream().anyMatch(r -> r.host().pos().equals(board));
        }

        /** Opens the processor that draws the picture, or else the first one on the network. */
        void openProgram(ServerPlayer player, BlockPos clicked) {
            find();
            List<BoardRunner> all = new ArrayList<>(BusNetwork.at(level, worldPosition).runners(level));
            if (runner != null) {
                all.remove(runner);
                all.addFirst(runner);
            }
            for (BoardRunner r : all) {
                Design d = r.design();
                int program = d == null ? -1 : Tuning.program(d, DesignLibrary.get(player.server).netlist(r.ref().id()),
                        r == runner && r.sim().cell(cell.top()) == cell ? cell.top() : -1);
                if (program >= 0 && level.getBlockEntity(r.host().pos()) instanceof CircuitHostEntity) {
                    Net.openProgram(player, clicked, r, program);
                    return;
                }
            }
            player.displayClientMessage(Component.translatable("message.create_circuit.no_program"), true);
        }

        void nextSource(Player player) {
            List<Sim.Cell> all = sources();
            if (all.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.create_circuit.no_screen"), true);
                return;
            }
            source = Math.floorMod(source + 1, all.size());
            find();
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
