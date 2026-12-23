package com.cem.create_circuit.compat;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.simibubi.create.api.schematic.nbt.SafeNbtWriterRegistry;
import com.simibubi.create.api.schematic.requirement.SchematicRequirementRegistries;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement.ItemUseType;
import com.simibubi.create.content.schematics.requirement.ItemRequirement.StackRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement.StrictNbtStackRequirement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** The schematicannon asks for the exact cards of a board or rack and places them; energy is not copied. */
final class Schematics {

    private Schematics() {
    }

    static void register() {
        SchematicRequirementRegistries.BLOCKS.register(Reg.BOARD.get(), Schematics::needs);
        SchematicRequirementRegistries.BLOCKS.register(Reg.RACK.get(), Schematics::needs);
        SafeNbtWriterRegistry.REGISTRY.register(Reg.BOARD_ENTITY.get(), Schematics::write);
        SafeNbtWriterRegistry.REGISTRY.register(Reg.RACK_ENTITY.get(), Schematics::write);
    }

    private static ItemRequirement needs(BlockState state, BlockEntity be) {
        List<StackRequirement> out = new ArrayList<>();
        if (state.is(Reg.RACK.get())) {
            out.add(new StackRequirement(new ItemStack(Reg.RACK.get()), ItemUseType.CONSUME));
        }
        if (be instanceof CircuitHostEntity host) {
            for (int i = 0; i < host.slots(); i++) {
                if (!host.card(i).isEmpty()) {
                    out.add(new StrictNbtStackRequirement(host.card(i), ItemUseType.CONSUME));
                }
            }
        }
        // a board without a card is nothing that can be built
        return out.isEmpty() ? ItemRequirement.INVALID : new ItemRequirement(out);
    }

    private static void write(BlockEntity be, CompoundTag tag, HolderLookup.Provider registries) {
        CircuitHostEntity host = (CircuitHostEntity) be;
        NonNullList<ItemStack> cards = NonNullList.withSize(host.slots(), ItemStack.EMPTY);
        for (int i = 0; i < cards.size(); i++) {
            cards.set(i, host.card(i));
        }
        ContainerHelper.saveAllItems(tag, cards, registries);
    }
}
