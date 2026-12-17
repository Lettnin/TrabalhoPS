# Simulador SIC/XE — Programação de Sistemas (UFPel)

Programação de Sistemas — CDTec/UFPel · Prof. Me. Anderson Priebe Ferrugem

**Integrantes:**

- Arthur Campello Gausmann
- Arthur Trettin
- Eduardo Goulart
- João Marcelo Bitar
- Pedro de Freitas Scheeren
- Samuel Lettnin da Rosa
- Victor de Melo Mariano da Silva

A partir da seção 5, cada seção do [`DOCUMENTACAO.md`](DOCUMENTACAO.md) traz no título o nome de quem desenvolveu aquela parte.

---

O trabalho é um sistema completo para o computador hipotético SIC/XE do livro *System Software: An Introduction to Systems Programming*, de Leland L. Beck, em Java, com interface gráfica:

| Etapa | O que faz | Pacotes |
|---|---|---|
| 1 | **Simulador**: memória, registradores, CPU com o conjunto de instruções do SIC/XE e carregador absoluto | `sicxe.maquina`, `sicxe.cpu`, `sicxe.io`, `sicxe.gui` |
| 2 | **Montador** de duas passagens: transforma o fonte em assembly no programa objeto | `sicxe.montador` |
| 3 | **Processador de macros** de uma passagem, com definições e chamadas aninhadas | `sicxe.macro` |
| 4 | **Carregador relocador** e **ligador** de duas passagens | `sicxe.carregador`, `sicxe.ligador` |

O caminho de um programa:

```
fonte .asm -> processador de macros -> montador -> programa objeto .obj
           -> ligador (se forem vários módulos) -> carregador -> memória -> CPU
```

A documentação das estruturas de dados, das funções e das estratégias está em [`DOCUMENTACAO.md`](DOCUMENTACAO.md).

---

## Requisitos

- Java JDK 11 ou mais novo (testado com o OpenJDK 25). Não usa Maven nem Gradle.
- Os comandos abaixo são rodados **na pasta do projeto** (a que tem `src/` e `testes/`).

## Compilar e executar

Linux e Mac:

```bash
bash compilar.sh
java -cp bin sicxe.Main
```

Windows (Prompt de Comando):

```bat
compilar.bat
java -cp bin sicxe.Main
```

Os scripts compilam todos os `.java` de `src/` para a pasta `bin/`. Sem eles, os mesmos passos à mão:

```bash
mkdir -p bin
javac -encoding UTF-8 -d bin $(find src -name "*.java")
```

```bat
if not exist bin mkdir bin
dir /s /b src\*.java > fontes.txt
javac -encoding UTF-8 -d bin @fontes.txt
del fontes.txt
```

### Gerar o executável (`.jar`)

Depois de compilar:

```bash
jar --create --file simulador-sicxe.jar --main-class sicxe.Main -C bin .
java -jar simulador-sicxe.jar
```

O mesmo `.jar` também roda as ferramentas de terminal, trocando `-cp bin` por `-cp simulador-sicxe.jar` nos comandos da seção "Pelo terminal".

---

## Usando a interface

### Simulador (janela principal)

| Controle | O que faz |
|---|---|
| **Carregar programa** | Abre um `.hex` (formato da Etapa 1) ou um `.obj` (programa objeto do montador ou do ligador) e põe na memória |
| **Carga em** | Endereço, em hexadecimal, onde um `.obj` vai ficar. Com endereço, o carregador relocador corrige os campos dos registros M. Vazio, o programa vai para o endereço do `START`. Os `.hex` sempre vão para o endereço escrito neles |
| **Passo** | Executa uma instrução |
| **Rodar / Parar** | Executa instrução por instrução, no ritmo do **Intervalo (ms)** |
| **Reset** | Carrega de novo o último programa, no mesmo endereço |
| **Montador** | Abre a janela do montador |
| **Ligador** | Abre a janela do ligador |

