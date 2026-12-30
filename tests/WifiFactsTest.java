package pl.wifiklucz.offline;

public final class WifiFactsTest {
    static int checks;
    static void test(boolean ok){if(!ok)throw new AssertionError("case "+checks);checks++;}
    public static void main(String[] args)throws Exception{
        test(WifiFacts.name(null).isEmpty());
        test(WifiFacts.name("<unknown ssid>").isEmpty());
        test(WifiFacts.name("0xdead").isEmpty());
        test(WifiFacts.name("\"Dom ą \"").equals("Dom ą "));
        test(WifiFacts.name("\"a\"b\"").equals("a\"b"));
        test(WifiFacts.band(2412).equals("2.4"));
        test(WifiFacts.band(2484).equals("2.4"));
        test(WifiFacts.band(5180).equals("5"));
        test(WifiFacts.band(5885).equals("5"));
        test(WifiFacts.band(5935).equals("6"));
        test(WifiFacts.band(7115).equals("6"));
        test(WifiFacts.band(0).isEmpty()&&WifiFacts.band(60000).isEmpty());
        Book b=new Book();
        for(String name:new String[]{"Dom","dom","Dom ","Dom"}){
            Book.Net n=new Book.Net();n.ssid=name;b=b.put(n,"Test!123456",null,false);
        }
        test(WifiFacts.matches(b,null).isEmpty());
        test(WifiFacts.matches(b,"").isEmpty());
        test(WifiFacts.matches(b,"DOM").isEmpty());
        test(WifiFacts.matches(b,"Dom").size()==2);
        test(WifiFacts.matches(b,"dom").size()==1);
        test(WifiFacts.matches(b,"Dom ").size()==1);
        test(b.nets.size()==4&&b.keys.size()==4);
        System.out.println("PASS "+checks+" Wi-Fi cases");
    }
}
