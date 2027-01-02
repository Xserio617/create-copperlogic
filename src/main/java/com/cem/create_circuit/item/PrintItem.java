package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.Print;
import com.cem.create_circuit.world.PrintEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.List;

public final class PrintItem extends Item {

    public PrintItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Direction side = context.getClickedFace();
        BlockPos pos = context.getClickedPos().relative(side);
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        Print print = stack.get(Reg.PRINTED.get());
        if (print == null || side.getAxis().isVertical() || player != null && !player.mayUseItemAt(pos, side, stack)) {
            return InteractionResult.FAIL;
        }
        Level level = context.getLevel();
        PrintEntity e = PrintEntity.hang(level, pos, side, print);
        if (e == null) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.create_circuit.print.no_room", print.width(), print.height()), true);
            }
            return InteractionResult.CONSUME;
        }
        if (!level.isClientSide) {
            e.playPlacementSound();
            level.gameEvent(player, GameEvent.ENTITY_PLACE, e.position());
            level.addFreshEntity(e);
        }
        stack.consume(1, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Print print = stack.get(Reg.PRINTED.get());
        if (print != null) {
            tooltip.add(Component.translatable("item.create_circuit.print.size", print.width(), print.height()).withStyle(ChatFormatting.GRAY));
        }
    }
}
