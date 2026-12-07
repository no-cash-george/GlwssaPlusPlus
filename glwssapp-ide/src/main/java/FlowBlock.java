import javafx.geometry.VPos;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;

public abstract class FlowBlock {

    protected static final double V_GAP = 32.0;
    protected static final double H_GAP = 42.0;
    protected static final double LOOP_MARGIN = 36.0;

    protected static final Font NODE_FONT = Font.font("System", FontWeight.BOLD, 13);
    protected static final Font EDGE_FONT = Font.font("System", FontWeight.BOLD, 11);

    protected static final Color BG_FILL = Color.web("#252526");
    protected static final Color START_END_STROKE = Color.web("#4ec9b0");
    protected static final Color PROCESS_STROKE = Color.web("#569cd6");
    protected static final Color IO_STROKE = Color.web("#ce9178");
    protected static final Color DECISION_STROKE = Color.web("#c586c0");
    protected static final Color LINE_COLOR = Color.web("#d4d4d4");
    protected static final Color TEXT_COLOR = Color.web("#f3f3f3");
    protected static final Color TRUE_COLOR = Color.web("#4ec9b0");
    protected static final Color FALSE_COLOR = Color.web("#f48771");

    protected double leftExtent;
    protected double rightExtent;
    protected double height;

    public abstract void measure();

    /**
     * Renders the block onto the canvas with its entry spine aligned at (centerX, topY).
     * Returns the Y coordinate where the exit spine terminates.
     */
    public abstract double render(Pane canvas, double centerX, double topY);

    public double getLeftExtent() { return leftExtent; }
    public double getRightExtent() { return rightExtent; }
    public double getHeight() { return height; }

    protected static double estimateTextWidth(String label) {
        Text helper = new Text(label);
        helper.setFont(NODE_FONT);
        return helper.getLayoutBounds().getWidth();
    }

    protected static void drawCenteredText(Pane canvas, String label, double cx, double cy, Color color, Font font) {
        Text text = new Text(label);
        text.setFont(font);
        text.setFill(color);
        text.setTextOrigin(VPos.CENTER);
        text.setTextAlignment(TextAlignment.CENTER);
        double w = text.getLayoutBounds().getWidth();
        text.setX(cx - w / 2.0);
        text.setY(cy);
        canvas.getChildren().add(text);
    }

    protected static void drawSegment(Pane canvas, double x1, double y1, double x2, double y2) {
        Line line = new Line(x1, y1, x2, y2);
        line.setStroke(LINE_COLOR);
        line.setStrokeWidth(1.6);
        canvas.getChildren().add(line);
    }

    protected static void drawArrow(Pane canvas, double x1, double y1, double x2, double y2) {
        drawSegment(canvas, x1, y1, x2, y2);

        double angle = Math.atan2(y2 - y1, x2 - x1);
        double arrowLen = 8.0;
        double arrowAngle = Math.toRadians(26);

        double ax1 = x2 - arrowLen * Math.cos(angle - arrowAngle);
        double ay1 = y2 - arrowLen * Math.sin(angle - arrowAngle);
        double ax2 = x2 - arrowLen * Math.cos(angle + arrowAngle);
        double ay2 = y2 - arrowLen * Math.sin(angle + arrowAngle);

        Polygon head = new Polygon(x2, y2, ax1, ay1, ax2, ay2);
        head.setFill(LINE_COLOR);
        canvas.getChildren().add(head);
    }

    protected static void drawJunction(Pane canvas, double cx, double cy) {
        Circle dot = new Circle(cx, cy, 3.5, LINE_COLOR);
        canvas.getChildren().add(dot);
    }

    // =========================================================================
    // 1. ATOMIC NODE BLOCK (START/END, PROCESS, I/O)
    // =========================================================================
    public static class NodeBlock extends FlowBlock {
        public enum Kind { START_END, PROCESS, IO }

        private final Kind kind;
        private final String label;
        private double boxWidth;
        private final double boxHeight = 44.0;

