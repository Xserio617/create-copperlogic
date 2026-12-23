package com.cem.create_circuit.client;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.CableScissorsItem;
import com.cem.create_circuit.item.WireCover;
import com.cem.create_circuit.item.WireItem;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.HangingWires;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.PowerGrids;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * With wire, scissors or multimeter in the hand: shows which terminal a click means, and the wire that would be hung.
 * With Dried Kelp or dye: shows which wire a click means.
 */
final class WirePreview {

    private static final int PLUS = 0xE8604C, MINUS = 0x5B7FD0, PLAIN = 0xE8E2D0, GOOD = 0x7BD88F, BAD = 0xE8604C;

    private WirePreview() {
    }

    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null) {
            return;
        }
        ItemStack cover = WireCover.fits(mc.player.getMainHandItem()) ? mc.player.getMainHandItem() : mc.player.getOffhandItem();
        if (WireCover.fits(cover)) {
            aimed(HangingWires.aimed(mc.player), cover);
        }
        ItemStack stack = mc.player.getMainHandItem().getItem() instanceof WireItem ? mc.player.getMainHandItem() : mc.player.getOffhandItem();
        WireItem wire = stack.getItem() instanceof WireItem w ? w : null;
        boolean meter = mc.player.getMainHandItem().is(Reg.MULTIMETER.get());
        if (meter) {
            probe(mc, mc.player.getMainHandItem().get(Reg.WIRE_START.get()));
        }
        if (wire == null && !meter && !CableScissorsItem.cutsWires(mc.player.getMainHandItem())) {
            return;
        }
        HitResult hit = mc.hitResult;
        BlockEntity target = hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? Electric.at(mc.level, b.getBlockPos()) : null;
        int terminal = -1;
        boolean all = wire == null && CableScissorsItem.cutsAll(mc.player.getMainHandItem(), mc.player);
        if (target instanceof Electric e && e.takesWires()) {
            terminal = wire != null ? wire.aim(target, hit.getLocation()) : Ports.nearest(target, hit.getLocation());
            for (int i = 0; i < e.terminals(); i++) {
                boolean chosen = i == terminal || all || wire != null && wire.kind.cores == 2 && i == terminal + 1;
                Vec3 p = Ports.end(target, i);
                Outliner.getInstance().showAABB("circuit_terminal" + i, AABB.ofSize(p, 0.16, 0.16, 0.16))
                        .colored(!e.polar() ? PLAIN : i % 2 == 0 ? PLUS : MINUS).lineWidth(chosen ? 1 / 24f : 1 / 96f);
            }
        }
        WireItem.Start start = wire == null ? null : stack.get(Reg.WIRE_START.get());
        if (start == null || !(mc.level.getBlockEntity(start.pos()) instanceof Electric first) || start.terminal() >= first.terminals()) {
            return;
        }
        BlockEntity from = mc.level.getBlockEntity(start.pos());
        Vec3 a = Ports.end(from, start.terminal());
        boolean ok;
        Vec3 b;
        if (terminal >= 0) {
            b = Ports.end(target, terminal);
            ok = PowerGrids.refuse(mc.level, from, start.terminal(), target, terminal, wire.kind) == null;
        } else {
            b = hit == null ? mc.player.getEyePosition() : hit.getLocation();
            ok = a.distanceTo(b) <= wire.kind.reach;
        }
        line("circuit_wire", HangingWires.path(a, b), ok, 1 / 24f);
    }

    private static void line(String name, Vec3[] path, boolean ok, float width) {
        for (int i = 1; i < path.length; i++) {
            Outliner.getInstance().showLine(name + i, path[i - 1], path[i]).colored(ok ? GOOD : BAD).lineWidth(width);
        }
    }

    private static void aimed(HangingWires.Hit hit, ItemStack cover) {
        if (hit == null) {
            return;
        }
        for (Ports.Link core : ((Electric) hit.be()).ports().links()) {
            Vec3[] path = core.sameWire(hit.link()) ? HangingWires.path(hit.be(), core) : null;
            if (path != null) {
                // thicker than a wrapped wire, or it would be hidden inside
                line("circuit_core" + core.from + "_", path, WireCover.refuse(cover, core) == null, 1 / 8f);
            }
        }
    }

    /** Marks where the first probe of the multimeter is. */
    private static void probe(Minecraft mc, WireItem.Start start) {
        if (start != null && mc.level.getBlockEntity(start.pos()) instanceof Electric e && start.terminal() < e.terminals()) {
            Vec3 p = Ports.end(mc.level.getBlockEntity(start.pos()), start.terminal());
            Outliner.getInstance().showAABB("circuit_probe", AABB.ofSize(p, 0.22, 0.22, 0.22)).colored(GOOD).lineWidth(1 / 24f);
        }
    }
}
