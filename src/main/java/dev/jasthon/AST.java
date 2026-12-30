package dev.jasthon;

import java.util.List;

public final class AST {
    private AST() {}

    public sealed interface Node permits Expr, Stmt {
        int line();
        int column();
    }

    public sealed interface Expr extends Node permits
        LiteralExpr, InterpStringExpr, VarExpr, ListExpr, MapExpr, IndexExpr, SliceExpr,
        RangeExpr, BinaryExpr, UnaryExpr, TernaryExpr, CallExpr, MethodCallExpr,
        ReadExpr, GetExpr, SendExpr, NewExpr, JNewExpr, LoopExpr, IfExpr, FnExpr, PipeExpr {}

    public sealed interface Stmt extends Node permits
        BlockStmt, ExprStmt, AssignStmt, IndexAssignStmt, IfStmt, LoopStmt, WhileStmt,
        ForStmt, ForInStmt, RepeatStmt, MatchStmt, FnDeclStmt, PrintStmt, WriteStmt,
        SetStmt, AppStmt, WindowStmt, RunStmt, UseStmt, JImportStmt, ReturnStmt,
        BreakStmt, ContinueStmt, TryStmt, ThrowStmt, ClassDeclStmt {}

    // ===== Expressions =====

    public record LiteralExpr(Object value, String rawLexeme, int line, int column) implements Expr {
        public LiteralExpr(Object value, int line, int column) {
            this(value, null, line, column);
        }
    }

    public record InterpPart(boolean isExpr, String text, Expr expr) {}

    public record InterpStringExpr(List<InterpPart> parts, int line, int column) implements Expr {}

    public record VarExpr(String name, int line, int column) implements Expr {}

    public record ListExpr(List<Expr> elements, int line, int column) implements Expr {}

    public record MapEntry(Expr key, Expr value) {}

    public record MapExpr(List<MapEntry> entries, int line, int column) implements Expr {}

    public record IndexExpr(Expr target, Expr index, int line, int column) implements Expr {}

    public record SliceExpr(Expr target, Expr start, Expr end, Expr step, int line, int column) implements Expr {}

    public record RangeExpr(Expr start, Expr end, boolean inclusive, int line, int column) implements Expr {}

    public record BinaryExpr(Expr left, TokenType op, Expr right, int line, int column) implements Expr {}

    public record UnaryExpr(TokenType op, Expr right, int line, int column) implements Expr {}

    public record TernaryExpr(Expr condition, Expr thenExpr, Expr elseExpr, int line, int column) implements Expr {}

    public record CallExpr(Expr callee, List<Expr> arguments, int line, int column) implements Expr {}

    public record MethodCallExpr(Expr target, String method, List<Expr> arguments, int line, int column) implements Expr {}

    public record ReadExpr(Expr path, int line, int column) implements Expr {}

    public record GetExpr(Expr target, Expr property, boolean isDot, int line, int column) implements Expr {}

    public record SendExpr(Expr target, Expr data, int line, int column) implements Expr {}

    public record NewExpr(String typeName, List<Expr> args, int line, int column) implements Expr {}

    public record JNewExpr(String className, List<Expr> arguments, int line, int column) implements Expr {}

    public record LoopExpr(Expr count, BlockStmt body, int line, int column) implements Expr {}

    public record IfExpr(Expr condition, BlockStmt thenBranch, BlockStmt elseBranch, int line, int column) implements Expr {}

    public record FnExpr(String name, List<String> params, BlockStmt body, boolean isArrow, int line, int column) implements Expr {}

    public record PipeExpr(Expr left, Expr right, int line, int column) implements Expr {}

    // ===== Statements =====

    public record BlockStmt(List<Stmt> statements, int line, int column) implements Stmt {}

    public record ExprStmt(Expr expression, int line, int column) implements Stmt {}

    public record AssignStmt(String name, Expr value, boolean hasVarKeyword, int line, int column) implements Stmt {}

    public record IndexAssignStmt(Expr target, Expr index, Expr value, boolean isDot, int line, int column) implements Stmt {}

    public record IfStmt(Expr condition, BlockStmt thenBranch, BlockStmt elseBranch, int line, int column) implements Stmt {}

    public record LoopStmt(Expr count, BlockStmt body, int line, int column) implements Stmt {}

    public record WhileStmt(Expr condition, BlockStmt body, int line, int column) implements Stmt {}

    public record ForStmt(String varName, Expr start, Expr end, Expr step, boolean inclusive, BlockStmt body, int line, int column) implements Stmt {}

    public record ForInStmt(String varName, Expr iterable, BlockStmt body, int line, int column) implements Stmt {}

    public record RepeatStmt(BlockStmt body, Expr untilCondition, int line, int column) implements Stmt {}

    public record MatchCase(List<Expr> patterns, BlockStmt body) {}

    public record MatchStmt(Expr subject, List<MatchCase> cases, BlockStmt elseBranch, int line, int column) implements Stmt {}

    public record FnDeclStmt(String name, List<String> params, BlockStmt body, String keyword, int line, int column) implements Stmt {}

    public record PrintStmt(List<Expr> arguments, boolean silent, int line, int column) implements Stmt {}

    public record WriteStmt(Expr path, Expr content, int line, int column) implements Stmt {}

    public record SetStmt(Expr target, Expr property, Expr value, int line, int column) implements Stmt {}

    public record AppStmt(Expr title, int line, int column) implements Stmt {}

    public record WindowStmt(Expr width, Expr height, int line, int column) implements Stmt {}

    public record RunStmt(Expr duration, int line, int column) implements Stmt {}

    public record UseStmt(String moduleName, String alias, boolean quoted, String keyword, int line, int column) implements Stmt {
        public UseStmt(String moduleName, boolean quoted, String keyword, int line, int column) {
            this(moduleName, null, quoted, keyword, line, column);
        }
    }

    public record JImportStmt(String className, String alias, boolean isWildcard, int line, int column) implements Stmt {}

    public record ReturnStmt(Expr value, int line, int column) implements Stmt {}

    public record BreakStmt(int line, int column) implements Stmt {}

    public record ContinueStmt(int line, int column) implements Stmt {}

    public record TryStmt(BlockStmt tryBlock, String catchVar, BlockStmt catchBlock, BlockStmt finallyBlock, int line, int column) implements Stmt {}

    public record ThrowStmt(Expr value, int line, int column) implements Stmt {}

    public record ClassDeclStmt(String name, String superClass, List<FnDeclStmt> methods, List<AssignStmt> fields, int line, int column) implements Stmt {}
}
