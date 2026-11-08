package it.attocchi.views.admin;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParam;
import com.vaadin.flow.router.RouteParameters;
import it.attocchi.entity.AnnoScolastico;
import it.attocchi.entity.Insegnante;
import it.attocchi.security.SecurityService;
import it.attocchi.service.BilancioService;
import it.attocchi.service.InsegnanteService;
import it.attocchi.service.RimborsoService;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.MainLayout;
import it.attocchi.views.Schede;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pagina dei rimborsi di un insegnante in un anno scolastico, con le schede "Rimborsi" ({@link RimborsiInsegnante})
 * e "Bilancio" ({@link BilancioInsegnante}); aperta da {@link RimborsiView}, al posto dei vecchi popup. Indirizzo
 * {@code rimborsi/<insegnante>?anno=2026/2027&scheda=bilancio} (senza anno quello corrente); "Torna ai rimborsi"
 * riapre l'elenco con i filtri di prima e l'insegnante evidenziato.
 */
@Route(value = "rimborsi/:" + RimborsiInsegnanteView.PARAMETRO_INSEGNANTE + "([0-9]+)", layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class RimborsiInsegnanteView extends VerticalLayout implements BeforeEnterObserver, HasDynamicTitle {

    static final String PARAMETRO_INSEGNANTE = "insegnante";
    static final String PARAMETRO_SCHEDA = "scheda";

    /** Schede della pagina. */
    public enum Scheda {
        RIMBORSI("Rimborsi"),
        BILANCIO("Bilancio");

        private final String etichetta;

        Scheda(String etichetta) {
            this.etichetta = etichetta;
        }

        public String getEtichetta() {
            return etichetta;
        }
    }

    private final RimborsoService rimborsoService;
    private final BilancioService bilancioService;
    private final InsegnanteService insegnanteService;
    private final boolean puoEliminare;
    private final H2 titolo = new H2();
    private final Span sottotitolo = new Span();
    private final Schede<Scheda> schede = new Schede<>("Rimborsi o bilancio", List.of(Scheda.values()),
        Scheda::getEtichetta, null);
    private final Div contenuto = new Div();
    private Insegnante insegnante;
    private String anno;
    private Scheda scheda = Scheda.RIMBORSI;

    public RimborsiInsegnanteView(RimborsoService rimborsoService, BilancioService bilancioService,
                                  InsegnanteService insegnanteService, SecurityService securityService) {
        this.rimborsoService = rimborsoService;
        this.bilancioService = bilancioService;
        this.insegnanteService = insegnanteService;
        this.puoEliminare = securityService.hasRole("ADMIN");

        Button indietro = new Button("Torna ai rimborsi", VaadinIcon.ARROW_LEFT.create(),
            e -> FiltriIndirizzo.torna(RimborsiView.class, insegnante != null ? insegnante.getId() : null));
        indietro.addThemeVariants(ButtonVariant.TERTIARY);
        indietro.addClassNames("self-start");
        titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
        sottotitolo.addClassNames(Stili.TESTO_SECONDARIO);
        // L'altra scheda è un altro indirizzo: Indietro del browser e ricarica la riaprono
        schede.addValueChangeListener(e -> {
            if (e.isFromClient() && insegnante != null) {
                apri(insegnante.getId(), anno, e.getValue());
            }
        });
        contenuto.addClassNames("w-full");
        add(indietro, titolo, sottotitolo, schede, contenuto);
    }

    /** Apre la pagina dei rimborsi dell'insegnante nell'anno scolastico indicato, sulla scheda indicata. */
    public static void apri(Long insegnanteId, String anno, Scheda scheda) {
        Map<String, List<String>> parametri = new LinkedHashMap<>();
        if (anno != null) {
            parametri.put(ViewSupport.PARAMETRO_ANNO, List.of(anno));
        }
        if (scheda == Scheda.BILANCIO) {
            parametri.put(PARAMETRO_SCHEDA, List.of("bilancio"));
        }
        UI.getCurrentOrThrow().navigate(RimborsiInsegnanteView.class,
            new RouteParameters(new RouteParam(PARAMETRO_INSEGNANTE, insegnanteId.toString())), new QueryParameters(parametri));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Long id = event.getRouteParameters().getLong(PARAMETRO_INSEGNANTE).orElse(null);
        insegnante = id != null ? insegnanteService.findById(id).orElse(null) : null;
        if (insegnante == null) {
            Notification.show("Insegnante non trovato");
            event.forwardTo(RimborsiView.class);
            return;
        }
        QueryParameters parametri = event.getLocation().getQueryParameters();
        anno = parametri.getSingleParameter(ViewSupport.PARAMETRO_ANNO).orElse(AnnoScolastico.di(LocalDate.now()));
        scheda = parametri.getSingleParameter(PARAMETRO_SCHEDA).filter("bilancio"::equals).isPresent()
            ? Scheda.BILANCIO : Scheda.RIMBORSI;
        titolo.setText(insegnante.getNomeCompleto());
        sottotitolo.setText("Anno scolastico " + anno);
        schede.setValue(scheda);
        contenuto.removeAll();
        contenuto.add(scheda == Scheda.BILANCIO
            ? new BilancioInsegnante(bilancioService.bilancio(insegnante.getId(), anno))
            : new RimborsiInsegnante(rimborsoService, bilancioService, insegnante, anno, puoEliminare));
    }

    @Override
    public String getPageTitle() {
        return (scheda == Scheda.BILANCIO ? "Bilancio" : "Rimborsi") + (insegnante != null ? " " + insegnante.getNomeCompleto() : "");
    }
}
