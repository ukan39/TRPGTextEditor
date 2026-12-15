
package trpg;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ColorPicker;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.input.ScrollEvent;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Stage;

import org.fxmisc.richtext.InlineCssTextArea;

import java.util.function.Consumer;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

public class Main extends Application {

    static final double MIN_FONT_SIZE = 8;
    static final double MAX_FONT_SIZE = 72;
    private static final double FONT_SIZE_STEP = 2;
    private static final double DEFAULT_FONT_SIZE = 20;

    @Override
    public void start(Stage primaryStage) {

        // GMウィンドウ
        createEditorWindow(primaryStage, "GM");

        // 地の文ウィンドウ
        Stage narrationStage = new Stage();
        createEditorWindow(narrationStage, "地の文");

        // キャラ台詞ウィンドウ
        Stage dialogueStage = new Stage();
        createEditorWindow(dialogueStage, "キャラ台詞");

        // 初期配置
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();

        primaryStage.setX(screen.getMinX() + 40);
        primaryStage.setY(screen.getMinY() + 40);

        narrationStage.setX(screen.getMinX() + 40);
        narrationStage.setY(screen.getMinY() + 390);

        dialogueStage.setX(screen.getMinX() + 680);
        dialogueStage.setY(screen.getMinY() + 40);

        // ウィンドウを表示
        primaryStage.show();
        narrationStage.show();
        dialogueStage.show();
    }

