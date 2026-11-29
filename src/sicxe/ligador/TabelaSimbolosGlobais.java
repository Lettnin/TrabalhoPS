package sicxe.ligador;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import sicxe.maquina.Palavra;

// Tabela de simbolos globais (TSG nos slides, ESTAB no Beck): cada simbolo
// externo e o endereco dele no programa ligado.
//
// E a uniao das tabelas de definicao (registros D) de todos os modulos,
// mais o nome de cada modulo, que e externo sem precisar de EXTDEF (Beck,
// secao 2.3.5). A Passagem 1 do ligador preenche; a Passagem 2 consulta.
// E a mesma ideia da tabela de simbolos do montador, um nivel acima: la o
// simbolo era de um programa; aqui e de todos os modulos juntos.

public class TabelaSimbolosGlobais {

    public static class Entrada {
        public final String nome;
        public final int endereco;      // no programa ligado
        public final String modulo;     // em que modulo foi definido
        public final int tamanho;       // tamanho do modulo; -1 se nao e nome de modulo

        public Entrada(String nome, int endereco, String modulo, int tamanho) {
            this.nome = nome;
            this.endereco = endereco;
            this.modulo = modulo;
            this.tamanho = tamanho;
        }

        public boolean ehModulo() {
            return tamanho >= 0;
        }
    }

    // LinkedHashMap: busca pelo nome e guarda a ordem, para o mapa de carga.
    private final Map<String, Entrada> simbolos = new LinkedHashMap<>();

    public void definirModulo(String nome, int endereco, int tamanho) {
        inserir(new Entrada(nome, endereco, nome, tamanho));
    }

    public void definir(String nome, int endereco, String modulo) {
        inserir(new Entrada(nome, endereco, modulo, -1));
    }

    private void inserir(Entrada nova) {
        Entrada existente = simbolos.get(nova.nome);
        if (existente != null) {
            if (existente.ehModulo() && nova.ehModulo()) {
                throw new ErroLigacao("dois modulos com o mesmo nome: " + nova.nome);
            }
            throw new ErroLigacao("simbolo externo duplicado: " + nova.nome
                    + " (definido em " + existente.modulo + " e em " + nova.modulo + ")");
        }
        simbolos.put(nova.nome, nova);
    }

    public boolean contem(String nome) {
        return simbolos.containsKey(nome);
    }

    // null se o simbolo nao foi definido por nenhum modulo.
    public Entrada buscar(String nome) {
        return simbolos.get(nome);
    }

    public List<Entrada> todas() {
        return new ArrayList<>(simbolos.values());
    }

    // O mapa de carga da secao 3.2.3 do Beck: cada modulo com o endereco e o
    // tamanho, e embaixo dele os simbolos que ele define.
    public String mapaDeCarga() {
        StringBuilder sb = new StringBuilder();
        sb.append("Modulo  Simbolo  Endereco  Tamanho\n");
        for (Entrada e : simbolos.values()) {
            if (e.ehModulo()) {
                sb.append(String.format("%-6s  %-7s  %-8s  %s\n", e.nome, "",
                        Palavra.hex(e.endereco, 6), Palavra.hex(e.tamanho, 6)));
            } else {
                sb.append(String.format("%-6s  %-7s  %s\n", "", e.nome, Palavra.hex(e.endereco, 6)));
            }
        }
        return sb.toString();
    }
}
