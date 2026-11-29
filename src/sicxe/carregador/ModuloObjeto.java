package sicxe.carregador;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import sicxe.maquina.Palavra;

// Um programa objeto (uma secao de controle) depois de lido: o que cada
// registro trouxe, ja convertido em numero.
//
//   H^PROGA ^000000^000063             nome, inicio e tamanho
//   D^LISTA ^000040^ENDA  ^000054      simbolos que este modulo oferece (EXTDEF)
//   R^LISTB ^ENDB  ^LISTC ^ENDC        simbolos que ele usa de outros (EXTREF)
//   T^000020^0A^03201D77100004050014   bytes e onde ficam
//   M^000024^05^+LISTB                 campo a corrigir na carga ou na ligacao
//   E^000020                           onde a execucao comeca (pode nao ter)
//
// Enderecos: o do T e o do E sao os que o montador calculou (contando o
// START); o do D e o do M sao relativos ao comeco do programa, como no Beck.
//
// E o "texto objeto" dos slides, com a tabela de definicao (D) e a tabela de
// uso (R e M) do modulo.

public class ModuloObjeto {

    // Um registro T: bytes que vao, em sequencia, a partir de 'endereco'.
    public static class Texto {
        public final int endereco;
        public final int[] bytes;

        public Texto(int endereco, int[] bytes) {
            this.endereco = endereco;
            this.bytes = bytes;
        }
    }

    // Um registro M: o campo em 'endereco' (relativo ao comeco do programa)
    // recebe + ou - o valor de 'simbolo'.
    public static class Modificacao {
        public final int endereco;
        public final int meiosBytes;    // 5 no formato 4, 6 numa palavra
        public final char sinal;        // '+' ou '-'
        public final String simbolo;    // null: M sem simbolo

        public Modificacao(int endereco, int meiosBytes, char sinal, String simbolo) {
            this.endereco = endereco;
            this.meiosBytes = meiosBytes;
            this.sinal = sinal;
            this.simbolo = simbolo;
        }

        // M sem simbolo, ou com o nome do proprio modulo (+PROGA), so diz
        // "este campo guarda um endereco deste programa": e relocacao.
        // Com outro simbolo e ligacao: so o ligador sabe o valor.
        public boolean ehRelocacao(String nomeDoModulo) {
            return simbolo == null || simbolo.equals(nomeDoModulo);
        }
    }

    public String nome = "";
    public int inicio;
    public int tamanho;
    public final Map<String, Integer> definicoes = new LinkedHashMap<>();   // D: nome -> endereco relativo
    public final List<String> referencias = new ArrayList<>();             // R
    public final List<Texto> textos = new ArrayList<>();                   // T
    public final List<Modificacao> modificacoes = new ArrayList<>();       // M
    public Integer execucao;                                               // E: null se nao tem endereco

    public int fim() {
        return inicio + tamanho;
    }

    // O T tem que cair dentro do programa que o H descreveu.
    public void validarTexto(Texto t) {
        if (t.endereco < inicio || t.endereco + t.bytes.length > fim()) {
            throw new ErroCarga("registro T de " + hex(t.endereco) + " a "
                    + hex(t.endereco + t.bytes.length - 1) + " fora do programa " + nome
                    + " (que vai de " + hex(inicio) + " a " + hex(fim() - 1) + ")");
        }
    }

    // O campo do M tambem.
    public void validarModificacao(Modificacao m) {
        if (m.endereco + Relocacao.bytesDoCampo(m.meiosBytes) > tamanho) {
            throw new ErroCarga("registro M em " + hex(m.endereco)
                    + " fora do programa " + nome + " (tamanho " + hex(tamanho) + ")");
        }
    }

    // Confere se tudo o que os registros apontam cabe dentro do programa.
    // O carregador e o ligador confiam nisso depois.
    public void validar() {
        if (fim() > 0x100000) {
            throw new ErroCarga("o programa " + nome + " passa do limite de 1 MB do SIC/XE");
        }
        for (Texto t : textos) {
            validarTexto(t);
        }
        for (Modificacao m : modificacoes) {
            validarModificacao(m);
        }
        for (Map.Entry<String, Integer> d : definicoes.entrySet()) {
            if (d.getValue() > tamanho) {
                throw new ErroCarga("o simbolo " + d.getKey() + " do registro D esta fora do programa "
                        + nome + " (" + hex(d.getValue()) + ", tamanho " + hex(tamanho) + ")");
            }
        }
        if (execucao != null && tamanho > 0 && (execucao < inicio || execucao >= fim())) {
            throw new ErroCarga("o endereco de execucao " + hex(execucao)
                    + " esta fora do programa " + nome);
        }
    }

    private static String hex(int valor) {
        return Palavra.hex(valor, 6);
    }
}
