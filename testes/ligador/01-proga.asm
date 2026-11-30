. Teste 1 do ligador - PROGA, o primeiro dos tres programas da Fig. 3.8 do
. Beck (secao 3.2.2). Os trechos que o livro omite (as linhas com '.')
. viraram RESB, para cada linha ficar no mesmo endereco do livro. O REF7 do
. livro tem parenteses, que o nosso montador nao aceita: ENDA-LISTA-(ENDB-LISTB)
. foi escrito ENDA-LISTA-ENDB+LISTB, que da o mesmo valor.
. Nao e um programa para rodar: o teste e ligar os tres e conferir a memoria.
PROGA    START   0
         EXTDEF  LISTA,ENDA
         EXTREF  LISTB,ENDB,LISTC,ENDC
         RESB    32
REF1     LDA     LISTA                    . 03201D
REF2     +LDT    LISTB+4                  . 77100004
REF3     LDX     #ENDA-LISTA              . 050014
         RESB    22
LISTA    EQU     *
         RESB    20
ENDA     EQU     *
REF4     WORD    ENDA-LISTA+LISTC         . 000014
REF5     WORD    ENDC-LISTC-10            . FFFFF6
REF6     WORD    ENDC-LISTC+LISTA-1       . 00003F
REF7     WORD    ENDA-LISTA-ENDB+LISTB    . 000014
REF8     WORD    LISTB-LISTA              . FFFFC0
         END     REF1
