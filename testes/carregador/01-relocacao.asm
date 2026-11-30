. Teste 1 do carregador - o que muda e o que nao muda quando o programa e
. carregado em outro endereco. Carregar em 0000 e em 4000: os resultados sao
. os mesmos, cada um no seu lugar.
.   LDA VALOR (relativo ao PC): nao muda, o deslocamento e o mesmo.
.   +JSUB DOBRA (formato 4 com rotulo): muda; registro M de 5 meios-bytes.
.   PONT WORD VALOR (palavra com rotulo): muda; registro M de 6 meios-bytes.
.   ADD #5 (imediato com numero): nao muda.
RELOC    START   0
         LDA     VALOR          . A = 21
         +JSUB   DOBRA          . formato 4: endereco inteiro, gera M
         STA     DOBRO          . DOBRO = 42
         LDA     @PONT          . PONT guarda o endereco de VALOR: A = 21
         ADD     #5             . A = 26
         STA     MAIS5          . MAIS5 = 26
         CLEAR   L
         RSUB                   . L = 0: fim do programa
DOBRA    ADDR    A,A            . A = A + A
         RSUB                   . volta para o endereco guardado em L
VALOR    WORD    21
PONT     WORD    VALOR          . guarda um endereco: gera M
DOBRO    RESW    1
MAIS5    RESW    1
         END     RELOC
