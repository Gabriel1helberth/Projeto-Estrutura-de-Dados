/** Espelho da struct Aviao do C. Objetos so sao criados pela ponte JNI. */
public class Aviao {
    private final String codigo;
    private final String modelo;
    private final int prioridade;
    private final int combustivel;

    public Aviao(String codigo, String modelo, int prioridade, int combustivel) {
        this.codigo = codigo;
        this.modelo = modelo;
        this.prioridade = prioridade;
        this.combustivel = combustivel;
    }

    public String getCodigo()   { return codigo; }
    public String getModelo()   { return modelo; }
    public int getPrioridade()  { return prioridade; }
    public int getCombustivel() { return combustivel; }
}