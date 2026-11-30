// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI — testes sintéticos da biblioteca RAFMatrix; licença COPYING.
import com.termux.app.rafmatrix.*; // Fronteira de teste, não hot path.
public final class RAFMatrixSelftest { // Executável Java sem Android SDK.
    static void RAFcheck(boolean ok) { if (!ok) throw new AssertionError(); } // Falsificador.
    public static void main(String[] args) { // Entrada da JVM hospedada.
        RAFcheck(RAFMatrixFixture.RAFselftest()==0); // Oito operações em sequência.
        RAFcheck(RAFMatrixWord.RAFqmul(-65536,32768)==-32768); // Sinal.
        RAFcheck(RAFMatrixWord.RAFqmul(1,-1)==-1); // Floor.
        RAFcheck(RAFMatrixWord.RAFrotate(0x80000001,1)==3); // Wrap.
        RAFcheck(RAFMatrixWord.RAFrotate(0x80000001,32)==0x80000001); // Shift zero.
        RAFcheck(RAFMatrixWord.RAFselect(RAFMatrixWord.RAFmask(1),9,7)==9); // Máscara.
        RAFcheck(RAFMatrixCRC.RAFcrcWords(new int[]{0x34333231,0x38373635},0,2)==0x6087809A); // CRC32C 12345678.
        int[] a={1,2,3,4,99,99,99,99}; // Arena.
        int[] p={1,0,0,4,1,2,0,0, 99,0,0,6,1,2,0,0}; // Segunda instrução inválida.
        RAFcheck(RAFMatrixEngine.RAFexecute(p,2,a)==RAFMatrixABI.RAF_ERR_OPCODE && a[4]==99); // Sem escrita parcial.
        RAFcheck(RAFMatrixEngine.RAFexecute(new int[]{1,0,0,1,1,2,0,0},1,a)==RAFMatrixABI.RAF_ERR_ALIAS); // Alias.
        RAFcheck(RAFMatrixEngine.RAFexecute(new int[]{1,Integer.MAX_VALUE,0,4,1,2,0,0},1,a)==RAFMatrixABI.RAF_ERR_RANGE); // Overflow.
        RAFcheck(RAFMatrixEngine.RAFexecute(new int[]{1,0,0,4,0,2,0,0},1,a)==RAFMatrixABI.RAF_ERR_RANGE); // Zero.
        RAFcheck(RAFMatrixEngine.RAFexecute(new int[]{1,0,0,4,1,2,1,0},1,a)==RAFMatrixABI.RAF_ERR_ARGUMENT); // Reservado.
        RAFcheck(RAFMatrixEngine.RAFexecute(new int[]{1,0,1,4,1,2,0,0},1,a)==RAFMatrixABI.RAF_ERR_ARGUMENT); // Operando reservado.
        RAFcheck(RAFMatrixEngine.RAFexecute(p,1,a)==RAFMatrixABI.RAF_ERR_ARGUMENT); // Forma do programa.
        RAFcheck(RAFMatrixEngine.RAFexecute(a,1,a)==RAFMatrixABI.RAF_ERR_ARGUMENT); // Programa alias.
        int[] b=new int[0x30000]; // Arena para teste de orçamento.
        int[] big={7,0,0x10000,0x20000,256,256,256,0, 7,0,0x10000,0x20000,256,256,256,0}; // Dois matmul.
        RAFcheck(RAFMatrixEngine.RAFexecute(big,2,b)==RAFMatrixABI.RAF_ERR_BUDGET); // Rejeição antecipada.
        System.out.println("PASS_SCOPED 16 checks; fixture 8 opcodes; hosted JVM only"); // Resultado.
    } // Fim.
} // Fim teste.
