package dev.jasthon;

public final class JasthonException extends RuntimeException {
    public final Object value;
    public final int line;
    public final int column;

    public JasthonException(String message) {
        this(message, message, 0, 0);
    }

    public JasthonException(String message, Object value, int line, int column) {
        super(message);
        this.value = value;
        this.line = line;
        this.column = column;
    }

    public static final class ReturnSignal extends RuntimeException {
        public final Object value;
        public ReturnSignal(Object value) {
            super(null, null, false, false);
            this.value = value;
        }
    }

    public static final class BreakSignal extends RuntimeException {
        public static final BreakSignal INSTANCE = new BreakSignal();
        private BreakSignal() {
            super(null, null, false, false);
        }
    }

    public static final class ContinueSignal extends RuntimeException {
        public static final ContinueSignal INSTANCE = new ContinueSignal();
        private ContinueSignal() {
            super(null, null, false, false);
        }
    }
}
