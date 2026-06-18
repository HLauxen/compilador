import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Compilador didatico.
 *
 * ENTRADA  : uma linguagem estruturada em portugues (PROGRAMA ... FIM).
 * SAIDA    : codigo JavaScript equivalente.
 *
 * O compilador e dividido em tres fases, todas reunidas nesta classe:
 *
 *   1. Analise Lexica    -> transforma o texto em tokens          (buscaProximoToken)
 *   2. Analise Sintatica -> verifica a gramatica por descida      (g, cmds, cmd, ...)
 *                           recursiva e dispara as acoes semanticas
 *   3. Analise Semantica -> tabela de simbolos + pilha semantica  (regraSemantica)
 *                           que vai montando o codigo JavaScript
 *
 * Uso:
 *   java Compilador [arquivoEntrada] [arquivoSaida]
 *   (padrao: entrada.txt -> saida.js)
 *
 * --------------------------------------------------------------------------
 * GRAMATICA (EBNF):
 *
 *   <PROGRAMA>    ::= 'PROGRAMA' <DECLARACOES> <CMDS> 'FIM'
 *   <DECLARACOES> ::= 'VARIAVEIS' <ID> { ',' <ID> } ';'
 *   <CMDS>        ::= <CMD> { ';' <CMD> }
 *   <CMD>         ::= <ATRIBUICAO> | <SE> | <ENQUANTO> | <PARA>
 *                   | <FACA> | <REPITA> | <CASO> | <LER> | <ESCREVER>
 *   <ATRIBUICAO>  ::= <ID> '<-' <E>
 *   <SE>          ::= 'SE' '(' <CONDICAO> ')' <CMDS> [ 'SENAO' <CMDS> ] 'FIM_SE'
 *   <ENQUANTO>    ::= 'ENQUANTO' '(' <CONDICAO> ')' <CMDS> 'FIM_ENQUANTO'
 *   <PARA>        ::= 'PARA' <ID> '<-' <E> 'ATE' <E> <CMDS> 'FIM_PARA'
 *   <FACA>        ::= 'FACA' <E> 'VEZES' <CMDS> 'FIM_FACA'
 *   <REPITA>      ::= 'REPITA' <CMDS> 'ATE' '(' <CONDICAO> ')'
 *   <CASO>        ::= 'CASO' { <QUANDO> } 'FIM_CASO'
 *   <QUANDO>      ::= 'QUANDO' '(' <CONDICAO> ')' 'FACA' <CMDS>
 *   <LER>         ::= 'LER' '(' <ID> ')'
 *   <ESCREVER>    ::= 'ESCREVER' '(' <E> ')'
 *   <CONDICAO>    ::= <E> ( '>' | '<' | '>=' | '<=' | '==' | '<>' ) <E>
 *   <E>           ::= <T> { ( '+' | '-' ) <T> }
 *   <T>           ::= <F> { ( '*' | '/' | '%' ) <F> }
 *   <F>           ::= '-' <F> | <X> { '**' <X> }
 *   <X>           ::= '(' <E> ')' | numero | <ID>
 *   <ID>          ::= letra { letra | digito | '_' }
 *
 * Observacoes:
 *   - A linguagem nao diferencia maiusculas de minusculas (tudo vira maiuscula).
 *   - ';' SEPARA comandos (o ultimo comando de um bloco nao leva ';').
 * --------------------------------------------------------------------------
 */
public class Compilador {

    // ----------------------------------------------------------------------
    // Tokens
    // ----------------------------------------------------------------------
    static final int T_PROGRAMA      =  1;
    static final int T_FIM           =  2;
    static final int T_VARIAVEIS     =  3;
    static final int T_VIRGULA       =  4;
    static final int T_PONTO_VIRGULA =  5;
    static final int T_SE            =  6;
    static final int T_SENAO         =  7;
    static final int T_FIM_SE        =  8;
    static final int T_ENQUANTO      =  9;
    static final int T_FIM_ENQUANTO  = 10;
    static final int T_PARA          = 11;
    static final int T_SETA          = 12;   // <-
    static final int T_ATE           = 13;
    static final int T_FIM_PARA      = 14;
    static final int T_LER           = 15;
    static final int T_ABRE_PAR      = 16;
    static final int T_FECHA_PAR     = 17;
    static final int T_ESCREVER      = 18;
    static final int T_MAIOR         = 19;   // >
    static final int T_MENOR         = 20;   // <
    static final int T_MAIOR_IGUAL   = 21;   // >=
    static final int T_MENOR_IGUAL   = 22;   // <=
    static final int T_IGUAL         = 23;   // ==
    static final int T_DIFERENTE     = 24;   // <>
    static final int T_MAIS          = 25;   // +
    static final int T_MENOS         = 26;   // -
    static final int T_MULTIPLICA    = 27;   // *
    static final int T_DIVIDIDO      = 28;   // /
    static final int T_RESTO         = 29;   // %
    static final int T_ELEVADO       = 30;   // **
    static final int T_NUMERO        = 31;
    static final int T_ID            = 32;
    static final int T_FACA          = 33;
    static final int T_VEZES         = 34;
    static final int T_FIM_FACA      = 35;
    static final int T_REPITA        = 36;
    static final int T_CASO          = 37;
    static final int T_QUANDO        = 38;
    static final int T_FIM_CASO      = 39;

