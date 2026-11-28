package com.wallhit.mixin.client;

import com.wallhit.client.WallHitConfig;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {

	@Shadow
	@Final
	private ClientPacketListener connection;

	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void wallhit$reachAttack(Player player, Entity target, CallbackInfo ci) {
		WallHitConfig cfg = WallHitConfig.get();
		if (!cfg.reachDefaultEnabled && !cfg.reachAdvancedEnabled) {
			return;
		}
		if (player == null || target == null || this.connection == null) {
			return;
		}

		double dist = player.distanceTo(target);
		if (dist <= 3.2) {
			return;
		}

		double maxRange = cfg.reachAdvancedEnabled ? 32.0 : 16.0;
		if (dist > maxRange) {
			return;
		}

		Vec3 origPos = player.position();
		Vec3 targetPos = target.position();
		Vec3 toTarget = targetPos.subtract(origPos);
		double len = toTarget.length();
		if (len < 0.001) {
			return;
		}

		// Stop ~2 blocks in front of the target
		Vec3 attackPos = origPos.add(toTarget.scale(Math.max(0.0, (len - 2.0) / len)));

		// Step toward target in <= 8-block increments to avoid vanilla movement rejection
		sendSteppedMove(origPos, attackPos, player.onGround());

		// Send attack packet at close range
		this.connection.send(ServerboundInteractPacket.createAttackPacket(target, player.isShiftKeyDown()));

		// Step back to original position immediately
		sendSteppedMove(attackPos, origPos, player.onGround());

		player.resetAttackStrengthTicker();
		ci.cancel();
	}

	private void sendSteppedMove(Vec3 from, Vec3 to, boolean onGround) {
		double dist = from.distanceTo(to);
		int steps = Math.max(1, (int) Math.ceil(dist / 8.0));
		for (int i = 1; i <= steps; i++) {
			double t = (double) i / steps;
			double x = from.x + (to.x - from.x) * t;
			double y = from.y + (to.y - from.y) * t;
			double z = from.z + (to.z - from.z) * t;
			this.connection.send(new ServerboundMovePlayerPacket.Pos(x, y, z, onGround, false));
		}
	}
}
