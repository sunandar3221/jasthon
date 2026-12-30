package dev.jasthon;

import java.util.*;

public final class JasthonClass implements JasthonFunction {
    public final String name;
    public final JasthonClass superClass;
    public final Map<String, JasthonFunction.UserFunction> methods = new LinkedHashMap<>();
    public final List<AST.AssignStmt> fieldDefaults = new ArrayList<>();
    public final Environment closure;

    public JasthonClass(String name, JasthonClass superClass, Environment closure) {
        this.name = name;
        this.superClass = superClass;
        this.closure = closure;
    }

    public JasthonFunction.UserFunction findMethod(String methodName) {
        JasthonFunction.UserFunction m = methods.get(methodName);
        if (m != null) return m;
        if (superClass != null) return superClass.findMethod(methodName);
        return null;
    }

    @Override
    public Object call(Interpreter interpreter, List<Object> args) {
        Instance inst = new Instance(this);
        // Apply inherited then own default fields
        applyFieldDefaults(interpreter, inst, this);
        JasthonFunction.UserFunction init = findMethod("init");
        if (init != null) {
            new JasthonFunction.BoundMethod(inst, init).call(interpreter, args);
        }
        return inst;
    }

    private static void applyFieldDefaults(Interpreter interpreter, Instance inst, JasthonClass cls) {
        if (cls.superClass != null) {
            applyFieldDefaults(interpreter, inst, cls.superClass);
        }
        for (AST.AssignStmt field : cls.fieldDefaults) {
            inst.fields.put(field.name(), interpreter.evalExpr(field.value(), cls.closure));
        }
    }

    @Override
    public String toString() {
        return "<class " + name + ">";
    }

    public static final class Instance {
        public final JasthonClass klass;
        public final Map<String, Object> fields = new LinkedHashMap<>();

        public Instance(JasthonClass klass) {
            this.klass = klass;
        }

        public Object get(String prop) {
            if (fields.containsKey(prop)) {
                return fields.get(prop);
            }
            JasthonFunction.UserFunction m = klass.findMethod(prop);
            if (m != null) {
                return new JasthonFunction.BoundMethod(this, m);
            }
            throw new JasthonException("Properti atau method '" + prop + "' tidak ditemukan pada instance " + klass.name);
        }

        public void set(String prop, Object val) {
            fields.put(prop, val);
        }

        @Override
        public String toString() {
            JasthonFunction.UserFunction toStr = klass.findMethod("to_string");
            return "<" + klass.name + " " + fields + ">";
        }
    }
}
