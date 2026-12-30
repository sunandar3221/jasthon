package dev.jasthon;

import dev.jasthon.AST.*;

import java.util.*;

public final class Converter {
    public enum Target { FASTHON, JASTHON }

    private final Target target;
    private final StringBuilder out = new StringBuilder();
    private int indent = 0;
    private final Set<String> autoUses = new LinkedHashSet<>();
    private final Set<String> existingUses = new HashSet<>();
    private final Map<String, String> javaAliases = new HashMap<>();

    public Converter(Target target) {
        this.target = target;
    }

    public static String convert(String source, Target target) {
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
        return new Converter(target).emitProgram(program);
    }

    public String emitProgram(BlockStmt program) {
        // Pre-scan existing `use` and `jimport` statements
        for (Stmt s : program.statements()) {
            if (s instanceof UseStmt u) existingUses.add(u.moduleName());
            if (s instanceof JImportStmt ji && !ji.isWildcard()) {
                String simple = ji.alias() != null ? ji.alias()
                    : ji.className().substring(ji.className().lastIndexOf('.') + 1);
                javaAliases.put(simple, ji.className());
            }
        }

        // Emit body into temporary buffer so we can prepend any auto-injected `use` modules
        StringBuilder bodyBuf = new StringBuilder();
        StringBuilder saved = this.out;
        List<String> lines = new ArrayList<>();
        for (Stmt s : program.statements()) {
            bodyBuf.append(renderStmtToString(s));
        }

        StringBuilder result = new StringBuilder();
        if (target == Target.FASTHON) {
            result.append("# Dikonversi otomatis dari Jasthon -> FasthonJIT\n");
            for (String u : autoUses) {
                if (!existingUses.contains(u)) {
                    result.append("use ").append(u).append("\n");
                }
            }
            if (!autoUses.isEmpty()) result.append("\n");
        } else {
            result.append("# Dikonversi otomatis dari FasthonJIT -> Jasthon\n");
        }
        result.append(bodyBuf);
        return result.toString();
    }

    private String renderStmtToString(Stmt stmt) {
        int prevLen = out.length();
        emitStmt(stmt);
        String chunk = out.substring(prevLen);
        out.setLength(prevLen);
        return chunk;
    }

    private void pad() {
        out.append("    ".repeat(Math.max(0, indent)));
    }

    private void line(String text) {
        pad();
        out.append(text).append("\n");
    }

    private void emitBlock(BlockStmt block) {
        if (block == null) return;
        for (Stmt s : block.statements()) {
            emitStmt(s);
        }
    }

