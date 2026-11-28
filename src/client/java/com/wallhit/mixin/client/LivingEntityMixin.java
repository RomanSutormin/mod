package com.wallhit.mixin.client;

import com.wallhit.client.WallHitConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	private static final MobEffectInstance FULLBRIGHT_EFFECT =
			new MobEffectInstance(MobEffects.NIGHT_VISION, 1000, 0, false, false, false);

	@Inject(method = "hasEffect", at = @At("HEAD"), cancellable = true)
	private void wallhit$fullbrightHasEffect(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
		if (WallHitConfig.get().fullbrightEnabled
				&& effect == MobEffects.NIGHT_VISION
				&& (Object) this == Minecraft.getInstance().player) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getEffect", at = @At("HEAD"), cancellable = true)
	private void wallhit$fullbrightGetEffect(Holder<MobEffect> effect, CallbackInfoReturnable<MobEffectInstance> cir) {
		if (WallHitConfig.get().fullbrightEnabled
				&& effect == MobEffects.NIGHT_VISION
				&& (Object) this == Minecraft.getInstance().player) {
			cir.setReturnValue(FULLBRIGHT_EFFECT);
		}
	}
}
