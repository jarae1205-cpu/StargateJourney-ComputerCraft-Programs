package net.stargatenox.compat.jsg;

import dev.tauri.jsg.api.item.IDHDPartItem;
import dev.tauri.jsg.client.renderer.blockentity.stargate.StargateMilkyWayRenderer;
import dev.tauri.jsg.common.block.dialhomedevice.DHDAbstractBlock;
import dev.tauri.jsg.common.blockentity.dialhomedevice.DHDAbstractBE;
import dev.tauri.jsg.common.blockentity.stargate.StargateAbstractBaseBE;
import dev.tauri.jsg.common.registry.JSGBlocks;
import dev.tauri.jsgcore.common.blockstate.JSGProperties;
import java.util.EnumMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.stargatenox.NoxDaisItem;
import net.stargatenox.StargateNox;
import org.jetbrains.annotations.Nullable;

public final class JsgNox {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "stargatenox");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "stargatenox");
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "stargatenox");
    private static final Map<JsgLook, RegistryObject<Block>> BASES = new EnumMap<>(JsgLook.class);
    private static final Map<JsgLook, RegistryObject<Block>> RINGS = new EnumMap<>(JsgLook.class);
    private static final Map<JsgLook, RegistryObject<Block>> CHEVRONS = new EnumMap<>(JsgLook.class);
    private static final Map<JsgLook, RegistryObject<Item>> BASE_ITEMS = new EnumMap<>(JsgLook.class);
    private static final Map<JsgLook, RegistryObject<Item>> RING_ITEMS = new EnumMap<>(JsgLook.class);
    private static final Map<JsgLook, RegistryObject<Item>> CHEVRON_ITEMS = new EnumMap<>(JsgLook.class);
    public static final RegistryObject<Item> DAIS_ITEM;
    public static final RegistryObject<BlockEntityType<JsgNoxBaseBE>> BASE_BE;
    public static final RegistryObject<BlockEntityType<JsgNoxMemberBE>> MEMBER_BE;

    private JsgNox() {
    }

    public static Block base(JsgLook var0) {
        return (Block)BASES.get(var0).get();
    }

    public static Block ring(JsgLook var0) {
        return (Block)RINGS.get(var0).get();
    }

    public static Block chevron(JsgLook var0) {
        return (Block)CHEVRONS.get(var0).get();
    }

    public static Item baseItem(JsgLook var0) {
        return (Item)BASE_ITEMS.get(var0).get();
    }

    public static void register(IEventBus var0) {
        BLOCKS.register(var0);
        ITEMS.register(var0);
        BLOCK_ENTITIES.register(var0);
        JsgLook.register(var0);
        StargateNox.LOGGER.info("Stargate Nox: Just Stargate Mod found, adding the JSG Nox, Atlantis and Ori gates");
    }

    public static void addTabItems(Output var0) {
        for (JsgLook var4 : JsgLook.values()) {
            var0.accept((ItemLike)BASE_ITEMS.get(var4).get());
            var0.accept((ItemLike)RING_ITEMS.get(var4).get());
            var0.accept((ItemLike)CHEVRON_ITEMS.get(var4).get());
        }

        var0.accept((ItemLike)DAIS_ITEM.get());
    }

    public static void registerRenderers(RegisterRenderers var0) {
        var0.registerBlockEntityRenderer((BlockEntityType)BASE_BE.get(), StargateMilkyWayRenderer::new);
    }

    @Nullable
    public static BlockPos buildGate(ServerLevel var0, BlockPos var1, Direction var2) {
        return buildGate(var0, var1, var2, base(JsgLook.NOX));
    }

    @Nullable
    public static BlockPos buildGate(ServerLevel var0, BlockPos var1, Direction var2, Block var3) {
        if (!var0.getBlockState(var1).canBeReplaced()) {
            return null;
        } else {
            BlockState var4 = var3.defaultBlockState();
            if (var4.hasProperty(JSGProperties.FACING_HORIZONTAL_PROPERTY)) {
                var4 = (BlockState)var4.setValue(JSGProperties.FACING_HORIZONTAL_PROPERTY, var2);
            }

            var0.setBlock(var1, var4, 3);
            if (!(var0.getBlockEntity(var1) instanceof StargateAbstractBaseBE var5)) {
                var0.removeBlock(var1, false);
                return null;
            } else {
                var5.generateMergeHelper();
                Map<BlockPos, BlockState> var9 = var5.getMergeHelper().getBlocks();

                for (BlockPos var8 : var9.keySet()) {
                    if (!var0.getBlockState(var8).canBeReplaced()) {
                        var0.removeBlock(var1, false);
                        return null;
                    }
                }

                for (Entry<BlockPos, BlockState> var11 : var9.entrySet()) {
                    var0.setBlock((BlockPos)var11.getKey(), (BlockState)var11.getValue(), 3);
                }

                var5.getMergeHelper().updateMemberStateAndCheck(true);
                var5.refresh();
                return var5.isMerged() ? var1 : null;
            }
        }
    }

    public static boolean isGateBase(Block var0) {
        return var0 instanceof JsgNoxBlocks.Base
            ? true
            : var0 == JSGBlocks.STARGATE_MILKYWAY_BASE_BLOCK.get()
                || var0 == JSGBlocks.STARGATE_PEGASUS_BASE_BLOCK.get()
                || var0 == JSGBlocks.STARGATE_UNIVERSE_BASE_BLOCK.get()
                || var0 == JSGBlocks.STARGATE_TOLLAN_BASE_BLOCK.get()
                || var0 == JSGBlocks.STARGATE_MOVIE_BASE_BLOCK.get();
    }

    public static Block gateBase(String var0) {
        return switch (var0) {
            case "nox" -> base(JsgLook.NOX);
            case "atlantis" -> base(JsgLook.ATLANTIS);
            case "ori" -> base(JsgLook.ORI);
            case "universe" -> (Block)JSGBlocks.STARGATE_UNIVERSE_BASE_BLOCK.get();
            default -> (Block)JSGBlocks.STARGATE_MILKYWAY_BASE_BLOCK.get();
        };
    }

    @Nullable
    public static Block dhdFor(Block var0) {
        if (var0 == JSGBlocks.STARGATE_PEGASUS_BASE_BLOCK.get()) {
            return (Block)JSGBlocks.DHD_PEGASUS.get();
        } else {
            return var0 == JSGBlocks.STARGATE_UNIVERSE_BASE_BLOCK.get() ? null : (Block)JSGBlocks.DHD_MILKYWAY.get();
        }
    }

    public static int gateHeight() {
        return 12;
    }

    public static boolean placeDhd(ServerLevel var0, BlockPos var1, Direction var2, boolean var3) {
        return placeDhd(var0, var1, var2, var3, (Block)JSGBlocks.DHD_MILKYWAY.get());
    }

    public static boolean placeDhd(ServerLevel var0, BlockPos var1, Direction var2, boolean var3, Block var4) {
        if (!var0.getBlockState(var1).canBeReplaced()) {
            return false;
        } else {
            int var5 = Math.round(var2.getOpposite().toYRot() / 22.5F) & 15;
            BlockState var6 = var4.defaultBlockState();
            if (var6.hasProperty(JSGProperties.ROTATION_PROPERTY)) {
                var6 = (BlockState)var6.setValue(JSGProperties.ROTATION_PROPERTY, var5);
            }

            if (var6.hasProperty(JSGProperties.SNOWY)) {
                var6 = (BlockState)var6.setValue(JSGProperties.SNOWY, DHDAbstractBlock.isSnowAroundBlock(var0, var1));
            }

            var0.setBlock(var1, var6, 3);
            if (var0.getBlockEntity(var1) instanceof DHDAbstractBE var7) {
                var7.updateFromItemStack(new ItemStack(var4));
                if (!var3 && var7.getControlCrystal() instanceof IDHDPartItem var10 && var7.isAssembled(var10)) {
                    var7.getStateManager().disassemblePart(var10, false);
                }

                var7.updateLinkStatus(var0, var1);
            }

            return true;
        }
    }

    static {
        for (JsgLook var3 : JsgLook.values()) {
            RegistryObject var4 = BLOCKS.register(var3.blockId("base"), () -> new JsgNoxBlocks.Base(var3));
            RegistryObject var5 = BLOCKS.register(var3.blockId("ring"), () -> new JsgNoxBlocks.Ring(var3));
            RegistryObject var6 = BLOCKS.register(var3.blockId("chevron"), () -> new JsgNoxBlocks.Chevron(var3));
            BASES.put(var3, var4);
            RINGS.put(var3, var5);
            CHEVRONS.put(var3, var6);
            BASE_ITEMS.put(var3, ITEMS.register(var3.blockId("base"), () -> new BlockItem((Block)var4.get(), new Properties().rarity(Rarity.EPIC))));
            RING_ITEMS.put(var3, ITEMS.register(var3.blockId("ring"), () -> new BlockItem((Block)var5.get(), new Properties())));
            CHEVRON_ITEMS.put(var3, ITEMS.register(var3.blockId("chevron"), () -> new BlockItem((Block)var6.get(), new Properties())));
        }

        DAIS_ITEM = ITEMS.register("jsg_nox_gate_dais", () -> new NoxDaisItem(new Properties().stacksTo(16).rarity(Rarity.EPIC), true));
        BASE_BE = BLOCK_ENTITIES.register(
            "jsg_nox_stargate_base", () -> Builder.of(JsgNoxBaseBE::new, BASES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null)
        );
        MEMBER_BE = BLOCK_ENTITIES.register(
            "jsg_nox_stargate_member",
            () -> Builder.of(
                        JsgNoxMemberBE::new, Stream.concat(RINGS.values().stream(), CHEVRONS.values().stream()).map(RegistryObject::get).toArray(Block[]::new)
                    )
                    .build(null)
        );
    }
}
