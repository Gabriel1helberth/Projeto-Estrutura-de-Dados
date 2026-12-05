# Projeto Estrutura de Dados: Simulador de Tráfego Aéreo de Aeroporto
Projeto desenvolvido na matéria de estrutura de dados para produzir uma aplicação em C integrada com outra linguagem de programação (Java).

## Objetivo do projeto
Desenvolver um software para gerenciar a pista de pouso (aviões com pouco combustível ou emergência médica têm prioridade máxima). Gerenciar a pista de decolagem (aviões aguardam sua ordem padrão de saída por ordem de requisição).

## Estruturas de dados utilizadas
- Fila de prioridade para o pouso (lista encadeada ordenada pela prioridade: 1 = emergência, 2 = alta, 3 = normal, 4 = baixa).
- Fila FIFO para a decolagem (o primeiro avião que pede é o primeiro que sai).

## Estrutura do projeto no GitHub

```
Projeto-Estrutura-de-Dados/
│
├── README.md
├── controller        (filas em C: aeroporto.h e controller.c)
├── ponte             (ligação entre Java e C: Fila.java, Aeroporto.java, Aviao.java e jni_bridge.c)
├── view              (interfaces em Java: Torre.java, Radar.java e Main.java)
```

## Tecnologias
- C (filas)
- Java Swing (interface)
- API nativa do Java (FFM) e JNI (ligação entre Java e C)

## Requisitos
- JDK 21 (64 bits)
- gcc 64 bits (MSYS2 UCRT64)

## Como executar
Na pasta do projeto, pelo PowerShell:

Compilar o Java:
```powershell
javac --release 21 --enable-preview -d build view\*.java ponte\*.java
```

Executar a interface Torre:
```powershell
C:\msys64\ucrt64\bin\gcc.exe -shared -static -o libaeroporto.dll controller\controller.c
java --enable-preview --enable-native-access=ALL-UNNAMED -cp build Torre
```

Executar a interface Main (JNI):
```powershell
C:\msys64\ucrt64\bin\gcc.exe -shared -static -I"$env:JAVA_HOME\include" -I"$env:JAVA_HOME\include\win32" -Icontroller -o aeroporto.dll controller\controller.c ponte\jni_bridge.c
java -Djava.library.path=. -cp build Main
```

## Como usar a interface Torre
- Criar um avião pelo formulário (chegada ou partida).
- Arrastar a primeira tira da fila até a pista para autorizar o pouso ou a decolagem.
- Cores: verde (normal), âmbar (atenção) e vermelho (emergência ou combustível baixo).