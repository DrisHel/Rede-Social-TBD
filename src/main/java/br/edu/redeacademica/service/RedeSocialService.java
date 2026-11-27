package br.edu.redeacademica.service;

import br.edu.redeacademica.dao.CassandraDAO;
import br.edu.redeacademica.dao.Neo4jDAO;
import br.edu.redeacademica.model.Estudante;
import br.edu.redeacademica.model.Publicacao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Regras de negócio e integração entre Neo4j e Cassandra. */
public class RedeSocialService {
    private final Neo4jDAO neo4j;
    private final CassandraDAO cassandra;

    public RedeSocialService(Neo4jDAO neo4j, CassandraDAO cassandra) {
        this.neo4j = neo4j; this.cassandra = cassandra;
    }

    public void cadastrarEstudante(Estudante novo) {
        validarNovoEstudante(novo);
        neo4j.cadastrarEstudante(novo);
    }

    public void estabelecerAmizade(String id1, String id2) {
        if (id1.equals(id2)) throw new IllegalArgumentException("Não é permitido criar amizade consigo mesmo.");
        if (neo4j.buscarEstudante(id1).isEmpty())
            throw new IllegalArgumentException("O primeiro estudante informado não está cadastrado.");
        if (neo4j.buscarEstudante(id2).isEmpty())
            throw new IllegalArgumentException("O segundo estudante informado não está cadastrado.");
        neo4j.estabelecerAmizade(id1, id2);
    }

    private void validarNovoEstudante(Estudante novo) {
        if (neo4j.buscarEstudante(novo.getId()).isPresent())
            throw new IllegalArgumentException("Já existe um estudante com esse identificador.");
    }

    public Publicacao publicar(String estudanteId, String conteudo) {
        if (neo4j.buscarEstudante(estudanteId).isEmpty())
            throw new IllegalArgumentException("Somente estudantes cadastrados podem publicar.");
        if (conteudo == null || conteudo.isBlank()) throw new IllegalArgumentException("O conteúdo não pode ficar vazio.");
        return cassandra.salvar(estudanteId, conteudo.trim());
    }

    public Optional<Estudante> estudante(String id) { return neo4j.buscarEstudante(id); }
    public List<Estudante> amigos(String id) {
        validarEstudante(id);
        return neo4j.listarAmigos(id);
    }

    public List<Publicacao> publicacoesDosAmigos(String id) {
        validarEstudante(id);
        List<Estudante> amigos = neo4j.listarAmigos(id);
        List<Publicacao> resultado = new ArrayList<>();
        for (Estudante amigo : amigos) {
            for (Publicacao p : cassandra.listarPorEstudante(amigo.getId())) {
                resultado.add(new Publicacao(p.getId(), p.getEstudanteId(), amigo.getNome(), p.getConteudo(), p.getDataHora()));
            }
        }
        resultado.sort(Comparator.comparing(Publicacao::getDataHora).reversed());
        return resultado;
    }

    public Relatorio atividade(String id) {
        Estudante estudante = validarEstudante(id);
        long quantidadeAmigos = neo4j.contarAmigos(id);
        long quantidadePublicacoes = cassandra.contarPorEstudante(id);
        Publicacao recente = cassandra.buscarMaisRecente(id);
        if (recente != null) recente = new Publicacao(recente.getId(), id, estudante.getNome(), recente.getConteudo(), recente.getDataHora());
        return new Relatorio(estudante, quantidadeAmigos, quantidadePublicacoes, recente);
    }

    private Estudante validarEstudante(String id) {
        return neo4j.buscarEstudante(id).orElseThrow(() -> new IllegalArgumentException("Estudante não encontrado."));
    }

    public record Relatorio(Estudante estudante, long quantidadeAmigos, long quantidadePublicacoes, Publicacao maisRecente) {}
}
