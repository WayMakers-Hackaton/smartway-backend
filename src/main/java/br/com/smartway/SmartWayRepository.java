package br.com.smartway;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import static br.com.smartway.Acessibilidade.*;

@Repository
class SmartWayRepository {
    record Rota(long id, String nome, String origem, String destino) {}
    record Trecho(long id, String nome, JsonNode coordenadas, int comprimentoM) {}

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    SmartWayRepository(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    List<String> destinos() {
        return jdbc.queryForList("SELECT DISTINCT destino FROM rota ORDER BY destino", String.class);
    }

    List<Rota> rotas(String origem, String destino) {
        return jdbc.query("""
                SELECT id, nome, origem, destino FROM rota
                WHERE origem = ? AND destino = ? ORDER BY id
                """, (rs, row) -> new Rota(rs.getLong("id"), rs.getString("nome"),
                    rs.getString("origem"), rs.getString("destino")), origem, destino);
    }

    List<Trecho> trechos() {
        return jdbc.query("SELECT * FROM trecho ORDER BY id", this::lerTrecho);
    }

    List<Trecho> trechosDaRota(long rotaId) {
        return jdbc.query("""
                SELECT t.* FROM trecho t JOIN rota_trecho rt ON rt.trecho_id = t.id
                WHERE rt.rota_id = ? ORDER BY rt.ordem
                """, this::lerTrecho, rotaId);
    }

    boolean existeTrecho(long id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM trecho WHERE id = ?", Long.class, id) > 0;
    }

    List<Observacao> historico(long trechoId) {
        return jdbc.query("""
                SELECT * FROM observacao WHERE trecho_id = ? ORDER BY observado_em DESC, id DESC
                """, this::lerObservacao, trechoId);
    }

    Observacao ultimaObservacao(long trechoId) {
        return jdbc.query("""
                SELECT * FROM observacao WHERE trecho_id = ?
                ORDER BY observado_em DESC, id DESC LIMIT 1
                """, this::lerObservacao, trechoId).stream().findFirst().orElse(null);
    }

    @Transactional
    Observacao salvar(Observacao observacao) {
        var chave = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO observacao
                        (trecho_id, observado_em, piso, tem_degrau, tem_rampa, bloqueado, descricao)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            statement.setLong(1, observacao.trechoId());
            statement.setObject(2, observacao.observadoEm());
            statement.setString(3, observacao.piso().name());
            statement.setBoolean(4, observacao.temDegrau());
            statement.setBoolean(5, observacao.temRampa());
            statement.setBoolean(6, observacao.bloqueado());
            statement.setString(7, observacao.descricao());
            return statement;
        }, chave);
        return jdbc.queryForObject("SELECT * FROM observacao WHERE id = ?", this::lerObservacao,
                Objects.requireNonNull(chave.getKey()).longValue());
    }

    private Trecho lerTrecho(ResultSet rs, int row) throws SQLException {
        try {
            return new Trecho(rs.getLong("id"), rs.getString("nome"),
                    json.readTree(rs.getString("coordenadas")), rs.getInt("comprimento_m"));
        } catch (JsonProcessingException ex) {
            throw new SQLException("Coordenadas inválidas no banco.", ex);
        }
    }

    private Observacao lerObservacao(ResultSet rs, int row) throws SQLException {
        OffsetDateTime data = rs.getObject("observado_em", OffsetDateTime.class)
                .atZoneSameInstant(ZoneId.of("America/Sao_Paulo")).toOffsetDateTime();
        return new Observacao(rs.getLong("id"), rs.getLong("trecho_id"), data,
                Piso.valueOf(rs.getString("piso")), rs.getBoolean("tem_degrau"),
                rs.getBoolean("tem_rampa"), rs.getBoolean("bloqueado"), rs.getString("descricao"));
    }
}