    private void emitStmt(Stmt stmt) {
        if (stmt == null) return;

        if (stmt instanceof BlockStmt b) {
            emitBlock(b);
        } else if (stmt instanceof ExprStmt e) {
            line(emitExpr(e.expression()));
        } else if (stmt instanceof AssignStmt a) {
            String prefix = a.hasVarKeyword() ? "var " : "";
            line(prefix + a.name() + " = " + emitExpr(a.value()));
        } else if (stmt instanceof IndexAssignStmt ia) {
            String tgt = emitExpr(ia.target());
            String val = emitExpr(ia.value());
            if (ia.isDot() && ia.index() instanceof LiteralExpr lit && lit.value() instanceof String s) {
                line(tgt + "." + s + " = " + val);
            } else {
                line(tgt + "[" + emitExpr(ia.index()) + "] = " + val);
            }
        } else if (stmt instanceof PrintStmt p) {
            String kw = p.silent() ? "silent_print" : "print";
            if (p.arguments().isEmpty()) {
                line(kw + "()");
            } else {
                List<String> args = new ArrayList<>();
                for (Expr a : p.arguments()) args.add(emitExpr(a));
                line(kw + "(" + String.join(", ", args) + ")");
            }
        } else if (stmt instanceof WriteStmt w) {
            line("write(" + emitExpr(w.path()) + ", " + emitExpr(w.content()) + ")");
        } else if (stmt instanceof SetStmt s) {
            if (target == Target.JASTHON && s.property() instanceof LiteralExpr lit && lit.value() instanceof String prop && isValidIdent(prop)) {
                line(emitExpr(s.target()) + "." + prop + " = " + emitExpr(s.value()));
            } else {
                line("set " + emitExpr(s.target()) + " " + emitExpr(s.property()) + " " + emitExpr(s.value()));
            }
        } else if (stmt instanceof AppStmt a) {
            line("app " + emitExpr(a.title()));
        } else if (stmt instanceof WindowStmt w) {
            line("window " + emitExpr(w.width()) + " " + emitExpr(w.height()));
        } else if (stmt instanceof RunStmt r) {
            line(r.duration() != null ? "run " + emitExpr(r.duration()) : "run");
        } else if (stmt instanceof UseStmt u) {
            String mod = u.quoted() ? "\"" + u.moduleName() + "\"" : u.moduleName();
            if (target == Target.JASTHON && u.alias() != null && !u.alias().isEmpty()) {
                line("use " + mod + " as " + u.alias());
            } else {
                line("use " + mod);
            }
        } else if (stmt instanceof JImportStmt ji) {
            if (target == Target.JASTHON) {
                String asPart = ji.alias() != null ? " as " + ji.alias() : "";
                line("jimport " + ji.className() + asPart);
            } else {
                // Lower known Java imports to FasthonJIT stdlib equivalents
                if (ji.className().equals("java.lang.Math")) {
                    autoUses.add("math");
                    line("# [Jasthon] jimport java.lang.Math -> use math");
                } else if (ji.className().startsWith("java.time.")) {
                    autoUses.add("time");
                    line("# [Jasthon] jimport " + ji.className() + " -> use time");
                } else if (ji.className().equals("java.util.ArrayList") || ji.className().equals("java.util.HashMap")) {
                    line("# [Jasthon] jimport " + ji.className() + " -> list/map bawaan Fasthon");
                } else {
                    String asPart = ji.alias() != null ? " as " + ji.alias() : "";
                    line("# [Jasthon] jimport " + ji.className() + asPart + " (khusus JVM)");
                }
            }
        } else if (stmt instanceof IfStmt iff) {
            emitIfStmt(iff, false);
        } else if (stmt instanceof LoopStmt l) {
            line("loop " + emitExpr(l.count()));
            indent++;
            emitBlock(l.body());
            indent--;
            line("end");
        } else if (stmt instanceof WhileStmt w) {
            line("while " + emitExpr(w.condition()));
            indent++;
            emitBlock(w.body());
            indent--;
            line("end");
        } else if (stmt instanceof RepeatStmt r) {
            line("repeat");
            indent++;
            emitBlock(r.body());
            indent--;
            line("until " + emitExpr(r.untilCondition()));
        } else if (stmt instanceof ForStmt f) {
            String stepStr = (f.step() instanceof LiteralExpr lit && Long.valueOf(1L).equals(lit.value()))
                ? "" : ", " + emitExpr(f.step());
            if (!f.inclusive() && stepStr.isEmpty()) {
                line("for " + f.varName() + " in " + emitExpr(f.start()) + "..<" + emitExpr(f.end()) + " do");
            } else {
                line("for " + f.varName() + " = " + emitExpr(f.start()) + ", " + emitExpr(f.end()) + stepStr + " do");
            }
            indent++;
            emitBlock(f.body());
            indent--;
            line("end");
        } else if (stmt instanceof ForInStmt fi) {
            line("for " + fi.varName() + " in " + emitExpr(fi.iterable()) + " do");
            indent++;
            emitBlock(fi.body());
            indent--;
            line("end");
        } else if (stmt instanceof MatchStmt m) {
            line("match " + emitExpr(m.subject()));
            indent++;
            for (MatchCase mc : m.cases()) {
                List<String> pats = new ArrayList<>();
                for (Expr p : mc.patterns()) pats.add(emitExpr(p));
                line("case " + String.join(", ", pats));
                indent++;
                emitBlock(mc.body());
                indent--;
            }
            if (m.elseBranch() != null) {
                line("else");
                indent++;
                emitBlock(m.elseBranch());
                indent--;
            }
            indent--;
            line("end");
        } else if (stmt instanceof FnDeclStmt fn) {
            line("fn " + fn.name() + "(" + String.join(", ", fn.params()) + ")");
            indent++;
            emitBlock(fn.body());
            indent--;
            line("end");
        } else if (stmt instanceof ReturnStmt r) {
            line(r.value() != null ? "return " + emitExpr(r.value()) : "return");
        } else if (stmt instanceof BreakStmt) {
            line("break");
        } else if (stmt instanceof ContinueStmt) {
            line("continue");
        } else if (stmt instanceof TryStmt tr) {
            if (target == Target.JASTHON) {
                line("try");
                indent++;
                emitBlock(tr.tryBlock());
                indent--;
                if (tr.catchBlock() != null) {
                    line(tr.catchVar() != null ? "catch " + tr.catchVar() : "catch");
                    indent++;
                    emitBlock(tr.catchBlock());
                    indent--;
                }
                if (tr.finallyBlock() != null) {
                    line("finally");
                    indent++;
                    emitBlock(tr.finallyBlock());
                    indent--;
                }
                line("end");
            } else {
                // Lower try/catch/finally into valid runnable FasthonJIT statements with clear annotations
                line("# [Jasthon->Fasthon] try block (FasthonJIT tidak memiliki try/catch native)");
                emitBlock(tr.tryBlock());
                if (tr.catchBlock() != null) {
                    String cv = tr.catchVar() != null ? tr.catchVar() : "_err";
                    line("# catch " + cv + ":");
                    line("if false");
                    indent++;
                    line(cv + " = \"\"");
                    emitBlock(tr.catchBlock());
                    indent--;
                    line("end");
                }
                if (tr.finallyBlock() != null) {
                    line("# finally:");
                    emitBlock(tr.finallyBlock());
                }
            }
        } else if (stmt instanceof ThrowStmt th) {
            if (target == Target.JASTHON) {
                line("throw " + emitExpr(th.value()));
            } else {
                line("# [Jasthon->Fasthon] throw");
                line("print(\"Error: \" + str(" + emitExpr(th.value()) + "))");
            }
        } else if (stmt instanceof ClassDeclStmt cd) {
            if (target == Target.JASTHON) {
                String ext = cd.superClass() != null ? " extends " + cd.superClass() : "";
                line("class " + cd.name() + ext);
                indent++;
                for (AssignStmt f : cd.fields()) {
                    line(f.name() + " = " + emitExpr(f.value()));
                }
                for (FnDeclStmt m : cd.methods()) {
                    emitStmt(m);
                }
                indent--;
                line("end");
            } else {
                // Lower Jasthon class -> runnable FasthonJIT factory function returning object map!
                line("# [Jasthon->Fasthon] class " + cd.name()
                    + (cd.superClass() != null ? " extends " + cd.superClass() : ""));
                FnDeclStmt initMethod = null;
                for (FnDeclStmt m : cd.methods()) {
                    if (m.name().equals("init")) { initMethod = m; break; }
                }
                List<String> ctorParams = initMethod != null ? initMethod.params() : List.of();
                line("fn " + cd.name() + "(" + String.join(", ", ctorParams) + ")");
                indent++;
                if (cd.superClass() != null) {
                    line("self = " + cd.superClass() + "()");
                } else {
                    line("self = new");
                }
                for (AssignStmt f : cd.fields()) {
                    line("self." + f.name() + " = " + emitExpr(f.value()));
                }
                for (FnDeclStmt m : cd.methods()) {
                    if (m.name().equals("init")) continue;
                    line("self." + m.name() + " = fn(" + String.join(", ", m.params()) + ")");
                    indent++;
                    emitBlock(m.body());
                    indent--;
                    line("end");
                }
                if (initMethod != null) {
                    emitBlock(initMethod.body());
                }
                line("return self");
                indent--;
                line("end");
            }
        }
    }

