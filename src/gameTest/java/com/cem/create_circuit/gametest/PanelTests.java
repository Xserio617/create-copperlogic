package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.item.RemoteItem;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.CableBlock;
import com.cem.create_circuit.world.DashboardGaugeBlock;
import com.cem.create_circuit.world.GaugePanelBlock;
import com.cem.create_circuit.world.ModuleBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.Pictures;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.Print;
import com.cem.create_circuit.world.PrintEntity;
import com.cem.create_circuit.world.PrinterBlock;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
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

    /** Set to on and off, a remote sends until the next click, and stops when it is put away. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void remoteSwitchesOnAndOff(GameTestHelper t) {
        DashboardGaugeBlock.Entity gauge = gauge(t, Direction.UP);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(t.absolutePos(new BlockPos(3, 2, 3)).getBottomCenter());
        ItemStack remote = new ItemStack(Reg.REMOTE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, remote);
        RemoteItem.configure(player, remote, "nonsense:thing|not an id", true);
        eq(t, "", RemoteItem.frequency(remote), "items that do not exist");
        RemoteItem.configure(player, remote, "minecraft:clock|", true);
        eq(t, "minecraft:clock|", RemoteItem.frequency(remote).replace("minecraft:air", ""), "frequency");
        gauge.listen(0, RemoteItem.frequency(remote));
        t.onEachTick(() -> player.getInventory().tick());
        t.runAtTickTime(5, () -> remote.use(t.getLevel(), player, InteractionHand.MAIN_HAND));
        // longer than the 30 ticks after which Create forgets a signal
        t.runAtTickTime(50, () -> {
            eq(t, 15, gauge.value(), "switched on");
            remote.use(t.getLevel(), player, InteractionHand.MAIN_HAND);
        });
        t.runAtTickTime(54, () -> {
            eq(t, 0, gauge.value(), "switched off");
            remote.use(t.getLevel(), player, InteractionHand.MAIN_HAND);
        });
        t.runAtTickTime(58, () -> {
            eq(t, 15, gauge.value(), "on again");
            player.getInventory().selected = 3;
        });
        t.runAtTickTime(62, () -> {
            eq(t, 0, gauge.value(), "put away");
            check(t, !RemoteItem.sending(remote), "it stays off");
            t.succeed();
        });
    }

    private static void click(GameTestHelper t, Player player, ItemStack stack, BlockPos at) {
        BlockPos pos = t.absolutePos(at);
        stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false)));
    }

    private static GaugePanelBlock.Entity panel(GameTestHelper t, BlockPos on, Direction face) {
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        BlockPos at = t.absolutePos(on);
        ItemStack stack = new ItemStack(Reg.GAUGE_PANEL_ITEM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(at.getCenter().relative(face, 0.5), face, at, false)));
        return t.getBlockEntity(on.relative(face));
    }

    /** Put on a tank, on its top and on its side, the red needle shows the tank without any settings. */
    @GameTest(template = ROOM)
    public static void panelReadsTheTankItIsOn(GameTestHelper t) {
        BlockPos tank = GAUGE;
        t.setBlock(tank, AllBlocks.FLUID_TANK.get());
        IFluidHandler h = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, t.absolutePos(tank), Direction.UP);
        h.fill(new FluidStack(Fluids.WATER, h.getTankCapacity(0) / 2), IFluidHandler.FluidAction.EXECUTE);
        GaugePanelBlock.Entity top = panel(t, tank, Direction.UP), side = panel(t, tank, Direction.WEST);
        eq(t, AttachFace.FLOOR, top.getBlockState().getValue(GaugePanelBlock.FACE), "on top");
        eq(t, AttachFace.WALL, side.getBlockState().getValue(GaugePanelBlock.FACE), "beside it");
        t.runAtTickTime(10, () -> {
            for (GaugePanelBlock.Entity e : java.util.List.of(top, side)) {
                eq(t, Source.FLUID + " 50", e.hands().get(GaugePanelBlock.RED).source() + " " + e.hands().get(GaugePanelBlock.RED).value(), "red needle");
                eq(t, 8, e.getBlockState().getAnalogOutputSignal(t.getLevel(), e.getBlockPos()), "comparator");
                eq(t, -1, e.hands().get(GaugePanelBlock.BLACK).value(), "black needle");
            }
            t.succeed();
        });
    }

    /** One cable moves several needles, and all settings survive saving. */
    @GameTest(template = ROOM)
    public static void panelShowsChannels(GameTestHelper t) {
        for (int i = 0; i < 2; i++) {
            BlockPos chest = new BlockPos(1, 2, 2 + 2 * i);
            t.setBlock(chest, Blocks.CHEST);
            ChestBlockEntity box = t.getBlockEntity(chest);
            for (int k = 0; k < 27; k++) {
                box.setItem(k, new ItemStack(Items.DIRT, 16 + 16 * i));
            }
            t.setBlock(chest.east(), Reg.MODULE.get().defaultBlockState().setValue(ModuleBlock.FACING, Direction.WEST));
            ((ModuleBlock.Entity) t.getBlockEntity(chest.east())).configure(0, i == 0 ? 0 : 9);
        }
        for (int z = 2; z <= 4; z++) {
            t.setBlock(new BlockPos(3, 2, z), Reg.CABLE.get());
        }
        t.setBlock(new BlockPos(4, 2, 3), Reg.GAUGE_PANEL.get().defaultBlockState().setValue(GaugePanelBlock.FACE, AttachFace.FLOOR));
        GaugePanelBlock.Entity e = t.getBlockEntity(new BlockPos(4, 2, 3));
        e.configure(GaugePanelBlock.BLACK, Source.CHANNEL.ordinal(), 9, 100);
        e.configure(7, 0, 0, 1);
        e.configure(-1, 0, 0, 1);
        t.runAtTickTime(15, () -> {
            eq(t, 25, e.hands().get(GaugePanelBlock.LEFT).value(), "left");
            eq(t, 50, e.hands().get(GaugePanelBlock.BLACK).value(), "black");
            eq(t, 0, e.hands().get(GaugePanelBlock.RIGHT).value(), "right, nothing sends there");
            var registries = t.getLevel().registryAccess();
            var copy = new GaugePanelBlock.Entity(e.getBlockPos(), e.getBlockState());
            copy.loadWithComponents(e.saveWithFullMetadata(registries), registries);
            eq(t, Source.CHANNEL + " 9 100 50", copy.hands().get(2).source() + " " + copy.hands().get(2).channel() + " "
                    + copy.hands().get(2).max() + " " + copy.hands().get(2).value(), "after loading");
            t.succeed();
        });
    }

    /** A click finds the dial under the mouse, whichever way the panel is fixed. */
    @GameTest(template = ROOM)
    public static void panelFindsTheDial(GameTestHelper t) {
        for (AttachFace face : AttachFace.values()) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                BlockState s = Reg.GAUGE_PANEL.get().defaultBlockState().setValue(GaugePanelBlock.FACE, face).setValue(GaugePanelBlock.FACING, facing);
                Direction top = GaugePanelBlock.top(s), right = com.cem.create_circuit.world.Side.right(GaugePanelBlock.front(s), top);
                Vec3 middle = new Vec3(0.5, 0.5, 0.5);
                eq(t, GaugePanelBlock.RED, GaugePanelBlock.dial(s, middle.relative(top, 0.2)), s + " middle");
                eq(t, GaugePanelBlock.LEFT, GaugePanelBlock.dial(s, middle.relative(top, -0.25).relative(right, -0.3)), s + " left");
                eq(t, GaugePanelBlock.RIGHT, GaugePanelBlock.dial(s, middle.relative(top, -0.25).relative(right, 0.3)), s + " right");
            }
        }
        t.succeed();
    }

    /** The socket of a screen is where the cable behind it lies, and only there. */
    @GameTest(template = ROOM)
    public static void screenSocketFollowsTheCable(GameTestHelper t) {
        BlockPos at = GAUGE, behind = at.south();
        BlockState cable = Reg.CABLE.get().defaultBlockState();
        t.setBlock(at, Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.NORTH));
        eq(t, ScreenBlock.Cable.NONE, t.getBlockState(at).getValue(ScreenBlock.CABLE), "alone");
        for (var e : java.util.Map.of(Direction.DOWN, ScreenBlock.Cable.DOWN, Direction.UP, ScreenBlock.Cable.UP,
                Direction.WEST, ScreenBlock.Cable.RIGHT, Direction.EAST, ScreenBlock.Cable.LEFT).entrySet()) {
            t.setBlock(behind, cable.setValue(CableBlock.SIDE, e.getKey()));
            eq(t, e.getValue(), t.getBlockState(at).getValue(ScreenBlock.CABLE), "cable on " + e.getKey());
        }
        t.setBlock(behind, Blocks.STONE);
        eq(t, ScreenBlock.Cable.NONE, t.getBlockState(at).getValue(ScreenBlock.CABLE), "a stone");
        t.succeed();
    }

    /** A gauge that goes away leaves nothing behind in the link network. */
    @GameTest(template = ROOM)
    public static void gaugeLeavesTheLinkNetwork(GameTestHelper t) {
        DashboardGaugeBlock.Entity gauge = gauge(t, Direction.UP);
        String key = "minecraft:bedrock|minecraft:barrier";
        gauge.listen(0, key);
        eq(t, 1, listeners(t, gauge, key), "listening");
        gauge.configure(0, 0, 100);
        eq(t, 0, listeners(t, gauge, key), "after choosing another source");
        gauge.listen(0, key);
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

    /** Stripes of our own, as the client would send them. */
    public static byte[] stripes(int w, int h) {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        int[] colors = {0xB8643A, 0xE8C46A, 0x2F7F79, 0xF2EBD8};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean corner = x < w / 6 && y < h / 6;
                image.setRGB(x, y, corner ? 0xD02020 : colors[(x + y) / 40 % colors.length]);
            }
        }
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        try {
            javax.imageio.ImageIO.write(image, "jpeg", out);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    private static String print(PrinterBlock.Entity printer, byte[] picture, int scale) {
        try {
            return printer.print(picture, scale);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** It needs power and one sheet for every size, and the picture comes out in front. */
    @GameTest(template = ROOM, timeoutTicks = 260)
    public static void printerPrints(GameTestHelper t) {
        BlockPos at = new BlockPos(3, 2, 4);
        for (int z = 1; z <= 4; z++) {
            t.setBlock(new BlockPos(3, 1, z), Blocks.STONE);
        }
        t.setBlock(at, Reg.PRINTER.get());
        PrinterBlock.Entity printer = t.getBlockEntity(at);
        byte[] picture = stripes(600, 300);
        eq(t, "no_power", print(printer, picture, 1), "without wires");
        BatteryBankBlock.Entity battery = battery(t, new BlockPos(6, 2, 6));
        PowerGrids.connect(battery, 0, printer, 0, WireKind.CORD);
        t.runAtTickTime(10, () -> {
            check(t, printer.powered(), "it has power");
            eq(t, "no_paper", print(printer, picture, 1), "without paper");
            eq(t, 64, printer.feed(70), "a full tray");
            eq(t, "bad_picture", print(printer, new byte[]{1, 2, 3}, 1), "no picture at all");
            eq(t, "bad_picture", print(printer, stripes(1000, 10), 1), "a picture that is too large");
            eq(t, "started", print(printer, picture, 2), "4x2");
            eq(t, 62, printer.paper(), "two sheets are gone");
            eq(t, "busy", print(printer, picture, 1), "one after the other");
        });
        t.runAtTickTime(100, () -> check(t, printer.busy(), "two sheets take longer than one"));
        t.runAtTickTime(150, () -> {
            check(t, !printer.busy(), "done");
            var out = t.getEntities(net.minecraft.world.entity.EntityType.ITEM).stream().map(e -> e.getItem().get(Reg.PRINTED.get())).filter(java.util.Objects::nonNull).toList();
            eq(t, 1, out.size(), "pictures that came out");
            eq(t, "4x2", out.getFirst().width() + "x" + out.getFirst().height(), "size");
            check(t, java.util.Arrays.equals(picture, Pictures.bytes(t.getLevel().getServer(), out.getFirst().id())), "the world keeps the picture");
            t.succeed();
        });
    }

    /** It hangs on a wall that is large enough, survives saving, and falls with the wall. */
    @GameTest(template = ROOM, timeoutTicks = 260)
    public static void printHangsOnTheWall(GameTestHelper t) {
        for (int x = 1; x <= 4; x++) {
            for (int y = 2; y <= 3; y++) {
                t.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
            }
        }
        Print print = new Print("0".repeat(64), 4, 2);
        for (int x = 1; x <= 4; x++) {
            check(t, PrintEntity.hang(t.getLevel(), t.absolutePos(new BlockPos(x, 2, 5)), Direction.NORTH, print) != null, "room when column " + x + " is clicked");
        }
        check(t, PrintEntity.hang(t.getLevel(), t.absolutePos(new BlockPos(2, 2, 5)), Direction.NORTH, new Print("", 6, 3)) == null, "no room for 6x3");
        PrintEntity e = PrintEntity.hang(t.getLevel(), t.absolutePos(new BlockPos(2, 2, 5)), Direction.NORTH, print);
        t.getLevel().addFreshEntity(e);
        check(t, PrintEntity.hang(t.getLevel(), t.absolutePos(new BlockPos(2, 2, 5)), Direction.NORTH, print) == null, "two do not hang in one place");
        net.minecraft.nbt.CompoundTag tag = e.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        PrintEntity again = new PrintEntity(Reg.PRINT_ENTITY.get(), t.getLevel());
        again.load(tag);
        eq(t, e.print(), again.print(), "picture after loading");
        eq(t, e.getBoundingBox(), again.getBoundingBox(), "place after loading");
        t.setBlock(new BlockPos(1, 3, 6), Blocks.AIR);
        t.succeedWhen(() -> {
            check(t, e.isRemoved(), "it falls with one block of the wall");
            check(t, t.getEntities(net.minecraft.world.entity.EntityType.ITEM).stream().anyMatch(i -> print.equals(i.getItem().get(Reg.PRINTED.get()))), "as the same item");
        });
    }
}
