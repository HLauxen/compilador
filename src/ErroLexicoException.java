/**
 * Excecao lancada quando o analisador lexico encontra um caractere
 * ou sequencia de caracteres que nao forma um token valido.
 */
public class ErroLexicoException extends Exception {

    private static final long serialVersionUID = 1L;

    public ErroLexicoException() {
        super("Erro lexico!");
    }

    public ErroLexicoException(String message) {
        super(message);
    }

    public ErroLexicoException(Throwable t) {
        super(t);
    }
}
