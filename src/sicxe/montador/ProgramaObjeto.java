package sicxe.montador;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import sicxe.carregador.EscritorObjeto;
import sicxe.carregador.ModuloObjeto;

// O programa objeto de uma montagem.
//
// Etapa 4: em vez de escrever o texto direto, monta um ModuloObjeto e deixa
// o EscritorObjeto escrever, o mesmo que escreve o programa ligado. A regra
// dos registros T e a da Etapa 2: um T novo a cada buraco (RESB, RESW, ORG)
// ou a cada 30 bytes, sem partir uma instrucao entre dois T.
//
// Registros M de cada campo marcado pela Passagem 2, na ordem dos termos:
//   "+LISTB"  M^000024^05^+LISTB    (o ligador soma o endereco de LISTB)
//   "+"       M^000007^05           (o da Etapa 2: soma o endereco de carga)
//             M^00005A^06^+PROGA    (o mesmo, num modulo com EXTDEF ou EXTREF)
//   "-"       M^000060^06^-PROGA    (subtrai o endereco deste programa)
// Num modulo com EXTDEF ou EXTREF, todo M leva sinal e simbolo (o formato
// revisado do Beck, secao 2.3.5), e o .obj sai igual ao da Fig. 3.9. Sem
// eles, o M de relocacao continua o da Etapa 2, sem simbolo.

public class ProgramaObjeto {

    public static final int MAXIMO_POR_REGISTRO = 30;

    private final List<ModuloObjeto.Texto> textos = new ArrayList<>();
    private final List<Integer> bytesDoT = new ArrayList<>();
    private int inicioDoT;

    private ProgramaObjeto() { }

    // A assinatura da Etapa 2 continua valendo: programa sem EXTDEF nem EXTREF.
    public static String gerar(String nome, int inicio, int tamanho, int execucao, List<Linha> linhas) {
        return gerar(nome, inicio, tamanho, execucao, linhas,
                Collections.<String, Integer>emptyMap(), Collections.<String>emptyList());
    }

    public static String gerar(String nome, int inicio, int tamanho, Integer execucao, List<Linha> linhas,
                               Map<String, Integer> definicoes, List<String> referencias) {
        ModuloObjeto m = new ModuloObjeto();
        m.nome = nome.length() > 6 ? nome.substring(0, 6) : nome;
        m.inicio = inicio;
        m.tamanho = tamanho;
        m.execucao = execucao;
        m.definicoes.putAll(definicoes);
        m.referencias.addAll(referencias);

        ProgramaObjeto p = new ProgramaObjeto();
        int proximo = inicio;           // endereco logo depois do ultimo byte gerado
        for (Linha linha : linhas) {
            int[] codigo = linha.codigo;
            if (codigo.length == 0) {
                continue;
            }
            boolean buraco = linha.endereco != proximo;
            boolean naoCabe = p.bytesDoT.size() + codigo.length > MAXIMO_POR_REGISTRO;
            if (buraco || naoCabe) {
                p.fecharT();
            }
            for (int k = 0; k < codigo.length; k++) {
                if (p.bytesDoT.size() == MAXIMO_POR_REGISTRO) {
                    p.fecharT();        // so acontece com um BYTE de mais de 30 bytes
                }
                if (p.bytesDoT.isEmpty()) {
                    p.inicioDoT = linha.endereco + k;
                }
                p.bytesDoT.add(codigo[k]);
            }
            proximo = linha.endereco + codigo.length;
        }
        p.fecharT();
        m.textos.addAll(p.textos);

        boolean ligavel = !definicoes.isEmpty() || !referencias.isEmpty();
        for (Linha linha : linhas) {
            if (linha.meiosBytesModificacao == 0) {
                continue;
            }
            int endereco = linha.enderecoModificacao - inicio;     // relativo ao comeco, como no Beck
            int meios = linha.meiosBytesModificacao;
            for (String item : linha.registrosM) {
                char sinal = item.charAt(0);
                String simbolo = item.substring(1);
                if (simbolo.isEmpty()) {                            // o endereco do proprio programa
                    simbolo = ligavel || sinal == '-' ? m.nome : null;
                }
                m.modificacoes.add(new ModuloObjeto.Modificacao(endereco, meios, sinal, simbolo));
            }
        }
        return EscritorObjeto.escrever(m);
    }

    private void fecharT() {
        if (bytesDoT.isEmpty()) {
            return;
        }
        int[] bytes = new int[bytesDoT.size()];
        for (int k = 0; k < bytes.length; k++) {
            bytes[k] = bytesDoT.get(k);
        }
        textos.add(new ModuloObjeto.Texto(inicioDoT, bytes));
        bytesDoT.clear();
    }
}
