# Documentação — Simulador SIC/XE

Estruturas de dados, funções e estratégias do simulador. Cada integrante descreve a sua parte.

## 1. Estruturas de dados

### Pacote `sicxe.maquina`

**Memoria** — vetor de `byte` com 32768 posições (32 KB). Cada posição é um
endereço e guarda 8 bits. Uma palavra ocupa 3 posições seguidas, com o byte
mais significativo primeiro (big-endian), como no livro do Beck. A classe
também guarda um `HashSet<Integer>` com os endereços escritos pela última
instrução, usado pela interface para destacar o que mudou.

**Registradores** — vetor de `int` com 10 posições, indexado pelo número do
registrador definido no enunciado:


| Registrador | A   | X   | L   | B   | S   | T   | F   | PC  | SW  |
| ----------- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Número      | 0   | 1   | 2   | 3   | 4   | 5   | 6   | 8   | 9   |


A posição 7 existe no vetor só para o índice bater com o número, mas não é
registrador: acessar o 7 gera erro. O código de condição fica nos 2 bits
menos significativos do SW: 0 para `=`, 1 para `<` e 2 para `>`.

**ErroExecucao** — exceção (`RuntimeException`) lançada para qualquer erro da
máquina: endereço fora da memória, registrador inexistente, etc.

_A completar: `Instrucao`, `TabelaOpcodes`, `Resultado`._

## 2. Funções desenvolvidas

### `Palavra`, `Memoria` e `Registradores` (pacote `sicxe.maquina`)

**Palavra** (métodos estáticos)


| Método              | O que faz                                                                         |
| ------------------- | --------------------------------------------------------------------------------- |
| `mascarar(v)`       | Descarta os bits acima de 24 (`v & 0xFFFFFF`).                                    |
| `paraSinalizado(v)` | Converte 24 bits em complemento de 2 para inteiro com sinal. Ex.: `FFFFF1` → −15. |
| `sinal12(d)`        | O mesmo para o deslocamento de 12 bits do formato 3.                              |
| `hex(v, n)`         | Formata em hexadecimal com `n` dígitos e zeros à esquerda.                        |


**Memoria**


| Método                                             | O que faz                                                        |
| -------------------------------------------------- | ---------------------------------------------------------------- |
| `lerByte` / `escreverByte`                         | Lê ou grava um byte (0 a 255). Valida o endereço.                |
| `lerPalavra` / `escreverPalavra`                   | Lê ou grava os 3 bytes de uma palavra a partir do endereço dado. |
| `getTamanho`, `limpar`                             | Tamanho da memória; zera tudo.                                   |
| `limparEscritasRecentes`, `foiEscritoRecentemente` | Controlam o destaque dos bytes alterados na interface.           |


**Registradores**


| Método                   | O que faz                                                                                                |
| ------------------------ | -------------------------------------------------------------------------------------------------------- |
| `get` / `set`            | Lê ou grava um registrador pelo número. O `set` aplica a máscara de 24 bits.                             |
| `getPC` / `setPC`        | Atalhos para o PC.                                                                                       |
| `getCC` / `setCC`        | Lê ou grava o CC sem alterar os outros bits do SW.                                                       |
| `comparar(v1, v2)`       | Compara dois valores **com sinal** e grava o resultado no CC. Usado por `COMP`, `COMPR`, `TIX` e `TIXR`. |
| `getCCTexto`             | Devolve `=`, `<` ou `>` para exibição.                                                                   |
| `nome` / `numeroPorNome` | Converte entre número e nome do registrador (ex.: 4 ↔ `S`).                                              |

### `Enderecamento` (pacote `sicxe.cpu`)

Descobre de onde vem o operando das instruções de formato 3 e 4, usando os bits `n i x b p e` e o deslocamento (`disp`) que o `Decodificador` já separou.

| Método | O que faz | Usado por |
|---|---|---|
| `calcularAlvo(ins)` | Calcula o endereço alvo (TA): modo SIC, formato 4, relativo ao PC, relativo à base ou direto. Soma X se a instrução for indexada e resolve a indireção. | os três métodos abaixo |
| `valorPalavra(ins)` | Devolve o operando de 24 bits. No modo imediato, é o próprio TA. | `LDA`, `ADD`, `COMP`, `TIX`, ... |
| `valorByte(ins)` | Devolve o operando de 1 byte. | `LDCH` |
| `enderecoDestino(ins)` | Devolve o endereço onde escrever ou para onde saltar. Recusa o modo imediato. | `STA`, `STCH`, `J`, `JSUB`, ... |
| `ehImediato(ins)`, `ehIndireto(ins)` | Identificam o modo pelos bits `n` e `i`. | uso interno |

### `InstrucoesMemoria` (pacote `sicxe.cpu`)

Executa as 22 instruções de carga, armazenamento, aritmética, lógica, `COMP`
e `TIX`, delegando os modos de endereçamento a `Enderecamento`. O método
`executar(ins)` retorna `Resultado.CONTINUA` para essas instruções e
`Resultado.NAO_TRATADA` para os demais opcodes, permitindo que a CPU tente
`InstrucoesRegistrador`.

A aritmética usa complemento de 2 com `Palavra.paraSinalizado`, e
`Registradores.set` mantém os resultados em 24 bits. `LDCH` preserva os
16 bits superiores de A; `STCH` grava apenas seu byte inferior. `COMP` e
`TIX` usam `Registradores.comparar`, com o incremento de X antes da
comparação em `TIX`. Divisão por zero gera `ErroExecucao` com o endereço
da instrução.

### Interface gráfica (pacote `sicxe.gui`)

Feita em Swing. Nenhuma outra classe depende dela: a interface só lê o estado
da `Memoria`, dos `Registradores` e da `CPU` e manda a CPU dar passos.

**JanelaPrincipal** — monta a tela: barra de botões no topo, memória à
esquerda, registradores e histórico à direita, e no rodapé a última instrução
executada e a barra de status.

| Método | O que faz |
|---|---|
| `JanelaPrincipal(mem, regs, cpu)` | Recebe as peças já criadas pelo `Main` e monta os painéis. |
| `carregarArquivo(arquivo)` | Usa o `Carregador` para pôr o programa na memória e prepara a CPU no endereço de execução. |
| `executarPasso()` | Um passo da CPU, usado pelo botão **Passo** e pelo `Timer` do **Rodar**. Registra a instrução no histórico. |
| `reset()` | Recarrega o último arquivo, voltando memória e registradores ao estado inicial. |
| `atualizarTela()` | Redesenha os painéis, o rodapé e habilita ou desabilita os botões conforme a CPU está parada. |

**PainelMemoria** — `JTable` com 16 bytes por linha, coluna de endereço e
coluna ASCII.

| Método | O que faz |
|---|---|
| `atualizar()` | Redesenha a tabela e rola até a linha do PC. |
| `irPara(endereco)` | Rola a tabela para deixar o endereço no meio da tela. |

**PainelRegistradores** — `JTable` com cada registrador em hexadecimal e em
decimal com sinal; no SW mostra também o CC (`=`, `<`, `>`).

| Método | O que faz |
|---|---|
| `guardarEstado()` | Tira um retrato dos valores atuais; o que mudar depois disso fica verde. |
| `atualizar()` | Redesenha a tabela. |

## 3. Estratégias adotadas

### Memória e registradores

**Endereçamento por byte.** O enunciado diz que a unidade de endereçamento é a
palavra, mas o resto do próprio enunciado só funciona com endereço de byte:

- a tabela de instruções descreve uma palavra como `(m..m+2)`, ou seja, três
endereços seguidos para uma palavra;
- `LDCH` e `STCH` leem e gravam um único byte, `(m)`;
- existem instruções de 1, 2, 3 e 4 bytes, que não caberiam em endereços de
palavra;
- é assim no livro do Beck, que é a base do trabalho.

**Valores de 24 bits em `int`.** O Java não tem inteiro de 24 bits. Tudo é
guardado em `int` e passa pela máscara de 24 bits antes de ir para um
registrador ou para a memória. Números negativos seguem o complemento de 2, e
toda operação com sinal (soma, comparação) converte antes com `paraSinalizado`.

**Tamanho da memória.** O enunciado pede no mínimo 1 KB. Usamos 32 KB, o que
sobra para os programas de teste; a classe recusa tamanhos menores que 1 KB.

**Registrador F.** No enunciado o F tem 48 bits, mas todas as instruções de
ponto flutuante estão entre as que não devem ser implementadas. Por isso o F é
guardado como os outros, em 24 bits, e não aparece na interface.

**Erros sem travar o programa.** Todo erro da máquina é uma `ErroExecucao`. A
CPU captura, para a execução e mostra a mensagem, em vez de fechar com erro do
Java.

### Modos de endereçamento

- **Ordem do cálculo.** Primeiro `e`, `p` ou `b` definem a conta do endereço; depois `x` soma o registrador X; por fim `n` e `i` dizem se o resultado é o operando (imediato), o endereço do operando (direto) ou o endereço de um endereço (indireto).
- **Relativo ao PC.** Usa `endereço da instrução + tamanho`, que é o PC da próxima instrução, e lê o deslocamento com sinal (12 bits em complemento de 2), o que permite saltar para trás. No relativo à base, o deslocamento é sem sinal.
- **Indireção resolvida em um só lugar.** Ela acontece no fim de `calcularAlvo`, então quem chama sempre recebe o endereço final.
- **Três métodos de acesso em vez de um**, porque as instruções precisam de coisas diferentes: o valor (`LDA`), um único byte (`LDCH`) ou o endereço (`STA`, `J`).
- **Modo imediato em instrução que escreve ou salta** (`STA #5`, por exemplo) para a execução com mensagem, porque não existe endereço onde escrever.

### Interface gráfica

- **Swing e não JavaFX.** O Swing já vem no Java; o JavaFX precisaria ser instalado e configurado à parte em cada máquina.
- **Execução animada com `javax.swing.Timer`, não com `while`.** O Swing desenha a tela na mesma thread que trata os cliques; um `while` congelaria a janela até o fim do programa. O `Timer` dá um passo a cada X ms (ajustável no controle deslizante) e a tela se redesenha entre um passo e outro.
- **A tabela lê direto da `Memoria`.** O modelo da `JTable` não copia os dados para um vetor à parte, então a tela nunca mostra informação velha.
- **Destaques.** Amarelo no byte apontado pelo PC; verde nos bytes escritos pela última instrução (`Memoria.foiEscritoRecentemente`) e nos registradores que ela alterou. Assim cada passo mostra exatamente o que mudou.
- **Rolagem automática até o PC**, para não perder a execução de vista nos 32 KB de memória. Só rola quando o PC sai da área visível, para a tabela não ficar pulando a cada passo.
- **Carga segura.** O arquivo é carregado antes numa memória de rascunho: se tiver erro, a mensagem aparece e a memória de verdade não fica com o programa pela metade.
- **Erros não fecham o simulador.** A mensagem da CPU aparece em vermelho na barra de status e no histórico, e os botões **Passo** e **Rodar** ficam desabilitados até carregar ou dar reset.

## 4. Programas de teste e resultados esperados

Os programas ficam em `testes/`. Para rodar sem interface gráfica, passando os endereços de memória que se quer conferir:

```bash
java -cp bin sicxe.io.TesteConsole testes/<arquivo>.hex <enderecos em hexadecimal>
```

| Teste | O que exercita | Endereços a conferir | Resultado esperado | Instruções |
|---|---|---|---|---|
| `01-soma.hex` | imediato, direto, parada por `RSUB` | `0100` | A = `000008`; mem[`000100`] = `000008` | 4 |
| `02-laco.hex` | laço, indexação, formato 2, deslocamento negativo relativo ao PC | `002B` | A = X = `00000F`; mem[`00002B`] = `00000F` (1+2+3+4+5) | 26 |
| `03-enderecamento.hex` | formato 4, relativo à base, relativo ao PC, indireto, sub-rotina | `1027 102A 1033` | `00000E` (14), `000063` (99), `000007` | 13 |
| `04-bytes-e-sinal.hex` | deslocamento de bits, número negativo, comparação com sinal, byte, divisão | `0030 0036 0039` | `FFFFF1` (−15), byte `41` em `000036`, `00000E` (14) | 15 |

### Testes de erro (`testes/erros/`)

Em todos, o simulador deve parar com a mensagem e continuar aberto.

| Arquivo | Mensagem esperada |
|---|---|
| `opcode-invalido.hex` | `ERRO: Opcode desconhecido: FF no endereco 000000` |
| `divisao-por-zero.hex` | `ERRO: Divisao por zero no endereco 000000.` |
| `fora-da-memoria.hex` | `ERRO: Endereco fora da memoria: 008000` |

## 5. Etapa 2 — Tabela de símbolos e expressões (Pedro, parte D)

Esta parte segue os slides de Montagem do professor (tabela de símbolos e passos
do montador) e o capítulo 2 do Beck (seção 2.1, tabela de símbolos, e seção
2.3.3, expressões). A implementação parte de uma versão de referência do grupo,
montada a partir desse material; a única diferença funcional está em "Extensão
autorizada — multiplicação e divisão".

### Estruturas de dados

**TabelaSimbolos** guarda um `Map<String, Simbolo>` inicializado com
`LinkedHashMap<>`. A consulta é feita pelo nome, e a iteração preserva a
ordem de definição dos símbolos, usada pela listagem e pela interface.
Não há validação de nomes nem conversão de maiúsculas/minúsculas aqui:
essa preparação pertence ao analisador.

**TabelaSimbolos.Simbolo** é uma classe interna pública e estática. Seus
quatro campos são públicos e finais: `String nome`, `int valor`,
`boolean relativo` e `int linha` (linha da definição no fonte).

**Expressao.Valor** é uma classe interna pública e estática com os campos
públicos e finais `int valor` e `boolean relativo`. O valor absoluto
independe do endereço de carga; o relativo representa um endereço que
acompanha o programa na relocação. `Expressao` é uma classe final, com
construtor privado e avaliação por método estático.

### Funções desenvolvidas

| Classe | Método ou construtor | Responsabilidade |
|---|---|---|
| `TabelaSimbolos.Simbolo` | `Simbolo(String nome, int valor, boolean relativo, int linha)` | Guarda os quatro dados da definição. |
| `TabelaSimbolos` | `definir(String nome, int valor, boolean relativo, int linha)` | Insere um símbolo; rejeita duplicados sem substituir a definição anterior. |
| `TabelaSimbolos` | `contem(String nome)` | Consulta a existência do nome. |
| `TabelaSimbolos` | `buscar(String nome)` | Retorna o símbolo ou lança erro de símbolo indefinido. |
| `TabelaSimbolos` | `todos()` | Retorna uma nova `ArrayList<Simbolo>` na ordem de definição; alterar essa lista não altera a tabela. |
| `Expressao.Valor` | `Valor(int valor, boolean relativo)` | Guarda o resultado numérico e seu tipo. |
| `Expressao` | `avaliar(String texto, TabelaSimbolos simbolos, int lc)` | Avalia a expressão e retorna seu valor e tipo; lança `ErroMontagem` em caso de erro. |
| `Expressao` | `produto(...)` (privado) | Resolve multiplicações e divisões de cada trecho, da esquerda para a direita. |
| `Expressao` | `termo(...)` (privado) | Interpreta um número decimal, consulta um símbolo ou retorna o LC para `*`. |

### Estratégias adotadas

**D1 — Tabela de símbolos.** A passagem 1 define os rótulos; a passagem 2
consulta a tabela completa para resolver referências futuras de instruções.
Uma nova definição de um nome existente lança
`simbolo duplicado: NOME (ja definido na linha N)`, mantendo o símbolo
original. Uma consulta sem definição lança `simbolo indefinido: NOME`.
Esse segundo erro também pode ocorrer na passagem 1: `EQU`, reservas e
`ORG` precisam de valores naquele momento e só podem usar símbolos já
definidos. Não há resolução adiada nessas diretivas.

**D2 — Avaliação de expressões.** São aceitos números decimais, símbolos,
soma, subtração, sinal inicial opcional e `*` como LC recebido pelo
avaliador. Por exemplo, `FIMORIG EQU *` define o endereço logo depois do
texto no teste 5. Não são acrescentados parênteses, números hexadecimais,
frações, literais, tratamento de espaços ou normalização. `START` em
hexadecimal pertence à passagem 1; o analisador separa `#`, `@` e `,X`.

**D3 — Tipo absoluto ou relativo.** Cada termo relativo somado contribui
com +1, e cada termo relativo subtraído contribui com −1. Somente o saldo
final é validado: 0 indica absoluto; 1, relativo; outro valor lança
`expressao sem sentido: ... (so da para somar um endereco do programa)`.
Assim, `FIM+INICIO-INICIO` permanece válido mesmo com saldo intermediário
igual a 2. `FIMORIG-ORIGEM` é absoluto porque os dois endereços se deslocam
juntos quando o programa muda de lugar, mantendo a distância entre eles.
Com valores 45 e 30, essa distância é 15.

**Extensão autorizada — multiplicação e divisão.** Esta é a única diferença
funcional autorizada em relação à versão de referência do grupo. Os
contratos públicos e os comportamentos originais são preservados; o
avaliador não é idêntico ao da versão de referência. As operações `*` e `/` são resolvidas antes de
`+` e `-`, e operadores de mesma precedência são avaliados da esquerda
para a direita: `2+3*4 = 14`, `20/5*2 = 8` e `8/3*3 = 6`.
A divisão usa inteiros Java e trunca em direção a zero:
`15/2 = 7` e `-15/2 = -7`. O sinal opcional continua restrito ao início;
sequências como `2++3`, `2*/3` e `2*-3` são rejeitadas.

Multiplicação e divisão exigem dois operandos absolutos e produzem um
resultado absoluto. Isso mantém o modelo de tipo por saldo relativo,
sem introduzir regras adicionais de relocação. Um símbolo absoluto como
`TAM` pode participar de `TAM*2` ou `TAM/2`. Um símbolo relativo não pode,
nem em `TABELA*0` ou `TABELA/1`. As mensagens são
`multiplicacao com valor relativo na expressao: ...` e
`divisao com valor relativo na expressao: ...`.
Divisão de absolutos por zero lança
`divisao por zero na expressao: ...`, sem deixar escapar `ArithmeticException`.

O contexto distingue os dois usos de `*`: ao esperar um termo, ele é o LC
relativo; após um termo completo, é multiplicação. Portanto, `*+3` e
`FIM-*` usam o LC, `3*4` multiplica, e `*/2` é rejeitado por envolver um
valor relativo. `EQU *` mantém seu significado original.

**Integração e erros.** As classes da parte D lançam `ErroMontagem` sem
imprimir, alterar `Linha.erro` ou acrescentar `linha N:`. As passagens
capturam o erro e o associam à linha. O valor e o tipo são entregues aos
consumidores pela mesma API; a parte D não calcula bits `nixbpe` nem gera
registros M. Foram mantidas as mensagens originais de operando ausente,
expressão incompleta, número inválido e símbolo indefinido.

### Demonstração da parte D

No teste 2, mostrar a tabela na ordem de definição e explicar como
`STA SOMA` pode usar um rótulo definido mais adiante: a consulta ocorre
com a tabela pronta na passagem 2. No teste 5, mostrar
`FIMORIG EQU *`, `TAM EQU FIMORIG-ORIGEM` e o resultado absoluto 15.
Para a extensão, demonstrar `2+3*4`, `15/2` e a rejeição de um endereço
relativo em multiplicação ou divisão. Essas demonstrações dependem da
conclusão das demais peças do montador.

### Validação da parte D (21/10/2026)