        public NodeBlock(Kind kind, String label) {
            this.kind = kind;
            this.label = label;
        }

        @Override
        public void measure() {
            double textW = estimateTextWidth(label);
            double padding = (kind == Kind.IO) ? 64.0 : 44.0;
            this.boxWidth = Math.max(140.0, textW + padding);
            this.leftExtent = boxWidth / 2.0;
            this.rightExtent = boxWidth / 2.0;
            this.height = boxHeight;
        }

        @Override
        public double render(Pane canvas, double centerX, double topY) {
            double leftX = centerX - boxWidth / 2.0;
            double cy = topY + boxHeight / 2.0;

            switch (kind) {
                case START_END -> {
                    Rectangle pill = new Rectangle(leftX, topY, boxWidth, boxHeight);
                    pill.setArcWidth(boxHeight);
                    pill.setArcHeight(boxHeight);
                    pill.setFill(BG_FILL);
                    pill.setStroke(START_END_STROKE);
                    pill.setStrokeWidth(2.0);
                    canvas.getChildren().add(pill);
                }
                case PROCESS -> {
                    Rectangle rect = new Rectangle(leftX, topY, boxWidth, boxHeight);
                    rect.setArcWidth(6);
                    rect.setArcHeight(6);
                    rect.setFill(BG_FILL);
                    rect.setStroke(PROCESS_STROKE);
                    rect.setStrokeWidth(1.8);
                    canvas.getChildren().add(rect);
                }
                case IO -> {
                    double skew = 16.0;
                    Polygon para = new Polygon(
                            leftX + skew, topY,
                            leftX + boxWidth, topY,
                            leftX + boxWidth - skew, topY + boxHeight,
                            leftX, topY + boxHeight
                    );
                    para.setFill(BG_FILL);
                    para.setStroke(IO_STROKE);
                    para.setStrokeWidth(1.8);
                    canvas.getChildren().add(para);
                }
            }

            drawCenteredText(canvas, label, centerX, cy, TEXT_COLOR, NODE_FONT);
            return topY + boxHeight;
        }
    }

    // =========================================================================
    // 2. LINEAR SEQUENCE BLOCK
    // =========================================================================
    public static class SequenceBlock extends FlowBlock {
        private final List<FlowBlock> blocks = new ArrayList<>();

        public void add(FlowBlock block) {
            if (block != null) {
                blocks.add(block);
            }
        }

        public boolean isEmpty() {
            return blocks.isEmpty();
        }

        @Override
        public void measure() {
            leftExtent = 0;
            rightExtent = 0;
            height = 0;

            for (int i = 0; i < blocks.size(); i++) {
                FlowBlock b = blocks.get(i);
                b.measure();
                leftExtent = Math.max(leftExtent, b.getLeftExtent());
                rightExtent = Math.max(rightExtent, b.getRightExtent());
                height += b.getHeight();
                if (i < blocks.size() - 1) {
                    height += V_GAP;
                }
            }
        }

        @Override
        public double render(Pane canvas, double centerX, double topY) {
            double y = topY;
            for (int i = 0; i < blocks.size(); i++) {
                FlowBlock b = blocks.get(i);
                double exitY = b.render(canvas, centerX, y);
                if (i < blocks.size() - 1) {
                    double nextTopY = exitY + V_GAP;
                    drawArrow(canvas, centerX, exitY, centerX, nextTopY);
                    y = nextTopY;
                } else {
                    y = exitY;
                }
            }
            return y;
        }
    }

    // =========================================================================
    // 3. CONDITIONAL BRANCH BLOCK (ΑΝ / ΑΛΛΙΩΣ_ΑΝ / ΑΛΛΙΩΣ)
    // =========================================================================
    public static class IfBlock extends FlowBlock {
        private final String condition;
        private final FlowBlock trueBranch;
        private final FlowBlock falseBranch; // Empty SequenceBlock when no ΑΛΛΙΩΣ exists

        private double diamondHalfW;
        private final double diamondHeight = 74.0;
        private double falseSpineOffset;

