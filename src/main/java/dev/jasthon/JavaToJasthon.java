package dev.jasthon;

import java.util.*;
import java.util.regex.*;

/**
 * Converts Java source code into clean, readable, runnable Jasthon (.jsn).
 * Preserves Java imports, libraries, methods, classes, control flow, and comments.
 */
public final class JavaToJasthon {
    private JavaToJasthon() {}

    private enum BlockKind { WRAPPER_CLASS, MAIN_METHOD, CLASS, METHOD, IF, ELSE, FOR, WHILE, TRY, CATCH, FINALLY, OTHER }

    public static String convert(String javaSource) {
        String src = javaSource.replace("\r\n", "\n").replace("\r", "\n");
        String[] rawLines = src.split("\n", -1);

        StringBuilder out = new StringBuilder();
        out.append("# Dikonversi otomatis dari Java -> Jasthon\n");

        Deque<BlockKind> stack = new ArrayDeque<>();
        int indent = 0;
        boolean inWrapperClass = false;
        boolean sawMain = false;

        // Pre-scan: detect if file contains `public static void main(`
        for (String rl : rawLines) {
            if (rl.contains("static void main(") || rl.contains("static void main (")) {
                sawMain = true;
                break;
            }
        }

        for (int idx = 0; idx < rawLines.length; idx++) {
            String raw = rawLines[idx];
            String trimmed = raw.trim();

            if (trimmed.isEmpty()) {
                out.append("\n");
                continue;
            }

            // Preserve comments
            if (trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*") || trimmed.startsWith("*/")) {
                emit(out, indent, trimmed);
                continue;
            }

            // Package declaration -> comment
            if (trimmed.startsWith("package ") && trimmed.endsWith(";")) {
                emit(out, indent, "# " + trimmed.substring(0, trimmed.length() - 1));
                continue;
            }

            // Java import -> jimport
            if (trimmed.startsWith("import ") && trimmed.endsWith(";")) {
                String imp = trimmed.substring(7, trimmed.length() - 1).trim();
                if (imp.startsWith("static ")) imp = imp.substring(7).trim();
                emit(out, indent, "jimport " + imp);
                continue;
            }

            // Annotations like @Override, @SuppressWarnings(...)
            if (trimmed.startsWith("@")) {
                continue;
            }

            // Closing brace possibly followed by else / else if / catch / finally
            if (trimmed.startsWith("}")) {
                String rest = trimmed.substring(1).trim();
                BlockKind popped = stack.isEmpty() ? BlockKind.OTHER : stack.pop();

                if (rest.startsWith("else if")) {
                    indent = Math.max(0, indent - 1);
                    String cond = extractParenContent(rest, rest.indexOf('('));
                    emit(out, indent, "elif " + convertExpr(cond));
                    stack.push(BlockKind.IF);
                    indent++;
                    continue;
                }
                if (rest.startsWith("else")) {
                    indent = Math.max(0, indent - 1);
                    emit(out, indent, "else");
                    stack.push(BlockKind.ELSE);
                    indent++;
                    continue;
                }
                if (rest.startsWith("catch")) {
                    indent = Math.max(0, indent - 1);
                    String inside = extractParenContent(rest, rest.indexOf('('));
                    String errVar = extractCatchVar(inside);
                    emit(out, indent, "catch " + errVar);
                    stack.push(BlockKind.CATCH);
                    indent++;
                    continue;
                }
                if (rest.startsWith("finally")) {
                    indent = Math.max(0, indent - 1);
                    emit(out, indent, "finally");
                    stack.push(BlockKind.FINALLY);
                    indent++;
                    continue;
                }

                if (popped == BlockKind.WRAPPER_CLASS || popped == BlockKind.MAIN_METHOD) {
                    // Don't emit `end` for unwrapped outer class or main()
                    continue;
                }
                indent = Math.max(0, indent - 1);
                emit(out, indent, "end");
                continue;
            }

            // Class declaration
            Matcher clsM = Pattern.compile("^(?:(?:public|private|protected|static|final|abstract)\\s+)*class\\s+([A-Za-z_][A-Za-z0-9_]*)(?:\\s+extends\\s+([A-Za-z_][A-Za-z0-9_]*))?.*\\{\\s*$").matcher(trimmed);
            if (clsM.matches()) {
                String clsName = clsM.group(1);
                String superCls = clsM.group(2);
                if (!inWrapperClass && sawMain && stack.isEmpty()) {
                    inWrapperClass = true;
                    stack.push(BlockKind.WRAPPER_CLASS);
                    emit(out, indent, "# class " + clsName);
                } else {
                    String ext = superCls != null ? " extends " + superCls : "";
                    emit(out, indent, "class " + clsName + ext);
                    stack.push(BlockKind.CLASS);
                    indent++;
                }
                continue;
            }

            // main(String[] args) -> unwrap into top-level Jasthon statements
            if (trimmed.contains("static void main(") || trimmed.contains("static void main (")) {
                stack.push(BlockKind.MAIN_METHOD);
                continue;
            }

            // Method / constructor declaration ending with '{'
            if (trimmed.endsWith("{") && isMethodDeclaration(trimmed)) {
                String header = trimmed.substring(0, trimmed.length() - 1).trim();
                // strip throws ...
                header = header.replaceAll("\\s+throws\\s+[A-Za-z0-9_.,\\s]+$", "").trim();
                header = stripModifiers(header);
                int lp = header.indexOf('(');
                int rp = header.lastIndexOf(')');
                if (lp > 0 && rp > lp) {
                    String before = header.substring(0, lp).trim();
                    String paramsRaw = header.substring(lp + 1, rp).trim();
                    String[] nameParts = before.split("\\s+");
                    String methodName = nameParts[nameParts.length - 1];
                    boolean isConstructor = nameParts.length == 1 && !stack.isEmpty() && stack.peek() == BlockKind.CLASS;
                    if (isConstructor) methodName = "init";
                    String params = convertParamList(paramsRaw);
                    emit(out, indent, "fn " + methodName + "(" + params + ")");
                    stack.push(BlockKind.METHOD);
                    indent++;
                    continue;
                }
            }

            // Control flow blocks
            if (trimmed.startsWith("if ") || trimmed.startsWith("if(")) {
                String cond = extractParenContent(trimmed, trimmed.indexOf('('));
                emit(out, indent, "if " + convertExpr(cond));
                if (trimmed.endsWith("{")) {
                    stack.push(BlockKind.IF);
                    indent++;
                } else {
                    String body = trimmed.substring(findMatchingParen(trimmed, trimmed.indexOf('(')) + 1).trim();
                    emit(out, indent + 1, convertSingleStatement(body));
                    emit(out, indent, "end");
                }
                continue;
            }

            if (trimmed.startsWith("while ") || trimmed.startsWith("while(")) {
                String cond = extractParenContent(trimmed, trimmed.indexOf('('));
                emit(out, indent, "while " + convertExpr(cond));
                stack.push(BlockKind.WHILE);
                indent++;
                continue;
            }

            if (trimmed.startsWith("try ") || trimmed.startsWith("try{") || trimmed.equals("try {")) {
                emit(out, indent, "try");
                stack.push(BlockKind.TRY);
                indent++;
                continue;
            }

            if (trimmed.startsWith("for ") || trimmed.startsWith("for(")) {
                String inside = extractParenContent(trimmed, trimmed.indexOf('('));
                emit(out, indent, convertForHeader(inside));
                stack.push(BlockKind.FOR);
                indent++;
                continue;
            }

            // Simple single-line statement
            emit(out, indent, convertSingleStatement(trimmed));
        }

        // Clean extra leading/trailing blank lines
        return out.toString().replaceAll("\n{3,}", "\n\n").trim() + "\n";
    }