    static final int T_FIM_FONTE     = 90;
    static final int T_ERRO_LEX      = 98;
    static final int T_NULO          = 99;

    static final char FIM_ARQUIVO    = '￿';   // sentinela de fim de arquivo

    // Palavras reservadas da linguagem -> token correspondente
    static final HashMap<String, Integer> PALAVRAS_RESERVADAS = new HashMap<String, Integer>();
    static {
        PALAVRAS_RESERVADAS.put("PROGRAMA",     T_PROGRAMA);
        PALAVRAS_RESERVADAS.put("FIM",          T_FIM);
        PALAVRAS_RESERVADAS.put("VARIAVEIS",    T_VARIAVEIS);
        PALAVRAS_RESERVADAS.put("SE",           T_SE);
        PALAVRAS_RESERVADAS.put("SENAO",        T_SENAO);
        PALAVRAS_RESERVADAS.put("FIM_SE",       T_FIM_SE);
        PALAVRAS_RESERVADAS.put("ENQUANTO",     T_ENQUANTO);
        PALAVRAS_RESERVADAS.put("FIM_ENQUANTO", T_FIM_ENQUANTO);
        PALAVRAS_RESERVADAS.put("PARA",         T_PARA);
        PALAVRAS_RESERVADAS.put("ATE",          T_ATE);
        PALAVRAS_RESERVADAS.put("FIM_PARA",     T_FIM_PARA);
        PALAVRAS_RESERVADAS.put("LER",          T_LER);
        PALAVRAS_RESERVADAS.put("ESCREVER",     T_ESCREVER);
        PALAVRAS_RESERVADAS.put("FACA",         T_FACA);
        PALAVRAS_RESERVADAS.put("VEZES",        T_VEZES);
        PALAVRAS_RESERVADAS.put("FIM_FACA",     T_FIM_FACA);
        PALAVRAS_RESERVADAS.put("REPITA",       T_REPITA);
        PALAVRAS_RESERVADAS.put("CASO",         T_CASO);
        PALAVRAS_RESERVADAS.put("QUANDO",       T_QUANDO);
        PALAVRAS_RESERVADAS.put("FIM_CASO",     T_FIM_CASO);
    }

    // ----------------------------------------------------------------------
    // Estado do analisador lexico
    // ----------------------------------------------------------------------
    static String fonte;          // codigo-fonte inteiro
    static int    pos;            // proxima posicao a ler em 'fonte'
    static char   lookAhead;      // caractere atual
    static int    linhaAtual;     // linha do caractere atual
    static int    colunaAtual;    // coluna do caractere atual
    static int    linhaToken;     // linha em que o token atual comecou

    static int    token;          // token atual
    static String lexema;         // lexema do token atual
    static String ultimoLexema;   // lexema do token anterior (usado nas acoes semanticas)

    // ----------------------------------------------------------------------
    // Estado do analisador semantico
    // ----------------------------------------------------------------------
    static final StringBuilder codigoJS = new StringBuilder();
    static final PilhaSemantica pilha = new PilhaSemantica();
    static final Set<String> tabelaSimbolos = new LinkedHashSet<String>();
    static int nivelIndentacao = 0;
    static int contadorFaca = 0;   // gera nomes unicos para os contadores do FACA

    // Relatorios (mostrados ao final)
    static final StringBuilder tokensReconhecidos = new StringBuilder();
    static final StringBuilder regrasReconhecidas = new StringBuilder();

