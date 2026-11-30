. Teste 1 do ligador - PROGC, o terceiro programa da Fig. 3.8 do Beck.
PROGC    START   0
         EXTDEF  LISTC,ENDC
         EXTREF  LISTA,ENDA,LISTB,ENDB
         RESB    24
REF1     +LDA    LISTA                    . 03100000
REF2     +LDT    LISTB+4                  . 77100004
REF3     +LDX    #ENDA-LISTA              . 05100000
         RESB    12
LISTC    EQU     *
         RESB    18
ENDC     EQU     *
REF4     WORD    ENDA-LISTA+LISTC         . 000030
REF5     WORD    ENDC-LISTC-10            . 000008
REF6     WORD    ENDC-LISTC+LISTA-1       . 000011
REF7     WORD    ENDA-LISTA-ENDB+LISTB    . 000000
REF8     WORD    LISTB-LISTA              . 000000
         END
