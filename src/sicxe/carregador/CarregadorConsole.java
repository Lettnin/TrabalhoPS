package sicxe.carregador;

import java.io.File;

import sicxe.cpu.CPU;
import sicxe.maquina.ErroExecucao;
import sicxe.maquina.Memoria;
import sicxe.maquina.Palavra;
import sicxe.maquina.Registradores;

// O carregador relocador pelo terminal, para testar sem a janela:
//
//   java -cp bin sicxe.carregador.CarregadorConsole testes/carregador/01-relocacao.obj 4000 4029 402C
//
// Carrega o programa a partir de 4000, executa e mostra as palavras pedidas
// (enderecos em hexadecimal, ja na memoria). Com -n antes do arquivo, so
// carrega e mostra a memoria, sem executar: serve para programas que nao
// foram feitos para rodar, como o exemplo do Beck no ligador.

public class CarregadorConsole {

    private static final int LIMITE_DE_INSTRUCOES = 100000;

    public static void main(String[] args) {
        int k = 0;
        boolean executar = true;
        if (args.length > 0 && args[0].equals("-n")) {
            executar = false;
            k = 1;
        }
        if (args.length - k < 2) {
            System.out.println("Uso: java -cp bin sicxe.carregador.CarregadorConsole [-n] <arquivo.obj> <endereco de carga> [end1 end2 ...]");
            System.out.println("  enderecos em hexadecimal; -n so carrega, sem executar");
            return;
        }

        Memoria mem = new Memoria();
        Registradores regs = new Registradores();
        CPU cpu = new CPU(mem, regs);
        CarregadorRelocador.Resultado r;
        try {
            int endereco = Integer.parseInt(args[k + 1], 16);
            r = new CarregadorRelocador().carregar(new File(args[k]), mem, endereco);
        } catch (NumberFormatException e) {
            System.out.println("Endereco de carga invalido (use hexadecimal): " + args[k + 1]);
            System.exit(1);
            return;
        } catch (ErroExecucao e) {
            System.out.println("Erro ao carregar: " + e.getMessage());
            System.exit(1);
            return;
        }

        System.out.println("Programa " + r.nomePrograma + ": montado em " + Palavra.hex(r.enderecoMontado, 6)
                + ", carregado em " + Palavra.hex(r.enderecoCarga, 6)
                + " (constante de relocacao " + comSinal(r.constante) + ")");
        System.out.println("  " + r.bytesCarregados + " bytes carregados, " + r.modificacoes
                + " registro(s) M aplicado(s), execucao em " + Palavra.hex(r.enderecoExecucao, 6));

        if (executar) {
            cpu.prepararExecucao(r.enderecoExecucao);
            cpu.executarTudo(LIMITE_DE_INSTRUCOES);
            System.out.println(cpu.getMensagem());
        }
        for (int j = k + 2; j < args.length; j++) {
            try {
                int endereco = Integer.parseInt(args[j], 16);
                int palavra = mem.lerPalavra(endereco);
                System.out.println("  memoria[" + Palavra.hex(endereco, 6) + "] = " + Palavra.hex(palavra, 6)
                        + "  (" + Palavra.paraSinalizado(palavra) + ")");
            } catch (NumberFormatException e) {
                System.out.println("  endereco invalido (use hexadecimal): " + args[j]);
            } catch (ErroExecucao e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // A constante pode ser negativa: programa montado em 1000 e carregado em 0.
    private static String comSinal(int valor) {
        return (valor < 0 ? "-" : "+") + Palavra.hex(Math.abs(valor), 6);
    }
}