A tela mostra a memória (os bytes escritos pela última instrução ficam destacados), os registradores (os que mudaram ficam em verde), o histórico de execução, a última instrução executada e a situação da CPU. A execução para no `RSUB` com `L = 0`, num `J` para a própria instrução ou num erro (opcode desconhecido, divisão por zero, endereço fora da memória), e a mensagem aparece embaixo.

### Montador

| Controle | O que faz |
|---|---|
| **Abrir .asm** | Abre um fonte no editor, à esquerda |
| **Salvar** | Grava o que está no editor no arquivo |
| **Montar** | Expande as macros e monta o que está no editor (mesmo sem salvar) |
| **Carregar no simulador** | Manda o programa objeto para o simulador, no endereço do campo **Carga em** do simulador |

As abas mostram a **Listagem** (endereço, código objeto e fonte, com os erros embaixo da linha), a **Tabela de simbolos** (relativo, absoluto ou externo), o **Programa objeto**, o **Fonte expandido** (o texto que o processador de macros entregou ao montador) e a **Tabela de macros** (cada macro com o esqueleto guardado). Os erros dizem de onde vieram: `macros, linha N` conta as linhas do fonte; `montador (MASMAPRG.ASM), linha N` conta as linhas do fonte expandido. Se o fonte já tem arquivo, o **Montar** grava o fonte expandido como `MASMAPRG.ASM` na mesma pasta.

### Ligador

| Controle | O que faz |
|---|---|
| **Adicionar modulos** | Acrescenta `.asm` (que passam pelas macros e pelo montador, sem gravar nada) ou `.obj` |
| **Remover**, **Subir**, **Descer** | Ajustam a lista. A ordem da lista é a ordem dos módulos na memória |
| **Carga em** | Endereço a partir do qual os módulos são ligados e carregados |
| **Ligar** | Liga os módulos |
| **Carregar no simulador** | Põe o programa ligado na memória do simulador, no endereço do campo |

As abas mostram o **Mapa de carga** (a tabela de símbolos globais: cada módulo com endereço e tamanho, e os símbolos externos de cada um), o **Programa ligado** e o **Objeto dos modulos**.

---

## Pelo terminal

| Ferramenta | Uso | O que faz |
|---|---|---|
| `sicxe.io.TesteConsole` | `arquivo [end1 end2 ...]` | Carrega um `.hex` ou `.obj` no endereço do programa (carregador absoluto), executa mostrando cada instrução e os registradores, e no fim mostra as palavras de memória pedidas |
| `sicxe.montador.MontadorConsole` | `arquivo.asm` | Monta um fonte sem macros. Mostra a listagem e o programa objeto, e grava o `.lst` e o `.obj` ao lado do fonte |
| `sicxe.macro.MacroConsole` | `arquivo.asm` | Expande as macros e monta. Mostra a tabela de macros e a listagem, e grava na pasta do fonte o `MASMAPRG.ASM`, o `.lst` e o `.obj`. Serve também para programas sem macros |
| `sicxe.carregador.CarregadorConsole` | `[-n] arquivo.obj endereco [end1 end2 ...]` | Carrega com o carregador relocador no endereço pedido, executa e mostra as palavras pedidas. Com `-n`, só carrega, sem executar |
| `sicxe.ligador.LigadorConsole` | `[-b endereco] modulo1 modulo2 ...` | Liga os módulos (`.asm` ou `.obj`), mostra o mapa de carga e grava o programa ligado como `LIGADO.OBJ` na pasta do primeiro módulo. Com `-b`, liga a partir do endereço; sem ele, a partir de 0 |

Todos os endereços são em hexadecimal. Exemplo:

```bash
java -cp bin sicxe.macro.MacroConsole testes/macros/01-soma.asm
java -cp bin sicxe.io.TesteConsole testes/macros/01-soma.obj 001B 001E
```

---

## Testes e resultados esperados

Cada pasta de `testes/` tem programas que funcionam e uma pasta `erros/` com programas errados de propósito. A primeira linha de cada arquivo de erro diz a mensagem esperada.

### Etapa 1: simulador (`testes/`)

