
package trpg;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;

import org.fxmisc.richtext.InlineCssTextArea;

import java.util.function.Consumer;

public class Main extends Application {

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

        editor.setStyle("-fx-font-size: 20px;");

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

        // 画面構成
        BorderPane root = new BorderPane();

        root.setTop(toolbar);
        root.setCenter(editor);

        Scene scene = new Scene(root, 640, 340);

        stage.setTitle(title);
        stage.setScene(scene);
        stage.setWidth(640);
        stage.setHeight(340);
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

    public static void main(String[] args) {
        launch(args);
    }
}
