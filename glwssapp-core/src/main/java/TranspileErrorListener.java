import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

public class TranspileErrorListener extends BaseErrorListener {

    public static final TranspileErrorListener INSTANCE = new TranspileErrorListener(Language.GR);

    private final Language language;

    public TranspileErrorListener(Language language) {
        this.language = (language != null) ? language : Language.EN;
    }

    @Override
    public void syntaxError(
            Recognizer<?, ?> recognizer,
            Object offendingSymbol,
            int line,
            int charPositionInLine,
            String msg,
            RecognitionException e
    ) {
        String localizedDetail = translateAntlrMessage(msg);
        throw new TranspilationException(
                TranspilerLocaleClass.Error.SYNTAX_ERROR,
                line,
                charPositionInLine,
                localizedDetail
        ).withLanguage(language);
    }

    private String translateAntlrMessage(String msg) {
        if (language == Language.EN || msg == null) {
            return msg;
        }
        return msg
                .replace("mismatched input", "μη αναμενόμενη είσοδος")
                .replace("extraneous input", "περιττή είσοδος")
                .replace("no viable alternative at input", "μη έγκυρη σύνταξη στο")
                .replace("token recognition error at:", "μη αναγνωρίσιμο σύμβολο:")
                .replace("missing", "λείπει")
                .replace("expecting", "αναμενόταν");
    }
}