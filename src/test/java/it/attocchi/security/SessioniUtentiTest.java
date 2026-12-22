package it.attocchi.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Chiusura delle sessioni di un utente (cambio di username) sul filtro reale di Spring Security. */
@SpringBootTest
class SessioniUtentiTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private SessioniUtenti sessioniUtenti;
    @Autowired
    private org.springframework.security.core.session.SessionRegistry sessionRegistry;
    @Autowired
    private it.attocchi.service.UserService userService;
    @Autowired
    private it.attocchi.repository.UserRepository userRepository;

    private MockMvc mvc;

    @BeforeEach
    void prepara() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void sessioneChiusa_siTornaAllAccesso() throws Exception {
        MockHttpSession sessione = (MockHttpSession) mvc.perform(post("/login")
                .param("username", "insegnante2").param("password", "insegnante2").with(csrf()))
            .andReturn().getRequest().getSession();
        // Ancora dentro: una pagina protetta non rimanda all'accesso
        String prima = mvc.perform(get("/corsi").session(sessione)).andReturn().getResponse().getRedirectedUrl();
        assertNotEquals("/login", prima);

        assertEquals(0, sessioniUtenti.chiudi(List.of("nessuno")));
        assertEquals(1, sessioniUtenti.chiudi(List.of("insegnante2")));
        // Sessione chiusa: Vaadin lascia proseguire la richiesta senza login, quindi la pagina protetta porta all'accesso
        String dopo = mvc.perform(get("/corsi").session(sessione)).andReturn().getResponse().getRedirectedUrl();
        assertNotNull(dopo);
        assertTrue(dopo.endsWith("/login"), dopo);
    }

    @Test
    void disattivatoOConUnRuoloInMeno_sessioniChiuseDopoIlSalvataggio() {
        it.attocchi.entity.User user = new it.attocchi.entity.User("sessione.prova", "x", "Sessione", "Prova", null);
        user.getRoles().addAll(java.util.Set.of("GENITORE", "ALLIEVO"));
        it.attocchi.entity.User salvato = userRepository.save(user);
        try {
            // Un ruolo in più non chiude nulla
            apri("s1");
            it.attocchi.entity.User dati = userRepository.findById(salvato.getId()).orElseThrow();
            dati.getRoles().add("MUSICISTA");
            userService.aggiornaDaGestione(dati, null);
            assertFalse(sessionRegistry.getSessionInformation("s1").isExpired());

            // Un ruolo tolto sì
            dati.getRoles().remove("ALLIEVO");
            userService.aggiornaDaGestione(dati, null);
            assertTrue(sessionRegistry.getSessionInformation("s1").isExpired());

            // Disattivato: anche
            apri("s2");
            dati.setEnabled(false);
            userService.aggiornaDaGestione(dati, null);
            assertTrue(sessionRegistry.getSessionInformation("s2").isExpired());
        } finally {
            sessionRegistry.removeSessionInformation("s1");
            sessionRegistry.removeSessionInformation("s2");
            userRepository.deleteById(salvato.getId());
        }
    }

    private void apri(String id) {
        sessionRegistry.registerNewSession(id, org.springframework.security.core.userdetails.User
            .withUsername("sessione.prova").password("x").roles("GENITORE").build());
    }
}
