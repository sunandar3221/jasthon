package dev.jasthon;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class StdLib {
    private static Random rng = new Random();
    private static List<String> cliArgs = new ArrayList<>();
    private static final BufferedReader STDIN = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

    private StdLib() {}

    public static void setCliArgs(List<String> args) {
        cliArgs = new ArrayList<>(args);
    }

    public static void installGlobals(Environment env) {
        // Core conversions & collections
        env.define("int", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.toLong(arg0(a)));
        env.define("float", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.toDouble(arg0(a)));
        env.define("str", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.stringify(arg0(a)));
        env.define("len", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.lengthOf(arg0(a)));
        env.define("__print", (JasthonFunction.NativeFunction) (i, a) -> {
            StringBuilder sb = new StringBuilder();
            for (int idx = 0; idx < a.size(); idx++) {
                if (idx > 0) sb.append(" ");
                sb.append(JasthonValue.stringify(a.get(idx)));
            }
            String out = sb.toString();
            System.out.println(out);
            return out;
        });
        env.define("type", (JasthonFunction.NativeFunction) (i, a) -> {
            Object v = arg0(a);
            if (v == null) return "nil";
            if (v instanceof Long) return "int";
            if (v instanceof Double) return "float";
            if (v instanceof Boolean) return "bool";
            if (v instanceof String) return "string";
            if (v instanceof List<?>) return "list";
            if (v instanceof Map<?, ?>) return "map";
            return v.getClass().getSimpleName();
        });

        env.define("push", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.size() >= 2 && a.get(0) instanceof List list) {
                @SuppressWarnings("unchecked")
                List<Object> l = list;
                l.add(a.get(1));
                return a.get(1);
            }
            throw new JasthonException("push(list, value) membutuhkan argumen list dan nilai.");
        });
        env.define("pop", (JasthonFunction.NativeFunction) (i, a) -> {
            if (!a.isEmpty() && a.get(0) instanceof List<?> list) {
                if (list.isEmpty()) return null;
                return list.remove(list.size() - 1);
            }
            throw new JasthonException("pop(list) membutuhkan argumen list.");
        });

        // String helpers (global)
        env.define("lower", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.stringify(arg0(a)).toLowerCase());
        env.define("to_lower", env.get("lower"));
        env.define("lowercase", env.get("lower"));
        env.define("kecil", env.get("lower"));

        env.define("upper", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.stringify(arg0(a)).toUpperCase());
        env.define("to_upper", env.get("upper"));
        env.define("uppercase", env.get("upper"));
        env.define("kapital", env.get("upper"));

        env.define("case_sensitive", (JasthonFunction.NativeFunction) (i, a) ->
            a.size() >= 2 && JasthonValue.stringify(a.get(0)).equals(JasthonValue.stringify(a.get(1))));
        env.define("caseSensitive", env.get("case_sensitive"));
        env.define("incase_sensitive", (JasthonFunction.NativeFunction) (i, a) ->
            a.size() >= 2 && JasthonValue.stringify(a.get(0)).equalsIgnoreCase(JasthonValue.stringify(a.get(1))));
        env.define("incaseSensitive", env.get("incase_sensitive"));
        env.define("iequals", env.get("incase_sensitive"));

        // Global IO aliases
        env.define("input", (JasthonFunction.NativeFunction) (i, a) -> readInput(a.isEmpty() ? "" : JasthonValue.stringify(a.get(0))));
        env.define("ask", env.get("input"));

        // Java interop global helpers
        env.define("jclass", (JasthonFunction.NativeFunction) (i, a) -> {
            String name = JasthonValue.stringify(arg0(a));
            Class<?> cls = env.resolveJavaClass(name);
            if (cls == null) throw new JasthonException("Class Java tidak ditemukan: " + name);
            return new JasthonValue.JavaClassRef(cls);
        });
        env.define("jcall", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.size() < 2) throw new JasthonException("jcall(obj, method, args...) membutuhkan minimal 2 argumen.");
            Object target = a.get(0);
            String method = JasthonValue.stringify(a.get(1));
            return JavaInterop.invokeMethod(target, method, a.subList(2, a.size()));
        });
        env.define("jstatic", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.size() < 2) throw new JasthonException("jstatic(className, method, args...) membutuhkan minimal 2 argumen.");
            String clsName = JasthonValue.stringify(a.get(0));
            Class<?> cls = env.resolveJavaClass(clsName);
            if (cls == null) throw new JasthonException("Class Java tidak ditemukan: " + clsName);
            String method = JasthonValue.stringify(a.get(1));
            return JavaInterop.invokeMethod(new JasthonValue.JavaClassRef(cls), method, a.subList(2, a.size()));
        });
        env.define("jget", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.size() < 2) throw new JasthonException("jget(obj, field) membutuhkan 2 argumen.");
            return JavaInterop.getField(a.get(0), JasthonValue.stringify(a.get(1)));
        });
        env.define("jset", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.size() < 3) throw new JasthonException("jset(obj, field, value) membutuhkan 3 argumen.");
            JavaInterop.setField(a.get(0), JasthonValue.stringify(a.get(1)), a.get(2));
            return a.get(2);
        });
        env.define("jcast", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.size() < 2) throw new JasthonException("jcast(value, typeName) membutuhkan 2 argumen.");
            return JavaInterop.castTo(a.get(0), JasthonValue.stringify(a.get(1)));
        });
        env.define("jarray", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.isEmpty()) throw new JasthonException("jarray(typeName, elems...) membutuhkan nama tipe.");
            String typeName = JasthonValue.stringify(a.get(0));
            return JavaInterop.createArray(typeName, a.subList(1, a.size()));
        });
        env.define("jtype", (JasthonFunction.NativeFunction) (i, a) -> {
            Object v = arg0(a);
            return v == null ? "null" : v.getClass().getName();
        });
    }

    public static boolean loadModule(String name, Environment env) {
        env.loadModule(name);
        switch (name) {
            case "io" -> { env.define("io", createIoModule()); return true; }
            case "math" -> { env.define("math", createMathModule()); return true; }
            case "time" -> { env.define("time", createTimeModule()); return true; }
            case "str", "string" -> { env.define("str", createStrModule()); return true; }
            case "os" -> { env.define("os", createOsModule()); return true; }
            case "path" -> { env.define("path", createPathModule()); return true; }
            case "sys" -> { env.define("sys", createSysModule()); return true; }
            case "json" -> { env.define("json", createJsonModule()); return true; }
            case "net", "http" -> {
                Map<String, Object> netMod = createNetModule();
                env.define("net", netMod);
                env.define("http", netMod);
                return true;
            }
            case "gui" -> { env.define("gui", createGuiModule()); return true; }
            default -> { return false; }
        }
    }

    private static Object arg0(List<Object> a) {
        return a.isEmpty() ? null : a.get(0);
    }

    private static Object arg(List<Object> a, int idx, String fnName) {
        if (idx >= a.size()) {
            throw new JasthonException(fnName + " membutuhkan minimal " + (idx + 1) + " argumen.");
        }
        return a.get(idx);
    }

    public static String readInput(String prompt) {
        if (prompt != null && !prompt.isEmpty()) {
            System.out.print(prompt);
            System.out.flush();
        }
        try {
            String line = STDIN.readLine();
            return line != null ? line : "";
        } catch (IOException e) {
            return "";
        }
    }

    public static String readFile(String path) {
        try {
            return Files.readString(Path.of(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    public static void writeFile(String path, String content, boolean append) {
        try {
            Path p = Path.of(path);
            if (append) {
                Files.writeString(p, content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } else {
                Files.writeString(p, content, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new JasthonException("Gagal menulis file '" + path + "': " + e.getMessage());
        }
    }

    public static String httpGet(String url) {
        String fullUrl = url.startsWith("http://") || url.startsWith("https://") ? url : "http://" + url;
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create(fullUrl)).GET().build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.body();
        } catch (Exception e) {
            throw new JasthonException("HTTP GET gagal ke " + fullUrl + ": " + e.getMessage());
        }
    }

    public static String httpPost(String url, String payload) {
        String fullUrl = url.startsWith("http://") || url.startsWith("https://") ? url : "http://" + url;
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.body();
        } catch (Exception e) {
            throw new JasthonException("HTTP POST gagal ke " + fullUrl + ": " + e.getMessage());
        }
    }

    private static Map<String, Object> createIoModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("input", (JasthonFunction.NativeFunction) (i, a) -> readInput(a.isEmpty() ? "" : JasthonValue.stringify(a.get(0))));
        m.put("ask", m.get("input"));
        m.put("print", (JasthonFunction.NativeFunction) (i, a) -> {
            StringBuilder sb = new StringBuilder();
            for (int idx = 0; idx < a.size(); idx++) {
                if (idx > 0) sb.append(" ");
                sb.append(JasthonValue.stringify(a.get(idx)));
            }
            System.out.println(sb);
            return sb.toString();
        });
        m.put("read", (JasthonFunction.NativeFunction) (i, a) -> readFile(JasthonValue.stringify(arg0(a))));
        m.put("write", (JasthonFunction.NativeFunction) (i, a) -> {
            writeFile(JasthonValue.stringify(a.get(0)), JasthonValue.stringify(a.get(1)), false);
            return true;
        });
        m.put("append", (JasthonFunction.NativeFunction) (i, a) -> {
            writeFile(JasthonValue.stringify(a.get(0)), JasthonValue.stringify(a.get(1)), true);
            return true;
        });
        m.put("write_lines", (JasthonFunction.NativeFunction) (i, a) -> {
            String path = JasthonValue.stringify(a.get(0));
            if (a.size() >= 2 && a.get(1) instanceof List<?> list) {
                StringBuilder sb = new StringBuilder();
                for (Object item : list) sb.append(JasthonValue.stringify(item)).append("\n");
                writeFile(path, sb.toString(), false);
            }
            return true;
        });
        m.put("open", (JasthonFunction.NativeFunction) (i, a) -> {
            String path = JasthonValue.stringify(a.get(0));
            String mode = a.size() >= 2 ? JasthonValue.stringify(a.get(1)) : "w";
            try {
                BufferedWriter w = new BufferedWriter(new FileWriter(path, mode.contains("a")), 256 * 1024);
                Map<String, Object> handle = new LinkedHashMap<>();
                handle.put("write", (JasthonFunction.NativeFunction) (ii, aa) -> {
                    try { w.write(JasthonValue.stringify(arg0(aa))); return true; }
                    catch (IOException e) { throw new JasthonException(e.getMessage()); }
                });
                handle.put("writeline", (JasthonFunction.NativeFunction) (ii, aa) -> {
                    try { w.write(JasthonValue.stringify(arg0(aa))); w.newLine(); return true; }
                    catch (IOException e) { throw new JasthonException(e.getMessage()); }
                });
                handle.put("flush", (JasthonFunction.NativeFunction) (ii, aa) -> {
                    try { w.flush(); return true; }
                    catch (IOException e) { throw new JasthonException(e.getMessage()); }
                });
                handle.put("close", (JasthonFunction.NativeFunction) (ii, aa) -> {
                    try { w.close(); return true; }
                    catch (IOException e) { throw new JasthonException(e.getMessage()); }
                });
                return handle;
            } catch (IOException e) {
                throw new JasthonException("Gagal membuka file '" + path + "': " + e.getMessage());
            }
        });
        return m;
    }

    private static Map<String, Object> createMathModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pi", Math.PI);
        m.put("tau", Math.PI * 2.0);
        m.put("e", Math.E);
        m.put("inf", Double.POSITIVE_INFINITY);

        m.put("sqrt", (JasthonFunction.NativeFunction) (i, a) -> Math.sqrt(JasthonValue.toDouble(arg0(a))));
        m.put("abs", (JasthonFunction.NativeFunction) (i, a) -> {
            Object v = arg0(a);
            return JasthonValue.isFloat(v) ? Math.abs(JasthonValue.toDouble(v)) : Math.abs(JasthonValue.toLong(v));
        });
        m.put("pow", (JasthonFunction.NativeFunction) (i, a) -> Math.pow(JasthonValue.toDouble(a.get(0)), JasthonValue.toDouble(a.get(1))));
        m.put("floor", (JasthonFunction.NativeFunction) (i, a) -> (long) Math.floor(JasthonValue.toDouble(arg0(a))));
        m.put("ceil", (JasthonFunction.NativeFunction) (i, a) -> (long) Math.ceil(JasthonValue.toDouble(arg0(a))));
        m.put("round", (JasthonFunction.NativeFunction) (i, a) -> Math.round(JasthonValue.toDouble(arg0(a))));
        m.put("trunc", (JasthonFunction.NativeFunction) (i, a) -> (long) JasthonValue.toDouble(arg0(a)));
        m.put("min", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.compare(a.get(0), a.get(1)) <= 0 ? a.get(0) : a.get(1));
        m.put("max", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.compare(a.get(0), a.get(1)) >= 0 ? a.get(0) : a.get(1));
        m.put("clamp", (JasthonFunction.NativeFunction) (i, a) -> {
            double x = JasthonValue.toDouble(a.get(0));
            double lo = JasthonValue.toDouble(a.get(1));
            double hi = JasthonValue.toDouble(a.get(2));
            double res = Math.max(lo, Math.min(hi, x));
            return (!JasthonValue.isFloat(a.get(0)) && !JasthonValue.isFloat(a.get(1)) && !JasthonValue.isFloat(a.get(2)))
                ? (Object) (long) res : (Object) res;
        });
        m.put("sin", (JasthonFunction.NativeFunction) (i, a) -> Math.sin(JasthonValue.toDouble(arg0(a))));
        m.put("cos", (JasthonFunction.NativeFunction) (i, a) -> Math.cos(JasthonValue.toDouble(arg0(a))));
        m.put("tan", (JasthonFunction.NativeFunction) (i, a) -> Math.tan(JasthonValue.toDouble(arg0(a))));
        m.put("asin", (JasthonFunction.NativeFunction) (i, a) -> Math.asin(JasthonValue.toDouble(arg0(a))));
        m.put("acos", (JasthonFunction.NativeFunction) (i, a) -> Math.acos(JasthonValue.toDouble(arg0(a))));
        m.put("atan", (JasthonFunction.NativeFunction) (i, a) -> Math.atan(JasthonValue.toDouble(arg0(a))));
        m.put("atan2", (JasthonFunction.NativeFunction) (i, a) -> Math.atan2(JasthonValue.toDouble(a.get(0)), JasthonValue.toDouble(a.get(1))));
        m.put("sinh", (JasthonFunction.NativeFunction) (i, a) -> Math.sinh(JasthonValue.toDouble(arg0(a))));
        m.put("cosh", (JasthonFunction.NativeFunction) (i, a) -> Math.cosh(JasthonValue.toDouble(arg0(a))));
        m.put("tanh", (JasthonFunction.NativeFunction) (i, a) -> Math.tanh(JasthonValue.toDouble(arg0(a))));
        m.put("exp", (JasthonFunction.NativeFunction) (i, a) -> Math.exp(JasthonValue.toDouble(arg0(a))));
        m.put("log", (JasthonFunction.NativeFunction) (i, a) -> Math.log(JasthonValue.toDouble(arg0(a))));
        m.put("log10", (JasthonFunction.NativeFunction) (i, a) -> Math.log10(JasthonValue.toDouble(arg0(a))));
        m.put("log2", (JasthonFunction.NativeFunction) (i, a) -> Math.log(JasthonValue.toDouble(arg0(a))) / Math.log(2));
        m.put("degrees", (JasthonFunction.NativeFunction) (i, a) -> Math.toDegrees(JasthonValue.toDouble(arg0(a))));
        m.put("radians", (JasthonFunction.NativeFunction) (i, a) -> Math.toRadians(JasthonValue.toDouble(arg0(a))));
        m.put("hypot", (JasthonFunction.NativeFunction) (i, a) -> Math.hypot(JasthonValue.toDouble(a.get(0)), JasthonValue.toDouble(a.get(1))));
        m.put("random", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.size() >= 2) {
                long lo = JasthonValue.toLong(a.get(0));
                long hi = JasthonValue.toLong(a.get(1));
                if (hi < lo) { long tmp = lo; lo = hi; hi = tmp; }
                return lo + Math.floorMod(rng.nextLong(), (hi - lo + 1));
            }
            return rng.nextDouble();
        });
        JasthonFunction.NativeFunction seedFn = (i, a) -> {
            if (a.isEmpty()) rng = new Random();
            else rng = new Random(JasthonValue.toLong(a.get(0)));
            return null;
        };
        m.put("random_seed", seedFn);
        m.put("seed", seedFn);
        return m;
    }

    private static Map<String, Object> createTimeModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("now", (JasthonFunction.NativeFunction) (i, a) -> System.currentTimeMillis());
        m.put("time", (JasthonFunction.NativeFunction) (i, a) -> System.currentTimeMillis() / 1000.0);
        m.put("time_ns", (JasthonFunction.NativeFunction) (i, a) -> System.nanoTime());
        m.put("sleep", (JasthonFunction.NativeFunction) (i, a) -> {
            try { Thread.sleep(Math.max(0L, JasthonValue.toLong(arg0(a)))); }
            catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            return null;
        });
        m.put("sleep_s", (JasthonFunction.NativeFunction) (i, a) -> {
            try { Thread.sleep((long) Math.max(0.0, JasthonValue.toDouble(arg0(a)) * 1000.0)); }
            catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            return null;
        });
        m.put("format", (JasthonFunction.NativeFunction) (i, a) -> {
            String fmt = a.isEmpty() ? "%Y-%m-%d %H:%M:%S" : JasthonValue.stringify(a.get(0));
            String javaFmt = fmt.replace("%Y", "yyyy").replace("%m", "MM").replace("%d", "dd")
                .replace("%H", "HH").replace("%M", "mm").replace("%S", "ss");
            return LocalDateTime.now().format(DateTimeFormatter.ofPattern(javaFmt));
        });
        return m;
    }

    private static Map<String, Object> createStrModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lower", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.stringify(arg0(a)).toLowerCase());
        m.put("upper", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.stringify(arg0(a)).toUpperCase());
        m.put("trim", (JasthonFunction.NativeFunction) (i, a) -> JasthonValue.stringify(arg0(a)).trim());
        m.put("split", (JasthonFunction.NativeFunction) (i, a) -> {
            String s = JasthonValue.stringify(a.get(0));
            String sep = a.size() >= 2 ? JasthonValue.stringify(a.get(1)) : " ";
            return new ArrayList<>(Arrays.asList(s.split(java.util.regex.Pattern.quote(sep), -1)));
        });
        m.put("join", (JasthonFunction.NativeFunction) (i, a) -> {
            String sep = JasthonValue.stringify(a.get(0));
            if (a.size() >= 2 && a.get(1) instanceof List<?> list) {
                List<String> parts = new ArrayList<>();
                for (Object item : list) parts.add(JasthonValue.stringify(item));
                return String.join(sep, parts);
            }
            return "";
        });
        m.put("replace", (JasthonFunction.NativeFunction) (i, a) ->
            JasthonValue.stringify(a.get(0)).replace(JasthonValue.stringify(a.get(1)), JasthonValue.stringify(a.get(2))));
        m.put("startswith", (JasthonFunction.NativeFunction) (i, a) ->
            JasthonValue.stringify(a.get(0)).startsWith(JasthonValue.stringify(a.get(1))));
        m.put("endswith", (JasthonFunction.NativeFunction) (i, a) ->
            JasthonValue.stringify(a.get(0)).endsWith(JasthonValue.stringify(a.get(1))));
        m.put("contains", (JasthonFunction.NativeFunction) (i, a) ->
            JasthonValue.stringify(a.get(0)).contains(JasthonValue.stringify(a.get(1))));
        m.put("find", (JasthonFunction.NativeFunction) (i, a) ->
            (long) JasthonValue.stringify(a.get(0)).indexOf(JasthonValue.stringify(a.get(1))));
        m.put("case_sensitive", (JasthonFunction.NativeFunction) (i, a) ->
            JasthonValue.stringify(a.get(0)).equals(JasthonValue.stringify(a.get(1))));
        m.put("incase_sensitive", (JasthonFunction.NativeFunction) (i, a) ->
            JasthonValue.stringify(a.get(0)).equalsIgnoreCase(JasthonValue.stringify(a.get(1))));
        return m;
    }

    private static Map<String, Object> createPathModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("exists", (JasthonFunction.NativeFunction) (i, a) -> Files.exists(Path.of(JasthonValue.stringify(arg0(a)))));
        m.put("isfile", (JasthonFunction.NativeFunction) (i, a) -> Files.isRegularFile(Path.of(JasthonValue.stringify(arg0(a)))));
        m.put("isdir", (JasthonFunction.NativeFunction) (i, a) -> Files.isDirectory(Path.of(JasthonValue.stringify(arg0(a)))));
        m.put("getsize", (JasthonFunction.NativeFunction) (i, a) -> {
            try { return Files.size(Path.of(JasthonValue.stringify(arg0(a)))); }
            catch (IOException e) { return -1L; }
        });
        m.put("join", (JasthonFunction.NativeFunction) (i, a) -> {
            if (a.isEmpty()) return "";
            Path p = Path.of(JasthonValue.stringify(a.get(0)));
            for (int idx = 1; idx < a.size(); idx++) {
                p = p.resolve(JasthonValue.stringify(a.get(idx)));
            }
            return p.toString();
        });
        m.put("basename", (JasthonFunction.NativeFunction) (i, a) -> {
            Path p = Path.of(JasthonValue.stringify(arg0(a))).getFileName();
            return p != null ? p.toString() : "";
        });
        m.put("dirname", (JasthonFunction.NativeFunction) (i, a) -> {
            Path p = Path.of(JasthonValue.stringify(arg0(a))).getParent();
            return p != null ? p.toString() : "";
        });
        m.put("abspath", (JasthonFunction.NativeFunction) (i, a) ->
            Path.of(JasthonValue.stringify(arg0(a))).toAbsolutePath().normalize().toString());
        m.put("isabs", (JasthonFunction.NativeFunction) (i, a) ->
            Path.of(JasthonValue.stringify(arg0(a))).isAbsolute());
        m.put("splitext", (JasthonFunction.NativeFunction) (i, a) -> {
            String s = JasthonValue.stringify(arg0(a));
            int dot = s.lastIndexOf('.');
            int sep = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
            if (dot > sep) return new ArrayList<>(List.of(s.substring(0, dot), s.substring(dot)));
            return new ArrayList<>(List.of(s, ""));
        });
        return m;
    }

    private static Map<String, Object> createOsModule() {
        boolean isWin = System.getProperty("os.name").toLowerCase().contains("win");
        Map<String, Object> pathMod = createPathModule();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", isWin ? "nt" : "posix");
        m.put("sep", File.separator);
        m.put("linesep", System.lineSeparator());
        m.put("devnull", isWin ? "NUL" : "/dev/null");
        m.put("path", pathMod);
        m.put("getcwd", (JasthonFunction.NativeFunction) (i, a) -> System.getProperty("user.dir"));
        m.put("listdir", (JasthonFunction.NativeFunction) (i, a) -> {
            String dir = a.isEmpty() ? "." : JasthonValue.stringify(a.get(0));
            File[] files = new File(dir).listFiles();
            List<Object> res = new ArrayList<>();
            if (files != null) for (File f : files) res.add(f.getName());
            return res;
        });
        m.put("mkdir", (JasthonFunction.NativeFunction) (i, a) -> new File(JasthonValue.stringify(arg0(a))).mkdir());
        m.put("makedirs", (JasthonFunction.NativeFunction) (i, a) -> new File(JasthonValue.stringify(arg0(a))).mkdirs());
        m.put("remove", (JasthonFunction.NativeFunction) (i, a) -> new File(JasthonValue.stringify(arg0(a))).delete());
        m.put("unlink", m.get("remove"));
        m.put("rmdir", m.get("remove"));
        m.put("rename", (JasthonFunction.NativeFunction) (i, a) ->
            new File(JasthonValue.stringify(a.get(0))).renameTo(new File(JasthonValue.stringify(a.get(1)))));
        m.put("getenv", (JasthonFunction.NativeFunction) (i, a) -> {
            String val = System.getenv(JasthonValue.stringify(a.get(0)));
            return val != null ? val : (a.size() >= 2 ? a.get(1) : null);
        });
        m.put("getpid", (JasthonFunction.NativeFunction) (i, a) -> ProcessHandle.current().pid());
        m.put("cpu_count", (JasthonFunction.NativeFunction) (i, a) -> (long) Runtime.getRuntime().availableProcessors());
        m.put("exit", (JasthonFunction.NativeFunction) (i, a) -> {
            System.exit((int) JasthonValue.toLong(arg0(a)));
            return null;
        });
        m.put("system", (JasthonFunction.NativeFunction) (i, a) -> {
            try {
                String cmd = JasthonValue.stringify(arg0(a));
                ProcessBuilder pb = isWin ? new ProcessBuilder("cmd.exe", "/c", cmd) : new ProcessBuilder("sh", "-c", cmd);
                pb.inheritIO();
                return (long) pb.start().waitFor();
            } catch (Exception e) { return -1L; }
        });
        m.put("popen", (JasthonFunction.NativeFunction) (i, a) -> {
            try {
                String cmd = JasthonValue.stringify(arg0(a));
                ProcessBuilder pb = isWin ? new ProcessBuilder("cmd.exe", "/c", cmd) : new ProcessBuilder("sh", "-c", cmd);
                Process p = pb.start();
                String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                p.waitFor();
                return out;
            } catch (Exception e) { return ""; }
        });
        return m;
    }

    private static Map<String, Object> createSysModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        String osName = System.getProperty("os.name").toLowerCase();
        String plat = osName.contains("win") ? "win32" : osName.contains("mac") ? "darwin" : "linux";
        m.put("platform", plat);
        m.put("version", "Jasthon 1.0.0 (JVM " + System.getProperty("java.version") + ")");
        m.put("argv", new ArrayList<>(cliArgs));
        m.put("getpid", (JasthonFunction.NativeFunction) (i, a) -> ProcessHandle.current().pid());
        m.put("exit", (JasthonFunction.NativeFunction) (i, a) -> {
            System.exit((int) JasthonValue.toLong(arg0(a)));
            return null;
        });
        m.put("stdout_write", (JasthonFunction.NativeFunction) (i, a) -> {
            System.out.print(JasthonValue.stringify(arg0(a)));
            System.out.flush();
            return null;
        });
        m.put("stderr_write", (JasthonFunction.NativeFunction) (i, a) -> {
            System.err.print(JasthonValue.stringify(arg0(a)));
            System.err.flush();
            return null;
        });
        return m;
    }

    private static Map<String, Object> createNetModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("get", (JasthonFunction.NativeFunction) (i, a) -> httpGet(JasthonValue.stringify(arg0(a))));
        m.put("send", (JasthonFunction.NativeFunction) (i, a) -> httpPost(JasthonValue.stringify(a.get(0)), JasthonValue.stringify(a.get(1))));
        return m;
    }

    private static Map<String, Object> createGuiModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("app", (JasthonFunction.NativeFunction) (i, a) -> null);
        m.put("window", (JasthonFunction.NativeFunction) (i, a) -> null);
        m.put("run", (JasthonFunction.NativeFunction) (i, a) -> null);
        return m;
    }

    private static Map<String, Object> createJsonModule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dumps", (JasthonFunction.NativeFunction) (i, a) -> toJson(arg0(a)));
        m.put("stringify", m.get("dumps"));
        m.put("loads", (JasthonFunction.NativeFunction) (i, a) -> new JsonParser(JasthonValue.stringify(arg0(a))).parse());
        m.put("parse", m.get("loads"));
        return m;
    }

    private static String toJson(Object val) {
        if (val == null) return "null";
        if (val instanceof Boolean b) return b ? "true" : "false";
        if (val instanceof Long l) return Long.toString(l);
        if (val instanceof Double d) return Double.toString(d);
        if (val instanceof String s) return quoteJson(s);
        if (val instanceof List<?> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(toJson(list.get(i)));
            }
            sb.append("]");
            return sb.toString();
        }
        if (val instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            int i = 0;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (i++ > 0) sb.append(",");
                sb.append(quoteJson(JasthonValue.stringify(e.getKey()))).append(":").append(toJson(e.getValue()));
            }
            sb.append("}");
            return sb.toString();
        }
        return quoteJson(JasthonValue.stringify(val));
    }

    private static String quoteJson(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    private static final class JsonParser {
        private final String s;
        private int p = 0;

        JsonParser(String s) { this.s = s != null ? s : ""; }

        Object parse() {
            skipWs();
            return parseValue();
        }

        private void skipWs() {
            while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++;
        }

        private Object parseValue() {
            skipWs();
            if (p >= s.length()) return null;
            char c = s.charAt(p);
            if (c == '"') return parseString();
            if (c == '[') return parseArray();
            if (c == '{') return parseObject();
            if (c == 't' && s.startsWith("true", p)) { p += 4; return true; }
            if (c == 'f' && s.startsWith("false", p)) { p += 5; return false; }
            if (c == 'n' && s.startsWith("null", p)) { p += 4; return null; }
            return parseNumber();
        }

        private String parseString() {
            p++; // skip '"'
            StringBuilder sb = new StringBuilder();
            while (p < s.length()) {
                char c = s.charAt(p++);
                if (c == '"') break;
                if (c == '\\' && p < s.length()) {
                    char e = s.charAt(p++);
                    switch (e) {
                        case 'n' -> sb.append('\n');
                        case 't' -> sb.append('\t');
                        case 'r' -> sb.append('\r');
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'u' -> {
                            if (p + 4 <= s.length()) {
                                sb.append((char) Integer.parseInt(s.substring(p, p + 4), 16));
                                p += 4;
                            }
                        }
                        default -> sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        private List<Object> parseArray() {
            p++; // skip '['
            List<Object> list = new ArrayList<>();
            skipWs();
            if (p < s.length() && s.charAt(p) == ']') { p++; return list; }
            while (p < s.length()) {
                list.add(parseValue());
                skipWs();
                if (p < s.length() && s.charAt(p) == ',') { p++; continue; }
                if (p < s.length() && s.charAt(p) == ']') { p++; break; }
                break;
            }
            return list;
        }

        private Map<String, Object> parseObject() {
            p++; // skip '{'
            Map<String, Object> map = new LinkedHashMap<>();
            skipWs();
            if (p < s.length() && s.charAt(p) == '}') { p++; return map; }
            while (p < s.length()) {
                skipWs();
                String key = parseString();
                skipWs();
                if (p < s.length() && s.charAt(p) == ':') p++;
                Object val = parseValue();
                map.put(key, val);
                skipWs();
                if (p < s.length() && s.charAt(p) == ',') { p++; continue; }
                if (p < s.length() && s.charAt(p) == '}') { p++; break; }
                break;
            }
            return map;
        }

        private Object parseNumber() {
            int start = p;
            boolean isFloat = false;
            if (p < s.length() && s.charAt(p) == '-') p++;
            while (p < s.length() && Character.isDigit(s.charAt(p))) p++;
            if (p < s.length() && s.charAt(p) == '.') {
                isFloat = true;
                p++;
                while (p < s.length() && Character.isDigit(s.charAt(p))) p++;
            }
            if (p < s.length() && (s.charAt(p) == 'e' || s.charAt(p) == 'E')) {
                isFloat = true;
                p++;
                if (p < s.length() && (s.charAt(p) == '+' || s.charAt(p) == '-')) p++;
                while (p < s.length() && Character.isDigit(s.charAt(p))) p++;
            }
            String num = s.substring(start, p);
            return isFloat ? (Object) Double.parseDouble(num) : (Object) Long.parseLong(num);
        }
    }
}
