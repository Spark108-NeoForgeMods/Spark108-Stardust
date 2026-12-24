package ru.spark108.stardust;

import net.minecraft.nbt.NBTTagCompound;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CollectorCycleTest {
    private static final long SECOND = 1_000_000_000L;

    @Test
    public void heightBonusLevelsOffAt192AndTimeBonusesAreAdditive() {
        assertEquals(0.5, CollectorCycle.baseSpeed(0, 0, 0), 0);
        assertEquals(0.75, CollectorCycle.baseSpeed(32, 0, 0), 0);
        assertEquals(1.0, CollectorCycle.baseSpeed(64, 11999, 0), 0);
        assertEquals(1.65, CollectorCycle.baseSpeed(128, 0, 0), 0);
        assertEquals(2.55, CollectorCycle.baseSpeed(192, 12000, 0), 0);
        assertEquals(2.8, CollectorCycle.baseSpeed(192, 13000, 0), 0);
        assertEquals(2.55, CollectorCycle.baseSpeed(192, 23000, 0), 0);
        assertEquals(2.3, CollectorCycle.baseSpeed(255, 24000, 0), 0);
    }

    @Test
    public void eachAcceleratorAddsFivePercentagePointsUpToSixHundredPercent() {
        for (int n = 0; n <= 64; n++) {
            assertEquals(1.0 + n * 0.05, CollectorCycle.baseSpeed(64, 0, n), 1e-12);
            assertEquals(2.8 + n * 0.05, CollectorCycle.baseSpeed(192, 18000, n), 1e-12);
        }
        assertEquals(5.35, CollectorCycle.baseSpeed(128, 18000, 64), 0);
        assertEquals(6.0, CollectorCycle.baseSpeed(255, 18000, 64), 0);
        assertEquals(6.0, CollectorCycle.baseSpeed(255, 18000, 65), 0);
    }

    @Test
    public void yieldDependsOnElapsedTimeAndNotTickCount() {
        for (int ticksPerSecond : new int[] {1, 5, 10, 15, 20}) {
            CollectorCycle cycle = new CollectorCycle();
            int produced = 0;
            for (int tick = 0; tick <= 60 * ticksPerSecond; tick++) {
                produced += cycle.advance(tick * SECOND / ticksPerSecond, 6.0, 5, 100);
            }
            assertEquals(576, produced);
            assertEquals(0, cycle.progressPercent());
        }
    }

    @Test
    public void blackHolesIncreaseYieldPerCycle() {
        int[] perCycle = {1, 4, 7, 10, 13, 16};
        for (int level = 0; level <= 5; level++) {
            CollectorCycle cycle = new CollectorCycle();
            cycle.advance(0, 1, level, 64);
            assertEquals(0, cycle.advance(9 * SECOND, 1, level, 64));
            assertEquals(90, cycle.progressPercent());
            assertEquals(perCycle[level], CollectorCycle.nextBatch(level));
            assertEquals(2 * perCycle[level], cycle.advance(20 * SECOND, 1, level, 64));
        }
    }

    @Test
    public void previewUsesRemainingWorkAndCurrentUpgradeCount() {
        CollectorCycle cycle = new CollectorCycle();
        cycle.advance(0, 1, 2, 64);
        assertEquals(7, cycle.advance(15 * SECOND, 1, 2, 64));
        assertEquals(7, CollectorCycle.nextBatch(2));
        assertEquals(13, CollectorCycle.nextBatch(4));
        assertEquals(50, cycle.remainingTenths(1));
        assertEquals(34, cycle.remainingTenths(1.5));
        assertEquals(0, cycle.remainingTenths(0));
        assertEquals(16, cycle.advance(20 * SECOND, 1, 5, 64));
        assertEquals(17, cycle.remainingTenths(6));
    }

    @Test
    public void reloadKeepsProgressButDiscardsDowntime() {
        CollectorCycle cycle = new CollectorCycle();
        cycle.advance(0, 1, 2, 64);
        assertEquals(7, cycle.advance(17 * SECOND, 1, 2, 64));
        NBTTagCompound saved = new NBTTagCompound();
        cycle.writeToNBT(saved);

        CollectorCycle restored = new CollectorCycle();
        restored.readFromNBT(saved);
        long restart = 86400 * SECOND;
        assertEquals(0, restored.advance(restart, 1, 2, 64));
        assertEquals(70, restored.progressPercent());
        assertEquals(7, restored.advance(restart + 3 * SECOND, 1, 2, 64));
        restored.resetClock();
        assertEquals(0, restored.advance(2 * restart, 1, 2, 64));
        assertEquals(0, restored.progressPercent());
    }

    @Test
    public void legacyHalfDustIsCreditedOnceWhenProductionResumes() {
        NBTTagCompound saved = new NBTTagCompound();
        saved.setBoolean("HalfDust", true);
        saved.setDouble("WorkNanos", 5 * SECOND);
        CollectorCycle cycle = new CollectorCycle();
        cycle.readFromNBT(saved);
        cycle.advance(0, 1, 1, 0);
        cycle.advance(30 * SECOND, 1, 1, 0);
        cycle.writeToNBT(saved);
        cycle.readFromNBT(saved);
        cycle.advance(60 * SECOND, 1, 1, 64);
        assertEquals(0, cycle.advance(60 * SECOND + SECOND / 4, 1, 1, 64));
        assertEquals(65, cycle.progressPercent());
        cycle.writeToNBT(saved);
        cycle.readFromNBT(saved);
        cycle.advance(90 * SECOND, 1, 1, 64);
        assertEquals(4, cycle.advance(93 * SECOND + SECOND / 2, 1, 1, 64));
        assertEquals(0, cycle.progressPercent());
    }

    @Test
    public void blockedTimeDoesNotAccumulateAndBatchesMustFit() {
        CollectorCycle cycle = new CollectorCycle();
        cycle.advance(0, 1, 5, 64);
        assertEquals(0, cycle.advance(5 * SECOND, 1, 5, 64));
        assertEquals(0, cycle.advance(100 * SECOND, 0, 5, 64));
        assertEquals(0, cycle.advance(200 * SECOND, 1, 5, 15));
        assertEquals(50, cycle.progressPercent());
        assertEquals(16, cycle.advance(205 * SECOND, 1, 5, 16));
        assertEquals(32, cycle.advance(300 * SECOND, 1, 5, 47));
        assertEquals(0, cycle.progressPercent());
    }
}
