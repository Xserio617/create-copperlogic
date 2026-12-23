package com.cem.create_circuit.item;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricBlock;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.PowerGrids;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Locale;

/**
 * Touch two terminals to measure between them. Sneaking and clicking turns the dial: volts, amps, ohms, or the
 * one that fits. Resistance is measured without voltage, and two points that are joined make it beep.
 */
public final class MultimeterItem extends Item {

    public enum Mode implements StringRepresentable {
        AUTO, VOLTS, AMPS, OHMS;

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);

        public static Mode of(int index) {
            return values()[Math.floorMod(index, values().length)];
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Component title() {
            return Component.translatable("meter.create_circuit.mode." + getSerializedName());
        }
    }

    /**
     * One measurement.
     *
     * @param text   the exact value, for the player
     * @param range  what the full scale stands for, e.g. "100 V", or what an ohm on the scale has to be multiplied with
     * @param needle 0 at the left end of the scale, 1 at the right one; a little beyond them where it hits the stop
     */
    public record Result(Component text, String range, float needle, boolean beeps) {
    }

    private static final float LEFT_STOP = -0.05f, RIGHT_STOP = 1.05f;

    /** Below this there is no voltage worth showing. */
    private static final double DEAD = 0.05;
    /** Up to this it counts as joined and beeps. */
    private static final double BEEPS = 5;

    public MultimeterItem(Properties properties) {
        super(properties);
    }

