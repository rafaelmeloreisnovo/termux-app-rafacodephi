// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI / RAFAELIA — biblioteca RAFMatrix, contribuição nova sob direção do projeto.
// Proveniência: implementação original desta contribuição; sem transcrição de núcleo upstream.
// Licença integral: COPYING na raiz; preservam-se os direitos e avisos existentes.
package com.termux.app.rafmatrix; // Namespace especializado; nenhuma importação.
public final class RAFMatrixFixture { // Fixture sintética; alocação só na fronteira de teste.
    private RAFMatrixFixture() {} // Sem instância.
    public static int RAFselftest() { // Um pipeline de oito operações.
        int[] a=new int[64]; // Arena de teste, fora do núcleo.
        a[0]=0x10000; a[1]=0x20000; a[2]=0x30000; a[3]=0x40000; // A.
        a[4]=0x10000; a[5]=0; a[6]=0; a[7]=0x10000; // Identidade Q16.
        int[] p={1,0,0,8,2,2,0,0, 2,8,4,12,2,2,0,0, 3,8,4,16,2,2,0,0,
            4,8,4,20,2,2,0,0, 5,8,0,24,2,2,0,1, 6,8,0,28,2,2,0,0,
            7,8,4,32,2,2,2,0, 8,32,0,36,2,2,0,0}; // Matriz de instruções 8×8.
        if(RAFMatrixEngine.RAFexecute(p,8,a)!=0) return -1; // Execução.
        for(int i=0;i<4;i++) { // Verificação diferencial de resultados conhecidos.
            if(a[8+i]!=a[i] || a[12+i]!=(a[i]^a[4+i]) || a[16+i]!=a[i]+a[4+i]
                || a[24+i]!=(a[i]<<1) || a[32+i]!=a[i]) return -2; // Cópia, XOR, soma, rotação, matmul.
        } // Fim validação.
        if(a[20]!=a[0]||a[21]!=0||a[22]!=0||a[23]!=a[3]) return -3; // Q16.
        if(a[28]!=a[0]||a[29]!=a[2]||a[30]!=a[1]||a[31]!=a[3]) return -4; // Transposição.
        if(a[36]!=RAFMatrixCRC.RAFcrcWords(a,0,4)) return -5; // CRC pipeline.
        return 0; // Escopo sintético, não benchmark.
    } // Fim fixture.
} // Fim teste local.
