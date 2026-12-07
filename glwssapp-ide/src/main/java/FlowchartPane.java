import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.image.WritableImage;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

import java.io.File;

public class FlowchartPane extends BorderPane {

    private static final double PADDING = 48.0;

    private final Pane canvas = new Pane();
    private final Group zoomGroup = new Group(canvas);
    private final ScrollPane scrollPane = new ScrollPane();
    private final Label errorLabel = new Label();
    private final Label zoomLabel = new Label("100%");
    private final Button exportBtn = new Button("Αποθήκευση PNG");

    private double zoomFactor = 1.0;
    private String currentProgramName = "diagramma_rois";

    public FlowchartPane(Runnable onRefresh, Runnable onClose) {
        setStyle("-fx-background-color: #1e1e1e; -fx-border-color: #333333; -fx-border-width: 0 0 0 1;");

        // --- Top Toolbar ---
        Label titleLabel = new Label("Διάγραμμα Ροής");
        titleLabel.setStyle("-fx-text-fill: #e0e0e0; -fx-font-weight: bold; -fx-font-size: 13px;");

        Button refreshBtn = new Button("↻");
        refreshBtn.setTooltip(new javafx.scene.control.Tooltip("Ενημέρωση διαγράμματος"));
        refreshBtn.setOnAction(e -> onRefresh.run());

        Button zoomOutBtn = new Button("−");
        zoomOutBtn.setOnAction(e -> setZoom(zoomFactor - 0.15));

        Button zoomInBtn = new Button("+");
        zoomInBtn.setOnAction(e -> setZoom(zoomFactor + 0.15));

        zoomLabel.setStyle("-fx-text-fill: #bbbbbb; -fx-font-size: 11px; -fx-min-width: 38px; -fx-alignment: center;");
        zoomLabel.setOnMouseClicked(e -> setZoom(1.0));

        exportBtn.setOnAction(e -> exportAsPng());

        Button closeBtn = new Button("✕");
        closeBtn.setOnAction(e -> onClose.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox toolbar = new HBox(8,
                titleLabel,
                refreshBtn,
                new Separator(javafx.geometry.Orientation.VERTICAL),
                zoomOutBtn,
                zoomLabel,
                zoomInBtn,
                spacer,
                exportBtn,
                closeBtn
        );
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(8, 12, 8, 12));
        toolbar.setStyle("-fx-background-color: #252526; -fx-border-color: #333333; -fx-border-width: 0 0 1 0;");
        setTop(toolbar);

        // --- Center Canvas & Error Overlay ---
        canvas.setStyle("-fx-background-color: #1e1e1e;");

        StackPane centeringHolder = new StackPane(zoomGroup);
        centeringHolder.setPadding(new Insets(24));
        centeringHolder.setStyle("-fx-background-color: #1e1e1e;");

        scrollPane.setContent(centeringHolder);
        scrollPane.setPannable(true);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setStyle("-fx-background: #1e1e1e; -fx-background-color: #1e1e1e;");

        // Ctrl / Cmd + Mouse Wheel zoom
        scrollPane.addEventFilter(ScrollEvent.SCROLL, event -> {
            if (event.isShortcutDown()) {
                double delta = event.getDeltaY() > 0 ? 0.1 : -0.1;
                setZoom(zoomFactor + delta);
                event.consume();
            }
        });

        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(420);
        errorLabel.setPadding(new Insets(16));
        errorLabel.setStyle(
                "-fx-background-color: #3a1d1d; " +
                        "-fx-text-fill: #f48771; " +
                        "-fx-border-color: #f48771; " +
                        "-fx-border-radius: 6; " +
                        "-fx-background-radius: 6; " +
                        "-fx-font-size: 13px;"
        );
        errorLabel.setVisible(false);

        StackPane centerStack = new StackPane(scrollPane, errorLabel);
        setCenter(centerStack);
    }

    public void renderFromCode(String glwssaSource) {
        canvas.getChildren().clear();
        errorLabel.setVisible(false);
        scrollPane.setVisible(true);
        exportBtn.setDisable(false);

        if (glwssaSource == null || glwssaSource.isBlank()) {
            showError("Ο κώδικας είναι κενός. Γράψτε ένα πρόγραμμα ΓΛΩΣΣΑ για να παραχθεί διάγραμμα ροής.");
            return;
        }

        try {
            GlwssaLexer lexer = new GlwssaLexer(CharStreams.fromString(glwssaSource));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            GlwssaParser parser = new GlwssaParser(tokens);

            lexer.removeErrorListeners();
            parser.removeErrorListeners();

            BaseErrorListener strictErrorListener = new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                                        int line, int charPositionInLine, String msg, RecognitionException e) {
                    throw new TranspilationException(
                            "Συντακτικό σφάλμα [Γραμμή " + line + ":" + charPositionInLine + "] — Διορθώστε τον κώδικα για να παραχθεί το διάγραμμα ροής."
                    );
                }
            };
            lexer.addErrorListener(strictErrorListener);
            parser.addErrorListener(strictErrorListener);

            GlwssaParser.FileContext tree = parser.file();

            FlowchartBuilderVisitor builder = new FlowchartBuilderVisitor();
            FlowBlock rootBlock = builder.visit(tree);
            this.currentProgramName = Utils.toGreeklish(builder.getProgramTitle());

            rootBlock.measure();

            double totalWidth = rootBlock.getLeftExtent() + rootBlock.getRightExtent() + PADDING * 2;
            double totalHeight = rootBlock.getHeight() + PADDING * 2;
            double centerSpineX = PADDING + rootBlock.getLeftExtent();

            canvas.setPrefSize(totalWidth, totalHeight);
            canvas.setMinSize(totalWidth, totalHeight);

            rootBlock.render(canvas, centerSpineX, PADDING);

        } catch (TranspilationException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Αδυναμία δημιουργίας διαγράμματος ροής: " + ex.getMessage());
        }
    }

    private void showError(String message) {
        canvas.getChildren().clear();
        scrollPane.setVisible(false);
        exportBtn.setDisable(true);
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void setZoom(double newZoom) {
        this.zoomFactor = Math.max(0.35, Math.min(2.5, newZoom));
        canvas.setScaleX(zoomFactor);
        canvas.setScaleY(zoomFactor);
        zoomLabel.setText(Math.round(zoomFactor * 100) + "%");
    }

    private void exportAsPng() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Αποθήκευση Διαγράμματος Ροής");
        chooser.setInitialFileName(currentProgramName + "_flowchart.png");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG Image (*.png)", "*.png"));

        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file == null) return;

        // Snapshot at 1.0x scale so the exported PNG is full-resolution regardless of current zoom
        double previousScaleX = canvas.getScaleX();
        double previousScaleY = canvas.getScaleY();
        try {
            canvas.setScaleX(1.0);
            canvas.setScaleY(1.0);

            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.web("#1e1e1e"));
            WritableImage snapshot = canvas.snapshot(params, null);

            PngWriter.write(snapshot, file);
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Αποτυχία αποθήκευσης εικόνας: " + ex.getMessage());
            alert.showAndWait();
        } finally {
            canvas.setScaleX(previousScaleX);
            canvas.setScaleY(previousScaleY);
        }
    }
}