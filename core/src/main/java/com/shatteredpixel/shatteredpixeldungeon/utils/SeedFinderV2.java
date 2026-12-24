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

package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Clean-slate seed inspector and multi-target seed finder for Shattered Pixel Dungeon.
 */
public class SeedFinderV2 {

    public enum ItemCategory {
        ANY("Любой"),
        WEAPON("Оружие"),
        ARMOR("Броня"),
        RING("Кольцо"),
        WAND("Палочка"),
        ARTIFACT("Артефакт"),
        POTION("Зелье"),
        SCROLL("Свиток");

        public final String labelRu;

        ItemCategory(String labelRu) {
            this.labelRu = labelRu;
        }
    }

    public static class TargetSpec {
        public ItemCategory category = ItemCategory.ANY;
        public String nameFilter = "";
        public Integer minLevel = null;       // applicable to Weapon, Armor, Ring, Wand
        public String enchantOrGlyph = "";    // applicable to Weapon (enchantment) or Armor (glyph)
        public boolean allowCursed = true;

        public boolean isActive() {
            return category != ItemCategory.ANY
                    || (nameFilter != null && !nameFilter.trim().isEmpty())
                    || minLevel != null
                    || (enchantOrGlyph != null && !enchantOrGlyph.trim().isEmpty());
        }

        public static boolean supportsLevel(ItemCategory cat) {
            return cat == ItemCategory.WEAPON || cat == ItemCategory.ARMOR || cat == ItemCategory.RING || cat == ItemCategory.WAND;
        }

        public static boolean supportsEnchantOrGlyph(ItemCategory cat) {
            return cat == ItemCategory.WEAPON || cat == ItemCategory.ARMOR;
        }
    }

    public static class LootEntry {
        public final int depth;
        public final String locationType;
        public final String itemName;
        public final int level;
        public final String trait;
        public final boolean cursed;
        public final int quantity;
        public final Item rawItem;

        public LootEntry(int depth, String locationType, String itemName, int level, String trait, boolean cursed, int quantity, Item rawItem) {
            this.depth = depth;
            this.locationType = locationType;
            this.itemName = itemName;
            this.level = level;
            this.trait = trait;
            this.cursed = cursed;
            this.quantity = quantity;
            this.rawItem = rawItem;
        }

        public String formatLine() {
            StringBuilder sb = new StringBuilder();
            sb.append(itemName);
            if (level != 0) {
                sb.append(level > 0 ? " +" + level : " " + level);
            }
            if (trait != null && !trait.isEmpty()) {
                sb.append(" [").append(trait).append("]");
            }
            if (quantity > 1) {
                sb.append(" x").append(quantity);
            }
            sb.append(" — ").append(locationType);
            if (cursed) {
                sb.append(" (проклято)");
            }
            return sb.toString();
        }
    }

    public static class SearchProgress {
        public final int checked;
        public final int maxSeeds;
        public final long elapsedMs;

        public SearchProgress(int checked, int maxSeeds, long elapsedMs) {
            this.checked = checked;
            this.maxSeeds = maxSeeds;
            this.elapsedMs = elapsedMs;
        }
    }

    public interface ProgressListener {
        void onProgress(SearchProgress progress);
    }

    public static class MatchRecord {
        public final String seedText;
        public final String details;

        public MatchRecord(String seedText, String details) {
            this.seedText = seedText;
            this.details = details;
        }
    }

    public static String seedToString(long seed) {
        return Long.toString(seed);
    }