        public IfBlock(String condition, FlowBlock trueBranch, FlowBlock falseBranch) {
            this.condition = condition;
            this.trueBranch = trueBranch;
            this.falseBranch = falseBranch;
        }

        @Override
        public void measure() {
            trueBranch.measure();
            falseBranch.measure();

            double textW = estimateTextWidth(condition);
            double diamondW = Math.max(160.0, textW + 74.0);
            this.diamondHalfW = diamondW / 2.0;

            double trueLeft = Math.max(diamondHalfW, trueBranch.getLeftExtent());
            double trueRight = Math.max(diamondHalfW, trueBranch.getRightExtent());

            if (falseBranch instanceof SequenceBlock seq && seq.isEmpty()) {
                this.falseSpineOffset = trueRight + H_GAP;
                this.leftExtent = trueLeft;
                this.rightExtent = falseSpineOffset + 12.0;
            } else {
                this.falseSpineOffset = trueRight + H_GAP + falseBranch.getLeftExtent();
                this.leftExtent = trueLeft;
                this.rightExtent = falseSpineOffset + falseBranch.getRightExtent();
            }

            double branchBodyHeight = Math.max(trueBranch.getHeight(), falseBranch.getHeight());
            if (branchBodyHeight == 0) {
                branchBodyHeight = 24.0;
            }

            this.height = diamondHeight + V_GAP + branchBodyHeight + V_GAP;
        }

        @Override
        public double render(Pane canvas, double centerX, double topY) {
            double diamondCenterY = topY + diamondHeight / 2.0;
            double diamondBottomY = topY + diamondHeight;
            double diamondRightX = centerX + diamondHalfW;

            Polygon diamond = new Polygon(
                    centerX, topY,
                    diamondRightX, diamondCenterY,
                    centerX, diamondBottomY,
                    centerX - diamondHalfW, diamondCenterY
            );
            diamond.setFill(BG_FILL);
            diamond.setStroke(DECISION_STROKE);
            diamond.setStrokeWidth(1.8);
            canvas.getChildren().add(diamond);

            drawCenteredText(canvas, condition, centerX, diamondCenterY, TEXT_COLOR, NODE_FONT);

            // Edge Labels
            drawCenteredText(canvas, "ΑΛΗΘΗΣ", centerX - 30.0, diamondBottomY + 13.0, TRUE_COLOR, EDGE_FONT);
            drawCenteredText(canvas, "ΨΕΥΔΗΣ", diamondRightX + 28.0, diamondCenterY - 11.0, FALSE_COLOR, EDGE_FONT);

            double branchStartY = diamondBottomY + V_GAP;
            double mergeY = topY + height;

            // True Spine (straight down)
            if (trueBranch instanceof SequenceBlock seq && seq.isEmpty()) {
                drawArrow(canvas, centerX, diamondBottomY, centerX, mergeY - 3.5);
            } else {
                drawArrow(canvas, centerX, diamondBottomY, centerX, branchStartY);
                double trueExitY = trueBranch.render(canvas, centerX, branchStartY);
                drawArrow(canvas, centerX, trueExitY, centerX, mergeY - 3.5);
            }

            // False Spine (right)
            double falseX = centerX + falseSpineOffset;
            drawSegment(canvas, diamondRightX, diamondCenterY, falseX, diamondCenterY);

            if (falseBranch instanceof SequenceBlock seq && seq.isEmpty()) {
                drawSegment(canvas, falseX, diamondCenterY, falseX, mergeY);
            } else {
                drawArrow(canvas, falseX, diamondCenterY, falseX, branchStartY);
                double falseExitY = falseBranch.render(canvas, falseX, branchStartY);
                drawSegment(canvas, falseX, falseExitY, falseX, mergeY);
            }

            drawArrow(canvas, falseX, mergeY, centerX + 3.5, mergeY);
            drawJunction(canvas, centerX, mergeY);

            return mergeY;
        }
    }

