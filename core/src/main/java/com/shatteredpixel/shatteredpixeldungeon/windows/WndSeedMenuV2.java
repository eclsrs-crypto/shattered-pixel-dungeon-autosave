/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.shatteredpixel.shatteredpixeldungeon.utils.SeedFinderV2;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Context menu opened from the main menu with two tabs:
 * - "Подбор" (1-3 targets, per-target sub-tabs, category-aware traits, floor count)
 * - "Просмотр" (seed input, floor selector, loot list with location and traits)
 */
public class WndSeedMenuV2 extends Window {

    private static final int WIDTH = 144;
    private static final int HEIGHT = 224;

    private final List<SeedFinderV2.TargetSpec> targets = Arrays.asList(
            new SeedFinderV2.TargetSpec(),
            new SeedFinderV2.TargetSpec(),
            new SeedFinderV2.TargetSpec()
    );

    private int activeMainTab = 0;      // 0 = Подбор, 1 = Просмотр
    private int activeTargetSlot = 0;    // 0..2
    private int targetCount = 1;         // 1..3
    private int searchDepth = 3;
    private boolean requireAll = true;

    private String viewSeed = SPDSettings.customSeed();
    private int viewDepth = 1;

    private final AtomicBoolean cancelFlag = new AtomicBoolean(false);
    private final Component bodyContainer = new Component();
    private ScrollPane bodyScroll;

    public WndSeedMenuV2() {
        super();
        resize(WIDTH, HEIGHT);

        RedButton tabSearch = new RedButton("Подбор") {
            @Override
            protected void onClick() {
                activeMainTab = 0;
                rebuild();
            }
        };
        tabSearch.setRect(0, 0, WIDTH / 2f - 1, 16);
        add(tabSearch);

        RedButton tabView = new RedButton("Просмотр") {
            @Override
            protected void onClick() {
                activeMainTab = 1;
                rebuild();
            }
        };
        tabView.setRect(WIDTH / 2f + 1, 0, WIDTH / 2f - 1, 16);
        add(tabView);

        bodyScroll = new ScrollPane(bodyContainer);
        bodyScroll.setRect(0, 19, WIDTH, HEIGHT - 19);
        add(bodyScroll);

        rebuild();
    }

    private void rebuild() {
        cancelFlag.set(true);
        bodyContainer.clear();

        if (activeMainTab == 0) {
            buildSearchTab();
        } else {
            buildViewTab();
        }
    }

    private void buildSearchTab() {
        float y = 2;

        RedButton btnCount = new RedButton("Целей: " + targetCount + " (из 3)") {
            @Override
            protected void onClick() {
                targetCount = (targetCount % 3) + 1;
                if (activeTargetSlot >= targetCount) activeTargetSlot = 0;
                rebuild();
            }
        };
        btnCount.setRect(0, y, WIDTH / 2f - 1, 14);
        bodyContainer.add(btnCount);

        RedButton btnDepth = new RedButton("Этажей: 1-" + searchDepth) {
            @Override
            protected void onClick() {
                searchDepth = searchDepth >= 10 ? 1 : searchDepth + 1;
                rebuild();
            }
        };
        btnDepth.setRect(WIDTH / 2f + 1, y, WIDTH / 2f - 1, 14);
        bodyContainer.add(btnDepth);
        y += 16;

        float slotW = WIDTH / (float) targetCount;
        for (int i = 0; i < targetCount; i++) {
            final int idx = i;
            RedButton sub = new RedButton((idx == activeTargetSlot ? "[" : "") + "Цель " + (idx + 1) + (idx == activeTargetSlot ? "]" : "")) {
                @Override
                protected void onClick() {
                    activeTargetSlot = idx;
                    rebuild();
                }
            };
            sub.setRect(idx * slotW, y, slotW - 1, 14);
            bodyContainer.add(sub);
        }
        y += 17;

        SeedFinderV2.TargetSpec spec = targets.get(activeTargetSlot);

        RedButton btnCat = new RedButton("Тип: " + spec.category.labelRu) {
            @Override
            protected void onClick() {
                SeedFinderV2.ItemCategory[] vals = SeedFinderV2.ItemCategory.values();
                spec.category = vals[(spec.category.ordinal() + 1) % vals.length];
                rebuild();
            }
        };
        btnCat.setRect(0, y, WIDTH, 15);
        bodyContainer.add(btnCat);
        y += 17;

        RedButton btnName = new RedButton("Название: " + (spec.nameFilter.isEmpty() ? "любое" : spec.nameFilter)) {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().addToFront(new WndTextInput(
                        "Название предмета", "Часть названия или класса", spec.nameFilter, 24, false, "OK", "Сброс") {
                    @Override
                    public void onSelect(boolean positive, String text) {
                        spec.nameFilter = positive ? text.trim() : "";
                        rebuild();
                    }
                });
            }
        };
        btnName.setRect(0, y, WIDTH, 15);
        bodyContainer.add(btnName);
        y += 17;

