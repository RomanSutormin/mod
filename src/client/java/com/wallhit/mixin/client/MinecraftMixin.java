package com.wallhit.mixin.client;

import com.wallhit.client.SilentAimRunner;
import com.wallhit.client.WallHitConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {

	@Shadow
	public LocalPlayer player;

	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void wallhit$seeThroughWalls(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (WallHitConfig.get().shouldHighlight(entity, this.player)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "startAttack()Z", at = @At("HEAD"))
	private void wallhit$redirectSilentAimAttack(CallbackInfoReturnable<Boolean> cir) {
		SilentAimRunner.beforeAttack((Minecraft) (Object) this);
	}
}
