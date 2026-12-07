import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.misc.Interval;

import java.util.List;
import java.util.Set;

/**
 * Builds a structured Control Flow Graph (FlowBlock) directly from a ΓΛΩΣΣΑ AST.
 *
 * Architectural Constraints:
 * 1. Only standalone ΠΡΟΓΡΑΜΜΑ blocks are supported (subprograms, ΚΑΛΕΣΕ, and user functions throw an error).
 * 2. ΕΠΙΛΕΞΕ statements are unsupported and throw an error.
 * 3. ΓΙΑ loops are decomposed into pre-test ΟΣΟ (while) structures:
 *    [i <- start] -> while (condition) { body; [i <- i + step] }.
 */
public class FlowchartBuilderVisitor extends GlwssaBaseVisitor<FlowBlock> {

    private static final Set<String> BUILTIN_FUNCTIONS = Set.of(
            "Α_Μ", "Α_Τ", "Τ_Ρ", "Ε", "ΗΜ", "ΣΥΝ", "ΕΦ", "ΛΟΓ"
    );

    private String programTitle = "Διάγραμμα Ροής";

    public String getProgramTitle() {
        return programTitle;
    }

    @Override
    public FlowBlock visitFile(GlwssaParser.FileContext ctx) {
        if (ctx.subprogram() != null && !ctx.subprogram().isEmpty()) {
            throw new TranspilationException(
                    "Τα διαγράμματα ροής υποστηρίζονται μόνο για απλά προγράμματα χωρίς υποπρογράμματα (ΣΥΝΑΡΤΗΣΗ / ΔΙΑΔΙΚΑΣΙΑ)."
            );
        }
        return visit(ctx.program());
    }

    @Override
    public FlowBlock visitProgram(GlwssaParser.ProgramContext ctx) {
        this.programTitle = ctx.ID().getText();

        FlowBlock.SequenceBlock root = new FlowBlock.SequenceBlock();
        root.add(new FlowBlock.NodeBlock(FlowBlock.NodeBlock.Kind.START_END, "ΑΡΧΗ"));

        for (GlwssaParser.StatementContext stmtCtx : ctx.statement()) {
            FlowBlock block = visit(stmtCtx);
            if (block != null) {
                root.add(block);
            }
        }

        root.add(new FlowBlock.NodeBlock(FlowBlock.NodeBlock.Kind.START_END, "ΤΕΛΟΣ"));
        return root;
    }

    @Override
    public FlowBlock visitAssignment(GlwssaParser.AssignmentContext ctx) {
        validateExpressions(ctx.expr());
        if (ctx.array_access() != null) {
            for (GlwssaParser.ExprContext idxExpr : ctx.array_access().expr()) {
                validateExpressions(idxExpr);
            }
        }
        return new FlowBlock.NodeBlock(FlowBlock.NodeBlock.Kind.PROCESS, getOriginalText(ctx));
    }

    @Override
    public FlowBlock visitRead_stmnt(GlwssaParser.Read_stmntContext ctx) {
        return new FlowBlock.NodeBlock(FlowBlock.NodeBlock.Kind.IO, getOriginalText(ctx));
    }

    @Override
    public FlowBlock visitPrint_stmnt(GlwssaParser.Print_stmntContext ctx) {
        for (GlwssaParser.Print_itemContext item : ctx.print_item()) {
            if (item.expr() != null) {
                validateExpressions(item.expr());
            }
        }
        return new FlowBlock.NodeBlock(FlowBlock.NodeBlock.Kind.IO, getOriginalText(ctx));
    }

    @Override
    public FlowBlock visitIf_stmnt(GlwssaParser.If_stmntContext ctx) {
        validateExpressions(ctx.expr());
        String mainCond = getOriginalText(ctx.expr());

        FlowBlock.SequenceBlock mainTrueBody = buildStatementSequence(ctx.statement());

        // Start from the final ΑΛΛΙΩΣ block (or empty sequence if omitted)
        FlowBlock currentFalseBranch = (ctx.else_block() != null)
                ? buildStatementSequence(ctx.else_block().statement())
                : new FlowBlock.SequenceBlock();

        // Fold ΑΛΛΙΩΣ_ΑΝ blocks in reverse order into nested IfBlocks
        List<GlwssaParser.Else_if_blockContext> elifBlocks = ctx.else_if_block();
        if (elifBlocks != null) {
            for (int i = elifBlocks.size() - 1; i >= 0; i--) {
                GlwssaParser.Else_if_blockContext elifCtx = elifBlocks.get(i);
                validateExpressions(elifCtx.expr());
                String elifCond = getOriginalText(elifCtx.expr());
                FlowBlock.SequenceBlock elifBody = buildStatementSequence(elifCtx.statement());
                currentFalseBranch = new FlowBlock.IfBlock(elifCond, elifBody, currentFalseBranch);
            }
        }

        return new FlowBlock.IfBlock(mainCond, mainTrueBody, currentFalseBranch);
    }

