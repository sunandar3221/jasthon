package dev.jasthon;

import dev.jasthon.AST.BlockStmt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class Main {
    private static final String VERSION = "1.2.2";

    private Main() {}

    public static void main(String[] args) {
        if (args.length == 0) {
            Repl.start();
            return;
        }

        String cmd = args[0];
        switch (cmd) {
            case "-v", "--version", "version" -> {
                System.out.println("Jasthon " + VERSION + " (JVM " + System.getProperty("java.version") + ")");
                return;
            }
            case "-h", "--help", "help" -> {
                printHelp();
                return;
            }
            case "repl" -> {
                Repl.start();
                return;
            }
            case "convert", "transpile" -> {
                handleConvert(Arrays.copyOfRange(args, 1, args.length));
                return;
            }
            case "check" -> {
                handleCheck(Arrays.copyOfRange(args, 1, args.length));
                return;
            }
            case "-e", "--eval" -> {
                if (args.length < 2) {
                    System.err.println("Penggunaan: jasthon -e \"<kode>\"");
                    System.exit(1);
                }
                StdLib.setCliArgs(List.of("-e"));
                runSource("<eval>", args[1], null);
                return;
            }
            default -> {
                // Run script file (.jsn, .jas, .fsn, .eas)
                String scriptPath = args[0];
                List<String> scriptArgs = new ArrayList<>();
                for (String a : args) scriptArgs.add(a);
                StdLib.setCliArgs(scriptArgs);
                runFile(scriptPath);
            }
        }
    }

    private static void handleConvert(String[] args) {
        String inputFile = null;
        String outputFile = null;
        String target = null; // "fasthon", "jasthon", "java"

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-o", "--output" -> {
                    if (i + 1 < args.length) outputFile = args[++i];
                }
                case "--to" -> {
                    if (i + 1 < args.length) {
                        String t = args[++i].toLowerCase();
                        if (t.equals("fasthon") || t.equals("fsn") || t.equals("fasthonjit")) {
                            target = "fasthon";
                        } else if (t.equals("jasthon") || t.equals("jsn") || t.equals("jas")) {
                            target = "jasthon";
                        } else if (t.equals("java")) {
                            target = "java";
                        } else {
                            System.err.println("Target tidak dikenal: " + t + " (gunakan 'fasthon', 'jasthon', atau 'java')");
                            System.exit(1);
                        }
                    }
                }
                case "--to-fasthon" -> target = "fasthon";
                case "--to-jasthon" -> target = "jasthon";
                case "--to-java" -> target = "java";
                default -> {
                    if (inputFile == null) inputFile = args[i];
                }
            }
        }

        if (inputFile == null) {
            System.err.println("Penggunaan: jasthon convert <file> [--to fasthon|jasthon|java] [-o output]");
            System.exit(1);
        }

        // Auto-detect target from extension if not explicitly provided
        if (target == null) {
            if (outputFile != null) {
                if (outputFile.endsWith(".fsn") || outputFile.endsWith(".eas")) target = "fasthon";
                else if (outputFile.endsWith(".java")) target = "java";
                else target = "jasthon";
            } else if (inputFile.endsWith(".fsn") || inputFile.endsWith(".eas") || inputFile.endsWith(".java")) {
                target = "jasthon";
            } else {
                target = "fasthon";
            }
        }

        try {
            String src = Files.readString(Path.of(inputFile), StandardCharsets.UTF_8);
            String converted;
            String targetLabel;

            if (inputFile.endsWith(".java") && target.equals("jasthon")) {
                converted = JavaToJasthon.convert(src);
                targetLabel = "Jasthon (dari Java)";
            } else if (inputFile.endsWith(".java") && target.equals("fasthon")) {
                String asJasthon = JavaToJasthon.convert(src);
                converted = Converter.convert(asJasthon, Converter.Target.FASTHON);
                targetLabel = "FasthonJIT (dari Java)";
            } else if (target.equals("java")) {
                String clsName = "Main";
                if (outputFile != null) {
                    String base = Path.of(outputFile).getFileName().toString();
                    if (base.endsWith(".java")) clsName = base.substring(0, base.length() - 5);
                }
                converted = JavaConverter.convert(src, clsName);
                targetLabel = "Java";
            } else if (target.equals("fasthon")) {
                converted = Converter.convert(src, Converter.Target.FASTHON);
                targetLabel = "FasthonJIT";
            } else {
                converted = Converter.convert(src, Converter.Target.JASTHON);
                targetLabel = "Jasthon";
            }

            if (outputFile != null) {
                Files.writeString(Path.of(outputFile), converted, StandardCharsets.UTF_8);
                System.out.println("Berhasil mengonversi '" + inputFile + "' -> '" + outputFile
                    + "' (target: " + targetLabel + ")");
            } else {
                System.out.print(converted);
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca/menulis file: " + e.getMessage());
            System.exit(1);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static void handleCheck(String[] args) {
        if (args.length < 1) {
            System.err.println("Penggunaan: jasthon check <file>");
            System.exit(1);
        }
        String file = args[0];
        try {
            String src = Files.readString(Path.of(file), StandardCharsets.UTF_8);
            Lexer lexer = new Lexer(src);
            List<Token> tokens = lexer.tokenize();
            if (lexer.hasErrors()) {
                lexer.getErrors().forEach(System.err::println);
                System.exit(1);
            }
            Parser parser = new Parser(tokens);
            parser.parseProgram();
            if (parser.hasErrors()) {
                parser.getErrors().forEach(System.err::println);
                System.exit(1);
            }
            System.out.println("OK: '" + file + "' valid (0 error sintaks).");
        } catch (IOException e) {
            System.err.println("Gagal membaca file '" + file + "': " + e.getMessage());
            System.exit(1);
        }
    }

    private static void runFile(String filePath) {
        Path path = Path.of(filePath).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            System.err.println("File tidak ditemukan: " + filePath);
            System.exit(1);
        }
        try {
            String src = Files.readString(path, StandardCharsets.UTF_8);
            String parentDir = path.getParent() != null ? path.getParent().toString() : ".";
            runSource(filePath, src, parentDir);
        } catch (IOException e) {
            System.err.println("Gagal membaca file '" + filePath + "': " + e.getMessage());
            System.exit(1);
        }
    }

    private static void runSource(String filename, String source, String baseDir) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        if (lexer.hasErrors()) {
            for (String err : lexer.getErrors()) System.err.println(err);
            System.exit(1);
        }

        Parser parser = new Parser(tokens);
        BlockStmt program = parser.parseProgram();
        if (parser.hasErrors()) {
            for (String err : parser.getErrors()) System.err.println(err);
            System.exit(1);
        }

        Interpreter interpreter = new Interpreter();
        if (baseDir != null) interpreter.addSearchPath(baseDir);

        try {
            interpreter.run(program);
        } catch (StackOverflowError e) {
            System.err.println("RuntimeError: Rekursi terlalu dalam (StackOverflowError). Pastikan fungsi rekursif memiliki kondisi berhenti.");
            System.exit(1);
        } catch (JasthonException je) {
            if (je.line > 0) {
                System.err.println(Diagnostic.formatWithSource(filename, source, "RuntimeError",
                    je.getMessage(), je.line, Math.max(1, je.column), 1, null, null));
            } else {
                System.err.println("RuntimeError: " + je.getMessage());
            }
            System.exit(1);
        } catch (Exception e) {
            System.err.println("RuntimeError: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
            System.exit(1);
        }
    }

    private static void printHelp() {
        System.out.println("""
            Jasthon v%s — Bahasa Pemrograman Berbasis JVM (Turunan FasthonJIT)
            Lisensi: Mozilla Public License 2.0 (MPL-2.0)

            Penggunaan:
              jasthon                         Jalankan interactive REPL
              jasthon <file.jsn|.fsn|.eas>    Jalankan skrip Jasthon atau FasthonJIT
              jasthon -e "<kode>"             Evaluasi kode langsung dari CLI
              jasthon check <file>            Validasi sintaks tanpa eksekusi
              jasthon convert <file> [opsi]   Konversi Jasthon <-> FasthonJIT <-> Java
                --to fasthon | jasthon | java Target bahasa hasil konversi
                -o, --output <file>           Tulis hasil ke berkas output
              jasthon --version               Tampilkan versi Jasthon & JVM
              jasthon --help                  Tampilkan bantuan ini

            Contoh:
              jasthon examples/java_interop.jsn
              jasthon examples/shared.fsn
              jasthon convert app.jsn --to fasthon -o app.fsn
              jasthon convert app.fsn --to jasthon -o app.jsn
              jasthon convert app.jsn --to java -o App.java
              jasthon convert App.java --to jasthon -o app.jsn
            """.formatted(VERSION));
    }
}
