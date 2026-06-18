# Compilador — linguagem `PROGRAMA...FIM` → JavaScript

Trabalho de Compiladores. Implementa um compilador completo, com as três fases
clássicas (léxico, sintático e semântico), que recebe um programa escrito em uma
linguagem estruturada em português e **gera um código JavaScript equivalente**.

```
        ENTRADA (.txt)                          SAÍDA (.js)
  ┌───────────────────────┐              ┌────────────────────────┐
  │ PROGRAMA              │   compila    │ "use strict";          │
  │ VARIAVEIS X;          │  ─────────▶  │ let x = 0;             │
  │ X <- 2 + 3;           │              │ x = 2+3;               │
  │ ESCREVER(X)           │              │ console.log(x);        │
  │ FIM                   │              │ ...                    │
  └───────────────────────┘              └────────────────────────┘
```

---

## 1. Pré-requisitos

| Ferramenta | Para quê | Verificar |
|------------|----------|-----------|
| **JDK 8+** (testado no 21) | compilar e executar o compilador (Java) | `javac -version` |
| **Node.js** | executar o JavaScript gerado pelo compilador | `node -v` |

> Se `javac`/`java` não estiverem no PATH (caso de máquinas que só têm o JDK
> embutido no Android Studio/IntelliJ), use o script `compilador.ps1` descrito
> no passo 2.1 — ele localiza o JDK automaticamente.

---

## 2. Passo a passo para executar

O fluxo tem **duas etapas**: (A) o **compilador** traduz o `.txt` para um `.js`;
(B) o **Node.js** executa esse `.js`.

### 2.1. Compilar o compilador (uma única vez)

Abra um terminal **na pasta do projeto** e rode:

```powershell
javac -encoding UTF-8 -d out src/*.java
```

Isso gera os `.class` na pasta `out/`.

> Atalho (Windows, sem precisar do Java no PATH): `.\compilador.ps1` já compila e
> roda o exemplo de uma vez.

### 2.2. Compilar um programa da linguagem (gera o `.js`)

```powershell
java -cp out Compilador exemplos/entrada.txt exemplos/saida.js
```

- 1º argumento = arquivo de **entrada** (programa na linguagem `PROGRAMA...FIM`)
- 2º argumento = arquivo de **saída** (JavaScript gerado)
- Sem argumentos, ele usa `exemplos/entrada.txt` → `exemplos/saida.js`.

No terminal aparecem os **tokens reconhecidos**, as **regras sintáticas** aplicadas
e o **código JavaScript gerado**. Ao final: `Compilacao concluida com sucesso!`.

### 2.3. Executar o JavaScript gerado

```powershell
node exemplos/saida.js
```

Se o programa tiver `LER(...)`, ele espera valores pela **entrada padrão (teclado)**.
Você pode digitar e teclar Enter, ou já mandar o valor pronto:

```powershell
echo 4 | node exemplos/saida.js
```

---

## 3. O que inserir (entrada do programa)

Cada `LER(X)` lê **um número** da entrada padrão (inteiro ou decimal). Se houver
vários `LER`, informe os números separados por espaço ou por linha, na ordem em
que são lidos. Exemplos:

```powershell
echo 4 | node exemplos/saida.js          # um valor
echo 10 20 | node exemplos/saida.js      # dois valores (para dois LER)
```

Se o programa **não** tiver `LER`, é só rodar `node exemplos/saida.js` sem informar nada.

---

## 4. Exemplos que DÃO CERTO ✅

### 4.1. Exemplo simples — `exemplos/exemplo_simples.txt`

```
PROGRAMA
VARIAVEIS X, Y;

LER(X);
Y <- X * 2;

SE (Y > 10)
    ESCREVER(Y)
SENAO
    ESCREVER(0)
FIM_SE

FIM
```

```powershell
java -cp out Compilador exemplos/exemplo_simples.txt exemplos/simples.js
echo 6 | node exemplos/simples.js     # -> 12   (6*2 = 12, e 12 > 10)
echo 3 | node exemplos/simples.js     # -> 0    (3*2 = 6, e 6 nao e > 10, cai no SENAO)
```

### 4.2. Exemplo completo — `exemplos/entrada.txt`

Usa **todos** os comandos (atribuição, `PARA`, `ENQUANTO`, `SE/SENAO`, `CASO`,
`FACA`, `REPITA`, `LER`, `ESCREVER`). Para a entrada `4`:

