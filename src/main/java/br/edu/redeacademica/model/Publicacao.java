package br.edu.redeacademica.model;

import java.time.Instant;
import java.util.UUID;

public class Publicacao {
    private final UUID id;
    private final String estudanteId;
    private final String nomeAutor;
    private final String conteudo;
    private final Instant dataHora;

    public Publicacao(UUID id, String estudanteId, String nomeAutor, String conteudo, Instant dataHora) {
        this.id = id; this.estudanteId = estudanteId; this.nomeAutor = nomeAutor;
        this.conteudo = conteudo; this.dataHora = dataHora;
    }
    public UUID getId() { return id; }
    public String getEstudanteId() { return estudanteId; }
    public String getNomeAutor() { return nomeAutor; }
    public String getConteudo() { return conteudo; }
    public Instant getDataHora() { return dataHora; }
}
