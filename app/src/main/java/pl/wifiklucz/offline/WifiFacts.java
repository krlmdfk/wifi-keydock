package pl.wifiklucz.offline;

import java.util.ArrayList;
import java.util.List;

final class WifiFacts {
    // Android quotes UTF-8 SSIDs. Never interpret a redacted name or hex bytes as a match.
    static String name(String raw){
        if(raw==null||raw.length()<3||!raw.startsWith("\"")||!raw.endsWith("\""))return "";
        return raw.substring(1,raw.length()-1);
    }
    static String band(int mhz){
        if(mhz>=2400&&mhz<=2500)return "2.4";
        if(mhz>=4900&&mhz<5925)return "5";
        if(mhz>=5925&&mhz<=7125)return "6";
        return "";
    }
    static List<Book.Net> matches(Book b,String ssid){
        List<Book.Net> found=new ArrayList<>();
        if(ssid!=null&&!ssid.isEmpty())for(Book.Net n:b.nets.values())if(ssid.equals(n.ssid))found.add(n);
        return found;
    }
}
