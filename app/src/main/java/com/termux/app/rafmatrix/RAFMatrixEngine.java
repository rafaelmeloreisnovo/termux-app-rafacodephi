// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI / RAFAELIA — biblioteca RAFMatrix, contribuição nova sob direção do projeto.
// Proveniência: implementação original desta contribuição; sem transcrição de núcleo upstream.
// Licença integral: COPYING na raiz; preservam-se os direitos e avisos existentes.
package com.termux.app.rafmatrix; // Namespace especializado; nenhuma importação.
public final class RAFMatrixEngine { // Programa, operandos e resultados como matrizes planas.
    private RAFMatrixEngine() {} // Sem instância.
    public static int RAFexecute(int[] program, int rows, int[] arena) { // Chamador exclusivo; sem mutação concorrente.
        if (program==null || arena==null || program==arena || rows<1 || rows>RAFMatrixABI.RAF_MAX_ROWS
            || program.length!=rows*RAFMatrixABI.RAF_WIDTH || arena.length>RAFMatrixABI.RAF_MAX_ARENA) return RAFMatrixABI.RAF_ERR_ARGUMENT; // Envelope.
        long work=0; // Orçamento acumulado.
        for (int i=0; i<rows; i++) { // Preflight completo antes de qualquer escrita.
            int p=i*RAFMatrixABI.RAF_WIDTH; // Offset da instrução.
            int op=program[p], s=program[p+1], t=program[p+2], d=program[p+3]; // Opcode e regiões.
            int r=program[p+4], c=program[p+5], k=program[p+6], arg=program[p+7]; // Forma e parâmetro.
            if (op<RAFMatrixABI.RAF_COPY || op>RAFMatrixABI.RAF_CRC) return RAFMatrixABI.RAF_ERR_OPCODE; // Allowlist.
            if (!RAFMatrixBounds.RAFdimension(r)||!RAFMatrixBounds.RAFdimension(c)) return RAFMatrixABI.RAF_ERR_RANGE; // Forma.
            int n=r*c, an=n, bn=0, dn=n; // Tamanhos por região.
            if (op==RAFMatrixABI.RAF_MATMUL) { // Produto possui dimensão interna.
                if (!RAFMatrixBounds.RAFdimension(k)) return RAFMatrixABI.RAF_ERR_RANGE; // k.
                an=r*k; bn=k*c; work+=(long)n*k; // Trabalho MAC lógico.
            } else { // Folhas lineares.
                if (k!=0) return RAFMatrixABI.RAF_ERR_ARGUMENT; // Campo reservado.
                if (op==RAFMatrixABI.RAF_XOR||op==RAFMatrixABI.RAF_ADD||op==RAFMatrixABI.RAF_QMUL) bn=n; // Binárias.
                if (op==RAFMatrixABI.RAF_CRC) dn=1; // CRC retorna palavra.
                work+=(op==RAFMatrixABI.RAF_CRC)?(long)n*32:n; // Unidade de orçamento, não instruções físicas.
            } // Fim formas.
            if (op!=RAFMatrixABI.RAF_ROT && arg!=0) return RAFMatrixABI.RAF_ERR_ARGUMENT; // Campo reservado.
            if (bn==0 && t!=0) return RAFMatrixABI.RAF_ERR_ARGUMENT; // Sem segundo operando.
            if (work>RAFMatrixABI.RAF_MAX_WORK) return RAFMatrixABI.RAF_ERR_BUDGET; // Sem exceder orçamento.
            if (!RAFMatrixBounds.RAFspan(arena.length,s,an)||!RAFMatrixBounds.RAFspan(arena.length,d,dn)
                ||(bn!=0&&!RAFMatrixBounds.RAFspan(arena.length,t,bn))) return RAFMatrixABI.RAF_ERR_RANGE; // Spans.
            if (RAFMatrixBounds.RAFoverlap(s,an,d,dn)||(bn!=0&&RAFMatrixBounds.RAFoverlap(t,bn,d,dn))) return RAFMatrixABI.RAF_ERR_ALIAS; // Sem alias de escrita.
        } // Preflight fechado.
        for (int i=0; i<rows; i++) { // Execução ordenada; saídas podem alimentar instruções seguintes.
            int p=i*RAFMatrixABI.RAF_WIDTH; // Linha.
            int op=program[p],s=program[p+1],t=program[p+2],d=program[p+3]; // Regiões.
            int r=program[p+4],c=program[p+5],n=r*c; // Forma.
            switch(op) { // Dispatch fora das folhas.
                case RAFMatrixABI.RAF_COPY: RAFMatrixKernels.RAFcopy(arena,s,d,n); break; // Cópia.
                case RAFMatrixABI.RAF_XOR: RAFMatrixKernels.RAFxor(arena,s,t,d,n); break; // XOR.
                case RAFMatrixABI.RAF_ADD: RAFMatrixKernels.RAFadd(arena,s,t,d,n); break; // Soma.
                case RAFMatrixABI.RAF_QMUL: RAFMatrixKernels.RAFqmul(arena,s,t,d,n); break; // Q16.
                case RAFMatrixABI.RAF_ROT: RAFMatrixKernels.RAFrot(arena,s,d,n,program[p+7]); break; // Rotação.
                case RAFMatrixABI.RAF_TRANSPOSE: RAFMatrixKernels.RAFtranspose(arena,s,d,r,c); break; // Transposição.
                case RAFMatrixABI.RAF_MATMUL: RAFMatrixKernels.RAFmatmul(arena,s,t,d,r,c,program[p+6]); break; // Matmul.
                case RAFMatrixABI.RAF_CRC: arena[d]=RAFMatrixCRC.RAFcrcWords(arena,s,n); break; // Integridade.
                default: return RAFMatrixABI.RAF_ERR_OPCODE; // Defesa; inalcançável sob exclusividade.
            } // Fim dispatch.
        } // Fim execução.
        return RAFMatrixABI.RAF_OK; // Resultado explícito.
    } // Fim programa.
} // Fim orquestrador.
