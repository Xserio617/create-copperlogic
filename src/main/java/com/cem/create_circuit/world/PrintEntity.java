package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public final class PrintEntity extends HangingEntity implements IEntityWithComplexSpawn {

    private static final double DEPTH = 1 / 16.0;

    private Print print = new Print("", 1, 1);

    public PrintEntity(EntityType<? extends PrintEntity> type, Level level) {
        super(type, level);
    }

    public static PrintEntity hang(Level level, BlockPos clicked, Direction side, Print print) {
        PrintEntity best = null;
        double nearest = Double.MAX_VALUE;
        Direction right = side.getCounterClockWise();
        for (int x = -print.width() / 2; x <= print.width() / 2; x++) {
            for (int y = -print.height() / 2; y <= print.height() / 2; y++) {
                PrintEntity e = new PrintEntity(Reg.PRINT_ENTITY.get(), level);
                e.print = print;
                e.pos = clicked.relative(right, x).above(y);
                e.setDirection(side);
                double far = e.getBoundingBox().getCenter().distanceToSqr(Vec3.atCenterOf(clicked));
                if (far < nearest && e.getBoundingBox().inflate(0.01).contains(Vec3.atCenterOf(clicked).relative(side, -0.47)) && e.survives()) {
                    best = e;
                    nearest = far;
                }
            }
        }
        return best;
    }

    public Print print() {
        return print;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected AABB calculateBoundingBox(BlockPos at, Direction side) {

        int w = print == null ? 1 : print.width(), h = print == null ? 1 : print.height();
        Vec3 middle = Vec3.atCenterOf(at).relative(side, DEPTH / 2 - 0.5)
                .relative(side.getCounterClockWise(), w % 2 == 0 ? 0.5 : 0).add(0, h % 2 == 0 ? 0.5 : 0, 0);
        boolean x = side.getAxis() == Direction.Axis.X;
        return AABB.ofSize(middle, x ? DEPTH : w, h, x ? w : DEPTH);
    }

    private ItemStack stack() {
        ItemStack stack = new ItemStack(Reg.PRINT.get());
        stack.set(Reg.PRINTED.get(), print);
        return stack;
    }

    @Override
    public void dropItem(Entity breaker) {
        if (level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            playSound(SoundEvents.PAINTING_BREAK, 1, 1);
            if (!(breaker instanceof Player p && p.hasInfiniteMaterials())) {
                spawnAtLocation(stack());
            }
        }
    }

    @Override
    public void playPlacementSound() {
        playSound(SoundEvents.PAINTING_PLACE, 1, 1);
    }

    @Override
    public ItemStack getPickResult() {
        return stack();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Side", (byte) direction.get2DDataValue());
        tag.putString("Picture", print.id());
        tag.putInt("Width", print.width());
        tag.putInt("Height", print.height());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        print = new Print(tag.getString("Picture"), tag.getInt("Width"), tag.getInt("Height"));
        super.readAdditionalSaveData(tag);
        setDirection(Direction.from2DDataValue(tag.getByte("Side")));
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf b) {
        b.writeBlockPos(pos).writeByte(direction.get2DDataValue());
        Print.STREAM_CODEC.encode(b, print);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf b) {
        pos = b.readBlockPos();
        int side = b.readByte();
        print = Print.STREAM_CODEC.decode(b);
        setDirection(Direction.from2DDataValue(side));
    }
}
