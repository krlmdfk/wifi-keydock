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
import java.util.*;
import java.io.*;
import java.text.DateFormat;
import android.net.Uri;
import android.provider.Settings;
import android.content.pm.PackageManager;
import android.Manifest;
import java.util.concurrent.*;
import static android.view.ViewGroup.LayoutParams.*;

public final class MainActivity extends Activity {
    int INK=0xff103932, GREEN=0xff006953, LIME=0xffcbfa82, PALE=0xffe6f4ee,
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
    final WifiPanel wifi=new WifiPanel(this);
    Uri qrImage;
    final Dashboard dashboard=new Dashboard(this);
    int tab;
    LinearLayout nav;
    void showPage(){showPage(false);}
    void showPage(boolean primary){
        stopCamera();updates.detach();
        keyboardOff();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(PAPER);
        scroll.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setFocusableInTouchMode(true);
        int x=Math.max(dp(15),(getResources().getDisplayMetrics().widthPixels-dp(520))/2);
        page.setPadding(x,dp(22),x,dp(34));scroll.addView(page,new ScrollView.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
        nav=null;
        if(primary){
            LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
            root.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
            nav=dashboard.navigation();root.addView(nav,new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
            setContentView(root);page.requestFocus();
            page.setAlpha(.65f);page.animate().alpha(1).setDuration(150).start();
            return;
        }
        setContentView(scroll);page.requestFocus();
        if(vault!=null)return;
        LinearLayout top=row(page,0);
        TextView brand=text(top,"WiFi KeyDock",24,INK,0,true);
        ((LinearLayout.LayoutParams)brand.getLayoutParams()).weight=3;
        TextView badge=text(top,"v"+updates.installed,13,GREEN,0,true);badge.setGravity(Gravity.END);
        text(page,"WPA2-PSK   /   WPA3-Personal",13,GRAY,3,false);
    }
    @Override protected void onCreate(Bundle b){
        dark=(getResources().getConfiguration().uiMode&48)==32;
        if(dark){
            setTheme(android.R.style.Theme_Material_NoActionBar);
            INK=0xffeff8f5;GREEN=0xff76e5bf;WHITE=0xff1a302d;PALE=0xff27453d;GRAY=0xffb0c9c1;PAPER=0xff0c1e1b;RED=0xffff9a87;
        }
        super.onCreate(null);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(0xff103932);getWindow().setNavigationBarColor(0xff103932);
        dashboard.palette(config().getInt("palette",0));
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
        clearScreen();updates.detach();active=false;afterFocus=null;loginPin=null;epoch++;pinSession=false;stopScan();timer.removeCallbacks(timeout);vault=null;changing=false;
        if(dialog!=null)dialog.dismiss();dialog=null;keyboardOff();page=null;
        View cover=new View(this);cover.setBackgroundColor(INK);setContentView(cover);super.onPause();
    }
    @Override public void onUserInteraction(){super.onUserInteraction();arm();}
    void arm(){timer.removeCallbacks(timeout);if(vault!=null||changing)timer.postDelayed(timeout,config().getInt("seconds",120)*1000L);}
    @Override public void onBackPressed(){if(vault!=null&&sub)dashboard.back();
        else if(vault!=null&&tab!=0)home();
        else if(vault!=null||changing)lock();
        else super.onBackPressed();}
    void lock(){lock(false);}
    void lock(boolean prompt){
        clearScreen();stopScan();pinSession=false;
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
        text(box,change?t("Zmień PIN","Change PIN"):first?t("Utwórz swój PIN","Create your PIN"):t("Odblokuj dostęp","Unlock vault"),24,INK,16,true);
        text(box,change?t("Zachowasz wszystkie sieci. Nowy PIN powinien mieć od 6 do 12 cyfr. Po zmianie włącz biometrię ponownie.","Your networks will be kept. Use 6–12 digits, then enable biometrics again."):
            first?t("Wybierz od 6 do 12 cyfr. Ten PIN otworzy wszystkie zapisane sieci.","Choose 6–12 digits. This PIN unlocks all your networks."):available?t("Użyj odcisku palca lub wpisz PIN aplikacji.","Use your fingerprint or enter the app PIN."):t("Wpisz PIN, aby otworzyć sejf sieci.","Enter your PIN to unlock your networks."),15,GRAY,8,false);
        Button biometric=available?button(box,t("Odblokuj odciskiem palca","Unlock with fingerprint"),GREEN,WHITE,17):null;
        EditText old=change?field(box,t("Obecny PIN","Current PIN"),true):null;
        EditText pin=field(box,change?t("Nowy PIN","New PIN"):"PIN",true);
        EditText again=first||change?field(box,t("Powtórz PIN","Repeat PIN"),true):null;
        EditText last=again==null?pin:again;
        last.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_DONE);
        TextView error=text(box,"",14,RED,12,false);error.setVisibility(View.GONE);
        String label=change?t("Zapisz nowy PIN","Save new PIN"):first?t("Utwórz PIN i rozpocznij","Create PIN and start"):available?t("Odblokuj PIN-em","Unlock with PIN"):t("Odblokuj","Unlock");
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
        Button cancel=button(box,t("Anuluj","Cancel"),PALE,INK,8);cancel.setVisibility(change?View.VISIBLE:View.GONE);
        cancel.setOnClickListener(v->lock());
        text(page,t("Dane są szyfrowane na tym urządzeniu. Zachowaj PIN na wypadek niedostępności biometrii. Odinstalowanie aplikacji lub wyczyszczenie jej danych usuwa zapis.","Data is encrypted on this device. Keep your PIN in case biometrics are unavailable. Uninstalling or clearing app data deletes the vault."),13,GRAY,16,false);
        last.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_DONE&&enter.isEnabled()){enter.performClick();return true;}return false;});
        enter.setOnClickListener(v->{
            afterFocus=null;stopScan();if(available)biometric.setEnabled(true);
            keyboardOff();
            char[] p=digits(pin),repeat=again==null?new char[0]:digits(again),current=old==null?new char[0]:digits(old);
            String msg=null;
            if(store.delay()>0)msg=waitText();
            else if(!valid(p)||(change&&!valid(current)))msg=t("PIN musi zawierać od 6 do 12 cyfr.","Enter a PIN of 6–12 digits.");
            else if(again!=null&&!Arrays.equals(p,repeat))msg=t("Wpisane PIN-y różnią się. Spróbuj ponownie.","PINs do not match. Try again.");
            else if(change&&Arrays.equals(p,current))msg=t("Wybierz PIN inny niż obecny.","Choose a different PIN.");
            if(msg!=null){wipe(p,repeat,current);error.setText(msg);error.setVisibility(View.VISIBLE);return;}
            if(available)biometric.setEnabled(false);
            error.setVisibility(View.GONE);enter.setEnabled(false);cancel.setEnabled(false);enter.setText(t("Chwila…","Please wait…"));
            int token=epoch;
            worker.execute(()->{
                Vault result=null;String problem=null;
                try{result=store.enter(first,change,change?current:p,p);}
                catch(Vault.WrongPin ex){problem=store.delay()>0?waitText():t("Nieprawidłowy PIN. Spróbuj ponownie.","Incorrect PIN. Try again.");}
                catch(Exception ex){problem=t("Błąd odczytu klucza lub zapisu. Uruchom aplikację ponownie. Nie usuwaj danych.","Storage or key error. Restart the app. Do not clear its data.");}
                finally{wipe(p,repeat,current);}
                Vault value=result;String warning=problem;
                runOnUiThread(()->{
                    if(token!=epoch||!active){if(active&&first&&store.exists()&&vault==null&&!changing)lock();return;}
                    if(value==null){if(available)biometric.setEnabled(true);error.setText(warning);error.setVisibility(View.VISIBLE);enter.setEnabled(true);cancel.setEnabled(true);enter.setText(label);return;}
                    vault=value;changing=false;pinSession=true;epoch++;home();if(change)toast(t("PIN został zmieniony.","PIN updated."));
                });
            });
        });
    }
    String waitText(){return t("Odczekaj ","Wait ")+((store.delay()+999)/1000)+t(" s przed kolejną próbą."," s before trying again.");}
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    void secure(AlertDialog d){
        dialog=d;d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.setOnDismissListener(x->{if(dialog==d)dialog=null;});d.show();
    }
    boolean save(Book r){
        stopScan();
        try{vault=store.save(vault.update(r));return true;}
        catch(Exception ex){toast(t("Nie udało się potwierdzić zapisu. Sprawdź dostępne miejsce.","Could not confirm the save. Check free space."));lock();return false;}
    }
    void copy(String password){
        ClipData c=ClipData.newPlainText("Wi-Fi",password);
        PersistableBundle meta=new PersistableBundle();meta.putBoolean("android.content.extra.IS_SENSITIVE",true);
        c.getDescription().setExtras(meta);
        android.content.ClipboardManager cm=getSystemService(android.content.ClipboardManager.class);
        String mark=UUID.randomUUID().toString();
        meta.putString("clip_id",mark);c.getDescription().setExtras(meta);
        cm.setPrimaryClip(c);
        timer.postDelayed(()->{
            try{
                ClipDescription desc=cm.getPrimaryClipDescription();
                if(desc!=null&&desc.getExtras()!=null&&mark.equals(desc.getExtras().getString("clip_id"))){
                    if(Build.VERSION.SDK_INT>=28)cm.clearPrimaryClip();
                    else cm.setPrimaryClip(ClipData.newPlainText("",""));
                }
            }catch(RuntimeException ignored){}
        },30000);
        if(Build.VERSION.SDK_INT<33)toast(t("Hasło skopiowane do schowka.","Password copied to clipboard."));
    }
    void showQR(Vault.Record r,boolean guest){
        try{
            BitMatrix m=r.qr();int n=m.getWidth();
            int[] pixels=new int[n*n];for(int y=0;y<n;y++)for(int x=0;x<n;x++)pixels[y*n+x]=m.get(x,y)?Color.BLACK:Color.WHITE;
            ImageView image=new ImageView(this);image.setBackgroundColor(Color.WHITE);
            image.setImageBitmap(Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888));
            image.setAdjustViewBounds(true);image.setContentDescription(t("Kod QR sieci Wi-Fi","Wi-Fi QR code"));
            image.setMaxHeight(Math.max(dp(130),getResources().getDisplayMetrics().heightPixels-dp(250)));
            if(guest){lock();keyboardOff();}
            secure(new AlertDialog.Builder(this).setTitle(r.ssid).setMessage(t("Kod zawiera hasło. Pokaż go tylko zaufanym osobom.","This code contains the password. Only show it to people you trust."))
                .setView(image).setPositiveButton(t("Zamknij","Close"),null).create());
        }catch(Exception e){toast(t("Nie udało się utworzyć kodu QR.","Could not create QR code."));}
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
        Button action=button(parent,on?t("Wyłącz biometrię","Disable biometrics"):t("Włącz biometrię","Enable biometrics"),PALE,GREEN,9);
        if(!on&&!pinSession){
            action.setText(t("Włącz biometrię po zalogowaniu PIN-em","Sign in with PIN to enable biometrics"));
            action.setOnClickListener(v->lock());return;
        }
        action.setOnClickListener(v->{
            keyboardOff();
            if(store.bio.enabled()){
                try{store.bio.remove();action.setEnabled(false);lock();toast(t("Biometria wyłączona. Wpisz PIN.","Biometrics disabled. Enter your PIN."));}
                catch(Exception e){toast(t("Sprawdź stan biometrii po ponownym otwarciu.","Check biometric status after reopening."));lock();}
            }else{
                secure(new AlertDialog.Builder(this).setTitle(t("Odblokowanie biometryczne","Biometric unlock"))
                    .setMessage(t("Każdy odcisk zapisany w tym telefonie może dać dostęp do wszystkich haseł. Android może też dopuścić inną silną metodę biometryczną. PIN aplikacji pozostanie dostępny.","Any fingerprint enrolled on this device can unlock all passwords. Android may also allow other strong biometrics. Your app PIN remains available."))
                    .setPositiveButton(t("Włącz","Enable"),(d,w)->scan(true,action))
                    .setNegativeButton(t("Anuluj","Cancel"),null).create());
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
                String unavailable=setup?t("Nie można włączyć biometrii. Sprawdź, czy telefon ma zapisany odcisk palca.","Could not enable biometrics. Check enrolled fingerprints."):
                    t("Wpisz PIN. W razie zmiany odcisków wyłącz biometrię i włącz ją ponownie.","Enter your PIN. If fingerprints changed, disable and re-enable biometrics.");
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
                            action.setText(t("Wyłącz biometrię","Disable biometrics"));
                            arm();toast(t("Biometria włączona.","Biometrics enabled."));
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
    boolean dark,sub;
    final boolean pl=Locale.getDefault().getLanguage().equals("pl");
    String t(String polish,String english){return pl?polish:english;}
    SharedPreferences config(){return getSharedPreferences("preferences",MODE_PRIVATE);}
    String[] modes() {return new String[]{"WPA2","WPA2 / WPA3","WPA3 · SAE"};}
    String date(long at){return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(at));}
    String value(EditText v){return v.getText().toString();}
    EditText input(LinearLayout box,String title,String s,int limit){
        EditText e=field(box,title,false);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});e.setText(s);return e;
    }
    EditText password(LinearLayout box,String title,String s,int limit){
        EditText e=input(box,title,s,limit);
        e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setTypeface(Typeface.MONOSPACE);return e;
    }
    void visible(EditText e,Button b){
        b.setOnClickListener(v->{
            boolean show=e.getTransformationMethod()!=null;
            e.setTransformationMethod(show?null:PasswordTransformationMethod.getInstance());
            e.setSelection(e.length());b.setText(show?t("Ukryj","Hide"):t("Pokaż","Show"));
        });
    }
    void confirm(String title,String message,String yes,Runnable run){
        secure(new AlertDialog.Builder(this).setTitle(title).setMessage(message)
            .setPositiveButton(yes,(d,w)->{if(vault!=null)run.run();}).setNegativeButton(t("Anuluj","Cancel"),null).create());
    }
    void pick(String label,String[] values,int chosen,java.util.function.IntConsumer listener){
        secure(new AlertDialog.Builder(this).setTitle(label).setSingleChoiceItems(values,chosen,(d,i)->{
            d.dismiss();if(vault!=null)listener.accept(i);
        }).setNegativeButton(t("Anuluj","Cancel"),null).create());
    }
    void header(String title){
        sub=true;showPage();arm();
        LinearLayout tools=row(page,0);
        button(tools,"‹  "+dashboard.label(tab==2?1:tab),PALE,GREEN,0).setOnClickListener(v->dashboard.back());
        button(tools,t("Zablokuj","Lock"),PALE,GREEN,0).setOnClickListener(v->lock());
        text(page,title,26,INK,20,true);
    }
    void watch(EditText field,Runnable changed){
        field.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){changed.run();}
        });
    }
    String filterGroup="";
    int sort;
    void home(){
        if(vault==null)return;
        if(qrImage!=null){Uri file=qrImage;qrImage=null;ImageQR.open(this,file);return;}
        if(wifi.resume())return;
        if(importUri!=null){Uri file=importUri;importUri=null;restore(file);return;}
        if(wantCamera){wantCamera=false;scanner();return;}
        dashboard.start();
    }
    void networks(){
        if(vault==null)return;
        dashboard.top(1,t("Moje sieci","Networks")+"  ·  "+vault.data.nets.size());
        dashboard.actions();
        wifi.shortcut();
        if(vault.data.nets.isEmpty()){
            LinearLayout empty=card(page,WHITE,19);
            text(empty,t("Zacznij od pierwszej sieci","Add your first network"),21,INK,0,true);
            text(empty,t("Wpisz nazwę i hasło lub zeskanuj kod Wi-Fi. Jeśli korzystasz z wersji 1.2, przepisz jej dane przed usunięciem starej aplikacji.",
                "Enter a network and password or scan a Wi-Fi code. Copy your details from version 1.2 before removing the old app."),15,GRAY,10,false);
            button(empty,t("Przywróć kopię","Restore backup"),PALE,GREEN,15).setOnClickListener(v->openBackup());
        }else{
            TreeSet<String> groups=new TreeSet<>();
            for(Book.Net n:vault.data.nets.values())if(!n.group.isEmpty())groups.add(n.group);
            if(!groups.contains(filterGroup))filterGroup="";
            EditText q=input(page,t("Szukaj nazwy, SSID lub grupy","Search by name, SSID or group"),"",100);
            q.setHint(t("np. Dom","e.g. Home"));q.setHintTextColor(GRAY);
            LinearLayout options=row(page,10);
            String[] order={t("★ Ulubione","★ Favorites"),"A – Z",t("Ostatnia zmiana","Last changed"),t("Grupa","Group")};
            Button sortBy=button(options,order[sort],WHITE,GREEN,0);
            String every=t("Wszystkie grupy","All groups");
            Button group=button(options,filterGroup.isEmpty()?every:filterGroup,WHITE,GREEN,0);
            LinearLayout list=add(page,new LinearLayout(this),0);list.setOrientation(LinearLayout.VERTICAL);
            Runnable refresh=()->renderList(list,value(q));
            watch(q,refresh);
            sortBy.setOnClickListener(v->pick(t("Sortuj","Sort"),order,sort,i->{sort=i;sortBy.setText(order[i]);refresh.run();}));
            group.setOnClickListener(v->{
                List<String> all=new ArrayList<>(groups);all.add(0,every);
                pick(t("Grupa","Group"),all.toArray(new String[0]),filterGroup.isEmpty()?0:all.indexOf(filterGroup),
                    i->{filterGroup=i==0?"":all.get(i);group.setText(all.get(i));refresh.run();});
            });
            refresh.run();
        }
        updates.attach(page);
    }
    void renderList(LinearLayout list,String query){
        if(vault==null)return;
        list.removeAllViews();Book b=vault.data;ArrayList<Book.Net> nets=new ArrayList<>(b.nets.values());
        Comparator<Book.Net> byName=(a,c)->a.title().compareToIgnoreCase(c.title());
        Comparator<Book.Net> order=sort==0?(a,c)->Boolean.compare(c.favorite,a.favorite):
            sort==2?(a,c)->Long.compare(b.secret(c).changed,b.secret(a).changed):
            sort==3?(a,c)->a.group.compareToIgnoreCase(c.group):byName;
        nets.sort(order.thenComparing(byName));
        for(Book.Net n:nets){
            if(!filterGroup.isEmpty()&&!n.group.equals(filterGroup))continue;
            if(!(n.title()+" "+n.ssid+" "+n.group).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))continue;
            LinearLayout item=card(list,WHITE,12);
            LinearLayout line=row(item,0);
            TextView title=text(line,n.title(),20,INK,0,true);
            ((LinearLayout.LayoutParams)title.getLayoutParams()).weight=4;
            button(line,n.favorite?"★":"☆",PALE,GREEN,0).setOnClickListener(v->{
                Book.Net x=n.copy();x.favorite=!x.favorite;
                if(save(b.put(x,b.secret(n).value,n.key,false)))renderList(list,query);
            });
            text(item,(n.name.isEmpty()?"":n.ssid+"  ·  ")+modes()[n.mode]+(n.group.isEmpty()?"":"  ·  "+n.group),14,GRAY,3,false);
            if(wifi.selected(n))text(item,t("●  Zgodna nazwa aktywnej sieci","●  Active SSID match"),14,GREEN,7,true);
            int linked=b.uses(n.key);
            if(linked>1)text(item,t("Wspólne hasło · ","Shared password · ")+linked,13,GREEN,6,true);
            if(b.duplicate(n))text(item,t("Powtórzone hasło w innym profilu","Password reused in another profile"),13,RED,6,true);
            if(n.days>0&&System.currentTimeMillis()-b.secret(n).changed>=n.days*86400000L)
                text(item,t("Czas zmienić hasło","Password change due"),14,RED,6,true);
            LinearLayout actions=row(item,12);
            button(actions,t("Otwórz","Open"),PALE,GREEN,0).setOnClickListener(v->details(n));
            button(actions,t("Kopiuj","Copy"),PALE,GREEN,0).setOnClickListener(v->copy(b.secret(n).value));
            button(actions,"QR",GREEN,WHITE,0).setOnClickListener(v->showQR(b.qrRecord(n),false));
        }
        if(list.getChildCount()==0)text(list,t("Brak wyników","No matches"),16,GRAY,20,false);
    }
    void details(Book.Net n){
        header(n.title());Book book=vault.data;Book.Secret k=book.secret(n);
        LinearLayout b=card(page,WHITE,14);
        text(b,n.ssid+"  ·  "+modes()[n.mode]+(n.hidden?t(" · ukryta"," · hidden"):""),16,GREEN,0,true);
        if(!n.group.isEmpty())text(b,n.group,15,GRAY,8,false);
        EditText secret=password(b,t("Hasło Wi-Fi","Wi-Fi password"),k.value,128);secret.setKeyListener(null);secret.setTransformationMethod(PasswordTransformationMethod.getInstance());secret.setFocusable(false);
        LinearLayout r=row(b,9);
        visible(secret,button(r,t("Pokaż","Show"),PALE,GREEN,0));
        button(r,t("Kopiuj","Copy"),PALE,GREEN,0).setOnClickListener(v->copy(k.value));
        button(b,Build.VERSION.SDK_INT>=30?t("Połącz z siecią","Connect to network"):t("Otwórz ustawienia Wi-Fi","Open Wi-Fi settings"),PALE,GREEN,10)
            .setOnClickListener(v->wifi.connect(n));
        button(b,t("Pokaż kod QR","Show QR code"),GREEN,WHITE,14).setOnClickListener(v->showQR(book.qrRecord(n),false));
        button(b,t("QR dla gościa i zablokuj","Guest QR and lock"),PALE,GREEN,8).setOnClickListener(v->showQR(book.qrRecord(n),true));
        text(b,t("Utworzono  ","Created  ")+date(n.created)+"\n"+t("Zmiana hasła  ","Password set  ")+date(k.changed),14,GRAY,16,false);
        if(!n.notes.isEmpty())text(b,n.notes,15,INK,12,false);
        if(book.uses(n.key)>1)text(b,t("Wspólne hasło z","Shared with")+linkedNames(n),15,GREEN,12,true);
        if(!k.old.isEmpty())button(b,t("Pokaż poprzednie hasła","Show password history"),PALE,GREEN,12)
            .setOnClickListener(v->secure(new AlertDialog.Builder(this).setTitle(t("Historia haseł","Password history"))
                .setMessage(TextUtils.join("\n\n",k.old)).setPositiveButton("OK",null).create()));
        button(page,t("Edytuj sieć","Edit network"),GREEN,WHITE,14).setOnClickListener(v->edit(n.copy(),k.value,false));
        button(page,t("Usuń sieć","Delete network"),WHITE,RED,8).setOnClickListener(v->confirm(t("Usunąć profil?","Delete profile?"),
            n.title()+"\n"+t("Inne sieci pozostaną bez zmian.","Other networks will stay unchanged."),t("Usuń","Delete"),
            ()->{if(save(book.remove(n.id)))dashboard.back();}));
    }
    String linkedNames(Book.Net n){
        StringBuilder s=new StringBuilder();for(Book.Net a:vault.data.nets.values())if(a.key.equals(n.key)&&!a.id.equals(n.id))s.append("\n• ").append(a.title()).append("  ·  ").append(a.ssid);
        return s.toString();
    }
    /** Shared, local display for backup passwords and Wi-Fi network passwords. */
    final class StrengthMeter {
        final TextView label,tip;
        final View[] bars=new View[3];
        StrengthMeter(LinearLayout parent){
            label=text(parent,"",15,GRAY,10,true);
            label.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            LinearLayout strip=row(parent,6);
            for(int i=0;i<bars.length;i++){
                bars[i]=add(strip,new View(MainActivity.this),0);
                bars[i].getLayoutParams().height=dp(6);
                bars[i].setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            tip=text(parent,"",13,GRAY,6,false);
        }
        void update(CharSequence password,boolean meetsRules){
            PasswordStrength score=new PasswordStrength(password);
            int color=GRAY,lit=0;
            String level="—";
            switch(score.level){
                case WEAK: level=t("Słabe","Weak");color=RED;lit=1;break;
                case MEDIUM: level=t("Średnie","Medium");color=dark?0xffffc269:0xff935201;lit=2;break;
                case STRONG: level=t("Mocne","Strong");color=GREEN;lit=3;break;
                default:break;
            }
            String caption=t("Siła hasła · ","Password strength · ")+level;
            if(!TextUtils.equals(label.getText(),caption))label.setText(caption);
            label.setTextColor(color);
            for(int i=0;i<bars.length;i++)bars[i].setBackground(bg(i<lit?color:(dark?0xff425956:0xffd9e3de),3));
            String hint="";
            if(meetsRules&&score.level!=PasswordStrength.Level.EMPTY){
                if(score.predictable)hint=t("Unikaj powtórzeń, sekwencji i popularnych słów.",
                    "Avoid repetition, sequences and common words.");
                else if(score.level!=PasswordStrength.Level.STRONG)hint=t("Spróbuj użyć co najmniej 16 zróżnicowanych znaków.",
                    "Try at least 16 varied characters.");
                else hint=t("Ocena orientacyjna. Użyj hasła tylko w jednym miejscu.",
                    "Estimate only. Use this password in one place.");
            }
            tip.setText(hint);tip.setVisibility(hint.isEmpty()?View.GONE:View.VISIBLE);
        }
    }
    void edit(Book.Net n,String initial,boolean generated){
        Book b=vault.data;Book.Net old=b.nets.get(n.id);
        if(generated)dashboard.top(2,"Generator");
        else header(old!=null?t("Edytuj sieć","Edit network"):t("Dodaj sieć","Add network"));
        LinearLayout box=card(page,WHITE,14);
        EditText ssid=input(box,t("Nazwa sieci (SSID)","Network name (SSID)"),n.ssid,128);
        Button mode=button(box,modes()[n.mode],PALE,GREEN,12);
        mode.setOnClickListener(v->pick(t("Zabezpieczenia","Security"),modes(),n.mode,
            i->{n.mode=i;mode.setText(modes()[i]);}));
        EditText pass=password(box,t("Hasło Wi-Fi","Wi-Fi password"),initial,256);
        StrengthMeter strength=new StrengthMeter(box);
        TextView wifiHint=text(box,"",14,GRAY,7,false);
        TextView sharing=text(box,"",13,GRAY,6,false);
        String[] link={old==null?null:old.key};
        Runnable meter=()->{
            String s=value(pass);
            if(link[0]!=null&&!b.keys.get(link[0]).value.equals(s))link[0]=null;
            boolean valid=Book.validPassword(s);
            strength.update(s,valid);
            String hint=s.isEmpty()?t("Wpisz 8–63 bajty UTF-8","Enter 8–63 UTF-8 bytes"):
                s.length()<8?t("Za krótkie hasło. Minimum 8 znaków.","Too short. Use at least 8 characters."):
                s.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>63?
                    t("Skróć hasło do 63 bajtów UTF-8.","Shorten the password to 63 UTF-8 bytes."):
                    t("Usuń znaki sterujące.","Remove control characters.");
            wifiHint.setVisibility(valid?View.GONE:View.VISIBLE);
            wifiHint.setTextColor(s.isEmpty()?GRAY:RED);
            wifiHint.setText(hint);
            boolean linked=link[0]!=null&&(b.uses(link[0])>1||old==null||!link[0].equals(old.key));
            boolean duplicate=false;
            for(Map.Entry<String,Book.Secret> e:b.keys.entrySet())if(!e.getKey().equals(link[0])&&e.getValue().value.equals(s)){
                duplicate=true;break;}
            sharing.setTextColor(duplicate?RED:GREEN);
            sharing.setVisibility(linked||duplicate?View.VISIBLE:View.GONE);
            sharing.setText((linked?t("Wspólne hasło","Shared password"):"")+(linked&&duplicate?"\n":"")+
                (duplicate?t("Hasło występuje w innym profilu","Password used in another profile"):""));
        };
        watch(pass,meter);meter.run();
        LinearLayout r=row(box,10);
        visible(pass,button(r,t("Pokaż","Show"),PALE,GREEN,0));
        button(r,t("Kopiuj","Copy"),PALE,GREEN,0).setOnClickListener(v->{if(Book.validPassword(value(pass)))copy(value(pass));});
        if(b.nets.size()>(old==null?0:1)){
            button(box,t("Połącz z hasłem innej sieci","Link to another password"),PALE,GREEN,9).setOnClickListener(v->{
                ArrayList<Book.Net> options=new ArrayList<>(b.nets.values());options.remove(old);
                String[] choices=new String[options.size()];
                for(int i=0;i<choices.length;i++){
                    Book.Net other=options.get(i);choices[i]=other.title()+" · "+other.ssid+" · "+other.group;
                }
                pick(t("Wybierz sieć do połączenia","Choose a network"),choices,-1,i->{
                    Book.Net other=options.get(i);pass.setText(b.secret(other).value);link[0]=other.key;meter.run();
                });
            });
        }
        if(old!=null&&b.uses(old.key)>1)text(box,t("Obecnie połączone z","Currently linked to")+linkedNames(old),14,GRAY,10,false);
        LinearLayout gen=card(page,WHITE,12);
        TextView len=text(gen,"",16,INK,0,true);
        SeekBar range=new SeekBar(this);range.setMax(47);range.setProgress(n.length-16);range.setMinimumHeight(dp(44));add(gen,range,4);
        Runnable length=()->len.setText(t("Generator · długość ","Generator · length ")+(range.getProgress()+16));
        range.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int i,boolean user){length.run();}
        });length.run();
        Switch simple=toggle(gen,t("Pomiń podobne znaki","Avoid similar characters"),n.simple);
        Switch symbols=toggle(gen,t("Znaki specjalne","Symbols"),n.symbols);
        button(gen,t("Wylosuj hasło","Generate password"),PALE,GREEN,6).setOnClickListener(v->{
            pass.setText(Vault.generate(16+range.getProgress(),simple.isChecked(),symbols.isChecked()));
            meter.run();keyboardOff();pass.requestFocus();pass.requestRectangleOnScreen(new Rect(0,0,pass.getWidth(),pass.getHeight()));
        });
        text(gen,t("Zapis w aplikacji nie zmienia ustawień routera.","Saving here does not change the router."),13,GRAY,8,false);
        LinearLayout extra=card(page,WHITE,12);
        EditText name=input(extra,t("Własna nazwa (opcjonalnie)","Label (optional)"),n.name,80);
        EditText group=input(extra,t("Grupa","Group"),n.group,48);
        EditText notes=input(extra,t("Notatki","Notes"),n.notes,500);
        Switch hidden=toggle(extra,t("Ukryty SSID","Hidden SSID"),n.hidden);
        Switch favorite=toggle(extra,t("Ulubiona","Favorite"),n.favorite);
        int[] days={0,7,30,90,180,365};
        String[] reminders=new String[days.length];int chosen=0;
        for(int i=0;i<days.length;i++){
            if(days[i]==n.days)chosen=i;
            reminders[i]=i==0?t("Bez przypomnienia","No reminder"):t("Zmień hasło po ","Change after ")+days[i]+t(" dniach"," days");
        }
        Button reminder=button(extra,reminders[chosen],PALE,GREEN,4);
        reminder.setOnClickListener(v->pick(t("Przypomnienie na liście","List reminder"),reminders,-1,
            i->{n.days=days[i];reminder.setText(reminders[i]);}));
        button(page,t("Zapisz sieć","Save network"),GREEN,WHITE,16).setOnClickListener(v->{
            n.ssid=value(ssid);n.name=value(name).trim();n.group=value(group).trim();n.notes=value(notes);
            n.simple=simple.isChecked();n.symbols=symbols.isChecked();n.favorite=favorite.isChecked();n.hidden=hidden.isChecked();
            n.length=range.getProgress()+16;String s=value(pass);
            if(!Book.valid(n)){toast(t("Sprawdź dane. SSID musi mieć 1–32 bajty.","Check your fields. SSID must be 1–32 bytes."));ssid.requestFocus();return;}
            if(!Book.validPassword(s)){toast(t("Hasło musi mieć 8–63 bajty.","Password must be 8–63 bytes."));pass.requestFocus();return;}
            if(old==null&&b.nets.size()>=Book.LIMIT){toast(t("Limit 200 profili.","200 profile limit."));return;}
            Runnable one=()->storeProfile(n,s,link[0],false);
            if(old!=null&&link[0]==null&&b.uses(old.key)>1){
                secure(new AlertDialog.Builder(this).setTitle(t("Wspólne hasło","Shared password"))
                    .setMessage(t("Zmienić też hasło poniższych sieci?","Change the password of these networks too?")+linkedNames(old))
                    .setPositiveButton(t("Wszystkie","All"),(d,w)->storeProfile(n,s,null,true))
                    .setNegativeButton(t("Tylko tę","Only this one"),(d,w)->one.run())
                    .setNeutralButton(t("Anuluj","Cancel"),null).create());
            }else if(old!=null&&(!old.key.equals(link[0])||!b.secret(old).value.equals(s))){
                confirm(t("Zmienić hasło?","Change password?"),t("Zmiana dotyczy tylko tego profilu.","This only changes this profile."),t("Zapisz","Save"),one);
            }else one.run();
        });
        button(page,t("Anuluj","Cancel"),PALE,GREEN,8).setOnClickListener(v->{if(generated)home();else dashboard.back();});
    }
    void storeProfile(Book.Net n,String password,String link,boolean all){
        if(vault==null)return;
        if(save(vault.data.put(n,password,link,all))){filterGroup="";details(vault.data.nets.get(n.id));}
    }
    void settings(){
        dashboard.top(4,t("Ustawienia","Settings"));
        dashboard.appearance();
        LinearLayout access=card(page,WHITE,14);
        text(access,t("Dostęp do sejfu","Vault access"),19,INK,0,true);
        biometrics(access);
        button(access,t("Zmień PIN","Change PIN"),PALE,GREEN,9).setOnClickListener(v->{vault=null;epoch++;gate(true,false);});
        int[] seconds={30,60,120,300};
        String[] times={"30 s","1 min","2 min","5 min"};
        String prefix=t("Blokada po ","Lock after ");
        button(access,prefix+config().getInt("seconds",120)+" s",PALE,GREEN,9).setOnClickListener(v->
            pick(t("Czas bezczynności","Idle timeout"),times,-1,i->{config().edit().putInt("seconds",seconds[i]).apply();settings();}));
        text(access,t("Schowek jest czyszczony po 30 s, jeśli system pozwoli. Po przejściu do tła sejf jest blokowany.",
            "Clipboard cleanup runs after 30 s when allowed. The vault locks when backgrounded."),13,GRAY,10,false);
        LinearLayout backup=card(page,WHITE,13);
        text(backup,t("Dane i kopie","Data and backups"),19,INK,0,true);
        button(backup,vault.data.history?t("Wyłącz i usuń historię","Disable and erase history"):t("Włącz historię haseł","Enable history"),PALE,GREEN,12)
            .setOnClickListener(v->confirm(t("Historia haseł","Password history"),vault.data.history?
                t("Usunąć poprzednie hasła z tego sejfu?","Erase previous passwords in this vault?"):
                t("Zachowuj do 3 poprzednich haseł. Trafią też do kopii.","Keep up to 3 previous passwords, including in backups."),
                "OK",()->{if(save(vault.data.withHistory(!vault.data.history)))settings();}));
        button(backup,t("Utwórz kopię .keydock","Create .keydock backup"),GREEN,WHITE,12).setOnClickListener(v->backupForm(null));
        button(backup,t("Przywróć kopię","Restore backup"),PALE,GREEN,9).setOnClickListener(v->openBackup());
        text(backup,t("Kopia wymaga oddzielnego hasła. Po wyborze pliku odblokuj aplikację ponownie.",
            "Use a separate backup password. Unlock again after picking a file."),14,GRAY,12,false);
        Switch remind=toggle(backup,t("Przypominaj o kopii co 30 dni","Remind me every 30 days"),config().getBoolean("remind",false));
        remind.setOnCheckedChangeListener((v,x)->config().edit().putBoolean("remind",x).apply());
        updates.attach(page);
    }
    Uri importUri;
    byte[] pendingExport;
    void openBackup(){
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),21);}
        catch(Exception ex){toast(t("Brak menedżera plików.","No file manager."));}
    }
    void restore(Uri file){backupForm(file);}
    void rule(TextView line,boolean started,boolean met,String requirement,String missing){
        line.setText(!started?"○  "+requirement:met?"✓  "+requirement:"✕  "+missing);
        line.setTextColor(!started?GRAY:met?GREEN:RED);
    }
    void backupForm(Uri file){
        boolean export=file==null;
        String label=export?t("Utwórz kopię","Create backup"):t("Przywróć kopię","Restore backup");
        header(label);LinearLayout box=card(page,WHITE,14);
        text(box,export?t("Użyj osobnego hasła. Bez niego nie odzyskasz kopii.",
            "Use a separate password. You will need it to restore this backup."):
            t("Podaj hasło do kopii. Przed zastąpieniem obecnego sejfu poprosimy o potwierdzenie.",
            "Enter the backup password. You will be asked before replacing this vault."),15,GRAY,0,false);
        EditText a=password(box,t("Hasło kopii","Backup password"),"",257);
        StrengthMeter meter=export?new StrengthMeter(box):null;
        TextView length=export?text(box,"",14,GRAY,10,false):null;
        TextView upper=export?text(box,"",14,GRAY,5,false):null;
        TextView special=export?text(box,"",14,GRAY,5,false):null;
        EditText c=export?password(box,t("Powtórz hasło","Repeat password"),"",257):null;
        TextView match=export?text(box,"",14,GRAY,8,true):null;
        if(export)match.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button run=button(box,label,GREEN,WHITE,16);
        Runnable validate=()->{
            boolean ok=a.length()>0&&a.length()<=256;
            if(export){
                Book.PasswordRules rules=new Book.PasswordRules(a.getText());
                boolean started=a.length()>0;
                meter.update(a.getText(),rules.valid());
                int count=Character.codePointCount(a.getText(),0,a.length());
                rule(length,started,rules.length,t("Minimum 8 znaków","At least 8 characters"),
                    a.length()>256?t("Skróć hasło. Jest za długie.","Shorten the password. It is too long."):
                    t("Za krótkie hasło · ","Too short · ")+count+t(" z 8 znaków"," of 8 characters"));
                rule(upper,started,rules.upper,t("Wielka litera","An uppercase letter"),
                    t("Dodaj wielką literę","Add an uppercase letter"));
                rule(special,started,rules.special,t("Znak specjalny, np. ! @ # $","A special character, e.g. ! @ # $"),
                    t("Dodaj znak specjalny, np. ! @ # $","Add a special character, e.g. ! @ # $"));
                boolean same=c.length()>0&&TextUtils.equals(a.getText(),c.getText());
                match.setText(c.length()==0?t("Powtórz hasło, aby je potwierdzić","Repeat the password to confirm"):
                    same?t("✓  Hasła są zgodne","✓  Passwords match"):t("✕  Hasła różnią się","✕  Passwords differ"));
                match.setTextColor(c.length()==0?GRAY:same?GREEN:RED);
                ok=rules.valid()&&same;
            }
            run.setEnabled(ok&&a.isEnabled());
            run.setAlpha(run.isEnabled()?1f:0.45f);
        };
        watch(a,validate);
        if(export)watch(c,validate);
        validate.run();
        Runnable reset=()->{a.setEnabled(true);if(export)c.setEnabled(true);validate.run();};
        run.setOnClickListener(v->{
            validate.run();
            if(!run.isEnabled())return;
            a.setEnabled(false);if(export)c.setEnabled(false);
            char[] pass=digits(a);
            if(export)c.getText().clear();
            keyboardOff();run.setEnabled(false);int token=epoch;Book data=vault.data;
            worker.execute(()->{
                try{
                    byte[] blob=export?data.exportFile(pass):readFile(file);
                    Book imported=export?null:Book.importFile(blob,pass);
                    runOnUiThread(()->{
                        if(!active||token!=epoch||vault==null||!run.isAttachedToWindow())return;
                        reset.run();
                        if(export){
                            pendingExport=blob;
                            try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                                .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,"WiFi-"+System.currentTimeMillis()+".keydock"),22);}
                            catch(Exception e){pendingExport=null;toast(t("Brak menedżera plików.","No file manager."));}
                        }else confirm(t("Zastąpić cały sejf?","Replace the entire vault?"),
                            t("Teraz: ","Current: ")+data.nets.size()+t(" sieci. Po przywróceniu: "," networks. After restore: ")+imported.nets.size()+
                            t(". PIN i biometria pozostaną bez zmian.",". Your PIN and biometrics will stay unchanged."),
                            t("Zastąp","Replace"),()->{if(save(imported)){filterGroup="";home();}});
                    });
                }catch(Exception e){runOnUiThread(()->{if(active&&token==epoch&&run.isAttachedToWindow()){reset.run();toast(export?t("Nie udało się utworzyć kopii.","Backup creation failed."):t("Sprawdź hasło i plik kopii.","Check the backup file and password."));}});}
                finally{wipe(pass);}
            });
        });
    }
    byte[] readFile(Uri uri)throws IOException{
        try(InputStream in=getContentResolver().openInputStream(uri)){
            ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] part=new byte[4096];int n;
            while((n=in.read(part))!=-1){if(n==0||buf.size()+n>Book.MAX_BYTES)throw new IOException();buf.write(part,0,n);}
            return buf.toByteArray();
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==24){
            if(result==RESULT_OK&&data!=null){
                ArrayList<Integer> codes=data.getIntegerArrayListExtra(Settings.EXTRA_WIFI_NETWORK_RESULT_LIST);
                if(codes!=null&&codes.contains(Settings.ADD_WIFI_RESULT_ADD_OR_UPDATE_FAILED))
                    toast(t("Nie zapisano profilu. Sprawdź ustawienia Wi-Fi.","Profile not saved. Check Wi-Fi settings."));
            }
            return;
        }
        Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
        if(uri==null||!"content".equals(uri.getScheme())){pendingExport=null;return;}
        if(request==23){qrImage=uri;return;}
        if(request==21)importUri=uri;
        if(request==22){
            byte[] raw=pendingExport;pendingExport=null;
            if(raw==null){toast(t("Utwórz kopię ponownie.","Create a new backup."));return;}
            worker.execute(()->{
                try{
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(raw);}
                    if(!Arrays.equals(raw,readFile(uri)))throw new IOException();
                    config().edit().putLong("backup",System.currentTimeMillis()).apply();
                    runOnUiThread(()->toast(t("Zapisano i sprawdzono kopię.","Backup saved and verified.")));
                }catch(Exception e){runOnUiThread(()->toast(t("Nie udało się potwierdzić kopii.","Backup could not be verified.")));}
            });
        }
    }
    QrCamera camera;
    boolean wantCamera;
    void stopCamera(){if(camera!=null){camera.close();camera=null;}}
    void clearScreen(){stopCamera();wifi.clear();filterGroup="";sub=false;nav=null;tab=0;dashboard.reset();}
    void reviewQR(Book.Net n,String pass){
        if(vault==null)return;
        stopCamera();
        boolean conflict=!WifiFacts.matches(vault.data,n.ssid).isEmpty();
        edit(n,pass,false);
        TextView info=text(page,conflict?t("Ten SSID jest już w sejfie. Zapis doda osobny profil. Sprawdź zabezpieczenia i dodaj etykietę.",
            "SSID already saved. Saving adds a separate profile. Check security and add a label."):
            t("Dane z QR. Sprawdź nazwę i zabezpieczenia przed zapisaniem.","From QR. Check the network name and security before saving."),14,conflict?RED:GREEN,9,true);
        page.removeView(info);page.addView(info,2);
    }
    void scanner(){
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.CAMERA},31);return;
        }
        header(t("Skanuj QR","Scan QR"));
        text(page,t("Skieruj aparat na kod Wi-Fi. Sprawdź dane przed zapisaniem.",
            "Point the camera at a Wi-Fi code. Review it before saving."),16,GRAY,10,false);
        SurfaceView preview=new SurfaceView(this);
        page.addView(preview,new LinearLayout.LayoutParams(MATCH_PARENT,dp(360)));
        TextView info=text(page,t("Oczekuję na kod…","Waiting for a code…"),15,GREEN,12,false);
        camera=new QrCamera(this,preview,info);
        button(page,t("Wpisz ręcznie","Enter manually"),PALE,GREEN,10).setOnClickListener(v->edit(new Book.Net(),"",false));
    }
    @Override public void onRequestPermissionsResult(int req,String[] permissions,int[] results){
        super.onRequestPermissionsResult(req,permissions,results);
        if(req==32){wifi.permissionResult();return;}
        if(req==31&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED){
            if(active&&vault!=null)scanner();else wantCamera=true;
        }else if(req==31)toast(t("Aparat jest potrzebny tylko do skanowania.","The camera is only used for scanning."));
    }
}
