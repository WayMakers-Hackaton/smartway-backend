package br.com.smartway;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

final class Acessibilidade {
    enum Piso { REGULAR, IRREGULAR, SEM_CALCADA }
    enum Obstaculo { DEGRAU, BLOQUEIO, SEM_RAMPA, PISO_IRREGULAR }
    enum Status { ACESSIVEL, BARREIRA, DESATUALIZADO, SEM_INFORMACAO }

    record Observacao(long id, long trechoId, OffsetDateTime observadoEm, Piso piso,
                      boolean temDegrau, boolean temRampa, boolean bloqueado, String descricao) {}

    record Avaliacao(Status status, List<Obstaculo> motivos) {}

    static Avaliacao avaliar(Observacao observacao, Set<Obstaculo> evitar,
                             LocalDate hoje, int diasDesatualizado) {
        if (observacao == null) {
            return new Avaliacao(Status.SEM_INFORMACAO, List.of());
        }
        if (observacao.observadoEm().toLocalDate().plusDays(diasDesatualizado).isBefore(hoje)) {
            return new Avaliacao(Status.DESATUALIZADO, List.of());
        }

        List<Obstaculo> motivos = evitar.stream().sorted()
                .filter(obstaculo -> switch (obstaculo) {
                    case DEGRAU -> observacao.temDegrau();
                    case BLOQUEIO -> observacao.bloqueado();
                    case SEM_RAMPA -> !observacao.temRampa();
                    case PISO_IRREGULAR -> observacao.piso() != Piso.REGULAR;
                })
                .toList();
        Status status = motivos.isEmpty() ? Status.ACESSIVEL : Status.BARREIRA;
        return new Avaliacao(status, motivos);
    }
}
