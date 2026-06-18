# Compilador — linguagem `PROGRAMA...FIM` → JavaScript

Trabalho de Compiladores. Implementa um compilador completo, com as três fases
clássicas, que recebe um programa escrito em uma linguagem estruturada em
português e **gera código JavaScript equivalente**.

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

## As três fases (requisito do trabalho)

| Fase | Onde está | O que faz |
|------|-----------|-----------|
| **Léxico**    | `buscaProximoToken()` | Lê o texto caractere a caractere e o agrupa em *tokens* (palavras reservadas, identificadores, números, operadores). |
| **Sintático** | `g()`, `cmds()`, `cmd()`, … | Analisador por **descida recursiva**: cada não-terminal da gramática vira um método e verifica se a sequência de tokens obedece à gramática. |
| **Semântico** | `regraSemantica()` | Usa uma **tabela de símbolos** (variáveis declaradas) e uma **pilha semântica** para validar o significado e ir montando o código JavaScript de saída. |

## Comandos suportados (requisito: atribuição, seleção e repetição)

- **Atribuição:** `X <- E`
- **Seleção:** `SE ... SENAO ... FIM_SE` e `CASO ... QUANDO ... FIM_CASO`
- **Repetição:** `ENQUANTO` (while), `PARA` (for), `FACA ... VEZES` (repete N vezes) e `REPITA ... ATE` (do-while)
- **Entrada/Saída:** `LER(X)` e `ESCREVER(E)`

## Estrutura do projeto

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
│   ├── saida.js                   # resultado da compilação de entrada.txt
│   ├── erro_lexico.txt            # exemplos que disparam cada tipo de erro
│   ├── erro_sintatico.txt
│   └── erro_semantico.txt
├── compilador.ps1                 # script: compila e executa (acha o JDK sozinho)
└── README.md
```

## Como compilar e executar

> **Atenção:** nesta máquina o `java`/`javac` **não está no PATH**. O JDK 21 vem
> embutido no Android Studio / IntelliJ. O script `compilador.ps1` localiza esse
> JDK automaticamente — é o jeito mais fácil de rodar aqui.

### Opção 1 — script pronto (recomendado)

```powershell
# compila tudo e roda em cima do exemplo
# (sem argumentos ja usa exemplos\entrada.txt -> exemplos\saida.js)
.\compilador.ps1
# ou informando os arquivos:
.\compilador.ps1 exemplos\entrada.txt exemplos\saida.js

# depois, executa o JavaScript gerado passando a entrada do programa
echo 4 | node exemplos\saida.js
```

### Opção 2 — comandos manuais (com o JDK no PATH)

```powershell
# 1. compilar o compilador
javac -encoding UTF-8 -d out src\*.java

# 2. compilar um programa da linguagem (gera o .js)
java -cp out Compilador exemplos\entrada.txt exemplos\saida.js

# 3. executar o JavaScript gerado (Node.js)
echo 4 | node exemplos\saida.js
```

Saída esperada para a entrada `4` (`exemplos/entrada.txt`):

```
24      <- 4! calculado com PARA
10      <- 1+2+3+4 somado com ENQUANTO
0       <- SE (10 > 10) é falso, cai no SENAO
2       <- CASO: 4 % 2 == 0 (par)
4
4       <- FACA 3 VEZES
4
1
2       <- REPITA ... ATE
3
```

## A linguagem de entrada

### Regras gerais
- **Não diferencia maiúsculas de minúsculas** (`Soma`, `SOMA` e `soma` são a mesma coisa).
- Todo programa começa com `PROGRAMA`, declara variáveis em `VARIAVEIS ...;` e termina com `FIM`.
- O `;` **separa** comandos: o **último** comando de um bloco **não** leva `;`.
- Identificadores: começam com letra e podem conter letras, dígitos e `_`.

### Operadores

| Tipo | Operadores |
|------|------------|
| Aritméticos | `+`  `-`  `*`  `/`  `%` (resto)  `**` (potência)  `-` (negativo) |
| Relacionais | `>`  `<`  `>=`  `<=`  `==` (igual)  `<>` (diferente) |
| Atribuição  | `<-` |

### Exemplos de cada comando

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

## Gramática (EBNF)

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

## Tratamento de erros

O compilador para na primeira ocorrência de erro e informa a linha:

| Arquivo de teste | Erro detectado |
|------------------|----------------|
| `erro_lexico.txt`    | `[ERRO LEXICO] linha 4: caractere desconhecido: '&'` |
| `erro_sintatico.txt` | `[ERRO SINTATICO] linha 7: 'FIM_SE' esperado, mas encontrei: FIM` |
| `erro_semantico.txt` | `[ERRO SEMANTICO] variavel 'B' nao foi declarada (linha 5)` |