    // =========================================================================
    // 4. PRE-TEST LOOP BLOCK (ΟΣΟ & DECOMPOSED ΓΙΑ)
    // =========================================================================
    public static class WhileBlock extends FlowBlock {
        private final String condition;
        private final FlowBlock body;

        private double diamondHalfW;
        private final double diamondHeight = 74.0;
        private final double entryDrop = 22.0;
        private final double loopBackDrop = 22.0;
        private double leftRailOffset;
        private double rightRailOffset;

        public WhileBlock(String condition, FlowBlock body) {
            this.condition = condition;
            this.body = body;
        }

        @Override
        public void measure() {
            body.measure();

            double textW = estimateTextWidth(condition);
            double diamondW = Math.max(160.0, textW + 74.0);
            this.diamondHalfW = diamondW / 2.0;

            double innerLeft = Math.max(diamondHalfW, body.getLeftExtent());
            double innerRight = Math.max(diamondHalfW, body.getRightExtent());

            this.leftRailOffset = innerLeft + LOOP_MARGIN;
            this.rightRailOffset = innerRight + LOOP_MARGIN;

            this.leftExtent = leftRailOffset + 8.0;
            this.rightExtent = rightRailOffset + 8.0;

            double bodyH = (body instanceof SequenceBlock seq && seq.isEmpty()) ? 24.0 : body.getHeight();
            this.height = entryDrop + diamondHeight + V_GAP + bodyH + loopBackDrop + 18.0;
        }

        @Override
        public double render(Pane canvas, double centerX, double topY) {
            // Entry junction above decision diamond for clean loop-back return
            drawJunction(canvas, centerX, topY);
            double diamondTopY = topY + entryDrop;
            drawArrow(canvas, centerX, topY + 3.5, centerX, diamondTopY);

            double diamondCenterY = diamondTopY + diamondHeight / 2.0;
            double diamondBottomY = diamondTopY + diamondHeight;
            double diamondRightX = centerX + diamondHalfW;

            Polygon diamond = new Polygon(
                    centerX, diamondTopY,
                    diamondRightX, diamondCenterY,
                    centerX, diamondBottomY,
                    centerX - diamondHalfW, diamondCenterY
            );
            diamond.setFill(BG_FILL);
            diamond.setStroke(DECISION_STROKE);
            diamond.setStrokeWidth(1.8);
            canvas.getChildren().add(diamond);

            drawCenteredText(canvas, condition, centerX, diamondCenterY, TEXT_COLOR, NODE_FONT);
            drawCenteredText(canvas, "ΑΛΗΘΗΣ", centerX - 30.0, diamondBottomY + 13.0, TRUE_COLOR, EDGE_FONT);
            drawCenteredText(canvas, "ΨΕΥΔΗΣ", diamondRightX + 28.0, diamondCenterY - 11.0, FALSE_COLOR, EDGE_FONT);

            // Body execution (True branch)
            double bodyStartY = diamondBottomY + V_GAP;
            double bodyExitY;
            if (body instanceof SequenceBlock seq && seq.isEmpty()) {
                bodyExitY = bodyStartY + 24.0;
                drawSegment(canvas, centerX, diamondBottomY, centerX, bodyExitY);
            } else {
                drawArrow(canvas, centerX, diamondBottomY, centerX, bodyStartY);
                bodyExitY = body.render(canvas, centerX, bodyStartY);
            }

            // Loop-back rail on the left
            double turnY = bodyExitY + loopBackDrop;
            double leftX = centerX - leftRailOffset;
            drawSegment(canvas, centerX, bodyExitY, centerX, turnY);
            drawSegment(canvas, centerX, turnY, leftX, turnY);
            drawSegment(canvas, leftX, turnY, leftX, topY);
            drawArrow(canvas, leftX, topY, centerX - 3.5, topY);

            // Exit rail on the right (False branch)
            double exitY = topY + height;
            double rightX = centerX + rightRailOffset;
            drawSegment(canvas, diamondRightX, diamondCenterY, rightX, diamondCenterY);
            drawSegment(canvas, rightX, diamondCenterY, rightX, exitY);
            drawSegment(canvas, rightX, exitY, centerX, exitY);

            return exitY;
        }
    }

