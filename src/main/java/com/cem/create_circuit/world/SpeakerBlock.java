package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.cem.create_circuit.net.Net;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Plays the sounds of note blocks. A bus channel says the note: 1 to 25 from low to high, 0 is silence, and every
 * change is a new note. Without a cable the strength of a redstone signal does the same. The cable and the wires for
 * its power go into the back.
 */
public final class SpeakerBlock extends ElectricBlock implements BusNetwork.Conductor, IWrenchable {

    /** Where the sound comes out. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /** The instruments with notes; the heads that follow them in the game's list have none. */
    public static final int INSTRUMENTS = 16;
    /** An instrument of its own number: the next channel chooses it. */
    public static final int BY_CHANNEL = INSTRUMENTS;
    public static final int NOTES = 25, LOUDEST = 4;

    public SpeakerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, Aim.or(context, context.getNearestLookingDirection().getOpposite()));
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
    public boolean connects(BlockState state, Direction side) {
        return side == state.getValue(FACING).getOpposite();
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

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof Entity e) {
            Net.openSpeaker(sp, pos, e.instrument, e.channel, e.loudness);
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
        /** 9 watts at 48 volts. */
        private static final double OHMS = 256;
        public static final int LOWEST_VOLTS = 12;

        private int instrument;
        private int channel;
        /** In steps of 16 blocks. */
        private int loudness = 2;
        private int heard;
        private int played;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.SPEAKER_ENTITY.get(), pos, state);
        }

        public int instrument() {
            return instrument;
        }

        public int channel() {
            return channel;
        }

        public int loudness() {
            return loudness;
        }

        /** How many notes it has played since it was loaded. */
        public int played() {
            return played;
        }

        public void configure(int newInstrument, int newChannel, int newLoudness) {
            boolean other = instrument != newInstrument;
            instrument = Math.clamp(newInstrument, 0, BY_CHANNEL);
            channel = newChannel & BusNetwork.CHANNELS - 1;
            loudness = Math.clamp(newLoudness, 1, LOUDEST);
            setChanged();
            if (other && instrument != BY_CHANNEL) {
                play(NOTES / 2 + 1);
            }
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            Vec3 p = new Vec3(index == 0 ? 5 / 16.0 : 11 / 16.0, 9.5 / 16, 1);
            return switch (state.getValue(FACING)) {
                case UP -> new Vec3(p.x, 1 - p.z, p.y);
                case DOWN -> new Vec3(p.x, p.z, 1 - p.y);
                default -> Electric.spin(p, state.getValue(FACING));
            };
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.LOW_VOLTAGE;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            grid.resistor(node[0], node[1], OHMS);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = Math.abs(grid.seen(node[0], node[1]));
            ports().measure(volts, volts / OHMS, volts * volts / OHMS);
            ports().share(powered());
        }

        public boolean powered() {
            return voltage() >= LOWEST_VOLTS;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            if (!powered()) {
                line(tooltip, Component.translatable("goggles.create_circuit.speaker.weak", LOWEST_VOLTS).withStyle(ChatFormatting.GRAY));
            }
            return true;
        }

        void serverTick() {
            int note = BusNetwork.at(level, worldPosition).read(level, channel);
            if (note == 0) {
                note = level.getBestNeighborSignal(worldPosition);
            }
            if (note != heard) {
                heard = note;
                if (note > 0) {
                    play(note);
                }
            }
        }

        private void play(int note) {
            if (!powered()) {
                return;
            }
            int which = instrument == BY_CHANNEL ? BusNetwork.at(level, worldPosition).read(level, channel + 1) % INSTRUMENTS : instrument;
            int pitch = Math.min(note, NOTES) - 1;
            Vec3 front = worldPosition.getCenter().add(Vec3.atLowerCornerOf(getBlockState().getValue(FACING).getNormal()).scale(0.7));
            // a sound reaches 16 blocks for every whole step of its volume
            level.playSound(null, front.x, front.y, front.z, NoteBlockInstrument.values()[which].getSoundEvent(), SoundSource.RECORDS,
                    loudness, NoteBlock.getPitchFromNote(pitch));
            ((ServerLevel) level).sendParticles(ParticleTypes.NOTE, front.x, front.y, front.z, 0, pitch / 24.0, 0, 0, 1);
            played++;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Instrument", instrument);
            tag.putInt("Channel", channel);
            tag.putInt("Loudness", loudness);
            tag.putInt("Heard", heard);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            instrument = Math.clamp(tag.getInt("Instrument"), 0, BY_CHANNEL);
            channel = tag.getInt("Channel") & BusNetwork.CHANNELS - 1;
            loudness = tag.contains("Loudness") ? Math.clamp(tag.getInt("Loudness"), 1, LOUDEST) : 2;
            heard = tag.getInt("Heard");
        }
    }
}
