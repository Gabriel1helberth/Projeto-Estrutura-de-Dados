# Projeto Estrutura de Dados: Simulador de Tráfego Aéreo de Aeroporto
Projeto desenvolvido na matéria de estrutura de dados para produzir uma aplicação em C integrada com outra linguagem de programação (Java).

## Objetivo do projeto
Gerenciar a pista de pouso: os aviões entram em uma fila de prioridade e a emergência médica (prioridade 1) passa na frente de todos.
Gerenciar a pista de decolagem: os aviões saem na ordem em que pediram (FIFO).

## Estruturas de dados utilizadas
- Fila de prioridade para o pouso: lista encadeada ordenada pela prioridade (1 = emergência médica, 2 = alta, 3 = normal, 4 = baixa; a interface aceita até 5). Se a prioridade é igual, vale a ordem de chegada. A inserção percorre a lista (O(n)) e a remoção tira o primeiro (O(1)).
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
├── Aviao.java        (espelho da struct Aviao no Java)
├── Main.java         (interface da aplicação)
├── Radar.java        (radar em Swing: desenha a pista 09, os anéis de distância e os aviões da fila de pouso, com etiquetas que podem ser arrastadas)
└── README.md
```

O `Radar.java` vem de uma interface que não faz parte deste projeto e por isso não compila sozinho. A `Main` não usa esse arquivo: ela desenha o radar dentro do próprio `Main.java`.

A DLL e os `.class` são gerados na compilação e não vão para o Git (`.gitignore`).

## Tecnologias
- C (filas)
- Java Swing (interface)
- JNI (ligação entre Java e C)

## Requisitos
- JDK 21 (64 bits), com a variável `JAVA_HOME` apontando para ele
- gcc 64 bits do MSYS2 UCRT64 (`C:\msys64\ucrt64\bin\gcc.exe`). O gcc de 32 bits (`mingw32`) gera uma DLL que o Java de 64 bits não carrega.

## Como executar
Na pasta do projeto, pelo PowerShell.

Compilar o Java (na primeira vez e sempre que mudar um `.java`):
```powershell
javac Main.java
```

Gerar a DLL com o código em C:
```powershell
New-Item -ItemType Directory -Force build | Out-Null
C:\msys64\ucrt64\bin\gcc.exe -shared -static -I"$env:JAVA_HOME\include" -I"$env:JAVA_HOME\include\win32" -o build\aeroporto.dll controller.c jni_bridge.c
```

Executar a aplicação:
```powershell
java "-Djava.library.path=build" Main
```
As aspas em `-Djava.library.path` são obrigatórias no PowerShell, sem elas ele corta o argumento no ponto.

Gere a DLL de novo sempre que mudar o `controller.c`, o `aeroporto.h` ou o `jni_bridge.c`.

## Como usar
- Preencher o código, o modelo, a prioridade (1 = emergência médica) e o combustível. O botão "Gerar dados" preenche tudo com um voo aleatório.
- "Solicitar pouso" entra na fila de pouso e "Solicitar decolagem" entra na fila de decolagem.
- "Autorizar pouso" e "Autorizar decolagem" tiram o primeiro avião da fila correspondente.
- Código repetido não é aceito: se o código já estiver na fila de pouso ou na de decolagem (maiúsculas e minúsculas contam como iguais), a tela mostra o erro e o avião não entra. Depois que o avião sai da fila, o código pode ser usado de novo. O `controller.c` também recusa código repetido dentro de cada fila.
- A emergência médica aparece como `MED` na ficha e no radar, e combustível abaixo de 500 aparece como `MIN FUEL`. Todas as ações ficam no registro, com o horário de Brasília.

## Problemas comuns
- `UnsatisfiedLinkError` ao abrir a aplicação: a `build\aeroporto.dll` ainda não foi gerada. Rode o `gcc` da seção "Como executar".
- `Could not find or load main class .library.path=build`: faltaram as aspas em `-Djava.library.path`.
- Erro ao carregar a DLL mesmo com ela gerada: confira se foi feita com o gcc de 64 bits do UCRT64.
