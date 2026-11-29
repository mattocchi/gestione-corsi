package it.attocchi.views.banda;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Link wa.me che aprono WhatsApp con un messaggio già scritto, verso un numero o da scegliere tra i contatti. */
public final class WhatsApp {

    private WhatsApp() {
    }

    /**
     * Link per mandare {@code testo} al numero (prefisso italiano aggiunto ai cellulari senza prefisso); senza numero
     * WhatsApp chiede a chi mandarlo.
     */
    public static String link(String telefono, String testo) {
        String numero = numero(telefono);
        return "https://wa.me/" + (numero == null ? "" : numero)
            + "?text=" + URLEncoder.encode(testo, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** Solo cifre con il prefisso internazionale (393331234567), o null se non è un numero. */
    static String numero(String telefono) {
        if (telefono == null) {
            return null;
        }
        String cifre = telefono.replaceAll("[^0-9]", "");
        if (telefono.strip().startsWith("00")) {
            cifre = cifre.substring(2);
        } else if (!telefono.strip().startsWith("+") && cifre.length() == 10 && cifre.startsWith("3")) {
            cifre = "39" + cifre;
        }
        return cifre.length() < 8 ? null : cifre;
    }
}