Os testes foram criados e executados em diretório temporário fora do
repositório, sem dependências externas e sem alterar testes oficiais.
Foram aprovadas 5.131 verificações: contratos públicos, campos, ordem e
independência da lista de símbolos, erros de duplicação e de consulta,
casos originais e novos operadores. Dessas verificações, 5.000 comparam
valor, tipo ou mensagem de erro com o avaliador da versão de referência, usando
expressões de soma e subtração geradas com semente fixa.

A extensão foi verificada quanto à precedência, associatividade,
divisão inteira positiva e negativa, divisão por zero, uso de símbolos
absolutos, rejeição de relativos, distinção do LC e rejeição de sequências
incompletas ou inválidas. Também foram conferidos saldo relativo somente
ao final, ausência de normalização e mensagens originais.

A compilação integral dos 31 fontes atuais passou com JDK 25.0.2 e
`javac --release 17 -encoding UTF-8`, com os `.class` fora do repositório.
Isso verifica a compilação do estado existente, mas não certifica a
integração do montador: os testes 2, 5, os erros oficiais de símbolos e o
fonte temporário com `TAM EQU 2+3*4` não puderam ser executados pelo fluxo
real. Faltam os testes oficiais e implementações dos consumidores,
incluindo as passagens, o analisador, o codificador e a montagem; também
falta `MontadorConsole`. A validação de integração permanece pendente.

## 6. Etapa 2 — Diretivas, constantes e listagem (Samuel, parte A)

Esta parte segue o capítulo 2 do Beck e os slides de Montagem do professor. A
implementação parte de uma versão de referência do grupo, montada a partir
desse material; as diferenças em relação a ela estão indicadas nas estratégias
abaixo.

### Estruturas de dados

**ErroMontagem** é uma exceção (`RuntimeException`) lançada por quem detecta
um erro de montagem: símbolo indefinido, constante mal escrita, deslocamento
que não cabe. Quem lança não sabe em que linha está. As passagens capturam o
erro, guardam a mensagem em `Linha.erro` e seguem para a linha seguinte, de
modo que o montador mostra todos os erros de uma vez.

**Diretivas** guarda a tabela de pseudo-instruções (a POT dos slides):
`NOMES` é um `HashSet<String>` com as dez diretivas reconhecidas. Duas
constantes completam a classe: `TAMANHO_WORD` (3 bytes) e `MEMORIA_MAXIMA`
(`0x100000`, 1 MB). `Diretivas` é uma classe final, com construtor privado e
métodos estáticos.

| Diretiva | Para que serve |
|---|---|
| `START n` | endereço inicial do programa, em hexadecimal |
| `END r` | fim do fonte; `r` é onde a execução começa |
| `BYTE c` | constante de bytes: `C'ABC'` ou `X'F1'` |
| `WORD n` | constante de uma palavra (3 bytes), com sinal |
| `RESB n` / `RESW n` | reserva `n` bytes / `n` palavras |
| `EQU e` | dá ao rótulo o valor de uma expressão |
| `ORG e` | muda o contador de posição; sem operando, volta ao anterior |
| `BASE e` / `NOBASE` | liga e desliga o endereçamento relativo à base |

**Listagem** não guarda dados: monta o texto a partir da lista de `Linha` e da
`TabelaSimbolos` que recebe. É uma classe final, com construtor privado e um
método estático.

### Funções desenvolvidas

| Classe | Método ou construtor | Responsabilidade |
|---|---|---|
| `ErroMontagem` | `ErroMontagem(String mensagem)` | Cria o erro com a mensagem que vai para a linha do fonte e para a lista de erros. |
| `Diretivas` | `ehDiretiva(String operacao)` | Diz se a operação é uma das dez diretivas. Diferencia maiúsculas de minúsculas: a `Linha` guarda a operação em maiúsculas. |
| `Diretivas` | `tamanhoByte(String operando)` | Quantos bytes a constante de um `BYTE` ocupa; usado pela passagem 1. |
| `Diretivas` | `bytesDeByte(String operando)` | `C'EOF'` vira `45 4F 46` (código ASCII de cada caractere); `X'F1'` vira `F1` (um byte a cada dois dígitos). Lança `ErroMontagem` se a constante for inválida. |
| `Diretivas` | `bytesDeWord(int valor)` | Três bytes, o mais significativo primeiro; negativo vira complemento de 2 (`-15` vira `FF FF F1`). Aceita de −8388608 a 16777215. |
| `Diretivas` | `tamanhoReserva(String operacao, int quantidade)` | `RESB n` ocupa `n` bytes e `RESW n` ocupa `3n`. Recusa quantidade negativa e reserva acima de 1 MB. |
| `Listagem` | `gerar(List<Linha> linhas, TabelaSimbolos simbolos)` | Devolve o texto da listagem: o fonte com endereço e código objeto, os erros e a tabela de símbolos. |

### Estratégias adotadas

**A1 — Diretivas.** Uma diretiva não vira instrução de máquina: é uma ordem ao
montador. Na passagem 1 ela só mexe no contador de posição (soma o tamanho;
`START` e `ORG` trocam o valor); na passagem 2, só `BYTE` e `WORD` geram bytes.
O operando do `START` é hexadecimal e os demais números são decimais, como no
Beck: `START 1000` é o endereço 1000 em hexadecimal, e `RESB 2048` reserva
2048 bytes.

**A2 — Constantes `BYTE`.** `C'...'` vira o código ASCII de cada caractere, e só
são aceitos caracteres ASCII, sem acento. `X'...'` vira um byte a cada dois
dígitos hexadecimais; número ímpar de dígitos ou dígito inválido é erro. As
mensagens são `constante invalida no BYTE: use C'texto' ou X'hexadecimal'`,
`use so caracteres sem acento em C'...'`,
`X'...' precisa de um numero par de digitos hexadecimais` e
`digito hexadecimal invalido no BYTE: ...`. `bytesDeByte` espera o tipo (`C` ou
`X`) em maiúscula; aceitar o tipo em minúscula é responsabilidade do analisador
de linha.

**A3 — `WORD` e reservas.** `bytesDeWord` reaproveita a `Palavra.mascarar` da
Etapa 1, que descarta os bits acima de 24 e produz o complemento de 2: `WORD -1`
vira `FF FF FF`. Valores fora de −8388608 a 16777215 não cabem em 24 bits e
lançam `valor nao cabe em 24 bits: ...`. `RESB` e `RESW` não geram bytes no
programa objeto: o contador de posição pula, e um novo registro T começa depois
da reserva.

**Diferença em relação à versão de referência do grupo — limite nas reservas.**
Esta é a única diferença funcional da parte A em relação à versão de referência.
`tamanhoReserva` faz a conta de `RESW n` em `long` e recusa reservas acima de
1 MB (`0x100000`), a memória máxima do SIC/XE (Beck, seção 1.3.2). Na versão de
referência, `3 × n` em `int` estoura para `n` grande: `RESW 715827883` dava
tamanho negativo, e o montador gerava um programa objeto errado sem avisar. A
interface pública não mudou. A mensagem nova é
`reserva grande demais no RESW: ... (o SIC/XE enderece no maximo 1 MB)`.

**A4 — Listagem.** É a "linguagem de máquina anotada" dos slides: uma linha de
texto para cada linha do fonte, com o número, o endereço (seis dígitos
hexadecimais, em branco quando a linha não tem endereço, como comentário e linha
vazia), o código objeto e o texto original. No `EQU`, a coluna de endereço mostra
o valor do símbolo, como no Beck, e não o endereço da linha. O erro aparece logo
abaixo da linha que o causou, com `*** ERRO:`. No fim vem a tabela de símbolos,
com nome, valor e tipo (relativo ou absoluto), na ordem de definição.

**Fora do escopo desta entrega.** A tabela de referências cruzadas citada no
slide de listagem e os literais (`=C'EOF'`, `LTORG`) não foram implementados: a
listagem traz só a tabela de símbolos, e as constantes são definidas com `BYTE`
ou `WORD` e um rótulo, o que gera o mesmo código objeto (Beck, p. 69). Se os
literais forem acrescentados, a `Diretivas` ganharia o `LTORG`, e a tradução da
constante reaproveitaria o `bytesDeByte`.

### Demonstração da parte A

No teste 5, mostrar como as constantes viram bytes: `C'SIC/XE NA UFPEL'` vira os
15 códigos ASCII, `X'F0F0F0'` vira os próprios bytes e `WORD -1` vira `FFFFFF`.
Mostrar também `DESTINO RESB TAM` e a listagem, em que o `EQU` exibe o valor do
símbolo (`TAM` vale 15). Para os erros, mostrar `X'F1F'` (número ímpar de
dígitos) e um `RESW` grande demais. Essas demonstrações dependem da conclusão
das demais peças do montador.

## 7. Etapa 2 — Codificador e programas de teste (Eduardo, parte C)

O `Codificador` faz o caminho inverso do `Enderecamento` da Etapa 1: lá, os bits `n i x b p e` viravam endereço; aqui, o endereço vira bits. A passagem 2 chama o `Codificador` para cada instrução, com o opcode já consultado na tabela de instruções e o valor do operando já calculado pela `Expressao`. O código é o da versão de referência do grupo, sem mudanças.

### Estruturas de dados

O `Codificador` não guarda dados: é uma classe final, com construtor privado e métodos estáticos. Ele lê os campos da `Linha` preenchidos pelo analisador (`operando`, `imediato`, `indireto`, `indexado`, `formato4`) e pela passagem 1 (`endereco`), devolve os bytes da instrução e, no formato 4 com rótulo, preenche o pedido de registro M (`enderecoModificacao` e `meiosBytesModificacao`).

Os bytes seguem os formatos do Beck:

| Formato | Campos (bits) | Bytes |
|---|---|---|
| 2 | opcode (8) · r1 (4) · r2 (4) | 2 |
| 3 | opcode (6) · n i x b p e · disp (12) | 3 |
| 4 | opcode (6) · n i x b p e · endereço (20) | 4 |

### Funções desenvolvidas

| Método | O que faz |
|---|---|
| `formato2(linha, opcode)` | Separa o operando na vírgula, converte cada registrador com `Registradores.numeroPorNome` e junta o opcode com `r1` e `r2`. `CLEAR` e `TIXR` têm um registrador só; `SHIFTL` e `SHIFTR` gravam n − 1. Ex.: `ADDR S,X` → `90 41`, `CLEAR L` → `B4 20`, `SHIFTL A,4` → `A4 03`. |
| `formato34(linha, opcode, alvo, base)` | Escolhe os bits `n i x b p e`, calcula o campo de 12 ou 20 bits e devolve 3 ou 4 bytes. `alvo` é o valor e o tipo do operando (`null` no `RSUB`); `base` é o valor do `BASE` em vigor (`null` se não houver). |
| `exigir(...)` (privado) | Confere a quantidade de operandos do formato 2. |
| `registrador(...)` (privado) | Converte o nome do registrador e troca o erro da Etapa 1 por `registrador desconhecido: ...`. |
| `numero(...)` (privado) | Lê o número de bits do `SHIFTL` e do `SHIFTR`. |

### Estratégias adotadas

- **n, i, x e e saem do texto.** Sem sinal, n i = 1 1; com `#`, 0 1; com `@`, 1 0. O `,X` liga o x e o `+` liga o e. O montador sempre gera instruções SIC/XE (n e i nunca são 0 0), e `,X` junto com `#` ou `@` é erro.
- **b e p são a decisão de verdade** (Beck, seção 2.2.1), nesta ordem:
  1. formato 4: o valor inteiro vai nos 20 bits, com b = p = 0;
  2. operando absoluto (um número, ou um símbolo de `EQU` com número): vai direto no disp, com b = p = 0, de 0 a 4095;
  3. operando relativo (um rótulo do programa): primeiro o relativo ao PC, `disp = alvo − (endereço + 3)`, de −2048 a 2047, com o negativo em complemento de 2 em 12 bits; senão, o relativo à base, `disp = alvo − BASE`, de 0 a 4095; senão, erro pedindo o formato 4.
- **O PC vem antes da base** porque só depende do próprio programa. A base depende de o programa ter carregado em B o valor prometido no `BASE`. Além disso, o relativo ao PC não precisa de registro M: a distância entre a instrução e o rótulo não muda se o programa mudar de lugar.
- **O +3** é o tamanho da instrução de formato 3: quando ela executa, o PC já aponta para a próxima. É a mesma regra do `Enderecamento` da Etapa 1 (`ins.endereco + ins.tamanho`).
- **Registro M só no formato 4 com rótulo.** `+LDB #TABELA` pede um M (no `endereço + 1`, com 5 meios-bytes); `+LDT #4096` não pede, porque 4096 é só um número.
- **Juntar os bits.** Os pedaços são unidos com `<<` e `|`, do mesmo jeito que o `Decodificador` da Etapa 1 os separava com `>>` e `&`.

### Programas de teste e resultados esperados

Os programas ficam em `testes/montador/`. Os quatro primeiros são os da Etapa 1, agora em assembly; o quinto usa as diretivas e expressões que os outros não usam. Os `.lst` e `.obj` ao lado de cada fonte foram gerados pelo montador: se uma mudança no montador alterar algum deles, o `git diff` mostra.

```bash
java -cp bin sicxe.montador.MontadorConsole testes/montador/<arquivo>.asm       # monta
java -cp bin sicxe.io.TesteConsole testes/montador/<arquivo>.obj <enderecos>    # roda
```

| Teste | O que exercita | Endereços a conferir | Resultado esperado | Instruções |
|---|---|---|---|---|
| `01-soma.asm` | imediato e endereço fixo; os mesmos 12 bytes do `01-soma.hex` | `0100` | mem[`000100`] = `000008` | 4 |
| `02-laco.asm` | referência futura, indexado, formato 2, salto para trás (`JLT LOOP` → `3B2FF6`) | `002B` | A = X = `00000F`; mem[`00002B`] = `00000F` (15) | 26 |
| `03-enderecamento.asm` | `BASE`, formato 4, indireto, sub-rotina, registros M | `1027 102A 1833` | B = `001833`; `00000E` (14), `000063` (99), `000007` | 13 |
| `04-bytes-e-sinal.asm` | `SHIFTL` e `SHIFTR` (gravam n − 1), negativo, `BYTE C'ABC'`, divisão | `002D 0033 0036` | CC = `<`; `FFFFF1` (−15), `410000` (o 41 é o `A`), `00000E` (14) | 15 |
| `05-copia-texto.asm` | `EQU *`, `EQU` com expressão, `RESB TAM`, `BYTE X'...'`, `WORD -1`, `TIX`, formato 4 com número | `003C` | X = `00000F`; T = `001000`; mem[`00003C`] = `00000F`; de `002D` a `003B`, o texto `SIC/XE NA UFPEL` | 66 |

Os bytes do montador nem sempre são os dos `.hex` escritos à mão. No teste 2, `ADD VETOR,X` virou `1B A0 0D` (relativo ao PC) em vez de `1B 80 1C` (direto): os dois chegam ao mesmo endereço e dão o mesmo resultado, e o montador prefere o relativo ao PC. No teste 3, a TABELA foi afastada com `ESPACO RESB 2048` para obrigar o uso da base. No teste 4, os dados começam em `002D` em vez de `0030`, porque o fonte não tem o buraco de 3 bytes do `.hex`.

### Testes de erro (`testes/montador/erros/`)

Nenhum deles gera `.obj`. A primeira linha de cada arquivo traz a mensagem esperada.

| Arquivo | Pego na | Mensagem esperada |
|---|---|---|
| `simbolo-indefinido.asm` | passagem 2 | `linha 4: simbolo indefinido: ROTINA` |
| `simbolo-duplicado.asm` | passagem 1 | `linha 6: simbolo duplicado: VALOR (ja definido na linha 5)` |
| `operacao-invalida.asm` | passagem 1 | `linha 3: operacao desconhecida: LDZ` |
| `fora-do-alcance.asm` | passagem 2 | `linha 4: o endereco 000BBE esta longe demais para o PC (e nao ha BASE); use o formato 4 (+)` |

No `fora-do-alcance.asm`, trocar `LDA LONGE` por `+LDA LONGE` faz a montagem passar, porque o formato 4 alcança a memória toda.

### Validação da parte C (22/10/2026)

O analisador, a passagem 1, a tabela de instruções e o `MontadorConsole` ainda não estão no repositório. Por isso, a validação usou uma cópia fora do repositório: o código de referência do grupo por baixo e, por cima, todos os arquivos já enviados, inclusive o limite das reservas (parte A) e a multiplicação e divisão (parte D). Os cinco programas objeto e as cinco listagens saíram idênticos aos de referência; no `TesteConsole`, os cinco programas deram os valores da tabela acima; e os quatro testes de erro deram as mensagens esperadas, sem gerar `.obj`. A validação pelo fluxo real fica para quando as peças que faltam forem enviadas.

## 8. Etapa 2 — Janela do montador (Arthur Gausmann, parte G)

A `JanelaMontador` é a parte que o professor vê: abre um `.asm`, monta, mostra
o resultado e manda o programa para o simulador da Etapa 1. O código é o da
versão de referência do grupo, sem mudanças.

### Estruturas de dados

A janela não tem estrutura própria: só guarda o que precisa para a tela.

| Campo | Tipo | Para que serve |
|---|---|---|
| `simulador` | `JanelaPrincipal` | a janela da Etapa 1, que recebe o programa montado |
| `montador` | `Montador` | o montador da parte F, chamado a cada clique em **Montar** |
| `editor`, `numerosDasLinhas` | `JTextArea` | o fonte, editável, e a coluna com o número de cada linha |
| `listagem`, `programaObjeto`, `mensagens` | `JTextArea` | só leitura: o resultado da montagem e os erros ou o resumo |
| `modeloSimbolos` | `DefaultTableModel` | as linhas da tabela de símbolos: nome, valor, tipo e linha |
| `arquivoFonte` | `File` | o `.asm` aberto ou salvo; `null` enquanto não há nenhum |
| `resultado` | `Montador.Resultado` | a última montagem, usada pelo **Carregar no simulador** |

Na `JanelaPrincipal`, o único campo novo é `janelaMontador`, criado no primeiro
clique em **Montador**.

### Funções desenvolvidas

**JanelaMontador**

| Método | O que faz |
|---|---|
| `JanelaMontador(simulador)` | Recebe a janela do simulador e monta a tela: botões em cima, fonte à esquerda, abas Listagem / Tabela de símbolos / Programa objeto à direita e mensagens embaixo. |
| `abrir()` | Escolhe um `.asm` (começa em `testes/montador`) e põe o texto no editor com `Montador.lerLinhas`. |
| `salvar()` | Grava o editor no arquivo aberto com `Montador.gravar`; se nenhum foi aberto, pergunta onde salvar. |
| `montar()` | Monta o texto do editor, mesmo sem salvar, e preenche as três abas. Com erro, mostra a lista em vermelho; sem erro, o resumo em verde (nome, início, tamanho e endereço de execução). |
| `carregarNoSimulador()` | Grava o `.obj` na pasta temporária do sistema e chama `simulador.carregarArquivo`. |
| `fonteMudou()` | Chamado a cada mudança no editor: refaz os números das linhas e desabilita o **Carregar no simulador**. |
| `mostrarMensagem(texto, cor)` | Escreve na área de mensagens com a cor dada. |

**JanelaPrincipal** (trecho novo)

| Método | O que faz |
|---|---|
| `abrirMontador()` | Ação do botão **Montador**: cria a `JanelaMontador` no primeiro clique e nos seguintes só a mostra de novo. |

### Estratégias adotadas

- **A ponte entre as etapas é o `.obj`.** A janela não mexe na memória nem na
  CPU: grava o programa objeto e chama o mesmo `carregarArquivo` do botão
  **Carregar programa**. O simulador não sabe que o programa veio do montador,
  e o montador continua sem saber que o simulador existe. Com isso, a carga
  segura da Etapa 1 (memória de rascunho primeiro) vale também aqui, e o
  **Reset** recarrega o programa montado.
