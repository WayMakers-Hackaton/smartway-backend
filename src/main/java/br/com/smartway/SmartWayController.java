package br.com.smartway;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static br.com.smartway.Acessibilidade.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "${smartway.frontend-origin}")
class SmartWayController {
    record TrechoAvaliado(long id, String nome, JsonNode coordenadas, int comprimentoM,
                          Status status, List<Obstaculo> motivos, Observacao ultimaObservacao) {}
    record Resumo(long totalMetros, Map<Status, Integer> porStatus) {}
    record RotaAvaliada(long id, String nome, String origem, String destino,
                        List<TrechoAvaliado> trechos, Resumo resumo) {}
    record Erro(String erro, String campo) {}

    private final SmartWayRepository repositorio;
    private final Clock relogio;
    private final int diasDesatualizado;

    SmartWayController(SmartWayRepository repositorio, Clock relogio,
                       @Value("${smartway.status.dias-desatualizado}") int diasDesatualizado) {
        this.repositorio = repositorio;
        this.relogio = relogio;
        this.diasDesatualizado = diasDesatualizado;
    }

    @GetMapping("/destinos")
    List<String> destinos() {
        return repositorio.destinos();
    }

    @GetMapping("/rotas")
    List<RotaAvaliada> rotas(@RequestParam(defaultValue = "") String origem,
                             @RequestParam(defaultValue = "") String destino,
                             @RequestParam(defaultValue = "") String evitar) {
        if (origem.isBlank()) {
            throw invalido("Informe a origem.", "origem");
        }
        if (destino.isBlank()) {
            throw invalido("Informe o destino.", "destino");
        }
        Set<Obstaculo> perfil = lerPerfil(evitar);
        LocalDate hoje = LocalDate.now(relogio);
        return repositorio.rotas(origem.strip(), destino.strip()).stream().map(rota -> {
            List<TrechoAvaliado> trechos = repositorio.trechosDaRota(rota.id()).stream()
                    .map(trecho -> avaliarTrecho(trecho, perfil, hoje)).toList();
            Map<Status, Integer> contagem = new EnumMap<>(Status.class);
            for (Status status : Status.values()) {
                contagem.put(status, 0);
            }
            for (TrechoAvaliado trecho : trechos) {
                contagem.merge(trecho.status(), 1, Integer::sum);
            }
            long metros = trechos.stream().mapToLong(TrechoAvaliado::comprimentoM).sum();
            return new RotaAvaliada(rota.id(), rota.nome(), rota.origem(), rota.destino(),
                    trechos, new Resumo(metros, contagem));
        }).toList();
    }

    @GetMapping("/trechos")
    List<TrechoAvaliado> trechos(@RequestParam(defaultValue = "") String evitar) {
        Set<Obstaculo> perfil = lerPerfil(evitar);
        LocalDate hoje = LocalDate.now(relogio);
        return repositorio.trechos().stream().map(trecho -> avaliarTrecho(trecho, perfil, hoje)).toList();
    }

    @GetMapping("/trechos/{id}/observacoes")
    List<Observacao> historico(@PathVariable long id) {
        verificarTrecho(id);
        return repositorio.historico(id);
    }

    @PostMapping("/trechos/{id}/observacoes")
    @ResponseStatus(HttpStatus.CREATED)
    Observacao registrar(@PathVariable long id, @RequestBody JsonNode dados) {
        verificarTrecho(id);
        if (!dados.isObject()) {
            throw invalido("Envie um objeto JSON.", "corpo");
        }
        Piso piso = lerPiso(dados.path("piso"));
        boolean temDegrau = lerBooleano(dados, "temDegrau");
        boolean temRampa = lerBooleano(dados, "temRampa");
        boolean bloqueado = lerBooleano(dados, "bloqueado");
        String descricao = lerDescricao(dados.path("descricao"));
        return repositorio.salvar(new Observacao(0, id, OffsetDateTime.now(relogio),
                piso, temDegrau, temRampa, bloqueado, descricao));
    }

    private TrechoAvaliado avaliarTrecho(SmartWayRepository.Trecho trecho, Set<Obstaculo> perfil,
                                         LocalDate hoje) {
        Observacao ultima = repositorio.ultimaObservacao(trecho.id());
        Avaliacao avaliacao = avaliar(ultima, perfil, hoje, diasDesatualizado);
        return new TrechoAvaliado(trecho.id(), trecho.nome(), trecho.coordenadas(), trecho.comprimentoM(),
                avaliacao.status(), avaliacao.motivos(), ultima);
    }

    private void verificarTrecho(long id) {
        if (!repositorio.existeTrecho(id)) {
            throw new ErroApi(HttpStatus.NOT_FOUND, "Trecho não encontrado.", "id");
        }
    }

    private static Set<Obstaculo> lerPerfil(String evitar) {
        Set<Obstaculo> perfil = EnumSet.noneOf(Obstaculo.class);
        if (!evitar.isBlank()) {
            for (String valor : evitar.split(",", -1)) {
                try {
                    perfil.add(Obstaculo.valueOf(valor.strip()));
                } catch (IllegalArgumentException ex) {
                    throw invalido("Opção de acessibilidade inválida.", "evitar");
                }
            }
        }
        return perfil;
    }

    private static Piso lerPiso(JsonNode valor) {
        if (valor.isTextual()) {
            try {
                return Piso.valueOf(valor.textValue());
            } catch (IllegalArgumentException ex) {
                throw invalido("Use REGULAR, IRREGULAR ou SEM_CALCADA.", "piso");
            }
        }
        throw invalido("Informe o piso como REGULAR, IRREGULAR ou SEM_CALCADA.", "piso");
    }

    private static boolean lerBooleano(JsonNode dados, String campo) {
        JsonNode valor = dados.path(campo);
        if (!valor.isBoolean()) {
            throw invalido("Informe true ou false.", campo);
        }
        return valor.booleanValue();
    }

    private static String lerDescricao(JsonNode valor) {
        if (valor.isMissingNode() || valor.isNull()) {
            return null;
        }
        if (!valor.isTextual()) {
            throw invalido("Informe a descrição como texto.", "descricao");
        }
        String descricao = valor.textValue().strip();
        if (descricao.length() > 280) {
            throw invalido("A descrição pode ter até 280 caracteres.", "descricao");
        }
        return descricao.isEmpty() ? null : descricao;
    }

    private static ErroApi invalido(String mensagem, String campo) {
        return new ErroApi(HttpStatus.BAD_REQUEST, mensagem, campo);
    }

    @ExceptionHandler(ErroApi.class)
    ResponseEntity<Erro> responderErro(ErroApi erro) {
        return ResponseEntity.status(erro.status).body(new Erro(erro.getMessage(), erro.campo));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Erro> responderJsonInvalido() {
        return responderErro(invalido("Envie um corpo JSON válido.", "corpo"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Erro> responderParametroInvalido(MethodArgumentTypeMismatchException erro) {
        return responderErro(invalido("Valor inválido.", erro.getName()));
    }

    private static class ErroApi extends RuntimeException {
        private final HttpStatus status;
        private final String campo;

        ErroApi(HttpStatus status, String mensagem, String campo) {
            super(mensagem);
            this.status = status;
            this.campo = campo;
        }
    }
}
