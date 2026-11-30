package sicxe.carregador;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Le o texto de um programa objeto e devolve um ModuloObjeto para cada
// secao de controle (cada H ... E). Um .obj do nosso montador tem uma so;
// o programa ligado tambem. Um arquivo com varias (como a Fig. 2.17 do
// Beck) devolve varias.
//
// O formato e o do Beck, em colunas fixas. O '^' so ajuda a ler e e
// ignorado, como no carregador da Etapa 1:
//
//   H  nome(6) inicio(6) tamanho(6)
//   D  nome(6) endereco(6), repetido ate 6 vezes
//   R  nome(6), repetido ate 12 vezes
//   T  endereco(6) quantidade(2) bytes(2 digitos cada)
//   M  endereco(6) meios-bytes(2) [sinal(1) simbolo]
//   E  [endereco(6)]
//
// Linha em branco e linha que comeca com '.', '#' ou ';' sao comentario.
// Cada erro diz a linha do arquivo.

public final class LeitorObjeto {

    private LeitorObjeto() { }

    public static List<ModuloObjeto> lerArquivo(File arquivo) {
        try {
            String texto = new String(Files.readAllBytes(arquivo.toPath()), StandardCharsets.UTF_8);
            return ler(Arrays.asList(texto.split("\\r?\\n")));
        } catch (IOException e) {
            throw new ErroCarga("nao foi possivel ler o arquivo: " + e.getMessage());
        }
    }

    public static List<ModuloObjeto> ler(List<String> linhas) {
        List<ModuloObjeto> modulos = new ArrayList<>();
        ModuloObjeto atual = null;
        for (int k = 0; k < linhas.size(); k++) {
            String linha = linhas.get(k).trim();
            if (linha.isEmpty() || linha.startsWith(".") || linha.startsWith("#") || linha.startsWith(";")) {
                continue;
            }
            char tipo = Character.toUpperCase(linha.charAt(0));
            String corpo = linha.substring(1).replace("^", "");
            try {
                if (tipo == 'H') {
                    if (atual != null) {
                        throw new ErroCarga("falta o registro E do modulo " + atual.nome + " antes deste H");
                    }
                    atual = lerH(corpo);
                    continue;
                }
                if (atual == null) {
                    throw new ErroCarga("registro " + tipo + " antes do registro H");
                }
                switch (tipo) {
                    case 'D':
                        lerD(corpo, atual);
                        break;
                    case 'R':
                        lerR(corpo, atual);
                        break;
                    case 'T':
                        lerT(corpo, atual);
                        break;
                    case 'M':
                        lerM(corpo, atual);
                        break;
                    case 'E':
                        atual.execucao = corpo.trim().isEmpty() ? null : hex(corpo, 0, 6);
                        atual.validar();
                        modulos.add(atual);
                        atual = null;
                        break;
                    default:
                        throw new ErroCarga("tipo de registro desconhecido: " + tipo);
                }
            } catch (ErroCarga e) {
                throw new ErroCarga("linha " + (k + 1) + ": " + e.getMessage());
            }
        }
        if (atual != null) {
            throw new ErroCarga("falta o registro E no fim do modulo " + atual.nome);
        }
        if (modulos.isEmpty()) {
            throw new ErroCarga("o arquivo nao tem nenhum programa objeto (registro H)");
        }
        return modulos;
    }

    private static ModuloObjeto lerH(String corpo) {
        exigir(corpo, 18, 'H');
        ModuloObjeto m = new ModuloObjeto();
        m.nome = corpo.substring(0, 6).trim();
        m.inicio = hex(corpo, 6, 12);
        m.tamanho = hex(corpo, 12, 18);
        return m;
    }

    private static void lerD(String corpo, ModuloObjeto m) {
        if (corpo.isEmpty() || corpo.length() % 12 != 0) {
            throw new ErroCarga("registro D mal formado: cada simbolo ocupa 12 colunas"
                    + " (6 do nome e 6 do endereco)");
        }
        for (int k = 0; k < corpo.length(); k += 12) {
            String nome = corpo.substring(k, k + 6).trim();
            if (nome.isEmpty()) {
                throw new ErroCarga("registro D com nome vazio");
            }
            if (m.definicoes.containsKey(nome)) {
                throw new ErroCarga("simbolo repetido no registro D: " + nome);
            }
            m.definicoes.put(nome, hex(corpo, k + 6, k + 12));
        }
    }

    private static void lerR(String corpo, ModuloObjeto m) {
        for (int k = 0; k < corpo.length(); k += 6) {
            String nome = corpo.substring(k, Math.min(k + 6, corpo.length())).trim();
            if (!nome.isEmpty()) {
                m.referencias.add(nome);
            }
        }
    }

    private static void lerT(String corpo, ModuloObjeto m) {
        exigir(corpo, 8, 'T');
        int endereco = hex(corpo, 0, 6);
        int quantos = hex(corpo, 6, 8);
        String codigo = corpo.substring(8).trim();
        if (codigo.length() != 2 * quantos) {
            throw new ErroCarga("o registro T diz " + quantos + " bytes, mas traz "
                    + codigo.length() + " digitos (seriam " + 2 * quantos + ")");
        }
        int[] bytes = new int[quantos];
        for (int k = 0; k < quantos; k++) {
            bytes[k] = hex(codigo, 2 * k, 2 * k + 2);
        }
        ModuloObjeto.Texto t = new ModuloObjeto.Texto(endereco, bytes);
        m.validarTexto(t);
        m.textos.add(t);
    }

    private static void lerM(String corpo, ModuloObjeto m) {
        exigir(corpo, 8, 'M');
        int endereco = hex(corpo, 0, 6);
        int meiosBytes = hex(corpo, 6, 8);
        if (meiosBytes < 1 || meiosBytes > 6) {
            throw new ErroCarga("campo de " + meiosBytes + " meios-bytes no registro M (use 05 ou 06)");
        }
        char sinal = '+';
        String simbolo = null;
        String resto = corpo.substring(8).trim();
        if (!resto.isEmpty()) {
            sinal = resto.charAt(0);
            simbolo = resto.substring(1).trim();
            if ((sinal != '+' && sinal != '-') || simbolo.isEmpty()) {
                throw new ErroCarga("registro M mal formado: depois do tamanho vem + ou - e o simbolo");
            }
        }
        ModuloObjeto.Modificacao md = new ModuloObjeto.Modificacao(endereco, meiosBytes, sinal, simbolo);
        m.validarModificacao(md);
        m.modificacoes.add(md);
    }

    private static void exigir(String corpo, int colunas, char tipo) {
        if (corpo.length() < colunas) {
            throw new ErroCarga("registro " + tipo + " incompleto");
        }
    }

    private static int hex(String texto, int de, int ate) {
        if (texto.length() < ate) {
            throw new ErroCarga("registro incompleto");
        }
        int valor = 0;
        for (int k = de; k < ate; k++) {
            int digito = Character.digit(texto.charAt(k), 16);
            if (digito < 0) {
                throw new ErroCarga("valor hexadecimal invalido: " + texto.substring(de, ate));
            }
            valor = valor * 16 + digito;
        }
        return valor;
    }
}