- **O `.obj` vai para a pasta temporária**, e não para o lado do `.asm`, para
  não sobrescrever os `.obj` e `.lst` de `testes/montador/` quando alguém
  edita o fonte na tela. Os arquivos oficiais são gerados pelo terminal.
- **Monta o que está no editor, não o arquivo.** Dá para criar um erro e
  corrigir na hora, sem salvar, que é o que o vídeo mostra.
- **"Carregar no simulador" só depois de montar sem erros.** O botão começa
  desabilitado, liga quando a montagem não tem erros e desliga de novo a cada
  mudança no fonte, porque a montagem anterior deixa de valer. Assim nunca vai
  para o simulador um programa que não corresponde ao texto da tela.
- **Números de linha numa segunda `JTextArea`**, posta como `setRowHeaderView`
  da rolagem do editor: rola junto com o fonte, e os erros dizem "linha N", então
  é ali que se acha a linha.
- **Uma janela só, escondida ao fechar** (`HIDE_ON_CLOSE`). Fechar o montador
  não fecha o simulador, e reabrir pelo botão volta com o fonte e o resultado
  como estavam.
- **Abas em vez de uma tela única.** A listagem e o programa objeto são textos
  longos; em abas, cada um ocupa a área toda, e a aba da listagem é selecionada
  quando há erro, porque é nela que aparece o `*** ERRO:` abaixo da linha.

### Demonstração da parte G

No começo do vídeo, clicar em **Montador** na janela do simulador e apresentar a
tela. No teste 5, abrir `05-copia-texto.asm`, montar, mostrar as três abas e
clicar em **Carregar no simulador**: a janela da Etapa 1 vem para a frente com o
programa na memória, e o **Rodar** termina com `00000F` em `00003C`. Para os
erros, trocar uma operação por uma inexistente, montar (mensagem em vermelho,
Carregar desabilitado) e corrigir na hora.

### Validação da parte G (22/10/2026)

Compilação de todos os fontes com `javac -encoding UTF-8`. Teste da janela
fora do repositório, criando a `JanelaPrincipal` e a `JanelaMontador` e
chamando os métodos dos botões:

- o botão **Montador** cria a janela uma vez e reaproveita a mesma no segundo
  clique; fechar só esconde;
- com o `05-copia-texto.asm` no editor, a montagem dá
  `Montado sem erros: programa COPIA, comeca em 000000, tamanho 000045 (69 bytes), execucao em 000000.`;
  a aba da listagem e a do programa objeto ficam iguais ao `.lst` e ao `.obj`
  de `testes/montador/`, e a tabela de símbolos tem os 9 símbolos;
- **Carregar no simulador** começa desabilitado, liga depois da montagem e,
  depois da carga, o simulador roda as 66 instruções e termina com
  mem[`00003C`] = `00000F` e X = `00000F`;
- editar o fonte desabilita o **Carregar**; trocar `LDX` por `LDZ` dá
  `linha 6: operacao desconhecida: LDZ` em vermelho, com o Carregar desabilitado;
- nenhum arquivo de `testes/` foi alterado.

## 9. Etapa 3 — A macro e a tabela de macros (Pedro, parte D)

Esta parte segue os slides "03 - Macros" do professor (tabela de nomes de
macro, tabela de definição de macros, pré-tratamento dos parâmetros formais e
o parâmetro `SER`) e a seção 4.1 do Beck (tabela de definição com `?1`, `?2`).
São duas classes do pacote `sicxe.macro`: `Macro`, que guarda uma definição, e
`TabelaMacros`, que guarda todas as definições pelo nome.

### Estruturas de dados

**Macro** guarda uma definição em cinco campos públicos e finais:

| Campo | Tipo | Conteúdo |
|---|---|---|
| `nome` | `String` | o nome da macro, que vem no rótulo do protótipo |
| `linhaDefinicao` | `int` | a linha do fonte onde a definição foi lida |
| `formais` | `List<String>` | os parâmetros formais em maiúsculas, como escritos: `&A`, `&B` |
| `padroes` | `List<String>` | o valor padrão de cada formal, na mesma posição; `""` quando não há |
| `esqueleto` | `List<String>` | as linhas do corpo, já com `?n` no lugar de cada formal |

As listas são `ArrayList` criadas junto com o objeto. Elas são finais (a
referência não muda), mas o conteúdo é preenchido depois: os formais e os
padrões pela leitura do protótipo, e o esqueleto linha a linha durante a
definição. A posição de um formal na lista mais 1 é o número que ele recebe no
esqueleto: o primeiro formal vira `?1`, o segundo `?2`. O `?0` fica reservado
para o número de série da expansão (`.SER`).

Exemplo, para a macro do teste 1:

```
Fonte                              Guardado
SOMA     MACRO   &A,&B,&DEST       nome = SOMA, formais = [&A, &B, &DEST], padroes = ["", "", ""]
         LDA     &A                esqueleto[0] =          LDA     ?1
         ADD     &B                esqueleto[1] =          ADD     ?2
         STA     &DEST             esqueleto[2] =          STA     ?3
         MEND
```

**TabelaMacros** guarda um `Map<String, Macro>` inicializado com
`LinkedHashMap<>`, com o nome da macro como chave. A busca pelo nome é direta,
e a iteração preserva a ordem em que cada nome foi definido pela primeira vez,
usada no texto da tabela. Um mapa só faz o papel das duas tabelas dos slides: a
tabela de nomes (para reconhecer uma chamada pela operação da linha) e a tabela
de definição (o nome leva à `Macro`, que tem o esqueleto).

### Funções desenvolvidas

| Classe | Método ou construtor | Responsabilidade |
|---|---|---|
| `Macro` | `Macro(String nome, int linhaDefinicao)` | Cria a definição com o nome e a linha, e as três listas vazias. |
| `Macro` | `adicionarFormal(String nome, String padrao)` | Acrescenta um formal e o seu padrão; recusa nome repetido com `ErroMacro("parametro formal repetido: &A")`, sem alterar as listas. |
| `Macro` | `indiceFormal(String nome)` | Devolve a posição do formal, a partir de 1, ou -1 se ele não existe. Aceita o nome com ou sem `&` e em qualquer caixa. |
| `Macro` | `formaisComSerie()` | Devolve uma nova lista com `.SER` na posição 0 seguido dos formais: `[.SER, &A, &B, &DEST]`. |
| `Macro` | `prototipo()` | Monta o protótipo em texto, com os padrões: `INCR &VAR,&PASSO=1,&OP=ADD`. |
| `TabelaMacros` | `definir(Macro macro)` | Guarda a macro pelo nome; se o nome já existe, a nova definição substitui a antiga. |
| `TabelaMacros` | `existe(String nome)` | Diz se há uma macro com esse nome, sem diferenciar maiúsculas de minúsculas; `null` dá `false`. |
| `TabelaMacros` | `buscar(String nome)` | Devolve a macro com esse nome, ou `null` se não existe. |
| `TabelaMacros` | `todas()` | Devolve as macros na ordem de definição. |
| `TabelaMacros` | `tamanho()` | Devolve quantas macros estão definidas. |
| `TabelaMacros` | `comoTexto()` | Monta a tabela inteira em texto, para a aba **Tabela de macros** e para o terminal. |

### Estratégias adotadas

**D1 — A macro.** A `Macro` guarda só dados e algumas consultas sobre eles;
quem lê o protótipo e o corpo e quem troca os parâmetros são outras classes do
pacote. Três pontos do contrato:

- **Formal repetido é erro.** Em `M MACRO &A,&A`, os dois `&A` teriam a mesma
  posição de procura, e o segundo nunca seria usado. O `adicionarFormal`
  consulta o `indiceFormal` antes de acrescentar e lança `ErroMacro` sem mexer
  nas listas.
- **O `indiceFormal` aceita o nome sem `&`.** Na chamada por palavra-chave, o
  nome vai sem o `&` (`PASSO=5` para o formal `&PASSO`), como no Beck e nos
  slides. A comparação é feita com o nome em maiúsculas, com e sem o `&` na
  frente, então `&PASSO`, `PASSO` e `passo` dão a mesma posição (2, na macro
  `INCR` do teste 5).
- **O `.SER` é o formal número 0.** O `formaisComSerie` devolve a lista com
  `.SER` na frente. Com isso, a posição de cada nome nessa lista já é o número
  do `?n` do esqueleto: `.SER` → `?0`, `&A` → `?1`. É o "parâmetro formal
  definido pelo sistema" dos slides, tratado como um parâmetro qualquer. A lista
  é nova a cada chamada, então mudar a lista devolvida não muda a macro.

O esqueleto usa `?1`, `?2`, como o Beck, e não `#1`, `#2`, como os slides,
porque no SIC/XE o `#` já indica endereçamento imediato: `LDA #&A` fica
`LDA #?1`, sem confusão com `LDA #1`.

**D2 — Redefinição.** Na tabela de símbolos da Etapa 2, definir um nome que já
existe é erro (símbolo duplicado). Na tabela de macros não é: o `definir` só
faz `put` no mapa, e a definição nova substitui a antiga. É isso que a
definição aninhada precisa, porque cada expansão da macro de fora define a de
dentro de novo. No teste 3, `ESCALA 2` define `MULESC` com `SHIFTR A,2`, e
`ESCALA 3` define `MULESC` outra vez com `SHIFTR A,3`. A chamada seguinte usa a
última definição.

Na redefinição, o `LinkedHashMap` troca o valor e mantém a chave na posição
original: se `SOMA` foi definida antes de `INCR` e depois redefinida, ela
continua antes de `INCR` em `todas()` e no `comoTexto()`.

**Maiúsculas e `null`.** O `existe` e o `buscar` convertem o nome para
maiúsculas antes de consultar, então `soma` e `Soma` acham a macro `SOMA`. O
nome guardado já vem em maiúsculas da leitura do protótipo. O `existe` aceita
`null` e devolve `false`, porque o processador consulta a operação de toda
linha, e uma linha vazia ou só de comentário não tem operação.

**D3 — A tabela em texto.** O `comoTexto` mostra, para cada macro, o
protótipo, a linha onde ela foi definida e o esqueleto guardado, com 4 espaços
na frente de cada linha e uma linha em branco entre as macros. Sem macros, o
texto é `Nenhuma macro definida.`. Como o esqueleto aparece com os `?n`, a
tabela mostra o pré-tratamento dos parâmetros feito na definição. Para o teste 1:

```
SOMA &A,&B,&DEST      (definida na linha 6)
             LDA     ?1
             ADD     ?2
             STA     ?3
```

A linha mostrada é a da definição que está valendo. Por isso, no teste 3,
`MULESC` e `DIVESC` aparecem como definidas na linha 26: a última definição
delas veio da expansão de `ESCALA 3`, que está nessa linha do fonte.

**Integração e erros.** As duas classes não imprimem nada nem sabem em que
linha está a leitura: o `adicionarFormal` lança `ErroMacro` só com a mensagem,
e o processador de macros junta o número da linha. A `Macro` também não
interpreta o esqueleto; ela só guarda as linhas que recebe, na ordem.

### Demonstração da parte D

No teste 1, abrir a aba **Tabela de macros** e mostrar a macro `SOMA` com o
protótipo, a linha da definição e o esqueleto com `?1`, `?2` e `?3`. No teste
3, mostrar que o esqueleto de `ESCALA` guarda `&A`, `&B` e `&C` ainda pelo nome
e `&N` já como `?1`, e que `MULESC` e `DIVESC` aparecem com `3` e "definida na
linha 26", o resultado da redefinição feita pelo `ESCALA 3`. No
teste 5, mostrar o protótipo `INCR &VAR,&PASSO=1,&OP=ADD` com os padrões.

### Validação da parte D (13/11/2026)

Os testes foram criados e executados em diretório temporário fora do
repositório, sem dependências externas, compilados com JDK 25.0.2 e
`javac --release 17 -encoding UTF-8`. Foram aprovadas 27 verificações:

- **Macro (15):** protótipo com e sem padrões; `indiceFormal` com `&`, sem `&`,
  em minúsculas e com nome inexistente (-1); `formaisComSerie` com e sem
  formais; conteúdo de `formais` e `padroes`; formal repetido lançando
  `parametro formal repetido: &VAR` sem alterar as listas; `nome` e
  `linhaDefinicao`.
- **TabelaMacros (10):** tabela vazia com tamanho 0; `existe(null)` dando
  `false`; busca sem diferenciar maiúsculas, devolvendo o mesmo objeto; nome
  inexistente dando `false` e `null`; redefinição sem erro, com o tamanho
  mantido, a definição nova no lugar da antiga e a ordem original em `todas()`.
- **comoTexto (2):** o texto da tabela vazia e o texto exato da macro `SOMA`,
  com os 6 espaços antes de `(definida`, os 4 espaços antes de cada linha do
  esqueleto e a linha em branco no fim.

## 10. Etapa 3 — O algoritmo de uma passagem (João, parte E)

Esta parte segue o processador de macros de uma passagem dos slides "03 -
Macros" do professor (os três modos do diagrama de estados e o contador de
nível de definição) e a seção 4.1 do Beck. É uma classe só do pacote
`sicxe.macro`, a `ProcessadorMacros`. Ela lê o fonte, guarda as definições na
`TabelaMacros` (Pedro) e devolve o fonte expandido, que vira o `MASMAPRG.ASM`.
As peças de baixo são usadas pelo contrato da Seção 3.2 do guia: a
`LinhaMacro` (Victor) quebra a linha, o `Argumentos` (Samuel) lê os formais e
associa os parâmetros reais e a `Substituicao` (Eduardo) faz as duas trocas de
texto.

### Estruturas de dados

**Resultado** (classe interna pública) é o que o processador devolve:

| Campo | Tipo | Conteúdo |
|---|---|---|
| `expandido` | `List<String>` | o fonte expandido, linha por linha (o `MASMAPRG.ASM`) |
| `macros` | `TabelaMacros` | as macros que estavam definidas quando o fonte acabou |
| `erros` | `List<String>` | as mensagens de erro, já com o número da linha |
| `expansoes` | `int` | quantas chamadas foram expandidas; é também o contador do `.SER` |

O método `temErros()` diz se a lista de erros não está vazia. O
`MacroMontador` (Arthur Trettin) só grava o `MASMAPRG.ASM` e chama o montador
quando ela está vazia.

**Expansao** (classe interna privada) é uma chamada em andamento:

| Campo | Tipo | Conteúdo |
|---|---|---|
| `macro` | `Macro` | a macro que está sendo expandida |
| `valores` | `String[]` | os parâmetros reais: `valores[0]` é o número de série, `valores[1..n]` vêm do `Argumentos.associar` |
| `proxima` | `int` | o índice da próxima linha do esqueleto a ser entregue |

**As duas pilhas.** O processador tem duas pilhas, cada uma com um papel:

- **pilha de expansões** (`Deque<Expansao> expansoes`, um `ArrayDeque`): diz
  **de onde vêm as linhas**. Cada chamada em andamento é um andar; o topo é a
  chamada mais interna. É ela que faz a chamada aninhada funcionar.
- **pilha de formais** (`List<List<String>> formais`, local ao `definir`): diz
  **de quem é cada parâmetro** enquanto uma definição é guardada. Cada nível é
  a lista `formaisComSerie()` de uma macro aberta (`[.SER, &A, &B...]`): o
  nível 0 é a macro que está sendo guardada, e cada `MACRO` encontrado no corpo
  acrescenta um nível. O tamanho da pilha é o **contador de nível de
  definição** dos slides. É ela que faz a definição aninhada funcionar.

Os outros campos guardam a posição da leitura: `fonte` (as linhas do arquivo),
`indiceFonte` (a próxima linha do arquivo a ler) e `linhaAtual` (o número, a
partir de 1, da última linha lida do arquivo, usado nas mensagens de erro).

### Funções desenvolvidas

| Método | Responsabilidade |
|---|---|
| `processar(List<String> fonte)` | O laço principal. Pede linhas ao `proximaLinha` até acabarem e trata cada uma em um dos três modos: `MACRO`/`MCDEFN` → `definir`; `MEND`/`MCEND` solto → erro; operação que é nome de macro → `expandir`; o resto → copia para a saída. Cada linha é tratada dentro de um `try`, e o erro é guardado com o `onde()` sem parar o processamento. |
| `proximaLinha()` | Devolve a próxima linha a tratar, venha de onde vier: se há expansão em andamento, a próxima linha do esqueleto do topo, já passada pelo `Substituicao.expandir`; quando o esqueleto acaba, desempilha e tenta de novo; sem expansões, a próxima linha do arquivo. `null` quando o fonte acaba. |
| `definir(LinhaMacro prototipo)` | Modo de definição. Lê o protótipo, depois o corpo pelo `proximaLinha`, até o `MEND` que esvazia a pilha de formais. Cada linha do corpo passa pelo `Substituicao.preparar` e vai para o esqueleto; comentários de linha inteira são descartados. No fim, guarda a macro na tabela (substituindo a anterior, se o nome já existia). |
| `lerPrototipo(LinhaMacro prototipo)` | Confere o nome da macro (tem que existir e ser só letras e dígitos, começando por letra), cria a `Macro` com a linha da definição e pede os formais ao `Argumentos.lerFormais`. |
| `formaisDaMacroDeDentro(LinhaMacro linha)` | Devolve os formais (com `.SER`) de uma macro definida dentro da que está sendo guardada, para o novo nível da pilha de formais. Se o protótipo dela tiver erro, devolve só `[.SER]`: o erro aparece quando ela for definida de verdade. |
| `expandir(LinhaMacro chamada)` | Modo de expansão. Recusa a macro que já está na pilha (chama a si mesma), pede os valores ao `Argumentos.associar`, soma 1 no contador e põe o número de série em `valores[0]`, escreve a chamada como comentário (e o `ROTULO EQU *`, se tiver rótulo) e empilha a expansão. |
| `onde()` | O começo da mensagem de erro: `linha N: ` ou, durante uma expansão, `linha N (na expansao de NOME): `. |

### Estratégias adotadas

**E1 — Uma passagem, três modos.** Os slides mostram uma implementação de
duas passagens (a primeira coleta todas as definições, a segunda expande) e
uma de uma passagem. Ficamos com a de uma passagem por causa da **definição
aninhada**: a macro de dentro só passa a existir quando a de fora é expandida.
Numa primeira passagem que só coleta definições, ninguém expande nada, então
a de dentro nunca seria definida. O laço do `processar` decide o modo pela
própria linha:

| Modo | Quando | O que faz com a linha |
|---|---|---|
| **Normal** (cópia) | linha comum, comentário ou linha vazia | copia para a saída |
| **Definição** | a operação é `MACRO` ou `MCDEFN` | o `definir` lê as linhas seguintes até o `MEND` desta definição |
| **Expansão** | a operação é o nome de uma macro da tabela | o `expandir` empilha a chamada; as linhas seguintes vêm do esqueleto |

O preço é a restrição dos slides: **não há referência avante**. A macro tem
que estar definida antes da primeira chamada. Uma chamada antes da definição
é copiada como linha comum, e o montador acusa operação desconhecida.

**E2 — O `proximaLinha`.** É o que permite aninhar. Como ele entrega a
próxima linha venha do arquivo ou do esqueleto de uma expansão, uma linha que
saiu de uma expansão passa pelo mesmo laço que uma linha do arquivo:

- se a linha expandida **chama outra macro**, o `expandir` empilha outra
  expansão: é a **chamada aninhada**. Quando o esqueleto da de dentro acaba,
  o `proximaLinha` desempilha e continua de onde a de fora parou;
