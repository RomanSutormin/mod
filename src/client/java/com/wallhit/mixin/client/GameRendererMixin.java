package com.wallhit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wallhit.client.WallHitClientMod;
import com.wallhit.client.WallHitConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "pick(F)V", at = @At("RETURN"))
	private void wallhit$pickThroughWalls(float partialTick, CallbackInfo ci) {
		WallHitConfig cfg = WallHitConfig.get();
		if (!cfg.wallHitEnabled) {
			return;
		}

		if (this.minecraft.hitResult instanceof EntityHitResult) {
			return;
		}

		Entity camera = this.minecraft.getCameraEntity();
		LocalPlayer player = this.minecraft.player;
		if (camera == null || player == null) {
			return;
		}

		if (cfg.sneakToMine && player.isShiftKeyDown()) {
			return;
		}

		double entityRange = player.entityInteractionRange();
		if (entityRange <= 0.0) {
			return;
		}

		Vec3 eyePos = camera.getEyePosition(partialTick);
		Vec3 viewVector = camera.getViewVector(partialTick);
		Vec3 endPos = eyePos.add(
				viewVector.x * entityRange,
				viewVector.y * entityRange,
				viewVector.z * entityRange
		);
		AABB searchBox = camera.getBoundingBox()
				.expandTowards(viewVector.scale(entityRange))
				.inflate(1.0, 1.0, 1.0);
		double maxDistSqr = entityRange * entityRange;

		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
				camera,
				eyePos,
				endPos,
				searchBox,
				entity -> EntitySelector.CAN_BE_PICKED.test(entity)
						&& (!cfg.hitOnlySelected || cfg.matchesEntityFilter(entity)),
				maxDistSqr
		);

		if (entityHit != null) {
			this.minecraft.hitResult = entityHit;
			this.minecraft.crosshairPickEntity = entityHit.getEntity();
		}
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void wallhit$noHurtCam(PoseStack poseStack, float partialTick, CallbackInfo ci) {
		if (WallHitConfig.get().noHurtCamEnabled) {
			ci.cancel();
		}
	}

	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void wallhit$zoomFov(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		if (WallHitConfig.get().zoomEnabled && WallHitClientMod.isZooming()) {
			cir.setReturnValue(cir.getReturnValue() * 0.28f);
		}
	}
}
