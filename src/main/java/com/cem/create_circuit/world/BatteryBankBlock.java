package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Stores FE at a steady voltage. Blocks set side by side grow together like Create's tanks. Wires hang on
 * the two posts of the whole battery; blocks right next to it, like a rack or the cable of another mod,
 * are served with FE as well, so it is also the bridge between the two.
 */
public final class BatteryBankBlock extends ElectricBlock implements IWrenchable {

    /**
     * @param capacity FE in one block
     * @param nominal  volts when half full
     * @param limit    volts it stands
     * @param width    largest width
     * @param height   largest height, only for batteries wider than one block
     * @param endless  always full: gives and takes whatever is asked for, at the nominal voltage
     */
    public record Kind(int capacity, double nominal, double limit, int width, int height, boolean endless, Supplier<BlockEntityType<Entity>> type) {
    }

    public static final Kind WORKSHOP = new Kind(250_000, PowerMath.NOMINAL, PowerMath.LOW_VOLTAGE, 2, 2, false, () -> Reg.BATTERY_ENTITY.get());
    public static final Kind INDUSTRIAL = new Kind(1_000_000, 240, PowerMath.RECTIFIER_VOLTAGE, 3, 8, false, () -> Reg.INDUSTRIAL_BATTERY_ENTITY.get());
    public static final Kind CREATIVE = new Kind(WORKSHOP.capacity, PowerMath.NOMINAL, PowerMath.LOW_VOLTAGE, 2, 2, true, () -> Reg.CREATIVE_BATTERY_ENTITY.get());

    /** Whether the battery goes on in a direction. */
    private static final Map<Direction, BooleanProperty> JOINED = PipeBlock.PROPERTY_BY_DIRECTION;
    public static final BooleanProperty TERMINALS = BooleanProperty.create("terminals");

    public final Kind kind;

