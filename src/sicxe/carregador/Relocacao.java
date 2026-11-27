package sicxe.carregador;

import sicxe.maquina.Memoria;

// O campo de um registro M. "M^000007^05" quer dizer: o campo de 5
// meios-bytes que comeca no byte 000007. Meio-byte e um digito hexadecimal
// (4 bits).
//
//   +JSUB DOBRA  ->  4B 10 00 0E     o campo de 5 meios-bytes e o endereco de
//                       -- -- --     20 bits do formato 4. Ele comeca na
//                        ^           metade de baixo do byte 1: a metade de
//                    x b p e         cima (x b p e) fica de fora.
//
//   PONT WORD VALOR -> 00 00 1B      6 meios-bytes: a palavra inteira.
//
// Com numero impar de meios-bytes, o campo comeca na metade de baixo do
// primeiro byte (Beck, secao 2.2.2). Somar no campo nao mexe no que esta
// fora dele: no formato 4, os bits x b p e continuam iguais.
//
// O carregador relocador soma a constante de relocacao; o ligador soma ou
// subtrai o endereco de um simbolo externo. Os dois usam este mesmo metodo.

public final class Relocacao {

    private Relocacao() { }

    // Quantos bytes o campo ocupa: 5 ou 6 meios-bytes -> 3 bytes.
    public static int bytesDoCampo(int meiosBytes) {
        return (meiosBytes + 1) / 2;
    }

    public static int lerCampo(Memoria mem, int endereco, int meiosBytes) {
        validar(meiosBytes);
        int valor = 0;
        for (int k = 0; k < bytesDoCampo(meiosBytes); k++) {
            valor = (valor << 8) | mem.lerByte(endereco + k);
        }
        return valor & mascara(meiosBytes);
    }

    // Soma 'valor' (que pode ser negativo) ao campo. A conta fica dentro do
    // campo: o vai-um que passa dele e descartado, como numa soma da maquina.
    public static void somarNoCampo(Memoria mem, int endereco, int meiosBytes, int valor) {
        validar(meiosBytes);
        int bytes = bytesDoCampo(meiosBytes);
        int atual = 0;
        for (int k = 0; k < bytes; k++) {
            atual = (atual << 8) | mem.lerByte(endereco + k);
        }
        int mascara = mascara(meiosBytes);
        int novo = (atual & ~mascara) | ((atual + valor) & mascara);
        for (int k = bytes - 1; k >= 0; k--) {
            mem.escreverByte(endereco + k, novo & 0xFF);
            novo >>= 8;
        }
    }

    // 5 meios-bytes -> 0xFFFFF (20 bits ligados); 6 -> 0xFFFFFF.
    private static int mascara(int meiosBytes) {
        return (int) ((1L << (4 * meiosBytes)) - 1);
    }

    private static void validar(int meiosBytes) {
        if (meiosBytes < 1 || meiosBytes > 6) {
            throw new ErroCarga("campo de " + meiosBytes + " meios-bytes no registro M"
                    + " (o SIC/XE usa 05, no formato 4, ou 06, numa palavra)");
        }
    }
}
