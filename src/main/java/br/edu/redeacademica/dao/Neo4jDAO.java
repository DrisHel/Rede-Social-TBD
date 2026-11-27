package br.edu.redeacademica.dao;

import br.edu.redeacademica.config.DatabaseConfig;
import br.edu.redeacademica.model.Estudante;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.neo4j.driver.TransactionContext;
import org.neo4j.driver.Values;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Persistência de estudantes e amizades no Neo4j (Cypher parametrizado). */
public class Neo4jDAO implements AutoCloseable {
    private final Driver driver;

    public Neo4jDAO() {
        driver = GraphDatabase.driver(DatabaseConfig.neo4jUri(),
                AuthTokens.basic(DatabaseConfig.neo4jUser(), DatabaseConfig.neo4jPassword()));
        driver.verifyConnectivity();
    }

    public void cadastrarEstudante(Estudante estudante) {
        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                tx.run("CREATE (e:Estudante {id: $id, nome: $nome, curso: $curso})",
                        Values.parameters("id", estudante.getId(), "nome", estudante.getNome(), "curso", estudante.getCurso()));
                return null;
            });
        }
    }

    public Optional<Estudante> buscarEstudante(String id) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                var result = tx.run("MATCH (e:Estudante {id: $id}) RETURN e.id AS id, e.nome AS nome, e.curso AS curso",
                        Values.parameters("id", id));
                if (!result.hasNext()) return Optional.empty();
                Record r = result.next();
                return Optional.of(new Estudante(r.get("id").asString(), r.get("nome").asString(), r.get("curso").asString()));
            });
        }
    }

    /** Armazena uma única aresta orientada em ordem canônica; consultas usam padrão não direcionado. */
    public void estabelecerAmizade(String id1, String id2) {
        if (id1.equals(id2)) throw new IllegalArgumentException("Um estudante não pode ser amigo de si próprio.");
        String primeiro = id1.compareTo(id2) < 0 ? id1 : id2;
        String segundo = id1.compareTo(id2) < 0 ? id2 : id1;
        try (Session session = driver.session()) {
            session.executeWrite(tx -> {
                var result = tx.run("MATCH (a:Estudante {id: $id1}), (b:Estudante {id: $id2}) " +
                                "MERGE (a)-[:AMIGO_DE]->(b) RETURN a.id AS a",
                        Values.parameters("id1", primeiro, "id2", segundo));
                if (!result.hasNext()) throw new IllegalArgumentException("O segundo estudante informado não está cadastrado.");
                return null;
            });
        }
    }

    public List<Estudante> listarAmigos(String id) {
        List<Estudante> amigos = new ArrayList<>();
        try (Session session = driver.session()) {
            var result = session.run("MATCH (e:Estudante {id: $id})-[:AMIGO_DE]-(amigo:Estudante) " +
                            "RETURN DISTINCT amigo.id AS id, amigo.nome AS nome, amigo.curso AS curso ORDER BY amigo.nome",
                    Values.parameters("id", id));
            while (result.hasNext()) {
                Record r = result.next();
                amigos.add(new Estudante(r.get("id").asString(), r.get("nome").asString(), r.get("curso").asString()));
            }
        }
        return amigos;
    }

    public long contarAmigos(String id) {
        try (Session session = driver.session()) {
            return session.executeRead(tx -> tx.run(
                    "MATCH (e:Estudante {id: $id})-[:AMIGO_DE]-(amigo:Estudante) RETURN count(DISTINCT amigo) AS total",
                    Values.parameters("id", id)).single().get("total").asLong());
        }
    }

    @Override public void close() { driver.close(); }
}
