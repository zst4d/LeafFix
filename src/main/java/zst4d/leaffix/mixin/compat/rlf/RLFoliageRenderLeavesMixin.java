package zst4d.leaffix.mixin.compat.rlf;

import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import zst4d.leaffix.compat.rlf.RLFoliageCrossQuadCulling;

/**
 * Scopes custom-quad clipping to RLFoliage's leaf renderer only.
 */
@Pseudo
@Mixin(targets = "betterfoliage.render.feature.RenderLeaves", remap = false)
public abstract class RLFoliageRenderLeavesMixin {
    @Inject(method = "render", at = @At("HEAD"), remap = false)
    private void leaffix$beginCrossQuadClipping(
        @Coerce Object blockContext,
        CallbackInfoReturnable<Boolean> cir
    ) {
        RLFoliageCrossQuadCulling.begin(blockContext);
    }

    @Inject(method = "render", at = @At("RETURN"), remap = false)
    private void leaffix$endCrossQuadClipping(CallbackInfoReturnable<Boolean> cir) {
        RLFoliageCrossQuadCulling.end();
    }
}
