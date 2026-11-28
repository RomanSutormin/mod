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

		// Top-right close circle button
		int closeX = winX + WIN_W - 26;
		int closeY = winY + 11;
		if (button == 0 && isInside(mx, my, closeX, closeY, 12, 12)) {
			this.onClose();
			return true;
		}

		// Back pill button in settings view
		if (activeSettings != SettingsTab.NONE) {
			int backX = winX + 18;
			int backY = winY + TITLE_BAR_H + 12;
			if (button == 0 && isInside(mx, my, backX, backY, 68, 20)) {
				activeSettings = SettingsTab.NONE;
				rebuildItems();
				return true;
			}
			// Right-click anywhere in settings returns to main menu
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

		// Main view: LMB toggles feature, RMB opens its settings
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
		// Soft dark backdrop
		g.fill(0, 0, this.width, this.height, 0x55080A0E);

		// Soft ambient glass shadows
		fillRoundedRect(g, winX - 6, winY - 3, WIN_W + 12, WIN_H + 12, RADIUS + 5, 0x26000000);
		fillRoundedRect(g, winX - 3, winY - 1, WIN_W + 6, WIN_H + 6, RADIUS + 2, 0x30000000);

		// Main smoked liquid-glass window body
		fillRoundedRect(g, winX, winY, WIN_W, WIN_H, RADIUS, 0x7A161A20);

		// Subtle cool silver-ice diagonal ambient glow in bottom-right (like reference image)
		fillRoundedRect(g, winX + WIN_W / 2 - 10, winY + WIN_H / 2 - 10, WIN_W / 2 + 6, WIN_H / 2 + 6, RADIUS - 2, 0x1CC8DCE8);
		fillRoundedRect(g, winX + WIN_W - 110, winY + WIN_H - 90, 106, 86, RADIUS - 2, 0x1AD8ECF8);

		// Top glass titlebar tint & divider
		fillRoundedRect(g, winX + 1, winY + 1, WIN_W - 2, TITLE_BAR_H, RADIUS - 1, 0x18FFFFFF);
		g.fill(winX + 1, winY + TITLE_BAR_H, winX + WIN_W - 1, winY + TITLE_BAR_H + 1, 0x38FFFFFF);

		// Outer & inner glass specular rim
		drawRoundedBorder(g, winX, winY, WIN_W, WIN_H, RADIUS, 0x5EFFFFFF);
		drawRoundedBorder(g, winX + 1, winY + 1, WIN_W - 2, WIN_H - 2, RADIUS - 1, 0x1EFFFFFF);

		// Titlebar text
		String title = switch (activeSettings) {
			case NONE -> "WALL HIT";
			case WALL_HIT -> "WALL HIT  /  Удар сквозь стены";
			case WALL_SEE -> "WALL HIT  /  Видеть сквозь стены";
		};
		g.drawString(this.font, title, winX + 18, winY + 13, 0xFFE8F0F8, false);

		// Three macOS-style frosted glass window dots (top-right, like reference image)
		int dotY = winY + 11;
		for (int i = 0; i < 3; i++) {
			int dotX = winX + WIN_W - 58 + i * 16;
			boolean isClose = (i == 2);
			boolean hovered = isClose && isInside(mouseX, mouseY, dotX, dotY, 12, 12);
			fillRoundedRect(g, dotX, dotY, 12, 12, 6, hovered ? 0x55FFFFFF : 0x26FFFFFF);
			drawRoundedBorder(g, dotX, dotY, 12, 12, 6, hovered ? 0xAAFFFFFF : 0x48FFFFFF);
		}

		// Decorative signal bars in bottom-left (like reference image)
		int barBaseX = winX + 18;
		int barBaseY = winY + WIN_H - 12;
		for (int i = 0; i < 4; i++) {
			int bh = 4 + i * 2;
			fillRoundedRect(g, barBaseX + i * 5, barBaseY - bh, 3, bh, 1, 0x55DCEAF6);
		}

		if (activeSettings == SettingsTab.NONE) {
			renderMainView(g, mouseX, mouseY);
		} else {
			renderSettingsView(g, mouseX, mouseY);
		}

		// Footer hint
		String hint = activeSettings == SettingsTab.NONE
				? "ПКМ по функции — настройки  •  Right Shift — закрыть"
				: "ПКМ или «Назад» — вернуться  •  ESC — закрыть";
		int hintW = this.font.width(hint);
		g.drawString(this.font, hint, winX + WIN_W - 18 - hintW, winY + WIN_H - 17, 0x88CFE0F0, false);

		super.render(g, mouseX, mouseY, partialTick);
	}

	private void renderMainView(GuiGraphics g, int mouseX, int mouseY) {
		for (FeatureCard card : featureCards) {
			boolean hovered = isInside(mouseX, mouseY, card.x, card.y, card.w, card.h);
			boolean on = card.state.getAsBoolean();

			int bg = on
					? (hovered ? 0x36D8ECFA : 0x28C4DCEB)
					: (hovered ? 0x26FFFFFF : 0x16FFFFFF);
			int border = on
					? (hovered ? 0x99FFFFFF : 0x6EE0F2FF)
					: (hovered ? 0x60FFFFFF : 0x36FFFFFF);

			fillRoundedRect(g, card.x, card.y, card.w, card.h, 13, bg);
			// Top subtle specular highlight
			fillRoundedRect(g, card.x + 2, card.y + 1, card.w - 4, 14, 10, 0x10FFFFFF);
			drawRoundedBorder(g, card.x, card.y, card.w, card.h, 13, border);

			g.drawString(this.font, card.title, card.x + 14, card.y + 14, 0xFFF4F8FC, false);
			g.drawString(this.font, card.subtitle, card.x + 14, card.y + 30, 0xFFA2B2C2, false);

			// Liquid-glass pill toggle switch (matching bottom-left of reference image)
			drawGlassToggle(g, card.x + card.w - 56, card.y + (card.h - 22) / 2, 42, 22, on, hovered);
		}
	}

	private void renderSettingsView(GuiGraphics g, int mouseX, int mouseY) {
		// Glass "← Назад" pill button
		int backX = winX + 18;
		int backY = winY + TITLE_BAR_H + 12;
		boolean backHover = isInside(mouseX, mouseY, backX, backY, 68, 20);
		fillRoundedRect(g, backX, backY, 68, 20, 10, backHover ? 0x38FFFFFF : 0x20FFFFFF);
		drawRoundedBorder(g, backX, backY, 68, 20, 10, backHover ? 0x88FFFFFF : 0x45FFFFFF);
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
					? (hovered ? 0x9EFFFFFF : 0x70E0F2FF)
					: (hovered ? 0x58FFFFFF : 0x32FFFFFF);

			fillRoundedRect(g, opt.x, opt.y, opt.w, opt.h, 11, bg);
			drawRoundedBorder(g, opt.x, opt.y, opt.w, opt.h, 11, border);

			if (opt.subtitle != null) {
				g.drawString(this.font, opt.title, opt.x + 12, opt.y + 8, 0xFFF4F8FC, false);
				g.drawString(this.font, opt.subtitle, opt.x + 12, opt.y + 21, 0xFF9EB0C0, false);
				drawGlassToggle(g, opt.x + opt.w - 46, opt.y + (opt.h - 18) / 2, 34, 18, on, hovered);
			} else {
				// Chip style for entity selector
				int dotX = opt.x + 10;
				int dotY = opt.y + (opt.h - 8) / 2;
				fillRoundedRect(g, dotX, dotY, 8, 8, 4, on ? 0xDDE8F6FF : 0x33FFFFFF);
				drawRoundedBorder(g, dotX, dotY, 8, 8, 4, on ? 0xFFFFFFFF : 0x55FFFFFF);
				g.drawString(this.font, opt.title, opt.x + 24, opt.y + (opt.h - 8) / 2, on ? 0xFFFFFFFF : 0xFFAAB8C8, false);
			}
		}
	}

	private static void drawGlassToggle(GuiGraphics g, int x, int y, int w, int h, boolean on, boolean hovered) {
		int r = h / 2;
		int trackBg = on ? 0x48D0E8F8 : 0x2610141A;
		int trackBorder = on ? 0x88E8F6FF : (hovered ? 0x66FFFFFF : 0x44FFFFFF);

		fillRoundedRect(g, x, y, w, h, r, trackBg);
		drawRoundedBorder(g, x, y, w, h, r, trackBorder);

		int orb = h - 4;
		int orbX = on ? (x + w - orb - 2) : (x + 2);
		int orbY = y + 2;
		fillRoundedRect(g, orbX, orbY, orb, orb, orb / 2, on ? 0xCCEDF7FF : 0x66C8D4E0);
		drawRoundedBorder(g, orbX, orbY, orb, orb, orb / 2, on ? 0xFFFFFFFF : 0x88FFFFFF);
	}

	private static boolean isInside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	private static void fillRoundedRect(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
		int r = Math.min(radius, Math.min(w / 2, h / 2));
		if (r <= 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		g.fill(x, y + r, x + w, y + h - r, color);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int dx = (int) Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			g.fill(x + dx, y + i, x + w - dx, y + i + 1, color);
			g.fill(x + dx, y + h - 1 - i, x + w - dx, y + h - i, color);
		}
	}

	private static void drawRoundedBorder(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
		int r = Math.min(radius, Math.min(w / 2, h / 2));
		g.fill(x + r, y, x + w - r, y + 1, color);
		g.fill(x + r, y + h - 1, x + w - r, y + h, color);
		g.fill(x, y + r, x + 1, y + h - r, color);
		g.fill(x + w - 1, y + r, x + w, y + h - r, color);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int dx = (int) Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			g.fill(x + dx, y + i, x + dx + 1, y + i + 1, color);
			g.fill(x + w - dx - 1, y + i, x + w - dx, y + i + 1, color);
			g.fill(x + dx, y + h - 1 - i, x + dx + 1, y + h - i, color);
			g.fill(x + w - dx - 1, y + h - 1 - i, x + w - dx, y + h - i, color);
		}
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
