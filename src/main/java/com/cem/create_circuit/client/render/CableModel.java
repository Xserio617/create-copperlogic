package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.CablePath;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Draws a ribbon cable along its {@link CablePath}. */
public final class CableModel extends BakedModelWrapper<BakedModel> {

    private static final ModelProperty<List<CablePath.Box>> PATH = new ModelProperty<>();
    private static final FaceBakery BAKERY = new FaceBakery();

    private final TextureAtlasSprite ribbon, plug;

    private CableModel(BakedModel plain, TextureAtlasSprite ribbon, TextureAtlasSprite plug) {
        super(plain);
        this.ribbon = ribbon;
        this.plug = plug;
    }

    public static void replace(ModelEvent.ModifyBakingResult event) {
        TextureAtlasSprite ribbon = event.getTextureGetter().apply(material("ribbon_cable")), plug = event.getTextureGetter().apply(material("ribbon_connector"));
        for (BlockState state : Reg.CABLE.get().getStateDefinition().getPossibleStates()) {
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state), (id, plain) -> new CableModel(plain, ribbon, plug));
        }
    }

    private static Material material(String name) {
        return new Material(InventoryMenu.BLOCK_ATLAS, ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/" + name));
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return data.derive().with(PATH, CablePath.of(level, pos, state)).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
        List<CablePath.Box> path = data.get(PATH);
        if (path == null) {
            return super.getQuads(state, side, random, data, type);
        }
        if (side != null) {
            return List.of();
        }
        List<BakedQuad> quads = new ArrayList<>();
        for (CablePath.Box box : path) {
            for (Direction face : Direction.values()) {
                quads.add(quad(box, face));
            }
        }
        return quads;
    }

    private BakedQuad quad(CablePath.Box box, Direction face) {
        Direction.Axis across = face.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X,
                upright = face.getAxis() == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
        float w = size(box, across), h = size(box, upright);
        float[] uv;
        int turn = 0;
        if (box.plug()) {
            uv = new float[]{5, 5, 5 + Math.min(w, 6), 5 + Math.min(h, 6)};
        } else if (box.strands() == across) {
            uv = new float[]{0, 0, Math.min(h, 16), Math.min(w, 16)};
            turn = 90;
        } else {
            uv = new float[]{0, 0, Math.min(w, 16), Math.min(h, 16)};
        }
        // the red edge stays on one side when the ribbon goes around a corner
        if (!box.plug() && (box.strands() == across ? face != Direction.UP : face == Direction.NORTH || face == Direction.EAST)) {
            float u = uv[0];
            uv[0] = uv[2];
            uv[2] = u;
        }
        return BAKERY.bakeQuad(new Vector3f(box.from()), new Vector3f(box.to()), new BlockElementFace(null, -1, "", new BlockFaceUV(uv, turn)),
                box.plug() ? plug : ribbon, face, BlockModelRotation.X0_Y0, null, true);
    }

    private static float size(CablePath.Box box, Direction.Axis axis) {
        return box.to()[axis.ordinal()] - box.from()[axis.ordinal()];
    }
}
