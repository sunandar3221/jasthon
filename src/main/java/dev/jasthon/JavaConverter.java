package dev.jasthon;

import dev.jasthon.AST.*;

import java.util.*;

/**
 * Converts Jasthon/FasthonJIT AST into clean, compilable Java 21 source code.
 * Preserves Java imports, classes, methods, libraries, control flow, and expressions.
 */
public final class JavaConverter {
    private final String className;
    private final Set<String> imports = new LinkedHashSet<>();
    private final Set<String> javaClassSimpleNames = new HashSet<>();
    private final Map<String, String> javaAliases = new HashMap<>();
    private final Set<String> jasthonClassNames = new HashSet<>();
    private final Map<String, Integer> fnArities = new HashMap<>();
    private final Deque<Set<String>> scopes = new ArrayDeque<>();
    private final StringBuilder out = new StringBuilder();
    private int indent = 0;
    private boolean needsHelpers = false;

    public JavaConverter(String className) {
        this.className = sanitizeClassName(className);
    }

    public static String convert(String source, String className) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        if (lexer.hasErrors()) {
            throw new IllegalArgumentException("Lexer error:\n" + String.join("\n", lexer.getErrors()));
        }
        Parser parser = new Parser(tokens);
        BlockStmt program = parser.parseProgram();
        if (parser.hasErrors()) {
            throw new IllegalArgumentException("Parser error:\n" + String.join("\n", parser.getErrors()));
        }
        return new JavaConverter(className).emitProgram(program);
    }

    private static String sanitizeClassName(String name) {
        if (name == null || name.isBlank()) return "Main";
        String clean = name.replaceAll("[^A-Za-z0-9_]", "_");
        if (clean.isEmpty() || Character.isDigit(clean.charAt(0))) clean = "J_" + clean;
        return clean;
    }

    public String emitProgram(BlockStmt program) {
        List<Stmt> classes = new ArrayList<>();
        List<Stmt> functions = new ArrayList<>();
        List<Stmt> mainStmts = new ArrayList<>();

        for (Stmt s : program.statements()) {
            if (s instanceof JImportStmt ji) {
                registerJImport(ji);
            } else if (s instanceof BlockStmt b && allJImports(b)) {
                for (Stmt sub : b.statements()) {
                    if (sub instanceof JImportStmt ji) registerJImport(ji);
                }
            } else if (s instanceof UseStmt u) {
                if (u.moduleName().contains(".")) {
                    imports.add(u.moduleName());
                    if (!u.moduleName().endsWith(".*")) {
                        String realSimple = u.moduleName().substring(u.moduleName().lastIndexOf('.') + 1);
                        javaClassSimpleNames.add(realSimple);
                        if (u.alias() != null && !u.alias().isEmpty()) {
                            javaAliases.put(u.alias(), realSimple);
                        }
                    }
                }
                // Built-in modules (math, time, str, io, os, sys, json) are mapped inline
            } else if (s instanceof ClassDeclStmt cd) {
                jasthonClassNames.add(cd.name());
                classes.add(cd);
            } else if (s instanceof FnDeclStmt fn) {
                fnArities.put(fn.name(), fn.params().size());
                functions.add(fn);
            } else {
                mainStmts.add(s);
            }
        }

        // Emit header
        out.append("// Dikonversi otomatis dari Jasthon -> Java\n");
        out.append("import java.util.*;\n");
        out.append("import java.io.*;\n");
        for (String imp : imports) {
            if (!imp.equals("java.util.*") && !imp.equals("java.io.*")) {
                out.append("import ").append(imp).append(";\n");
            }
        }
        out.append("\n");
        out.append("public class ").append(className).append(" {\n");
        indent = 1;

        // Emit classes as static nested classes
        for (Stmt c : classes) {
            emitClass((ClassDeclStmt) c);
            out.append("\n");
        }

        // Emit top-level functions as static methods
        for (Stmt f : functions) {
            emitFunction((FnDeclStmt) f, true);
            out.append("\n");
        }

        // Emit main method
        line("public static void main(String[] args) throws Exception {");
        indent++;
        pushScope();
        defineVar("args");
        for (Stmt s : mainStmts) {
            emitStmt(s);
        }
        popScope();
        indent--;
        line("}");

        if (needsHelpers) {
            out.append("\n");
            emitHelpers();
        }

        indent = 0;
        out.append("}\n");
        return out.toString();
    }

    private void registerJImport(JImportStmt ji) {
        imports.add(ji.className());
        if (!ji.isWildcard()) {
            String realSimple = ji.className().substring(ji.className().lastIndexOf('.') + 1);
            javaClassSimpleNames.add(realSimple);
            if (ji.alias() != null && !ji.alias().isEmpty()) {
                javaAliases.put(ji.alias(), realSimple);
            }
        }
    }

    private boolean allJImports(BlockStmt b) {
        if (b.statements().isEmpty()) return false;
        for (Stmt s : b.statements()) {
            if (!(s instanceof JImportStmt)) return false;
        }
        return true;
    }

    private void pushScope() { scopes.push(new HashSet<>()); }
    private void popScope() { scopes.pop(); }
    private void defineVar(String name) { if (!scopes.isEmpty()) scopes.peek().add(name); }
    private boolean isDeclared(String name) {
        for (Set<String> s : scopes) if (s.contains(name)) return true;
        return false;
    }

    private void pad() { out.append("    ".repeat(Math.max(0, indent))); }
    private void line(String text) { pad(); out.append(text).append("\n"); }

    private void emitClass(ClassDeclStmt cd) {
        String ext = cd.superClass() != null ? " extends " + cd.superClass() : "";
        line("public static class " + cd.name() + ext + " {");
        indent++;
        pushScope();
        for (AssignStmt f : cd.fields()) {
            line("public Object " + f.name() + " = " + emitExpr(f.value()) + ";");
            defineVar(f.name());
        }
        if (!cd.fields().isEmpty()) out.append("\n");
        for (FnDeclStmt m : cd.methods()) {
            if (m.name().equals("init")) {
                // Constructor
                List<String> ps = new ArrayList<>();
                for (String p : m.params()) ps.add("Object " + p);
                line("public " + cd.name() + "(" + String.join(", ", ps) + ") {");
                indent++;
                pushScope();
                for (String p : m.params()) defineVar(p);
                for (Stmt s : m.body().statements()) emitStmt(s);
                popScope();
                indent--;
                line("}");
            } else {
                emitFunction(m, false);
            }
            out.append("\n");
        }
        popScope();
        indent--;
        line("}");
    }

    private void emitFunction(FnDeclStmt fn, boolean isStatic) {
        String prefix = isStatic ? "public static " : "public ";
        List<String> ps = new ArrayList<>();
        for (String p : fn.params()) ps.add("Object " + p);
        line(prefix + "Object " + fn.name() + "(" + String.join(", ", ps) + ") {");
        indent++;
        pushScope();
        for (String p : fn.params()) defineVar(p);
        List<Stmt> stmts = fn.body().statements();
        boolean hasExplicitReturn = false;
        for (int i = 0; i < stmts.size(); i++) {
            Stmt s = stmts.get(i);
            if (s instanceof ReturnStmt) hasExplicitReturn = true;
            if (i == stmts.size() - 1 && !hasExplicitReturn && s instanceof ExprStmt es) {
                line("return " + emitExpr(es.expression()) + ";");
                hasExplicitReturn = true;
            } else {
                emitStmt(s);
            }
        }
        if (!hasExplicitReturn) {
            line("return null;");
        }
        popScope();
        indent--;
        line("}");
    }

    private void emitStmt(Stmt stmt) {
        if (stmt == null) return;

        if (stmt instanceof BlockStmt b) {
            for (Stmt s : b.statements()) emitStmt(s);
        } else if (stmt instanceof ExprStmt e) {
            line(emitExpr(e.expression()) + ";");
        } else if (stmt instanceof AssignStmt a) {
            String rhs = emitExpr(a.value());
            if (!isDeclared(a.name())) {
                defineVar(a.name());
                line("var " + a.name() + " = " + rhs + ";");
            } else {
                line(a.name() + " = " + rhs + ";");
            }
        } else if (stmt instanceof IndexAssignStmt ia) {
            String tgt = emitExpr(ia.target());
            String val = emitExpr(ia.value());
            if (ia.isDot() && ia.index() instanceof LiteralExpr lit && lit.value() instanceof String s) {
                line(tgt + "." + s + " = " + val + ";");
            } else {
                needsHelpers = true;
                line("_setIndex(" + tgt + ", " + emitExpr(ia.index()) + ", " + val + ");");
            }
        } else if (stmt instanceof PrintStmt p) {
            if (p.arguments().isEmpty()) {
                line("System.out.println();");
            } else if (p.arguments().size() == 1) {
                line("System.out.println(" + emitExpr(p.arguments().get(0)) + ");");
            } else {
                List<String> parts = new ArrayList<>();
                for (Expr a : p.arguments()) parts.add("String.valueOf(" + emitExpr(a) + ")");
                line("System.out.println(" + String.join(" + \" \" + ", parts) + ");");
            }
        } else if (stmt instanceof IfStmt iff) {
            emitIf(iff, false);
        } else if (stmt instanceof LoopStmt l) {
            String cnt = emitExpr(l.count());
            String idx = "_i" + indent;
            needsHelpers = true;
            line("for (long " + idx + " = 0; " + idx + " < _toLong(" + cnt + "); " + idx + "++) {");
            indent++;
            pushScope();
            for (Stmt s : l.body().statements()) emitStmt(s);
            popScope();
            indent--;
            line("}");
        } else if (stmt instanceof WhileStmt w) {
            line("while (" + emitBoolExpr(w.condition()) + ") {");
            indent++;
            pushScope();
            for (Stmt s : w.body().statements()) emitStmt(s);
            popScope();
            indent--;
            line("}");
        } else if (stmt instanceof RepeatStmt r) {
            line("do {");
            indent++;
            pushScope();
            for (Stmt s : r.body().statements()) emitStmt(s);
            popScope();
            indent--;
            line("} while (!(" + emitBoolExpr(r.untilCondition()) + "));");
        } else if (stmt instanceof ForStmt f) {
            String st = emitExpr(f.start());
            String en = emitExpr(f.end());
            String sp = emitExpr(f.step());
            String op = f.inclusive() ? "<=" : "<";
            line("for (long " + f.varName() + " = " + st + "; " + f.varName() + " " + op + " " + en + "; " + f.varName() + " += " + sp + ") {");
            indent++;
            pushScope();
            defineVar(f.varName());
            for (Stmt s : f.body().statements()) emitStmt(s);
            popScope();
            indent--;
            line("}");
        } else if (stmt instanceof ForInStmt fi) {
            line("for (var " + fi.varName() + " : " + emitExpr(fi.iterable()) + ") {");
            indent++;
            pushScope();
            defineVar(fi.varName());
            for (Stmt s : fi.body().statements()) emitStmt(s);
            popScope();
            indent--;
            line("}");
        } else if (stmt instanceof MatchStmt m) {
            String subj = emitExpr(m.subject());
            boolean first = true;
            for (MatchCase mc : m.cases()) {
                List<String> conds = new ArrayList<>();
                for (Expr p : mc.patterns()) {
                    conds.add("Objects.equals(" + subj + ", " + emitExpr(p) + ")");
                }
                line((first ? "if (" : "} else if (") + String.join(" || ", conds) + ") {");
                first = false;
                indent++;
                pushScope();
                for (Stmt s : mc.body().statements()) emitStmt(s);
                popScope();
                indent--;
            }
            if (m.elseBranch() != null) {
                line(first ? "{" : "} else {");
                indent++;
                pushScope();
                for (Stmt s : m.elseBranch().statements()) emitStmt(s);
                popScope();
                indent--;
            }
            if (!first || m.elseBranch() != null) line("}");
        } else if (stmt instanceof TryStmt tr) {
            line("try {");
            indent++;
            pushScope();
            for (Stmt s : tr.tryBlock().statements()) emitStmt(s);
            popScope();
            indent--;
            if (tr.catchBlock() != null) {
                String cv = tr.catchVar() != null ? tr.catchVar() : "_err";
                line("} catch (Exception " + cv + ") {");
                indent++;
                pushScope();
                defineVar(cv);
                for (Stmt s : tr.catchBlock().statements()) emitStmt(s);
                popScope();
                indent--;
            }
            if (tr.finallyBlock() != null) {
                line("} finally {");
                indent++;
                pushScope();
                for (Stmt s : tr.finallyBlock().statements()) emitStmt(s);
                popScope();
                indent--;
            }
            line("}");
        } else if (stmt instanceof ThrowStmt th) {
            line("throw new RuntimeException(String.valueOf(" + emitExpr(th.value()) + "));");
        } else if (stmt instanceof ReturnStmt r) {
            line(r.value() != null ? "return " + emitExpr(r.value()) + ";" : "return null;");
        } else if (stmt instanceof BreakStmt) {
            line("break;");
        } else if (stmt instanceof ContinueStmt) {
            line("continue;");
        } else if (stmt instanceof JImportStmt || stmt instanceof UseStmt) {
            // Already handled in header imports
        } else if (stmt instanceof WriteStmt w) {
            line("java.nio.file.Files.writeString(java.nio.file.Path.of(String.valueOf("
                + emitExpr(w.path()) + ")), String.valueOf(" + emitExpr(w.content()) + "));");
        }
    }

    private void emitIf(IfStmt iff, boolean isElif) {
        line((isElif ? "} else if (" : "if (") + emitBoolExpr(iff.condition()) + ") {");
        indent++;
        pushScope();
        for (Stmt s : iff.thenBranch().statements()) emitStmt(s);
        popScope();
        indent--;
        if (iff.elseBranch() != null) {
            if (iff.elseBranch().statements().size() == 1
                    && iff.elseBranch().statements().get(0) instanceof IfStmt nested) {
                emitIf(nested, true);
                return;
            }
            line("} else {");
            indent++;
            pushScope();
            for (Stmt s : iff.elseBranch().statements()) emitStmt(s);
            popScope();
            indent--;
        }
        line("}");
    }

    private String emitBoolExpr(Expr expr) {
        if (expr instanceof BinaryExpr b) {
            if (b.op() == TokenType.EQUAL_EQUAL || b.op() == TokenType.BANG_EQUAL
                    || b.op() == TokenType.LESS || b.op() == TokenType.GREATER
                    || b.op() == TokenType.LESS_EQUAL || b.op() == TokenType.GREATER_EQUAL
                    || b.op() == TokenType.AND || b.op() == TokenType.OR) {
                return emitExpr(expr);
            }
        }
        if (expr instanceof UnaryExpr u && u.op() == TokenType.NOT) {
            return emitExpr(expr);
        }
        if (expr instanceof LiteralExpr lit && lit.value() instanceof Boolean b) {
            return b ? "true" : "false";
        }
        needsHelpers = true;
        return "_isTruthy(" + emitExpr(expr) + ")";
    }

    private String emitExpr(Expr expr) {
        if (expr == null) return "null";

        if (expr instanceof LiteralExpr lit) {
            if (lit.value() == null) return "null";
            if (lit.value() instanceof Boolean b) return b ? "true" : "false";
            if (lit.value() instanceof Long l) return l + "L";
            if (lit.value() instanceof Double d) return Double.toString(d);
            if (lit.value() instanceof String s) return quoteJava(s);
            return String.valueOf(lit.value());
        }
        if (expr instanceof InterpStringExpr is) {
            List<String> parts = new ArrayList<>();
            for (InterpPart part : is.parts()) {
                if (part.isExpr()) {
                    parts.add("(" + emitExpr(part.expr()) + ")");
                } else {
                    parts.add(quoteJava(part.text()));
                }
            }
            if (parts.isEmpty()) return "\"\"";
            String joined = String.join(" + ", parts);
            // Ensure first operand is String so `+` always concatenates
            if (!parts.get(0).startsWith("\"")) return "\"\" + " + joined;
            return joined;
        }
        if (expr instanceof VarExpr v) {
            if (v.name().equals("self")) return "this";
            return v.name();
        }
        if (expr instanceof ListExpr l) {
            List<String> elems = new ArrayList<>();
            for (Expr e : l.elements()) elems.add(emitExpr(e));
            return "new ArrayList<>(Arrays.asList(" + String.join(", ", elems) + "))";
        }
        if (expr instanceof MapExpr m) {
            needsHelpers = true;
            List<String> args = new ArrayList<>();
            for (MapEntry e : m.entries()) {
                args.add(emitExpr(e.key()));
                args.add(emitExpr(e.value()));
            }
            return "_mapOf(" + String.join(", ", args) + ")";
        }
        if (expr instanceof IndexExpr ix) {
            needsHelpers = true;
            return "_getIndex(" + emitExpr(ix.target()) + ", " + emitExpr(ix.index()) + ")";
        }
        if (expr instanceof RangeExpr r) {
            needsHelpers = true;
            return "_range(" + emitExpr(r.start()) + ", " + emitExpr(r.end()) + ", " + r.inclusive() + ")";
        }
        if (expr instanceof UnaryExpr u) {
            return switch (u.op()) {
                case NOT -> "!(" + emitBoolExpr(u.right()) + ")";
                case MINUS -> "-(" + emitExpr(u.right()) + ")";
                case PLUS -> "+(" + emitExpr(u.right()) + ")";
                default -> emitExpr(u.right());
            };
        }
        if (expr instanceof BinaryExpr b) {
            String l = emitExpr(b.left());
            String r = emitExpr(b.right());
            return switch (b.op()) {
                case EQUAL_EQUAL -> "Objects.equals(" + l + ", " + r + ")";
                case BANG_EQUAL -> "!Objects.equals(" + l + ", " + r + ")";
                case AND -> "(" + emitBoolExpr(b.left()) + " && " + emitBoolExpr(b.right()) + ")";
                case OR -> "(" + emitBoolExpr(b.left()) + " || " + emitBoolExpr(b.right()) + ")";
                case STAR_STAR -> "Math.pow(" + l + ", " + r + ")";
                case PLUS -> l + " + " + r;
                case MINUS -> l + " - " + r;
                case STAR -> l + " * " + r;
                case SLASH -> "(double) " + l + " / " + r;
                case PERCENT -> l + " % " + r;
                case LESS -> l + " < " + r;
                case GREATER -> l + " > " + r;
                case LESS_EQUAL -> l + " <= " + r;
                case GREATER_EQUAL -> l + " >= " + r;
                case IN -> {
                    needsHelpers = true;
                    yield "_contains(" + r + ", " + l + ")";
                }
                default -> l + " == " + r;
            };
        }
        if (expr instanceof TernaryExpr t) {
            return "(" + emitBoolExpr(t.condition()) + " ? " + emitExpr(t.thenExpr()) + " : " + emitExpr(t.elseExpr()) + ")";
        }
        if (expr instanceof PipeExpr p) {
            String leftStr = emitExpr(p.left());
            if (p.right() instanceof CallExpr c) {
                List<String> args = new ArrayList<>();
                args.add(leftStr);
                for (Expr a : c.arguments()) args.add(emitExpr(a));
                return emitExpr(c.callee()) + "(" + String.join(", ", args) + ")";
            }
            return emitExpr(p.right()) + "(" + leftStr + ")";
        }
        if (expr instanceof CallExpr c) {
            String callee = emitExpr(c.callee());
            List<String> args = new ArrayList<>();
            for (Expr a : c.arguments()) args.add(emitExpr(a));
            String argsStr = String.join(", ", args);
            return switch (callee) {
                case "__print" -> "System.out.println(" + argsStr + ")";
                case "str" -> "String.valueOf(" + argsStr + ")";
                case "int" -> { needsHelpers = true; yield "_toLong(" + argsStr + ")"; }
                case "float" -> { needsHelpers = true; yield "_toDouble(" + argsStr + ")"; }
                case "len" -> { needsHelpers = true; yield "_len(" + argsStr + ")"; }
                case "push" -> { needsHelpers = true; yield "_push(" + argsStr + ")"; }
                case "pop" -> { needsHelpers = true; yield "_pop(" + argsStr + ")"; }
                case "lower" -> "String.valueOf(" + argsStr + ").toLowerCase()";
                case "upper" -> "String.valueOf(" + argsStr + ").toUpperCase()";
                default -> callee + "(" + argsStr + ")";
            };
        }
        if (expr instanceof MethodCallExpr mc) {
            String tgt = emitExpr(mc.target());
            List<String> args = new ArrayList<>();
            for (Expr a : mc.arguments()) args.add(emitExpr(a));
            String argsStr = String.join(", ", args);
            if (tgt.equals("math")) return "Math." + mc.method() + "(" + argsStr + ")";
            if (tgt.equals("time") && mc.method().equals("now")) return "System.currentTimeMillis()";
            if (tgt.equals("str")) {
                return switch (mc.method()) {
                    case "upper" -> "String.valueOf(" + args.get(0) + ").toUpperCase()";
                    case "lower" -> "String.valueOf(" + args.get(0) + ").toLowerCase()";
                    case "trim" -> "String.valueOf(" + args.get(0) + ").trim()";
                    case "contains" -> "String.valueOf(" + args.get(0) + ").contains(String.valueOf(" + args.get(1) + "))";
                    case "replace" -> "String.valueOf(" + args.get(0) + ").replace(String.valueOf(" + args.get(1) + "), String.valueOf(" + args.get(2) + "))";
                    default -> tgt + "." + mc.method() + "(" + argsStr + ")";
                };
            }
            return tgt + "." + mc.method() + "(" + argsStr + ")";
        }
        if (expr instanceof GetExpr g) {
            if (g.property() == null) return emitExpr(g.target());
            if (g.isDot() && g.property() instanceof LiteralExpr lit && lit.value() instanceof String prop) {
                String tgt = emitExpr(g.target());
                if (tgt.equals("math") && prop.equals("pi")) return "Math.PI";
                if (tgt.equals("math") && prop.equals("e")) return "Math.E";
                return tgt + "." + prop;
            }
            needsHelpers = true;
            return "_getIndex(" + emitExpr(g.target()) + ", " + emitExpr(g.property()) + ")";
        }
        if (expr instanceof NewExpr n) {
            if (n.typeName() == null) return "new LinkedHashMap<String, Object>()";
            List<String> args = new ArrayList<>();
            for (Expr a : n.args()) args.add(emitExpr(a));
            String resolved = javaAliases.getOrDefault(n.typeName(), n.typeName());
            return "new " + resolved + "(" + String.join(", ", args) + ")";
        }
        if (expr instanceof JNewExpr jn) {
            List<String> args = new ArrayList<>();
            for (Expr a : jn.arguments()) args.add(emitExpr(a));
            String resolved = javaAliases.getOrDefault(jn.className(), jn.className());
            return "new " + resolved + "(" + String.join(", ", args) + ")";
        }
        if (expr instanceof FnExpr fe) {
            String ps = String.join(", ", fe.params());
            String paramPart = fe.params().size() == 1 ? ps : "(" + ps + ")";
            if (fe.body().statements().size() == 1) {
                Stmt s = fe.body().statements().get(0);
                if (s instanceof ReturnStmt r) return paramPart + " -> " + emitExpr(r.value());
                if (s instanceof ExprStmt e) return paramPart + " -> " + emitExpr(e.expression());
            }
            return paramPart + " -> { /* multi-line lambda */ }";
        }
        if (expr instanceof ReadExpr r) {
            return "java.nio.file.Files.readString(java.nio.file.Path.of(String.valueOf(" + emitExpr(r.path()) + ")))";
        }
        return "null";
    }

    private void emitHelpers() {
        out.append("""
                // --- Jasthon runtime helpers ---
                static boolean _isTruthy(Object v) {
                    if (v == null) return false;
                    if (v instanceof Boolean b) return b;
                    if (v instanceof Number n) return n.doubleValue() != 0.0;
                    if (v instanceof String s) return !s.isEmpty();
                    if (v instanceof Collection<?> c) return !c.isEmpty();
                    if (v instanceof Map<?, ?> m) return !m.isEmpty();
                    return true;
                }
                static long _toLong(Object v) {
                    if (v instanceof Number n) return n.longValue();
                    if (v instanceof Boolean b) return b ? 1L : 0L;
                    return Long.parseLong(String.valueOf(v).trim());
                }
                static double _toDouble(Object v) {
                    if (v instanceof Number n) return n.doubleValue();
                    return Double.parseDouble(String.valueOf(v).trim());
                }
                static long _len(Object v) {
                    if (v instanceof String s) return s.length();
                    if (v instanceof Collection<?> c) return c.size();
                    if (v instanceof Map<?, ?> m) return m.size();
                    return 0L;
                }
                @SuppressWarnings("unchecked")
                static Object _push(Object list, Object val) {
                    ((List<Object>) list).add(val);
                    return val;
                }
                @SuppressWarnings("unchecked")
                static Object _pop(Object list) {
                    List<Object> l = (List<Object>) list;
                    return l.isEmpty() ? null : l.remove(l.size() - 1);
                }
                static Object _getIndex(Object target, Object idx) {
                    if (target instanceof Map<?, ?> m) return m.get(idx);
                    if (target instanceof List<?> l) {
                        int i = (int) _toLong(idx);
                        return l.get(i < 0 ? l.size() + i : i);
                    }
                    if (target instanceof String s) {
                        int i = (int) _toLong(idx);
                        return String.valueOf(s.charAt(i < 0 ? s.length() + i : i));
                    }
                    return null;
                }
                @SuppressWarnings("unchecked")
                static void _setIndex(Object target, Object idx, Object val) {
                    if (target instanceof Map<?, ?> m) ((Map<Object, Object>) m).put(idx, val);
                    else if (target instanceof List<?> l) {
                        int i = (int) _toLong(idx);
                        ((List<Object>) l).set(i < 0 ? l.size() + i : i, val);
                    }
                }
                static boolean _contains(Object container, Object item) {
                    if (container instanceof String s) return s.contains(String.valueOf(item));
                    if (container instanceof Collection<?> c) return c.contains(item);
                    if (container instanceof Map<?, ?> m) return m.containsKey(item);
                    return false;
                }
                static Map<String, Object> _mapOf(Object... kv) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
                    return m;
                }
                static List<Long> _range(long start, long end, boolean inc) {
                    List<Long> res = new ArrayList<>();
                    for (long i = start; inc ? i <= end : i < end; i++) res.add(i);
                    return res;
                }
            """);
    }

    private static String quoteJava(String s) {
        return "\"" + s.replace("\\", "\\\\")
                       .replace("\"", "\\\"")
                       .replace("\n", "\\n")
                       .replace("\r", "\\r")
                       .replace("\t", "\\t") + "\"";
    }
}
