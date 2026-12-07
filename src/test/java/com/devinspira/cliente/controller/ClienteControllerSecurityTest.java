package com.devinspira.cliente.controller;

import com.devinspira.cliente.config.SecurityConfig;
import com.devinspira.cliente.model.Cliente;
import com.devinspira.cliente.service.ClienteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClienteController.class)
@Import(SecurityConfig.class)
class ClienteControllerSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean ClienteService service;

    @Test
    void getCannotDelete() throws Exception {
        mvc.perform(get("/clientes/1/deletar")).andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    @Test
    void deletionWithoutCsrfIsRejected() throws Exception {
        mvc.perform(post("/clientes/1/deletar")).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void deletionWithInvalidCsrfIsRejected() throws Exception {
        mvc.perform(post("/clientes/1/deletar").with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void deletionWithValidCsrfCallsService() throws Exception {
        mvc.perform(post("/clientes/1/deletar").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clientes"));
        verify(service).deleteById(1L);
    }

    @Test
    void saveWithoutCsrfIsRejected() throws Exception {
        mvc.perform(post("/clientes").param("nome", "Synthetic").param("email", "test@example.invalid"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void invalidInputReturnsFormWithoutPersistence() throws Exception {
        mvc.perform(post("/clientes").with(csrf()).param("nome", " ").param("email", "invalid"))
                .andExpect(status().isOk())
                .andExpect(view().name("clientes/form"))
                .andExpect(model().attributeHasFieldErrors("cliente", "nome", "email"));
        verifyNoInteractions(service);
    }

    @Test
    void oversizedInputReturnsFormWithoutPersistence() throws Exception {
        mvc.perform(post("/clientes").with(csrf()).param("nome", "x".repeat(256))
                        .param("email", "test@example.invalid"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("cliente", "nome"));
        verifyNoInteractions(service);
    }

    @Test
    void validInputCallsServiceAndRedirects() throws Exception {
        mvc.perform(post("/clientes").with(csrf()).param("nome", "Synthetic").param("email", "test@example.invalid"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clientes"));
        verify(service).save(argThat(c -> "Synthetic".equals(c.getNome())
                && "test@example.invalid".equals(c.getEmail())));
    }

    @Test
    void listRendersPostDeletionFormWithCsrfToken() throws Exception {
        Cliente client = new Cliente();
        client.setId(1L);
        client.setNome("Synthetic");
        client.setEmail("test@example.invalid");
        when(service.findAll()).thenReturn(List.of(client));
        mvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/clientes/1/deletar\"")))
                .andExpect(content().string(containsString("method=\"post\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString("href=\"/clientes/1/deletar\""))));
    }

    @Test
    void newFormRendersCsrfToken() throws Exception {
        mvc.perform(get("/clientes/novo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }
}
