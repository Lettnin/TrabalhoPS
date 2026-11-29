. Teste 3 das macros - definicao aninhada e redefinicao (exemplo SCALE dos
. slides). ESCALA nao gera codigo: ela DEFINE as macros MULESC e DIVESC,
. com o numero de bits do deslocamento ja trocado pelo parametro &N.
. Antes de ESCALA ser chamada, MULESC nao existe. Cada chamada de ESCALA
. define MULESC de novo, com outro &N (redefinicao).
.   MULESC A,B,C:  C = (A * B) deslocado &N bits para a direita
.   DIVESC A,B,C:  C = (A * B) deslocado &N bits para a esquerda
TESTE3   START   0
.         ESCALA  2             . define MULESC e DIVESC com &N = 2
.         MULESC  P,Q,R1        . R1 = 60 / 4 = 15
         LDA     P
         MUL     Q
         SHIFTR  A,2
         STA     R1
.         DIVESC  P,Q,R2        . R2 = 60 * 4 = 240
         LDA     P
         MUL     Q
         SHIFTL  A,2
         STA     R2
.         ESCALA  3             . redefine as duas com &N = 3
.         MULESC  P,Q,R3        . R3 = 60 / 8 = 7
         LDA     P
         MUL     Q
         SHIFTR  A,3
         STA     R3
         RSUB
P        WORD    6
Q        WORD    10
R1       RESW    1
R2       RESW    1
R3       RESW    1
         END     TESTE3
