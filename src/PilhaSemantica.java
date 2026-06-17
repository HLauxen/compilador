import java.util.Stack;

/**
 * Pilha semantica.
 *
 * Usada durante a traducao de expressoes: cada operando vai para a pilha e,
 * quando um operador e reconhecido, os operandos sao desempilhados, combinados
 * e o resultado (ja traduzido) volta para a pilha.
 */
public class PilhaSemantica {

    private final Stack<NodoPilhaSemantica> pilha;

    public PilhaSemantica() {
        pilha = new Stack<NodoPilhaSemantica>();
    }

    /** Desempilha e devolve o nodo do topo. */
    public NodoPilhaSemantica pop() {
        return pilha.pop();
    }

    /** Empilha um trecho de codigo, registrando a regra que o gerou. */
    public NodoPilhaSemantica push(String codigo, int regra) {
        NodoPilhaSemantica nodo = new NodoPilhaSemantica(codigo, regra);
        pilha.push(nodo);
        return nodo;
    }

    public NodoPilhaSemantica push(NodoPilhaSemantica nodo) {
        pilha.push(nodo);
        return nodo;
    }

    public boolean isEmpty() {
        return pilha.isEmpty();
    }
}
