package com.cem.create_circuit.shots;

import com.cem.create_circuit.CreateCircuit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Takes pictures without anyone at the keyboard. Start with tools/shots.sh; a fresh flat world is
 * made, every shot is set up, photographed into run/screenshots and the game closes.
 */
@EventBusSubscriber(modid = CreateCircuit.MOD_ID, value = Dist.CLIENT)
public final class Shots {

    /**
     * @param server runs on the server thread first: place blocks, move the player
     * @param client runs on the client one second later: open a screen, click
     * @param ticks  time between {@code client} and the picture
     */
    public record Shot(String name, Consumer<ServerPlayer> server, Consumer<Minecraft> client, int ticks) {
    }

    private static final String WANTED = System.getProperty("create_circuit.shots", "");
    private static final int SETTLE = 20;
    private static List<Shot> list;
    private static int index;
    private static int wait;
    private static int phase;
    private static boolean started;
    /** Set by a shot that turns out to have nothing to show. */
    static boolean skip;

    private Shots() {
    }

    private static List<Shot> collect() {
        List<Shot> all = new ArrayList<>();
        if (WANTED.equals("demo")) {
            DemoWorld.add(all);
            return all;
        }
        if (WANTED.equals("kor_open")) {
            KorWorld.check(all);
            return all;
        }
        if (WANTED.equals("kor")) {
            KorWorld.add(all);
            return all;
        }
        if (WANTED.equals("showcase")) {
            Showcase.add(all);
            return all;
        }
        if (WANTED.equals("showcase_open")) {
            Showcase.check(all);
            return all;
        }
        if (WANTED.equals("demo_lessons")) {
            DemoWorld.addLessons(all);
            return all;
        }
        if (WANTED.equals("demo_open")) {
            DemoWorld.check(all);
            return all;
        }
        if (WANTED.equals("vehicles")) {
            VehicleWorld.add(all);
            return all;
        }
        if (WANTED.equals("vehicles_open")) {
            VehicleWorld.check(all);
            return all;
        }
        EditorShots.add(all);
        WorldShots.add(all);
        GuideShots.add(all);
        PonderShots.add(all);
        if (!WANTED.equals("all")) {
            List<String> prefixes = List.of(WANTED.split(","));
            all.removeIf(s -> prefixes.stream().noneMatch(s.name()::startsWith));
        }
        return all;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (WANTED.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                if (list == null) {
                    list = collect();
                    options(mc); // reloads resources; the overlay is gone when that is finished
                } else {
                    started = true;
                    wait = 60; // counted once the world is there, so the terrain can load
                    mc.tell(() -> start(mc)); // not from inside a tick: loading a world ticks the game itself
                }
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || mc.getOverlay() != null || --wait > 0) {
            return;
        }
        if (index >= list.size()) {
            CreateCircuit.LOGGER.info("SHOTS DONE {}", list.size());
            mc.stop();
            wait = Integer.MAX_VALUE;
            return;
        }
        Shot shot = list.get(index);
        try {
            switch (phase) {
                case 0 -> {
                    mc.setScreen(null);
                    ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    mc.getSingleplayerServer().executeBlocking(() -> {
                        player.getAbilities().flying = true; // the camera must not fall
                        player.onUpdateAbilities();
                        shot.server().accept(player);
                    });
                    wait = shot.name().startsWith("guide_adv_") ? 1 : SETTLE; // nothing in the world to wait for
                    phase = 1;
                }
                case 1 -> {
                    skip = false;
                    shot.client().accept(mc);
                    if (skip) {
                        phase = 0;
                        index++;
                        return;
                    }
                    mc.options.hideGui = mc.screen == null && !shot.name().startsWith("world_goggles") && !shot.name().startsWith("world_held") && !shot.name().startsWith("world_tools");
                    wait = Math.max(1, shot.ticks());
                    phase = 2;
                }
                default -> {
                    mc.options.hideGui = mc.screen == null && !shot.name().startsWith("world_goggles") && !shot.name().startsWith("world_held") && !shot.name().startsWith("world_tools");
                    Screenshot.grab(mc.gameDirectory, shot.name() + ".png", mc.getMainRenderTarget(),
                            m -> CreateCircuit.LOGGER.info("SHOT {} ({})", shot.name(), mc.getSoundManager().getDebugString()));
                    phase = 0;
                    index++;
                }
            }
        } catch (RuntimeException e) {
            CreateCircuit.LOGGER.error("SHOT FAILED {}", shot.name(), e);
            phase = 0;
            index++;
        }
    }

    private static void options(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        // quiet, but not off: sounds that would play are written to the log
        mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.02);
        mc.getSoundManager().addListener((sound, set, range) -> {
            if (sound.getLocation().getNamespace().equals(CreateCircuit.MOD_ID)) {
                CreateCircuit.LOGGER.info("SOUND {} at {} {} {}, heard up to {} blocks", sound.getLocation().getPath(),
                        (int) sound.getX(), (int) sound.getY(), (int) sound.getZ(), range);
            }
        });
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.options.hideGui = true;
        mc.options.guiScale().set(Integer.getInteger("create_circuit.guiScale", 2));
        mc.options.languageCode = System.getProperty("create_circuit.lang", "en_us");
        mc.getLanguageManager().setSelected(mc.options.languageCode);
        mc.reloadResourcePacks();
        mc.resizeDisplay();
    }

    private static void start(Minecraft mc) {
        if (WANTED.endsWith("_open")) {
            mc.createWorldOpenFlows().openWorld("shots-packed", () -> CreateCircuit.LOGGER.error("SHOT FAILED: world did not open"));
            return;
        }
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        LevelSettings settings = new LevelSettings(WANTED.equals("demo") ? DemoWorld.NAME : WANTED.equals("showcase") ? Showcase.NAME : WANTED.equals("vehicles") ? VehicleWorld.NAME : WANTED.equals("kor") ? KorWorld.NAME : "shots", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("shots-" + System.currentTimeMillis(), settings,
                new WorldOptions(1, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
    }
}
