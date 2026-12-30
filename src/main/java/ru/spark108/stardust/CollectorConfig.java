package ru.spark108.stardust;

import ru.spark108.core.ConfigManager;
import ru.spark108.core.ConfigurationSection;

final class CollectorConfig {
    private static final ConfigurationSection SECTION = new ConfigurationSection(StardustMod.CONFIG_ID, "collector")
            .describe("Сборщик звёздной пыли", "Скорость сбора, выход пыли, условия работы и улучшения сборщика.")
            .add("baseCycleSeconds", 10.0, "Длительность цикла",
                    "Сколько реальных секунд длится цикл при эффективности 100 %. Допустимо от 0,1 до 86 400.")
            .add("baseDustPerCycle", 1, "Пыль за цикл",
                    "Сколько единиц пыли даёт цикл без улучшений «Чёрная дыра». От 1 до предельного выхода за цикл.")
            .add("maxDustPerCycle", 16, "Предел пыли за цикл",
                    "Максимальный выход с улучшениями, от 1 до 1728 единиц. Для работы нужна свободная ёмкость под всю партию.")
            .add("maxEfficiencyPercent", 600, "Предел эффективности",
                    "Верхняя граница скорости с учётом высоты, времени суток и ускорителей до поправок на укрытие и погоду. От 1 до 3276 %.")
            .add("baseHeight", 64, "Базовая высота",
                    "Координата Y от 1 до 254, на которой высота даёт 100 % базовой скорости.")
            .add("maxBonusHeight", 192, "Верхняя граница высоты",
                    "Начиная с этой координаты Y подъём выше уже не ускоряет сбор. Значение выше базовой высоты и не больше 255.")
            .add("bottomEfficiencyPercent", 50, "Скорость при Y = 0",
                    "Эффективность на нижней границе мира, от 1 до 100 %. До базовой высоты она плавно растёт до 100 %.")
            .add("topEfficiencyPercent", 230, "Скорость на высоте",
                    "Эффективность на верхней границе высоты и выше, от 100 до 3276 %. От базовой высоты до этой границы скорость растёт плавно.")
            .add("twilightBonusPercent", 25, "Бонус в сумерках",
                    "Сколько процентных пунктов прибавить к скорости на закате и рассвете, с 12 000 по 12 999 и с 23 000 по 23 999 тиков суток.")
            .add("nightBonusPercent", 50, "Бонус ночью",
                    "Сколько процентных пунктов прибавить к скорости с 13 000 по 22 999 тиков суток. Бонус сумерек в это время не действует.")
            .add("caveUpgradesRequired", 1, "Доступ к небу",
                    "Сколько улучшений «Пещерный» нужно для работы без открытого неба. От 0 до 64. При 0 улучшение не требуется.")
            .add("caveEfficiencyPercent", 50, "Скорость под крышей",
                    "Доля скорости, которая сохраняется без доступа к небу, от 1 до 100 %. Действует и в мирах без неба.")
            .add("allWeatherUpgradesRequired", 1, "Работа в непогоду",
                    "Сколько улучшений «Всепогодный» нужно в дождь и грозу. От 0 до 64. При 0 улучшение не требуется.")
            .add("rainEfficiencyPercent", 75, "Скорость в дождь",
                    "Доля скорости, которая сохраняется в дождь без грозы, от 1 до 100 %. Учитывается и под крышей.")
            .add("thunderEfficiencyPercent", 50, "Скорость в грозу",
                    "Доля скорости, которая сохраняется в грозу, от 1 до 100 %. Заменяет поправку на дождь.")
            .add("blackHoleLimit", 5, "Лимит чёрных дыр",
                    "Сколько улучшений «Чёрная дыра» можно установить в сборщик. От 1 до 64.")
            .add("blackHoleDustPerUpgrade", 3, "Пыль за чёрную дыру",
                    "Сколько единиц пыли за цикл добавляет каждая «Чёрная дыра». От 0 до предельного выхода за цикл.")
            .add("baseOutputSlots", 3, "Базовые слоты",
                    "Сколько слотов для пыли доступно даже без улучшений «Хранилище». От 1 до 27.")
            .add("storageLimit", 3, "Лимит хранилищ",
                    "Сколько улучшений «Хранилище» можно установить в сборщик. От 1 до 27.")
            .add("storageSlotsPerUpgrade", 9, "Слоты за хранилище",
                    "От 1 до 27 слотов за улучшение. Число слотов равно большему из двух значений — базовому или сумме от улучшений. Всего до 27.")
            .add("ejectorUpgradesRequired", 1, "Извлечение пыли",
                    "Сколько улучшений «Выталкиватель» нужно, чтобы воронки и трубы забирали пыль с любой стороны. От 0 до 64. При 0 улучшение не требуется.")
            .add("acceleratorLimit", 64, "Лимит ускорителей",
                    "Сколько ускорителей можно установить в сборщик. От 1 до 64.")
            .add("acceleratorBonusPercent", 5.0, "Бонус ускорителя",
                    "Сколько процентных пунктов прибавляет каждый ускоритель. Дробные значения допустимы. Учитывается общий предел эффективности.");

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