    public BatteryBankBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        BlockState state = defaultBlockState().setValue(TERMINALS, true).setValue(Pose.TURN, 0);
        for (BooleanProperty side : JOINED.values()) {
            state = state.setValue(side, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        JOINED.values().forEach(builder::add);
        builder.add(TERMINALS, Pose.TURN);
    }

    /** The terminals look at the player. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction look = Aim.around(context, context.getHorizontalDirection().getOpposite());
        return defaultBlockState().setValue(Pose.TURN, Pose.turn(Direction.UP, look));
    }

    /** Turns the terminals, wherever on the battery the Wrench clicks. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide && Electric.at(level, context.getClickedPos()) instanceof Entity posts) {
            level.setBlockAndUpdate(posts.getBlockPos(), posts.getBlockState().cycle(Pose.TURN));
            IWrenchable.playRotateSound(level, posts.getBlockPos());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(Pose.TURN, Pose.turn(Direction.UP, rotation.rotate(Pose.front(Direction.UP, state.getValue(Pose.TURN)))));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Entity e) {
            e.grow();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            e.leave();
        }
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Entity e ? e.batteryPercent() * 15 / 100 : 0;
    }

    private static boolean inside(BlockPos offset, int width, int height) {
        return Math.min(offset.getX(), Math.min(offset.getY(), offset.getZ())) >= 0
                && offset.getX() < width && offset.getZ() < width && offset.getY() < height;
    }

    private static boolean posts(BlockPos offset, int height) {
        return offset.getX() == 0 && offset.getZ() == 0 && offset.getY() == height - 1;
    }

    /** How one block of a battery looks. */
    public static BlockState part(BlockState state, BlockPos offset, int width, int height) {
        for (Direction d : Direction.values()) {
            state = state.setValue(JOINED.get(d), inside(offset.relative(d), width, height));
        }
        return state.setValue(TERMINALS, posts(offset, height));
    }

    /** Whether two neighbours belong to one battery, so that a contraption takes all of it. */
    public static boolean oneBattery(Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof Entity a && level.getBlockEntity(pos.relative(side)) instanceof Entity b
                && a.kind == b.kind && a.getController().equals(b.getController());
    }

    /** The block in the corner with the smallest coordinates keeps the FE; the one on top of its column has the posts. */
    public static final class Entity extends Base implements IMultiBlockEntityContainer {
        private static final int MAX_IO = 2_000;
        private static final double OHMS = 0.2, ENDLESS_OHMS = 0.001;
        /** Ticks between two looks whether all parts are still there. */
        private static final int CHECK = 100;

        /** FE of the whole battery, seen from any of its blocks. */
        private final class Store implements IEnergyStorage {
            private int move(int fe, boolean simulate) {
                Entity c = main();
                if (kind.endless) {
                    if (!simulate) {
                        c.handed += fe;
                    }
                    return Math.abs(fe);
                }
                int moved = Math.clamp(fe, -Math.min(c.energy, c.maxIo()), Math.min(Math.max(0, c.capacity() - c.energy), c.maxIo()));
                if (!simulate) {
                    c.energy += moved;
                }
                return Math.abs(moved);
            }

            @Override
            public int receiveEnergy(int max, boolean simulate) {
                return move(Math.max(0, max), simulate);
            }

            @Override
            public int extractEnergy(int max, boolean simulate) {
                return move(-Math.max(0, max), simulate);
            }

            @Override
            public int getEnergyStored() {
                return kind.endless ? Integer.MAX_VALUE : main().energy;
            }

            @Override
            public int getMaxEnergyStored() {
                return kind.endless ? Integer.MAX_VALUE : main().capacity();
            }

            @Override
            public boolean canExtract() {
                return true;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        }

        private final Kind kind;
        private final Store store = new Store();
        /** From the main block to this one. */
        private BlockPos offset = BlockPos.ZERO;
        private int width = 1, height = 1;

        // only used in the main block
        private int energy;
        private boolean outputEnabled = true;
        private double rest; // part of an FE that is left over
        private int lastEnergy;
        private int netFlow;
        private long handed; // FE an endless battery got without wires in this tick, less than 0 if it gave
        private int shownPercent = -1;
        /** Gets alternating current, which moves back and forth and stores nothing. */
        private boolean wrong;

        private int element = -1;

        public Entity(BlockPos pos, BlockState state) {
            super(((BatteryBankBlock) state.getBlock()).kind.type.get(), pos, state);
            kind = ((BatteryBankBlock) state.getBlock()).kind;
            energy = kind.endless ? kind.capacity : 0;
        }

        public IEnergyStorage energy() {
            return store;
        }

        public void setEnergy(int fe) {
            Entity c = main();
            if (kind.endless) {
                return;
            }
            c.energy = Math.clamp(fe, 0, c.capacity());
            c.lastEnergy = c.energy;
            c.setChanged();
        }

        // growing together

        /** The block that keeps the FE; this one while the other is not loaded. */
        private Entity main() {
            Entity c = controller();
            return c == null ? this : c;
        }

        private Entity controller() {
            return isController() || level == null ? this
                    : level.isLoaded(getController()) && level.getBlockEntity(getController()) instanceof Entity e && e.kind == kind && e.isController() ? e : null;
        }

        /** The block with the posts. */
        @Override
        public BlockEntity wiring() {
            BlockPos at = getController().above(height - 1);
            return !hasTerminals() && level.isLoaded(at) && level.getBlockEntity(at) instanceof Entity e && e.kind == kind ? e : this;
        }

        private boolean hasTerminals() {
            return posts(offset, height);
        }

        public int blocks() {
            return width * width * height;
        }

        private int capacity() {
            return kind.capacity * blocks();
        }

        private int maxIo() {
            return MAX_IO * blocks();
        }

        /** Loaded blocks of this battery; asked of the main block. */
        private List<Entity> parts() {
            List<Entity> out = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(worldPosition, worldPosition.offset(width - 1, height - 1, width - 1))) {
                if (level.isLoaded(p) && level.getBlockEntity(p) instanceof Entity e && e.kind == kind && e.getController().equals(worldPosition)) {
                    out.add(e);
                }
            }
            return out;
        }

        void grow() {
            if (controller() == null) {
                single();
            }
            ConnectivityHandler.formMulti(this);
        }

        /** Before this block goes: the others share the FE and look for a new shape. */
        void leave() {
            Entity c = controller();
            if (c != null && c.blocks() > 1) {
                c.split();
            }
        }

        private void split() {
            List<Entity> parts = parts();
            int share = energy / Math.max(1, parts.size());
            for (Entity e : parts) {
                e.single();
                e.setEnergy(share);
                level.scheduleTick(e.worldPosition, e.getBlockState().getBlock(), 1);
            }
        }

        private void single() {
            offset = BlockPos.ZERO;
            width = height = 1;
            notifyMultiUpdated();
        }

        /** Blocks can vanish without a word, for instance by a command. */
        private void check() {
            for (BlockPos p : BlockPos.betweenClosed(worldPosition, worldPosition.offset(width - 1, height - 1, width - 1))) {
                if (level.isLoaded(p) && !(level.getBlockEntity(p) instanceof Entity e && e.kind == kind && e.getController().equals(worldPosition))) {
                    split();
                    return;
                }
            }
        }

        @Override
        public BlockPos getController() {
            return worldPosition.subtract(offset);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends BlockEntity & IMultiBlockEntityContainer> T getControllerBE() {
            return (T) controller();
        }

        @Override
        public boolean isController() {
            return offset.equals(BlockPos.ZERO);
        }

        @Override
        public void setController(BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof Entity to && to != this) {
                // its size is only set after all blocks have come, so this may be more than it holds right now
                if (!kind.endless) {
                    to.energy += energy;
                    energy = 0;
                }
            }
            offset = worldPosition.subtract(pos);
        }

        /** Create takes a battery apart block by block, the main one first. */
        @Override
        public void removeController(boolean keepContents) {
            if (isController() && blocks() > 1 && !kind.endless) {
                List<Entity> parts = parts();
                int share = energy / Math.max(1, parts.size()), over = energy - share * parts.size();
                parts.forEach(e -> e.energy = share);
                energy += over;
            }
            single();
        }

        @Override
        public BlockPos getLastKnownPos() {
            return worldPosition;
        }

        @Override
        public void preventConnectivityUpdate() {
        }

        /** Shows the parts of the model that are on the outside. */
        @Override
        public void notifyMultiUpdated() {
            if (level.isClientSide) {
                return;
            }
            if (!hasTerminals() && !ports().links().isEmpty()) {
                PowerGrids.strip(this, -1);
            }
            BlockState now = level.getBlockState(worldPosition);
            if (now.is(getBlockState().getBlock())) {
                BlockState state = part(now, offset, width, height);
                level.setBlock(worldPosition, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
                Ports.changed(this);
            }
            level.invalidateCapabilities(worldPosition);
            PowerGrids.changed(level);
        }

        @Override
        public Direction.Axis getMainConnectionAxis() {
            return Direction.Axis.Y;
        }

        @Override
        public int getMaxLength(Direction.Axis axis, int width) {
            return width == 1 ? 1 : kind.height;
        }

        @Override
        public int getMaxWidth() {
            return kind.width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public void setHeight(int height) {
            this.height = height;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public void setWidth(int width) {
            this.width = width;
        }

        // electricity

        @Override
        public int terminals() {
            return hasTerminals() ? 2 : 0;
        }

        @Override
        public double maxVolts(int terminal) {
            return kind.limit;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return Electric.spin(new Vec3(index == 0 ? 4.75 / 16 : 11.25 / 16, kind == INDUSTRIAL ? 19.5 / 16 : 1, 4.75 / 16),
                    Pose.front(Direction.UP, state.getValue(Pose.TURN)));
        }

        /** 44 V when nearly empty and 52 V when full, or as much more as the nominal voltage is higher. */
        private double emf() {
            return kind.endless ? kind.nominal : kind.nominal * (11 + 2.0 * energy / capacity()) / 12;
        }

        @Override
        public int voltage() {
            Entity c = main();
            return !c.outputEnabled || c.energy == 0 ? 0 : level != null && level.isClientSide
                    ? Math.round(((Electric) wiring()).ports().volts()) : (int) Math.round(c.emf());
        }

        @Override
        public int powerWatts() {
            return Math.abs(main().netFlow);
        }

        @Override
        public int batteryPercent() {
            Entity c = main();
            return kind.endless ? 100 : (int) (c.energy * 100L / c.capacity());
        }

        @Override
        public void setRemoteControl(boolean on) {
            Entity c = main();
            if (c.outputEnabled != on) {
                c.outputEnabled = on;
                c.setChanged();
            }
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            Entity c = main();
            boolean out = c.outputEnabled && c.energy > 0;
            boolean in = kind.endless || c.energy < c.capacity();
            element = !out && !in ? -1 : grid.source(node[0], node[1], c.emf(), kind.endless ? ENDLESS_OHMS : OHMS / blocks(),
                    out ? in ? Grid.Flow.BOTH : Grid.Flow.OUT : Grid.Flow.IN);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double amps = element < 0 ? 0 : grid.amps(element);
            double volts = grid.volts(node[0], node[1]);
            ports().measure(ports().hertz() > 0 ? grid.seen(node[0], node[1]) : volts, amps, volts * amps);
            Entity c = main();
            c.wrong = Math.abs(grid.wave(node[0], node[1])) > 0.1;
            c.store(amps);
            ports().share();
        }

        /** One tick of the whole battery. */
        private void store(double amps) {
            rest -= amps * emf();
            int whole = (int) rest;
            rest -= whole;
            if (!kind.endless) {
                energy = Math.clamp(energy + whole, 0, capacity());
            }
            serveNeighbours();

            netFlow = kind.endless ? (int) Math.clamp(whole + handed, -Integer.MAX_VALUE, Integer.MAX_VALUE) : energy - lastEnergy;
            handed = 0;
            if (netFlow != 0) {
                lastEnergy = energy;
                setChanged();
            }
            if (batteryPercent() != shownPercent) {
                shownPercent = batteryPercent();
                parts().forEach(e -> level.updateNeighbourForOutputSignal(e.worldPosition, e.getBlockState().getBlock()));
            }
            ports().share(lastEnergy, netFlow, outputEnabled, wrong);
            if (blocks() > 1 && (level.getGameTime() + worldPosition.hashCode()) % CHECK == 0) {
                check();
            }
        }

        /** Hands FE to what stands next to it and has no wires. */
        private void serveNeighbours() {
            // reading blocks keeps their chunk loaded, so this ends with the ticking
            if (!outputEnabled || energy == 0 || !(level instanceof ServerLevel server) || !server.shouldTickBlocksAt(worldPosition)) {
                return;
            }
            for (BlockPos p : BlockPos.betweenClosed(worldPosition, worldPosition.offset(width - 1, height - 1, width - 1))) {
                BlockPos offset = p.subtract(worldPosition);
                for (Direction d : Direction.values()) {
                    if (!inside(offset.relative(d), width, height)) {
                        serve(p.relative(d), d);
                    }
                }
            }
        }

        private void serve(BlockPos pos, Direction d) {
            if (!level.isLoaded(pos) || level.getBlockState(pos).isAir() || level.getBlockEntity(pos) instanceof Electric) {
                return;
            }
            IEnergyStorage to = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, d.getOpposite());
            if (to != null && to.canReceive()) {
                store.extractEnergy(to.receiveEnergy(store.extractEnergy(kind.endless ? Integer.MAX_VALUE : MAX_IO, true), false), false);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Energy", energy);
            tag.putBoolean("Out", outputEnabled);
            tag.putInt("Net", netFlow);
            tag.putBoolean("Wrong", wrong);
            tag.putIntArray("Shape", new int[]{offset.getX(), offset.getY(), offset.getZ(), width, height});
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            int[] shape = tag.getIntArray("Shape");
            if (shape.length == 5) {
                offset = new BlockPos(shape[0], shape[1], shape[2]);
                width = Math.clamp(shape[3], 1, kind.width);
                height = Math.clamp(shape[4], 1, kind.height);
            }
            energy = kind.endless ? kind.capacity : Math.clamp(tag.getInt("Energy"), 0, capacity());
            outputEnabled = !tag.contains("Out") || tag.getBoolean("Out");
            netFlow = tag.getInt("Net");
            wrong = tag.getBoolean("Wrong");
            lastEnergy = energy;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            if (wiring() != this) {
                return ((Entity) wiring()).addToGoggleTooltip(tooltip, sneaking);
            }
            super.addToGoggleTooltip(tooltip, sneaking);
            Entity c = main();
            line(tooltip, kind.endless ? Component.translatable("goggles.create_circuit.bat.endless").withStyle(ChatFormatting.LIGHT_PURPLE)
                    : Component.translatable("goggles.create_circuit.bat.charge", c.energy, c.capacity(), batteryPercent()).withStyle(ChatFormatting.GREEN));
            line(tooltip, Component.translatable("goggles.create_circuit.bat." + (c.netFlow > 0 ? "in" : c.netFlow < 0 ? "out" : "still"),
                    Math.abs(c.netFlow)).withStyle(ChatFormatting.GRAY));
            if (blocks() > 1) {
                line(tooltip, Component.translatable("goggles.create_circuit.bat.size", width, width, height).withStyle(ChatFormatting.GRAY));
            }
            if (c.wrong) {
                needs(tooltip, "dc");
            }
            if (!c.outputEnabled) {
                line(tooltip, Component.translatable("goggles.create_circuit.power.off").withStyle(ChatFormatting.RED));
            }
            return true;
        }
    }
}
