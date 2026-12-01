. Erro esperado (montador): linha 6: simbolo externo so no formato 4: use +LDA LISTA
. O endereco de um simbolo de outro modulo nao tem relacao com o PC nem com
. a base: so cabe nos 20 bits do formato 4.
F3EXT    START   0
         EXTREF  LISTA
         LDA     LISTA
         RSUB
         END