    public static long parseSeed(String seedText) {
        if (seedText == null) return -1L;
        String formatted = DungeonSeed.formatText(seedText);
        long parsed = DungeonSeed.convertFromText(formatted);
        if (parsed != -1L) return parsed;
        try {
            return Long.parseLong(seedText.trim());
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }

    public static List<LootEntry> inspectFloor(String seedText, int depth, HeroClass heroClass, int challenges) {
        List<LootEntry> result = new ArrayList<>();
        long seed = parseSeed(seedText);
        if (seed == -1L) {
            return result;
        }

        long prevSeed = Dungeon.seed;
        int prevChallenges = Dungeon.challenges;
        int prevDepth = Dungeon.depth;

        try {
            Dungeon.seed = seed;
            Dungeon.challenges = challenges;
            Dungeon.depth = Math.max(1, depth);

            Level level = Dungeon.newLevel();
            if (level != null && level.heaps != null) {
                for (Heap heap : level.heaps.valueList()) {
                    if (heap == null || heap.isEmpty()) continue;
                    String loc = mapHeapLocation(heap.type);
                    for (Item item : heap.items) {
                        if (item == null) continue;
                        result.add(toLootEntry(Dungeon.depth, loc, item));
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            Dungeon.seed = prevSeed;
            Dungeon.challenges = prevChallenges;
            Dungeon.depth = prevDepth;
        }
        return result;
    }

    public static List<MatchRecord> searchSeeds(
            List<TargetSpec> targets,
            int maxDepth,
            boolean requireAll,
            int maxSeeds,
            int maxMatches,
            long timeoutMs,
            HeroClass heroClass,
            int challenges,
            AtomicBoolean cancelFlag,
            ProgressListener listener
    ) {
        List<MatchRecord> matches = new ArrayList<>();
        List<TargetSpec> activeTargets = new ArrayList<>();
        if (targets != null) {
            for (TargetSpec t : targets) {
                if (t != null && t.isActive()) {
                    activeTargets.add(t);
                    if (activeTargets.size() >= 3) break;
                }
            }
        }
        if (activeTargets.isEmpty()) {
            return matches;
        }

        int clampedDepth = Math.max(1, Math.min(30, maxDepth));
        long start = System.currentTimeMillis();
        int checked = 0;

        long prevSeed = Dungeon.seed;
        int prevChallenges = Dungeon.challenges;
        int prevDepth = Dungeon.depth;

        try {
            for (int i = 0; i < maxSeeds; i++) {
                if (cancelFlag != null && cancelFlag.get()) break;
                if (timeoutMs > 0 && (System.currentTimeMillis() - start) >= timeoutMs) break;

                long candidate = DungeonSeed.randomSeed();
                String candidateText = seedToString(candidate);
                checked++;

                boolean[] hitFlags = new boolean[activeTargets.size()];
                List<String> hitDescriptions = new ArrayList<>();

                Dungeon.seed = candidate;
                Dungeon.challenges = challenges;

                for (int d = 1; d <= clampedDepth; d++) {
                    Dungeon.depth = d;
                    Level level = Dungeon.newLevel();
                    if (level == null || level.heaps == null) continue;

                    for (Heap heap : level.heaps.valueList()) {
                        if (heap == null || heap.isEmpty()) continue;
                        String loc = mapHeapLocation(heap.type);
                        for (Item item : heap.items) {
                            if (item == null) continue;
                            LootEntry entry = toLootEntry(d, loc, item);
                            for (int idx = 0; idx < activeTargets.size(); idx++) {
                                if (matchesSpec(entry, activeTargets.get(idx))) {
                                    hitFlags[idx] = true;
                                    hitDescriptions.add("эт." + d + " " + entry.itemName + " (" + loc + ")");
                                }
                            }
                        }
                    }

                    if (allTrue(hitFlags)) break;
                }

                boolean matched = requireAll ? allTrue(hitFlags) : anyTrue(hitFlags);
                if (matched) {
                    matches.add(new MatchRecord(candidateText, String.join(", ", hitDescriptions)));
                    if (matches.size() >= maxMatches) break;
                }

                if (listener != null && (checked % 20 == 0 || i == maxSeeds - 1)) {
                    listener.onProgress(new SearchProgress(checked, maxSeeds, System.currentTimeMillis() - start));
                }
            }
        } catch (Throwable ignored) {
        } finally {
            Dungeon.seed = prevSeed;
            Dungeon.challenges = prevChallenges;
            Dungeon.depth = prevDepth;
        }
        return matches;
    }

    private static boolean matchesSpec(LootEntry entry, TargetSpec spec) {
        if (!spec.allowCursed && entry.cursed) return false;

        if (spec.category != ItemCategory.ANY && categoryOf(entry.rawItem) != spec.category) {
            return false;
        }

        if (spec.nameFilter != null && !spec.nameFilter.trim().isEmpty()) {
            String needle = spec.nameFilter.trim().toLowerCase(Locale.ROOT);
            String clsName = entry.rawItem.getClass().getSimpleName().toLowerCase(Locale.ROOT);
            String dispName = entry.itemName.toLowerCase(Locale.ROOT);
            if (!clsName.contains(needle) && !dispName.contains(needle)) {
                return false;
            }
        }

        if (spec.minLevel != null && TargetSpec.supportsLevel(spec.category)) {
            if (entry.level < spec.minLevel) return false;
        }

        if (spec.enchantOrGlyph != null && !spec.enchantOrGlyph.trim().isEmpty() && TargetSpec.supportsEnchantOrGlyph(spec.category)) {
            String traitNeedle = spec.enchantOrGlyph.trim().toLowerCase(Locale.ROOT);
            if (entry.trait == null || !entry.trait.toLowerCase(Locale.ROOT).contains(traitNeedle)) {
                return false;
            }
        }

        return true;
    }

    private static ItemCategory categoryOf(Item item) {
        if (item instanceof Weapon) return ItemCategory.WEAPON;
        if (item instanceof Armor) return ItemCategory.ARMOR;
        if (item instanceof Ring) return ItemCategory.RING;
        if (item instanceof Wand) return ItemCategory.WAND;
        if (item instanceof Artifact) return ItemCategory.ARTIFACT;
        if (item instanceof Potion) return ItemCategory.POTION;
        if (item instanceof Scroll) return ItemCategory.SCROLL;
        return ItemCategory.ANY;
    }

    private static LootEntry toLootEntry(int depth, String locationType, Item item) {
        String name = item.name();
        if (name == null || name.isEmpty()) {
            name = item.getClass().getSimpleName();
        }
        String trait = "";
        if (item instanceof Weapon) {
            Weapon w = (Weapon) item;
            if (w.enchantment != null) {
                trait = w.enchantment.getClass().getSimpleName();
            }
        } else if (item instanceof Armor) {
            Armor a = (Armor) item;
            if (a.glyph != null) {
                trait = a.glyph.getClass().getSimpleName();
            }
        }
        return new LootEntry(depth, locationType, name, item.level(), trait, item.cursed, item.quantity(), item);
    }

    private static String mapHeapLocation(Heap.Type type) {
        if (type == null) return "Пол";
        String name = type.name();
        if ("CHEST".equals(name)) return "Сундук";
        if ("LOCKED_CHEST".equals(name)) return "Запертый сундук";
        if ("CRYSTAL_CHEST".equals(name)) return "Кристальный сундук";
        if ("TOMB".equals(name) || "TOMBS".equals(name)) return "Саркофаг";
        if ("SKELETON".equals(name)) return "Кости";
        if ("REMAINS".equals(name)) return "Останки";
        if ("MIMIC".equals(name) || "STATUE_MIMIC".equals(name) || "EBONY_MIMIC".equals(name)) return "Мимик";
        if ("FOR_SALE".equals(name)) return "Магазин";
        return "Пол";
    }

    private static boolean allTrue(boolean[] arr) {
        for (boolean b : arr) if (!b) return false;
        return true;
    }

    private static boolean anyTrue(boolean[] arr) {
        for (boolean b : arr) if (b) return true;
        return false;
    }
}
