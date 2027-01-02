package com.cem.create_circuit.gametest;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.DesignSource;
import com.cem.create_circuit.logic.Draft;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PictureChip;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.ScreenBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.cem.create_circuit.gametest.WorldTests.check;
import static com.cem.create_circuit.gametest.WorldTests.eq;
import static com.cem.create_circuit.gametest.WorldTests.hostAt;
import static com.cem.create_circuit.gametest.WorldTests.item;

/** The Tone Screen shows what a picture chip paints, and nothing else. */
@GameTestHolder(CreateCircuit.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToneScreenTests {

    private static final BlockPos CORNER = new BlockPos(7, 6, 4), OLD = new BlockPos(4, 7, 4), BOARD = new BlockPos(3, 3, 5);

    /** Fills the picture with tone 9 and shows it; a 64 x 64 screen on the same board stays dark but for one dot. */
    private static CircuitHostEntity board(GameTestHelper t, boolean dots) {
        Draft d = new Draft("tones", 1, DesignSource.NONE);
        Part mcu = d.add("mcu16", 10, 6), chip = d.add("picture16", 34, 6);
        Examples.wrench(mcu, """
                define set r, v
                  output 0 = v
                  output 2 = r
                end
                set(2, 100)
                set(9, 160)
                set(8, 9)
                set(15, 3)
                set(15, 4)
                """);
        d.wire(mcu, "OUT0", chip, "D").wire(mcu, "OUT2", chip, "REG").wire(mcu, "STB", chip, "WR");
        if (dots) {
            d.add("pixels", 34, 20);
        }
        CircuitHostEntity be = hostAt(t, BOARD);
        be.setCard(0, item(t, d.design));
        be.energy().receiveEnergy(20_000, false);
        return be;
    }

    private static void wall(GameTestHelper t, Block block) {
        for (int x = 0; x < 8; x++) {
            for (int y = 2; y < 7; y++) {
                t.setBlock(new BlockPos(x, y, 4), block);
            }
        }
    }

    private static void showsNine(GameTestHelper t) {
        ScreenBlock.Entity s = t.getBlockEntity(CORNER);
        check(t, s.isController() && s.columns() == 8 && s.rows() == 5, "screens must join, got " + s.columns() + "x" + s.rows());
        eq(t, PictureChip.FRAME, s.content().length, "bytes of the picture");
        eq(t, 9, PictureChip.tone(s.content(), 80, 50), "tone in the middle");
    }

    @GameTest(template = WorldTests.ROOM, timeoutTicks = 200)
    public static void tonesFillTheJoinedScreen(GameTestHelper t) {
        wall(t, Reg.TONE_SCREEN.get());
        t.setBlock(OLD, Reg.SCREEN.get());
        board(t, false);
        t.runAtTickTime(40, () -> {
            showsNine(t);
            ScreenBlock.Entity old = t.getBlockEntity(OLD);
            check(t, old.isController() && old.columns() == 1 && old.rows() == 1, "another kind of screen does not join");
            eq(t, 0, old.content().length, "the old Screen knows no tones");
            t.succeed();
        });
    }

    /** Each kind of screen finds its own part on a board that has both. */
    @GameTest(template = WorldTests.ROOM, timeoutTicks = 200)
    public static void eachScreenFindsItsPart(GameTestHelper t) {
        wall(t, Reg.TONE_SCREEN.get());
        t.setBlock(OLD, Reg.SCREEN.get());
        board(t, true);
        t.runAtTickTime(40, () -> {
            showsNine(t);
            eq(t, 512, ((ScreenBlock.Entity) t.getBlockEntity(OLD)).content().length, "bytes of the 64 x 64 picture");
            t.succeed();
        });
    }

    @GameTest(template = WorldTests.ROOM, timeoutTicks = 200)
    public static void theTonesComeBackAfterARepair(GameTestHelper t) {
        wall(t, Reg.TONE_SCREEN.get());
        board(t, false);
        BlockPos middle = new BlockPos(5, 4, 4);
        t.runAtTickTime(40, () -> {
            showsNine(t);
            t.setBlock(middle, Blocks.AIR);
        });
        t.runAtTickTime(50, () -> {
            eq(t, 1, ((ScreenBlock.Entity) t.getBlockEntity(CORNER)).columns(), "no rectangle any more");
            t.setBlock(middle, Reg.TONE_SCREEN.get());
        });
        t.runAtTickTime(60, () -> {
            showsNine(t);
            t.succeed();
        });
    }

    /** Every step from zinc and quartz to the screen is there, with things that exist. */
    @GameTest(template = WorldTests.ROOM)
    public static void toneScreenCanBeMade(GameTestHelper t) {
        String[][] steps = {{"phosphor_powder", "phosphor_powder", "4"}, {"picture_tube", "picture_tube", "1"}, {"tone_screen", "tone_screen", "2"}};
        for (String[] step : steps) {
            var recipe = t.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, step[0]));
            check(t, recipe.isPresent(), "No recipe " + step[0]);
            ItemStack made = recipe.get().value().getResultItem(t.getLevel().registryAccess());
            eq(t, CreateCircuit.MOD_ID + ":" + step[1], BuiltInRegistries.ITEM.getKey(made.getItem()).toString(), "made by " + step[0]);
            eq(t, Integer.parseInt(step[2]), made.getCount(), "how many " + step[0]);
            for (var in : recipe.get().value().getIngredients()) {
                check(t, in.isEmpty() || in.getItems().length > 0 && !in.getItems()[0].is(net.minecraft.world.item.Items.BARRIER), step[0] + " needs something that does not exist");
            }
        }
        t.succeed();
    }
}