- se a linha expandida **é um `MACRO`**, o `definir` começa uma definição e lê
  o corpo pelo mesmo `proximaLinha`, ou seja, do esqueleto da macro de fora, já
  com os parâmetros dela trocados: é a **definição aninhada**.

A pilha de expansões no teste 4, na primeira chamada de `DELTA` (que chama
`MULT` três vezes):

| Linha que sai do `proximaLinha` | Veio de | O que acontece | Pilha depois (topo à direita) |
|---|---|---|---|
| `DELTA A1,B1,C1,D1` | arquivo | é macro: empilha | DELTA |
| `MULT A1,C1,TEMP1` | DELTA | é macro: empilha | DELTA, MULT |
| `LDA A1` / `MUL C1` | MULT | copia | DELTA, MULT |
| `STA TEMP1` | MULT | copia; MULT acabou: desempilha | DELTA |
| `MULT TEMP1,#4,TEMP1` | DELTA | é macro: empilha | DELTA, MULT |
| ... | | | |
| `STA D1` | DELTA | copia; DELTA acabou: desempilha | (vazia) |

`MULT` é definida **depois** de `DELTA` no fonte, e funciona: na definição, as
linhas de `DELTA` só são guardadas; elas só são examinadas quando `DELTA` é
chamada, e aí `MULT` já existe.

**E3 — O contador de nível e a pilha de formais.** Dentro do `definir`, um
`MACRO` sobe um nível (acrescenta os formais da macro de dentro na pilha) e um
`MEND` desce um nível. O `MEND` que esvazia a pilha é o desta definição: ele
fecha a definição e não entra no esqueleto. Os `MACRO` e `MEND` internos
entram, porque fazem parte do corpo. No teste 3 (`ESCALA`, o exemplo `SCALE`
dos slides), o contador passa por 1, 2, 1, 2, 1, 0, a mesma sequência dos
slides.

A mesma pilha é passada para o `Substituicao.preparar`, que procura cada
parâmetro de dentro para fora: só o que é da macro do nível 0 vira `?n` agora;
os parâmetros das macros de dentro ficam com o nome e viram `?n` quando elas
forem definidas de verdade, na expansão da de fora. Por isso o esqueleto de
`ESCALA` guarda `SHIFTR A,?1` (o `&N` é de `ESCALA`) e `LDA &A` (o `&A` é de
`MULESC`).

**E4 — O número de série (`.SER`).** O contador `expansoes` do `Resultado` é
global: soma 1 a cada chamada expandida, inclusive as aninhadas, e o
`expandir` grava o valor com 4 dígitos (`0001`, `0002`...) em `valores[0]`,
que é o `?0` do esqueleto. Assim, `POS.SER` vira `POS0001` numa expansão e
`POS0002` na outra, e o montador não acusa símbolo duplicado (compare o teste
2 com o `erros/sem-ser.asm`). O mesmo contador é o número de chamadas
expandidas que o terminal e a janela mostram.

**E5 — O que vai para o `MASMAPRG.ASM`.** O `processar` só escreve na saída
em dois lugares: no modo normal (a linha como veio) e no `expandir`:

- a definição (`MACRO` até `MEND`) não aparece: virou entrada da tabela de
  macros;
- cada chamada aparece como comentário, com um `.` na frente da linha
  original, antes das linhas que gerou, inclusive as chamadas de dentro;
- o rótulo de uma chamada vira uma linha `ROTULO EQU *` antes das linhas
  expandidas. O `*` é o endereço atual, então o rótulo marca a primeira
  instrução gerada, sem brigar com um rótulo que a primeira linha do esqueleto
  já tenha.

Para o teste 1:

```
Fonte                                   MASMAPRG.ASM
         SOMA    PRECO,FRETE,TOTAL      .         SOMA    PRECO,FRETE,TOTAL
                                                 LDA     PRECO
                                                 ADD     FRETE
                                                 STA     TOTAL
DOBRAR   SOMA    TOTAL,TOTAL,DOBRO      .DOBRAR   SOMA    TOTAL,TOTAL,DOBRO
                                        DOBRAR   EQU     *
                                                 LDA     TOTAL
                                                 ADD     TOTAL
                                                 STA     DOBRO
```

**E6 — Erros.** Como no montador, o processador **não para no primeiro
erro**: cada linha é tratada dentro de um `try`, e o `catch` guarda a mensagem
do `ErroMacro` com o `onde()` na frente e segue para a próxima linha. O
`onde()` é calculado antes de tratar a linha, então o erro aponta a linha onde
o problema começou (no `falta o MEND`, a linha do `MACRO`). Um erro dentro de
uma expansão mostra a linha da chamada no fonte e o nome da macro:
`linha 8 (na expansao de LACO): ...`. Os erros desta classe:

| Erro | Onde é detectado | Mensagem |
|---|---|---|
| Definição sem fim | `definir`, quando o `proximaLinha` devolve `null` | `falta o MEND da macro DOBRA` |
| Fim sem definição | `processar` | `MEND sem MACRO correspondente` |
| Macro sem nome | `lerPrototipo` | `falta o nome da macro, que vai no rotulo: NOME MACRO &A,&B` |
| Nome inválido | `lerPrototipo` | `nome de macro invalido: 1X (use so letras e digitos)` |
| Macro que chama a si mesma | `expandir` | `a macro LACO chama a si mesma, e a expansao nunca terminaria` |

Os erros de parâmetro (formal repetido ou mal escrito, parâmetros demais,
palavra-chave inexistente) são lançados pelo `Argumentos` e pela `Macro` e
chegam ao mesmo `catch`, com a linha na frente.

Dois cuidados:

- **Protótipo com erro.** Se o protótipo tem erro, o `definir` guarda o erro,
  lê o corpo assim mesmo até o `MEND` e só depois lança. Se lançasse logo, as
  linhas do corpo seriam tratadas como linhas normais, e o `MEND` dela daria
  um `MEND sem MACRO` falso, além de outros erros em cascata.
- **Macro que chama a si mesma.** O nosso processador não tem macros
  condicionais (`IF`), então uma macro que chama a si mesma nunca pararia de
  expandir. Antes de empilhar, o `expandir` percorre a pilha de expansões
  procurando a mesma macro; se ela já está lá (direta ou indiretamente, como
  `A` chama `B` que chama `A`), é erro.

**Reaproveitamento.** A classe não mexe no montador da Etapa 2: ela só
transforma texto em texto, e o montador recebe o `MASMAPRG.ASM` como recebia
qualquer fonte. A quebra da linha em rótulo, operação e operando é a da
`LinhaMacro`, que usa o mesmo `AnalisadorLinha.palavras` do montador; por isso
as regras de coluna e de comentário são as mesmas nas duas etapas.

### Demonstração da parte E

No teste 1, mostrar o `MASMAPRG.ASM`: a definição sumiu, cada chamada virou
comentário seguido de três linhas, e o `DOBRAR` virou `DOBRAR EQU *`. No teste
3, mostrar que a expansão de `ESCALA 2` não gera nenhuma linha no
`MASMAPRG.ASM`, só define `MULESC` e `DIVESC` (a definição aninhada), e que a
chamada seguinte de `MULESC` já sai com `SHIFTR A,2`. No teste 4, seguir a pilha de expansões com a tabela da estratégia
E2 e mostrar as chamadas de `MULT` como comentários dentro da expansão de
`DELTA`. No código, mostrar o `proximaLinha` e o laço do `processar`. Para os
erros, rodar o `erros/macro-recursiva.asm` e o `erros/falta-mend.asm`.

### Validação da parte E (13/11/2026)

Os testes foram executados em um diretório temporário fora do repositório,
compilados com OpenJDK 25.0.1 e `javac -encoding UTF-8`. Como o `Argumentos`
(parte A), a `Substituicao` (parte C) e o `MacroMontador` e o `MacroConsole`
(parte F) ainda não estavam no GitHub, essas quatro classes vieram do zip da
Etapa 3; o resto do código era o do repositório, com o `ProcessadorMacros`
desta parte. Foram aprovadas 10 verificações:

- **Testes 1 a 5 (5):** cada um passou pelo `MacroConsole` sem erros, com o
  número de chamadas expandidas esperado (2, 2, 5, 8 e 5), e o programa objeto
  rodou no `TesteConsole` com os valores da tabela da Seção 7.6 do guia:
  TOTAL = 12 e DOBRO = 24; D1 = 7 e D2 = 16; R1 = 15, R2 = 240 e R3 = 7;
  D1 = 25 e D2 = -16; CONTA = 14 e OUTRA = 97.
- **Testes de erro (5):** cada arquivo de `testes/macros/erros/` deu
  exatamente a mensagem da sua primeira linha: `falta o MEND da macro DOBRA`
  (linha 3), `MEND sem MACRO correspondente` (linha 4), `parametros demais na
  chamada de SOMA (ela tem 3)` (linha 8), `a macro LACO chama a si mesma, e a
  expansao nunca terminaria` (linha 8, na expansão de `LACO`) e, no
  `sem-ser.asm`, nenhum erro de macro e o `simbolo duplicado: POS` do
  montador na linha 20 do `MASMAPRG.ASM`.

## 11. Etapa 3 — Listas de parâmetros (Samuel, parte A)

Esta parte segue o capítulo 4 do Beck e os slides "03 - Macros" do professor (o
protótipo com os parâmetros formais e a lista de parâmetros reais da chamada). A
implementação parte de uma versão de referência do grupo, montada a partir desse
material; ela foi conferida e testada, e os cuidados que encontramos estão
descritos nas estratégias abaixo. São duas classes do pacote `sicxe.macro`:
`ErroMacro`, a exceção do processador de macros, e `Argumentos`, que lê os
parâmetros formais do protótipo e associa os parâmetros reais de cada chamada.

### Estruturas de dados

**ErroMacro** é uma exceção (`RuntimeException`) lançada por quem detecta um erro
de macro: parâmetros demais na chamada, palavra-chave inexistente, formal mal
escrito. Quem lança não sabe em que linha está. O `ProcessadorMacros` captura o
erro, junta o número da linha e segue para a linha seguinte, de modo que todos os
erros aparecem de uma vez, como o montador faz com o `ErroMontagem`.

**Argumentos** não guarda dados: é uma classe final, com construtor privado e
três métodos estáticos. O que ela produz é a **lista de parâmetros reais** dos
slides, um `String[] valores` com uma posição a mais que o número de formais:

| Posição | Conteúdo | Quem preenche |
|---|---|---|
| `valores[0]` | o número de série da expansão (`.SER`) | o `ProcessadorMacros`; o `associar` deixa `null` |
| `valores[1]` a `valores[n]` | o parâmetro real de cada formal, ou o padrão | `Argumentos.associar` |

A posição `k` do vetor é a mesma do `?k` no esqueleto da macro (Pedro):
`valores[1]` substitui o `?1`, `valores[2]` o `?2`, e assim por diante.

Exemplo, com `INCR  MACRO  &VAR,&PASSO=1,&OP=ADD` (formais `[&VAR, &PASSO, &OP]` e
padrões `["", "1", "ADD"]`):

| Chamada | `valores` devolvido |
|---|---|
| `INCR CONTA` | `[null, CONTA, 1, ADD]` |
| `INCR CONTA,5` | `[null, CONTA, 5, ADD]` |
| `INCR OP=SUB,VAR=CONTA` | `[null, CONTA, 1, SUB]` |
| `INCR CONTA,,SUB` | `[null, CONTA, 1, SUB]` |
| `INCR OUTRA,OP=SUB,PASSO=3` | `[null, OUTRA, 3, SUB]` |

### Funções desenvolvidas

| Classe | Método ou construtor | Responsabilidade |
|---|---|---|
| `ErroMacro` | `ErroMacro(String mensagem)` | Cria o erro com a mensagem que vai para a lista de erros, depois de o processador juntar o número da linha. |
| `Argumentos` | `separar(String operando)` | Quebra o operando nas vírgulas, sem quebrar dentro de apóstrofos: `A,C'X,Y',,B` dá quatro itens (`A`, `C'X,Y'`, vazio e `B`). `null` e `""` dão lista vazia. |
| `Argumentos` | `lerFormais(Macro macro, String operando)` | Lê o protótipo (`&A,&B,&C=TOTAL`) e guarda cada formal, em maiúsculas, e o seu padrão (ou `""`) na `Macro`, pelo `adicionarFormal`. Lança `ErroMacro` se o nome for inválido. |
| `Argumentos` | `associar(Macro macro, String operando)` | Associa os parâmetros reais da chamada aos formais, por posição ou por palavra-chave, e devolve o `String[] valores`. Quem ficou sem valor, ou com valor vazio, recebe o padrão. |
| `Argumentos` | `nomeValido(String nome)` (privado) | Confere `&NOME` ou `NOME`: uma letra no começo e depois só letras e dígitos. |

### Estratégias adotadas

- **Vírgula entre apóstrofos não separa.** O `separar` anda pelo texto caractere a
  caractere e inverte o `entreApostrofos` a cada `'`; só uma vírgula fora dos
  apóstrofos fecha um parâmetro. É o mesmo cuidado que o montador tem com a
  constante `C'...'`, de modo que `C'A,B'` é um parâmetro só. Um parâmetro vazio
  (`X,,Z`) é mantido como item vazio, porque a posição dele conta.
- **Posicional ou palavra-chave.** Um parâmetro real é palavra-chave quando tem um
  `=` e o que vem antes é um nome válido; a posição é buscada com o
  `Macro.indiceFormal`, que aceita o nome com ou sem `&` (na chamada se escreve
  `PASSO=5` para o formal `&PASSO`). Os demais são posicionais. Um `=` dentro de
  apóstrofos (`C'A=B'`) ou no começo (`=C'A'`) não faz do parâmetro uma
  palavra-chave.
- **O contador do posicional só conta posicionais.** A variável
  `proximaPosicao` só avança nos parâmetros posicionais e não pula posições já
  preenchidas por palavra-chave. Por isso a ordem importa: `OUTRA,OP=SUB,PASSO=3`
  funciona (o posicional vai para a posição 1 e as palavras-chave para as
  posições 3 e 2), mas `VAR=B,A` dá erro, porque o `A` iria para a posição 1, que
  a palavra-chave `VAR` já preencheu.
- **Omitido ou vazio vira o padrão.** Depois de associar tudo, cada posição sem
  valor, ou com valor vazio, recebe o padrão do protótipo. É assim que
  `CONTA,,SUB` dá `PASSO = 1`. Sem padrão, o valor fica vazio e, se a linha
  precisar dele, quem reclama é o montador. O valor é copiado como texto, sem ser
  avaliado, como o resto do processador.
- **Erros.** Todos são `ErroMacro`, sem número de linha; o processador junta a
  linha:

| Situação | Mensagem |
|---|---|
| Formal mal escrito | `parametro formal invalido: '&1X' (use &NOME, so letras e digitos)` |
| Formal repetido (lançado pela `Macro`) | `parametro formal repetido: &A` |
| Palavra-chave que não existe | `a macro INCR nao tem o parametro ZZ` |
| Parâmetros demais | `parametros demais na chamada de INCR (ela tem 3)` |
| Mesmo parâmetro duas vezes | `o parametro &VAR recebeu valor duas vezes` |

- **Formais sem `&`.** O `nomeValido` aceita o nome com ou sem `&`, porque também
  serve aos nomes de palavra-chave, que não levam `&`; por isso o `lerFormais`
  aceita `SOMA MACRO P,Q`. Isso funciona se o corpo escreve os nomes do mesmo
  jeito (`LDA P`), mas o `&` é recomendado: sem ele, um formal com o nome de um
  registrador ou de uma instrução (`A`, `X`, `ADD`) troca também essas palavras
  no corpo, porque a troca é por palavra inteira. E a mistura não funciona: com
  `SOMA MACRO A,B` e o corpo `LDA &A`, o `&A` nunca é trocado, e o montador
  reclama depois, no fonte expandido, com `simbolo indefinido: &A`. Todos os
  testes escrevem os formais com `&`.
- **Espaço depois da vírgula.** A chamada `SOMA X, Y` tem um parâmetro só: depois
  do operando, o resto da linha é comentário (a mesma regra do montador), então o
  `Y` não chega ao `Argumentos`. Os parâmetros se escrevem sem espaços:
  `SOMA X,Y`.
- **Reaproveitamento.** As duas classes não mexem no montador da Etapa 2 nem na
  `Macro` do Pedro: o `Argumentos` só usa o `adicionarFormal`, o `indiceFormal`,
  a lista `formais` e a lista `padroes` dela.

### Demonstração da parte A

No teste 5 (`05-palavra-chave.asm`), mostrar as cinco chamadas do `INCR` e o que
o `associar` devolve para cada uma (a tabela das estruturas de dados): os dois
padrões (`INCR CONTA`, `CONTA` vira 11), o posicional (`INCR CONTA,5`, 16), a
palavra-chave em qualquer ordem (`OP=SUB,VAR=CONTA`, 15), o parâmetro omitido
(`CONTA,,SUB`, 14) e o misturado (`OUTRA,OP=SUB,PASSO=3`, `OUTRA` vira 97). Mostrar
também o `C'X,Y'` como parâmetro único. Para o erro, rodar o
`erros/parametros-demais.asm`: o `associar` lança `parametros demais na chamada
de SOMA (ela tem 3)`, e o processador acrescenta `macros, linha 8`.

## 12. Etapa 3 — Substituição de parâmetros e programas de teste (Eduardo, parte C)

A `Substituicao` faz as duas trocas de texto do processador de macros: na definição, troca cada parâmetro formal do corpo pela posição dele no protótipo (`&A` → `?1`, `.SER` → `?0`); na expansão, troca cada `?n` pelo parâmetro real número n. O `ProcessadorMacros` (João) chama o `preparar` em cada linha do corpo e o `expandir` em cada linha do esqueleto. O código é o da versão de referência do grupo, sem mudanças.

### Estruturas de dados

A `Substituicao` não guarda dados: é uma classe final, com construtor privado e dois métodos estáticos. Ela recebe do `ProcessadorMacros`:

- a **pilha de formais** (`List<List<String>>`): uma lista de formais para cada definição aberta. `pilha.get(0)` é a macro que está sendo guardada; as seguintes são macros definidas dentro dela. Cada lista tem `.SER` na posição 0 e, depois dele, os formais em maiúsculas, com o `&` (`&A`, `&B`...);
- a **lista de parâmetros reais** (`String[] valores`), montada pelo `Argumentos` (Samuel), com o número de série de 4 dígitos na posição 0 e os padrões já aplicados.

O `?n` é a notação do Beck para o parâmetro posicional. O `#` dos slides não serve aqui, porque no SIC/XE ele quer dizer imediato (`LDA #5`).

### Funções desenvolvidas

| Método | O que faz |
|---|---|
| `preparar(texto, pilha)` | Percorre o texto palavra por palavra. Se a palavra é formal da macro de fora (nível 0 da pilha), troca pela posição: `LDA &A` → `LDA ?1`, `J FIM.SER` → `J FIM?0`. O resto é copiado como está. |
| `expandir(linha, valores)` | Troca cada `?n` por `valores[n]`: `LDA ?1` → `LDA PRECO`, `J FIM?0` → `J FIM0003`. Um `?n` sem valor vira texto vazio. |
| `posicaoNaMacroDeFora(...)` (privado) | Procura a palavra do nível mais de dentro para o mais de fora e devolve a posição só se o primeiro nível em que ela aparece é o 0. |
| `fimDaPalavra(...)` (privado) | Acha onde a palavra termina. Palavra é uma sequência de letras, dígitos e `&`; o `.SER` é tratado como uma palavra só, mesmo começando com ponto. |
| `ehDaPalavra(...)` (privado) | Diz se o caractere faz parte de uma palavra. |

### Estratégias adotadas

