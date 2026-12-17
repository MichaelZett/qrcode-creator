package de.zettsystems.qrcreator;

import de.zettsystems.girocode.GiroCode;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Builds the payload for common QR code types.
 */
final class QrPayload {
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,9}([.,]\\d{1,2})?");

    private QrPayload() {
    }

    static String text(String text) {
        return requireNotBlank(text, "field.text");
    }

    static String mailto(String address, String subject, String body) {
        StringBuilder sb = new StringBuilder("mailto:").append(requireNotBlank(address, "field.mail").trim());
        String separator = "?";
        if (subject != null && !subject.isBlank()) {
            sb.append(separator).append("subject=").append(encode(subject));
            separator = "&";
        }
        if (body != null && !body.isBlank()) {
            sb.append(separator).append("body=").append(encode(body));
        }
        return sb.toString();
    }

    static String tel(String number) {
        return "tel:" + requireNotBlank(number, "field.phone").replaceAll("[\\s()/-]", "");
    }

    /**
     * @param encryption "WPA", "WEP" or "nopass"
     */
    static String wifi(String ssid, String password, String encryption) {
        requireNotBlank(ssid, "field.ssid");
        StringBuilder sb = new StringBuilder("WIFI:T:").append(encryption).append(";S:").append(escapeWifi(ssid)).append(';');
        if (!"nopass".equals(encryption)) {
            sb.append("P:").append(escapeWifi(requireNotBlank(password, "field.password"))).append(';');
        }
        return sb.append(';').toString();
    }

    /**
     * SEPA credit transfer (GiroCode) that banking apps read.
     *
     * @param bic    may be blank
     * @param amount euros with a comma or a point before the cents, no thousands separators
     * @throws IllegalArgumentException naming everything that is wrong, one problem per line
     */
    static String giro(String beneficiary, String iban, String bic, String amount, String remittance) {
        GiroCode giroCode = new GiroCode(beneficiary, iban, bic, parseAmount(amount), remittance);
        Set<GiroCode.Problem> problems = giroCode.problems();
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(problems.stream()
                    .map(problem -> Messages.get("error.giro." + problem.name()))
                    .collect(Collectors.joining("\n")));
        }
        return giroCode.payload();
    }

    /** Anything that is not clearly an amount becomes zero, which {@link GiroCode} reports as invalid. */
    private static BigDecimal parseAmount(String amount) {
        String value = amount.replace("€", "").strip();
        return AMOUNT.matcher(value).matches() ? new BigDecimal(value.replace(',', '.')) : BigDecimal.ZERO;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String escapeWifi(String value) {
        return value.replaceAll("([\\\\;,:\"])", "\\\\$1");
    }

    private static String requireNotBlank(String value, String labelKey) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(Messages.get("error.blank", Messages.get(labelKey)));
        }
        return value;
    }
}
