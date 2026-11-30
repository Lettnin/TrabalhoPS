. Teste 1 do ligador - PROGB, o segundo programa da Fig. 3.8 do Beck.
. As mesmas expressoes do PROGA, agora com outros simbolos externos.
PROGB    START   0
         EXTDEF  LISTB,ENDB
         EXTREF  LISTA,ENDA,LISTC,ENDC
         RESB    54
REF1     +LDA    LISTA                    . 03100000
REF2     LDT     LISTB+4                  . 772027
REF3     +LDX    #ENDA-LISTA              . 05100000
         RESB    31
LISTB    EQU     *
         RESB    16
ENDB     EQU     *
REF4     WORD    ENDA-LISTA+LISTC         . 000000
REF5     WORD    ENDC-LISTC-10            . FFFFF6
REF6     WORD    ENDC-LISTC+LISTA-1       . FFFFFF
REF7     WORD    ENDA-LISTA-ENDB+LISTB    . FFFFF0
REF8     WORD    LISTB-LISTA              . 000060
         END
