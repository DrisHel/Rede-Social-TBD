package br.edu.redeacademica.model;

public class Estudante {
    private final String id;
    private final String nome;
    private final String curso;

    public Estudante(String id, String nome, String curso) {
        this.id = id; this.nome = nome; this.curso = curso;
    }
    public String getId() { return id; }
    public String getNome() { return nome; }
    public String getCurso() { return curso; }
}
