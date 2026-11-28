import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.*;
import java.io.File;

public class GlwssaPlusPlusCompiler {

    public static File compile(String filePath) throws java.io.IOException {
        return compile(filePath, Language.GR);
    }

    public static File compile(String filePath, Language language) throws java.io.IOException {
        Language activeLang = (language != null) ? language : Language.EN;

        try {
            File srcFile = new File(filePath);

            if (!srcFile.exists()) {
                throw new TranspilationException(TranspilerLocaleClass.Error.FILE_NOT_FOUND);
            }

            TranspileErrorListener errorListener = new TranspileErrorListener(activeLang);

            // 1. Read characters and output Tokens
            CharStream charStream = CharStreams.fromFileName(filePath);
            GlwssaLexer lexer = new GlwssaLexer(charStream);
            lexer.removeErrorListeners();
            lexer.addErrorListener(errorListener);
            CommonTokenStream tokens = new CommonTokenStream(lexer);

            // 2. Read Tokens and build the Abstract Syntax Tree (AST)
            GlwssaParser parser = new GlwssaParser(tokens);
            parser.removeErrorListeners();
            parser.addErrorListener(errorListener);
            ParseTree tree = parser.file(); // Start parsing at the 'program' rule

            // If the Lexer or Parser found bad syntax, stop BEFORE transpiling
            if (parser.getNumberOfSyntaxErrors() > 0) {
                throw new TranspilationException(TranspilerLocaleClass.Error.BAD_SYNTAX_ABORTED);
            }

            // 3. Walk the tree and generate Java code
            GlwssaPlusPlusTranspiler transpiler = new GlwssaPlusPlusTranspiler();
            String javaOutput = transpiler.visit(tree);

            // 4. Output the result
            GlwssaParser.FileContext fileTree = (GlwssaParser.FileContext) tree;
            String programName = Utils.toGreeklish(fileTree.program().ID().getText());

            // Extract the parent directory from the incoming source path
            String parentDir = new File(filePath).getParent();
            File buildDir = new File(parentDir, programName + "JavaBytecode");

            if (!buildDir.exists()) {
                buildDir.mkdirs();
            }
            String absoluteOutputPath = buildDir.getAbsolutePath() + File.separator + programName + ".java";

            return Utils.writeArrayListToFile(
                    new java.util.ArrayList<>(java.util.List.of(javaOutput.split("\n"))),
                    absoluteOutputPath
            );
        } catch (TranspilationException e) {
            throw e.withLanguage(activeLang);
        }
    }
}