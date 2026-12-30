package dev.jasthon;

import dev.jasthon.AST.*;

import java.lang.reflect.Array;
import java.nio.file.*;
import java.util.*;

public final class Interpreter {
    private final Environment globals = new Environment();
    private final Deque<StringBuilder> silentBuffers = new ArrayDeque<>();
    private final Set<String> baseDirs = new LinkedHashSet<>();

    public Interpreter() {
        StdLib.installGlobals(globals);
        baseDirs.add(".");
    }

    public Environment getGlobals() {
        return globals;
    }

    public void addSearchPath(String dir) {
        if (dir != null && !dir.isEmpty()) baseDirs.add(dir);
    }

    public Object run(BlockStmt program) {
        return executeBlock(program, globals);
    }

    public Object executeBlock(BlockStmt block, Environment env) {
        Object last = null;
        if (block == null) return null;
        for (Stmt stmt : block.statements()) {
            last = executeStmt(stmt, env);
        }
        return last;
    }

    private Object executeStmt(Stmt stmt, Environment env) {
        if (stmt == null) return null;
        if (stmt instanceof BlockStmt b) return executeBlock(b, env);
        if (stmt instanceof ExprStmt e) return evalExpr(e.expression(), env);
        if (stmt instanceof AssignStmt a) {
            Object val = evalExpr(a.value(), env);
            if (a.hasVarKeyword()) env.define(a.name(), val);
            else env.assign(a.name(), val);
            return val;
        }
        if (stmt instanceof IndexAssignStmt ia) {
            Object target = evalExpr(ia.target(), env);
            Object idx = evalExpr(ia.index(), env);
            Object val = evalExpr(ia.value(), env);
            assignIndexOrProp(target, idx, val, ia.isDot());
            return val;
        }
        if (stmt instanceof PrintStmt p) return execPrint(p, env);
        if (stmt instanceof WriteStmt w) {
            String path = JasthonValue.stringify(evalExpr(w.path(), env));
            String content = JasthonValue.stringify(evalExpr(w.content(), env));
            StdLib.writeFile(path, content, false);
            return true;
        }
        if (stmt instanceof SetStmt s) {
            Object target = evalExpr(s.target(), env);
            Object prop = evalExpr(s.property(), env);
            Object val = evalExpr(s.value(), env);
            assignIndexOrProp(target, prop, val, false);
            return val;
        }
        if (stmt instanceof AppStmt a) { evalExpr(a.title(), env); return null; }
        if (stmt instanceof WindowStmt w) { evalExpr(w.width(), env); evalExpr(w.height(), env); return null; }
        if (stmt instanceof RunStmt r) { if (r.duration() != null) evalExpr(r.duration(), env); return null; }
        if (stmt instanceof UseStmt u) return execUse(u, env);
        if (stmt instanceof JImportStmt ji) return execJImport(ji, env);
        if (stmt instanceof IfStmt iff) {
            if (JasthonValue.isTruthy(evalExpr(iff.condition(), env))) {
                return executeBlock(iff.thenBranch(), env);
            } else if (iff.elseBranch() != null) {
                return executeBlock(iff.elseBranch(), env);
            }
            return null;
        }
        if (stmt instanceof LoopStmt l) {
            long count = JasthonValue.toLong(evalExpr(l.count(), env));
            Object last = null;
            for (long i = 0; i < count; i++) {
                try {
                    last = executeBlock(l.body(), env);
                } catch (JasthonException.BreakSignal b) {
                    break;
                } catch (JasthonException.ContinueSignal c) {
                    // next iteration
                }
            }
            return last;
        }
        if (stmt instanceof WhileStmt w) {
            Object last = null;
            while (JasthonValue.isTruthy(evalExpr(w.condition(), env))) {
                try {
                    last = executeBlock(w.body(), env);
                } catch (JasthonException.BreakSignal b) {
                    break;
                } catch (JasthonException.ContinueSignal c) {
                    // next iteration
                }
            }
            return last;
        }
        if (stmt instanceof RepeatStmt r) {
            Object last = null;
            do {
                try {
                    last = executeBlock(r.body(), env);
                } catch (JasthonException.BreakSignal b) {
                    break;
                } catch (JasthonException.ContinueSignal c) {
                    // check condition
                }
            } while (!JasthonValue.isTruthy(evalExpr(r.untilCondition(), env)));
            return last;
        }
        if (stmt instanceof ForStmt f) {
            Object startObj = evalExpr(f.start(), env);
            Object endObj = evalExpr(f.end(), env);
            Object stepObj = evalExpr(f.step(), env);
            double start = JasthonValue.toDouble(startObj);
            double end = JasthonValue.toDouble(endObj);
            double step = JasthonValue.toDouble(stepObj);
            boolean isInt = !JasthonValue.isFloat(startObj)
                && !JasthonValue.isFloat(endObj)
                && !JasthonValue.isFloat(stepObj);
            if (step == 0.0) step = 1.0;
            Object last = null;
            for (double cur = start;
                 step > 0 ? (f.inclusive() ? cur <= end : cur < end)
                          : (f.inclusive() ? cur >= end : cur > end);
                 cur += step) {
                env.assign(f.varName(), isInt ? (Object) (long) cur : (Object) cur);
                try {
                    last = executeBlock(f.body(), env);
                } catch (JasthonException.BreakSignal b) {
                    break;
                } catch (JasthonException.ContinueSignal c) {
                    // continue
                }
            }
            return last;
        }
        if (stmt instanceof ForInStmt fi) {
            Object iterable = evalExpr(fi.iterable(), env);
            List<Object> items = toIterableList(iterable);
            Object last = null;
            for (Object item : items) {
                env.assign(fi.varName(), item);
                try {
                    last = executeBlock(fi.body(), env);
                } catch (JasthonException.BreakSignal b) {
                    break;
                } catch (JasthonException.ContinueSignal c) {
                    // continue
                }
            }
            return last;
        }
        if (stmt instanceof MatchStmt m) {
            Object subj = evalExpr(m.subject(), env);
            for (MatchCase mc : m.cases()) {
                for (Expr pat : mc.patterns()) {
                    if (JasthonValue.deepEquals(subj, evalExpr(pat, env))) {
                        return executeBlock(mc.body(), env);
                    }
                }
            }
            if (m.elseBranch() != null) {
                return executeBlock(m.elseBranch(), env);
            }
            return null;
        }
        if (stmt instanceof FnDeclStmt fn) {
            JasthonFunction.UserFunction uf = new JasthonFunction.UserFunction(fn.name(), fn.params(), fn.body(), env);
            env.define(fn.name(), uf);
            return uf;
        }
        if (stmt instanceof ReturnStmt r) {
            Object val = r.value() != null ? evalExpr(r.value(), env) : null;
            throw new JasthonException.ReturnSignal(val);
        }
        if (stmt instanceof BreakStmt) throw JasthonException.BreakSignal.INSTANCE;
        if (stmt instanceof ContinueStmt) throw JasthonException.ContinueSignal.INSTANCE;
        if (stmt instanceof TryStmt tr) {
            Object last = null;
            try {
                last = executeBlock(tr.tryBlock(), env);
            } catch (JasthonException je) {
                if (tr.catchBlock() != null) {
                    Environment catchEnv = new Environment(env);
                    if (tr.catchVar() != null) {
                        catchEnv.define(tr.catchVar(), je.value != null ? je.value : je.getMessage());
                    }
                    last = executeBlock(tr.catchBlock(), catchEnv);
                } else {
                    throw je;
                }
            } catch (StackOverflowError soe) {
                if (tr.catchBlock() != null) {
                    Environment catchEnv = new Environment(env);
                    if (tr.catchVar() != null) {
                        catchEnv.define(tr.catchVar(), "Rekursi terlalu dalam (StackOverflowError)");
                    }
                    last = executeBlock(tr.catchBlock(), catchEnv);
                } else {
                    throw soe;
                }
            } catch (RuntimeException re) {
                if (re instanceof JasthonException.ReturnSignal
                        || re instanceof JasthonException.BreakSignal
                        || re instanceof JasthonException.ContinueSignal) {
                    throw re;
                }
                if (tr.catchBlock() != null) {
                    Environment catchEnv = new Environment(env);
                    if (tr.catchVar() != null) {
                        catchEnv.define(tr.catchVar(), re.getMessage());
                    }
                    last = executeBlock(tr.catchBlock(), catchEnv);
                } else {
                    throw re;
                }
            } finally {
                if (tr.finallyBlock() != null) {
                    executeBlock(tr.finallyBlock(), env);
                }
            }
            return last;
        }
        if (stmt instanceof ThrowStmt th) {
            Object val = evalExpr(th.value(), env);
            throw new JasthonException(JasthonValue.stringify(val), val, th.line(), th.column());
        }
        if (stmt instanceof ClassDeclStmt cd) {
            JasthonClass superCls = null;
            if (cd.superClass() != null) {
                Object sup = env.get(cd.superClass());
                if (sup instanceof JasthonClass jc) superCls = jc;
                else throw new JasthonException("Superclass '" + cd.superClass() + "' bukan class yang valid.");
            }
            JasthonClass cls = new JasthonClass(cd.name(), superCls, env);
            cls.fieldDefaults.addAll(cd.fields());
            for (FnDeclStmt m : cd.methods()) {
                cls.methods.put(m.name(), new JasthonFunction.UserFunction(m.name(), m.params(), m.body(), env));
            }
            env.define(cd.name(), cls);
            return cls;
        }
        return null;
    }

