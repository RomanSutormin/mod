package com.wallhit.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class WallHitScreen extends Screen {
	private static final int WIN_W = 360;
	private static final int WIN_H = 236;
	private static final int TITLE_BAR_H = 34;
	private static final int RADIUS = 16;

	private enum SettingsTab {
		NONE,
		WALL_HIT,
		WALL_SEE
	}

	private int winX;
	private int winY;
	private SettingsTab activeSettings = SettingsTab.NONE;

	private final List<FeatureCard> featureCards = new ArrayList<>();
	private final List<OptionItem> currentOptions = new ArrayList<>();

	public WallHitScreen() {
		super(Component.literal("Wall Hit"));
	}

	@Override
	protected void init() {
		super.init();
		this.winX = (this.width - WIN_W) / 2;
		this.winY = (this.height - WIN_H) / 2;
		rebuildItems();
	}

	private void rebuildItems() {
		featureCards.clear();
		currentOptions.clear();

		WallHitConfig cfg = WallHitConfig.get();

		int contentX = winX + 18;
		int contentW = WIN_W - 36;
		int contentY = winY + TITLE_BAR_H + 16;

		if (activeSettings == SettingsTab.NONE) {
			featureCards.add(new FeatureCard(
					contentX, contentY, contentW, 56,
					"Удар сквозь стены",
					"ЛКМ — вкл/выкл  •  ПКМ — настройки",
					() -> cfg.wallHitEnabled,
					() -> {
						cfg.wallHitEnabled = !cfg.wallHitEnabled;
						cfg.save();
					},
					SettingsTab.WALL_HIT
			));

			featureCards.add(new FeatureCard(
					contentX, contentY + 68, contentW, 56,
					"Видеть сущностей сквозь стены",
					"ЛКМ — вкл/выкл  •  ПКМ — выбрать сущностей",
					() -> cfg.wallSeeEnabled,
					() -> {
						cfg.wallSeeEnabled = !cfg.wallSeeEnabled;
						cfg.save();
					},
					SettingsTab.WALL_SEE
			));
		} else if (activeSettings == SettingsTab.WALL_HIT) {
			int optY = contentY + 26;
			currentOptions.add(new OptionItem(
					contentX, optY, contentW, 38,
					"Ломать блоки на Shift",
					"При приседании удар сквозь стены отключён",
					() -> cfg.sneakToMine,
					() -> {
						cfg.sneakToMine = !cfg.sneakToMine;
						cfg.save();
					}
			));
			currentOptions.add(new OptionItem(
					contentX, optY + 46, contentW, 38,
					"Бить только выбранных сущностей",
					"Использовать фильтр из «Видеть сквозь стены»",
					() -> cfg.hitOnlySelected,
					() -> {
						cfg.hitOnlySelected = !cfg.hitOnlySelected;
						cfg.save();
					}
			));
		} else if (activeSettings == SettingsTab.WALL_SEE) {
			int optY = contentY + 26;
			int gap = 10;
			int chipW = (contentW - gap) / 2;
			int chipH = 30;

			currentOptions.add(new OptionItem(contentX, optY, chipW, chipH, "Игроки", null,
					() -> cfg.seePlayers, () -> { cfg.seePlayers = !cfg.seePlayers; cfg.save(); }));
			currentOptions.add(new OptionItem(contentX + chipW + gap, optY, chipW, chipH, "Враждебные мобы", null,
					() -> cfg.seeHostile, () -> { cfg.seeHostile = !cfg.seeHostile; cfg.save(); }));

			currentOptions.add(new OptionItem(contentX, optY + chipH + 8, chipW, chipH, "Мирные мобы", null,
					() -> cfg.seePassive, () -> { cfg.seePassive = !cfg.seePassive; cfg.save(); }));
			currentOptions.add(new OptionItem(contentX + chipW + gap, optY + chipH + 8, chipW, chipH, "Жители", null,
					() -> cfg.seeVillagers, () -> { cfg.seeVillagers = !cfg.seeVillagers; cfg.save(); }));

			currentOptions.add(new OptionItem(contentX, optY + (chipH + 8) * 2, chipW, chipH, "Предметы", null,
					() -> cfg.seeItems, () -> { cfg.seeItems = !cfg.seeItems; cfg.save(); }));
			currentOptions.add(new OptionItem(contentX + chipW + gap, optY + (chipH + 8) * 2, chipW, chipH, "Остальные", null,
					() -> cfg.seeOther, () -> { cfg.seeOther = !cfg.seeOther; cfg.save(); }));
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int mx = (int) event.x();
		int my = (int) event.y();
		int button = event.button();

		int closeX = winX + WIN_W - 26;
		int closeY = winY + 11;
		if (button == 0 && isInside(mx, my, closeX, closeY, 12, 12)) {
			this.onClose();
			return true;
		}

		if (activeSettings != SettingsTab.NONE) {
			int backX = winX + 18;
			int backY = winY + TITLE_BAR_H + 12;
			if (button == 0 && isInside(mx, my, backX, backY, 68, 20)) {
				activeSettings = SettingsTab.NONE;
				rebuildItems();
				return true;
			}
			if (button == 1 && isInside(mx, my, winX, winY, WIN_W, WIN_H)) {
				activeSettings = SettingsTab.NONE;
				rebuildItems();
				return true;
			}
			if (button == 0) {
				for (OptionItem opt : currentOptions) {
					if (isInside(mx, my, opt.x, opt.y, opt.w, opt.h)) {
						opt.onToggle.run();
						return true;
					}
				}
			}
			return super.mouseClicked(event, doubleClick);
		}

		for (FeatureCard card : featureCards) {
			if (isInside(mx, my, card.x, card.y, card.w, card.h)) {
				if (button == 0) {
					card.onToggle.run();
					return true;
				} else if (button == 1) {
					activeSettings = card.settingsTab;
					rebuildItems();
					return true;
				}
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		float scale = this.minecraft != null ? Math.max(1.0f, (float) this.minecraft.getWindow().getGuiScale()) : 1.0f;

		// Soft dark backdrop
		g.fill(0, 0, this.width, this.height, 0x55080A0E);

		// Multi-layer smooth soft shadow at native screen resolution
		fillSmoothRoundedRect(g, scale, winX - 7, winY - 3, WIN_W + 14, WIN_H + 14, RADIUS + 6, 0x16000000);
		fillSmoothRoundedRect(g, scale, winX - 4, winY - 2, WIN_W + 8, WIN_H + 8, RADIUS + 3, 0x20000000);
		fillSmoothRoundedRect(g, scale, winX - 2, winY - 1, WIN_W + 4, WIN_H + 4, RADIUS + 1, 0x2A000000);

		// Main smoked liquid-glass window body (native-pixel anti-aliased)
		fillSmoothRoundedRect(g, scale, winX, winY, WIN_W, WIN_H, RADIUS, 0x7A161A20);

		// Smooth cool silver-ice glow in bottom-right
		fillSmoothRoundedRect(g, scale, winX + WIN_W / 2 - 10, winY + WIN_H / 2 - 10, WIN_W / 2 + 6, WIN_H / 2 + 6, RADIUS - 2, 0x18C8DCE8);
		fillSmoothRoundedRect(g, scale, winX + WIN_W - 110, winY + WIN_H - 90, 106, 86, RADIUS - 2, 0x16D8ECF8);

		// Top glass titlebar tint & hairline divider
		fillSmoothRoundedRect(g, scale, winX + 1, winY + 1, WIN_W - 2, TITLE_BAR_H, RADIUS - 1, 0x18FFFFFF);
		g.fill(winX + 1, winY + TITLE_BAR_H, winX + WIN_W - 1, winY + TITLE_BAR_H + 1, 0x38FFFFFF);

		// Crisp anti-aliased outer & inner glass specular rims
		drawSmoothRoundedBorder(g, scale, winX, winY, WIN_W, WIN_H, RADIUS, 1.0f, 0x66FFFFFF);
		drawSmoothRoundedBorder(g, scale, winX + 1, winY + 1, WIN_W - 2, WIN_H - 2, RADIUS - 1, 1.0f, 0x20FFFFFF);

		// Titlebar text
		String title = switch (activeSettings) {
			case NONE -> "WALL HIT";
			case WALL_HIT -> "WALL HIT  /  Удар сквозь стены";
			case WALL_SEE -> "WALL HIT  /  Видеть сквозь стены";
		};
		g.drawString(this.font, title, winX + 18, winY + 13, 0xFFE8F0F8, false);

		// Three ultra-smooth circular frosted glass window dots
		int dotY = winY + 11;
		for (int i = 0; i < 3; i++) {
			int dotX = winX + WIN_W - 58 + i * 16;
			boolean isClose = (i == 2);
			boolean hovered = isClose && isInside(mouseX, mouseY, dotX, dotY, 12, 12);
			fillSmoothRoundedRect(g, scale, dotX, dotY, 12, 12, 6, hovered ? 0x55FFFFFF : 0x26FFFFFF);
			drawSmoothRoundedBorder(g, scale, dotX, dotY, 12, 12, 6, 1.0f, hovered ? 0xB8FFFFFF : 0x4EFFFFFF);
		}

		// Decorative signal bars in bottom-left
		int barBaseX = winX + 18;
		int barBaseY = winY + WIN_H - 12;
		for (int i = 0; i < 4; i++) {
			int bh = 4 + i * 2;
			fillSmoothRoundedRect(g, scale, barBaseX + i * 5, barBaseY - bh, 3, bh, 1.5f, 0x55DCEAF6);
		}

		if (activeSettings == SettingsTab.NONE) {
			renderMainView(g, scale, mouseX, mouseY);
		} else {
			renderSettingsView(g, scale, mouseX, mouseY);
		}

		// Footer hint
		String hint = activeSettings == SettingsTab.NONE
				? "ПКМ по функции — настройки  •  Right Shift — закрыть"
				: "ПКМ или «Назад» — вернуться  •  ESC — закрыть";
		int hintW = this.font.width(hint);
		g.drawString(this.font, hint, winX + WIN_W - 18 - hintW, winY + WIN_H - 17, 0x88CFE0F0, false);

		super.render(g, mouseX, mouseY, partialTick);
	}

	private void renderMainView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		for (FeatureCard card : featureCards) {
			boolean hovered = isInside(mouseX, mouseY, card.x, card.y, card.w, card.h);
			boolean on = card.state.getAsBoolean();

			int bg = on
					? (hovered ? 0x36D8ECFA : 0x28C4DCEB)
					: (hovered ? 0x26FFFFFF : 0x16FFFFFF);
			int border = on
					? (hovered ? 0xA0FFFFFF : 0x72E0F2FF)
					: (hovered ? 0x64FFFFFF : 0x38FFFFFF);

			fillSmoothRoundedRect(g, scale, card.x, card.y, card.w, card.h, 13, bg);
			fillSmoothRoundedRect(g, scale, card.x + 2, card.y + 1, card.w - 4, 14, 10, 0x10FFFFFF);
			drawSmoothRoundedBorder(g, scale, card.x, card.y, card.w, card.h, 13, 1.0f, border);

			g.drawString(this.font, card.title, card.x + 14, card.y + 14, 0xFFF4F8FC, false);
			g.drawString(this.font, card.subtitle, card.x + 14, card.y + 30, 0xFFA2B2C2, false);

			drawGlassToggle(g, scale, card.x + card.w - 56, card.y + (card.h - 22) / 2, 42, 22, on, hovered);
		}
	}

	private void renderSettingsView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		int backX = winX + 18;
		int backY = winY + TITLE_BAR_H + 12;
		boolean backHover = isInside(mouseX, mouseY, backX, backY, 68, 20);
		fillSmoothRoundedRect(g, scale, backX, backY, 68, 20, 10, backHover ? 0x38FFFFFF : 0x20FFFFFF);
		drawSmoothRoundedBorder(g, scale, backX, backY, 68, 20, 10, 1.0f, backHover ? 0x90FFFFFF : 0x4AFFFFFF);
		g.drawString(this.font, "← Назад", backX + 11, backY + 6, 0xFFEAF2FA, false);

		String secLabel = activeSettings == SettingsTab.WALL_SEE
				? "Выберите сущностей для подсветки:"
				: "Параметры удара сквозь стены:";
		g.drawString(this.font, secLabel, backX + 78, backY + 6, 0xFFB8C8D8, false);

		for (OptionItem opt : currentOptions) {
			boolean hovered = isInside(mouseX, mouseY, opt.x, opt.y, opt.w, opt.h);
			boolean on = opt.state.getAsBoolean();

			int bg = on
					? (hovered ? 0x3CD8ECFA : 0x2EC4DCEB)
					: (hovered ? 0x26FFFFFF : 0x15FFFFFF);
			int border = on
					? (hovered ? 0xA4FFFFFF : 0x74E0F2FF)
					: (hovered ? 0x5CFFFFFF : 0x36FFFFFF);

			fillSmoothRoundedRect(g, scale, opt.x, opt.y, opt.w, opt.h, 11, bg);
			drawSmoothRoundedBorder(g, scale, opt.x, opt.y, opt.w, opt.h, 11, 1.0f, border);

			if (opt.subtitle != null) {
				g.drawString(this.font, opt.title, opt.x + 12, opt.y + 8, 0xFFF4F8FC, false);
				g.drawString(this.font, opt.subtitle, opt.x + 12, opt.y + 21, 0xFF9EB0C0, false);
				drawGlassToggle(g, scale, opt.x + opt.w - 46, opt.y + (opt.h - 18) / 2, 34, 18, on, hovered);
			} else {
				int dotX = opt.x + 10;
				int dotY = opt.y + (opt.h - 8) / 2;
				fillSmoothRoundedRect(g, scale, dotX, dotY, 8, 8, 4, on ? 0xDDE8F6FF : 0x33FFFFFF);
				drawSmoothRoundedBorder(g, scale, dotX, dotY, 8, 8, 4, 1.0f, on ? 0xFFFFFFFF : 0x55FFFFFF);
				g.drawString(this.font, opt.title, opt.x + 24, opt.y + (opt.h - 8) / 2, on ? 0xFFFFFFFF : 0xFFAAB8C8, false);
			}
		}
	}

	private static void drawGlassToggle(GuiGraphics g, float scale, int x, int y, int w, int h, boolean on, boolean hovered) {
		float r = h / 2.0f;
		int trackBg = on ? 0x48D0E8F8 : 0x2610141A;
		int trackBorder = on ? 0x8CE8F6FF : (hovered ? 0x6CFFFFFF : 0x48FFFFFF);

		fillSmoothRoundedRect(g, scale, x, y, w, h, r, trackBg);
		drawSmoothRoundedBorder(g, scale, x, y, w, h, r, 1.0f, trackBorder);

		int orb = h - 4;
		int orbX = on ? (x + w - orb - 2) : (x + 2);
		int orbY = y + 2;
		fillSmoothRoundedRect(g, scale, orbX, orbY, orb, orb, orb / 2.0f, on ? 0xCCEDF7FF : 0x66C8D4E0);
		drawSmoothRoundedBorder(g, scale, orbX, orbY, orb, orb, orb / 2.0f, 1.0f, on ? 0xFFFFFFFF : 0x8CFFFFFF);
	}

	private static boolean isInside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	/**
	 * Renders a razor-sharp, anti-aliased rounded rectangle at native physical screen pixels
	 * using exact Signed Distance Field (SDF) coverage on all four corners.
	 */
	private static void fillSmoothRoundedRect(GuiGraphics g, float scale, int x, int y, int w, int h, float radius, int color) {
		int baseAlpha = (color >>> 24) & 0xFF;
		if (baseAlpha == 0) {
			return;
		}
		int rgb = color & 0x00FFFFFF;

		int px = Math.round(x * scale);
		int py = Math.round(y * scale);
		int pw = Math.round(w * scale);
		int ph = Math.round(h * scale);
		float pr = Math.min(radius * scale, Math.min(pw / 2.0f, ph / 2.0f));
		int rCeil = (int) Math.ceil(pr);

		g.pose().pushMatrix();
		g.pose().scale(1.0f / scale, 1.0f / scale);

		// Center horizontal body (full width)
		if (ph > rCeil * 2) {
			g.fill(px, py + rCeil, px + pw, py + ph - rCeil, color);
		}
		// Top & bottom center strips between corners
		if (pw > rCeil * 2) {
			g.fill(px + rCeil, py, px + pw - rCeil, py + rCeil, color);
			g.fill(px + rCeil, py + ph - rCeil, px + pw - rCeil, py + ph, color);
		}

		// Anti-aliased 4 corners (1x1 native physical pixels with SDF alpha)
		for (int iy = 0; iy < rCeil; iy++) {
			double dy = pr - (iy + 0.5);
			for (int ix = 0; ix < rCeil; ix++) {
				double dx = pr - (ix + 0.5);
				double dist = Math.hypot(dx, dy);
				double cov = clamp01(pr - dist + 0.5);
				if (cov <= 0.0) {
					continue;
				}
				int a = (int) Math.round(baseAlpha * cov);
				if (a <= 0) {
					continue;
				}
				int c = (a << 24) | rgb;
				// Top-left
				g.fill(px + ix, py + iy, px + ix + 1, py + iy + 1, c);
				// Top-right
				g.fill(px + pw - 1 - ix, py + iy, px + pw - ix, py + iy + 1, c);
				// Bottom-left
				g.fill(px + ix, py + ph - 1 - iy, px + ix + 1, py + ph - iy, c);
				// Bottom-right
				g.fill(px + pw - 1 - ix, py + ph - 1 - iy, px + pw - ix, py + ph - iy, c);
			}
		}

		g.pose().popMatrix();
	}

	/**
	 * Renders a silky-smooth anti-aliased rounded border at native physical screen pixels.
	 */
	private static void drawSmoothRoundedBorder(GuiGraphics g, float scale, int x, int y, int w, int h, float radius, float thicknessPx, int color) {
		int baseAlpha = (color >>> 24) & 0xFF;
		if (baseAlpha == 0) {
			return;
		}
		int rgb = color & 0x00FFFFFF;

		int px = Math.round(x * scale);
		int py = Math.round(y * scale);
		int pw = Math.round(w * scale);
		int ph = Math.round(h * scale);
		float pr = Math.min(radius * scale, Math.min(pw / 2.0f, ph / 2.0f));
		int rCeil = (int) Math.ceil(pr);
		int t = Math.max(1, Math.round(thicknessPx * Math.max(1.0f, scale * 0.5f)));

		g.pose().pushMatrix();
		g.pose().scale(1.0f / scale, 1.0f / scale);

		// Straight edges
		if (pw > rCeil * 2) {
			g.fill(px + rCeil, py, px + pw - rCeil, py + t, color);
			g.fill(px + rCeil, py + ph - t, px + pw - rCeil, py + ph, color);
		}
		if (ph > rCeil * 2) {
			g.fill(px, py + rCeil, px + t, py + ph - rCeil, color);
			g.fill(px + pw - t, py + rCeil, px + pw, py + ph - rCeil, color);
		}

		// Anti-aliased corner arcs
		double ringCenter = pr - t * 0.5;
		double halfThick = t * 0.5;
		for (int iy = 0; iy < rCeil; iy++) {
			double dy = pr - (iy + 0.5);
			for (int ix = 0; ix < rCeil; ix++) {
				double dx = pr - (ix + 0.5);
				double dist = Math.hypot(dx, dy);
				double edgeDist = Math.abs(dist - ringCenter) - halfThick;
				double cov = clamp01(0.5 - edgeDist);
				if (cov <= 0.0) {
					continue;
				}
				int a = (int) Math.round(baseAlpha * cov);
				if (a <= 0) {
					continue;
				}
				int c = (a << 24) | rgb;
				g.fill(px + ix, py + iy, px + ix + 1, py + iy + 1, c);
				g.fill(px + pw - 1 - ix, py + iy, px + pw - ix, py + iy + 1, c);
				g.fill(px + ix, py + ph - 1 - iy, px + ix + 1, py + ph - iy, c);
				g.fill(px + pw - 1 - ix, py + ph - 1 - iy, px + pw - ix, py + ph - iy, c);
			}
		}

		g.pose().popMatrix();
	}

	private static double clamp01(double v) {
		return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
	}

	private record FeatureCard(
			int x, int y, int w, int h,
			String title, String subtitle,
			BooleanSupplier state, Runnable onToggle,
			SettingsTab settingsTab
	) {
	}

	private record OptionItem(
			int x, int y, int w, int h,
			String title, String subtitle,
			BooleanSupplier state, Runnable onToggle
	) {
	}
}
