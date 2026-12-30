package pl.wifiklucz.offline;

import android.Manifest;
import android.content.Intent;
import android.content.pm.*;
import android.net.*;
import android.net.wifi.*;
import android.os.Build;
import android.provider.Settings;
import android.widget.*;
import java.net.InetAddress;
import java.util.*;

final class WifiPanel {
    private final MainActivity a;
    private static final String FINE=Manifest.permission.ACCESS_FINE_LOCATION;
    private String current="",chosen="",match="";
    private boolean reopen;
    WifiPanel(MainActivity activity){a=activity;}
    private String t(String pl,String en){return a.t(pl,en);}
    void clear(){current="";chosen="";match="";}
    boolean resume(){
        if(!reopen)return false;
        reopen=false;diagnose();return true;
    }
    void permissionResult(){
        if(a.active&&a.vault!=null)diagnose();else reopen=true;
    }
    private boolean allowed(){return a.checkSelfPermission(FINE)==PackageManager.PERMISSION_GRANTED;}
    private static final class State {
        boolean connected;
        String ssid="",ip="",gateway="",dns="";
        int frequency,rssi=-127;
        String join(String previous,InetAddress address){
            if(address==null||address.isAnyLocalAddress()||address.isLinkLocalAddress())return previous;
            return previous+(previous.isEmpty()?"":"\n")+address.getHostAddress();
        }
    }
    private State read(){
        State s=new State();
        try{
            ConnectivityManager cm=a.getSystemService(ConnectivityManager.class);
            Network wifi=null,active=cm.getActiveNetwork();
            for(Network n:cm.getAllNetworks()){
                NetworkCapabilities c=cm.getNetworkCapabilities(n);
                if(c!=null&&c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)&&!c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)){
                    if(n.equals(active)){wifi=n;break;}
                    if(wifi==null)wifi=n;
                }
            }
            if(wifi!=null){
                s.connected=true;
                LinkProperties link=cm.getLinkProperties(wifi);
                if(link!=null){
                    for(LinkAddress ip:link.getLinkAddresses())s.ip=s.join(s.ip,ip.getAddress());
                    for(RouteInfo r:link.getRoutes())if(r.isDefaultRoute())s.gateway=s.join(s.gateway,r.getGateway());
                    for(InetAddress dns:link.getDnsServers())s.dns=s.join(s.dns,dns);
                }
                WifiManager manager=a.getApplicationContext().getSystemService(WifiManager.class);
                WifiInfo info=manager==null?null:manager.getConnectionInfo();
                if(info!=null&&info.getSupplicantState()==SupplicantState.COMPLETED){
                    if(allowed())s.ssid=WifiFacts.name(info.getSSID());
                    s.frequency=info.getFrequency();s.rssi=info.getRssi();
                }
            }
        }catch(RuntimeException unavailable){/* Devices may hide part of the connection data. */}
        if(!current.equals(s.ssid))chosen="";
        current=s.ssid;
        List<Book.Net> matches=WifiFacts.matches(a.vault.data,current);
        match=matches.size()==1?matches.get(0).id:chosen;
        return s;
    }
    boolean selected(Book.Net n){return n.id.equals(match)&&current.equals(n.ssid)&&allowed();}
    private String band(State s){
        String b=WifiFacts.band(s.frequency);
        return b.isEmpty()?"":t(b.replace('.',','),b)+" GHz";
    }
    void shortcut(){
        State s=read();
        String title=s.ssid.isEmpty()?t("Diagnostyka Wi-Fi","Wi-Fi diagnostics"):s.ssid;
        if(!band(s).isEmpty())title+="  ·  "+band(s);
        Button b=a.button(a.page,title+"   ›",a.WHITE,a.GREEN,9);
        b.setContentDescription(t("Diagnostyka Wi-Fi","Wi-Fi diagnostics")+" · "+title);
        b.setOnClickListener(v->diagnose());
    }
    private void field(LinearLayout box,String title,String value){
        a.text(box,title,13,a.GRAY,12,false);
        a.text(box,value.isEmpty()?"—":value,16,a.INK,3,true);
    }
    void diagnose(){
        if(a.vault==null)return;
        a.header(t("Diagnostyka Wi-Fi","Wi-Fi diagnostics"));
        State s=read();
        LinearLayout box=a.card(a.page,a.WHITE,14);
        a.text(box,!s.connected?t("Brak połączenia Wi-Fi","No Wi-Fi connection"):
            s.ssid.isEmpty()?t("Nazwa sieci niedostępna","Network name unavailable"):s.ssid,21,a.INK,0,true);
        if(s.connected){
            String freq=band(s);
            if(s.frequency>0)freq+=(freq.isEmpty()?"":"  ·  ")+s.frequency+" MHz";
            field(box,t("Pasmo i częstotliwość","Band and frequency"),freq);
            field(box,t("Siła sygnału","Signal strength"),s.rssi>-127&&s.rssi<0?s.rssi+" dBm":"");
            field(box,t("Adres IP","IP address"),s.ip);
            field(box,t("Brama","Gateway"),s.gateway);
            field(box,"DNS",s.dns);
        }
        if(!allowed()){
            a.text(a.page,t("Android wymaga dostępu do dokładnej lokalizacji, aby odczytać nazwę Wi-Fi. KeyDock używa tej zgody do rozpoznania sieci tylko podczas korzystania z aplikacji.",
                "Android requires precise location for Wi-Fi names. KeyDock uses this permission to identify your network only while the app is in use."),14,a.GRAY,14,false);
            a.button(a.page,t("Rozpoznaj sieć","Identify network"),a.GREEN,a.WHITE,9).setOnClickListener(v->{
                try{a.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,FINE},32);}
                catch(RuntimeException e){a.toast(t("Sprawdź uprawnienia aplikacji.","Check app permissions."));}
            });
            a.button(a.page,t("Uprawnienia aplikacji","App permissions"),a.PALE,a.GREEN,8)
                .setOnClickListener(v->launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.getPackageName()))));
        }else if(s.connected&&s.ssid.isEmpty()){
            a.text(a.page,t("Sprawdź, czy lokalizacja w telefonie jest włączona. System może ukryć nazwę sieci.",
                "Check whether location is on. Android may hide the network name."),14,a.GRAY,12,false);
        }
        if(!s.ssid.isEmpty()){
            List<Book.Net> matches=WifiFacts.matches(a.vault.data,s.ssid);
            if(matches.isEmpty()){
                a.button(a.page,t("Dodaj tę sieć","Add this network"),a.GREEN,a.WHITE,12)
                    .setOnClickListener(v->{Book.Net n=new Book.Net();n.ssid=s.ssid;a.edit(n,"",false);});
            }else{
                a.text(a.page,matches.size()==1?t("Zgodna nazwa SSID","Matching SSID"):
                    t("Kilka profili o tej nazwie. Wybierz właściwy wpis.","Multiple profiles match. Choose the correct entry."),15,a.INK,14,true);
                int number=0;
                for(Book.Net n:matches){
                    String name=(matches.size()>1?++number+". ":"")+n.title()+(n.group.isEmpty()?"":" · "+n.group)+" · "+a.modes()[n.mode];
                    a.button(a.page,name,a.PALE,a.GREEN,8).setOnClickListener(v->{chosen=n.id;a.details(n);});
                }
            }
        }
        a.button(a.page,t("Odśwież","Refresh"),a.PALE,a.GREEN,12).setOnClickListener(v->diagnose());
        a.button(a.page,t("Ustawienia Wi-Fi","Wi-Fi settings"),a.WHITE,a.GREEN,8).setOnClickListener(v->settings());
    }
    private void launch(Intent i){
        try{a.startActivity(i);}catch(RuntimeException e){a.toast(t("Otwórz ustawienia telefonu.","Open your device settings."));}
    }
    private void settings(){launch(new Intent(Settings.ACTION_WIFI_SETTINGS));}
    void connect(Book.Net n){
        if(Build.VERSION.SDK_INT<30){settings();return;}
        a.confirm(t("Połącz z siecią","Connect to network"),
            t("Przekazać Androidowi nazwę i hasło sieci „","Share the name and password for “")+n.ssid+
            t("”? System poprosi o zapis lub aktualizację profilu Wi-Fi. Połączenie wybierze Android.",
              "” with Android? You will be asked to save or update the Wi-Fi profile. Android selects the connection."),
            t("Dalej","Continue"),()->{
                try{Modern.add(a,n,a.vault.data.secret(n).value);}
                catch(RuntimeException e){a.toast(t("Użyj ustawień Wi-Fi telefonu.","Use your phone’s Wi-Fi settings."));settings();}
            });
    }
    private static final class Modern {
        static void add(MainActivity a,Book.Net n,String pass){
            WifiNetworkSuggestion.Builder builder=new WifiNetworkSuggestion.Builder().setSsid(n.ssid).setIsHiddenSsid(n.hidden);
            if(n.mode==2)builder.setWpa3Passphrase(pass);else builder.setWpa2Passphrase(pass);
            ArrayList<WifiNetworkSuggestion> list=new ArrayList<>();list.add(builder.build());
            Intent intent=new Intent(Settings.ACTION_WIFI_ADD_NETWORKS);
            ResolveInfo handler=a.getPackageManager().resolveActivity(intent,
                PackageManager.MATCH_SYSTEM_ONLY|PackageManager.MATCH_DEFAULT_ONLY);
            if(handler==null||handler.activityInfo==null)throw new IllegalStateException();
            intent.setClassName(handler.activityInfo.packageName,handler.activityInfo.name);
            a.startActivityForResult(intent.putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST,list),24);
        }
    }
}
