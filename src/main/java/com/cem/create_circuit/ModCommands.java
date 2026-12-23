package com.cem.create_circuit;

import com.cem.create_circuit.item.Fabrication;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.world.Budget;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /createcircuit for operators: example boards, charging and server load. */
final class ModCommands {

    private ModCommands() {
    }

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("createcircuit").requires(s -> s.hasPermission(2))
                .then(Commands.literal("example").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Examples.ids(), b))
                        .executes(c -> {
                            String id = StringArgumentType.getString(c, "name");
                            if (Examples.get(id) == null) {
                                c.getSource().sendFailure(Component.translatable("command.create_circuit.no_example", id));
                                return 0;
                            }
                            Fabrication.give(c.getSource().getPlayerOrException(), Reg.example(id));
                            return 1;
                        })))
                .then(Commands.literal("charge").then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(c -> {
                            var pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
                            if (!(c.getSource().getLevel().getBlockEntity(pos) instanceof CircuitHostEntity host)) {
                                c.getSource().sendFailure(Component.translatable("command.create_circuit.no_board"));
                                return 0;
                            }
                            int added = host.energy().receiveEnergy(Integer.MAX_VALUE, false);
                            c.getSource().sendSuccess(() -> Component.translatable("command.create_circuit.charged", added), true);
                            return added;
                        })))
                .then(Commands.literal("load").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.translatable("command.create_circuit.load",
                            Budget.usedMicros(), Config.BUDGET_MICROS.get()), false);
                    return (int) Budget.usedMicros();
                })));
    }
}
