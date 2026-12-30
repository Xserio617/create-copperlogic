package com.cem.create_circuit.gametest;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.EntityType;
import com.cem.create_circuit.world.HangingWires;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.item.MultimeterItem;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.world.AlternatorBlock;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.ContactorBlock;
import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBlock;
import com.cem.create_circuit.world.ElectricBulbBlock;
import com.cem.create_circuit.world.ElectricMotorBlock;
import com.cem.create_circuit.world.ElectromagnetBlock;
import com.cem.create_circuit.world.GeneratorHousingBlock;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.RingGeneratorBlock;
import com.cem.create_circuit.world.SwitchBlock;
import com.cem.create_circuit.world.TransformerBlock;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Wires, generators, magnets, motors and everything else with terminals, in a real world. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PowerTests {

    private static final String ROOM = "empty";

    private PowerTests() {
    }

    private static void check(GameTestHelper t, boolean ok, String text) {
        if (!ok) {
            t.fail(text);
        }
    }

    /** Places a block and hands back its entity. */
    private static <E extends BlockEntity> E put(GameTestHelper t, int x, int y, int z, BlockState state) {
        t.setBlock(new BlockPos(x, y, z), state);
        return t.getBlockEntity(new BlockPos(x, y, z));
    }

    private static BatteryBankBlock.Entity battery(GameTestHelper t, int x, int y, int z, int fe) {
        BatteryBankBlock.Entity e = put(t, x, y, z, Reg.BATTERY_BANK.get().defaultBlockState());
        e.setEnergy(fe);
        return e;
    }

    private static ElectricBulbBlock.Entity bulb(GameTestHelper t, int x, int y, int z) {
        return put(t, x, y, z, Reg.ELECTRIC_BULB.get().defaultBlockState());
    }

    private static boolean lit(BlockEntity bulb) {
        return bulb.getLevel().getBlockState(bulb.getBlockPos()).getValue(ElectricBulbBlock.LIT);
    }

    /** Creative motor at the south end that turns what stands north of it. */
    private static void drive(GameTestHelper t, int x, int y, int z, int rpm) {
        BlockPos pos = new BlockPos(x, y, z);
        t.setBlock(pos, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(CreativeMotorBlock.FACING, Direction.NORTH));
        t.runAtTickTime(3, () -> ((CreativeMotorBlockEntity) t.getBlockEntity(pos)).getAllBehaviours().stream()
                .filter(b -> b instanceof ScrollValueBehaviour).forEach(b -> ((ScrollValueBehaviour) b).setValue(rpm)));
    }

    private static AlternatorBlock.Entity generator(GameTestHelper t, int x, int y, int z, int rpm) {
        drive(t, x, y, z + 1, rpm);
        return put(t, x, y, z, Reg.ALTERNATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
    }

    private static ElectromagnetBlock.Entity magnet(GameTestHelper t, int x, int y, int z, Direction pole) {
        return put(t, x, y, z, Reg.COPPER_COIL.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, pole));
    }

    private static void cord(BlockEntity a, BlockEntity b) {
        PowerGrids.connect(a, 0, b, 0, WireKind.CORD);
    }

    private static void line(BlockEntity a, int from, BlockEntity b, int to) {
        PowerGrids.connect(a, from, b, to, WireKind.HIGH_VOLTAGE);
    }

    private static float volts(BlockEntity be) {
        return ((Electric) be).ports().volts();
    }

    private static float amps(BlockEntity be) {
        return ((Electric) be).ports().amps();
    }

    /** What a player does: two clicks with wire, shears, and a block in the way. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void playerHangsAndCutsWires(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000), bulb = bulb(t, 6, 2, 1);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        ItemStack wire = new ItemStack(Reg.COPPER_WIRE.get(), 16);
        player.setItemInHand(InteractionHand.MAIN_HAND, wire);
        click(player, wire, battery, 0);
        click(player, wire, bulb, 0);
        t.runAtTickTime(5, () -> {
            check(t, !lit(bulb), "One wire is no circuit, but the bulb is lit");
            check(t, wire.getCount() == 14, "Five blocks need two pieces, left " + wire.getCount());
            click(player, wire, battery, 1);
            click(player, wire, bulb, 1);
        });
        t.runAtTickTime(10, () -> {
            check(t, lit(bulb), "Bulb should light with both wires, has " + volts(bulb) + " V");
            check(t, volts(bulb) > 45 && volts(bulb) < volts(battery), "Voltage should drop a little on the way: "
                    + volts(battery) + " V to " + volts(bulb) + " V");
            check(t, Math.abs(amps(battery) - amps(bulb)) < 0.01, "The same current flows everywhere: " + amps(battery) + ", " + amps(bulb));
            check(t, PowerGrids.strip(bulb, 0) == 1, "Shears give back the wire");
        });
        t.runAtTickTime(15, () -> {
            check(t, !lit(bulb), "Bulb should go out when a wire is cut");
            check(t, ((Electric) battery).ports().links().size() == 1, "The battery must forget the cut wire");
            t.setBlock(new BlockPos(3, 2, 1), Blocks.STONE);
            check(t, "blocked".equals(PowerGrids.refuse(t.getLevel(), battery, 0, bulb, 0, WireKind.COPPER)), "A stone should be in the way");
            t.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        });
        t.runAtTickTime(20, () -> {
            check(t, ((Electric) bulb).ports().links().isEmpty(), "Wires fall off with the block at the other end");
            t.succeed();
        });
    }

    /** A bare wire hurts, one wrapped in Dried Kelp does not; dye needs the wrapping, a cord needs nothing. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void bareWiresHurtUntilWrapped(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000), bulb = bulb(t, 6, 2, 1), far = bulb(t, 6, 2, 5);
        PowerGrids.connect(battery, 0, bulb, 0, WireKind.COPPER);
        // the way back goes around, so that no wire hides another
        BlockEntity corner = put(t, 1, 2, 6, Reg.CONNECTOR.get().defaultBlockState());
        PowerGrids.connect(battery, 1, corner, 1, WireKind.COPPER);
        PowerGrids.connect(corner, 1, bulb, 1, WireKind.COPPER);
        cord(battery, far);
        List<Ports.Link> links = ((Electric) bulb).ports().links();
        Vec3 wire = HangingWires.path(battery, ((Electric) battery).ports().links().getFirst())[5];
        Pig victim = t.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 1));
        Pig careful = t.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 5));
        victim.setNoGravity(true);
        careful.setNoGravity(true);
        victim.moveTo(wire.x, wire.y - 0.4, wire.z);
        Vec3 corded = HangingWires.path(far, ((Electric) far).ports().links().getFirst())[2];
        careful.moveTo(corded.x, corded.y - 0.4, corded.z);

        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        ItemStack kelp = new ItemStack(Items.DRIED_KELP, 8), dye = new ItemStack(Items.LIME_DYE, 8);
        float[] health = new float[1];
        t.runAtTickTime(30, () -> {
            check(t, victim.getHealth() < victim.getMaxHealth(), "A bare wire with 48 V should hurt");
            check(t, careful.getHealth() == careful.getMaxHealth(), "A cord is safe");
            for (Ports.Link link : List.copyOf(links)) {
                Vec3 at = HangingWires.path(bulb, link)[4];
                player.moveTo(at.x, at.y + 1.5 - player.getEyeHeight(), at.z);
                player.lookAt(EntityAnchorArgument.Anchor.EYES, at);
                use(player, dye);
                check(t, !link.covered(), "Dye does not hold on bare metal");
                use(player, kelp);
                check(t, link.covered() && link.color() == null, "Dried Kelp should wrap the wire");
                use(player, kelp);
                use(player, dye);
                check(t, link.color() == DyeColor.LIME, "A wrapped wire takes dye");
            }
            check(t, kelp.getCount() == 6 && dye.getCount() == 6, "One piece for each wire, left " + kelp.getCount() + " and " + dye.getCount());
            check(t, ((Electric) battery).ports().links().stream().filter(Ports.Link::covered).count() == 1, "Both ends must know the wrapping");
            var tag = bulb.saveWithoutMetadata(t.getLevel().registryAccess());
            bulb.loadWithComponents(tag, t.getLevel().registryAccess());
            check(t, links.size() == 2 && links.stream().allMatch(l -> l.covered() && l.color() == DyeColor.LIME), "The wrapping must be saved");
            // a shock throws it in a random direction, maybe against the wire that is still bare
            victim.setDeltaMovement(Vec3.ZERO);
            victim.moveTo(wire.x, wire.y - 0.4, wire.z);
            victim.setHealth(victim.getMaxHealth());
        });
        t.runAtTickTime(60, () -> {
            check(t, lit(bulb), "The wire still works");
            check(t, victim.position().distanceTo(wire) < 0.5, "The pig should still touch the wire, it is at " + t.relativeVec(victim.position()));
            check(t, victim.getHealth() == victim.getMaxHealth(), "A wrapped wire is safe, but the pig was hurt by " + victim.getLastDamageSource() + " at " + t.relativeVec(victim.position()));
            PowerGrids.strip(bulb, -1);
            t.assertItemEntityCountIs(Items.DRIED_KELP, new BlockPos(6, 2, 1), 3, 2);
            t.succeed();
        });
    }

    /** Both cores of a high-voltage line are wrapped at once, and it hurts more. */
    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void highVoltageLineIsWrappedWhole(GameTestHelper t) {
        BlockEntity a = put(t, 1, 2, 1, Reg.INSULATOR.get().defaultBlockState()), b = put(t, 6, 2, 1, Reg.INSULATOR.get().defaultBlockState());
        line(a, 0, b, 0);
        Ports.cover(b, ((Electric) b).ports().links().getLast(), DyeColor.RED);
        for (BlockEntity be : List.of(a, b)) {
            check(t, ((Electric) be).ports().links().size() == 2 && ((Electric) be).ports().links().stream().allMatch(l -> l.covered() && l.color() == DyeColor.RED),
                    "Both cores belong together");
        }
        t.succeed();
    }

    /** A click into the air or on a block behind the wire. */
    private static void use(Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        CommonHooks.onItemRightClick(player, InteractionHand.MAIN_HAND);
    }

    private static void click(Player player, ItemStack stack, BlockEntity be, int terminal) {
        stack.getItem().onItemUseFirst(stack, new UseOnContext(be.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Ports.end(be, terminal), Direction.UP, be.getBlockPos(), false)));
    }

    private static void cut(Player player, ItemStack tool, BlockPos pos, Vec3 at) {
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, new BlockHitResult(at, Direction.UP, pos, false));
    }

    /** Scissors take one wire, all wires of a block when sneaking, and ribbon cable; shears only wires. */
    @GameTest(template = ROOM, timeoutTicks = 40)
    public static void scissorsCutWiresAndRibbonCable(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000), bulb = bulb(t, 6, 2, 1);
        BlockPos ribbon = new BlockPos(3, 2, 5);
        t.setBlock(ribbon, Reg.CABLE.get());
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        ItemStack scissors = new ItemStack(Reg.CABLE_SCISSORS.get()), shears = new ItemStack(Items.SHEARS);
        List<Ports.Link> links = ((Electric) bulb).ports().links();
        PowerGrids.connect(battery, 0, bulb, 0, WireKind.COPPER);
        PowerGrids.connect(battery, 1, bulb, 1, WireKind.COPPER);

        cut(player, scissors, bulb.getBlockPos(), Ports.end(bulb, 0));
        check(t, links.size() == 1 && links.getFirst().from == 1, "One click takes one wire, left " + links.size());
        PowerGrids.connect(battery, 0, bulb, 0, WireKind.COPPER);
        player.setShiftKeyDown(true);
        cut(player, scissors, bulb.getBlockPos(), Ports.end(bulb, 0));
        player.setShiftKeyDown(false);
        check(t, links.isEmpty(), "Sneaking takes all wires, left " + links.size());
        t.assertItemEntityCountIs(Reg.COPPER_WIRE.get(), new BlockPos(6, 2, 1), 3, 3);

        PowerGrids.connect(battery, 0, bulb, 0, WireKind.COPPER);
        cut(player, shears, bulb.getBlockPos(), Ports.end(bulb, 0));
        check(t, links.isEmpty() && shears.getDamageValue() == 1, "Shears still take a wire");
        cut(player, shears, t.absolutePos(ribbon), t.absolutePos(ribbon).getCenter());
        t.assertBlockPresent(Reg.CABLE.get(), ribbon);
        cut(player, scissors, t.absolutePos(ribbon), t.absolutePos(ribbon).getCenter());
        t.assertBlockPresent(Blocks.AIR, ribbon);
        t.assertItemEntityPresent(Reg.CABLE_ITEM.get(), ribbon, 2);
        check(t, scissors.getDamageValue() == 3, "Three cuts, three points of wear: " + scissors.getDamageValue());
        t.succeed();
    }

    /** The beginner's set-up: generator, magnets that need no wires, one cord to the battery, one to a bulb. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void magnetsRaiseVoltageAndChargeBattery(GameTestHelper t) {
        AlternatorBlock.Entity generator = generator(t, 3, 2, 3, 128);
        BatteryBankBlock.Entity battery = battery(t, 6, 2, 1, 100_000);
        BlockEntity bulb = bulb(t, 1, 2, 1), rectifier = put(t, 3, 2, 1, Reg.RECTIFIER.get().defaultBlockState());
        cord(generator, rectifier);
        PowerGrids.connect(rectifier, 2, battery, 0, WireKind.CORD);
        cord(battery, bulb);
        int[] before = new int[1];
        float[] stress = new float[1];
        t.runAtTickTime(40, () -> {
            check(t, amps(generator) < 1e-3, "32 V cannot charge a battery, and the battery must not turn the generator: " + amps(generator) + " A");
            stress[0] = generator.calculateStressApplied();
            magnet(t, 2, 2, 3, Direction.EAST);
            magnet(t, 4, 2, 3, Direction.WEST);
            magnet(t, 3, 3, 3, Direction.UP); // looks away and must not count
        });
        t.runAtTickTime(140, () -> before[0] = battery.energy().getEnergyStored());
        t.runAtTickTime(200, () -> {
            check(t, generator.field() > 1.5 && generator.field() < 2, "Two magnets should give a field near 1.8, got " + generator.field());
            int gain = battery.energy().getEnergyStored() - before[0];
            check(t, gain > 60 * 200, "Battery should charge well, got " + gain + " FE in 60 ticks at " + amps(generator) + " A");
            check(t, amps(generator) < 20.5, "The regulator limits the current: " + amps(generator));
            check(t, Math.abs(((Electric) generator).ports().hertz() - 51.2) < 0.1 && ((Electric) battery).ports().hertz() == 0,
                    "AC in front, DC behind: " + ((Electric) generator).ports().hertz() + " Hz");
            check(t, volts(battery) < 60, "The battery should hold the line near 48 V, got " + volts(battery));
            check(t, generator.calculateStressApplied() > stress[0] + 50, "Power must cost stress: " + stress[0] + " to " + generator.calculateStressApplied());
            // stress for what arrives: never below what a motor could give back
            double paid = generator.calculateStressApplied() * 128 / (gain / 60.0);
            check(t, paid > 120, "Only " + paid + " SU for each FE");
            check(t, lit(bulb), "Bulb should be lit at " + volts(bulb) + " V");
            check(t, Sensors.read(t.getLevel(), generator.getBlockPos(), Direction.UP, Sensors.Mode.VOLTAGE.ordinal()) > 45, "Voltage sensor");
            t.succeed();
        });
    }

    /** The first try of the handbook: one magnet charges, and once the battery is full the bulb must not burn out. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void firstTryIsSafeWithAFullBattery(GameTestHelper t) {
        AlternatorBlock.Entity generator = generator(t, 3, 2, 3, 128);
        magnet(t, 3, 3, 3, Direction.DOWN);
        BatteryBankBlock.Entity battery = battery(t, 6, 2, 1, 100_000);
        ElectricBulbBlock.Entity bulb = bulb(t, 1, 2, 1);
        BlockEntity rectifier = put(t, 3, 2, 1, Reg.RECTIFIER.get().defaultBlockState());
        cord(generator, rectifier);
        PowerGrids.connect(rectifier, 2, battery, 0, WireKind.CORD);
        cord(battery, bulb);
        t.runAtTickTime(100, () -> {
            check(t, battery.energy().getEnergyStored() > 101_000, "One magnet should charge, has " + battery.energy().getEnergyStored() + " FE");
            battery.setEnergy(250_000);
        });
        t.runAtTickTime(250, () -> {
            check(t, volts(bulb) > 52 && !bulb.isBurnt() && lit(bulb), "The bulb burnt at " + volts(bulb) + " V");
            t.succeed();
        });
    }

    /** A generator on a weak shaft takes what is there and does not stall it, and no power comes from nowhere. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void generatorNeverStallsItsShaft(GameTestHelper t) {
        BatteryBankBlock.Entity from = battery(t, 1, 2, 1, 200_000), to = battery(t, 6, 2, 1, 10_000);
        ElectricMotorBlock.Entity motor = put(t, 4, 2, 6, Reg.MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        AlternatorBlock.Entity generator = put(t, 4, 2, 5, Reg.ALTERNATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        for (Direction side : new Direction[]{Direction.EAST, Direction.WEST, Direction.UP}) {
            magnet(t, 4 + side.getStepX(), 2 + side.getStepY(), 5, side.getOpposite());
        }
        // the magnets of the generator alone need about 2000 SU, a bare motor could not even feed those
        magnet(t, 3, 2, 6, Direction.EAST);
        magnet(t, 5, 2, 6, Direction.WEST);
        BlockEntity rectifier = put(t, 6, 2, 3, Reg.RECTIFIER.get().defaultBlockState());
        cord(from, motor);
        cord(generator, rectifier);
        PowerGrids.connect(rectifier, 2, to, 0, WireKind.CORD);
        int[] before = new int[2];
        t.runAtTickTime(150, () -> {
            before[0] = from.energy().getEnergyStored();
            before[1] = to.energy().getEnergyStored();
        });
        for (int tick = 150; tick < 300; tick += 5) {
            t.runAtTickTime(tick, () -> check(t, !generator.isOverStressed() && generator.getSpeed() != 0, "The generator stalled its shaft"));
        }
        t.runAtTickTime(300, () -> {
            int spent = before[0] - from.energy().getEnergyStored(), won = to.energy().getEnergyStored() - before[1];
            check(t, won > 150, "Some power should arrive, got " + won + " FE of " + spent);
            check(t, won < spent * 0.8, "Power from nowhere: " + won + " FE of " + spent);
            t.succeed();
        });
    }

    /** Voltage gives speed, polarity gives direction, magnets give strength, and work costs power. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void motorFollowsVoltagePolarityAndMagnets(GameTestHelper t) {
        BatteryBankBlock.Entity battery = battery(t, 1, 2, 1, 125_000);
        BlockState facing = Reg.MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH);
        ElectricMotorBlock.Entity motor = put(t, 3, 2, 5, facing), reversed = put(t, 6, 2, 5, facing);
        cord(battery, motor);
        PowerGrids.connect(battery, 0, reversed, 1, WireKind.COPPER);
        PowerGrids.connect(battery, 1, reversed, 0, WireKind.COPPER);
        float[] weak = new float[2];
        t.runAtTickTime(40, () -> {
            check(t, Math.abs(Math.abs(motor.getSpeed()) - 96) <= 8, "48 V should give about 96 RPM, got " + motor.getSpeed());
            check(t, motor.getSpeed() == -reversed.getSpeed(), "Swapped wires should turn it round: " + motor.getSpeed() + ", " + reversed.getSpeed());
            weak[0] = motor.calculateAddedStressCapacity();
            weak[1] = amps(motor);
            magnet(t, 2, 2, 5, Direction.EAST);
            magnet(t, 4, 2, 5, Direction.WEST);
            // a load on the shaft
            t.setBlock(new BlockPos(3, 2, 4), Reg.DYNAMO.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        });
        t.runAtTickTime(140, () -> {
            check(t, motor.calculateAddedStressCapacity() > weak[0] * 2, "Magnets should make it stronger: " + weak[0] + " to " + motor.calculateAddedStressCapacity());
            check(t, amps(motor) > weak[1] * 3, "Work should cost current: " + weak[1] + " A to " + amps(motor) + " A");
            double watts = motor.ports().watts(), made = Math.abs(((KineticBlockEntity) t.getBlockEntity(new BlockPos(3, 2, 4))).getSpeed()) / 4;
            check(t, made > 0 && watts > made, "A motor with a Dynamo must lose power: " + watts + " W in, " + made + " FE out");
            motor.setRemoteControl(false);
        });
        t.runAtTickTime(170, () -> {
            check(t, motor.getSpeed() == 0, "Switched off it should stand still");
            t.succeed();
        });
    }

    /** The panel of the motor sets speed and direction, and the setting is kept. */
    @GameTest(template = ROOM, timeoutTicks = 120)
    public static void motorTurnsAsItIsSet(GameTestHelper t) {
        BatteryBankBlock.Entity battery = battery(t, 1, 2, 1, 200_000);
        ElectricMotorBlock.Entity motor = put(t, 3, 2, 5, Reg.MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        cord(battery, motor);
        float[] first = new float[1];
        t.runAtTickTime(40, () -> {
            first[0] = motor.getSpeed();
            motor.setTarget(-128);
        });
        t.runAtTickTime(70, () -> {
            check(t, first[0] != 0 && motor.getSpeed() == -Math.signum(first[0]) * 128, "Set to -128 it turns with " + motor.getSpeed() + ", before " + first[0]);
            motor.setTarget(500);
        });
        t.runAtTickTime(100, () -> {
            check(t, Math.abs(motor.getSpeed()) == 128, "It should stop at 128, got " + motor.getSpeed());
            t.succeed();
        });
    }

    /** Redstone, for example from a circuit board, or a click closes the contactor. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void contactorObeysRedstone(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000), bulb = bulb(t, 6, 2, 1);
        BlockPos pos = new BlockPos(3, 2, 1);
        ContactorBlock.Entity contactor = put(t, 3, 2, 1, Reg.CONTACTOR.get().defaultBlockState());
        cord(battery, contactor);
        PowerGrids.connect(contactor, 2, bulb, 0, WireKind.CORD);
        t.runAtTickTime(5, () -> {
            check(t, !lit(bulb), "Open contactor");
            t.setBlock(pos.south(), Blocks.REDSTONE_BLOCK);
        });
        t.runAtTickTime(12, () -> {
            check(t, lit(bulb), "Redstone should close it");
            t.setBlock(pos.south(), Blocks.AIR);
        });
        t.runAtTickTime(19, () -> {
            check(t, !lit(bulb), "Without redstone it should open");
            t.useBlock(pos, t.makeMockPlayer(GameType.SURVIVAL));
        });
        t.runAtTickTime(26, () -> {
            check(t, lit(bulb), "A click should close it");
            t.useBlock(pos, t.makeMockPlayer(GameType.SURVIVAL));
        });
        t.runAtTickTime(33, () -> {
            check(t, !lit(bulb), "Another click should open it");
            t.succeed();
        });
    }

    /** A closed contactor passes a short circuit on; the fuse box in front of it cuts and saves the wires. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void fuseBoxCutsShortCircuit(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000), bulb = bulb(t, 6, 2, 1);
        FuseBoxBlock.Entity fuses = put(t, 3, 2, 1, Reg.FUSE_BOX.get().defaultBlockState());
        ContactorBlock.Entity contactor = put(t, 3, 2, 4, Reg.CONTACTOR.get().defaultBlockState());
        cord(battery, fuses);
        PowerGrids.connect(fuses, 2, contactor, 0, WireKind.CORD);
        PowerGrids.connect(contactor, 2, bulb, 0, WireKind.CORD);
        contactor.setRemoteControl(true);
        t.runAtTickTime(12, () -> {
            check(t, lit(bulb) && !fuses.overloaded(), "A new fuse box should let current through");
            PowerGrids.connect(bulb, 0, contactor, 3, WireKind.COPPER);
        });
        t.runAtTickTime(40, () -> {
            check(t, fuses.overloaded() && !fuses.getBlockState().getValue(SwitchBlock.CLOSED), "A short circuit should open it");
            check(t, contactor.getBlockState().getValue(SwitchBlock.CLOSED), "The contactor should stay as it is");
            check(t, ((Electric) battery).ports().links().size() == 2 && contactor.ports().links().size() >= 4, "It should save the wires");
            t.succeed();
        });
    }

    /** Each limit cuts at once and only when it is set; a changed limit and a click bring the current back. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void fuseBoxKeepsItsLimits(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000);
        FuseBoxBlock.Entity byVolts = put(t, 3, 2, 1, Reg.FUSE_BOX.get().defaultBlockState());
        FuseBoxBlock.Entity byAmps = put(t, 3, 2, 4, Reg.FUSE_BOX.get().defaultBlockState());
        BlockEntity bulb = bulb(t, 6, 2, 1);
        ResistorBlock.Entity load = put(t, 6, 2, 4, Reg.RESISTOR.get().defaultBlockState());
        load.setCode(new ColorCode(1, 0, 0));
        cord(battery, byVolts);
        cord(battery, byAmps);
        PowerGrids.connect(byVolts, 2, bulb, 0, WireKind.CORD);
        PowerGrids.connect(byAmps, 2, load, 0, WireKind.CORD);
        byVolts.setLimits(40, 0);
        byAmps.setLimits(0, 4);
        t.runAtTickTime(9, () -> {
            check(t, byVolts.overloaded() && !lit(bulb), "48 V should trip a limit of 40 V");
            check(t, byAmps.overloaded() && amps(load) == 0, "Almost 5 A should trip a limit of 4 A, now " + amps(load));
            byVolts.setLimits(60, 0);
            byAmps.setLimits(0, 0);
            Player player = t.makeMockPlayer(GameType.SURVIVAL);
            t.useBlock(new BlockPos(3, 2, 1), player);
            t.useBlock(new BlockPos(3, 2, 4), player);
        });
        t.runAtTickTime(30, () -> {
            check(t, !byVolts.overloaded() && lit(bulb), "Below 60 V it should stay closed");
            check(t, !byAmps.overloaded() && amps(load) > 4, "Without a limit nothing should cut " + amps(load) + " A");
            byVolts.setLimits(99_999, -5);
            check(t, byVolts.voltLimit() == FuseBoxBlock.MAX_VOLTS && byVolts.ampLimit() == 0, "Limits must stay in range");
            byAmps.setLimits(300, 7);
            FuseBoxBlock.Entity copy = new FuseBoxBlock.Entity(byAmps.getBlockPos(), byAmps.getBlockState());
            copy.loadWithComponents(byAmps.saveWithoutMetadata(t.getLevel().registryAccess()), t.getLevel().registryAccess());
            check(t, copy.voltLimit() == 300 && copy.ampLimit() == 7, "Limits should be saved");
            t.succeed();
        });
    }

    /** The plain switch follows the hand only, and a short circuit behind it melts the wire. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void switchProtectsNothing(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 250_000), bulb = bulb(t, 6, 2, 1);
        BlockEntity power = put(t, 3, 2, 1, Reg.SWITCH.get().defaultBlockState());
        cord(battery, power);
        PowerGrids.connect(power, 2, bulb, 0, WireKind.CORD);
        BlockPos at = new BlockPos(3, 2, 1);
        t.setBlock(at.south(), Blocks.REDSTONE_BLOCK);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        t.runAtTickTime(5, () -> {
            check(t, !lit(bulb), "Redstone must not close it");
            t.useBlock(at, player);
        });
        t.runAtTickTime(10, () -> {
            check(t, lit(bulb), "A click should close it");
            t.useBlock(at, player);
        });
        t.runAtTickTime(15, () -> {
            check(t, !lit(bulb), "A second click should open it");
            PowerGrids.connect(power, 2, bulb, 1, WireKind.COPPER);
            t.useBlock(at, player);
        });
        t.runAtTickTime(120, () -> {
            check(t, t.getBlockState(at).getValue(SwitchBlock.CLOSED), "It must not open by itself");
            check(t, ((Electric) battery).ports().links().size() + ((Electric) bulb).ports().links().size() < 5, "A wire should have melted");
            t.succeed();
        });
    }

    /** Ohm's law in the world, whichever way round; too much heat burns it. */
    @GameTest(template = ROOM, timeoutTicks = 500)
    public static void resistorHoldsCurrentBackAndBurns(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000);
        ResistorBlock.Entity resistor = put(t, 4, 2, 1, Reg.RESISTOR.get().defaultBlockState());
        PowerGrids.connect(battery, 1, resistor, 0, WireKind.COPPER);
        PowerGrids.connect(battery, 0, resistor, 1, WireKind.COPPER);
        t.runAtTickTime(5, () -> {
            check(t, Math.abs(amps(resistor) - volts(battery) / 470) < 0.002, "470 ohms let through " + amps(resistor) + " A");
            resistor.setCode(new ColorCode(1, 0, 1));
        });
        t.runAtTickTime(10, () -> {
            check(t, Math.abs(amps(resistor) - volts(battery) / 100) < 0.01, "100 ohms let through " + amps(resistor) + " A");
            ResistorBlock.Entity copy = new ResistorBlock.Entity(resistor.getBlockPos(), resistor.getBlockState());
            copy.loadWithComponents(resistor.saveWithoutMetadata(t.getLevel().registryAccess()), t.getLevel().registryAccess());
            check(t, copy.code().equals(new ColorCode(1, 0, 1)), "The rings should be saved, got " + copy.code());
        });
        // three batteries in series push about 14 A through 10 ohms: four times the heat it stands
        BlockEntity a = battery(t, 1, 2, 5, 250_000), b = battery(t, 3, 2, 5, 250_000), c = battery(t, 5, 2, 5, 250_000);
        ResistorBlock.Entity hot = put(t, 7, 2, 5, Reg.RESISTOR.get().defaultBlockState());
        hot.setCode(new ColorCode(1, 0, 0));
        PowerGrids.connect(a, 1, b, 0, WireKind.COPPER);
        PowerGrids.connect(b, 1, c, 0, WireKind.COPPER);
        PowerGrids.connect(a, 0, hot, 0, WireKind.COPPER);
        PowerGrids.connect(c, 1, hot, 1, WireKind.COPPER);
        t.runAtTickTime(60, () -> check(t, !hot.isRemoved() && hot.ports().strain() > 0.1, "It should warn first, strain " + hot.ports().strain()));
        t.runAtTickTime(350, () -> {
            check(t, hot.isRemoved(), "It should have burnt, strain " + hot.ports().strain() + ", " + volts(hot) + " V");
            check(t, !resistor.isRemoved(), "The other one is fine");
            t.succeed();
        });
    }

    /** Up with one, down with the next, and the ratio can be changed. */
    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void transformersStepUpAndDown(GameTestHelper t) {
        BlockEntity generator = generator(t, 1, 2, 2, 192), bulb = bulb(t, 1, 2, 6);
        TransformerBlock.Entity up = put(t, 4, 2, 1, Reg.TRANSFORMER.get().defaultBlockState());
        TransformerBlock.Entity down = put(t, 4, 2, 6, Reg.TRANSFORMER.get().defaultBlockState());
        BlockEntity insulator = put(t, 7, 2, 3, Reg.INSULATOR.get().defaultBlockState());
        PowerGrids.connect(generator, 0, up, 2, WireKind.CORD);
        line(up, 0, insulator, 0);
        line(insulator, 0, down, 0);
        PowerGrids.connect(down, 2, bulb, 0, WireKind.CORD);
        t.runAtTickTime(40, () -> {
            check(t, volts(generator) > 45 && Math.abs(volts(insulator) - 4 * volts(generator)) < 3, "4:1 should give four times " + volts(generator) + " V, got " + volts(insulator));
            check(t, lit(bulb) && Math.abs(volts(bulb) - volts(generator)) < 1, "And back to " + volts(bulb) + " V");
            check(t, Math.abs(amps(up) * 4 - amps(generator)) < 0.02, "A quarter of the current: " + amps(up) + " A of " + amps(generator) + " A");
            up.setTurns(99, 0);
            check(t, up.highTurns() == 20 && up.lowTurns() == 1, "Turns must stay in range");
            up.setTurns(3, 8);
            check(t, up.highTurns() == 8 && up.lowTurns() == 8, "The tall side never has fewer turns");
            up.setTurns(20, 3);
        });
        t.runAtTickTime(45, () -> {
            check(t, Math.abs(volts(insulator) - 20 / 3.0 * volts(generator)) < 4, "20:3 gives " + volts(insulator) + " V");
            check(t, Math.abs(down.lowVolts() - volts(insulator) / 4) < 1, "The other one stays at 4:1");
            t.succeed();
        });
    }

    /** The turns survive a save, and a ratio from before 2.14 stays what it was. */
    @GameTest(template = ROOM)
    public static void transformerRemembersItsTurns(GameTestHelper t) {
        TransformerBlock.Entity transformer = put(t, 3, 2, 3, Reg.TRANSFORMER.get().defaultBlockState());
        var registries = t.getLevel().registryAccess();
        transformer.setTurns(20, 3);
        var saved = transformer.saveWithoutMetadata(registries);
        transformer.setTurns(5, 5);
        transformer.loadWithComponents(saved, registries);
        check(t, transformer.highTurns() == 20 && transformer.lowTurns() == 3, "Forgot 20 to 3");
        saved.remove("HighTurns");
        saved.remove("LowTurns");
        saved.putInt("Choice", 4);
        transformer.loadWithComponents(saved, registries);
        check(t, transformer.ratio() == 6, "An old 6:1 became " + transformer.ratio());
        t.succeed();
    }

    /** Direct current: nothing gets through the transformer, a battery takes no charge from AC, a motor does not turn. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void wrongKindOfCurrentDoesNothing(GameTestHelper t) {
        BatteryBankBlock.Entity full = battery(t, 1, 2, 1, 200_000), empty = battery(t, 6, 2, 4, 1_000);
        TransformerBlock.Entity transformer = put(t, 3, 2, 1, Reg.TRANSFORMER.get().defaultBlockState());
        BlockEntity dark = bulb(t, 6, 2, 1);
        PowerGrids.connect(full, 0, transformer, 2, WireKind.CORD);
        PowerGrids.connect(transformer, 0, dark, 0, WireKind.CORD);
        BlockEntity generator = generator(t, 1, 2, 4, 192);
        ElectricMotorBlock.Entity motor = put(t, 3, 2, 6, Reg.MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        BlockEntity bulb = bulb(t, 6, 2, 6);
        cord(generator, motor);
        cord(generator, bulb);
        t.runAtTickTime(60, () -> {
            check(t, transformer.wrong() && volts(dark) == 0 && !lit(dark), "DC went through the transformer: " + volts(dark) + " V");
            check(t, volts(generator) > 45 && motor.getGeneratedSpeed() == 0, "The motor should stand still at " + volts(motor) + " V AC");
            check(t, lit(bulb), "but a bulb shines with AC too: " + volts(bulb) + " V");
            check(t, says(PowerGrids.measure(t.getLevel(), generator, 0, generator, 1), "volts")
                    && MultimeterItem.read(MultimeterItem.Mode.AUTO, PowerGrids.measure(t.getLevel(), generator, 0, generator, 1), null).text().toString().contains("AC, 77 Hz"), "Meter");
            cord(generator, empty);
        });
        t.runAtTickTime(80, () -> {
            check(t, empty.energy().getEnergyStored() <= 1_000, "AC charged the battery: " + empty.energy().getEnergyStored());
            t.succeed();
        });
    }

    /** About 1000 V: the cord melts, the line does not. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void onlyTheLineStandsHighVoltage(GameTestHelper t) {
        BlockEntity generator = generator(t, 1, 2, 2, 192);
        TransformerBlock.Entity up = put(t, 3, 2, 1, Reg.TRANSFORMER.get().defaultBlockState());
        up.setTurns(20, 1);
        BlockEntity first = put(t, 6, 2, 1, Reg.INSULATOR.get().defaultBlockState());
        BlockEntity second = put(t, 6, 2, 5, Reg.INSULATOR.get().defaultBlockState());
        PowerGrids.connect(generator, 0, up, 2, WireKind.CORD);
        line(up, 0, first, 0);
        PowerGrids.connect(first, 0, second, 0, WireKind.CORD);
        t.runAtTickTime(20, () -> check(t, volts(second) > 900, "20:1 should give about 1000 V, got " + volts(second)));
        t.runAtTickTime(200, () -> {
            check(t, ((Electric) second).ports().links().isEmpty(), "The cord should have melted");
            check(t, ((Electric) first).ports().links().size() == 2 && volts(first) > 900, "The line should hold");
            check(t, ((Electric) generator).ports().links().size() == 2, "The cord on the low side is fine");
            t.succeed();
        });
    }

    /** Reach of the wires, and wires from worlds before 2.8. */
    @GameTest(template = ROOM)
    public static void lineReachesFurther(GameTestHelper t) {
        BlockEntity low = put(t, 4, 2, 4, Reg.INSULATOR.get().defaultBlockState());
        BlockPos high = new BlockPos(4, 60, 4);
        t.setBlock(high, Reg.INSULATOR.get().defaultBlockState());
        BlockEntity far = t.getBlockEntity(high);
        check(t, "far".equals(PowerGrids.refuse(t.getLevel(), low, 0, far, 0, WireKind.CORD)), "58 blocks are too far for a cord");
        String line = PowerGrids.refuse(t.getLevel(), low, 0, far, 0, WireKind.HIGH_VOLTAGE);
        check(t, !"far".equals(line), "but not for the line, got " + line);
        t.setBlock(high, Blocks.AIR);

        BlockEntity a = battery(t, 1, 2, 1, 0), b = battery(t, 6, 2, 1, 0);
        cord(a, b);
        var tag = a.saveWithoutMetadata(t.getLevel().registryAccess());
        for (var wire : tag.getList("Wires", Tag.TAG_COMPOUND)) {
            ((CompoundTag) wire).remove("Kind");
            ((CompoundTag) wire).putBoolean("Cord", true);
        }
        a.loadWithComponents(tag, t.getLevel().registryAccess());
        check(t, ((Electric) a).ports().links().size() == 2 && ((Electric) a).ports().links().stream().allMatch(l -> l.kind == WireKind.CORD),
                "Old cords should stay cords");
        t.succeed();
    }

    /** What the two probes say: voltage, drop on a wire, nothing between, and resistance once the power is off. */
    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void multimeterMeasures(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 1, 200_000), alone = bulb(t, 7, 2, 7);
        BlockEntity power = put(t, 3, 2, 1, Reg.SWITCH.get().defaultBlockState().setValue(SwitchBlock.CLOSED, true));
        ResistorBlock.Entity resistor = put(t, 6, 2, 1, Reg.RESISTOR.get().defaultBlockState());
        cord(battery, power);
        PowerGrids.connect(power, 2, resistor, 0, WireKind.CORD);
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        t.runAtTickTime(5, () -> {
            PowerGrids.Reading r = PowerGrids.measure(t.getLevel(), battery, 0, battery, 1);
            check(t, r.volts() > 45 && says(r, "volts"), "Battery: " + r);
            check(t, says(PowerGrids.measure(t.getLevel(), battery, 1, battery, 0), "reversed"), "The other way round");
            r = PowerGrids.measure(t.getLevel(), battery, 0, power, 0);
            check(t, Math.abs(r.amps() - amps(resistor)) < 1e-3 && says(r, "wire"), "Wire: " + r);
            check(t, says(MultimeterItem.Mode.AMPS, r, "amps") && says(MultimeterItem.Mode.VOLTS, r, "lost"), "Wire with a set dial: " + r);
            r = PowerGrids.measure(t.getLevel(), battery, 0, battery, 1);
            check(t, says(MultimeterItem.Mode.OHMS, r, "live") && says(MultimeterItem.Mode.AMPS, r, "no_amps"), "Battery with a set dial: " + r);
            check(t, says(PowerGrids.measure(t.getLevel(), battery, 0, alone, 0), "open"), "No wire leads to the other bulb");
            ItemStack meter = new ItemStack(Reg.MULTIMETER.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, meter);
            click(player, meter, battery, 0);
            check(t, meter.has(Reg.WIRE_START.get()), "The first probe should stay");
            click(player, meter, battery, 1);
            check(t, !meter.has(Reg.WIRE_START.get()), "The second one ends it");
            check(t, "100 V".equals(meter.get(Reg.METER_SCREEN.get())) && meter.getOrDefault(Reg.METER_NEEDLE.get(), 0f) > 0.45,
                    "Range " + meter.get(Reg.METER_SCREEN.get()) + ", needle at " + meter.get(Reg.METER_NEEDLE.get()));
            player.setShiftKeyDown(true);
            click(player, meter, battery, 0);
            check(t, MultimeterItem.mode(meter) == MultimeterItem.Mode.VOLTS && !meter.has(Reg.WIRE_START.get()), "Sneaking turns the dial and touches nothing");
            for (int i = 0; i < 3; i++) {
                meter.use(t.getLevel(), player, InteractionHand.MAIN_HAND);
            }
            check(t, MultimeterItem.mode(meter) == MultimeterItem.Mode.AUTO, "In the air it turns on, and back to the start");
            player.setShiftKeyDown(false);
            t.useBlock(new BlockPos(3, 2, 1), player);
        });
        t.runAtTickTime(10, () -> {
            PowerGrids.Reading r = PowerGrids.measure(t.getLevel(), resistor, 0, resistor, 1);
            check(t, Math.abs(r.ohms() - 470) < 1 && says(r, "ohms"), "Resistor without power: " + r);
            r = PowerGrids.measure(t.getLevel(), power, 2, resistor, 0);
            check(t, r.ohms() < 1 && says(r, "joined"), "Wire without power: " + r);
            check(t, says(MultimeterItem.Mode.OHMS, r, "joined") && says(MultimeterItem.Mode.VOLTS, r, "volts"), "The same with a set dial: " + r);
            t.succeed();
        });
    }

    private static boolean says(PowerGrids.Reading r, String key) {
        return says(MultimeterItem.Mode.AUTO, r, key);
    }

    private static boolean says(MultimeterItem.Mode mode, PowerGrids.Reading r, String key) {
        return MultimeterItem.read(mode, r, null).text().getContents() instanceof TranslatableContents c && c.getKey().equals("meter.create_circuit." + key);
    }

    /** Without protection the wire is the fuse; and a bulb does not survive two batteries in series. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void tooMuchCurrentAndVoltage(GameTestHelper t) {
        BlockEntity a = battery(t, 1, 2, 1, 200_000), connector = put(t, 5, 2, 1, Reg.CONNECTOR.get().defaultBlockState());
        cord(a, connector);
        PowerGrids.connect(a, 0, connector, 1, WireKind.COPPER);
        BlockEntity first = battery(t, 1, 2, 5, 200_000), second = battery(t, 3, 2, 5, 200_000);
        ElectricBulbBlock.Entity bulb = bulb(t, 6, 2, 5);
        PowerGrids.connect(first, 1, second, 0, WireKind.COPPER);
        PowerGrids.connect(first, 0, bulb, 0, WireKind.COPPER);
        PowerGrids.connect(second, 1, bulb, 1, WireKind.COPPER);
        t.runAtTickTime(20, () -> check(t, volts(bulb) > 95, "Batteries in series should add, got " + volts(bulb) + " V"));
        t.runAtTickTime(80, () -> {
            check(t, ((Electric) a).ports().links().size() < 3, "A short circuit should melt a wire");
            check(t, bulb.isBurnt() && !lit(bulb), "The bulb should have burnt out");
            t.succeed();
        });
    }

    /** A large rotor without its housing, turned from the south. */
    private static RingGeneratorBlock.Entity rotor(GameTestHelper t, int x, int y, int z, RingGeneratorBlock block, int rpm) {
        drive(t, x, y, z + 1, rpm);
        return put(t, x, y, z, block.defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
    }

    private static List<BlockPos> ring(GameTestHelper t, RingGeneratorBlock.Entity rotor) {
        List<BlockPos> places = RingGeneratorBlock.ring(rotor.getBlockPos(), Direction.Axis.Z, rotor.size().radius());
        places.forEach(p -> t.getLevel().setBlockAndUpdate(p, Reg.HOUSING.get().defaultBlockState()));
        return places;
    }

    /** One missing corner is enough to stop it; closed it gives high voltage that a transformer and a rectifier make usable. */
    @GameTest(template = ROOM, timeoutTicks = 500)
    public static void industrialGeneratorNeedsAllEightHousings(GameTestHelper t) {
        RingGeneratorBlock.Entity rotor = rotor(t, 3, 3, 6, Reg.INDUSTRIAL_GENERATOR.get(), 128);
        List<BlockPos> ring = ring(t, rotor);
        BlockPos corner = ring.getLast();
        t.getLevel().removeBlock(corner, false);
        BlockEntity top = t.getLevel().getBlockEntity(ring.get(1));
        int[] before = new int[1];
        t.runAtTickTime(60, () -> {
            check(t, rotor.missing() == 1 && volts(top) == 0, "One corner is missing: " + rotor.missing() + ", " + volts(top) + " V");
            t.getLevel().setBlockAndUpdate(corner, Reg.HOUSING.get().defaultBlockState());
        });
        BatteryBankBlock.Entity battery = battery(t, 7, 2, 1, 50_000);
        TransformerBlock.Entity transformer = put(t, 6, 2, 3, Reg.TRANSFORMER.get().defaultBlockState());
        transformer.setTurns(18, 3);
        BlockEntity rectifier = put(t, 5, 2, 1, Reg.RECTIFIER.get().defaultBlockState());
        BlockEntity bulb = bulb(t, 3, 2, 1);
        t.runAtTickTime(160, () -> {
            check(t, rotor.complete() && Math.abs(volts(top) - 256) < 2, "128 RPM should give 256 V, got " + volts(top));
            check(t, t.getLevel().getBlockState(corner).getValue(GeneratorHousingBlock.SHAPE) == GeneratorHousingBlock.Shape.CORNER, "Shape of the corner");
            cord(top, transformer);
            PowerGrids.connect(transformer, 2, rectifier, 0, WireKind.CORD);
            PowerGrids.connect(rectifier, 2, battery, 0, WireKind.CORD);
            cord(battery, bulb);
        });
        t.runAtTickTime(280, () -> before[0] = battery.energy().getEnergyStored());
        t.runAtTickTime(380, () -> {
            double each = (battery.energy().getEnergyStored() - before[0]) / 100.0;
            check(t, each > 400, "The battery should get about 13 A, got " + each + " FE/t from " + volts(rectifier) + " V");
            check(t, amps(rectifier) < 20, "The cord must last: " + amps(rectifier) + " A");
            check(t, amps(rotor) < 10, "High voltage needs little current: " + amps(rotor) + " A");
            double paid = rotor.calculateStressApplied() * 128 / each;
            check(t, paid > 80, "Only " + paid + " SU for each FE");
            check(t, lit(bulb), "Bulb should be lit at " + volts(bulb) + " V");
            t.getLevel().removeBlock(corner, false);
        });
        t.runAtTickTime(420, () -> {
            check(t, volts(top) == 0, "It should stop as soon as the ring is open, has " + volts(top) + " V");
            t.succeed();
        });
    }

    /** Three blocks across: comes and goes as one piece, needs sixteen housings, feeds FE through a transformer and a socket. */
    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void utilityGeneratorIsOnePieceAndFeedsFe(GameTestHelper t) {
        RingGeneratorBlock.Entity rotor = rotor(t, 4, 4, 6, Reg.UTILITY_GENERATOR.get(), 128);
        for (int x = 3; x <= 5; x++) {
            for (int y = 3; y <= 5; y++) {
                check(t, x == 4 && y == 4 || t.getBlockState(new BlockPos(x, y, 6)).is(Reg.ROTOR_PART.get()), "Part " + x + ", " + y);
            }
        }
        List<BlockPos> ring = ring(t, rotor);
        check(t, ring.size() == 16, "Housings: " + ring.size());
        BlockEntity top = t.getLevel().getBlockEntity(ring.get(2));
        BlockEntity transformer = put(t, 3, 2, 2, Reg.TRANSFORMER.get().defaultBlockState());
        CircuitHostEntity rack = put(t, 6, 2, 2, Reg.RACK.get().defaultBlockState());
        BlockEntity socket = put(t, 5, 2, 2, Reg.SOCKET.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, Direction.WEST));
        line(top, 0, transformer, 0);
        PowerGrids.connect(transformer, 2, socket, 0, WireKind.CORD);
        t.runAtTickTime(150, () -> {
            check(t, rotor.complete() && volts(top) > 950, "128 RPM should give about 1000 V, got " + volts(top));
            check(t, rack.energy().getEnergyStored() > 10_000, "The socket should feed the rack: " + rack.energy().getEnergyStored() + " FE at " + volts(socket) + " V");
            check(t, ((Electric) top).ports().links().size() == 2, "The line must survive");
            t.getLevel().destroyBlock(t.absolutePos(new BlockPos(3, 5, 6)), true);
        });
        t.runAtTickTime(155, () -> {
            check(t, t.getBlockState(new BlockPos(4, 4, 6)).isAir() && t.getBlockState(new BlockPos(5, 3, 6)).isAir(), "The rotor should go as one piece");
            t.assertItemEntityCountIs(Reg.UTILITY_GENERATOR_ITEM.get(), new BlockPos(4, 4, 6), 3, 1);
            check(t, t.getLevel().getBlockState(ring.get(2)).getValue(GeneratorHousingBlock.SHAPE) == GeneratorHousingBlock.Shape.LOOSE, "The housing should be free");
            t.succeed();
        });
    }

    /** A click on the floor puts the big rotor one block higher so that it fits; without room nothing is placed. */
    @GameTest(template = ROOM)
    public static void utilityGeneratorFindsItsPlace(GameTestHelper t) {
        Player player = t.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(Reg.UTILITY_GENERATOR_ITEM.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos floor = new BlockPos(4, 2, 4);
        t.setBlock(floor, Blocks.STONE);
        BlockPos at = t.absolutePos(floor);
        UseOnContext click = new UseOnContext(t.getLevel(), player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(at.getCenter().add(0, 0.5, 0), Direction.UP, at, false));
        stack.useOn(click);
        t.assertBlockPresent(Reg.UTILITY_GENERATOR.get(), new BlockPos(4, 4, 4));
        t.assertBlockPresent(Reg.ROTOR_PART.get(), new BlockPos(4, 3, 4));
        check(t, stack.getCount() == 1, "One is used up, left " + stack.getCount());
        t.getLevel().removeBlock(at.above(2), false);
        t.assertBlockPresent(Blocks.AIR, new BlockPos(4, 3, 4));
        t.setBlock(new BlockPos(4, 5, 4), Blocks.STONE);
        stack.useOn(click);
        t.assertBlockPresent(Blocks.AIR, new BlockPos(4, 4, 4));
        check(t, stack.getCount() == 1, "Without room nothing is used up");
        t.succeed();
    }

    /** A little too much voltage burns a block after a warning. */
    @GameTest(template = ROOM, timeoutTicks = 500)
    public static void highVoltageBurnsMotor(GameTestHelper t) {
        RingGeneratorBlock.Entity rotor = rotor(t, 3, 3, 6, Reg.INDUSTRIAL_GENERATOR.get(), 256);
        BlockEntity top = t.getLevel().getBlockEntity(ring(t, rotor).get(1));
        BlockPos at = new BlockPos(6, 2, 2);
        BlockEntity motor = put(t, 6, 2, 2, Reg.MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        line(top, 0, motor, 0);
        t.runAtTickTime(130, () -> check(t, ((Electric) motor).ports().strain() > 0.1 && !motor.isRemoved(),
                "At " + volts(motor) + " V it should suffer, but still work"));
        t.runAtTickTime(400, () -> {
            check(t, motor.isRemoved() && !t.getBlockState(at).is(Reg.MOTOR.get()), "The motor should have burnt at " + volts(motor) + " V");
            check(t, ((Electric) top).ports().links().isEmpty(), "Its wires should be gone");
            t.succeed();
        });
    }

    /** Several times too much blows up a full battery with what stands around it. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void hugeVoltageExplodes(GameTestHelper t) {
        RingGeneratorBlock.Entity rotor = rotor(t, 4, 4, 7, Reg.UTILITY_GENERATOR.get(), 256);
        BlockEntity top = t.getLevel().getBlockEntity(ring(t, rotor).get(2));
        BatteryBankBlock.Entity battery = battery(t, 4, 2, 2, 250_000);
        t.setBlock(new BlockPos(5, 2, 2), Blocks.GLASS);
        TransformerBlock.Entity transformer = put(t, 1, 2, 4, Reg.TRANSFORMER.get().defaultBlockState());
        transformer.setTurns(18, 6);
        BlockEntity rectifier = put(t, 1, 2, 1, Reg.RECTIFIER.get().defaultBlockState());
        line(top, 0, transformer, 0);
        line(transformer, 2, rectifier, 0);
        line(rectifier, 2, battery, 0);
        t.runAtTickTime(200, () -> {
            check(t, battery.isRemoved(), "The battery should be gone, has " + volts(battery) + " V");
            t.assertBlockPresent(Blocks.AIR, new BlockPos(5, 2, 2));
            t.succeed();
        });
    }

    /** The socket carries power from the Dynamo to a rack far away, and never in a circle. */
    @GameTest(template = ROOM, timeoutTicks = 300)
    public static void socketsJoinFeAndWires(GameTestHelper t) {
        drive(t, 2, 2, 6, 256);
        t.setBlock(new BlockPos(2, 2, 5), Reg.DYNAMO.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        BlockState socket = Reg.SOCKET.get().defaultBlockState();
        BlockEntity from = put(t, 3, 2, 5, socket.setValue(ElectricBlock.Mounted.FACING, Direction.EAST));
        CircuitHostEntity rack = put(t, 5, 2, 1, Reg.RACK.get().defaultBlockState());
        BlockEntity to = put(t, 4, 2, 1, socket.setValue(ElectricBlock.Mounted.FACING, Direction.WEST));
        cord(from, to);
        int[] before = new int[1];
        t.runAtTickTime(80, () -> before[0] = rack.energy().getEnergyStored());
        t.runAtTickTime(180, () -> {
            double each = (rack.energy().getEnergyStored() - before[0]) / 100.0;
            check(t, each > 50 && each <= 64.5, "Of 64 FE/t nearly all should arrive, got " + each + " at " + volts(to) + " V");
            t.succeed();
        });
    }

    /** Away from machines an electromagnet collects what lies in front of it. */
    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void electromagnetPullsItems(GameTestHelper t) {
        BlockEntity battery = battery(t, 1, 2, 6, 200_000), magnet = magnet(t, 1, 2, 2, Direction.EAST);
        for (int x = 1; x <= 6; x++) {
            t.setBlock(new BlockPos(x, 1, 2), Blocks.STONE);
        }
        ItemEntity item = t.spawnItem(Items.IRON_INGOT, 5.5f, 2.2f, 2.5f);
        t.runAtTickTime(20, () -> {
            check(t, item.getX() > t.absolutePos(new BlockPos(5, 2, 2)).getX(), "Without power nothing should move");
            cord(battery, magnet);
        });
        t.runAtTickTime(100, () -> {
            check(t, item.getX() < t.absolutePos(new BlockPos(3, 2, 2)).getX() + 0.1, "The item should lie at the pole, it is at " + item.position());
            t.succeed();
        });
    }

    /** What an old world contains: blocks and items of the cable that is gone. */
    @GameTest(template = ROOM)
    public static void oldCableBecomesConnector(GameTestHelper t) {
        var id = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "power_cable");
        check(t, BuiltInRegistries.BLOCK.get(id) == Reg.CONNECTOR.get(), "Block");
        check(t, BuiltInRegistries.ITEM.get(id) == Reg.COPPER_WIRE.get(), "Item");
        t.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 200)
    public static void powerTerminalControlsBulbAndReportsPower(GameTestHelper t) {
        CircuitHostEntity board = put(t, 4, 2, 4, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, Direction.NORTH));
        board.setCard(0, Reg.example("power_terminal"));
        board.energy().receiveEnergy(40_000, false);
        BatteryBankBlock.Entity battery = battery(t, 5, 2, 4, 125_000);
        ElectricBulbBlock.Entity bulb = bulb(t, 4, 3, 4);
        cord(battery, bulb);
        BlockPos keyboard = new BlockPos(3, 2, 4);
        t.setBlock(keyboard, Reg.KEYBOARD.get());

        t.runAtTickTime(10, () -> {
            check(t, lit(bulb), "Bulb should be lit first");
            KeyboardBlock.type(t.getLevel(), t.absolutePos(keyboard), 'p');
        });
        t.runAtTickTime(25, () -> KeyboardBlock.type(t.getLevel(), t.absolutePos(keyboard), 'f'));
        t.runAtTickTime(40, () -> {
            String text = String.join("|", board.text(0));
            check(t, text.contains("V=48") && text.contains("BULB OFF"), "Terminal should show V=48 and BULB OFF, got: " + text);
            check(t, !bulb.isEnabled() && !lit(bulb), "PACT 0 should have switched off the bulb");
            t.succeed();
        });
    }
}
