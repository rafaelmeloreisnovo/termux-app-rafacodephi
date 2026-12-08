// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI / RAFAELIA — biblioteca RAFMatrix, contribuição nova sob direção do projeto.
// Proveniência: implementação original desta contribuição; sem transcrição de núcleo upstream.
// Licença integral: COPYING na raiz; preservam-se os direitos e avisos existentes.
package com.termux.app.rafmatrix; // Namespace especializado; nenhuma importação.
public final class RAFMatrixCRC { // Integridade de transporte, não identidade criptográfica.
    private RAFMatrixCRC() {} // Sem instância.
    public static int RAFcrcWords(int[] data, int offset, int count) { // Pré-condição: span válido.
        int crc = 0xFFFFFFFF; // Estado inicial Castagnoli.
        for (int i = 0; i < count; i++) { // Percorre palavras.
            int word = data[offset + i]; // Ordem de bytes explícita.
            for (int j = 0; j < 4; j++) { // Quatro octetos little endian.
                crc ^= word & 0xFF; // Injeta octeto.
                word >>>= 0x08; // Próximo octeto.
                for (int k = 0; k < 8; k++) { // Oito etapas por octeto.
                    crc = (crc >>> 1) ^ (0x82F63B78 & -(crc & 1)); // Polinômio refletido.
                } // Fim etapas.
            } // Fim octetos.
        } // Fim palavras.
        return ~crc; // Finalização.
    } // Fim CRC.
} // Fim integridade.
