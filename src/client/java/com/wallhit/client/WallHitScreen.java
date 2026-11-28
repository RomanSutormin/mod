package com.wallhit.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class WallHitScreen extends Screen {
	private static final int PANEL_WIDTH = 340;
	private static final int PANEL_HEIGHT = 278;
	private static final int CORNER_RADIUS = 16;

	private int panelX;
	private int panelY;

	private final List<ToggleCard> mainToggles = new ArrayList<>();
	private final List<EntityChip> entityChips = new ArrayList<>();

	public WallHitScreen() {
		super(Component.literal("Wall Hit"));
	}

	@Override
	protected void init() {
		super.init();
		mainToggles.clear();
		entityChips.clear();

		this.panelX = (this.width - PANEL_WIDTH) / 2;
		this.panelY = (this.height - PANEL_HEIGHT) / 2;

		WallHitConfig cfg = WallHitConfig.get();

		int cardX = panelX + 18;
		int cardW = PANEL_WIDTH - 36;
		int row1Y = panelY + 54;
		int row2Y = panelY + 102;

		addToggleCard(cardX, row1Y, cardW, 40,
				"Удар сквозь стены",
				"Бить сущностей сквозь блоки",
				() -> cfg.wallHitEnabled,
				() -> {
					cfg.wallHitEnabled = !cfg.wallHitEnabled;
					cfg.save();
				});

		addToggleCard(cardX, row2Y, cardW, 40,
				"Видеть сущностей сквозь стены",
				"Подсветка выбранных сущностей",
				() -> cfg.wallSeeEnabled,
				() -> {
					cfg.wallSeeEnabled = !cfg.wallSeeEnabled;
					cfg.save();
				});

		int chipGap = 10;
		int chipW = (cardW - chipGap) / 2;
		int chipH = 26;
		int gridStartY = panelY + 168;

		addEntityChip(cardX, gridStartY, chipW, chipH, "Игроки", () -> cfg.seePlayers, () -> {
			cfg.seePlayers = !cfg.seePlayers;
			cfg.save();
		});
		addEntityChip(cardX + chipW + chipGap, gridStartY, chipW, chipH, "Враждебные мобы", () -> cfg.seeHostile, () -> {
			cfg.seeHostile = !cfg.seeHostile;
			cfg.save();
		});

		addEntityChip(cardX, gridStartY + chipH + 8, chipW, chipH, "Мирные мобы", () -> cfg.seePassive, () -> {
			cfg.seePassive = !cfg.seePassive;
			cfg.save();
		});
		addEntityChip(cardX + chipW + chipGap, gridStartY + chipH + 8, chipW, chipH, "Жители", () -> cfg.seeVillagers, () -> {
			cfg.seeVillagers = !cfg.seeVillagers;
			cfg.save();
		});

		addEntityChip(cardX, gridStartY + (chipH + 8) * 2, chipW, chipH, "Предметы", () -> cfg.seeItems, () -> {
			cfg.seeItems = !cfg.seeItems;
			cfg.save();
		});
		addEntityChip(cardX + chipW + chipGap, gridStartY + (chipH + 8) * 2, chipW, chipH, "Остальные", () -> cfg.seeOther, () -> {
			cfg.seeOther = !cfg.seeOther;
			cfg.save();
		});
	}

	private void addToggleCard(int x, int y, int w, int h, String title, String subtitle, BooleanSupplier state, Runnable onToggle) {
		mainToggles.add(new ToggleCard(x, y, w, h, title, subtitle, state));
		addWidget(Button.builder(Component.empty(), b -> onToggle.run()).bounds(x, y, w, h).build());
	}

	private void addEntityChip(int x, int y, int w, int h, String label, BooleanSupplier state, Runnable onToggle) {
		entityChips.add(new EntityChip(x, y, w, h, label, state));
		addWidget(Button.builder(Component.empty(), b -> onToggle.run()).bounds(x, y, w, h).build());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// Soft dark vignette over blurred game world
		g.fill(0, 0, this.width, this.height, 0x55060A12);

		// Outer soft shadow behind glass panel
		fillRoundedRect(g, panelX - 4, panelY - 2, PANEL_WIDTH + 8, PANEL_HEIGHT + 8, CORNER_RADIUS + 4, 0x35000000);
		fillRoundedRect(g, panelX - 2, panelY - 1, PANEL_WIDTH + 4, PANEL_HEIGHT + 4, CORNER_RADIUS + 2, 0x28000000);

		// Main frosted glass panel
		fillRoundedRect(g, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, CORNER_RADIUS, 0x8C101828);
		// Subtle top glass sheen
		fillRoundedRect(g, panelX + 2, panelY + 2, PANEL_WIDTH - 4, 42, CORNER_RADIUS - 2, 0x16FFFFFF);
		// Crisp glass border
		drawRoundedBorder(g, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, CORNER_RADIUS, 0x45FFFFFF);

		// Header title & subtitle
		g.drawString(this.font, "WALL HIT", panelX + 20, panelY + 16, 0xFFFFFFFF, true);
		g.drawString(this.font, "Удар и видимость сквозь стены", panelX + 20, panelY + 30, 0xFFA8C0D8, false);

		// Status badge in top-right
		boolean anyActive = WallHitConfig.get().wallHitEnabled || WallHitConfig.get().wallSeeEnabled;
		String badgeText = anyActive ? "ACTIVE" : "OFF";
		int badgeW = this.font.width(badgeText) + 16;
		int badgeX = panelX + PANEL_WIDTH - 20 - badgeW;
		int badgeY = panelY + 17;
		fillRoundedRect(g, badgeX, badgeY, badgeW, 18, 9, anyActive ? 0x4422E5A8 : 0x33FFFFFF);
		drawRoundedBorder(g, badgeX, badgeY, badgeW, 18, 9, anyActive ? 0xAA34F5B8 : 0x44FFFFFF);
		g.drawString(this.font, badgeText, badgeX + 8, badgeY + 5, anyActive ? 0xFF6EFFCE : 0xFFB0BCC8, false);

		// Main toggle cards
		for (ToggleCard card : mainToggles) {
			boolean hovered = isInside(mouseX, mouseY, card.x, card.y, card.w, card.h);
			boolean on = card.state.getAsBoolean();

			int bgColor = on
					? (hovered ? 0x4422C8D8 : 0x321CA8C8)
					: (hovered ? 0x38FFFFFF : 0x22FFFFFF);
			int borderColor = on
					? (hovered ? 0xAA5CF0FF : 0x7740DCEB)
					: (hovered ? 0x66FFFFFF : 0x33FFFFFF);

			fillRoundedRect(g, card.x, card.y, card.w, card.h, 11, bgColor);
			drawRoundedBorder(g, card.x, card.y, card.w, card.h, 11, borderColor);

			g.drawString(this.font, card.title, card.x + 12, card.y + 9, 0xFFFFFFFF, false);
			g.drawString(this.font, card.subtitle, card.x + 12, card.y + 22, 0xFFA6BCD0, false);

			// Glass pill toggle switch
			int swW = 36;
			int swH = 18;
			int swX = card.x + card.w - swW - 12;
			int swY = card.y + (card.h - swH) / 2;
			fillRoundedRect(g, swX, swY, swW, swH, 9, on ? 0xCC22D3EE : 0x55222C3C);
			drawRoundedBorder(g, swX, swY, swW, swH, 9, on ? 0xEE7CEEFF : 0x55FFFFFF);

			int thumbSize = 14;
			int thumbX = on ? (swX + swW - thumbSize - 2) : (swX + 2);
			int thumbY = swY + 2;
			fillRoundedRect(g, thumbX, thumbY, thumbSize, thumbSize, 7, 0xFFFFFFFF);
		}

		// Section divider & label for entity selection
		g.fill(panelX + 20, panelY + 151, panelX + PANEL_WIDTH - 20, panelY + 152, 0x26FFFFFF);
		g.drawString(this.font, "Сущности для подсветки сквозь стены:", panelX + 20, panelY + 156, 0xFFC5D8EC, false);

		// Entity selection chips
		boolean seeEnabled = WallHitConfig.get().wallSeeEnabled;
		for (EntityChip chip : entityChips) {
			boolean hovered = isInside(mouseX, mouseY, chip.x, chip.y, chip.w, chip.h);
			boolean selected = chip.state.getAsBoolean();

			int bgColor;
			int borderColor;
			int textColor;

			if (selected) {
				bgColor = seeEnabled
						? (hovered ? 0x5538BDF8 : 0x4028A8E8)
						: (hovered ? 0x3888A8C0 : 0x286888A0);
				borderColor = seeEnabled
						? (hovered ? 0xCC7DD3FC : 0x9938BDF8)
						: 0x5599B8CC;
				textColor = seeEnabled ? 0xFFFFFFFF : 0xFFD0DCE8;
			} else {
				bgColor = hovered ? 0x30FFFFFF : 0x1AFFFFFF;
				borderColor = hovered ? 0x55FFFFFF : 0x2AFFFFFF;
				textColor = 0xFFA0B4C8;
			}

			fillRoundedRect(g, chip.x, chip.y, chip.w, chip.h, 9, bgColor);
			drawRoundedBorder(g, chip.x, chip.y, chip.w, chip.h, 9, borderColor);

			// Indicator dot
			int dotX = chip.x + 10;
			int dotY = chip.y + (chip.h - 6) / 2;
			int dotColor = selected ? (seeEnabled ? 0xFF38F8D8 : 0xFF90B0C8) : 0x55FFFFFF;
			fillRoundedRect(g, dotX, dotY, 6, 6, 3, dotColor);

			g.drawString(this.font, chip.label, chip.x + 22, chip.y + (chip.h - 8) / 2, textColor, false);
		}

		// Footer hint
		String hint = "Right Shift — меню  •  ESC — закрыть";
		int hintW = this.font.width(hint);
		g.drawString(this.font, hint, panelX + (PANEL_WIDTH - hintW) / 2, panelY + PANEL_HEIGHT - 14, 0x88C0D4E8, false);

		super.render(g, mouseX, mouseY, partialTick);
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
		// Center body
		g.fill(x, y + r, x + w, y + h - r, color);
		// Top & bottom rounded strips
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int dx = (int) Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			g.fill(x + dx, y + i, x + w - dx, y + i + 1, color);
			g.fill(x + dx, y + h - 1 - i, x + w - dx, y + h - i, color);
		}
	}

	private static void drawRoundedBorder(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
		int r = Math.min(radius, Math.min(w / 2, h / 2));
		// Straight edges
		g.fill(x + r, y, x + w - r, y + 1, color);
		g.fill(x + r, y + h - 1, x + w - r, y + h, color);
		g.fill(x, y + r, x + 1, y + h - r, color);
		g.fill(x + w - 1, y + r, x + w, y + h - r, color);
		// Corner pixels
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int dx = (int) Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			// Top-left & top-right
			g.fill(x + dx, y + i, x + dx + 1, y + i + 1, color);
			g.fill(x + w - dx - 1, y + i, x + w - dx, y + i + 1, color);
			// Bottom-left & bottom-right
			g.fill(x + dx, y + h - 1 - i, x + dx + 1, y + h - i, color);
			g.fill(x + w - dx - 1, y + h - 1 - i, x + w - dx, y + h - i, color);
		}
	}

	private record ToggleCard(int x, int y, int w, int h, String title, String subtitle, BooleanSupplier state) {
	}

	private record EntityChip(int x, int y, int w, int h, String label, BooleanSupplier state) {
	}
}