        if (SeedFinderV2.TargetSpec.supportsLevel(spec.category)) {
            String lvlLabel = spec.minLevel == null ? "Мин. ур.: любой" : "Мин. ур.: +" + spec.minLevel;
            RedButton btnLvl = new RedButton(lvlLabel) {
                @Override
                protected void onClick() {
                    if (spec.minLevel == null) spec.minLevel = 0;
                    else if (spec.minLevel < 5) spec.minLevel++;
                    else spec.minLevel = null;
                    rebuild();
                }
            };
            btnLvl.setRect(0, y, WIDTH, 15);
            bodyContainer.add(btnLvl);
            y += 17;
        }

        if (SeedFinderV2.TargetSpec.supportsEnchantOrGlyph(spec.category)) {
            String traitTitle = spec.category == SeedFinderV2.ItemCategory.WEAPON ? "Зачарование" : "Глиф";
            RedButton btnTrait = new RedButton(traitTitle + ": " + (spec.enchantOrGlyph.isEmpty() ? "любые" : spec.enchantOrGlyph)) {
                @Override
                protected void onClick() {
                    ShatteredPixelDungeon.scene().addToFront(new WndTextInput(
                            traitTitle, "Введите название эффекта", spec.enchantOrGlyph, 24, false, "OK", "Сброс") {
                        @Override
                        public void onSelect(boolean positive, String text) {
                            spec.enchantOrGlyph = positive ? text.trim() : "";
                            rebuild();
                        }
                    });
                }
            };
            btnTrait.setRect(0, y, WIDTH, 15);
            bodyContainer.add(btnTrait);
            y += 17;
        }

        CheckBox chkAnd = new CheckBox("Требовать все цели (И)") {
            @Override
            public void checked(boolean value) {
                super.checked(value);
                requireAll = value;
            }
        };
        chkAnd.checked(requireAll);
        chkAnd.setRect(0, y, WIDTH, 14);
        bodyContainer.add(chkAnd);
        y += 17;

        RenderedTextBlock status = PixelScene.renderTextBlock("Готово к поиску", 6);
        status.maxWidth(WIDTH);
        status.setPos(0, y);
        bodyContainer.add(status);
        y += status.height() + 4;

        RenderedTextBlock output = PixelScene.renderTextBlock("", 6);
        output.maxWidth(WIDTH);
        output.setPos(0, y + 20);
        bodyContainer.add(output);

        float btnY = y;
        RedButton btnRun = new RedButton("Старт") {
            @Override
            protected void onClick() {
                List<SeedFinderV2.TargetSpec> slice = new ArrayList<>(targets.subList(0, targetCount));
                cancelFlag.set(false);
                status.text("Поиск...");
                new Thread(() -> {
                    HeroClass hc = GamesInProgress.selectedClass != null ? GamesInProgress.selectedClass : HeroClass.WARRIOR;
                    List<SeedFinderV2.MatchRecord> res = SeedFinderV2.searchSeeds(
                            slice, searchDepth, requireAll, 1000, 5, 15000L,
                            hc, SPDSettings.challenges(), cancelFlag,
                            p -> {
                                final String msg = "Проверено: " + p.checked + "/" + p.maxSeeds;
                                ShatteredPixelDungeon.scene().add(new Gizmo() {
                                    boolean done = false;
                                    @Override
                                    public void update() {
                                        if (!done) {
                                            done = true;
                                            status.text(msg);
                                            killAndErase();
                                        }
                                    }
                                });
                            }
                    );
                    StringBuilder sb = new StringBuilder();
                    if (res.isEmpty()) {
                        sb.append("Совпадений не найдено.");
                    } else {
                        for (SeedFinderV2.MatchRecord r : res) {
                            sb.append(r.seedText).append(": ").append(r.details).append("\n");
                        }
                    }
                    ShatteredPixelDungeon.scene().add(new Gizmo() {
                        boolean done = false;
                        @Override
                        public void update() {
                            if (!done) {
                                done = true;
                                output.text(sb.toString());
                                status.text("Найдено: " + res.size());
                                bodyContainer.setSize(WIDTH, output.top() + output.height() + 8);
                                bodyScroll.setSize(WIDTH, bodyScroll.height());
                                killAndErase();
                            }
                        }
                    });
                }, "SeedFinderV2-Search").start();
            }
        };
        btnRun.setRect(0, btnY, WIDTH / 2f - 1, 16);
        bodyContainer.add(btnRun);

