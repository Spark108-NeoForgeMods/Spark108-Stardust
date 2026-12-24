package ru.spark108.stardust;

import net.minecraft.item.Item;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

final class UpgradeFactory {
    // Порядок объявлений задаёт порядок предметов на вкладке и лимитов в пакете.
    private final Map<String, UpgradeItem> items = new LinkedHashMap<>();

    UpgradeItem create(String name, int limit) {
        return create(name, () -> limit);
    }

    UpgradeItem create(String name, IntSupplier limit) {
        String id = "upgrade_" + name;
        UpgradeItem item = new UpgradeItem(limit);
        if (items.putIfAbsent(id, item) != null) {
            throw new IllegalArgumentException("Duplicate upgrade: " + id);
        }
        return item;
    }

    void registerAll(BiConsumer<String, Item> registerItem) {
        items.forEach(registerItem);
    }

    byte[] configuredLimits() {
        byte[] limits = new byte[items.size()];
        int index = 0;
        for (UpgradeItem item : items.values()) {
            limits[index++] = (byte) item.configuredLimit();
        }
        return limits;
    }

    void applyLimits(byte[] limits) {
        int index = 0;
        for (UpgradeItem item : items.values()) {
            item.setMaxStackSize(limits[index++]);
        }
    }
}
