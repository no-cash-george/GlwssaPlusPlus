import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;

public class ProgramRunner {

    public static File compileAndRun(File file, Language language) {
        try {
            // 1. Transpilation (ΓΛΩΣΣΑ -> Java)
            GlwssaPlusPlusCompiler.compile(file.getAbsolutePath(), UI.getLanguage());
        } catch (TranspilationException e) {
            System.err.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_SYNTAX_ERROR, language) + " : " + e.getMessage()); // todo show where we have syntax errors
            return null;
        } catch (Exception e) {
            System.err.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_INTERNAL_COMPILE_ERROR, language));
            DeveloperTools.showErrorWindow(e.getMessage());
            return null;
        }

        String programName = Utils.extractProgramName(file);
        if (programName == null) {
            System.err.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_MISSING_PROGRAM_DECL, language));
            return null;
        }

        File parentDir = file.getAbsoluteFile().getParentFile();
        File buildDir = new File(parentDir, programName + "JavaBytecode");
        File javaFile = new File(buildDir, programName + ".java");

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();

        if (compiler == null) {
            System.err.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_NO_JAVA_COMPILER, language));
            System.err.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_JDK_REQUIRED, language));
            return null;
        }

        // Execute compilation programmatically, routing outputs to our JavaFX console
        int javacStatus = compiler.run(null, System.out, System.err, javaFile.getAbsolutePath());

        if (javacStatus != 0) {
            System.err.println(UILocaleClass.format(UILocaleClass.Text.RUNNER_JAVAC_FAILED, language, javacStatus));
            return null;
        }

        // Verify the bytecode was successfully generated
        File classFile = new File(buildDir, programName + ".class");
        if (!classFile.exists()) {
            System.err.println(UILocaleClass.format(
                    UILocaleClass.Text.RUNNER_CLASS_NOT_FOUND_PATH,
                    language,
                    classFile.getAbsolutePath()
            ));
            return null;
        }

        // 3. Execution (Running the Bytecode via Reflection)
        runInCurrentJVM(buildDir, programName, language);

        return javaFile;
    }

    public static void compileAndRunStepByStep(File file, Language language) {
        System.out.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_STEP_BY_STEP_UNIMPLEMENTED, language));
    }

    /**
     * Loads the compiled .class file dynamically and invokes its main method
     * directly within the current JVM to preserve I/O stream routing.
     */
    private static void runInCurrentJVM(File buildDir, String className, Language language) {
        try {
            // Target the directory where the .class file resides
            URL[] urls = new URL[]{ buildDir.toURI().toURL() };

            // Instantiate a custom ClassLoader to pull the bytecode into memory
            try (URLClassLoader classLoader = new URLClassLoader(urls, ProgramRunner.class.getClassLoader())) {
                Class<?> compiledClass = classLoader.loadClass(className);

                // Locate public static void main(String[] args)
                Method mainMethod = compiledClass.getMethod("main", String[].class);

                // Invoke main method. The array is cast to Object to prevent varargs unpacking exceptions.
                mainMethod.invoke(null, (Object) new String[0]);
            }

        } catch (ClassNotFoundException e) {
            System.err.println(UILocaleClass.format(UILocaleClass.Text.RUNNER_CLASS_LOAD_FAILED, language, className));
        } catch (NoSuchMethodException e) {
            System.err.println(UILocaleClass.format(UILocaleClass.Text.RUNNER_MAIN_NOT_FOUND, language, className));
        } catch (InvocationTargetException e) {
            System.err.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_RUNTIME_ERROR, language));
            // Unwrap the InvocationTargetException to display the actual runtime error in ΓΛΩΣΣΑ
            if (e.getCause() != null) {
                e.getCause().printStackTrace(System.err);
            } else {
                e.printStackTrace(System.err);
            }
        } catch (Exception e) {
            System.err.println(UILocaleClass.get(UILocaleClass.Text.RUNNER_REFLECTION_ERROR, language));
            e.printStackTrace(System.err);
        }
    }
}