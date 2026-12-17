public class EcoDisco {
    final Ruta raiz;
    EcoDisco(Ruta p){raiz=p;}
    // Si una interrupción deja sólo la copia de respaldo, se lee esa versión.
    Ruta puntero(){
        Ruta a=raiz.resolve("ACTUAL");
        return a.existe()?a:raiz.resolve("ANTERIOR");
    }
    Ruta actual()throws Exception{
        if(!puntero().existe())throw new Exception("Primero pulse Cargar");
        String nombre=puntero().leer().trim();
        String[] partes=Texto.separar(nombre,'-');
        if(partes.length!=3||!partes[0].equals("gen"))throw new Exception("Versión inválida");
        Texto.natural(partes[1]);Texto.natural(partes[2]);
        return raiz.resolve(nombre);
    }
    void publicar(Ruta nuevo)throws Exception{
        Ruta tmp=raiz.resolve("siguiente.tmp"),a=raiz.resolve("ACTUAL"),b=raiz.resolve("ANTERIOR");
        try(Disco out=Indice.salida(tmp)){out.write(nuevo.nombre());}
        if(a.existe()){b.borrar();a.renombrar(b);}
        try{tmp.renombrar(a);}
        catch(Exception e){if(b.existe())b.renombrar(a);throw e;}
    }
    // Publicar sólo después de cerrar los archivos y completar los cuatro índices.
    String ejecutar(String orden,int h,String... a)throws Exception{
        return ejecutarVersion(null,orden,h,a);
    }
    synchronized String ejecutarVersion(Ruta version,String orden,int h,String... a)throws Exception{
        try(var bloqueo=raiz.bloquear()){
            long t=System.nanoTime();
            Ruta anterior=puntero().existe()?actual():null;
            if(version!=null && !version.equals(anterior))
                throw new Exception("Los datos cambiaron. Actualiza la consulta antes de continuar.");
            if(orden.equals("buscar")){
                StringBuilder sb=new StringBuilder();
                Motor.buscar(actual(),a[0],a[1],a[2],sb);
                return sb.toString();
            }
            if(orden.equals("estado"))return actual()+"\n"+actual().resolve("repositorio.meta").leer();
            Ruta nuevo=raiz.temporal("gen-");
            boolean publicado=false;
            try{
                switch(orden){
                    case "cargar" -> Motor.cargar(nuevo,Texto.entero(a[0]),h);
                    case "pack" -> Motor.pack(actual(),nuevo,h);
                    case "index","alta","baja","editar" -> {
                        Ruta base=actual();
                        for(int i=0;i<Motor.N;i++)Disco.copiar(Motor.dat(base,i),Motor.dat(nuevo,i));
                        if(!orden.equals("index"))cambiar(nuevo,orden,a);
                    }
                    default -> throw new IllegalArgumentException("Operación desconocida");
                }
                long preparado=System.nanoTime();
                long[] r=Motor.index(nuevo,h);
                long fin=System.nanoTime();
                publicar(nuevo);
                publicado=true;
                String aviso="";
                if(anterior!=null)try{raiz.resolve("ANTERIOR").borrar();anterior.borrar();}catch(Exception ex){aviso="Versión anterior pendiente de limpieza.\n";}
                return aviso+orden+" | "+h+" hilos | preparación o copia: "+(preparado-t)/1000000+
                    " ms | INDEX: "+(fin-preparado)/1000000+" ms\nActivos: "+r[0]+"   Bajas: "+r[1]+"   Datos: "+r[2]+" bytes\n";
            }finally{if(!publicado)nuevo.borrar();}
        }
    }
    static void cambiar(Ruta p,String op,String[] a)throws Exception{
        int i=Motor.codigo(Motor.sitios,a[0]);
        try(var f=new Disco(Motor.dat(p,i),"rw")){
            if(!op.equals("alta")){
                long objetivo=Texto.natural(a[1]);
                // No se admite un desplazamiento que caiga dentro de un registro.
                while(f.getFilePointer()<objetivo && f.getFilePointer()<f.length())Motor.Fila.leer(f);
                if(f.getFilePointer()!=objetivo||objetivo>=f.length()||Motor.Fila.leer(f).baja())
                    throw new Exception("Posición inválida o dada de baja");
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
        String[] s=Texto.separar(linea.trim(),' ');
        String[] a=new String[s.length-1];
        for(int i=1;i<s.length;i++)a[i-1]=s[i];
        return ejecutar(s[0],h,a);
    }
    
    static String unir(String[] a){String r=a[0];for(int i=1;i<a.length;i++)r+=" "+a[i];return r;}
    public static void main(String[] args)throws Exception{
        EcoDisco app=new EcoDisco(new Ruta("repositorio"));
        if(args.length==0)PanelEco.abrir(app);
        else System.out.print(app.comando(unir(args),Texto.entero(System.getProperty("hilos","4"))));
    }
}