    private void emitIfStmt(IfStmt iff, boolean isElif) {
        String kw = isElif ? "elif " : "if ";
        line(kw + emitExpr(iff.condition()));
        indent++;
        emitBlock(iff.thenBranch());
        indent--;
        if (iff.elseBranch() != null) {
            if (iff.elseBranch().statements().size() == 1
                    && iff.elseBranch().statements().get(0) instanceof IfStmt nested) {
                emitIfStmt(nested, true);
            } else {
                line("else");
                indent++;
                emitBlock(iff.elseBranch());
                indent--;
            }
        }
        if (!isElif) line("end");
    }

    private String emitExpr(Expr expr) {
        if (expr == null) return "nil";

        if (expr instanceof LiteralExpr lit) {
            if (lit.value() == null) return "nil";
            if (lit.value() instanceof String s) return quoteString(s);
            if (lit.rawLexeme() != null) return lit.rawLexeme();
            return JasthonValue.stringify(lit.value());
        }
        if (expr instanceof InterpStringExpr is) {
            StringBuilder sb = new StringBuilder("\"");
            for (InterpPart part : is.parts()) {
                if (part.isExpr()) {
                    sb.append("${").append(emitExpr(part.expr())).append("}");
                } else {
                    sb.append(escapeString(part.text()));
                }
            }
            sb.append("\"");
            return sb.toString();
        }
        if (expr instanceof VarExpr v) return v.name();
        if (expr instanceof ListExpr l) {
            List<String> elems = new ArrayList<>();
            for (Expr e : l.elements()) elems.add(emitExpr(e));
            return "[" + String.join(", ", elems) + "]";
        }
        if (expr instanceof MapExpr m) {
            List<String> entries = new ArrayList<>();
            for (MapEntry e : m.entries()) {
                String k = (e.key() instanceof LiteralExpr lit && lit.value() instanceof String s && isValidIdent(s))
                    ? s : emitExpr(e.key());
                entries.add(k + ": " + emitExpr(e.value()));
            }
            return "{ " + String.join(", ", entries) + " }";
        }
        if (expr instanceof IndexExpr ix) {
            return emitExpr(ix.target()) + "[" + emitExpr(ix.index()) + "]";
        }
        if (expr instanceof SliceExpr sl) {
            String s = sl.start() != null ? emitExpr(sl.start()) : "";
            String e = sl.end() != null ? emitExpr(sl.end()) : "";
            String st = sl.step() != null ? ":" + emitExpr(sl.step()) : "";
            return emitExpr(sl.target()) + "[" + s + ":" + e + st + "]";
        }
        if (expr instanceof RangeExpr r) {
            return emitExpr(r.start()) + (r.inclusive() ? ".." : "..<") + emitExpr(r.end());
        }
        if (expr instanceof UnaryExpr u) {
            String op = switch (u.op()) {
                case NOT -> "not ";
                case MINUS -> "-";
                case PLUS -> "+";
                default -> "";
            };
            return op + emitExpr(u.right());
        }
        if (expr instanceof BinaryExpr b) {
            String op = switch (b.op()) {
                case PLUS -> "+";
                case MINUS -> "-";
                case STAR -> "*";
                case SLASH -> "/";
                case PERCENT -> "%";
                case STAR_STAR -> "**";
                case EQUAL_EQUAL -> "==";
                case BANG_EQUAL -> "!=";
                case LESS -> "<";
                case GREATER -> ">";
                case LESS_EQUAL -> "<=";
                case GREATER_EQUAL -> ">=";
                case AND -> "and";
                case OR -> "or";
                case IN -> "in";
                default -> "?";
            };
            return emitExpr(b.left()) + " " + op + " " + emitExpr(b.right());
        }
        if (expr instanceof TernaryExpr t) {
            return "(" + emitExpr(t.condition()) + " ? " + emitExpr(t.thenExpr()) + " : " + emitExpr(t.elseExpr()) + ")";
        }
        if (expr instanceof PipeExpr p) {
            if (target == Target.JASTHON) {
                return emitExpr(p.left()) + " |> " + emitExpr(p.right());
            }
            // Lower pipe operator: a |> f(b) -> f(a, b) ; a |> g -> g(a)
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
            List<String> args = new ArrayList<>();
            for (Expr a : c.arguments()) args.add(emitExpr(a));
            String calleeStr = emitExpr(c.callee());
            if (calleeStr.equals("__print")) calleeStr = "print";
            return calleeStr + "(" + String.join(", ", args) + ")";
        }
        if (expr instanceof MethodCallExpr mc) {
            String targetStr = emitExpr(mc.target());
            List<String> args = new ArrayList<>();
            for (Expr a : mc.arguments()) args.add(emitExpr(a));
            String argsStr = String.join(", ", args);

            if (target == Target.FASTHON) {
                String full = targetStr + "." + mc.method();
                String mapped = mapJavaCallToFasthon(full, argsStr);
                if (mapped != null) return mapped;
            }
            return targetStr + "." + mc.method() + "(" + argsStr + ")";
        }
        if (expr instanceof GetExpr g) {
            if (g.property() == null) {
                return "get(" + emitExpr(g.target()) + ")";
            }
            if (g.isDot() && g.property() instanceof LiteralExpr lit && lit.value() instanceof String prop) {
                return emitExpr(g.target()) + "." + prop;
            }
            if (target == Target.JASTHON && g.property() instanceof LiteralExpr lit && lit.value() instanceof String prop && isValidIdent(prop)) {
                return emitExpr(g.target()) + "." + prop;
            }
            return "get " + emitExpr(g.target()) + " " + emitExpr(g.property());
        }
        if (expr instanceof ReadExpr r) {
            return "read(" + emitExpr(r.path()) + ")";
        }
        if (expr instanceof SendExpr s) {
            return "send(" + emitExpr(s.target()) + ", " + emitExpr(s.data()) + ")";
        }
        if (expr instanceof NewExpr n) {
            if (n.typeName() == null) return "new";
            List<String> args = new ArrayList<>();
            for (Expr a : n.args()) args.add(emitExpr(a));
            if (target == Target.FASTHON) {
                return mapJavaNewToFasthon(n.typeName(), args);
            }
            return "new " + n.typeName() + "(" + String.join(", ", args) + ")";
        }
        if (expr instanceof JNewExpr jn) {
            List<String> args = new ArrayList<>();
            for (Expr a : jn.arguments()) args.add(emitExpr(a));
            if (target == Target.JASTHON) {
                return "jnew " + jn.className() + "(" + String.join(", ", args) + ")";
            }
            return mapJavaNewToFasthon(jn.className(), args);
        }
        if (expr instanceof FnExpr fe) {
            String paramsStr = String.join(", ", fe.params());
            if (fe.isArrow()) {
                if (target == Target.JASTHON) {
                    String p = fe.params().size() == 1 ? fe.params().get(0) : "(" + paramsStr + ")";
                    String bodyExpr = extractSingleReturn(fe.body());
                    return p + " => " + bodyExpr;
                }
                // Lower arrow lambda -> FasthonJIT inline fn expression!
                String bodyExpr = extractSingleReturn(fe.body());
                return "fn(" + paramsStr + ") return " + bodyExpr + " end";
            }
            if (fe.body().statements().size() == 1) {
                String single = renderStmtToString(fe.body().statements().get(0)).trim();
                return "fn(" + paramsStr + ") " + single + " end";
            }
            StringBuilder sb = new StringBuilder("fn(" + paramsStr + ")\n");
            indent++;
            for (Stmt s : fe.body().statements()) sb.append(renderStmtToString(s));
            indent--;
            sb.append("    ".repeat(Math.max(0, indent))).append("end");
            return sb.toString();
        }
        if (expr instanceof IfExpr ie) {
            String thenStr = ie.thenBranch().statements().isEmpty() ? "nil"
                : renderStmtToString(ie.thenBranch().statements().get(0)).trim();
            String elseStr = (ie.elseBranch() != null && !ie.elseBranch().statements().isEmpty())
                ? " else " + renderStmtToString(ie.elseBranch().statements().get(0)).trim() : "";
            return "if " + emitExpr(ie.condition()) + " then " + thenStr + elseStr + " end";
        }
        if (expr instanceof LoopExpr le) {
            if (le.body().statements().size() == 1) {
                return "loop " + emitExpr(le.count()) + " " + renderStmtToString(le.body().statements().get(0)).trim() + " end";
            }
            StringBuilder sb = new StringBuilder("loop " + emitExpr(le.count()) + "\n");
            indent++;
            for (Stmt s : le.body().statements()) sb.append(renderStmtToString(s));
            indent--;
            sb.append("    ".repeat(Math.max(0, indent))).append("end");
            return sb.toString();
        }
        return "nil";
    }

