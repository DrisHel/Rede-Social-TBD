package br.edu.redeacademica.service;

import br.edu.redeacademica.dao.CassandraDAO;
import br.edu.redeacademica.dao.Neo4jDAO;
import br.edu.redeacademica.model.Estudante;
import br.edu.redeacademica.model.Publicacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RedeSocialServiceTest {
    private Neo4jDAO neo4j;
    private CassandraDAO cassandra;
    private RedeSocialService service;

    @BeforeEach
    void setUp() {
        neo4j = mock(Neo4jDAO.class);
        cassandra = mock(CassandraDAO.class);
        service = new RedeSocialService(neo4j, cassandra);
    }

    @Test
    void cadastraEstudanteQuandoIdentificadorAindaNaoExiste() {
        Estudante estudante = new Estudante("101", "Ana", "Computação");
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.empty());

        service.cadastrarEstudante(estudante);

        verify(neo4j).cadastrarEstudante(estudante);
        verifyNoInteractions(cassandra);
    }

    @Test
    void rejeitaCadastroComIdentificadorDuplicado() {
        Estudante estudante = new Estudante("101", "Ana", "Computação");
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(estudante));

        assertThrows(IllegalArgumentException.class, () -> service.cadastrarEstudante(estudante));

        verify(neo4j, never()).cadastrarEstudante(estudante);
        verifyNoInteractions(cassandra);
    }

    @Test
    void estabeleceAmizadeQuandoAmbosEstudantesExistem() {
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(new Estudante("101", "Ana", "Computação")));
        when(neo4j.buscarEstudante("202")).thenReturn(Optional.of(new Estudante("202", "Bia", "Matemática")));

        service.estabelecerAmizade("101", "202");

        verify(neo4j).estabelecerAmizade("101", "202");
    }

    @Test
    void rejeitaAmizadeConsigoMesmoSemConsultarBanco() {
        assertThrows(IllegalArgumentException.class, () -> service.estabelecerAmizade("101", "101"));

        verifyNoInteractions(neo4j, cassandra);
    }

    @Test
    void rejeitaAmizadeQuandoSegundoEstudanteNaoExiste() {
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(new Estudante("101", "Ana", "Computação")));
        when(neo4j.buscarEstudante("202")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.estabelecerAmizade("101", "202"));

        verify(neo4j, never()).estabelecerAmizade("101", "202");
    }

    @Test
    void publicaConteudoComEspacosRemovidos() {
        Estudante estudante = new Estudante("101", "Ana", "Computação");
        Publicacao publicacao = new Publicacao(UUID.randomUUID(), "101", null, "Olá", Instant.parse("2025-01-01T10:00:00Z"));
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(estudante));
        when(cassandra.salvar("101", "Olá")).thenReturn(publicacao);

        Publicacao resultado = service.publicar("101", "  Olá  ");

        assertSame(publicacao, resultado);
        verify(cassandra).salvar("101", "Olá");
    }

    @Test
    void naoPublicaSeEstudanteNaoExiste() {
        when(neo4j.buscarEstudante("404")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.publicar("404", "Olá"));

        verifyNoInteractions(cassandra);
    }

    @Test
    void naoPublicaConteudoEmBranco() {
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(new Estudante("101", "Ana", "Computação")));

        assertThrows(IllegalArgumentException.class, () -> service.publicar("101", "   "));

        verifyNoInteractions(cassandra);
    }

    @Test
    void ordenaPublicacoesDosAmigosEIncluiNomeDoAutor() {
        Estudante ana = new Estudante("101", "Ana", "Computação");
        Estudante bia = new Estudante("202", "Bia", "Matemática");
        Publicacao antiga = new Publicacao(UUID.randomUUID(), "202", null, "Antiga", Instant.parse("2025-01-01T10:00:00Z"));
        Publicacao recente = new Publicacao(UUID.randomUUID(), "202", null, "Recente", Instant.parse("2025-01-02T10:00:00Z"));
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(ana));
        when(neo4j.listarAmigos("101")).thenReturn(List.of(bia));
        when(cassandra.listarPorEstudante("202")).thenReturn(List.of(antiga, recente));

        List<Publicacao> resultado = service.publicacoesDosAmigos("101");

        assertEquals(List.of("Recente", "Antiga"), resultado.stream().map(Publicacao::getConteudo).toList());
        assertEquals("Bia", resultado.get(0).getNomeAutor());
    }

    @Test
    void consolidaRelatorioComDadosDosDoisBancos() {
        Estudante estudante = new Estudante("101", "Ana", "Computação");
        Publicacao recente = new Publicacao(UUID.randomUUID(), "101", null, "Última", Instant.parse("2025-01-02T10:00:00Z"));
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(estudante));
        when(neo4j.contarAmigos("101")).thenReturn(3L);
        when(cassandra.contarPorEstudante("101")).thenReturn(2L);
        when(cassandra.buscarMaisRecente("101")).thenReturn(recente);

        RedeSocialService.Relatorio resultado = service.atividade("101");

        assertEquals("Ana", resultado.estudante().getNome());
        assertEquals(3L, resultado.quantidadeAmigos());
        assertEquals(2L, resultado.quantidadePublicacoes());
        assertEquals("Última", resultado.maisRecente().getConteudo());
        assertEquals("Ana", resultado.maisRecente().getNomeAutor());
    }

    @Test
    void relatorioRepresentaAusenciaDePublicacoes() {
        Estudante estudante = new Estudante("101", "Ana", "Computação");
        when(neo4j.buscarEstudante("101")).thenReturn(Optional.of(estudante));
        when(neo4j.contarAmigos("101")).thenReturn(0L);
        when(cassandra.contarPorEstudante("101")).thenReturn(0L);
        when(cassandra.buscarMaisRecente("101")).thenReturn(null);

        RedeSocialService.Relatorio resultado = service.atividade("101");

        assertEquals(0L, resultado.quantidadePublicacoes());
        assertNull(resultado.maisRecente());
    }
}
