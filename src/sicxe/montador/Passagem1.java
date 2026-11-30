package sicxe.montador;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public class Passagem1 {

    private final TabelaSimbolos simbolos;

    private String nomePrograma = "";
    private int enderecoInicial = 0;
    private int tamanhoPrograma = 0;
    private Linha linhaEnd;

    // Etapa 4: o que vai nos registros D e R.
    private final Map<String, Linha> definicoesExternas = new LinkedHashMap<>();   // EXTDEF, na ordem
    private final List<String> referenciasExternas = new ArrayList<>();           // EXTREF, na ordem
    private Linha primeiraLinhaExterna;

    public Passagem1(TabelaSimbolos simbolos) {
        this.simbolos = simbolos;
    }

    public void executar(List<Linha> linhas) {
        int lc = 0;
        int maiorLc = 0;
        int lcAntesDoOrg = -1;
        boolean primeira = true;

        for (Linha linha : linhas) {
            if (linha.vazia || linha.erro != null) {
                continue;
            }
            if (linhaEnd != null) {
                linha.erro = "nada pode vir depois do END";
                continue;
            }
            try {
                String op = linha.operacao;
                if (op.equals("START")) {
                    if (!primeira) {
                        throw new ErroMontagem("o START tem que ser a primeira linha do programa");
                    }
                    lc = lerHexadecimal(linha.operando);
                    maiorLc = lc;
                    enderecoInicial = lc;
                    nomePrograma = linha.rotulo == null ? "" : linha.rotulo;
                }
                primeira = false;
                linha.endereco = lc;

                if (linha.formato4 && !(TabelaInstrucoes.existe(op) && TabelaInstrucoes.formato(op) == 3)) {
                    throw new ErroMontagem("o '+' so vale para instrucoes de formato 3");
                }

                // EXTDEF e EXTREF nao ocupam memoria nem definem rotulo.
                if (op.equals("EXTREF") || op.equals("INTUSE")) {
                    referenciar(linha, op);
                    continue;
                }
                if (op.equals("EXTDEF") || op.equals("INTDEF")) {
                    definirExternos(linha, op);
                    continue;
                }

                if (op.equals("EQU")) {
                    if (linha.rotulo == null) {
                        throw new ErroMontagem("o EQU precisa de um rotulo");
                    }
                    Expressao.Valor v = Expressao.avaliar(linha.expressao, simbolos, lc);
                    simbolos.definir(linha.rotulo, v.valor, v.relativo, linha.numero);
                    continue;
                }
                if (linha.rotulo != null) {
                    simbolos.definir(linha.rotulo, lc, true, linha.numero);
                }

                switch (op) {
                    case "START":
                    case "BASE":
                    case "NOBASE":
                        break;
                    case "END":
                        linhaEnd = linha;
                        break;
                    case "ORG":
                        if (linha.operando == null) {
                            if (lcAntesDoOrg < 0) {
                                throw new ErroMontagem("ORG sem operando, mas nao houve ORG antes");
                            }
                            lc = lcAntesDoOrg;
                            lcAntesDoOrg = -1;
                        } else {
                            lcAntesDoOrg = lc;
                            lc = Expressao.avaliar(linha.expressao, simbolos, lc).valor;
                        }
                        break;
                    case "BYTE":
                        linha.tamanho = Diretivas.tamanhoByte(linha.operando);
                        break;
                    case "WORD":
                        linha.tamanho = Diretivas.TAMANHO_WORD;
                        break;
                    case "RESB":
                    case "RESW":
                        Expressao.Valor q = Expressao.avaliar(linha.expressao, simbolos, lc);
                        if (q.relativo) {
                            throw new ErroMontagem("a quantidade do " + op + " tem que ser um numero, nao um endereco");
                        }
                        linha.tamanho = Diretivas.tamanhoReserva(op, q.valor);
                        break;
                    default:
                        if (!TabelaInstrucoes.existe(op)) {
                            throw new ErroMontagem("operacao desconhecida: " + op);
                        }
                        if (TabelaInstrucoes.formato(op) == 2) {
                            linha.tamanho = 2;
                        } else {
                            linha.tamanho = linha.formato4 ? 4 : 3;
                        }
                }
                lc += linha.tamanho;
                maiorLc = Math.max(maiorLc, lc);
            } catch (ErroMontagem e) {
                linha.erro = e.getMessage();
            }
        }
        tamanhoPrograma = maiorLc - enderecoInicial;
        validarExternos();
    }

    // EXTREF LISTB,ENDB (Beck) ou LISTB INTUSE (slides): cada nome entra na
    // tabela de simbolos como externo, com valor 0.
    private void referenciar(Linha linha, String op) {
        List<String> nomes;
        if (op.equals("INTUSE")) {
            if (linha.rotulo == null || linha.operando != null) {
                throw new ErroMontagem("o INTUSE leva o nome do simbolo no rotulo e nada no operando: LISTB INTUSE");
            }
            Diretivas.validarNomeExterno(linha.rotulo);
            nomes = Collections.singletonList(linha.rotulo);
        } else {
            if (linha.rotulo != null) {
                throw new ErroMontagem("o EXTREF nao leva rotulo");
            }
            nomes = Diretivas.listaExterna(linha.operando);
        }
        for (String nome : nomes) {
            simbolos.definirExterno(nome, linha.numero);
            referenciasExternas.add(nome);
        }
        if (primeiraLinhaExterna == null) {
            primeiraLinhaExterna = linha;
        }
    }

    // EXTDEF LISTA,ENDA (Beck) ou INTDEF LISTA (slides). Os simbolos
    // normalmente sao definidos depois, entao so se confere no fim.
    private void definirExternos(Linha linha, String op) {
        if (linha.rotulo != null) {
            throw new ErroMontagem("o " + op + " nao leva rotulo");
        }
        for (String nome : Diretivas.listaExterna(linha.operando)) {
            if (definicoesExternas.containsKey(nome)) {
                throw new ErroMontagem("simbolo ja esta num EXTDEF: " + nome);
            }
            definicoesExternas.put(nome, linha);
        }
        if (primeiraLinhaExterna == null) {
            primeiraLinhaExterna = linha;
        }
    }

    // Cada simbolo do EXTDEF tem que ser um endereco deste programa. E o
    // modulo precisa de nome: o ligador guarda o nome dele na tabela global.
    private void validarExternos() {
        for (Map.Entry<String, Linha> e : definicoesExternas.entrySet()) {
            String nome = e.getKey();
            String erro = null;
            if (!simbolos.contem(nome)) {
                erro = "EXTDEF de simbolo que nao foi definido: " + nome;
            } else if (simbolos.buscar(nome).externo) {
                erro = nome + " esta no EXTREF: nao da para oferecer um simbolo de outro modulo";
            } else if (!simbolos.buscar(nome).relativo) {
                erro = "so enderecos vao no EXTDEF: " + nome + " e absoluto";
            }
            if (erro != null && e.getValue().erro == null) {
                e.getValue().erro = erro;
            }
        }
        if (primeiraLinhaExterna != null && primeiraLinhaExterna.erro == null) {
            if (nomePrograma.isEmpty()) {
                primeiraLinhaExterna.erro = "modulo com EXTDEF ou EXTREF precisa de nome: ponha um rotulo no START";
            } else if (nomePrograma.length() > Diretivas.TAMANHO_NOME_EXTERNO) {
                primeiraLinhaExterna.erro = "o nome do modulo, " + nomePrograma + ", tem mais de "
                        + Diretivas.TAMANHO_NOME_EXTERNO + " caracteres (o registro H guarda 6)";
            }
        }
    }

    // O operando do START e o unico numero em hexadecimal (como no Beck).
    private static int lerHexadecimal(String texto) {
        if (texto == null) {
            return 0;
        }
        try {
            int valor = Integer.parseInt(texto, 16);
            if (valor < 0 || valor > 0xFFFFF) {
                throw new ErroMontagem("endereco do START fora do limite: " + texto);
            }
            return valor;
        } catch (NumberFormatException e) {
            throw new ErroMontagem("o endereco do START tem que estar em hexadecimal: " + texto);
        }
    }

    public String getNomePrograma() {
        return nomePrograma;
    }

    public int getEnderecoInicial() {
        return enderecoInicial;
    }

    public int getTamanhoPrograma() {
        return tamanhoPrograma;
    }

    public Linha getLinhaEnd() {
        return linhaEnd;
    }

    public List<String> getDefinicoesExternas() {
        return new ArrayList<>(definicoesExternas.keySet());
    }

    public List<String> getReferenciasExternas() {
        return referenciasExternas;
    }
}
