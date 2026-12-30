package dev.jasthon;

import java.lang.reflect.Array;
import java.util.*;

public final class JasthonValue {
    private JasthonValue() {}

    public record JavaClassRef(Class<?> clazz) {
        @Override
        public String toString() {
            return "<JavaClass " + clazz.getName() + ">";
        }
    }

    public record JavaPackageRef(String prefix) {
        @Override
        public String toString() {
            return "<JavaPackage " + prefix + ">";
        }
    }

    public static boolean isTruthy(Object val) {
        if (val == null) return false;
        if (val instanceof Boolean b) return b;
        if (val instanceof Long l) return l != 0L;
        if (val instanceof Integer i) return i != 0;
        if (val instanceof Double d) return d != 0.0 && !Double.isNaN(d);
        if (val instanceof Float f) return f != 0.0f && !Float.isNaN(f);
        if (val instanceof String s) return !s.isEmpty();
        if (val instanceof Collection<?> c) return !c.isEmpty();
        if (val instanceof Map<?, ?> m) return !m.isEmpty();
        return true;
    }

    public static boolean isNumber(Object val) {
        return val instanceof Long || val instanceof Integer || val instanceof Double
            || val instanceof Float || val instanceof Short || val instanceof Byte;
    }

    public static boolean isFloat(Object val) {
        return val instanceof Double || val instanceof Float;
    }

    public static long toLong(Object val) {
        if (val == null) return 0L;
        if (val instanceof Long l) return l;
        if (val instanceof Integer i) return i.longValue();
        if (val instanceof Short s) return s.longValue();
        if (val instanceof Byte b) return b.longValue();
        if (val instanceof Double d) return d.longValue();
        if (val instanceof Float f) return f.longValue();
        if (val instanceof Boolean b) return b ? 1L : 0L;
        if (val instanceof Character c) return c;
        if (val instanceof String s) {
            String t = s.trim();
            if (t.isEmpty()) return 0L;
            try {
                return Long.parseLong(t);
            } catch (NumberFormatException e) {
                try {
                    return (long) Double.parseDouble(t);
                } catch (NumberFormatException e2) {
                    return 0L;
                }
            }
        }
        return 0L;
    }

    public static double toDouble(Object val) {
        if (val == null) return 0.0;
        if (val instanceof Number n) return n.doubleValue();
        if (val instanceof Boolean b) return b ? 1.0 : 0.0;
        if (val instanceof Character c) return c;
        if (val instanceof String s) {
            String t = s.trim();
            if (t.isEmpty()) return 0.0;
            try {
                return Double.parseDouble(t);
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    public static String stringify(Object val) {
        if (val == null) return "nil";
        if (val instanceof Boolean b) return b ? "true" : "false";
        if (val instanceof Long l) return Long.toString(l);
        if (val instanceof Double d) {
            if (Double.isNaN(d)) return "nan";
            if (Double.isInfinite(d)) return d > 0 ? "inf" : "-inf";
            if (d == Math.rint(d) && Math.abs(d) < 1e15) {
                return String.format(Locale.US, "%.1f", d);
            }
            return Double.toString(d);
        }
        if (val instanceof String s) return s;
        if (val instanceof List<?> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(", ");
                Object item = list.get(i);
                sb.append(item instanceof String ? "\"" + item + "\"" : stringify(item));
            }
            sb.append("]");
            return sb.toString();
        }
        if (val instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            int i = 0;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (i++ > 0) sb.append(", ");
                sb.append(stringify(e.getKey())).append(": ");
                Object v = e.getValue();
                sb.append(v instanceof String ? "\"" + v + "\"" : stringify(v));
            }
            sb.append("}");
            return sb.toString();
        }
        if (val.getClass().isArray()) {
            int len = Array.getLength(val);
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < len; i++) {
                if (i > 0) sb.append(", ");
                sb.append(stringify(Array.get(val, i)));
            }
            sb.append("]");
            return sb.toString();
        }
        return val.toString();
    }

    public static boolean deepEquals(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (isNumber(a) && isNumber(b)) {
            if (isFloat(a) || isFloat(b)) {
                return Double.compare(toDouble(a), toDouble(b)) == 0;
            }
            return toLong(a) == toLong(b);
        }
        if (a instanceof List<?> la && b instanceof List<?> lb) {
            if (la.size() != lb.size()) return false;
            for (int i = 0; i < la.size(); i++) {
                if (!deepEquals(la.get(i), lb.get(i))) return false;
            }
            return true;
        }
        if (a instanceof Map<?, ?> ma && b instanceof Map<?, ?> mb) {
            if (ma.size() != mb.size()) return false;
            for (Map.Entry<?, ?> e : ma.entrySet()) {
                if (!mb.containsKey(e.getKey())) return false;
                if (!deepEquals(e.getValue(), mb.get(e.getKey()))) return false;
            }
            return true;
        }
        return Objects.equals(a, b);
    }

    public static int compare(Object a, Object b) {
        if (isNumber(a) && isNumber(b)) {
            if (isFloat(a) || isFloat(b)) {
                return Double.compare(toDouble(a), toDouble(b));
            }
            return Long.compare(toLong(a), toLong(b));
        }
        if (a instanceof String sa && b instanceof String sb) {
            return sa.compareTo(sb);
        }
        if (a instanceof Comparable ca && b != null && a.getClass().isAssignableFrom(b.getClass())) {
            @SuppressWarnings("unchecked")
            int r = ca.compareTo(b);
            return r;
        }
        return stringify(a).compareTo(stringify(b));
    }

    public static Object lengthOf(Object target) {
        if (target == null) return 0L;
        if (target instanceof String s) return (long) s.length();
        if (target instanceof Collection<?> c) return (long) c.size();
        if (target instanceof Map<?, ?> m) return (long) m.size();
        if (target.getClass().isArray()) return (long) Array.getLength(target);
        throw new JasthonException("len() tidak mendukung tipe: " + target.getClass().getSimpleName());
    }
}