- **Pré-tratamento na definição.** Os formais viram posições uma vez só, quando a macro é guardada. Assim a expansão não precisa saber o nome de nenhum formal: só troca `?n` por `valores[n]`.
- **Troca por palavra inteira.** Com o formal `&A`, o texto `&AB` não muda, porque `&AB` é outra palavra. Isso evita trocar um pedaço de nome.
- **Formal de macro de dentro fica com o nome.** Numa definição aninhada (teste 3), um `&X` que é formal da macro de dentro não vira `?n` na definição da de fora. Ele só é trocado quando a macro de dentro for definida, durante a expansão da de fora. Procurar do nível de dentro para o de fora é o par #(d,i) dos slides: d é o nível onde o nome foi declarado, i a posição.
- **`.SER` é o parâmetro 0.** Ele entra na pilha de formais como os outros, e o número de série entra em `valores[0]`. Com isso, `POS.SER` vira `POS?0` na definição e `POS0001`, `POS0002`... nas expansões, sem nenhum código especial no `expandir`.
- **Maiúsculas e minúsculas.** A palavra é comparada em maiúsculas, e o texto de fora dos formais é copiado como foi escrito.

### Programas de teste e resultados esperados

Os programas ficam em `testes/macros/`. Os `.lst` e `.obj` ao lado de cada fonte foram gerados pelo `MacroConsole`; a listagem mostra o fonte expandido inteiro, com endereço e bytes. O `MASMAPRG.ASM` que o `MacroConsole` grava ali não vai para o repositório.

```bash
java -cp bin sicxe.macro.MacroConsole testes/macros/<arquivo>.asm             # expande e monta
java -cp bin sicxe.io.TesteConsole testes/macros/<arquivo>.obj <enderecos>    # roda
```

| Teste | O que exercita | Chamadas expandidas | Bytes carregados | Endereço | Valor esperado |
|---|---|---|---|---|---|
| `01-soma` | parâmetros posicionais; rótulo na chamada (`DOBRAR EQU *`) | 2 | 27 | TOTAL = `00001B` | `00000C` (12) |
|  |  |  |  | DOBRO = `00001E` | `000018` (24) |
| `02-rotulos` | rótulo dentro da macro com `.SER` (`POS0001`, `POS0002`) | 2 | 57 | D1 = `000039` | `000007` (7) |
|  |  |  |  | D2 = `00003C` | `000010` (16) |
| `03-definicao-aninhada` | macro que define outras macros; redefinição | 5 | 42 | R1 = `00002A` | `00000F` (15) |
|  |  |  |  | R2 = `00002D` | `0000F0` (240) |
|  |  |  |  | R3 = `000030` | `000007` (7) |
| `04-chamada-aninhada` | macro que chama outra, definida depois dela; `#4` como parâmetro | 8 | 93 | D1 = `00005D` | `000019` (25) |
|  |  |  |  | D2 = `000060` | `FFFFF0` (−16) |
| `05-palavra-chave` | `MCDEFN`/`MCEND`; palavra-chave, padrão e parâmetro omitido | 5 | 54 | CONTA = `000030` | `00000E` (14) |
|  |  |  |  | OUTRA = `000033` | `000061` (97) |

### Testes de erro (`testes/macros/erros/`)

A primeira linha de cada arquivo traz a mensagem esperada.

| Arquivo | Mensagem esperada |
|---|---|
| `falta-mend.asm` | `macros, linha 3: falta o MEND da macro DOBRA` |
| `mend-sem-macro.asm` | `macros, linha 4: MEND sem MACRO correspondente` |
| `parametros-demais.asm` | `macros, linha 8: parametros demais na chamada de SOMA (ela tem 3)` |
| `macro-recursiva.asm` | `macros, linha 8 (na expansao de LACO): a macro LACO chama a si mesma, e a expansao nunca terminaria` |
| `sem-ser.asm` | `montador (MASMAPRG.ASM), linha 20: simbolo duplicado: POS (ja definido na linha 12)` |

Os quatro primeiros são pegos pelo processador de macros, e o `MASMAPRG.ASM` não é gerado. O `sem-ser.asm` passa pelo processador sem erro; quem acusa é o montador, no fonte expandido. Ele mostra por que o `.SER` existe: é o teste 2 com `POS` no lugar de `POS.SER`.

### Validação da parte C (14/11/2026)

Com a `Substituicao` no lugar do esqueleto, o repositório compila por inteiro (o `MontadorConsole` da Etapa 2 ainda não está no GitHub, mas nenhuma classe depende dele). Os cinco testes passaram pelo `MacroConsole` com o número de chamadas e de bytes da tabela acima, os `.lst` e `.obj` saíram idênticos aos de referência, e o `TesteConsole` deu os valores esperados. Os cinco testes de erro deram a mensagem da primeira linha de cada arquivo.

## 13. Etapa 4 — O módulo objeto, o símbolo externo e a TSG (Pedro, parte D)

Na Etapa 4 a minha parte tem três pedaços. O primeiro é o `ModuloObjeto`, do
pacote `sicxe.carregador`, que guarda um programa objeto depois de lido e
confere se os registros fazem sentido. O segundo é o símbolo externo no
montador: a `TabelaSimbolos` passou a marcar os nomes que vêm do `EXTREF`, e a
`Expressao` passou a aceitar esses nomes nas contas. O terceiro é a
`TabelaSimbolosGlobais` e o `ErroLigacao`, do pacote novo `sicxe.ligador`, que
o ligador usa para saber o endereço de cada símbolo externo. Parti da versão de
referência do guia do grupo. As ideias vêm dos slides "04 - Projetos de
computadores 1 - Ligadores 1" do professor (tabela de definição, tabela de uso
e tabela de símbolos globais) e do Beck: a seção 2.3.5 para os registros D, R e
o M revisado, e a seção 3.2.3 para a ESTAB e o mapa de carga.

### Estruturas de dados

**ModuloObjeto** guarda uma seção de controle (de um H até o E) com os valores
já convertidos para número:

| Campo | Tipo | Conteúdo |
|---|---|---|
| `nome` | `String` | o nome do registro H, sem os espaços do fim; começa como `""` |
| `inicio` | `int` | o endereço do `START`, do registro H |
| `tamanho` | `int` | o tamanho do programa em bytes, do registro H |
| `definicoes` | `Map<String, Integer>` (`LinkedHashMap`) | os símbolos do registro D, cada um com o endereço relativo ao começo |
| `referencias` | `List<String>` | os nomes do registro R |
| `textos` | `List<Texto>` | um item para cada registro T |
| `modificacoes` | `List<Modificacao>` | um item para cada registro M |
| `execucao` | `Integer` | o endereço do registro E; `null` quando o E vem sem endereço |

O `execucao` é `Integer` e não `int` porque um módulo com `END` sem operando
(uma sub-rotina, como o `SOMAV` do teste 2 do ligador) gera um E sem endereço,
e eu precisava de um valor que dissesse "não tem", diferente de 0.

As duas classes internas são só dados, com campos finais:

| Classe | Campo | Tipo | Conteúdo |
|---|---|---|---|
| `Texto` | `endereco` | `int` | onde fica o primeiro byte, como o montador calculou (contando o `START`) |
| `Texto` | `bytes` | `int[]` | os bytes do registro, um por posição |
| `Modificacao` | `endereco` | `int` | onde começa o campo, relativo ao começo do programa |
| `Modificacao` | `meiosBytes` | `int` | o tamanho do campo: 5 no formato 4, 6 numa palavra |
| `Modificacao` | `sinal` | `char` | `'+'` ou `'-'` |
| `Modificacao` | `simbolo` | `String` | o símbolo do M revisado; `null` no M da Etapa 2, que não tem símbolo |

Com o PROGA da Fig. 3.9 do Beck, cada registro vira um campo assim:

```
Registro                            Campo do ModuloObjeto
H^PROGA ^000000^000063              nome = "PROGA", inicio = 0x0, tamanho = 0x63
D^LISTA ^000040^ENDA  ^000054       definicoes = {LISTA=0x40, ENDA=0x54}
R^LISTB ^ENDB  ^LISTC ^ENDC         referencias = [LISTB, ENDB, LISTC, ENDC]
T^000020^0A^03201D77100004050014    textos[0] = Texto(0x20, {03, 20, 1D, 77, 10, 00, 04, 05, 00, 14})
M^000024^05^+LISTB                  modificacoes[0] = Modificacao(0x24, 5, '+', "LISTB")
E^000020                            execucao = 0x20
```

Comparando com os slides: o `definicoes` (registro D) é a tabela de definição
do módulo, e as `modificacoes` com símbolo, junto com o `referencias` (registro
R), são a tabela de uso. Usei `LinkedHashMap` no `definicoes` para manter a
ordem em que os símbolos aparecem no D, que é a ordem do `EXTDEF`.

**O símbolo externo na tabela de símbolos.** O `TabelaSimbolos.Simbolo` ganhou
o campo `externo` (`boolean`). Um nome do `EXTREF` entra com `valor` 0,
`relativo` falso e `externo` verdadeiro. Deixei o construtor antigo, de 4
parâmetros, chamando o novo com `externo` falso, então as chamadas que já
existiam na `Passagem1` continuam iguais.

**Os campos novos do `Expressao.Valor`:**

| Campo | Tipo | Conteúdo |
|---|---|---|
| `valor` | `int` | a parte da conta que o montador já sabe (os externos contam 0) |
| `relativo` | `boolean` | já existia; agora é verdadeiro quando `relativos` é 1 |
| `relativos` | `int` | o saldo de endereços do próprio programa: -1, 0 ou +1 (-1 só com externo) |
| `externos` | `List<String>` | cada símbolo externo com o sinal, na ordem dos termos: `+ENDC`, `-LISTC` |
| `posicaoRelocacao` | `int` | em que posição da lista de externos entra o endereço do próprio programa |

**TabelaSimbolosGlobais** guarda um `Map<String, Entrada>` criado como
`LinkedHashMap`, com o nome do símbolo como chave. Cada `Entrada` tem o `nome`,
o `endereco` no programa ligado, o `modulo` que definiu o símbolo e o
`tamanho`, que só vale para nome de módulo (para os outros símbolos é -1).
Escolhi o `LinkedHashMap` pelos dois usos que a tabela tem. Na Passagem 2 do
ligador, cada M com símbolo faz uma busca pelo nome, e o mapa acha direto. No
mapa de carga, a ordem tem que ser a ordem em que os módulos e os D foram
lidos, e o `LinkedHashMap` guarda exatamente a ordem de inserção. Um `HashMap`
perderia a ordem, e uma lista obrigaria a procurar um por um. Nos slides esta é
a TSG; no Beck, a ESTAB.

### Funções desenvolvidas

| Classe | Método ou construtor | Responsabilidade |
|---|---|---|
| `ModuloObjeto.Texto` | `Texto(int endereco, int[] bytes)` | Guarda um registro T. |
| `ModuloObjeto.Modificacao` | `Modificacao(int endereco, int meiosBytes, char sinal, String simbolo)` | Guarda um registro M; `simbolo` `null` para o M sem símbolo. |
| `ModuloObjeto.Modificacao` | `ehRelocacao(String nomeDoModulo)` | Diz se o M é relocação (sem símbolo, ou com o nome do próprio módulo) ou ligação (outro símbolo). |
| `ModuloObjeto` | `fim()` | Devolve `inicio + tamanho`, o primeiro endereço depois do programa. |
| `ModuloObjeto` | `validarTexto(Texto t)` | Lança `ErroCarga` se algum byte do T cai fora de `inicio` até `fim() - 1`. |
| `ModuloObjeto` | `validarModificacao(Modificacao m)` | Lança `ErroCarga` se o campo do M passa do tamanho do programa. |
| `ModuloObjeto` | `validar()` | Confere o módulo inteiro no registro E: o limite de 1 MB, todos os T, todos os M, os D e o endereço de execução. |
| `TabelaSimbolos.Simbolo` | `Simbolo(String nome, int valor, boolean relativo, int linha)` | O construtor da Etapa 2; cria o símbolo com `externo` falso. |
| `TabelaSimbolos.Simbolo` | `Simbolo(String nome, int valor, boolean relativo, int linha, boolean externo)` | O construtor novo, com o campo `externo`. |
| `TabelaSimbolos` | `definir(String nome, int valor, boolean relativo, int linha)` | Define um rótulo do programa; nome repetido é `simbolo duplicado`. Agora passa pelo `inserir` privado. |
| `TabelaSimbolos` | `definirExterno(String nome, int linha)` | Define um nome do `EXTREF`, com valor 0 e `externo` verdadeiro; usa o mesmo `inserir`, então também acusa nome repetido. |
| `TabelaSimbolos` | `contem`, `buscar`, `todos` | Não mudaram. |
| `Expressao.Valor` | `Valor(int valor, boolean relativo)` | O construtor da Etapa 2; vira saldo 1 ou 0 e lista de externos vazia. |
| `Expressao.Valor` | `Valor(int valor, int relativos, List<String> externos, int posicaoRelocacao)` | O construtor novo, com o saldo e os externos. |
| `Expressao.Valor` | `registrosM()` | Devolve os registros M do valor na ordem dos termos: os externos e, se o saldo não é 0, um `+` ou `-` sozinho na `posicaoRelocacao`. Lista vazia quer dizer número fixo. |
| `Expressao` | `avaliar(String texto, TabelaSimbolos simbolos, int lc)` | Avalia a expressão e recusa símbolo externo. É o que EQU, ORG, RESB, RESW, BASE e END usam. |
| `Expressao` | `avaliarComExternos(String texto, TabelaSimbolos simbolos, int lc)` | Avalia a expressão aceitando externos, que contam 0 e vão para a lista com o sinal. É o que as instruções e o `WORD` usam. |
| `ErroLigacao` | `ErroLigacao(String mensagem)` | O erro do ligador (filho de `RuntimeException`). |
| `TabelaSimbolosGlobais.Entrada` | `Entrada(String nome, int endereco, String modulo, int tamanho)` | Guarda um símbolo da TSG. |
| `TabelaSimbolosGlobais.Entrada` | `ehModulo()` | Diz se a entrada é nome de módulo (`tamanho` maior ou igual a 0). |
| `TabelaSimbolosGlobais` | `definirModulo(String nome, int endereco, int tamanho)` | Põe o nome de um módulo na TSG, com o endereço dele (o CSADDR) e o tamanho. |
| `TabelaSimbolosGlobais` | `definir(String nome, int endereco, String modulo)` | Põe um símbolo do registro D na TSG, já com o endereço no programa ligado. |
| `TabelaSimbolosGlobais` | `contem(String nome)` | Diz se o nome está na TSG. |
| `TabelaSimbolosGlobais` | `buscar(String nome)` | Devolve a entrada, ou `null` se nenhum módulo definiu o nome. |
| `TabelaSimbolosGlobais` | `todas()` | Devolve as entradas na ordem em que entraram. |
| `TabelaSimbolosGlobais` | `mapaDeCarga()` | Monta o mapa de carga em texto: cada módulo com endereço e tamanho, e embaixo os símbolos dele. |

### Estratégias adotadas

**D1: o `ModuloObjeto`.** O `LeitorObjeto` do Victor chama o `validarTexto`
assim que monta cada `Texto`, e o `validarModificacao` assim que monta cada
`Modificacao`. Fiz a validação separada por registro para isso: se eu deixasse
tudo para o fim do arquivo, a mensagem não saberia em que linha está o
registro errado. Como o leitor põe o número da linha na frente da mensagem que
eu lanço, o arquivo `testes/carregador/erros/t-fora-do-programa.obj` dá
`linha 4: registro T de 000003 a 000005 fora do programa ERRO2 (que vai de
000000 a 000002)`, apontando o T de verdade. O `validar` é chamado no registro
E, quando o módulo está completo. Ele confere o que só dá para conferir no fim
(o endereço de execução, que vem no próprio E) e repete a conferência dos T e
dos M, para servir também a um módulo montado em código, sem passar pelo
leitor.

Os endereços seguem a convenção do Beck: o do T e o do E são os que o montador
calculou, contando o `START`; o do D e o do M são relativos ao começo do
programa. Dá para ver isso no `03-enderecamento.obj` da Etapa 2, que começa em
1000: os T são `T^001000...` e `T^00102D...`, e os M são `M^000001^05` e
`M^00002D^06`. A razão é o que cada um quer dizer. O T diz onde o byte fica se
o programa for carregado onde foi montado, e o carregador só soma a constante
de relocação. O D e o M falam de uma posição dentro do programa, que não muda
quando o programa muda de lugar, e o ligador só soma o endereço do módulo. Por
isso o `validarTexto` compara com o intervalo de `inicio` até `fim() - 1`, e o
`validarModificacao` compara com o `tamanho`.

No D, a conferência é `endereco > tamanho`, e não `>=`. Um símbolo pode valer
exatamente o tamanho do módulo: é o caso do `FIMV EQU *` no fim do módulo
`DADOS` do teste 2 do ligador, que vale 0F num módulo de tamanho 0F.

O `ehRelocacao` decide a única coisa que muda entre carregar e ligar. Um M sem
símbolo (o da Etapa 2) ou com o nome do próprio módulo (`+PROGA` no PROGA) só
diz "este campo guarda um endereço deste programa", e a correção é somar a
constante. Um M com outro símbolo (`+LISTB` no PROGA) depende de outro módulo,
e só o ligador sabe o valor. O `CarregadorRelocador` do João usa esse método
para recusar um módulo que ainda não foi ligado, e o `Ligador` dele usa para
escolher entre somar a constante do módulo ou o endereço tirado da TSG.

Depois do `validar`, todo byte dos T cabe no programa, todo campo de M cabe no
tamanho e o programa não passa de 1 MB. Com isso, o carregador e o ligador
podem escrever na memória sem conferir cada endereço de novo.

**D2: o símbolo externo na `Expressao`.** O montador não sabe o endereço de um
símbolo de outro módulo. Segui a regra do Beck de calcular o que dá e deixar o
resto para o ligador. No `termo`, um símbolo marcado como externo devolve valor
0, saldo 0 e a lista `[+NOME]`. No `avaliarComExternos`, cada externo do termo
entra na lista da expressão com o sinal combinado: se o termo é subtraído, o
`+` vira `-`, e um `-` viraria `+`. Em `ENDC-LISTC`, o `LISTC` entra como
`-LISTC`. Cada item da lista vira um registro M depois.

Externo não pode ser multiplicado nem dividido. O registro M só tem um sinal e
um símbolo, então o ligador sabe somar ou subtrair um endereço num campo, mas
não tem como fazer `2*LISTB`. O `produto` acusa
`simbolo externo nao pode ser multiplicado nem dividido: LISTB*2`.

O problema que apareceu foi o saldo -1. Na Etapa 2, `-LISTA` sozinho é erro,
porque um campo não pode guardar "menos um endereço". Com externo, isso passa a
fazer sentido: no `REF8 WORD LISTB-LISTA` do PROGA, o `LISTB` é externo e o
`LISTA` é local, e depois de ligado o resultado é a distância entre dois
endereços, que é um número fixo. Por isso deixei o saldo -1 passar só quando a
lista de externos não está vazia. O `LISTB-LISTA` dá valor `FFFFC0` (-40),
saldo -1 e `[+LISTB, -]`, que vira `M^000060^06^+LISTB` e `M^000060^06^-PROGA`
na Fig. 3.9. Sem externo, o -1 continua dando o erro da Etapa 2, com a mesma
mensagem.

O `avaliar` recusa externo. EQU, ORG, RESB, RESW, BASE e END precisam do valor
durante a montagem: o ORG muda o contador de posição, o RESB decide quantos
bytes reservar, o BASE diz o que o registrador B vai ter. Com um externo, o 0
que entra na conta não é o valor de verdade. O `avaliar` chama o
`avaliarComExternos` e, se sobrou algum externo, lança
`simbolo externo nao pode ser usado aqui: LISTC (o valor so existe depois da
ligacao)`.