    private static boolean isMethodDeclaration(String line) {
        String s = line.trim();
        if (s.startsWith("if") || s.startsWith("for") || s.startsWith("while")
                || s.startsWith("switch") || s.startsWith("catch") || s.startsWith("try")
                || s.startsWith("else") || s.startsWith("finally") || s.startsWith("synchronized")) {
            return false;
        }
        return s.contains("(") && s.contains(")");
    }

    private static String stripModifiers(String s) {
        return s.replaceAll("^(?:(?:public|private|protected|static|final|abstract|synchronized|native)\\s+)+", "").trim();
    }

    private static String convertParamList(String raw) {
        if (raw.isEmpty()) return "";
        List<String> names = new ArrayList<>();
        for (String part : raw.split(",")) {
            String p = removeGenerics(part.trim()).replace("...", "").replaceAll("\\[\\]", "");
            String[] toks = p.split("\\s+");
            if (toks.length > 0) names.add(toks[toks.length - 1]);
        }
        return String.join(", ", names);
    }

    private static String extractCatchVar(String inside) {
        String clean = inside.trim();
        if (clean.isEmpty()) return "err";
        String[] toks = clean.split("\\s+");
        return toks[toks.length - 1];
    }

    private static String convertForHeader(String inside) {
        // Enhanced for: Type item : collection
        if (inside.contains(":") && !inside.contains(";")) {
            String[] parts = inside.split(":", 2);
            String lhs = removeGenerics(parts[0].trim());
            String[] lhsToks = lhs.split("\\s+");
            String varName = lhsToks[lhsToks.length - 1];
            return "each " + varName + " in " + convertExpr(parts[1].trim());
        }
        // Classic C-style for: int i = 0; i < 10; i++
        String[] parts = inside.split(";");
        if (parts.length == 3) {
            String init = stripTypeDecl(parts[0].trim());
            String cond = parts[1].trim();
            String step = parts[2].trim();
            Matcher im = Pattern.compile("^([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*(.+)$").matcher(init);
            if (im.matches()) {
                String var = im.group(1);
                String start = convertExpr(im.group(2));
                String end = "";
                if (cond.contains("<=")) end = convertExpr(cond.split("<=", 2)[1].trim());
                else if (cond.contains("<")) end = "(" + convertExpr(cond.split("<", 2)[1].trim()) + ") - 1";
                else if (cond.contains(">=")) end = convertExpr(cond.split(">=", 2)[1].trim());
                else if (cond.contains(">")) end = "(" + convertExpr(cond.split(">", 2)[1].trim()) + ") + 1";
                String stepStr = "";
                if (step.equals(var + "++") || step.equals("++" + var)) stepStr = "";
                else if (step.equals(var + "--") || step.equals("--" + var)) stepStr = ", -1";
                else if (step.contains("+=")) stepStr = ", " + convertExpr(step.split("\\+=", 2)[1].trim());
                else if (step.contains("-=")) stepStr = ", -" + convertExpr(step.split("-=", 2)[1].trim());
                if (!end.isEmpty()) {
                    return "for " + var + " = " + start + ", " + end + stepStr + " do";
                }
            }
        }
        return "# for (" + inside + ")";
    }

