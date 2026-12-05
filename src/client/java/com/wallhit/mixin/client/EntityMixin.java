package com.wallhit.mixin.client;

import com.wallhit.client.WallHitConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Expands the client-side pick radius only; server-side entity dimensions are unchanged. */
@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "getPickRadius", at = @At("RETURN"), cancellable = true)
	private void wallhit$expandEntityPickRadius(CallbackInfoReturnable<Float> cir) {
		WallHitConfig cfg = WallHitConfig.get();
		if (!cfg.hitboxEnabled || !((Object) this instanceof LivingEntity target)) {
			return;
		}

		Minecraft client = Minecraft.getInstance();
		if (target == client.player || !target.isAlive() || !target.isAttackable()) {
			return;
		}
		if (cfg.hitOnlySelected && !cfg.matchesEntityFilter(target)) {
			return;
		}

		float extra = Math.max(0.0F, Math.min(2.0F, cfg.hitboxExpansion));
		if (extra > 0.0F) {
			cir.setReturnValue(cir.getReturnValue() + extra);
		}
	}
}
