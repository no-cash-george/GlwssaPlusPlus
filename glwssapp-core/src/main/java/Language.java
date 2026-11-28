import java.util.Locale;
import java.util.Optional;

public enum Language {
    GR("el", "Ελληνικά", Locale.of("el", "GR")),
    EN("en", "English", Locale.ENGLISH);

    private final String code;
    private final String nativeName;
    private final Locale javaLocale;

    Language(String code, String nativeName, Locale javaLocale) {
        this.code = code;
        this.nativeName = nativeName;
        this.javaLocale = javaLocale;
    }

    public String code() {
        return code;
    }

    public String nativeName() {
        return nativeName;
    }

    public Locale toJavaLocale() {
        return javaLocale;
    }

    /**
     * Parses a language code (e.g., "el", "gr", "en") case-insensitively.
     */
    public static Optional<Language> fromCode(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "el", "gr", "el-gr", "el_gr" -> Optional.of(GR);
            case "en", "en-us", "en-gb", "en_us", "en_gb" -> Optional.of(EN);
            default -> Optional.empty();
        };
    }

    @Override
    public String toString() {
        return nativeName;
    }
}