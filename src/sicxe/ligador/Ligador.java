package sicxe.ligador;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import sicxe.carregador.EscritorObjeto;
import sicxe.carregador.ModuloObjeto;
import sicxe.carregador.Relocacao;
import sicxe.maquina.Memoria;

// Ligador de duas passagens (slides "Ligacao"; Beck, secoes 3.2.3 e 3.4.1).
//
// Entrada: varios modulos objeto, montados separadamente, cada um a partir
// do seu proprio START. Saida: um programa objeto so, o programa ligado,
// com os modulos um depois do outro a partir do endereco base, todas as
// referencias externas resolvidas e um registro M para cada campo que ainda
// depende de onde o programa ligado vai ser carregado.
//
//   Passagem 1 (H e D): da a cada modulo o seu endereco no programa ligado
//     (CSADDR) e monta a tabela de simbolos globais (TSG).
//   Passagem 2 (T, M e E): copia os bytes de cada modulo para o lugar dele
//     e aplica cada M. M de relocacao (sem simbolo, ou com o nome do proprio
//     modulo) soma a constante do modulo. M de ligacao (simbolo externo)
//     soma ou subtrai o endereco do simbolo, tirado da TSG.
//
// Por que duas passagens: um modulo pode usar um simbolo de um modulo que
// vem depois dele. So depois de ler todos os D da para saber todos os
// enderecos. E a mesma razao das duas passagens do montador.
//
// Com base 0, e o ligador dos slides (o "linkage editor" do Beck): o
// programa ligado vai para um arquivo e o carregador relocador poe onde
// quiser. Com base = endereco de carga, e o carregador-ligador: o mapa de
// carga ja sai com os enderecos de verdade.

public class Ligador {

    public static class Resultado {
        public List<ModuloObjeto> modulos = new ArrayList<>();
        public int[] enderecos = new int[0];            // CSADDR de cada modulo
        public TabelaSimbolosGlobais tsg = new TabelaSimbolosGlobais();
        public ModuloObjeto ligado;                     // null se houve erro
        public String programaObjeto = "";              // o texto do programa ligado
        public List<String> erros = new ArrayList<>();

        public boolean temErros() {
            return !erros.isEmpty();
        }
    }

    public Resultado ligar(List<ModuloObjeto> modulos) {
        return ligar(modulos, 0);
    }

    public Resultado ligar(List<ModuloObjeto> modulos, int base) {
        Resultado r = new Resultado();
        r.modulos = modulos;
        if (modulos.isEmpty()) {
            r.erros.add("nenhum modulo para ligar");
            return r;
        }
        int tamanho = passagem1(r, base);
        if (base + tamanho > 0x100000) {
            r.erros.add("o programa ligado passa do limite de 1 MB do SIC/XE");
            return r;
        }
        passagem2(r, base, tamanho);
        return r;
    }

    // Passagem 1: CSADDR de cada modulo e a TSG. Devolve o tamanho total.
    private int passagem1(Resultado r, int base) {
        r.enderecos = new int[r.modulos.size()];
        int csaddr = base;
        for (int k = 0; k < r.modulos.size(); k++) {
            ModuloObjeto m = r.modulos.get(k);
            r.enderecos[k] = csaddr;
            try {
                if (m.nome.isEmpty()) {
                    throw new ErroLigacao("o modulo " + (k + 1) + " nao tem nome (o rotulo do START)");
                }
                r.tsg.definirModulo(m.nome, csaddr, m.tamanho);
            } catch (ErroLigacao e) {
                r.erros.add(e.getMessage());
            }
            for (Map.Entry<String, Integer> d : m.definicoes.entrySet()) {
                try {
                    r.tsg.definir(d.getKey(), csaddr + d.getValue(), m.nome);
                } catch (ErroLigacao e) {
                    r.erros.add(e.getMessage());
                }
            }
            csaddr += m.tamanho;        // o proximo modulo comeca logo depois
        }
        return csaddr - base;
    }

