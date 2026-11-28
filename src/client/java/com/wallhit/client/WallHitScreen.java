package com.wallhit.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

public class WallHitScreen extends Screen {
	private static final int WIN_W = 420;
	private static final int WIN_H = 266;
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
	private String searchQuery = "";
	private EditBox searchBox;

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

		int searchX = winX + 26;
		int searchY = winY + TITLE_BAR_H + 17;
		int searchW = WIN_W - 52;

		this.searchBox = new EditBox(this.font, searchX, searchY, searchW, 14, Component.literal("Поиск"));
		this.searchBox.setBordered(false);
		this.searchBox.setMaxLength(40);
		this.searchBox.setTextColor(0xFFF0F6FC);
		this.searchBox.setValue(this.searchQuery);
		this.searchBox.setResponder(text -> {
			this.searchQuery = text;
			rebuildItems();
		});
		addRenderableWidget(this.searchBox);

		rebuildItems();
	}

	private boolean matchesSearch(String... texts) {
		if (searchQuery == null || searchQuery.isBlank()) {
			return true;
		}
		String q = searchQuery.trim().toLowerCase(Locale.ROOT);
		for (String t : texts) {
			if (t != null && t.toLowerCase(Locale.ROOT).contains(q)) {
				return true;
			}
		}
		return false;
	}

	private void rebuildItems() {
		featureCards.clear();
		currentOptions.clear();

		WallHitConfig cfg = WallHitConfig.get();

		int contentX = winX + 18;
		int contentW = WIN_W - 36;
		int contentY = winY + TITLE_BAR_H + 44;

		if (activeSettings == SettingsTab.NONE) {
			int savedCount = cfg.savedInventory != null ? cfg.savedInventory.size() : 0;
			String kitSub = savedCount > 0 ? ("Сохранено: " + savedCount + "  •  ЛКМ") : "Нажми + сохранить";

			List<FeatureDef> defs = List.of(
					new FeatureDef("Удар сквозь стены", "ПКМ — настройки",
							"wall hit бить сквозь блоки",
							() -> cfg.wallHitEnabled, () -> { cfg.wallHitEnabled = !cfg.wallHitEnabled; cfg.save(); },
							null, SettingsTab.WALL_HIT),
					new FeatureDef("Видеть сквозь стены", "ПКМ — сущности",
							"wall see esp подсветка мобы игроки",
							() -> cfg.wallSeeEnabled, () -> { cfg.wallSeeEnabled = !cfg.wallSeeEnabled; cfg.save(); },
							null, SettingsTab.WALL_SEE),
					new FeatureDef("Яркость (Fullbright)", "Светло в пещерах",
							"fullbright яркость свет ночь пещеры",
							() -> cfg.fullbrightEnabled, () -> { cfg.fullbrightEnabled = !cfg.fullbrightEnabled; cfg.save(); },
							null, SettingsTab.NONE),
					new FeatureDef("Авто-спринт", "Бег при нажатии W",
							"auto sprint бег автоспринт",
							() -> cfg.autoSprintEnabled, () -> { cfg.autoSprintEnabled = !cfg.autoSprintEnabled; cfg.save(); },
							null, SettingsTab.NONE),
					new FeatureDef("Без тряски урона", "Ровный экран",
							"no hurt cam тряска урон экран",
							() -> cfg.noHurtCamEnabled, () -> { cfg.noHurtCamEnabled = !cfg.noHurtCamEnabled; cfg.save(); },
							null, SettingsTab.NONE),
					new FeatureDef("Сбор инвентаря", kitSub,
							"сбор инвентаря кит kit inventory сохранить",
							() -> cfg.savedInventory != null && !cfg.savedInventory.isEmpty(),
							InventoryKitManager::assembleSavedInventory,
							() -> {
								InventoryKitManager.saveCurrentInventory();
								rebuildItems();
							},
							SettingsTab.NONE)
			);

			int gapX = 10;
			int gapY = 9;
			int cardW = (contentW - gapX) / 2;
			int cardH = 46;

			int idx = 0;
			for (FeatureDef def : defs) {
				if (matchesSearch(def.title, def.subtitle, def.keywords)) {
					int col = idx % 2;
					int row = idx / 2;
					int cx = contentX + col * (cardW + gapX);
					int cy = contentY + row * (cardH + gapY);
					featureCards.add(new FeatureCard(
							cx, cy, cardW, cardH,
							def.title, def.subtitle,
							def.state, def.onClick, def.onPlusClick, def.settingsTab
					));
					idx++;
				}
			}
		} else if (activeSettings == SettingsTab.WALL_HIT) {
			int y = contentY + 26;
			if (matchesSearch("Ломать блоки на Shift", "приседание", "shift")) {
				currentOptions.add(new OptionItem(
						contentX, y, contentW, 38,
						"Ломать блоки на Shift",
						"При приседании удар сквозь стены отключён",
						() -> cfg.sneakToMine,
						() -> {
							cfg.sneakToMine = !cfg.sneakToMine;
							cfg.save();
						}
				));
				y += 46;
			}
			if (matchesSearch("Бить только выбранных сущностей", "фильтр")) {
				currentOptions.add(new OptionItem(
						contentX, y, contentW, 38,
						"Бить только выбранных сущностей",
						"Использовать фильтр из «Видеть сквозь стены»",
						() -> cfg.hitOnlySelected,
						() -> {
							cfg.hitOnlySelected = !cfg.hitOnlySelected;
							cfg.save();
						}
				));
			}
		} else if (activeSettings == SettingsTab.WALL_SEE) {
			int optY = contentY + 26;
			int gap = 10;
			int chipW = (contentW - gap) / 2;
			int chipH = 30;

			List<OptionItem> allChips = List.of(
					new OptionItem(0, 0, chipW, chipH, "Игроки", null,
							() -> cfg.seePlayers, () -> { cfg.seePlayers = !cfg.seePlayers; cfg.save(); }),
					new OptionItem(0, 0, chipW, chipH, "Враждебные мобы", null,
							() -> cfg.seeHostile, () -> { cfg.seeHostile = !cfg.seeHostile; cfg.save(); }),
					new OptionItem(0, 0, chipW, chipH, "Мирные мобы", null,
							() -> cfg.seePassive, () -> { cfg.seePassive = !cfg.seePassive; cfg.save(); }),
					new OptionItem(0, 0, chipW, chipH, "Жители", null,
							() -> cfg.seeVillagers, () -> { cfg.seeVillagers = !cfg.seeVillagers; cfg.save(); }),
					new OptionItem(0, 0, chipW, chipH, "Предметы", null,
							() -> cfg.seeItems, () -> { cfg.seeItems = !cfg.seeItems; cfg.save(); }),
					new OptionItem(0, 0, chipW, chipH, "Остальные", null,
							() -> cfg.seeOther, () -> { cfg.seeOther = !cfg.seeOther; cfg.save(); })
			);

			int idx = 0;
			for (OptionItem chip : allChips) {
				if (matchesSearch(chip.title)) {
					int col = idx % 2;
					int row = idx / 2;
					int cx = contentX + col * (chipW + gap);
					int cy = optY + row * (chipH + 8);
					currentOptions.add(new OptionItem(cx, cy, chipW, chipH, chip.title, null, chip.state, chip.onToggle));
					idx++;
				}
			}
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

		int sbX = winX + 18;
		int sbY = winY + TITLE_BAR_H + 10;
		int sbW = WIN_W - 36;
		int sbH = 24;
		if (button == 0 && isInside(mx, my, sbX, sbY, sbW, sbH)) {
			this.setFocused(this.searchBox);
			return super.mouseClicked(event, doubleClick);
		} else {
			this.searchBox.setFocused(false);
		}

		if (activeSettings != SettingsTab.NONE) {
			int backX = winX + 18;
			int backY = winY + TITLE_BAR_H + 44;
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
					if (card.onPlusClick != null) {
						int plusX = card.x + card.w - 30;
						int plusY = card.y + (card.h - 20) / 2;
						if (isInside(mx, my, plusX, plusY, 20, 20)) {
							card.onPlusClick.run();
							return true;
						}
					}
					card.onClick.run();
					return true;
				} else if (button == 1 && card.settingsTab != SettingsTab.NONE) {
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

		g.fill(0, 0, this.width, this.height, 0x55080A0E);

		fillSmoothRoundedRect(g, scale, winX - 4, winY - 2, WIN_W + 8, WIN_H + 8, RADIUS + 3, 0x22000000);
		fillSmoothRoundedRect(g, scale, winX, winY, WIN_W, WIN_H, RADIUS, 0x7A161A20);

		fillSmoothRoundedRect(g, scale, winX + 1, winY + 1, WIN_W - 2, TITLE_BAR_H, RADIUS - 1, 0x16FFFFFF);
		g.fill(winX + 1, winY + TITLE_BAR_H, winX + WIN_W - 1, winY + TITLE_BAR_H + 1, 0x36FFFFFF);

		drawSmoothRoundedBorder(g, scale, winX, winY, WIN_W, WIN_H, RADIUS, 0x62FFFFFF);

		String title = switch (activeSettings) {
			case NONE -> "WALL HIT";
			case WALL_HIT -> "WALL HIT  /  Удар сквозь стены";
			case WALL_SEE -> "WALL HIT  /  Видеть сквозь стены";
		};
		g.drawString(this.font, title, winX + 18, winY + 13, 0xFFE8F0F8, false);

		int sbX = winX + 18;
		int sbY = winY + TITLE_BAR_H + 10;
		int sbW = WIN_W - 36;
		int sbH = 24;
		boolean sbFocused = this.searchBox != null && this.searchBox.isFocused();
		fillSmoothRoundedRect(g, scale, sbX, sbY, sbW, sbH, 12, sbFocused ? 0x2CFFFFFF : 0x1AFFFFFF);
		drawSmoothRoundedBorder(g, scale, sbX, sbY, sbW, sbH, 12, sbFocused ? 0x88E0F2FF : 0x3EFFFFFF);

		if (this.searchQuery.isEmpty() && !sbFocused) {
			g.drawString(this.font, "Поиск...", sbX + 10, sbY + 8, 0x88B8C8D8, false);
		}

		if (activeSettings == SettingsTab.NONE) {
			renderMainView(g, scale, mouseX, mouseY);
		} else {
			renderSettingsView(g, scale, mouseX, mouseY);
		}

		String hint = activeSettings == SettingsTab.NONE
				? "ЛКМ — вкл/выкл  •  ПКМ — настройки  •  ESC — закрыть"
				: "ПКМ или «Назад» — вернуться  •  ESC — закрыть";
		int hintW = this.font.width(hint);
		g.drawString(this.font, hint, winX + (WIN_W - hintW) / 2, winY + WIN_H - 16, 0x88CFE0F0, false);

		super.render(g, mouseX, mouseY, partialTick);
	}

	private void renderMainView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		if (featureCards.isEmpty()) {
			String empty = "Ничего не найдено";
			int w = this.font.width(empty);
			g.drawString(this.font, empty, winX + (WIN_W - w) / 2, winY + TITLE_BAR_H + 90, 0x88A8B8C8, false);
			return;
		}

		for (FeatureCard card : featureCards) {
			boolean hovered = isInside(mouseX, mouseY, card.x, card.y, card.w, card.h);
			boolean on = card.state.getAsBoolean();

			int bg = on
					? (hovered ? 0x36D8ECFA : 0x28C4DCEB)
					: (hovered ? 0x26FFFFFF : 0x16FFFFFF);
			int border = on
					? (hovered ? 0x9EFFFFFF : 0x70E0F2FF)
					: (hovered ? 0x62FFFFFF : 0x38FFFFFF);

			fillSmoothRoundedRect(g, scale, card.x, card.y, card.w, card.h, 12, bg);
			drawSmoothRoundedBorder(g, scale, card.x, card.y, card.w, card.h, 12, border);

			g.drawString(this.font, card.title, card.x + 11, card.y + 11, 0xFFF4F8FC, false);
			g.drawString(this.font, card.subtitle, card.x + 11, card.y + 25, 0xFFA2B2C2, false);

			if (card.onPlusClick != null) {
				int plusX = card.x + card.w - 30;
				int plusY = card.y + (card.h - 20) / 2;
				boolean plusHover = isInside(mouseX, mouseY, plusX, plusY, 20, 20);
				fillSmoothRoundedRect(g, scale, plusX, plusY, 20, 20, 10, plusHover ? 0x55E0F2FF : 0x2CFFFFFF);
				drawSmoothRoundedBorder(g, scale, plusX, plusY, 20, 20, 10, plusHover ? 0xCCFFFFFF : 0x66FFFFFF);
				g.drawString(this.font, "+", plusX + 7, plusY + 6, 0xFFFFFFFF, false);
			} else {
				drawGlassToggle(g, scale, card.x + card.w - 42, card.y + (card.h - 18) / 2, 32, 18, on, hovered);
			}
		}
	}

	private void renderSettingsView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		int backX = winX + 18;
		int backY = winY + TITLE_BAR_H + 44;
		boolean backHover = isInside(mouseX, mouseY, backX, backY, 68, 20);
		fillSmoothRoundedRect(g, scale, backX, backY, 68, 20, 10, backHover ? 0x38FFFFFF : 0x20FFFFFF);
		drawSmoothRoundedBorder(g, scale, backX, backY, 68, 20, 10, backHover ? 0x8EFFFFFF : 0x48FFFFFF);
		g.drawString(this.font, "← Назад", backX + 11, backY + 6, 0xFFEAF2FA, false);

		String secLabel = activeSettings == SettingsTab.WALL_SEE
				? "Выберите сущностей для подсветки:"
				: "Параметры удара сквозь стены:";
		g.drawString(this.font, secLabel, backX + 78, backY + 6, 0xFFB8C8D8, false);

		if (currentOptions.isEmpty()) {
			String empty = "Ничего не найдено";
			int w = this.font.width(empty);
			g.drawString(this.font, empty, winX + (WIN_W - w) / 2, backY + 54, 0x88A8B8C8, false);
			return;
		}

		for (OptionItem opt : currentOptions) {
			boolean hovered = isInside(mouseX, mouseY, opt.x, opt.y, opt.w, opt.h);
			boolean on = opt.state.getAsBoolean();

			int bg = on
					? (hovered ? 0x3CD8ECFA : 0x2EC4DCEB)
					: (hovered ? 0x26FFFFFF : 0x15FFFFFF);
			int border = on
					? (hovered ? 0xA2FFFFFF : 0x72E0F2FF)
					: (hovered ? 0x5CFFFFFF : 0x36FFFFFF);

			fillSmoothRoundedRect(g, scale, opt.x, opt.y, opt.w, opt.h, 11, bg);
			drawSmoothRoundedBorder(g, scale, opt.x, opt.y, opt.w, opt.h, 11, border);

			if (opt.subtitle != null) {
				g.drawString(this.font, opt.title, opt.x + 12, opt.y + 8, 0xFFF4F8FC, false);
				g.drawString(this.font, opt.subtitle, opt.x + 12, opt.y + 21, 0xFF9EB0C0, false);
				drawGlassToggle(g, scale, opt.x + opt.w - 46, opt.y + (opt.h - 18) / 2, 34, 18, on, hovered);
			} else {
				int tw = this.font.width(opt.title);
				g.drawString(this.font, opt.title, opt.x + (opt.w - tw) / 2, opt.y + (opt.h - 8) / 2,
						on ? 0xFFFFFFFF : 0xFFAAB8C8, false);
			}
		}
	}

	private static void drawGlassToggle(GuiGraphics g, float scale, int x, int y, int w, int h, boolean on, boolean hovered) {
		float r = h / 2.0f;
		int trackBg = on ? 0x48D0E8F8 : 0x2610141A;
		int trackBorder = on ? 0x8CE8F6FF : (hovered ? 0x6CFFFFFF : 0x48FFFFFF);

		fillSmoothRoundedRect(g, scale, x, y, w, h, r, trackBg);
		drawSmoothRoundedBorder(g, scale, x, y, w, h, r, trackBorder);

		int orb = h - 4;
		int orbX = on ? (x + w - orb - 2) : (x + 2);
		int orbY = y + 2;
		fillSmoothRoundedRect(g, scale, orbX, orbY, orb, orb, orb / 2.0f, on ? 0xCCEDF7FF : 0x66C8D4E0);
		drawSmoothRoundedBorder(g, scale, orbX, orbY, orb, orb, orb / 2.0f, on ? 0xFFFFFFFF : 0x8CFFFFFF);
	}

	private static boolean isInside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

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
		int rInt = (int) Math.ceil(pr);

		g.pose().pushMatrix();
		g.pose().scale(1.0f / scale, 1.0f / scale);

		if (ph > rInt * 2) {
			g.fill(px, py + rInt, px + pw, py + ph - rInt, color);
		}

		for (int i = 0; i < rInt; i++) {
			double dy = pr - (i + 0.5);
			double exactInset = pr - Math.sqrt(Math.max(0.0, pr * pr - dy * dy));
			int inset = (int) Math.floor(exactInset);
			double frac = 1.0 - (exactInset - inset);

			int solidStart = px + inset + 1;
			int solidEnd = px + pw - inset - 1;
			if (solidEnd > solidStart) {
				g.fill(solidStart, py + i, solidEnd, py + i + 1, color);
				g.fill(solidStart, py + ph - 1 - i, solidEnd, py + ph - i, color);
			}

			int aaAlpha = (int) Math.round(baseAlpha * frac);
			if (aaAlpha > 0) {
				int aaColor = (aaAlpha << 24) | rgb;
				g.fill(px + inset, py + i, px + inset + 1, py + i + 1, aaColor);
				g.fill(px + pw - 1 - inset, py + i, px + pw - inset, py + i + 1, aaColor);
				g.fill(px + inset, py + ph - 1 - i, px + inset + 1, py + ph - i, aaColor);
				g.fill(px + pw - 1 - inset, py + ph - 1 - i, px + pw - inset, py + ph - i, aaColor);
			}
		}

		g.pose().popMatrix();
	}

	private static void drawSmoothRoundedBorder(GuiGraphics g, float scale, int x, int y, int w, int h, float radius, int color) {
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
		int rInt = (int) Math.ceil(pr);

		g.pose().pushMatrix();
		g.pose().scale(1.0f / scale, 1.0f / scale);

		if (pw > rInt * 2) {
			g.fill(px + rInt, py, px + pw - rInt, py + 1, color);
			g.fill(px + rInt, py + ph - 1, px + pw - rInt, py + ph, color);
		}
		if (ph > rInt * 2) {
			g.fill(px, py + rInt, px + 1, py + ph - rInt, color);
			g.fill(px + pw - 1, py + rInt, px + pw, py + ph - rInt, color);
		}

		for (int i = 0; i < rInt; i++) {
			double dy = pr - (i + 0.5);
			double exactInset = pr - Math.sqrt(Math.max(0.0, pr * pr - dy * dy));
			int inset = (int) Math.floor(exactInset);
			double frac = exactInset - inset;

			int a1 = (int) Math.round(baseAlpha * (1.0 - frac));
			int a2 = (int) Math.round(baseAlpha * frac);

			if (a1 > 0) {
				int c1 = (a1 << 24) | rgb;
				g.fill(px + inset, py + i, px + inset + 1, py + i + 1, c1);
				g.fill(px + pw - 1 - inset, py + i, px + pw - inset, py + i + 1, c1);
				g.fill(px + inset, py + ph - 1 - i, px + inset + 1, py + ph - i, c1);
				g.fill(px + pw - 1 - inset, py + ph - 1 - i, px + pw - inset, py + ph - i, c1);
			}
			if (a2 > 0) {
				int c2 = (a2 << 24) | rgb;
				g.fill(px + inset + 1, py + i, px + inset + 2, py + i + 1, c2);
				g.fill(px + pw - 2 - inset, py + i, px + pw - 1 - inset, py + i + 1, c2);
				g.fill(px + inset + 1, py + ph - 1 - i, px + inset + 2, py + ph - i, c2);
				g.fill(px + pw - 2 - inset, py + ph - 1 - i, px + pw - 1 - inset, py + ph - i, c2);
			}
		}

		g.pose().popMatrix();
	}

	private record FeatureDef(
			String title, String subtitle, String keywords,
			BooleanSupplier state, Runnable onClick, Runnable onPlusClick, SettingsTab settingsTab
	) {
	}

	private record FeatureCard(
			int x, int y, int w, int h,
			String title, String subtitle,
			BooleanSupplier state, Runnable onClick, Runnable onPlusClick,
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
