import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.Locale;

// Lee las tres repeticiones del protocolo de Medir y calcula su mediana.
public class Graficos {
    static double med(double[] a){
        double x=a[0],y=a[1],z=a[2];
        return Math.max(Math.min(x,y),Math.min(Math.max(x,y),z));
    }
    static final String[] op={"INDEX","PACK","REINDEX","PACK+REINDEX"};
    static final int[] tamanos={100000,1000000,2524608};
    public static void main(String[] args)throws Exception{
        Path p=Path.of(args.length==0?"mediciones":args[0]);
        double[][][][] tiempos=new double[3][4][4][3];
        for(String linea:Files.readAllLines(p.resolve("tiempos.csv"))){
            if(linea.startsWith("registros"))continue;
            String[] a=linea.split(",");
            int n=Integer.parseInt(a[0]),t=n==100000?0:n==1000000?1:2;
            int k=Motor.codigo(op,a[3]),h=Integer.numberOfTrailingZeros(Integer.parseInt(a[2]));
            int r=Integer.parseInt(a[1])-1;
            tiempos[t][k][h][r]=Double.parseDouble(a[4]);
            if(k>0)tiempos[t][3][h][r]+=Double.parseDouble(a[4]);
        }
        try(var out=Files.newBufferedWriter(p.resolve("resumen.csv"))){
            out.write("registros,operacion,hilos,mediana_ms,aceleracion,eficiencia_pct\n");
            for(int t=0;t<3;t++)for(int k=0;k<4;k++)for(int j=0;j<4;j++){
                double v=med(tiempos[t][k][j]),s=med(tiempos[t][k][0])/v;
                out.write(String.format(Locale.ROOT,"%d,%s,%d,%.3f,%.4f,%.2f%n",tamanos[t],op[k],1<<j,v,s,100*s/(1<<j)));
            }
        }
        for(int t=0;t<3;t++){
            BufferedImage im=new BufferedImage(1660,600,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=im.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);g.fillRect(0,0,1660,600);
            for(int m=0;m<2;m++){
                int x=122+815*m;
                double max=m==0?Math.ceil(med(tiempos[t][0][0])/100)*100:5;
                g.setColor(new Color(0x133949));g.setFont(new Font("Arial",1,34));
                g.drawString(m==0?"Tiempo mediano (ms)":"Aceleración (veces)",x-20,54);
                g.setFont(new Font("Arial",0,26));
                for(int i=0;i<=5;i++){
                    int y=460-i*70;
                    g.setColor(new Color(0xd6e4e8));g.drawLine(x,y,x+630,y);
                    g.setColor(Color.DARK_GRAY);g.drawString(""+Math.round(max*i/5),x-80,y+8);
                }
                for(int j=0;j<4;j++)g.drawString((1<<j)+(j==0?" hilo":" hilos"),x+j*210-34,508);
                for(int k=0;k<2;k++){
                    g.setColor(new Color(k==0?0x007669:0xc65a10));
                    g.setStroke(new BasicStroke(6));
                    int last=0;
                    for(int j=0;j<4;j++){
                        double v=med(tiempos[t][k][j]);
                        int y=460-(int)Math.round(350*(m==0?v:med(tiempos[t][k][0])/v)/max);
                        if(j>0)g.drawLine(x+(j-1)*210,last,x+j*210,y);
                        g.fillOval(x+j*210-10,y-10,20,20);last=y;
                    }
                    g.fillRect(x+k*260+80,555,40,9);g.drawString(op[k],x+k*260+136,570);
                }
            }
            g.dispose();ImageIO.write(im,"PNG",p.resolve("grafico-"+tamanos[t]+".png").toFile());
        }
    }
}
