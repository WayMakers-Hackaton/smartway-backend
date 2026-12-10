package br.com.smartway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = SmartWayApplication.class)
@AutoConfigureMockMvc
@Transactional
class SmartWayApiTest {
    @Autowired
    MockMvc api;

    @Test
    void mostraRotasEStatusConformePerfil() throws Exception {
        api.perform(get("/api/destinos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Praça Central"));
        api.perform(get("/api/rotas").param("origem", "Terminal").param("destino", "Praça Central")
                        .param("evitar", "DEGRAU,SEM_RAMPA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].resumo.totalMetros").value(325))
                .andExpect(jsonPath("$[0].trechos[0].status").value("BARREIRA"))
                .andExpect(jsonPath("$[0].trechos[2].status").value("SEM_INFORMACAO"))
                .andExpect(jsonPath("$[1].trechos[0].status").value("DESATUALIZADO"))
                .andExpect(jsonPath("$[1].trechos[1].status").value("ACESSIVEL"));
    }

    @Test
    void registraNovaObservacaoEPreservaHistorico() throws Exception {
        api.perform(post("/api/trechos/2/observacoes").contentType("application/json").content("""
                {"piso":"REGULAR","temDegrau":false,"temRampa":true,"bloqueado":false,
                 "descricao":"  Rampa instalada  ","observadoEm":"1900-01-01","email":"teste@exemplo.com"}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descricao").value("Rampa instalada"))
                .andExpect(jsonPath("$.email").doesNotExist());
        api.perform(get("/api/trechos/2/observacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].temRampa").value(true))
                .andExpect(jsonPath("$[1].temRampa").value(false));
        api.perform(get("/api/trechos").param("evitar", "DEGRAU,SEM_RAMPA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].status").value("ACESSIVEL"));
    }

    @Test
    void rejeitaDadosInvalidos() throws Exception {
        api.perform(post("/api/trechos/2/observacoes").contentType("application/json").content("""
                {"piso":"REGULAR","temDegrau":false,"temRampa":"true","bloqueado":false}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value("temRampa"));
        api.perform(get("/api/trechos").param("evitar", "ESCADA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campo").value("evitar"));
        api.perform(get("/api/trechos/999/observacoes"))
                .andExpect(status().isNotFound());
    }

    @Test
    void readinessDeveRetornarStatusUpQuandoBancoEstiverDisponivel()
            throws Exception {

        api.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
