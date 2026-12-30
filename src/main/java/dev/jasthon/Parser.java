package dev.jasthon;

import dev.jasthon.AST.*;

import java.util.*;

public final class Parser {
    private final List<Token> tokens;
    private int cursor = 0;
    private final List<String> errors = new ArrayList<>();
    private final Map<String, Integer> functionArity = new HashMap<>();

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        initBuiltinArities();
    }

    private void initBuiltinArities() {
        functionArity.put("read", 1);
        functionArity.put("write", 2);
        functionArity.put("app", 1);
        functionArity.put("window", 2);
        functionArity.put("run", 0);
        functionArity.put("send", 2);
        functionArity.put("input", 1);
        functionArity.put("ask", 1);
        functionArity.put("io.input", 1);
        functionArity.put("io.ask", 1);
        functionArity.put("io.read", 1);
        functionArity.put("io.write", 2);
        functionArity.put("io.append", 2);
        functionArity.put("io.print", 1);
        functionArity.put("io.open", 2);
        functionArity.put("io.write_lines", 2);
        functionArity.put("math.sqrt", 1);
        functionArity.put("math.abs", 1);
        functionArity.put("math.pow", 2);
        functionArity.put("math.floor", 1);
        functionArity.put("math.ceil", 1);
        functionArity.put("math.round", 1);
        functionArity.put("math.min", 2);
        functionArity.put("math.max", 2);
        functionArity.put("math.random", 0);
        functionArity.put("random", 0);
        functionArity.put("math.random_seed", 1);
        functionArity.put("math.seed", 1);
        functionArity.put("math.sin", 1);
        functionArity.put("math.cos", 1);
        functionArity.put("math.tan", 1);
        functionArity.put("time.sleep", 1);
        functionArity.put("time.now", 0);
        functionArity.put("net.get", 1);
        functionArity.put("net.send", 2);
        functionArity.put("http.get", 1);
        functionArity.put("http.send", 2);
        functionArity.put("gui.app", 1);
        functionArity.put("gui.window", 2);
        functionArity.put("gui.run", 0);
        functionArity.put("len", 1);
        functionArity.put("push", 2);
        functionArity.put("pop", 1);
        functionArity.put("str", 1);
        functionArity.put("int", 1);
        functionArity.put("float", 1);
        functionArity.put("lower", 1);
        functionArity.put("upper", 1);
        functionArity.put("case_sensitive", 2);
        functionArity.put("incase_sensitive", 2);
        functionArity.put("str.lower", 1);
        functionArity.put("str.upper", 1);
        functionArity.put("str.split", 2);
        functionArity.put("str.join", 2);
        functionArity.put("str.replace", 3);
        functionArity.put("str.trim", 1);
        functionArity.put("str.startswith", 2);
        functionArity.put("str.endswith", 2);
        functionArity.put("str.contains", 2);
        functionArity.put("str.find", 2);
        functionArity.put("json.dumps", 1);
        functionArity.put("json.loads", 1);
        functionArity.put("json.stringify", 1);
        functionArity.put("json.parse", 1);
    }

    public List<String> getErrors() {
        return errors;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    private boolean isAtEnd() {
        return cursor >= tokens.size() || tokens.get(cursor).type == TokenType.END_OF_FILE;
    }

    private Token peek() {
        if (cursor >= tokens.size()) return tokens.get(tokens.size() - 1);
        return tokens.get(cursor);
    }

    private Token peekNext() {
        if (cursor + 1 >= tokens.size()) return tokens.get(tokens.size() - 1);
        return tokens.get(cursor + 1);
    }

    private Token peekAt(int offset) {
        int idx = cursor + offset;
        if (idx >= tokens.size()) return tokens.get(tokens.size() - 1);
        return tokens.get(idx);
    }

    private Token previous() {
        if (cursor == 0) return tokens.get(0);
        return tokens.get(cursor - 1);
    }

    private Token advance() {
        if (!isAtEnd()) cursor++;
        return previous();
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) return type == TokenType.END_OF_FILE;
        return peek().type == type;
    }

    private boolean match(TokenType type) {
        if (check(type)) {
            advance();
            return true;
        }
        return false;
    }

    private void skipNewlines() {
        while (check(TokenType.NEWLINE)) advance();
    }

    private void reportError(String message, Token token, String rec, String hint) {
        int len = (token != null && token.lexeme != null) ? Math.max(1, token.lexeme.length()) : 1;
        int l = token != null ? token.line : 1;
        int c = token != null ? token.column : 1;
        errors.add(Diagnostic.format("SyntaxError", message, l, c, len, rec, hint));
    }

    public BlockStmt parseProgram() {
        List<Stmt> stmts = new ArrayList<>();
        while (!isAtEnd()) {
            skipNewlines();
            if (isAtEnd()) break;
            int prev = cursor;
            Stmt stmt = parseStatement();
            if (stmt != null) stmts.add(stmt);
            if (cursor == prev && !isAtEnd()) advance();
        }
        return new BlockStmt(stmts, 1, 1);
    }

    private BlockStmt parseBlock(Set<TokenType> stopTokens) {
        List<Stmt> stmts = new ArrayList<>();
        skipNewlines();
        while (!isAtEnd()) {
            skipNewlines();
            if (isAtEnd()) break;
            if (stopTokens.contains(peek().type)) break;
            int prev = cursor;
            Stmt stmt = parseStatement();
            if (stmt != null) stmts.add(stmt);
            if (cursor == prev && !isAtEnd()) advance();
        }
        return new BlockStmt(stmts, peek().line, peek().column);
    }

    private static final Set<TokenType> STOP_END = Set.of(TokenType.END);
    private static final Set<TokenType> STOP_IF = Set.of(TokenType.END, TokenType.ELSE, TokenType.ELIF);
    private static final Set<TokenType> STOP_UNTIL = Set.of(TokenType.UNTIL);
    private static final Set<TokenType> STOP_MATCH_CASE = Set.of(TokenType.CASE, TokenType.ELSE, TokenType.END);
    private static final Set<TokenType> STOP_TRY = Set.of(TokenType.CATCH, TokenType.FINALLY, TokenType.END);
    private static final Set<TokenType> STOP_CATCH = Set.of(TokenType.FINALLY, TokenType.END);

    private Stmt parseStatement() {
        skipNewlines();
        if (isAtEnd()) return null;

        Token t = peek();
        return switch (t.type) {
            case PRINT -> parsePrint(false);
            case SILENT_PRINT -> parsePrint(true);
            case WRITE -> parseWrite();
            case APP -> parseApp();
            case WINDOW -> parseWindow();
            case RUN -> parseRun();
            case SET -> parseSet();
            case USE -> parseUse();
            case JIMPORT -> parseJImport();
            case FROM -> parseFromImport();
            case IF -> parseIf(false);
            case UNLESS -> parseUnless();
            case LOOP -> parseLoop();
            case WHILE -> parseWhile();
            case FOR -> parseFor();
            case EACH -> parseEach();
            case REPEAT -> parseRepeat();
            case MATCH -> parseMatch();
            case TRY -> parseTry();
            case THROW -> parseThrow();
            case CLASS -> parseClassDecl();
            case VAR -> {
                advance();
                yield parseAssignmentOrExpr(true);
            }
            case FN -> parseFnDecl();
            case RETURN -> parseReturn();
            case BREAK -> {
                Token b = advance();
                if (check(TokenType.NEWLINE)) advance();
                yield new BreakStmt(b.line, b.column);
            }
            case CONTINUE -> {
                Token c = advance();
                if (check(TokenType.NEWLINE)) advance();
                yield new ContinueStmt(c.line, c.column);
            }
            case ELSE -> {
                reportError("Blok 'else' tanpa pasangan 'if'", t, null, "Pastikan blok 'else' diawali dengan blok 'if'.");
                advance();
                yield null;
            }
            case ELIF -> {
                reportError("Blok 'elif'/'elseif' tanpa pasangan 'if'", t, null, "Pastikan blok 'elseif'/'elif' didahului dengan 'if'.");
                advance();
                yield null;
            }
            case CATCH, FINALLY -> {
                reportError("Blok '" + t.lexeme + "' tanpa pasangan 'try'", t, null, "Pastikan diawali dengan blok 'try'.");
                advance();
                yield null;
            }
            case END -> {
                reportError("Kata kunci 'end' tidak terduga tanpa pembuka blok", t, "Hapus 'end' yang berlebih.", null);
                advance();
                yield null;
            }
            default -> parseAssignmentOrExpr(false);
        };
    }

    private Stmt parsePrint(boolean silent) {
        Token tok = advance();
        List<Expr> args = new ArrayList<>();
        if (match(TokenType.LPAREN)) {
            while (!check(TokenType.RPAREN) && !isAtEnd()) {
                skipNewlines();
                if (check(TokenType.RPAREN) || isAtEnd()) break;
                Expr e = parseExpression();
                if (e != null) args.add(e);
                skipNewlines();
                if (!match(TokenType.COMMA)) break;
                skipNewlines();
            }
            if (!match(TokenType.RPAREN)) {
                reportError("Diharapkan ')' penutup pada print", peek(), null, null);
            }
        } else {
            while (!check(TokenType.NEWLINE) && !check(TokenType.END) && !check(TokenType.ELSE)
                    && !check(TokenType.ELIF) && !check(TokenType.CATCH) && !check(TokenType.FINALLY)
                    && !check(TokenType.UNTIL) && !isAtEnd()) {
                match(TokenType.COMMA);
                if (check(TokenType.NEWLINE) || check(TokenType.END) || isAtEnd()) break;
                Expr e = parseExpression();
                if (e != null) args.add(e);
                match(TokenType.COMMA);
            }
        }
        if (check(TokenType.NEWLINE)) advance();
        return new PrintStmt(args, silent, tok.line, tok.column);
    }

    private Stmt parseWrite() {
        Token tok = advance();
        Expr path;
        Expr content;
        if (match(TokenType.LPAREN)) {
            path = parseExpression();
            match(TokenType.COMMA);
            content = parseExpression();
            if (!match(TokenType.RPAREN)) {
                reportError("Diharapkan ')' penutup pada write", peek(), null, null);
            }
        } else {
            path = parseUnary();
            match(TokenType.COMMA);
            content = parseExpression();
        }
        if (check(TokenType.NEWLINE)) advance();
        return new WriteStmt(path, content, tok.line, tok.column);
    }

    private Stmt parseApp() {
        Token tok = advance();
        Expr title;
        if (match(TokenType.LPAREN)) {
            title = parseExpression();
            if (!match(TokenType.RPAREN)) reportError("Diharapkan ')' penutup pada app", peek(), null, null);
        } else {
            title = parseExpression();
        }
        if (check(TokenType.NEWLINE)) advance();
        return new AppStmt(title, tok.line, tok.column);
    }

    private Stmt parseWindow() {
        Token tok = advance();
        Expr w, h;
        if (match(TokenType.LPAREN)) {
            w = parseExpression();
            match(TokenType.COMMA);
            h = parseExpression();
            if (!match(TokenType.RPAREN)) reportError("Diharapkan ')' penutup pada window", peek(), null, null);
        } else {
            w = parseUnary();
            match(TokenType.COMMA);
            h = parseUnary();
        }
        if (check(TokenType.NEWLINE)) advance();
        return new WindowStmt(w, h, tok.line, tok.column);
    }

    private Stmt parseRun() {
        Token tok = advance();
        Expr dur = null;
        if (match(TokenType.LPAREN)) {
            if (!check(TokenType.RPAREN)) dur = parseExpression();
            if (!match(TokenType.RPAREN)) reportError("Diharapkan ')' penutup pada run", peek(), null, null);
        } else if (!check(TokenType.NEWLINE) && !check(TokenType.END) && !isAtEnd()) {
            dur = parseExpression();
        }
        if (check(TokenType.NEWLINE)) advance();
        return new RunStmt(dur, tok.line, tok.column);
    }

    private Stmt parseSet() {
        Token tok = advance();
        Expr target = parseUnary();
        match(TokenType.COMMA);
        Expr prop = parseUnary();
        match(TokenType.COMMA);
        Expr val = parseExpression();
        if (check(TokenType.NEWLINE)) advance();
        return new SetStmt(target, prop, val, tok.line, tok.column);
    }

    private Stmt parseUse() {
        Token tok = advance();
        boolean quoted = false;
        StringBuilder mod = new StringBuilder();
        if (check(TokenType.STRING)) {
            quoted = true;
            mod.append(advance().lexeme);
        } else if (check(TokenType.IDENTIFIER)) {
            mod.append(advance().lexeme);
            while (match(TokenType.DOT)) {
                if (check(TokenType.STAR)) {
                    mod.append(".*");
                    advance();
                    break;
                } else if (check(TokenType.IDENTIFIER)) {
                    mod.append(".").append(advance().lexeme);
                } else {
                    break;
                }
            }
        }
        String alias = null;
        if (match(TokenType.AS)) {
            if (check(TokenType.IDENTIFIER)) {
                alias = advance().lexeme;
            } else {
                reportError("Diharapkan nama alias setelah 'as'", peek(),
                    "Contoh: use java.util.HashMap as JMap atau use math as m", null);
            }
        }
        if (check(TokenType.NEWLINE)) advance();
        return new UseStmt(mod.toString(), alias, quoted, tok.lexeme, tok.line, tok.column);
    }

    private Stmt parseJImport() {
        Token tok = advance();
        StringBuilder cls = new StringBuilder();
        boolean wildcard = false;
        if (check(TokenType.STRING)) {
            cls.append(advance().lexeme);
            if (cls.toString().endsWith(".*")) wildcard = true;
        } else if (check(TokenType.IDENTIFIER)) {
            cls.append(advance().lexeme);
            while (match(TokenType.DOT)) {
                if (check(TokenType.STAR)) {
                    cls.append(".*");
                    wildcard = true;
                    advance();
                    break;
                } else if (check(TokenType.IDENTIFIER)) {
                    cls.append(".").append(advance().lexeme);
                } else {
                    break;
                }
            }
        } else {
            reportError("Diharapkan nama class Java setelah 'jimport'", peek(),
                "Contoh: jimport java.util.ArrayList", null);
        }
        String alias = null;
        if (match(TokenType.AS)) {
            if (check(TokenType.IDENTIFIER)) {
                alias = advance().lexeme;
            } else {
                reportError("Diharapkan nama alias setelah 'as'", peek(), null, null);
            }
        }
        if (check(TokenType.NEWLINE)) advance();
        return new JImportStmt(cls.toString(), alias, wildcard, tok.line, tok.column);
    }

    private Stmt parseIf(boolean isElif) {
        Token tok = advance();
        Expr cond = parseExpression();
        if (cond == null) {
            reportError("Diharapkan kondisi setelah '" + tok.lexeme + "'", peek(), null, null);
        }
        match(TokenType.THEN);
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt thenBranch = parseBlock(STOP_IF);
        skipNewlines();

        BlockStmt elseBranch = null;
        if (check(TokenType.ELIF)) {
            Stmt elifStmt = parseIf(true);
            elseBranch = new BlockStmt(List.of(elifStmt), elifStmt.line(), elifStmt.column());
        } else if (match(TokenType.ELSE)) {
            if (check(TokenType.IF) || check(TokenType.ELIF)) {
                Stmt elifStmt = parseIf(true);
                elseBranch = new BlockStmt(List.of(elifStmt), elifStmt.line(), elifStmt.column());
            } else {
                if (check(TokenType.NEWLINE)) advance();
                elseBranch = parseBlock(STOP_END);
            }
        }

        if (!isElif) {
            skipNewlines();
            if (!match(TokenType.END)) {
                reportError("Diharapkan 'end' untuk menutup blok 'if'", peek(),
                    "Tambahkan 'end' di akhir blok 'if'.", null);
            }
        }
        return new IfStmt(cond, thenBranch, elseBranch, tok.line, tok.column);
    }

    private Stmt parseLoop() {
        Token tok = advance();
        Expr count = parseExpression();
        match(TokenType.DO);
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt body = parseBlock(STOP_END);
        skipNewlines();
        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup blok 'loop'", peek(),
                "Tambahkan 'end' di akhir blok 'loop'.", null);
        }
        return new LoopStmt(count, body, tok.line, tok.column);
    }

    private Stmt parseWhile() {
        Token tok = advance();
        Expr cond = parseExpression();
        match(TokenType.DO);
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt body = parseBlock(STOP_END);
        skipNewlines();
        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup blok 'while'", peek(),
                "Tambahkan 'end' di akhir blok 'while'.", null);
        }
        return new WhileStmt(cond, body, tok.line, tok.column);
    }

    private Stmt parseFor() {
        Token tok = advance();
        if (!check(TokenType.IDENTIFIER)) {
            reportError("Diharapkan nama variabel loop setelah 'for'", peek(),
                "Contoh: for i = 1, 10 do atau for item in list do", null);
            return null;
        }
        String varName = advance().lexeme;

        // for item in iterable [do] ... end
        if (match(TokenType.IN)) {
            Expr iter = parseExpression();
            match(TokenType.DO);
            if (check(TokenType.NEWLINE)) advance();
            BlockStmt body = parseBlock(STOP_END);
            skipNewlines();
            if (!match(TokenType.END)) {
                reportError("Diharapkan 'end' untuk menutup blok 'for'", peek(),
                    "Tambahkan 'end' di akhir blok 'for'.", null);
            }
            if (iter instanceof RangeExpr r) {
                return new ForStmt(varName, r.start(), r.end(),
                    new LiteralExpr(1L, "1", tok.line, tok.column), r.inclusive(), body, tok.line, tok.column);
            }
            return new ForInStmt(varName, iter, body, tok.line, tok.column);
        }

        // Numeric for: for i = start, end [, step] [do] ... end  OR  for i = start to end [step s] [do] ... end
        boolean isToOnly = check(TokenType.IDENTIFIER) && peek().lexeme.equals("to");
        if (match(TokenType.ASSIGN) || isToOnly) {
            Expr startExpr;
            if (isToOnly) {
                advance();
                startExpr = new LiteralExpr(1L, "1", tok.line, tok.column);
            } else {
                startExpr = parseExpression();
                if (check(TokenType.IDENTIFIER) && peek().lexeme.equals("to")) {
                    advance();
                } else {
                    match(TokenType.COMMA);
                }
            }
            Expr endExpr = parseExpression();
            Expr stepExpr;
            if (match(TokenType.COMMA)) {
                stepExpr = parseExpression();
            } else if (check(TokenType.IDENTIFIER) && peek().lexeme.equals("step")) {
                advance();
                stepExpr = parseExpression();
            } else {
                stepExpr = new LiteralExpr(1L, "1", tok.line, tok.column);
            }
            match(TokenType.DO);
            if (check(TokenType.NEWLINE)) advance();
            BlockStmt body = parseBlock(STOP_END);
            skipNewlines();
            if (!match(TokenType.END)) {
                reportError("Diharapkan 'end' untuk menutup blok 'for'", peek(),
                    "Tambahkan 'end' di akhir blok 'for'.", null);
            }
            return new ForStmt(varName, startExpr, endExpr, stepExpr, true, body, tok.line, tok.column);
        }

        reportError("Sintaks 'for' tidak valid", peek(),
            "Gunakan 'for i = 1, 10 do' atau 'for x in list do'", null);
        return null;
    }

    private Stmt parseFromImport() {
        Token tok = advance(); // consume 'from'
        StringBuilder pkg = new StringBuilder();
        if (check(TokenType.STRING)) {
            pkg.append(advance().lexeme);
        } else if (check(TokenType.IDENTIFIER)) {
            pkg.append(advance().lexeme);
            while (match(TokenType.DOT)) {
                if (check(TokenType.IDENTIFIER)) {
                    pkg.append(".").append(advance().lexeme);
                } else break;
            }
        } else {
            reportError("Diharapkan nama paket Java setelah 'from'", peek(),
                "Contoh: from java.util import ArrayList", null);
            return null;
        }

        if (!match(TokenType.USE)) { // 'import' maps to TokenType.USE
            reportError("Diharapkan 'import' setelah 'from " + pkg + "'", peek(),
                "Contoh: from java.util import ArrayList, HashMap as JMap", null);
            return null;
        }

        List<Stmt> imports = new ArrayList<>();
        if (match(TokenType.STAR)) {
            imports.add(new JImportStmt(pkg + ".*", null, true, tok.line, tok.column));
        } else {
            do {
                if (!check(TokenType.IDENTIFIER)) {
                    reportError("Diharapkan nama class setelah 'import'", peek(), null, null);
                    break;
                }
                String clsSimple = advance().lexeme;
                String alias = null;
                if (match(TokenType.AS)) {
                    if (check(TokenType.IDENTIFIER)) alias = advance().lexeme;
                    else reportError("Diharapkan alias setelah 'as'", peek(), null, null);
                }
                String fullCls = pkg + "." + clsSimple;
                imports.add(new JImportStmt(fullCls, alias, false, tok.line, tok.column));
            } while (match(TokenType.COMMA));
        }
        if (check(TokenType.NEWLINE)) advance();
        if (imports.size() == 1) return imports.get(0);
        return new BlockStmt(imports, tok.line, tok.column);
    }

    private Stmt parseUnless() {
        Token tok = advance();
        Expr cond = parseExpression();
        if (cond == null) {
            reportError("Diharapkan kondisi setelah 'unless'", peek(), null, null);
        }
        match(TokenType.THEN);
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt body = parseBlock(STOP_IF);
        skipNewlines();
        BlockStmt elseBranch = null;
        if (match(TokenType.ELSE)) {
            if (check(TokenType.NEWLINE)) advance();
            elseBranch = parseBlock(STOP_END);
        }
        skipNewlines();
        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup blok 'unless'", peek(),
                "Tambahkan 'end' di akhir blok 'unless'.", null);
        }
        Expr negated = new UnaryExpr(TokenType.NOT, cond, tok.line, tok.column);
        return new IfStmt(negated, body, elseBranch, tok.line, tok.column);
    }

    private Stmt parseEach() {
        Token tok = advance();
        if (!check(TokenType.IDENTIFIER)) {
            reportError("Diharapkan nama variabel setelah 'each'", peek(),
                "Contoh: each buah in daftar_buah ... end", null);
            return null;
        }
        String varName = advance().lexeme;
        if (!match(TokenType.IN)) {
            reportError("Diharapkan 'in' setelah 'each " + varName + "'", peek(),
                "Contoh: each " + varName + " in koleksi ... end", null);
            return null;
        }
        Expr iter = parseExpression();
        match(TokenType.DO);
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt body = parseBlock(STOP_END);
        skipNewlines();
        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup blok 'each'", peek(),
                "Tambahkan 'end' di akhir blok 'each'.", null);
        }
        if (iter instanceof RangeExpr r) {
            return new ForStmt(varName, r.start(), r.end(),
                new LiteralExpr(1L, "1", tok.line, tok.column), r.inclusive(), body, tok.line, tok.column);
        }
        return new ForInStmt(varName, iter, body, tok.line, tok.column);
    }

    private Stmt parseRepeat() {
        Token tok = advance();
        // Check readable form: repeat <expr> times [do] ... end
        if (!check(TokenType.NEWLINE) && !check(TokenType.END) && !isAtEnd()) {
            int save = cursor;
            Expr maybeCount = parseExpression();
            if (match(TokenType.TIMES)) {
                match(TokenType.DO);
                if (check(TokenType.NEWLINE)) advance();
                BlockStmt body = parseBlock(STOP_END);
                skipNewlines();
                if (!match(TokenType.END)) {
                    reportError("Diharapkan 'end' untuk menutup blok 'repeat ... times'", peek(),
                        "Tambahkan 'end' di akhir blok 'repeat ... times'.", null);
                }
                return new LoopStmt(maybeCount, body, tok.line, tok.column);
            }
            // Otherwise restore and parse classic FasthonJIT: repeat ... until <cond>
            cursor = save;
        }
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt body = parseBlock(STOP_UNTIL);
        skipNewlines();
        if (!match(TokenType.UNTIL)) {
            reportError("Diharapkan 'until' untuk menutup blok 'repeat'", peek(),
                "Gunakan 'repeat 3 times ... end' atau 'repeat ... until <kondisi>'.", null);
            return null;
        }
        Expr cond = parseExpression();
        if (check(TokenType.NEWLINE)) advance();
        return new RepeatStmt(body, cond, tok.line, tok.column);
    }

    private Stmt parseMatch() {
        Token tok = advance();
        Expr subject = parseExpression();
        skipNewlines();
        List<MatchCase> cases = new ArrayList<>();
        BlockStmt elseBranch = null;

        while (!check(TokenType.END) && !isAtEnd()) {
            skipNewlines();
            if (match(TokenType.CASE)) {
                List<Expr> patterns = new ArrayList<>();
                do {
                    patterns.add(parseExpression());
                } while (match(TokenType.COMMA));
                if (match(TokenType.THEN) || match(TokenType.COLON)) {}
                if (check(TokenType.NEWLINE)) advance();
                BlockStmt body = parseBlock(STOP_MATCH_CASE);
                cases.add(new MatchCase(patterns, body));
            } else if (match(TokenType.ELSE)) {
                if (check(TokenType.NEWLINE)) advance();
                elseBranch = parseBlock(STOP_END);
                break;
            } else {
                break;
            }
        }
        skipNewlines();
        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup blok 'match'", peek(), null, null);
        }
        return new MatchStmt(subject, cases, elseBranch, tok.line, tok.column);
    }

    private Stmt parseTry() {
        Token tok = advance();
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt tryBlock = parseBlock(STOP_TRY);
        skipNewlines();

        String catchVar = null;
        BlockStmt catchBlock = null;
        BlockStmt finallyBlock = null;

        if (match(TokenType.CATCH)) {
            if (check(TokenType.IDENTIFIER)) {
                catchVar = advance().lexeme;
            }
            if (check(TokenType.NEWLINE)) advance();
            catchBlock = parseBlock(STOP_CATCH);
            skipNewlines();
        }

        if (match(TokenType.FINALLY)) {
            if (check(TokenType.NEWLINE)) advance();
            finallyBlock = parseBlock(STOP_END);
            skipNewlines();
        }

        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup blok 'try'", peek(),
                "Tambahkan 'end' di akhir blok 'try ... catch ... end'.", null);
        }
        return new TryStmt(tryBlock, catchVar, catchBlock, finallyBlock, tok.line, tok.column);
    }

    private Stmt parseThrow() {
        Token tok = advance();
        Expr value = parseExpression();
        if (check(TokenType.NEWLINE)) advance();
        return new ThrowStmt(value, tok.line, tok.column);
    }

    private Stmt parseClassDecl() {
        Token tok = advance();
        if (!check(TokenType.IDENTIFIER)) {
            reportError("Diharapkan nama class setelah 'class'", peek(), null, null);
            return null;
        }
        String className = advance().lexeme;
        String superClass = null;
        if (match(TokenType.EXTENDS)) {
            if (check(TokenType.IDENTIFIER)) {
                superClass = advance().lexeme;
            } else {
                reportError("Diharapkan nama superclass setelah 'extends'", peek(), null, null);
            }
        }
        skipNewlines();

        List<FnDeclStmt> methods = new ArrayList<>();
        List<AssignStmt> fields = new ArrayList<>();

        while (!check(TokenType.END) && !isAtEnd()) {
            skipNewlines();
            if (check(TokenType.END) || isAtEnd()) break;
            if (check(TokenType.FN)) {
                Stmt fn = parseFnDecl();
                if (fn instanceof FnDeclStmt f) methods.add(f);
            } else if (check(TokenType.VAR)) {
                advance();
                Stmt s = parseAssignmentOrExpr(true);
                if (s instanceof AssignStmt a) fields.add(a);
            } else if (check(TokenType.IDENTIFIER) && peekNext().type == TokenType.ASSIGN) {
                Stmt s = parseAssignmentOrExpr(false);
                if (s instanceof AssignStmt a) fields.add(a);
            } else {
                reportError("Token tidak terduga di dalam body class '" + className + "': " + peek().lexeme, peek(), null, null);
                advance();
            }
        }
        skipNewlines();
        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup deklarasi class '" + className + "'", peek(), null, null);
        }
        return new ClassDeclStmt(className, superClass, methods, fields, tok.line, tok.column);
    }

    private Stmt parseFnDecl() {
        Token kwTok = advance();
        if (!check(TokenType.IDENTIFIER)) {
            reportError("Diharapkan nama fungsi setelah '" + kwTok.lexeme + "'", peek(), null, null);
            return null;
        }
        String name = advance().lexeme;
        List<String> params = parseFnParams();
        functionArity.put(name, params.size());
        match(TokenType.DO);
        if (check(TokenType.NEWLINE)) advance();
        BlockStmt body = parseBlock(STOP_END);
        skipNewlines();
        if (!match(TokenType.END)) {
            reportError("Diharapkan 'end' untuk menutup fungsi '" + name + "'", peek(),
                "Tambahkan 'end' di akhir blok fungsi.", null);
        }
        return new FnDeclStmt(name, params, body, kwTok.lexeme, kwTok.line, kwTok.column);
    }

    private List<String> parseFnParams() {
        List<String> params = new ArrayList<>();
        if (match(TokenType.LPAREN)) {
            skipNewlines();
            while (!check(TokenType.RPAREN) && !isAtEnd()) {
                skipNewlines();
                if (check(TokenType.RPAREN) || isAtEnd()) break;
                if (check(TokenType.IDENTIFIER) || check(TokenType.SELF)) {
                    params.add(advance().lexeme);
                } else {
                    reportError("Diharapkan nama parameter", peek(), null, null);
                    advance();
                }
                skipNewlines();
                if (!match(TokenType.COMMA)) break;
                skipNewlines();
            }
            skipNewlines();
            if (!match(TokenType.RPAREN)) {
                reportError("Diharapkan ')' penutup parameter", peek(), null, null);
            }
        } else {
            while (check(TokenType.IDENTIFIER)) {
                params.add(advance().lexeme);
                match(TokenType.COMMA);
            }
        }
        return params;
    }

    private Stmt parseReturn() {
        Token tok = advance();
        Expr val = null;
        if (!check(TokenType.NEWLINE) && !check(TokenType.END) && !check(TokenType.ELSE)
                && !check(TokenType.ELIF) && !check(TokenType.CATCH) && !check(TokenType.FINALLY) && !isAtEnd()) {
            val = parseExpression();
        }
        if (check(TokenType.NEWLINE)) advance();
        return new ReturnStmt(val, tok.line, tok.column);
    }

    private boolean isCompoundAssign(TokenType t) {
        return t == TokenType.PLUS_ASSIGN || t == TokenType.MINUS_ASSIGN
            || t == TokenType.STAR_ASSIGN || t == TokenType.SLASH_ASSIGN
            || t == TokenType.PERCENT_ASSIGN;
    }

    private TokenType compoundToBinary(TokenType t) {
        return switch (t) {
            case PLUS_ASSIGN -> TokenType.PLUS;
            case MINUS_ASSIGN -> TokenType.MINUS;
            case STAR_ASSIGN -> TokenType.STAR;
            case SLASH_ASSIGN -> TokenType.SLASH;
            case PERCENT_ASSIGN -> TokenType.PERCENT;
            default -> TokenType.PLUS;
        };
    }

    private Stmt parseAssignmentOrExpr(boolean hasVarKeyword) {
        // Direct variable assignment: x = expr or x += expr
        if ((check(TokenType.IDENTIFIER) || check(TokenType.SELF))
                && (peekNext().type == TokenType.ASSIGN || isCompoundAssign(peekNext().type))) {
            Token nameTok = advance();
            Token opTok = advance();
            Expr rhs = parseExpression();
            if (check(TokenType.NEWLINE)) advance();
            if (opTok.type != TokenType.ASSIGN) {
                rhs = new BinaryExpr(
                    new VarExpr(nameTok.lexeme, nameTok.line, nameTok.column),
                    compoundToBinary(opTok.type), rhs, opTok.line, opTok.column
                );
            }
            return new AssignStmt(nameTok.lexeme, rhs, hasVarKeyword, nameTok.line, nameTok.column);
        }

        // Parse general expression; check for index/property assignment
        Expr expr = parseExpression();
        if (expr != null && (check(TokenType.ASSIGN) || isCompoundAssign(peek().type))) {
            Token opTok = advance();
            Expr rhs = parseExpression();
            if (check(TokenType.NEWLINE)) advance();
            if (expr instanceof IndexExpr idx) {
                Expr val = (opTok.type == TokenType.ASSIGN) ? rhs
                    : new BinaryExpr(idx, compoundToBinary(opTok.type), rhs, opTok.line, opTok.column);
                return new IndexAssignStmt(idx.target(), idx.index(), val, false, opTok.line, opTok.column);
            } else if (expr instanceof GetExpr g) {
                Expr val = (opTok.type == TokenType.ASSIGN) ? rhs
                    : new BinaryExpr(g, compoundToBinary(opTok.type), rhs, opTok.line, opTok.column);
                return new IndexAssignStmt(g.target(), g.property(), val, g.isDot(), opTok.line, opTok.column);
            } else {
                reportError("Target assignment tidak valid", opTok, null, null);
                return null;
            }
        }

        if (check(TokenType.NEWLINE)) advance();
        if (expr == null) return null;
        return new ExprStmt(expr, expr.line(), expr.column());
    }

    // ===== Expressions =====

    private Expr parseExpression() {
        return parsePipe();
    }

    private Expr parsePipe() {
        Expr left = parseTernary();
        while (match(TokenType.PIPE_GT)) {
            Token op = previous();
            Expr right = parseTernary();
            left = new PipeExpr(left, right, op.line, op.column);
        }
        return left;
    }

    private Expr parseTernary() {
        Expr expr = parseOr();
        if (match(TokenType.QUESTION)) {
            Token q = previous();
            Expr thenExpr = parseExpression();
            if (!match(TokenType.COLON)) {
                reportError("Diharapkan ':' pada ekspresi ternary (? :)", peek(), null, null);
            }
            Expr elseExpr = parseTernary();
            return new TernaryExpr(expr, thenExpr, elseExpr, q.line, q.column);
        }
        return expr;
    }

    private Expr parseOr() {
        Expr left = parseAnd();
        while (match(TokenType.OR)) {
            Token op = previous();
            Expr right = parseAnd();
            left = new BinaryExpr(left, TokenType.OR, right, op.line, op.column);
        }
        return left;
    }

    private Expr parseAnd() {
        Expr left = parseEquality();
        while (match(TokenType.AND)) {
            Token op = previous();
            Expr right = parseEquality();
            left = new BinaryExpr(left, TokenType.AND, right, op.line, op.column);
        }
        return left;
    }

    private Expr parseEquality() {
        Expr left = parseComparison();
        while (true) {
            if (check(TokenType.EQUAL_EQUAL) || check(TokenType.BANG_EQUAL)) {
                Token op = advance();
                Expr right = parseComparison();
                left = new BinaryExpr(left, op.type, right, op.line, op.column);
            } else if (check(TokenType.IS)) {
                Token op = advance();
                TokenType eqType = match(TokenType.NOT) ? TokenType.BANG_EQUAL : TokenType.EQUAL_EQUAL;
                Expr right = parseComparison();
                left = new BinaryExpr(left, eqType, right, op.line, op.column);
            } else {
                break;
            }
        }
        return left;
    }

    private Expr parseComparison() {
        Expr left = parseRange();
        while (true) {
            if (check(TokenType.LESS) || check(TokenType.GREATER)
                    || check(TokenType.LESS_EQUAL) || check(TokenType.GREATER_EQUAL)
                    || check(TokenType.IN)) {
                Token op = advance();
                Expr right = parseRange();
                left = new BinaryExpr(left, op.type, right, op.line, op.column);
            } else if (check(TokenType.NOT) && peekNext().type == TokenType.IN) {
                Token notTok = advance();
                advance(); // consume 'in'
                Expr right = parseRange();
                left = new UnaryExpr(TokenType.NOT,
                    new BinaryExpr(left, TokenType.IN, right, notTok.line, notTok.column),
                    notTok.line, notTok.column);
            } else {
                break;
            }
        }
        return left;
    }

    private Expr parseRange() {
        Expr left = parseTerm();
        if (check(TokenType.DOT_DOT) || check(TokenType.DOT_DOT_LT)) {
            Token op = advance();
            Expr right = parseTerm();
            return new RangeExpr(left, right, op.type == TokenType.DOT_DOT, op.line, op.column);
        }
        return left;
    }

    private Expr parseTerm() {
        Expr left = parseFactor();
        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            Token op = advance();
            Expr right = parseFactor();
            left = new BinaryExpr(left, op.type, right, op.line, op.column);
        }
        return left;
    }

    private Expr parseFactor() {
        Expr left = parsePower();
        while (check(TokenType.STAR) || check(TokenType.SLASH) || check(TokenType.PERCENT)) {
            Token op = advance();
            Expr right = parsePower();
            left = new BinaryExpr(left, op.type, right, op.line, op.column);
        }
        return left;
    }

    private Expr parsePower() {
        Expr base = parseUnary();
        if (match(TokenType.STAR_STAR)) {
            Token op = previous();
            Expr exp = parsePower(); // right-associative
            return new BinaryExpr(base, TokenType.STAR_STAR, exp, op.line, op.column);
        }
        return base;
    }

    private Expr parseUnary() {
        if (check(TokenType.MINUS) || check(TokenType.PLUS) || check(TokenType.NOT)) {
            Token op = advance();
            Expr right = parseUnary();
            return new UnaryExpr(op.type, right, op.line, op.column);
        }
        return parsePostfix();
    }

    private Expr parsePostfix() {
        Expr expr = parsePrimary();
        if (expr == null) return null;

        while (true) {
            if (match(TokenType.LPAREN)) {
                Token lp = previous();
                List<Expr> args = parseArgList();
                expr = new CallExpr(expr, args, lp.line, lp.column);
            } else if (match(TokenType.DOT)) {
                Token dot = previous();
                String member;
                if (check(TokenType.IDENTIFIER) || check(TokenType.CLASS) || check(TokenType.GET)
                        || check(TokenType.SET) || check(TokenType.READ) || check(TokenType.WRITE)
                        || check(TokenType.SEND) || check(TokenType.RUN) || check(TokenType.PRINT)
                        || check(TokenType.NEW) || check(TokenType.END) || check(TokenType.IN)
                        || check(TokenType.AS) || check(TokenType.APP) || check(TokenType.WINDOW)) {
                    member = advance().lexeme;
                } else {
                    reportError("Diharapkan nama properti/method setelah '.'", peek(), null, null);
                    break;
                }
                if (match(TokenType.LPAREN)) {
                    List<Expr> args = parseArgList();
                    expr = new MethodCallExpr(expr, member, args, dot.line, dot.column);
                } else {
                    expr = new GetExpr(expr, new LiteralExpr(member, member, dot.line, dot.column), true, dot.line, dot.column);
                }
            } else if (match(TokenType.LBRACKET)) {
                Token lb = previous();
                expr = parseIndexOrSlice(expr, lb);
            } else {
                break;
            }
        }
        return expr;
    }

    private List<Expr> parseArgList() {
        List<Expr> args = new ArrayList<>();
        skipNewlines();
        while (!check(TokenType.RPAREN) && !isAtEnd()) {
            skipNewlines();
            if (check(TokenType.RPAREN) || isAtEnd()) break;
            Expr a = parseExpression();
            if (a != null) args.add(a);
            skipNewlines();
            if (!match(TokenType.COMMA)) break;
            skipNewlines();
        }
        skipNewlines();
        if (!match(TokenType.RPAREN)) {
            reportError("Diharapkan ')' penutup argumen", peek(), null, null);
        }
        return args;
    }

    private Expr parseIndexOrSlice(Expr target, Token lb) {
        // Slice forms: [start:end], [start:end:step], [:end], [start:], [::-1]
        if (check(TokenType.COLON)) {
            advance();
            Expr end = (!check(TokenType.COLON) && !check(TokenType.RBRACKET)) ? parseExpression() : null;
            Expr step = null;
            if (match(TokenType.COLON)) {
                if (!check(TokenType.RBRACKET)) step = parseExpression();
            }
            if (!match(TokenType.RBRACKET)) reportError("Diharapkan ']'", peek(), null, null);
            return new SliceExpr(target, null, end, step, lb.line, lb.column);
        }
        Expr first = parseExpression();
        if (match(TokenType.COLON)) {
            Expr end = (!check(TokenType.COLON) && !check(TokenType.RBRACKET)) ? parseExpression() : null;
            Expr step = null;
            if (match(TokenType.COLON)) {
                if (!check(TokenType.RBRACKET)) step = parseExpression();
            }
            if (!match(TokenType.RBRACKET)) reportError("Diharapkan ']'", peek(), null, null);
            return new SliceExpr(target, first, end, step, lb.line, lb.column);
        }
        if (!match(TokenType.RBRACKET)) reportError("Diharapkan ']'", peek(), null, null);
        return new IndexExpr(target, first, lb.line, lb.column);
    }

    private boolean isArrowLambdaLookahead() {
        // Check () => or (a, b) =>
        if (!check(TokenType.LPAREN)) return false;
        int i = cursor + 1;
        while (i < tokens.size() && tokens.get(i).type == TokenType.NEWLINE) i++;
        if (i < tokens.size() && tokens.get(i).type == TokenType.RPAREN) {
            return (i + 1 < tokens.size() && tokens.get(i + 1).type == TokenType.ARROW);
        }
        while (i < tokens.size()) {
            if (tokens.get(i).type != TokenType.IDENTIFIER) return false;
            i++;
            if (i < tokens.size() && tokens.get(i).type == TokenType.COMMA) {
                i++;
                continue;
            }
            break;
        }
        if (i < tokens.size() && tokens.get(i).type == TokenType.RPAREN) {
            return (i + 1 < tokens.size() && tokens.get(i + 1).type == TokenType.ARROW);
        }
        return false;
    }

    private Expr parseArrowLambda(List<String> params, Token startTok) {
        advance(); // consume '=>'
        Expr bodyExpr = parseTernary();
        Stmt ret = new ReturnStmt(bodyExpr, startTok.line, startTok.column);
        BlockStmt body = new BlockStmt(List.of(ret), startTok.line, startTok.column);
        return new FnExpr(null, params, body, true, startTok.line, startTok.column);
    }

    private Expr parsePrimary() {
        Token t = peek();

        switch (t.type) {
            case NUMBER -> {
                advance();
                Object val = t.isFloat ? (Object) t.floatValue : (Object) t.intValue;
                return new LiteralExpr(val, t.lexeme, t.line, t.column);
            }
            case STRING -> {
                advance();
                return parseStringLiteral(t);
            }
            case TRUE -> {
                advance();
                return new LiteralExpr(Boolean.TRUE, t.lexeme, t.line, t.column);
            }
            case FALSE -> {
                advance();
                return new LiteralExpr(Boolean.FALSE, t.lexeme, t.line, t.column);
            }
            case NIL -> {
                advance();
                return new LiteralExpr(null, t.lexeme, t.line, t.column);
            }
            case SELF, SUPER -> {
                advance();
                return new VarExpr(t.lexeme, t.line, t.column);
            }
            case LPAREN -> {
                if (isArrowLambdaLookahead()) {
                    advance(); // '('
                    List<String> params = new ArrayList<>();
                    while (!check(TokenType.RPAREN) && !isAtEnd()) {
                        if (check(TokenType.IDENTIFIER)) params.add(advance().lexeme);
                        if (!match(TokenType.COMMA)) break;
                    }
                    match(TokenType.RPAREN);
                    return parseArrowLambda(params, t);
                }
                advance();
                skipNewlines();
                Expr inner = parseExpression();
                skipNewlines();
                if (!match(TokenType.RPAREN)) {
                    reportError("Diharapkan ')' penutup ekspresi", peek(), null, null);
                }
                return inner;
            }
            case LBRACKET -> {
                advance();
                List<Expr> elems = new ArrayList<>();
                skipNewlines();
                while (!check(TokenType.RBRACKET) && !isAtEnd()) {
                    skipNewlines();
                    if (check(TokenType.RBRACKET) || isAtEnd()) break;
                    elems.add(parseExpression());
                    skipNewlines();
                    if (!match(TokenType.COMMA)) break;
                    skipNewlines();
                }
                skipNewlines();
                if (!match(TokenType.RBRACKET)) {
                    reportError("Diharapkan ']' penutup list", peek(), null, null);
                }
                return new ListExpr(elems, t.line, t.column);
            }
            case LBRACE -> {
                advance();
                List<MapEntry> entries = new ArrayList<>();
                skipNewlines();
                while (!check(TokenType.RBRACE) && !isAtEnd()) {
                    skipNewlines();
                    if (check(TokenType.RBRACE) || isAtEnd()) break;
                    Expr key;
                    if (check(TokenType.IDENTIFIER) && peekNext().type == TokenType.COLON) {
                        Token k = advance();
                        key = new LiteralExpr(k.lexeme, "\"" + k.lexeme + "\"", k.line, k.column);
                    } else {
                        key = parseExpression();
                    }
                    if (!match(TokenType.COLON)) {
                        reportError("Diharapkan ':' pada literal map", peek(), null, null);
                    }
                    Expr val = parseExpression();
                    entries.add(new MapEntry(key, val));
                    skipNewlines();
                    if (!match(TokenType.COMMA)) break;
                    skipNewlines();
                }
                skipNewlines();
                if (!match(TokenType.RBRACE)) {
                    reportError("Diharapkan '}' penutup map", peek(), null, null);
                }
                return new MapExpr(entries, t.line, t.column);
            }
            case NEW -> {
                advance();
                // Check if `new ClassName(args...)` (Java / Jasthon class instantiation)
                if (check(TokenType.IDENTIFIER)) {
                    int save = cursor;
                    StringBuilder cls = new StringBuilder(advance().lexeme);
                    while (match(TokenType.DOT)) {
                        if (check(TokenType.IDENTIFIER)) {
                            cls.append(".").append(advance().lexeme);
                        } else break;
                    }
                    if (match(TokenType.LPAREN)) {
                        List<Expr> args = parseArgList();
                        return new NewExpr(cls.toString(), args, t.line, t.column);
                    } else {
                        cursor = save;
                    }
                }
                return new NewExpr(null, List.of(), t.line, t.column);
            }
            case JNEW -> {
                advance();
                StringBuilder cls = new StringBuilder();
                if (check(TokenType.STRING)) {
                    cls.append(advance().lexeme);
                } else if (check(TokenType.IDENTIFIER)) {
                    cls.append(advance().lexeme);
                    while (match(TokenType.DOT)) {
                        if (check(TokenType.IDENTIFIER)) cls.append(".").append(advance().lexeme);
                        else break;
                    }
                } else {
                    reportError("Diharapkan nama class Java setelah 'jnew'", peek(),
                        "Contoh: jnew java.util.ArrayList()", null);
                }
                List<Expr> args = List.of();
                if (match(TokenType.LPAREN)) {
                    args = parseArgList();
                }
                return new JNewExpr(cls.toString(), args, t.line, t.column);
            }
            case READ -> {
                advance();
                Expr path;
                if (match(TokenType.LPAREN)) {
                    path = parseExpression();
                    if (!match(TokenType.RPAREN)) reportError("Diharapkan ')' pada read", peek(), null, null);
                } else {
                    path = parseUnary();
                }
                return new ReadExpr(path, t.line, t.column);
            }
            case GET -> {
                advance();
                if (match(TokenType.LPAREN)) {
                    Expr tgt = parseExpression();
                    Expr prop = match(TokenType.COMMA) ? parseExpression() : null;
                    if (!match(TokenType.RPAREN)) reportError("Diharapkan ')' pada get", peek(), null, null);
                    return new GetExpr(tgt, prop, false, t.line, t.column);
                }
                Expr tgt = parseUnary();
                Expr prop = null;
                if (!check(TokenType.NEWLINE) && !check(TokenType.END) && !check(TokenType.COMMA)
                        && !check(TokenType.RPAREN) && !check(TokenType.RBRACKET) && !isAtEnd()) {
                    prop = parseUnary();
                }
                return new GetExpr(tgt, prop, false, t.line, t.column);
            }
            case SEND -> {
                advance();
                Expr tgt, data;
                if (match(TokenType.LPAREN)) {
                    tgt = parseExpression();
                    match(TokenType.COMMA);
                    data = parseExpression();
                    if (!match(TokenType.RPAREN)) reportError("Diharapkan ')' pada send", peek(), null, null);
                } else {
                    tgt = parseUnary();
                    match(TokenType.COMMA);
                    data = parseUnary();
                }
                return new SendExpr(tgt, data, t.line, t.column);
            }
            case FN -> {
                advance();
                String name = null;
                if (check(TokenType.IDENTIFIER) && peekNext().type == TokenType.LPAREN) {
                    name = advance().lexeme;
                }
                List<String> params = parseFnParams();
                match(TokenType.DO);
                boolean isMulti = check(TokenType.NEWLINE);
                BlockStmt body;
                if (isMulti) {
                    advance();
                    body = parseBlock(STOP_END);
                    skipNewlines();
                    if (!match(TokenType.END)) {
                        reportError("Diharapkan 'end' untuk menutup ekspresi fungsi multi-baris", peek(), null, null);
                    }
                } else {
                    Stmt s = parseStatement();
                    body = new BlockStmt(s != null ? List.of(s) : List.of(), t.line, t.column);
                    match(TokenType.END);
                }
                return new FnExpr(name, params, body, false, t.line, t.column);
            }
            case IF -> {
                advance();
                Expr cond = parseExpression();
                match(TokenType.THEN);
                boolean isMulti = check(TokenType.NEWLINE);
                BlockStmt thenB;
                BlockStmt elseB = null;
                if (isMulti) {
                    advance();
                    thenB = parseBlock(STOP_IF);
                    skipNewlines();
                    if (match(TokenType.ELSE)) {
                        if (check(TokenType.NEWLINE)) advance();
                        elseB = parseBlock(STOP_END);
                    }
                    skipNewlines();
                    if (!match(TokenType.END)) {
                        reportError("Diharapkan 'end' untuk menutup ekspresi 'if' multi-baris", peek(), null, null);
                    }
                } else {
                    Expr thenE = parseExpression();
                    thenB = new BlockStmt(List.of(new ExprStmt(thenE, t.line, t.column)), t.line, t.column);
                    if (match(TokenType.ELSE)) {
                        Expr elseE = parseExpression();
                        elseB = new BlockStmt(List.of(new ExprStmt(elseE, t.line, t.column)), t.line, t.column);
                    }
                    match(TokenType.END);
                }
                return new IfExpr(cond, thenB, elseB, t.line, t.column);
            }
            case LOOP -> {
                advance();
                Expr count = parseExpression();
                match(TokenType.DO);
                boolean isMulti = check(TokenType.NEWLINE);
                BlockStmt body;
                if (isMulti) {
                    advance();
                    body = parseBlock(STOP_END);
                    skipNewlines();
                    if (!match(TokenType.END)) {
                        reportError("Diharapkan 'end' untuk menutup ekspresi 'loop' multi-baris", peek(), null, null);
                    }
                } else {
                    Stmt s = parseStatement();
                    body = new BlockStmt(s != null ? List.of(s) : List.of(), t.line, t.column);
                    match(TokenType.END);
                }
                return new LoopExpr(count, body, t.line, t.column);
            }
            case IDENTIFIER -> {
                // Single-param arrow lambda: x => expr
                if (peekNext().type == TokenType.ARROW) {
                    Token param = advance();
                    return parseArrowLambda(List.of(param.lexeme), t);
                }
                advance();
                // Space-separated call for known-arity function when NOT followed by operator / ( / . / [ / newline
                if (shouldParseSpaceCall(t.lexeme)) {
                    int arity = functionArity.get(t.lexeme);
                    List<Expr> args = new ArrayList<>();
                    for (int i = 0; i < arity; i++) {
                        if (check(TokenType.NEWLINE) || check(TokenType.END) || check(TokenType.ELSE)
                                || check(TokenType.ELIF) || check(TokenType.COMMA) || check(TokenType.RPAREN)
                                || check(TokenType.RBRACKET) || isAtEnd()) {
                            break;
                        }
                        args.add(parseUnary());
                        match(TokenType.COMMA);
                    }
                    return new CallExpr(new VarExpr(t.lexeme, t.line, t.column), args, t.line, t.column);
                }
                return new VarExpr(t.lexeme, t.line, t.column);
            }
            case PRINT -> {
                advance();
                if (match(TokenType.LPAREN)) {
                    List<Expr> args = parseArgList();
                    return new CallExpr(new VarExpr("__print", t.line, t.column), args, t.line, t.column);
                }
                Expr arg = parseUnary();
                return new CallExpr(new VarExpr("__print", t.line, t.column), List.of(arg), t.line, t.column);
            }
            default -> {
                reportError("Ekspresi tidak terduga '" + t.lexeme + "'", t, null, null);
                advance();
                return new LiteralExpr(null, "nil", t.line, t.column);
            }
        }
    }

    private boolean shouldParseSpaceCall(String name) {
        Integer arity = functionArity.get(name);
        if (arity == null || arity <= 0) return false;
        Token next = peek();
        return switch (next.type) {
            case NUMBER, STRING, TRUE, FALSE, NIL, IDENTIFIER, LBRACKET, LBRACE, SELF, SUPER -> true;
            default -> false;
        };
    }

    private Expr parseStringLiteral(Token t) {
        String s = t.lexeme;
        if (s.indexOf('$') < 0 && s.indexOf('\u0001') < 0) {
            return new LiteralExpr(s, null, t.line, t.column);
        }

        List<InterpPart> parts = new ArrayList<>();
        StringBuilder buf = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\u0001') {
                buf.append('$');
                i++;
            } else if (c == '$' && i + 1 < s.length() && s.charAt(i + 1) == '{') {
                if (!buf.isEmpty()) {
                    parts.add(new InterpPart(false, buf.toString(), null));
                    buf.setLength(0);
                }
                int start = i + 2;
                int depth = 1;
                int j = start;
                while (j < s.length() && depth > 0) {
                    char ch = s.charAt(j);
                    if (ch == '{') depth++;
                    else if (ch == '}') depth--;
                    j++;
                }
                String exprSrc = s.substring(start, Math.max(start, j - 1));
                Lexer subLex = new Lexer(exprSrc);
                List<Token> subToks = subLex.tokenize();
                Parser subParser = new Parser(subToks);
                Expr subExpr = subParser.parseExpression();
                parts.add(new InterpPart(true, exprSrc, subExpr));
                i = j;
            } else if (c == '$' && i + 1 < s.length() && isIdentStart(s.charAt(i + 1))) {
                int start = i + 1;
                int j = start;
                while (j < s.length() && (isIdentStart(s.charAt(j)) || Character.isDigit(s.charAt(j)))) {
                    j++;
                }
                String varName = s.substring(start, j);
                reportError(
                    "Sintaks lama '$" + varName + "' tidak diperbolehkan di dalam string. Wajib pakai '${" + varName + "}'.",
                    t,
                    "Ubah '$" + varName + "' menjadi '${" + varName + "}'",
                    "Jika ingin menulis simbol dolar biasa, gunakan '\\$" + varName + "'."
                );
                buf.append('$').append(varName);
                i = j;
            } else {
                buf.append(c);
                i++;
            }
        }
        if (!buf.isEmpty()) {
            parts.add(new InterpPart(false, buf.toString(), null));
        }

        // If only plain text after stripping \u0001 sentinel
        if (parts.size() == 1 && !parts.get(0).isExpr()) {
            return new LiteralExpr(parts.get(0).text(), null, t.line, t.column);
        }
        return new InterpStringExpr(parts, t.line, t.column);
    }

    private boolean isIdentStart(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }
}
