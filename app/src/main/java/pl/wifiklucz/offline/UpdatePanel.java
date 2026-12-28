package pl.wifiklucz.offline;

import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import java.util.concurrent.*;
import java.text.DateFormat;
import java.util.Date;

/** One instance per activity. Only public release metadata leaves this component. */
final class UpdatePanel {
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
    private final MainActivity screen;
    private final SharedPreferences prefs;
    final String installed;
    private int request;
    private boolean running;
    private TextView status;
    private Button check;
    UpdatePanel(MainActivity activity){
        screen=activity;
        prefs=activity.getSharedPreferences("release-checks",Context.MODE_PRIVATE);
        try{installed=activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException ex){throw new IllegalStateException(ex);}
    }
    void detach(){
        request++;running=false;check=null;status=null;
    }
    private boolean unlocked(){return screen.active&&screen.vault!=null&&!screen.changing&&status!=null;}
    private String previous(){
        long t=prefs.getLong("success",0);
        if(t<=0)return "Źródło wydań   ·   GitHub";
        return "Ostatnio sprawdzono  "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(t));
    }
    void attach(LinearLayout page){
        LinearLayout box=screen.card(page,MainActivity.WHITE,15);
        screen.text(box,"Aktualizacje",19,MainActivity.INK,0,true);
        screen.text(box,"WiFi KeyDock   ·   "+installed,14,MainActivity.GREEN,5,true);
        Switch automatic=screen.toggle(box,"Sprawdzaj po odblokowaniu",prefs.getBoolean("auto",true));
        screen.text(box,"Co najmniej 15 minut między sprawdzeniami. GitHub otrzymuje zapytanie o wydanie bez danych Twojej sieci Wi-Fi.",13,MainActivity.GRAY,2,false);
        status=screen.text(box,running?"Sprawdzam…":previous(),13,MainActivity.GRAY,12,false);
        check=screen.button(box,"Sprawdź aktualizacje",MainActivity.PALE,MainActivity.GREEN,10);
        check.setEnabled(!running);
        check.setOnClickListener(v->start(true));
        automatic.setOnCheckedChangeListener((v,enabled)->{
            prefs.edit().putBoolean("auto",enabled).apply();
            if(enabled)start(true);
            else {request++;running=false;check.setEnabled(true);status.setText("Automatyczne sprawdzanie wyłączone.");}
        });
        if(automatic.isChecked())start(false);
    }
    private void start(boolean manual){
        if(!unlocked()||running)return;
        long now=System.currentTimeMillis();
        if(!manual&&!ReleaseFeed.due(now,prefs.getLong("attempt",0)))return;
        prefs.edit().putLong("attempt",now).apply();
        int id=++request;
        running=true;check.setEnabled(false);status.setText("Sprawdzam…");
        NETWORK.execute(()->{
            ReleaseFeed update=null;
            String message=null;
            try{update=ReleaseFeed.fetch();}
            catch(ReleaseFeed.HttpError e){
                if(e.code==404)message="Brak publicznego wydania na GitHubie.";
                else if(e.code==429||e.code==403)message="GitHub tymczasowo ograniczył dostęp. Spróbuj później.";
                else message="Nie udało się sprawdzić wydania. Spróbuj później.";
            }catch(Exception e){message="Nie udało się sprawdzić aktualizacji. Funkcje lokalne działają bez internetu.";}
            final ReleaseFeed value=update;
            final String error=message;
            screen.runOnUiThread(()->{
                if(request!=id||!unlocked())return;
                running=false;check.setEnabled(true);
                if(value==null){status.setText(manual?error:previous());return;}
                present(value,manual,System.currentTimeMillis());
            });
        });
    }
    void present(ReleaseFeed release,boolean manual,long now){
        if(!unlocked())return;
        prefs.edit().putLong("success",now).apply();
        int comparison=ReleaseFeed.compare(release.version,installed);
        if(comparison<=0){
            status.setText("Masz aktualną wersję. "+previous());
            if(!manual||comparison<0)return;
        }else status.setText("Dostępna wersja "+release.version+" na GitHubie.");
        if(!manual&&!release.shouldPrompt(installed,prefs.getString("skip",""),
            prefs.getString("later",""),prefs.getLong("until",0),now))return;
        if(screen.dialog!=null||screen.bioScan!=null||(!manual&&screen.getCurrentFocus() instanceof EditText))return;
        boolean newer=comparison>0;
        String link=release.download!=null&&newer?release.download:ReleaseFeed.WEB+"/tag/"+release.tag;
        AlertDialog.Builder b=new AlertDialog.Builder(screen)
            .setTitle((newer?"Dostępna aktualizacja ":"WiFi KeyDock ")+release.version)
            .setMessage((newer?"Zainstalowana wersja "+installed+"\n\n":"")+"Co nowego\n\n"+release.notes+
                "\n\nGitHub   ·   "+ReleaseFeed.REPO)
            .setPositiveButton(newer&&release.download!=null?"Pobierz APK":"GitHub",(d,w)->{
                if(!unlocked())return;
                try{screen.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(link)));}
                catch(ActivityNotFoundException ex){screen.toast("Brak przeglądarki do otwarcia GitHuba.");}
            });
        if(newer){
            b.setNegativeButton("Później",(d,w)->remind(release.version))
             .setOnCancelListener(d->remind(release.version))
             .setNeutralButton("Pomiń wersję",(d,w)->{
                 prefs.edit().putString("skip",release.version).apply();
                 screen.toast("Pominięto wersję "+release.version+".");
             });
        }else b.setNegativeButton("Zamknij",null);
        screen.secure(b.create());
    }
    private void remind(String version){
        prefs.edit().remove("skip").putString("later",version)
            .putLong("until",System.currentTimeMillis()+ReleaseFeed.DAY).apply();
        screen.toast("Przypomnienie po 24 godzinach.");
    }
}
