package it.attocchi.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.icon.VaadinIcon;

/**
 * Pulsante "Copia" che copia un testo (es. un link) negli appunti. La copia avviene nel browser durante il tocco, senza
 * passare dal server: Safari su iPhone rifiuta la scrittura negli appunti fuori dal gesto dell'utente. Con
 * {@code navigator.clipboard} (solo https e localhost) o, altrimenti, con la copia da un campo nascosto; per due secondi
 * il pulsante dice "Copiato" (o "Copia non riuscita").
 */
public final class CopiaTesto {

    /** Testo da copiare, letto dal browser al tocco. */
    static final String ATTRIBUTO = "data-copia";

    private static final String SCRIPT = """
        const b = this;
        if (b.__copiaTesto) { return; }
        b.__copiaTesto = true;
        const scrivi = (t) => {
          if (navigator.clipboard && window.isSecureContext) {
            return navigator.clipboard.writeText(t);
          }
          return new Promise((ok, ko) => {
            const a = document.createElement('textarea');
            a.value = t;
            a.setAttribute('readonly', '');
            a.style.position = 'fixed';
            a.style.opacity = '0';
            document.body.appendChild(a);
            a.select();
            try { document.execCommand('copy') ? ok() : ko(); } catch (e) { ko(e); } finally { a.remove(); }
          });
        };
        const mostra = (testo) => {
          const n = [...b.childNodes].find(x => x.nodeType === 3 && x.textContent.trim());
          if (!n) { return; }
          n.textContent = testo;
          clearTimeout(b.__copiaTimer);
          b.__copiaTimer = setTimeout(() => { n.textContent = 'Copia'; }, 2000);
        };
        b.addEventListener('click', () => {
          scrivi(b.getAttribute('data-copia')).then(() => mostra('Copiato'), () => mostra('Copia non riuscita'));
        });
        """;

    private CopiaTesto() {
    }

    /** Pulsante "Copia" per il testo indicato. */
    public static Button pulsante(String testo) {
        Button copia = new Button("Copia", VaadinIcon.COPY_O.create());
        copia.getElement().setAttribute(ATTRIBUTO, testo);
        copia.setTooltipText("Copia il link negli appunti");
        copia.addAttachListener(e -> copia.getElement().executeJs(SCRIPT));
        return copia;
    }
}
