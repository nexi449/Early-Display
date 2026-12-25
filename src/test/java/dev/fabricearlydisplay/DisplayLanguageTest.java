package dev.fabricearlydisplay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DisplayLanguageTest {
    @TempDir
    Path gameDirectory;

    @Test
    void followsMinecraftLanguageAndTranslatesLoaderStatus() throws IOException {
        Files.writeString(gameDirectory.resolve("options.txt"), "lang:de_de\n");

        DisplayLanguage language = DisplayLanguage.load(
                gameDirectory,
                LoggerFactory.getLogger(DisplayLanguageTest.class)
        );

        assertEquals("de_de", language.locale());
        assertEquals("WARTEN AUF LADESTATUS", language.text("waiting"));
        assertEquals("MINECRAFT STARTET", language.translateLoaderTask("STARTING MINECRAFT"));
        assertEquals(
                "CLIENT MODS WERDEN GELADEN: 2/5 example",
                language.translateLoaderTask("LOADING CLIENT MODS: 2/5 example")
        );
    }

    @Test
    void fallsBackToEnglishForUnsupportedMinecraftLanguage() throws IOException {
        Files.writeString(gameDirectory.resolve("options.txt"), "lang:ru_ru\n");

        DisplayLanguage language = DisplayLanguage.load(
                gameDirectory,
                LoggerFactory.getLogger(DisplayLanguageTest.class)
        );

        assertEquals("ru_ru", language.locale());
        assertEquals("WAITING FOR LOADING INFO", language.text("waiting"));
    }

    @Test
    void rejectsInvalidLanguageCodes() throws IOException {
        Files.writeString(gameDirectory.resolve("options.txt"), "lang:../../outside\n");

        DisplayLanguage language = DisplayLanguage.load(
                gameDirectory,
                LoggerFactory.getLogger(DisplayLanguageTest.class)
        );

        assertEquals("en_us", language.locale());
        assertEquals("WAITING FOR LOADING INFO", language.text("waiting"));
    }
}
