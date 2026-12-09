package br.com.smartway;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static br.com.smartway.Acessibilidade.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AcessibilidadeTest {
    private final LocalDate hoje = LocalDate.of(2026, 12, 8);

    @Test
    void calculaStatusELimiteDeValidade() {
        assertEquals(Status.SEM_INFORMACAO, avaliar(null, Set.of(), hoje, 60).status());
        assertEquals(Status.ACESSIVEL, avaliar(observacao(60), Set.of(), hoje, 60).status());
        assertEquals(Status.DESATUALIZADO, avaliar(observacao(61), Set.of(Obstaculo.DEGRAU), hoje, 60).status());
        var barreira = avaliar(observacao(60), Set.of(Obstaculo.values()), hoje, 60);
        assertEquals(Status.BARREIRA, barreira.status());
        assertEquals(Set.of(Obstaculo.values()), Set.copyOf(barreira.motivos()));
    }

    private Observacao observacao(int idade) {
        return new Observacao(1, 1, hoje.minusDays(idade).atStartOfDay().atOffset(ZoneOffset.ofHours(-3)),
                Piso.SEM_CALCADA, true, false, true, null);
    }
}
