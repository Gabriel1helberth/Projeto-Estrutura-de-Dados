/**
 * Ponte para as filas em C (aeroporto.c). Cada fila e representada por um
 * "handle" (long) que guarda o ponteiro Fila* do lado C.
 * As implementacoes estao em native/jni_bridge.c.
 */
public class Aeroporto {
    static {
        System.loadLibrary("aeroporto");   // libaeroporto.so / .dylib / aeroporto.dll
    }

    private Aeroporto() {}

    // ---- Pouso (fila de prioridade) ----
    public static native long criarFilaPouso();
    public static native boolean inserirPouso(long fila, String codigo, String modelo,
                                              int prioridade, int combustivel);
    public static native Aviao removerPouso(long fila);          // null se vazia
    public static native int quantidadePousos(long fila);
    public static native Aviao[] listarPouso(long fila);
    public static native void liberarFilaPouso(long fila);

    // ---- Decolagem (FIFO) ----
    public static native long criarFilaDecolagem();
    public static native boolean inserirDecolagem(long fila, String codigo, String modelo,
                                                  int prioridade, int combustivel);
    public static native Aviao removerDecolagem(long fila);      // null se vazia
    public static native int quantidadeDecolagens(long fila);
    public static native Aviao[] listarDecolagem(long fila);
    public static native void liberarFilaDecolagem(long fila);
}