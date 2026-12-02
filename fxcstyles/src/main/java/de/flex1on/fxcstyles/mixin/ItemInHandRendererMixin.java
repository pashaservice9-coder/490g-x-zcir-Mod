package de.flex1on.fxcstyles.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.ItemInHandRenderer;

import de.flex1on.fxcstyles.config.FxcConfig;

/**
 * Warum ein Mixin: Es gibt keine Fabric-API für die First-Person-Position des Items.
 * Wir verschieben/skalieren die PoseStack für jeden Arm (push am Anfang, pop am Ende).
 *
 * Ziel (1.21.11, Mojang-Mappings, geprüft auf mappings.dev):
 * renderArmWithItem(AbstractClientPlayer, float, float, InteractionHand, float, ItemStack, float, PoseStack, SubmitNodeCollector, int)
 * require = 0: Passt die Signatur nicht, wird die Funktion still deaktiviert statt abzustürzen.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
	private void fxcstyles$pushHand(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
		FxcConfig c = FxcConfig.get();
		poseStack.pushPose();
		poseStack.translate(c.handX, c.handY, -c.handZ);
		poseStack.scale(c.handScale, c.handScale, c.handScale);
	}

	@Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
	private void fxcstyles$popHand(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
		poseStack.popPose();
	}
}
