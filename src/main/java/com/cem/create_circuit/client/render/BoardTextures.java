package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.client.ClientDesigns;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.logic.Port;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bakes each circuit design once into a cached {@link DynamicTexture} for world rendering,
 * evicting least-recently-used textures and releasing GPU resources cleanly on logout.
 */
final class BoardTextures {

    private static final int MAX_CACHED = 128;

    private static final int MASK_BASE   = abgr(0x1F5341);
    private static final int MASK_DARK   = abgr(0x1B4A3A);
    private static final int MASK_BORDER = abgr(0x2E7059);
    private static final int TOP_COPPER  = abgr(0xF0935A);
    private static final int BOT_COPPER  = abgr(0x66A9D0);
    private static final int VIA_RING    = abgr(0xC79A4B);
    private static final int VIA_HOLE    = abgr(0x0B100E);
    private static final int PAD_BRASS   = abgr(0xE0B35C);
    private static final int SILKSCREEN  = abgr(0xC9BEA0);
    private static final int BODY_IC     = abgr(0x333A3A);
    private static final int BODY_PANEL  = abgr(0x574038);
    private static final int BODY_CHIP   = abgr(0x3C474C);

    private record Entry(ResourceLocation location, DynamicTexture texture, boolean complete, int designVersion) {
    }

    private static final Map<String, Entry> CACHE = new LinkedHashMap<>(32, 0.75f, true);
    private static int seq;

    private BoardTextures() {
    }

    static ResourceLocation get(String designId, Design design) {
        int ver = ClientDesigns.INSTANCE.version();
        Entry existing = CACHE.get(designId);
        // chips on it may have arrived since
        if (existing != null && (existing.complete || existing.designVersion == ver)) {
            return existing.location;
        }
        if (existing != null) {
            CACHE.remove(designId);
            Minecraft.getInstance().getTextureManager().release(existing.location);
            existing.texture.close();
        }
        Entry created = bake(designId, design, ver);
        CACHE.put(designId, created);
        evictIfNeeded();
        return created.location;
    }

    static void clear() {
        var tm = Minecraft.getInstance().getTextureManager();
        for (Entry e : CACHE.values()) {
            tm.release(e.location);
            e.texture.close();
        }
        CACHE.clear();
    }

    private static void evictIfNeeded() {
        if (CACHE.size() <= MAX_CACHED) {
            return;
        }
        var tm = Minecraft.getInstance().getTextureManager();
        Iterator<Map.Entry<String, Entry>> it = CACHE.entrySet().iterator();
        while (CACHE.size() > MAX_CACHED && it.hasNext()) {
            Entry e = it.next().getValue();
            it.remove();
            tm.release(e.location);
            e.texture.close();
        }
    }