        RedButton btnStop = new RedButton("Стоп") {
            @Override
            protected void onClick() {
                cancelFlag.set(true);
                status.text("Остановлено");
            }
        };
        btnStop.setRect(WIDTH / 2f + 1, btnY, WIDTH / 2f - 1, 16);
        bodyContainer.add(btnStop);

        bodyContainer.setSize(WIDTH, output.top() + output.height() + 12);
        bodyScroll.setSize(WIDTH, bodyScroll.height());
        bodyScroll.scrollTo(0, 0);
    }

    private void buildViewTab() {
        float y = 2;

        RedButton btnSeed = new RedButton("Сид: " + (viewSeed.isEmpty() ? "случайный" : viewSeed)) {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().addToFront(new WndTextInput(
                        "Сид", "Введите сид", viewSeed, 20, false, "OK", "Отмена") {
                    @Override
                    public void onSelect(boolean positive, String text) {
                        if (positive) {
                            viewSeed = DungeonSeed.formatText(text);
                            rebuild();
                        }
                    }
                });
            }
        };
        btnSeed.setRect(0, y, WIDTH, 15);
        bodyContainer.add(btnSeed);
        y += 17;

        RedButton btnFloor = new RedButton("Этаж: " + viewDepth) {
            @Override
            protected void onClick() {
                viewDepth = viewDepth >= 26 ? 1 : viewDepth + 1;
                rebuild();
            }
        };
        btnFloor.setRect(0, y, WIDTH / 2f - 1, 15);
        bodyContainer.add(btnFloor);

        RenderedTextBlock lootText = PixelScene.renderTextBlock("", 6);
        lootText.maxWidth(WIDTH);
        lootText.setPos(0, y + 20);
        bodyContainer.add(lootText);

        RedButton btnLoad = new RedButton("Показать") {
            @Override
            protected void onClick() {
                String seedToUse = viewSeed.isEmpty() ? SeedFinderV2.seedToString(DungeonSeed.randomSeed()) : viewSeed;
                new Thread(() -> {
                    HeroClass hc = GamesInProgress.selectedClass != null ? GamesInProgress.selectedClass : HeroClass.WARRIOR;
                    List<SeedFinderV2.LootEntry> entries = SeedFinderV2.inspectFloor(seedToUse, viewDepth, hc, SPDSettings.challenges());
                    StringBuilder sb = new StringBuilder();
                    if (entries.isEmpty()) {
                        sb.append("Предметы на этаже не найдены.");
                    } else {
                        for (SeedFinderV2.LootEntry e : entries) {
                            sb.append("• ").append(e.formatLine()).append("\n");
                        }
                    }
                    ShatteredPixelDungeon.scene().add(new Gizmo() {
                        boolean done = false;
                        @Override
                        public void update() {
                            if (!done) {
                                done = true;
                                lootText.text(sb.toString());
                                bodyContainer.setSize(WIDTH, lootText.top() + lootText.height() + 8);
                                bodyScroll.setSize(WIDTH, bodyScroll.height());
                                killAndErase();
                            }
                        }
                    });
                }, "SeedFinderV2-Inspect").start();
            }
        };
        btnLoad.setRect(WIDTH / 2f + 1, y, WIDTH / 2f - 1, 15);
        bodyContainer.add(btnLoad);

        bodyContainer.setSize(WIDTH, 160);
        bodyScroll.setSize(WIDTH, bodyScroll.height());
        bodyScroll.scrollTo(0, 0);
    }

    @Override
    public void onBackPressed() {
        cancelFlag.set(true);
        super.onBackPressed();
    }
}
