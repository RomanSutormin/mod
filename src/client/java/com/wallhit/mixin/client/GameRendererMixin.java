package com.wallhit.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

	@Inject(
			method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
			at = @At("RETURN"),
			cancellable = true
	)
	private void wallhit$pickThroughWalls(
			Entity camera,
			double blockInteractionRange,
			double entityInteractionRange,
			float partialTick,
			CallbackInfoReturnable<HitResult> cir
	) {
		HitResult original = cir.getReturnValue();
		if (original instanceof EntityHitResult) {
			return;
		}

		if (entityInteractionRange <= 0.0) {
			return;
		}

		Vec3 eyePos = camera.getEyePosition(partialTick);
		Vec3 viewVector = camera.getViewVector(partialTick);
		Vec3 endPos = eyePos.add(
				viewVector.x * entityInteractionRange,
				viewVector.y * entityInteractionRange,
				viewVector.z * entityInteractionRange
		);
		AABB searchBox = camera.getBoundingBox()
				.expandTowards(viewVector.scale(entityInteractionRange))
				.inflate(1.0, 1.0, 1.0);
		double maxDistSqr = entityInteractionRange * entityInteractionRange;

		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
				camera,
				eyePos,
				endPos,
				searchBox,
				EntitySelector.CAN_BE_PICKED,
				maxDistSqr
		);

		if (entityHit != null) {
			cir.setReturnValue(entityHit);
		}
	}
}