    // =========================================================================
    // 5. POST-TEST LOOP BLOCK (ΑΡΧΗ_ΕΠΑΝΑΛΑΒΕ ... ΜΕΧΡΙΣ_ΟΤΟΥ)
    // =========================================================================
    public static class DoWhileBlock extends FlowBlock {
        private final FlowBlock body;
        private final String condition;

        private double diamondHalfW;
        private final double diamondHeight = 74.0;
        private final double entryDrop = 22.0;
        private double leftRailOffset;

        public DoWhileBlock(FlowBlock body, String condition) {
            this.body = body;
            this.condition = condition;
        }

        @Override
        public void measure() {
            body.measure();

            double textW = estimateTextWidth(condition);
            double diamondW = Math.max(160.0, textW + 74.0);
            this.diamondHalfW = diamondW / 2.0;

            double innerLeft = Math.max(diamondHalfW, body.getLeftExtent());
            double innerRight = Math.max(diamondHalfW, body.getRightExtent());

            this.leftRailOffset = innerLeft + LOOP_MARGIN;
            this.leftExtent = leftRailOffset + 8.0;
            this.rightExtent = innerRight;

            double bodyH = (body instanceof SequenceBlock seq && seq.isEmpty()) ? 24.0 : body.getHeight();
            this.height = entryDrop + bodyH + V_GAP + diamondHeight;
        }

        @Override
        public double render(Pane canvas, double centerX, double topY) {
            drawJunction(canvas, centerX, topY);
            double bodyStartY = topY + entryDrop;

            double bodyExitY;
            if (body instanceof SequenceBlock seq && seq.isEmpty()) {
                bodyExitY = bodyStartY + 24.0;
                drawSegment(canvas, centerX, topY + 3.5, centerX, bodyExitY);
            } else {
                drawArrow(canvas, centerX, topY + 3.5, centerX, bodyStartY);
                bodyExitY = body.render(canvas, centerX, bodyStartY);
            }

            double diamondTopY = bodyExitY + V_GAP;
            drawArrow(canvas, centerX, bodyExitY, centerX, diamondTopY);

            double diamondCenterY = diamondTopY + diamondHeight / 2.0;
            double diamondBottomY = diamondTopY + diamondHeight;
            double diamondLeftX = centerX - diamondHalfW;

            Polygon diamond = new Polygon(
                    centerX, diamondTopY,
                    centerX + diamondHalfW, diamondCenterY,
                    centerX, diamondBottomY,
                    diamondLeftX, diamondCenterY
            );
            diamond.setFill(BG_FILL);
            diamond.setStroke(DECISION_STROKE);
            diamond.setStrokeWidth(1.8);
            canvas.getChildren().add(diamond);

            drawCenteredText(canvas, condition, centerX, diamondCenterY, TEXT_COLOR, NODE_FONT);

            // In ΓΛΩΣΣΑ, ΜΕΧΡΙΣ_ΟΤΟΥ repeats on ΨΕΥΔΗΣ and exits on ΑΛΗΘΗΣ
            drawCenteredText(canvas, "ΨΕΥΔΗΣ", diamondLeftX - 28.0, diamondCenterY - 11.0, FALSE_COLOR, EDGE_FONT);
            drawCenteredText(canvas, "ΑΛΗΘΗΣ", centerX - 30.0, diamondBottomY + 13.0, TRUE_COLOR, EDGE_FONT);

            double leftX = centerX - leftRailOffset;
            drawSegment(canvas, diamondLeftX, diamondCenterY, leftX, diamondCenterY);
            drawSegment(canvas, leftX, diamondCenterY, leftX, topY);
            drawArrow(canvas, leftX, topY, centerX - 3.5, topY);

            return diamondBottomY;
        }
    }
}