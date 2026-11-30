// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI — hosted process lifecycle tests, COPYING.
import com.termux.app.benchmark.RAFProcessGuard;
public final class RAFProcessGuardSelftest {
    static void RAFcheck(boolean ok){if(!ok)throw new AssertionError();}
    static ProcessBuilder RAFcmd(String s){return new ProcessBuilder("/bin/sh","-c",s);}
    public static void main(String[] args)throws Exception{
        RAFProcessGuard g=new RAFProcessGuard();
        RAFProcessGuard.RAFResult a=g.RAFrun(RAFcmd("printf abc"),16,2000,true);
        RAFcheck(a.exit==0&&a.length==3&&a.bytes[0]==97&&!a.cleanupPending&&a.error==null);
        a=g.RAFrun(RAFcmd("exit 7"),16,2000,true);RAFcheck(a.exit==7&&!a.cleanupPending);
        a=g.RAFrun(RAFcmd("exec sleep 30"),16,50,true);RAFcheck(a.timeout&&!a.cleanupPending&&a.exit!=0);
        a=g.RAFrun(RAFcmd("exec yes RAF"),64,2000,true);RAFcheck(a.truncated&&a.length<=64&&!a.cleanupPending);
        a=g.RAFrun(new ProcessBuilder("/nonexistent-raf-fixture"),16,100,true);RAFcheck(a.error!=null&&!a.cleanupPending);
        Thread.currentThread().interrupt();
        a=g.RAFrun(RAFcmd("exec sleep 30"),16,2000,true);RAFcheck(a.error!=null&&Thread.interrupted()&&!a.cleanupPending);
        a=g.RAFrun(RAFcmd("printf z"),16,2000,true);RAFcheck(a.exit==0&&a.length==1&&a.bytes[0]==122);
        System.out.println("PASS_SCOPED 7/7 hosted lifecycle cases");
    }
}
