// Una entrada de 8 bytes: clave con signo y desplazamiento sin signo.
final class Indice {
    static final int BLOQUE=32768;
    final long[] a=new long[BLOQUE], tmp=new long[BLOQUE];
    final Ruta destino;
    int n,partes;
    Indice(Ruta p){destino=p;}
    Ruta parte(int i){return new Ruta(destino+"."+i+".tmp");}
    void agregar(int clave,long pos)throws Exception{
        if(pos<0 || pos>0xffffffffL) throw new Exception("Partición demasiado grande");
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
    static Disco salida(Ruta p)throws Exception{return new Disco(p,"w");}
    static Disco entrada(Ruta p)throws Exception{return new Disco(p,"r");}
    void volcar()throws Exception{
        if(n==0)return;
        ordenar(0,n);
        try(var out=salida(parte(partes++))){
            for(int i=0;i<n;i++)out.writeLong(a[i]);
        }
        n=0;
    }
    // Mezcla externa. La fuente completa genera hasta siete tramos por índice.
    void terminar()throws Exception{
        volcar();
        Disco[] in=new Disco[partes];
        long[] cabeza=new long[partes], quedan=new long[partes];
        try(var out=salida(destino)){
            for(int i=0;i<partes;i++){
                in[i]=entrada(parte(i));
                quedan[i]=parte(i).bytes()/8;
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
        for(int i=0;i<partes;i++) parte(i).borrar();
    }
    static long limite(Disco f,long clave)throws Exception{
        long l=0,r=f.length()/8;
        while(l<r){
            long m=(l+r)>>>1;
            f.seek(8*m);
            if(f.readInt()<clave) l=m+1; else r=m;
        }
        return l;
    }
}