    private String mapJavaCallToFasthon(String fullCall, String argsStr) {
        String resolved = fullCall;
        int dotIdx = fullCall.indexOf('.');
        if (dotIdx > 0) {
            String root = fullCall.substring(0, dotIdx);
            if (javaAliases.containsKey(root)) {
                resolved = javaAliases.get(root) + fullCall.substring(dotIdx);
            }
        }
        if (resolved.startsWith("java.lang.Math.") || resolved.startsWith("Math.")) {
            autoUses.add("math");
            String method = resolved.substring(resolved.lastIndexOf('.') + 1);
            return "math." + method + "(" + argsStr + ")";
        }
        if (resolved.equals("java.lang.System.currentTimeMillis") || resolved.equals("System.currentTimeMillis")) {
            autoUses.add("time");
            return "time.now()";
        }
        if (resolved.equals("java.lang.System.out.println") || resolved.equals("System.out.println")) {
            return "print(" + argsStr + ")";
        }
        if (resolved.equals("java.lang.Integer.parseInt") || resolved.equals("Integer.parseInt")) {
            return "int(" + argsStr + ")";
        }
        if (resolved.equals("java.lang.Double.parseDouble") || resolved.equals("Double.parseDouble")) {
            return "float(" + argsStr + ")";
        }
        if (resolved.equals("java.lang.String.valueOf") || resolved.equals("String.valueOf")) {
            return "str(" + argsStr + ")";
        }
        return null;
    }

