import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.input.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;

import javax.imageio.ImageIO;
import java.awt.Taskbar;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;

public class UI extends Application {

    private CodeArea codeArea;
    private InteractiveConsole consoleArea;
    private File currentFile;
    private File currentJavaFile;
    private Stage primaryStage;
    private SplitPane editorSplitPane;
    private FlowchartPane flowchartPane;
    private static Settings settings;

    @Override
    public void start(Stage stage) {
        Set<String> KEYWORDS = Set.of(
                "ΠΡΟΓΡΑΜΜΑ", "ΜΕΤΑΒΛΗΤΕΣ", "ΑΚΕΡΑΙΕΣ", "ΠΡΑΓΜΑΤΙΚΕΣ",
                "ΧΑΡΑΚΤΗΡΕΣ", "ΛΟΓΙΚΕΣ", "ΑΡΧΗ", "ΓΡΑΨΕ", "ΔΙΑΒΑΣΕ",
                "ΑΝ", "ΤΟΤΕ", "ΑΛΛΙΩΣ", "ΑΛΛΙΩΣ_ΑΝ", "ΤΕΛΟΣ_ΑΝ",
                "ΕΠΙΛΕΞΕ", "ΠΕΡΙΠΤΩΣΗ", "ΤΕΛΟΣ_ΕΠΙΛΟΓΩΝ",
                "ΟΣΟ", "ΕΠΑΝΑΛΑΒΕ", "ΤΕΛΟΣ_ΕΠΑΝΑΛΗΨΗΣ",
                "ΑΡΧΗ_ΕΠΑΝΑΛΗΨΗΣ", "ΜΕΧΡΙΣ_ΟΤΟΥ",
                "ΓΙΑ", "ΑΠΟ", "ΜΕΧΡΙ", "ΜΕ_ΒΗΜΑ",
                "ΤΕΛΟΣ_ΠΡΟΓΡΑΜΜΑΤΟΣ",
                "ΣΥΝΑΡΤΗΣΗ", "ΤΕΛΟΣ_ΣΥΝΑΡΤΗΣΗΣ",
                "ΔΙΑΔΙΚΑΣΙΑ", "ΤΕΛΟΣ_ΔΙΑΔΙΚΑΣΙΑΣ",
                "ΚΑΛΕΣΕ", "ΑΚΕΡΑΙΑ", "ΠΡΑΓΜΑΤΙΚΗ", "ΛΟΓΙΚΗ",
                "ΟΧΙ", "ΚΑΙ", "Η"
        );

        Set<String> VARIABLETYPES = Set.of(
                "ΑΚΕΡΑΙΕΣ", "ΠΡΑΓΜΑΤΙΚΕΣ",
                "ΧΑΡΑΚΤΗΡΕΣ", "ΛΟΓΙΚΕΣ"
        );

        settings = new Settings(Language.GR, false);
        UILocaleClass.setLanguage(settings.getLanguage());

        this.primaryStage = stage;
        BorderPane root = new BorderPane();

        // 1. Setup Editor
        codeArea = new CodeArea();
        codeArea.setParagraphGraphicFactory(LineNumberFactory.get(codeArea));

        codeArea.addEventHandler(KeyEvent.KEY_TYPED, event -> {
            String typed = event.getCharacter();

            // Trigger when user finishes a word
            if (typed.equals(" ") || typed.equals("\n") || typed.equals("\r")) {
                Platform.runLater(() -> {
                    int currentCaret = codeArea.getCaretPosition();
                    if (currentCaret < 2) return;

                    int endOfWord = currentCaret - 1;
                    int startOfWord = endOfWord;

                    String fullText = codeArea.getText();

                    // Scan backwards to find the start of the word
                    while (startOfWord > 0) {
                        char c = fullText.charAt(startOfWord - 1);
                        if (Character.isLetter(c) || c == '_') {
                            startOfWord--;
                        } else {
                            break;
                        }
                    }

                    if (startOfWord < endOfWord) {
                        String word = fullText.substring(startOfWord, endOfWord);
                        boolean matchedKeyword = false;

                        for (String kw : KEYWORDS) {
                            if (kw.equalsIgnoreCase(word) && !kw.equals(word)) {
                                codeArea.replaceText(startOfWord, endOfWord, kw);
                                codeArea.moveTo(currentCaret);
                                matchedKeyword = true;
                                break;
                            }
                        }

                        if (matchedKeyword) {
                            for (String kwvar : VARIABLETYPES) {
                                if (kwvar.equalsIgnoreCase(word) && !kwvar.equals(word)) {
                                    codeArea.replaceText(startOfWord, endOfWord, kwvar + ":");
                                    codeArea.moveTo(Math.min(currentCaret + 1, codeArea.getLength()));
                                    break;
                                }
                            }
                        }
                    }
                });
            }
        });

        // Listen to text changes and apply ANTLR highlighting
        codeArea.textProperty().addListener((obs, oldText, newText) -> {
            codeArea.setStyleSpans(0, GlwssaHighlighter.computeHighlighting(newText));
        });

        // 2. Setup Horizontal Editor / Flowchart SplitPane & Vertical Console SplitPane
        editorSplitPane = new SplitPane(codeArea);
        editorSplitPane.setOrientation(Orientation.HORIZONTAL);

        flowchartPane = new FlowchartPane(
                () -> flowchartPane.renderFromCode(codeArea.getText()),
                this::toggleFlowchart
        );

        try {
            consoleArea = new InteractiveConsole();
            consoleArea.setInputState(false);
        } catch (IOException e) {
            throw new RuntimeException(UILocaleClass.get(UILocaleClass.Text.CONSOLE_INIT_ERROR), e);
        }

        SplitPane splitPane = new SplitPane();
        splitPane.setOrientation(Orientation.VERTICAL);
        splitPane.getItems().addAll(editorSplitPane, consoleArea);
        splitPane.setDividerPositions(0.75); // 75% for code/flowchart, 25% for terminal

        root.setCenter(splitPane);

        // 3. Setup Menus (bound reactively to UILocaleClass)
        MenuBar menuBar = new MenuBar();
        menuBar.setUseSystemMenuBar(true);

        Menu fileMenu = new Menu();
        fileMenu.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.MENU_FILE));

        Menu runMenu = new Menu();
        runMenu.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.MENU_RUN));

        Menu settingsMenu = new Menu();
        settingsMenu.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.MENU_SETTINGS));

        Menu devOptionsMenu = new Menu(); // todo remove for prod
        devOptionsMenu.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.MENU_DEV));

        MenuItem showJavaCode = new MenuItem(); // todo remove for prod
        showJavaCode.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.ITEM_SHOW_JAVA));
        showJavaCode.setOnAction(e -> DeveloperTools.showJavaCode(currentJavaFile));
        devOptionsMenu.getItems().addAll(showJavaCode);

        MenuItem openItem = new MenuItem();
        openItem.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.ITEM_OPEN));
        openItem.setAccelerator(new KeyCodeCombination(KeyCode.O, KeyCombination.SHORTCUT_DOWN));
        openItem.setOnAction(e -> {
            currentFile = Backend.openFile(currentFile, primaryStage, codeArea);
            if (editorSplitPane.getItems().contains(flowchartPane)) {
                flowchartPane.renderFromCode(codeArea.getText());
            }
        });

        MenuItem saveItem = new MenuItem();
        saveItem.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.ITEM_SAVE));
        saveItem.setAccelerator(new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN));
        saveItem.setOnAction(e -> {
            currentFile = Backend.saveFile(currentFile, primaryStage, codeArea);
        });

        MenuItem runItem = new MenuItem();
        runItem.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.ITEM_RUN));
        runItem.setAccelerator(new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN));

        MenuItem runStepByStep = new MenuItem();
        runStepByStep.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.ITEM_RUN_STEP));
        runStepByStep.setAccelerator(new KeyCodeCombination(KeyCode.R, KeyCodeCombination.ALT_DOWN, KeyCombination.SHORTCUT_DOWN));

        MenuItem flowchartItem = new MenuItem();
        flowchartItem.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.ITEM_FLOWCHART));
        flowchartItem.setAccelerator(new KeyCodeCombination(KeyCode.F, KeyCombination.SHIFT_DOWN, KeyCombination.SHORTCUT_DOWN));
        flowchartItem.setOnAction(e -> toggleFlowchart());

        runItem.setOnAction(e -> {
            File savedFile = Backend.saveFile(currentFile, primaryStage, codeArea);
            if (savedFile == null) return; // User cancelled save
            currentFile = savedFile;

            consoleArea.clearConsole();
            consoleArea.setInputState(true);
            runItem.setDisable(true);
            runStepByStep.setDisable(true);

            // Execute on a background thread to prevent UI freezing
            new Thread(() -> {
                try {
                    currentJavaFile = ProgramRunner.compileAndRun(currentFile, settings.getLanguage());
                } finally {
                    Platform.runLater(() -> {
                        runItem.setDisable(false);
                        runStepByStep.setDisable(false);
                        consoleArea.setInputState(false); // <-- LOCK CONSOLE
                    });
                }
            }).start();
        });

        runStepByStep.setOnAction(e -> {
            if (currentFile == null) return;
            new Thread(() -> {
                ProgramRunner.compileAndRunStepByStep(currentFile, settings.getLanguage());
            }).start();
        });

        MenuItem toggleLanguage = new MenuItem();
        toggleLanguage.textProperty().bind(UILocaleClass.bind(UILocaleClass.Text.ITEM_TOGGLE_LANG));
        toggleLanguage.setOnAction(e -> {
            Language next = (settings.getLanguage() == Language.EN) ? Language.GR : Language.EN;
            settings.setLanguage(next);
            UILocaleClass.setLanguage(next);
        });

        MenuItem toggleDevMode = new MenuItem();
        toggleDevMode.textProperty().bind(UILocaleClass.bind(
                settings.isDevMode() ? UILocaleClass.Text.ITEM_DEV_OFF : UILocaleClass.Text.ITEM_DEV_ON
        ));
        toggleDevMode.setOnAction(e -> {
            boolean newState = !settings.isDevMode();
            settings.setDevMode(newState);
            toggleDevMode.textProperty().bind(UILocaleClass.bind(
                    newState ? UILocaleClass.Text.ITEM_DEV_OFF : UILocaleClass.Text.ITEM_DEV_ON
            ));
            if (newState) {
                if (!menuBar.getMenus().contains(devOptionsMenu)) {
                    menuBar.getMenus().add(devOptionsMenu);
                }
            } else {
                menuBar.getMenus().remove(devOptionsMenu);
            }
        });
        settingsMenu.getItems().addAll(toggleLanguage, toggleDevMode);

        fileMenu.getItems().addAll(openItem, saveItem);
        runMenu.getItems().addAll(runItem, runStepByStep, new SeparatorMenuItem(), flowchartItem);

        menuBar.getMenus().addAll(fileMenu, runMenu, settingsMenu);
        if (settings.isDevMode()) {
            menuBar.getMenus().add(devOptionsMenu);
        }

        root.setTop(menuBar);

        // 4. Display & Application Icons
        Scene scene = new Scene(root, 800, 600);
        scene.getStylesheets().add(getClass().getResource("ide.css").toExternalForm());

        // Window title bar & taskbar icon (Windows / Linux)
        try (InputStream iconStream = getClass().getResourceAsStream("/icon.png")) {
            if (iconStream != null) {
                stage.getIcons().add(new Image(iconStream));
            }
        } catch (IOException ignored) {
        }

        // Dock icon (macOS runtime)
        try {
            if (Taskbar.isTaskbarSupported()) {
                Taskbar taskbar = Taskbar.getTaskbar();
                if (taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) {
                    try (InputStream dockStream = getClass().getResourceAsStream("/icon.png")) {
                        if (dockStream != null) {
                            taskbar.setIconImage(ImageIO.read(dockStream));
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        stage.setTitle("ΓΛΩΣΣΑ++ IDE");
        stage.setScene(scene);
        stage.show();
    }

    private void toggleFlowchart() {
        if (editorSplitPane.getItems().contains(flowchartPane)) {
            editorSplitPane.getItems().remove(flowchartPane);
        } else {
            flowchartPane.renderFromCode(codeArea.getText());
            editorSplitPane.getItems().add(flowchartPane);
            editorSplitPane.setDividerPositions(0.55);
        }
    }

    public static Language getLanguage() {
        return settings.getLanguage();
    }

    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Inner class representing the interactive terminal.
     * Redirects System.out/err to the TextArea and pipes user input to System.in.
     */
    private static class InteractiveConsole extends TextArea {
        private int inputStart = 0;
        private final PipedOutputStream userOut;
        private boolean isActive = false;

        public void setInputState(boolean isActive) {
            Platform.runLater(() -> {
                this.isActive = isActive;
                this.setEditable(isActive); // Native JavaFX lock
            });
        }

        public InteractiveConsole() throws IOException {
            this.userOut = new PipedOutputStream();
            PipedInputStream systemIn = new PipedInputStream(userOut);

            // Redirect System.in to listen to our TextArea
            System.setIn(systemIn);

            setStyle("-fx-font-family: 'Consolas', monospace; -fx-background-color: #2b2b2b; -fx-control-inner-background: #2b2b2b; -fx-text-fill: #a9b7c6; -fx-font-size: 14px;");
            setWrapText(true);

            // UTF-8 safe OutputStream that avoids splitting multi-byte characters or starving the FX thread
            OutputStream uiOut = new OutputStream() {
                private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

                @Override
                public synchronized void write(int b) {
                    buffer.write(b);
                    if (b == '\n') {
                        flushToUI();
                    }
                }

                @Override
                public synchronized void write(byte[] b, int off, int len) {
                    buffer.write(b, off, len);
                    flushToUI();
                }

                private void flushToUI() {
                    byte[] bytes = buffer.toByteArray();
                    if (bytes.length == 0) return;

                    // Hold back any incomplete trailing multi-byte UTF-8 sequence
                    int validLen = bytes.length;
                    for (int i = 1; i <= 3 && i <= bytes.length; i++) {
                        int b = bytes[bytes.length - i] & 0xFF;
                        if ((b & 0x80) == 0) {
                            break;
                        } else if ((b & 0xC0) == 0xC0) {
                            int expectedLen = ((b & 0xE0) == 0xC0) ? 2 : ((b & 0xF0) == 0xE0) ? 3 : 4;
                            if (i < expectedLen) {
                                validLen = bytes.length - i;
                            }
                            break;
                        }
                    }

                    if (validLen == 0) return;

                    String text = new String(bytes, 0, validLen, StandardCharsets.UTF_8);
                    buffer.reset();
                    if (validLen < bytes.length) {
                        buffer.write(bytes, validLen, bytes.length - validLen);
                    }

                    Platform.runLater(() -> {
                        appendText(text);
                        inputStart = getLength();
                    });
                }
            };

            PrintStream outStream = new PrintStream(uiOut, true, StandardCharsets.UTF_8);
            System.setOut(outStream);
            System.setErr(outStream);

            // Intercept keystrokes for the interactive prompt
            addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                if (!isActive) {
                    return;
                }

                if (getCaretPosition() < inputStart) {
                    positionCaret(getLength());
                }

                if (e.getCode() == KeyCode.BACK_SPACE || e.getCode() == KeyCode.LEFT) {
                    if (getCaretPosition() <= inputStart) {
                        e.consume(); // Block deleting the prompt
                    }
                } else if (e.getCode() == KeyCode.ENTER) {
                    e.consume();
                    String input = getText(inputStart, getLength());
                    appendText("\n");
                    inputStart = getLength();
                    try {
                        // Send the typed string into the PipedOutputStream using explicit UTF-8
                        userOut.write((input + "\n").getBytes(StandardCharsets.UTF_8));
                        userOut.flush();
                    } catch (IOException ex) {
                        String msg = ex.getMessage();
                        if (msg != null && (msg.contains("Read end dead") || msg.contains("Pipe closed"))) {
                            Platform.runLater(() -> {
                                appendText(UILocaleClass.get(UILocaleClass.Text.CONSOLE_PROCESS_ENDED));
                                inputStart = getLength();
                            });
                        } else {
                            ex.printStackTrace();
                        }
                    }
                }
            });
        }

        public void clearConsole() {
            Platform.runLater(() -> {
                clear();
                inputStart = 0;
            });
        }
    }
}