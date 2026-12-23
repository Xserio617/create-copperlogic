package com.cem.create_circuit;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** A liquid with everything that belongs to it: type, still and flowing form, block and bucket. */
public final class Liquid {

    public final String id;
    public final Supplier<FluidType> type;
    public final Supplier<FlowingFluid> still;
    public final Supplier<FlowingFluid> flowing;
    public final DeferredBlock<LiquidBlock> block;
    public final DeferredItem<BucketItem> bucket;

    private interface Pool {
        LiquidBlock make(FlowingFluid fluid, BlockBehaviour.Properties properties);
    }

    /** An acid: burns for {@code damage} once every {@code interval} ticks and wears blocks down. */
    static Liquid acid(String id, MapColor color, float damage, int interval, int corrosionTime, DeferredRegister<FluidType> types,
                       DeferredRegister<Fluid> fluids, DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        // animals and villagers walk around it
        return new Liquid(id, color, FluidType.Properties.create().density(1200).viscosity(1500).pathType(PathType.DAMAGE_OTHER).adjacentPathType(PathType.DANGER_OTHER),
                (fluid, p) -> new AcidBlock(fluid, p, damage, interval, corrosionTime), types, fluids, blocks, items);
    }

    /** Thick, slow and harmless. */
    static Liquid syrup(String id, MapColor color, DeferredRegister<FluidType> types, DeferredRegister<Fluid> fluids,
                        DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        return new Liquid(id, color, FluidType.Properties.create().density(1100).viscosity(4000), LiquidBlock::new, types, fluids, blocks, items);
    }

    private Liquid(String id, MapColor color, FluidType.Properties look, Pool pool, DeferredRegister<FluidType> types, DeferredRegister<Fluid> fluids,
                   DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        this.id = id;
        type = types.register(id, () -> new FluidType(look.canSwim(false).canDrown(true)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
        still = fluids.register(id, () -> new BaseFlowingFluid.Source(properties()));
        flowing = fluids.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(properties()));
        block = blocks.register(id, () -> pool.make(still.get(), BlockBehaviour.Properties.of().mapColor(color)
                .replaceable().noCollission().strength(100).pushReaction(PushReaction.DESTROY).noLootTable().liquid()));
        bucket = items.registerItem(id + "_bucket", p -> new BucketItem(still.get(), p),
                new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));
    }

    private BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(type, still, flowing).block(block).bucket(bucket)
                .slopeFindDistance(3).levelDecreasePerBlock(2);
    }
}
