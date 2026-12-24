package ru.spark108.stardust;

import net.minecraft.nbt.NBTTagCompound;

final class CollectorCycle {
    // В сохранениях полный цикл равен 10 млрд единиц работы при любой настройке длительности.
    private static final long WORK_PER_CYCLE = 10_000_000_000L;
    private static final long NO_SAMPLE = Long.MIN_VALUE;

    private long lastSample = NO_SAMPLE;
    private double workNanos;
    private boolean legacyHalfDust;

    static double baseSpeed(int height, long worldTime, int accelerators) {
        CollectorConfig config = CollectorConfig.current();
        double heightPercent = height <= config.baseHeight
                ? config.bottomEfficiencyPercent + (100.0 - config.bottomEfficiencyPercent)
                        * Math.max(0, height) / config.baseHeight
                : 100 + (config.topEfficiencyPercent - 100.0)
                        * (Math.min(height, config.maxBonusHeight) - config.baseHeight)
                        / (config.maxBonusHeight - config.baseHeight);
        long time = Math.floorMod(worldTime, 24000L);
        int timeBonus = 0;
        if (time >= 13000 && time < 23000) {
            timeBonus = config.nightBonusPercent;
        } else if (time >= 12000) {
            timeBonus = config.twilightBonusPercent;
        }
        double boost = config.acceleratorBonusPercent * Math.min(accelerators, config.acceleratorLimit);
        return Math.min(config.maxEfficiencyPercent, heightPercent + timeBonus + boost) / 100;
    }

    int progressPercent() {
        return (int) (100 * workNanos / WORK_PER_CYCLE);
    }

    int remainingTenths(double speed) {
        double remaining = (WORK_PER_CYCLE - workNanos) / WORK_PER_CYCLE;
        return speed > 0 ? (int) Math.ceil(remaining * CollectorConfig.current().cycleNanos / (speed * 1e8)) : 0;
    }

    static int nextBatch(int blackHoles) {
        CollectorConfig config = CollectorConfig.current();
        int extra = config.blackHoleDustPerUpgrade * Math.min(blackHoles, config.blackHoleLimit);
        return Math.min(config.maxDustPerCycle, config.baseDustPerCycle + extra);
    }

    int advance(long now, double speed, int blackHoles, int space) {
        long elapsed = lastSample == NO_SAMPLE ? 0 : now - lastSample;
        lastSample = now;
        if (elapsed <= 0 || speed <= 0) {
            return 0;
        }

        int batch = nextBatch(blackHoles);
        int capacity = space / batch;
        if (capacity == 0) {
            return 0;
        }

        // Остаток из старого сохранения засчитывается один раз, когда партия помещается.
        if (legacyHalfDust) {
            workNanos += 0.5 * WORK_PER_CYCLE / batch;
            legacyHalfDust = false;
        }
        workNanos += elapsed * speed * (WORK_PER_CYCLE / CollectorConfig.current().cycleNanos);
        int completed = Math.min(capacity, (int) (workNanos / WORK_PER_CYCLE));
        // Пока следующая партия не помещается, работа не накапливается.
        workNanos = completed == capacity ? 0 : workNanos - completed * WORK_PER_CYCLE;
        return completed * batch;
    }

    void resetClock() {
        lastSample = NO_SAMPLE;
    }

    void readFromNBT(NBTTagCompound tag) {
        resetClock();
        double saved = tag.getDouble("WorkNanos");
        workNanos = saved >= 0 && saved < WORK_PER_CYCLE ? saved : 0;
        legacyHalfDust = tag.getBoolean("HalfDust");
    }

    void writeToNBT(NBTTagCompound tag) {
        tag.setDouble("WorkNanos", workNanos);
        if (legacyHalfDust) {
            tag.setBoolean("HalfDust", true);
        } else {
            tag.removeTag("HalfDust");
        }
    }
}
