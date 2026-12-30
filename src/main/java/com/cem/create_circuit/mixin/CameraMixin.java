package com.cem.create_circuit.mixin;

import com.cem.create_circuit.client.ScreenFocus;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the view stand in front of a Screen while someone types. */
@Mixin(Camera.class)
abstract class CameraMixin {

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch, float roll);

    @Inject(method = "setup", at = @At("TAIL"))
    private void create_circuit$screenFocus(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        ScreenFocus.View view = ScreenFocus.view((Camera) (Object) this);
        if (view != null) {
            setRotation(view.yaw(), view.pitch(), view.roll());
            setPosition(view.position());
        }
    }
}
