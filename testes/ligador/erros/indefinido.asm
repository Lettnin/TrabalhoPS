. Erro esperado (ligador): modulo INDEF: simbolo externo indefinido: NADA
. Monta sem erro: o montador nao tem como saber se outro modulo define NADA.
. Quem descobre e o ligador, na Passagem 2.
INDEF    START   0
         EXTREF  NADA
         +JSUB   NADA
         CLEAR   L
         RSUB
         END     INDEF
