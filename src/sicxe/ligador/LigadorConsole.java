package sicxe.ligador;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import sicxe.carregador.EscritorObjeto;
import sicxe.carregador.ModuloObjeto;
import sicxe.maquina.ErroExecucao;
import sicxe.montador.Montador;

// O ligador pelo terminal:
//
//   java -cp bin sicxe.ligador.LigadorConsole testes/ligador/01-proga.asm testes/ligador/01-progb.asm testes/ligador/01-progc.asm
//
// Cada modulo pode ser .asm (passa pelas macros e pelo montador) ou .obj.
// Mostra a tabela de simbolos globais (o mapa de carga) e o programa
// ligado, e grava o programa ligado como LIGADO.OBJ na pasta do primeiro
// modulo. Com -b ENDERECO (hexadecimal), liga a partir desse endereco em vez
// de 0: com -b 4000, o mapa de carga fica igual ao da secao 3.2.3 do Beck.

public class LigadorConsole {

    public static final String ARQUIVO_LIGADO = "LIGADO.OBJ";

    public static void main(String[] args) {
        int base = 0;
        int k = 0;
        try {
            if (args.length >= 2 && args[0].equals("-b")) {
                base = Integer.parseInt(args[1], 16);
                k = 2;
            }
        } catch (NumberFormatException e) {
            System.out.println("Endereco base invalido (use hexadecimal): " + args[1]);
            System.exit(1);
        }
        if (args.length - k < 1) {
            System.out.println("Uso: java -cp bin sicxe.ligador.LigadorConsole [-b ENDERECO] modulo1 modulo2 ...");
            System.out.println("  modulo: .asm ou .obj; o programa ligado e gravado como " + ARQUIVO_LIGADO);
            return;
        }

        List<File> arquivos = new ArrayList<>();
        for (int j = k; j < args.length; j++) {
            arquivos.add(new File(args[j]));
        }
        List<ModuloObjeto> modulos;
        try {
            modulos = LeitorModulos.lerTodos(arquivos);
        } catch (ErroLigacao | ErroExecucao e) {
            System.out.println("Erro ao ler os modulos: " + e.getMessage());
            System.exit(1);
            return;
        }

        System.out.println(modulos.size() + " modulo(s):");
        for (ModuloObjeto m : modulos) {
            System.out.println("--- " + m.nome);
            System.out.print(EscritorObjeto.escrever(m));
        }

        Ligador.Resultado r = new Ligador().ligar(modulos, base);
        System.out.println("\nMapa de carga (tabela de simbolos globais):");
        System.out.print(r.tsg.mapaDeCarga());
        if (r.temErros()) {
            System.out.println("\n" + r.erros.size() + " erro(s):");
            for (String erro : r.erros) {
                System.out.println("  " + erro);
            }
            System.out.println("O programa ligado NAO foi gerado.");
            System.exit(1);
        }

        File saida = new File(arquivos.get(0).getAbsoluteFile().getParentFile(), ARQUIVO_LIGADO);
        try {
            Montador.gravar(saida, r.programaObjeto);
        } catch (IOException e) {
            System.out.println("Nao foi possivel gravar " + saida.getPath() + ": " + e.getMessage());
            System.exit(1);
        }
        System.out.println("\nPrograma ligado (" + saida.getPath() + "):");
        System.out.print(r.programaObjeto);
    }
}