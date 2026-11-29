package it.attocchi.views;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.repository.MusicistaRepository;
import it.attocchi.repository.UserRepository;
import it.attocchi.service.SezioneService;
import it.attocchi.views.admin.MusicistaView;
import it.attocchi.views.admin.MusicistiView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test browserless delle pagine della banda (musicisti, eventi). */
@SpringBootTest
class BandaViewTest extends SpringBrowserlessTest {

    @Autowired
    private SezioneService sezioneService;

    @Autowired
    private MusicistaRepository musicistaRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_creaUnMusicistaConSezioneEAssociatoQuestAnno() {
        Sezione oboi = sezioneService.salva(new Sezione("Oboi di prova", 1));
        try {
            navigate(MusicistiView.class);
            test(find(Button.class).withText("Nuovo musicista").single()).click();
            MusicistaView scheda = find(MusicistaView.class).single();
            test(find(TextField.class).from(scheda).withLabel("Nome").single()).setValue("Olga");
            test(find(TextField.class).from(scheda).withLabel("Cognome").single()).setValue("Oboeprova");
            Button salva = find(Button.class).from(scheda).withText("Salva").single();
            // Senza sezione principale si resta sulla scheda
            test(salva).click();
            assertInstanceOf(MusicistaView.class, getCurrentView());

            ComboBox<Sezione> principale = find(ComboBox.class).from(scheda).withLabel("Sezione principale").single();
            principale.setValue(oboi);
            test(salva).click();
            assertInstanceOf(MusicistiView.class, getCurrentView());

            Musicista salvato = musicistaRepository.findAll().stream()
                .filter(m -> "Oboeprova".equals(m.getUser().getCognome())).findFirst().orElseThrow();
            assertTrue(salvato.isAttivo());
            assertTrue(salvato.isAssociato(Year.now().getValue()));
            assertFalse(salvato.getUser().isEnabled());
            Grid<Musicista> grid = find(Grid.class).single();
            assertTrue(test(grid).size() >= 1);
        } finally {
            musicistaRepository.findAll().stream().filter(m -> "Oboeprova".equals(m.getUser().getCognome()))
                .forEach(m -> {
                    musicistaRepository.delete(m);
                    userRepository.deleteById(m.getUser().getId());
                });
            sezioneService.elimina(oboi.getId());
        }
    }
}
