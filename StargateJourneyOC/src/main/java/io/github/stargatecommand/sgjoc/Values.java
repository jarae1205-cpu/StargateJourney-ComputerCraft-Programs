package io.github.stargatecommand.sgjoc;

import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Values between OpenComputers and CC: Tweaked.
 *
 * OpenComputers hands Lua strings over as byte arrays and keeps integers as integers;
 * CC: Tweaked peripherals expect Java strings and doubles, the way CC's own Lua does.
 * Going back, OpenComputers' signals only take maps for tables, so lists and arrays
 * become maps keyed 1, 2, 3..., which Lua sees as an ordinary list.
 */
final class Values {
    private Values() {}

    /** Arguments from an OpenComputers call, the way a CC: Tweaked peripheral expects them. */
    static Object[] fromOC(Object[] args) {
        Object[] out = new Object[args.length];
        for (int i = 0; i < args.length; i++) out[i] = fromOC(args[i], 0);
        return out;
    }

    private static Object fromOC(Object v, int depth) {
        if (v instanceof byte[] b) return new String(b, StandardCharsets.UTF_8);
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof Map<?, ?> m && depth < 16) {
            Map<Object, Object> out = new HashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) {
                out.put(fromOC(e.getKey(), depth + 1), fromOC(e.getValue(), depth + 1));
            }
            return out;
        }
        return v;
    }

    /** Results and event values from a CC: Tweaked peripheral, for OpenComputers. */
    static Object[] toOC(Object[] values) {
        if (values == null) return new Object[0];
        Object[] out = new Object[values.length];
        for (int i = 0; i < values.length; i++) out[i] = toOC(values[i], 0);
        return out;
    }

    private static Object toOC(Object v, int depth) {
        if (v == null || v instanceof Boolean || v instanceof String || v instanceof byte[]) return v;
        if (v instanceof Number n) {
            double d = n.doubleValue();
            // whole numbers as integers, so Lua 5.3 prints 7 and not 7.0
            if (d == Math.rint(d) && Math.abs(d) < (1L << 53)) return (long) d;
            return d;
        }
        if (v instanceof Character c) return String.valueOf(c);
        if (v instanceof Enum<?> e) return e.name().toLowerCase(java.util.Locale.ROOT);
        if (depth >= 16) return null;
        if (v instanceof Map<?, ?> m) {
            Map<Object, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) {
                Object k = toOC(e.getKey(), depth + 1);
                if (k != null) out.put(k, toOC(e.getValue(), depth + 1));
            }
            return out;
        }
        if (v instanceof Collection<?> c) {
            Map<Object, Object> out = new LinkedHashMap<>();
            long i = 1;
            for (Object o : c) out.put(i++, toOC(o, depth + 1));
            return out;
        }
        if (v.getClass().isArray()) {
            Map<Object, Object> out = new LinkedHashMap<>();
            int n = Array.getLength(v);
            for (int i = 0; i < n; i++) out.put((long) i + 1, toOC(Array.get(v, i), depth + 1));
            return out;
        }
        return v.toString();
    }
}
