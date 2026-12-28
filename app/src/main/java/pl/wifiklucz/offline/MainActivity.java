package pl.wifiklucz.offline;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.text.method.PasswordTransformationMethod;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import com.google.zxing.common.BitMatrix;
import java.util.Arrays;
import java.util.concurrent.*;
import static android.view.ViewGroup.LayoutParams.*;

public final class MainActivity extends Activity {
    static final int INK=0xff103932, GREEN=0xff006953, LIME=0xffcbfa82, PALE=0xffe6f4ee,
        GRAY=0xff506963, PAPER=0xfff1f5f0, WHITE=Color.WHITE, RED=0xffa1311b;
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    Store store;
    UpdatePanel updates;
    Vault vault;
    int epoch=0;
    boolean active=false,changing=false;
    LinearLayout page;
    AlertDialog dialog;
    Handler timer=new Handler(Looper.getMainLooper());
    final Runnable timeout=()->{if(vault!=null||changing)lock();};
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int r){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(r));return b;}
    <T extends View> T add(LinearLayout parent,T v,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
        if(parent.getOrientation()==LinearLayout.HORIZONTAL){lp.width=0;lp.weight=1;if(parent.getChildCount()>0)lp.setMarginStart(dp(8));}
        lp.topMargin=dp(top);parent.addView(v,lp);return v;
    }
    LinearLayout row(LinearLayout p,int gap){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return add(p,l,gap);}
    LinearLayout card(LinearLayout parent,int color,int gap){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setBackground(bg(color,21));
        l.setPadding(dp(18),dp(17),dp(18),dp(18));return add(parent,l,gap);
    }
    TextView text(LinearLayout p,String label,int sp,int color,int gap,boolean bold){
        TextView t=new TextView(this);t.setText(label);t.setTextSize(sp);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(2),1);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return add(p,t,gap);
    }
    Button button(LinearLayout p,String label,int color,int fg,int gap){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(fg);b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33000000),bg(color,13),null));b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));
        b.setStateListAnimator(null);b.setPadding(dp(5),dp(9),dp(5),dp(9));return add(p,b,gap);
    }
    EditText field(LinearLayout p,String label,boolean pin){
        TextView title=text(p,label,14,INK,16,true);
        EditText e=new EditText(this);e.setId(View.generateViewId());title.setLabelFor(e.getId());
        e.setSingleLine(true);e.setTextColor(INK);e.setBackground(bg(PAPER,12));e.setTextSize(pin?22:17);
        e.setPadding(dp(12),dp(10),dp(12),dp(10));e.setMinHeight(dp(50));e.setSaveEnabled(false);
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        e.setInputType(pin?InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD:
            InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_ACTION_NEXT);
        if(pin){e.setTransformationMethod(PasswordTransformationMethod.getInstance());e.setLetterSpacing(0.18f);
            e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});}
        return add(p,e,6);
    }
    Switch toggle(LinearLayout p,String label,boolean yes){
        Switch sw=new Switch(this);sw.setText(label);sw.setTextSize(15);sw.setTextColor(INK);
        sw.setSwitchPadding(dp(6));sw.setMinHeight(dp(48));sw.setChecked(yes);
        sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{GREEN,GRAY}));
        sw.setTrackTintList(android.content.res.ColorStateList.valueOf(0xffc7dad1));
        return add(p,sw,0);
    }
    void keyboardOff(){
        View focused=getCurrentFocus();
        if(focused!=null)getSystemService(InputMethodManager.class).hideSoftInputFromWindow(focused.getWindowToken(),0);
    }
    void showPage(){
        keyboardOff();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(PAPER);
        scroll.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setFocusableInTouchMode(true);
        int x=Math.max(dp(15),(getResources().getDisplayMetrics().widthPixels-dp(520))/2);
        page.setPadding(x,dp(22),x,dp(34));scroll.addView(page,new ScrollView.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
        setContentView(scroll);page.requestFocus();
        LinearLayout top=row(page,0);
        TextView brand=text(top,"WiFi KeyDock",24,INK,0,true);
        ((LinearLayout.LayoutParams)brand.getLayoutParams()).weight=3;
        TextView badge=text(top,"v"+updates.installed,13,GREEN,0,true);badge.setGravity(Gravity.END);
        text(page,"WPA2-PSK   /   WPA3-Personal",13,GRAY,3,false);
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(null);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(INK);getWindow().setNavigationBarColor(INK);
        store=new Store(this);updates=new UpdatePanel(this);
    }
    // A window can gain focus again when the system prompt closes. Consume
    // the launch request once, so dismissing the prompt always leaves PIN entry.
    private boolean newVisit;
    private Runnable afterFocus;
    private EditText loginPin;
    @Override protected void onStart(){
        super.onStart();newVisit=true;
    }
    @Override protected void onResume(){
        super.onResume();active=true;
        boolean prompt=newVisit;newVisit=false;
        lock(prompt);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused)runAfterFocus();
    }
    private void runAfterFocus(){
        if(!active||!hasWindowFocus()||afterFocus==null)return;
        Runnable task=afterFocus;afterFocus=null;task.run();
    }
    private void focusLoginPin(){
        final EditText field=loginPin;
        if(field==null)return;
        final int token=epoch;
        afterFocus=()->{
            if(token!=epoch||!active||field!=loginPin||bioScan!=null||vault!=null)return;
            field.requestFocus();
            field.post(()->{
                if(token==epoch&&active&&field.hasWindowFocus()&&field.hasFocus()&&bioScan==null)
                    getSystemService(InputMethodManager.class).showSoftInput(field,InputMethodManager.SHOW_IMPLICIT);
            });
        };
        runAfterFocus();
    }
    @Override protected void onPause(){
        updates.detach();active=false;afterFocus=null;loginPin=null;epoch++;pinSession=false;stopScan();timer.removeCallbacks(timeout);vault=null;changing=false;
        if(dialog!=null)dialog.dismiss();dialog=null;keyboardOff();page=null;
        View cover=new View(this);cover.setBackgroundColor(INK);setContentView(cover);super.onPause();
    }
    @Override public void onUserInteraction(){super.onUserInteraction();arm();}
    void arm(){timer.removeCallbacks(timeout);if(vault!=null||changing)timer.postDelayed(timeout,120000);}
    @Override public void onBackPressed(){if(vault!=null||changing)lock();else super.onBackPressed();}
    void lock(){lock(false);}
    void lock(boolean prompt){
        stopScan();pinSession=false;
        if(dialog!=null)dialog.dismiss();dialog=null;vault=null;changing=false;epoch++;
        timer.removeCallbacks(timeout);gate(false,prompt);
    }
    static char[] digits(EditText e){
        Editable content=e.getText();char[] out=new char[content.length()];content.getChars(0,out.length,out,0);
        content.clear();return out;
    }
    static boolean valid(char[] p){if(p.length<6||p.length>12)return false;for(char c:p)if(c<'0'||c>'9')return false;return true;}
    static void wipe(char[]... pins){for(char[] p:pins)Arrays.fill(p,'\0');}
    void gate(boolean change,boolean prompt){
        updates.detach();
        afterFocus=null;loginPin=null;stopScan();pinSession=false;
        changing=change;
        final boolean first=!store.exists()&&!change;
        final boolean available=!first&&!change&&Build.VERSION.SDK_INT>=28&&store.bio.enabled();
        showPage();arm();
        LinearLayout box=card(page,WHITE,23);
        ImageView mark=new ImageView(this);mark.setImageResource(getApplicationInfo().icon);mark.setScaleType(ImageView.ScaleType.FIT_START);
        box.addView(mark,new LinearLayout.LayoutParams(dp(58),dp(58)));
        text(box,change?"Zmień PIN":first?"Utwórz swój PIN":"Odblokuj dostęp",24,INK,16,true);
        text(box,change?"Zachowasz hasło i kod QR. Nowy PIN powinien mieć od 6 do 12 cyfr. Po zmianie włącz biometrię ponownie.":
            first?"Wybierz od 6 do 12 cyfr. Po zapisaniu PIN-u aplikacja wylosuje pierwsze hasło.":available?"Użyj odcisku palca lub wpisz PIN aplikacji.":"Wpisz PIN, aby otworzyć ostatnie zapisane hasło.",15,GRAY,8,false);
        Button biometric=available?button(box,"Odblokuj odciskiem palca",GREEN,WHITE,17):null;
        EditText old=change?field(box,"Obecny PIN",true):null;
        EditText pin=field(box,change?"Nowy PIN":"PIN",true);
        EditText again=first||change?field(box,"Powtórz PIN",true):null;
        EditText last=again==null?pin:again;
        last.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);
        TextView error=text(box,"",14,RED,12,false);error.setVisibility(View.GONE);
        String label=change?"Zapisz nowy PIN":first?"Utwórz PIN i rozpocznij":available?"Odblokuj PIN-em":"Odblokuj";
        Button enter=button(box,label,available?PALE:GREEN,available?GREEN:WHITE,20);
        if(available){
            loginPin=pin;
            pin.setOnFocusChangeListener((v,focused)->{
                if(focused&&loginPin==pin){
                    afterFocus=null;stopScan();biometric.setEnabled(enter.isEnabled());
                }
            });
            biometric.setOnClickListener(v->{
                afterFocus=null;keyboardOff();pin.clearFocus();
                pin.getText().clear();error.setVisibility(View.GONE);scan(false,biometric);
            });
            if(prompt){
                final int launchEpoch=epoch;
                afterFocus=()->{
                    if(launchEpoch==epoch&&loginPin==pin&&biometric.isEnabled()&&!pin.hasFocus()
                            &&pin.length()==0&&bioScan==null&&vault==null)scan(false,biometric);
                };
                page.post(this::runAfterFocus);
            }
        }
        Button cancel=button(box,"Anuluj",PALE,INK,8);cancel.setVisibility(change?View.VISIBLE:View.GONE);
        cancel.setOnClickListener(v->lock());
        text(page,"Dane są szyfrowane na tym urządzeniu. Zachowaj PIN na wypadek niedostępności biometrii. Odinstalowanie aplikacji lub wyczyszczenie jej danych usuwa zapis.",13,GRAY,16,false);
        last.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_DONE&&enter.isEnabled()){enter.performClick();return true;}return false;});
        enter.setOnClickListener(v->{
            afterFocus=null;stopScan();if(available)biometric.setEnabled(true);
            keyboardOff();
            char[] p=digits(pin),repeat=again==null?new char[0]:digits(again),current=old==null?new char[0]:digits(old);
            String msg=null;
            if(store.delay()>0)msg=waitText();
            else if(!valid(p)||(change&&!valid(current)))msg="PIN musi zawierać od 6 do 12 cyfr.";
            else if(again!=null&&!Arrays.equals(p,repeat))msg="Wpisane PIN-y różnią się. Spróbuj ponownie.";
            else if(change&&Arrays.equals(p,current))msg="Wybierz PIN inny niż obecny.";
            if(msg!=null){wipe(p,repeat,current);error.setText(msg);error.setVisibility(View.VISIBLE);return;}
            if(available)biometric.setEnabled(false);
            error.setVisibility(View.GONE);enter.setEnabled(false);cancel.setEnabled(false);enter.setText("Chwila…");
            int token=epoch;
            worker.execute(()->{
                Vault result=null;String problem=null;
                try{result=store.enter(first,change,change?current:p,p);}
                catch(Vault.WrongPin ex){problem=store.delay()>0?waitText():"Nieprawidłowy PIN. Spróbuj ponownie.";}
                catch(Exception ex){problem="Błąd odczytu klucza lub zapisu. Uruchom aplikację ponownie. Nie usuwaj danych.";}
                finally{wipe(p,repeat,current);}
                Vault value=result;String warning=problem;
                runOnUiThread(()->{
                    if(token!=epoch||!active){if(active&&first&&store.exists()&&vault==null&&!changing)lock();return;}
                    if(value==null){if(available)biometric.setEnabled(true);error.setText(warning);error.setVisibility(View.VISIBLE);enter.setEnabled(true);cancel.setEnabled(true);enter.setText(label);return;}
                    vault=value;changing=false;pinSession=true;epoch++;home();if(change)toast("PIN został zmieniony.");
                });
            });
        });
    }
    String waitText(){return "Odczekaj "+((store.delay()+999)/1000)+" s przed kolejną próbą.";}
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    void secure(AlertDialog d){
        dialog=d;d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.setOnDismissListener(x->{if(dialog==d)dialog=null;});d.show();
    }
    boolean save(Vault.Record r){
        stopScan();
        try{vault=store.save(vault.update(r));return true;}
        catch(Exception ex){toast("Nie udało się potwierdzić zapisu. Sprawdź dostępne miejsce.");lock();return false;}
    }
    void copy(String password){
        ClipData c=ClipData.newPlainText("Wi-Fi",password);
        PersistableBundle meta=new PersistableBundle();meta.putBoolean("android.content.extra.IS_SENSITIVE",true);
        c.getDescription().setExtras(meta);
        getSystemService(android.content.ClipboardManager.class).setPrimaryClip(c);
        if(Build.VERSION.SDK_INT<33)toast("Hasło skopiowane do schowka.");
    }
    void showQR(Vault.Record r){
        try{
            BitMatrix m=r.qr();int n=m.getWidth();
            int[] pixels=new int[n*n];for(int y=0;y<n;y++)for(int x=0;x<n;x++)pixels[y*n+x]=m.get(x,y)?Color.BLACK:WHITE;
            ImageView image=new ImageView(this);image.setBackgroundColor(WHITE);
            image.setImageBitmap(Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888));
            image.setAdjustViewBounds(true);image.setContentDescription("Kod QR sieci Wi-Fi");
            image.setMaxHeight(Math.max(dp(130),getResources().getDisplayMetrics().heightPixels-dp(250)));
            secure(new AlertDialog.Builder(this).setTitle(r.ssid).setMessage("Kod zawiera hasło. Pokaż go tylko zaufanym osobom.")
                .setView(image).setPositiveButton("Zamknij",null).create());
        }catch(Exception e){toast("Nie udało się utworzyć kodu QR.");}
    }
    CancellationSignal bioScan;
    boolean pinSession=false;
    void stopScan(){
        CancellationSignal s=bioScan;bioScan=null;
        if(s!=null)s.cancel();
    }
    void biometrics(LinearLayout parent){
        if(Build.VERSION.SDK_INT<28)return;
        boolean on=store.bio.enabled();
        Button action=button(parent,on?"Wyłącz biometrię":"Włącz biometrię",PALE,GREEN,9);
        if(!on&&!pinSession){
            action.setText("Włącz biometrię po zalogowaniu PIN-em");
            action.setOnClickListener(v->lock());return;
        }
        action.setOnClickListener(v->{
            keyboardOff();
            if(store.bio.enabled()){
                try{store.bio.remove();action.setEnabled(false);lock();toast("Biometria wyłączona. Wpisz PIN.");}
                catch(Exception e){toast("Sprawdź stan biometrii po ponownym otwarciu.");lock();}
            }else{
                secure(new AlertDialog.Builder(this).setTitle("Odblokowanie biometryczne")
                    .setMessage("Każdy odcisk zapisany w tym telefonie może dać dostęp do hasła. Android może też dopuścić inną silną metodę biometryczną. PIN aplikacji pozostanie dostępny.")
                    .setPositiveButton("Włącz",(d,w)->scan(true,action))
                    .setNegativeButton("Anuluj",null).create());
            }
        });
    }
    void scan(boolean setup,Button action){
        if(Build.VERSION.SDK_INT<28||!active||bioScan!=null||changing)return;
        if(setup?(vault==null||!pinSession||store.bio.enabled()):(vault!=null||!store.bio.enabled()))return;
        keyboardOff();
        final CancellationSignal signal=new CancellationSignal();
        bioScan=signal;
        final int token=epoch;
        action.setEnabled(false);
        worker.execute(()->{
            javax.crypto.Cipher prepared=null;
            try{prepared=setup?store.bio.startSetup():store.bio.startOpen();}catch(Exception ignored){}
            javax.crypto.Cipher cipher=prepared;
            runOnUiThread(()->{
                if(!active||token!=epoch||bioScan!=signal)return;
                String unavailable=setup?"Nie można włączyć biometrii. Sprawdź, czy telefon ma zapisany odcisk palca.":
                    "Wpisz PIN. W razie zmiany odcisków wyłącz biometrię i włącz ją ponownie.";
                BiometricAccess.Answer answer=(authorized,error)->{
                    if(!active||token!=epoch||bioScan!=signal)return;
                    bioScan=null;action.setEnabled(true);
                    if(authorized==null){
                        if(error!=null)toast(error);
                        if(!setup)focusLoginPin();
                        return;
                    }
                    try{
                        if(setup){
                            if(!pinSession||vault==null)return;
                            store.bio.finishSetup(authorized,vault);
                            action.setText("Wyłącz biometrię");
                            arm();toast("Biometria włączona.");
                        }else{
                            vault=store.bio.finishOpen(authorized,store);
                            pinSession=false;epoch++;home();
                        }
                    }catch(Exception e){toast(unavailable);lock();if(!setup)focusLoginPin();}
                };
                if(cipher==null){answer.done(null,unavailable);return;}
                try{BiometricAccess.Prompt.show(this,setup,cipher,signal,answer);}
                catch(Exception e){answer.done(null,unavailable);}
            });
        });
    }
    void home(){
        afterFocus=null;loginPin=null;arm();showPage();
        Vault.Record r=vault.data;
        LinearLayout hero=card(page,INK,17);
        text(hero,r.ssid.isEmpty()?"Ostatnie hasło":r.ssid,16,LIME,0,true);
        text(hero,r.password.length()+" znaków"+(r.ssid.isEmpty()?"":r.sae?"   ·   WPA3":"   ·   WPA2 / tryb mieszany"),13,0xffc7e4dc,5,false);
        TextView pass=text(hero,"•••• •••• •••• ••••",21,WHITE,14,true);
        pass.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);pass.setTextDirection(View.TEXT_DIRECTION_LTR);
        pass.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);pass.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        LinearLayout actions=row(hero,16);
        Button reveal=button(actions,"Pokaż",LIME,INK,0);
        reveal.setOnClickListener(v->{
            boolean visible=pass.getText().toString().equals(r.password);
            pass.setText(visible?"•••• •••• •••• ••••":r.password);reveal.setText(visible?"Pokaż":"Ukryj");
        });
        button(actions,"Kopiuj",0xff23564d,WHITE,0).setOnClickListener(v->copy(r.password));
        if(!r.ssid.isEmpty())button(hero,"Pokaż kod QR",0xff23564d,WHITE,9).setOnClickListener(v->showQR(r));
        LinearLayout links=row(page,12);
        button(links,"Zmień PIN",WHITE,GREEN,0).setOnClickListener(v->{vault=null;epoch++;gate(true,false);});
        button(links,"Zablokuj",WHITE,GREEN,0).setOnClickListener(v->lock());
        biometrics(page);
        LinearLayout net=card(page,WHITE,12);
        text(net,"Sieć i kod QR",19,INK,0,true);
        EditText ssid=field(net,"Nazwa sieci (SSID)",false);ssid.setText(r.ssid);
        ssid.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        Switch sae=toggle(net,"Tylko WPA3 (SAE)",r.sae);
        text(net,"Dla WPA2 lub trybu mieszanego zostaw tę opcję wyłączoną.",13,GRAY,0,false);
        button(net,"Zapisz sieć i pokaż QR",PALE,GREEN,13).setOnClickListener(v->{
            String name=ssid.getText().toString();
            if(name.isEmpty()||!Vault.validName(name)){ssid.setError("Wpisz nazwę od 1 do 32 bajtów.");return;}
            keyboardOff();
            Vault.Record updated=new Vault.Record(r.password,name,sae.isChecked(),r.simple,r.symbols);
            if(save(updated)){home();showQR(updated);}
        });
        LinearLayout gen=card(page,WHITE,12);
        text(gen,"Nowe hasło",19,INK,0,true);
        TextView count=text(gen,"Długość hasła   ·   "+r.password.length(),15,GREEN,14,true);
        SeekBar slider=add(gen,new SeekBar(this),4);slider.setContentDescription("Długość nowego hasła");
        slider.setMax(63);slider.setMin(16);slider.setProgress(r.password.length());slider.setMinimumHeight(dp(44));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(GREEN));
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int i,boolean user){count.setText("Długość hasła   ·   "+i);}
        });
        LinearLayout lengths=row(gen,0);
        for(int n:new int[]{16,24,32,63})button(lengths,""+n,PALE,GREEN,0).setOnClickListener(v->slider.setProgress(n));
        Switch simple=toggle(gen,"Pomijaj 0, O, o, 1, I i l",r.simple);
        Switch symbols=toggle(gen,"Znaki specjalne",r.symbols);
        button(gen,"Losuj nowe hasło",GREEN,WHITE,6).setOnClickListener(v->{
            if(!ssid.getText().toString().equals(r.ssid)||sae.isChecked()!=r.sae){
                toast("Najpierw zapisz zmiany sieci lub przywróć poprzednie ustawienia.");return;
            }
            secure(new AlertDialog.Builder(this).setTitle("Zastąpić ostatnie hasło?")
                .setMessage("Poprzednie hasło zostanie usunięte. Nowe hasło będzie miało "+slider.getProgress()+" znaków. Ustawienia routera pozostaną bez zmian.")
                .setNegativeButton("Anuluj",null).setPositiveButton("Losuj i zapisz",(d,w)->{
                    if(vault==null||!active)return;
                    String next=Vault.generate(slider.getProgress(),simple.isChecked(),symbols.isChecked());
                    if(save(new Vault.Record(next,r.ssid,r.sae,simple.isChecked(),symbols.isChecked()))){home();toast("Zapisano nowe hasło.");}
                }).create());
        });
        updates.attach(page);
        text(page,"Aplikacja przechowuje tylko ostatnie hasło. Ustaw je też w routerze. Po 2 minutach bezczynności lub po wyjściu aplikacja się zablokuje.",13,GRAY,15,false);
    }
}