    @Override
    public FlowBlock visitWhile_stmnt(GlwssaParser.While_stmntContext ctx) {
        validateExpressions(ctx.expr());
        String cond = getOriginalText(ctx.expr());
        FlowBlock.SequenceBlock body = buildStatementSequence(ctx.statement());
        return new FlowBlock.WhileBlock(cond, body);
    }

    @Override
    public FlowBlock visitDo_while_stmnt(GlwssaParser.Do_while_stmntContext ctx) {
        validateExpressions(ctx.expr());
        FlowBlock.SequenceBlock body = buildStatementSequence(ctx.statement());
        String cond = getOriginalText(ctx.expr());
        return new FlowBlock.DoWhileBlock(body, cond);
    }

    @Override
    public FlowBlock visitFor_loop_stmnt(GlwssaParser.For_loop_stmntContext ctx) {
        validateExpressions(ctx.expr(0));
        validateExpressions(ctx.expr(1));
        if (ctx.expr().size() == 3) {
            validateExpressions(ctx.expr(2));
        }

        String iter = ctx.ID().getText();
        String start = getOriginalText(ctx.expr(0));
        String end = getOriginalText(ctx.expr(1));
        String step = (ctx.expr().size() == 3) ? getOriginalText(ctx.expr(2)) : "1";

        // Determine loop termination comparison based on step sign
        String comparator = "<=";
        try {
            if (Double.parseDouble(step.trim()) < 0) {
                comparator = ">=";
            }
        } catch (NumberFormatException ignored) {
            // Dynamic step variable/expression defaults to <=
        }

        // Architectural decomposition: ΓΙΑ -> ΟΣΟ
        FlowBlock.SequenceBlock forAsWhile = new FlowBlock.SequenceBlock();
        forAsWhile.add(new FlowBlock.NodeBlock(FlowBlock.NodeBlock.Kind.PROCESS, iter + " <- " + start));

        FlowBlock.SequenceBlock whileBody = buildStatementSequence(ctx.statement());
        whileBody.add(new FlowBlock.NodeBlock(FlowBlock.NodeBlock.Kind.PROCESS, iter + " <- " + iter + " + " + step));

        forAsWhile.add(new FlowBlock.WhileBlock(iter + " " + comparator + " " + end, whileBody));
        return forAsWhile;
    }

    @Override
    public FlowBlock visitSelect_stmnt(GlwssaParser.Select_stmntContext ctx) {
        throw new TranspilationException(
                "Η εντολή ΕΠΙΛΕΞΕ δεν υποστηρίζεται στη δημιουργία διαγράμματος ροής."
        );
    }

    @Override
    public FlowBlock visitProcedure_call_statement(GlwssaParser.Procedure_call_statementContext ctx) {
        throw new TranspilationException(
                "Η εντολή ΚΑΛΕΣΕ ('" + ctx.ID().getText() + "') δεν υποστηρίζεται στη δημιουργία διαγράμματος ροής."
        );
    }

    private FlowBlock.SequenceBlock buildStatementSequence(List<GlwssaParser.StatementContext> statements) {
        FlowBlock.SequenceBlock seq = new FlowBlock.SequenceBlock();
        if (statements != null) {
            for (GlwssaParser.StatementContext stmt : statements) {
                FlowBlock block = visit(stmt);
                if (block != null) {
                    seq.add(block);
                }
            }
        }
        return seq;
    }

    private void validateExpressions(GlwssaParser.ExprContext exprCtx) {
        if (exprCtx == null) return;

        if (exprCtx instanceof GlwssaParser.FunctionCallExprContext fnCtx) {
            String fnName = fnCtx.ID().getText();
            if (!BUILTIN_FUNCTIONS.contains(fnName)) {
                throw new TranspilationException(
                        "Η κλήση συνάρτησης '" + fnName + "' δεν υποστηρίζεται στη δημιουργία διαγράμματος ροής."
                );
            }
            if (fnCtx.expr() != null) {
                for (GlwssaParser.ExprContext arg : fnCtx.expr()) {
                    validateExpressions(arg);
                }
            }
        } else {
            for (int i = 0; i < exprCtx.getChildCount(); i++) {
                if (exprCtx.getChild(i) instanceof GlwssaParser.ExprContext childExpr) {
                    validateExpressions(childExpr);
                }
            }
        }
    }

    private String getOriginalText(ParserRuleContext ctx) {
        if (ctx == null || ctx.getStart() == null || ctx.getStop() == null) {
            return "";
        }
        int start = ctx.getStart().getStartIndex();
        int stop = ctx.getStop().getStopIndex();
        String raw = ctx.getStart().getInputStream().getText(Interval.of(start, stop));
        return raw.replaceAll("\\s+", " ").trim();
    }
}