    private String mapJavaNewToFasthon(String className, List<String> args) {
        String resolved = javaAliases.getOrDefault(className, className);
        if (resolved.equals("java.util.ArrayList") || resolved.equals("ArrayList")) {
            return "[]";
        }
        if (resolved.equals("java.util.HashMap") || resolved.equals("HashMap")
                || resolved.equals("java.util.LinkedHashMap") || resolved.equals("LinkedHashMap")) {
            return "new";
        }
        if (resolved.equals("java.lang.StringBuilder") || resolved.equals("StringBuilder")) {
            return args.isEmpty() ? "\"\"" : "str(" + args.get(0) + ")";
        }
        String safeName = className.replace('.', '_');
        return safeName + "(" + String.join(", ", args) + ")";
    }

    private String extractSingleReturn(BlockStmt body) {
        if (body == null || body.statements().isEmpty()) return "nil";
        Stmt first = body.statements().get(0);
        if (first instanceof ReturnStmt r) return r.value() != null ? emitExpr(r.value()) : "nil";
        if (first instanceof ExprStmt e) return emitExpr(e.expression());
        return "nil";
    }

    private static boolean isValidIdent(String s) {
        if (s == null || s.isEmpty()) return false;
        if (!Character.isJavaIdentifierStart(s.charAt(0))) return false;
        for (int i = 1; i < s.length(); i++) {
            if (!Character.isJavaIdentifierPart(s.charAt(i))) return false;
        }
        return true;
    }

    private static String escapeString(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("$", "\\$");
    }

    private static String quoteString(String s) {
        return "\"" + escapeString(s) + "\"";
    }
}
