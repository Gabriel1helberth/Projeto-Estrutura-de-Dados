#include <stdlib.h>
#include <stdio.h>
#include <string.h>

typedef struct Aviao{
    char codigo[20];
    char modelo[40];
    int prioridade;          // 1 = emergencia medica (sempre primeiro), maior numero = menos urgente
    int combustivel;
} Aviao;

typedef struct Elemento{
    Aviao aviao;
    struct Elemento *prox;
} Elemento;

typedef struct Fila{
    Elemento *head;
    Elemento *tail;
} Fila;

// ---------- Pouso (prioridade) ----------
Fila* criar_fila_pouso();
int inserir_pouso(Fila* fila, Aviao novo_aviao);
int remover_pouso(Fila* fila, Aviao *removido);
int consultar_proximo_pouso(Fila* fila, Aviao* aviao);
int quantidade_pousos(Fila* fila);
void mostrar_fila_pouso(Fila* fila);
void liberar_fila_pouso(Fila* fila);
int listar_pouso(Fila* fila, Aviao* saida, int max);   // NOVO: para a view

// ---------- Decolagem (FIFO) ----------
Fila* criar_fila_decolagem();
int inserir_decolagem(Fila* fila, Aviao novo_aviao);
int remover_decolagem(Fila* fila, Aviao *removido);
int consultar_proximo_decolagem(Fila* fila, Aviao* aviao);
int quantidade_decolagens(Fila* fila);
void mostrar_fila_decolagem(Fila* fila);
void liberar_fila_decolagem(Fila* fila);
int listar_decolagem(Fila* fila, Aviao* saida, int max); // NOVO: para a view
