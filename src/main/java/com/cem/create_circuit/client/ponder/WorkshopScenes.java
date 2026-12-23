package com.cem.create_circuit.client.ponder;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.world.CircuitRef;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.function.Consumer;

import static com.cem.create_circuit.client.ponder.Stage.at;

/** Making a board with Create's machines, and what acid does. */
final class WorkshopScenes {

    private static final BlockPos LOW = at(2, 1, 2);
    private static final BlockPos TOOL = at(2, 3, 2);

    private WorkshopScenes() {
    }

    /** A workpiece that carries a design. */
    private static ItemStack piece(ItemLike item) {
        ItemStack stack = new ItemStack(item);
        stack.set(Reg.CIRCUIT.get(), CircuitRef.of(Examples.PREFIX + "blinker", Examples.get("blinker"), Examples.SOURCE));
        return stack;
    }

    private static void basin(Stage s, Consumer<BasinBlockEntity> change) {
        s.scene.world().modifyBlockEntity(LOW, BasinBlockEntity.class, change);
    }

    private static void machine(Stage s, BlockPos... drive) {
        s.show(LOW, TOOL).show(drive);
        s.scene.world().setKineticSpeed(s.util.select().fromTo(2, 2, 2, 2, 3, 4), 64);
    }

    static void print(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "print", "Printing a drawing on copper");
        machine(s, at(2, 3, 3), at(2, 3, 4));
        s.hand(piece(Reg.PCB_DESIGN.get()), LOW);
        basin(s, b -> b.getInputInventory().setStackInSlot(0, piece(Reg.PCB_DESIGN.get())));
        s.say("Put the Printed Design from the table into a Basin", LOW);
        s.hand(new ItemStack(Reg.COPPER_CLAD_PLATE.get()), LOW);
        basin(s, b -> b.getInputInventory().setStackInSlot(1, new ItemStack(Reg.COPPER_CLAD_PLATE.get())));
        s.say("Add Copper Clad Plates and press", TOOL);
        press(s);
        basin(s, b -> {
            b.getInputInventory().setStackInSlot(1, ItemStack.EMPTY);
            b.getOutputInventory().setStackInSlot(0, piece(Reg.PATTERNED_PLATE.get()));
        });
        s.wait(30);
        s.scene.effects().indicateSuccess(LOW);
        s.say("The design stays in the Basin, so one drawing prints as many boards as you like", LOW);
        s.end();
    }

    private static void press(Stage s) {
        s.scene.world().modifyBlockEntity(TOOL, MechanicalPressBlockEntity.class,
                p -> p.getPressingBehaviour().start(PressingBehaviour.Mode.BASIN));
        s.wait(30);
    }

    static void etch(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "etch", "Etching with acid");
        machine(s, at(2, 1, 3), at(2, 2, 3), at(2, 3, 3));
        s.hand(new ItemStack(Reg.ETCHING_ACID.bucket.get()), LOW);
        basin(s, b -> b.getTanks().getFirst().getPrimaryHandler().setFluid(new FluidStack(Reg.ETCHING_ACID.still.get(), 1000)));
        s.say("Pour Etching Acid into a Basin", LOW);
        s.hand(piece(Reg.PATTERNED_PLATE.get()), LOW);
        basin(s, b -> b.getInputInventory().setStackInSlot(0, piece(Reg.PATTERNED_PLATE.get())));
        s.say("Add Patterned Plates and mix. The acid eats away the bare copper", TOOL);
        s.scene.world().modifyBlockEntity(TOOL, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        s.wait(60);
        basin(s, b -> {
            b.getInputInventory().setStackInSlot(0, ItemStack.EMPTY);
            b.getOutputInventory().setStackInSlot(0, piece(Reg.BLANK_PCB.get()));
            b.getTanks().getFirst().getPrimaryHandler().setFluid(new FluidStack(Reg.ETCHING_ACID.still.get(), 800));
            b.getTanks().getSecond().getPrimaryHandler().setFluid(new FluidStack(Reg.SPENT_ACID.still.get(), 200));
        });
        s.wait(20);
        s.scene.effects().indicateSuccess(LOW);
        s.say("One bucket is enough for five plates. What remains is Spent Acid", LOW);
        s.end();
    }

    static void spill(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "spill", "Careful with acid");
        s.scene.world().showSection(util.select().layer(1), Direction.DOWN);
        s.wait(15);
        BlockPos acid = at(2, 2, 2);
        s.hand(new ItemStack(Reg.ETCHING_ACID.bucket.get()), at(2, 1, 2));
        s.scene.world().showSection(s.sel(acid), Direction.DOWN);
        s.say("Acid hurts everyone who stands in it", acid);
        worn(s, at(2, 1, 2), Blocks.CRACKED_STONE_BRICKS);
        s.wait(10);
        worn(s, at(1, 1, 2), Blocks.COBBLESTONE);
        s.wait(10);
        worn(s, at(3, 1, 2), Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
        s.say("Stone and bricks it touches crack after a while", at(1, 1, 2));
        s.say("Spent Acid does this even faster", acid);
        s.end();
    }

    private static void worn(Stage s, BlockPos pos, Block block) {
        s.scene.world().setBlock(pos, block.defaultBlockState(), true);
    }

    static void assemble(SceneBuilder builder, SceneBuildingUtil util) {
        Stage s = Stage.begin(builder, util, "assemble", "Finishing a board");
        s.show(LOW);
        depot(s, piece(Reg.BLANK_PCB.get()));
        s.say("An etched board needs holes, parts and solder", LOW);
        ItemStack drilled = piece(Reg.DRILLED_PCB.get());
        ItemStack fitted = drilled.copy();
        fitted.set(Reg.FITTED.get(), true);
        s.scene.overlay().showControls(util.vector().topOf(LOW), Pointing.DOWN, 90)
                .rightClick().withItem(new ItemStack(Reg.HAND_DRILL.get()));
        s.say("By hand: board in the off hand, tool in the main hand, right-click", LOW);
        s.show(TOOL, at(2, 3, 3), at(2, 3, 4));
        s.scene.world().setKineticSpeed(util.select().fromTo(2, 3, 2, 2, 3, 4), 64);
        s.say("A Deployer does the same work by itself", TOOL);
        work(s, Reg.HAND_DRILL.get(), drilled);
        s.say("First the Hand Drill...", LOW);
        work(s, Reg.PARTS_BASIC.get(), fitted);
        s.say("...then the part kit named on the board...", LOW);
        work(s, Reg.SOLDERING_IRON.get(), Reg.finished(drilled.get(Reg.CIRCUIT.get())));
        s.scene.effects().indicateSuccess(LOW);
        s.say("...and the Soldering Iron. The board is ready", LOW);
        s.end();
    }

    private static void depot(Stage s, ItemStack stack) {
        s.scene.world().modifyBlockEntity(LOW, DepotBlockEntity.class, d -> d.setHeldItem(stack.copy()));
    }

    private static void work(Stage s, ItemLike tool, ItemStack result) {
        var world = s.scene.world();
        world.modifyBlockEntityNBT(s.sel(TOOL), DeployerBlockEntity.class,
                t -> t.put("HeldItem", new ItemStack(tool).saveOptional(world.getHolderLookupProvider())));
        s.wait(10);
        world.moveDeployer(TOOL, 1, 20);
        s.wait(22);
        depot(s, result);
        world.moveDeployer(TOOL, -1, 20);
        s.wait(20);
    }
}