O `registrosM()` devolve a lista na ordem dos termos. O `+` ou `-` do próprio
programa entra na `posicaoRelocacao`, que é a posição do primeiro termo com
endereço local. No `REF6 WORD ENDC-LISTC+LISTA-1` do PROGA, os dois primeiros
termos são externos e o terceiro é local, então a conta dá:

```
ENDC   externo  ->  +ENDC                 valor 0
-LISTC externo  ->  -LISTC                valor 0
+LISTA local    ->  saldo 1, entra na posicao 2      valor 0x40
-1     numero                             valor -1
resultado: valor 3F, relativos 1, registrosM() = [+ENDC, -LISTC, +]
```

É a mesma ordem dos três M do `REF6` na Fig. 3.9 do Beck (`+ENDC`, `-LISTC`,
`+PROGA`, em `00005A`). Foi por causa dessa ordem que guardei a posição em vez
de pôr o `+` sempre no fim. Conferi as expressões do PROGA com o código:

| Expressão | Valor | `registrosM()` |
|---|---|---|
| `LISTB+4` | `4` | `[+LISTB]` |
| `ENDA-LISTA+LISTC` | `14` | `[+LISTC]` |
| `ENDC-LISTC-10` | `FFFFF6` | `[+ENDC, -LISTC]` |
| `ENDC-LISTC+LISTA-1` | `3F` | `[+ENDC, -LISTC, +]` |
| `ENDA-LISTA-ENDB+LISTB` | `14` | `[-ENDB, +LISTB]` |
| `LISTB-LISTA` | `FFFFC0` | `[+LISTB, -]` |

Um programa sem `EXTREF` dá exatamente o mesmo resultado de antes. Sem nenhum
símbolo externo, a lista fica vazia, o saldo só pode ser 0 ou 1 e as mensagens
de erro são as da Etapa 2. O `relativo` continua existindo com o mesmo
significado, então a `Passagem1`, a `Passagem2` e o `Codificador` que estão no
repositório não precisaram mudar.

**D3: a TSG.** A `TabelaSimbolosGlobais` é a mesma ideia da tabela de símbolos
do montador, um nível acima. No montador, a tabela liga cada rótulo ao valor
dele dentro de um programa. No ligador, a TSG liga cada símbolo externo ao
endereço dele no programa ligado, juntando todos os módulos. A regra do nome
repetido também é a mesma: o `inserir` privado recusa um nome que já está na
tabela.

O nome de cada módulo entra pelo `definirModulo`, sem precisar de `EXTDEF`,
como diz o Beck na seção 2.3.5. É isso que deixa o PRINC do teste 2 fazer
`+JSUB SOMAV`, onde `SOMAV` é o nome do outro módulo. O `tamanho` maior ou
igual a 0 marca a entrada como módulo, e o mapa de carga usa isso para saber
qual linha imprimir.

Separei duas mensagens de nome repetido, porque cada uma pede uma correção
diferente. Se os dois são nomes de módulo, a mensagem é
`dois modulos com o mesmo nome: DUP1`: o mesmo módulo foi posto duas vezes na
lista, ou dois módulos têm o mesmo rótulo no `START`. Nos outros casos, a
mensagem é `simbolo externo duplicado`, com os dois módulos. Ligando o
`duplicado-1.asm` com o `duplicado-2.asm`, o `VALOR` entra primeiro pelo DUP1 e
depois pelo DUP2, e a mensagem é
`simbolo externo duplicado: VALOR (definido em DUP1 e em DUP2)`.

O `buscar` da TSG devolve `null` quando o nome não existe, diferente do
`buscar` da tabela de símbolos do montador, que lança erro. Fiz assim porque
quem monta a mensagem de símbolo indefinido é o `Ligador` do João, que sabe em
qual módulo o símbolo foi usado.

O `mapaDeCarga` imprime a tabela como a da seção 3.2.3 do Beck. No teste,
preenchi a TSG com as contas da Passagem 1 para os três programas do Beck a
partir de 4000 (CSADDR 4000, 4063 e 40E2) e o texto saiu assim, igual ao
livro:

```
Modulo  Simbolo  Endereco  Tamanho
PROGA            004000    000063
        LISTA    004040
        ENDA     004054
PROGB            004063    00007F
        LISTB    0040C3
        ENDB     0040D3
PROGC            0040E2    000051
        LISTC    004112
        ENDC     004124
```

O `ErroLigacao` é filho de `RuntimeException`. A TSG lança o erro, mas ele não
para o ligador: o `Ligador` do João captura cada um e guarda a mensagem numa
lista, para mostrar todos os erros de uma vez, como o montador faz com o
`ErroMontagem`.

### Demonstração da parte D

No bloco 3 do vídeo, carrego o `t-fora-do-programa.obj` e mostro a mensagem com
a linha 4 e o intervalo do programa, explicando que o `ModuloObjeto` confere
cada T assim que ele é lido. No bloco 4, mostro na listagem do PROGA os
símbolos do `EXTREF` com o tipo externo e explico o `REF6`
(`ENDC-LISTC+LISTA-1`): o campo fica `00003F` e a expressão gera os três M,
na ordem da Fig. 3.9. No bloco 5, mostro o mapa de carga dos três programas do
Beck com carga em 4000 e a mensagem do DUP1 e DUP2.

### Validação da parte D (29/11/2026)

Os testes foram escritos numa classe descartável, numa pasta temporária fora do
repositório, compilada com `-cp` apontando para as classes do projeto. Usei o
JDK 25.0.2 com `javac -encoding UTF-8` (o `java` do sistema é um JRE 21, sem
`javac`). Depois a classe e os `.class` dela foram apagados. Foram aprovadas 54
verificações:

- **TabelaSimbolos (6):** `definirExterno` marca o símbolo como externo, com
  valor 0 e absoluto; um símbolo comum fica com `externo` falso; o construtor de
  4 parâmetros dá `externo` falso; nome repetido entre externo e local, nos dois
  sentidos, dá `simbolo duplicado` com a linha da primeira definição.
- **Expressao (25):** `ENDC-LISTC+LISTA-1` com valor `3f`, `relativos` 1 e
  `[+ENDC, -LISTC, +]`; `avaliar("LISTC+1")` lançando
  `simbolo externo nao pode ser usado aqui: LISTC (o valor so existe depois da
  ligacao)`; as oito expressões do PROGA (as seis da tabela acima, mais
  `ENDA-LISTA` e `LISTA`); saldo -1 no `LISTB-LISTA`; sinal inicial em
  `-LISTB`; externo multiplicado, externo dividido e saldo 2 com externo dando
  erro; e, sem externo, os resultados e as mensagens da Etapa 2 (`ENDA-LISTA`,
  `LISTA+TAM*2`, `*`, `LISTA+ENDA`, `-LISTA`, `LISTA*2`, divisão por zero e o
  construtor `Valor(int, boolean)`).
- **TabelaSimbolosGlobais (10):** a mensagem do DUP1 e DUP2; `dois modulos com
  o mesmo nome`; símbolo com o nome de um módulo; `buscar` de nome inexistente
  dando `null`; `contem`; a entrada original mantida depois do erro; a ordem de
  `todas()`; o texto exato do mapa de carga do DUP1 e DUP2 e o dos três
  programas do Beck; e o `ehModulo`.
- **ModuloObjeto (13):** a mensagem do T fora do programa ERRO2; T dentro do
  programa sem erro; M fora do programa; `fim()`; T antes do início num
  programa com `START 1000`; D fora do programa; endereço de execução fora do
  programa; D valendo o tamanho e E sem endereço passando juntos no `validar`;
  programa passando de 1 MB; o `ehRelocacao` sem símbolo, com o nome do módulo
  e com um símbolo externo; e os valores iniciais dos campos (listas vazias,
  `nome` igual a `""` e `execucao` igual a `null`).

Também compilei o projeto inteiro sem erro e rodei o `MacroConsole` nos 5
testes de `testes/montador/` e nos 5 de `testes/macros/`, antes e depois das
mudanças. Nos dois casos o `git status` não mostrou nenhum `.obj` nem `.lst`
modificado: os 20 arquivos continuam iguais aos do GitHub. As classes dos
outros integrantes que usam as minhas (o `LeitorObjeto`, o
`CarregadorRelocador`, o `Ligador` e as mudanças no montador) ainda não estavam
no repositório nesta data, então o teste delas junto com as minhas fica para a
integração.

## 14. Etapa 4 — O endereço de carga e a janela do ligador (Arthur Gausmann, parte G)

Na Etapa 4 a minha parte são as janelas. A janela do simulador ganhou o campo
**Carga em**, que escolhe em que endereço um `.obj` vai ficar na memória, e o
botão **Ligador**. A janela nova, a `JanelaLigador`, junta vários módulos num
programa só e manda esse programa para o simulador. Na janela do montador, a
tabela de símbolos passou a mostrar o tipo "externo". As janelas não calculam
nada: só chamam o carregador relocador e o ligador e mostram o resultado. Parti
da versão de referência do guia do grupo, sem mudanças.

### Estruturas de dados

**JanelaPrincipal** (campos novos)

| Campo | Tipo | Para que serve |
|---|---|---|
| `relocador` | `CarregadorRelocador` | o carregador relocador da parte E, usado para os `.obj` |
| `campoEndereco` | `JTextField` | o endereço de carga em hexadecimal; vazio quer dizer o endereço do `START` |
| `ultimoEndereco` | `Integer` | o endereço da última carga, para o **Reset** recarregar no mesmo lugar (`null`: endereço do `START`) |
| `janelaLigador` | `JanelaLigador` | criada no primeiro clique em **Ligador** |

**JanelaLigador**

| Campo | Tipo | Para que serve |
|---|---|---|
| `simulador` | `JanelaPrincipal` | a janela que recebe o programa ligado |
| `arquivos`, `listaModulos` | `DefaultListModel<File>`, `JList<File>` | os módulos (`.asm` ou `.obj`) na ordem em que vão ficar na memória |
| `campoEndereco` | `JTextField` | o endereço de carga, começando em `4000` |
| `mapaDeCarga`, `programaLigado`, `objetosDosModulos` | `JTextArea` | as três abas: a TSG, o `.obj` gerado pelo ligador e o `.obj` de cada módulo |
| `mensagens` | `JTextArea` | o resumo em verde ou os erros em vermelho |
| `resultado` | `Ligador.Resultado` | a última ligação sem erro, usada pelo **Carregar no simulador**; `null` quando a lista muda |
| `pasta` | `File` | a última pasta aberta (começa em `testes/ligador`) |

### Funções desenvolvidas

**JanelaPrincipal**

| Método | O que faz |
|---|---|
| `carregarArquivo(File arquivo)` | Lê o campo **Carga em** e chama o de baixo. É o que o botão **Carregar programa** e a janela do montador chamam. |
| `carregarArquivo(File arquivo, Integer endereco)` | `.obj`: carrega pelo `CarregadorRelocador` no endereço dado (`null`: o `inicio` do registro H, constante 0). `.hex`: carregador da Etapa 1, como antes. Escreve o resumo no histórico (endereço montado, endereço de carga, constante, registros M, bytes e PC). |
| `enderecoDeCarga()` | Converte o texto do campo para número; vazio dá `null`, texto que não é hexadecimal dá `ErroExecucao`. |
| `comSinal(int valor)` | Escreve a constante de relocação com sinal (`+004000`). |
| `reset()` | Agora recarrega o último arquivo no último endereço, mesmo que o campo tenha mudado. |
| `abrirLigador()` | Ação do botão **Ligador**: cria a `JanelaLigador` no primeiro clique e nos seguintes só a mostra de novo. |

**JanelaLigador**

| Método | O que faz |
|---|---|
| `JanelaLigador(simulador)` | Monta a tela: botões em cima, lista de módulos à esquerda, abas à direita e mensagens embaixo. |
| `adicionar()` | Escolhe um ou mais arquivos e os põe no fim da lista. |
| `remover()`, `mover(int sentido)` | Tira o módulo selecionado ou o sobe e desce na lista (a ordem da lista é a ordem na memória). |
| `invalidar()` | Chamado a cada mudança na lista: descarta a última ligação e desabilita o **Carregar no simulador**. |
| `ligar()` | Lê os módulos pelo `LeitorModulos` (parte F), mostra o objeto de cada um, liga com o `Ligador` (parte E) a partir do endereço do campo e mostra o mapa de carga e o programa ligado. Com erro, mostra a lista em vermelho e não gera o programa. |
| `carregarNoSimulador()` | Grava o programa ligado como `LIGADO.OBJ` na pasta temporária e chama `simulador.carregarArquivo(arquivo, endereco)`. |
| `enderecoDoCampo()` | Converte o campo para número; texto inválido dá `ErroExecucao`. |
| `mostrarMensagem(texto, cor)` | Escreve na área de mensagens com a cor dada. |

**JanelaMontador** (mudança)

| Método | O que faz |
|---|---|
| `montar()` | A coluna de tipo da tabela de símbolos vem do `Listagem.tipo` (parte A), que mostra "relativo", "absoluto" ou "externo". |

### Estratégias adotadas

- **Um campo só para o endereço de carga.** O **Carregar programa** e o
  **Carregar no simulador** da janela do montador usam o mesmo campo, porque a
  janela do montador chama o `carregarArquivo(File)`, que lê o campo. A janela
  do montador não precisou mudar para carregar em outro endereço.
- **Campo vazio é a carga absoluta.** Sem endereço, o programa vai para o
  endereço do `START`, com constante 0, e o resultado é o mesmo das Etapas 2 e
  3. Quem não mexe no campo não vê diferença.
- **Os `.hex` continuam com o carregador da Etapa 1.** A escolha é pela
  extensão. O `Carregador` da Etapa 1 não mudou e continua servindo o
  `TesteConsole`.
- **A carga segura continua.** O `.obj` é carregado primeiro numa memória de
  rascunho. Se o arquivo tiver erro (por exemplo, um T fora do programa), a
  mensagem aparece e a memória de verdade não fica com o programa pela metade.
- **O Reset recarrega no mesmo endereço.** O endereço da carga fica guardado em
  `ultimoEndereco`. Mudar o campo depois de carregar só vale para a próxima
  carga, e o **Reset** volta ao estado de antes de rodar.
- **A janela do ligador liga já no endereço de carga.** É o carregador-ligador
  dos slides: o mapa de carga mostra os endereços de verdade (com 4000 e os
  três programas do Beck, igual à seção 3.2.3). O programa ligado continua
  relocável, então mudar o campo depois de ligar e carregar em outro endereço
  também funciona: o relocador aplica os M do programa ligado.
- **A ponte continua sendo o `.obj`.** Como na Etapa 2, a janela do ligador não
  mexe na memória: grava o `LIGADO.OBJ` na pasta temporária e chama o mesmo
  `carregarArquivo` do simulador. A pasta temporária evita sobrescrever arquivos
  de `testes/`.
- **"Carregar no simulador" só depois de ligar sem erros.** O botão começa
  desabilitado, liga depois de uma ligação sem erro e desliga a cada mudança na
  lista, porque a ligação anterior deixa de valer.
- **Os erros aparecem todos de uma vez.** O `Ligador` guarda os erros numa lista
  sem parar; a janela mostra a contagem e cada mensagem, e o mapa de carga
  aparece mesmo assim, com os símbolos que foram definidos.
- **Abas e uma janela só, escondida ao fechar**, como a janela do montador.

### Demonstração da parte G

No bloco 1 do vídeo, mostro o simulador com o campo **Carga em** e o botão
**Ligador**. No bloco 2, carrego o `testes/carregador/01-relocacao.obj` com o
campo vazio (vai para 0) e depois com 4000: o histórico mostra a constante
`+004000` e os 2 registros M, e o **Rodar** termina com `00002A` em 4023. No
bloco 6, abro o **Ligador**, adiciono `02-princ.asm`, `02-somav.asm` e
`02-dados.asm`, ligo em 4000, mostro as três abas e clico em **Carregar no
simulador**: o programa roda e deixa TOTAL = 50 em 401E.

### Validação da parte G (30/11/2026)

Compilação de todos os fontes com `javac -encoding UTF-8` (OpenJDK 17). Como o
`CarregadorRelocador`, o `Ligador`, o `LeitorModulos`, o `ProgramaObjeto` novo e
as mudanças da `Listagem`, do `Codificador` e da `Passagem2` ainda não estavam
no GitHub nesta data, montei uma cópia do projeto numa pasta temporária, fora
do repositório, com essas classes tiradas da versão de referência do guia, e os
programas de teste do ligador da Seção 7 do guia. O teste foi uma classe
descartável que cria a `JanelaPrincipal` e a `JanelaLigador` e chama os métodos
dos botões. Todas as verificações passaram:

- **Carga em 4000:** o `01-relocacao.obj` é carregado com
  `Programa RELOC carregado em 004000 (montado em 000000, constante de relocacao +004000, 2 registro(s) M aplicado(s)), 35 bytes. PC inicial = 004000`;
  depois de rodar, mem[`004020`] = `00401D`, mem[`004023`] = 42 e
  mem[`004026`] = 26;
- **Reset:** com o campo mudado para 7000, o **Reset** recarrega em 4000;
- **campo vazio:** o mesmo `.obj` vai para `000000`, com constante `+000000`;
- **`.hex`:** o `testes/01-soma.hex` continua com o carregador da Etapa 1
  (`Programa carregado: 01-soma.hex (12 bytes)`);
- **ligador, Beck em 4000:** o mapa de carga é igual ao da seção 3.2.3
  (PROGA em 004000, PROGB em 004063, PROGC em 0040E2, ENDC em 004124), a
  mensagem é
  `Ligado sem erros: 3 modulo(s), de 004000 a 004132 (307 bytes), 10 registro(s) M para a carga, execucao em 004020.`,
  e depois do **Carregar no simulador** mem[`004054`] = `004126` e
  mem[`004130`] = `000083`;
- **ligador, teste 2 em 7000:** depois de carregar e rodar, TOTAL = 50 em
  701E, ULTIMO = 20 em 7021 e TAMVET = 12 em 7024
  (`Execucao encerrada por RSUB apos 30 instrucoes.`);
- **erro:** só o PROGA na lista dá
  `4 erro(s). O programa ligado nao foi gerado.` com
  `modulo PROGA: simbolo externo indefinido: LISTB` e os outros três;
- **janela do montador:** montando o PROGA, a tabela de símbolos mostra
  `LISTB`, `ENDB`, `LISTC` e `ENDC` como "externo"; o `05-copia-texto.asm`
  continua montando igual, com os símbolos relativos.

Nenhum arquivo de `testes/` do repositório foi alterado.

## 15. Etapa 4 — O campo do registro M e as diretivas externas (Samuel, parte A)

Na Etapa 4 a minha parte tem dois pedaços. No carregador, o `ErroCarga` e a
`Relocacao`, do pacote `sicxe.carregador`: a soma dentro do campo de um registro
M, que o carregador relocador usa para corrigir os endereços e o ligador usa
para somar o endereço dos símbolos externos. No montador, as diretivas `EXTDEF`
e `EXTREF` (e `INTDEF`/`INTUSE`, a notação dos slides), na `Diretivas` e na
`Passagem1`, e o tipo "externo" na listagem. As ideias vêm dos slides "04 -
Projetos de computadores 1 - Ligadores 1" do professor (carregador relocador e
identificação explícita dos símbolos) e do Beck: as seções 2.2.2 e 3.2.1 para o
registro M e a seção 2.3.5 para o `EXTDEF`, o `EXTREF` e os registros D e R. A
implementação parte de uma versão de referência do grupo, montada a partir
desse material; ela foi conferida e testada, e os cuidados que encontramos
estão descritos nas estratégias abaixo.

