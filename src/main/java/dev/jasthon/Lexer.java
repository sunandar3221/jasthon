package dev.jasthon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Lexer {
    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();

    static {
        // Output
        KEYWORDS.put("print", TokenType.PRINT);
        KEYWORDS.put("silent_print", TokenType.SILENT_PRINT);

        // Control flow
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("elif", TokenType.ELIF);
        KEYWORDS.put("elseif", TokenType.ELIF);
        KEYWORDS.put("then", TokenType.THEN);
        KEYWORDS.put("do", TokenType.DO);
        KEYWORDS.put("end", TokenType.END);
        KEYWORDS.put("match", TokenType.MATCH);
        KEYWORDS.put("case", TokenType.CASE);

        // Loops
        KEYWORDS.put("loop", TokenType.LOOP);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("for", TokenType.FOR);
        KEYWORDS.put("in", TokenType.IN);
        KEYWORDS.put("repeat", TokenType.REPEAT);
        KEYWORDS.put("until", TokenType.UNTIL);
        KEYWORDS.put("break", TokenType.BREAK);
        KEYWORDS.put("continue", TokenType.CONTINUE);

        // Variables & functions
        KEYWORDS.put("var", TokenType.VAR);
        KEYWORDS.put("let", TokenType.VAR);
        KEYWORDS.put("fn", TokenType.FN);
        KEYWORDS.put("def", TokenType.FN);
        KEYWORDS.put("define", TokenType.FN);
        KEYWORDS.put("func", TokenType.FN);
        KEYWORDS.put("function", TokenType.FN);
        KEYWORDS.put("otherwise", TokenType.ELSE);
        KEYWORDS.put("when", TokenType.MATCH);
        KEYWORDS.put("return", TokenType.RETURN);

        // Modules & Fasthon commands
        KEYWORDS.put("use", TokenType.USE);
        KEYWORDS.put("import", TokenType.USE);
        KEYWORDS.put("include", TokenType.USE);
        KEYWORDS.put("require", TokenType.USE);
        KEYWORDS.put("new", TokenType.NEW);
        KEYWORDS.put("get", TokenType.GET);
        KEYWORDS.put("set", TokenType.SET);
        KEYWORDS.put("read", TokenType.READ);
        KEYWORDS.put("write", TokenType.WRITE);
        KEYWORDS.put("send", TokenType.SEND);
        KEYWORDS.put("app", TokenType.APP);
        KEYWORDS.put("window", TokenType.WINDOW);
        KEYWORDS.put("run", TokenType.RUN);

        // Jasthon extensions
        KEYWORDS.put("jimport", TokenType.JIMPORT);
        KEYWORDS.put("jnew", TokenType.JNEW);
        KEYWORDS.put("from", TokenType.FROM);
        KEYWORDS.put("as", TokenType.AS);
        KEYWORDS.put("each", TokenType.EACH);
        KEYWORDS.put("times", TokenType.TIMES);
        KEYWORDS.put("unless", TokenType.UNLESS);
        KEYWORDS.put("is", TokenType.IS);
        KEYWORDS.put("try", TokenType.TRY);
        KEYWORDS.put("catch", TokenType.CATCH);
        KEYWORDS.put("finally", TokenType.FINALLY);
        KEYWORDS.put("throw", TokenType.THROW);
        KEYWORDS.put("class", TokenType.CLASS);
        KEYWORDS.put("extends", TokenType.EXTENDS);
        KEYWORDS.put("self", TokenType.SELF);
        KEYWORDS.put("super", TokenType.SUPER);

        // Logical
        KEYWORDS.put("and", TokenType.AND);
        KEYWORDS.put("or", TokenType.OR);
        KEYWORDS.put("not", TokenType.NOT);

        // Literals
        KEYWORDS.put("true", TokenType.TRUE);
        KEYWORDS.put("True", TokenType.TRUE);
        KEYWORDS.put("TRUE", TokenType.TRUE);
        KEYWORDS.put("false", TokenType.FALSE);
        KEYWORDS.put("False", TokenType.FALSE);
        KEYWORDS.put("FALSE", TokenType.FALSE);
        KEYWORDS.put("nil", TokenType.NIL);
        KEYWORDS.put("Nil", TokenType.NIL);
        KEYWORDS.put("NIL", TokenType.NIL);
        KEYWORDS.put("null", TokenType.NIL);
        KEYWORDS.put("Null", TokenType.NIL);
        KEYWORDS.put("NULL", TokenType.NIL);
        KEYWORDS.put("None", TokenType.NIL);
        KEYWORDS.put("none", TokenType.NIL);
        KEYWORDS.put("NONE", TokenType.NIL);
    }

    private final String source;
    private int cursor = 0;
    private int line = 1;
    private int column = 1;
    private int bracketNesting = 0;
    private final List<String> errors = new ArrayList<>();

    public Lexer(String source) {
        if (source != null && source.startsWith("\uFEFF")) {
            this.source = source.substring(1);
        } else {
            this.source = source != null ? source : "";
        }
    }

    public List<String> getErrors() {
        return errors;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    private boolean isAtEnd() {
        return cursor >= source.length();
    }

    private char peek() {
        return isAtEnd() ? '\0' : source.charAt(cursor);
    }

    private char peekNext() {
        return (cursor + 1 >= source.length()) ? '\0' : source.charAt(cursor + 1);
    }

    private char peekAt(int offset) {
        int idx = cursor + offset;
        return (idx >= source.length()) ? '\0' : source.charAt(idx);
    }

    private char advance() {
        char c = source.charAt(cursor++);
        column++;
        return c;
    }

    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(cursor) != expected) return false;
        cursor++;
        column++;
        return true;
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();

        while (!isAtEnd()) {
            char c = advance();

            if (c == ' ' || c == '\t' || c == '\r') {
                continue;
            }

            // Python/Shell comment: # ...
            if (c == '#') {
                while (!isAtEnd() && peek() != '\n') advance();
                continue;
            }

            // C/Java comment: // ...
            if (c == '/' && peek() == '/') {
                advance();
                while (!isAtEnd() && peek() != '\n') advance();
                continue;
            }

            // C/Java block comment: /* ... */
            if (c == '/' && peek() == '*') {
                advance();
                while (!isAtEnd()) {
                    if (peek() == '\n') {
                        line++;
                        column = 0;
                    }
                    if (peek() == '*' && peekNext() == '/') {
                        advance();
                        advance();
                        break;
                    }
                    advance();
                }
                continue;
            }

            // Lua comments: -- ... or --[[ ... ]]
            if (c == '-' && peek() == '-') {
                advance();
                if (peek() == '[' && peekNext() == '[') {
                    advance();
                    advance();
                    while (!isAtEnd()) {
                        if (peek() == '\n') {
                            line++;
                            column = 0;
                        }
                        if (peek() == ']' && peekNext() == ']') {
                            advance();
                            advance();
                            break;
                        }
                        advance();
                    }
                } else {
                    while (!isAtEnd() && peek() != '\n') advance();
                }
                continue;
            }

            if (c == '\n') {
                if (bracketNesting == 0) {
                    if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).type != TokenType.NEWLINE) {
                        tokens.add(new Token(TokenType.NEWLINE, "\n", line, column));
                    }
                }
                line++;
                column = 1;
                continue;
            }

            // Strings (single, double, triple-multiline)
            if (c == '"' || c == '\'') {
                if (peek() == c && peekNext() == c) {
                    advance();
                    advance();
                    tokens.add(readString(c, true));
                } else {
                    tokens.add(readString(c, false));
                }
                continue;
            }

            // Unicode smart quotes
            if (c == '\u201C' || c == '\u201D') {
                tokens.add(readString('"', false));
                continue;
            }
            if (c == '\u2018' || c == '\u2019') {
                tokens.add(readString('\'', false));
                continue;
            }

            if (c >= '0' && c <= '9') {
                tokens.add(readNumber(c));
                continue;
            }

            if (c == '$') {
                int errLine = line;
                int errCol = column - 1;
                StringBuilder badName = new StringBuilder();
                while (!isAtEnd() && isIdentPart(peek())) {
                    badName.append(advance());
                }
                if (!badName.isEmpty()) {
                    errors.add(Diagnostic.format(
                        "SyntaxError",
                        "Sintaks lama '$" + badName + "' tidak diperbolehkan di Jasthon.",
                        errLine, errCol, badName.length() + 1,
                        "Gunakan '" + badName + "' langsung di luar string, atau '\"${" + badName + "}\"' di dalam string.",
                        "Di Jasthon, interpolasi variabel wajib memakai kurung kurawal ${...}."
                    ));
                } else {
                    errors.add(Diagnostic.format(
                        "SyntaxError",
                        "Karakter '$' tidak terduga di luar string.",
                        errLine, errCol, 1,
                        null,
                        "Gunakan '${variabel}' di dalam string untuk menampilkan nilai variabel."
                    ));
                }
                continue;
            }

            if (isIdentStart(c)) {
                tokens.add(readIdentifier(false));
                continue;
            }

            int curLine = line;
            int curCol = column - 1;

            switch (c) {
                case '=':
                    if (match('=')) tokens.add(new Token(TokenType.EQUAL_EQUAL, "==", curLine, curCol));
                    else if (match('>')) tokens.add(new Token(TokenType.ARROW, "=>", curLine, curCol));
                    else tokens.add(new Token(TokenType.ASSIGN, "=", curLine, curCol));
                    break;
                case '!':
                    if (match('=')) tokens.add(new Token(TokenType.BANG_EQUAL, "!=", curLine, curCol));
                    else tokens.add(new Token(TokenType.NOT, "!", curLine, curCol));
                    break;
                case '~':
                    if (match('=')) tokens.add(new Token(TokenType.BANG_EQUAL, "!=", curLine, curCol));
                    else tokens.add(new Token(TokenType.NOT, "~", curLine, curCol));
                    break;
                case '<':
                    if (match('=')) tokens.add(new Token(TokenType.LESS_EQUAL, "<=", curLine, curCol));
                    else tokens.add(new Token(TokenType.LESS, "<", curLine, curCol));
                    break;
                case '>':
                    if (match('=')) tokens.add(new Token(TokenType.GREATER_EQUAL, ">=", curLine, curCol));
                    else tokens.add(new Token(TokenType.GREATER, ">", curLine, curCol));
                    break;
                case '+':
                    if (match('=')) tokens.add(new Token(TokenType.PLUS_ASSIGN, "+=", curLine, curCol));
                    else tokens.add(new Token(TokenType.PLUS, "+", curLine, curCol));
                    break;
                case '-':
                    if (match('=')) tokens.add(new Token(TokenType.MINUS_ASSIGN, "-=", curLine, curCol));
                    else tokens.add(new Token(TokenType.MINUS, "-", curLine, curCol));
                    break;
                case '*':
                    if (match('*')) tokens.add(new Token(TokenType.STAR_STAR, "**", curLine, curCol));
                    else if (match('=')) tokens.add(new Token(TokenType.STAR_ASSIGN, "*=", curLine, curCol));
                    else tokens.add(new Token(TokenType.STAR, "*", curLine, curCol));
                    break;
                case '/':
                    if (match('=')) tokens.add(new Token(TokenType.SLASH_ASSIGN, "/=", curLine, curCol));
                    else tokens.add(new Token(TokenType.SLASH, "/", curLine, curCol));
                    break;
                case '%':
                    if (match('=')) tokens.add(new Token(TokenType.PERCENT_ASSIGN, "%=", curLine, curCol));
                    else tokens.add(new Token(TokenType.PERCENT, "%", curLine, curCol));
                    break;
                case '(':
                    bracketNesting++;
                    tokens.add(new Token(TokenType.LPAREN, "(", curLine, curCol));
                    break;
                case ')':
                    if (bracketNesting > 0) bracketNesting--;
                    tokens.add(new Token(TokenType.RPAREN, ")", curLine, curCol));
                    break;
                case '[':
                    bracketNesting++;
                    tokens.add(new Token(TokenType.LBRACKET, "[", curLine, curCol));
                    break;
                case ']':
                    if (bracketNesting > 0) bracketNesting--;
                    tokens.add(new Token(TokenType.RBRACKET, "]", curLine, curCol));
                    break;
                case '{':
                    bracketNesting++;
                    tokens.add(new Token(TokenType.LBRACE, "{", curLine, curCol));
                    break;
                case '}':
                    if (bracketNesting > 0) bracketNesting--;
                    tokens.add(new Token(TokenType.RBRACE, "}", curLine, curCol));
                    break;
                case ',':
                    tokens.add(new Token(TokenType.COMMA, ",", curLine, curCol));
                    break;
                case ';':
                    if (bracketNesting == 0) {
                        if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).type != TokenType.NEWLINE) {
                            tokens.add(new Token(TokenType.NEWLINE, ";", curLine, curCol));
                        }
                    }
                    break;
                case '.':
                    if (match('.')) {
                        if (match('<')) tokens.add(new Token(TokenType.DOT_DOT_LT, "..<", curLine, curCol));
                        else tokens.add(new Token(TokenType.DOT_DOT, "..", curLine, curCol));
                    } else {
                        tokens.add(new Token(TokenType.DOT, ".", curLine, curCol));
                    }
                    break;
                case ':':
                    tokens.add(new Token(TokenType.COLON, ":", curLine, curCol));
                    break;
                case '?':
                    tokens.add(new Token(TokenType.QUESTION, "?", curLine, curCol));
                    break;
                case '&':
                    if (match('&')) tokens.add(new Token(TokenType.AND, "&&", curLine, curCol));
                    else tokens.add(new Token(TokenType.AND, "&", curLine, curCol));
                    break;
                case '|':
                    if (match('|')) tokens.add(new Token(TokenType.OR, "||", curLine, curCol));
                    else if (match('>')) tokens.add(new Token(TokenType.PIPE_GT, "|>", curLine, curCol));
                    else tokens.add(new Token(TokenType.OR, "|", curLine, curCol));
                    break;
                default:
                    if (c >= 32) {
                        errors.add(Diagnostic.format(
                            "SyntaxError",
                            "Karakter tidak terduga '" + c + "'.",
                            curLine, curCol, 1, null, null
                        ));
                    }
                    break;
            }
        }

        if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).type != TokenType.NEWLINE) {
            tokens.add(new Token(TokenType.NEWLINE, "\n", line, column));
        }
        tokens.add(new Token(TokenType.END_OF_FILE, "", line, column));
        return tokens;
    }

    private boolean isIdentStart(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private boolean isIdentPart(char c) {
        return isIdentStart(c) || (c >= '0' && c <= '9');
    }

    private Token readString(char quoteChar, boolean isMultiline) {
        int startLine = line;
        int startCol = column - (isMultiline ? 3 : 1);
        StringBuilder sb = new StringBuilder();

        while (!isAtEnd()) {
            char p = peek();
            if (isMultiline) {
                if (p == quoteChar && peekNext() == quoteChar && peekAt(2) == quoteChar) {
                    advance(); advance(); advance();
                    return new Token(TokenType.STRING, sb.toString(), startLine, startCol);
                }
                if (p == '\n') {
                    line++;
                    column = 0;
                }
            } else {
                if (p == quoteChar) {
                    advance();
                    return new Token(TokenType.STRING, sb.toString(), startLine, startCol);
                }
                if ((quoteChar == '"' && (p == '\u201C' || p == '\u201D')) ||
                    (quoteChar == '\'' && (p == '\u2018' || p == '\u2019'))) {
                    advance();
                    return new Token(TokenType.STRING, sb.toString(), startLine, startCol);
                }
                if (p == '\n' || p == '\r') {
                    errors.add(Diagnostic.format(
                        "SyntaxError",
                        "String literal tidak ditutup (unterminated string literal).",
                        startLine, startCol, Math.max(1, sb.length() + 1),
                        null,
                        "Pastikan menambahkan tanda kutip penutup '" + quoteChar + "' sebelum baris baru."
                    ));
                    return new Token(TokenType.STRING, sb.toString(), startLine, startCol);
                }
            }

            if (p == '\\') {
                advance();
                if (!isAtEnd()) {
                    char esc = advance();
                    switch (esc) {
                        case '\n' -> { line++; column = 1; }
                        case 'n' -> sb.append('\n');
                        case 't' -> sb.append('\t');
                        case 'r' -> sb.append('\r');
                        case '0' -> sb.append('\0');
                        case '"' -> sb.append('"');
                        case '\'' -> sb.append('\'');
                        case '\\' -> sb.append('\\');
                        case '$' -> sb.append('\u0001'); // escaped dollar sentinel
                        default -> sb.append(esc);
                    }
                }
            } else {
                sb.append(advance());
            }
        }

        errors.add(Diagnostic.format(
            "SyntaxError",
            "String literal tidak ditutup (unterminated string literal).",
            startLine, startCol, Math.max(1, sb.length() + 1),
            null,
            "Pastikan menambahkan tanda kutip penutup '" + quoteChar + "' di akhir teks string."
        ));
        return new Token(TokenType.STRING, sb.toString(), startLine, startCol);
    }

    private Token readNumber(char first) {
        int startLine = line;
        int startCol = column - 1;
        int startPos = cursor - 1;

        if (first == '0' && !isAtEnd() && (peek() == 'x' || peek() == 'X')) {
            advance();
            StringBuilder digits = new StringBuilder();
            while (!isAtEnd() && (isHexDigit(peek()) || peek() == '_')) {
                char ch = advance();
                if (ch != '_') digits.append(ch);
            }
            String lex = source.substring(startPos, cursor);
            long val = digits.isEmpty() ? 0L : Long.parseLong(digits.toString(), 16);
            return new Token(TokenType.NUMBER, lex, val, val, false, startLine, startCol);
        }

        if (first == '0' && !isAtEnd() && (peek() == 'b' || peek() == 'B')) {
            advance();
            StringBuilder digits = new StringBuilder();
            while (!isAtEnd() && (peek() == '0' || peek() == '1' || peek() == '_')) {
                char ch = advance();
                if (ch != '_') digits.append(ch);
            }
            String lex = source.substring(startPos, cursor);
            long val = digits.isEmpty() ? 0L : Long.parseLong(digits.toString(), 2);
            return new Token(TokenType.NUMBER, lex, val, val, false, startLine, startCol);
        }

        boolean isFloat = false;
        StringBuilder clean = new StringBuilder();
        clean.append(first);
        while (!isAtEnd() && (Character.isDigit(peek()) || peek() == '_')) {
            char ch = advance();
            if (ch != '_') clean.append(ch);
        }

        if (peek() == '.' && Character.isDigit(peekNext())) {
            isFloat = true;
            clean.append(advance());
            while (!isAtEnd() && (Character.isDigit(peek()) || peek() == '_')) {
                char ch = advance();
                if (ch != '_') clean.append(ch);
            }
        }

        if (!isAtEnd() && (peek() == 'e' || peek() == 'E')) {
            char nxt = peekNext();
            if (Character.isDigit(nxt) || ((nxt == '+' || nxt == '-') && Character.isDigit(peekAt(2)))) {
                isFloat = true;
                clean.append(advance());
                if (peek() == '+' || peek() == '-') clean.append(advance());
                while (!isAtEnd() && (Character.isDigit(peek()) || peek() == '_')) {
                    char ch = advance();
                    if (ch != '_') clean.append(ch);
                }
            }
        }

        String lex = source.substring(startPos, cursor);
        if (isFloat) {
            double dv = Double.parseDouble(clean.toString());
            return new Token(TokenType.NUMBER, lex, (long) dv, dv, true, startLine, startCol);
        } else {
            try {
                long lv = Long.parseLong(clean.toString());
                return new Token(TokenType.NUMBER, lex, lv, lv, false, startLine, startCol);
            } catch (NumberFormatException e) {
                double dv = Double.parseDouble(clean.toString());
                return new Token(TokenType.NUMBER, lex, (long) dv, dv, true, startLine, startCol);
            }
        }
    }

    private boolean isHexDigit(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }

    private Token readIdentifier(boolean hasDollar) {
        int startLine = line;
        int startCol = column - 1;
        int startPos = cursor - 1;

        while (!isAtEnd() && isIdentPart(peek())) {
            advance();
        }

        String lex = hasDollar ? source.substring(startPos + 1, cursor) : source.substring(startPos, cursor);
        if (!hasDollar) {
            TokenType kw = KEYWORDS.get(lex);
            if (kw != null) {
                return new Token(kw, lex, startLine, startCol);
            }
        }
        return new Token(TokenType.IDENTIFIER, lex, startLine, startCol);
    }
}
