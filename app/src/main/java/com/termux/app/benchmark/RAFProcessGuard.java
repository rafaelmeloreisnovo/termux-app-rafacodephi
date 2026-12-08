// SPDX-License-Identifier: GPL-3.0-only
// RAFCODEPHI — RAFProcessGuard: authorial lifecycle control, COPYING.
// Platform boundary: Java Process/Thread are OS adapters, not computational L0.
package com.termux.app.benchmark;
import java.io.InputStream;
public final class RAFProcessGuard {
    private Process held; // Direct child, never an arbitrary PID.
    private Thread drain, stop, force; // At most one of each per admitted run.
    public static final class RAFResult {
        public int exit=-1; public boolean timeout, truncated, cleanupPending;
        public long observed; public Throwable error; public byte[] bytes; public int length;
    }
    private static final class RAFCapture {
        final byte[] bytes; int used; long observed; volatile boolean flood; volatile Throwable error;
        RAFCapture(int limit){bytes=new byte[limit];} // Boundary-only allocation.
        synchronized void RAFpush(byte[] b,int n){
            observed+=n; int k=n<bytes.length-used?n:bytes.length-used;
            for(int i=0;i<k;i++)bytes[used+i]=b[i]; // Explicit bounded copy.
            used+=k; if(k<n)flood=true; // Backpressure policy: stop workload.
        }
        synchronized void RAFsnapshot(RAFResult r){
            r.bytes=new byte[used]; r.length=used; r.observed=observed;
            for(int i=0;i<used;i++)r.bytes[i]=bytes[i]; // No shared mutable output.
            r.truncated|=flood;
        }
    }
    private static boolean RAFalive(Thread t){return t!=null&&t.isAlive();}
    private static boolean RAFexited(Process p){
        if(p==null)return true;
        try{p.exitValue();return true;}catch(IllegalThreadStateException running){return false;}
    }
    private boolean RAFclean(){return RAFexited(held)&&!RAFalive(drain)&&!RAFalive(stop)&&!RAFalive(force);}
    private static boolean RAFexpired(long start,long millis){return System.nanoTime()-start>=millis*1000000L;}
    private static Thread RAFworker(String name,Runnable body){
        Thread t=new Thread(body,name);t.setDaemon(true);return t; // No unbounded non-daemon reader.
    }
    private boolean RAFwait(long ms){
        long begin=System.nanoTime(); boolean interrupted=false;
        while(!RAFclean()&&!RAFexpired(begin,ms)){
            try{Thread.sleep(10);}catch(InterruptedException e){interrupted=true;}
        }
        if(interrupted)Thread.currentThread().interrupt(); // Preserve caller signal.
        return RAFclean();
    }
    public synchronized RAFResult RAFrun(ProcessBuilder builder,int limit,long timeoutMs,boolean forceAllowed){
        if(builder==null||limit<1||limit>0x100000||timeoutMs<1||timeoutMs>120000)
            throw new IllegalArgumentException("RAF envelope"); // Explicit bounded admission.
        RAFResult r=new RAFResult(); RAFCapture c=new RAFCapture(limit);
        if(!RAFclean()){
            r.cleanupPending=true;r.error=new IllegalStateException("RAF_CHILD_QUARANTINE");
            c.RAFsnapshot(r);return r; // No next trial while prior resources remain.
        }
        held=null;drain=null;stop=null;force=null;
        boolean interrupted=false;
        long begin=System.nanoTime();
        try{
            held=builder.redirectErrorStream(true).start();
            final Process child=held;
            drain=RAFworker("raf-pa-drain",()->{
                try(InputStream in=child.getInputStream()){
                    byte[] scratch=new byte[1024];int zeros=0;
                    for(;;){
                        int n=in.read(scratch);if(n<0)break;
                        if(n==0){if(++zeros>=16)throw new IllegalStateException("RAF_ZERO_READ");continue;}
                        zeros=0;c.RAFpush(scratch,n);if(c.flood)break;
                    }
                }catch(Exception e){c.error=e;}
            });
            drain.start();
            child.getOutputStream().close(); // No input protocol: deliver EOF.
            while(!RAFexited(child)&&!c.flood&&c.error==null&&!RAFexpired(begin,timeoutMs))
                Thread.sleep(10); // Bounded poll; no busy spin.
            if(RAFexited(child))r.exit=child.exitValue();
            else if(!c.flood&&c.error==null)r.timeout=true;
            if(!r.timeout&&!c.flood&&c.error==null&&RAFexited(child))RAFwait(2000);
            if(Thread.currentThread().isInterrupted())throw new InterruptedException();
        }catch(InterruptedException e){interrupted=true;r.error=e;}
        catch(Exception e){r.error=e;}
        finally{
            if(Thread.interrupted())interrupted=true;
            if(held!=null&&!RAFclean()){
                final Process child=held;
                if(!RAFexited(child)){
                    try{stop=RAFworker("raf-pa-stop",()->{try{child.destroy();}catch(RuntimeException ignored){}});stop.start();}
                    catch(RuntimeException e){r.error=e;}
                    RAFwait(250);
                    if(Thread.interrupted())interrupted=true;
                    if(!RAFexited(child)&&forceAllowed){
                        try{force=RAFworker("raf-pa-force",()->{try{child.destroyForcibly();}catch(RuntimeException ignored){}});force.start();}
                        catch(RuntimeException e){r.error=e;}
                    }
                }
                RAFwait(2000);
                if(Thread.interrupted())interrupted=true;
            }
            r.cleanupPending=!RAFclean();r.truncated=r.cleanupPending||RAFalive(drain);
            if(r.cleanupPending&&r.error==null)r.error=new IllegalStateException("RAF_CHILD_CLEANUP_PENDING");
            if(c.error!=null&&r.error==null)r.error=c.error;
            if(held!=null&&RAFexited(held))r.exit=held.exitValue(); // Observed terminal exit.
            c.RAFsnapshot(r);
            if(interrupted){if(r.error==null)r.error=new InterruptedException();Thread.currentThread().interrupt();}
            if(!r.cleanupPending){held=null;drain=null;stop=null;force=null;}
        }
        return r;
    }
}
