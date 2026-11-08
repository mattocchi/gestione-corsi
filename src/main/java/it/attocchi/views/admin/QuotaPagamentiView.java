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
import it.attocchi.entity.Allievo;
import it.attocchi.entity.Corso;
import it.attocchi.service.AllievoService;
import it.attocchi.service.CorsoService;
import it.attocchi.service.PagamentoService;
import it.attocchi.views.ElencoPagamenti;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.MainLayout;
import it.attocchi.views.Stili;
import jakarta.annotation.security.RolesAllowed;

/**
 * Pagina "Quota e pagamenti" di un partecipante ({@link QuotaPagamenti}), al posto del vecchio popup. Indirizzo
 * {@code pagamenti/<corso>/<allievo>}, con {@code ?da=corso} se aperta dagli Iscritti del corso: "Torna" riporta da
 * dove si è venuti (Pagamenti con i filtri di prima, o la scheda Iscritti del corso), sulla riga del partecipante.
 */
@Route(value = "pagamenti/:" + QuotaPagamentiView.PARAMETRO_CORSO + "([0-9]+)/:" + QuotaPagamentiView.PARAMETRO_ALLIEVO
    + "([0-9]+)", layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class QuotaPagamentiView extends VerticalLayout implements BeforeEnterObserver, HasDynamicTitle {

    static final String PARAMETRO_CORSO = "corso";
    static final String PARAMETRO_ALLIEVO = "allievo";
    /** Parametro {@value}: {@code corso} se la pagina è stata aperta dagli Iscritti del corso. */
    static final String PARAMETRO_DA = "da";
    private static final String DA_CORSO = "corso";

    private final PagamentoService pagamentoService;
    private final CorsoService corsoService;
    private final AllievoService allievoService;
    private final Button indietro = new Button(VaadinIcon.ARROW_LEFT.create());
    private final H2 titolo = new H2();
    private final Span sottotitolo = new Span();
    private final Div contenuto = new Div();
    private Corso corso;
    private Allievo allievo;
    private boolean dalCorso;

    public QuotaPagamentiView(PagamentoService pagamentoService, CorsoService corsoService, AllievoService allievoService) {
        this.pagamentoService = pagamentoService;
        this.corsoService = corsoService;
        this.allievoService = allievoService;
        indietro.addThemeVariants(ButtonVariant.TERTIARY);
        indietro.addClassNames("self-start");
        indietro.addClickListener(e -> torna());
        titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
        sottotitolo.addClassNames(Stili.TESTO_SECONDARIO);
        contenuto.addClassNames("w-full");
        add(indietro, titolo, sottotitolo, contenuto);
    }

    /** Apre la pagina del partecipante; {@code dalCorso} se si arriva dagli Iscritti del corso. */
    public static void apri(Long corsoId, Long allievoId, boolean dalCorso) {
        UI.getCurrentOrThrow().navigate(QuotaPagamentiView.class,
            new RouteParameters(new RouteParam(PARAMETRO_CORSO, corsoId.toString()),
                new RouteParam(PARAMETRO_ALLIEVO, allievoId.toString())),
            dalCorso ? QueryParameters.of(PARAMETRO_DA, DA_CORSO) : QueryParameters.empty());
    }

    private void torna() {
        if (dalCorso) {
            CorsoView.apriIscritti(corso.getId(), allievo.getId());
        } else {
            FiltriIndirizzo.torna(GestionePagamentiView.class, ElencoPagamenti.chiave(corso.getId(), allievo.getId()));
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Long corsoId = event.getRouteParameters().getLong(PARAMETRO_CORSO).orElse(null);
        Long allievoId = event.getRouteParameters().getLong(PARAMETRO_ALLIEVO).orElse(null);
        corso = corsoId != null ? corsoService.findById(corsoId) : null;
        allievo = allievoId != null ? allievoService.findById(allievoId) : null;
        if (corso == null || allievo == null || !iscritto(corsoId, allievoId)) {
            Notification.show("Partecipante non trovato");
            event.forwardTo(GestionePagamentiView.class);
            return;
        }
        dalCorso = event.getLocation().getQueryParameters().getSingleParameter(PARAMETRO_DA).filter(DA_CORSO::equals).isPresent();
        indietro.setText(dalCorso ? "Torna agli iscritti" : "Torna ai pagamenti");
        titolo.setText(allievo.getNomeCompleto());
        sottotitolo.setText("Quota e pagamenti · " + corso.getNome()
            + (corso.getAnnoScolastico() != null ? " · " + corso.getAnnoScolastico() : ""));
        contenuto.removeAll();
        contenuto.add(new QuotaPagamenti(pagamentoService, corso, allievo));
    }

    private boolean iscritto(Long corsoId, Long allievoId) {
        try {
            pagamentoService.findIscrizione(corsoId, allievoId);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    @Override
    public String getPageTitle() {
        return "Quota e pagamenti" + (allievo != null ? " " + allievo.getNomeCompleto() : "");
    }
}
