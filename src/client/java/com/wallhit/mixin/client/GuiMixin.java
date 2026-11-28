package com.wallhit.mixin.client;

import com.wallhit.client.WallHitConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {

	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "render", at = @At("TAIL"))
	private void wallhit$renderHudInfo(GuiGraphics g, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (!WallHitConfig.get().hudInfoEnabled || this.minecraft.options.hideGui) {
			return;
		}
		LocalPlayer player = this.minecraft.player;
		if (player == null) {
			return;
		}

		int fps = this.minecraft.getFps();
		int x = player.getBlockX();
		int y = player.getBlockY();
		int z = player.getBlockZ();
		String text = "FPS: " + fps + "  •  XYZ: " + x + ", " + y + ", " + z;

		int padX = 8;
		int padY = 5;
		int w = this.minecraft.font.width(text) + padX * 2;
		int h = 8 + padY * 2;

		g.fill(8, 8, 8 + w, 8 + h, 0x7A161A20);
		g.fill(8, 8, 8 + w, 9, 0x55FFFFFF);
		g.fill(8, 8 + h - 1, 8 + w, 8 + h, 0x55FFFFFF);
		g.fill(8, 8, 9, 8 + h, 0x55FFFFFF);
		g.fill(8 + w - 1, 8, 8 + w, 8 + h, 0x55FFFFFF);
		g.drawString(this.minecraft.font, text, 8 + padX, 8 + padY, 0xFFEAF2FA, false);
	}
}
