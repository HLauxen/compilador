/**
 * Nodo da pilha semantica.
 *
 * Cada nodo guarda um "pedaco" de codigo ja traduzido para a linguagem
 * destino (ex.: o nome de uma variavel, um numero ou uma expressao inteira
 * como "a + b") junto com o numero da regra que o empilhou.
 */
public class NodoPilhaSemantica {

    private String codigo;
    private int regraQueEmpilhou;

    public NodoPilhaSemantica(String codigo, int regraQueEmpilhou) {
        this.codigo = codigo;
        this.regraQueEmpilhou = regraQueEmpilhou;
    }

    /** Retorna o codigo (trecho ja traduzido) guardado no nodo. */
    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    /** Retorna o numero da regra semantica que empilhou este nodo. */
    public int getRegraQueEmpilhou() {
        return regraQueEmpilhou;
    }

    public void setRegraQueEmpilhou(int regraQueEmpilhou) {
        this.regraQueEmpilhou = regraQueEmpilhou;
    }
}
