#include <ctype.h>
#include "aeroporto.h"

// ---------------------------------------
// Trava contra codigo repetido na mesma fila (ignora maiusculas/minusculas)
// ---------------------------------------

static int codigo_igual(const char* a, const char* b){
    while (*a != '\0' && *b != '\0'){
        if (toupper((unsigned char)*a) != toupper((unsigned char)*b)) return 0;
        a++;
        b++;
    }
    return *a == *b;
}

static int codigo_na_fila(Fila* fila, const char* codigo){
    for (Elemento* aux = fila->head; aux != NULL; aux = aux->prox){
        if (codigo_igual(aux->aviao.codigo, codigo)) return 1;
    }
    return 0;
}

// ---------------------------------------
// Fila de Prioridade (Pouso)
// ---------------------------------------

Fila* criar_fila_pouso() {
    Fila* fila = (Fila*) malloc(sizeof(Fila));
    if (fila == NULL) return NULL;
    fila->head = NULL;
    fila->tail = NULL;
    return fila;
}

int inserir_pouso(Fila* fila, Aviao novo_aviao){
    if (fila == NULL) return 0;

    if (novo_aviao.codigo[0] == '\0' ||
        novo_aviao.modelo[0] == '\0' ||      
        novo_aviao.prioridade < 1 ||
        novo_aviao.combustivel < 0){
        return 0;
    }
    if (codigo_na_fila(fila, novo_aviao.codigo)) return 0;   // codigo repetido

    Elemento* no = (Elemento*) malloc(sizeof(Elemento));
    if (no == NULL) return 0;

    no->aviao = novo_aviao;                  
    no->prox = NULL;                         

    if (fila->head == NULL) {
        fila->head = no;
        fila->tail = no;
    }
    else if (novo_aviao.prioridade < fila->head->aviao.prioridade){
        no->prox = fila->head;
        fila->head = no;
    }
    else {
        Elemento* aux = fila->head;
        while (aux->prox != NULL && aux->prox->aviao.prioridade <= novo_aviao.prioridade){
            aux = aux->prox;
        }
        no->prox = aux->prox;
        aux->prox = no;
    }

    if (no->prox == NULL) {
        fila->tail = no;
    }
    return 1;
}

int remover_pouso(Fila* fila, Aviao* removido){
    if (fila == NULL || fila->head == NULL || removido == NULL) return 0;

    Elemento* aux = fila->head;
    *removido = aux->aviao;
    fila->head = aux->prox;
    if (fila->head == NULL) fila->tail = NULL;
    free(aux);
    return 1;
}

int consultar_proximo_pouso(Fila* fila, Aviao* aviao){ 
    if (fila == NULL || fila->head == NULL || aviao == NULL) return 0;
    *aviao = fila->head->aviao;
    return 1;
}

int quantidade_pousos(Fila *fila){                       
    if (fila == NULL) return 0;
    int quantidade = 0;
    Elemento* aux = fila->head;
    while (aux != NULL){
        quantidade++;
        aux = aux->prox;
    }
    return quantidade;
}

void mostrar_fila_pouso(Fila* fila){
    if (fila == NULL || fila->head == NULL){
        printf("Fila de pouso vazia.\n");
        return;
    }

    Elemento* aux = fila->head;
    int pos = 1;
    printf("\n=== LISTA DE POUSO ===\n");
    while (aux != NULL){
        printf("\nPosicao: %d\n", pos);
        printf("Codigo de identificacao: %s\n", aux->aviao.codigo);
        printf("Aviao: %s\n", aux->aviao.modelo);
        printf("Prioridade: %d\n", aux->aviao.prioridade);   
        printf("Combustivel: %d\n", aux->aviao.combustivel);  
        printf("------------------------------------------\n");
        aux = aux->prox;
        pos++;
    }
}

void liberar_fila_pouso(Fila* fila){
    if (fila == NULL) return;
    Elemento* aux = fila->head;
    while (aux != NULL){
        Elemento* proximo = aux->prox;
        free(aux);
        aux = proximo;
    }
    free(fila);         
}

// Copia ate 'max' avioes (em ordem) para o array 'saida'. Retorna quantos copiou.
int listar_pouso(Fila* fila, Aviao* saida, int max){
    if (fila == NULL || saida == NULL) return 0;
    int n = 0;
    for (Elemento* aux = fila->head; aux != NULL && n < max; aux = aux->prox){
        saida[n++] = aux->aviao;
    }
    return n;
}

// ---------------------------------------
// Fila FIFO (Decolagem)
// ---------------------------------------

Fila* criar_fila_decolagem(){
    Fila* fila = (Fila*) malloc(sizeof(Fila));
    if (fila == NULL) return NULL;
    fila->head = NULL;
    fila->tail = NULL;
    return fila;
}

int inserir_decolagem(Fila* fila, Aviao novo_aviao){
    if (fila == NULL || novo_aviao.codigo[0] == '\0') return 0;
    if (codigo_na_fila(fila, novo_aviao.codigo)) return 0;   // codigo repetido

    Elemento* no = (Elemento*) malloc(sizeof(Elemento));
    if (no == NULL) return 0;

    no->aviao = novo_aviao;
    no->prox = NULL;

    if (fila->head == NULL){
        fila->head = no;
        fila->tail = no;
    }
    else{
        fila->tail->prox = no; 
        fila->tail = no;
    }
    return 1;
}

int remover_decolagem(Fila* fila, Aviao* removido){
    if (fila == NULL || fila->head == NULL || removido == NULL) return 0;

    Elemento* aux = fila->head;
    *removido = aux->aviao;
    fila->head = aux->prox;
    if (fila->head == NULL) fila->tail = NULL;
    free(aux);
    return 1;
}

int consultar_proximo_decolagem(Fila* fila, Aviao* aviao){
    if (fila == NULL || fila->head == NULL || aviao == NULL) return 0;
    *aviao = fila->head->aviao;
    return 1;
}

int quantidade_decolagens(Fila* fila){
    if (fila == NULL) return 0;
    int quantidade = 0;
    Elemento* aux = fila->head;
    while (aux != NULL){
        quantidade++;
        aux = aux->prox;
    }
    return quantidade;
}

void mostrar_fila_decolagem(Fila* fila){
    if (fila == NULL || fila->head == NULL){
        printf("Fila de decolagem esta vazia.\n");
        return;
    }

    Elemento* aux = fila->head;
    int pos = 1;
    printf("\n=== LISTA DE DECOLAGEM ===\n");
    while (aux != NULL){
        printf("\nPosicao: %d\n", pos);
        printf("Codigo de identificacao: %s\n", aux->aviao.codigo);
        printf("------------------------------------------\n");
        aux = aux->prox;
        pos++;
    }
}

void liberar_fila_decolagem(Fila* fila){
    if (fila == NULL) return;
    Elemento* aux = fila->head;
    while (aux != NULL){
        Elemento* proximo = aux->prox;
        free(aux);
        aux = proximo;
    }
    free(fila);
}

int listar_decolagem(Fila* fila, Aviao* saida, int max){
    if (fila == NULL || saida == NULL) return 0;
    int n = 0;
    for (Elemento* aux = fila->head; aux != NULL && n < max; aux = aux->prox){
        saida[n++] = aux->aviao;
    }
    return n;
}