    // ======================================================================
    // Programa principal
    // ======================================================================
    public static void main(String[] args) {
        String arquivoEntrada = (args.length >= 1) ? args[0] : "exemplos/entrada.txt";
        String arquivoSaida   = (args.length >= 2) ? args[1] : "exemplos/saida.js";

        try {
            java.nio.file.Path caminhoEntrada = Paths.get(arquivoEntrada);
            if (!Files.exists(caminhoEntrada)) {
                System.err.println("Arquivo de entrada nao encontrado: " + caminhoEntrada.toAbsolutePath());
                System.err.println("Informe o caminho do programa-fonte, ex.: java -cp out Compilador exemplos/entrada.txt saida.js");
                System.exit(1);
            }
            fonte = new String(Files.readAllBytes(caminhoEntrada), StandardCharsets.UTF_8);

            // Inicializa o lexico
            pos = 0;
            linhaAtual = 1;
            colunaAtual = 0;
            token = T_NULO;
            lexema = null;
            ultimoLexema = "";

            avanca();             // carrega o primeiro caractere
            buscaProximoToken();  // posiciona no primeiro token

            g();                  // inicia a analise sintatica/semantica

            if (token != T_FIM_FONTE) {
                erroSintatico("encontrei codigo depois de 'FIM': " + lexema);
            }

            Files.write(Paths.get(arquivoSaida), codigoJS.toString().getBytes(StandardCharsets.UTF_8));

            System.out.println("=== TOKENS RECONHECIDOS ===");
            System.out.println(tokensReconhecidos.toString());
            System.out.println("=== REGRAS SINTATICAS RECONHECIDAS ===");
            System.out.println(regrasReconhecidas.toString());
            System.out.println("=== CODIGO JAVASCRIPT GERADO ===");
            System.out.println(codigoJS.toString());
            System.out.println("Compilacao concluida com sucesso!");
            System.out.println("Arquivo gerado: " + arquivoSaida);

        } catch (IOException e) {
            System.err.println("Erro de entrada/saida: " + e.getMessage());
            System.exit(1);
        } catch (ErroLexicoException e) {
            System.err.println("[ERRO LEXICO] " + e.getMessage());
            System.exit(1);
        } catch (ErroSintaticoException e) {
            System.err.println("[ERRO SINTATICO] " + e.getMessage());
            System.exit(1);
        } catch (ErroSemanticoException e) {
            System.err.println("[ERRO SEMANTICO] " + e.getMessage());
            System.exit(1);
        }
    }

    // ======================================================================
    // 1) ANALISE LEXICA
    // ======================================================================

    /** Le o proximo caractere de 'fonte' para 'lookAhead' (convertendo para maiuscula). */
    static void avanca() {
        if (pos < fonte.length()) {
            lookAhead = fonte.charAt(pos);
            pos++;
            if (lookAhead == '\n') {
                linhaAtual++;
                colunaAtual = 0;
            } else {
                colunaAtual++;
            }
            if (lookAhead >= 'a' && lookAhead <= 'z') {
                lookAhead = (char) (lookAhead - 'a' + 'A');
            }
        } else {
            lookAhead = FIM_ARQUIVO;
        }
    }

    /** Reconhece e classifica o proximo token, guardando-o em 'token'/'lexema'. */
    static void buscaProximoToken() throws ErroLexicoException {
        if (lexema != null) {
            ultimoLexema = lexema;
        }

        // Pula espacos, tabs e quebras de linha
        while (lookAhead == ' ' || lookAhead == '\t' || lookAhead == '\n' || lookAhead == '\r') {
            avanca();
        }

        linhaToken = linhaAtual;
        StringBuilder sb = new StringBuilder();

        if (lookAhead == FIM_ARQUIVO) {
            token = T_FIM_FONTE;
            lexema = "<fim de arquivo>";
            registraToken();
            return;
        }

        if (ehLetra(lookAhead)) {
            // Identificador ou palavra reservada
            while (ehLetra(lookAhead) || ehDigito(lookAhead) || lookAhead == '_') {
                sb.append(lookAhead);
                avanca();
            }
            lexema = sb.toString();
            Integer reservada = PALAVRAS_RESERVADAS.get(lexema);
            token = (reservada != null) ? reservada : T_ID;

        } else if (ehDigito(lookAhead)) {
            // Numero inteiro ou real
            while (ehDigito(lookAhead)) {
                sb.append(lookAhead);
                avanca();
            }
            if (lookAhead == '.') {
                sb.append('.');
                avanca();
                if (!ehDigito(lookAhead)) {
                    lexema = sb.toString();
                    erroLexico("numero mal formado (faltam digitos apos o ponto): " + lexema);
                }
                while (ehDigito(lookAhead)) {
                    sb.append(lookAhead);
                    avanca();
                }
            }
            lexema = sb.toString();
            token = T_NUMERO;

        } else {
            // Simbolos e operadores
            switch (lookAhead) {
                case '(': sb.append(lookAhead); token = T_ABRE_PAR;      avanca(); break;
                case ')': sb.append(lookAhead); token = T_FECHA_PAR;     avanca(); break;
                case ';': sb.append(lookAhead); token = T_PONTO_VIRGULA; avanca(); break;
                case ',': sb.append(lookAhead); token = T_VIRGULA;       avanca(); break;
                case '+': sb.append(lookAhead); token = T_MAIS;          avanca(); break;
                case '-': sb.append(lookAhead); token = T_MENOS;         avanca(); break;
                case '/': sb.append(lookAhead); token = T_DIVIDIDO;      avanca(); break;
                case '%': sb.append(lookAhead); token = T_RESTO;         avanca(); break;
                case '*':
                    sb.append(lookAhead); avanca();
                    if (lookAhead == '*') { sb.append(lookAhead); avanca(); token = T_ELEVADO; }
                    else                  { token = T_MULTIPLICA; }
                    break;
                case '<':
                    sb.append(lookAhead); avanca();
                    if      (lookAhead == '>') { sb.append(lookAhead); avanca(); token = T_DIFERENTE; }
                    else if (lookAhead == '-') { sb.append(lookAhead); avanca(); token = T_SETA; }
                    else if (lookAhead == '=') { sb.append(lookAhead); avanca(); token = T_MENOR_IGUAL; }
                    else                       { token = T_MENOR; }
                    break;
                case '>':
                    sb.append(lookAhead); avanca();
                    if (lookAhead == '=') { sb.append(lookAhead); avanca(); token = T_MAIOR_IGUAL; }
                    else                  { token = T_MAIOR; }
                    break;
                case '=':
                    sb.append(lookAhead); avanca();
                    if (lookAhead == '=') { sb.append(lookAhead); avanca(); token = T_IGUAL; }
                    else { lexema = sb.toString(); erroLexico("esperava '==' mas encontrei '='"); }
                    break;
                default:
                    sb.append(lookAhead);
                    lexema = sb.toString();
                    avanca();
                    erroLexico("caractere desconhecido: '" + lexema + "'");
            }
            lexema = sb.toString();
        }

        registraToken();
    }