### Estruturas de dados

**ErroCarga** é uma exceção filha do `ErroExecucao`, lançada por quem encontra
um erro ao ler ou carregar um programa objeto: registro mal formado, programa
que não cabe na memória, referência externa que só o ligador resolve. É filha do
`ErroExecucao` porque o carregador da Etapa 1 já avisava os erros de carga com
ele, e a janela do simulador já sabe mostrar.

**O campo de um registro M.** A `Relocacao` não guarda estado: é uma classe só
de métodos. O que ela manipula é o campo que o registro M descreve, pelo
endereço do primeiro byte e pelo tamanho em meios-bytes (um meio-byte é um
dígito hexadecimal, 4 bits). Dele saem dois números:

| Registro M | Campo | Bytes lidos | Máscara | O que fica de fora |
|---|---|---|---|---|
| `M^000004^05` (o `+JSUB DOBRA` do teste do carregador) | o endereço de 20 bits do formato 4 | 3, a partir de 0004 | `0FFFFF` | a metade de cima do primeiro byte (`x b p e`) |
| `M^000020^06` (o `PONT WORD VALOR`) | a palavra inteira | 3, a partir de 0020 | `FFFFFF` | nada |

Os bytes lidos são `(meios-bytes + 1) / 2`, e a máscara tem `4 x meios-bytes`
bits ligados.

**No montador**, a `Passagem1` ganhou três campos, preenchidos pelas diretivas
novas e lidos pelo `Montador` para gravar os registros D e R:

| Campo | Tipo | Conteúdo |
|---|---|---|
| `definicoesExternas` | `Map<String, Linha>` (`LinkedHashMap`) | cada nome do `EXTDEF` e a linha onde ele apareceu, na ordem do fonte |
| `referenciasExternas` | `List<String>` | os nomes do `EXTREF`, na ordem do fonte |
| `primeiraLinhaExterna` | `Linha` | a primeira linha com `EXTDEF` ou `EXTREF`, onde vai o erro de módulo sem nome |

O `LinkedHashMap` guarda a ordem, que é a ordem dos símbolos no registro D, e a
`Linha` de cada nome serve para o erro aparecer na linha do `EXTDEF`, e não no
fim do programa. A `Diretivas` ganhou a constante `TAMANHO_NOME_EXTERNO = 6`.

### Funções desenvolvidas

| Classe | Método ou construtor | Responsabilidade |
|---|---|---|
| `ErroCarga` | `ErroCarga(String mensagem)` | Cria o erro com a mensagem que o leitor, o carregador ou a janela mostram. |
| `Relocacao` | `bytesDoCampo(int meiosBytes)` | Quantos bytes o campo ocupa: 5 ou 6 meios-bytes dão 3 bytes. |
| `Relocacao` | `lerCampo(Memoria mem, int endereco, int meiosBytes)` | Lê os bytes do campo e devolve só o valor de dentro dele. |
| `Relocacao` | `somarNoCampo(Memoria mem, int endereco, int meiosBytes, int valor)` | Soma `valor` (que pode ser negativo) ao campo, com a conta feita só dentro dele: o vai-um que passa do campo é descartado e o que está fora do campo não muda. |
| `Relocacao` | `mascara(int meiosBytes)` e `validar(int meiosBytes)` (privados) | A máscara do campo, e a conferência de que ele tem de 1 a 6 meios-bytes; senão, `ErroCarga`. |
| `Diretivas` | `listaExterna(String operando)` | Separa a lista do `EXTDEF` ou do `EXTREF` (`LISTA,ENDA` dá `[LISTA, ENDA]`), confere cada nome e recusa nome repetido. |
| `Diretivas` | `validarNomeExterno(String nome)` | Letra no começo, depois só letras e dígitos, e no máximo 6 caracteres. |
| `Passagem1` | `referenciar(Linha linha, String op)` (privado) | `EXTREF LISTB,ENDB` ou `LISTB INTUSE`: cada nome entra na tabela de símbolos como externo, pelo `definirExterno` do Pedro, com valor 0. |
| `Passagem1` | `definirExternos(Linha linha, String op)` (privado) | `EXTDEF LISTA,ENDA` ou `INTDEF LISTA`: guarda cada nome com a linha, para conferir no fim. |
| `Passagem1` | `validarExternos()` (privado) | No fim da passagem: cada nome do `EXTDEF` tem que existir, ser um endereço deste programa e não ser externo; e um módulo com `EXTDEF` ou `EXTREF` precisa de nome com até 6 caracteres. |
| `Passagem1` | `getDefinicoesExternas()` e `getReferenciasExternas()` | As duas listas, para o `Montador` gravar os registros D e R. |
| `Listagem` | `tipo(Simbolo s)` | O tipo que aparece na tabela de símbolos: "externo", "relativo" ou "absoluto". A janela do montador usa o mesmo método. |

### Estratégias adotadas

- **O campo começa no meio do byte.** No formato 4, o registro M aponta o
  segundo byte da instrução e diz 05: os 5 meios-bytes do endereço de 20 bits.
  A metade de cima desse byte são os bits `x b p e`, que não podem mudar. Por
  isso o `somarNoCampo` lê os 3 bytes, separa com a máscara o que é do campo e o
  que não é, e soma só dentro do campo:
  `novo = (atual sem o campo) + ((atual + valor) so no campo)`. O `+JSUB DOBRA`
  do teste do carregador, `4B 10 00 18`, carregado em 4000, vira `4B 10 40 18`:
  o endereço passa de 00018 para 04018, e o `1` dos bits `x b p e` continua lá.
- **O vai-um é descartado.** A soma é feita com a máscara, como uma soma da
  máquina de 20 ou de 24 bits. Isso faz funcionar o valor negativo nos dois
  sentidos: o programa da Etapa 2 montado em 1000 e carregado em 0 tem constante
  −1000, e o ligador subtrai endereços (`-LISTA`). Um campo `FFFFF0` somado de
  20 dá `000010`.
- **Um método para dois usos.** O carregador relocador soma a constante de
  relocação no campo; o ligador soma ou subtrai o endereço de um símbolo
  externo. Os dois chamam o mesmo `somarNoCampo`: o carregador na memória do
  simulador, e o ligador numa `Memoria` de rascunho, a imagem do programa
  ligado.
- **`EXTDEF` e `EXTREF` não ocupam memória nem definem rótulo.** A `Passagem1`
  trata as duas diretivas antes de definir o rótulo da linha e passa para a
  linha seguinte, sem mexer no contador de posição. No `INTUSE` o rótulo é o
  nome do símbolo externo, e não um rótulo do programa.
- **O `EXTDEF` é conferido no fim da passagem.** O símbolo normalmente é
  definido depois do `EXTDEF`, que o Beck põe logo depois do `START`. Então a
  `Passagem1` só guarda os nomes e confere tudo no fim. Os erros vão para a linha
  do `EXTDEF`: `EXTDEF de simbolo que nao foi definido: TOTAL`, `so enderecos vao
  no EXTDEF: X e absoluto` e `X esta no EXTREF: nao da para oferecer um simbolo
  de outro modulo`.
- **Só endereços no `EXTDEF`.** O registro D do Beck não tem coluna de modo, e o
  ligador soma o endereço do módulo a todo símbolo do D. Um símbolo absoluto
  (um `EQU` com número) chegaria errado do outro lado, por isso é recusado.
- **Nomes com até 6 caracteres.** Os registros H, D e R guardam o nome em 6
  colunas. Um nome maior seria cortado e poderia virar o nome de outro símbolo.
  Pelo mesmo motivo, um módulo com `EXTDEF` ou `EXTREF` precisa de um nome curto
  no `START`: o ligador guarda o nome do módulo na tabela de símbolos globais.
- **As duas notações.** O montador aceita o `EXTDEF`/`EXTREF` do Beck e o
  `INTDEF`/`INTUSE` dos slides, como na Etapa 3 aceitou `MACRO` e `MCDEFN`. As
  duas chegam ao mesmo método: `INTDEF` usa o `definirExternos`, e `LISTB
  INTUSE` usa o `referenciar` com o nome do rótulo.
- **Os programas antigos não mudam.** As diretivas novas só entram em ação
  quando aparecem no fonte. Os 5 programas do montador e os 5 das macros
  continuam gerando os mesmos `.obj` e `.lst`.

### Demonstração da parte A

No carregador, montar o `testes/carregador/01-relocacao.asm`, mostrar os dois
registros M na aba Programa objeto (`M^000004^05` e `M^000020^06`) e carregar com
"Carga em" 4000. Na memória, o `+JSUB` em 4003 fica `4B 10 40 18` e o `PONT` em
4020 fica `00401D`; depois de rodar, `DOBRO` = 42 em 4023 e `MAIS5` = 26 em 4026.

No montador, montar o `testes/ligador/01-proga.asm`: a tabela de símbolos mostra
`LISTB`, `ENDB`, `LISTC` e `ENDC` como externos, com valor 000000, e o programa
objeto tem o registro D (`D^LISTA ^000040^ENDA  ^000054`) e o R
(`R^LISTB ^ENDB  ^LISTC ^ENDC`). Para o erro, montar o
`testes/ligador/erros/extdef-indefinido.asm`: a `Passagem1` acusa `linha 3: EXTDEF
de simbolo que nao foi definido: TOTAL`.

## 16. Etapa 4 — O carregador relocador e o ligador (João, parte E)

Na Etapa 4 a minha parte são as duas classes que fazem o trabalho de verdade
com o programa objeto: o `CarregadorRelocador`, do pacote `sicxe.carregador`,
que põe um programa em qualquer endereço da memória e corrige os campos que
dependem disso, e o `Ligador`, do pacote `sicxe.ligador`, que junta vários
módulos montados separadamente num programa só, nas duas passagens. As ideias
vêm dos slides "04 - Projetos de computadores 1 - Ligadores 1" do professor
(carregador relocador e o algoritmo do ligador em duas passagens) e do Beck:
a seção 3.2.1 para o relocador, a seção 3.2.3 e a Fig. 3.11 para as duas
passagens e a seção 3.4.1 para o programa ligado (o "linkage editor"). A
implementação parte de uma versão de referência do grupo, montada a partir
desse material; ela foi conferida e testada, e os cuidados estão descritos nas
estratégias abaixo.

As duas classes são onde as peças dos outros se encontram, pelo contrato da
Seção 3.2 do guia: o `LeitorObjeto` (Victor) lê o arquivo, o `ModuloObjeto`
(Pedro) guarda os registros já validados, a `Relocacao` (Samuel) soma no campo
do registro M, a `TabelaSimbolosGlobais` (Pedro) guarda os endereços dos
símbolos externos e o `EscritorObjeto` (Victor) escreve o programa ligado.

### Estruturas de dados

**CarregadorRelocador.Resultado** (classe interna pública) é o resumo de uma
carga, que o terminal e a janela do simulador mostram:

| Campo | Tipo | Conteúdo |
|---|---|---|
| `nomePrograma` | `String` | o nome do registro H |
| `enderecoMontado` | `int` | o endereço do `START` (registro H) |
| `enderecoCarga` | `int` | onde o programa foi colocado |
| `constante` | `int` | a constante de relocação: `enderecoCarga - enderecoMontado` (pode ser negativa) |
| `tamanho` | `int` | o tamanho do registro H |
| `enderecoExecucao` | `int` | onde a execução começa, já relocado |
| `bytesCarregados` | `int` | quantos bytes vieram dos registros T |
| `modificacoes` | `int` | quantos registros M foram aplicados |

**Ligador.Resultado** (classe interna pública) é tudo o que a ligação produz:

| Campo | Tipo | Conteúdo |
|---|---|---|
| `modulos` | `List<ModuloObjeto>` | os módulos, na ordem em que vão para a memória |
| `enderecos` | `int[]` | o endereço de cada módulo no programa ligado (o CSADDR do Beck) |
| `tsg` | `TabelaSimbolosGlobais` | a tabela de símbolos globais, que é também o mapa de carga |
| `ligado` | `ModuloObjeto` | o programa ligado; `null` se houve erro |
| `programaObjeto` | `String` | o texto do programa ligado, escrito pelo `EscritorObjeto` (o `LIGADO.OBJ`) |
| `erros` | `List<String>` | as mensagens de erro de todas as passagens |

O método `temErros()` diz se a lista de erros não está vazia. O
`LigadorConsole` e a janela do ligador só gravam e carregam o programa ligado
quando ela está vazia.

**As estruturas da Passagem 2**, locais ao método `passagem2`:

| Estrutura | Tipo | Conteúdo |
|---|---|---|
| `imagem` | `Memoria` | uma memória de rascunho onde o programa ligado é montado byte a byte; é a mesma classe da memória do simulador, então o `Relocacao.somarNoCampo` funciona nas duas |
| `carregado` | `boolean[]` | marca quais bytes da imagem vieram de um registro T; o que não foi marcado era `RESB`/`RESW` e continua sem T no programa ligado |
| `campos` | `TreeMap<Integer, int[]>` | para cada campo que recebeu algum M: endereço no programa ligado → `{meios-bytes, saldo}`; o `TreeMap` deixa os M do programa ligado em ordem de endereço |
| `execucao` | `Integer` | o endereço de execução, do último registro E que tem endereço; `null` se nenhum tem |

### Funções desenvolvidas

| Classe | Método | Responsabilidade |
|---|---|---|
| `CarregadorRelocador` | `carregar(File arquivo, Memoria mem, int enderecoCarga)` | Lê o arquivo pelo `LeitorObjeto.lerArquivo` e chama o `carregar` de baixo. É o que o terminal e a janela do simulador usam. |
| `CarregadorRelocador` | `carregar(List<ModuloObjeto> modulos, Memoria mem, int enderecoCarga)` | Confere se há uma seção de controle só, se o programa cabe na memória a partir do endereço de carga e se nenhum M usa símbolo externo; calcula a constante; copia cada T para o endereço do T + constante; aplica cada M com o `somarNoCampo`, somando (ou subtraindo, no M com `-`) a constante; e reloca o endereço de execução. |
| `Ligador` | `ligar(List<ModuloObjeto> modulos)` | Liga a partir do endereço 0: é o ligador que gera o programa ligado relocável. |
| `Ligador` | `ligar(List<ModuloObjeto> modulos, int base)` | Liga a partir de `base`: roda a Passagem 1, confere o limite de 1 MB do SIC/XE e roda a Passagem 2. Com `base` igual ao endereço de carga, é o carregador-ligador. |
| `Ligador` | `passagem1(Resultado r, int base)` (privado) | Lê só os H e os D. Dá a cada módulo o seu CSADDR (o anterior + o tamanho do anterior), põe o nome do módulo e cada símbolo do D na TSG com o endereço somado ao CSADDR, e devolve o tamanho total. Os erros vão para a lista, sem parar. |
| `Ligador` | `passagem2(Resultado r, int base, int tamanho)` (privado) | Lê os T, os M e os E. Copia os bytes para a imagem, aplica cada M (a constante do módulo ou o endereço da TSG), conta o saldo de cada campo, guarda o endereço de execução e, sem erros, monta o `ModuloObjeto` do programa ligado e o texto dele. |
| `Ligador` | `textos(Memoria imagem, boolean[] carregado, int de, int ate)` (privado) | Refaz os registros T do programa ligado a partir da imagem: um T para cada trecho contínuo de bytes carregados, com no máximo 30 bytes, como o montador faz. |

### Estratégias adotadas

**E1 — O relocador em uma passagem, conferindo antes de escrever.** O
carregador relocador do Beck é de uma passagem só, e o nosso também. Mas antes
de escrever qualquer byte, ele confere tudo o que pode dar errado: se o arquivo
tem uma seção de controle só, se o programa cabe na memória a partir do
endereço de carga e se nenhum M tem símbolo de outro módulo. Assim, um programa
com erro não deixa a memória pela metade. Depois vêm as três etapas:

```
constante = endereco de carga - endereco do START       (4000 - 0000 = +4000)
T^000000^...   cada byte vai para (endereco do T + constante)
M^000004^05    soma a constante no campo em (endereco de carga + 000004)
E^000000       a execucao comeca em (000000 + constante) = 4000
```

O endereço do M é relativo ao começo do programa (como no Beck), então o campo
fica em `enderecoCarga + md.endereco`, sem precisar da constante. O do T e o do
E são os que o montador calculou, contando o `START`, então recebem a
constante. A constante pode ser negativa: o `03-enderecamento` da Etapa 2,
montado em 1000 e carregado em 0, tem constante −1000, e a soma com o vai-um
descartado (da `Relocacao`) dá o endereço certo.

**E2 — O relocador recusa o que só o ligador resolve.** Um M com o nome de
outro módulo (`+LISTB`) não tem valor sem a TSG. Em vez de carregar o programa
com o campo errado, o relocador para com `o registro M em 000024 usa o simbolo
externo LISTB, que so o ligador resolve: ligue os modulos antes de carregar`. O
M sem símbolo (o da Etapa 2) e o M com o nome do próprio programa (`+PROGA`, o
do programa ligado) são relocação, e o `ModuloObjeto.ehRelocacao` (Pedro) diz
qual é qual. Pelo mesmo motivo, um arquivo com várias seções de controle tem
que passar pelo ligador antes.

