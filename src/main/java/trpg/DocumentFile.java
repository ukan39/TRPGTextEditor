package trpg;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.fxmisc.richtext.InlineCssTextArea;
import org.fxmisc.richtext.model.StyleSpan;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the app's versioned, UTF-8 rich-text document format. */
final class DocumentFile {
    private static final int CURRENT_VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private DocumentFile() {
    }

    static void save(Path path, InlineCssTextArea editor, double fontSize) throws IOException {
        Files.writeString(path, GSON.toJson(fromEditor(editor, fontSize)), StandardCharsets.UTF_8);
    }

    static DocumentData read(Path path) throws IOException {
        DocumentData data;
        try {
            data = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), DocumentData.class);
        } catch (JsonParseException | IllegalStateException exception) {
            throw new IOException("文書ファイルの形式が正しくありません。", exception);
        }

        validate(data);
        return data;
    }

    static void apply(DocumentData data, InlineCssTextArea editor) {
        editor.replaceText(data.text);
        if (!data.spans.isEmpty()) {
            StyleSpansBuilder<String> builder = new StyleSpansBuilder<>();
            for (TextStyleSpan span : data.spans) {
                builder.add(span.style, span.length);
            }
            StyleSpans<String> styles = builder.create();
            if (styles.length() == editor.getLength()) {
                editor.setStyleSpans(0, styles);
            }
        }
    }

    private static DocumentData fromEditor(InlineCssTextArea editor, double fontSize) {
        DocumentData data = new DocumentData();
        data.version = CURRENT_VERSION;
        data.text = editor.getText();
        data.fontSize = fontSize;
        data.spans = new ArrayList<>();

        int length = editor.getLength();
        if (length > 0) {
            StyleSpans<String> styles = editor.getStyleSpans(0, length);
            for (StyleSpan<String> style : styles) {
                if (style.getLength() > 0) {
                    data.spans.add(new TextStyleSpan(style.getStyle(), style.getLength()));
                }
            }
        }
        return data;
    }

    private static void validate(DocumentData data) throws IOException {
        if (data == null || data.version != CURRENT_VERSION || data.text == null
                || !Double.isFinite(data.fontSize) || data.fontSize < Main.MIN_FONT_SIZE
                || data.fontSize > Main.MAX_FONT_SIZE || data.spans == null) {
            throw new IOException("未対応または不正な文書ファイルです。");
        }

        long styleLength = 0;
        for (TextStyleSpan span : data.spans) {
            if (span == null || span.length <= 0 || span.style == null) {
                throw new IOException("文書の書式データが正しくありません。");
            }
            if (!span.style.isEmpty() && !span.style.matches("-fx-fill: #[0-9A-Fa-f]{6};")) {
                throw new IOException("文書に未対応の文字書式が含まれています。");
            }
            styleLength += span.length;
        }
        if (styleLength != data.text.length()) {
            throw new IOException("文書の本文と書式データの長さが一致しません。");
        }
    }

    static final class DocumentData {
        int version;
        String text;
        double fontSize;
        List<TextStyleSpan> spans;
    }

    static final class TextStyleSpan {
        String style;
        int length;

        TextStyleSpan(String style, int length) {
            this.style = style;
            this.length = length;
        }
    }
}
