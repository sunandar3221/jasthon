package dev.jasthon;

import dev.jasthon.AST.BlockStmt;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class Repl {
    private Repl() {}

    public static void start() {
        Interpreter interpreter = new Interpreter();
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println("Jasthon v1.2.2 — JVM-based FasthonJIT with Java Interop");
        System.out.println("JVM: " + System.getProperty("java.version") + " (" + System.getProperty("java.vm.name") + ")");
        System.out.println("Ketik 'exit' untuk keluar, ':to-fsn', ':to-jsn', ':to-java', atau ':from-java <kode>'.");

        StringBuilder buffer = new StringBuilder();
        while (true) {
            try {
                System.out.print(buffer.isEmpty() ? "jsn> " : "...> ");
                System.out.flush();
                String line = reader.readLine();
                if (line == null) break;
                String trimmed = line.trim();

                if (buffer.isEmpty()) {
                    if (trimmed.equals("exit") || trimmed.equals("quit")) break;
                    if (trimmed.isEmpty()) continue;
                    if (trimmed.startsWith(":to-fsn ")) {
                        System.out.println(Converter.convert(trimmed.substring(8), Converter.Target.FASTHON));
                        continue;
                    }
                    if (trimmed.startsWith(":to-jsn ")) {
                        System.out.println(Converter.convert(trimmed.substring(8), Converter.Target.JASTHON));
                        continue;
                    }
                    if (trimmed.startsWith(":to-java ")) {
                        System.out.println(JavaConverter.convert(trimmed.substring(9), "Main"));
                        continue;
                    }
                    if (trimmed.startsWith(":from-java ")) {
                        System.out.println(JavaToJasthon.convert(trimmed.substring(11)));
                        continue;
                    }
                }

                buffer.append(line).append("\n");
                String src = buffer.toString();

                // Simple heuristic: wait for `end` if block opener outnumbers `end`
                if (needsMoreInput(src)) {
                    continue;
                }

                buffer.setLength(0);
                Lexer lexer = new Lexer(src);
                List<Token> tokens = lexer.tokenize();
                if (lexer.hasErrors()) {
                    lexer.getErrors().forEach(System.err::println);
                    continue;
                }
                Parser parser = new Parser(tokens);
                BlockStmt prog = parser.parseProgram();
                if (parser.hasErrors()) {
                    parser.getErrors().forEach(System.err::println);
                    continue;
                }
                Object result = interpreter.run(prog);
                if (result != null && !trimmed.startsWith("print")) {
                    System.out.println("=> " + JasthonValue.stringify(result));
                }
            } catch (StackOverflowError e) {
                System.err.println("RuntimeError: Rekursi terlalu dalam (StackOverflowError). Pastikan ada kondisi berhenti.");
                buffer.setLength(0);
            } catch (JasthonException je) {
                System.err.println("RuntimeError: " + je.getMessage());
            } catch (Exception e) {
                System.err.println("Error: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
                buffer.setLength(0);
            }
        }
    }

    private static boolean needsMoreInput(String src) {
        Lexer lex = new Lexer(src);
        List<Token> toks = lex.tokenize();
        int depth = 0;
        for (int i = 0; i < toks.size(); i++) {
            TokenType t = toks.get(i).type;
            if (t == TokenType.IF || t == TokenType.WHILE || t == TokenType.FOR
                    || t == TokenType.LOOP || t == TokenType.FN || t == TokenType.MATCH
                    || t == TokenType.TRY || t == TokenType.CLASS) {
                // Inline single-line `fn(...) ...` without newline after header doesn't necessarily need `end`
                depth++;
            } else if (t == TokenType.END) {
                depth--;
            }
        }
        return depth > 0;
    }
}
