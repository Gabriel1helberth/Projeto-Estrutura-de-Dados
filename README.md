# Torre de controle — Estruturas de Dados

As filas de pouso (prioridade) e decolagem (FIFO) ficam em `controller.c`.
Há duas interfaces em Java que usam essas filas:

| Interface | Ligação com o C | Arquivos |
|---|---|---|
| `Torre` | API nativa do Java (FFM) | `Torre.java`, `Radar.java`, `Fila.java` |
| `Main` | JNI | `Main.java`, `Aeroporto.java`, `Aviao.java`, `jni_bridge.c` |

Requisitos: JDK 21 (64 bits) e gcc 64 bits (MSYS2 UCRT64).

## Compilar os .java (uma vez, e sempre que mudar um .java)

    javac --release 21 --enable-preview *.java

## Rodar a interface Torre

    C:\msys64\ucrt64\bin\gcc.exe -shared -static -o libaeroporto.dll controller.c
    java --enable-preview --enable-native-access=ALL-UNNAMED Torre

## Rodar a interface Main

Usa a `build\aeroporto.dll` (JNI) que já está na pasta:

    java -Djava.library.path=build Main

Se mudar o `controller.c` ou o `jni_bridge.c`, gere essa DLL de novo
(`JAVA_HOME` precisa apontar para a pasta do JDK):

    C:\msys64\ucrt64\bin\gcc.exe -shared -static -I"$env:JAVA_HOME\include" -I"$env:JAVA_HOME\include\win32" -o build\aeroporto.dll controller.c jni_bridge.c
