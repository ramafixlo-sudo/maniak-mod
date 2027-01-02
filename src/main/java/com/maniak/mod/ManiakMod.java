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
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = ManiakMod.ID, name = "Maniak", version = "12.0")
@Mod.EventBusSubscriber(modid = ManiakMod.ID)
public class ManiakMod {
    public static final String ID = "maniak";

    @SidedProxy(clientSide = "com.maniak.mod.ClientProxy", serverSide = "com.maniak.mod.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper net;

    @Mod.Instance(ID)
    public static ManiakMod instance;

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
    public static final Block wardrobe = named(new BlockWardrobe(), "wardrobe");
    public static final Block lootSpawn = named(new BlockMarker(true), "loot_spawn");
    public static final Block maniacSpawn = named(new BlockMarker(false), "maniac_spawn");
    public static final Block vent = named(new BlockVent(false), "vent");
    public static final Block ventHidden = named(new BlockVent(true), "vent_hidden");

    public static final Block hook = named(new BlockHook(), "hook");

    public static final Block playerSpawn = named(new BlockPlayerSpawn(), "player_spawn");

    public static final Block ferris = named(new BlockRide(), "ferris_wheel");
    public static final Block coasterRail = named(new BlockCoasterRail(), "coaster_rail");
    public static final Block reader = named(new BlockReader(), "card_reader");
    public static final Block macro = named(new BlockMacro(), "macro_block");
    public static final Item keycard = named(new ItemBoost(), "keycard");

    public static final Block step = named(new BlockStep(), "ferris_step");
    public static final Block neutralSpawn = named(new BlockSpot(BlockSpot.Kind.NEUTRAL), "neutral_spawn");
    public static final Block helipad = named(new BlockSpot(BlockSpot.Kind.HELIPAD), "helipad");
    public static final Block radio = named(new BlockSpot(BlockSpot.Kind.RADIO), "radio");
    public static final Block monitor = named(new BlockMonitor(), "monitor");

    public static final Item sack = named(new ItemBoost(), "sack");
    public static final Item chainsaw = use(ItemUse.Kind.CHAINSAW);
    public static final Item pepper = use(ItemUse.Kind.PEPPER);
    public static final Item gatePlacer = named(new ItemGate(), "gate_placer");
    public static final Item panel = named(new ItemPanel(), "panel");
    public static final Item stunner = named(new ItemStun(), "stunner");
    public static final Item toolbox = named(new ItemBoost(), "toolbox");
    public static final Item hackchip = named(new ItemBoost(), "hackchip");
    public static final Item canister = named(new ItemCanister(), "canister");
    public static final Item bandage = use(ItemUse.Kind.BANDAGE);
    public static final Item medkit = use(ItemUse.Kind.MEDKIT);
    public static final Item cross = use(ItemUse.Kind.CROSS);
    public static final Item phase = use(ItemUse.Kind.PHASE);
    public static final Item scream = use(ItemUse.Kind.SCREAM);
    public static final Item horns = use(ItemUse.Kind.HORNS);
    public static final Item mask = use(ItemUse.Kind.MASK);
    public static final Item backpack = use(ItemUse.Kind.BACKPACK);
    public static final Item headlamp = use(ItemUse.Kind.HEADLAMP);
    public static final Item cleaver = named(new ItemBoost(), "cleaver");
    public static final Item wrench = named(new ItemBoost(), "wrench");
    public static final Item reaper = use(ItemUse.Kind.REAPER);

    public static final BlockTrap bearTrapBlock = trap(BlockTrap.Kind.BEAR), netTrapBlock = trap(BlockTrap.Kind.NET),
            gasTrapBlock = trap(BlockTrap.Kind.GAS), alarmTrapBlock = trap(BlockTrap.Kind.ALARM);
    public static final Item bearTrap = named(new ItemTrap(bearTrapBlock), "bear_trap");
    public static final Item netTrap = named(new ItemTrap(netTrapBlock), "net_trap");
    public static final Item gasTrap = named(new ItemTrap(gasTrapBlock), "gas_trap");
    public static final Item alarmTrap = named(new ItemTrap(alarmTrapBlock), "alarm_trap");

    private static BlockTrap trap(BlockTrap.Kind kind) {
        BlockTrap b = new BlockTrap(kind);
        named(b, kind.name().toLowerCase(java.util.Locale.ROOT) + "_trap");
        return b;
    }

    static Block[] itemBlocks() {
        return new Block[]{generator, computer, locker, lootSpawn, maniacSpawn, vent, ventHidden, wardrobe, hook, playerSpawn, ferris, coasterRail, reader, macro, neutralSpawn, helipad, radio, monitor};
    }

    static Item[] plainItems() {
        return new Item[]{gatePlacer, panel, stunner, toolbox, hackchip, canister, bandage, medkit, cross,
                phase, scream, horns, mask, backpack, headlamp, cleaver, reaper, wrench, sack, chainsaw, pepper, keycard,
                bearTrap, netTrap, gasTrap, alarmTrap};
    }

    private static Item use(ItemUse.Kind kind) {
        return named(new ItemUse(kind), kind.name().toLowerCase(java.util.Locale.ROOT));
    }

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
        net.registerMessage(PacketEffect.Handler.class, PacketEffect.class, 2, Side.CLIENT);
        net.registerMessage(PacketLobby.Handler.class, PacketLobby.class, 3, Side.CLIENT);
        net.registerMessage(PacketMacro.Handler.class, PacketMacro.class, 4, Side.SERVER);
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        GameRegistry.registerTileEntity(TileFerris.class, new ResourceLocation(ID, "ferris"));
        GameRegistry.registerTileEntity(TileMacro.class, new ResourceLocation(ID, "macro"));
        GameRegistry.registerTileEntity(TileMonitor.class, new ResourceLocation(ID, "monitor"));
        GameRegistry.registerTileEntity(TileGate.class, new ResourceLocation(ID, "gate"));
        proxy.preInit();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandTask());
        event.registerServerCommand(new CommandBot());
        event.registerServerCommand(new CommandWins());
        event.registerServerCommand(new CommandReset());
        GameEvents.setup(event.getServer());
    }

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> e) {
        e.getRegistry().registerAll(itemBlocks());
        e.getRegistry().register(gate);
        e.getRegistry().register(step);
        e.getRegistry().registerAll(bearTrapBlock, netTrapBlock, gasTrapBlock, alarmTrapBlock);
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        e.getRegistry().registerAll(plainItems());
        for (Block b : itemBlocks()) {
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
        e.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityBot.class)
                .id(new ResourceLocation(ID, "bot"), 1)
                .name(ID + ".bot")
                .tracker(64, 3, true)
                .build());
        e.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityCollector.class)
                .id(new ResourceLocation(ID, "collector"), 2)
                .name(ID + ".collector")
                .tracker(80, 3, true)
                .egg(0x2a1a14, 0xe0901c)
                .build());
        e.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityHookSeat.class)
                .id(new ResourceLocation(ID, "hook_seat"), 3)
                .name(ID + ".hook_seat")
                .tracker(80, 1, false)
                .build());
        e.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityRide.class)
                .id(new ResourceLocation(ID, "ride"), 4)
                .name(ID + ".ride")
                .tracker(96, 20, false)
                .build());
        e.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityCoaster.class)
                .id(new ResourceLocation(ID, "coaster"), 5)
                .name(ID + ".coaster")
                .tracker(96, 1, false)
                .build());
        e.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityHeli.class)
                .id(new ResourceLocation(ID, "heli"), 6)
                .name(ID + ".heli")
                .tracker(160, 10, false)
                .build());
    }
}
