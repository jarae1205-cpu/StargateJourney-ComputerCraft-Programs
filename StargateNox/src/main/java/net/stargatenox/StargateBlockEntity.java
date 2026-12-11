package net.stargatenox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.PacketDistributor;
import net.stargatenox.net.Network;
import net.stargatenox.net.OpenDialScreenMsg;
import org.jetbrains.annotations.Nullable;

public class StargateBlockEntity extends BlockEntity {
    public static final List<StargateBlockEntity.GateListener> LISTENERS = new CopyOnWriteArrayList<>();
    public StargateBlockEntity.State state = StargateBlockEntity.State.IDLE;
    public long stateStart;
    public int[] seq = new int[0];
    public int startGlyph;
    public int restGlyph;
    public boolean outgoing;
    public String name = "";
    public int[] address = new int[0];
    public String linkName = "";
    @Nullable
    private ResourceKey<Level> linkDim;
    @Nullable
    private BlockPos linkPos;
    public boolean hasIris;
    public boolean irisClosed;
    public long irisStart = -10000L;
    private final Map<UUID, Double> lastSide = new HashMap<>();

    public StargateBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModRegistry.STARGATE_BE.get(), pos, state);
    }

    public Direction facing() {
        BlockState s = this.getBlockState();
        return s.hasProperty(StargateBlock.FACING) ? (Direction)s.getValue(StargateBlock.FACING) : Direction.NORTH;
    }

    public GateType type() {
        return this.getBlockState().getBlock() instanceof StargateBlock sb ? sb.type : GateType.NOX;
    }

    public Vec3 center() {
        return new Vec3(
            (double)this.worldPosition.getX() + 0.5, (double)this.worldPosition.getY() + this.type().centerY(), (double)this.worldPosition.getZ() + 0.5
        );
    }

    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel sl) {
            GateNetwork net = GateNetwork.get(sl.getServer());
            GateNetwork.Entry e = net.find(sl.dimension(), this.worldPosition);
            if (e == null) {
                e = net.register(sl.dimension(), this.worldPosition, this.name.isEmpty() ? null : this.name, this.address.length == 6 ? this.address : null);
            }

            if (!e.name.equals(this.name) || this.address.length != 6) {
                this.name = e.name;
                this.address = (int[])e.address.clone();
                this.setChanged();
            }
        }
    }

    public void rename(String newName) {
        if (this.level instanceof ServerLevel sl) {
            GateNetwork net = GateNetwork.get(sl.getServer());
            GateNetwork.Entry e = net.find(sl.dimension(), this.worldPosition);
            if (e == null) {
                e = net.register(sl.dimension(), this.worldPosition, newName, null);
            } else {
                net.rename(e, newName);
            }

            this.name = e.name;
            this.address = (int[])e.address.clone();
            this.sync();
        }
    }

    public void onGateRemoved() {
        if (this.level instanceof ServerLevel sl) {
            if (this.state != StargateBlockEntity.State.IDLE) {
                StargateBlockEntity p = this.partner();
                if (p != null) {
                    p.toIdle();
                }

                sl.setChunkForced(this.worldPosition.getX() >> 4, this.worldPosition.getZ() >> 4, false);
            }

            this.removeIrisBlocks();
            if (this.hasIris) {
                Block.popResource(sl, this.worldPosition, new ItemStack((ItemLike)ModRegistry.IRIS.get()));
            }

            this.hasIris = false;
            GateNetwork.get(sl.getServer()).remove(sl.dimension(), this.worldPosition);
        }
    }

    void fire(String event, Object... args) {
        if (this.level instanceof ServerLevel) {
            for (StargateBlockEntity.GateListener l : LISTENERS) {
                try {
                    l.onGateEvent(this, event, args);
                } catch (RuntimeException var6) {
                    StargateNox.LOGGER.warn("Stargate event listener failed", var6);
                }
            }
        }
    }

    public double irisAmount(double now) {
        if (!this.hasIris) {
            return 0.0;
        } else {
            double t = Math.max(0.0, Math.min(1.0, (now - (double)this.irisStart) / 30.0));
            return this.irisClosed ? t : 1.0 - t;
        }
    }

    public boolean irisShut() {
        return this.hasIris && this.irisClosed;
    }

    public boolean useItem(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is((Item)ModRegistry.IRIS.get())) {
            return false;
        } else if (!(this.level instanceof ServerLevel)) {
            return true;
        } else {
            String what = this.type().shieldIris() ? "shield" : "iris";
            if (this.hasIris) {
                player.displayClientMessage(Component.literal("This Stargate already has an " + what + "."), true);
                return true;
            } else {
                this.hasIris = true;
                this.irisClosed = false;
                this.irisStart = this.level.getGameTime() - 30L;
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                this.sound(SoundEvents.SMITHING_TABLE_USE, 1.0F, 0.8F);
                player.displayClientMessage(Component.literal("Fitted an " + what + ". Open and close it from the DHD or a computer."), true);
                this.sync();
                return true;
            }
        }
    }

    @Nullable
    public String setIris(boolean close) {
        if (!(this.level instanceof ServerLevel)) {
            return null;
        } else if (!this.hasIris) {
            return "This Stargate has no iris. Right-click it with an Iris to fit one.";
        } else if (this.irisClosed == close) {
            return null;
        } else {
            long now = this.level.getGameTime();
            double amount = this.irisAmount((double)now);
            this.irisClosed = close;
            this.irisStart = now - Math.round((close ? amount : 1.0 - amount) * 30.0);
            if (close) {
                this.placeIrisBlocks();
            } else {
                this.removeIrisBlocks();
            }

            if (this.type().shieldIris()) {
                this.sound(close ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.BEACON_DEACTIVATE, 1.2F, 1.4F);
            } else {
                this.sound(close ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 1.3F, 0.5F);
            }

            this.fire("noxgate_iris", close);
            this.sync();
            return null;
        }
    }

    private void placeIrisBlocks() {
        Direction f = this.facing();

        for (int[] c : this.type().innerCells()) {
            BlockPos p = GateGeometry.cellPos(this.worldPosition, f, c[0], c[1]);
            if (this.level.getBlockState(p).isAir()) {
                this.level.setBlock(p, ((Block)ModRegistry.IRIS_BLOCK.get()).defaultBlockState(), 3);
            }
        }
    }

    private void removeIrisBlocks() {
        Direction f = this.facing();

        for (int[] c : this.type().innerCells()) {
            BlockPos p = GateGeometry.cellPos(this.worldPosition, f, c[0], c[1]);
            if (this.level.getBlockState(p).is((Block)ModRegistry.IRIS_BLOCK.get())) {
                this.level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    @Nullable
    public ResourceKey<Level> linkDim() {
        return this.linkDim;
    }

    public int chevronsLocked() {
        if (this.level == null) {
            return 0;
        } else {
            return switch (this.state) {
                case DIALING, INCOMING -> GateGeometry.lockedAt((double)(this.level.getGameTime() - this.stateStart));
                case OPENING, OPEN -> 7;
                default -> 0;
            };
        }
    }

    @Nullable
    public static GateNetwork.Entry findGate(GateNetwork net, String nameOrAddress) {
        String s = nameOrAddress.trim();
        GateNetwork.Entry e = net.byKey(s.replace(' ', '-').replace(',', '-'));
        if (e != null) {
            return e;
        } else {
            for (GateNetwork.Entry x : net.all()) {
                if (x.name.equalsIgnoreCase(s)) {
                    return x;
                }
            }

            return null;
        }
    }

    public void openScreenFor(ServerPlayer sp) {
        GateNetwork net = GateNetwork.get(sp.server);
        List<OpenDialScreenMsg.Dest> list = new ArrayList<>();

        for (GateNetwork.Entry e : net.all()) {
            if (!e.dim.equals(this.level.dimension()) || !e.pos.equals(this.worldPosition)) {
                int dist = e.dim.equals(this.level.dimension()) ? (int)Math.round(Math.sqrt(e.pos.distSqr(this.worldPosition))) : -1;
                list.add(new OpenDialScreenMsg.Dest(e.key, e.name, prettyDim(e.dim), e.address, dist));
            }
        }

        list.sort(Comparator.comparingInt(d -> d.distance() < 0 ? Integer.MAX_VALUE : d.distance()));
        int iris = !this.hasIris ? 0 : (this.irisClosed ? 2 : 1);
        Network.CHANNEL
            .send(
                PacketDistributor.PLAYER.with(() -> sp),
                new OpenDialScreenMsg(
                    this.worldPosition,
                    this.name,
                    this.type().displayName(),
                    this.address,
                    this.state.ordinal(),
                    this.statusText(),
                    iris,
                    this.type().shieldIris(),
                    list
                )
            );
    }

    public static String prettyDim(ResourceKey<Level> dim) {
        String p = dim.location().getPath().replace('_', ' ');
        return Character.toUpperCase(p.charAt(0)) + p.substring(1);
    }

    private String statusText() {
        return switch (this.state) {
            case DIALING -> "Dialing " + this.linkName + "...";
            case INCOMING -> "Incoming wormhole from " + this.linkName + "!";
            case OPENING, OPEN -> this.outgoing ? "Wormhole open to " + this.linkName : "Wormhole open from " + this.linkName;
            case IDLE -> "Ready to dial";
            case CLOSING -> "Shutting down...";
        };
    }

    private static void tell(@Nullable ServerPlayer who, String msg) {
        if (who != null) {
            who.displayClientMessage(Component.literal(msg), true);
        }
    }

    @Nullable
    public String dial(String key, @Nullable ServerPlayer who) {
        String err = this.tryDial(key);
        tell(who, err != null ? err : "Dialing " + this.linkName + "...");
        return err;
    }

    @Nullable
    private String tryDial(String key) {
        if (this.level instanceof ServerLevel sl) {
            if (this.state != StargateBlockEntity.State.IDLE) {
                return "This Stargate is busy. Close it first.";
            } else {
                GateNetwork net = GateNetwork.get(sl.getServer());
                GateNetwork.Entry target = net.byKey(key);
                if (target == null) {
                    return "That Stargate doesn't exist any more.";
                } else if (target.dim.equals(sl.dimension()) && target.pos.equals(this.worldPosition)) {
                    return "A Stargate can't dial itself.";
                } else {
                    ServerLevel tl = sl.getServer().getLevel(target.dim);
                    if (tl == null) {
                        return "That Stargate's world isn't loaded.";
                    } else {
                        tl.getChunk(target.pos);
                        if (tl.getBlockEntity(target.pos) instanceof StargateBlockEntity other) {
                            if (other.state != StargateBlockEntity.State.IDLE) {
                                return other.name + " is busy right now.";
                            } else {
                                int[] s = new int[7];
                                System.arraycopy(other.address, 0, s, 0, 6);
                                s[6] = 0;
                                long now = sl.getGameTime();
                                this.link(other, true, s, now, StargateBlockEntity.State.DIALING);
                                other.link(this, false, s, now, StargateBlockEntity.State.INCOMING);
                                this.fire("noxgate_dialing", other.name);
                                other.fire("noxgate_incoming", this.name);
                                return null;
                            }
                        } else {
                            net.remove(target.dim, target.pos);
                            return "That Stargate was destroyed.";
                        }
                    }
                }
            }
        } else {
            return "Not on the server.";
        }
    }

    private void link(StargateBlockEntity other, boolean out, int[] s, long now, StargateBlockEntity.State st) {
        this.linkDim = other.level.dimension();
        this.linkPos = other.worldPosition;
        this.linkName = other.name;
        this.outgoing = out;
        this.seq = (int[])s.clone();
        this.startGlyph = this.restGlyph;
        this.lastSide.clear();
        ((ServerLevel)this.level).setChunkForced(this.worldPosition.getX() >> 4, this.worldPosition.getZ() >> 4, true);
        this.setState(st, now);
    }

    public void closeConnection() {
        if (this.level instanceof ServerLevel) {
            StargateBlockEntity p = this.partner();
            if (this.state == StargateBlockEntity.State.DIALING || this.state == StargateBlockEntity.State.INCOMING) {
                this.toIdle();
                if (p != null) {
                    p.toIdle();
                }
            } else if (this.state == StargateBlockEntity.State.OPENING || this.state == StargateBlockEntity.State.OPEN) {
                long now = this.level.getGameTime();
                this.setState(StargateBlockEntity.State.CLOSING, now);
                this.sound(SoundEvents.BEACON_DEACTIVATE, 1.5F, 0.8F);
                if (p != null && (p.state == StargateBlockEntity.State.OPENING || p.state == StargateBlockEntity.State.OPEN)) {
                    p.setState(StargateBlockEntity.State.CLOSING, now);
                    p.sound(SoundEvents.BEACON_DEACTIVATE, 1.5F, 0.8F);
                }
            }
        }
    }

    void toIdle() {
        if (this.state != StargateBlockEntity.State.IDLE && this.level != null) {
            long now = this.level.getGameTime();
            if (this.outgoing && this.seq.length == 7) {
                double e = this.state == StargateBlockEntity.State.DIALING ? (double)(now - this.stateStart) : 252.0;
                this.restGlyph = GateGeometry.nearestGlyph(GateGeometry.ringAngle(this.seq, this.startGlyph, e));
            }

            this.seq = new int[0];
            this.linkDim = null;
            this.linkPos = null;
            this.linkName = "";
            this.outgoing = false;
            this.lastSide.clear();
            if (this.level instanceof ServerLevel sl) {
                sl.setChunkForced(this.worldPosition.getX() >> 4, this.worldPosition.getZ() >> 4, false);
            }

            this.setState(StargateBlockEntity.State.IDLE, now);
            this.fire("noxgate_closed");
        }
    }

    private void setState(StargateBlockEntity.State s, long now) {
        this.state = s;
        this.stateStart = now;
        this.sync();
    }

    private void sync() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    @Nullable
    StargateBlockEntity partner() {
        if (this.level instanceof ServerLevel sl && this.linkDim != null && this.linkPos != null) {
            ServerLevel pl = sl.getServer().getLevel(this.linkDim);
            if (pl == null) {
                return null;
            }

            if (!pl.isLoaded(this.linkPos)) {
                pl.getChunk(this.linkPos);
            }

            return pl.getBlockEntity(this.linkPos) instanceof StargateBlockEntity be ? be : null;
        }

        return null;
    }

    private boolean linkIntact() {
        StargateBlockEntity p = this.partner();
        return p != null && this.worldPosition.equals(p.linkPos) && this.level.dimension().equals(p.linkDim);
    }

    void sound(SoundEvent s, float volume, float pitch) {
        Vec3 c = this.center();
        this.level.playSound(null, c.x, c.y, c.z, s, SoundSource.BLOCKS, volume, pitch);
    }

    private void soundBoth(SoundEvent s, float volume, float pitch) {
        this.sound(s, volume, pitch);
        StargateBlockEntity p = this.partner();
        if (p != null) {
            p.sound(s, volume, pitch);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState st, StargateBlockEntity be) {
        be.tickServer((ServerLevel)level);
    }

    private void tickServer(ServerLevel sl) {
        if (this.state != StargateBlockEntity.State.IDLE) {
            long now = sl.getGameTime();
            long e = now - this.stateStart;
            if (this.state != StargateBlockEntity.State.CLOSING && now % 20L == 0L && !this.linkIntact()) {
                this.toIdle();
            } else {
                switch (this.state) {
                    case DIALING:
                        int k = (int)(e / 36L);
                        int phase = (int)(e % 36L);
                        if (k < 7) {
                            if (phase == 0) {
                                this.sound(SoundEvents.GRINDSTONE_USE, 0.9F, 0.55F);
                            }

                            if (phase == 26) {
                                this.sound(SoundEvents.PISTON_CONTRACT, 1.0F, 0.6F);
                            }

                            if (phase == 31) {
                                this.soundBoth(SoundEvents.IRON_DOOR_CLOSE, 1.2F, 0.7F);
                                int symbol = this.seq.length > k ? this.seq[k] : 0;
                                this.fire("noxgate_chevron_locked", k + 1, symbol);
                                StargateBlockEntity p = this.partner();
                                if (p != null) {
                                    p.fire("noxgate_chevron_locked", k + 1, symbol);
                                }
                            }
                        }

                        if (e >= 252L) {
                            StargateBlockEntity p = this.partner();
                            if (p == null) {
                                this.toIdle();
                                return;
                            }

                            this.setState(StargateBlockEntity.State.OPENING, now);
                            p.setState(StargateBlockEntity.State.OPENING, now);
                        }
                    case INCOMING:
                    case IDLE:
                    default:
                        break;
                    case OPENING:
                        if (this.outgoing) {
                            if (e == 1L) {
                                this.soundBoth(SoundEvents.BEACON_ACTIVATE, 1.5F, 0.6F);
                            }

                            if (e == 8L) {
                                this.soundBoth(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.5F);
                            }

                            if (e >= 42L) {
                                StargateBlockEntity p = this.partner();
                                this.setState(StargateBlockEntity.State.OPEN, now);
                                this.fire("noxgate_open", this.linkName, true);
                                if (p != null) {
                                    p.setState(StargateBlockEntity.State.OPEN, now);
                                    p.fire("noxgate_open", p.linkName, false);
                                }
                            }
                        }
                        break;
                    case OPEN:
                        this.checkTravel(sl, now);
                        if (now % 70L == 0L) {
                            this.sound(SoundEvents.BEACON_AMBIENT, 0.8F, 0.7F);
                        }

                        if (this.outgoing && e >= 6000L) {
                            this.closeConnection();
                        }
                        break;
                    case CLOSING:
                        if (e >= 24L) {
                            this.toIdle();
                        }
                }
            }
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState st, StargateBlockEntity be) {
        if (be.state == StargateBlockEntity.State.OPENING) {
            long e = level.getGameTime() - be.stateStart;
            if (e >= 8L && e <= 28L) {
                if (!(be.irisAmount((double)level.getGameTime()) > 0.05)) {
                    RandomSource r = level.random;
                    Vec3 c = be.center();
                    Direction f = be.facing();
                    Direction rd = GateGeometry.right(f);
                    float sc = be.type().scale;

                    for (int i = 0; (float)i < 6.0F * sc; i++) {
                        double a = r.nextDouble() * Math.PI * 2.0;
                        double rr = Math.sqrt(r.nextDouble()) * 2.319999885559082 * (double)sc;
                        double lx = Math.cos(a) * rr;
                        double ly = Math.sin(a) * rr;
                        double sp = (0.25 + r.nextDouble() * 0.35) * (double)sc;
                        level.addParticle(
                            ParticleTypes.CLOUD,
                            c.x + (double)rd.getStepX() * lx + (double)f.getStepX() * 0.4,
                            c.y + ly,
                            c.z + (double)rd.getStepZ() * lx + (double)f.getStepZ() * 0.4,
                            (double)f.getStepX() * sp + (double)rd.getStepX() * lx * 0.03,
                            ly * 0.03,
                            (double)f.getStepZ() * sp + (double)rd.getStepZ() * lx * 0.03
                        );
                    }
                }
            }
        }
    }

    private AABB gateBox() {
        Vec3 c = this.center();
        Direction f = this.facing();
        double ro = (double)(3.5F * this.type().scale);
        double sx = f.getAxis() == Axis.X ? 1.6 : ro;
        double sz = f.getAxis() == Axis.Z ? 1.6 : ro;
        return new AABB(c.x - sx, c.y - ro, c.z - sz, c.x + sx, c.y + ro, c.z + sz);
    }

    private void checkTravel(ServerLevel sl, long now) {
        Vec3 c = this.center();
        Direction f = this.facing();
        Direction rd = GateGeometry.right(f);
        Set<UUID> seen = new HashSet<>();
        double maxR = (double)(2.62F * this.type().scale) - 0.05;

        for (Entity ent : sl.getEntities((Entity)null, this.gateBox(), x -> x.isAlive() && !x.isSpectator() && !x.isPassenger())) {
            UUID id = ent.getUUID();
            seen.add(id);
            double cx = ent.getX() - c.x;
            double cz = ent.getZ() - c.z;
            double lz = cx * (double)f.getStepX() + cz * (double)f.getStepZ();
            double lx = cx * (double)rd.getStepX() + cz * (double)rd.getStepZ();
            double nearestY = Math.max(ent.getY(), Math.min(c.y, ent.getY() + (double)ent.getBbHeight())) - c.y;
            Double prev = this.lastSide.put(id, lz);
            if (prev != null
                && Math.signum(prev) != Math.signum(lz)
                && !(Math.abs(prev) > 1.5)
                && !(lx * lx + nearestY * nearestY > maxR * maxR)
                && now - ent.getPersistentData().getLong("sgi_travel") >= 10L
                && !this.irisShut()) {
                StargateBlockEntity dst = this.partner();
                if (dst != null && dst.state == StargateBlockEntity.State.OPEN) {
                    if (dst.irisShut()) {
                        this.bounce(ent, dst, lx, lz, now);
                        this.lastSide.put(id, Math.signum(prev) * 1.0);
                    } else {
                        this.sendThrough(ent, dst, lx, ent.getY() - c.y, now);
                    }
                }
            }
        }

        this.lastSide.keySet().retainAll(seen);
    }

    private void bounce(Entity ent, StargateBlockEntity dst, double lx, double lz, long now) {
        Vec3 c = this.center();
        Direction f = this.facing();
        Direction rd = GateGeometry.right(f);
        double back = -Math.signum(lz);
        double out = 0.9 + (double)ent.getBbWidth() * 0.5;
        double x = c.x + (double)rd.getStepX() * lx + (double)f.getStepX() * back * out;
        double z = c.z + (double)rd.getStepZ() * lx + (double)f.getStepZ() * back * out;
        ent.teleportTo(x, ent.getY(), z);
        ent.setDeltaMovement((double)f.getStepX() * back * 0.6, 0.25, (double)f.getStepZ() * back * 0.6);
        ent.hurtMarked = true;
        ent.getPersistentData().putLong("sgi_travel", now);
        this.sound(SoundEvents.ANVIL_LAND, 0.9F, 0.6F);
        dst.sound(SoundEvents.ANVIL_LAND, 1.2F, 0.5F);
        String what = dst.type().shieldIris() ? "shield" : "iris";
        if (ent instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.literal("The " + what + " on the other side is closed!"), true);
        }

        dst.fire("noxgate_blocked", ent.getName().getString());
    }

    private void sendThrough(Entity ent, StargateBlockEntity dst, double lx, double feet, long now) {
        ServerLevel dl = (ServerLevel)dst.level;
        Direction fa = this.facing();
        Direction fb = dst.facing();
        Direction rb = GateGeometry.right(fb);
        Vec3 cb = dst.center();
        float dYaw = fb.toYRot() - fa.getOpposite().toYRot();
        double out = 0.8 + (double)ent.getBbWidth() * 0.5;
        double k = (double)(dst.type().scale / this.type().scale);
        final double x = cb.x - (double)rb.getStepX() * lx * k + (double)fb.getStepX() * out;
        final double z = cb.z - (double)rb.getStepZ() * lx * k + (double)fb.getStepZ() * out;
        final double y = freeY(dl, ent, x, cb.y + feet * k, z);
        final float yaw = ent.getYRot() + dYaw;
        Vec3 v = ent.getDeltaMovement();
        double rad = Math.toRadians((double)dYaw);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        final Vec3 nv = new Vec3(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
        if (ent.isVehicle()) {
            ent.ejectPassengers();
        }

        this.sound(SoundEvents.PLAYER_SPLASH, 1.0F, 1.4F);
        Entity moved = ent;
        if (ent instanceof ServerPlayer sp) {
            sp.teleportTo(dl, x, y, z, yaw, sp.getXRot());
            sp.setDeltaMovement(nv);
            sp.hurtMarked = true;
        } else if (dl == this.level) {
            ent.teleportTo(x, y, z);
            ent.setYRot(yaw);
            ent.setYHeadRot(yaw);
            if (ent instanceof LivingEntity le) {
                le.setYBodyRot(yaw);
            }

            ent.setDeltaMovement(nv);
            ent.hurtMarked = true;
        } else {
            moved = ent.changeDimension(dl, new ITeleporter() {
                public PortalInfo getPortalInfo(Entity e, ServerLevel dest, Function<ServerLevel, PortalInfo> fallback) {
                    return new PortalInfo(new Vec3(x, y, z), nv, yaw, e.getXRot());
                }

                public boolean playTeleportSound(ServerPlayer player, ServerLevel from, ServerLevel to) {
                    return false;
                }
            });
        }

        if (moved != null) {
            moved.getPersistentData().putLong("sgi_travel", now);
        }

        dst.sound(SoundEvents.PLAYER_SPLASH, 1.0F, 1.2F);
        String who = ent.getName().getString();
        this.fire("noxgate_traveller", who, "out");
        dst.fire("noxgate_traveller", who, "in");
        StargateNox.LOGGER
            .info(
                "Stargate: {} travelled from {} to {} ({}, {}, {})",
                new Object[]{
                    ent.getName().getString(),
                    this.name,
                    dst.name,
                    (double)Math.round(x * 10.0) / 10.0,
                    (double)Math.round(y * 10.0) / 10.0,
                    (double)Math.round(z * 10.0) / 10.0
                }
            );
    }

    private static double freeY(ServerLevel level, Entity ent, double x, double y, double z) {
        for (int i = 0; i <= 24; i++) {
            double yy = y + (double)i * 0.25;
            if (level.noCollision(ent, ent.getDimensions(ent.getPose()).makeBoundingBox(x, yy, z))) {
                return yy;
            }
        }

        return y;
    }

    private void write(CompoundTag tag) {
        tag.putInt("state", this.state.ordinal());
        tag.putLong("stateStart", this.stateStart);
        tag.putIntArray("seq", this.seq);
        tag.putInt("startGlyph", this.startGlyph);
        tag.putInt("restGlyph", this.restGlyph);
        tag.putBoolean("outgoing", this.outgoing);
        tag.putString("name", this.name);
        tag.putIntArray("address", this.address);
        tag.putString("linkName", this.linkName);
        tag.putBoolean("hasIris", this.hasIris);
        tag.putBoolean("irisClosed", this.irisClosed);
        tag.putLong("irisStart", this.irisStart);
        if (this.linkDim != null && this.linkPos != null) {
            tag.putString("linkDim", this.linkDim.location().toString());
            tag.putLong("linkPos", this.linkPos.asLong());
        }
    }

    public void load(CompoundTag tag) {
        super.load(tag);
        int s = tag.getInt("state");
        this.state = s >= 0 && s < StargateBlockEntity.State.values().length ? StargateBlockEntity.State.values()[s] : StargateBlockEntity.State.IDLE;
        this.stateStart = tag.getLong("stateStart");
        this.seq = tag.getIntArray("seq");
        this.startGlyph = tag.getInt("startGlyph");
        this.restGlyph = tag.getInt("restGlyph");
        this.outgoing = tag.getBoolean("outgoing");
        this.name = tag.getString("name");
        this.address = tag.getIntArray("address");
        this.linkName = tag.getString("linkName");
        this.hasIris = tag.getBoolean("hasIris");
        this.irisClosed = this.hasIris && tag.getBoolean("irisClosed");
        this.irisStart = tag.contains("irisStart") ? tag.getLong("irisStart") : -10000L;
        if (tag.contains("linkDim")) {
            this.linkDim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("linkDim")));
            this.linkPos = BlockPos.of(tag.getLong("linkPos"));
        } else {
            this.linkDim = null;
            this.linkPos = null;
        }
    }

    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.write(tag);
    }

    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        this.write(tag);
        return tag;
    }

    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(8.0 * (double)this.type().scale);
    }

    public interface GateListener {
        void onGateEvent(StargateBlockEntity var1, String var2, Object... var3);
    }

    public static enum State {
        IDLE,
        DIALING,
        INCOMING,
        OPENING,
        OPEN,
        CLOSING;
    }
}
