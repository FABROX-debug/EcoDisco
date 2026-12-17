final class Motor {
    static final String[] sitios={"Aotizhongxin","Changping","Dingling","Dongsi","Guanyuan","Gucheng","Huairou","Nongzhanguan","Shunyi","Tiantan","Wanliu","Wanshouxigong"};
    static final String[] tipos={"PM2.5","PM10","SO2","NO2","CO","O3"};
    static final String[] campos={"fecha","hora","tipo","valor"};
    static final int N=sitios.length;
    static Ruta dat(Ruta p,int i){return p.resolve(sitios[i]+".dat");}
    static Ruta idx(Ruta p,int i,int k){return p.resolve(sitios[i]+"."+campos[k]+".idx");}
    static int codigo(String[] lista,String s){
        for(int i=0;i<lista.length;i++)if(lista[i].equalsIgnoreCase(s))return i;
        throw new IllegalArgumentException("Nombre desconocido: "+s);
    }
    static int decimal(String s){return Texto.decimal(s);}
    static int clave(int k,String s){
        if(k==2)return codigo(tipos,s);
        if(k==3)return decimal(s);
        int v=Texto.entero(s);
        if(k==0)Texto.fecha(s);
        if(k==1 && (v<0||v>23))throw new IllegalArgumentException("Hora de 0 a 23");
        return v;
    }
    // Estado, longitud de carga útil, fecha, hora, tipo, valor y texto UTF-8.
    record Fila(boolean baja,int dia,int hora,int tipo,int valor,String texto){
        int bytes(){return 15+texto.length();}
        int campo(int k){return switch(k){case 0->dia;case 1->hora;case 2->tipo;default->valor;};}
        void escribir(Disco f)throws Exception{
            f.writeByte(baja?1:0);f.writeInt(10+texto.length());f.writeInt(dia);
            f.writeByte(hora);f.writeByte(tipo);f.writeInt(valor);f.write(texto);
        }
        static Fila leer(Disco f)throws Exception{
            int e=f.readUnsignedByte(),n=f.readInt()-10;
            if(e>1||n<1||n>11)throw new Exception("Cabecera inválida");
            int d=f.readInt(),h=f.readUnsignedByte(),t=f.readUnsignedByte(),v=f.readInt();
            char[] b=new char[n];for(int i=0;i<n;i++)b[i]=(char)f.readUnsignedByte();
            if(t>=tipos.length||h>23)throw new Exception("Registro inválido");
            return new Fila(e==1,d,h,t,v,new String(b));
        }
    }
    static void cargar(Ruta p,int total,int h)throws Exception{
        if(total<0||total>2524608)throw new IllegalArgumentException("Máximo 2524608");
        p.crear();
        Cola.procesar(h,N,i->{
            Ruta csv=new Ruta("datos").resolve("PRSA_Data_"+sitios[i]+"_20130301-20170228.csv");
            try(var in=Indice.entrada(csv);var out=Indice.salida(dat(p,i))){
                int faltan=total/N+(i<total%N?1:0);
                in.readLine();
                while(faltan>0){
                    String linea=in.readLine();
                    if(linea==null)throw new Exception("CSV incompleto");
                    String[] a=Texto.separar(linea,',');
                    if(a.length!=18||!a[17].equals(sitios[i]))throw new Exception("CSV incompatible");
                    int dia=Texto.entero(a[1])*10000+Texto.entero(a[2])*100+Texto.entero(a[3]);
                    int hora=Texto.entero(a[4]);
                    for(int j=0;j<6 && faltan>0;j++,faltan--){
                        String v=a[5+j];boolean na=v.equals("NA");
                        new Fila(na,dia,hora,j,na?-1:decimal(v),v).escribir(out);
                    }
                }
            }
        });
    }
    static long[] index(Ruta p,int h)throws Exception{
        long[][] datos=new long[N][3];
        Cola.procesar(h,N,i->{
            Indice[] lista=new Indice[4];
            for(int k=0;k<4;k++) lista[k]=new Indice(idx(p,i,k));
            long pos=0,fin=dat(p,i).bytes();
            try(var in=Indice.entrada(dat(p,i))){
                while(pos<fin){
                    Fila r=Fila.leer(in);
                    if(!r.baja)for(int k=0;k<4;k++)lista[k].agregar(r.campo(k),pos);
                    datos[i][r.baja?1:0]++;
                    pos+=r.bytes();
                }
            }
            datos[i][2]=fin;
            for(var x:lista)x.terminar();
        });
        long[] suma=new long[3];
        try(var out=Indice.salida(p.resolve("repositorio.meta"))){
            out.write("estacion,activos,bajas,bytes\n");
            for(int i=0;i<N;i++){
                long[] a=datos[i];
                out.write(sitios[i]+","+a[0]+","+a[1]+","+a[2]+"\n");
                for(int j=0;j<3;j++)suma[j]+=a[j];
            }
        }
        return suma;
    }
    static void pack(Ruta origen,Ruta nuevo,int h)throws Exception{
        nuevo.crear();
        Cola.procesar(h,N,i->{
            long fin=dat(origen,i).bytes(),pos=0;
            try(var in=Indice.entrada(dat(origen,i));var out=Indice.salida(dat(nuevo,i))){
                while(pos<fin){
                    Fila r=Fila.leer(in);
                    if(!r.baja)r.escribir(out);
                    pos+=r.bytes();
                }
            }
        });
    }
    interface Visita { void mostrar(String estacion,long pos,Fila fila)throws Exception; }
    static long buscar(Ruta p,String sitio,String campo,String valor,StringBuilder out)throws Exception{
        long total=pagina(p,sitio,campo,valor,0,(nombre,pos,fila)->
            out.append(nombre+" @"+pos+"  "+fila.dia+"  "+fila.hora+" h  "+tipos[fila.tipo]+"  "+fila.texto+" µg/m³\n"));
        out.append("Coincidencias: "+total+" (se muestran hasta 20)\n");
        return total;
    }
    static long pagina(Ruta p,String sitio,String campo,String valor,long salto,Visita visita)throws Exception{
        int k=codigo(campos,campo),v=clave(k,valor),s=(sitio.equals("*")||sitio.equalsIgnoreCase("todas"))?-1:codigo(sitios,sitio);
        long total=0,mostrados=0;
        for(int i=0;i<N;i++)if(s<0||i==s){
            try(var f=new Disco(idx(p,i,k),"r");
                var d=new Disco(dat(p,i),"r")){
                long l=Indice.limite(f,v),r=Indice.limite(f,(long)v+1);
                total+=r-l;
                long omitir=(salto<r-l?salto:r-l);
                salto-=omitir;
                l+=omitir;
                f.seek(8*l);
                for(long j=l;j<r && mostrados<20;j++,mostrados++){
                    long pos=f.readLong()&0xffffffffL;
                    d.seek(pos);
                    Fila fila=Fila.leer(d);
                    if(fila.baja||fila.campo(k)!=v)throw new Exception("Índice inconsistente");
                    visita.mostrar(sitios[i],pos,fila);
                }
            }
        }
        return total;
    }
}
