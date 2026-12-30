package dev.jasthon;

import java.lang.reflect.*;
import java.util.*;

public final class JavaInterop {
    private JavaInterop() {}

    public static Object construct(Class<?> clazz, List<Object> args) {
        Constructor<?>[] ctors = clazz.getConstructors();
        Constructor<?> best = null;
        Object[] bestArgs = null;
        int bestScore = Integer.MIN_VALUE;

        for (Constructor<?> ctor : ctors) {
            MatchResult mr = matchParameters(ctor.getParameterTypes(), ctor.isVarArgs(), args);
            if (mr != null && mr.score > bestScore) {
                bestScore = mr.score;
                best = ctor;
                bestArgs = mr.convertedArgs;
            }
        }
        if (best == null) {
            throw new JasthonException("Constructor tidak ditemukan untuk " + clazz.getName()
                + " dengan " + args.size() + " argumen.");
        }
        try {
            return best.newInstance(bestArgs);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getTargetException();
            throw new JasthonException("Error Java (" + cause.getClass().getSimpleName() + "): " + cause.getMessage(),
                cause, 0, 0);
        } catch (Exception e) {
            throw new JasthonException("Gagal membuat instance " + clazz.getName() + ": " + e.getMessage());
        }
    }

    public static Object invokeMethod(Object target, String name, List<Object> args) {
        boolean isStatic = target instanceof JasthonValue.JavaClassRef;
        Class<?> clazz = isStatic ? ((JasthonValue.JavaClassRef) target).clazz() : target.getClass();
        Object receiver = isStatic ? null : target;

        Method best = findBestMethod(clazz, name, isStatic, args);
        if (best == null && !isStatic) {
            // Also check static methods on object's class as fallback
            best = findBestMethod(clazz, name, true, args);
            if (best != null) receiver = null;
        }
        if (best == null) {
            throw new JasthonException("Method '" + name + "' tidak ditemukan pada " + clazz.getName()
                + " dengan " + args.size() + " argumen.");
        }

        MatchResult mr = matchParameters(best.getParameterTypes(), best.isVarArgs(), args);
        try {
            if (!best.canAccess(receiver)) {
                // Find accessible public interface/superclass method for package-private impls (e.g., Arrays.asList, Collections)
                Method pub = findAccessibleMethod(clazz, best.getName(), best.getParameterTypes());
                if (pub != null) best = pub;
                else best.setAccessible(true);
            }
            Object result = best.invoke(receiver, mr.convertedArgs);
            return wrapReturn(result);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getTargetException();
            throw new JasthonException("Error Java (" + cause.getClass().getSimpleName() + "): " + cause.getMessage(),
                cause, 0, 0);
        } catch (Exception e) {
            throw new JasthonException("Gagal memanggil method '" + name + "' pada " + clazz.getName() + ": " + e.getMessage());
        }
    }

