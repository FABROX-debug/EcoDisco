import java.io.*;
import java.nio.file.*;
import java.lang.management.ManagementFactory;
import java.util.Locale;

public class Medir {
    static final com.sun.management.OperatingSystemMXBean os=
        (com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean();
    static void borrar(Path p)throws IOException{
        if(Files.isDirectory(p,LinkOption.NOFOLLOW_LINKS))
            try(var dir=Files.newDirectoryStream(p)){for(Path f:dir)borrar(f);}
        Files.deleteIfExists(p);
    }
    static void comparar(Path a,Path b)throws IOException{
        try(var ds=Files.newDirectoryStream(a)){
            for(Path f:ds)if(Files.mismatch(f,b.resolve(f.getFileName()))!=-1)
                throw new IOException("Diferencia en "+f);
        }
    }
    static long bytes(Path p)throws IOException{
        long n=0;for(int i=0;i<Motor.N;i++)n+=Files.size(Motor.dat(p,i));return n;
    }
    static void medir(PrintWriter out,int n,int rep,int h,String op,Cola.Trabajo tarea)throws Exception{
        long cpu=os.getProcessCpuTime(),inicio=System.nanoTime();
        tarea.ejecutar();
        long dur=System.nanoTime()-inicio,usado=os.getProcessCpuTime()-cpu;
        long heap=ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
        out.printf(Locale.ROOT,"%d,%d,%d,%s,%.3f,%.2f,%.2f%n",n,rep,h,op,dur/1e6,
            100.0*usado/dur/os.getAvailableProcessors(),heap/1048576.0);
        out.flush();
    }
    public static void main(String[] args)throws Exception{
        Path raiz=Files.createTempDirectory(Path.of("."),"ensayo-");
        Path resultados=Files.createDirectories(Path.of("mediciones"));
        try(var out=new PrintWriter(Files.newBufferedWriter(resultados.resolve("tiempos.csv")));
            var resumen=new PrintWriter(Files.newBufferedWriter(resultados.resolve("espacio.csv")))){
            out.println("registros,repeticion,hilos,operacion,ms,cpu_proceso_pct,heap_final_MiB");
            resumen.println("registros,activos,bajas,bytes_antes,bytes_despues");
            Path base=raiz.resolve("base"),ref=raiz.resolve("ref"),test=raiz.resolve("test");
            Motor.cargar(base,100000,4);Motor.index(base,4);Motor.pack(base,test,4);borrar(test);
            for(int n:new int[]{100000,1000000,2524608}){
                Motor.cargar(base,n,4);
                long[] a=Motor.index(base,1);
                Motor.pack(base,ref,1);long[] b=Motor.index(ref,1);
                if(b[0]!=a[0]||b[1]!=0||a[0]+a[1]!=n)throw new AssertionError();
                resumen.println(n+","+a[0]+","+a[1]+","+a[2]+","+b[2]);resumen.flush();
                Path control=raiz.resolve("control");
                Files.createDirectories(control);
                try(var dir=Files.newDirectoryStream(base,"*.idx")){
                    for(Path f:dir)Files.copy(f,control.resolve(f.getFileName()),StandardCopyOption.REPLACE_EXISTING);
                }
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
