package net.stargatenox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

public class GateNetwork extends SavedData {
    private static final String ID = "stargatenox_gates";
    private final Map<String, GateNetwork.Entry> entries = new LinkedHashMap<>();

    public static GateNetwork get(MinecraftServer server) {
        return (GateNetwork)server.overworld().getDataStorage().computeIfAbsent(GateNetwork::load, GateNetwork::new, "stargatenox_gates");
    }

    public static String keyOf(int[] address) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < address.length; i++) {
            if (i > 0) {
                sb.append('-');
            }

            sb.append(address[i]);
        }

        return sb.toString();
    }

    public Collection<GateNetwork.Entry> all() {
        return Collections.unmodifiableCollection(this.entries.values());
    }

    @Nullable
    public GateNetwork.Entry byKey(String key) {
        return this.entries.get(key);
    }

    @Nullable
    public GateNetwork.Entry find(ResourceKey<Level> dim, BlockPos pos) {
        for (GateNetwork.Entry e : this.entries.values()) {
            if (e.dim.equals(dim) && e.pos.equals(pos)) {
                return e;
            }
        }

        return null;
    }

    public GateNetwork.Entry register(ResourceKey<Level> dim, BlockPos pos, @Nullable String name, @Nullable int[] wantedAddress) {
        GateNetwork.Entry old = this.find(dim, pos);
        if (old != null) {
            return old;
        } else {
            int[] address = wantedAddress != null && wantedAddress.length == 6 && !this.entries.containsKey(keyOf(wantedAddress))
                ? wantedAddress
                : this.newAddress(dim, pos);
            String n = name != null && !name.isBlank() ? this.uniqueName(name, null) : this.nextName();
            GateNetwork.Entry e = new GateNetwork.Entry(dim, pos, n, address);
            this.entries.put(e.key, e);
            this.setDirty();
            return e;
        }
    }

    public void rename(GateNetwork.Entry e, String name) {
        e.name = this.uniqueName(name, e);
        this.setDirty();
    }

    public void remove(ResourceKey<Level> dim, BlockPos pos) {
        if (this.entries.values().removeIf(e -> e.dim.equals(dim) && e.pos.equals(pos))) {
            this.setDirty();
        }
    }

    private int[] newAddress(ResourceKey<Level> dim, BlockPos pos) {
        Random r = new Random(pos.asLong() * 31L + (long)dim.location().hashCode());

        int[] a;
        do {
            List<Integer> pool = new ArrayList<>();

            for (int g = 1; g < 39; g++) {
                pool.add(g);
            }

            Collections.shuffle(pool, r);
            a = new int[6];

            for (int i = 0; i < 6; i++) {
                a[i] = pool.get(i);
            }
        } while (this.entries.containsKey(keyOf(a)));

        return a;
    }

    private boolean nameTaken(String name, @Nullable GateNetwork.Entry except) {
        for (GateNetwork.Entry e : this.entries.values()) {
            if (e != except && e.name.equalsIgnoreCase(name)) {
                return true;
            }
        }

        return false;
    }

    private String nextName() {
        int i = 1;

        while (this.nameTaken("Gate " + i, null)) {
            i++;
        }

        return "Gate " + i;
    }

    private String uniqueName(String name, @Nullable GateNetwork.Entry except) {
        String n = name.length() > 32 ? name.substring(0, 32) : name;
        if (!this.nameTaken(n, except)) {
            return n;
        } else {
            int i = 2;

            while (this.nameTaken(n + " " + i, except)) {
                i++;
            }

            return n + " " + i;
        }
    }

    public static GateNetwork load(CompoundTag tag) {
        GateNetwork net = new GateNetwork();
        ListTag list = tag.getList("gates", 10);

        for (int i = 0; i < list.size(); i++) {
            CompoundTag g = list.getCompound(i);
            int[] a = g.getIntArray("address");
            if (a.length == 6) {
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(g.getString("dim")));
                GateNetwork.Entry e = new GateNetwork.Entry(dim, BlockPos.of(g.getLong("pos")), g.getString("name"), a);
                net.entries.put(e.key, e);
            }
        }

        return net;
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();

        for (GateNetwork.Entry e : this.entries.values()) {
            CompoundTag g = new CompoundTag();
            g.putString("dim", e.dim.location().toString());
            g.putLong("pos", e.pos.asLong());
            g.putString("name", e.name);
            g.putIntArray("address", e.address);
            list.add(g);
        }

        tag.put("gates", list);
        return tag;
    }

    public static final class Entry {
        public final String key;
        public final ResourceKey<Level> dim;
        public final BlockPos pos;
        public final int[] address;
        public String name;

        Entry(ResourceKey<Level> dim, BlockPos pos, String name, int[] address) {
            this.key = GateNetwork.keyOf(address);
            this.dim = dim;
            this.pos = pos.immutable();
            this.name = name;
            this.address = (int[])address.clone();
        }
    }
}
