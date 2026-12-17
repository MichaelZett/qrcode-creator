package de.zettsystems.qrcreator;

import de.zettsystems.girocode.GiroCode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QrPayloadTest {
    private static final String IBAN = "DE89 3704 0044 0532 0130 00";

    @BeforeAll
    static void useEnglish() {
        Messages.setLocale(Locale.ENGLISH);
    }

    @Test
    void shouldBuildGiroCode() {
        assertEquals("BCD\n002\n1\nSCT\nCOBADEFFXXX\nJörg Müßig\nDE89370400440532013000\nEUR49.90\n\n\nInvoice 123",
                QrPayload.giro("Jörg Müßig", IBAN, "COBADEFFXXX", "49,90", "Invoice 123"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"5|EUR5.00", "5.5|EUR5.50", "1234,50 €|EUR1234.50", " 0,01 |EUR0.01"})
    void shouldAcceptAmountsWithCommaOrPoint(String amount, String expected) {
        assertEquals("BCD\n002\n1\nSCT\n\nMax\nDE89370400440532013000\n" + expected, QrPayload.giro("Max", IBAN, "", amount, ""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "ten", "-5", "1.234", "1.234,50", "1e3", "12,345"})
    void shouldRejectUnclearAmounts(String amount) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> QrPayload.giro("Max", IBAN, "", amount, ""));

        assertEquals(Messages.get("error.giro.AMOUNT_INVALID"), ex.getMessage());
    }

    @Test
    void shouldNameEveryGiroCodeProblem() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> QrPayload.giro("", "DE88 3704 0044 0532 0130 00", "", "1", ""));

        assertEquals(Messages.get("error.giro.BENEFICIARY_MISSING") + "\n" + Messages.get("error.giro.IBAN_INVALID"),
                ex.getMessage());
    }

    @ParameterizedTest
    @EnumSource(GiroCode.Problem.class)
    void shouldHaveATextForEveryGiroCodeProblem(GiroCode.Problem problem) {
        assertFalse(Messages.get("error.giro." + problem.name()).isBlank());
    }

    @Test
    void shouldBuildSimpleMailto() {
        assertEquals("mailto:max@example.com", QrPayload.mailto("max@example.com", "", null));
    }

    @Test
    void shouldEncodeSubjectAndBody() {
        assertEquals("mailto:max@example.com?subject=Anfrage%20neu&body=Hallo%2C%0Awelt",
                QrPayload.mailto("max@example.com", "Anfrage neu", "Hallo,\nwelt"));
    }

    @Test
    void shouldUseAmpersandOnlyBetweenParameters() {
        assertEquals("mailto:a@b.de?body=x", QrPayload.mailto("a@b.de", null, "x"));
    }

    @Test
    void shouldStripFormattingFromPhoneNumber() {
        assertEquals("tel:+491701234567", QrPayload.tel("+49 (170) 123-4567"));
    }

    @Test
    void shouldBuildWifiWithEscaping() {
        assertEquals("WIFI:T:WPA;S:Home\\;Net;P:pa\\:ss;;", QrPayload.wifi("Home;Net", "pa:ss", "WPA"));
        assertEquals("WIFI:T:nopass;S:Cafe;;", QrPayload.wifi("Cafe", "", "nopass"));
    }

    @Test
    void shouldReturnTextUnchanged() {
        assertEquals("https://example.com", QrPayload.text("https://example.com"));
    }

    @Test
    void shouldTrimMailAddress() {
        assertEquals("mailto:max@example.com", QrPayload.mailto("  max@example.com ", null, null));
    }

    @Test
    void shouldIgnoreBlankSubjectAndBody() {
        assertEquals("mailto:a@b.de", QrPayload.mailto("a@b.de", "  ", " "));
    }

    @Test
    void shouldBuildMailtoWithSubjectOnly() {
        assertEquals("mailto:a@b.de?subject=Hi", QrPayload.mailto("a@b.de", "Hi", null));
    }

    @Test
    void shouldKeepPlusInPhoneNumber() {
        assertEquals("tel:+4989123", QrPayload.tel("+49 89/123"));
    }

    @Test
    void shouldBuildWifiWithWep() {
        assertEquals("WIFI:T:WEP;S:Net;P:key;;", QrPayload.wifi("Net", "key", "WEP"));
    }

    @Test
    void shouldIgnorePasswordForOpenWifi() {
        assertEquals("WIFI:T:nopass;S:Cafe;;", QrPayload.wifi("Cafe", null, "nopass"));
    }

    @Test
    void shouldEscapeAllSpecialWifiCharacters() {
        assertEquals("WIFI:T:WPA;S:a\\\\b\\,c\\\"d;P:x;;", QrPayload.wifi("a\\b,c\"d", "x", "WPA"));
    }

    @Test
    void shouldRejectMissingWifiName() {
        assertThrows(IllegalArgumentException.class, () -> QrPayload.wifi(null, "pw", "WPA"));
    }

    @Test
    void shouldRejectMissingRequiredFields() {
        assertThrows(IllegalArgumentException.class, () -> QrPayload.mailto(" ", null, null));
        assertThrows(IllegalArgumentException.class, () -> QrPayload.tel(""));
        assertThrows(IllegalArgumentException.class, () -> QrPayload.wifi("x", "", "WPA"));
        assertThrows(IllegalArgumentException.class, () -> QrPayload.text(null));
    }
}
