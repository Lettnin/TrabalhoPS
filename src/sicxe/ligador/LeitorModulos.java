package sicxe.ligador;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import sicxe.carregador.LeitorObjeto;
import sicxe.carregador.ModuloObjeto;
import sicxe.macro.MacroMontador;
import sicxe.montador.Montador;

// Le os modulos que vao para o ligador.
//   .obj -> lido direto pelo LeitorObjeto;
//   .asm -> passa antes pelo processador de macros e pelo montador (o
//           MacroMontador da Etapa 3), sem gravar nada no disco.
// Assim da para ligar direto os fontes: e a esteira inteira do trabalho,
// macros -> montador -> ligador -> carregador.

public final class LeitorModulos {

    private LeitorModulos() { }

    public static List<ModuloObjeto> ler(File arquivo) {
        if (!arquivo.getName().toLowerCase().endsWith(".asm")) {
            return LeitorObjeto.lerArquivo(arquivo);
        }
        MacroMontador.Resultado r;
        try {
            r = new MacroMontador().processar(Montador.lerLinhas(arquivo));
        } catch (IOException e) {
            throw new ErroLigacao("nao foi possivel ler " + arquivo.getName() + ": " + e.getMessage());
        }
        if (r.temErros()) {
            List<String> erros = r.erros();
            throw new ErroLigacao(arquivo.getName() + " nao montou: " + erros.get(0)
                    + (erros.size() > 1 ? " (e mais " + (erros.size() - 1) + " erro(s))" : ""));
        }
        return LeitorObjeto.ler(Arrays.asList(r.montagem.programaObjeto.split("\n")));
    }

    public static List<ModuloObjeto> lerTodos(List<File> arquivos) {
        List<ModuloObjeto> modulos = new ArrayList<>();
        for (File arquivo : arquivos) {
            modulos.addAll(ler(arquivo));
        }
        return modulos;
    }
}
