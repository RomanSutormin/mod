package com.wallhit.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

public class WallHitScreen extends Screen {
	private static final int WIN_W = 432;
	private static final int WIN_H = 404;
	private static final int TITLE_BAR_H = 34;
	private static final int RADIUS = 16;

	private enum SettingsTab {
		NONE,
		WALL_HIT,
		WALL_SEE,
		HITBOX,
		INV_SORT,
		MACRO
	}

	private int winX;
	private int winY;
	private SettingsTab activeSettings = SettingsTab.NONE;
	private String searchQuery = "";
	private EditBox searchBox;
	private int listScrollOffset = 0;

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
			if (activeSettings != SettingsTab.MACRO) {
				this.listScrollOffset = 0;
				rebuildItems();
			}
		});
		addRenderableWidget(this.searchBox);

		rebuildItems();
	}

	private boolean matchesSearch(String... texts) {
		if (activeSettings == SettingsTab.MACRO || searchQuery == null || searchQuery.isBlank()) {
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

	private static void adjustHitboxExpansion(WallHitConfig cfg, float delta) {
		float updated = Math.max(0.1F, Math.min(2.0F, cfg.hitboxExpansion + delta));
		cfg.hitboxExpansion = Math.round(updated * 10.0F) / 10.0F;
		cfg.save();
	}

	private void rebuildItems() {
		featureCards.clear();
		currentOptions.clear();

		WallHitConfig cfg = WallHitConfig.get();

		int contentX = winX + 18;
		int contentW = WIN_W - 36;
		int contentY = winY + TITLE_BAR_H + 44;

		if (activeSettings == SettingsTab.NONE) {
			String sortSub = cfg.sortInventories.isEmpty()
					? "ПКМ — добавить (+)"
					: ("Выбран #" + (Math.min(cfg.selectedSortIndex, cfg.sortInventories.size() - 1) + 1) + "  •  ПКМ");
			String macroSub = cfg.macroSteps.isEmpty()
					? "ПКМ — настроить ходы"
					: ("Ходов: " + cfg.macroSteps.size() + "  •  ПКМ");

			List<FeatureDef> defs = List.of(
					new FeatureDef("Удар сквозь стены", "ПКМ — настройки",
							"wall hit бить сквозь блоки",
							() -> cfg.wallHitEnabled, () -> { cfg.wallHitEnabled = !cfg.wallHitEnabled; cfg.save(); },
							true, SettingsTab.WALL_HIT),
					new FeatureDef("Видеть сквозь стены", "ПКМ — сущности",
							"wall see esp подсветка мобы игроки",
							() -> cfg.wallSeeEnabled, () -> { cfg.wallSeeEnabled = !cfg.wallSeeEnabled; cfg.save(); },
							true, SettingsTab.WALL_SEE),
					new FeatureDef("Яркость (Fullbright)", "Светло в пещерах",
							"fullbright яркость свет ночь пещеры",
							() -> cfg.fullbrightEnabled, () -> { cfg.fullbrightEnabled = !cfg.fullbrightEnabled; cfg.save(); },
							true, SettingsTab.NONE),
					new FeatureDef("Авто-спринт", "Бег при нажатии W",
							"auto sprint бег автоспринт",
							() -> cfg.autoSprintEnabled, () -> { cfg.autoSprintEnabled = !cfg.autoSprintEnabled; cfg.save(); },
							true, SettingsTab.NONE),
					new FeatureDef("Без тряски урона", "Ровный экран",
							"no hurt cam тряска урон экран",
							() -> cfg.noHurtCamEnabled, () -> { cfg.noHurtCamEnabled = !cfg.noHurtCamEnabled; cfg.save(); },
							true, SettingsTab.NONE),
					new FeatureDef("Авто-удар", "Удар по цели в прицеле",
							"auto attack авто удар автоматическая атака",
							() -> cfg.autoAttackEnabled, () -> { cfg.autoAttackEnabled = !cfg.autoAttackEnabled; cfg.save(); },
							true, SettingsTab.NONE),
					new FeatureDef("Авто-комбо", "Повторять комбо по цели",
							"auto combo комбо автоматическая серия атак",
							() -> cfg.autoComboEnabled, () -> {
								cfg.autoComboEnabled = !cfg.autoComboEnabled;
								if (cfg.autoComboEnabled && cfg.macroSteps.isEmpty()) {
									cfg.macroSteps.add(new WallHitConfig.MacroStep(MacroRunner.TYPE_ATTACK, ""));
									cfg.macroSteps.add(new WallHitConfig.MacroStep(MacroRunner.TYPE_DELAY, "0.15"));
									cfg.macroSteps.add(new WallHitConfig.MacroStep(MacroRunner.TYPE_ATTACK, ""));
									cfg.macroSteps.add(new WallHitConfig.MacroStep(MacroRunner.TYPE_DELAY, "0.15"));
								}
								MacroRunner.reset();
								cfg.save();
							}, true, SettingsTab.MACRO),
					new FeatureDef("Авто-аим", "Плавно наводит прицел на цель",
							"auto aim аим наводка прицел", () -> cfg.autoAimEnabled,
							() -> { cfg.autoAimEnabled = !cfg.autoAimEnabled; cfg.save(); },
							true, SettingsTab.NONE),
					new FeatureDef("Сайлент-аим", "Без поворота камеры",
							"silent aim сайлент аим скрытое наведение", () -> cfg.silentAimEnabled,
							() -> { cfg.silentAimEnabled = !cfg.silentAimEnabled; cfg.save(); },
							true, SettingsTab.NONE),
					new FeatureDef("Увеличить хитбокс", "Больше область попадания",
							"hitbox хитбокс увеличить размер попадания", () -> cfg.hitboxEnabled,
							() -> { cfg.hitboxEnabled = !cfg.hitboxEnabled; cfg.save(); },
							true, SettingsTab.HITBOX),
					new FeatureDef("Сбор инвентаря", sortSub,
							"сбор инвентаря разложить сортировка kit",
							() -> !cfg.sortInventories.isEmpty(),
							InventoryKitManager::assembleSelectedInventory,
							false, SettingsTab.INV_SORT),
					new FeatureDef("Макросы", macroSub,
							"макросы macro ударить использовать задержка рука дистанция",
							() -> cfg.macroEnabled, () -> {
								cfg.macroEnabled = !cfg.macroEnabled;
								MacroRunner.reset();
								cfg.save();
							},
							true, SettingsTab.MACRO)
			);

			int gapX = 10;
			int gapY = 6;
			int cardW = (contentW - gapX) / 2;
			int cardH = 40;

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
							def.state, def.onClick, def.hasToggle, def.settingsTab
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
		} else if (activeSettings == SettingsTab.HITBOX) {
			if (matchesSearch("размер хитбокса", "hitbox", "размер", "попадания")) {
				int y = contentY + 36;
				int gap = 10;
				int buttonW = (contentW - gap) / 2;
				currentOptions.add(new OptionItem(contentX, y, buttonW, 38, "−  Меньше", null,
						() -> false, () -> adjustHitboxExpansion(cfg, -0.1F)));
				currentOptions.add(new OptionItem(contentX + buttonW + gap, y, buttonW, 38, "+  Больше", null,
						() -> false, () -> adjustHitboxExpansion(cfg, 0.1F)));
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
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (activeSettings == SettingsTab.INV_SORT) {
			int maxOffset = Math.max(0, WallHitConfig.get().sortInventories.size() - 3);
			if (scrollY < 0) {
				listScrollOffset = Math.min(maxOffset, listScrollOffset + 1);
			} else if (scrollY > 0) {
				listScrollOffset = Math.max(0, listScrollOffset - 1);
			}
			return true;
		}
		if (activeSettings == SettingsTab.MACRO) {
			int maxOffset = Math.max(0, WallHitConfig.get().macroSteps.size() - 4);
			if (scrollY < 0) {
				listScrollOffset = Math.min(maxOffset, listScrollOffset + 1);
			} else if (scrollY > 0) {
				listScrollOffset = Math.max(0, listScrollOffset - 1);
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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
				listScrollOffset = 0;
				this.searchQuery = "";
				this.searchBox.setValue("");
				rebuildItems();
				return true;
			}
			if (button == 1 && isInside(mx, my, winX, winY, WIN_W, WIN_H)) {
				activeSettings = SettingsTab.NONE;
				listScrollOffset = 0;
				this.searchQuery = "";
				this.searchBox.setValue("");
				rebuildItems();
				return true;
			}

			if (activeSettings == SettingsTab.INV_SORT) {
				return handleInventorySettingsClick(mx, my, button);
			}
			if (activeSettings == SettingsTab.MACRO) {
				return handleMacroSettingsClick(mx, my, button);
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
					card.onClick.run();
					return true;
				} else if (button == 1 && card.settingsTab != SettingsTab.NONE) {
					activeSettings = card.settingsTab;
					listScrollOffset = 0;
					this.searchQuery = "";
					this.searchBox.setValue("");
					rebuildItems();
					return true;
				}
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	private boolean handleInventorySettingsClick(int mx, int my, int button) {
		if (button != 0) {
			return false;
		}
		WallHitConfig cfg = WallHitConfig.get();
		int contentX = winX + 18;
		int contentW = WIN_W - 36;
		int topRowY = winY + TITLE_BAR_H + 44;

		int plusW = 92;
		int plusX = contentX + contentW - plusW;
		if (isInside(mx, my, plusX, topRowY, plusW, 20)) {
			InventoryKitManager.addSortInventory();
			return true;
		}

		int listY = topRowY + 28;
		List<WallHitConfig.SavedInventory> list = cfg.sortInventories;
		int rowH = 44;
		int gap = 7;

		int drawn = 0;
		for (int i = listScrollOffset; i < list.size() && drawn < 3; i++) {
			WallHitConfig.SavedInventory preset = list.get(i);
			if (!matchesSearch(preset.name)) {
				continue;
			}
			int ry = listY + drawn * (rowH + gap);
			int delX = contentX + contentW - 26;
			int delY = ry + (rowH - 18) / 2;

			if (isInside(mx, my, delX, delY, 18, 18)) {
				list.remove(i);
				cfg.selectedSortIndex = Math.max(0, Math.min(cfg.selectedSortIndex, list.size() - 1));
				cfg.save();
				return true;
			}

			if (isInside(mx, my, contentX, ry, contentW, rowH)) {
				cfg.selectedSortIndex = i;
				cfg.save();
				return true;
			}
			drawn++;
		}
		return false;
	}

	private boolean handleMacroSettingsClick(int mx, int my, int button) {
		if (button != 0) {
			return false;
		}
		WallHitConfig cfg = WallHitConfig.get();
		int contentX = winX + 18;
		int contentW = WIN_W - 36;
		int topRowY = winY + TITLE_BAR_H + 44;

		// Clear all button
		int clearW = 76;
		int clearX = contentX + contentW - clearW;
		if (isInside(mx, my, clearX, topRowY, clearW, 20)) {
			cfg.macroSteps.clear();
			MacroRunner.reset();
			listScrollOffset = 0;
			cfg.save();
			return true;
		}

		// 5 Macro step add buttons
		int btnY = topRowY + 26;
		int btnH = 22;
		int gap = 5;
		String[] types = {
				MacroRunner.TYPE_ATTACK,
				MacroRunner.TYPE_USE,
				MacroRunner.TYPE_DISTANCE,
				MacroRunner.TYPE_SELECT_ITEM,
				MacroRunner.TYPE_DELAY
		};
		int btnW = (contentW - gap * (types.length - 1)) / types.length;
		String param = this.searchQuery != null ? this.searchQuery.trim() : "";

		for (int i = 0; i < types.length; i++) {
			int bx = contentX + i * (btnW + gap);
			if (isInside(mx, my, bx, btnY, btnW, btnH)) {
				String type = types[i];
				String val = switch (type) {
					case MacroRunner.TYPE_DISTANCE -> param.isEmpty() ? "3.0" : param;
					case MacroRunner.TYPE_SELECT_ITEM -> param.isEmpty() ? "sword" : param;
					case MacroRunner.TYPE_DELAY -> param.isEmpty() ? "0.5" : param;
					default -> "";
				};
				cfg.macroSteps.add(new WallHitConfig.MacroStep(type, val));
				cfg.save();
				int maxOffset = Math.max(0, cfg.macroSteps.size() - 4);
				listScrollOffset = maxOffset;
				return true;
			}
		}

		// Step list delete buttons
		int listY = btnY + btnH + 8;
		int rowH = 26;
		int rowGap = 5;
		List<WallHitConfig.MacroStep> steps = cfg.macroSteps;

		int drawn = 0;
		for (int i = listScrollOffset; i < steps.size() && drawn < 4; i++) {
			int ry = listY + drawn * (rowH + rowGap);
			int delX = contentX + contentW - 24;
			int delY = ry + (rowH - 16) / 2;
			if (isInside(mx, my, delX, delY, 16, 16)) {
				steps.remove(i);
				MacroRunner.reset();
				listScrollOffset = Math.max(0, Math.min(listScrollOffset, Math.max(0, steps.size() - 4)));
				cfg.save();
				return true;
			}
			drawn++;
		}
		return false;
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
			case HITBOX -> "WALL HIT  /  Хитбокс";
			case INV_SORT -> "WALL HIT  /  Сбор инвентаря";
			case MACRO -> "WALL HIT  /  Макросы";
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
			String placeholder = activeSettings == SettingsTab.MACRO
					? "Параметр хода (напр. 3.0, меч, 0.5)..."
					: "Поиск...";
			g.drawString(this.font, placeholder, sbX + 10, sbY + 8, 0x88B8C8D8, false);
		}

		if (activeSettings == SettingsTab.NONE) {
			renderMainView(g, scale, mouseX, mouseY);
		} else if (activeSettings == SettingsTab.INV_SORT) {
			renderInventorySettingsView(g, scale, mouseX, mouseY);
		} else if (activeSettings == SettingsTab.MACRO) {
			renderMacroSettingsView(g, scale, mouseX, mouseY);
		} else {
			renderSettingsView(g, scale, mouseX, mouseY);
		}

		String hint = activeSettings == SettingsTab.NONE
				? "ЛКМ — действие / вкл  •  ПКМ — настройки  •  ESC — закрыть"
				: "ПКМ или «Назад» — вернуться  •  ESC — закрыть";
		int hintW = this.font.width(hint);
		g.drawString(this.font, hint, winX + (WIN_W - hintW) / 2, winY + WIN_H - 16, 0x88CFE0F0, false);

		super.render(g, mouseX, mouseY, partialTick);
	}

	private void renderMainView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		if (featureCards.isEmpty()) {
			String empty = "Ничего не найдено";
			int w = this.font.width(empty);
			g.drawString(this.font, empty, winX + (WIN_W - w) / 2, winY + TITLE_BAR_H + 100, 0x88A8B8C8, false);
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

			g.drawString(this.font, card.title, card.x + 11, card.y + 10, 0xFFF4F8FC, false);
			g.drawString(this.font, card.subtitle, card.x + 11, card.y + 24, 0xFFA2B2C2, false);

			if (card.hasToggle) {
				drawGlassToggle(g, scale, card.x + card.w - 42, card.y + (card.h - 18) / 2, 32, 18, on, hovered);
			}
		}
	}

	private void renderInventorySettingsView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		WallHitConfig cfg = WallHitConfig.get();
		int contentX = winX + 18;
		int contentW = WIN_W - 36;
		int topRowY = winY + TITLE_BAR_H + 44;

		boolean backHover = isInside(mouseX, mouseY, contentX, topRowY, 68, 20);
		fillSmoothRoundedRect(g, scale, contentX, topRowY, 68, 20, 10, backHover ? 0x38FFFFFF : 0x20FFFFFF);
		drawSmoothRoundedBorder(g, scale, contentX, topRowY, 68, 20, 10, backHover ? 0x8EFFFFFF : 0x48FFFFFF);
		g.drawString(this.font, "← Назад", contentX + 11, topRowY + 6, 0xFFEAF2FA, false);

		int plusW = 92;
		int plusX = contentX + contentW - plusW;
		boolean plusHover = isInside(mouseX, mouseY, plusX, topRowY, plusW, 20);
		fillSmoothRoundedRect(g, scale, plusX, topRowY, plusW, 20, 10, plusHover ? 0x48D8ECFA : 0x2EC4DCEB);
		drawSmoothRoundedBorder(g, scale, plusX, topRowY, plusW, 20, 10, plusHover ? 0xB8FFFFFF : 0x70E0F2FF);
		g.drawString(this.font, "+ Добавить", plusX + 16, topRowY + 6, 0xFFFFFFFF, false);

		int listY = topRowY + 28;
		List<WallHitConfig.SavedInventory> list = cfg.sortInventories;
		int selectedIdx = cfg.selectedSortIndex;

		if (list.isEmpty()) {
			String msg = "Нажмите «+ Добавить», чтобы сохранить текущий инвентарь";
			int mw = this.font.width(msg);
			g.drawString(this.font, msg, winX + (WIN_W - mw) / 2, listY + 46, 0x99B8C8D8, false);
			return;
		}

		int rowH = 44;
		int gap = 7;

		int drawn = 0;
		for (int i = listScrollOffset; i < list.size() && drawn < 3; i++) {
			WallHitConfig.SavedInventory preset = list.get(i);
			if (!matchesSearch(preset.name)) {
				continue;
			}
			int ry = listY + drawn * (rowH + gap);
			boolean selected = (i == selectedIdx);
			boolean hovered = isInside(mouseX, mouseY, contentX, ry, contentW, rowH);

			int bg = selected
					? (hovered ? 0x3CD8ECFA : 0x2EC4DCEB)
					: (hovered ? 0x26FFFFFF : 0x16FFFFFF);
			int border = selected
					? 0xA8E8F6FF
					: (hovered ? 0x60FFFFFF : 0x34FFFFFF);

			fillSmoothRoundedRect(g, scale, contentX, ry, contentW, rowH, 11, bg);
			drawSmoothRoundedBorder(g, scale, contentX, ry, contentW, rowH, 11, border);

			String label = preset.name + " (" + preset.slots.size() + ")";
			g.drawString(this.font, label, contentX + 11, ry + 7, 0xFFFFFFFF, false);

			List<ItemStack> previews = InventoryKitManager.getPreviewStacks(preset, 16);
			int itemX = contentX + 11;
			int itemY = ry + 21;
			for (int p = 0; p < previews.size(); p++) {
				int ix = itemX + p * 18;
				if (ix + 16 > contentX + contentW - 34) {
					break;
				}
				g.renderItem(previews.get(p), ix, itemY);
			}

			int delX = contentX + contentW - 26;
			int delY = ry + (rowH - 18) / 2;
			boolean delHover = isInside(mouseX, mouseY, delX, delY, 18, 18);
			fillSmoothRoundedRect(g, scale, delX, delY, 18, 18, 9, delHover ? 0x55FF6B6B : 0x22FFFFFF);
			drawSmoothRoundedBorder(g, scale, delX, delY, 18, 18, 9, delHover ? 0xAAFF9999 : 0x44FFFFFF);
			g.drawString(this.font, "×", delX + 6, delY + 5, 0xFFFFFFFF, false);

			drawn++;
		}
	}

	private void renderMacroSettingsView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		WallHitConfig cfg = WallHitConfig.get();
		int contentX = winX + 18;
		int contentW = WIN_W - 36;
		int topRowY = winY + TITLE_BAR_H + 44;

		// Back button
		boolean backHover = isInside(mouseX, mouseY, contentX, topRowY, 68, 20);
		fillSmoothRoundedRect(g, scale, contentX, topRowY, 68, 20, 10, backHover ? 0x38FFFFFF : 0x20FFFFFF);
		drawSmoothRoundedBorder(g, scale, contentX, topRowY, 68, 20, 10, backHover ? 0x8EFFFFFF : 0x48FFFFFF);
		g.drawString(this.font, "← Назад", contentX + 11, topRowY + 6, 0xFFEAF2FA, false);

		g.drawString(this.font, "Добавить ход макроса:", contentX + 78, topRowY + 6, 0xFFB8C8D8, false);

		// Clear all button
		int clearW = 76;
		int clearX = contentX + contentW - clearW;
		boolean clearHover = isInside(mouseX, mouseY, clearX, topRowY, clearW, 20);
		fillSmoothRoundedRect(g, scale, clearX, topRowY, clearW, 20, 10, clearHover ? 0x48FF6B6B : 0x22FFFFFF);
		drawSmoothRoundedBorder(g, scale, clearX, topRowY, clearW, 20, 10, clearHover ? 0xAAFF9999 : 0x44FFFFFF);
		g.drawString(this.font, "Очистить", clearX + 14, topRowY + 6, 0xFFFFFFFF, false);

		// 5 Macro step add buttons
		int btnY = topRowY + 26;
		int btnH = 22;
		int gap = 5;
		String[] labels = {"+ Удар", "+ Юз", "+ Дист.", "+ В руку", "+ Пауза"};
		int btnW = (contentW - gap * (labels.length - 1)) / labels.length;

		for (int i = 0; i < labels.length; i++) {
			int bx = contentX + i * (btnW + gap);
			boolean bh = isInside(mouseX, mouseY, bx, btnY, btnW, btnH);
			fillSmoothRoundedRect(g, scale, bx, btnY, btnW, btnH, 9, bh ? 0x44D8ECFA : 0x26C4DCEB);
			drawSmoothRoundedBorder(g, scale, bx, btnY, btnW, btnH, 9, bh ? 0xA8FFFFFF : 0x62E0F2FF);
			int lw = this.font.width(labels[i]);
			g.drawString(this.font, labels[i], bx + (btnW - lw) / 2, btnY + 7, 0xFFFFFFFF, false);
		}

		// Step list
		int listY = btnY + btnH + 8;
		List<WallHitConfig.MacroStep> steps = cfg.macroSteps;
		if (steps.isEmpty()) {
			String msg = "Введите параметр сверху (если нужен) и нажмите кнопку хода";
			int mw = this.font.width(msg);
			g.drawString(this.font, msg, winX + (WIN_W - mw) / 2, listY + 38, 0x99B8C8D8, false);
			return;
		}

		int rowH = 26;
		int rowGap = 5;
		int drawn = 0;
		for (int i = listScrollOffset; i < steps.size() && drawn < 4; i++) {
			WallHitConfig.MacroStep step = steps.get(i);
			int ry = listY + drawn * (rowH + rowGap);
			boolean hovered = isInside(mouseX, mouseY, contentX, ry, contentW, rowH);

			fillSmoothRoundedRect(g, scale, contentX, ry, contentW, rowH, 9, hovered ? 0x28FFFFFF : 0x18FFFFFF);
			drawSmoothRoundedBorder(g, scale, contentX, ry, contentW, rowH, 9, hovered ? 0x62FFFFFF : 0x38FFFFFF);

			String text = (i + 1) + ". " + MacroRunner.formatStepLabel(step);
			g.drawString(this.font, text, contentX + 10, ry + 9, 0xFFF0F6FC, false);

			int delX = contentX + contentW - 24;
			int delY = ry + (rowH - 16) / 2;
			boolean delHover = isInside(mouseX, mouseY, delX, delY, 16, 16);
			fillSmoothRoundedRect(g, scale, delX, delY, 16, 16, 8, delHover ? 0x55FF6B6B : 0x22FFFFFF);
			drawSmoothRoundedBorder(g, scale, delX, delY, 16, 16, 8, delHover ? 0xAAFF9999 : 0x44FFFFFF);
			g.drawString(this.font, "×", delX + 5, delY + 4, 0xFFFFFFFF, false);

			drawn++;
		}
	}

	private void renderSettingsView(GuiGraphics g, float scale, int mouseX, int mouseY) {
		int backX = winX + 18;
		int backY = winY + TITLE_BAR_H + 44;
		boolean backHover = isInside(mouseX, mouseY, backX, backY, 68, 20);
		fillSmoothRoundedRect(g, scale, backX, backY, 68, 20, 10, backHover ? 0x38FFFFFF : 0x20FFFFFF);
		drawSmoothRoundedBorder(g, scale, backX, backY, 68, 20, 10, backHover ? 0x8EFFFFFF : 0x48FFFFFF);
		g.drawString(this.font, "← Назад", backX + 11, backY + 6, 0xFFEAF2FA, false);

		String secLabel = switch (activeSettings) {
			case WALL_SEE -> "Выберите сущностей для подсветки:";
			case HITBOX -> "Прибавка: " + String.format(Locale.ROOT, "%.1f блока", WallHitConfig.get().hitboxExpansion);
			default -> "Параметры удара сквозь стены:";
		};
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

	private static final java.util.Map<Integer, int[]> ARC_CACHE = new java.util.HashMap<>();

	private static int[] getArcInsets(int rInt) {
		return ARC_CACHE.computeIfAbsent(rInt, r -> {
			int[] insets = new int[r];
			for (int i = 0; i < r; i++) {
				double dy = r - (i + 0.5);
				insets[i] = (int) Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
			}
			return insets;
		});
	}

	private static void fillSmoothRoundedRect(GuiGraphics g, float scale, int x, int y, int w, int h, float radius, int color) {
		if ((color >>> 24) == 0) {
			return;
		}
		float s = Math.min(scale, 2.0f);
		int px = Math.round(x * s);
		int py = Math.round(y * s);
		int pw = Math.round(w * s);
		int ph = Math.round(h * s);
		int rInt = Math.min(Math.round(radius * s), Math.min(pw / 2, ph / 2));

		g.pose().pushMatrix();
		g.pose().scale(1.0f / s, 1.0f / s);

		if (rInt <= 0) {
			g.fill(px, py, px + pw, py + ph, color);
			g.pose().popMatrix();
			return;
		}

		if (ph > rInt * 2) {
			g.fill(px, py + rInt, px + pw, py + ph - rInt, color);
		}

		int[] insets = getArcInsets(rInt);
		for (int i = 0; i < rInt; i++) {
			int inset = insets[i];
			int x1 = px + inset;
			int x2 = px + pw - inset;
			if (x2 > x1) {
				g.fill(x1, py + i, x2, py + i + 1, color);
				g.fill(x1, py + ph - 1 - i, x2, py + ph - i, color);
			}
		}

		g.pose().popMatrix();
	}

	private static void drawSmoothRoundedBorder(GuiGraphics g, float scale, int x, int y, int w, int h, float radius, int color) {
		if ((color >>> 24) == 0) {
			return;
		}
		float s = Math.min(scale, 2.0f);
		int px = Math.round(x * s);
		int py = Math.round(y * s);
		int pw = Math.round(w * s);
		int ph = Math.round(h * s);
		int rInt = Math.min(Math.round(radius * s), Math.min(pw / 2, ph / 2));

		g.pose().pushMatrix();
		g.pose().scale(1.0f / s, 1.0f / s);

		if (pw > rInt * 2) {
			g.fill(px + rInt, py, px + pw - rInt, py + 1, color);
			g.fill(px + rInt, py + ph - 1, px + pw - rInt, py + ph, color);
		}
		if (ph > rInt * 2) {
			g.fill(px, py + rInt, px + 1, py + ph - rInt, color);
			g.fill(px + pw - 1, py + rInt, px + pw, py + ph - rInt, color);
		}

		if (rInt > 0) {
			int[] insets = getArcInsets(rInt);
			for (int i = 0; i < rInt; i++) {
				int inset = insets[i];
				int nextInset = (i + 1 < rInt) ? insets[i + 1] : 0;
				int span = Math.max(1, inset - nextInset);
				g.fill(px + inset, py + i, px + inset + span, py + i + 1, color);
				g.fill(px + pw - inset - span, py + i, px + pw - inset, py + i + 1, color);
				g.fill(px + inset, py + ph - 1 - i, px + inset + span, py + ph - i, color);
				g.fill(px + pw - inset - span, py + ph - 1 - i, px + pw - inset, py + ph - i, color);
			}
		}

		g.pose().popMatrix();
	}

	private record FeatureDef(
			String title, String subtitle, String keywords,
			BooleanSupplier state, Runnable onClick, boolean hasToggle, SettingsTab settingsTab
	) {
	}

	private record FeatureCard(
			int x, int y, int w, int h,
			String title, String subtitle,
			BooleanSupplier state, Runnable onClick, boolean hasToggle,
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
