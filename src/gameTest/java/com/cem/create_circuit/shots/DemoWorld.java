package com.cem.create_circuit.shots;

import com.cem.create_circuit.world.FuseBoxBlock;
import com.cem.create_circuit.world.Ports;
import net.minecraft.world.item.DyeColor;
import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.Fabrication;
import com.cem.create_circuit.logic.Assembler;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.world.BatteryBankBlock;
import com.cem.create_circuit.world.BoardBlock;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.DesignLibrary;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBlock;
import com.cem.create_circuit.world.KeyboardBlock;
import com.cem.create_circuit.world.PowerGrids;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.RingGeneratorBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.SwitchBlock;
import com.cem.create_circuit.world.TableBlock;
import com.cem.create_circuit.world.TransformerBlock;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Builds the sample world: one long workshop wall with a station for each thing the mod can do, all of them
 * running, each with a text that says what to try. Made by tools/demo_world.sh, photographed on the way.
 */
final class DemoWorld {

    static final String NAME = "Copperlogic Tutorial World";
    static final int Y = -59, LOW = -62, HIGH = -45, BACK = 7, FRONT = -14, MARGIN = 8;
    private static final int GAP = 12;
    private static final Direction N = Direction.NORTH;

    private DemoWorld() {
    }

    // building

    /** One stretch of wall; {@code right} counts to the visitor's right, {@code out} from the wall towards them. */
    private record Station(ServerLevel level, int index) {

        BlockPos at(int right, int up, int out) {
            return new BlockPos(-GAP * index - right, Y + up, -out);
        }

        void set(int right, int up, int out, BlockState state) {
            level.setBlockAndUpdate(at(right, up, out), state);
        }

        @SuppressWarnings("unchecked")
        <T extends BlockEntity> T put(int right, int up, int out, BlockState state) {
            set(right, up, out, state);
            return (T) level.getBlockEntity(at(right, up, out));
        }

        void wall() {
            for (int right = -GAP / 2; right < GAP / 2; right++) {
                boolean post = right == -GAP / 2;
                for (int up = 0; up < 7; up++) {
                    set(right, up, 0, up == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : post ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
                set(right, 7, 0, Blocks.DARK_OAK_SLAB.defaultBlockState());
                for (int out = 0; out <= 9; out++) {
                    set(right, -1, out, out == 0 || post && out < 6 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : out == 6 || out == 9 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                            : out > 6 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
            set(-GAP / 2, 0, 5, Blocks.POLISHED_ANDESITE.defaultBlockState());
            set(-GAP / 2, 1, 5, Blocks.LANTERN.defaultBlockState());
        }

        void text(String title, String... lines) {
            label(title, 6.05, 1.9, "gold");
            label(String.join("\n", lines), 4.55, 1.1, "white");
        }

        private void label(String text, double up, double size, String color) {
            DemoWorld.label(level, at(0, 0, 0).getX() + 0.5, Y + up, -0.03, N, Component.literal(text), size, 1000, color);
        }

        CircuitHostEntity board(int right, int up, ItemStack card) {
            CircuitHostEntity host = put(right, up, 1, Reg.BOARD.get().defaultBlockState().setValue(BoardBlock.FACING, N));
            host.setCard(0, card);
            host.energy().receiveEnergy(20_000, false);
            return host;
        }

        /** Screens whose upper left block is at {@code right}, {@code up}. */
        void screens(int right, int up, int columns, int rows) {
            for (int c = 0; c < columns; c++) {
                for (int r = 0; r < rows; r++) {
                    set(right + c, up - r, 1, Reg.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, N));
                }
            }
        }

        /** Creative motor and Dynamo for the board above them; the motor stands to the visitor's left. */
        void dynamo(int right, int up) {
            set(right, up, 1, Reg.DYNAMO.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
            motor(right - 1, up, 1, Direction.WEST, 256);
        }

        void motor(int right, int up, int out, Direction facing, int rpm) {
            BlockEntity motor = put(right, up, out, AllBlocks.CREATIVE_MOTOR.get().defaultBlockState().setValue(CreativeMotorBlock.FACING, facing));
            ((com.simibubi.create.foundation.blockEntity.SmartBlockEntity) motor).getBehaviour(ScrollValueBehaviour.TYPE).setValue(rpm);
        }

        void chest(int right, int out, ItemStack... items) {
            Container chest = put(right, 0, out, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, N));
            for (int i = 0; i < items.length; i++) {
                chest.setItem(i, items[i]);
            }
        }

        void keyboard(int right) {
            set(right, 0, 2, Reg.KEYBOARD.get().defaultBlockState().setValue(KeyboardBlock.FACING, N));
            WorldShots.placeCable(level, at(right, 0, 1));
        }
    }

    /** Text on a wall; {@code facing} is where its readers stand. */
    static void label(ServerLevel level, double x, double y, double z, Direction facing, Component text, double size, int lineWidth, String color) {
        String json = Component.Serializer.toJson(Component.empty().append(text).withStyle(style -> style.withColor(ChatFormatting.getByName(color))),
                level.registryAccess());
        command(level, String.format(Locale.ROOT, "summon minecraft:text_display %.2f %.2f %.2f {text:%s,line_width:%d,background:%d,"
                        + "Rotation:[%.1ff,0f],transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                        + "translation:[0f,0f,0f],scale:[%.2ff,%.2ff,%.2ff]}}", x, y, z, StringTag.quoteAndEscape(json), lineWidth, 0xB0101418,
                facing.toYRot(), size, size, size));
    }

    static void command(ServerLevel level, String text) {
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(), text);
    }

