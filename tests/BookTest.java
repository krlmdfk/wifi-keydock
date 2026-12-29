package pl.wifiklucz.offline;
import java.util.*;
import java.io.*;
public class BookTest {
    static int checks;
    static void test(boolean ok){if(!ok)throw new AssertionError("Check "+checks);checks++;}
    interface Attempt{void go()throws Exception;}
    static void reject(Attempt t){try{t.go();throw new AssertionError("Accepted invalid input");}catch(Exception good){checks++;}}
    static Book.Net net(String ssid){
        Book.Net n=new Book.Net();n.ssid=ssid;n.hidden=true;n.mode=2;n.days=7;
        n.group="Home";n.notes="Test 123";n.name="Studio";return n;
    }
    public static void main(String[] args)throws Exception{
        Book.Net a=net("Dom 2.4"), b=net("Dom 5"), c=net("Dom 5");
        String initial="secret;:a\\b,\"c";
        Book first=new Book().put(a,initial,null,false);
        String link=first.nets.get(a.id).key;
        Book shared=first.put(b,initial,link,false).withHistory(true);
        test(shared.uses(link)==2&&shared.keys.size()==1);
        Book dup=shared.put(c,initial,null,false);
        test(dup.duplicate(dup.nets.get(c.id))&&dup.nets.size()==3);
        test(!shared.duplicate(shared.nets.get(a.id)));
        Book split=shared.put(a,"otherpass",null,false);
        test(split.keys.size()==2&&split.keys.get(link).value.equals(initial));
        test(split.secret(split.nets.get(a.id)).value.equals("otherpass"));
        Book both=shared.put(a,"changed!",null,true);
        test(both.secret(both.nets.get(b.id)).value.equals("changed!"));
        test(shared.keys.get(link).value.equals(initial));
        for(int i=0;i<5;i++)both=both.put(b,"different"+i,null,true);
        test(both.keys.get(link).old.size()==3);
        test(both.withHistory(false).keys.get(link).old.isEmpty());
        test(both.remove(a.id).keys.size()==1&&both.remove(a.id).remove(b.id).keys.isEmpty());
        // This fixture was created by 2.0.0 with the old length-only policy.
        byte[] oldBackup=Base64.getDecoder().decode("S0VZRE9DSzL+ZJyXQaRFHaNQKAp/sEMQ9GH5CJ99IJG2VA3rWihNTPnewE44Aukya5CTo65IocY6M/Xe4NVsHsqBs4rQ4wqMnWCW/2TslZN/1hELwsgTQVBCQ1EUa8SPI+CaKsvnNzybRLOx3PF2CXb8dGWXNO7UJhpCA4Gziesvo6KIol6OfyDo6RS+d5advmgHHz23RjruS0fbxkJgQoIaSoKHamsBzHBpIgUFnfBIPM9ZmWqBH3kKA6qGeaihbxRxCcMl37R8joc2B3moj915RmcM/XjPL4Qn5wV7tXvVVCkkzwi99lHYgZERgzKOGp/Swmg=");
        test(Book.importFile(oldBackup,"legacy password".toCharArray()).nets.values().iterator().next().ssid.equals("Old WiFi"));
        for(String invalid:new String[]{"","Abcdef!","abcd123!","Abcdefgh","no uppercase!","Abcdefg ","Abcdefg9","Abcdef😀","A123456 ","legacy password"}){
            test(!new Book.PasswordRules(invalid).valid());
            reject(()->dup.exportFile(invalid.toCharArray()));
        }
        for(String valid:new String[]{"Abcdefg!","Łabcdef#","ABCDEF?!","A123456@","Abcdefg_","Abcdefg€","Żółw123!","A123456😀"})
            test(new Book.PasswordRules(valid).valid());
        char[] pass="Łabcdef!".toCharArray();
        byte[] archive=dup.exportFile(pass);
        test(!new String(archive,"ISO-8859-1").contains("Dom 5"));
        test(!Arrays.equals(archive,dup.exportFile(pass)));
        Book restore=Book.importFile(archive,pass);
        test(Arrays.equals(dup.encode(),restore.encode()));
        test(restore.uses(link)==2&&restore.nets.get(b.id).hidden);
        byte[] before=dup.encode();
        reject(()->Book.importFile(archive,"wrong password".toCharArray()));
        archive[archive.length-2]^=1;reject(()->Book.importFile(archive,pass));
        reject(()->Book.importFile(new byte[Book.MAX_BYTES+5],pass));
        reject(()->dup.exportFile("too short".toCharArray()));
        test(Arrays.equals(before,dup.encode()));
        for(int m=0;m<3;m++){
            Book.Net n=net("Łódź;\\:,\"");n.mode=m;
            Book s=new Book().put(n,initial,null,false);
            StringBuilder pw=new StringBuilder();Book.Net r=Book.parseQR(s.qrRecord(s.nets.get(n.id)).payload(),pw);
            test(pw.toString().equals(initial)&&r.ssid.equals(n.ssid)&&r.hidden&&(r.mode==2)==(m==2));
        }
        reject(()->Book.parseQR("https://example.com",new StringBuilder()));
        reject(()->Book.parseQR("WIFI:T:WPA;S:X;P:password;P:password2;;",new StringBuilder()));
        reject(()->shared.put(net(""),initial,null,false));
        reject(()->shared.put(net("ab"),"short",null,false));
        reject(()->shared.put(net("ab"),"validpassword","fake",false));
        Book full=new Book();
        for(int i=0;i<Book.LIMIT;i++)full=full.put(net("net"+i),Vault.generate(32,false,true),null,false);
        Book max=Book.read(full.encode());test(max.nets.size()==Book.LIMIT);
        reject(()->max.put(net("extra"),initial,null,false));
        System.out.println("PASS "+checks+" multi-network, QR, backup, negative and capacity checks");
    }
}
