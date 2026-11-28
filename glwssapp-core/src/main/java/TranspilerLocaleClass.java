public final class TranspilerLocaleClass {

    private TranspilerLocaleClass() {}

    public enum Error {
        // Compiler & Parser Errors
        FILE_NOT_FOUND(
                "File not found.",
                "Το αρχείο δεν βρέθηκε."
        ),
        BAD_SYNTAX_ABORTED(
                "Bad syntax. Compilation aborted.",
                "Εντοπίστηκαν συντακτικά σφάλματα. Η μεταγλώττιση ακυρώθηκε."
        ),
        SYNTAX_ERROR(
                "Syntax Error [Line %d:%d] - %s",
                "Συντακτικό Σφάλμα [Γραμμή %d:%d] - %s"
        ),

        // Semantic & Transpiler Errors
        MISSING_PROGRAM_NAME(
                "Program cannot be unnamed.",
                "Το πρόγραμμα δεν γίνεται να μην έχει όνομα."
        ),
        IDENTIFIER_ALREADY_DECLARED(
                "Identifier '%s' has already been declared.",
                "Το αναγνωριστικό '%s' έχει ήδη δηλωθεί."
        ),
        UNDECLARED_VARIABLE(
                "Variable '%s' does not exist.",
                "Η μεταβλητή '%s' δεν υπάρχει."
        ),
        UNDECLARED_VARIABLE_IN_READ(
                "Semantic error: Variable '%s' used in ΔΙΑΒΑΣΕ was never declared in ΜΕΤΑΒΛΗΤΕΣ.",
                "Σημασιολογικό σφάλμα: Η μεταβλητή '%s' που χρησιμοποιείται στη ΔΙΑΒΑΣΕ δεν έχει δηλωθεί στις ΜΕΤΑΒΛΗΤΕΣ."
        ),
        INVALID_STRING_OPERATOR(
                "Operator '%s' is not allowed on ΧΑΡΑΚΤΗΡΕΣ (String) variables. Comparison is only allowed with '=' and '<>'.",
                "Δεν επιτρέπεται η χρήση του τελεστή '%s' σε μεταβλητές τύπου ΧΑΡΑΚΤΗΡΕΣ. Η σύγκριση επιτρέπεται μόνο με '=' και '<>'."
        ),
        FOR_STEP_CANNOT_BE_ZERO(
                "Loop step cannot be 0.",
                "Το βήμα δεν μπορεί να είναι 0."
        ),
        UNDECLARED_ARRAY(
                "Array '%s' does not exist.",
                "Δεν υπάρχει πίνακας με όνομα '%s'."
        ),
        UNDECLARED_FUNCTION(
                "Function '%s' does not exist.",
                "Δεν υπάρχει συνάρτηση με όνομα '%s'."
        ),
        UNDECLARED_PROCEDURE(
                "Procedure '%s' does not exist.",
                "Δεν υπάρχει διαδικασία με όνομα '%s'."
        ),
        DUPLICATE_SUBPROGRAM_FUNCTION(
                "A function named '%s' has already been declared.",
                "Έχει ήδη δηλωθεί συνάρτηση με όνομα '%s'."
        ),
        DUPLICATE_SUBPROGRAM_PROCEDURE(
                "A procedure named '%s' has already been declared.",
                "Έχει ήδη δηλωθεί διαδικασία με όνομα '%s'."
        ),
        CANNOT_CALL_FUNCTION_WITH_KALESE(
                "Function '%s' cannot be called with the ΚΑΛΕΣΕ statement.",
                "Η συνάρτηση '%s' δεν μπορεί να κληθεί με την εντολή ΚΑΛΕΣΕ."
        );

        private final String en;
        private final String gr;

        Error(String en, String gr) {
            this.en = en;
            this.gr = gr;
        }

        public String format(Language lang, Object... args) {
            Language effective = (lang != null) ? lang : Language.EN;
            String template = (effective == Language.GR) ? gr : en;
            return String.format(template, args);
        }
    }
}