```bash
java -cp bin sicxe.io.TesteConsole testes/01-soma.hex 0100
java -cp bin sicxe.io.TesteConsole testes/02-laco.hex 002B
java -cp bin sicxe.io.TesteConsole testes/03-enderecamento.hex 1027 102A 1033
java -cp bin sicxe.io.TesteConsole testes/04-bytes-e-sinal.hex 0030 0036 0039
```

| Teste | O que exercita | Resultado esperado |
|---|---|---|
| `01-soma.hex` | imediato, direto, parada por `RSUB` | mem[0100] = `000008` |
| `02-laco.hex` | laço, indexado, formato 2, deslocamento negativo | mem[002B] = `00000F` (1+2+3+4+5) |
| `03-enderecamento.hex` | formato 4, base, PC, indireto, sub-rotina | `00000E` (14), `000063` (99), `000007` |
| `04-bytes-e-sinal.hex` | deslocamento de bits, negativo, byte, divisão | `FFFFF1` (−15), byte `41` em 0036, `00000E` (14) |

Erros (`testes/erros/`): `opcode-invalido.hex`, `divisao-por-zero.hex` e `fora-da-memoria.hex`.

### Etapa 2: montador (`testes/montador/`)

```bash
java -cp bin sicxe.montador.MontadorConsole testes/montador/01-soma.asm
java -cp bin sicxe.io.TesteConsole testes/montador/01-soma.obj 0100
java -cp bin sicxe.montador.MontadorConsole testes/montador/02-laco.asm
java -cp bin sicxe.io.TesteConsole testes/montador/02-laco.obj 002B
java -cp bin sicxe.montador.MontadorConsole testes/montador/03-enderecamento.asm
java -cp bin sicxe.io.TesteConsole testes/montador/03-enderecamento.obj 1027 102A 1833
java -cp bin sicxe.montador.MontadorConsole testes/montador/04-bytes-e-sinal.asm
java -cp bin sicxe.io.TesteConsole testes/montador/04-bytes-e-sinal.obj 002D 0033 0036
java -cp bin sicxe.montador.MontadorConsole testes/montador/05-copia-texto.asm
java -cp bin sicxe.io.TesteConsole testes/montador/05-copia-texto.obj 003C
```

| Teste | O que exercita | Resultado esperado |
|---|---|---|
| `01-soma.asm` | o teste 1 da Etapa 1, em assembly | mem[0100] = `000008` |
| `02-laco.asm` | referência futura, indexado, salto para trás | mem[002B] = `00000F` (15) |
| `03-enderecamento.asm` | `START 1000`, `BASE`, formato 4, indireto, registros M | `00000E` (14), `000063` (99), `000007` |
| `04-bytes-e-sinal.asm` | `SHIFTL`/`SHIFTR`, negativo, `BYTE C'ABC'`, divisão | `FFFFF1` (−15), `41` em 0033, `00000E` (14) |
| `05-copia-texto.asm` | `EQU`, `RESB` com símbolo, `BYTE X'...'`, `WORD -1`, `TIX` | mem[003C] = `00000F`, e o texto `SIC/XE NA UFPEL` de 002D a 003B |

Erros (`testes/montador/erros/`): `simbolo-indefinido.asm`, `simbolo-duplicado.asm`, `operacao-invalida.asm` e `fora-do-alcance.asm`.

### Etapa 3: processador de macros (`testes/macros/`)

```bash
java -cp bin sicxe.macro.MacroConsole testes/macros/01-soma.asm
java -cp bin sicxe.io.TesteConsole testes/macros/01-soma.obj 001B 001E
java -cp bin sicxe.macro.MacroConsole testes/macros/02-rotulos.asm
java -cp bin sicxe.io.TesteConsole testes/macros/02-rotulos.obj 0039 003C
java -cp bin sicxe.macro.MacroConsole testes/macros/03-definicao-aninhada.asm
java -cp bin sicxe.io.TesteConsole testes/macros/03-definicao-aninhada.obj 002A 002D 0030
java -cp bin sicxe.macro.MacroConsole testes/macros/04-chamada-aninhada.asm
java -cp bin sicxe.io.TesteConsole testes/macros/04-chamada-aninhada.obj 005D 0060
java -cp bin sicxe.macro.MacroConsole testes/macros/05-palavra-chave.asm
java -cp bin sicxe.io.TesteConsole testes/macros/05-palavra-chave.obj 0030 0033
```

