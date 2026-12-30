package dev.jasthon;

import java.util.Collection;
import java.util.List;

public final class Diagnostic {
    private static final List<String> STATEMENT_KEYWORDS = List.of(
        "print", "silent_print", "if", "else", "elif", "elseif", "loop", "while",
        "for", "repeat", "until", "match", "case", "var", "let", "fn", "def",
        "func", "function", "return", "break", "continue", "use", "import",
        "include", "require", "write", "set", "app", "window", "run", "end",
        "jimport", "jnew", "try", "catch", "finally", "throw", "class"
    );

    private Diagnostic() {}

    public static List<String> getStatementKeywords() {
        return STATEMENT_KEYWORDS;
    }

    public static String format(String errorType, String message, int line, int col, int span,
                                String recommendation, String hint) {
        StringBuilder sb = new StringBuilder();
        sb.append(errorType).append(" (line ").append(line).append(", col ").append(col).append("): ")
          .append(message);
        if (recommendation != null && !recommendation.isEmpty()) {
            sb.append("\n  [Rekomendasi] ").append(recommendation);
        }
        if (hint != null && !hint.isEmpty()) {
            sb.append("\n  [Hint] ").append(hint);
        }
        return sb.toString();
    }

    public static String formatWithSource(String filename, String source, String errorType,
                                          String message, int line, int col, int span,
                                          String recommendation, String hint) {
        StringBuilder sb = new StringBuilder();
        sb.append("File \"").append(filename != null ? filename : "<stdin>")
          .append("\", line ").append(line).append(", col ").append(col).append("\n");
        if (source != null && line >= 1) {
            String[] lines = source.split("\n", -1);
            if (line - 1 < lines.length) {
                String srcLine = lines[line - 1].replace("\r", "");
                String lnStr = String.format("%4d", line);
                sb.append(lnStr).append(" | ").append(srcLine).append("\n");
                sb.append("     | ");
                for (int i = 1; i < col; i++) sb.append(' ');
                for (int i = 0; i < Math.max(1, span); i++) sb.append('^');
                sb.append("\n");
            }
        }
        sb.append(errorType).append(": ").append(message);
        if (recommendation != null && !recommendation.isEmpty()) {
            sb.append("\n  [Rekomendasi] ").append(recommendation);
        }
        if (hint != null && !hint.isEmpty()) {
            sb.append("\n  [Hint] ").append(hint);
        }
        return sb.toString();
    }

    public static int damerauLevenshtein(String a, String b) {
        int m = a.length();
        int n = b.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                int cost = (a.charAt(i - 1) == b.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    dp[i][j] = Math.min(dp[i][j], dp[i - 2][j - 2] + 1);
                }
            }
        }
        return dp[m][n];
    }

    public static String suggestSimilar(String target, Collection<String> candidates, int maxDist) {
        String best = null;
        int bestDist = maxDist + 1;
        String lowerTarget = target.toLowerCase();
        for (String cand : candidates) {
            if (cand.equals(target)) continue;
            int d = damerauLevenshtein(lowerTarget, cand.toLowerCase());
            if (d < bestDist) {
                bestDist = d;
                best = cand;
            }
        }
        return best;
    }
}
