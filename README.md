# Projeto Estrutura de Dados: Simulador de Tráfego Aéreo de Aeroporto
Projeto desenvolvido na matéria de estrutura de dados para produzir uma aplicação em C integrada com outra linguagem de programação (Java).

## Objetivo do projeto
Gerenciar a pista de pouso: os aviões entram em uma fila de prioridade e a emergência médica (prioridade 1) passa na frente de todos.
Gerenciar a pista de decolagem: os aviões saem na ordem em que pediram (FIFO).

## Estruturas de dados utilizadas
- Fila de prioridade para o pouso: lista encadeada ordenada pela prioridade (1 = emergência médica, 2 = alta, 3 = normal, 4 = baixa; a interface Main aceita até 5). Se a prioridade é igual, vale a ordem de chegada. A inserção percorre a lista (O(n)) e a remoção tira o primeiro (O(1)).
- Fila FIFO para a decolagem: lista encadeada com `head` e `tail`. A inserção e a remoção são O(1).
- Cada avião (`struct Aviao`) guarda o código (até 19 caracteres), o modelo (até 39), a prioridade e o combustível.

A prioridade é escolhida ao criar o avião. O combustível baixo só gera alerta na tela, não muda a posição na fila.

## Estrutura do projeto

```
Estruturas de Dados/
│
├── aeroporto.h       (structs e declarações das filas, em C)
├── controller.c      (filas de pouso e decolagem, em C)
├── jni_bridge.c      (ligação entre Java e C por JNI)
├── Aeroporto.java    (métodos nativos da ponte JNI)
├── Aviao.java        (espelho da struct Aviao na ponte JNI)
├── Fila.java         (ligação entre Java e C pela API nativa do Java, o FFM)
├── Main.java         (interface 1, usa a ponte JNI)
├── Torre.java        (interface 2, usa o Fila.java)
├── Radar.java        (radar da interface Torre)
└── README.md
```

A DLL e os `.class` são gerados na compilação e não vão para o Git (`.gitignore`).

## Tecnologias
- C (filas)
- Java Swing (interface)
- API nativa do Java (FFM) e JNI (ligação entre Java e C)

## Requisitos
- JDK 21 (64 bits), com a variável `JAVA_HOME` apontando para ele
- gcc 64 bits do MSYS2 UCRT64 (`C:\msys64\ucrt64\bin\gcc.exe`). O gcc de 32 bits (`mingw32`) gera uma DLL que o Java de 64 bits não carrega.

## Como executar
Na pasta do projeto, pelo PowerShell.

Compilar o Java (na primeira vez e sempre que mudar um `.java`):
```powershell
javac --release 21 --enable-preview *.java
```
Os avisos `Note: Fila.java uses preview features` são normais, não são erro.

Executar a interface Torre:
```powershell
C:\msys64\ucrt64\bin\gcc.exe -shared -static -o libaeroporto.dll controller.c
java --enable-preview --enable-native-access=ALL-UNNAMED Torre
```

Executar a interface Main (JNI):
```powershell
New-Item -ItemType Directory -Force build | Out-Null
C:\msys64\ucrt64\bin\gcc.exe -shared -static -I"$env:JAVA_HOME\include" -I"$env:JAVA_HOME\include\win32" -o build\aeroporto.dll controller.c jni_bridge.c
java "-Djava.library.path=build" Main
```
As aspas em `-Djava.library.path` são obrigatórias no PowerShell, sem elas ele corta o argumento no ponto.

Gere a DLL de novo sempre que mudar o `controller.c`, o `aeroporto.h` ou o `jni_bridge.c`.

## Como usar a interface Torre
- Criar um avião pelo formulário: escolher chegada ou partida, informar o indicativo, o tipo e (na chegada) a prioridade e o combustível em % (0 a 100).
- Arrastar a primeira tira da fila até a pista para autorizar o pouso ou a decolagem. Só a primeira pode ser autorizada, porque o C sempre remove o primeiro da fila. A pista fica ocupada por 4 segundos.
- Os botões da esquerda (ANÉIS, SOLO e ETIQUETA) escondem ou mostram partes do radar, e as etiquetas dos aviões podem ser arrastadas.
- Cores: verde (normal), âmbar (atenção) e vermelho (emergência médica ou combustível de 10% ou menos). Os alertas aparecem no rodapé.

## Como usar a interface Main
- Preencher o código, o modelo, a prioridade (1 = emergência médica) e o combustível. O botão "Gerar dados" preenche tudo com um voo aleatório.
- "Solicitar pouso" entra na fila de pouso e "Solicitar decolagem" entra na fila de decolagem.
- "Autorizar pouso" e "Autorizar decolagem" tiram o primeiro avião da fila correspondente.
- A emergência médica aparece como `MED` na ficha e no radar, e combustível abaixo de 500 aparece como `MIN FUEL`. Todas as ações ficam no registro, com o horário de Brasília.

## Problemas comuns
- `Cannot open library ... libaeroporto.dll` ao abrir a Torre: a DLL ainda não foi gerada. Rode o `gcc` da Torre.
- `UnsatisfiedLinkError` ao abrir a Main: gere a `build\aeroporto.dll` com o `gcc` da Main.
- `Could not find or load main class .library.path=build`: faltaram as aspas em `-Djava.library.path`.
- Erro ao carregar a DLL mesmo com ela gerada: confira se foi feita com o gcc de 64 bits do UCRT64.