    private static ItemStack own(ServerLevel level, Design d) {
        DesignLibrary lib = DesignLibrary.get(level.getServer());
        return Reg.finished(CircuitRef.of(lib.add(d), d, lib));
    }

    private static ItemStack with(ItemLike item, String example) {
        ItemStack stack = new ItemStack(item);
        stack.set(Reg.CIRCUIT.get(), Reg.example(example).get(Reg.CIRCUIT.get()));
        return stack;
    }

    // circuits of its own

    private static Design letterBySwitches() {
        Draft d = new Draft("Letter Switches", 1, Examples.SOURCE);
        Part merge = d.add("merge8", 16, 5), term = d.add("terminal", 34, 7), hex = d.add("hex", 34, 18);
        for (int bit = 0; bit < 8; bit++) {
            Part sw = d.add("switch", 3, 2 + bit * 4).label(bit + ": " + (1 << bit));
            d.wire(sw, "Y", merge, "" + bit);
        }
        Part write = d.add("button", 24, 28).label("write");
        d.wire(merge, "D", term, "D").wire(merge, "D", hex, "A").wire(write, "Y", term, "WR");
        return d.design;
    }

    /** Text out of a ROM; the last address clears the screen, so it starts over. */
    private static Design textFromMemory() {
        Draft d = new Draft("Text From Memory", 1, Examples.SOURCE);
        Part clock = d.add("clock", 2, 4).param(1), not = d.add("not", 10, 12), counter = d.add("counter8", 18, 4);
        Part rom = d.add("rom", 30, 4), term = d.add("terminal", 42, 4);
        String line = "\"HELLO FROM ROM\" 0A \"NO PROCESSOR!\" 0A";
        int used = Assembler.hex(line).code().length;
        rom.text = line + " 00".repeat(255 - used) + " 0C";
        rom.data = Assembler.hex(rom.text).code();
        d.wire(clock, "CLK", term, "WR").wire(clock, "CLK", not, "A").wire(not, "Y", counter, "CLK");
        d.wire(counter, "Q", rom, "A").wire(rom, "Q", term, "D");
        return d.design;
    }

    // stations

    private static final List<Consumer<Station>> STATIONS = List.of(DemoWorld::welcome, DemoWorld::redstone, DemoWorld::rule,
            DemoWorld::typewriter, DemoWorld::switches, DemoWorld::memory, DemoWorld::wrench, DemoWorld::computer,
            DemoWorld::production, DemoWorld::electricity, DemoWorld::lock, DemoWorld::highVoltage,
            DemoWorld::measuring, DemoWorld::reset);

    private static void welcome(Station s) {
        s.text("Create: Copperlogic", "To the right: 12 working stations. Behind you: a lesson for every part.",
                "New here? Start at the wall behind you and walk to the left.", "You wear goggles: look at a board and they tell you what it does.",
                "Broke something? The button at the far end brings everything back.");
        s.set(-1, 0, 1, Reg.TABLE.get().defaultBlockState().setValue(TableBlock.FACING, N));
        s.chest(1, 1, new ItemStack(Reg.TRANSFER_PAPER.get(), 64), new ItemStack(Reg.RACK_ITEM.get(), 4), new ItemStack(Reg.CABLE_ITEM.get(), 64),
                new ItemStack(Reg.SCREEN_ITEM.get(), 32), new ItemStack(Reg.KEYBOARD_ITEM.get(), 4), new ItemStack(Reg.MODULE_ITEM.get(), 8),
                new ItemStack(Reg.DYNAMO_ITEM.get(), 4), new ItemStack(Reg.ALTERNATOR_ITEM.get(), 4), new ItemStack(Reg.INDUSTRIAL_GENERATOR_ITEM.get(), 2),
                new ItemStack(Reg.UTILITY_GENERATOR_ITEM.get(), 1), new ItemStack(Reg.HOUSING_ITEM.get(), 64), new ItemStack(Reg.RECTIFIER_ITEM.get(), 4), new ItemStack(Reg.MOTOR_ITEM.get(), 4),
                new ItemStack(Reg.COPPER_COIL_ITEM.get(), 16), new ItemStack(Reg.BATTERY_ITEM.get(), 4), new ItemStack(Reg.BULB_ITEM.get(), 16),
                new ItemStack(Reg.CONTACTOR_ITEM.get(), 4), new ItemStack(Reg.FUSE_BOX_ITEM.get(), 4), new ItemStack(Reg.CONNECTOR_ITEM.get(), 16), new ItemStack(Reg.SOCKET_ITEM.get(), 4),
                new ItemStack(Reg.POWER_CORD.get(), 64), new ItemStack(Reg.COPPER_WIRE.get(), 64), AllBlocks.CREATIVE_MOTOR.asStack(4));
    }

    private static void redstone(Station s) {
        s.text("1. A gate with two levers", "The board lights the lamp while both levers are on.", "Inside is a single AND gate.",
                "Try the levers one by one. Right-click the board to see its circuit.");
        s.board(0, 1, Reg.example("two_keys"));
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, N);
        s.set(-1, 1, 1, lever);
        s.set(1, 1, 1, lever);
        s.set(0, 2, 1, Blocks.REDSTONE_LAMP.defaultBlockState());
    }

