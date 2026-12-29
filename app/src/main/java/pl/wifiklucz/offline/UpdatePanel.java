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
        if(t<=0)return screen.t("Źródło wydań   ·   GitHub","Release source   ·   GitHub");
        return screen.t("Ostatnio sprawdzono  ","Last checked  ")+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(t));
    }
    void attach(LinearLayout page){
        LinearLayout box=screen.card(page,screen.WHITE,15);
        screen.text(box,screen.t("Aktualizacje","Updates"),19,screen.INK,0,true);
        screen.text(box,"WiFi KeyDock   ·   "+installed,14,screen.GREEN,5,true);
        Switch automatic=screen.toggle(box,screen.t("Sprawdzaj po odblokowaniu","Check after unlocking"),prefs.getBoolean("auto",true));
        screen.text(box,screen.t("Co najmniej 15 minut między sprawdzeniami. GitHub otrzymuje zapytanie o wydanie bez danych Twojej sieci Wi-Fi.","Checks are at least 15 minutes apart. No Wi-Fi credentials are sent to GitHub."),13,screen.GRAY,2,false);
        status=screen.text(box,running?screen.t("Sprawdzam…","Checking…"):previous(),13,screen.GRAY,12,false);
        check=screen.button(box,screen.t("Sprawdź aktualizacje","Check for updates"),screen.PALE,screen.GREEN,10);
        check.setEnabled(!running);
        check.setOnClickListener(v->start(true));
        automatic.setOnCheckedChangeListener((v,enabled)->{
            prefs.edit().putBoolean("auto",enabled).apply();
            if(enabled)start(true);
            else {request++;running=false;check.setEnabled(true);status.setText(screen.t("Automatyczne sprawdzanie wyłączone.","Automatic checks disabled."));}
        });
        attachProjects(page);
        if(automatic.isChecked())start(false);
    }
    private void attachProjects(LinearLayout page){
        LinearLayout box=screen.card(page,screen.WHITE,15);
        screen.text(box,"GitHub",19,screen.INK,0,true);
        screen.button(box,screen.t("WiFi KeyDock na GitHubie","WiFi KeyDock on GitHub"),
            screen.PALE,screen.GREEN,10).setOnClickListener(v->openLink("https://github.com/"+ReleaseFeed.REPO));
        String title=screen.t("Nasze pozostałe projekty","Our other projects");
        screen.button(box,title,screen.PALE,screen.GREEN,8).setOnClickListener(v->{
            if(!unlocked())return;
            String owner="https://github.com/krlmdfk";
            String sbc=owner+"/sbc5-control-center";
            String[] labels={"SBC5 Control Center",
                screen.t("SBC5 · Integracja Home Assistant","SBC5 · Home Assistant integration"),
                screen.t("SBC5 RC · Wersje testowe","SBC5 RC · Test releases"),
                screen.t("Wszystkie repozytoria","All repositories")};
            String[] links={sbc,sbc+"-integration",sbc+"-rc",owner+"?tab=repositories"};
            screen.secure(new AlertDialog.Builder(screen).setTitle(title)
                .setItems(labels,(dialog,index)->openLink(links[index]))
                .setNegativeButton(screen.t("Anuluj","Cancel"),null).create());
        });
    }
    private void openLink(String url){
        if(!unlocked())return;
        try{screen.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(ActivityNotFoundException ex){
            screen.toast(screen.t("Brak aplikacji do otwarcia GitHuba.","No app available to open GitHub."));
        }
    }
    private void start(boolean manual){
        if(!unlocked()||running)return;
        long now=System.currentTimeMillis();
        if(!manual&&!ReleaseFeed.due(now,prefs.getLong("attempt",0)))return;
        prefs.edit().putLong("attempt",now).apply();
        int id=++request;
        running=true;check.setEnabled(false);status.setText(screen.t("Sprawdzam…","Checking…"));
        NETWORK.execute(()->{
            ReleaseFeed update=null;
            String message=null;
            try{update=ReleaseFeed.fetch();}
            catch(ReleaseFeed.HttpError e){
                if(e.code==404)message=screen.t("Brak publicznego wydania na GitHubie.","No public release available.");
                else if(e.code==429||e.code==403)message=screen.t("GitHub tymczasowo ograniczył dostęp. Spróbuj później.","GitHub request limit reached. Try later.");
                else message=screen.t("Nie udało się sprawdzić wydania. Spróbuj później.","Release check failed. Try later.");
            }catch(Exception e){message=screen.t("Nie udało się sprawdzić aktualizacji. Funkcje lokalne działają bez internetu.","Update check failed. Local features still work offline.");}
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
            status.setText(screen.t("Masz aktualną wersję. ","You are up to date. ")+previous());
            if(!manual||comparison<0)return;
        }else status.setText(screen.t("Dostępna wersja ","Version ")+release.version+screen.t(" na GitHubie."," is available on GitHub."));
        if(!manual&&!release.shouldPrompt(installed,prefs.getString("skip",""),
            prefs.getString("later",""),prefs.getLong("until",0),now))return;
        if(screen.dialog!=null||screen.bioScan!=null||(!manual&&screen.getCurrentFocus() instanceof EditText))return;
        boolean newer=comparison>0;
        boolean update=newer&&release.installable();
        String extra=newer?(update?screen.t("Pobranie w aplikacji. Instalację potwierdzisz w Androidzie.",
            "Download in the app and confirm installation in Android."):screen.t("Brak kompletnego pakietu. Sprawdź ponownie później.",
            "Update package unavailable. Check again later.")):"";
        AlertDialog.Builder b=new AlertDialog.Builder(screen)
            .setTitle((newer?screen.t("Dostępna aktualizacja ","Update available "):"WiFi KeyDock ")+release.version)
            .setMessage((newer?screen.t("Zainstalowana wersja ","Installed version ")+installed+"\n\n":"")+screen.t("Co nowego\n\n","What’s new\n\n")+release.notes+
                "\n\nGitHub   ·   "+ReleaseFeed.REPO+(newer?"\n"+extra:""))
            .setPositiveButton(update?screen.t("Pobierz i zainstaluj","Download and install"):"GitHub",(d,w)->{
                if(!unlocked())return;
                if(update)screen.startActivity(UpdateActivity.intent(screen,release));
                else openLink(ReleaseFeed.WEB+"/tag/"+release.tag);
            });
        if(newer){
            b.setNegativeButton(screen.t("Później","Later"),(d,w)->remind(release.version))
             .setOnCancelListener(d->remind(release.version))
             .setNeutralButton(screen.t("Pomiń wersję","Skip version"),(d,w)->{
                 prefs.edit().putString("skip",release.version).apply();
                 screen.toast(screen.t("Pominięto wersję ","Skipped version ")+release.version+".");
             });
        }else b.setNegativeButton(screen.t("Zamknij","Close"),null);
        screen.secure(b.create());
    }
    private void remind(String version){
        prefs.edit().remove("skip").putString("later",version)
            .putLong("until",System.currentTimeMillis()+ReleaseFeed.DAY).apply();
        screen.toast(screen.t("Przypomnienie po 24 godzinach.","Reminder postponed for 24 hours."));
    }
}
