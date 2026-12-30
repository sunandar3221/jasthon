package dev.jasthon;

import java.util.List;

public interface JasthonFunction {
    Object call(Interpreter interpreter, List<Object> args);

    record UserFunction(String name, List<String> params, AST.BlockStmt body, Environment closure)
        implements JasthonFunction {
        @Override
        public Object call(Interpreter interpreter, List<Object> args) {
            Environment local = new Environment(closure);
            for (int i = 0; i < params.size(); i++) {
                Object val = (i < args.size()) ? args.get(i) : null;
                local.define(params.get(i), val);
            }
            try {
                return interpreter.executeBlock(body, local);
            } catch (JasthonException.ReturnSignal r) {
                return r.value;
            }
        }

        @Override
        public String toString() {
            return "<fn " + (name != null ? name : "anonymous") + ">";
        }
    }

    record BoundMethod(JasthonClass.Instance instance, UserFunction method) implements JasthonFunction {
        @Override
        public Object call(Interpreter interpreter, List<Object> args) {
            Environment local = new Environment(method.closure());
            local.define("self", instance);
            if (instance.klass.superClass != null) {
                local.define("super", instance.klass.superClass);
            }
            for (int i = 0; i < method.params().size(); i++) {
                Object val = (i < args.size()) ? args.get(i) : null;
                local.define(method.params().get(i), val);
            }
            try {
                return interpreter.executeBlock(method.body(), local);
            } catch (JasthonException.ReturnSignal r) {
                return r.value;
            }
        }

        @Override
        public String toString() {
            return "<bound method " + instance.klass.name + "." + method.name() + ">";
        }
    }

    @FunctionalInterface
    interface NativeFunction extends JasthonFunction {}
}
