import java.io.*;
import java.nio.file.*;

// Una entrada de 8 bytes: clave con signo y desplazamiento sin signo.
final class Indice {
    static final int BLOQUE=32768;
    final long[] a=new long[BLOQUE], tmp=new long[BLOQUE];
    final Path destino;
    int n,partes;
    Indice(Path p){destino=p;}
    Path parte(int i){return destino.resolveSibling(destino.getFileName()+"."+i+".tmp");}
    void agregar(int clave,long pos)throws IOException{
        if(pos<0 || pos>0xffffffffL) throw new IOException("Partición demasiado grande");
        a[n++]=((long)clave<<32)|pos;
        if(n==BLOQUE) volcar();
    }
    void ordenar(int l,int r){
        if(r-l<2)return;
        int m=(l+r)>>>1;
        ordenar(l,m); ordenar(m,r);
        if(a[m-1]<=a[m]) return;
        int i=l,j=m;
        for(int k=l;k<r;k++) tmp[k]=(i<m && (j==r || a[i]<=a[j]))?a[i++]:a[j++];
        for(int k=l;k<r;k++) a[k]=tmp[k];
    }
    static DataOutputStream salida(Path p)throws IOException{
        return new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(p),65536));
    }
    static DataInputStream entrada(Path p)throws IOException{
        return new DataInputStream(new BufferedInputStream(Files.newInputStream(p),65536));
    }
    void volcar()throws IOException{
        if(n==0)return;
        ordenar(0,n);
        try(var out=salida(parte(partes++))){
            for(int i=0;i<n;i++)out.writeLong(a[i]);
        }
        n=0;
    }
    // Mezcla externa. La fuente completa genera hasta siete tramos por índice.
    void terminar()throws IOException{
        volcar();
        DataInputStream[] in=new DataInputStream[partes];
        long[] cabeza=new long[partes], quedan=new long[partes];
        try(var out=salida(destino)){
            for(int i=0;i<partes;i++){
                in[i]=entrada(parte(i));
                quedan[i]=Files.size(parte(i))/8;
                cabeza[i]=in[i].readLong();
            }
            while(true){
                int min=-1;
                for(int i=0;i<partes;i++)
                    if(quedan[i]>0 && (min<0 || cabeza[i]<cabeza[min]))min=i;
                if(min<0)break;
                out.writeLong(cabeza[min]);
                if(--quedan[min]>0)cabeza[min]=in[min].readLong();
            }
        } finally {
            for(var f:in)if(f!=null)f.close();
        }
        for(int i=0;i<partes;i++) Files.delete(parte(i));
    }
    static long limite(RandomAccessFile f,long clave)throws IOException{
        long l=0,r=f.length()/8;
        while(l<r){
            long m=(l+r)>>>1;
            f.seek(8*m);
            if(f.readInt()<clave) l=m+1; else r=m;
        }
        return l;
    }
}
