package com.kairo.colorfilters.mixin;

import com.kairo.colorfilters.render.FilterShaderManager;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRenderer.class, priority = 1500)
public abstract class GameRendererMixin {

    @Inject(
        method = "renderWorld",
        at = @At("TAIL")
    )
    private void colorfilters$onRenderWorldTail(RenderTickCounter tickCounter, CallbackInfo ci) {
        FilterShaderManager.renderPostProcess(tickCounter.getTickDelta(true), false);
    }

    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;draw()V",
            shift = At.Shift.AFTER
        )
    )
    private void colorfilters$onRenderWholeScreen(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        FilterShaderManager.renderPostProcess(tickCounter.getTickDelta(true), true);
    }
}
