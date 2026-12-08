// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI / RAFAELIA — biblioteca RAFMatrix, contribuição nova sob direção do projeto.
// Proveniência: implementação original desta contribuição; sem transcrição de núcleo upstream.
// Licença integral: COPYING na raiz; preservam-se os direitos e avisos existentes.
package com.termux.app.rafmatrix; // Namespace especializado; nenhuma importação.
public final class RAFMatrixKernels { // Folhas especializadas; pré-validadas pelo orquestrador.
    private RAFMatrixKernels() {} // Sem instância.
    static void RAFcopy(int[] a, int s, int d, int n) { // Regiões não sobrepostas.
        for (int i=0; i<n; i++) a[d+i]=a[s+i]; // Cópia sem arraycopy.
    } // Fim cópia.
    static void RAFxor(int[] a, int s, int t, int d, int n) { // XOR independente.
        for (int i=0; i<n; i++) a[d+i]=a[s+i]^a[t+i]; // Palavra por palavra.
    } // Fim XOR.
    static void RAFadd(int[] a, int s, int t, int d, int n) { // Soma modular.
        for (int i=0; i<n; i++) a[d+i]=a[s+i]+a[t+i]; // Wrap definido por Java.
    } // Fim soma.
    static void RAFqmul(int[] a, int s, int t, int d, int n) { // Produto elemento a elemento.
        for (int i=0; i<n; i++) a[d+i]=RAFMatrixWord.RAFqmul(a[s+i],a[t+i]); // Q16.
    } // Fim produto.
    static void RAFrot(int[] a, int s, int d, int n, int bits) { // Rotação paramétrica.
        for (int i=0; i<n; i++) a[d+i]=RAFMatrixWord.RAFrotate(a[s+i],bits); // Operação autoral.
    } // Fim rotação.
    static void RAFtranspose(int[] a, int s, int d, int r, int c) { // M(r,c) -> M(c,r).
        for (int i=0; i<r; i++) for (int j=0; j<c; j++) a[d+j*r+i]=a[s+i*c+j]; // Row-major.
    } // Fim transposição.
    static void RAFmatmul(int[] a, int s, int t, int d, int r, int c, int k) { // A(r,k) B(k,c).
        for (int i=0; i<r; i++) { // Linha A.
            for (int j=0; j<c; j++) { // Coluna B.
                int sum=0; // Acúmulo modular explícito.
                for (int p=0; p<k; p++) sum+=RAFMatrixWord.RAFqmul(a[s+i*k+p],a[t+p*c+j]); // Q16 por produto.
                a[d+i*c+j]=sum; // Commit de uma célula.
            } // Fim coluna.
        } // Fim linha.
    } // Fim produto matricial.
} // Fim folhas.