| Teste | O que exercita | Resultado esperado |
|---|---|---|
| `01-soma.asm` | parâmetros posicionais; rótulo na chamada | `00000C` (12) e `000018` (24) |
| `02-rotulos.asm` | rótulo dentro da macro com `.SER` | `000007` (7) e `000010` (16) |
| `03-definicao-aninhada.asm` | macro que define outras macros; redefinição | `00000F` (15), `0000F0` (240) e `000007` (7) |
| `04-chamada-aninhada.asm` | macro que chama outra, definida depois dela | `000019` (25) e `FFFFF0` (−16) |
| `05-palavra-chave.asm` | `MCDEFN`/`MCEND`, palavra-chave, padrão, omitido | `00000E` (14) e `000061` (97) |

Erros (`testes/macros/erros/`): `falta-mend.asm`, `mend-sem-macro.asm`, `parametros-demais.asm`, `macro-recursiva.asm` e `sem-ser.asm`.

### Etapa 4: carregador (`testes/carregador/`)

```bash
java -cp bin sicxe.carregador.CarregadorConsole testes/carregador/01-relocacao.obj 0 0020 0023 0026
java -cp bin sicxe.carregador.CarregadorConsole testes/carregador/01-relocacao.obj 4000 4020 4023 4026
java -cp bin sicxe.carregador.CarregadorConsole testes/montador/03-enderecamento.obj 4000 4027 402A 402D
```

| Teste | Carga em | Resultado esperado |
|---|---|---|
| `01-relocacao.obj` | 0000 | `00001D`, `00002A` (42), `00001A` (26) |
| `01-relocacao.obj` | 4000 | `00401D` (o endereço foi relocado), `00002A` (42), `00001A` (26) |
| `03-enderecamento.obj` (`START 1000`) | 4000 | `00000E` (14), `000063` (99), `004030` |

Erros (`testes/carregador/erros/`, rodar com o endereço `0`): `t-antes-do-h.obj`, `t-fora-do-programa.obj`, `hexadecimal-invalido.obj`, `tamanho-do-t.obj` e `falta-e.obj`.

### Etapa 4: ligador (`testes/ligador/`)

Os três programas do exemplo da seção 3.2 do Beck (Fig. 3.8). Ligados a partir de 4000, o mapa de carga é o da seção 3.2.3 do livro e a memória é a da Fig. 3.10:

```bash
java -cp bin sicxe.ligador.LigadorConsole -b 4000 testes/ligador/01-proga.asm testes/ligador/01-progb.asm testes/ligador/01-progc.asm
java -cp bin sicxe.carregador.CarregadorConsole -n testes/ligador/LIGADO.OBJ 4000 4054 4057 405A 405D 4060
```

Resultado esperado: `004126`, `000008`, `004051`, `000004` e `000083`.

Um programa ligado que roda (o principal chama uma sub-rotina de outro módulo, que soma um vetor de um terceiro):

```bash
java -cp bin sicxe.ligador.LigadorConsole testes/ligador/02-princ.asm testes/ligador/02-somav.asm testes/ligador/02-dados.asm
java -cp bin sicxe.carregador.CarregadorConsole testes/ligador/LIGADO.OBJ 4000 401E 4021 4024
```

Resultado esperado: `000032` (50), `000014` (20) e `00000C` (12).

A notação dos slides (`INTDEF` e `INTUSE`):

```bash
java -cp bin sicxe.ligador.LigadorConsole testes/ligador/03-slides1.asm testes/ligador/03-slides2.asm
java -cp bin sicxe.carregador.CarregadorConsole testes/ligador/LIGADO.OBJ 5000 5010
```

Resultado esperado: `00000E` (14).

