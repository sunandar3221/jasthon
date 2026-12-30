package dev.jasthon;

public final class Token {
    public final TokenType type;
    public final String lexeme;
    public final long intValue;
    public final double floatValue;
    public final boolean isFloat;
    public final int line;
    public final int column;

    public Token(TokenType type, String lexeme, int line, int column) {
        this(type, lexeme, 0L, 0.0, false, line, column);
    }

    public Token(TokenType type, String lexeme, long intValue, double floatValue, boolean isFloat, int line, int column) {
        this.type = type;
        this.lexeme = lexeme;
        this.intValue = intValue;
        this.floatValue = floatValue;
        this.isFloat = isFloat;
        this.line = line;
        this.column = column;
    }

    @Override
    public String toString() {
        return type + "(" + lexeme + ")@" + line + ":" + column;
    }
}
