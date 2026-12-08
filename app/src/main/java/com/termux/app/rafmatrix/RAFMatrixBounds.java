// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI / RAFAELIA — biblioteca RAFMatrix, contribuição nova sob direção do projeto.
// Proveniência: implementação original desta contribuição; sem transcrição de núcleo upstream.
// Licença integral: COPYING na raiz; preservam-se os direitos e avisos existentes.
package com.termux.app.rafmatrix; // Namespace especializado; nenhuma importação.
public final class RAFMatrixBounds { // Validações cold path, não fazem alocação.
    private RAFMatrixBounds() {} // Sem instância.
    public static boolean RAFdimension(int n) { // Dimensões positivas e limitadas.
        return n > 0 && n <= RAFMatrixABI.RAF_MAX_DIM; // Protege produtos de dimensões.
    } // Fim dimensão.
    public static boolean RAFspan(int cap, int off, int count) { // Intervalo semiaberto.
        return off >= 0 && count > 0 && off <= cap && count <= cap - off; // Sem soma com overflow.
    } // Fim intervalo.
    public static boolean RAFoverlap(int a, int an, int b, int bn) { // Após RAFspan.
        return a < b + bn && b < a + an; // Soma limitada pelo tamanho validado.
    } // Fim alias.
} // Fim limites.