    private Object execPrint(PrintStmt p, Environment env) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.arguments().size(); i++) {
            if (i > 0) sb.append(" ");
            sb.append(JasthonValue.stringify(evalExpr(p.arguments().get(i), env)));
        }
        String text = sb.toString();
        if (p.silent()) {
            if (!silentBuffers.isEmpty()) {
                silentBuffers.peek().append(text).append("\n");
            }
        } else {
            System.out.println(text);
        }
        return text;
    }

    private Object execUse(UseStmt u, Environment env) {
        String mod = u.moduleName();
        String alias = u.alias();
        if (mod == null || mod.isEmpty()) return null;

        if (StdLib.loadModule(mod, env)) {
            if (alias != null && !alias.isEmpty()) {
                Object modObj = env.get(mod.equals("string") ? "str" : mod);
                if (modObj != null) env.define(alias, modObj);
            }
            return null;
        }

        // Allow `use java.util.ArrayList [as Alias]` as convenient Java import
        if (mod.contains(".")) {
            if (mod.endsWith(".*")) {
                env.registerJavaWildcard(mod.substring(0, mod.length() - 2));
                return null;
            }
            Class<?> jcls = env.resolveJavaClass(mod);
            if (jcls != null) {
                String bindName = (alias != null && !alias.isEmpty()) ? alias : jcls.getSimpleName();
                env.registerJavaImport(bindName, jcls);
                env.define(bindName, new JasthonValue.JavaClassRef(jcls));
                return null;
            }
        }

        // Load user module (.fsn, .jsn, .jas, .eas)
        List<String> candidates = List.of(mod, mod + ".jsn", mod + ".fsn", mod + ".jas", mod + ".eas");
        for (String dir : baseDirs) {
            for (String cand : candidates) {
                Path p = Path.of(dir).resolve(cand).normalize();
                if (Files.isRegularFile(p)) {
                    try {
                        String src = Files.readString(p);
                        Lexer lex = new Lexer(src);
                        List<Token> toks = lex.tokenize();
                        Parser parser = new Parser(toks);
                        BlockStmt prog = parser.parseProgram();
                        if (parser.hasErrors()) {
                            throw new JasthonException("Error parsing modul '" + cand + "':\n" + String.join("\n", parser.getErrors()));
                        }
                        if (alias != null && !alias.isEmpty()) {
                            Environment modEnv = new Environment(globals);
                            executeBlock(prog, modEnv);
                            Map<String, Object> exports = new LinkedHashMap<>();
                            for (String k : modEnv.allNames()) {
                                if (!globals.has(k)) exports.put(k, modEnv.get(k));
                            }
                            env.define(alias, exports);
                        } else {
                            executeBlock(prog, env);
                        }
                        return null;
                    } catch (JasthonException je) {
                        throw je;
                    } catch (Exception e) {
                        throw new JasthonException("Gagal memuat modul '" + cand + "': " + e.getMessage());
                    }
                }
            }
        }
        throw new JasthonException("Modul '" + mod + "' tidak ditemukan.");
    }

    private Object execJImport(JImportStmt ji, Environment env) {
        if (ji.isWildcard()) {
            String pkg = ji.className().endsWith(".*")
                ? ji.className().substring(0, ji.className().length() - 2)
                : ji.className();
            env.registerJavaWildcard(pkg);
            return null;
        }
        try {
            Class<?> cls = Class.forName(ji.className());
            String bindName = (ji.alias() != null && !ji.alias().isEmpty()) ? ji.alias() : cls.getSimpleName();
            env.registerJavaImport(bindName, cls);
            env.define(bindName, new JasthonValue.JavaClassRef(cls));
            return cls;
        } catch (ClassNotFoundException e) {
            throw new JasthonException("Class Java tidak ditemukan saat jimport: " + ji.className(),
                ji.className(), ji.line(), ji.column());
        }
    }

    @SuppressWarnings("unchecked")
    private void assignIndexOrProp(Object target, Object idx, Object val, boolean isDot) {
        if (target instanceof JasthonClass.Instance inst) {
            inst.set(JasthonValue.stringify(idx), val);
            return;
        }
        if (target instanceof JasthonValue.JavaClassRef) {
            JavaInterop.setField(target, JasthonValue.stringify(idx), val);
            return;
        }
        if (target instanceof Map<?, ?> map) {
            ((Map<Object, Object>) map).put(isDot ? JasthonValue.stringify(idx) : idx, val);
            return;
        }
        if (target instanceof List<?> list) {
            int i = (int) JasthonValue.toLong(idx);
            if (i < 0) i = list.size() + i;
            if (i < 0 || i >= list.size()) throw new JasthonException("Indeks list di luar batas: " + idx);
            ((List<Object>) list).set(i, val);
            return;
        }
        if (target != null && target.getClass().isArray()) {
            int len = Array.getLength(target);
            int i = (int) JasthonValue.toLong(idx);
            if (i < 0) i = len + i;
            if (i < 0 || i >= len) throw new JasthonException("Indeks array Java di luar batas: " + idx);
            Array.set(target, i, val);
            return;
        }
        if (target != null && isDot) {
            JavaInterop.setField(target, JasthonValue.stringify(idx), val);
            return;
        }
        throw new JasthonException("Tidak dapat menetapkan properti/indeks pada: " + JasthonValue.stringify(target));
    }

    private List<Object> toIterableList(Object val) {
        List<Object> out = new ArrayList<>();
        if (val == null) return out;
        if (val instanceof List<?> l) {
            out.addAll(l);
        } else if (val instanceof Iterable<?> it) {
            for (Object o : it) out.add(JavaInterop.wrapReturn(o));
        } else if (val instanceof String s) {
            for (int i = 0; i < s.length(); i++) out.add(String.valueOf(s.charAt(i)));
        } else if (val instanceof Map<?, ?> m) {
            out.addAll(m.keySet());
        } else if (val.getClass().isArray()) {
            int len = Array.getLength(val);
            for (int i = 0; i < len; i++) out.add(JavaInterop.wrapReturn(Array.get(val, i)));
        } else {
            throw new JasthonException("Objek tidak dapat diiterasi: " + val.getClass().getSimpleName());
        }
        return out;
    }

    public Object evalExpr(Expr expr, Environment env) {
        if (expr == null) return null;

        if (expr instanceof LiteralExpr lit) return lit.value();

        if (expr instanceof InterpStringExpr is) {
            StringBuilder sb = new StringBuilder();
            for (InterpPart part : is.parts()) {
                if (part.isExpr()) {
                    sb.append(JasthonValue.stringify(evalExpr(part.expr(), env)));
                } else {
                    sb.append(part.text());
                }
            }
            return sb.toString();
        }

        if (expr instanceof VarExpr v) {
            if (env.has(v.name())) return env.get(v.name());
            // Check imported/known Java class
            Class<?> jcls = env.resolveJavaClass(v.name());
            if (jcls != null) return new JasthonValue.JavaClassRef(jcls);
            // Allow Java package prefixes seamlessly: java.lang.Math, javax.*, org.*, com.*, etc.
            if (isLikelyJavaPackageRoot(v.name())) {
                return new JasthonValue.JavaPackageRef(v.name());
            }
            return null;
        }

        if (expr instanceof ListExpr l) {
            List<Object> list = new ArrayList<>();
            for (Expr e : l.elements()) list.add(evalExpr(e, env));
            return list;
        }

        if (expr instanceof MapExpr m) {
            Map<String, Object> map = new LinkedHashMap<>();
            for (MapEntry e : m.entries()) {
                map.put(JasthonValue.stringify(evalExpr(e.key(), env)), evalExpr(e.value(), env));
            }
            return map;
        }

        if (expr instanceof IndexExpr ix) {
            Object target = evalExpr(ix.target(), env);
            Object idx = evalExpr(ix.index(), env);
            return evalIndex(target, idx);
        }

        if (expr instanceof SliceExpr sl) {
            return evalSlice(sl, env);
        }

        if (expr instanceof RangeExpr r) {
            long start = JasthonValue.toLong(evalExpr(r.start(), env));
            long end = JasthonValue.toLong(evalExpr(r.end(), env));
            List<Object> list = new ArrayList<>();
            if (r.inclusive()) {
                for (long i = start; i <= end; i++) list.add(i);
            } else {
                for (long i = start; i < end; i++) list.add(i);
            }
            return list;
        }

        if (expr instanceof UnaryExpr u) {
            Object right = evalExpr(u.right(), env);
            return switch (u.op()) {
                case MINUS -> JasthonValue.isFloat(right) ? (Object) (-JasthonValue.toDouble(right)) : (Object) (-JasthonValue.toLong(right));
                case PLUS -> JasthonValue.isFloat(right) ? (Object) JasthonValue.toDouble(right) : (Object) JasthonValue.toLong(right);
                case NOT -> !JasthonValue.isTruthy(right);
                default -> right;
            };
        }

        if (expr instanceof BinaryExpr b) return evalBinary(b, env);

        if (expr instanceof TernaryExpr t) {
            return JasthonValue.isTruthy(evalExpr(t.condition(), env))
                ? evalExpr(t.thenExpr(), env)
                : evalExpr(t.elseExpr(), env);
        }

        if (expr instanceof PipeExpr p) {
            Object leftVal = evalExpr(p.left(), env);
            // If right is CallExpr f(b, c) -> f(leftVal, b, c)
            if (p.right() instanceof CallExpr c) {
                Object callee = evalExpr(c.callee(), env);
                List<Object> args = new ArrayList<>();
                args.add(leftVal);
                for (Expr a : c.arguments()) args.add(evalExpr(a, env));
                return invokeCallable(callee, args, p.line());
            }
            if (p.right() instanceof MethodCallExpr mc) {
                Object target = evalExpr(mc.target(), env);
                List<Object> args = new ArrayList<>();
                args.add(leftVal);
                for (Expr a : mc.arguments()) args.add(evalExpr(a, env));
                return invokeMethod(target, mc.method(), args, env);
            }
            Object callee = evalExpr(p.right(), env);
            return invokeCallable(callee, List.of(leftVal), p.line());
        }

        if (expr instanceof CallExpr c) {
            Object callee = evalExpr(c.callee(), env);
            List<Object> args = new ArrayList<>();
            for (Expr a : c.arguments()) args.add(evalExpr(a, env));
            return invokeCallable(callee, args, c.line());
        }

        if (expr instanceof MethodCallExpr mc) {
            Object target = evalExpr(mc.target(), env);
            List<Object> args = new ArrayList<>();
            for (Expr a : mc.arguments()) args.add(evalExpr(a, env));
            return invokeMethod(target, mc.method(), args, env);
        }

        if (expr instanceof ReadExpr r) {
            return StdLib.readFile(JasthonValue.stringify(evalExpr(r.path(), env)));
        }

        if (expr instanceof GetExpr g) {
            Object target = evalExpr(g.target(), env);
            if (g.property() == null) {
                return StdLib.httpGet(JasthonValue.stringify(target));
            }
            String prop = JasthonValue.stringify(evalExpr(g.property(), env));
            return evalGet(target, prop, g.isDot(), env);
        }

        if (expr instanceof SendExpr s) {
            return StdLib.httpPost(
                JasthonValue.stringify(evalExpr(s.target(), env)),
                JasthonValue.stringify(evalExpr(s.data(), env))
            );
        }

        if (expr instanceof NewExpr n) {
            if (n.typeName() == null) {
                return new LinkedHashMap<String, Object>();
            }
            // Check Jasthon class first
            if (env.has(n.typeName()) && env.get(n.typeName()) instanceof JasthonClass jc) {
                List<Object> args = new ArrayList<>();
                for (Expr a : n.args()) args.add(evalExpr(a, env));
                return jc.call(this, args);
            }
            // Otherwise Java class
            Class<?> jcls = env.resolveJavaClass(n.typeName());
            if (jcls != null) {
                List<Object> args = new ArrayList<>();
                for (Expr a : n.args()) args.add(evalExpr(a, env));
                return JavaInterop.construct(jcls, args);
            }
            throw new JasthonException("Class '" + n.typeName() + "' tidak ditemukan untuk 'new'.");
        }

        if (expr instanceof JNewExpr jn) {
            Class<?> jcls = env.resolveJavaClass(jn.className());
            if (jcls == null) {
                throw new JasthonException("Class Java tidak ditemukan untuk 'jnew': " + jn.className());
            }
            List<Object> args = new ArrayList<>();
            for (Expr a : jn.arguments()) args.add(evalExpr(a, env));
            return JavaInterop.construct(jcls, args);
        }

        if (expr instanceof LoopExpr le) {
            long count = JasthonValue.toLong(evalExpr(le.count(), env));
            StringBuilder buf = new StringBuilder();
            silentBuffers.push(buf);
            Object last = null;
            try {
                for (long i = 0; i < count; i++) {
                    try {
                        last = executeBlock(le.body(), env);
                    } catch (JasthonException.BreakSignal b) {
                        break;
                    } catch (JasthonException.ContinueSignal c) {
                        // continue
                    }
                }
            } finally {
                silentBuffers.pop();
            }
            return buf.length() > 0 ? buf.toString() : last;
        }

        if (expr instanceof IfExpr ie) {
            if (JasthonValue.isTruthy(evalExpr(ie.condition(), env))) {
                return executeBlock(ie.thenBranch(), env);
            } else if (ie.elseBranch() != null) {
                return executeBlock(ie.elseBranch(), env);
            }
            return null;
        }

        if (expr instanceof FnExpr fe) {
            return new JasthonFunction.UserFunction(fe.name(), fe.params(), fe.body(), env);
        }

        return null;
    }

    private boolean isLikelyJavaPackageRoot(String name) {
        return name.equals("java") || name.equals("javax") || name.equals("jdk")
            || name.equals("org") || name.equals("com") || name.equals("sun");
    }

    private Object evalGet(Object target, String prop, boolean isDot, Environment env) {
        if (target == null) return null;
        if (target instanceof JasthonValue.JavaPackageRef pkg) {
            String full = pkg.prefix() + "." + prop;
            try {
                Class<?> cls = Class.forName(full);
                return new JasthonValue.JavaClassRef(cls);
            } catch (ClassNotFoundException e) {
                return new JasthonValue.JavaPackageRef(full);
            }
        }
        if (target instanceof JasthonValue.JavaClassRef) {
            return JavaInterop.getField(target, prop);
        }
        if (target instanceof JasthonClass.Instance inst) {
            return inst.get(prop);
        }
        if (target instanceof Map<?, ?> map) {
            return map.get(prop);
        }
        if (isDot) {
            return JavaInterop.getField(target, prop);
        }
        throw new JasthonException("Tidak dapat mengambil properti '" + prop + "' dari: " + target);
    }

    private Object invokeMethod(Object target, String method, List<Object> args, Environment env) {
        if (target == null) {
            throw new JasthonException("Tidak dapat memanggil method '" + method + "' pada nil.");
        }
        if (target instanceof JasthonValue.JavaPackageRef pkg) {
            String full = pkg.prefix() + "." + method;
            try {
                Class<?> cls = Class.forName(full);
                return new JasthonValue.JavaClassRef(cls);
            } catch (ClassNotFoundException e) {
                throw new JasthonException("Class/method Java tidak ditemukan: " + full);
            }
        }
        if (target instanceof JasthonClass.Instance inst) {
            Object member = inst.get(method);
            return invokeCallable(member, args, 0);
        }
        if (target instanceof Map<?, ?> map) {
            Object fn = map.get(method);
            if (fn instanceof JasthonFunction jf) {
                return jf.call(this, args);
            }
            if (map.containsKey(method)) {
                throw new JasthonException("'" + method + "' bukan fungsi.");
            }
            // Fall through to Java reflection on the underlying Map object (e.g. HashMap methods)
        }
        return JavaInterop.invokeMethod(target, method, args);
    }

    private Object invokeCallable(Object callee, List<Object> args, int line) {
        if (callee instanceof JasthonFunction jf) {
            return jf.call(this, args);
        }
        throw new JasthonException("Nilai tidak dapat dipanggil sebagai fungsi (line " + line + "): "
            + JasthonValue.stringify(callee));
    }

    private Object evalIndex(Object target, Object idx) {
        if (target == null) return null;
        if (target instanceof Map<?, ?> map) {
            if (map.containsKey(idx)) return map.get(idx);
            return map.get(JasthonValue.stringify(idx));
        }
        if (target instanceof List<?> list) {
            int i = (int) JasthonValue.toLong(idx);
            if (i < 0) i = list.size() + i;
            if (i < 0 || i >= list.size()) throw new JasthonException("Indeks list di luar batas: " + idx);
            return list.get(i);
        }
        if (target instanceof String s) {
            int i = (int) JasthonValue.toLong(idx);
            if (i < 0) i = s.length() + i;
            if (i < 0 || i >= s.length()) throw new JasthonException("Indeks string di luar batas: " + idx);
            return String.valueOf(s.charAt(i));
        }
        if (target.getClass().isArray()) {
            int len = Array.getLength(target);
            int i = (int) JasthonValue.toLong(idx);
            if (i < 0) i = len + i;
            return JavaInterop.wrapReturn(Array.get(target, i));
        }
        throw new JasthonException("Tidak dapat melakukan indexing pada tipe: " + target.getClass().getSimpleName());
    }

    private Object evalSlice(SliceExpr sl, Environment env) {
        Object target = evalExpr(sl.target(), env);
        int len = (target instanceof String s) ? s.length()
            : (target instanceof List<?> l) ? l.size() : 0;

        int step = sl.step() != null ? (int) JasthonValue.toLong(evalExpr(sl.step(), env)) : 1;
        if (step == 0) throw new JasthonException("Slice step tidak boleh 0.");

        int start, end;
        if (step > 0) {
            start = sl.start() != null ? (int) JasthonValue.toLong(evalExpr(sl.start(), env)) : 0;
            end = sl.end() != null ? (int) JasthonValue.toLong(evalExpr(sl.end(), env)) : len;
            if (start < 0) start += len;
            if (end < 0) end += len;
            start = Math.max(0, Math.min(len, start));
            end = Math.max(0, Math.min(len, end));
        } else {
            start = sl.start() != null ? (int) JasthonValue.toLong(evalExpr(sl.start(), env)) : len - 1;
            end = sl.end() != null ? (int) JasthonValue.toLong(evalExpr(sl.end(), env)) : -len - 1;
            if (start < 0) start += len;
            if (sl.end() != null && end < 0) end += len;
            start = Math.max(-1, Math.min(len - 1, start));
            end = Math.max(-1, Math.min(len - 1, end));
        }

        if (target instanceof String s) {
            StringBuilder sb = new StringBuilder();
            for (int i = start; step > 0 ? i < end : i > end; i += step) {
                sb.append(s.charAt(i));
            }
            return sb.toString();
        }
        if (target instanceof List<?> list) {
            List<Object> out = new ArrayList<>();
            for (int i = start; step > 0 ? i < end : i > end; i += step) {
                out.add(list.get(i));
            }
            return out;
        }
        throw new JasthonException("Slice hanya mendukung string dan list.");
    }

    private Object evalBinary(BinaryExpr b, Environment env) {
        if (b.op() == TokenType.AND) {
            Object l = evalExpr(b.left(), env);
            return JasthonValue.isTruthy(l) ? evalExpr(b.right(), env) : l;
        }
        if (b.op() == TokenType.OR) {
            Object l = evalExpr(b.left(), env);
            return JasthonValue.isTruthy(l) ? l : evalExpr(b.right(), env);
        }

        Object l = evalExpr(b.left(), env);
        Object r = evalExpr(b.right(), env);

        return switch (b.op()) {
            case PLUS -> {
                if (l instanceof String || r instanceof String) {
                    yield JasthonValue.stringify(l) + JasthonValue.stringify(r);
                }
                if (l instanceof List<?> ll && r instanceof List<?> rl) {
                    List<Object> out = new ArrayList<>(ll);
                    out.addAll(rl);
                    yield out;
                }
                if (JasthonValue.isFloat(l) || JasthonValue.isFloat(r)) {
                    yield JasthonValue.toDouble(l) + JasthonValue.toDouble(r);
                }
                yield JasthonValue.toLong(l) + JasthonValue.toLong(r);
            }
            case MINUS -> (JasthonValue.isFloat(l) || JasthonValue.isFloat(r))
                ? (Object) (JasthonValue.toDouble(l) - JasthonValue.toDouble(r))
                : (Object) (JasthonValue.toLong(l) - JasthonValue.toLong(r));
            case STAR -> {
                // String repetition: "abc" * 3 or 3 * "abc"
                if (l instanceof String s && JasthonValue.isNumber(r)) {
                    yield s.repeat((int) Math.max(0L, JasthonValue.toLong(r)));
                }
                if (JasthonValue.isNumber(l) && r instanceof String s) {
                    yield s.repeat((int) Math.max(0L, JasthonValue.toLong(l)));
                }
                // List repetition: [1, 2] * 3
                if (l instanceof List<?> list && JasthonValue.isNumber(r)) {
                    int n = (int) Math.max(0L, JasthonValue.toLong(r));
                    List<Object> out = new ArrayList<>();
                    for (int i = 0; i < n; i++) out.addAll(list);
                    yield out;
                }
                if (JasthonValue.isNumber(l) && r instanceof List<?> list) {
                    int n = (int) Math.max(0L, JasthonValue.toLong(l));
                    List<Object> out = new ArrayList<>();
                    for (int i = 0; i < n; i++) out.addAll(list);
                    yield out;
                }
                yield (JasthonValue.isFloat(l) || JasthonValue.isFloat(r))
                    ? (Object) (JasthonValue.toDouble(l) * JasthonValue.toDouble(r))
                    : (Object) (JasthonValue.toLong(l) * JasthonValue.toLong(r));
            }
            case SLASH -> {
                double denom = JasthonValue.toDouble(r);
                if (denom == 0.0) throw new JasthonException("Pembagian dengan nol (Division by zero).");
                yield JasthonValue.toDouble(l) / denom;
            }
            case PERCENT -> {
                if (JasthonValue.isFloat(l) || JasthonValue.isFloat(r)) {
                    yield JasthonValue.toDouble(l) % JasthonValue.toDouble(r);
                }
                long denom = JasthonValue.toLong(r);
                if (denom == 0L) throw new JasthonException("Modulo dengan nol.");
                yield JasthonValue.toLong(l) % denom;
            }
            case STAR_STAR -> {
                double res = Math.pow(JasthonValue.toDouble(l), JasthonValue.toDouble(r));
                if (!JasthonValue.isFloat(l) && !JasthonValue.isFloat(r) && JasthonValue.toLong(r) >= 0) {
                    yield (long) res;
                }
                yield res;
            }
            case EQUAL_EQUAL -> JasthonValue.deepEquals(l, r);
            case BANG_EQUAL -> !JasthonValue.deepEquals(l, r);
            case LESS -> JasthonValue.compare(l, r) < 0;
            case GREATER -> JasthonValue.compare(l, r) > 0;
            case LESS_EQUAL -> JasthonValue.compare(l, r) <= 0;
            case GREATER_EQUAL -> JasthonValue.compare(l, r) >= 0;
            case IN -> {
                if (r instanceof List<?> list) {
                    yield list.stream().anyMatch(item -> JasthonValue.deepEquals(item, l));
                }
                if (r instanceof String s) {
                    yield s.contains(JasthonValue.stringify(l));
                }
                if (r instanceof Map<?, ?> m) {
                    yield m.containsKey(l) || m.containsKey(JasthonValue.stringify(l));
                }
                if (r instanceof Collection<?> c) {
                    yield c.contains(l);
                }
                yield false;
            }
            default -> null;
        };
    }
}
