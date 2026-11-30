// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI / RAFAELIA — biblioteca RAFMatrix, contribuição nova sob direção do projeto.
// Proveniência: implementação original desta contribuição; sem transcrição de núcleo upstream.
// Licença integral: COPYING na raiz; preservam-se os direitos e avisos existentes.
package com.termux.app.rafmatrix; // Namespace especializado; nenhuma importação.
public final class RAFMatrixWord { // Primitivas autorais; sem métodos de plataforma.
    private RAFMatrixWord() {} // Sem instância.
    public static int RAFqmul(int a, int b) { // Q16 assinado, floor aritmético e wrap de 32 bits.
        return (int)(((long)a * (long)b) >> 0x10); // Intermediário de 64 bits.
    } // Fim Q16.
    public static int RAFrotate(int word, int bits) { // Rotação esquerda módulo 32.
        int n = bits & 0x1F; // Normaliza deslocamento.
        return (word << n) | (word >>> ((-n) & 0x1F)); // Também válido quando n=0.
    } // Fim rotação.
    public static int RAFmask(int bit) { // Expansão de um bit para palavra.
        return -(bit & 0x01); // 0x00000000 ou 0xFFFFFFFF.
    } // Fim máscara.
    public static int RAFselect(int mask, int a, int b) { // Seleção bit a bit.
        return (a & mask) | (b & ~mask); // Não usa chamada externa.
    } // Fim seleção.
} // Fim das primitivas.
