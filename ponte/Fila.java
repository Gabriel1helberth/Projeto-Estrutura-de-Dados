import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;

/**
 * Ponte Java -> C. As filas vivem em controller.c (compilado como libaeroporto)
 * e são chamadas pela API nativa do Java (Foreign Function & Memory).
 * Versão para Java 21, onde essa API ainda é preview: compile e rode com --enable-preview.
 */
final class Fila {

    record Aviao(String codigo, String modelo, int prioridade, int combustivel) {}

    // Espelho de: struct Aviao { char codigo[20]; char modelo[40]; int prioridade; int combustivel; }
    private static final MemoryLayout AVIAO = MemoryLayout.structLayout(
            MemoryLayout.sequenceLayout(20, JAVA_BYTE).withName("codigo"),
            MemoryLayout.sequenceLayout(40, JAVA_BYTE).withName("modelo"),
            JAVA_INT.withName("prioridade"),
            JAVA_INT.withName("combustivel"));
    private static final long CODIGO = 0, MODELO = 20, PRIORIDADE = 60, COMBUSTIVEL = 64;

    private static final Linker LINKER = Linker.nativeLinker();
    private static final SymbolLookup LIB = SymbolLookup.libraryLookup(
            Path.of(System.getProperty("os.name").startsWith("Windows") ? "libaeroporto.dll" : "libaeroporto.so")
                    .toAbsolutePath(),
            Arena.global());

    private static final MethodHandle CRIAR_POUSO = funcao("criar_fila_pouso", FunctionDescriptor.of(ADDRESS));
    private static final MethodHandle CRIAR_DECOLAGEM = funcao("criar_fila_decolagem", FunctionDescriptor.of(ADDRESS));
    private static final MethodHandle INSERIR_POUSO = funcao("inserir_pouso", FunctionDescriptor.of(JAVA_INT, ADDRESS, AVIAO));
    private static final MethodHandle INSERIR_DECOLAGEM = funcao("inserir_decolagem", FunctionDescriptor.of(JAVA_INT, ADDRESS, AVIAO));
    private static final MethodHandle REMOVER_POUSO = funcao("remover_pouso", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
    private static final MethodHandle REMOVER_DECOLAGEM = funcao("remover_decolagem", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
    private static final MethodHandle LISTAR_POUSO = funcao("listar_pouso", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT));
    private static final MethodHandle LISTAR_DECOLAGEM = funcao("listar_decolagem", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT));

    private static final MemorySegment POUSO = criar(CRIAR_POUSO);
    private static final MemorySegment DECOLAGEM = criar(CRIAR_DECOLAGEM);

    private Fila() {}

    static boolean inserirPouso(Aviao a) { return inserir(INSERIR_POUSO, POUSO, a); }
    static boolean inserirDecolagem(Aviao a) { return inserir(INSERIR_DECOLAGEM, DECOLAGEM, a); }

    /** Remove o primeiro da fila; devolve null se estiver vazia. */
    static Aviao autorizarPouso() { return remover(REMOVER_POUSO, POUSO); }
    static Aviao autorizarDecolagem() { return remover(REMOVER_DECOLAGEM, DECOLAGEM); }

    static List<Aviao> listaPouso() { return listar(LISTAR_POUSO, POUSO); }
    static List<Aviao> listaDecolagem() { return listar(LISTAR_DECOLAGEM, DECOLAGEM); }

    // ---------- conversões e chamadas ----------

    private static MethodHandle funcao(String nome, FunctionDescriptor assinatura) {
        return LINKER.downcallHandle(LIB.find(nome).orElseThrow(), assinatura);
    }

    private static MemorySegment criar(MethodHandle criar) {
        try {
            return (MemorySegment) criar.invokeExact();
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean inserir(MethodHandle inserir, MemorySegment fila, Aviao a) {
        try (Arena arena = Arena.ofConfined()) {
            return (int) inserir.invokeExact(fila, paraC(arena, a)) == 1;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static Aviao remover(MethodHandle remover, MemorySegment fila) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment saida = arena.allocate(AVIAO);
            return (int) remover.invokeExact(fila, saida) == 1 ? deC(saida) : null;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Aviao> listar(MethodHandle listar, MemorySegment fila) {
        final int max = 200;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment buffer = arena.allocateArray(AVIAO, max);
            int n = (int) listar.invokeExact(fila, buffer, max);
            List<Aviao> lista = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                lista.add(deC(buffer.asSlice(i * AVIAO.byteSize(), AVIAO)));
            }
            return lista;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static MemorySegment paraC(Arena arena, Aviao a) {
        MemorySegment s = arena.allocate(AVIAO);
        s.fill((byte) 0); // zera tudo, então os textos terminam em '\0'
        copiar(s, CODIGO, a.codigo(), 19);
        copiar(s, MODELO, a.modelo(), 39);
        s.set(JAVA_INT, PRIORIDADE, a.prioridade());
        s.set(JAVA_INT, COMBUSTIVEL, a.combustivel());
        return s;
    }

    private static void copiar(MemorySegment destino, long offset, String texto, int max) {
        byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
        MemorySegment.copy(bytes, 0, destino, JAVA_BYTE, offset, Math.min(bytes.length, max));
    }

    private static Aviao deC(MemorySegment s) {
        return new Aviao(s.getUtf8String(CODIGO), s.getUtf8String(MODELO),
                s.get(JAVA_INT, PRIORIDADE), s.get(JAVA_INT, COMBUSTIVEL));
    }
}
