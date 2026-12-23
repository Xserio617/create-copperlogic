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

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Ctrl while placing: the front of the block points where the player looks, and with Shift as well the other way. */
public final class Aim {

    /** Players on this server who hold Ctrl; their clients tell. */
    private static final Set<UUID> HOLDING = ConcurrentHashMap.newKeySet();
    /** The same for the player at this computer, so that the client expects what the server does. */
    public static boolean here;

    private Aim() {
    }

    public static void hold(Player player, boolean held) {
        if (held) {
            HOLDING.add(player.getUUID());
        } else {
            HOLDING.remove(player.getUUID());
        }
    }

    private static boolean held(BlockPlaceContext context) {
        Player player = context.getPlayer();
        return player != null && (context.getLevel().isClientSide ? here : HOLDING.contains(player.getUUID()));
    }

    private static Direction maybeBack(BlockPlaceContext context, Direction look) {
        return context.isSecondaryUseActive() ? look.getOpposite() : look;
    }

    /** For blocks that look in all six directions. */
    static Direction or(BlockPlaceContext context, Direction usual) {
        return held(context) ? maybeBack(context, context.getNearestLookingDirection()) : usual;
    }

    /** For blocks that only look around. */
    static Direction around(BlockPlaceContext context, Direction usual) {
        return held(context) ? maybeBack(context, context.getHorizontalDirection()) : usual;
    }

    static Direction top(BlockPlaceContext context) {
        return or(context, context.getClickedFace());
    }

    /** A Wrench turns the block instead of opening its window. */
    public static void onWrench(PlayerInteractEvent.RightClickBlock event) {
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (AllItems.WRENCH.isIn(event.getItemStack()) && block instanceof IWrenchable
                && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(CreateCircuit.MOD_ID)) {
            event.setUseBlock(TriState.FALSE);
        }
    }
}
