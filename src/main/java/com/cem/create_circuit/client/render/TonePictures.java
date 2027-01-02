package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.logic.PictureChip;
import com.cem.create_circuit.world.ScreenBlock;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

import java.util.IdentityHashMap;
import java.util.Map;

final class TonePictures {

    private static final int UNSEEN = 100;

    private static final int[] COLOURS = new int[16];

    static {
        for (int t = 0; t < COLOURS.length; t++) {
            COLOURS[t] = FastColor.ABGR32.fromArgb32(Tones.colour(t));
        }
    }

    private static final class Entry {
        final ResourceLocation location;
        final DynamicTexture texture;
        byte[] from;
        int unseen;

        Entry(ResourceLocation location, DynamicTexture texture) {
            this.location = location;
            this.texture = texture;
        }
    }

    private static final Map<ScreenBlock.Entity, Entry> ALL = new IdentityHashMap<>();
    private static int seq;

    private TonePictures() {
    }

    static ResourceLocation of(ScreenBlock.Entity screen, byte[] frame) {
        Entry e = ALL.computeIfAbsent(screen, s -> {
            DynamicTexture texture = new DynamicTexture(PictureChip.WIDTH, PictureChip.HEIGHT, false);
            ResourceLocation at = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "dynamic/tones_" + seq++);
            Minecraft.getInstance().getTextureManager().register(at, texture);
            return new Entry(at, texture);
        });
        e.unseen = 0;
        NativeImage image = e.texture.getPixels();
        if (e.from != frame && image != null) {
            e.from = frame;
            for (int y = 0; y < PictureChip.HEIGHT; y++) {
                for (int x = 0; x < PictureChip.WIDTH; x++) {
                    image.setPixelRGBA(x, y, COLOURS[PictureChip.tone(frame, x, y)]);
                }
            }
            e.texture.upload();
        }
        return e.location;
    }

    static void tick() {
        ALL.entrySet().removeIf(e -> {
            boolean gone = e.getKey().isRemoved() || ++e.getValue().unseen > UNSEEN;
            if (gone) {
                release(e.getValue());
            }
            return gone;
        });
    }

    static void clear() {
        ALL.values().forEach(TonePictures::release);
        ALL.clear();
    }

    private static void release(Entry e) {
        Minecraft.getInstance().getTextureManager().release(e.location);
    }
}
