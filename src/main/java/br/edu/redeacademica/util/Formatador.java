package br.edu.redeacademica.util;

import br.edu.redeacademica.model.Publicacao;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class Formatador {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private Formatador() {}
    public static String dataHora(Publicacao p) { return DATA.format(p.getDataHora()); }
}
