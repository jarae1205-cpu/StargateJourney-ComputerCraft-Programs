package net.stargatenox.client;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.stargatenox.CurvedDhdBlock;
import net.stargatenox.DhdBlock;
import net.stargatenox.GateNetwork;
import net.stargatenox.GateRampItem;
import net.stargatenox.GateType;
import net.stargatenox.GateRowItem;
import net.stargatenox.ModRegistry;
import net.stargatenox.NoxDaisItem;
import net.stargatenox.RampStyle;
import net.stargatenox.StargateBlock;
import net.stargatenox.StargateBlockEntity;
import net.stargatenox.compat.jsg.JsgCompat;
import net.stargatenox.compat.jsg.JsgNox;
import net.stargatenox.compat.jsg.JsgRig;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class DevRig {
    private static final Logger LOG = LogUtils.getLogger();
    private static final List<DevRig.Step> STEPS = new ArrayList<>();
    private static boolean worldRequested;
    private static int stepIndex;
    private static int stepTick;
    private static volatile int groundY = Integer.MIN_VALUE;
    private static BlockPos gateA;
    private static BlockPos gateB;
    private static BlockPos computerPos;
    private static volatile BlockPos daisGate;
    private static volatile BlockPos jsgDais;
    private static volatile BlockPos jsgMilkyWay;
    private static volatile BlockPos jsgNox2;
    private static volatile UUID husk;
    private static volatile boolean huskWalking;
    private static volatile float camYaw = Float.NaN;
    private static volatile float camPitch;
    private static volatile String keyA;
    private static volatile String keyB;

    private DevRig() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                if (!worldRequested && mc.getOverlay() == null && mc.screen != null) {
                    worldRequested = true;
                    LOG.info("SGN-RIG: creating flat test world");
                    mc.createWorldOpenFlows()
                        .createFreshLevel(
                            "sgn_rig_" + System.currentTimeMillis(),
                            new LevelSettings("SGN Rig", GameType.CREATIVE, false, Difficulty.EASY, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                            new WorldOptions(12345L, false, false),
                            reg -> ((WorldPreset)reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value())
                                    .createWorldDimensions()
                        );
                }
            } else {
                IntegratedServer srv = mc.getSingleplayerServer();
                if (mc.player != null && srv != null) {
                    if (STEPS.isEmpty()) {
                        buildScript();
                    }

                    if (huskWalking) {
                        srv.execute(DevRig::stepHusk);
                    }

                    mc.mouseHandler.releaseMouse();
                    if (!Float.isNaN(camYaw)) {
                        mc.player.setYRot(camYaw);
                        mc.player.yRotO = camYaw;
                        mc.player.setYHeadRot(camYaw);
                        mc.player.yHeadRotO = camYaw;
                        mc.player.setXRot(camPitch);
                        mc.player.xRotO = camPitch;
                    }

                    if (stepIndex < STEPS.size()) {
                        try {
                            if (STEPS.get(stepIndex).run(mc, srv, stepTick++)) {
                                stepIndex++;
                                stepTick = 0;
                            }
                        } catch (Throwable var4) {
                            LOG.error("SGN-RIG: step {} failed", stepIndex, var4);
                            stepIndex = STEPS.size();
                            mc.stop();
                        }
                    }
                }
            }
        }
    }

    private static void buildScript() {
        wait(60);
        server(DevRig::setup);
        until(mc -> groundY != Integer.MIN_VALUE && mc.level.getBlockEntity(gateA) instanceof StargateBlockEntity);
        client(mc -> {
            mc.options.hideGui = false;
            mc.options.pauseOnLostFocus = false;
        });
        if ("ramps".equals(System.getProperty("sgn.rigOnly"))) {
            client(mc -> mc.options.hideGui = true);
            ramps();
            client(mc -> {
                LOG.info("SGN-RIG: done");
                mc.stop();
            });
        } else if ("row".equals(System.getProperty("sgn.rigOnly"))) {
            client(mc -> mc.options.hideGui = true);
            gateRow();
            client(mc -> {
                LOG.info("SGN-RIG: done");
                mc.stop();
            });
        } else if ("jsg".equals(System.getProperty("sgn.rigOnly"))) {
            client(mc -> mc.options.hideGui = true);
            jsgNox();
            client(mc -> {
                LOG.info("SGN-RIG: done");
                mc.stop();
            });
        } else {
            camera(-6.5, 0.0, 3.5, 0.0F, 10.0F);
            wait(40);
            shot("00_hotbar");
            client(mc -> mc.options.hideGui = true);
            camera(0.5, 2.0, 3.5, 0.0F, 0.0F);
            wait(60);
            shot("01_nox_idle");
            camera(2.0, 1.2, 2.0, 0.0F, 32.0F);
            wait(20);
            shot("02_dhds");
            server(srv -> {
                StargateBlockEntity g = DhdBlock.nearestGate(srv.overworld(), new BlockPos(-4, groundY, 7));
                LOG.info("SGN-RIG: CURVED DHD nearest gate {}", g == null ? "NONE" : g.getBlockPos() + " " + g.name);
            });
            camera(0.5, 2.0, 5.5, 0.0F, 0.0F);
            wait(20);
            server(srv -> result("NOX DIAL", gate(srv, gateA).dial(keyB, null)));
            until(mc -> gateState(mc, () -> gateA) == StargateBlockEntity.State.DIALING);
            shotAt("10_nox_spin", () -> gateA, StargateBlockEntity.State.DIALING, midTick(2));
            shotAt("11_nox_chevron4", () -> gateA, StargateBlockEntity.State.DIALING, chevronTick(4));
            shotAt("12_nox_top_chevron", () -> gateA, StargateBlockEntity.State.DIALING, 247);
            until(mc -> gateState(mc, () -> gateA) == StargateBlockEntity.State.OPENING);
            shotAt("13_nox_kawoosh", () -> gateA, StargateBlockEntity.State.OPENING, 22);
            until(mc -> gateState(mc, () -> gateA) == StargateBlockEntity.State.OPEN);
            wait(20);
            shot("14_nox_open");
            camera(6.0, 2.5, 8.5, 55.0F, -4.0F);
            wait(15);
            shot("15_nox_open_angle");
            server(DevRig::spawnHusk);
            wait(80);
            server(DevRig::checkHusk);
            server(srv -> fitIris(srv, gateB));
            wait(5);
            server(srv -> result("NOX IRIS CLOSE", gate(srv, gateB).setIris(true)));
            camera(40.5, 2.0, 3.5, 0.0F, 0.0F);
            wait(50);
            shot("16_nox_iris_closed");
            server(srv -> gate(srv, gateB).setIris(false));
            wait(30);
            server(srv -> gate(srv, gateA).closeConnection());
            wait(50);
            noxDais();
            computer();
            jsgNox();
            ramps();
            client(mc -> {
                LOG.info("SGN-RIG: done");
                mc.stop();
            });
        }
    }

    private static void ramps() {
        List<RampStyle> styles = RampStyle.all();
        Map<String, BlockPos> built = new ConcurrentHashMap<>();

        for (int i = 0; i < styles.size(); i++) {
            RampStyle st = styles.get(i);
            int x = -200 + i * 40;
            int z = 220;
            int ahead = st.frontExtent() + 5;
            server(srv -> {
                ServerLevel level = srv.overworld();
                BlockPos g = GateRampItem.build(level, new BlockPos(x, groundY, z), Direction.SOUTH, st, GateRampItem.defaultGate(st), true);
                if (g != null) {
                    built.put(st.id, g);
                }

                String what = g == null ? "" : (JsgCompat.LOADED ? JsgRig.describe(level, g) : String.valueOf(level.getBlockState(g).getBlock()));
                LOG.info("SGN-RIG: RAMP {} {} {}", new Object[]{st.id, g != null ? "OK" : "NO GATE", what});
            });
            camera((double)x - 8.5, 6.5, (double)(z + ahead) - 13.5, -32.0F, 15.0F);
            wait(i == 0 ? 120 : 70);
            shot(String.format("5%02d_ramp_%s", i, st.id));
            if (st == RampStyle.ATLANTIS || st == RampStyle.NETHER || st == RampStyle.DESTINY) {
                camera((double)x + 0.5, (double)st.height + 3.9, (double)(z + ahead) - 10.0, 0.0F, 0.0F);
                wait(30);
                shot(String.format("5%02d_ramp_%s_gate", i, st.id));
            }
        }

        if (JsgCompat.LOADED) {
            server(
                srv -> LOG.info(
                        "SGN-RIG: JSG DIAL ATLANTIS -> NOX {}",
                        built.containsKey("atlantis") && built.containsKey("mossy")
                            ? JsgRig.dial(srv.overworld(), built.get("atlantis"), built.get("mossy"))
                            : "no gates"
                    )
            );
            wait(240);
            server(srv -> LOG.info("SGN-RIG: JSG NOX SIDE {}", built.containsKey("mossy") ? JsgRig.state(srv.overworld(), built.get("mossy")) : "none"));
            int ai = styles.indexOf(RampStyle.ATLANTIS);
            int ahead = RampStyle.ATLANTIS.frontExtent() + 5;
            camera((double)(-200 + ai * 40) + 0.5, (double)RampStyle.ATLANTIS.height + 3.9, (double)(220 + ahead) - 10.0, 0.0F, 0.0F);
            wait(30);
            shot("560_atlantis_open");
            server(srv -> {
                if (built.containsKey("atlantis")) {
                    JsgRig.close(srv.overworld(), built.get("atlantis"));
                }
            });
            wait(40);
        }
    }

    private static final BlockPos ROW_ORIGIN_OFFSET = new BlockPos(0, 0, 100);
    private static final BlockPos[] ROW = new BlockPos[GateType.ROW.length];

    /** Builds the Gate Row like the player would, then looks at each gate and dials a few of them. */
    private static void gateRow() {
        server(srv -> {
            BlockPos origin = ROW_ORIGIN_OFFSET.atY(groundY);
            for (int i = 0; i < ROW.length; i++) {
                srv.overworld().getChunk(GateRowItem.gatePos(origin, Direction.SOUTH, i));
            }

            List<GateType> built = GateRowItem.build(srv.overworld(), origin, Direction.SOUTH, "Row");
            for (int i = 0; i < ROW.length; i++) {
                ROW[i] = GateRowItem.gatePos(origin, Direction.SOUTH, i);
            }

            LOG.info("SGN-RIG: GATE ROW built {}", built);
            ServerPlayer sp = (ServerPlayer)srv.getPlayerList().getPlayers().get(0);
            sp.getInventory().setItem(0, new ItemStack((Item)ModRegistry.GATE_ROW.get()));
            for (int i = 0; i < ROW.length; i++) {
                sp.getInventory().setItem(i + 1, new ItemStack(ModRegistry.gateItem(GateType.ROW[i])));
            }
        });
        until(mc -> {
            for (BlockPos p : ROW) {
                if (p == null || !(mc.level.getBlockEntity(p) instanceof StargateBlockEntity)) {
                    return false;
                }
            }
            return true;
        });
        // x and z are known now; y follows the ground, which camera() adds when the step runs
        BlockPos[] at = new BlockPos[ROW.length];
        for (int i = 0; i < at.length; i++) {
            at[i] = GateRowItem.gatePos(ROW_ORIGIN_OFFSET, Direction.SOUTH, i);
        }

        double z = 100.5;
        // far enough back to see all eight gates, 81 blocks from end to end
        server(DevRig::clearSlimes);
        camera(0.5, 12.0, z - 20.0, 0.0F, 16.0F);
        wait(160);
        server(DevRig::clearSlimes);
        wait(2);
        shot("row_00_overview");
        camera(0.5, 1.6, z - 6.0, 0.0F, 4.0F);
        wait(40);
        shot("row_01_low");

        for (int i = 0; i < ROW.length; i++) {
            final int n = i;
            camera(at[n].getX() + 0.5, 2.0, at[n].getZ() - 8.5, 0.0F, 0.0F);
            wait(40);
            shot(String.format("row_1%d_%s_idle", n, GateType.ROW[n].id()));
            BlockPos dhd = GateRowItem.dhdPos(ROW_ORIGIN_OFFSET, Direction.SOUTH, n);
            camera(dhd.getX() + 0.5, 1.4, dhd.getZ() - 1.6, 0.0F, 42.0F);
            wait(20);
            shot(String.format("row_2%d_%s_dhd", n, GateType.ROW[n].id()));
        }

        // Milky Way to Movie, Tollan to Infinity, Infinity to Tollan, Pegasus to Universe
        int[][] dials = {{1, 0}, {3, 7}, {7, 3}, {5, 6}};
        for (int[] d : dials) {
            server(DevRig::clearSlimes);
            final int from = d[0];
            final int to = d[1];
            String name = GateType.ROW[from].id();
            camera(at[from].getX() + 0.5, 2.0, at[from].getZ() - 8.5, 0.0F, 0.0F);
            wait(20);
            server(srv -> result("ROW DIAL " + name, gate(srv, ROW[from]).dial(GateNetwork.keyOf(gate(srv, ROW[to]).address), null)));
            until(mc -> gateState(mc, () -> ROW[from]) == StargateBlockEntity.State.DIALING);
            shotAt("row_3" + from + "_" + name + "_spin", () -> ROW[from], StargateBlockEntity.State.DIALING, midTick(2));
            shotAt("row_3" + from + "_" + name + "_chevron4", () -> ROW[from], StargateBlockEntity.State.DIALING, chevronTick(4));
            shotAt("row_3" + from + "_" + name + "_chevron7", () -> ROW[from], StargateBlockEntity.State.DIALING, 247);
            shotAt("row_3" + from + "_" + name + "_kawoosh", () -> ROW[from], StargateBlockEntity.State.OPENING, 22);
            until(mc -> gateState(mc, () -> ROW[from]) == StargateBlockEntity.State.OPEN);
            camera(at[to].getX() + 0.5, 2.0, at[to].getZ() - 8.5, 0.0F, 0.0F);
            wait(25);
            shot("row_3" + from + "_" + GateType.ROW[to].id() + "_incoming_open");
            camera(0.5, 12.0, z - 20.0, 0.0F, 16.0F);
            wait(25);
            shot("row_3" + from + "_overview_open");
            server(srv -> gate(srv, ROW[from]).closeConnection());
            wait(60);
        }
    }

    /** Flat worlds spawn slimes; they get in the way of the pictures. */
    private static void clearSlimes(IntegratedServer srv) {
        srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withSuppressedOutput(), "kill @e[type=minecraft:slime]");
    }

    private static void noxDais() {
        server(srv -> {
            daisGate = NoxDaisItem.build(srv.overworld(), new BlockPos(0, groundY, 60), Direction.SOUTH, "Nox Dais");
            LOG.info("SGN-RIG: NOX DAIS {} (gate at {})", daisGate != null ? "OK" : "FAILED", daisGate);
        });
        until(mc -> daisGate != null && mc.level.getBlockEntity(daisGate) instanceof StargateBlockEntity);
        camera(0.5, 0.6, 59.5, 0.0F, 4.0F);
        wait(60);
        shot("20_dais_front");
        camera(-13.0, 5.0, 56.0, -34.0F, 12.0F);
        wait(30);
        shot("21_dais_angle");
        camera(0.5, 0.6, 59.5, 0.0F, 4.0F);
        wait(20);
        server(srv -> result("DAIS DIAL", gate(srv, daisGate).dial(keyA, null)));
        until(mc -> gateState(mc, () -> daisGate) == StargateBlockEntity.State.DIALING);
        shotAt("22_dais_dialing", () -> daisGate, StargateBlockEntity.State.DIALING, chevronTick(5));
        until(mc -> gateState(mc, () -> daisGate) == StargateBlockEntity.State.OPEN);
        wait(25);
        shot("23_dais_open");
        server(srv -> gate(srv, daisGate).closeConnection());
        wait(50);
    }

    private static void jsgNox() {
        if (!JsgCompat.LOADED) {
            client(mc -> LOG.info("SGN-RIG: JSG not loaded, skipping the JSG Nox gate test"));
        } else {
            server(srv -> {
                ServerLevel level = srv.overworld();
                jsgDais = JsgRig.buildDais(level, new BlockPos(0, groundY, 100), Direction.SOUTH);
                jsgMilkyWay = JsgRig.buildJsgMilkyWay(level, new BlockPos(40, groundY, 115), Direction.NORTH);
                jsgNox2 = JsgNox.buildGate(level, new BlockPos(-40, groundY, 115), Direction.NORTH);
                LOG.info("SGN-RIG: JSG NOX DAIS {} {}", jsgDais != null ? "OK" : "FAILED", JsgRig.describe(level, new BlockPos(0, groundY + 2, 115)));
                LOG.info("SGN-RIG: JSG MILKY WAY {} {}", jsgMilkyWay != null ? "OK" : "FAILED", JsgRig.describe(level, new BlockPos(40, groundY, 115)));
                LOG.info("SGN-RIG: JSG NOX 2 {} {}", jsgNox2 != null ? "OK" : "FAILED", JsgRig.describe(level, new BlockPos(-40, groundY, 115)));
            });
            until(mc -> jsgDais != null && jsgMilkyWay != null && jsgNox2 != null && mc.level.getBlockEntity(jsgDais) != null);
            camera(0.5, 0.6, 99.5, 0.0F, 4.0F);
            wait(80);
            shot("40_jsg_dais_front");
            camera(-13.0, 5.0, 96.0, -34.0F, 12.0F);
            wait(30);
            shot("41_jsg_dais_angle");
            camera(0.5, 2.6, 106.0, 0.0F, 8.0F);
            wait(20);
            shot("42_jsg_dhd_close");
            server(
                srv -> LOG.info(
                        "SGN-RIG: JSG DHD LINK {} {}",
                        JsgRig.describe(srv.overworld(), jsgDais).contains("dhd=null") ? "FAILED" : "OK",
                        JsgRig.describe(srv.overworld(), jsgDais)
                    )
            );
            camera(0.5, 0.6, 99.5, 0.0F, 4.0F);
            wait(10);
            server(srv -> LOG.info("SGN-RIG: JSG DIAL MW -> {}", JsgRig.dial(srv.overworld(), jsgDais, jsgMilkyWay)));
            wait(180);
            shot("43_jsg_dialing");
            jsgUntilOpen(() -> jsgDais);
            wait(40);
            shot("44_jsg_open");
            server(srv -> LOG.info("SGN-RIG: JSG MW SIDE {}", JsgRig.state(srv.overworld(), jsgMilkyWay)));
            camera(40.5, 2.0, 108.0, 0.0F, 0.0F);
            wait(20);
            shot("45_jsg_milkyway_incoming");
            server(srv -> JsgRig.close(srv.overworld(), jsgDais));
            wait(120);
            server(srv -> LOG.info("SGN-RIG: JSG DIAL NOX2 -> {}", JsgRig.dial(srv.overworld(), jsgDais, jsgNox2)));
            jsgUntilOpen(() -> jsgDais);
            server(srv -> LOG.info("SGN-RIG: JSG NOX2 SIDE {}", JsgRig.state(srv.overworld(), jsgNox2)));
            camera(-39.5, 2.0, 108.0, 0.0F, 0.0F);
            wait(40);
            shot("46_jsg_nox2_incoming");
            server(srv -> JsgRig.close(srv.overworld(), jsgDais));
            wait(80);
        }
    }

    private static void jsgUntilOpen(Supplier<BlockPos> pos) {
        STEPS.add((mc, srv, t) -> {
            String st = JsgRig.state(srv.overworld(), pos.get());
            if (t % 40 == 0) {
                LOG.info("SGN-RIG: JSG state {}", st);
            }

            if (st.startsWith("ENGAGED")) {
                LOG.info("SGN-RIG: JSG OPEN OK after {} ticks", t);
                return true;
            } else if (t > 1200) {
                LOG.info("SGN-RIG: JSG OPEN FAILED ({})", st);
                return true;
            } else {
                return false;
            }
        });
    }

    private static void computer() {
        if (!ModList.get().isLoaded("computercraft")) {
            client(mc -> LOG.info("SGN-RIG: CC not loaded, skipping the computer test"));
        } else {
            server(srv -> fitIris(srv, gateA));
            camera(8.5, 0.0, 3.5, 0.0F, 25.0F);
            wait(20);
            server(DevRig::startComputer);
            until(mc -> mc.screen != null && mc.screen.getClass().getName().contains("computercraft"));
            client(mc -> LOG.info("SGN-RIG: CC screen {}", mc.screen.getClass().getName()));
            wait(80);
            shot("30_cc_dial_screen");
            client(mc -> mc.screen.charTyped('1', 0));
            until(mc -> gateState(mc, () -> gateA) == StargateBlockEntity.State.DIALING);
            client(mc -> LOG.info("SGN-RIG: CC DIAL OK"));
            shotAt("31_cc_dialing", () -> gateA, StargateBlockEntity.State.DIALING, chevronTick(4));
            until(mc -> gateState(mc, () -> gateA) == StargateBlockEntity.State.OPEN);
            wait(25);
            shot("32_cc_open");
            client(mc -> mc.screen.charTyped('i', 0));
            wait(45);
            server(srv -> LOG.info("SGN-RIG: CC IRIS {}", gate(srv, gateA).irisClosed ? "OK" : "FAILED"));
            shot("33_cc_iris_closed");
            client(mc -> mc.screen.charTyped('c', 0));
            wait(15);
            server(srv -> LOG.info("SGN-RIG: CC CLOSE {}", gate(srv, gateA).state != StargateBlockEntity.State.OPEN ? "OK" : "FAILED"));
            wait(30);
            client(mc -> mc.player.closeContainer());
            server(srv -> gate(srv, gateA).setIris(false));
            wait(30);
        }
    }

    private static void startComputer(IntegratedServer srv) {
        ServerLevel level = srv.overworld();
        ServerPlayer sp = (ServerPlayer)srv.getPlayerList().getPlayers().get(0);

        try {
            BlockEntity be = level.getBlockEntity(computerPos);

            try {
                be.getClass().getMethod("setComputerID", int.class).invoke(be, 0);
            } catch (ReflectiveOperationException var5) {
                LOG.warn("SGN-RIG: could not set computer id ({}), hoping for 0", var5.toString());
            }

            Path dir = srv.getWorldPath(LevelResource.ROOT).resolve("computercraft/computer/0");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("startup.lua"), "shell.run(\"noxgate\")\n");
        } catch (IOException var6) {
            throw new UncheckedIOException(var6);
        }

        BlockState st = level.getBlockState(computerPos);
        InteractionResult r = st.use(
            level, sp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(computerPos), Direction.NORTH, computerPos, false)
        );
        LOG.info("SGN-RIG: turned on {} -> {}", st, r);
    }

    private static void fitIris(IntegratedServer srv, BlockPos pos) {
        ServerPlayer sp = (ServerPlayer)srv.getPlayerList().getPlayers().get(0);
        ItemStack old = sp.getMainHandItem();
        sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModRegistry.IRIS.get()));
        boolean used = gate(srv, pos).useItem(sp, InteractionHand.MAIN_HAND);
        sp.setItemInHand(InteractionHand.MAIN_HAND, old);
        LOG.info("SGN-RIG: FIT IRIS {} {}", pos, used && gate(srv, pos).hasIris ? "OK" : "FAILED");
    }

    private static void result(String what, @Nullable String error) {
        LOG.info("SGN-RIG: {} {}", what, error == null ? "OK" : "FAILED: " + error);
    }

    private static int chevronTick(int n) {
        return (n - 1) * 36 + 31 + 3;
    }

    private static int midTick(int n) {
        return (n - 1) * 36 + 15;
    }

    private static void wait(int ticks) {
        STEPS.add((mc, srv, t) -> t >= ticks);
    }

    private static void until(DevRig.Cond c) {
        STEPS.add((mc, srv, t) -> {
            if (t > 800) {
                throw new IllegalStateException("timed out waiting");
            } else {
                return c.test(mc);
            }
        });
    }

    private static void client(Consumer<Minecraft> action) {
        STEPS.add((mc, srv, t) -> {
            action.accept(mc);
            return true;
        });
    }

    private static void server(Consumer<IntegratedServer> action) {
        STEPS.add((mc, srv, t) -> {
            srv.execute(() -> action.accept(srv));
            return true;
        });
    }

    private static void camera(double x, double dy, double z, float yaw, float pitch) {
        client(mc -> {
            camYaw = yaw;
            camPitch = pitch;
        });
        server(srv -> {
            ServerPlayer sp = (ServerPlayer)srv.getPlayerList().getPlayers().get(0);
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();
            sp.teleportTo(srv.overworld(), x, (double)groundY + dy, z, yaw, pitch);
        });
    }

    private static void shot(String name) {
        STEPS.add((mc, srv, t) -> {
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {
            });
            LOG.info("SGN-RIG: screenshot {}", name);
            return true;
        });
    }

    private static void shotAt(String name, Supplier<BlockPos> pos, StargateBlockEntity.State state, int elapsed) {
        STEPS.add((mc, srv, t) -> {
            if (t > 800) {
                throw new IllegalStateException("timed out waiting for " + name);
            } else if (!(mc.level.getBlockEntity(pos.get()) instanceof StargateBlockEntity be)) {
                return false;
            } else {
                long var11 = mc.level.getGameTime() - be.stateStart;
                boolean past = be.state.ordinal() > state.ordinal() && be.state != StargateBlockEntity.State.IDLE;
                if ((be.state != state || var11 < (long)elapsed) && !past) {
                    return false;
                } else {
                    Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {
                    });
                    LOG.info("SGN-RIG: screenshot {} (state {} +{})", new Object[]{name, be.state, var11});
                    return true;
                }
            }
        });
    }

    private static StargateBlockEntity.State gateState(Minecraft mc, Supplier<BlockPos> pos) {
        return mc.level.getBlockEntity(pos.get()) instanceof StargateBlockEntity be ? be.state : StargateBlockEntity.State.IDLE;
    }

    private static StargateBlockEntity gate(IntegratedServer srv, BlockPos pos) {
        return (StargateBlockEntity)srv.overworld().getBlockEntity(pos);
    }

    private static void setup(IntegratedServer srv) {
        ServerLevel level = srv.overworld();
        ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, srv);
        ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, srv);
        ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, srv);
        level.setDayTime(6000L);
        level.setWeatherParameters(12000, 0, false, false);
        int y = level.getHeight(Types.MOTION_BLOCKING, 0, 12);
        gateA = new BlockPos(0, y, 12);
        gateB = new BlockPos(40, y, 12);
        level.getChunk(gateB);
        StargateBlockEntity a = StargateBlock.placeGate(level, gateA, Direction.NORTH, "Nox Forest", GateType.NOX);
        StargateBlockEntity b = StargateBlock.placeGate(level, gateB, Direction.NORTH, "Nox Glade", GateType.NOX);
        keyA = GateNetwork.keyOf(a.address);
        keyB = GateNetwork.keyOf(b.address);
        level.setBlock(
            new BlockPos(-4, y, 7), (BlockState)((Block)ModRegistry.CURVED_DHD.get()).defaultBlockState().setValue(CurvedDhdBlock.FACING, Direction.NORTH), 3
        );
        level.setBlock(new BlockPos(4, y, 7), (BlockState)((Block)ModRegistry.DHD.get()).defaultBlockState().setValue(DhdBlock.FACING, Direction.NORTH), 3);
        level.setBlock(
            new BlockPos(8, y, 7), (BlockState)((Block)ModRegistry.CARTER_DHD.get()).defaultBlockState().setValue(DhdBlock.FACING, Direction.NORTH), 3
        );
        computerPos = new BlockPos(9, y, 7);
        Block computer = (Block)ForgeRegistries.BLOCKS.getValue(new ResourceLocation("computercraft", "computer_advanced"));
        if (computer != null && computer != Blocks.AIR) {
            BlockState cs = computer.defaultBlockState();

            for (Property<?> prop : cs.getProperties()) {
                if (prop.getName().equals("facing") && prop.getPossibleValues().contains(Direction.NORTH)) {
                    cs = setAny(cs, prop, Direction.NORTH);
                }
            }

            level.setBlock(computerPos, cs, 3);
        }

        ServerPlayer sp = (ServerPlayer)srv.getPlayerList().getPlayers().get(0);
        Item[] items = new Item[]{
            (Item)ModRegistry.NOX_STARGATE_ITEM.get(),
            (Item)ModRegistry.DHD_ITEM.get(),
            (Item)ModRegistry.CARTER_DHD_ITEM.get(),
            (Item)ModRegistry.CURVED_DHD_ITEM.get(),
            (Item)ModRegistry.IRIS.get(),
            (Item)ModRegistry.NOX_GATE_DAIS.get()
        };

        for (int i = 0; i < items.length; i++) {
            sp.getInventory().setItem(i, new ItemStack(items[i]));
        }

        LOG.info("SGN-RIG: gates A {} B {}", keyA, keyB);
        groundY = y;
    }

    private static BlockState setAny(BlockState s, Property prop, Comparable value) {
        return (BlockState)s.setValue(prop, value);
    }

    private static void spawnHusk(IntegratedServer srv) {
        ServerLevel level = srv.overworld();
        Husk h = (Husk)EntityType.HUSK.create(level);
        h.moveTo(0.5, (double)groundY + 0.5, 8.0, 0.0F, 0.0F);
        h.setNoAi(true);
        h.setPersistenceRequired();
        level.addFreshEntity(h);
        husk = h.getUUID();
        huskWalking = true;
    }

    private static void stepHusk() {
        Entity h = Minecraft.getInstance().getSingleplayerServer().overworld().getEntity(husk);
        if (h != null) {
            double yaw = Math.toRadians((double)h.getYRot());
            h.setPos(h.getX() - Math.sin(yaw) * 0.14, h.getY(), h.getZ() + Math.cos(yaw) * 0.14);
        }
    }

    private static void checkHusk(IntegratedServer srv) {
        Entity h = srv.overworld().getEntity(husk);
        huskWalking = false;
        LOG.info("SGN-RIG: HUSK TRAVEL {} (husk at {})", h != null && h.getX() > 30.0 ? "OK" : "FAILED", h == null ? "gone" : h.position());
    }

    private interface Cond {
        boolean test(Minecraft var1);
    }

    private interface Step {
        boolean run(Minecraft var1, IntegratedServer var2, int var3);
    }
}
