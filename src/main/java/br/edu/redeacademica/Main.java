package br.edu.redeacademica;

import br.edu.redeacademica.dao.CassandraDAO;
import br.edu.redeacademica.dao.Neo4jDAO;
import br.edu.redeacademica.model.Estudante;
import br.edu.redeacademica.model.Publicacao;
import br.edu.redeacademica.service.RedeSocialService;
import br.edu.redeacademica.util.Formatador;

import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner SC = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("Conectando aos bancos de dados...");
        try (Neo4jDAO neo4j = new Neo4jDAO(); CassandraDAO cassandra = new CassandraDAO()) {
            RedeSocialService service = new RedeSocialService(neo4j, cassandra);
            executarMenu(service);
        } catch (Exception e) {
            System.err.println("Não foi possível iniciar ou manter a conexão com os bancos.");
            System.err.println("Detalhe: " + e.getMessage());
            System.err.println("Confira se Neo4j e Cassandra estão iniciados e se as estruturas foram criadas (README.md).");
        }
        SC.close();
    }

    private static void executarMenu(RedeSocialService service) {
        boolean executando = true;
        while (executando) {
            System.out.println("\n===== REDE SOCIAL ACADÊMICA =====");
            System.out.println("1. Cadastrar estudante");
            System.out.println("2. Estabelecer amizade");
            System.out.println("3. Publicar mensagem");
            System.out.println("4. Consultar amigos");
            System.out.println("5. Visualizar publicações dos amigos");
            System.out.println("6. Consultar relatório de atividade da rede");
            System.out.println("0. Encerrar aplicação");
            System.out.print("Escolha uma opção: ");
            String opcao = SC.nextLine().trim();
            try {
                switch (opcao) {
                    case "1" -> cadastrar(service);
                    case "2" -> estabelecerAmizade(service);
                    case "3" -> publicar(service);
                    case "4" -> consultarAmigos(service);
                    case "5" -> visualizarPublicacoes(service);
                    case "6" -> relatorio(service);
                    case "0" -> { executando = false; System.out.println("Aplicação encerrada. Até logo!"); }
                    default -> System.out.println("Opção inválida. Escolha uma opção do menu.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Atenção: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Ocorreu um erro ao executar a operação: " + e.getMessage());
            }
        }
    }

    private static void cadastrar(RedeSocialService service) {
        System.out.println("\n--- Cadastro de estudante ---");
        String id = lerObrigatorio("Identificador: ");
        String nome = lerObrigatorio("Nome: ");
        String curso = lerObrigatorio("Curso: ");
        service.cadastrarEstudante(new Estudante(id, nome, curso));
        System.out.println("Estudante cadastrado com sucesso!");
    }

    private static void estabelecerAmizade(RedeSocialService service) {
        System.out.println("\n--- Estabelecer amizade ---");
        String id1 = lerObrigatorio("Identificador do primeiro estudante: ");
        String id2 = lerObrigatorio("Identificador do segundo estudante: ");
        service.estabelecerAmizade(id1, id2);
        System.out.println("Amizade estabelecida com sucesso!");
    }

    private static void publicar(RedeSocialService service) {
        System.out.println("\n--- Publicar mensagem ---");
        String id = lerObrigatorio("Identificador do estudante: ");
        String conteudo = lerObrigatorio("Conteúdo da publicação: ");
        Publicacao p = service.publicar(id, conteudo);
        System.out.println("Publicação salva no Cassandra. ID: " + p.getId());
        System.out.println("Data/hora: " + Formatador.dataHora(p));
    }

    private static void consultarAmigos(RedeSocialService service) {
        System.out.println("\n--- Amigos ---");
        String id = lerObrigatorio("Identificador do estudante: ");
        List<Estudante> amigos = service.amigos(id);
        if (amigos.isEmpty()) { System.out.println("Este estudante ainda não possui amigos cadastrados."); return; }
        amigos.forEach(a -> System.out.printf("ID: %s | Nome: %s | Curso: %s%n", a.getId(), a.getNome(), a.getCurso()));
    }

    private static void visualizarPublicacoes(RedeSocialService service) {
        System.out.println("\n--- Publicações dos amigos ---");
        String id = lerObrigatorio("Identificador do estudante: ");
        List<Publicacao> publicacoes = service.publicacoesDosAmigos(id);
        if (publicacoes.isEmpty()) { System.out.println("Não há publicações dos amigos para exibir."); return; }
        for (Publicacao p : publicacoes) {
            System.out.println("----------------------------------------");
            System.out.println("Autor: " + p.getNomeAutor());
            System.out.println("Data/hora: " + Formatador.dataHora(p));
            System.out.println("Publicação: " + p.getConteudo());
        }
        System.out.println("----------------------------------------");
    }

    private static void relatorio(RedeSocialService service) {
        System.out.println("\n--- Relatório de atividade da rede ---");
        String id = lerObrigatorio("Identificador do estudante: ");
        var r = service.atividade(id);
        System.out.println("Estudante: " + r.estudante().getNome());
        System.out.println("Quantidade de amigos: " + r.quantidadeAmigos());
        System.out.println("Quantidade de publicações: " + r.quantidadePublicacoes());
        if (r.maisRecente() == null) System.out.println("Publicação mais recente: nenhuma publicação encontrada.");
        else {
            System.out.println("Publicação mais recente:");
            System.out.println("Data/hora: " + Formatador.dataHora(r.maisRecente()));
            System.out.println("Conteúdo: " + r.maisRecente().getConteudo());
        }
    }

    private static String lerObrigatorio(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String valor = SC.nextLine().trim();
            if (!valor.isBlank()) return valor;
            System.out.println("O campo não pode ficar vazio.");
        }
    }
}
