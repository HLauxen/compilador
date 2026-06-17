/**
 * Excecao lancada quando o analisador semantico detecta um problema
 * de significado (ex.: variavel nao declarada ou declarada duas vezes).
 */
public class ErroSemanticoException extends Exception {

    private static final long serialVersionUID = 1L;

    public ErroSemanticoException() {
        super("Erro semantico!");
    }

    public ErroSemanticoException(String message) {
        super(message);
    }

    public ErroSemanticoException(Throwable t) {
        super(t);
    }
}
