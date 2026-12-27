package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = ManiakMod.ID, name = "Maniak", version = "1.0")
@Mod.EventBusSubscriber(modid = ManiakMod.ID)
public class ManiakMod {
    public static final String ID = "maniak";

    @SidedProxy(clientSide = "com.maniak.mod.ClientProxy", serverSide = "com.maniak.mod.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper net;

    public static final CreativeTabs TAB = new CreativeTabs(ID) {
        @Override
        public ItemStack getTabIconItem() {
            return new ItemStack(panel);
        }
    };

    public static final Block generator = named(new BlockMachine(false), "generator");
    public static final Block computer = named(new BlockMachine(true), "computer");
    public static final Block locker = named(new BlockLocker(), "locker");
    public static final Block gate = named(new BlockGate(), "gate");

    public static final Item gatePlacer = named(new ItemGate(), "gate_placer");
    public static final Item panel = named(new ItemPanel(), "panel");
    public static final Item stunner = named(new ItemStun(), "stunner");
    public static final Item toolbox = named(new ItemBoost(), "toolbox");
    public static final Item hackchip = named(new ItemBoost(), "hackchip");

    private static Block named(Block b, String name) {
        return b.setRegistryName(ID, name).setUnlocalizedName(ID + "." + name).setCreativeTab(TAB);
    }

    private static Item named(Item i, String name) {
        return i.setRegistryName(ID, name).setUnlocalizedName(ID + "." + name).setCreativeTab(TAB);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        net = NetworkRegistry.INSTANCE.newSimpleChannel(ID);
        net.registerMessage(PacketState.Handler.class, PacketState.class, 0, Side.CLIENT);
        net.registerMessage(PacketAction.Handler.class, PacketAction.class, 1, Side.SERVER);
        proxy.preInit();
    }

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> e) {
        e.getRegistry().registerAll(generator, computer, locker, gate);
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        e.getRegistry().registerAll(gatePlacer, panel, stunner, toolbox, hackchip);
        for (Block b : new Block[]{generator, computer, locker}) {
            e.getRegistry().register(new ItemBlock(b).setRegistryName(b.getRegistryName()));
        }
    }

    @SubscribeEvent
    public static void entities(RegistryEvent.Register<EntityEntry> e) {
        e.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntitySeat.class)
                .id(new ResourceLocation(ID, "seat"), 0)
                .name(ID + ".seat")
                .tracker(64, 1, false)
                .build());
    }
}
