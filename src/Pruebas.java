public class Pruebas {
    static void ok(boolean test,String nombre){
        if(!test)throw new AssertionError(nombre);
        System.out.println("OK  "+nombre);
    }
    static long cuenta(EcoDisco e,String k,String v)throws Exception{
        return Motor.buscar(e.actual(),"*",k,v,new StringBuilder());
    }
    public static void main(String[] a)throws Exception{
        Ruta root=new Ruta(".").temporal("prueba-");
        EcoDisco e=new EcoDisco(root);
        try{
            ok(Texto.fecha("20240229")==20240229,"Año bisiesto");
            try{Texto.fecha("20230229");throw new AssertionError();}catch(IllegalArgumentException correcto){}
            ok(Texto.decimal("0.0001")==1 && Texto.decimal("214748.3647")==2147483647,"Conversión decimal");
            e.comando("cargar 0",1);e.comando("pack",8);
            ok(cuenta(e,"tipo","CO")==0,"Vacío y búsqueda sin resultados");
            e.comando("alta Dongsi 20170301 8 CO 6.2832",2);
            ok(cuenta(e,"valor","6.2832")==1,"Alta y cuatro decimales");
            e.comando("editar Dongsi 0 20170301 8 O3 12",4);
            ok(cuenta(e,"tipo","O3")==1&&cuenta(e,"tipo","CO")==0,"Edición y exclusión lógica");
            e.comando("pack",4);
            ok(Motor.dat(e.actual(),3).bytes()==17 && cuenta(e,"valor","12")==1,"Reubicación tras PACK");
            Ruta prev=e.actual();
            try{e.comando("baja Dongsi 1",1);throw new AssertionError();}catch(Exception esperado){}
            ok(prev.equals(e.actual()),"Posición inválida conserva la generación anterior");
            e.comando("baja Dongsi 0",2);e.comando("pack",1);
            ok(Medir.bytes(e.actual())==0,"Todas las filas dadas de baja");
            e.comando("cargar 2524608",8);
            long total=0;
            for(int i=0;i<Motor.N;i++){
                Ruta p=e.actual();
                long fin=Motor.dat(p,i).bytes();
                boolean[] activos=new boolean[(int)fin];
                int n=0;
                try(var d=Indice.entrada(Motor.dat(p,i))){
                    for(int pos=0;pos<fin;){
                        var r=Motor.Fila.leer(d);
                        if(!r.baja()){activos[pos]=true;n++;}
                        pos+=r.bytes();
                    }
                }
                total+=n;
                for(int k=0;k<4;k++){
                    boolean[] pendientes=new boolean[activos.length];
                    for(int j=0;j<activos.length;j++)pendientes[j]=activos[j];
                    long anterior=-1;
                    try(var f=Indice.entrada(Motor.idx(p,i,k))){
                        for(int j=0;j<n;j++){
                            long par=f.readLong();
                            if(par<=anterior||!pendientes[(int)par])throw new AssertionError();
                            pendientes[(int)par]=false;anterior=par;
                        }
                        if(f.read()!=-1)throw new AssertionError();
                    }
                }
            }
            ok(total==2454305,"48 índices ordenados con cada posición activa exactamente una vez");
            long n=cuenta(e,"fecha","20130301");
            System.out.println("Fecha 20130301: "+n);
            ok(n==1664 && cuenta(e,"fecha","20260101")==0,"Valores repetidos e inexistentes");
            e.comando("pack",8);
            ok(cuenta(e,"fecha","20130301")==n && Medir.bytes(e.actual())==42452596,"Consulta estable y tamaño tras PACK");
            Ruta copia=root.resolve("copia");
            Motor.pack(e.actual(),copia,1);Motor.index(copia,1);
            Medir.comparar(e.actual(),copia);
            ok(true,"PACK sin bajas e identidad binaria con un hilo");
            try{Cola.procesar(2,100,i->{if(i==2)throw new Exception();});throw new AssertionError();}
            catch(Exception error){ok(error.getCause() instanceof Exception,"Propagación de fallo del consumidor sin bloqueo");}
        }finally{root.borrar();}
    }
}

