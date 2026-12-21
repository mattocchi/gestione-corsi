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
}