    // エディタウィンドウ作成
    private void createEditorWindow(Stage stage, String title) {

        // 文章編集エリア
        InlineCssTextArea editor = new InlineCssTextArea();
        applyEditorFontSize(editor, DEFAULT_FONT_SIZE);
        EditorSession session = new EditorSession(stage, title, editor);
        editor.textProperty().addListener((observable, oldText, newText) -> session.markDirty());

        Button newButton = new Button("新規作成");
        newButton.setOnAction(event -> createNewDocument(session));
        Button openButton = new Button("開く");
        openButton.setOnAction(event -> openDocument(session));
        Button saveButton = new Button("保存");
        saveButton.setOnAction(event -> saveDocument(session));
        Button saveAsButton = new Button("名前を付けて保存");
        saveAsButton.setOnAction(event -> saveDocumentAs(session));

        editor.addEventFilter(ScrollEvent.SCROLL, event -> {
            if (!event.isControlDown() || event.getDeltaY() == 0) {
                return;
            }

            double direction = event.getDeltaY() > 0 ? 1 : -1;
            double currentSize = editorFontSize(editor);
            double nextSize = Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE,
                    currentSize + direction * FONT_SIZE_STEP));
            applyEditorFontSize(editor, nextSize);
            if (nextSize != currentSize) {
                session.markDirty();
            }
            event.consume();
        });

        // 文字色用カラーピッカー
        ColorPicker colorPicker = new ColorPicker(Color.RED);

        // 文字色適用処理
        Consumer<Color> applyColor = color -> {

            int start = editor.getSelection().getStart();
            int end = editor.getSelection().getEnd();

            if (start == end) {
                return;
            }

            String colorCode = toHex(color);

            editor.setStyle(
                    start,
                    end,
                    "-fx-fill: " + colorCode + ";"
            );
            session.markDirty();
        };

        // 自由色適用ボタン
        Button applyButton = new Button("選択範囲に適用");

        applyButton.setOnAction(event ->
                applyColor.accept(colorPicker.getValue())
        );

        // 原色ボタン
        Button redButton = createColorButton("赤", Color.RED, applyColor);
        Button blueButton = createColorButton("青", Color.BLUE, applyColor);
        Button yellowButton = createColorButton("黄", Color.YELLOW, applyColor);
        Button greenButton = createColorButton("緑", Color.LIME, applyColor);
        Button blackButton = createColorButton("黒", Color.BLACK, applyColor);
        Button whiteButton = createColorButton("白", Color.WHITE, applyColor);

        // 背景色用カラーピッカー
        ColorPicker backgroundColorPicker = new ColorPicker(Color.WHITE);

        // 背景色適用ボタン
        Button backgroundButton = new Button("背景に適用");

        backgroundButton.setOnAction(event -> {

            Color backgroundColor = backgroundColorPicker.getValue();

            editor.setBackground(
                    new Background(
                            new BackgroundFill(
                                    backgroundColor,
                                    CornerRadii.EMPTY,
                                    Insets.EMPTY
                            )
                    )
            );
        });

        // ツールバー
        HBox fileToolbar = new HBox(
                8,
                newButton,
                openButton,
                saveButton,
                saveAsButton
        );
        HBox toolbar = new HBox(
                8,
                colorPicker,
                applyButton,
                redButton,
                blueButton,
                yellowButton,
                greenButton,
                blackButton,
                whiteButton,
                backgroundColorPicker,
                backgroundButton
        );

        toolbar.setStyle("-fx-padding: 10px;");
        fileToolbar.setStyle("-fx-padding: 8px 10px 0 10px;");
        VBox toolbarContainer = new VBox(2, fileToolbar, toolbar);

        // 画面構成
        BorderPane root = new BorderPane();

        root.setTop(toolbarContainer);
        root.setCenter(editor);

        Scene scene = new Scene(root, 640, 340);

        stage.setTitle(title);
        stage.setScene(scene);
        stage.setWidth(640);
        stage.setHeight(340);
        session.updateTitle();
        stage.setOnCloseRequest(event -> {
            if (shouldAbortForUnsavedChanges(session)) {
                event.consume();
            }
        });
    }

    private void createNewDocument(EditorSession session) {
        if (shouldAbortForUnsavedChanges(session)) {
            return;
        }
        session.loading = true;
        session.editor.clear();
        session.editor.setTextInsertionStyle("");
        applyEditorFontSize(session.editor, DEFAULT_FONT_SIZE);
        session.path = null;
        session.loading = false;
        session.markClean();
    }

    private void openDocument(EditorSession session) {
        FileChooser chooser = createFileChooser("文書を開く");
        java.io.File file = chooser.showOpenDialog(session.stage);
        if (file == null) {
            return;
        }

        DocumentFile.DocumentData document;
        try {
            document = DocumentFile.read(file.toPath());
        } catch (IOException exception) {
            showError(session.stage, "文書を開けませんでした。", exception);
            return;
        }

        if (shouldAbortForUnsavedChanges(session)) {
            return;
        }

        session.loading = true;
        DocumentFile.apply(document, session.editor);
        applyEditorFontSize(session.editor, document.fontSize);
        session.path = file.toPath();
        session.loading = false;
        session.markClean();
    }

    private boolean saveDocument(EditorSession session) {
        if (session.path == null) {
            return saveDocumentAs(session);
        }
        try {
            DocumentFile.save(session.path, session.editor, editorFontSize(session.editor));
            session.markClean();
            return true;
        } catch (IOException exception) {
            showError(session.stage, "文書を保存できませんでした。", exception);
            return false;
        }
    }

    private boolean saveDocumentAs(EditorSession session) {
        FileChooser chooser = createFileChooser("名前を付けて保存");
        if (session.path != null) {
            chooser.setInitialFileName(session.path.getFileName().toString());
        }
        java.io.File file = chooser.showSaveDialog(session.stage);
        if (file == null) {
            return false;
        }

        Path target = file.toPath();
        if (!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".trpg")) {
            target = target.resolveSibling(target.getFileName() + ".trpg");
        }
        try {
            DocumentFile.save(target, session.editor, editorFontSize(session.editor));
            session.path = target;
            session.markClean();
            return true;
        } catch (IOException exception) {
            showError(session.stage, "文書を保存できませんでした。", exception);
            return false;
        }
    }

    private boolean shouldAbortForUnsavedChanges(EditorSession session) {
        if (!session.dirty) {
            return false;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(session.stage);
        alert.setTitle("未保存の変更");
        alert.setHeaderText("文書に未保存の変更があります。");
        alert.setContentText("保存してから続行しますか？");
        ButtonType save = new ButtonType("保存");
        ButtonType discard = new ButtonType("保存しない");
        ButtonType cancel = new ButtonType("キャンセル");
        alert.getButtonTypes().setAll(save, discard, cancel);

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isEmpty()) {
            return true;
        }
        ButtonType choice = result.get();
        if (choice == save) {
            return !saveDocument(session);
        }
        return choice != discard;
    }

    private FileChooser createFileChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("TRPG文書 (*.trpg)", "*.trpg"));
        return chooser;
    }

    private void showError(Stage owner, String message, IOException exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle("ファイル操作エラー");
        alert.setHeaderText(message);
        alert.setContentText(exception.getMessage());
        alert.showAndWait();
    }

    private static final class EditorSession {
        private final Stage stage;
        private final String title;
        private final InlineCssTextArea editor;
        private Path path;
        private boolean dirty;
        private boolean loading;

        private EditorSession(Stage stage, String title, InlineCssTextArea editor) {
            this.stage = stage;
            this.title = title;
            this.editor = editor;
        }

        private void markDirty() {
            if (!loading) {
                dirty = true;
                updateTitle();
            }
        }

        private void markClean() {
            dirty = false;
            updateTitle();
        }

        private void updateTitle() {
            String documentName = path == null ? "無題" : path.getFileName().toString();
            stage.setTitle(title + " - " + documentName + (dirty ? " *" : ""));
        }
    }

    private double editorFontSize(InlineCssTextArea editor) {
        String style = editor.getStyle();
        String size = style.replaceAll(".*-fx-font-size:\\s*([0-9.]+)px;?.*", "$1");
        return size.matches("[0-9.]+") ? Double.parseDouble(size) : DEFAULT_FONT_SIZE;
    }

    private void applyEditorFontSize(InlineCssTextArea editor, double size) {
        editor.setStyle("-fx-font-size: " + size + "px;");
    }

    // 色ボタン作成
    private Button createColorButton(
            String name,
            Color color,
            Consumer<Color> applyColor
    ) {

        Button button = new Button(name);

        button.setStyle(
                "-fx-background-color: " + toHex(color) + ";" +
                        "-fx-text-fill: " +
                        (color.equals(Color.YELLOW) || color.equals(Color.WHITE)
                                ? "black;" : "white;")
        );

        button.setOnAction(event ->
                applyColor.accept(color)
        );

        return button;
    }

    // 色を16進数に変換
    private String toHex(Color color) {

        return String.format(
                "#%02X%02X%02X",
                (int) Math.round(color.getRed() * 255),
                (int) Math.round(color.getGreen() * 255),
                (int) Math.round(color.getBlue() * 255)
        );
    }

    @SuppressWarnings("unused") // Entry point configured in build.gradle.kts
    public static void main(String[] args) {
        launch(args);
    }
}