    private static String convertSingleStatement(String stmt) {
        String s = stmt.trim();
        if (s.endsWith(";")) s = s.substring(0, s.length() - 1).trim();
        if (s.isEmpty()) return "";

        // System.out.println(...)
        if (s.startsWith("System.out.println(") && s.endsWith(")")) {
            String inner = s.substring("System.out.println(".length(), s.length() - 1).trim();
            return "print(" + convertExpr(inner) + ")";
        }

        // throw new SomeException(msg)
        Matcher throwM = Pattern.compile("^throw\\s+new\\s+[A-Za-z0-9_.]+\\((.*)\\)$").matcher(s);
        if (throwM.matches()) {
            return "throw " + convertExpr(throwM.group(1));
        }
        if (s.startsWith("throw ")) {
            return "throw " + convertExpr(s.substring(6).trim());
        }

        // return ...
        if (s.equals("return")) return "return";
        if (s.startsWith("return ")) return "return " + convertExpr(s.substring(7).trim());

        // break / continue
        if (s.equals("break") || s.equals("continue")) return s;

        // i++ / i--
        if (s.matches("^[A-Za-z_][A-Za-z0-9_]*\\+\\+$")) {
            String v = s.substring(0, s.length() - 2);
            return v + " += 1";
        }
        if (s.matches("^[A-Za-z_][A-Za-z0-9_]*--$")) {
            String v = s.substring(0, s.length() - 2);
            return v + " -= 1";
        }

        // Strip Java modifiers & type declarations: `String nama = "Budi"` -> `nama = "Budi"`
        s = stripModifiers(s);
        s = stripTypeDecl(s);
        return convertExpr(s);
    }

