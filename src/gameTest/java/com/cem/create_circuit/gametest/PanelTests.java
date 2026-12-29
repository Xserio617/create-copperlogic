package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.item.RemoteItem;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.DashboardGaugeBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.WireKind;
import com.cem.create_circuit.world.DashboardGaugeBlock.Source;
import com.cem.create_circuit.world.SpeakerBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.cem.create_circuit.gametest.WorldTests.*;

/** Gauge, speaker and remote. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PanelTests {

    private static final BlockPos GAUGE = new BlockPos(4, 2, 4);

    private static DashboardGaugeBlock.Entity gauge(GameTestHelper t, Direction facing) {
        t.setBlock(GAUGE, Reg.DASHBOARD_GAUGE.get().defaultBlockState().setValue(DashboardGaugeBlock.FACING, facing));
        return t.getBlockEntity(GAUGE);
    }

    /** A tank it is fixed to, then nothing. */
    @GameTest(template = ROOM)
    public static void gaugeShowsATank(GameTestHelper t) {
        BlockPos tank = GAUGE.south();
        t.setBlock(tank, AllBlocks.FLUID_TANK.get());
        DashboardGaugeBlock.Entity gauge = gauge(t, Direction.NORTH);
        gauge.configure(Source.FLUID.ordinal(), 0, 100);
        t.runAtTickTime(5, () -> {
            IFluidHandler h = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(tank), Direction.NORTH);
            h.fill(new FluidStack(Fluids.WATER, h.getTankCapacity(0) / 2), IFluidHandler.FluidAction.EXECUTE);
        });
        t.runAtTickTime(15, () -> {
            eq(t, 50, gauge.value(), "half a tank");
            eq(t, 8, t.getBlockState(GAUGE).getAnalogOutputSignal(t.getLevel(), t.absolutePos(GAUGE)), "comparator");
            t.setBlock(tank, Blocks.STONE);
        });
        t.runAtTickTime(25, () -> {
            eq(t, -1, gauge.value(), "a stone");
            eq(t, 0, t.getBlockState(GAUGE).getAnalogOutputSignal(t.getLevel(), t.absolutePos(GAUGE)), "comparator without a tank");
            t.succeed();
        });
    }

    /** Far away: module, cable, gauge, all on channel 6. The settings survive saving. */
    @GameTest(template = ROOM)
    public static void gaugeShowsAChannel(GameTestHelper t) {
        BlockPos chest = new BlockPos(0, 2, 4), module = new BlockPos(1, 2, 4);
        t.setBlock(chest, Blocks.CHEST);
        ChestBlockEntity box = t.getBlockEntity(chest);
        for (int i = 0; i < 27; i++) {
            box.setItem(i, new ItemStack(Items.DIRT, 16));
        }
        t.setBlock(module, Reg.MODULE.get().defaultBlockState().setValue(com.cem.create_circuit.world.ModuleBlock.FACING, Direction.WEST));
        ((com.cem.create_circuit.world.ModuleBlock.Entity) t.getBlockEntity(module)).configure(0, 6);
        t.setBlock(new BlockPos(2, 2, 4), Reg.CABLE.get());
        t.setBlock(new BlockPos(3, 2, 4), Reg.CABLE.get());
        t.setBlock(GAUGE, Reg.DASHBOARD_GAUGE.get().defaultBlockState().setValue(DashboardGaugeBlock.TURNED, true));
        DashboardGaugeBlock.Entity gauge = t.getBlockEntity(GAUGE);
        gauge.configure(Source.CHANNEL.ordinal(), 6, 100);
        t.runAtTickTime(15, () -> {
            eq(t, 25, gauge.value(), "a quarter of a chest");
            var registries = t.getLevel().registryAccess();
            var copy = new DashboardGaugeBlock.Entity(t.absolutePos(GAUGE), gauge.getBlockState());
            copy.loadWithComponents(gauge.saveWithFullMetadata(registries), registries);
            eq(t, Source.CHANNEL + " 6 100 25", copy.source() + " " + copy.channel() + " " + copy.max() + " " + copy.value(), "after loading");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void gaugeSettingsStayInRange(GameTestHelper t) {
        DashboardGaugeBlock.Entity gauge = gauge(t, Direction.UP);
        gauge.configure(99, 99, 0);
        eq(t, Source.FREQUENCY + " 3 1", gauge.source() + " " + gauge.channel() + " " + gauge.max(), "too large");
        eq(t, -1, gauge.value(), "without a frequency it hears nothing");
        gauge.configure(-5, -1, 9999);
        eq(t, Source.SPEED + " 15 255", gauge.source() + " " + gauge.channel() + " " + gauge.max(), "too small");
        t.succeed();
    }

    /** The remote learns from a link, gives the gauge its frequency, and sends only while the button is down. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void remoteSendsWhileHeld(GameTestHelper t) {
        BlockPos link = new BlockPos(1, 2, 1);
        t.setBlock(link, AllBlocks.REDSTONE_LINK.get().defaultBlockState());
        DashboardGaugeBlock.Entity gauge = gauge(t, Direction.UP);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(t.absolutePos(new BlockPos(3, 2, 3)).getBottomCenter());
        ItemStack remote = new ItemStack(Reg.REMOTE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, remote);
        t.runAtTickTime(2, () -> {
            click(t, player, remote, link);
            eq(t, "", RemoteItem.frequency(remote), "from a link without a frequency");
            check(t, !remote.use(t.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "an empty remote does nothing");
            LinkBehaviour behaviour = BlockEntityBehaviour.get(t.getLevel(), t.absolutePos(link), LinkBehaviour.TYPE);
            behaviour.setFrequency(true, new ItemStack(Items.GOLD_INGOT));
            behaviour.setFrequency(false, new ItemStack(Items.RED_WOOL));
            click(t, player, remote, link);
            eq(t, "minecraft:gold_ingot|minecraft:red_wool", RemoteItem.frequency(remote), "frequency");
            click(t, player, remote, GAUGE);
            eq(t, Source.FREQUENCY, gauge.source(), "source of the gauge");
        });
        t.runAtTickTime(10, () -> {
            eq(t, 0, gauge.value(), "before");
            remote.use(t.getLevel(), player, InteractionHand.MAIN_HAND);
        });
        t.runAtTickTime(16, () -> {
            eq(t, 15, gauge.value(), "button down");
            player.stopUsingItem();
        });
        t.runAtTickTime(24, () -> {
            eq(t, 0, gauge.value(), "button up");
            CreateBridge.press(t.getLevel(), player, "minecraft:gold_ingot|minecraft:red_wool", true);
        });
        t.runAtTickTime(30, () -> eq(t, 15, gauge.value(), "again"));
        // a player who leaves the game never lets go
        t.runAtTickTime(70, () -> {
            eq(t, 0, gauge.value(), "not renewed");
            t.succeed();
        });
    }

    private static void click(GameTestHelper t, Player player, ItemStack stack, BlockPos at) {
        BlockPos pos = t.absolutePos(at);
        stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false)));
    }

    /** A gauge that goes away leaves nothing behind in the link network. */
    @GameTest(template = ROOM)
    public static void gaugeLeavesTheLinkNetwork(GameTestHelper t) {
        DashboardGaugeBlock.Entity gauge = gauge(t, Direction.UP);
        String key = "minecraft:bedrock|minecraft:barrier";
        gauge.listen(key);
        eq(t, 1, listeners(t, gauge, key), "listening");
        gauge.configure(0, 0, 100);
        eq(t, 0, listeners(t, gauge, key), "after choosing another source");
        gauge.listen(key);
        t.setBlock(GAUGE, Blocks.AIR);
        eq(t, 0, listeners(t, gauge, key), "after breaking it");
        t.succeed();
    }

    private static int listeners(GameTestHelper t, DashboardGaugeBlock.Entity gauge, String key) {
        var probe = new CreateBridge.Receiver(gauge, key);
        return (int) com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.getNetworkOf(t.getLevel(), probe).stream()
                .filter(l -> l.getLocation().equals(t.absolutePos(GAUGE))).count();
    }

    private static BatteryBankBlock.Entity battery(GameTestHelper t, BlockPos at) {
        t.setBlock(at, Reg.BATTERY_BANK.get());
        BatteryBankBlock.Entity e = t.getBlockEntity(at);
        e.setEnergy(250_000);
        return e;
    }

    /** No sound without power, and data only through the back. */
    @GameTest(template = ROOM)
    public static void speakerNeedsPower(GameTestHelper t) {
        BlockPos at = new BlockPos(3, 2, 4);
        for (Direction d : Direction.values()) {
            BlockState state = Reg.SPEAKER.get().defaultBlockState().setValue(SpeakerBlock.FACING, d);
            t.setBlock(at, state);
            for (Direction side : Direction.values()) {
                eq(t, side == d.getOpposite(), Reg.SPEAKER.get().connects(state, side), "cable from " + side + " of a speaker facing " + d);
            }
            SpeakerBlock.Entity e = t.getBlockEntity(at);
            for (int i = 0; i < 2; i++) {
                Vec3 out = e.terminal(state, i).subtract(0.5, 0.5, 0.5);
                check(t, Math.abs(out.dot(Vec3.atLowerCornerOf(d.getNormal())) + 0.5) < 1e-6, "terminal " + i + " is on the back, facing " + d);
            }
        }
        SpeakerBlock.Entity speaker = t.getBlockEntity(at);
        t.setBlock(at.north(), Blocks.REDSTONE_BLOCK);
        t.runAtTickTime(10, () -> {
            eq(t, 0, speaker.played(), "without power");
            check(t, !speaker.powered(), "no wires, no power");
            t.succeed();
        });
    }

    /** One note for every change of the channel, none for silence, and redstone when the cable says nothing. */
    @GameTest(template = ROOM)
    public static void speakerPlaysNotes(GameTestHelper t) {
        BlockPos at = new BlockPos(3, 2, 4);
        t.setBlock(at, Reg.SPEAKER.get().defaultBlockState().setValue(SpeakerBlock.FACING, Direction.EAST));
        SpeakerBlock.Entity speaker = t.getBlockEntity(at);
        speaker.configure(SpeakerBlock.BY_CHANNEL, 5, 9);
        eq(t, SpeakerBlock.LOUDEST, speaker.loudness(), "loudest");
        BatteryBankBlock.Entity battery = battery(t, new BlockPos(6, 2, 1));
        PowerGrids.connect(battery, 0, speaker, 0, WireKind.CORD);
        board(t, new BlockPos(1, 2, 4), Direction.NORTH, link(part("const8", 200), "Y", part("bus_out", 5), "A"));
        t.setBlock(new BlockPos(2, 2, 4), Reg.CABLE.get());
        t.runAtTickTime(12, () -> {
            eq(t, 1, speaker.played(), "a note that stays is played once");
            t.setBlock(new BlockPos(2, 2, 4), Blocks.AIR);
        });
        t.runAtTickTime(16, () -> {
            eq(t, 1, speaker.played(), "silence");
            check(t, speaker.powered(), "it has power");
            t.setBlock(at.south(), Blocks.REDSTONE_BLOCK);
        });
        t.runAtTickTime(22, () -> {
            eq(t, 2, speaker.played(), "redstone");
            speaker.configure(6, 5, 1);
            eq(t, 3, speaker.played(), "a new instrument is heard at once");
            t.succeed();
        });
    }
}