    private static void rule(Station s) {
        s.text("2. Rule card", "Made from a sentence, without drawing a circuit:", "Light the lamp when the barrel falls below 20%, turn it off at 90%.",
                "Fill the barrel with stone from the chest: at 90% the lamp goes out.");
        Rules.Rule rule = new Rules.Rule(false, List.of(new Rules.Condition(Rules.When.FILL, 2, false, 20, 90, "")),
                new Rules.Result(Rules.Then.REDSTONE, 4, 0, ""), 0);
        s.set(-1, 1, 1, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, N));
        s.board(0, 1, own(s.level, Rules.plan("Storage Guard", List.of(rule)).design()));
        s.set(0, 2, 1, Blocks.REDSTONE_LAMP.defaultBlockState());
        ItemStack[] stones = new ItemStack[27];
        Arrays.setAll(stones, i -> new ItemStack(Items.COBBLESTONE, 64));
        s.chest(2, 1, stones);
    }

    private static void typewriter(Station s) {
        s.text("3. ASCII: from keyboard to screen", "Right-click the keyboard and type. Every key sends a number,",
                "and the Screen draws the letter of that number.", "The display on the board shows the code: 41 in hex for A, which is 65.");
        s.board(-2, 1, Reg.example("typewriter"));
        s.screens(-1, 2, 3, 2);
        WorldShots.placeCable(s.level, s.at(-2, 0, 1));
        s.keyboard(-1);
    }

    private static void switches(Station s) {
        s.text("4. ASCII: a letter from switches", "Each switch is one bit: 1, 2, 4, 8, 16, 32, 64, 128.",
                "A = 65 = 64 + 1. Turn on switches 1 and 64 on the board,", "then press the \"write\" button. For B, turn on 2 and 64.");
        s.board(-2, 1, own(s.level, letterBySwitches()));
        s.screens(-1, 2, 3, 2);
    }

    private static void memory(Station s) {
        s.text("5. ASCII: text from memory", "No processor here. A counter goes up step by step,", "the ROM gives the code of the next letter, the clock writes it to the screen.",
                "You can put a text of your own into the ROM.");
        s.dynamo(-2, 0);
        s.board(-2, 1, own(s.level, textFromMemory()));
        s.screens(-1, 2, 3, 2);
    }

    private static void wrench(Station s) {
        s.text("6. Wrench: a reaction game", "The processor runs a program written in the Wrench language.",
                "Right-click the keyboard and hit a key as soon as the screen says GO!", "To see the program, right-click the board and select the processor.");
        s.dynamo(-2, 0);
        s.board(-2, 1, Reg.example("reaction_game"));
        s.screens(-1, 2, 3, 2);
        WorldShots.placeCable(s.level, s.at(-1, 0, 1));
        s.keyboard(0);
    }

    private static void computer(Station s) {
        s.text("7. Computer", "No ready-made processor: built from ROM, RAM, an ALU and registers.",
                "It works out the Fibonacci numbers and writes them to the screen.", "Right-click the board and watch the signals run through it.");
        s.dynamo(-2, 0);
        s.board(-2, 1, Reg.example("computer"));
        s.screens(-1, 2, 3, 2);
    }

    private static void production(Station s) {
        s.text("8. Making a board", "The press on the left prints the design on copper. Drop the plate into the Basin with acid.",
                "Take the board in one hand and a tool in the other, then right-click:", "Hand Drill, Part Kit, Soldering Iron. Then hang the board on the wall.");
        BlockState basin = AllBlocks.BASIN.getDefaultState();
        BasinBlockEntity print = s.put(-3, 0, 1, basin);
        s.set(-3, 2, 1, AllBlocks.MECHANICAL_PRESS.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
        s.motor(-4, 2, 1, Direction.WEST, 64);
        print.getInputInventory().setStackInSlot(0, with(Reg.PCB_DESIGN.get(), "blinker"));
        print.getInputInventory().setStackInSlot(1, new ItemStack(Reg.COPPER_CLAD_PLATE.get(), 4));
        s.set(0, 0, 1, basin);
        s.set(0, 2, 1, AllBlocks.MECHANICAL_MIXER.getDefaultState());
        s.set(-1, 2, 1, AllBlocks.COGWHEEL.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        s.set(-1, 0, 1, AllBlocks.ANDESITE_CASING.getDefaultState());
        s.motor(-1, 1, 1, Direction.UP, 64);
        s.level.getCapability(Capabilities.FluidHandler.BLOCK, s.at(0, 0, 1), null)
                .fill(new FluidStack(Reg.ETCHING_ACID.still.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
        CircuitRef ref = Reg.example("blinker").get(Reg.CIRCUIT.get());
        s.chest(3, 1, new ItemStack(Reg.HAND_DRILL.get()), new ItemStack(Fabrication.kit(ref).asItem(), 16), new ItemStack(Reg.SOLDERING_IRON.get()),
                new ItemStack(Reg.COPPER_CLAD_PLATE.get(), 32), new ItemStack(Reg.ETCHING_ACID.bucket.get()), new ItemStack(Reg.ETCHING_ACID.bucket.get()),
                new ItemStack(Reg.NEUTRALIZER.get(), 8), new ItemStack(Reg.IRON_TOOL.get()), new ItemStack(Reg.DRILL_BIT.get(), 8), new ItemStack(Reg.SOLDER.get(), 16));
    }

    private static void electricity(Station s) {
        s.text("9. Electricity", "The generator makes AC, the Rectifier turns it into DC and the battery charges.", "Pull the lever: the Contactor closes and the motor starts to turn.",
                "Take wires down with Cable Scissors, hang new ones with Copper Wire or Power Cord.");
        Direction west = Direction.WEST;
        s.motor(-4, 0, 1, west, 128);
        BlockEntity generator = s.put(-3, 0, 1, Reg.ALTERNATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, west));
        s.set(-3, 1, 1, Reg.COPPER_COIL.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, Direction.DOWN));
        BlockEntity pole = s.put(-1, 2, 1, Reg.CONNECTOR.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, N));
        BlockEntity rectifier = s.put(-1, 0, 2, Reg.RECTIFIER.get().defaultBlockState());
        BatteryBankBlock.Entity battery = s.put(0, 0, 2, Reg.BATTERY_BANK.get().defaultBlockState());
        battery.setEnergy(150_000);
        BlockEntity contactor = s.put(1, 0, 3, Reg.CONTACTOR.get().defaultBlockState());
        s.set(1, 0, 4, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, N));
        BlockEntity motor = s.put(2, 0, 2, Reg.MOTOR.get().defaultBlockState().setValue(DirectionalKineticBlock.FACING, west));
        s.set(3, 0, 2, AllBlocks.SHAFT.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.set(4, 0, 2, AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.set(2, 0, 1, AllBlocks.ANDESITE_CASING.getDefaultState());
        BlockEntity bulb = s.put(2, 1, 1, Reg.ELECTRIC_BULB.get().defaultBlockState());
        PowerGrids.connect(generator, 0, pole, 0, WireKind.CORD);
        PowerGrids.connect(pole, 0, rectifier, 0, WireKind.CORD);
        PowerGrids.connect(rectifier, 2, battery, 0, WireKind.CORD);
        PowerGrids.connect(battery, 0, contactor, 0, WireKind.CORD);
        PowerGrids.connect(contactor, 2, motor, 0, WireKind.CORD);
        PowerGrids.connect(battery, 0, bulb, 0, WireKind.CORD);
    }

    private static void lock(Station s) {
        s.text("10. Password door", "The password is 48 and 112. A click adds 16, a sneak-click with empty hands takes 16 away.",
                "Click the upper dial 3 times and the lower one 7 times, then press the button.", "The door stays open for three seconds.");
        s.board(0, 1, Reg.example("combination_lock"));
        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        s.level.setBlock(s.at(1, 0, 0), door, Block.UPDATE_CLIENTS);
        s.level.setBlock(s.at(1, 1, 0), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        for (int right = -1; right <= 3; right++) {
            for (int out = -5; out < 0; out++) {
                boolean edge = right == -1 || right == 3 || out == -5;
                for (int up = -1; up <= 3; up++) {
                    s.set(right, up, out, up == -1 || up == 3 || edge ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
        s.set(1, 2, -3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        s.chest(1, -4, new ItemStack(Items.CAKE), Reg.example("gate_cpu"), Reg.example("bouncing_dot"), Reg.example("traffic_light"), Reg.example("running_light"));
        s.set(0, 1, -1, Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.SOUTH));
    }

    /** The text hangs in front of the large ring, which would hide it on the wall. */
    private static void highVoltage(Station s) {
        double x = s.at(0, 0, 0).getX() + 0.5;
        label(s.level, x, Y + 6.5, -3.1, N, Component.literal("11. Large generators"), 1.7, 1000, "gold");
        label(s.level, x, Y + 5.2, -3.1, N, Component.literal(String.join("\n", "They need their whole ring of housings: break a corner and see.",
                "Right: a Transformer brings 128 V down to 43, a Rectifier makes DC, the battery charges.", "Left: no Transformer. Pull the lever and 720 V go to the battery. Stand back!",
                "To save it: sneak-click the Fuse Box and set the voltage limit to 300.")), 1, 1000, "white");
        Direction north = N;
        s.motor(-3, 2, 1, north, 64);
        s.set(-3, 2, 2, Reg.UTILITY_GENERATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, north));
        s.motor(2, 1, 1, north, 64);
        s.set(2, 1, 2, Reg.INDUSTRIAL_GENERATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, north));
        for (BlockPos p : RingGeneratorBlock.ring(s.at(-3, 2, 2), Direction.Axis.Z, 2)) {
            s.level.setBlockAndUpdate(p, Reg.HOUSING.get().defaultBlockState());
        }
        for (BlockPos p : RingGeneratorBlock.ring(s.at(2, 1, 2), Direction.Axis.Z, 1)) {
            s.level.setBlockAndUpdate(p, Reg.HOUSING.get().defaultBlockState());
        }
        TransformerBlock.Entity transformer = s.put(2, 0, 4, Reg.TRANSFORMER.get().defaultBlockState());
        transformer.setTurns(18, 6);
        BlockEntity rectifier = s.put(3, 0, 4, Reg.RECTIFIER.get().defaultBlockState());
        BatteryBankBlock.Entity battery = s.put(4, 0, 4, Reg.BATTERY_BANK.get().defaultBlockState());
        battery.setEnergy(100_000);
        BlockEntity bulb = s.put(5, 0, 4, Reg.ELECTRIC_BULB.get().defaultBlockState());
        PowerGrids.connect(s.level.getBlockEntity(s.at(2, 2, 2)), 0, transformer, 0, WireKind.HIGH_VOLTAGE);
        PowerGrids.connect(transformer, 2, rectifier, 0, WireKind.CORD);
        PowerGrids.connect(rectifier, 2, battery, 0, WireKind.CORD);
        PowerGrids.connect(battery, 0, bulb, 0, WireKind.CORD);

        BlockEntity contactor = s.put(-2, 0, 4, Reg.CONTACTOR.get().defaultBlockState());
        s.set(-1, 0, 4, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, N));
        BlockEntity fuses = s.put(-3, 0, 4, Reg.FUSE_BOX.get().defaultBlockState());
        BlockEntity straight = s.put(-4, 0, 4, Reg.RECTIFIER.get().defaultBlockState());
        BatteryBankBlock.Entity victim = s.put(-5, 0, 4, Reg.BATTERY_BANK.get().defaultBlockState());
        victim.setEnergy(250_000);
        PowerGrids.connect(s.level.getBlockEntity(s.at(-1, 2, 2)), 0, contactor, 0, WireKind.HIGH_VOLTAGE);
        PowerGrids.connect(contactor, 2, fuses, 0, WireKind.HIGH_VOLTAGE);
        PowerGrids.connect(fuses, 2, straight, 0, WireKind.HIGH_VOLTAGE);
        PowerGrids.connect(straight, 2, victim, 0, WireKind.HIGH_VOLTAGE);
    }

    private static void measuring(Station s) {
        s.text("12. Measuring, resistor, transformer", "Take the Multimeter from the chest and touch two terminals. Sneak-click changes between V, A and Ω.",
                "Left: turn on the switch, 100 ohms dim the bulb. Click the resistor to change its rings.",
                "Right: 48 V AC from the generator become 192 V, cross the line and come down to 48 V again.",
                "The bare line shocks! Wrap it in Dried Kelp, then dye it.");
        BatteryBankBlock.Entity battery = s.put(-4, 0, 2, Reg.BATTERY_BANK.get().defaultBlockState());
        battery.setEnergy(250_000);
        BlockEntity power = s.put(-4, 0, 4, Reg.SWITCH.get().defaultBlockState());
        ResistorBlock.Entity resistor = s.put(-2, 0, 4, Reg.RESISTOR.get().defaultBlockState().setValue(ResistorBlock.FACING, N));
        resistor.setCode(new ColorCode(1, 0, 1));
        BlockEntity dim = s.put(-1, 0, 3, Reg.ELECTRIC_BULB.get().defaultBlockState());
        PowerGrids.connect(battery, 0, power, 2, WireKind.CORD);
        PowerGrids.connect(power, 0, resistor, 0, WireKind.COPPER);
        PowerGrids.connect(resistor, 1, dim, 0, WireKind.COPPER);
        PowerGrids.connect(power, 1, dim, 1, WireKind.COPPER);
        ((Electric) dim).ports().links().forEach(l -> Ports.cover(dim, l, l.from == 0 ? DyeColor.ORANGE : DyeColor.LIGHT_BLUE));
        ((Electric) resistor).ports().links().forEach(l -> Ports.cover(resistor, l, DyeColor.ORANGE));

        s.motor(-2, 0, 1, Direction.WEST, 192);
        BlockEntity generator = s.put(-1, 0, 1, Reg.ALTERNATOR.get().defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.WEST));
        BlockEntity up = s.put(0, 0, 1, Reg.TRANSFORMER.get().defaultBlockState());
        BlockEntity left = s.put(0, 3, 1, Reg.INSULATOR.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, N));
        BlockEntity right = s.put(4, 3, 1, Reg.INSULATOR.get().defaultBlockState().setValue(ElectricBlock.Mounted.FACING, N));
        BlockEntity down = s.put(4, 0, 1, Reg.TRANSFORMER.get().defaultBlockState());
        BlockEntity bulb = s.put(4, 0, 4, Reg.ELECTRIC_BULB.get().defaultBlockState());
        PowerGrids.connect(generator, 0, up, 2, WireKind.CORD);
        PowerGrids.connect(up, 0, left, 0, WireKind.HIGH_VOLTAGE);
        PowerGrids.connect(left, 0, right, 0, WireKind.HIGH_VOLTAGE);
        PowerGrids.connect(right, 0, down, 0, WireKind.HIGH_VOLTAGE);
        PowerGrids.connect(down, 2, bulb, 0, WireKind.CORD);
        s.chest(2, 1, new ItemStack(Reg.MULTIMETER.get()), new ItemStack(Reg.SWITCH_ITEM.get(), 4), new ItemStack(Reg.RESISTOR_ITEM.get(), 16),
                new ItemStack(Reg.TRANSFORMER_ITEM.get(), 4), new ItemStack(Reg.INSULATOR_ITEM.get(), 16), new ItemStack(Reg.HIGH_VOLTAGE_LINE.get(), 64),
                new ItemStack(Reg.CABLE_SCISSORS.get()), new ItemStack(Items.DRIED_KELP, 64), new ItemStack(Items.RED_DYE, 16), new ItemStack(Items.BLUE_DYE, 16));
    }

    private static void reset(Station s) {
        s.text("Reset everything", "Press the button: machines, boards, chests, wires and texts", "go back to how they were. Everything you placed here is deleted!",
                "If the button is gone too, type this into the chat:", "/function copperlogic:reset");
        CommandBlockEntity block = s.put(0, 1, 1, Blocks.COMMAND_BLOCK.defaultBlockState()
                .setValue(CommandBlock.FACING, N));
        block.getCommandBlock().setCommand("function copperlogic:reset");
        s.set(0, 1, 2, Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, N));
    }

    /** The part of the world that belongs to a station, with some room beyond both ends of the wall. */
    private static BoundingBox area(int i) {
        int x = -GAP * i;
        return new BoundingBox(x - GAP / 2 + 1 - (i == STATIONS.size() - 1 ? MARGIN : 0), LOW, FRONT,
                x + GAP / 2 + (i == 0 ? MARGIN : 0), HIGH, BACK);
    }

    /** Everything the reset button puts back. */
    static List<BoundingBox> areas() {
        List<BoundingBox> boxes = new ArrayList<>();
        for (int i = 0; i < STATIONS.size(); i++) {
            boxes.add(area(i));
        }
        boxes.addAll(LessonWall.areas());
        return boxes;
    }

    static int wireEnds(ServerLevel level) {
        int ends = 0;
        for (BlockPos p : BlockPos.betweenClosed(new Station(level, 9).at(-5, 0, 5), new Station(level, 9).at(5, 3, 0))) {
            if (level.getBlockEntity(p) instanceof Electric e) {
                ends += e.ports().links().size();
            }
        }
        return ends;
    }

    // the run

    static void add(List<Shots.Shot> all) {
        all.add(new Shots.Shot("demo_build", player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(5000);
            for (int i = 0; i < STATIONS.size(); i++) {
                Station s = new Station(level, i);
                player.teleportTo(level, s.at(0, 0, 0).getX() + 0.5, Y, -6, 0, 0); // loads the place first
                s.wall();
                STATIONS.get(i).accept(s);
            }
            LessonWall.build(level);
            Station first = new Station(level, 0);
            level.setDefaultSpawnPos(first.at(0, 0, 7), 0);
            command(level, "gamerule spawnRadius 0");
        }, mc -> {
        }, 60));
        for (int i = 0; i < STATIONS.size(); i++) {
            int index = i;
            all.add(new Shots.Shot(String.format("demo_%02d", i), player -> {
                Station s = new Station(player.serverLevel(), index);
                view(player, s);
                test(s);
            }, mc -> {
            }, index == 5 || index == 8 ? 160 : index == 10 ? 15 : 50));
        }
        lessonPictures(all);
        all.add(new Shots.Shot("demo_zz_end", player -> {
            ServerLevel level = player.serverLevel();
            for (int i = 0; i < STATIONS.size(); i++) {
                report(new Station(level, i));
            }
            machines(level);
            LessonWall.report(level);
            LessonWall.tidy(level);
            // back to how a visitor should find it
            new Station(level, 4).board(-2, 1, own(level, letterBySwitches()));
            new Station(level, 10).board(0, 1, Reg.example("combination_lock"));
            levers(new Station(level, 1), new BlockPos[]{new Station(level, 1).at(-1, 1, 1), new Station(level, 1).at(1, 1, 1)});
            test(new Station(level, 12));
            levers(new Station(level, 9), new BlockPos[]{new Station(level, 9).at(1, 0, 4)});
            ((Container) level.getBlockEntity(new Station(level, 2).at(-1, 1, 1))).clearContent();
            player.getInventory().clearContent();
            player.setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.asStack());
            player.getInventory().setItem(0, new ItemStack(Reg.GUIDE_BOOK.get()));
            player.getInventory().setItem(1, AllItems.WRENCH.asStack());
            player.getInventory().setItem(2, new ItemStack(Reg.CABLE_SCISSORS.get()));
            player.teleportTo(level, 0.5, Y, -6.5, 0, -8);
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }, mc -> {
        }, 60)); // lamps, wheels and wires come to rest before the picture is taken for the data pack
        all.add(new Shots.Shot("demo_zz_pack", player -> {
            try {
                LessonWall.keepLoaded(player.serverLevel(), false);
                WorldReset.pack(player.serverLevel());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, mc -> {
        }, 60));
    }

    /** Only the lesson wall, for a quick look at it. */
    static void addLessons(List<Shots.Shot> all) {
        all.add(new Shots.Shot("demo_build", player -> {
            player.serverLevel().setDayTime(5000);
            LessonWall.build(player.serverLevel());
        }, mc -> {
        }, 20));
        lessonPictures(all);
        all.add(new Shots.Shot("demo_lessons_report", player -> LessonWall.report(player.serverLevel()), mc -> {
        }, 1));
    }

    private static void lessonPictures(List<Shots.Shot> all) {
        for (int i = 0; i < 14; i++) {
            int picture = i;
            all.add(new Shots.Shot(String.format("demo_lessons_%02d", i), player -> {
                viewLessons(player, picture);
                if (picture == 0) {
                    LessonWall.work(player.serverLevel());
                } else if (picture == 1) {
                    LessonWall.write(player.serverLevel());
                }
            }, mc -> {
            }, 15));
        }
    }

    /** Opens the packed world again and looks at what a visitor finds. */
    static void check(List<Shots.Shot> all) {
        all.add(new Shots.Shot("demo_open_spawn", player -> CreateCircuit.LOGGER.info("DEMO opened at {} with {}", player.position(),
                player.getInventory().items.subList(0, 3)), mc -> {
        }, 40));
        for (int index : new int[]{3, 5, 9, 11, 12}) {
            all.add(new Shots.Shot("demo_open_" + index, player -> view(player, new Station(player.serverLevel(), index)), mc -> {
            }, 60));
        }
        all.add(new Shots.Shot("demo_open_end", player -> {
            for (int i = 0; i < STATIONS.size(); i++) {
                report(new Station(player.serverLevel(), i));
            }
            machines(player.serverLevel());
            LessonWall.report(player.serverLevel());
            LessonWall.keepLoaded(player.serverLevel(), true);
        }, mc -> {
        }, 5));
        // wreck the place, once in parts and once completely, and press the button from the far end of the wall
        for (int round = 1; round <= 2; round++) {
            boolean everything = round == 2;
            all.add(new Shots.Shot("demo_open_wreck" + round, player -> {
                ServerLevel level = player.serverLevel();
                Station last = new Station(level, STATIONS.size() - 1);
                WorldReset.remember(level);
                for (int i = 0; i < STATIONS.size() - 1; i++) {
                    Station s = new Station(level, i);
                    for (BlockPos p : BlockPos.betweenClosed(s.at(-5, everything ? -3 : 0, 6), s.at(5, 6, everything ? 0 : 1))) {
                        if (everything || (p.getX() + p.getY() + p.getZ() & 1) == 0) {
                            level.destroyBlock(p, true);
                        }
                    }
                    level.setBlockAndUpdate(s.at(2, 0, 4), Blocks.TNT.defaultBlockState());
                }
                if (everything) {
                    command(level, "kill @e[type=minecraft:text_display]");
                }
                LessonWall.wreck(level, everything);
                WorldReset.compare(level, "wrecked");
                player.getInventory().clearContent();
                view(player, last);
                BlockPos button = last.at(0, 1, 2);
                ((ButtonBlock) Blocks.STONE_BUTTON).press(level.getBlockState(button), level, button, player);
            }, mc -> {
            }, 130));
            all.add(new Shots.Shot("demo_open_restored" + round, player -> {
                ServerLevel level = player.serverLevel();
                WorldReset.compare(level, "restored");
                machines(level);
                CreateCircuit.LOGGER.info("DEMO player has {}", player.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
                view(player, new Station(level, everything ? 9 : 5));
            }, mc -> {
            }, 60));
        }
        all.add(new Shots.Shot("demo_open_again", player -> {
            ServerLevel level = player.serverLevel();
            for (int i = 0; i < STATIONS.size(); i++) {
                report(new Station(level, i));
            }
            LessonWall.report(level);
            LessonWall.keepLoaded(level, true);
            LessonWall.work(level);
            // and it must still be usable
            for (int i : new int[]{1, 9, 10, 12}) {
                test(new Station(level, i));
            }
        }, mc -> {
        }, 15));
        // 512 V on the battery: first with the voltage limit from the sign, then as the station is delivered
        for (int limit : new int[]{300, 0}) {
            all.add(new Shots.Shot("demo_open_volts" + limit, player -> {
                Station s = new Station(player.serverLevel(), 11);
                FuseBoxBlock.Entity fuses = (FuseBoxBlock.Entity) s.level.getBlockEntity(s.at(-3, 0, 4));
                fuses.setLimits(limit, 16);
                s.level.setBlockAndUpdate(s.at(-3, 0, 4), fuses.getBlockState().setValue(SwitchBlock.CLOSED, true));
                s.level.setBlockAndUpdate(s.at(-1, 0, 4), s.level.getBlockState(s.at(-1, 0, 4)).setValue(LeverBlock.POWERED, true));
                view(player, s);
            }, mc -> {
            }, 160));
            all.add(new Shots.Shot("demo_open_volts" + limit + "_after", player -> {
                Station s = new Station(player.serverLevel(), 11);
                CreateCircuit.LOGGER.info("DEMO limit {} V: fuse box {}, battery {}", limit, s.level.getBlockState(s.at(-3, 0, 4)), s.level.getBlockState(s.at(-5, 0, 4)));
                s.level.setBlockAndUpdate(s.at(-1, 0, 4), s.level.getBlockState(s.at(-1, 0, 4)).setValue(LeverBlock.POWERED, false));
            }, mc -> {
            }, 5));
        }
        all.add(new Shots.Shot("demo_open_used", player -> {
            machines(player.serverLevel());
            LessonWall.report(player.serverLevel());
        }, mc -> {
        }, 5));
    }

    private static void view(ServerPlayer player, Station s) {
        BlockPos at = s.at(0, 0, 0);
        WorldShots.look(player, s.level, new Vec3(at.getX() + 0.5, Y + 0.6, -7.4), new Vec3(at.getX() + 0.5, Y + 2.9, 0));
    }

    private static void viewLessons(ServerPlayer player, int picture) {
        double[] v = LessonWall.view(picture);
        WorldShots.look(player, player.serverLevel(), new Vec3(v[0], Y + 1.4, v[1]), new Vec3(v[2], Y + 3.2, v[3]));
    }

    /** Uses a station the way its text tells the visitor to. */
    private static void test(Station s) {
        if (s.index == 1) {
            levers(s, new BlockPos[]{s.at(-1, 1, 1), s.at(1, 1, 1)});
        } else if (s.index == 2) {
            Container barrel = (Container) s.level.getBlockEntity(s.at(-1, 1, 1));
            for (int i = 0; i < barrel.getContainerSize(); i++) {
                barrel.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            }
        } else if (s.index == 9) {
            levers(s, new BlockPos[]{s.at(1, 0, 4)});
        } else if (s.index == 12) {
            BlockPos at = s.at(-4, 0, 4);
            s.level.setBlockAndUpdate(at, s.level.getBlockState(at).cycle(SwitchBlock.CLOSED));
        } else if (s.index == 3) {
            for (char c : "HELLO!\nTYPE HERE: ".toCharArray()) {
                KeyboardBlock.type(s.level, s.at(-1, 0, 2), c);
            }
        } else if (s.index == 4) {
            CircuitHostEntity host = (CircuitHostEntity) s.level.getBlockEntity(s.at(-2, 1, 1));
            List<Part> parts = host.runner(0).design().parts;
            for (Part p : parts) {
                if (p.type.equals("switch") && (p.label.startsWith("0:") || p.label.startsWith("6:"))) {
                    host.runner(0).use(parts.indexOf(p), 1);
                }
            }
            host.serverTick();
            host.runner(0).use(parts.indexOf(parts.stream().filter(p -> p.type.equals("button")).findFirst().orElseThrow()), 1);
        } else if (s.index == 10) {
            CircuitHostEntity host = (CircuitHostEntity) s.level.getBlockEntity(s.at(0, 1, 1));
            List<Part> parts = host.runner(0).design().parts;
            for (Part p : parts) {
                int clicks = p.label.equals("first") ? 3 : p.label.equals("second") ? 7 : 0;
                for (int k = 0; k < clicks; k++) {
                    host.runner(0).use(parts.indexOf(p), 16);
                }
            }
            host.serverTick();
            host.runner(0).use(parts.indexOf(parts.stream().filter(p -> p.type.equals("button")).findFirst().orElseThrow()), 1);
        }
    }

    private static void levers(Station s, BlockPos[] at) {
        for (BlockPos p : at) {
            ((LeverBlock) Blocks.LEVER).pull(s.level.getBlockState(p), s.level, p, null);
        }
    }

    /** What the machines did with it, for the log. */
    private static void machines(ServerLevel level) {
        Station rule = new Station(level, 2), make = new Station(level, 8), power = new Station(level, 9), lock = new Station(level, 10);
        BasinBlockEntity print = (BasinBlockEntity) level.getBlockEntity(make.at(-3, 0, 1));
        CreateCircuit.LOGGER.info("DEMO two levers: lamp {}", level.getBlockState(new Station(level, 1).at(0, 2, 1)));
        CreateCircuit.LOGGER.info("DEMO full barrel: lamp {}", level.getBlockState(rule.at(0, 2, 1)));
        CreateCircuit.LOGGER.info("DEMO press: {} of plates {}", print.getOutputInventory().getStackInSlot(0), print.getInputInventory().getStackInSlot(1));
        CreateCircuit.LOGGER.info("DEMO generator {} A, motor {} RPM, {}", ((Electric) level.getBlockEntity(power.at(-3, 0, 1))).ports().amps(),
                ((KineticBlockEntity) level.getBlockEntity(power.at(4, 0, 2))).getSpeed(),
                level.getBlockState(power.at(2, 1, 1)));
        Station high = new Station(level, 11);
        CreateCircuit.LOGGER.info("DEMO large generators {} V, {} V, battery behind the rectifier {}, {}", ((Electric) level.getBlockEntity(high.at(-3, 4, 2))).ports().volts(),
                ((Electric) level.getBlockEntity(high.at(2, 2, 2))).ports().volts(), ((BatteryBankBlock.Entity) level.getBlockEntity(high.at(4, 0, 4))).energy().getEnergyStored(),
                level.getBlockState(high.at(5, 0, 4)));
        Station meter = new Station(level, 12);
        CreateCircuit.LOGGER.info("DEMO resistor {} A, bulb behind it {} V; line {} V, bulb behind it {} V",
                ((Electric) level.getBlockEntity(meter.at(-2, 0, 4))).ports().amps(), ((Electric) level.getBlockEntity(meter.at(-1, 0, 3))).ports().volts(),
                ((Electric) level.getBlockEntity(meter.at(4, 3, 1))).ports().volts(), ((Electric) level.getBlockEntity(meter.at(4, 0, 4))).ports().volts());
        CreateCircuit.LOGGER.info("DEMO door {}", level.getBlockState(lock.at(1, 0, 0)));
    }

    private static void report(Station s) {
        for (BlockPos p : BlockPos.betweenClosed(s.at(5, 0, 5), s.at(-5, 3, 0))) {
            if (s.level.getBlockEntity(p) instanceof CircuitHostEntity host && host.runner(0) != null) {
                CreateCircuit.LOGGER.info("DEMO {} {} {} FE {}", s.index, host.runner(0).status(), host.energy().getEnergyStored(),
                        String.join("|", host.text(0)).strip());
            }
        }
    }
}
