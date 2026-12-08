package dev.nyan.mixin;

import dev.nyan.NyanClient;
import dev.nyan.module.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void nyan$zoom(Camera camera, float delta, boolean changing, CallbackInfoReturnable<Double> cir) {
        if (changing && Modules.ZOOM.enabled() && NyanClient.zoomKey.isPressed()) cir.setReturnValue(cir.getReturnValue() / 4.0);
    }
}
