package pl.wifiklucz.offline;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.concurrent.*;

/** Private screen. MainActivity drops its unlocked vault when this activity opens. */
public final class UpdateActivity extends Activity {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private static WeakReference<UpdateActivity> current=new WeakReference<>(null);
    private ReleaseFeed release;
    private PackageInstaller installer;
    private TextView status;
    private ProgressBar bar;
    private Button action;
    private Future<?> job;
    private int session=-1;
    private boolean foreground,waitingSettings,prepared,committed,closed;
    private Intent confirmation;
    private int ink,accent;
    private String t(String pl,String en){return "pl".equals(Locale.getDefault().getLanguage())?pl:en;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    static Intent intent(Context context,ReleaseFeed r){
        if(!r.installable())throw new IllegalArgumentException();
        return new Intent(context,UpdateActivity.class).putExtra("tag",r.tag)
            .putExtra("bytes",r.size).putExtra("digest",r.digest);
    }
    private <T extends View> T add(LinearLayout l,T v,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);
        l.addView(v,lp);return v;
    }
    private TextView line(LinearLayout l,String text,int size,int gap){
        TextView v=add(l,new TextView(this),gap);v.setText(text);v.setTextSize(size);v.setTextColor(ink);
        v.setLineSpacing(dp(2),1);return v;
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        try{
            Intent i=getIntent();
            release=ReleaseFeed.forInstall(i.getStringExtra("tag"),i.getLongExtra("bytes",0),i.getStringExtra("digest"));
            PackageInfo app=getPackageManager().getPackageInfo(getPackageName(),0);
            if(ReleaseFeed.compare(release.version,app.versionName)<=0){finish();return;}
        }catch(Exception e){finish();return;}
        installer=getPackageManager().getPackageInstaller();
        current=new WeakReference<>(this);
        boolean dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        ink=dark?0xffecf7f1:0xff103932;accent=dark?0xff93e2bd:0xff006953;
        ScrollView root=new ScrollView(this);root.setBackgroundColor(dark?0xff102321:0xfff1f5f0);
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(24),dp(34),dp(24),dp(32));root.addView(l);setContentView(root);
        TextView title=line(l,t("Aktualizacja","Update"),26,12);title.setTypeface(Typeface.DEFAULT_BOLD);
        line(l,"WiFi KeyDock  "+release.version+"   ·   "+((release.size+1023)/1024)+" KiB",17,10).setTextColor(accent);
        bar=add(l,new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal),24);
        bar.setMax(100);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        status=line(l,"",16,12);
        line(l,t("Źródło: GitHub · "+ReleaseFeed.REPO,"Source: GitHub · "+ReleaseFeed.REPO),13,18);
        action=add(l,new Button(this),22);action.setAllCaps(false);
        GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(13));bg.setColor(0xff006953);
        action.setBackground(bg);action.setTextColor(0xffffffff);action.setVisibility(View.GONE);
        Button close=add(l,new Button(this),10);close.setAllCaps(false);
        close.setText(t("Wróć do KeyDock","Back to KeyDock"));close.setOnClickListener(v->finish());
        if(saved==null)begin();
        else retry(t("Wznów aktualizację.","Resume the update."));
    }
    private void choice(String message,String label,Runnable next){
        status.setText(message);action.setText(label);action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v->{action.setVisibility(View.GONE);next.run();});
    }
    private void retry(String message){
        bar.setIndeterminate(false);bar.setProgress(0);
        choice(message,t("Spróbuj ponownie","Retry"),this::begin);
    }
    private void begin(){
        if(closed||committed)return;
        if(!getPackageManager().canRequestPackageInstalls()){
            choice(t("Zezwól aplikacji KeyDock 2 na instalowanie aktualizacji z tego źródła. Wróć tutaj po zmianie ustawienia.",
                "Allow KeyDock 2 to install updates from this source, then return here."),
                t("Otwórz ustawienia Androida","Open Android settings"),()->{
                    try{
                        waitingSettings=true;
                        startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:"+getPackageName())));
                    }catch(RuntimeException e){
                        waitingSettings=false;
                        retry(t("W ustawieniach Androida wybierz Instalowanie nieznanych aplikacji → KeyDock 2.",
                            "In Android settings, select Install unknown apps → KeyDock 2."));
                    }
                });
            return;
        }
        action.setVisibility(View.GONE);progress(0);
        job=IO.submit(this::prepare);
    }
    private void progress(int value){
        bar.setProgress(value);
        status.setText(value<100?t("Pobieranie · ","Downloading · ")+value+"%":
            t("Sprawdzam podpis i wersję…","Verifying signature and version…"));
    }
    private static long code(PackageInfo p){
        return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;
    }
    private static Signature[] signers(PackageInfo p){
        if(Build.VERSION.SDK_INT<28)return p.signatures;
        return p.signingInfo==null?null:p.signingInfo.getApkContentsSigners();
    }
    static void validate(PackageManager pm,String name,File file,String version)throws Exception{
        // Android 9 only collects APK archive certificates when GET_SIGNATURES is also set.
        int flags=PackageManager.GET_SIGNATURES;
        if(Build.VERSION.SDK_INT>=28)flags|=PackageManager.GET_SIGNING_CERTIFICATES;
        PackageInfo here=pm.getPackageInfo(name,flags);
        PackageInfo apk=pm.getPackageArchiveInfo(file.getAbsolutePath(),flags);
        if(apk==null||!name.equals(apk.packageName)||!version.equals(apk.versionName)
            ||ReleaseFeed.compare(version,here.versionName)<=0||code(apk)<=code(here))throw new SecurityException();
        Signature[] a=signers(here),b=signers(apk);
        if(a==null||b==null||a.length!=1||b.length!=1||!a[0].equals(b[0]))throw new SecurityException();
    }
    private void abandon(int id){
        if(id>=0)try{installer.abandonSession(id);}catch(RuntimeException ignored){}
    }
    private void prepare(){
        File tmp=null;int id=-1;
        try{
            tmp=File.createTempFile("keydock-update-",".apk",getCacheDir());
            ApkDownload.fetch(release,tmp,n->runOnUiThread(()->{if(!closed)progress(n);}));
            if(Thread.currentThread().isInterrupted())return;
            validate(getPackageManager(),getPackageName(),tmp,release.version);
            PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(getPackageName());params.setSize(release.size);
            if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
            id=installer.createSession(params);
            try(PackageInstaller.Session s=installer.openSession(id);InputStream in=new FileInputStream(tmp);
                OutputStream out=s.openWrite("base.apk",0,release.size)){
                ApkDownload.copy(in,out,release.size,release.digest,n->{});
                s.fsync(out);
            }
            final int ready=id;
            runOnUiThread(()->{
                if(closed||isFinishing()){abandon(ready);return;}
                session=ready;prepared=true;proceed();
            });
            id=-1;
        }catch(Exception e){
            final boolean invalid=e instanceof SecurityException;
            runOnUiThread(()->{if(!closed)retry(invalid?
                t("Pakiet nie przeszedł weryfikacji. Instalacja zablokowana.","Package verification failed. Installation blocked."):
                t("Nie udało się przygotować aktualizacji. Sprawdź połączenie i wolne miejsce.",
                  "Unable to prepare the update. Check your connection and free space."));});
        }finally{
            if(tmp!=null)tmp.delete();
            abandon(id);
        }
    }
    private void proceed(){
        if(!foreground||closed||isFinishing())return;
        if(confirmation!=null){
            Intent next=confirmation;confirmation=null;
            try{startActivity(next);}catch(RuntimeException e){failed();}
        }else if(prepared&&!committed){
            prepared=false;committed=true;
            status.setText(t("Potwierdź aktualizację w instalatorze Androida.","Confirm the update in the Android installer."));
            try(PackageInstaller.Session s=installer.openSession(session)){
                Intent callback=new Intent(this,Result.class).setAction(getPackageName()+".UPDATE."+session);
                int flags=PendingIntent.FLAG_UPDATE_CURRENT;
                if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
                s.commit(PendingIntent.getBroadcast(this,session,callback,flags).getIntentSender());
            }catch(Exception e){failed();}
        }
    }
    private void failed(){
        abandon(session);session=-1;prepared=false;committed=false;
        retry(t("Instalacja anulowana lub zablokowana przez Androida.","Installation canceled or blocked by Android."));
    }
    public static final class Result extends BroadcastReceiver {
        @Override public void onReceive(Context c,Intent intent){
            int id=intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID,-1);
            if(id<0||!(c.getPackageName()+".UPDATE."+id).equals(intent.getAction()))return;
            int result=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
            UpdateActivity a=current.get();
            if(a==null||a.closed||a.session!=id){
                if(result==PackageInstaller.STATUS_PENDING_USER_ACTION)
                    try{c.getPackageManager().getPackageInstaller().abandonSession(id);}catch(RuntimeException ignored){}
                return;
            }
            if(result==PackageInstaller.STATUS_PENDING_USER_ACTION){
                a.confirmation=intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if(a.confirmation==null)a.failed();else a.proceed();
            }else if(result==PackageInstaller.STATUS_SUCCESS){a.session=-1;a.finish();}
            else a.failed();
        }
    }
    @Override protected void onResume(){
        super.onResume();foreground=true;
        if(waitingSettings){waitingSettings=false;begin();}else proceed();
    }
    @Override protected void onPause(){foreground=false;super.onPause();}
    @Override protected void onDestroy(){
        closed=true;if(current.get()==this)current.clear();
        if(job!=null)job.cancel(true);
        if(!committed||confirmation!=null)abandon(session);
        super.onDestroy();
    }
}