```powershell
java -cp out Compilador exemplos/entrada.txt exemplos/saida.js
echo 4 | node exemplos/saida.js
```

Saída esperada:

```
24      <- 4! (fatorial) calculado com PARA
10      <- 1+2+3+4 somado com ENQUANTO
0       <- SE (10 > 10) e falso, cai no SENAO
2       <- CASO: 4 % 2 == 0 (par)
4
4       <- FACA 3 VEZES escreve N
4
1
2       <- REPITA ... ATE conta de 1 a 3
3
```

---

## 5. Como testar SEUS PRÓPRIOS arquivos

1. Crie um arquivo de texto, por exemplo `meu_teste.txt`, seguindo as regras da
   linguagem (seção 7). Um esqueleto mínimo:

   ```
   PROGRAMA
   VARIAVEIS A, B;

   A <- 5;
   B <- A + 1;
   ESCREVER(B)

   FIM
   ```

2. Compile-o e execute:

   ```powershell
   java -cp out Compilador meu_teste.txt meu_teste.js
   node meu_teste.js        # -> 6
   ```

Dica: comece simples (uma atribuição e um `ESCREVER`) e vá adicionando comandos.

---

## 6. Exemplos que DÃO ERRO ❌

O compilador **para no primeiro erro** e informa o tipo e a linha. Existem três
arquivos prontos em `exemplos/` para demonstrar cada fase:

```powershell
java -cp out Compilador exemplos/erro_lexico.txt    saida.js
java -cp out Compilador exemplos/erro_sintatico.txt saida.js
java -cp out Compilador exemplos/erro_semantico.txt saida.js
```

| Arquivo | Por que está errado | Mensagem do compilador |
|---------|---------------------|------------------------|
| `erro_lexico.txt`    | usa o caractere `&`, que não existe na linguagem | `[ERRO LEXICO] linha 4: caractere desconhecido: '&'` |
| `erro_sintatico.txt` | o `SE` termina com `FIM` em vez de `FIM_SE` | `[ERRO SINTATICO] linha 7: 'FIM_SE' esperado, mas encontrei: FIM` |
| `erro_semantico.txt` | usa a variável `B` sem declará-la em `VARIAVEIS` | `[ERRO SEMANTICO] variavel 'B' nao foi declarada (linha 5)` |

Em todos os casos **nenhum arquivo `.js` é gerado** e o programa termina com
código de saída `1`. Outros erros comuns que serão detectados:

- esquecer o `;` entre dois comandos;
- esquecer um `FIM_ENQUANTO`, `FIM_PARA`, `FIM_CASO`, etc.;
- declarar a mesma variável duas vezes (`variavel 'X' ja foi declarada`);
- escrever a condição de um `SE`/`ENQUANTO` sem os parênteses.

---

## 7. A linguagem de entrada

### Regras gerais
- **Não diferencia maiúsculas de minúsculas** (`Soma`, `SOMA` e `soma` são a mesma coisa).
- Todo programa começa com `PROGRAMA`, declara variáveis em `VARIAVEIS ...;` e termina com `FIM`.
- O `;` **separa** comandos: o **último** comando de um bloco **não** leva `;`.
- As condições vão **sempre entre parênteses**: `SE (X > 0)`, `ENQUANTO (I <= 10)`, etc.
- Identificadores começam com letra e podem conter letras, dígitos e `_`.

### Operadores

| Tipo | Operadores |
|------|------------|
| Aritméticos | `+`  `-`  `*`  `/`  `%` (resto)  `**` (potência)  `-` (negativo) |
| Relacionais | `>`  `<`  `>=`  `<=`  `==` (igual)  `<>` (diferente) |
| Atribuição  | `<-` |

### Comandos suportados (requisito: atribuição, seleção e repetição)

- **Atribuição:** `X <- E`
- **Seleção:** `SE ... SENAO ... FIM_SE` e `CASO ... QUANDO ... FIM_CASO`
- **Repetição:** `ENQUANTO` (while), `PARA` (for), `FACA ... VEZES` (repete N vezes) e `REPITA ... ATE` (do-while)
- **Entrada/Saída:** `LER(X)` e `ESCREVER(E)`

### Exemplo de cada comando

