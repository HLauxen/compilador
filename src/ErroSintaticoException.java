/**
 * Excecao lancada quando o analisador sintatico encontra uma sequencia
 * de tokens que nao obedece a gramatica da linguagem.
 */
public class ErroSintaticoException extends Exception {

    private static final long serialVersionUID = 1L;

    public ErroSintaticoException() {
        super("Erro sintatico!");
    }

    public ErroSintaticoException(String message) {
        super(message);
    }

    public ErroSintaticoException(Throwable t) {
        super(t);
    }
}
