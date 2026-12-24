package ru.spark108.stardust;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class UpgradeFactoryTest {
    @Test
    public void declarationsDriveRegistrationAndLimitUpdatesInTheSameOrder() {
        UpgradeFactory factory = new UpgradeFactory();
        AtomicInteger limit = new AtomicInteger(3);
        UpgradeItem fixed = factory.create("fixed", 8);
        UpgradeItem adjustable = factory.create("adjustable", limit::get);

        Map<String, Item> registered = new LinkedHashMap<>();
        factory.registerAll(registered::put);
        assertEquals(Arrays.asList("upgrade_fixed", "upgrade_adjustable"), new ArrayList<>(registered.keySet()));
        assertSame(fixed, registered.get("upgrade_fixed"));
        assertSame(adjustable, registered.get("upgrade_adjustable"));
        assertArrayEquals(new byte[] {8, 3}, factory.configuredLimits());

        ItemStack existing = new ItemStack(adjustable, 3);
        limit.set(0);
        factory.applyLimits(factory.configuredLimits());
        assertEquals(1, existing.getMaxStackSize());
        assertEquals(3, existing.stackSize);
        assertEquals(8, new ItemStack(fixed).getMaxStackSize());
    }

    @Test(expected = IllegalArgumentException.class)
    public void duplicateNamesAreRejected() {
        UpgradeFactory factory = new UpgradeFactory();
        factory.create("duplicate", 1);
        factory.create("duplicate", 2);
    }
}
