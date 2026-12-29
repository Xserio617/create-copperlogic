package com.cem.create_circuit.gametest;

import com.cem.create_circuit.world.ElectricDeployerBlock;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.ElectricGrinderBlock;
import com.cem.create_circuit.world.ElectricHeaterBlock;
import com.cem.create_circuit.world.ElectricMachine;
import com.cem.create_circuit.world.ElectricMixerBlock;
import com.cem.create_circuit.world.MeterBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Batteries of several blocks, the two meters and the electric machines. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MachineTests {

    private static final String ROOM = "empty";

    private MachineTests() {
    }

    private static void check(GameTestHelper t, boolean ok, String text) {
        if (!ok) {
            t.fail(text);
        }
    }

    private static <E extends BlockEntity> E put(GameTestHelper t, int x, int y, int z, BlockState state) {
        t.setBlock(new BlockPos(x, y, z), state);
        return t.getBlockEntity(new BlockPos(x, y, z));
    }

    private static void fill(GameTestHelper t, Block block, int x, int y, int z, int width, int height) {
        for (BlockPos p : BlockPos.betweenClosed(x, y, z, x + width - 1, y + height - 1, z + width - 1)) {
            t.setBlock(p.immutable(), block);
        }
    }

    private static BatteryBankBlock.Entity at(GameTestHelper t, int x, int y, int z) {
        return t.getBlockEntity(new BlockPos(x, y, z));
    }

    private static BatteryBankBlock.Entity full(GameTestHelper t, int x, int y, int z) {
        BatteryBankBlock.Entity e = put(t, x, y, z, Reg.BATTERY_BANK.get().defaultBlockState());
        e.setEnergy(250_000);
        return e;
    }

    private static int count(GameTestHelper t, BlockPos pos, Item item) {
        IItemHandler items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(pos), null);
        int n = 0;
        for (int i = 0; items != null && i < items.getSlots(); i++) {
            n += items.getStackInSlot(i).is(item) ? items.getStackInSlot(i).getCount() : 0;
        }
        return n;
    }

    private static int lying(GameTestHelper t, Item item) {
        return t.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void fill(GameTestHelper t, BlockPos pos, ItemStack stack) {
        IItemHandler items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(pos), null);
        check(t, items != null && ItemHandlerHelper.insertItem(items, stack, false).isEmpty(), "No room for " + stack);
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void workshopBatteriesGrowTogether(GameTestHelper t) {
        Block block = Reg.BATTERY_BANK.get();
        fill(t, block, 1, 2, 1, 2, 2);
        t.setBlock(new BlockPos(6, 2, 1), block);
        t.setBlock(new BlockPos(6, 3, 1), block);
        for (BlockPos p : BlockPos.betweenClosed(1, 2, 1, 2, 3, 2)) {
            at(t, p.getX(), p.getY(), p.getZ()).setEnergy(10_000);
        }
        t.runAtTickTime(5, () -> {
            BatteryBankBlock.Entity a = at(t, 1, 2, 1);
            check(t, a.blocks() == 8, "2x2x2 should be one battery, is " + a.blocks());
            check(t, a.energy().getMaxEnergyStored() == 2_000_000 && at(t, 2, 3, 2).energy().getEnergyStored() == 80_000,
                    "FE should add up: " + at(t, 2, 3, 2).energy().getEnergyStored());
            check(t, at(t, 6, 2, 1).blocks() == 1 && at(t, 6, 3, 1).blocks() == 1, "1x1x2 must stay two batteries");
            int posts = 0;
            for (BlockPos p : BlockPos.betweenClosed(1, 2, 1, 2, 3, 2)) {
                posts += at(t, p.getX(), p.getY(), p.getZ()).terminals();
            }
            check(t, posts == 2, "One battery has one pair of posts, found " + posts);
            fill(t, block, 1, 4, 1, 2, 1);
        });
        t.runAtTickTime(10, () -> {
            check(t, at(t, 1, 2, 1).blocks() == 8 && at(t, 1, 4, 1).blocks() == 4, "A third layer must not join: "
                    + at(t, 1, 2, 1).blocks() + ", " + at(t, 1, 4, 1).blocks());
            fill(t, Blocks.AIR, 1, 4, 1, 2, 1);
            t.setBlock(new BlockPos(2, 3, 2), Blocks.AIR);
        });
        t.runAtTickTime(16, () -> {
            check(t, at(t, 1, 2, 1).blocks() == 4, "The lower layer should be left, is " + at(t, 1, 2, 1).blocks());
            int all = at(t, 1, 2, 1).energy().getEnergyStored();
            for (int[] p : new int[][]{{1, 3, 1}, {2, 3, 1}, {1, 3, 2}}) {
                check(t, at(t, p[0], p[1], p[2]).blocks() == 1, "Three blocks are no square");
                all += at(t, p[0], p[1], p[2]).energy().getEnergyStored();
            }
            check(t, all == 70_000, "Only the share of the broken block may be lost, left " + all);
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void industrialBatteryGrowsToThree(GameTestHelper t) {
        Block block = Reg.INDUSTRIAL_BATTERY.get();
        fill(t, block, 1, 2, 1, 3, 4);
        fill(t, Reg.BATTERY_BANK.get(), 4, 2, 1, 2, 1);
        ElectricBulbBlock.Entity bulb = put(t, 6, 2, 6, Reg.ELECTRIC_BULB.get().defaultBlockState());
        t.runAtTickTime(5, () -> {
            BatteryBankBlock.Entity a = at(t, 3, 2, 3);
            check(t, a.blocks() == 36, "3x3x4 should be one battery, is " + a.blocks());
            check(t, at(t, 4, 2, 1).blocks() == 4, "The two kinds do not mix");
            a.setEnergy(18_000_000);
            BlockEntity posts = Electric.at(t.getLevel(), t.absolutePos(new BlockPos(3, 2, 3)));
            check(t, posts == at(t, 1, 5, 1), "The posts stand on top, in the corner");
            check(t, a.voltage() == 240, "Half full means 240 V, got " + a.voltage());
            CompoundTag saved = a.saveWithoutMetadata(t.getLevel().registryAccess());
            a.loadWithComponents(saved, t.getLevel().registryAccess());
            check(t, a.blocks() == 36 && a.energy().getEnergyStored() == 18_000_000, "Saving must keep shape and charge");
            PowerGrids.connect(posts, 0, bulb, 0, WireKind.CORD);
        });
        t.runAtTickTime(12, () -> {
            check(t, Math.abs(bulb.ports().volts()) > 200, "240 V should reach the bulb: " + bulb.ports().volts());
            t.setBlock(new BlockPos(1, 5, 1), Blocks.AIR);
        });
        t.runAtTickTime(20, () -> {
            check(t, at(t, 1, 2, 1).blocks() == 27, "3x3x3 should be left, is " + at(t, 1, 2, 1).blocks());
            check(t, bulb.ports().links().isEmpty(), "The cord goes with the posts");
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void metersShowVoltsAndAmps(GameTestHelper t) {
        BatteryBankBlock.Entity battery = full(t, 1, 2, 1);
        ElectricBulbBlock.Entity bulb = put(t, 6, 2, 1, Reg.ELECTRIC_BULB.get().defaultBlockState());
        MeterBlock.Entity volts = put(t, 3, 2, 4, Reg.VOLTMETER.get().defaultBlockState()), amps = put(t, 4, 2, 1, Reg.AMMETER.get().defaultBlockState());
        PowerGrids.connect(battery, 0, amps, 0, WireKind.COPPER);
        PowerGrids.connect(amps, 1, bulb, 0, WireKind.COPPER);
        PowerGrids.connect(battery, 1, bulb, 1, WireKind.COPPER);
        PowerGrids.connect(battery, 0, volts, 0, WireKind.COPPER);
        PowerGrids.connect(battery, 1, volts, 1, WireKind.COPPER);
        t.runAtTickTime(20, () -> {
            check(t, Math.abs(volts.value() - battery.ports().volts()) < 0.5, "Voltmeter shows " + volts.value() + ", battery has " + battery.ports().volts());
            check(t, amps.value() > 0.1 && Math.abs(amps.value() - bulb.ports().amps()) < 0.02, "Ampermeter shows " + amps.value() + ", the bulb takes " + bulb.ports().amps());
            BlockPos p = volts.getBlockPos();
            check(t, t.getLevel().getBlockState(p).getAnalogOutputSignal(t.getLevel(), p) == 5, "52 V on a comparator: "
                    + t.getLevel().getBlockState(p).getAnalogOutputSignal(t.getLevel(), p));
            check(t, volts.text().equals("52.0 V DC") || volts.text().startsWith("51.9"), "Text: " + volts.text());
            t.succeed();
        });
    }

    static <E extends BlockEntity & ElectricMachine> E machine(GameTestHelper t, int x, int y, int z, BlockState state, int rpm) {
        E e = put(t, x, y, z, state);
        BatteryBankBlock.Entity battery = full(t, x + 2, y, z + 2);
        t.runAtTickTime(2, () -> e.drive().setTarget(rpm));
        PowerGrids.connect(battery, 0, e, 0, WireKind.CORD);
        return e;
    }

    /** Even at full speed it works on what lies on a Depot. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void electricDeployerWorksOnADepot(GameTestHelper t) {
        BlockPos depot = new BlockPos(2, 2, 2);
        t.setBlock(depot, AllBlocks.DEPOT.get());
        ElectricDeployerBlock.Entity hand = machine(t, 2, 4, 2, Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN), 256);
        t.runAtTickTime(40, () -> {
            hand.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_PLANKS, 3));
            ((DepotBlockEntity) t.getBlockEntity(depot)).setHeldItem(AllBlocks.SHAFT.asStack());
        });
        t.succeedWhen(() -> {
            check(t, t.getTick() > 45 && ((DepotBlockEntity) t.getBlockEntity(depot)).getHeldItem().is(AllBlocks.COGWHEEL.asItem()), "No cogwheel");
            WorldTests.eq(t, 2, hand.getPlayer().getMainHandItem().getCount(), "planks left");
        });
    }

    /** At the same RPM the hand of the electric one goes three times as often. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void electricDeployerIsFaster(GameTestHelper t) {
        BlockState down = Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN);
        BlockPos fast = new BlockPos(1, 4, 1), slow = new BlockPos(6, 4, 6);
        machine(t, 1, 4, 1, down, 128);
        t.setBlock(slow, AllBlocks.DEPLOYER.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        t.setBlock(slow.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.EAST));
        BlockPos[] at = {fast, slow};
        String[] before = {"", ""};
        int[] count = {0, 0};
        t.runAtTickTime(5, () -> {
            BlockEntityBehaviour.get(t.getLevel(), t.absolutePos(slow.west()), ScrollValueBehaviour.TYPE).setValue(128);
            for (BlockPos p : at) {
                ((DeployerBlockEntity) t.getBlockEntity(p)).getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            }
        });
        t.onEachTick(() -> {
            for (int i = 0; i < 2 && t.getTick() > 40; i++) {
                String now = t.getBlockEntity(at[i]).saveWithoutMetadata(t.getLevel().registryAccess()).getString("State");
                count[i] += now.equals("EXPANDING") && !now.equals(before[i]) ? 1 : 0;
                before[i] = now;
            }
        });
        t.runAtTickTime(290, () -> {
            check(t, count[1] >= 5 && count[0] > count[1] * 2.4 && count[0] < count[1] * 3.6, "Electric " + count[0] + " times, with a shaft " + count[1]);
            t.succeed();
        });
    }

    /** Placed on a Basin or Depot they leave one block free, as Create's do, and do not go where there is no room. */
    @GameTest(template = ROOM)
    public static void machinesLeaveAGapAboveTheirWork(GameTestHelper t) {
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        BlockState[] below = {AllBlocks.BASIN.getDefaultState(), AllBlocks.DEPOT.getDefaultState()};
        BlockItem[] machines = {Reg.ELECTRIC_MIXER_ITEM.get(), Reg.HYDRAULIC_PRESS_ITEM.get(), Reg.ELECTRIC_DEPLOYER_ITEM.get()};
        for (int z = 0; z < 2; z++) {
            for (int x = 0; x < 3; x++) {
                BlockItem item = machines[x];
                BlockPos work = new BlockPos(1 + x * 2, 2, 1 + z * 2);
                t.setBlock(work, below[z]);
                t.setBlock(work.above(2), Blocks.STONE);
                place(t, player, item, work);
                check(t, t.getBlockState(work.above()).isAir(), item + " went into the gap");
                t.setBlock(work.above(2), Blocks.AIR);
                place(t, player, item, work);
                BlockState now = t.getBlockState(work.above(2));
                check(t, t.getBlockState(work.above()).isAir() && now.is(item.getBlock()), item + " is not two blocks above, there is " + now);
                check(t, !now.is(Reg.ELECTRIC_DEPLOYER) || now.getValue(DirectionalKineticBlock.FACING) == Direction.DOWN, "The Deployer should point down");
            }
        }
        t.succeed();
    }

    private static void place(GameTestHelper t, Player player, BlockItem item, BlockPos on) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = t.absolutePos(on);
        stack.useOn(new UseOnContext(t.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(at.getCenter().add(0, 0.5, 0), Direction.UP, at, false)));
    }

    /** Create's Mixer beside ours at the same speed: three times as much comes out. */
    @GameTest(template = ROOM, timeoutTicks = 500)
    public static void mixerMakesThreeAtOnce(GameTestHelper t) {
        BlockPos basin = new BlockPos(1, 2, 1);
        t.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        fill(t, basin, new ItemStack(Items.IRON_NUGGET, 30));
        fill(t, basin, new ItemStack(Items.ANDESITE, 30));
        ElectricMachine mixer = machine(t, 1, 4, 1, Reg.ELECTRIC_MIXER.get().defaultBlockState(), 256);
        int[] first = {0};
        double[] watts = {0};
        t.onEachTick(() -> {
            int made = count(t, basin, AllItems.ANDESITE_ALLOY.get());
            watts[0] = Math.max(watts[0], mixer.powerWatts());
            if (first[0] == 0 && made > 0) {
                first[0] = made;
                check(t, made == 3, "One round should make 3, made " + made);
            }
        });
        t.succeedWhen(() -> {
            check(t, count(t, basin, AllItems.ANDESITE_ALLOY.get()) == 30, "All of it: " + count(t, basin, AllItems.ANDESITE_ALLOY.get()));
            check(t, watts[0] > 400 && watts[0] < 540, "At 256 RPM it should draw about 514 W, drew " + watts[0]);
            check(t, mixer.powerWatts() < 40, "Without work it should rest, draws " + mixer.powerWatts() + " W");
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void pressDoesTenWithOneStroke(GameTestHelper t) {
        BlockPos depot = new BlockPos(1, 2, 1);
        t.setBlock(depot, AllBlocks.DEPOT.getDefaultState());
        fill(t, depot, new ItemStack(Items.IRON_INGOT, 25));
        ElectricMachine press = machine(t, 1, 4, 1, Reg.HYDRAULIC_PRESS.get().defaultBlockState(), 256);
        int[] first = {0};
        Item sheet = AllItems.IRON_SHEET.get();
        t.onEachTick(() -> {
            int made = count(t, depot, sheet);
            if (first[0] == 0 && made > 0) {
                first[0] = made;
                check(t, made == 10, "One stroke should press 10, pressed " + made);
                check(t, count(t, depot, Items.IRON_INGOT) == 15, "15 ingots should be left, are " + count(t, depot, Items.IRON_INGOT));
            }
        });
        t.succeedWhen(() -> {
            check(t, count(t, depot, sheet) == 25 && count(t, depot, Items.IRON_INGOT) == 0, "25 sheets, got " + count(t, depot, sheet));
            check(t, press.busy() || press.powerWatts() < 60, "Rest: " + press.powerWatts());
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void pressTakesItemsFromTheGround(GameTestHelper t) {
        machine(t, 1, 4, 1, Reg.HYDRAULIC_PRESS.get().defaultBlockState(), 256);
        t.setBlock(new BlockPos(1, 2, 1), Blocks.STONE);
        t.spawnItem(Items.IRON_INGOT, 1.5f, 3.1f, 1.5f).setItem(new ItemStack(Items.IRON_INGOT, 12));
        int[] first = {0};
        t.succeedWhen(() -> {
            int made = lying(t, AllItems.IRON_SHEET.get());
            if (first[0] == 0 && made > 0) {
                first[0] = made;
            }
            check(t, first[0] == 10, "One stroke should press 10, pressed " + first[0]);
            check(t, made == 12 && lying(t, Items.IRON_INGOT) == 0, "12 sheets, got " + made);
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void sawCutsThreeAtOnce(GameTestHelper t) {
        BlockState up = Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.UP);
        BlockPos saw = new BlockPos(3, 2, 3);
        ElectricMachine ours = machine(t, 3, 2, 3, up, 128);
        t.runAtTickTime(30, () -> {
            check(t, Math.abs(ours.drive().rpm()) == 128, "It should turn, does " + ours.drive().rpm());
            IItemHandler items = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(saw), Direction.UP);
            ItemStack rest = ItemHandlerHelper.insertItem(items, new ItemStack(Items.OAK_LOG, 5), false);
            check(t, rest.getCount() == 2, "Three logs fit, left " + rest.getCount());
        });
        t.succeedWhen(() -> check(t, t.getTick() > 30 && lying(t, Items.STRIPPED_OAK_LOG) == 3, "Three stripped logs, got " + lying(t, Items.STRIPPED_OAK_LOG)));
    }

    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void sawFellsTrees(GameTestHelper t) {
        for (int y = 2; y < 7; y++) {
            t.setBlock(new BlockPos(3, y, 1), Blocks.OAK_LOG);
        }
        ElectricMachine saw = machine(t, 3, 2, 2, Reg.ELECTRIC_SAW.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH), 256);
        double[] most = {0};
        t.onEachTick(() -> most[0] = Math.max(most[0], saw.powerWatts()));
        t.succeedWhen(() -> {
            t.assertBlockNotPresent(Blocks.OAK_LOG, new BlockPos(3, 6, 1));
            check(t, most[0] > 50, "Cutting takes power, took " + most[0]);
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void deployerWorksOnWires(GameTestHelper t) {
        BlockPos pos = new BlockPos(3, 4, 3);
        ElectricMachine deployer = machine(t, 3, 4, 3, Reg.ELECTRIC_DEPLOYER.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN), 256);
        t.runAtTickTime(10, () -> fill(t, pos, new ItemStack(Items.STONE, 4)));
        t.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        t.succeedWhen(() -> {
            t.assertBlockPresent(Blocks.STONE, new BlockPos(3, 2, 3));
            check(t, deployer.powerWatts() <= 40, "It needs little power, draws " + deployer.powerWatts());
        });
    }

    /** Below 40 V the machines slow down and at 20 V they stand still; they do not mind the direction. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void machinesNeedFortyVolts(GameTestHelper t) {
        ElectricMachine fast = machine(t, 1, 3, 1, Reg.ELECTRIC_MIXER.get().defaultBlockState(), 200), slow = put(t, 5, 3, 1, Reg.ELECTRIC_MIXER.get().defaultBlockState());
        BatteryBankBlock.Entity battery = full(t, 5, 2, 5);
        BlockEntity resistor = put(t, 6, 2, 5, Reg.RESISTOR.get().defaultBlockState());
        t.runAtTickTime(30, () -> {
            check(t, fast.drive().rpm() == 200, "Full speed on 52 V, has " + fast.drive().rpm());
            check(t, slow.drive().rpm() == 0, "No wires, no speed");
            PowerGrids.connect(battery, 1, (BlockEntity) slow, 0, WireKind.COPPER);
            PowerGrids.connect(battery, 0, (BlockEntity) slow, 1, WireKind.COPPER);
        });
        t.runAtTickTime(60, () -> {
            check(t, slow.drive().rpm() == 128, "+ and - swapped changes nothing, has " + slow.drive().rpm());
            slow.setRemoteControl(false);
        });
        t.runAtTickTime(80, () -> {
            check(t, slow.drive().rpm() == 0, "Switched off, still turns with " + slow.drive().rpm());
            t.succeed();
        });
    }

    /** Heated after the warm up, superheated a step further, cold without current. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void heaterHeatsABasin(GameTestHelper t) {
        BlockPos at = new BlockPos(4, 2, 4);
        ElectricHeaterBlock.Entity heater = put(t, 4, 2, 4, Reg.ELECTRIC_HEATER.get().defaultBlockState());
        t.setBlock(at.above(), AllBlocks.BASIN.get());
        BatteryBankBlock.Entity battery = full(t, 1, 2, 4);
        PowerGrids.connect(battery, 0, heater, 0, WireKind.HIGH_VOLTAGE);
        t.runAtTickTime(30, () -> check(t, t.getBlockState(at).getValue(ElectricHeaterBlock.HEAT) == HeatLevel.NONE, "It cannot be hot at once"));
        t.runAtTickTime(110, () -> {
            check(t, BasinBlockEntity.getHeatLevelOf(t.getBlockState(at)) == HeatLevel.KINDLED, "Should be heated, " + heater.ports().watts() + " W");
            check(t, Math.abs(heater.ports().watts() - 200) < 10, "200 W, not " + heater.ports().watts());
            heater.setStep(ElectricHeaterBlock.Step.SUPER);
        });
        t.runAtTickTime(220, () -> {
            check(t, t.getBlockState(at).getValue(ElectricHeaterBlock.HEAT) == HeatLevel.SEETHING, "Should be superheated, " + heater.ports().watts() + " W");
            heater.setRemoteControl(false);
        });
        t.runAtTickTime(300, () -> {
            check(t, t.getBlockState(at).getValue(ElectricHeaterBlock.HEAT) == HeatLevel.NONE, "Should be cold");
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void grinderMakesSilica(GameTestHelper t) {
        ElectricGrinderBlock.Entity grinder = machine(t, 4, 2, 4, Reg.ELECTRIC_GRINDER.get().defaultBlockState(), 256);
        t.runAtTickTime(20, () -> fill(t, new BlockPos(4, 2, 4), new ItemStack(Items.QUARTZ, 4)));
        t.succeedWhen(() -> {
            check(t, grinder.getSpeed() == 256, "Speed " + grinder.getSpeed());
            check(t, count(t, new BlockPos(4, 2, 4), Reg.SILICA_POWDER.get()) == 8, "Silica: " + count(t, new BlockPos(4, 2, 4), Reg.SILICA_POWDER.get()));
        });
    }

    /** Mixer over a Basin on the Electric Heater: steel, a heated recipe, without any blaze. */
    @GameTest(template = ROOM, timeoutTicks = 600)
    public static void steelWithoutABlaze(GameTestHelper t) {
        ElectricHeaterBlock.Entity heater = put(t, 4, 2, 4, Reg.ELECTRIC_HEATER.get().defaultBlockState());
        t.setBlock(new BlockPos(4, 3, 4), AllBlocks.BASIN.get());
        ElectricMixerBlock.Entity mixer = machine(t, 4, 5, 4, Reg.ELECTRIC_MIXER.get().defaultBlockState(), 256);
        BatteryBankBlock.Entity battery = full(t, 1, 2, 4);
        PowerGrids.connect(battery, 0, heater, 0, WireKind.HIGH_VOLTAGE);
        fill(t, new BlockPos(4, 3, 4), new ItemStack(Items.IRON_INGOT, 3));
        fill(t, new BlockPos(4, 3, 4), new ItemStack(Items.CHARCOAL, 2));
        t.succeedWhen(() -> check(t, count(t, new BlockPos(4, 3, 4), Reg.STEEL_INGOT.get()) == 3, "No steel yet, mixer at " + mixer.getSpeed()));
    }

    /** Four Rosin Flux, heated and stirred, give a bucket of what the Hydraulic Press is made with. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void rosinMeltsAndDoesNotHurt(GameTestHelper t) {
        BlockPos basin = new BlockPos(1, 3, 1);
        t.setBlock(basin.below(), AllBlocks.BLAZE_BURNER.getDefaultState().setValue(
                BlazeBurnerBlock.HEAT_LEVEL,
                BlazeBurnerBlock.HeatLevel.SMOULDERING));
        BlazeBurnerBlock.tryInsert(t.getBlockState(basin.below()), t.getLevel(),
                t.absolutePos(basin.below()), new ItemStack(Items.COAL), true, true, false);
        t.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        fill(t, basin, new ItemStack(Reg.ROSIN_FLUX.get(), 4));
        machine(t, 1, 5, 1, Reg.ELECTRIC_MIXER.get().defaultBlockState(), 256);
        t.setBlock(new BlockPos(6, 2, 6), BuiltInRegistries.BLOCK.get(Reg.MOLTEN_ROSIN.bucket.getId().withPath("molten_rosin")).defaultBlockState());
        var pig = t.spawn(EntityType.PIG, new BlockPos(6, 2, 6));
        t.succeedWhen(() -> {
            BasinBlockEntity be = t.getBlockEntity(basin);
            IFluidHandler tank = t.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), null);
            int amount = 0;
            for (int i = 0; tank != null && i < tank.getTanks(); i++) {
                FluidStack f = tank.getFluidInTank(i);
                amount += BuiltInRegistries.FLUID.getKey(f.getFluid()).getPath().equals("molten_rosin") ? f.getAmount() : 0;
            }
            check(t, amount == 1000, "One bucket, got " + amount + " mB");
            check(t, pig.getHealth() == pig.getMaxHealth(), "It must not burn");
        });
    }
}
