. Teste 2 do ligador - o programa principal. Chama a sub-rotina SOMAV, que
. esta em outro modulo (02-somav.asm), e usa o VETOR, que esta num terceiro
. (02-dados.asm). Ligar os tres, nesta ordem.
.   SOMAV e nome de modulo: e externo sem precisar de EXTDEF (Beck, 2.3.5).
.   VETOR e FIMV vem do EXTDEF do modulo DADOS.
PRINC    START   0
         EXTREF  SOMAV,VETOR,FIMV
         +JSUB   SOMAV          . A = soma do vetor (M +SOMAV)
         STA     TOTAL          . TOTAL = 5 + 10 + 15 + 20 = 50
         LDA     @PULT          . PULT guarda o endereco do ultimo elemento
         STA     ULTIMO         . ULTIMO = 20
         LDA     BYTES
         STA     TAMVET         . TAMVET = 12 (bytes do vetor)
         CLEAR   L
         RSUB                   . L = 0: fim do programa
PULT     WORD    VETOR+9        . M +VETOR: continua relocavel depois de ligado
BYTES    WORD    FIMV-VETOR     . M +FIMV e -VETOR: vira numero fixo na ligacao
TOTAL    RESW    1
ULTIMO   RESW    1
TAMVET   RESW    1
         END     PRINC
