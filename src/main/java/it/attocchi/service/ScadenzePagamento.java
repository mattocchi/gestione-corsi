package it.attocchi.service;

import it.attocchi.entity.AnnoScolastico;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Scadenze di pagamento scritte nella conferma di iscrizione: saldo o prima rata e seconda rata. Valgono quelle del
 * corso, altrimenti quelle del suo anno scolastico, altrimenti le standard (30 novembre e 31 gennaio dell'anno
 * scolastico). Le date sono {@code null} solo per le standard di un corso senza anno scolastico valido.
 */
public record ScadenzePagamento(LocalDate primaRata, LocalDate secondaRata, Origine origine) {

    /** Da dove vengono le scadenze. */
    public enum Origine { CORSO, ANNO, STANDARD }

    private static final DateTimeFormatter GIORNO_MESE_ANNO = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ITALIAN);

    /** Scadenze standard dell'anno scolastico "2026/2027": 30 novembre 2026 e 31 gennaio 2027; date null senza anno valido. */
    public static ScadenzePagamento standard(String annoScolastico) {
        if (!AnnoScolastico.valido(annoScolastico)) {
            return new ScadenzePagamento(null, null, Origine.STANDARD);
        }
        int inizio = Integer.parseInt(annoScolastico.substring(0, 4));
        return new ScadenzePagamento(LocalDate.of(inizio, 11, 30), LocalDate.of(inizio + 1, 1, 31), Origine.STANDARD);
    }

    /**
     * Controllo delle scadenze impostate a mano: entrambe o nessuna, la seconda dopo la prima.
     *
     * @throws IllegalArgumentException se non sono valide
     */
    public static void verifica(LocalDate primaRata, LocalDate secondaRata) {
        if ((primaRata == null) != (secondaRata == null)) {
            throw new IllegalArgumentException("Indica entrambe le scadenze di pagamento, o nessuna per usare quelle predefinite");
        }
        if (primaRata != null && !secondaRata.isAfter(primaRata)) {
            throw new IllegalArgumentException("La scadenza della seconda rata deve essere dopo quella della prima");
        }
    }

    /**
     * Frase della conferma: "Il pagamento può avvenire in un'unica soluzione entro il 15 dicembre 2026 oppure in due
     * rate: la prima entro il 15 dicembre 2026 e la seconda entro il 28 febbraio 2027."
     */
    public String frase() {
        String prima = primaRata != null ? GIORNO_MESE_ANNO.format(primaRata) : "30 novembre";
        String seconda = secondaRata != null ? GIORNO_MESE_ANNO.format(secondaRata) : "31 gennaio";
        return "Il pagamento può avvenire in un'unica soluzione entro il " + prima + " oppure in due rate: la prima entro il "
            + prima + " e la seconda entro il " + seconda + ".";
    }

    /** Scadenze già passate a {@code oggi}, es. "30 novembre 2026"; vuoto se nessuna (o senza date). */
    public List<String> passate(LocalDate oggi) {
        List<String> passate = new ArrayList<>();
        if (primaRata != null && primaRata.isBefore(oggi)) {
            passate.add(GIORNO_MESE_ANNO.format(primaRata));
        }
        if (secondaRata != null && secondaRata.isBefore(oggi)) {
            passate.add(GIORNO_MESE_ANNO.format(secondaRata));
        }
        return passate;
    }
}
