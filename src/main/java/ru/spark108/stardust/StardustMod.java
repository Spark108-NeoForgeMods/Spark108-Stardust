package ru.spark108.stardust;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import ru.spark108.core.ConfigManager;
import ru.spark108.core.ConfigurationSection;

@Mod(modid = StardustMod.ID, name = "[Spark108] Stardust", version = "@VERSION@",
        dependencies = "required-after:spark108core@[1.5,)")
public class StardustMod {
    public static final String ID = "spark108stardust";
    static final String CONFIG_ID = "stardust";

    @Mod.Instance(ID)
    public static StardustMod instance;

    public static Item stardust;

    private Block collector;
    private final CreativeTabs stardustTab = new CreativeTabs(ID) {
        @Override
        @SideOnly(Side.CLIENT)
        public Item getTabIconItem() {
            return Item.getItemFromBlock(collector);
        }
    };

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ConfigManager.register(new ConfigurationSection(CONFIG_ID)
                .describe("Звёздная пыль", "Общие настройки Stardust. Параметры сборщика находятся в файле collector.json."));
        CollectorConfig.register();

        collector = new StardustCollectorBlock().setCreativeTab(stardustTab);
        GameRegistry.registerBlock(collector, StardustCollectorBlock.ID);
        GameRegistry.registerTileEntity(CollectorTile.class, ID + ":" + StardustCollectorBlock.ID);

        stardust = new Item();
        registerItem("stardust", stardust);
        registerItem("neutron_star_shard", new Item());
        UpgradeItem.registerAll(this::registerItem);

        NetworkRegistry.INSTANCE.registerGuiHandler(this, new StardustGuiHandler());
    }

    private void registerItem(String name, Item item) {
        item.setUnlocalizedName(ID + "." + name)
                .setTextureName(ID + ":" + name)
                .setCreativeTab(stardustTab);
        GameRegistry.registerItem(item, name);
    }
}
