package sicxe.carregador;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import sicxe.maquina.Palavra;

// O caminho inverso do LeitorObjeto: um ModuloObjeto vira o texto do
// programa objeto, com '^' entre os campos, no formato que o montador grava
// desde a Etapa 2. O montador (para cada .obj) e o ligador (para o programa
// ligado) escrevem por aqui, entao o formato fica num lugar so.
//
// Um programa sem EXTDEF, EXTREF nem simbolo nos M sai exatamente igual ao
// da Etapa 2: os .obj de testes/montador e testes/macros nao mudam.

public final class EscritorObjeto {

    public static final int SIMBOLOS_POR_D = 6;     // colunas 2 a 73 do Beck
    public static final int SIMBOLOS_POR_R = 12;

    private EscritorObjeto() { }

    public static String escrever(ModuloObjeto m) {
        StringBuilder sb = new StringBuilder();
        sb.append("H^").append(nome6(m.nome)).append('^').append(hex(m.inicio))
          .append('^').append(hex(m.tamanho)).append('\n');

        List<Map.Entry<String, Integer>> definicoes = new ArrayList<>(m.definicoes.entrySet());
        for (int k = 0; k < definicoes.size(); k += SIMBOLOS_POR_D) {
            sb.append('D');
            for (int j = k; j < Math.min(k + SIMBOLOS_POR_D, definicoes.size()); j++) {
                sb.append('^').append(nome6(definicoes.get(j).getKey()))
                  .append('^').append(hex(definicoes.get(j).getValue()));
            }
            sb.append('\n');
        }

        for (int k = 0; k < m.referencias.size(); k += SIMBOLOS_POR_R) {
            StringBuilder r = new StringBuilder("R");
            for (int j = k; j < Math.min(k + SIMBOLOS_POR_R, m.referencias.size()); j++) {
                r.append('^').append(nome6(m.referencias.get(j)));
            }
            sb.append(r.toString().stripTrailing()).append('\n');
        }

        for (ModuloObjeto.Texto t : m.textos) {
            sb.append("T^").append(hex(t.endereco)).append('^')
              .append(Palavra.hex(t.bytes.length, 2)).append('^');
            for (int b : t.bytes) {
                sb.append(Palavra.hex(b, 2));
            }
            sb.append('\n');
        }

        for (ModuloObjeto.Modificacao md : m.modificacoes) {
            sb.append("M^").append(hex(md.endereco)).append('^').append(Palavra.hex(md.meiosBytes, 2));
            if (md.simbolo != null) {
                sb.append('^').append(md.sinal).append(md.simbolo);
            }
            sb.append('\n');
        }

        sb.append(m.execucao == null ? "E" : "E^" + hex(m.execucao)).append('\n');
        return sb.toString();
    }

    private static String nome6(String nome) {
        String n = nome.length() > 6 ? nome.substring(0, 6) : nome;
        return String.format("%-6s", n);
    }

    private static String hex(int valor) {
        return Palavra.hex(valor, 6);
    }
}