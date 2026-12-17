import java.io.File;
import java.io.RandomAccessFile;

// Único adaptador de disco. La aplicación decide qué bytes leer y cómo ordenarlos.
final class Disco implements AutoCloseable {
    private final RandomAccessFile f;
    private final byte[] bloque;
    private int pos,fin;
    private final boolean salida;
    Disco(Ruta ruta,String modo)throws Exception{
        salida=modo.equals("w");
        bloque=new byte[modo.equals("rw")?4096:65536];
        f=new RandomAccessFile(ruta.toFile(),modo.equals("r")?"r":"rw");
        if(salida)try{f.setLength(0);}catch(Exception e){f.close();throw e;}
    }
    long length()throws Exception{return f.length();}
    long getFilePointer()throws Exception{return f.getFilePointer()-fin+pos;}
    void seek(long p)throws Exception{
        if(salida)flush();
        pos=fin=0;f.seek(p);
    }
    int read()throws Exception{
        if(pos==fin){
            int n=f.read(bloque);
            pos=0;fin=n<0?0:n;
            if(fin==0)return -1;
        }
        return bloque[pos++]&255;
    }
    int readUnsignedByte()throws Exception{
        int v=read();if(v<0)throw new Exception("Registro incompleto");return v;
    }
    int readInt()throws Exception{
        return (readUnsignedByte()<<24)|(readUnsignedByte()<<16)|(readUnsignedByte()<<8)|readUnsignedByte();
    }
    long readLong()throws Exception{return ((long)readInt()<<32)|(readInt()&0xffffffffL);}
    String readLine()throws Exception{
        char[] a=new char[512];int n=0;
        for(;;){
            int b=read();
            if(b<0||b==10)return b<0&&n==0?null:new String(a,0,n);
            if(b!=13){
                if(n==a.length)throw new Exception("Línea demasiado larga");
                a[n++]=(char)b;
            }
        }
    }
    void writeByte(int n)throws Exception{
        if(!salida){
            // Escritura puntual al editar una baja o anexar una fila.
            if(fin!=0)seek(getFilePointer());
            f.write(n);return;
        }
        if(pos==bloque.length)flush();
        bloque[pos++]=(byte)n;
    }
    void writeInt(int n)throws Exception{writeByte(n>>>24);writeByte(n>>>16);writeByte(n>>>8);writeByte(n);}
    void writeLong(long n)throws Exception{writeInt((int)(n>>>32));writeInt((int)n);}
    void write(String s)throws Exception{
        for(int i=0;i<s.length();i++){
            if(s.charAt(i)>127)throw new Exception("Se esperaba texto ASCII");
            writeByte(s.charAt(i));
        }
    }
    void println(String s)throws Exception{write(s);writeByte(10);}
    void flush()throws Exception{if(salida&&pos>0){f.write(bloque,0,pos);pos=0;}}
    public void close()throws Exception{try{flush();}finally{f.close();}}
    static void copiar(Ruta a,Ruta b)throws Exception{
        try(Disco in=new Disco(a,"r");Disco out=new Disco(b,"w")){
            int n;while((n=in.f.read(in.bloque))>0)out.f.write(in.bloque,0,n);
        }
    }
    static boolean iguales(Ruta a,Ruta b)throws Exception{
        if(a.bytes()!=b.bytes())return false;
        try(Disco x=new Disco(a,"r");Disco y=new Disco(b,"r")){
            int v;while((v=x.read())!=-1)if(v!=y.read())return false;
            return y.read()==-1;
        }
    }
}

// Operaciones elementales de directorio separadas de los algoritmos.
final class Ruta {
    private final File archivo;
    Ruta(String nombre){archivo=new File(nombre);}
    Ruta resolve(String hijo){return new Ruta(archivo+"/"+hijo);}
    File toFile(){return archivo;}
    String nombre(){return archivo.getName();}
    public String toString(){return archivo.toString();}
    public boolean equals(Object o){return o instanceof Ruta r && archivo.equals(r.archivo);}
    public int hashCode(){return archivo.hashCode();}
    boolean existe(){return archivo.exists();}
    long bytes()throws Exception{
        if(!archivo.isFile())throw new Exception("Falta el archivo "+this);
        return archivo.length();
    }
    Ruta crear()throws Exception{
        if(!archivo.isDirectory()&&!archivo.mkdirs())throw new Exception("No se pudo crear "+this);
        return this;
    }
    Ruta temporal(String prefijo)throws Exception{
        crear();
        for(int i=0;i<100;i++){
            Ruta r=resolve(prefijo+(System.nanoTime()&Long.MAX_VALUE)+"-"+i);
            if(r.archivo.mkdir())return r;
        }
        throw new Exception("No se pudo crear el directorio temporal");
    }
    String[] nombres()throws Exception{
        String[] a=archivo.list();if(a==null)throw new Exception("No se pudo listar "+this);return a;
    }
    void borrar()throws Exception{
        if(!existe())return;
        if(archivo.isDirectory()){
            for(String s:nombres()){
                Ruta hija=resolve(s);
                if(!hija.archivo.getCanonicalFile().getParentFile().equals(archivo.getCanonicalFile()))
                    throw new Exception("Ruta externa al directorio de trabajo");
                hija.borrar();
            }
        }
        if(!archivo.delete())throw new Exception("No se pudo retirar "+this);
    }
    AutoCloseable bloquear()throws Exception{
        crear();
        Ruta marca=resolve("ocupado.lock");
        if(!marca.archivo.createNewFile())throw new Exception("Repositorio ocupado. Cierre otras instancias.");
        return ()->{if(!marca.archivo.delete())throw new Exception("No se pudo liberar el bloqueo");};
    }
    String leer()throws Exception{
        try(Disco d=new Disco(this,"r")){
            String s="",linea;
            while((linea=d.readLine())!=null)s+=linea+"\n";
            return s;
        }
    }
    String[] lineas()throws Exception{
        String[] a=new String[128];int n=0;
        try(Disco d=new Disco(this,"r")){
            String linea;
            while((linea=d.readLine())!=null){
                if(n==a.length)throw new Exception("Demasiadas líneas en el catálogo o resumen");
                a[n++]=linea;
            }
        }
        String[] r=new String[n];for(int i=0;i<n;i++)r[i]=a[i];return r;
    }
    void renombrar(Ruta dst)throws Exception{
        if(dst.existe()||!archivo.renameTo(dst.archivo))throw new Exception("No se pudo publicar "+dst);
    }
}