**E3 — As duas passagens do ligador.** É o algoritmo dos slides ("Algoritmo do
Ligador em duas passagens") e da Fig. 3.11 do Beck. Um módulo pode usar um
símbolo de um módulo que vem depois dele (o PROGA usa o `LISTC`, do PROGC, que
é o último), então só depois de ler todos os D dá para saber todos os
endereços. É a mesma razão das duas passagens do montador da Etapa 2.

| Passagem | Lê | Faz |
|---|---|---|
| 1 | H e D | CSADDR de cada módulo; nome do módulo e símbolos do D na TSG, com o endereço + CSADDR |
| 2 | T, M e E | bytes na imagem; cada M aplicado; saldo de cada campo; endereço de execução; programa ligado |

Com os três programas do Beck e base 4000, a Passagem 1 dá exatamente o mapa
de carga da seção 3.2.3 do livro:

```
Modulo  Simbolo  Endereco  Tamanho
PROGA            004000    000063
        LISTA    004040
        ENDA     004054
PROGB            004063    00007F
        LISTB    0040C3
        ENDB     0040D3
PROGC            0040E2    000051
        LISTC    004112
        ENDC     004124
```

**E4 — Os dois tipos de M na Passagem 2.** Cada módulo tem a sua constante,
`CSADDR - START`. Para cada M:

- **relocação** (sem símbolo, ou com o nome do próprio módulo): soma a
  constante do módulo, como o relocador faria;
- **ligação** (símbolo externo): soma ou subtrai o endereço do símbolo, tirado
  da TSG. Se o símbolo não está lá, é `modulo PROGA: simbolo externo
  indefinido: LISTB`.

O `REF4` (`ENDA-LISTA+LISTC`) dos três módulos chega ao mesmo valor por
caminhos diferentes, como na Fig. 3.10(b) do Beck:

| Módulo | No campo depois da montagem | Registros M | Depois da ligação (base 4000) |
|---|---|---|---|
| PROGA | `000014` | `+LISTC` | `000014 + 4112 = 004126` |
| PROGB | `000000` | `+ENDA -LISTA +LISTC` | `0 + 4054 - 4040 + 4112 = 004126` |
| PROGC | `000030` | `+ENDA -LISTA +PROGC` | `30 + 4054 - 4040 + 40E2 = 004126` |

**E5 — O saldo de cada campo: o programa ligado continua relocável.** O
programa ligado também precisa poder ir para qualquer lugar, então o ligador
precisa saber quais campos ainda guardam um endereço depois de ligar. Todo
símbolo da TSG é um endereço (o Samuel só aceita endereços no `EXTDEF`), então
cada M soma +1 ou −1 ao saldo do campo:

| Campo | Registros M | Saldo | No programa ligado |
|---|---|---|---|
| `REF4 = ENDA-LISTA+LISTC` (PROGB) | `+ENDA -LISTA +LISTC` | +1 | ainda é um endereço: ganha `M^...^06^+PROGA` |
| `REF5 = ENDC-LISTC-10` (PROGA) | `+ENDC -LISTC` | 0 | virou número fixo (8): não ganha M |
| `REF8 = LISTB-LISTA` (PROGA) | `+LISTB -PROGA` | 0 | número fixo (`000083`) |

Um campo com saldo +1 ganha um M com o nome do programa ligado (que é o nome
do primeiro módulo), e o relocador soma a constante nele quando o programa
ligado for carregado. Os 40 registros M dos três módulos do Beck (11 + 15 + 14)
viram 10 no programa ligado. O campo é identificado pelo endereço no programa
ligado, e o `TreeMap` deixa os M em ordem de endereço.

**E6 — Os T refeitos a partir da imagem.** Em vez de copiar os T de cada
módulo para o programa ligado (que ficariam com os bytes antigos, antes dos
M), o ligador monta o programa inteiro na imagem e depois refaz os T a partir
dela, com o vetor `carregado`: um T para cada trecho contínuo de bytes que veio
de algum T, com no máximo 30 bytes, como o montador. O que era `RESB` ou
`RESW` nos módulos continua sem T, porque é só espaço reservado. A imagem é uma
`Memoria`, a mesma classe do simulador; por isso o ligador usa o mesmo
`Relocacao.somarNoCampo` que o relocador, sem precisar saber que a CPU existe.

**E7 — O endereço de execução.** Uma sub-rotina termina com `END` sem
operando, e o registro E dela sai sem endereço. A execução começa no **último
E com endereço**, relocado pela constante do módulo dele, como o Beck faz na
seção 3.2.3. No teste 2, o `SOMAV` e o `DADOS` não têm endereço no E, então a
execução começa no `PRINC`. Se nenhum módulo tem, começa no início do
programa ligado. No relocador, um E sem endereço também começa no início do
programa.

**E8 — Ligador ou carregador-ligador: o endereço base.** O `ligar` recebe o
endereço base, e com ele faz os dois caminhos da Fig. 3.13 do Beck:

- **base 0** é o ligador (o "linkage editor" da seção 3.4.1): o programa ligado
  começa em 0, vai para o `LIGADO.OBJ` e o relocador o põe onde quiser. É o que
  o `LigadorConsole` faz por padrão;
- **base igual ao endereço de carga** é o carregador-ligador dos slides: o mapa
  de carga já sai com os endereços de verdade. É o que a janela do ligador faz.

Os dois caminhos dão a mesma memória: ligar em 0 e carregar o `LIGADO.OBJ` em
4000 deixa as mesmas palavras da Fig. 3.10 que ligar direto em 4000.

**E9 — Erros.** Como no montador e no processador de macros, o ligador **não
para no primeiro erro**: cada `ErroLigacao` da TSG é guardado na lista e a
passagem continua, para o usuário ver todos de uma vez. Um símbolo indefinido
usado em vários campos do mesmo módulo aparece uma vez só. Com qualquer erro,
o programa ligado não é gerado (`ligado` fica `null`). Já o relocador lança
`ErroCarga` e para, porque é filho do `ErroExecucao` e a janela do simulador já
sabe mostrar.

| Erro | Quem acusa | Mensagem |
|---|---|---|
| Programa que não cabe | relocador | `o programa PRINC (81 bytes) nao cabe na memoria a partir de 0FFFF0 (a memoria vai ate 007FFF)` |
| M com símbolo externo | relocador | `o registro M em 000024 usa o simbolo externo LISTB, que so o ligador resolve: ligue os modulos antes de carregar` |
| Várias seções num arquivo | relocador | `o arquivo tem 2 secoes de controle: ligue com o ligador antes de carregar` |
| Nenhum módulo | ligador | `nenhum modulo para ligar` |
| Módulo sem nome | ligador, Passagem 1 | `o modulo 2 nao tem nome (o rotulo do START)` |
| Nome ou símbolo repetido | TSG (Pedro), na Passagem 1 | `dois modulos com o mesmo nome: PROGA` e `simbolo externo duplicado: VALOR (definido em DUP1 e em DUP2)` |
| Símbolo que ninguém define | ligador, Passagem 2 | `modulo PROGA: simbolo externo indefinido: LISTB` |
| Programa grande demais | ligador | `o programa ligado passa do limite de 1 MB do SIC/XE` |

**Reaproveitamento.** O carregador absoluto da Etapa 1 (`sicxe.io.Carregador`)
não mudou: ele continua carregando os `.hex`. O relocador lê os mesmos `.obj`
que o montador gera desde a Etapa 2, sem nenhuma mudança neles: com o campo
"Carga em" vazio, a constante é 0 e a carga é a absoluta. O ligador não lê nem
escreve texto: recebe `ModuloObjeto` e devolve `ModuloObjeto`, e o formato do
arquivo fica no `LeitorObjeto` e no `EscritorObjeto`.

### Demonstração da parte E

No relocador, carregar o `testes/carregador/01-relocacao.obj` em 0000 e em
4000 e mostrar que o `LDA VALOR` continua `03201A` nos dois lugares (relativo
ao PC), enquanto o `+JSUB DOBRA` e o `PONT` mudam: o campo em 4004 vira 04018 e
o `PONT` em 4020 vira `00401D`. Depois de rodar, `DOBRO` = 42 em 4023 e
`MAIS5` = 26 em 4026. Carregar o `03-enderecamento.obj` em 0 para mostrar a
constante negativa (−1000).

No ligador, ligar os três programas do Beck com base 4000 e mostrar o mapa de
carga (igual ao da seção 3.2.3); depois, com base 0, mostrar o programa ligado
com 10 registros M `+PROGA` e explicar o saldo com o `REF4` e o `REF5`.
Carregar o `LIGADO.OBJ` em 4000 e mostrar que o `REF4` dos três módulos (4054,
40D3 e 4124) vale `004126`. Para o programa que roda, ligar o teste 2 e
carregar em 4000 e em 7000: `TOTAL` = 50, `ULTIMO` = 20 e `TAMVET` = 12. No
código, mostrar o `passagem1` e o laço dos M do `passagem2`.

### Validação da parte E (30/11/2026)

Os testes foram executados em um diretório temporário fora do repositório,
compilados com OpenJDK 25.0.1 e `javac -encoding UTF-8`, com o código do
GitHub (commit `6ff2f46`) mais as duas classes desta parte. O `LeitorModulos`,
o `CarregadorConsole` e as mudanças do montador para gerar os registros D, R e
M com símbolo (partes C e F) ainda não estavam no GitHub. Por isso os testes
chamaram o `CarregadorRelocador` e o `Ligador` direto, por um programa de teste
que também roda a CPU. Os módulos do Beck foram escritos à mão a partir da Fig.
3.9 (o do PROGA é o da Seção 7.2 do guia), e o programa ligado do teste 2 é o
da Seção 7.3. Foram aprovadas 21 verificações:

- **Relocador, `01-relocacao` (2):** em 0000 e em 4000, "Execucao encerrada
  por RSUB apos 10 instrucoes", com `PONT` = `00001D`/`00401D`, `DOBRO` = 42 e
  `MAIS5` = 26, e 2 registros M aplicados.
- **Relocador, `03-enderecamento` (3):** em 1000, 4000 e 0000 (constantes 0,
  +3000 e −1000), `RESULT` = 14, `FINAL` = 99 e `PONTEIRO` = `001030`,
  `004030` e `000030`.
- **Testes de erro do carregador (5):** cada arquivo de
  `testes/carregador/erros/` deu exatamente a mensagem da sua primeira linha.
- **Erros do relocador (3):** o PROGA carregado sozinho (M com `LISTB`), um
  arquivo com duas seções e o programa ligado do teste 2 em 0FFFF0 deram as
  mensagens da tabela da estratégia E9.
- **Ligador, três programas do Beck (3):** com base 4000, o mapa de carga é
  igual ao da seção 3.2.3; com base 0, o programa ligado é igual, registro por
  registro, ao da Seção 7.2 do guia (6 T e 10 M `+PROGA`, `E^000020`); e esse
  programa ligado carregado em 4000 deixa a memória da Fig. 3.10: `004126`,
  `000008`, `004051`, `000004` e `000083` nos `REF4` a `REF8` dos três módulos
  (15 palavras), e as instruções `03104040` em 4099 e em 40FA.
- **Teste 2 ligado (3):** carregado em 0000, 4000 e 7000, "Execucao encerrada
  por RSUB apos 30 instrucoes", com `TOTAL` = 50, `ULTIMO` = 20 e `TAMVET` = 12.
- **Erros do ligador (2):** o PROGA sozinho deu os 4 `simbolo externo
  indefinido` (`LISTB`, `LISTC`, `ENDC` e `ENDB`, cada um uma vez) e nenhum
  programa ligado; o PROGA duas vezes deu `dois modulos com o mesmo nome:
  PROGA` e os dois `simbolo externo duplicado`.

## 17. Etapa 4 — O símbolo externo no formato 4 e no WORD, e os programas de teste (Eduardo, parte C)

No montador, o `Codificador` e a `Passagem2` passam a aceitar símbolo externo: o campo guarda só a parte da expressão que o montador conhece, e a linha ganha os registros M que dizem ao ligador o que somar ou subtrair ali. A outra metade da parte C são os programas de teste do carregador e do ligador, com os valores esperados. O código é o da versão de referência do grupo (o guia da Etapa 4), sem mudanças.

### Estruturas de dados

Não há estrutura nova; a parte C usa as que o Pedro e o Arthur Trettin acrescentaram:

- o **`Expressao.Valor`** (Pedro): o valor conhecido da expressão, a lista `externos` com o sinal de cada símbolo externo, e o `registrosM()`, que devolve um item por termo que ainda depende de endereço (`+LISTB`, `-LISTA`, ou `+`/`-` para o endereço do próprio programa);
- a lista **`Linha.registrosM`** (Arthur Trettin): os itens do M de cada linha, na ordem, que o `ProgramaObjeto` transforma nos registros `M^endereco^meios-bytes^+NOME`;
- os campos que já existiam na `Linha` desde a Etapa 2: `enderecoModificacao` (onde começa o campo a corrigir) e `meiosBytesModificacao` (5 no formato 4, 6 no `WORD`).

### Funções desenvolvidas

| Classe | Método | O que muda na Etapa 4 |
|---|---|---|
| `Codificador` | `formato34(...)` | No formato 4, o campo guarda só a parte conhecida (`LISTB+4` → 4), que pode ser negativa com externo (`LISTB-4`); se o valor tem `registrosM()`, a linha ganha o campo de 5 meios-bytes e a lista. No formato 3, símbolo externo é erro: `simbolo externo so no formato 4: use +LDA LISTA`. |
| `Passagem2` | `processar(...)` | `EXTDEF`, `EXTREF`, `INTDEF` e `INTUSE` não geram código. O `WORD` aceita externo e ganha o campo de 6 meios-bytes. As instruções de formato 3 e 4 avaliam o operando com `avaliarComExternos`. O `END` com operando marca o `endTemOperando`. |
| `Passagem2` | `valorComExternos(linha)` (privado, novo) | Avalia a expressão aceitando símbolo externo. Só as instruções e o `WORD` usam; `BASE`, `EQU`, `RESB` e as outras diretivas continuam com o `avaliar` antigo, que recusa externo. |
| `Passagem2` | `endTemOperando()` (novo) | Diz se o `END` tinha operando. Sem operando (uma sub-rotina ou um módulo de dados), o registro E sai sem endereço de execução. |

### Estratégias adotadas

- **Externo só no formato 4.** O endereço de um símbolo de outro módulo não tem relação com o PC nem com a base do módulo que o usa (Beck, seção 2.3.5). O deslocamento de 12 bits do formato 3 não alcança, e o montador não tem como calculá-lo. O endereço de 20 bits do formato 4 sim. Por isso o montador recusa `LDA LISTA` com `LISTA` externo e já diz o que fazer.
- **O campo guarda a parte conhecida.** Em `+LDT LISTB+4` fica 4 no campo (`77100004`), e o M `+LISTB` diz ao ligador para somar o endereço do LISTB. Em `WORD ENDA-LISTA+LISTC` fica 14 (`ENDA-LISTA`, que o montador sabe) e um M `+LISTC`.
- **Um item de M para cada termo que depende de endereço.** O que decide se a linha ganha M é o `registrosM()` da expressão, não mais o "relativo" da Etapa 2. Assim `ENDC-LISTC` (dois externos que se cancelam) ganha dois M e vira número fixo depois de ligado, e `LISTB-LISTA` ganha `+LISTB` e `-PROGA`.
- **Os programas antigos não mudam.** Num programa sem `EXTDEF` e `EXTREF`, o `registrosM()` de um endereço do programa é `[+]`, que é o mesmo M da Etapa 2. Os 10 `.obj` e as 10 `.lst` de `testes/montador/` e `testes/macros/` saem idênticos.
- **Testes conferidos contra o livro.** Os três programas do Beck foram escritos para cada linha cair no mesmo endereço da Fig. 3.8: o que o livro omite virou `RESB`. Assim o resultado pode ser comparado registro por registro com a Fig. 3.9 e palavra por palavra com a Fig. 3.10.

### Programas de teste e resultados esperados

Os fontes ficam em `testes/carregador/` e `testes/ligador/`. Os `.lst` e `.obj` ao lado de cada um foram gerados pelo `MacroConsole`. O `MASMAPRG.ASM` e o `LIGADO.OBJ` que os terminais gravam ali não vão para o repositório.

| Teste | O que testa | Comando | Resultado |
|---|---|---|---|
| `carregador/01-relocacao` | relocação: formato 4 e `WORD` com rótulo | `CarregadorConsole ... 4000 4020 4023 4026` | `00401D`, 42, 26 |
| `montador/03-enderecamento` | relocação com `START 1000` e base | `CarregadorConsole ... 4000 4027 402A 402D` | 14, 99, `004030` |
| `ligador/01-prog{a,b,c}` | o exemplo do Beck | `LigadorConsole -b 4000 ...` e `CarregadorConsole -n LIGADO.OBJ 4000 4054 ...` | mapa da seção 3.2.3; memória da Fig. 3.10 |
| `ligador/02-*` | programa ligado que roda | `LigadorConsole ...` e `CarregadorConsole LIGADO.OBJ 4000 401E 4021 4024` | 50, 20, 12 |
| `ligador/03-*` | `INTDEF` e `INTUSE` | `LigadorConsole ...` e `CarregadorConsole LIGADO.OBJ 5000 5010` | 14 |

O teste 1 do carregador dá o mesmo resultado em qualquer endereço; só o `PONT`, que guarda um endereço, muda:

| Carga em | Constante | PONT | DOBRO | MAIS5 |
|---|---|---|---|---|
| 0000 | +000000 | `00001D` em 0020 | 42 (`00002A`) em 0023 | 26 (`00001A`) em 0026 |
| 4000 | +004000 | `00401D` em 4020 | 42 em 4023 | 26 em 4026 |

Os três programas do Beck ligados a partir de 4000 deixam as mesmas cinco expressões com o mesmo valor nos três módulos (Fig. 3.10):

| Referência | Expressão | PROGA | PROGB | PROGC | Valor |
|---|---|---|---|---|---|
| REF4 | `ENDA-LISTA+LISTC` | 4054 | 40D3 | 4124 | `004126` |
| REF5 | `ENDC-LISTC-10` | 4057 | 40D6 | 4127 | `000008` |
| REF6 | `ENDC-LISTC+LISTA-1` | 405A | 40D9 | 412A | `004051` |
| REF7 | `ENDA-LISTA-(ENDB-LISTB)` | 405D | 40DC | 412D | `000004` |
| REF8 | `LISTB-LISTA` | 4060 | 40DF | 4130 | `000083` |

Os 40 registros M dos três módulos viram 10 no programa ligado: só os campos que ainda guardam um endereço.

O teste 2 dá TOTAL = 50, ULTIMO = 20 e TAMVET = 12 em qualquer endereço de carga (0000, 4000, 7000), sempre em `+01E`, `+021` e `+024`, depois de 30 instruções.

### Testes de erro

A primeira linha de cada arquivo traz a mensagem esperada.

**`testes/carregador/erros/`** (rodar com `CarregadorConsole arquivo 0`). São `.obj` escritos à mão: é o único jeito de ter um programa objeto errado, porque o montador nunca gera um.

| Arquivo | Mensagem |
|---|---|
| `t-antes-do-h.obj` | `linha 2: registro T antes do registro H` |
| `t-fora-do-programa.obj` | `linha 4: registro T de 000003 a 000005 fora do programa ERRO2 (que vai de 000000 a 000002)` |
| `hexadecimal-invalido.obj` | `linha 3: valor hexadecimal invalido: G0` |
| `tamanho-do-t.obj` | `linha 3: o registro T diz 4 bytes, mas traz 6 digitos (seriam 8)` |
| `falta-e.obj` | `falta o registro E no fim do modulo ERRO5` |

Dois erros do carregador saem de arquivos que já existem:

| Comando | Mensagem |
|---|---|
| `CarregadorConsole testes/carregador/01-relocacao.obj 7FF0` | `o programa RELOC (41 bytes) nao cabe na memoria a partir de 007FF0 (a memoria vai ate 007FFF)` |
| `CarregadorConsole testes/ligador/01-proga.obj 4000` | `o registro M em 000024 usa o simbolo externo LISTB, que so o ligador resolve: ligue os modulos antes de carregar` |

**`testes/ligador/erros/`** (rodar com `LigadorConsole`):

| Arquivo(s) | Mensagem |
|---|---|
| `indefinido.asm` | `modulo INDEF: simbolo externo indefinido: NADA` |
| `duplicado-1.asm duplicado-2.asm` | `simbolo externo duplicado: VALOR (definido em DUP1 e em DUP2)` |
| `formato3-externo.asm` | `montador (MASMAPRG.ASM), linha 6: simbolo externo so no formato 4: use +LDA LISTA` |
| `extdef-indefinido.asm` | `montador (MASMAPRG.ASM), linha 3: EXTDEF de simbolo que nao foi definido: TOTAL` |

Os dois primeiros são do ligador: os módulos montam sem erro, porque o montador não tem como saber o que os outros módulos definem. Os dois últimos são do montador; o ligador só repassa.

### Demonstração da parte C

No montador, montar o `testes/ligador/01-proga.asm` e mostrar na listagem o `REF2 +LDT LISTB+4` com `77100004` (só o 4 no campo) e o `REF4` com `000014`. Depois, montar o `testes/ligador/erros/formato3-externo.asm`: o montador recusa o `LDA LISTA` e pede o `+`; trocando para `+LDA`, monta sem erro. No ligador, ligar os três módulos do teste 2 e carregar: TOTAL = 50.

### Validação da parte C (30/11/2026)

Com o `Codificador` e a `Passagem2` no lugar, o repositório compila por inteiro (o `Montador` usa o `endTemOperando` da `Passagem2`). Os `.lst` e `.obj` de `testes/ligador/` foram gerados pelo `MacroConsole` com o montador completo do GitHub. Os 10 `.obj` e as 10 `.lst` das Etapas 2 e 3 saíram idênticos aos do GitHub. Os três `.obj` do Beck saíram iguais aos da Fig. 3.9, o mapa de carga igual ao da seção 3.2.3, e a memória igual à Fig. 3.10. Os testes 2 e 3 deram os valores da tabela, e cada teste de erro deu a mensagem da primeira linha do seu arquivo.
