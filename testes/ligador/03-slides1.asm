. Teste 3 do ligador - a notacao dos slides: INTUSE (o nome vai no rotulo)
. e INTDEF. PROG2 e TABLE sao usados aqui e definidos no outro modulo
. (03-slides2.asm), como no exemplo dos slides.
PROG1    START   0
PROG2    INTUSE
TABLE    INTUSE
         INTDEF  RESULT
         +LDA    TABLE+3        . A = segundo elemento da TABLE = 7
         +JSUB   PROG2          . PROG2 dobra o A
         STA     RESULT         . RESULT = 14
         CLEAR   L
         RSUB
RESULT   RESW    1
         END     PROG1