    private static String stripTypeDecl(String s) {
        // Match: TypeName<...> varName = expr  OR  var varName = expr  OR  TypeName[] varName = expr
        if (!s.contains("=")) return s;
        int eq = findTopLevelAssign(s);
        if (eq <= 0) return s;
        String lhs = removeGenerics(s.substring(0, eq).trim());
        String rhs = s.substring(eq + 1).trim();
        // Keep compound assignment operators intact
        char beforeEq = s.charAt(eq - 1);
        String op = (beforeEq == '+' || beforeEq == '-' || beforeEq == '*' || beforeEq == '/' || beforeEq == '%')
            ? (beforeEq + "=") : "=";
        if (op.length() == 2) lhs = lhs.substring(0, lhs.length() - 1).trim();

        String[] toks = lhs.split("\\s+");
        if (toks.length >= 2) {
            // Drop Java type token(s), keep variable name
            String varName = toks[toks.length - 1];
            return varName + " " + op + " " + rhs;
        }
        return lhs + " " + op + " " + rhs;
    }

    private static int findTopLevelAssign(String s) {
        int paren = 0, bracket = 0;
        boolean inStr = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) inStr = !inStr;
            if (inStr) continue;
            if (c == '(') paren++;
            else if (c == ')') paren--;
            else if (c == '[') bracket++;
            else if (c == ']') bracket--;
            else if (c == '=' && paren == 0 && bracket == 0) {
                char next = i + 1 < s.length() ? s.charAt(i + 1) : '\0';
                char prev = i > 0 ? s.charAt(i - 1) : '\0';
                if (next == '=' || prev == '=' || prev == '!' || prev == '<' || prev == '>') continue;
                return i;
            }
        }
        return -1;
    }

    private static String convertExpr(String expr) {
        String e = expr.trim();
        // Remove numeric L/l/d/f suffixes outside strings
        e = removeGenerics(e);
        e = e.replaceAll("\\bnew\\s+ArrayList\\s*\\(\\s*Arrays\\.asList\\((.*?)\\)\\s*\\)", "[$1]");
        e = e.replaceAll("\\bnew\\s+LinkedHashMap\\s*\\(\\s*\\)", "new");
        e = e.replace("System.out.println(", "print(");
        e = e.replace("this.", "self.");
        e = e.replaceAll("\\bnull\\b", "nil");
        e = e.replace(" && ", " and ");
        e = e.replace(" || ", " or ");
        e = e.replace(" -> ", " => ");
        e = e.replaceAll("(\\b\\d+)[Ll]\\b", "$1");
        e = e.replaceAll("\\bString\\.valueOf\\(([^()]+)\\)", "str($1)");
        e = e.replaceAll("\\bMath\\.sqrt\\(", "java.lang.Math.sqrt(");
        return e;
    }

    private static String removeGenerics(String s) {
        // Strip Java generic type args like ArrayList<String> or Map<String, Object> or <>
        return s.replaceAll("<[A-Za-z0-9_.,?\\s\\[\\]]*>", "");
    }

    private static String extractParenContent(String s, int openIdx) {
        if (openIdx < 0) return "";
        int closeIdx = findMatchingParen(s, openIdx);
        if (closeIdx < 0) return s.substring(openIdx + 1);
        return s.substring(openIdx + 1, closeIdx);
    }

    private static int findMatchingParen(String s, int openIdx) {
        int depth = 0;
        boolean inStr = false;
        for (int i = openIdx; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) inStr = !inStr;
            if (inStr) continue;
            if (c == '(') depth++;
            else if (c == ')') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    private static void emit(StringBuilder out, int indent, String line) {
        out.append("    ".repeat(Math.max(0, indent))).append(line).append("\n");
    }
}