    static boolean ehLetra(char c)  { return c >= 'A' && c <= 'Z'; }
    static boolean ehDigito(char c) { return c >= '0' && c <= '9'; }

    // ======================================================================
    // 2) ANALISE SINTATICA (descida recursiva)
    //    Cada metodo corresponde a um nao-terminal da gramatica.
    // ======================================================================

    // <PROGRAMA> ::= 'PROGRAMA' <DECLARACOES> <CMDS> 'FIM'
    static void g() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        if (token == T_PROGRAMA) {
            buscaProximoToken();
            regraSemantica(0);
            declaracoes();
            cmds();
            if (token == T_FIM) {
                buscaProximoToken();
                regraSemantica(1);
                acumulaRegra("<PROGRAMA> ::= 'PROGRAMA' <DECLARACOES> <CMDS> 'FIM'");
            } else {
                erroSintatico("'FIM' esperado, mas encontrei: " + lexema);
            }
        } else {
            erroSintatico("'PROGRAMA' esperado, mas encontrei: " + lexema);
        }
    }

    // <DECLARACOES> ::= 'VARIAVEIS' <ID> { ',' <ID> } ';'
    static void declaracoes() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        if (token == T_VARIAVEIS) {
            buscaProximoToken();
            declaraVar();
            while (token == T_VIRGULA) {
                buscaProximoToken();
                declaraVar();
            }
            if (token == T_PONTO_VIRGULA) {
                buscaProximoToken();
                acumulaRegra("<DECLARACOES> ::= 'VARIAVEIS' <ID> { ',' <ID> } ';'");
            } else {
                erroSintatico("';' esperado no fim das declaracoes, mas encontrei: " + lexema);
            }
        } else {
            erroSintatico("'VARIAVEIS' esperado, mas encontrei: " + lexema);
        }
    }

    // declaracao de uma variavel
    static void declaraVar() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        id();
        regraSemantica(2);
    }

    // <ID>
    static void id() throws ErroLexicoException, ErroSintaticoException {
        if (token == T_ID) {
            buscaProximoToken();
        } else {
            erroSintatico("esperava um identificador, mas encontrei: " + lexema);
        }
    }

    // referencia a uma variavel ja existente (alvo de atribuicao / leitura / for)
    static void variavel() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        id();
        regraSemantica(4);
    }

    // <CMDS> ::= <CMD> { ';' <CMD> }
    static void cmds() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        cmd();
        while (token == T_PONTO_VIRGULA) {
            buscaProximoToken();
            cmd();
        }
        acumulaRegra("<CMDS> ::= <CMD> { ';' <CMD> }");
    }

    // <CMD> ::= <ATRIBUICAO> | <SE> | <ENQUANTO> | <PARA>
    //         | <FACA> | <REPITA> | <CASO> | <LER> | <ESCREVER>
    static void cmd() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        switch (token) {
            case T_ID:       cmdAtribuicao(); break;
            case T_SE:       cmdSe();         break;
            case T_ENQUANTO: cmdEnquanto();   break;
            case T_PARA:     cmdPara();       break;
            case T_FACA:     cmdFaca();       break;
            case T_REPITA:   cmdRepita();     break;
            case T_CASO:     cmdCaso();       break;
            case T_LER:      cmdLer();        break;
            case T_ESCREVER: cmdEscrever();   break;
            default:
                erroSintatico("comando invalido: encontrei '" + lexema + "'");
        }
    }

    // <ATRIBUICAO> ::= <ID> '<-' <E>
    static void cmdAtribuicao() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        variavel();
        if (token == T_SETA) {
            buscaProximoToken();
            e();
            regraSemantica(3);
            acumulaRegra("<ATRIBUICAO> ::= <ID> '<-' <E>");
        } else {
            erroSintatico("'<-' esperado na atribuicao, mas encontrei: " + lexema);
        }
    }

    // <SE> ::= 'SE' '(' <CONDICAO> ')' <CMDS> [ 'SENAO' <CMDS> ] 'FIM_SE'
    static void cmdSe() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        consome(T_ABRE_PAR, "'(' esperado depois de 'SE'");
        condicao();
        consome(T_FECHA_PAR, "')' esperado depois da condicao");
        regraSemantica(17);
        cmds();
        regraSemantica(16);
        if (token == T_SENAO) {
            buscaProximoToken();
            regraSemantica(18);
            cmds();
            regraSemantica(16);
        }
        consome(T_FIM_SE, "'FIM_SE' esperado");
        acumulaRegra("<SE> ::= 'SE' '(' <CONDICAO> ')' <CMDS> [ 'SENAO' <CMDS> ] 'FIM_SE'");
    }

    // <ENQUANTO> ::= 'ENQUANTO' '(' <CONDICAO> ')' <CMDS> 'FIM_ENQUANTO'
    static void cmdEnquanto() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        consome(T_ABRE_PAR, "'(' esperado depois de 'ENQUANTO'");
        condicao();
        consome(T_FECHA_PAR, "')' esperado depois da condicao");
        regraSemantica(15);
        cmds();
        regraSemantica(16);
        consome(T_FIM_ENQUANTO, "'FIM_ENQUANTO' esperado");
        acumulaRegra("<ENQUANTO> ::= 'ENQUANTO' '(' <CONDICAO> ')' <CMDS> 'FIM_ENQUANTO'");
    }

    // <PARA> ::= 'PARA' <ID> '<-' <E> 'ATE' <E> <CMDS> 'FIM_PARA'
    static void cmdPara() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        variavel();
        consome(T_SETA, "'<-' esperado depois da variavel do 'PARA'");
        e();
        consome(T_ATE, "'ATE' esperado no comando 'PARA'");
        e();
        regraSemantica(30);
        cmds();
        regraSemantica(16);
        consome(T_FIM_PARA, "'FIM_PARA' esperado");
        acumulaRegra("<PARA> ::= 'PARA' <ID> '<-' <E> 'ATE' <E> <CMDS> 'FIM_PARA'");
    }

    // <FACA> ::= 'FACA' <E> 'VEZES' <CMDS> 'FIM_FACA'
    static void cmdFaca() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        e();
        consome(T_VEZES, "'VEZES' esperado no comando 'FACA'");
        regraSemantica(26);
        cmds();
        regraSemantica(16);
        consome(T_FIM_FACA, "'FIM_FACA' esperado");
        acumulaRegra("<FACA> ::= 'FACA' <E> 'VEZES' <CMDS> 'FIM_FACA'");
    }

    // <REPITA> ::= 'REPITA' <CMDS> 'ATE' '(' <CONDICAO> ')'
    static void cmdRepita() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        regraSemantica(28);
        cmds();
        consome(T_ATE, "'ATE' esperado no fim do 'REPITA'");
        consome(T_ABRE_PAR, "'(' esperado depois de 'ATE'");
        condicao();
        consome(T_FECHA_PAR, "')' esperado depois da condicao");
        regraSemantica(29);
        acumulaRegra("<REPITA> ::= 'REPITA' <CMDS> 'ATE' '(' <CONDICAO> ')'");
    }

    // <CASO> ::= 'CASO' { <QUANDO> } 'FIM_CASO'
    static void cmdCaso() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        regraSemantica(31);
        if (token != T_QUANDO) {
            erroSintatico("'QUANDO' esperado dentro de 'CASO', mas encontrei: " + lexema);
        }
        while (token == T_QUANDO) {
            quando();
        }
        consome(T_FIM_CASO, "'FIM_CASO' esperado");
        acumulaRegra("<CASO> ::= 'CASO' { <QUANDO> } 'FIM_CASO'");
    }

    // <QUANDO> ::= 'QUANDO' '(' <CONDICAO> ')' 'FACA' <CMDS>
    static void quando() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        consome(T_ABRE_PAR, "'(' esperado depois de 'QUANDO'");
        condicao();
        consome(T_FECHA_PAR, "')' esperado depois da condicao");
        consome(T_FACA, "'FACA' esperado no 'QUANDO'");
        regraSemantica(32);
        cmds();
        regraSemantica(16);
        acumulaRegra("<QUANDO> ::= 'QUANDO' '(' <CONDICAO> ')' 'FACA' <CMDS>");
    }

    // <LER> ::= 'LER' '(' <ID> ')'
    static void cmdLer() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        consome(T_ABRE_PAR, "'(' esperado depois de 'LER'");
        variavel();
        consome(T_FECHA_PAR, "')' esperado no 'LER'");
        regraSemantica(14);
        acumulaRegra("<LER> ::= 'LER' '(' <ID> ')'");
    }

    // <ESCREVER> ::= 'ESCREVER' '(' <E> ')'
    static void cmdEscrever() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        buscaProximoToken();
        consome(T_ABRE_PAR, "'(' esperado depois de 'ESCREVER'");
        e();
        consome(T_FECHA_PAR, "')' esperado no 'ESCREVER'");
        regraSemantica(25);
        acumulaRegra("<ESCREVER> ::= 'ESCREVER' '(' <E> ')'");
    }

    // <CONDICAO> ::= <E> ( '>' | '<' | '>=' | '<=' | '==' | '<>' ) <E>
    static void condicao() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        e();
        switch (token) {
            case T_MAIOR:       buscaProximoToken(); e(); regraSemantica(19); break;
            case T_MENOR:       buscaProximoToken(); e(); regraSemantica(20); break;
            case T_MAIOR_IGUAL: buscaProximoToken(); e(); regraSemantica(21); break;
            case T_MENOR_IGUAL: buscaProximoToken(); e(); regraSemantica(22); break;
            case T_IGUAL:       buscaProximoToken(); e(); regraSemantica(23); break;
            case T_DIFERENTE:   buscaProximoToken(); e(); regraSemantica(24); break;
            default:
                erroSintatico("esperava um operador relacional (>, <, >=, <=, ==, <>), mas encontrei: " + lexema);
        }
        acumulaRegra("<CONDICAO> ::= <E> ( '>' | '<' | '>=' | '<=' | '==' | '<>' ) <E>");
    }

    // <E> ::= <T> { ( '+' | '-' ) <T> }
    static void e() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        t();
        while (token == T_MAIS || token == T_MENOS) {
            int op = token;
            buscaProximoToken();
            t();
            regraSemantica(op == T_MAIS ? 5 : 6);
        }
        acumulaRegra("<E> ::= <T> { ( '+' | '-' ) <T> }");
    }

    // <T> ::= <F> { ( '*' | '/' | '%' ) <F> }
    static void t() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        f();
        while (token == T_MULTIPLICA || token == T_DIVIDIDO || token == T_RESTO) {
            int op = token;
            buscaProximoToken();
            f();
            if (op == T_MULTIPLICA)   regraSemantica(7);
            else if (op == T_DIVIDIDO) regraSemantica(8);
            else                       regraSemantica(9);
        }
        acumulaRegra("<T> ::= <F> { ( '*' | '/' | '%' ) <F> }");
    }

    // <F> ::= '-' <F> | <X> { '**' <X> }
    static void f() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        if (token == T_MENOS) {
            buscaProximoToken();
            f();
            regraSemantica(40);   // menos unario
        } else {
            x();
            while (token == T_ELEVADO) {
                buscaProximoToken();
                x();
                regraSemantica(10);
            }
        }
        acumulaRegra("<F> ::= '-' <F> | <X> { '**' <X> }");
    }

    // <X> ::= '(' <E> ')' | numero | <ID>
    static void x() throws ErroLexicoException, ErroSintaticoException, ErroSemanticoException {
        switch (token) {
            case T_ID:
                buscaProximoToken();
                regraSemantica(11);
                acumulaRegra("<X> ::= <ID>");
                break;
            case T_NUMERO:
                buscaProximoToken();
                regraSemantica(12);
                acumulaRegra("<X> ::= numero");
                break;
            case T_ABRE_PAR:
                buscaProximoToken();
                e();
                consome(T_FECHA_PAR, "')' esperado para fechar a expressao");
                regraSemantica(13);
                acumulaRegra("<X> ::= '(' <E> ')'");
                break;
            default:
                erroSintatico("fator invalido na expressao: encontrei '" + lexema + "'");
        }
    }

    /** Consome o token esperado ou dispara erro sintatico. */
    static void consome(int esperado, String mensagem) throws ErroLexicoException, ErroSintaticoException {
        if (token == esperado) {
            buscaProximoToken();
        } else {
            erroSintatico(mensagem + ", mas encontrei: " + lexema);
        }
    }

    // ======================================================================
    // 3) ANALISE SEMANTICA + GERACAO DE CODIGO
    //    Cada acao recebe um numero de regra e atualiza a pilha semantica
    //    e/ou o codigo JavaScript de saida.
    // ======================================================================
    static void regraSemantica(int regra) throws ErroSemanticoException {
        NodoPilhaSemantica n1, n2, n0;
        switch (regra) {

            // ---- estrutura do programa ----
            case 0: // inicio: prelude para permitir LER()
                codigoJS.append("\"use strict\";\n");
                codigoJS.append("// Codigo gerado automaticamente a partir da linguagem PROGRAMA...FIM\n\n");
                codigoJS.append("let __dados = null;\n");
                codigoJS.append("let __idx = 0;\n");
                codigoJS.append("function ler() {\n");
                codigoJS.append("    if (__dados === null) {\n");
                codigoJS.append("        __dados = require(\"fs\").readFileSync(0, \"utf8\").trim().split(/\\s+/).filter(function (s) { return s.length > 0; });\n");
                codigoJS.append("    }\n");
                codigoJS.append("    return Number(__dados[__idx++]);\n");
                codigoJS.append("}\n\n");
                break;
            case 1: // fim do programa
                break;

            // ---- declaracao / uso de variaveis ----
            case 2: // declara variavel
                declaraNaTabela(ultimoLexema);
                codigoJS.append(tab()).append("let ").append(ultimoLexema.toLowerCase()).append(" = 0;\n");
                break;
            case 4: // variavel como alvo (atribuicao / for / leitura)
                verificaDeclarada(ultimoLexema);
                pilha.push(ultimoLexema.toLowerCase(), 4);
                break;
            case 11: // variavel usada em expressao
                verificaDeclarada(ultimoLexema);
                pilha.push(ultimoLexema.toLowerCase(), 11);
                break;
            case 12: // numero
                pilha.push(ultimoLexema, 12);
                break;

            // ---- atribuicao ----
            case 3:
                n2 = pilha.pop(); // expressao
                n1 = pilha.pop(); // variavel
                codigoJS.append(tab()).append(n1.getCodigo()).append(" = ").append(n2.getCodigo()).append(";\n");
                break;

            // ---- operadores aritmeticos ----
            case 5:  empilhaBinario("+");  break;
            case 6:  empilhaBinario("-");  break;
            case 7:  empilhaBinario("*");  break;
            case 8:  empilhaBinario("/");  break;
            case 9:  empilhaBinario("%");  break;
            case 10: // potencia (usa Math.pow para evitar ambiguidades do '**' em JS)
                n2 = pilha.pop();
                n1 = pilha.pop();
                pilha.push("Math.pow(" + n1.getCodigo() + ", " + n2.getCodigo() + ")", 10);
                break;
            case 40: // menos unario
                n1 = pilha.pop();
                pilha.push("-(" + n1.getCodigo() + ")", 40);
                break;
            case 13: // parenteses
                n1 = pilha.pop();
                pilha.push("(" + n1.getCodigo() + ")", 13);
                break;

            // ---- operadores relacionais ----
            case 19: empilhaBinario(" > ");   break;
            case 20: empilhaBinario(" < ");   break;
            case 21: empilhaBinario(" >= ");  break;
            case 22: empilhaBinario(" <= ");  break;
            case 23: empilhaBinario(" === "); break;  // ==  -> ===
            case 24: empilhaBinario(" !== "); break;  // <>  -> !==

            // ---- entrada / saida ----
            case 14: // LER
                n1 = pilha.pop();
                codigoJS.append(tab()).append(n1.getCodigo()).append(" = ler();\n");
                break;
            case 25: // ESCREVER
                n1 = pilha.pop();
                codigoJS.append(tab()).append("console.log(").append(n1.getCodigo()).append(");\n");
                break;

            // ---- selecao ----
            case 17: // SE
                n1 = pilha.pop();
                codigoJS.append(tab()).append("if (").append(n1.getCodigo()).append(") {\n");
                nivelIndentacao++;
                break;
            case 18: // SENAO
                codigoJS.append(tab()).append("else {\n");
                nivelIndentacao++;
                break;
            case 31: // CASO (abre uma cadeia de "else if")
                codigoJS.append(tab()).append("if (false) {\n");
                codigoJS.append(tab()).append("}\n");
                break;
            case 32: // QUANDO
                n1 = pilha.pop();
                codigoJS.append(tab()).append("else if (").append(n1.getCodigo()).append(") {\n");
                nivelIndentacao++;
                break;

            // ---- repeticao ----
            case 15: // ENQUANTO
                n1 = pilha.pop();
                codigoJS.append(tab()).append("while (").append(n1.getCodigo()).append(") {\n");
                nivelIndentacao++;
                break;
            case 26: // FACA <E> VEZES
                n1 = pilha.pop();
                String it = "__i" + (contadorFaca++);
                codigoJS.append(tab())
                        .append("for (let ").append(it).append(" = 0; ")
                        .append(it).append(" < ").append(n1.getCodigo()).append("; ")
                        .append(it).append("++) {\n");
                nivelIndentacao++;
                break;
            case 28: // REPITA
                codigoJS.append(tab()).append("do {\n");
                nivelIndentacao++;
                break;
            case 29: // ATE (fim do REPITA): repete ENQUANTO a condicao for falsa
                n1 = pilha.pop();
                nivelIndentacao--;
                codigoJS.append(tab()).append("} while (!(").append(n1.getCodigo()).append("));\n");
                break;
            case 30: // PARA
                n2 = pilha.pop(); // limite
                n1 = pilha.pop(); // valor inicial
                n0 = pilha.pop(); // variavel
                String v = n0.getCodigo();
                codigoJS.append(tab())
                        .append("for (").append(v).append(" = ").append(n1.getCodigo()).append("; ")
                        .append(v).append(" <= ").append(n2.getCodigo()).append("; ")
                        .append(v).append("++) {\n");
                nivelIndentacao++;
                break;

            // ---- fim de bloco (fecha chave) ----
            case 16:
                nivelIndentacao--;
                codigoJS.append(tab()).append("}\n");
                break;
        }
    }

    /** Desempilha dois operandos e empilha "op1 OPERADOR op2". */
    static void empilhaBinario(String operador) {
        NodoPilhaSemantica n2 = pilha.pop();
        NodoPilhaSemantica n1 = pilha.pop();
        pilha.push(n1.getCodigo() + operador + n2.getCodigo(), 0);
    }

    // ---- tabela de simbolos ----
    static void declaraNaTabela(String nome) throws ErroSemanticoException {
        if (tabelaSimbolos.contains(nome)) {
            throw new ErroSemanticoException("variavel '" + nome + "' ja foi declarada (linha " + linhaToken + ")");
        }
        tabelaSimbolos.add(nome);
    }

    static void verificaDeclarada(String nome) throws ErroSemanticoException {
        if (!tabelaSimbolos.contains(nome)) {
            throw new ErroSemanticoException("variavel '" + nome + "' nao foi declarada (linha " + linhaToken + ")");
        }
    }

    /** Indentacao atual (4 espacos por nivel). */
    static String tab() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nivelIndentacao; i++) {
            sb.append("    ");
        }
        return sb.toString();
    }

    // ======================================================================
    // Relatorios e tratamento de erros
    // ======================================================================
    static void registraToken() {
        tokensReconhecidos.append(nomeToken(token)).append(" ( ").append(lexema).append(" )\n");
    }

    static void acumulaRegra(String regra) {
        regrasReconhecidas.append(regra).append('\n');
    }

    static void erroLexico(String msg) throws ErroLexicoException {
        throw new ErroLexicoException("linha " + linhaAtual + ": " + msg);
    }

    static void erroSintatico(String msg) throws ErroSintaticoException {
        throw new ErroSintaticoException("linha " + linhaToken + ": " + msg);
    }

    static String nomeToken(int t) {
        switch (t) {
            case T_PROGRAMA:      return "T_PROGRAMA";
            case T_FIM:           return "T_FIM";
            case T_VARIAVEIS:     return "T_VARIAVEIS";
            case T_VIRGULA:       return "T_VIRGULA";
            case T_PONTO_VIRGULA: return "T_PONTO_VIRGULA";
            case T_SE:            return "T_SE";
            case T_SENAO:         return "T_SENAO";
            case T_FIM_SE:        return "T_FIM_SE";
            case T_ENQUANTO:      return "T_ENQUANTO";
            case T_FIM_ENQUANTO:  return "T_FIM_ENQUANTO";
            case T_PARA:          return "T_PARA";
            case T_SETA:          return "T_SETA";
            case T_ATE:           return "T_ATE";
            case T_FIM_PARA:      return "T_FIM_PARA";
            case T_LER:           return "T_LER";
            case T_ABRE_PAR:      return "T_ABRE_PAR";
            case T_FECHA_PAR:     return "T_FECHA_PAR";
            case T_ESCREVER:      return "T_ESCREVER";
            case T_MAIOR:         return "T_MAIOR";
            case T_MENOR:         return "T_MENOR";
            case T_MAIOR_IGUAL:   return "T_MAIOR_IGUAL";
            case T_MENOR_IGUAL:   return "T_MENOR_IGUAL";
            case T_IGUAL:         return "T_IGUAL";
            case T_DIFERENTE:     return "T_DIFERENTE";
            case T_MAIS:          return "T_MAIS";
            case T_MENOS:         return "T_MENOS";
            case T_MULTIPLICA:    return "T_MULTIPLICA";
            case T_DIVIDIDO:      return "T_DIVIDIDO";
            case T_RESTO:         return "T_RESTO";
            case T_ELEVADO:       return "T_ELEVADO";
            case T_NUMERO:        return "T_NUMERO";
            case T_ID:            return "T_ID";
            case T_FACA:          return "T_FACA";
            case T_VEZES:         return "T_VEZES";
            case T_FIM_FACA:      return "T_FIM_FACA";
            case T_REPITA:        return "T_REPITA";
            case T_CASO:          return "T_CASO";
            case T_QUANDO:        return "T_QUANDO";
            case T_FIM_CASO:      return "T_FIM_CASO";
            case T_FIM_FONTE:     return "T_FIM_FONTE";
            default:              return "T_DESCONHECIDO";
        }
    }
}