    private static Entry bake(String designId, Design d, int ver) {
        int cellPx = d.width <= 32 ? 6 : d.width <= 56 ? 4 : 3;
        int imgW = d.width * cellPx;
        int imgH = d.height * cellPx;
        NativeImage img = new NativeImage(imgW, imgH, false);

        // solder mask base with subtle weave & border
        for (int y = 0; y < imgH; y++) {
            for (int x = 0; x < imgW; x++) {
                boolean edge = x == 0 || y == 0 || x == imgW - 1 || y == imgH - 1;
                int c = edge ? MASK_BORDER : ((x + y) % 4 == 0 ? MASK_DARK : MASK_BASE);
                img.setPixelRGBA(x, y, c);
            }
        }

        // bottom copper layer (steel blue)
        drawCopperLayer(img, d, Design.BOTTOM, cellPx, BOT_COPPER);

        // top copper layer (copper)
        drawCopperLayer(img, d, Design.TOP, cellPx, TOP_COPPER);

        for (int cy = 0; cy < d.height; cy++) {
            for (int cx = 0; cx < d.width; cx++) {
                if ((d.copper[Design.TOP][d.index(cx, cy)] & Design.VIA) != 0) {
                    int px = cx * cellPx;
                    int py = cy * cellPx;
                    fill(img, px, py, px + cellPx, py + cellPx, VIA_RING);
                    if (cellPx >= 3) {
                        fill(img, px + 1, py + 1, px + cellPx - 1, py + cellPx - 1, VIA_HOLE);
                    }
                }
            }
        }

        boolean complete = true;
        // part silhouettes, silkscreen outlines & solder pads
        for (Part p : d.parts) {
            PartSpec spec = Parts.resolve(p, ClientDesigns.INSTANCE);
            if (spec == null) {
                complete = false;
                continue;
            }
            int x0 = p.x * cellPx;
            int y0 = p.y * cellPx;
            int x1 = (p.x + spec.width(p.rot)) * cellPx;
            int y1 = (p.y + spec.height(p.rot)) * cellPx;

            int body = switch (spec.category()) {
                case PANEL, WORLD -> BODY_PANEL;
                case CHIP -> BODY_CHIP;
                default -> BODY_IC;
            };
            outline(img, x0, y0, x1, y1, SILKSCREEN);
            if (x1 - x0 > 2 && y1 - y0 > 2) {
                fill(img, x0 + 1, y0 + 1, x1 - 1, y1 - 1, body);
            }
            // Pin-1 indicator
            if (x0 + 1 < imgW && y0 + 1 < imgH) {
                img.setPixelRGBA(x0 + 1, y0 + 1, PAD_BRASS);
            }
            for (Port port : spec.ports()) {
                int px = (p.x + spec.portX(port, p.rot)) * cellPx;
                int py = (p.y + spec.portY(port, p.rot)) * cellPx;
                int pad = Math.max(1, cellPx - 1);
                fill(img, px, py, px + pad, py + pad, PAD_BRASS);
            }
        }

        DynamicTexture tex = new DynamicTexture(img);
        tex.setFilter(false, false);
        String safe = designId.replaceAll("[^a-z0-9_.-]", "_");
        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(
                CreateCircuit.MOD_ID, "dynamic/board_" + (seq++) + "_" + safe);
        Minecraft.getInstance().getTextureManager().register(loc, tex);
        return new Entry(loc, tex, complete, ver);
    }

    private static void drawCopperLayer(NativeImage img, Design d, int layer, int cellPx, int color) {
        int half = cellPx / 2;
        int thick = Math.max(1, cellPx / 2);
        int start = Math.max(0, half - thick / 2);
        int end = Math.min(cellPx, start + thick);

        for (int cy = 0; cy < d.height; cy++) {
            for (int cx = 0; cx < d.width; cx++) {
                int bits = d.copper[layer][d.index(cx, cy)] & 31;
                if (bits == 0) {
                    continue;
                }
                int bx = cx * cellPx;
                int by = cy * cellPx;
                fill(img, bx + start, by + start, bx + end, by + end, color);
                if ((bits & Design.N) != 0) {
                    fill(img, bx + start, by, bx + end, by + end, color);
                }
                if ((bits & Design.S) != 0) {
                    fill(img, bx + start, by + start, bx + end, by + cellPx, color);
                }
                if ((bits & Design.W) != 0) {
                    fill(img, bx, by + start, bx + end, by + end, color);
                }
                if ((bits & Design.E) != 0) {
                    fill(img, bx + start, by + start, bx + cellPx, by + end, color);
                }
            }
        }
    }

    private static void fill(NativeImage img, int x0, int y0, int x1, int y1, int abgr) {
        int w = img.getWidth();
        int h = img.getHeight();
        for (int y = Math.max(0, y0); y < Math.min(h, y1); y++) {
            for (int x = Math.max(0, x0); x < Math.min(w, x1); x++) {
                img.setPixelRGBA(x, y, abgr);
            }
        }
    }

    private static void outline(NativeImage img, int x0, int y0, int x1, int y1, int abgr) {
        fill(img, x0, y0, x1, y0 + 1, abgr);
        fill(img, x0, y1 - 1, x1, y1, abgr);
        fill(img, x0, y0, x0 + 1, y1, abgr);
        fill(img, x1 - 1, y0, x1, y1, abgr);
    }

    private static int abgr(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return 0xFF000000 | (b << 16) | (g << 8) | r;
    }
}
