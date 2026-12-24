package ru.spark108.stardust;

import ru.spark108.core.ConfigManager;
import ru.spark108.core.ConfigurationSection;

final class CollectorConfig {
    private static final ConfigurationSection SECTION = new ConfigurationSection(StardustMod.CONFIG_ID, "collector")
            .add("baseCycleSeconds", 10.0)
            .add("baseDustPerCycle", 1)
            .add("maxDustPerCycle", 16)
            .add("maxEfficiencyPercent", 600)
            .add("baseHeight", 64)
            .add("maxBonusHeight", 192)
            .add("bottomEfficiencyPercent", 50)
            .add("topEfficiencyPercent", 230)
            .add("twilightBonusPercent", 25)
            .add("nightBonusPercent", 50)
            .add("caveUpgradesRequired", 1)
            .add("caveEfficiencyPercent", 50)
            .add("allWeatherUpgradesRequired", 1)
            .add("rainEfficiencyPercent", 75)
            .add("thunderEfficiencyPercent", 50)
            .add("blackHoleLimit", 5)
            .add("blackHoleDustPerUpgrade", 3)
            .add("baseOutputSlots", 3)
            .add("storageLimit", 3)
            .add("storageSlotsPerUpgrade", 9)
            .add("ejectorUpgradesRequired", 1)
            .add("acceleratorLimit", 64)
            .add("acceleratorBonusPercent", 5.0);

    // Core разбирает JSON при каждом get. Считываем значения только при загрузке и изменениях.
    private static volatile CollectorConfig current = new CollectorConfig();

    final double cycleNanos = Math.max(0.1, Math.min(86400, SECTION.get("baseCycleSeconds", Double.class))) * 1e9;
    final int maxDustPerCycle = integer("maxDustPerCycle", 1, CollectorTile.OUTPUT_SLOTS * 64);
    final int baseDustPerCycle = integer("baseDustPerCycle", 1, maxDustPerCycle);
    final int maxEfficiencyPercent = integer("maxEfficiencyPercent", 1, Short.MAX_VALUE / 10);
    final int baseHeight = integer("baseHeight", 1, 254);
    final int maxBonusHeight = integer("maxBonusHeight", baseHeight + 1, 255);
    final int bottomEfficiencyPercent = integer("bottomEfficiencyPercent", 1, 100);
    final int topEfficiencyPercent = integer("topEfficiencyPercent", 100, Short.MAX_VALUE / 10);
    final int twilightBonusPercent = integer("twilightBonusPercent", 0, maxEfficiencyPercent);
    final int nightBonusPercent = integer("nightBonusPercent", 0, maxEfficiencyPercent);

    // Ноль в полях Required снимает требование соответствующего улучшения.
    final int caveUpgradesRequired = integer("caveUpgradesRequired", 0, 64);
    final double caveMultiplier = integer("caveEfficiencyPercent", 1, 100) / 100.0;
    final int allWeatherUpgradesRequired = integer("allWeatherUpgradesRequired", 0, 64);
    final double rainMultiplier = integer("rainEfficiencyPercent", 1, 100) / 100.0;
    final double thunderMultiplier = integer("thunderEfficiencyPercent", 1, 100) / 100.0;
    final int blackHoleLimit = integer("blackHoleLimit", 1, 64);
    final int blackHoleDustPerUpgrade = integer("blackHoleDustPerUpgrade", 0, maxDustPerCycle);
    final int baseOutputSlots = integer("baseOutputSlots", 1, CollectorTile.OUTPUT_SLOTS);
    final int storageLimit = integer("storageLimit", 1, CollectorTile.OUTPUT_SLOTS);
    final int storageSlotsPerUpgrade = integer("storageSlotsPerUpgrade", 1, CollectorTile.OUTPUT_SLOTS);
    final int ejectorUpgradesRequired = integer("ejectorUpgradesRequired", 0, 64);
    final int acceleratorLimit = integer("acceleratorLimit", 1, 64);
    final double acceleratorBonusPercent =
            Math.max(0, Math.min(maxEfficiencyPercent, SECTION.get("acceleratorBonusPercent", Double.class)));

    private CollectorConfig() {}

    static void register() {
        ConfigManager.register(SECTION);
        current = new CollectorConfig();
        SECTION.addChangeListener(section -> {
            current = new CollectorConfig();
            UpgradeItem.refreshLimits();
        });
    }

    static CollectorConfig current() {
        return current;
    }

    private static int integer(String key, int min, int max) {
        return Math.max(min, Math.min(max, SECTION.get(key, Integer.class)));
    }
}