```
SE (X > 0)
    ESCREVER(X)
SENAO
    ESCREVER(0)
FIM_SE
```
```
ENQUANTO (I <= 10)
    SOMA <- SOMA + I;
    I <- I + 1
FIM_ENQUANTO
```
```
PARA I <- 1 ATE 5
    ESCREVER(I)
FIM_PARA
```
```
FACA 3 VEZES
    ESCREVER(0)
FIM_FACA
```
```
REPITA
    I <- I + 1
ATE (I >= 10)
```
```
CASO
    QUANDO (X == 1) FACA
        ESCREVER(10)
    QUANDO (X == 2) FACA
        ESCREVER(20)
FIM_CASO
```

---

## 8. Gramática (EBNF)

```
<PROGRAMA>    ::= 'PROGRAMA' <DECLARACOES> <CMDS> 'FIM'
<DECLARACOES> ::= 'VARIAVEIS' <ID> { ',' <ID> } ';'
<CMDS>        ::= <CMD> { ';' <CMD> }
<CMD>         ::= <ATRIBUICAO> | <SE> | <ENQUANTO> | <PARA>
                | <FACA> | <REPITA> | <CASO> | <LER> | <ESCREVER>
<ATRIBUICAO>  ::= <ID> '<-' <E>
<SE>          ::= 'SE' '(' <CONDICAO> ')' <CMDS> [ 'SENAO' <CMDS> ] 'FIM_SE'
<ENQUANTO>    ::= 'ENQUANTO' '(' <CONDICAO> ')' <CMDS> 'FIM_ENQUANTO'
<PARA>        ::= 'PARA' <ID> '<-' <E> 'ATE' <E> <CMDS> 'FIM_PARA'
<FACA>        ::= 'FACA' <E> 'VEZES' <CMDS> 'FIM_FACA'
<REPITA>      ::= 'REPITA' <CMDS> 'ATE' '(' <CONDICAO> ')'
<CASO>        ::= 'CASO' { <QUANDO> } 'FIM_CASO'
<QUANDO>      ::= 'QUANDO' '(' <CONDICAO> ')' 'FACA' <CMDS>
<LER>         ::= 'LER' '(' <ID> ')'
<ESCREVER>    ::= 'ESCREVER' '(' <E> ')'
<CONDICAO>    ::= <E> ( '>' | '<' | '>=' | '<=' | '==' | '<>' ) <E>
<E>           ::= <T> { ( '+' | '-' ) <T> }
<T>           ::= <F> { ( '*' | '/' | '%' ) <F> }
<F>           ::= '-' <F> | <X> { '**' <X> }
<X>           ::= '(' <E> ')' | numero | <ID>
<ID>          ::= letra { letra | digito | '_' }
```

---

## 9. As três fases do compilador

| Fase | Onde está (em `src/Compilador.java`) | O que faz |
|------|--------------------------------------|-----------|
| **Léxico**    | `buscaProximoToken()` | Lê o texto caractere a caractere e o agrupa em *tokens* (palavras reservadas, identificadores, números, operadores). |
| **Sintático** | `g()`, `cmds()`, `cmd()`, … | Analisador por **descida recursiva**: cada não-terminal da gramática vira um método e verifica se a sequência de tokens obedece à gramática. |
| **Semântico** | `regraSemantica()` | Usa uma **tabela de símbolos** (variáveis declaradas) e uma **pilha semântica** para validar o significado e ir montando o código JavaScript de saída. |

## 10. Estrutura do projeto

```
compilador/
├── src/
│   ├── Compilador.java            # léxico + sintático + semântico (classe principal)
│   ├── PilhaSemantica.java        # pilha usada na tradução de expressões
│   ├── NodoPilhaSemantica.java    # nó da pilha (um trecho de código já traduzido)
│   ├── ErroLexicoException.java
│   ├── ErroSintaticoException.java
│   └── ErroSemanticoException.java
├── exemplos/
│   ├── entrada.txt                # programa de exemplo (usa todos os comandos)
│   ├── exemplo_simples.txt        # exemplo curto (atribuição + SE/SENAO)
│   ├── erro_lexico.txt            # programas que disparam cada tipo de erro
│   ├── erro_sintatico.txt
│   └── erro_semantico.txt
├── compilador.ps1                 # script Windows: compila e executa (acha o JDK sozinho)
└── README.md
```