    public static Mode mode(ItemStack stack) {
        return stack.getOrDefault(Reg.METER_MODE.get(), Mode.AUTO);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player != null && player.isSecondaryUseActive()) {
            turnDial(stack, player);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        BlockEntity be = Electric.at(level, context.getClickedPos());
        if (player == null || !(be instanceof Electric e && e.takesWires())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        int terminal = Ports.nearest(be, context.getClickLocation());
        WireItem.Start start = stack.get(Reg.WIRE_START.get());
        BlockEntity from = start != null && level.isLoaded(start.pos()) ? level.getBlockEntity(start.pos()) : null;
        if (!(from instanceof Electric first) || start.terminal() >= first.terminals()) {
            stack.set(Reg.WIRE_START.get(), new WireItem.Start(be.getBlockPos(), terminal));
            stack.set(Reg.METER_SCREEN.get(), "...");
            stack.remove(Reg.METER_NEEDLE.get());
            player.displayClientMessage(Component.translatable("meter.create_circuit.start").withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, be.getBlockPos(), SoundEvents.COPPER_HIT, SoundSource.PLAYERS, 0.4f, 1.8f);
            return InteractionResult.CONSUME;
        }
        stack.remove(Reg.WIRE_START.get());
        if (from == be && start.terminal() == terminal) {
            clear(stack);
            player.displayClientMessage(Component.translatable("meter.create_circuit.same").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        Result result = read(mode(stack), PowerGrids.measure(level, from, start.terminal(), be, terminal),
                from == be && start.terminal() / 2 == terminal / 2 ? first.ports() : null);
        if (result.beeps) {
            level.playSound(null, be.getBlockPos(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.6f, 2);
        } else {
            level.playSound(null, be.getBlockPos(), SoundEvents.COPPER_HIT, SoundSource.PLAYERS, 0.4f, 1.5f);
        }
        stack.set(Reg.METER_SCREEN.get(), result.range);
        stack.set(Reg.METER_NEEDLE.get(), result.needle);
        player.displayClientMessage(result.text, true);
        return InteractionResult.CONSUME;
    }

    /** @param block what one block says about itself if both ends belong to one pair of its terminals, or null */
    public static Result read(Mode mode, PowerGrids.Reading r, Ports block) {
        if (!r.joined()) {
            return result("open", ChatFormatting.RED, "∞", 0);
        }
        return switch (mode) {
            case VOLTS -> volts(r);
            case AMPS -> amps(r, block);
            case OHMS -> ohms(r);
            case AUTO -> {
                if (r.amps() > 0.001) { // not for NaN
                    yield result("wire", ChatFormatting.GOLD, range(r.amps()) + " A", part(r.amps()), number(r.amps()), number(Math.abs(r.volts())));
                }
                if (Math.abs(r.volts()) < DEAD) {
                    yield ohms(r);
                }
                yield r.volts() < 0 || r.ohms() <= 1 || block == null || block.amps() == 0 ? volts(r)
                        : result("block", ChatFormatting.AQUA, voltRange(r), part(r.volts()), shownVolts(r), number(Math.abs(block.amps())),
                        String.valueOf(Math.round(Math.abs(block.watts()))));
            }
        };
    }

    private static Result volts(PowerGrids.Reading r) {
        if (r.amps() > 0.001 || Math.abs(r.volts()) >= DEAD && r.ohms() <= 1) {
            return result("lost", ChatFormatting.GOLD, voltRange(r), part(Math.abs(r.volts())), number(Math.abs(r.volts())));
        }
        return r.volts() <= -DEAD ? result("reversed", ChatFormatting.YELLOW, voltRange(r), LEFT_STOP, "−" + shownVolts(r))
                : result("volts", ChatFormatting.AQUA, voltRange(r), part(r.volts()), shownVolts(r));
    }

    private static Result amps(PowerGrids.Reading r, Ports block) {
        double amps = !Double.isNaN(r.amps()) ? r.amps() : block != null ? Math.abs(block.amps()) : Double.NaN;
        return Double.isNaN(amps) ? result("no_amps", ChatFormatting.YELLOW, "A", 0)
                : result("amps", ChatFormatting.GOLD, range(amps) + " A", part(amps), number(amps));
    }

    private static Result ohms(PowerGrids.Reading r) {
        if (Math.abs(r.volts()) >= DEAD) {
            return result("live", ChatFormatting.RED, "!", RIGHT_STOP, shownVolts(r));
        }
        if (Double.isInfinite(r.ohms())) {
            return result("zero", ChatFormatting.YELLOW, "V", 0);
        }
        String ohms = ColorCode.text(r.ohms());
        int times = 1;
        while (r.ohms() / times > 40 && times < 100_000) {
            times *= 10;
        }
        String range = "×" + (times < 1000 ? times : times / 1000 + "k") + " Ω";
        float needle = (float) (10 / (10 + r.ohms() / times)); // the scale is 10 in the middle
        return r.ohms() <= BEEPS ? new Result(Component.translatable("meter.create_circuit.joined", ohms).withStyle(ChatFormatting.GREEN), range, needle, true)
                : result("ohms", ChatFormatting.AQUA, range, needle, ohms);
    }

    /** The smallest of 0.1, 0.3, 1, 3, 10, 30 ... that the value fits into. */
    private static double fullScale(double value) {
        double ten = 0.1;
        while (value > ten * 3) {
            ten *= 10;
        }
        return value <= ten ? ten : ten * 3;
    }

    private static String range(double value) {
        double full = fullScale(value);
        return full < 1 ? String.format(Locale.ROOT, "%.1f", full) : String.valueOf(Math.round(full));
    }

    private static float part(double value) {
        return (float) (Math.max(0, value) / fullScale(value));
    }

    private static String voltRange(PowerGrids.Reading r) {
        return range(Math.abs(r.volts())) + (r.hertz() > 0 ? " V~" : " V");
    }

    private static Result result(String key, ChatFormatting color, String range, float needle, Object... args) {
        return new Result(Component.translatable("meter.create_circuit." + key, args).withStyle(color), range, needle, false);
    }

    private static String shownVolts(PowerGrids.Reading r) {
        double volts = Math.abs(r.volts());
        return ElectricBlock.volts(volts, r.hertz(), volts < 10 ? 2 : 1);
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, Math.abs(value) < 10 ? "%.2f" : "%.1f", value);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive()) {
            return InteractionResultHolder.pass(stack);
        }
        turnDial(stack, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void clear(ItemStack stack) {
        stack.remove(Reg.METER_SCREEN.get());
        stack.remove(Reg.METER_NEEDLE.get());
    }

    /** The first probe stays where it is. */
    private static void turnDial(ItemStack stack, Player player) {
        if (player.level().isClientSide) {
            return;
        }
        Mode next = Mode.of(mode(stack).ordinal() + 1);
        stack.set(Reg.METER_MODE.get(), next);
        if (!stack.has(Reg.WIRE_START.get())) {
            clear(stack);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4f, 1.7f);
        player.displayClientMessage(Component.translatable("meter.create_circuit.mode", next.title()).withStyle(ChatFormatting.AQUA), true);
    }

    /** The hand stays still while the needle moves. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged || !old.is(now.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("meter.create_circuit.mode", mode(stack).title()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(getDescriptionId() + ".modes").withStyle(ChatFormatting.GRAY));
    }
}