    // Passagem 2: monta a imagem do programa ligado e aplica os M.
    private void passagem2(Resultado r, int base, int tamanho) {
        Memoria imagem = new Memoria(Math.max(1024, base + tamanho));
        boolean[] carregado = new boolean[imagem.getTamanho()];
        Map<Integer, int[]> campos = new TreeMap<>();   // endereco -> {meios-bytes, saldo}
        Integer execucao = null;

        for (int k = 0; k < r.modulos.size(); k++) {
            ModuloObjeto m = r.modulos.get(k);
            int constante = r.enderecos[k] - m.inicio;

            for (ModuloObjeto.Texto t : m.textos) {
                for (int b = 0; b < t.bytes.length; b++) {
                    imagem.escreverByte(t.endereco + constante + b, t.bytes[b]);
                    carregado[t.endereco + constante + b] = true;
                }
            }

            for (ModuloObjeto.Modificacao md : m.modificacoes) {
                int valor;
                if (md.ehRelocacao(m.nome)) {
                    valor = constante;
                } else {
                    TabelaSimbolosGlobais.Entrada e = r.tsg.buscar(md.simbolo);
                    if (e == null) {
                        String erro = "modulo " + m.nome + ": simbolo externo indefinido: " + md.simbolo;
                        if (!r.erros.contains(erro)) {
                            r.erros.add(erro);
                        }
                        continue;
                    }
                    valor = e.endereco;
                }
                int sinal = md.sinal == '-' ? -1 : 1;
                int endereco = r.enderecos[k] + md.endereco;
                Relocacao.somarNoCampo(imagem, endereco, md.meiosBytes, sinal * valor);

                // Todo simbolo da TSG e um endereco: cada M soma +1 ou -1 ao
                // saldo do campo. Saldo 0 (ENDA-LISTA) ja e o valor final;
                // saldo 1 ainda depende de onde o programa ligado vai ficar.
                int[] campo = campos.computeIfAbsent(endereco, x -> new int[] { md.meiosBytes, 0 });
                campo[1] += sinal;
            }

            // Vale o ultimo E com endereco, como no Beck (secao 3.2.3).
            if (m.execucao != null) {
                execucao = m.execucao + constante;
            }
        }
        if (r.temErros()) {
            return;
        }

        ModuloObjeto ligado = new ModuloObjeto();
        ligado.nome = r.modulos.get(0).nome;
        ligado.inicio = base;
        ligado.tamanho = tamanho;
        ligado.execucao = execucao != null ? execucao : base;
        ligado.textos.addAll(textos(imagem, carregado, base, base + tamanho));
        for (Map.Entry<Integer, int[]> c : campos.entrySet()) {
            int saldo = c.getValue()[1];
            for (int s = 0; s < Math.abs(saldo); s++) {
                ligado.modificacoes.add(new ModuloObjeto.Modificacao(c.getKey() - base,
                        c.getValue()[0], saldo > 0 ? '+' : '-', ligado.nome));
            }
        }
        r.ligado = ligado;
        r.programaObjeto = EscritorObjeto.escrever(ligado);
    }

    // Refaz os registros T a partir da imagem: um T para cada trecho
    // continuo de bytes carregados, com no maximo 30 bytes (como o montador).
    // O que era RESB/RESW nos modulos continua sem T: e so espaco reservado.
    private static List<ModuloObjeto.Texto> textos(Memoria imagem, boolean[] carregado, int de, int ate) {
        List<ModuloObjeto.Texto> lista = new ArrayList<>();
        int k = de;
        while (k < ate) {
            if (!carregado[k]) {
                k++;
                continue;
            }
            int inicio = k;
            while (k < ate && carregado[k] && k - inicio < 30) {
                k++;
            }
            int[] bytes = new int[k - inicio];
            for (int b = 0; b < bytes.length; b++) {
                bytes[b] = imagem.lerByte(inicio + b);
            }
            lista.add(new ModuloObjeto.Texto(inicio, bytes));
        }
        return lista;
    }
}
