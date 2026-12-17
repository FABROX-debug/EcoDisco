public class Medir {
    static void borrar(Ruta r)throws Exception{r.borrar();}
    static void comparar(Ruta a,Ruta b)throws Exception{
        for(String nombre:a.nombres())
            if(!Disco.iguales(a.resolve(nombre),b.resolve(nombre)))throw new Exception("Diferencia en "+nombre);
    }
    static long bytes(Ruta p)throws Exception{
        long n=0;for(int i=0;i<Motor.N;i++)n+=Motor.dat(p,i).bytes();return n;
    }
    static void medir(Disco out,int n,int rep,int h,String op,Cola.Trabajo tarea)throws Exception{
        long inicio=System.nanoTime();
        tarea.ejecutar();
        long dur=System.nanoTime()-inicio;
        out.println(n+","+rep+","+h+","+op+","+Texto.fijo(dur/1e6,3));
        out.flush();
    }
    public static void main(String[] args)throws Exception{
        Ruta raiz=new Ruta(".").temporal("ensayo-");
        Ruta resultados=new Ruta("mediciones").crear();
        try(var out=Indice.salida(resultados.resolve("tiempos.csv"));
            var resumen=Indice.salida(resultados.resolve("espacio.csv"))){
            out.println("registros,repeticion,hilos,operacion,ms");
            resumen.println("registros,activos,bajas,bytes_antes,bytes_despues");
            Ruta base=raiz.resolve("base"),ref=raiz.resolve("ref"),test=raiz.resolve("test");
            Motor.cargar(base,100000,4);Motor.index(base,4);Motor.pack(base,test,4);borrar(test);
            for(int n:new int[]{100000,1000000,2524608}){
                Motor.cargar(base,n,4);
                long[] a=Motor.index(base,1);
                Motor.pack(base,ref,1);long[] b=Motor.index(ref,1);
                if(b[0]!=a[0]||b[1]!=0||a[0]+a[1]!=n)throw new AssertionError();
                resumen.println(n+","+a[0]+","+a[1]+","+a[2]+","+b[2]);resumen.flush();
                Ruta control=raiz.resolve("control");
                control.crear();
                for(String f:base.nombres())if(f.endsWith(".idx"))
                    Disco.copiar(base.resolve(f),control.resolve(f));
                for(int rep=1;rep<=3;rep++)for(int j=0;j<4;j++){
                    int h=1<<((j+rep-1)%4);
                    medir(out,n,rep,h,"INDEX",()->Motor.index(base,h));
                    comparar(control,base);
                    medir(out,n,rep,h,"PACK",()->Motor.pack(base,test,h));
                    medir(out,n,rep,h,"REINDEX",()->Motor.index(test,h));
                    comparar(ref,test);borrar(test);
                    System.out.println("OK "+n+" / "+rep+" / "+h);
                }
            }
        } finally {borrar(raiz);}
    }
}
