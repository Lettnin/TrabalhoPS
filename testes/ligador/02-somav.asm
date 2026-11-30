. Teste 2 do ligador - a sub-rotina SOMAV: A = soma das TAM palavras do
. VETOR. VETOR e TAM estao no modulo DADOS. Volta com RSUB (o L veio do
. +JSUB do PRINC). END sem operando: o registro E sai sem endereco.
SOMAV    START   0
         EXTREF  VETOR,TAM
         CLEAR   A
         CLEAR   X
         LDS     #3             . cada elemento tem 3 bytes
         +LDT    TAM            . T = quantidade de elementos (M +TAM)
         MULR    S,T            . T = 3 x quantidade = bytes do vetor
LACO     +ADD    VETOR,X        . A = A + VETOR[X] (M +VETOR, indexado)
         ADDR    S,X            . X = X + 3
         COMPR   X,T
         JLT     LACO
         RSUB
         END