    private static Method findBestMethod(Class<?> clazz, String name, boolean requireStatic, List<Object> args) {
        Method best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Method m : clazz.getMethods()) {
            if (!m.getName().equals(name)) continue;
            if (requireStatic && !Modifier.isStatic(m.getModifiers())) continue;
            if (!requireStatic && Modifier.isStatic(m.getModifiers())) continue;
            MatchResult mr = matchParameters(m.getParameterTypes(), m.isVarArgs(), args);
            if (mr != null && mr.score > bestScore) {
                bestScore = mr.score;
                best = m;
            }
        }
        return best;
    }

    private static Method findAccessibleMethod(Class<?> clazz, String name, Class<?>[] paramTypes) {
        for (Class<?> iface : clazz.getInterfaces()) {
            try {
                Method m = iface.getMethod(name, paramTypes);
                if (Modifier.isPublic(m.getModifiers())) return m;
            } catch (NoSuchMethodException ignored) {}
            Method m = findAccessibleMethod(iface, name, paramTypes);
            if (m != null) return m;
        }
        Class<?> sup = clazz.getSuperclass();
        if (sup != null) {
            try {
                Method m = sup.getMethod(name, paramTypes);
                if (Modifier.isPublic(sup.getModifiers()) && Modifier.isPublic(m.getModifiers())) return m;
            } catch (NoSuchMethodException ignored) {}
            return findAccessibleMethod(sup, name, paramTypes);
        }
        return null;
    }

    public static Object getField(Object target, String name) {
        boolean isStatic = target instanceof JasthonValue.JavaClassRef;
        Class<?> clazz = isStatic ? ((JasthonValue.JavaClassRef) target).clazz() : target.getClass();
        Object receiver = isStatic ? null : target;

        if (!isStatic && clazz.isArray() && name.equals("length")) {
            return (long) Array.getLength(target);
        }
        try {
            Field f = clazz.getField(name);
            return wrapReturn(f.get(receiver));
        } catch (NoSuchFieldException e) {
            // Check inner class if static
            if (isStatic) {
                for (Class<?> inner : clazz.getClasses()) {
                    if (inner.getSimpleName().equals(name)) {
                        return new JasthonValue.JavaClassRef(inner);
                    }
                }
            }
            throw new JasthonException("Field '" + name + "' tidak ditemukan pada " + clazz.getName());
        } catch (Exception e) {
            throw new JasthonException("Gagal membaca field '" + name + "': " + e.getMessage());
        }
    }

    public static void setField(Object target, String name, Object value) {
        boolean isStatic = target instanceof JasthonValue.JavaClassRef;
        Class<?> clazz = isStatic ? ((JasthonValue.JavaClassRef) target).clazz() : target.getClass();
        Object receiver = isStatic ? null : target;
        try {
            Field f = clazz.getField(name);
            Object coerced = coerce(value, f.getType());
            f.set(receiver, coerced);
        } catch (Exception e) {
            throw new JasthonException("Gagal mengubah field '" + name + "' pada " + clazz.getName() + ": " + e.getMessage());
        }
    }

    public static Object wrapReturn(Object val) {
        if (val == null) return null;
        if (val instanceof Integer i) return i.longValue();
        if (val instanceof Short s) return s.longValue();
        if (val instanceof Byte b) return b.longValue();
        if (val instanceof Float f) return f.doubleValue();
        if (val instanceof Character c) return String.valueOf(c);
        return val;
    }

    public static Object castTo(Object val, String typeName) {
        return switch (typeName) {
            case "int", "Integer" -> (int) JasthonValue.toLong(val);
            case "long", "Long" -> JasthonValue.toLong(val);
            case "double", "Double" -> JasthonValue.toDouble(val);
            case "float", "Float" -> (float) JasthonValue.toDouble(val);
            case "short", "Short" -> (short) JasthonValue.toLong(val);
            case "byte", "Byte" -> (byte) JasthonValue.toLong(val);
            case "char", "Character" -> {
                String s = JasthonValue.stringify(val);
                yield s.isEmpty() ? '\0' : s.charAt(0);
            }
            case "boolean", "Boolean", "bool" -> JasthonValue.isTruthy(val);
            case "String", "str" -> JasthonValue.stringify(val);
            default -> {
                try {
                    Class<?> cls = Class.forName(typeName);
                    yield cls.cast(val);
                } catch (ClassNotFoundException e) {
                    throw new JasthonException("Tipe Java tidak dikenal untuk cast: " + typeName);
                }
            }
        };
    }

    public static Object createArray(String typeName, List<Object> elements) {
        Class<?> compType = switch (typeName) {
            case "int" -> int.class;
            case "long" -> long.class;
            case "double" -> double.class;
            case "float" -> float.class;
            case "boolean" -> boolean.class;
            case "byte" -> byte.class;
            case "short" -> short.class;
            case "char" -> char.class;
            case "String", "str" -> String.class;
            case "Object" -> Object.class;
            default -> {
                try {
                    yield Class.forName(typeName);
                } catch (ClassNotFoundException e) {
                    throw new JasthonException("Tipe array Java tidak dikenal: " + typeName);
                }
            }
        };
        Object arr = Array.newInstance(compType, elements.size());
        for (int i = 0; i < elements.size(); i++) {
            Array.set(arr, i, coerce(elements.get(i), compType));
        }
        return arr;
    }

    private record MatchResult(int score, Object[] convertedArgs) {}

    private static MatchResult matchParameters(Class<?>[] paramTypes, boolean varArgs, List<Object> args) {
        if (!varArgs && paramTypes.length != args.size()) return null;
        if (varArgs && args.size() < paramTypes.length - 1) return null;

        Object[] out = new Object[paramTypes.length];
        int score = 0;
        int fixed = varArgs ? paramTypes.length - 1 : paramTypes.length;

        for (int i = 0; i < fixed; i++) {
            int s = compatibilityScore(args.get(i), paramTypes[i]);
            if (s < 0) return null;
            score += s;
            out[i] = coerce(args.get(i), paramTypes[i]);
        }

        if (varArgs) {
            Class<?> varType = paramTypes[fixed].getComponentType();
            int varCount = args.size() - fixed;
            Object varArr = Array.newInstance(varType, varCount);
            for (int i = 0; i < varCount; i++) {
                Object a = args.get(fixed + i);
                int s = compatibilityScore(a, varType);
                if (s < 0) return null;
                score += s - 1; // slightly prefer non-varargs exact match
                Array.set(varArr, i, coerce(a, varType));
            }
            out[fixed] = varArr;
        }
        return new MatchResult(score, out);
    }

    private static int compatibilityScore(Object arg, Class<?> target) {
        if (arg == null) {
            return target.isPrimitive() ? -1 : 5;
        }
        Class<?> src = arg.getClass();
        if (target == src) return 100;
        if (target == Object.class) return 10;
        if (target == String.class) {
            return (arg instanceof String) ? 100 : -1;
        }
        if (target == CharSequence.class) {
            return (arg instanceof CharSequence) ? 80 : -1;
        }
        if (target == boolean.class || target == Boolean.class) {
            return (arg instanceof Boolean) ? 95 : -1;
        }
        if (target == char.class || target == Character.class) {
            if (arg instanceof Character) return 95;
            if (arg instanceof String s && s.length() == 1) return 40;
            return -1;
        }
        if (JasthonValue.isNumber(arg)) {
            boolean isIntArg = arg instanceof Long || arg instanceof Integer || arg instanceof Short || arg instanceof Byte;
            if (isIntArg) {
                if (target == long.class || target == Long.class) return 95;
                if (target == int.class || target == Integer.class) return 90;
                if (target == double.class || target == Double.class) return 70;
                if (target == float.class || target == Float.class) return 60;
                if (target == short.class || target == Short.class) return 55;
                if (target == byte.class || target == Byte.class) return 50;
            } else {
                if (target == double.class || target == Double.class) return 95;
                if (target == float.class || target == Float.class) return 80;
                if (target == long.class || target == Long.class) return 40;
                if (target == int.class || target == Integer.class) return 35;
            }
        }
        if (target.isAssignableFrom(src)) return 85;
        return -1;
    }

    private static Object coerce(Object arg, Class<?> target) {
        if (arg == null) return null;
        if (target == Object.class || target.isAssignableFrom(arg.getClass())) return arg;
        if (target == int.class || target == Integer.class) return (int) JasthonValue.toLong(arg);
        if (target == long.class || target == Long.class) return JasthonValue.toLong(arg);
        if (target == double.class || target == Double.class) return JasthonValue.toDouble(arg);
        if (target == float.class || target == Float.class) return (float) JasthonValue.toDouble(arg);
        if (target == short.class || target == Short.class) return (short) JasthonValue.toLong(arg);
        if (target == byte.class || target == Byte.class) return (byte) JasthonValue.toLong(arg);
        if (target == boolean.class || target == Boolean.class) return JasthonValue.isTruthy(arg);
        if (target == char.class || target == Character.class) {
            if (arg instanceof Character c) return c;
            String s = JasthonValue.stringify(arg);
            return s.isEmpty() ? '\0' : s.charAt(0);
        }
        if (target == String.class) return JasthonValue.stringify(arg);
        return arg;
    }
}
