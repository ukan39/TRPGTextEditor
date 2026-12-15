
module com.example.trpgtexteditor {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.fxmisc.richtext;
    requires com.google.gson;

    exports trpg;
    opens trpg to com.google.gson;
}
