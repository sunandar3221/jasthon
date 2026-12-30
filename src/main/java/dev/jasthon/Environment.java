package dev.jasthon;

import java.util.*;

public final class Environment {
    private final Environment parent;
    private final Map<String, Object> values = new HashMap<>();
    private final Set<String> loadedModules;
    private final Map<String, Class<?>> javaImports;
    private final List<String> javaWildcards;

    public Environment() {
        this.parent = null;
        this.loadedModules = new HashSet<>();
        this.javaImports = new HashMap<>();
        this.javaWildcards = new ArrayList<>();
    }

    public Environment(Environment parent) {
        this.parent = parent;
        this.loadedModules = parent.loadedModules;
        this.javaImports = parent.javaImports;
        this.javaWildcards = parent.javaWildcards;
    }

    public void define(String name, Object value) {
        values.put(name, value);
    }

    public void assign(String name, Object value) {
        if (values.containsKey(name)) {
            values.put(name, value);
            return;
        }
        if (parent != null && parent.has(name)) {
            parent.assign(name, value);
            return;
        }
        // FasthonJIT allows implicit variable declaration on assignment
        values.put(name, value);
    }

    public boolean has(String name) {
        if (values.containsKey(name)) return true;
        return parent != null && parent.has(name);
    }

    public Object get(String name) {
        if (values.containsKey(name)) return values.get(name);
        if (parent != null) return parent.get(name);
        return null;
    }

    public Set<String> allNames() {
        Set<String> names = new HashSet<>(values.keySet());
        if (parent != null) names.addAll(parent.allNames());
        return names;
    }

    public void loadModule(String name) {
        loadedModules.add(name);
    }

    public boolean isModuleLoaded(String name) {
        return loadedModules.contains(name);
    }

    public void registerJavaImport(String simpleName, Class<?> clazz) {
        javaImports.put(simpleName, clazz);
    }

    public void registerJavaWildcard(String pkgPrefix) {
        javaWildcards.add(pkgPrefix);
    }

    public Class<?> resolveJavaClass(String name) {
        if (javaImports.containsKey(name)) {
            return javaImports.get(name);
        }
        // Try fully qualified name
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException ignored) {}
        // Try wildcard imports
        for (String pkg : javaWildcards) {
            try {
                return Class.forName(pkg + "." + name);
            } catch (ClassNotFoundException ignored) {}
        }
        // Common java.lang classes always accessible
        try {
            return Class.forName("java.lang." + name);
        } catch (ClassNotFoundException ignored) {}
        return null;
    }
}
