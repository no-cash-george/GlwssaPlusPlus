import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

public final class UILocaleClass {

    private static final ObjectProperty<Language> currentLanguage =
            new SimpleObjectProperty<>(Language.EN);

    private UILocaleClass() {}

    public static void setLanguage(Language lang) {
        currentLanguage.set(lang);
    }

    public static Language getLanguage() {
        return currentLanguage.get();
    }

    /**
     * Direct string lookup using the active UI language.
     */
    public static String get(Text text) {
        return text.get(currentLanguage.get());
    }

    /**
     * Direct string lookup for an explicitly provided Language.
     */
    public static String get(Text text, Language lang) {
        return text.get(lang);
    }

    /**
     * Parameterized string lookup for an explicitly provided Language.
     */
    public static String format(Text text, Language lang, Object... args) {
        return String.format(text.get(lang), args);
    }

    /**
     * Reactive binding for JavaFX controls so UI labels update automatically on language change.
     */
    public static StringBinding bind(Text text) {
        return Bindings.createStringBinding(
                () -> text.get(currentLanguage.get()),
                currentLanguage
        );
    }

    public enum Text {
        // UI & Console
        CONSOLE_INIT_ERROR("Failed to initialize console streams.", "Η κονσόλα δεν ξεκίνησε σωστά."),
        MENU_FILE("File", "Αρχείο"),
        MENU_RUN("Run", "Εκτέλεση"),
        MENU_SETTINGS("Settings", "Ρυθμίσεις"),
        MENU_DEV("Developer Options", "Ρυθμίσεις Προγραμματιστή"),
        ITEM_OPEN("Open", "Άνοιγμα"),
        ITEM_SAVE("Save", "Αποθήκευση"),
        ITEM_RUN("Save & Run", "Αποθήκευση & Εκτέλεση"),
        ITEM_RUN_STEP("Save & Run Step-by-Step", "Αποθήκευση & Εκτέλεση Βήμα-Βήμα"),
        ITEM_SHOW_JAVA("Show Generated Java Code", "Εμφάνιση Παραχθέντος Κώδικα Java"),
        ITEM_TOGGLE_LANG("Set Language To Greek", "Αλλαγή Γλώσσας σε Αγγλικά"),
        ITEM_DEV_ON("Set Developer Mode To On", "Ενεργοποίηση Λειτουργίας Προγραμματιστή"),
        ITEM_DEV_OFF("Set Developer Mode To Off", "Απενεργοποίηση Λειτουργίας Προγραμματιστή"),
        CONSOLE_PROCESS_ENDED(
                "[Program has terminated. Unable to accept input.]\n",
                "[Το πρόγραμμα έχει τερματίσει. Αδυναμία εισαγωγής δεδομένων.]\n"
        ),

        // ProgramRunner
        RUNNER_SYNTAX_ERROR("Syntax error", "Συντακτικό σφάλμα"),
        RUNNER_INTERNAL_COMPILE_ERROR("Internal compilation error", "Εσωτερικό σφάλμα μεταγλώττισης"),
        RUNNER_MISSING_PROGRAM_DECL(
                "ERROR: Could not find 'ΠΡΟΓΡΑΜΜΑ [name]' declaration in the file.",
                "ΣΦΑΛΜΑ: Δεν βρέθηκε η δήλωση 'ΠΡΟΓΡΑΜΜΑ [όνομα]' στο αρχείο."
        ),
        RUNNER_NO_JAVA_COMPILER(
                "ERROR: Built-in Java Compiler not found.",
                "ΣΦΑΛΜΑ: Δεν βρέθηκε ενσωματωμένος Java Compiler."
        ),
        RUNNER_JDK_REQUIRED(
                "Ensure the application is running on a full JDK (such as GraalVM) rather than a plain JRE.",
                "Βεβαιωθείτε ότι η εφαρμογή εκτελείται μέσω ενός πλήρους JDK (όπως το GraalVM) και όχι ενός απλού JRE."
        ),
        RUNNER_JAVAC_FAILED(
                "ERROR: Java compilation failed (Exit code: %d).",
                "ΣΦΑΛΜΑ: Αποτυχία μεταγλώττισης της Java (Κωδικός σφάλματος: %d)."
        ),
        RUNNER_CLASS_NOT_FOUND_PATH(
                "ERROR: The .class file was not found at %s",
                "ΣΦΑΛΜΑ: Το αρχείο .class δεν βρέθηκε στο %s"
        ),
        RUNNER_STEP_BY_STEP_UNIMPLEMENTED(
                "Run step by step (Not yet implemented)",
                "Εκτέλεση βήμα-βήμα (Δεν έχει υλοποιηθεί ακόμα)"
        ),
        RUNNER_CLASS_LOAD_FAILED(
                "ERROR: Class %s was not found on the filesystem.",
                "ΣΦΑΛΜΑ: Η κλάση %s δεν βρέθηκε στο σύστημα αρχείων."
        ),
        RUNNER_MAIN_NOT_FOUND(
                "ERROR: Could not find main() method in class %s.",
                "ΣΦΑΛΜΑ: Δεν βρέθηκε η μέθοδος main() στην κλάση %s."
        ),
        RUNNER_RUNTIME_ERROR(
                "RUNTIME ERROR: The program terminated unexpectedly.",
                "ΣΦΑΛΜΑ ΕΚΤΕΛΕΣΗΣ: Το πρόγραμμα τερμάτισε απροσδόκητα."
        ),
        RUNNER_REFLECTION_ERROR(
                "ERROR: Unexpected issue during Reflection execution.",
                "ΣΦΑΛΜΑ: Απροσδόκητο πρόβλημα κατά την εκτέλεση μέσω Reflection."
        ),
        ITEM_FLOWCHART("Generate Flowchart", "Διάγραμμα Ροής")
        ;


        private final String en;
        private final String gr;

        Text(String en, String gr) {
            this.en = en;
            this.gr = gr;
        }

        public String get(Language lang) {
            Language effective = (lang != null) ? lang : Language.EN;
            return switch (effective) {
                case EN -> en;
                case GR -> gr;
            };
        }
    }
}