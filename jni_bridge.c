// Ponte JNI: liga a classe Java "Aeroporto" as funcoes das filas em C.
// O codigo de aeroporto.c/aeroporto.h NAO e alterado; esta camada so traduz
// tipos (String <-> char[], Aviao C <-> objeto Java Aviao, Fila* <-> long).

#include <jni.h>
#include <stdint.h>
#include "aeroporto.h"

static Fila* fila_de(jlong h) { return (Fila*)(intptr_t)h; }
static jlong handle_de(Fila* f) { return (jlong)(intptr_t)f; }

// Copia uma String Java para um char[] de tamanho 'cap'. 0 se nao couber.
static int copiar(JNIEnv* env, jstring s, char* dest, size_t cap) {
    if (s == NULL) return 0;
    const char* c = (*env)->GetStringUTFChars(env, s, NULL);
    if (c == NULL) return 0;
    int ok = strlen(c) < cap;
    if (ok) strcpy(dest, c);
    (*env)->ReleaseStringUTFChars(env, s, c);
    return ok;
}

static int montar(JNIEnv* env, jstring codigo, jstring modelo,
                  jint prioridade, jint combustivel, Aviao* out) {
    memset(out, 0, sizeof(Aviao));
    if (!copiar(env, codigo, out->codigo, sizeof out->codigo)) return 0;
    if (!copiar(env, modelo, out->modelo, sizeof out->modelo)) return 0;
    out->prioridade = prioridade;
    out->combustivel = combustivel;
    return 1;
}

// Aviao (C) -> objeto Java Aviao(String, String, int, int)
static jobject para_java(JNIEnv* env, jclass cls, jmethodID ctor, const Aviao* a) {
    jstring cod = (*env)->NewStringUTF(env, a->codigo);
    jstring mod = (*env)->NewStringUTF(env, a->modelo);
    jobject o = (*env)->NewObject(env, cls, ctor, cod, mod,
                                  (jint)a->prioridade, (jint)a->combustivel);
    (*env)->DeleteLocalRef(env, cod);
    (*env)->DeleteLocalRef(env, mod);
    return o;
}

static jclass classe_aviao(JNIEnv* env, jmethodID* ctor) {
    jclass cls = (*env)->FindClass(env, "Aviao");
    if (cls == NULL) return NULL;
    *ctor = (*env)->GetMethodID(env, cls, "<init>", "(Ljava/lang/String;Ljava/lang/String;II)V");
    return *ctor == NULL ? NULL : cls;
}

static jobjectArray array_java(JNIEnv* env, const Aviao* v, int n) {
    jmethodID ctor;
    jclass cls = classe_aviao(env, &ctor);
    if (cls == NULL) return NULL;
    jobjectArray arr = (*env)->NewObjectArray(env, n, cls, NULL);
    if (arr == NULL) return NULL;
    for (int i = 0; i < n; i++) {
        jobject o = para_java(env, cls, ctor, &v[i]);
        (*env)->SetObjectArrayElement(env, arr, i, o);
        (*env)->DeleteLocalRef(env, o);
    }
    return arr;
}

static jobject remover_generico(JNIEnv* env, jlong h,
                                int (*remover)(Fila*, Aviao*)) {
    Aviao a;
    if (!remover(fila_de(h), &a)) return NULL;
    jmethodID ctor;
    jclass cls = classe_aviao(env, &ctor);
    return cls == NULL ? NULL : para_java(env, cls, ctor, &a);
}

static jobjectArray listar_generico(JNIEnv* env, jlong h,
                                    int (*quantidade)(Fila*),
                                    int (*listar)(Fila*, Aviao*, int)) {
    Fila* f = fila_de(h);
    int n = quantidade(f);
    Aviao* buf = n > 0 ? (Aviao*)malloc(sizeof(Aviao) * n) : NULL;
    int copiados = (buf != NULL) ? listar(f, buf, n) : 0;
    jobjectArray arr = array_java(env, buf, copiados);
    free(buf);
    return arr;
}

// ---------------- Pouso ----------------

JNIEXPORT jlong JNICALL Java_Aeroporto_criarFilaPouso(JNIEnv* env, jclass c) {
    return handle_de(criar_fila_pouso());
}

JNIEXPORT jboolean JNICALL Java_Aeroporto_inserirPouso(JNIEnv* env, jclass c, jlong h,
        jstring codigo, jstring modelo, jint prioridade, jint combustivel) {
    Aviao a;
    if (!montar(env, codigo, modelo, prioridade, combustivel, &a)) return JNI_FALSE;
    return inserir_pouso(fila_de(h), a) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jobject JNICALL Java_Aeroporto_removerPouso(JNIEnv* env, jclass c, jlong h) {
    return remover_generico(env, h, remover_pouso);
}

JNIEXPORT jint JNICALL Java_Aeroporto_quantidadePousos(JNIEnv* env, jclass c, jlong h) {
    return quantidade_pousos(fila_de(h));
}

JNIEXPORT jobjectArray JNICALL Java_Aeroporto_listarPouso(JNIEnv* env, jclass c, jlong h) {
    return listar_generico(env, h, quantidade_pousos, listar_pouso);
}

JNIEXPORT void JNICALL Java_Aeroporto_liberarFilaPouso(JNIEnv* env, jclass c, jlong h) {
    liberar_fila_pouso(fila_de(h));
}

// ---------------- Decolagem ----------------

JNIEXPORT jlong JNICALL Java_Aeroporto_criarFilaDecolagem(JNIEnv* env, jclass c) {
    return handle_de(criar_fila_decolagem());
}

JNIEXPORT jboolean JNICALL Java_Aeroporto_inserirDecolagem(JNIEnv* env, jclass c, jlong h,
        jstring codigo, jstring modelo, jint prioridade, jint combustivel) {
    Aviao a;
    if (!montar(env, codigo, modelo, prioridade, combustivel, &a)) return JNI_FALSE;
    return inserir_decolagem(fila_de(h), a) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jobject JNICALL Java_Aeroporto_removerDecolagem(JNIEnv* env, jclass c, jlong h) {
    return remover_generico(env, h, remover_decolagem);
}

JNIEXPORT jint JNICALL Java_Aeroporto_quantidadeDecolagens(JNIEnv* env, jclass c, jlong h) {
    return quantidade_decolagens(fila_de(h));
}

JNIEXPORT jobjectArray JNICALL Java_Aeroporto_listarDecolagem(JNIEnv* env, jclass c, jlong h) {
    return listar_generico(env, h, quantidade_decolagens, listar_decolagem);
}

JNIEXPORT void JNICALL Java_Aeroporto_liberarFilaDecolagem(JNIEnv* env, jclass c, jlong h) {
    liberar_fila_decolagem(fila_de(h));
}