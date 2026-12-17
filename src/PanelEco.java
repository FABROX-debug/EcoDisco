import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.*;
import static javax.swing.BorderFactory.*;

final class PanelEco {
    static final Color NAV=new Color(0x103440),VERDE=new Color(0x007863),FONDO=new Color(0xF1F5F6),
        GRIS=new Color(0x496470),LINEA=new Color(0xD7E3E5),ROJO=new Color(0xAB363D),BLANCO=Color.WHITE;
    static final DateTimeFormatter FECHA=DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
    static Font fuente(int n,boolean b){return new Font("Segoe UI",b?1:0,n);}
    static String num(long n){return String.format(Locale.US,"%,d",n).replace(',',' ');}
    static JLabel texto(String t,int n,Color c,boolean b){
        JLabel l=new JLabel(t);l.setFont(fuente(n,b));l.setForeground(c);return l;
    }
    static JPanel panel(LayoutManager layout){
        JPanel p=new JPanel(layout);p.setOpaque(false);return p;
    }
    static JPanel fila(Component... items){
        JPanel p=panel(new FlowLayout(FlowLayout.LEFT,7,0));
        for(Component i:items)p.add(i);return p;
    }
    static JPanel caja(LayoutManager l){
        JPanel p=panel(l);p.setOpaque(true);p.setBackground(BLANCO);
        p.setBorder(createCompoundBorder(createLineBorder(LINEA),createEmptyBorder(15,17,15,17)));return p;
    }
    static JButton boton(String nombre,Color tono,Runnable accion){
        JButton b=new JButton(nombre){
            protected void paintComponent(Graphics g){
                Graphics2D a=(Graphics2D)g.create();
                a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                Color c=getBackground();
                a.setColor(!isEnabled()?new Color(0xE8EEF0):getModel().isRollover()?c.darker():c);
                a.fillRoundRect(0,0,getWidth(),getHeight(),11,11);
                if(isFocusOwner()){a.setColor(new Color(0x59B4A6));a.drawRoundRect(2,2,getWidth()-5,getHeight()-5,9,9);}
                a.dispose();super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);b.setFocusPainted(false);b.setFont(fuente(14,true));
        b.setBorder(createEmptyBorder(8,15,9,15));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(tono==null?new Color(0xE4EFF0):tono);b.setForeground(tono==null?NAV:BLANCO);
        b.addActionListener(e->accion.run());return b;
    }
    static JTable tabla(String... cols){
        JTable t=new JTable(new DefaultTableModel(cols,0){public boolean isCellEditable(int r,int c){return false;}});
        t.setFont(fuente(14,false));t.setRowHeight(34);t.setShowGrid(false);t.setIntercellSpacing(new Dimension(0,0));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);t.setFillsViewportHeight(true);
        t.setSelectionBackground(new Color(0xC9F1E4));t.setSelectionForeground(NAV);
        t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int r,int c){
                super.getTableCellRendererComponent(t,v,sel,false,r,c);
                setBorder(createEmptyBorder(0,12,0,8));setForeground(c==0?VERDE:NAV);
                setFont(fuente(14,c==0));setBackground(sel?t.getSelectionBackground():r%2==0?BLANCO:new Color(0xF5F9FA));return this;
            }});
        var header=t.getTableHeader();header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer(){
            public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){
                super.getTableCellRendererComponent(t,v,s,f,r,c);setFont(fuente(13,true));setForeground(GRIS);
                setBorder(createEmptyBorder(10,12,10,5));setBackground(new Color(0xE9F1F3));return this;
            }});
        return t;
    }
    static DefaultTableModel modelo(JTable t){return (DefaultTableModel)t.getModel();}
    static JScrollPane scroll(Component c){
        JScrollPane p=new JScrollPane(c);p.setBorder(createEmptyBorder());p.getViewport().setBackground(BLANCO);return p;
    }
    static JComboBox<String> lista(String... a){
        JComboBox<String> c=new JComboBox<>(a);c.setFont(fuente(14,false));c.setBackground(BLANCO);
        c.setPreferredSize(new Dimension(c.getPreferredSize().width+14,34));return c;
    }
    final EcoDisco app;
    final JFrame f=new JFrame("EcoDisco  /  Monitor ambiental");
    final JPanel raiz=panel(new BorderLayout(0,14)),contenido=panel(new CardLayout()),entrada=panel(new CardLayout());
    final JTable lecturas=tabla("Estación","Fecha","Hora","Contaminante","Valor (µg/m³)","Posición"),
        estaciones=tabla("Estación","Activas","Bajas","Bytes"),
        historial=tabla("Hora","Operación","Hilos","Tiempo total","Detalle");
    final JComboBox<String> sitio=lista("Todas las estaciones"),campo=lista("Fecha","Hora","Contaminante","Valor (µg/m³)"),
        tipo=lista(Motor.tipos),hilos=lista("1","2","4","8");
    final JTextField fecha=new JTextField("01/03/2013"),valor=new JTextField("12,5");
    final JSpinner hora=new JSpinner(new SpinnerNumberModel(8,0,23,1));
    final JLabel[] cifras=new JLabel[4];
    final JLabel estado=texto("Preparando el panel…",14,GRIS,false),contador=texto("",14,GRIS,false);
    final JProgressBar progreso=new JProgressBar();
    final JButton buscar=boton("Buscar",VERDE,()->consultar(0)),editar=boton("Editar",null,()->formulario(true)),
        baja=boton("Dar de baja",ROJO,this::eliminar),alta=boton("+ Nueva lectura",VERDE,()->formulario(false)),
        atras=boton("Anterior",null,()->trabajo("buscar",this.inicio-20)),siguiente=boton("Siguiente",null,()->trabajo("buscar",this.inicio+20)),
        indice=boton("Indexar",null,()->operar("index")),pack=boton("Compactar",null,this::compactar),
        cargar=boton("Cargar datos",VERDE,this::carga);
    final String[] secciones={"Mediciones","Estaciones","Actividad","Rendimiento"};
    final JButton[] nav=new JButton[4];
    boolean ocupado,listo;
    long inicio,total,bajas,bytes;
    Path version;
    String[] filtro={"*","fecha","20130301"};
    PanelEco(EcoDisco app){this.app=app;}
    void mostrar(){
        f.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        f.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){
            if(!ocupado)f.dispose();else aviso("Espera a que termine la operación para salir.");
        }});
        f.getContentPane().setBackground(FONDO);
        JPanel top=panel(new BorderLayout());top.setBackground(NAV);top.setOpaque(true);top.setBorder(createEmptyBorder(13,22,13,18));
        top.add(fila(texto("EcoDisco",26,BLANCO,true),texto("   Calidad del aire   /   Beijing",15,new Color(0xA5DCD5),false)),BorderLayout.WEST);
        hilos.setSelectedIndex(2);
        top.add(fila(texto("Hilos",14,BLANCO,true),hilos,cargar,indice,pack,boton("Ayuda",null,this::ayuda)),BorderLayout.EAST);
        f.add(top,BorderLayout.NORTH);raiz.setBorder(createEmptyBorder(18,24,12,24));f.add(raiz);
        JPanel resumen=panel(new GridLayout(1,4,12,0));
        String[] nombres={"Lecturas activas","Bajas pendientes","Datos en disco","Estaciones"};
        for(int i=0;i<4;i++){
            JPanel c=caja(new BorderLayout(0,2));c.add(texto(nombres[i],14,GRIS,false),BorderLayout.NORTH);
            cifras[i]=texto("—",25,i==1?new Color(0xA15319):i==0?VERDE:NAV,true);c.add(cifras[i]);resumen.add(c);
        }
        raiz.add(resumen,BorderLayout.NORTH);
        JPanel centro=panel(new BorderLayout(0,12)),tabs=panel(new FlowLayout(FlowLayout.LEFT,4,0));
        for(int i=0;i<4;i++){int j=i;nav[i]=boton(secciones[i],null,()->ver(j));tabs.add(nav[i]);}
        centro.add(tabs,BorderLayout.NORTH);centro.add(contenido);raiz.add(centro);
        contenido.add(explorador(),secciones[0]);
        JPanel est=caja(new BorderLayout(0,12));
        est.add(fila(texto("Archivos por estación",18,NAV,true),boton("Ver mediciones",null,this::irEstacion),
            boton("Actualizar",null,()->consultar(0))),BorderLayout.NORTH);
        est.add(scroll(estaciones));contenido.add(est,secciones[1]);
        estaciones.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)irEstacion();}});
        JPanel act=caja(new BorderLayout(0,12));act.add(texto("Operaciones de esta sesión",18,NAV,true),BorderLayout.NORTH);
        historial.getColumnModel().getColumn(4).setPreferredWidth(390);act.add(scroll(historial));contenido.add(act,secciones[2]);
        contenido.add(rendimiento(),secciones[3]);
        JPanel pie=panel(new BorderLayout(12,0));pie.add(estado);
        progreso.setPreferredSize(new Dimension(130,12));progreso.setVisible(false);pie.add(progreso,BorderLayout.EAST);raiz.add(pie,BorderLayout.SOUTH);
        ver(0);habilitar();
        f.setMinimumSize(new Dimension(930,620));f.setSize(1160,790);
        Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        f.setSize(Math.min(1160,screen.width),Math.min(790,screen.height));f.setLocationRelativeTo(null);f.setVisible(true);
        if(Files.exists(app.raiz.resolve("ACTUAL")))consultar(0);
        else estado.setText("Empieza con «Cargar datos» para importar las mediciones de las 12 estaciones.");
    }
    void ver(int k){
        ((CardLayout)contenido.getLayout()).show(contenido,secciones[k]);
        for(int i=0;i<4;i++){nav[i].setBackground(i==k?NAV:FONDO);nav[i].setForeground(i==k?BLANCO:GRIS);}
    }
    JPanel explorador(){
        JPanel p=caja(new BorderLayout(0,13));
        for(String s:Motor.sitios)sitio.addItem(s);
        entrada.setPreferredSize(new Dimension(134,34));
        entrada.add(fecha,"0");entrada.add(hora,"1");entrada.add(tipo,"2");entrada.add(valor,"3");
        fecha.setToolTipText("Día/mes/año, por ejemplo 01/03/2013");
        fecha.setFont(fuente(15,false));valor.setFont(fuente(15,false));
        campo.addActionListener(e->((CardLayout)entrada.getLayout()).show(entrada,""+campo.getSelectedIndex()));
        fecha.addActionListener(e->buscar.doClick());valor.addActionListener(e->buscar.doClick());
        JPanel filtros=panel(new BorderLayout());
        filtros.add(fila(sitio,campo,entrada,buscar),BorderLayout.WEST);filtros.add(alta,BorderLayout.EAST);
        p.add(filtros,BorderLayout.NORTH);p.add(scroll(lecturas));
        lecturas.getSelectionModel().addListSelectionListener(e->habilitar());
        lecturas.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)editar.doClick();}});
        JPanel pag=panel(new BorderLayout());
        pag.add(fila(editar,baja),BorderLayout.WEST);pag.add(fila(contador,atras,siguiente),BorderLayout.EAST);
        p.add(pag,BorderLayout.SOUTH);return p;
    }
    JPanel rendimiento(){
        JPanel p=caja(new BorderLayout(0,10));
        JComboBox<String> volumen=lista("100 000","1 000 000","2 524 608");volumen.setSelectedIndex(2);
        p.add(fila(texto("Pruebas de referencia",18,NAV,true),volumen,texto("registros   /   Mediana de 3 ejecuciones",14,GRIS,false)),BorderLayout.NORTH);
        JLabel graf=new JLabel("Sin gráfico disponible",SwingConstants.CENTER);
        Runnable pintar=()->{
            var ruta=Path.of("resultados","grafico-"+volumen.getSelectedItem().toString().replace(" ","")+".png");
            if(!Files.exists(ruta)||graf.getWidth()<20||graf.getHeight()<20)return;
            int w=Math.min(graf.getWidth(),(int)(graf.getHeight()*1660.0/600));
            graf.setIcon(new ImageIcon(new ImageIcon(ruta.toString()).getImage().getScaledInstance(w,-1,Image.SCALE_SMOOTH)));graf.setText("");
        };
        graf.addComponentListener(new ComponentAdapter(){public void componentResized(ComponentEvent e){pintar.run();}public void componentShown(ComponentEvent e){pintar.run();}});
        volumen.addActionListener(e->pintar.run());p.add(graf);
        p.add(texto("PACK mide solo la copia. Para ver tus tiempos de indexación y compactación, abre Actividad.",14,GRIS,false),BorderLayout.SOUTH);return p;
    }
    void habilitar(){
        boolean libre=!ocupado,activo=libre&&listo,sel=activo&&lecturas.getSelectedRow()>=0;
        for(Component c:new Component[]{hilos,cargar,sitio,campo,fecha,hora,tipo,valor})c.setEnabled(libre);
        for(Component c:new Component[]{buscar,alta,indice})c.setEnabled(activo);
        editar.setEnabled(sel);baja.setEnabled(sel);pack.setEnabled(activo&&bajas>0);
        pack.setToolTipText(bajas>0?"PACK elimina físicamente las bajas y reconstruye los índices":"No hay bajas para compactar");
        indice.setToolTipText("INDEX reconstruye los índices de las 12 estaciones");
        atras.setEnabled(activo&&inicio>0);siguiente.setEnabled(activo&&inicio+20<total);
        progreso.setVisible(ocupado);progreso.setIndeterminate(ocupado);
    }
    void aviso(String m){JOptionPane.showMessageDialog(f,m,"EcoDisco",JOptionPane.INFORMATION_MESSAGE);}
    boolean confirmar(String t,String m){return JOptionPane.showConfirmDialog(f,m,t,JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)==0;}
    void ayuda(){
        aviso("1. Cargar datos importa los CSV y reemplaza los cambios locales.\n"+
            "2. Elige estación, criterio y valor. Prueba con la fecha 01/03/2013.\n"+
            "3. Pulsa Buscar y recorre los resultados con Siguiente y Anterior.\n"+
            "4. Selecciona una fila para editarla o darla de baja.\n"+
            "5. Indexar (INDEX) reconstruye las referencias de búsqueda.\n"+
            "6. Compactar (PACK) retira las bajas y vuelve a indexar.\n\n"+
            "El selector de hilos controla el procesamiento paralelo.\n"+
            "Actividad registra los tiempos de esta sesión. Rendimiento muestra las pruebas de referencia.");
    }
    void irEstacion(){
        if(ocupado)return;
        int i=estaciones.getSelectedRow();if(i<0){aviso("Selecciona una estación en la tabla.");return;}
        sitio.setSelectedItem(estaciones.getValueAt(i,0));campo.setSelectedIndex(2);tipo.setSelectedIndex(0);ver(0);consultar(0);
    }
    static String dia(String s){return LocalDate.parse(s.trim(),FECHA).format(DateTimeFormatter.BASIC_ISO_DATE);}
    static String cantidad(String s){
        String v=s.trim().replace(',','.');
        if(!v.matches("[0-9]{1,6}(\\.[0-9]{1,4})?"))throw new IllegalArgumentException();
        Motor.decimal(v);return v;
    }
    void consultar(long desde){
        if(ocupado)return;
        try{
            if(desde==0){
                if(campo.getSelectedIndex()==1)hora.commitEdit();
                String v=switch(campo.getSelectedIndex()){
                    case 0->dia(fecha.getText());case 1->hora.getValue().toString();
                    case 2->tipo.getSelectedItem().toString();default->cantidad(valor.getText());
                };
                filtro=new String[]{sitio.getSelectedIndex()==0?"*":sitio.getSelectedItem().toString(),Motor.campos[campo.getSelectedIndex()],v};
            }
            trabajo("buscar",desde);
        }catch(Exception ex){aviso("Comprueba el criterio. Usa una fecha DD/MM/AAAA, hora de 0 a 23 o una concentración positiva con hasta cuatro decimales.");}
    }
    void carga(){
        var tam=lista("100 000","1 000 000","2 524 608");tam.setSelectedIndex(2);
        if(JOptionPane.showConfirmDialog(f,new Object[]{"Cantidad de registros",tam,
            listo?"Se reemplazarán los cambios locales. Los CSV se conservarán.":"Se crearán los archivos y los índices en disco."},
            "Cargar datos históricos",JOptionPane.OK_CANCEL_OPTION)!=0)return;
        operar("cargar",tam.getSelectedItem().toString().replace(" ",""));
    }
    void compactar(){
        if(confirmar("Compactar archivos","Se retirarán definitivamente "+num(bajas)+" bajas y se reconstruirán los índices.\n¿Continuar?"))operar("pack");
    }
    void eliminar(){
        int i=lecturas.getSelectedRow();if(i<0)return;
        String s=lecturas.getValueAt(i,0).toString();
        if(confirmar("Dar de baja","¿Retirar de las consultas esta lectura de "+s+"?\n"+lecturas.getValueAt(i,1)+"   "+lecturas.getValueAt(i,2)+"   "+lecturas.getValueAt(i,3)+"   "+lecturas.getValueAt(i,4)+" µg/m³\nSe conservará en disco hasta compactar."))
            operar("baja",s,lecturas.getValueAt(i,5).toString());
    }
    void formulario(boolean ed){
        int i=lecturas.getSelectedRow();if(ed&&i<0)return;
        var est=lista(Motor.sitios);est.setSelectedIndex(Math.max(0,sitio.getSelectedIndex()-1));
        var contaminante=lista(Motor.tipos);var d=new JTextField("01/03/2017");
        var horas=new JSpinner(new SpinnerNumberModel(8,0,23,1));var v=new JTextField();
        if(ed){
            est.setSelectedItem(lecturas.getValueAt(i,0));est.setEnabled(false);
            d.setText(lecturas.getValueAt(i,1).toString());horas.setValue(Integer.parseInt(lecturas.getValueAt(i,2).toString().substring(0,2)));
            contaminante.setSelectedItem(lecturas.getValueAt(i,3));v.setText(lecturas.getValueAt(i,4).toString());
        }
        JPanel campos=panel(new GridLayout(5,2,12,9));
        for(Component c:new Component[]{new JLabel("Estación"),est,new JLabel("Fecha (DD/MM/AAAA)"),d,
            new JLabel("Hora (0–23)"),horas,new JLabel("Contaminante"),contaminante,new JLabel("Valor (µg/m³)"),v})campos.add(c);
        while(JOptionPane.showConfirmDialog(f,campos,ed?"Editar lectura":"Nueva lectura",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==0){
            try{
                horas.commitEdit();
                String s=est.getSelectedItem().toString(),t=contaminante.getSelectedItem().toString(),dd=dia(d.getText()),
                    hh=horas.getValue().toString(),vv=cantidad(v.getText());
                if(ed)operar("editar",s,lecturas.getValueAt(i,5).toString(),dd,hh,t,vv);
                else operar("alta",s,dd,hh,t,vv);
                return;
            }catch(Exception ex){aviso("Revisa la fecha y la hora. El valor debe estar entre 0 y 214748,3647 con un máximo de cuatro decimales.");}
        }
    }
    void operar(String op,String... args){trabajo(op,0,args);}
    // Se lee una página bajo el mismo bloqueo que protege la publicación del motor.
    record Vista(Path ruta,String[] meta,Object[][] filas,long total,long inicio){}
    Vista leer(String[] q,long offset)throws Exception{
        try(var canal=FileChannel.open(app.raiz.resolve("control.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
            var lock=canal.tryLock()){
            if(lock==null)throw new java.io.IOException("Repositorio ocupado. Intenta de nuevo.");
            Path p=app.actual();
            String[] meta=Files.readAllLines(p.resolve("repositorio.meta")).toArray(String[]::new);
            Object[][] filas=new Object[20][];int[] n={0};
            Motor.Visita visita=(s,pos,r)->filas[n[0]++]=new Object[]{s,LocalDate.parse(""+r.dia(),DateTimeFormatter.BASIC_ISO_DATE).format(FECHA),
                String.format("%02d:00",r.hora()),Motor.tipos[r.tipo()],r.texto(),""+pos};
            long encontrados=Motor.pagina(p,q[0],q[1],q[2],offset,visita);
            if(offset>0&&encontrados<=offset){offset=0;Motor.pagina(p,q[0],q[1],q[2],0,visita);}
            return new Vista(p,meta,filas,encontrados,offset);
        }
    }
    void refrescar(Vista v){
        listo=true;version=v.ruta;inicio=v.inicio;total=v.total;
        modelo(estaciones).setRowCount(0);modelo(lecturas).setRowCount(0);
        long activos=0;bajas=0;bytes=0;
        for(int i=1;i<v.meta.length;i++){
            String[] a=v.meta[i].split(",");long x=Long.parseLong(a[1]),y=Long.parseLong(a[2]),z=Long.parseLong(a[3]);
            activos+=x;bajas+=y;bytes+=z;modelo(estaciones).addRow(new Object[]{a[0],num(x),num(y),num(z)});
        }
        cifras[0].setText(num(activos));cifras[1].setText(num(bajas));cifras[2].setText(String.format(Locale.FRANCE,"%.2f MB",bytes/1e6));cifras[3].setText(""+(v.meta.length-1));
        cifras[2].setToolTipText(num(bytes)+" bytes");
        for(Object[] row:v.filas)if(row!=null)modelo(lecturas).addRow(row);
        lecturas.scrollRectToVisible(new Rectangle(0,0,1,1));
        contador.setText(total==0?"Sin coincidencias":num(inicio+1)+"–"+num(Math.min(inicio+20,total))+" de "+num(total));
    }
    void trabajo(String op,long offset,String... args){
        if(ocupado)return;
        String titulo=switch(op){case "cargar"->"Carga";case "index"->"Indexación";case "pack"->"Compactación";
            case "alta"->"Alta";case "editar"->"Edición";case "baja"->"Baja";default->"Consulta";};
        int h=Integer.parseInt(hilos.getSelectedItem().toString());
        ocupado=true;habilitar();estado.setText(titulo+" en curso…");
        long antes=bytes;String[] actual=filtro;
        new Thread(()->{
            long t=System.nanoTime();boolean cambio=false;
            try{
                String[] q=actual;String detalle="";
                if(!op.equals("buscar")){
                    String salida=app.ejecutarVersion(version,op,h,args);cambio=true;
                    detalle=salida.substring(salida.indexOf("preparación"),salida.indexOf("\n",salida.indexOf("preparación")));
                    if(op.equals("cargar"))q=new String[]{"*","fecha","20130301"};
                    if(op.equals("alta")||op.equals("editar"))q=new String[]{args[0],"fecha",args[args.length-4]};
                }
                Vista vista=leer(q,offset);
                long ms=(System.nanoTime()-t)/1000000;
                String[] consulta=q;String info=detalle;
                SwingUtilities.invokeLater(()->{
                    try{
                        refrescar(vista);filtro=consulta;
                        if(consulta!=actual){
                            sitio.setSelectedIndex(consulta[0].equals("*")?0:Motor.codigo(Motor.sitios,consulta[0])+1);
                            campo.setSelectedIndex(0);fecha.setText(LocalDate.parse(consulta[2],DateTimeFormatter.BASIC_ISO_DATE).format(FECHA));ver(0);
                        }
                        String resumen=op.equals("buscar")?num(total)+" coincidencias":info;
                        if(op.equals("pack"))resumen=num(antes-bytes)+" bytes liberados. "+resumen;
                        modelo(historial).insertRow(0,new Object[]{LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),titulo,op.equals("buscar")?"—":h,ms+" ms",resumen});
                        estado.setText(titulo+" completada en "+ms+" ms   ·   "+resumen);
                        if(total==0&&op.equals("buscar"))estado.setText("Sin resultados. Prueba otra estación, fecha o concentración.");
                    }finally{ocupado=false;habilitar();}
                });
            }catch(Exception ex){
                boolean publicado=cambio;
                SwingUtilities.invokeLater(()->{
                    ocupado=false;if(publicado){version=null;listo=false;modelo(lecturas).setRowCount(0);}
                    habilitar();estado.setText("No se pudo actualizar la vista.");
                    aviso((publicado?"Datos guardados. Actualiza desde Estaciones.\n":"")+ex.getMessage());
                });
            }
        },"interfaz-disco").start();
    }
}

