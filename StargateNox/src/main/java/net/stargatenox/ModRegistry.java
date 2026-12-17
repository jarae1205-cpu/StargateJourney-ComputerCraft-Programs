package net.stargatenox;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.stargatenox.compat.jsg.JsgCompat;
import net.stargatenox.compat.jsg.JsgNox;

public final class ModRegistry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "stargatenox");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "stargatenox");
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "stargatenox");
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "stargatenox");
    private static final Map<GateType, RegistryObject<Block>> GATE_BLOCKS = new EnumMap<>(GateType.class);
    private static final Map<GateType, RegistryObject<Item>> GATE_ITEMS = new EnumMap<>(GateType.class);
    public static final RegistryObject<Block> NOX_STARGATE = gate("nox_stargate", GateType.NOX, MapColor.COLOR_GREEN);
    public static final RegistryObject<Block> MILKY_WAY_STARGATE = gate(GateType.MILKY_WAY.blockId(), GateType.MILKY_WAY, MapColor.COLOR_GRAY);
    public static final RegistryObject<Block> MOVIE_STARGATE = gate(GateType.MOVIE.blockId(), GateType.MOVIE, MapColor.COLOR_BROWN);
    public static final RegistryObject<Block> PEGASUS_STARGATE = gate(GateType.PEGASUS.blockId(), GateType.PEGASUS, MapColor.COLOR_LIGHT_BLUE);
    public static final RegistryObject<Block> ORI_STARGATE = gate(GateType.ORI.blockId(), GateType.ORI, MapColor.COLOR_BLACK);
    public static final RegistryObject<Block> UNIVERSE_STARGATE = gate(GateType.UNIVERSE.blockId(), GateType.UNIVERSE, MapColor.DEEPSLATE);
    public static final RegistryObject<Block> TOLLAN_STARGATE = gate(GateType.TOLLAN.blockId(), GateType.TOLLAN, MapColor.QUARTZ);
    public static final RegistryObject<Block> INFINITY_STARGATE = gate(GateType.INFINITY.blockId(), GateType.INFINITY, MapColor.COLOR_LIGHT_GRAY);
    public static final RegistryObject<Block> GATE_PART = BLOCKS.register(
        "gate_part",
        () -> new GatePartBlock(Properties.of().mapColor(MapColor.STONE).strength(4.0F, 1200.0F).sound(SoundType.NETHERITE_BLOCK).noOcclusion().noLootTable())
    );
    public static final RegistryObject<Block> IRIS_BLOCK = BLOCKS.register(
        "iris_block",
        () -> new IrisBlock(
                Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)
                    .isViewBlocking((s, l, p) -> false)
            )
    );
    public static final RegistryObject<Block> DHD = BLOCKS.register(
        "dhd", () -> new DhdBlock(Properties.of().mapColor(MapColor.STONE).strength(3.0F, 600.0F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 5))
    );
    public static final RegistryObject<Block> CARTER_DHD = BLOCKS.register(
        "carter_dhd",
        () -> new DhdBlock(Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 600.0F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 6))
    );
    public static final RegistryObject<Block> CURVED_DHD = BLOCKS.register(
        "curved_dhd",
        () -> new CurvedDhdBlock(Properties.of().mapColor(MapColor.STONE).strength(3.0F, 600.0F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 4))
    );
    public static final RegistryObject<Block> MOVIE_DHD = dhd("movie_dhd", MapColor.COLOR_BROWN, 5);
    public static final RegistryObject<Block> PEGASUS_DHD = dhd("pegasus_dhd", MapColor.COLOR_LIGHT_BLUE, 7);
    public static final RegistryObject<Block> ORI_DHD = dhd("ori_dhd", MapColor.COLOR_BLACK, 7);
    public static final RegistryObject<Block> UNIVERSE_DHD = dhd("universe_dhd", MapColor.DEEPSLATE, 5);
    public static final RegistryObject<Block> TOLLAN_DHD = dhd("tollan_dhd", MapColor.QUARTZ, 7);
    public static final RegistryObject<Block> INFINITY_DHD = dhd("infinity_dhd", MapColor.COLOR_LIGHT_GRAY, 6);
    public static final RegistryObject<Item> NOX_STARGATE_ITEM = gateItem("nox_stargate", GateType.NOX, NOX_STARGATE);
    public static final RegistryObject<Item> MILKY_WAY_STARGATE_ITEM = gateItem(GateType.MILKY_WAY.blockId(), GateType.MILKY_WAY, MILKY_WAY_STARGATE);
    public static final RegistryObject<Item> MOVIE_STARGATE_ITEM = gateItem(GateType.MOVIE.blockId(), GateType.MOVIE, MOVIE_STARGATE);
    public static final RegistryObject<Item> PEGASUS_STARGATE_ITEM = gateItem(GateType.PEGASUS.blockId(), GateType.PEGASUS, PEGASUS_STARGATE);
    public static final RegistryObject<Item> ORI_STARGATE_ITEM = gateItem(GateType.ORI.blockId(), GateType.ORI, ORI_STARGATE);
    public static final RegistryObject<Item> UNIVERSE_STARGATE_ITEM = gateItem(GateType.UNIVERSE.blockId(), GateType.UNIVERSE, UNIVERSE_STARGATE);
    public static final RegistryObject<Item> TOLLAN_STARGATE_ITEM = gateItem(GateType.TOLLAN.blockId(), GateType.TOLLAN, TOLLAN_STARGATE);
    public static final RegistryObject<Item> INFINITY_STARGATE_ITEM = gateItem(GateType.INFINITY.blockId(), GateType.INFINITY, INFINITY_STARGATE);
    public static final RegistryObject<Item> DHD_ITEM = ITEMS.register(
        "dhd", () -> new BlockItem((Block)DHD.get(), new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.RARE))
    );
    public static final RegistryObject<Item> CARTER_DHD_ITEM = ITEMS.register(
        "carter_dhd", () -> new BlockItem((Block)CARTER_DHD.get(), new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.RARE))
    );
    public static final RegistryObject<Item> CURVED_DHD_ITEM = ITEMS.register(
        "curved_dhd", () -> new BlockItem((Block)CURVED_DHD.get(), new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.RARE))
    );
    public static final RegistryObject<Item> MOVIE_DHD_ITEM = dhdItem("movie_dhd", MOVIE_DHD);
    public static final RegistryObject<Item> PEGASUS_DHD_ITEM = dhdItem("pegasus_dhd", PEGASUS_DHD);
    public static final RegistryObject<Item> ORI_DHD_ITEM = dhdItem("ori_dhd", ORI_DHD);
    public static final RegistryObject<Item> UNIVERSE_DHD_ITEM = dhdItem("universe_dhd", UNIVERSE_DHD);
    public static final RegistryObject<Item> TOLLAN_DHD_ITEM = dhdItem("tollan_dhd", TOLLAN_DHD);
    public static final RegistryObject<Item> INFINITY_DHD_ITEM = dhdItem("infinity_dhd", INFINITY_DHD);
    public static final RegistryObject<Item> IRIS = ITEMS.register(
        "iris",
        () -> new TooltipItem(
                new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.RARE),
                "Right-click a Stargate to fit it.",
                "Open and close it from the DHD or a computer."
            )
    );
    public static final RegistryObject<Item> NOX_GATE_DAIS = ITEMS.register(
        "nox_gate_dais", () -> new NoxDaisItem(new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.EPIC))
    );
    public static final RegistryObject<Item> GATE_ROW = ITEMS.register(
        "gate_row", () -> new GateRowItem(new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.EPIC))
    );
    public static final Map<RampStyle, RegistryObject<Item>> RAMP_ITEMS = new LinkedHashMap<>();
    public static final RegistryObject<BlockEntityType<StargateBlockEntity>> STARGATE_BE;
    public static final RegistryObject<BlockEntityType<CurvedDhdBlockEntity>> CURVED_DHD_BE;
    public static final RegistryObject<CreativeModeTab> TAB;

    private ModRegistry() {
    }

    private static RegistryObject<Block> gate(String id, GateType type, MapColor color) {
        RegistryObject<Block> block = BLOCKS.register(
            id, () -> new StargateBlock(Properties.of().mapColor(color).strength(4.0F, 1200.0F).sound(SoundType.NETHERITE_BLOCK).noOcclusion(), type)
        );
        GATE_BLOCKS.put(type, block);
        return block;
    }

    private static RegistryObject<Item> gateItem(String id, GateType type, RegistryObject<Block> block) {
        RegistryObject<Item> item = ITEMS.register(
            id, () -> new BlockItem((Block)block.get(), new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.EPIC))
        );
        GATE_ITEMS.put(type, item);
        return item;
    }

    private static RegistryObject<Block> dhd(String id, MapColor color, int light) {
        return BLOCKS.register(
            id,
            () -> new DhdBlock(Properties.of().mapColor(color).strength(3.0F, 600.0F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> light))
        );
    }

    private static RegistryObject<Item> dhdItem(String id, RegistryObject<Block> block) {
        return ITEMS.register(id, () -> new BlockItem((Block)block.get(), new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    }

    public static Block gateBlock(GateType type) {
        return (Block)GATE_BLOCKS.get(type).get();
    }

    public static Item gateItem(GateType type) {
        return (Item)GATE_ITEMS.get(type).get();
    }

    /** The DHD that goes with a gate: in the gate row, and on a ramp built in creative. */
    public static Block dhdFor(GateType type) {
        return switch (type) {
            case MOVIE -> (Block)MOVIE_DHD.get();
            case PEGASUS -> (Block)PEGASUS_DHD.get();
            case ORI -> (Block)ORI_DHD.get();
            case UNIVERSE -> (Block)UNIVERSE_DHD.get();
            case TOLLAN -> (Block)TOLLAN_DHD.get();
            case INFINITY -> (Block)INFINITY_DHD.get();
            default -> (Block)DHD.get();
        };
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
    }

    static {
        for (RampStyle style : RampStyle.all()) {
            RAMP_ITEMS.put(
                style,
                ITEMS.register(
                    "gate_ramp_" + style.id, () -> new GateRampItem(new net.minecraft.world.item.Item.Properties().stacksTo(16).rarity(Rarity.RARE), style)
                )
            );
        }

        STARGATE_BE = BLOCK_ENTITIES.register(
            "stargate", () -> Builder.of(StargateBlockEntity::new, GATE_BLOCKS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null)
        );
        CURVED_DHD_BE = BLOCK_ENTITIES.register("curved_dhd", () -> Builder.of(CurvedDhdBlockEntity::new, new Block[]{(Block)CURVED_DHD.get()}).build(null));
        TAB = TABS.register(
            "main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.stargatenox"))
                    .icon(() -> new ItemStack((ItemLike)NOX_STARGATE_ITEM.get()))
                    .displayItems((params, out) -> {
                        for (RegistryObject<Item> gate : GATE_ITEMS.values()) {
                            out.accept((ItemLike)gate.get());
                        }

                        out.accept((ItemLike)DHD_ITEM.get());
                        out.accept((ItemLike)CARTER_DHD_ITEM.get());
                        out.accept((ItemLike)CURVED_DHD_ITEM.get());
                        out.accept((ItemLike)MOVIE_DHD_ITEM.get());
                        out.accept((ItemLike)PEGASUS_DHD_ITEM.get());
                        out.accept((ItemLike)ORI_DHD_ITEM.get());
                        out.accept((ItemLike)UNIVERSE_DHD_ITEM.get());
                        out.accept((ItemLike)TOLLAN_DHD_ITEM.get());
                        out.accept((ItemLike)INFINITY_DHD_ITEM.get());
                        out.accept((ItemLike)IRIS.get());
                        out.accept((ItemLike)NOX_GATE_DAIS.get());
                        out.accept((ItemLike)GATE_ROW.get());

                        for (RegistryObject<Item> ramp : RAMP_ITEMS.values()) {
                            out.accept((ItemLike)ramp.get());
                        }

                        if (JsgCompat.LOADED) {
                            JsgNox.addTabItems(out);
                        }
                    })
                    .build()
        );
    }
}
