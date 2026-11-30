package sicxe.montador;

import java.io.File;
import java.io.IOException;

// Monta um fonte pelo terminal, sem interface grafica:
//   java -cp bin sicxe.montador.MontadorConsole testes/montador/01-soma.asm
// Mostra a listagem e o programa objeto e grava o .lst e o .obj ao lado do fonte.
// Depois, o .obj roda no TesteConsole ou no simulador, como qualquer programa.

public class MontadorConsole {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Uso: java -cp bin sicxe.montador.MontadorConsole <arquivo.asm>");
            return;
        }
        File fonte = new File(args[0]);
        Montador.Resultado r;
        try {
            r = new Montador().montarArquivo(fonte);
        } catch (IOException e) {
            System.out.println("Nao foi possivel ler o arquivo: " + e.getMessage());
            System.exit(1);
            return;
        }

        System.out.println(r.listagem);
        if (r.temErros()) {
            System.out.println(r.erros.size() + " erro(s):");
            for (String erro : r.erros) {
                System.out.println("  " + erro);
            }
            System.out.println("O programa objeto NAO foi gerado.");
            System.exit(1);
        }
        System.out.println("Programa objeto (" + Montador.semExtensao(fonte.getPath()) + ".obj):");
        System.out.print(r.programaObjeto);
    }
}
