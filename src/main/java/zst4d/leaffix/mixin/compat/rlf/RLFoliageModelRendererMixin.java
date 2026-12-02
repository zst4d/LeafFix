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
 * The target is deliberately pseudo so LeafFix does not require RLFoliage to
 * be installed or present at compile time. Minecraft method references inside
 * the target still need normal SRG remapping.
 */
@Pseudo
@Mixin(targets = "betterfoliage.render.ModelRenderer")
public abstract class RLFoliageModelRendererMixin {
    @Redirect(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/BufferBuilder;endVertex()V"
        )
    )
    private void leaffix$captureCrossQuadVertex(BufferBuilder buffer) {
        RLFoliageCrossQuadCulling.capture(this, buffer);
    }
}
