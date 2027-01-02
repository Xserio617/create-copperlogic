package com.cem.create_circuit.compat;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.GaugeHand;
import com.cem.create_circuit.world.MeterBlock;
import com.cem.create_circuit.world.PrinterBlock;
import com.cem.create_circuit.world.ScreenBlock;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.behaviour.display.DisplayTarget;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

public final class DisplayLinks {

    private static final DeferredRegister<DisplaySource> SOURCES =
            DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, CreateCircuit.MOD_ID);
    private static final DeferredRegister<DisplayTarget> TARGETS =
            DeferredRegister.create(CreateRegistries.DISPLAY_TARGET, CreateCircuit.MOD_ID);

    public static final Supplier<DisplaySource> TERMINAL = SOURCES.register("terminal", Terminal::new);
    private static final Supplier<DisplaySource> METER = SOURCES.register("meter", Meter::new);
    private static final Supplier<DisplaySource> PRINTER = SOURCES.register("printer", Printer::new);
    private static final Supplier<DisplayTarget> SCREEN = TARGETS.register("circuit_screen", Screen::new);

    private DisplayLinks() {
    }

    static void register(IEventBus bus) {
        SOURCES.register(bus);
        TARGETS.register(bus);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            DisplaySource.BY_BLOCK.add(Reg.BOARD.get(), TERMINAL.get());
            DisplaySource.BY_BLOCK.add(Reg.RACK.get(), TERMINAL.get());
            DisplaySource.BY_BLOCK.add(Reg.VOLTMETER.get(), METER.get());
            DisplaySource.BY_BLOCK.add(Reg.AMMETER.get(), METER.get());
            DisplaySource.BY_BLOCK.add(Reg.DASHBOARD_GAUGE.get(), METER.get());
            DisplaySource.BY_BLOCK.add(Reg.GAUGE_PANEL.get(), METER.get());
            DisplaySource.BY_BLOCK.add(Reg.PRINTER.get(), PRINTER.get());
            DisplayTarget.BY_BLOCK.register(Reg.SCREEN.get(), SCREEN.get());
        }));
    }

    private static final class Terminal extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (context.getSourceBlockEntity() instanceof CircuitHostEntity host) {
                for (int i = 0; i < host.slots(); i++) {
                    List<String> text = host.text(i);
                    if (!text.isEmpty()) {
                        return text.stream().limit(stats.maxRows()).map(Component::literal).toList();
                    }
                }
            }
            return EMPTY;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return 20;
        }
    }

    private static final class Meter extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            return switch (context.getSourceBlockEntity()) {
                case MeterBlock.Entity meter -> List.of(Component.literal(meter.text()));
                case GaugeHand.Holder gauge -> gauge.hands().stream().filter(h -> h.value() >= 0 || gauge.hands().size() == 1)
                        .map(h -> Component.literal(h.text())).toList();
                case null, default -> EMPTY;
            };
        }

        @Override
        public int getPassiveRefreshTicks() {
            return 20;
        }
    }

    private static final class Printer extends DisplaySource {
        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (context.getSourceBlockEntity() instanceof PrinterBlock.Entity printer) {
                MutableComponent paper = Component.translatable("message.create_circuit.printer.paper", printer.paper(), PrinterBlock.Entity.ROOM);
                if (printer.busy()) {
                    return List.of(paper, Component.translatable("goggles.create_circuit.printer.printing", printer.progress()));
                }
                return List.of(paper);
            }
            return EMPTY;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return 20;
        }
    }

    private static final class Screen extends DisplayTarget {
        @Override
        public void acceptText(int line, List<MutableComponent> text, DisplayLinkContext context) {
            if (context.getTargetBlockEntity() instanceof ScreenBlock.Entity screen) {
                for (int i = 0; i < text.size() && line + i < Sim.ROWS; i++) {
                    screen.controller().print(line + i, text.get(i).getString());
                }
            }
        }

        @Override
        public DisplayTargetStats provideStats(DisplayLinkContext context) {
            return new DisplayTargetStats(Sim.ROWS, Sim.COLS, this);
        }
    }
}
