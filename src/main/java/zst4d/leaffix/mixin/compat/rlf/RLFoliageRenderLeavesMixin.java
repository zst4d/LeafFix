package zst4d.leaffix.mixin.compat.rlf;

import net.minecraft.client.renderer.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import zst4d.leaffix.compat.rlf.RLFoliageCrossQuadCulling;

import java.util.function.Supplier;

/**
 * Scopes custom-quad clipping to RLFoliage 2.5.4's leaf renderer.
 *
 * Keep every target argument in the callback descriptor. BlockContext is
 * optional at compile time, so it is accepted as a coerced Object and read
 * through its public getWorld/getPos methods.
 */
@Pseudo
@Mixin(targets = "betterfoliage.render.feature.RenderLeaves", remap = false)
public abstract class RLFoliageRenderLeavesMixin {
    @Inject(method = "render", at = @At("HEAD"), remap = false)
    private void leaffix$beginCrossQuadClipping(
        @Coerce Object blockContext,
        Supplier<Boolean> renderBase,
        Supplier<BufferBuilder> worldRenderer,
        boolean renderPrimary,
        boolean renderCutout,
        CallbackInfoReturnable<Boolean> cir
    ) {
        RLFoliageCrossQuadCulling.begin(blockContext);
    }

    @Inject(method = "render", at = @At("RETURN"), remap = false)
    private void leaffix$endCrossQuadClipping(CallbackInfoReturnable<Boolean> cir) {
        RLFoliageCrossQuadCulling.end();
    }
}
