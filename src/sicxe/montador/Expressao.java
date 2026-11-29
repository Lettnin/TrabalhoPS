package sicxe.montador;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Numeros decimais, simbolos e LC, com sinal inicial opcional.
// Multiplicacao e divisao de absolutos precedem soma e subtracao.
// O saldo relativo so e validado depois de avaliar toda a expressao.
//
// Etapa 4: um simbolo externo (EXTREF) entra na conta valendo 0 e vai para
// a lista 'externos' com o sinal dele: "ENDA-LISTA+4" da valor 4 e externos
// [+ENDA, -LISTA]. Cada item vira um registro M, e o ligador soma ou subtrai
// o endereco verdadeiro (Beck, secao 2.3.5).
//
// So a Passagem 2, nas instrucoes e no WORD, aceita externos
// (avaliarComExternos). EQU, ORG, RESB, RESW, BASE e END usam o avaliar,
// que recusa: eles precisam do valor ja na montagem.
public final class Expressao {

    public static class Valor {
        public final int valor;
        public final boolean relativo;          // saldo de enderecos do programa = +1
        public final int relativos;             // o saldo: -1, 0 ou +1 (-1 so com externos)
        public final List<String> externos;     // "+LISTB", "-LISTA"
        public final int posicaoRelocacao;      // onde o M do proprio programa entra entre os externos

        public Valor(int valor, boolean relativo) {
            this(valor, relativo ? 1 : 0, Collections.<String>emptyList(), 0);
        }

        public Valor(int valor, int relativos, List<String> externos, int posicaoRelocacao) {
            this.valor = valor;
            this.relativos = relativos;
            this.relativo = relativos == 1;
            this.externos = externos;
            this.posicaoRelocacao = posicaoRelocacao;
        }

        // Os registros M deste valor, na ordem dos termos, como na Fig. 3.9
        // do Beck: "+LISTB" para cada externo e "+" ou "-" sozinho para o
        // endereco do proprio programa. Lista vazia: o valor e um numero fixo.
        public List<String> registrosM() {
            List<String> lista = new ArrayList<>(externos);
            if (relativos != 0) {
                lista.add(posicaoRelocacao, relativos > 0 ? "+" : "-");
            }
            return lista;
        }
    }

    private Expressao() { }

    public static Valor avaliar(String texto, TabelaSimbolos simbolos, int lc) {
        Valor v = avaliarComExternos(texto, simbolos, lc);
        if (!v.externos.isEmpty()) {
            throw new ErroMontagem("simbolo externo nao pode ser usado aqui: "
                    + v.externos.get(0).substring(1) + " (o valor so existe depois da ligacao)");
        }
        return v;
    }

    public static Valor avaliarComExternos(String texto, TabelaSimbolos simbolos, int lc) {
        if (texto == null || texto.isEmpty()) {
            throw new ErroMontagem("falta o operando");
        }
        int total = 0;
        int relativos = 0;
        List<String> externos = new ArrayList<>();
        int posicaoRelocacao = -1;
        int sinal = 1;
        int inicio = 0;
        if (texto.charAt(0) == '-' || texto.charAt(0) == '+') {
            sinal = texto.charAt(0) == '-' ? -1 : 1;
            inicio = 1;
        }

        while (true) {
            int fim = inicio;
            while (fim < texto.length() && texto.charAt(fim) != '+' && texto.charAt(fim) != '-') {
                fim++;
            }
            Valor termo = produto(texto.substring(inicio, fim), simbolos, lc, texto);
            total += sinal * termo.valor;
            if (termo.relativos != 0 && posicaoRelocacao < 0) {
                posicaoRelocacao = externos.size();     // o primeiro endereco do programa
            }
            relativos += sinal * termo.relativos;
            for (String externo : termo.externos) {
                // "-LISTA" dentro de um termo subtraido vira "+LISTA", e vice-versa
                boolean mais = (externo.charAt(0) == '+') == (sinal == 1);
                externos.add((mais ? "+" : "-") + externo.substring(1));
            }
            if (fim >= texto.length()) {
                break;
            }
            sinal = texto.charAt(fim) == '+' ? 1 : -1;
            inicio = fim + 1;
        }

        if (externos.isEmpty() && relativos != 0 && relativos != 1) {
            throw new ErroMontagem("expressao sem sentido: " + texto
                    + " (so da para somar um endereco do programa)");
        }
        // Com externo, o saldo do proprio programa pode ser -1: LISTB-LISTA,
        // com LISTB externo, da +LISTB e -(endereco deste programa).
        if (relativos < -1 || relativos > 1) {
            throw new ErroMontagem("expressao sem sentido: " + texto
                    + " (enderecos do programa demais para um campo)");
        }
        return new Valor(total, relativos, externos, Math.max(0, posicaoRelocacao));
    }

    // Resolve a cadeia de * e / da esquerda para a direita, antes da soma.
    private static Valor produto(String trecho, TabelaSimbolos simbolos, int lc, String texto) {
        int inicio = 0;
        char operador = 0;
        Valor resultado = null;
        while (true) {
            int fim = inicio;
            // Aqui se espera um termo: o primeiro '*' pertence ao LC.
            if (fim < trecho.length() && trecho.charAt(fim) == '*') {
                fim++;
            }
            while (fim < trecho.length() && trecho.charAt(fim) != '*' && trecho.charAt(fim) != '/') {
                fim++;
            }
            Valor fator = termo(trecho.substring(inicio, fim), simbolos, lc);
            if (resultado == null) {
                resultado = fator;
            } else {
                if (!resultado.externos.isEmpty() || !fator.externos.isEmpty()) {
                    throw new ErroMontagem("simbolo externo nao pode ser multiplicado nem dividido: " + texto);
                }
                if (resultado.relativo || fator.relativo) {
                    String operacao = operador == '*' ? "multiplicacao" : "divisao";
                    throw new ErroMontagem(operacao + " com valor relativo na expressao: " + texto);
                }
                if (operador == '/' && fator.valor == 0) {
                    throw new ErroMontagem("divisao por zero na expressao: " + texto);
                }
                int valor = operador == '*' ? resultado.valor * fator.valor : resultado.valor / fator.valor;
                resultado = new Valor(valor, false);
            }
            if (fim >= trecho.length()) {
                return resultado;
            }
            // Depois de um termo completo, '*' e multiplicacao.
            operador = trecho.charAt(fim);
            inicio = fim + 1;
        }
    }

    private static Valor termo(String termo, TabelaSimbolos simbolos, int lc) {
        if (termo.isEmpty()) {
            throw new ErroMontagem("expressao incompleta");
        }
        if (termo.equals("*")) {
            return new Valor(lc, true);
        }
        if (Character.isDigit(termo.charAt(0))) {
            try {
                return new Valor(Integer.parseInt(termo), false);
            } catch (NumberFormatException e) {
                throw new ErroMontagem("numero invalido: " + termo);
            }
        }
        TabelaSimbolos.Simbolo s = simbolos.buscar(termo);
        if (s.externo) {
            return new Valor(0, 0, Collections.singletonList("+" + s.nome), 0);
        }
        return new Valor(s.valor, s.relativo);
    }
}
