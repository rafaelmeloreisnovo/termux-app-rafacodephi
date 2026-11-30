// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI / RAFAELIA — biblioteca RAFMatrix, contribuição nova sob direção do projeto.
// Proveniência: implementação original desta contribuição; sem transcrição de núcleo upstream.
// Licença integral: COPYING na raiz; preservam-se os direitos e avisos existentes.
package com.termux.app.rafmatrix; // Namespace especializado; nenhuma importação.
public final class RAFMatrixABI { // Contrato de palavras de 32 bits, sem objetos no hot path.
    private RAFMatrixABI() {} // Impede instância de utilitário.
    public static final int RAF_VERSION = 0x00010000; // ABI v1.0.
    public static final int RAF_WIDTH = 0x08; // Oito campos por linha de instrução.
    public static final int RAF_MAX_ROWS = 0x2A; // Até 42 instruções por programa.
    public static final int RAF_MAX_DIM = 0x100; // Limite por dimensão.
    public static final int RAF_MAX_ARENA = 0x100000; // Palavras, não bytes.
    public static final long RAF_MAX_WORK = 0x1000000L; // Limite de trabalho por chamada.
    public static final int RAF_COPY = 0x01; // Cópia explícita.
    public static final int RAF_XOR = 0x02; // XOR por elemento.
    public static final int RAF_ADD = 0x03; // Soma módulo 2^32.
    public static final int RAF_QMUL = 0x04; // Produto Q16.16 assinado.
    public static final int RAF_ROT = 0x05; // Rotação de palavras.
    public static final int RAF_TRANSPOSE = 0x06; // Transposição row-major.
    public static final int RAF_MATMUL = 0x07; // Produto matricial Q16.16.
    public static final int RAF_CRC = 0x08; // CRC32C de palavras em little endian.
    public static final int RAF_OK = 0; // Sucesso da execução, não claim físico.
    public static final int RAF_ERR_ARGUMENT = -1; // Entrada inválida.
    public static final int RAF_ERR_OPCODE = -2; // Instrução não reconhecida.
    public static final int RAF_ERR_RANGE = -3; // Região fora da arena.
    public static final int RAF_ERR_ALIAS = -4; // Saída sobreposta à entrada.
    public static final int RAF_ERR_BUDGET = -5; // Trabalho excede orçamento.
} // Fim do contrato RAFMatrix.
