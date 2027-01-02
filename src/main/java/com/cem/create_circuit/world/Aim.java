package com.cem.create_circuit.world;

import com.cem.create_circuit.CreateCircuit;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class Aim {

    public static final int OFF = 0, LOOK = 1, BACK = 2;

    private static final Map<UUID, Integer> HOLDING = new ConcurrentHashMap<>();

    public static int here;

    private Aim() {
    }

    public static void hold(Player player, int aim) {
        if (aim == LOOK || aim == BACK) {
            HOLDING.put(player.getUUID(), aim);
        } else {
            HOLDING.remove(player.getUUID());
        }
    }

    private static Direction aimed(BlockPlaceContext context, Supplier<Direction> look, Direction usual) {
        Player player = context.getPlayer();
        int aim = player == null ? OFF : context.getLevel().isClientSide ? here : HOLDING.getOrDefault(player.getUUID(), OFF);
        return aim == OFF ? usual : aim == BACK ? look.get().getOpposite() : look.get();
    }

    static Direction or(BlockPlaceContext context, Direction usual) {
        return aimed(context, context::getNearestLookingDirection, usual);
    }

    static Direction around(BlockPlaceContext context, Direction usual) {
        return aimed(context, context::getHorizontalDirection, usual);
    }

    static Direction top(BlockPlaceContext context) {
        return or(context, context.getClickedFace());
    }

    public static void onWrench(PlayerInteractEvent.RightClickBlock event) {
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (AllItems.WRENCH.isIn(event.getItemStack()) && block instanceof IWrenchable
                && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(CreateCircuit.MOD_ID)) {
            event.setUseBlock(TriState.FALSE);
        }
    }
}
