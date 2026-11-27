package sicxe.carregador;

import sicxe.maquina.ErroExecucao;

// Erro encontrado ao ler ou carregar um programa objeto: registro mal
// formado, programa que nao cabe na memoria, referencia externa que so o
// ligador resolve...
// E filho do ErroExecucao porque o carregador da Etapa 1 ja avisava os
// erros de carga com ele, e a janela do simulador ja sabe mostrar.

public class ErroCarga extends ErroExecucao {
    public ErroCarga(String mensagem) {
        super(mensagem);
    }
}
