package com.cem.create_circuit.client.editor;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.world.TableBlock;
import com.simibubi.create.AllBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** What the Engineer's Table shows first: build a rule, draw a circuit, or start from a finished one. */
final class TableScreen extends ValueScreen {

    private static final int CARD = 78, ROW = 20;

    private final BlockPos pos;
    private final List<String> drafts;

    TableScreen(BlockPos pos, List<String> drafts) {
        this(TableBlock.creative(Minecraft.getInstance().level, pos) ? Reg.CREATIVE_TABLE.get() : Reg.TABLE.get(), pos, drafts);
    }

    private TableScreen(TableBlock table, BlockPos pos, List<String> drafts) {
        super(table.getName(), table, 392, 230);
        this.pos = pos;
        this.drafts = List.copyOf(drafts);
    }

    @Override
    void rows(GuiGraphics g) {
        int gap = 6, w = (pw - 2 * MARGIN - gap) / 2, right = px + MARGIN + w + gap;
        choice(g, px + MARGIN, py + 22, w, new ItemStack(Reg.PCB_DESIGN.get()), "rule",
                () -> minecraft.setScreen(new RuleScreen(pos, drafts,
                        Component.translatable("template.create_circuit.new").getString(), null, List.of(Rules.fresh()))));
        choice(g, right, py + 22, w, Reg.example("blinker"), "draw", () -> minecraft.setScreen(new CircuitScreen(pos, drafts)));

        int top = py + 22 + CARD + 5;
        g.drawString(font, Component.translatable("editor.create_circuit.table.templates"), px + MARGIN, top, UiTheme.TEXT_MUTED, false);
        for (int i = 0; i < Rules.TEMPLATES.size(); i++) {
            Rules.Template t = Rules.TEMPLATES.get(i);
            int x = i % 2 == 0 ? px + MARGIN : right, y = top + 11 + i / 2 * ROW;
            button(g, x, y, w, ROW - 2, "", false, () -> open(t));
            g.renderItem(icon(t.id()), x + 3, y + 1);
            String name = Component.translatable("template.create_circuit." + t.id()).getString();
            g.drawString(font, font.plainSubstrByWidth(name, w - 28), x + 24, y + 6, UiTheme.TEXT, false);
            if (hovers(x, y, w, ROW - 2)) {
                tooltip(Component.translatable("template.create_circuit." + t.id() + ".desc"));
            }
        }
    }

    private void choice(GuiGraphics g, int x, int y, int w, ItemStack icon, String key, Runnable action) {
        UiTheme.sprite(g, hovers(x, y, w, CARD) ? "card_hover" : "card", x, y, w, CARD);
        area(x, y, w, CARD, action);
        g.pose().pushPose();
        g.pose().translate(x + 9, y + 7, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.renderItem(icon, 0, 0);
        g.pose().popPose();
        g.drawString(font, Component.translatable("editor.create_circuit.table." + key), x + 40, y + 15, UiTheme.SIGNAL, false);
        int line = y + 34;
        for (FormattedCharSequence text : font.split(Component.translatable("editor.create_circuit.table." + key + ".desc"), w - 20)) {
            if (line + 8 > y + CARD - 4) {
                break;
            }
            g.drawString(font, text, x + 10, line, UiTheme.TEXT, false);
            line += 10;
        }
    }

    private void open(Rules.Template t) {
        String name = Component.translatable("template.create_circuit." + t.id()).getString();
        if (t.rules().isEmpty()) {
            CircuitScreen editor = new CircuitScreen(pos, drafts);
            minecraft.setScreen(editor);
            var design = Examples.get(t.example()).copy();
            design.name = name;
            editor.open(design);
        } else {
            minecraft.setScreen(new RuleScreen(pos, drafts, name, null, t.rules()));
        }
    }

    private static ItemStack icon(String template) {
        return new ItemStack(switch (template) {
            case "store_keeper" -> Items.BARREL;
            case "tank_keeper" -> AllBlocks.FLUID_TANK.get();
            case "door_timer" -> Items.OAK_DOOR;
            case "farm_timer" -> Items.WHEAT;
            case "stock_alarm" -> Items.BELL;
            case "remote_switch" -> AllBlocks.REDSTONE_LINK.get();
            case "speed_dial" -> AllBlocks.ROTATION_SPEED_CONTROLLER.get();
            default -> Items.IRON_DOOR;
        });
    }
}
