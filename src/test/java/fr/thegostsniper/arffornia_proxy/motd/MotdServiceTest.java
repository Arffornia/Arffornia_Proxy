package fr.thegostsniper.arffornia_proxy.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.helpers.NOPLogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotdServiceTest {

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static MotdService service(Path dir) {
        MotdService service = new MotdService(NOPLogger.NOP_LOGGER, dir, Clock.systemUTC(), new Random(1));
        service.init();
        return service;
    }

    @Test
    void missingFileShowsTheBareFallbackAndCreatesNothing(@TempDir Path dir) {
        MotdService service = service(dir);
        assertFalse(service.loaded());
        assertEquals("Arffornia", plain(service.render(LocalDate.of(2027, 3, 3), "en")));
        assertFalse(Files.exists(dir.resolve(MotdService.FILE_NAME)), "the plugin must not write a default copy");
    }

    @Test
    void ageTagCountsYearsFromTheGivenYear(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(MotdService.FILE_NAME), """
                settings:
                  header: "Arffornia"
                entries:
                  - id: anniversary
                    dates: "07-26"
                    en: "Arffornia turns <age:2016> today!"
                    fr: "Arffornia fête ses <age:2016> ans !"
                """);
        MotdService service = service(dir);
        assertTrue(service.loaded());
        assertEquals("Arffornia\nArffornia turns 10 today!", plain(service.render(LocalDate.of(2026, 7, 26), "en")));
        assertEquals("Arffornia\nArffornia fête ses 11 ans !", plain(service.render(LocalDate.of(2027, 7, 26), "fr")));
    }

    private static final String EVENTS = """
            settings:
              header:
                en: "Arffornia modded survival"
                fr: "Arffornia survie moddée"
            entries:
              - id: quote-a
                en: "Quote A"
                fr: "Citation A"
              - id: quote-b
                en: "Quote B"
                fr: "Citation B"
              - id: christmas
                dates: "12-20..12-26"
                header:
                  en: "Merry Christmas"
                  fr: "Joyeux Noël"
                en: "Santa switched to hoppers."
                fr: "Le père Noël est passé aux entonnoirs."
            """;

    private static MotdService events(Path dir) throws IOException {
        Files.writeString(dir.resolve(MotdService.FILE_NAME), EVENTS);
        return service(dir);
    }

    private static List<String> argumentsOf(Component component) {
        TranslatableComponent pick = (TranslatableComponent) component;
        return pick.arguments().stream().map(TranslationArgument::asComponent).map(MotdServiceTest::plain).toList();
    }

    @Test
    void allLanguagesRenderTheDayEventInEnglishThenFrench(@TempDir Path dir) throws IOException {
        MotdService service = events(dir);

        Component motd = service.renderAllLanguages(LocalDate.of(2026, 12, 25), "en");

        assertEquals(List.of("Merry Christmas\nSanta switched to hoppers.", "Joyeux Noël\nLe père Noël est passé aux entonnoirs."),
                argumentsOf(motd));
    }

    @Test
    void allLanguagesUseTheTranslationKeyTheModResolves(@TempDir Path dir) throws IOException {
        MotdService service = events(dir);

        TranslatableComponent motd = (TranslatableComponent) service.renderAllLanguages(LocalDate.of(2027, 3, 3), "en");

        assertEquals("arffornia.motd.pick", motd.key());
    }

    @Test
    void clientsWithoutTheModFallBackToTheGivenLanguage(@TempDir Path dir) throws IOException {
        MotdService service = events(dir);

        TranslatableComponent english = (TranslatableComponent) service.renderAllLanguages(LocalDate.of(2027, 3, 3), "en");
        TranslatableComponent french = (TranslatableComponent) service.renderAllLanguages(LocalDate.of(2027, 3, 3), "fr");

        assertEquals(List.of("%1$s", "%2$s"), List.of(english.fallback(), french.fallback()));
    }

    @Test
    void everyLanguageShowsTheSameDrawnEntry(@TempDir Path dir) throws IOException {
        MotdService service = events(dir);

        for (int i = 0; i < 50; i++) {
            List<String> args = argumentsOf(service.renderAllLanguages(LocalDate.of(2027, 3, 3), "en"));

            String letter = args.get(0).substring(args.get(0).length() - 1);
            assertEquals("Arffornia survie moddée\nCitation " + letter, args.get(1));
        }
    }

    @Test
    void serializedPingCarriesTheFallback(@TempDir Path dir) throws IOException {
        MotdService service = events(dir);

        String json = GsonComponentSerializer.gson().serialize(service.renderAllLanguages(LocalDate.of(2026, 12, 25), "fr"));

        assertTrue(json.contains("\"fallback\":\"%2$s\""), json);
    }

    @Test
    void singleLanguageRenderUsesThatLanguagesHeader(@TempDir Path dir) throws IOException {
        MotdService service = events(dir);

        String french = plain(service.render(LocalDate.of(2026, 12, 21), "fr"));

        assertEquals("Joyeux Noël\nLe père Noël est passé aux entonnoirs.", french);
    }

    @Test
    void missingFileGivesTheBareFallbackToModernClientsToo(@TempDir Path dir) {
        MotdService service = service(dir);

        assertEquals("Arffornia", plain(service.renderAllLanguages(LocalDate.of(2027, 3, 3), "en")));
    }
}
