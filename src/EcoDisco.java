import java.io.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.awt.*;
import javax.swing.*;

public class EcoDisco {
    final Path raiz;
    EcoDisco(Path p){raiz=p;}
    Path actual()throws IOException{
        Path puntero=raiz.resolve("ACTUAL");
        if(!Files.exists(puntero))throw new IOException("Primero pulse Cargar");
        String nombre=Files.readString(puntero);
        if(!nombre.matches("gen-[0-9]+"))throw new IOException("Versión desconocida");
        return raiz.resolve(nombre);
    }
    // Publicar sólo después de cerrar los archivos y completar los cuatro índices.
    String ejecutar(String orden,int h,String... a)throws Exception{
        return ejecutarVersion(null,orden,h,a);
    }
    synchronized String ejecutarVersion(Path version,String orden,int h,String... a)throws Exception{
        Files.createDirectories(raiz);
        try(var canal=FileChannel.open(raiz.resolve("control.lock"),StandardOpenOption.WRITE,StandardOpenOption.CREATE);
            var bloqueo=canal.tryLock()){
            if(bloqueo==null)throw new IOException("Repositorio ocupado");
            long t=System.nanoTime();
            Path anterior=Files.exists(raiz.resolve("ACTUAL"))?actual():null;
            if(version!=null && !version.equals(anterior))
                throw new IOException("Los datos cambiaron. Actualiza la consulta antes de continuar.");
            if(orden.equals("buscar")){
                StringBuilder sb=new StringBuilder();
                Motor.buscar(actual(),a[0],a[1],a[2],sb);
                return sb.toString();
            }
            if(orden.equals("estado"))return actual()+"\n"+Files.readString(actual().resolve("repositorio.meta"));
            Path nuevo=Files.createTempDirectory(raiz,"gen-");
            boolean publicado=false;
            try{
                switch(orden){
                    case "cargar" -> Motor.cargar(nuevo,Integer.parseInt(a[0]),h);
                    case "pack" -> Motor.pack(actual(),nuevo,h);
                    case "index","alta","baja","editar" -> {
                        Path base=actual();
                        for(int i=0;i<Motor.N;i++)Files.copy(Motor.dat(base,i),Motor.dat(nuevo,i));
                        if(!orden.equals("index"))cambiar(nuevo,orden,a);
                    }
                    default -> throw new IllegalArgumentException("Operación desconocida");
                }
                long preparado=System.nanoTime();
                long[] r=Motor.index(nuevo,h);
                long fin=System.nanoTime();
                Path temp=raiz.resolve("siguiente.tmp");
                Files.writeString(temp,nuevo.getFileName().toString());
                Files.move(temp,raiz.resolve("ACTUAL"),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                publicado=true;
                String aviso="";
                if(anterior!=null)try{Medir.borrar(anterior);}catch(IOException ex){aviso="Versión anterior pendiente de limpieza.\n";}
                return aviso+orden+" | "+h+" hilos | preparación o copia: "+(preparado-t)/1000000+
                    " ms | INDEX: "+(fin-preparado)/1000000+" ms\nActivos: "+r[0]+"   Bajas: "+r[1]+"   Datos: "+r[2]+" bytes\n";
            }finally{if(!publicado)Medir.borrar(nuevo);}
        }
    }
    static void cambiar(Path p,String op,String[] a)throws Exception{
        int i=Motor.codigo(Motor.sitios,a[0]);
        try(var f=new RandomAccessFile(Motor.dat(p,i).toFile(),"rw")){
            if(!op.equals("alta")){
                long objetivo=Long.parseLong(a[1]);
                // No se admite un desplazamiento que caiga dentro de un registro.
                while(f.getFilePointer()<objetivo && f.getFilePointer()<f.length())Motor.Fila.leer(f);
                if(f.getFilePointer()!=objetivo||objetivo>=f.length()||Motor.Fila.leer(f).baja())
                    throw new IOException("Posición inválida o dada de baja");
                f.seek(objetivo);f.writeByte(1);
            }
            if(!op.equals("baja")){
                int k=op.equals("alta")?1:2;
                Motor.Fila r=new Motor.Fila(false,Motor.clave(0,a[k]),Motor.clave(1,a[k+1]),
                    Motor.clave(2,a[k+2]),Motor.clave(3,a[k+3]),a[k+3]);
                f.seek(f.length());r.escribir(f);
            }
        }
    }
    static final String ayuda="cargar 2524608 | estado | index | pack | buscar * fecha 20130301\n"+
        "alta Dongsi 20170301 8 PM10 12.5 | baja Dongsi 0 | editar Dongsi 0 20170301 8 PM10 9";
    String comando(String linea,int h)throws Exception{
        String[] s=linea.trim().split("\\s+");
        String[] a=new String[s.length-1];
        for(int i=1;i<s.length;i++)a[i-1]=s[i];
        return ejecutar(s[0],h,a);
    }
    void ventana(){ new PanelEco(this).mostrar(); }
    public static void main(String[] args)throws Exception{
        EcoDisco app=new EcoDisco(Path.of("repositorio"));
        if(args.length==0)SwingUtilities.invokeLater(app::ventana);
        else System.out.print(app.comando(String.join(" ",args),Integer.getInteger("hilos",4)));
    }
}
