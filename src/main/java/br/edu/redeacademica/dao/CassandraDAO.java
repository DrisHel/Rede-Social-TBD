package br.edu.redeacademica.dao;

import br.edu.redeacademica.config.DatabaseConfig;
import br.edu.redeacademica.model.Publicacao;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Persistência de publicações no Cassandra usando CQL e prepared statements. */
public class CassandraDAO implements AutoCloseable {
    private final CqlSession session;
    private final PreparedStatement insert;
    private final PreparedStatement selectByStudent;
    private final PreparedStatement selectLatest;
    private final PreparedStatement countByStudent;

    public CassandraDAO() {
        session = CqlSession.builder()
                .addContactPoint(new InetSocketAddress(DatabaseConfig.cassandraHost(), DatabaseConfig.cassandraPort()))
                .withLocalDatacenter(DatabaseConfig.cassandraDatacenter())
                .withKeyspace(DatabaseConfig.cassandraKeyspace())
                .build();
        insert = session.prepare("INSERT INTO publicacoes (estudante_id, data_hora, publicacao_id, conteudo) VALUES (?, ?, ?, ?)");
        selectByStudent = session.prepare("SELECT estudante_id, data_hora, publicacao_id, conteudo FROM publicacoes WHERE estudante_id = ?");
        selectLatest = session.prepare("SELECT estudante_id, data_hora, publicacao_id, conteudo FROM publicacoes WHERE estudante_id = ? LIMIT 1");
        countByStudent = session.prepare("SELECT COUNT(*) AS total FROM publicacoes WHERE estudante_id = ?");
    }

    public Publicacao salvar(String estudanteId, String conteudo) {
        UUID id = UUID.randomUUID();
        Instant agora = Instant.now();
        session.execute(insert.bind(estudanteId, agora, id, conteudo));
        return new Publicacao(id, estudanteId, null, conteudo, agora);
    }

    public List<Publicacao> listarPorEstudante(String estudanteId) {
        List<Publicacao> publicacoes = new ArrayList<>();
        for (Row row : session.execute(selectByStudent.bind(estudanteId))) publicacoes.add(mapear(row));
        return publicacoes;
    }

    public long contarPorEstudante(String estudanteId) {
        return session.execute(countByStudent.bind(estudanteId)).one().getLong("total");
    }

    public Publicacao buscarMaisRecente(String estudanteId) {
        Row row = session.execute(selectLatest.bind(estudanteId)).one();
        return row == null ? null : mapear(row);
    }

    private Publicacao mapear(Row row) {
        return new Publicacao(row.getUuid("publicacao_id"), row.getString("estudante_id"), null,
                row.getString("conteudo"), row.getInstant("data_hora"));
    }

    @Override public void close() { session.close(); }
}
