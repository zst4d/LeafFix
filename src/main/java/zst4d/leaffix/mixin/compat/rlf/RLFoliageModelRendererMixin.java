package zst4d.leaffix.mixin.compat.rlf;

import net.minecraft.client.renderer.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import zst4d.leaffix.compat.rlf.RLFoliageCrossQuadCulling;

/**
 * Optional integration with RLFoliage's custom ModelRenderer.
 *
 * The target is deliberately pseudo and non-remapped so LeafFix does not
 * require RLFoliage at compile time. The BufferBuilder call uses its explicit
 * 1.12.2 SRG name.
 */
@Pseudo
@Mixin(targets = "betterfoliage.render.ModelRenderer", remap = false)
public abstract class RLFoliageModelRendererMixin {
    @Redirect(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/BufferBuilder;func_181675_d()V",
            remap = false
        ),
        remap = false
    )
    private void leaffix$captureCrossQuadVertex(BufferBuilder buffer) {
        RLFoliageCrossQuadCulling.capture(this, buffer);
    }
}