Erros (`testes/ligador/erros/`): `indefinido.asm`, `duplicado-1.asm` com `duplicado-2.asm`, `formato3-externo.asm` e `extdef-indefinido.asm`.

---

## Como escrever um programa

```
LOOP     ADD     VETOR,X     . comentario
rotulo   operacao operando
```

- O rótulo começa na coluna 1. Linha sem rótulo começa com espaço ou tab.
- Linha que começa com `.` é comentário; depois do operando, o resto da linha também.
- Números são decimais, menos o operando do `START`, que é hexadecimal.
- `#` imediato, `@` indireto, `,X` indexado, `+` formato 4. O operando não tem espaços.
- Expressões com `+`, `-`, `*`, `/` e `*` sozinho para o endereço atual (sem parênteses).
- Diretivas: `START`, `END`, `BYTE`, `WORD`, `RESB`, `RESW`, `EQU`, `ORG`, `BASE`, `NOBASE`, `EXTDEF`, `EXTREF`, `INTDEF` e `INTUSE`.
- A execução termina no `RSUB` com o registrador `L` valendo 0 (por exemplo, `CLEAR L` antes do último `RSUB`) ou num `J` para a própria linha (`FIM J FIM`).

### Macros

```
SOMA     MACRO   &A,&B,&DEST=TOTAL     . nome no rotulo, parametros formais
         LDA     &A
         ADD     &B
         STA     &DEST
         MEND
         SOMA    PRECO,FRETE           . chamada: &DEST fica com o padrao, TOTAL
```

- `MACRO`/`MEND` (livro do Beck) ou `MCDEFN`/`MCEND` (slides).
- Parâmetros posicionais (`SOMA X,Y,Z`), por palavra-chave (`SOMA DEST=Z,A=X,B=Y`), com valor padrão (`&DEST=TOTAL`) e omitidos (`SOMA X,,Z`).
- `.SER` num rótulo da macro vira o número da expansão: `FIM.SER` vira `FIM0001`, `FIM0002`...
- Uma macro pode definir outra e chamar outra; ela só precisa estar definida antes de ser chamada.

### Vários módulos

```
PROGA    START   0
         EXTDEF  LISTA,ENDA            . o que este modulo oferece (ou INTDEF LISTA)
         EXTREF  LISTB                 . o que ele usa de outro (ou LISTB INTUSE)
         +LDA    LISTB                 . simbolo externo so no formato 4 ou num WORD
         ...
         END     PROGA
```

- Cada módulo é um `.asm` separado, com nome no `START` (até 6 caracteres). O nome do módulo já é externo.
- O `END` do programa principal diz onde a execução começa; o das sub-rotinas fica sem operando.

---

## O programa objeto (`.obj`)

O formato é o do Beck, com `^` entre os campos só para facilitar a leitura:

| Registro | Conteúdo |
|---|---|
| `H^nome^inicio^tamanho` | nome do programa, endereço do `START` e tamanho, em hexadecimal |
| `D^nome^endereco...` | símbolos do `EXTDEF`, com o endereço relativo ao início |
| `R^nome...` | símbolos do `EXTREF` |
| `T^endereco^quantidade^bytes` | bytes do programa a partir do endereço (até 30 por registro) |
| `M^endereco^meios-bytes[^+SIMBOLO]` | campo que muda com o endereço de carga (sem símbolo) ou com a ligação (com símbolo) |
| `E^endereco` | onde a execução começa (sem endereço numa sub-rotina) |

---

## Arquivos gerados

Estes arquivos são criados ao usar o sistema e não fazem parte do código:

- `bin/` e `simulador-sicxe.jar`: o resultado da compilação;
- `MASMAPRG.ASM`: o fonte expandido, gravado pelo **Montar** e pelo `MacroConsole` na pasta do fonte;
- `LIGADO.OBJ`: o programa ligado, gravado pelo `LigadorConsole` na pasta do primeiro módulo.

O `MacroConsole` também regrava o `.lst` e o `.obj` ao lado do fonte; com o código atual, eles saem iguais aos que estão no repositório.
