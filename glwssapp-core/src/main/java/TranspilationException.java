public class TranspilationException extends RuntimeException {

    private final TranspilerLocaleClass.Error error;
    private final Object[] args;
    private Language language = Language.EN;

    public TranspilationException(TranspilerLocaleClass.Error error, Object... args) {
        this.error = error;
        this.args = args;
    }

    public TranspilationException(String message) {
        super(message);
        this.error = null;
        this.args = new Object[0];
    }

    public TranspilationException withLanguage(Language language) {
        if (language != null) {
            this.language = language;
        }
        return this;
    }

    public TranspilerLocaleClass.Error getError() {
        return error;
    }

    @Override
    public String getMessage() {
        if (error == null) {
            return super.getMessage();
        }
        return error.format(language, args);
    }
}