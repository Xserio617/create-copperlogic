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

/** Ctrl while placing: the front of the block points where the player looks, and with Shift as well the other way. */
public final class Aim {

    /** What the keys say: nothing, where the player looks (Ctrl), or the other way (Ctrl and Shift). */
    public static final int OFF = 0, LOOK = 1, BACK = 2;

    /** Players on this server who hold Ctrl; their clients tell. Sneaking cannot tell, it may be on Ctrl itself. */
    private static final Map<UUID, Integer> HOLDING = new ConcurrentHashMap<>();
    /** The same for the player at this computer, so that the client expects what the server does. */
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

    /** For blocks that look in all six directions. */
    static Direction or(BlockPlaceContext context, Direction usual) {
        return aimed(context, context::getNearestLookingDirection, usual);
    }

    /** For blocks that only look around. */
    static Direction around(BlockPlaceContext context, Direction usual) {
        return aimed(context, context::getHorizontalDirection, usual);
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
