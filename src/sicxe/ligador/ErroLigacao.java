package sicxe.ligador;

// Erro encontrado pelo ligador: simbolo externo indefinido ou duplicado,
// modulo sem nome, modulo .asm com erro de montagem...
// Quem lanca nao precisa parar tudo: o Ligador junta as mensagens e mostra
// todas de uma vez, como o montador faz com o ErroMontagem.

public class ErroLigacao extends RuntimeException {
    public ErroLigacao(String mensagem) {
        super(mensagem);
    }
}
