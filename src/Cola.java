// Monitor acotado. Cerrar permite drenar la cola y terminar sin sondeo.
final class Cola {
    interface Trabajo { void ejecutar() throws Exception; }
    private final Trabajo[] anillo = new Trabajo[4];
    private int ini, usados;
    private boolean cerrada;
    private Throwable fallo;

    synchronized void poner(Trabajo t) throws InterruptedException {
        while (usados == anillo.length && !cerrada) wait();
        if (cerrada) return;
        anillo[(ini+usados++)%anillo.length]=t;
        notifyAll();
    }
    synchronized Trabajo sacar() throws InterruptedException {
        while (usados==0 && !cerrada) wait();
        if (usados==0 || fallo!=null) return null;
        Trabajo t=anillo[ini];
        anillo[ini]=null;
        ini=(ini+1)%anillo.length;
        usados--;
        notifyAll();
        return t;
    }
    synchronized void cerrar(Throwable e) {
        if (fallo==null) fallo=e;
        cerrada=true;
        notifyAll();
    }
    interface Accion { void ejecutar(int estacion) throws Exception; }
    static void procesar(int n, int total, Accion accion) throws Exception {
        if(n<1 || n>12) throw new IllegalArgumentException("Use entre 1 y 12 hilos");
        Cola c=new Cola();
        Thread[] h=new Thread[n];
        for(int i=0;i<n;i++){
            h[i]=new Thread(()->{
                try {
                    Trabajo t;
                    while((t=c.sacar())!=null) t.ejecutar();
                } catch(Throwable e){c.cerrar(e);}
            },"estacion-"+i);
            h[i].start();
        }
        try {
            for(int i=0;i<total;i++){
                int id=i;
                c.poner(()->accion.ejecutar(id));
            }
        } catch(InterruptedException e){c.cerrar(e);}
        finally {c.cerrar(null);}
        for(Thread t:h) while(t.isAlive()) {
            try {t.join();} catch(InterruptedException e){c.cerrar(e);}
        }
        if(c.fallo!=null) throw new Exception("Falló una tarea",c.fallo);
    }
}
