package pl.wifiklucz.offline;

import static pl.wifiklucz.offline.Audit.Filter.*;

public final class AuditTest {
    static int checks;
    static void test(boolean b){if(!b)throw new AssertionError("case "+checks);checks++;}
    static Book.Net net(String ssid){Book.Net n=new Book.Net();n.ssid=ssid;return n;}
    public static void main(String[] args){
        long now=System.currentTimeMillis();
        Book b=new Book();
        Audit a=new Audit(b,now);
        test(a.count(ALL)==0&&a.count(REVIEW)==0&&a.rows.isEmpty());
        String strong="W9!yVm3n+K2dzrAL";
        Book.Net home=net("Home"),band=net("Home_5"),guest=net("Guest"),iot=net("IOT");
        home.group=band.group="House";home.favorite=true;
        b=b.put(home,strong,null,false);String key=b.nets.get(home.id).key;
        b=b.put(band,strong,key,false);
        a=new Audit(b,now);
        test(a.groups==1&&a.favorites==1);test(a.count(STRONG)==2&&a.count(LINKED)==2);
        test(a.count(REUSED)==0&&a.count(REVIEW)==0);
        guest.days=30;guest.group="Flat";
        b=b.put(guest,strong,null,false);
        long origin=b.secret(b.nets.get(guest.id)).changed;
        a=new Audit(b,origin+30*86400000L-1);
        test(a.count(REUSED)==3&&a.count(REVIEW)==3&&a.count(DUE)==0);
        a=new Audit(b,origin+30*86400000L);
        test(a.count(DUE)==1&&a.count(REVIEW)==3);
        b=b.put(guest,"password!",null,false).put(iot,"W9!yVm3n+K2d",null,false);
        a=new Audit(b,System.currentTimeMillis()+31*86400000L);
        test(a.count(ALL)==4&&a.groups==2);test(a.count(WEAK)==1&&a.count(MEDIUM)==1&&a.count(STRONG)==2);
        test(a.count(REUSED)==0&&a.count(DUE)==1&&a.count(REVIEW)==1);
        test(a.rows.get(0).id.equals(guest.id)&&a.rows.get(0).age==31);
        test(new Audit(b,1).rows.get(0).age==0);
        b=b.remove(band.id);test(new Audit(b,now).count(LINKED)==0);
        for(int i=b.nets.size();i<Book.LIMIT;i++)b=b.put(net("n"+i),strong,null,false);
        a=new Audit(b,now);test(a.rows.size()==200&&a.count(REUSED)==198);
        test(a.count(REVIEW)==199&&a.count(ALL)==200);
        System.out.println("PASS "+checks+" audit cases");
    }
}
