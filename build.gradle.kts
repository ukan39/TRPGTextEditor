
plugins {
    id("java")
    id("application")
    id("org.openjfx.javafxplugin") version "0.1.0"
    id("org.beryx.jlink") version "3.1.1"
}

group = "trpg"
version = "1.0"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

javafx {
    version = "17.0.14"
    modules = listOf("javafx.controls", "javafx.fxml")
}

dependencies {
    implementation("org.fxmisc.richtext:richtextfx:0.11.2")
}

application {
    mainClass.set("trpg.Main")
}

jlink {
    addExtraDependencies("javafx")

    launcher {
        name = "TRPGTextEditor"
    }
}
