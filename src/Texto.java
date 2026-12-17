// Conversión manual para las 18 columnas de los CSV PRSA, fechas y mediciones.
final class Texto {
    static String[] separar(String s,char separador){
        int n=1;for(int i=0;i<s.length();i++)if(s.charAt(i)==separador)n++;
        String[] r=new String[n];int k=0,ini=0;
        for(int i=0;i<=s.length();i++){
            if(i<s.length()&&s.charAt(i)!=separador)continue;
            int a=ini,b=i;
            if(b-a>=2&&s.charAt(a)=='"'&&s.charAt(b-1)=='"'){a++;b--;}
            r[k++]=s.substring(a,b);ini=i+1;
        }
        return r;
    }
    static long natural(String s){
        if(s.length()==0)throw new IllegalArgumentException("Falta un número");
        long n=0;
        for(int i=0;i<s.length();i++){
            int d=s.charAt(i)-'0';
            if(d<0||d>9||n>(Long.MAX_VALUE-d)/10)throw new IllegalArgumentException("Número inválido: "+s);
            n=n*10+d;
        }
        return n;
    }
    static int entero(String s){
        long n=natural(s);
        if(n>2147483647)throw new IllegalArgumentException("Número fuera de rango");
        return (int)n;
    }
    static int decimal(String s){
        int i=0;while(i<s.length()&&s.charAt(i)!='.')i++;
        int dec=i<s.length()?s.length()-i-1:0;
        if(i>6||i==0||dec>4||i==s.length()-1)throw new IllegalArgumentException("Concentración inválida");
        long n=natural(s.substring(0,i))*10000;
        if(dec>0){
            long d=natural(s.substring(i+1));
            while(dec++<4)d*=10;
            n+=d;
        }
        if(n>2147483647)throw new IllegalArgumentException("Valor fuera de rango");
        return (int)n;
    }
    static int fecha(String s){
        if(s.length()!=8)throw new IllegalArgumentException("Use AAAAMMDD");
        int n=entero(s),a=n/10000,m=n/100%100,d=n%100;
        int[] dias={0,31,28,31,30,31,30,31,31,30,31,30,31};
        if(a%4==0&&(a%100!=0||a%400==0))dias[2]++;
        if(a<1000||m<1||m>12||d<1||d>dias[m])throw new IllegalArgumentException("Fecha inválida");
        return n;
    }
    static String fijo(double v,int dec){
        long factor=1;for(int i=0;i<dec;i++)factor*=10;
        long t=(long)(v*factor+0.5);
        String s=""+(t%factor);
        while(s.length()<dec)s="0"+s;
        return t/factor+"."+s;
    }
}
