package com.cem.create_circuit.client;

import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.Readout;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.logic.Rules.Condition;
import com.cem.create_circuit.logic.Rules.Rule;
import com.cem.create_circuit.logic.Rules.When;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.Side;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.Locale;

/** Tells through the goggles why a card does what it does, in the words of its rules. */
public final class WhyText {

    private static final int MAX_LINES = 8;

    private WhyText() {
    }

    /** @param values see {@link com.cem.create_circuit.world.BoardRunner#why()} */
    public static void add(List<Component> tooltip, CircuitRef ref, byte[] values) {
        Design design = ClientDesigns.INSTANCE.design(ref.id());
        if (design == null || values.length == 0) {
            return;
        }
        Readout readout = Readout.of(ref.id(), design);
        if (values.length != readout.parts().length * 2) {
            return; // values of the card that was here before
        }
        if (readout.plan() == null) {
            parts(tooltip, design, readout, values);
        } else {
            rules(tooltip, readout, values);
        }
    }

    private static void line(List<Component> tooltip, int indent, Component text) {
        tooltip.add(Component.literal(" ".repeat(5 + indent)).append(text));
    }

    private static MutableComponent tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    private static int value(Readout r, byte[] values, int part) {
        int i = r.index(part);
        return i < 0 ? 0 : values[2 * i + 1] & 255;
    }

    private static boolean missing(Readout r, byte[] values, int part) {
        int i = r.index(part);
        return i >= 0 && values[2 * i] == 0;
    }

    // rule cards

    private static void rules(List<Component> tooltip, Readout r, byte[] values) {
        Rules.Plan plan = r.plan();
        for (int i = 0; i < r.rules().size(); i++) {
            Rule rule = r.rules().get(i);
            for (int c = 0; c < rule.conditions().size(); c++) {
                Condition k = rule.conditions().get(c);
                int part = plan.values()[i][c];
                boolean truth = value(r, values, plan.truths()[i][c]) != 0;
                MutableComponent text = c == 0 ? Component.empty()
                        : tr("rule.create_circuit." + (rule.any() ? "or" : "and")).append(" ");
                if (missing(r, values, part)) {
                    line(tooltip, 0, text.append(tr("why.create_circuit.nothing." + k.when().name().toLowerCase(Locale.ROOT)))
                            .withStyle(ChatFormatting.RED));
                } else {
                    line(tooltip, 0, text.append(condition(k, value(r, values, part), truth))
                            .withStyle(truth ? ChatFormatting.GREEN : ChatFormatting.GRAY));
                }
            }
            boolean on = value(r, values, plan.active()[i]) != 0;
            line(tooltip, 2, Component.literal("\u2192 ").append(tr("why.create_circuit.then." + rule.result().then().name()
                            .toLowerCase(Locale.ROOT) + (on ? ".on" : ".off"), rule.result().value()))
                    .withStyle(on ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        }
        // a speed controller that is not there is the usual reason for "nothing happens"
        Design d = plan.design();
        for (int p : r.parts()) {
            if (d.parts.get(p).type.equals("speed_out") && missing(r, values, p)) {
                line(tooltip, 0, tr("why.create_circuit.nothing.speed_out").withStyle(ChatFormatting.RED));
            }
        }
    }

    private static MutableComponent condition(Condition k, int now, boolean truth) {
        String key = "why.create_circuit." + k.when().name().toLowerCase(Locale.ROOT);
        if (!k.when().measured()) {
            return k.when().moment() ? tr(key, k.value()) : tr(key + (now != 0 ? ".on" : ".off"));
        }
        MutableComponent name = tr("rule.create_circuit.when." + k.when().name().toLowerCase(Locale.ROOT)).append(" ")
                .append(amount(k.when(), now)).append(" ");
        boolean beyond = k.above() ? now >= k.value() : now < k.value();
        if (truth && !beyond) {
            return name.append(tr("why.create_circuit.until", amount(k.when(), k.release())));
        }
        return name.append(now < k.value() ? "< " : "\u2265 ").append(amount(k.when(), k.value()));
    }

    private static Component amount(When w, int v) {
        return w.percent() ? tr("rule.create_circuit.percent", v) : Component.literal(w == When.SPEED ? v + " RPM" : "" + v);
    }

    // hand-drawn cards

    private static void parts(List<Component> tooltip, Design d, Readout r, byte[] values) {
        int lines = 0;
        for (int p : r.parts()) {
            Part part = d.parts.get(p);
            if (lines++ == MAX_LINES) {
                line(tooltip, 0, Component.literal("...").withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            boolean input = Readout.input(part.type);
            MutableComponent name = part.type.equals("sensor") ? tr(Sensors.Mode.key(part.param >> 3 & 15))
                    : tr("part.create_circuit." + part.type);
            if (!part.label.isEmpty()) {
                name = Component.literal(part.label);
            } else if (part.type.equals("sensor") || part.type.startsWith("rs_") || part.type.equals("speed_out")) {
                name.append(" (").append(tr("side.create_circuit." + Side.of(part.param).name().toLowerCase(Locale.ROOT))).append(")");
            }
            MutableComponent text = Component.literal(input ? "\u2190 " : "\u2192 ").append(name).append(": ");
            if (missing(r, values, p)) {
                line(tooltip, 0, text.append(tr("why.create_circuit.nothing")).withStyle(ChatFormatting.RED));
            } else {
                int v = value(r, values, p);
                line(tooltip, 0, text.withStyle(ChatFormatting.GRAY).append(Component.literal("" + v)
                        .withStyle(v != 0 ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY)));
            }
        }
    }
}
