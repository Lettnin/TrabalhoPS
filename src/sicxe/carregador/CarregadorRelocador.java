package sicxe.carregador;

import java.io.File;
import java.util.List;

import sicxe.maquina.Memoria;
import sicxe.maquina.Palavra;

// Carregador relocador (Beck, secao 3.2.1; slides "Carregador Relocador").
//
// O carregador absoluto da Etapa 1 (sicxe.io.Carregador) poe cada byte no
// endereco que o montador calculou. Este poe o programa onde o usuario pedir
// (o endereco de carga) e corrige o que depende de onde o programa esta: os
// campos apontados pelos registros M.
//
//   constante de relocacao = endereco de carga - endereco do START
//
//   T^000000^...   cada byte vai para (endereco do T + constante)
//   M^000007^05    soma a constante ao campo de 5 meios-bytes que comeca em
//                  (endereco de carga + 000007)
//
// O resto nao muda. No SIC/XE quase toda instrucao e relativa ao PC ou a
// base, e o deslocamento e o mesmo em qualquer lugar da memoria. So o que
// guarda um endereco inteiro (formato 4 e WORD com rotulo) precisa de M.
//
// Uma passagem so: primeiro confere os M, depois copia os T e por fim
// aplica os M. Um programa com referencia externa (M com simbolo de outro
// modulo) nao e carregado: ele tem que passar antes pelo ligador.

public class CarregadorRelocador {

    public static class Resultado {
        public String nomePrograma = "";
        public int enderecoMontado;     // o do START (registro H)
        public int enderecoCarga;       // onde o programa foi colocado
        public int constante;           // enderecoCarga - enderecoMontado
        public int tamanho;
        public int enderecoExecucao;    // ja relocado
        public int bytesCarregados;
        public int modificacoes;        // registros M aplicados
    }

    public Resultado carregar(File arquivo, Memoria mem, int enderecoCarga) {
        return carregar(LeitorObjeto.lerArquivo(arquivo), mem, enderecoCarga);
    }

    public Resultado carregar(List<ModuloObjeto> modulos, Memoria mem, int enderecoCarga) {
        if (modulos.size() != 1) {
            throw new ErroCarga("o arquivo tem " + modulos.size()
                    + " secoes de controle: ligue com o ligador antes de carregar");
        }
        ModuloObjeto m = modulos.get(0);
        if (enderecoCarga < 0 || enderecoCarga + m.tamanho > mem.getTamanho()) {
            throw new ErroCarga("o programa " + m.nome + " (" + m.tamanho + " bytes) nao cabe na memoria a partir de "
                    + Palavra.hex(enderecoCarga, 6) + " (a memoria vai ate " + Palavra.hex(mem.getTamanho() - 1, 6) + ")");
        }
        for (ModuloObjeto.Modificacao md : m.modificacoes) {
            if (!md.ehRelocacao(m.nome)) {
                throw new ErroCarga("o registro M em " + Palavra.hex(md.endereco, 6) + " usa o simbolo externo "
                        + md.simbolo + ", que so o ligador resolve: ligue os modulos antes de carregar");
            }
        }

        Resultado r = new Resultado();
        r.nomePrograma = m.nome;
        r.enderecoMontado = m.inicio;
        r.enderecoCarga = enderecoCarga;
        r.constante = enderecoCarga - m.inicio;
        r.tamanho = m.tamanho;

        for (ModuloObjeto.Texto t : m.textos) {
            for (int k = 0; k < t.bytes.length; k++) {
                mem.escreverByte(t.endereco + r.constante + k, t.bytes[k]);
            }
            r.bytesCarregados += t.bytes.length;
        }
        for (ModuloObjeto.Modificacao md : m.modificacoes) {
            int sinal = md.sinal == '-' ? -1 : 1;
            Relocacao.somarNoCampo(mem, enderecoCarga + md.endereco, md.meiosBytes, sinal * r.constante);
            r.modificacoes++;
        }

        // Sem endereco no E, a execucao comeca no inicio do programa.
        int execucao = m.execucao != null ? m.execucao : m.inicio;
        r.enderecoExecucao = execucao + r.constante;
        return r;
    }
}
