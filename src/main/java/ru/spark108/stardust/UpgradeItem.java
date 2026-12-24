package ru.spark108.stardust;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;

import java.util.Arrays;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

public final class UpgradeItem extends Item {
    private static final UpgradeFactory FACTORY = new UpgradeFactory();
    public static final UpgradeItem CAVE = FACTORY.create("cave", () -> CollectorConfig.current().caveUpgradesRequired);
    public static final UpgradeItem ALL_WEATHER = FACTORY.create("all_weather", () -> CollectorConfig.current().allWeatherUpgradesRequired);
    public static final UpgradeItem BLACK_HOLE = FACTORY.create("black_hole", () -> CollectorConfig.current().blackHoleLimit);
    public static final UpgradeItem STORAGE = FACTORY.create("storage", () -> CollectorConfig.current().storageLimit);
    public static final UpgradeItem EJECTOR = FACTORY.create("ejector", () -> CollectorConfig.current().ejectorUpgradesRequired);
    public static final UpgradeItem ACCELERATOR = FACTORY.create("accelerator", () -> CollectorConfig.current().acceleratorLimit);

    private static final String CHANNEL = "Stardust|Limits";
    private static FMLEventChannel network;
    private static volatile byte[] localLimits;
    private final IntSupplier limit;

    UpgradeItem(IntSupplier limit) {
        this.limit = limit;
        setMaxStackSize(configuredLimit());
    }

    int configuredLimit() {
        return Math.max(1, Math.min(64, limit.getAsInt()));
    }

    static void registerAll(BiConsumer<String, Item> registerItem) {
        FACTORY.registerAll(registerItem);
        refreshLimits();
        network = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNEL);
        LimitSync sync = new LimitSync();
        network.register(sync);
        FMLCommonHandler.instance().bus().register(sync);
    }

    static void refreshLimits() {
        byte[] limits = FACTORY.configuredLimits();
        if (Arrays.equals(localLimits, limits)) {
            return;
        }
        localLimits = limits;
        FACTORY.applyLimits(limits);
        if (network != null) {
            network.sendToAll(packet());
        }
    }

    private static FMLProxyPacket packet() {
        return new FMLProxyPacket(Unpooled.wrappedBuffer(localLimits), CHANNEL);
    }

    public static final class LimitSync {
        @SubscribeEvent
        public void login(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.player instanceof EntityPlayerMP) {
                network.sendTo(packet(), (EntityPlayerMP) event.player);
            }
        }

        @SubscribeEvent
        public void receive(FMLNetworkEvent.ClientCustomPacketEvent event) {
            ByteBuf data = event.packet.payload();
            if (event.manager.isLocalChannel() || data.readableBytes() != localLimits.length) {
                return;
            }
            byte[] limits = new byte[localLimits.length];
            data.readBytes(limits);
            for (byte limit : limits) {
                if (limit < 1 || limit > 64) {
                    return;
                }
            }
            FACTORY.applyLimits(limits);
        }

        @SubscribeEvent
        public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            FACTORY.applyLimits(localLimits);
        }
    }
}
