package pl.wifiklucz.offline;

import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.util.TypedValue;
import static android.view.ViewGroup.LayoutParams.*;
import static pl.wifiklucz.offline.Audit.Filter.*;

final class Dashboard {
    private final MainActivity a;
    private Audit.Filter filter=ALL;
    private int accent,deep;
    private final int[][] colors={
        {0xff006953,0xff103932,0xffe6f4ee,0xff76e5bf,0xff27453d,0xffcbfa82},
        {0xff175fba,0xff102f58,0xffe1efff,0xff9fcdff,0xff203f60,0xff90ebff},
        {0xff6b43b1,0xff342053,0xffefe7ff,0xffd5b9ff,0xff43315a,0xffedc4ff}
    };
    Dashboard(MainActivity a){this.a=a;}
    private String t(String pl,String en){return a.t(pl,en);}
    private int dp(int n){return a.dp(n);}
    void reset(){filter=ALL;}
    void palette(int index){
        int[] c=colors[index>=0&&index<colors.length?index:0];
        accent=c[0];deep=c[1];a.GREEN=c[a.dark?3:0];a.PALE=c[a.dark?4:2];a.LIME=c[5];
        a.PAPER=a.dark?0xff0f1b1d:index==1?0xfff2f6fb:index==2?0xfff6f3fa:0xfff1f5f0;
        a.INK=a.dark?0xffeff8f5:deep;
        if(a.dark)a.WHITE=index==2?0xff262235:index==1?0xff19293a:0xff1a302d;
        a.getWindow().setStatusBarColor(deep);a.getWindow().setNavigationBarColor(deep);
    }
    void appearance(){
        String[] options={t("Szmaragd","Emerald"),t("Ocean","Ocean"),t("Fiolet","Violet")};
        int selected=a.config().getInt("palette",0);
        if(selected<0||selected>=options.length)selected=0;
        final int current=selected;
        a.button(a.page,t("Kolor aplikacji · ","App color · ")+options[current],a.PALE,a.GREEN,16)
            .setOnClickListener(v->a.pick(t("Kolor aplikacji","App color"),options,current,i->{
                a.config().edit().putInt("palette",i).apply();palette(i);a.settings();
            }));
    }
    String label(int i){
        switch(i){
            case 1:return t("Sieci","Networks");
            case 2:return "Generator";
            case 3:return t("Audyt","Audit");
            case 4:return t("Ustawienia","Settings");
            default:return t("Start","Home");
        }
    }
    void back(){go(a.tab==2?1:a.tab);}
    void go(int i){
        if(a.vault==null)return;
        switch(i){
            case 1:a.networks();break;
            case 2:a.edit(new Book.Net(),Vault.generate(24,true,true),true);break;
            case 3:audit(filter);break;
            case 4:a.settings();break;
            default:a.home();
        }
    }
    LinearLayout navigation(){
        LinearLayout l=new LinearLayout(a);
        l.setBackgroundColor(a.WHITE);l.setElevation(dp(8));l.setPadding(dp(3),dp(5),dp(3),dp(6));
        for(int i=0;i<5;i++){
            final int item=i;boolean active=i==a.tab;
            Button b=a.button(l,label(i),a.WHITE,active?a.GREEN:a.GRAY,0);
            ((LinearLayout.LayoutParams)b.getLayoutParams()).setMarginStart(0);
            b.setSelected(active);b.setSingleLine(true);b.setMinHeight(dp(60));b.setMinimumHeight(dp(60));
            b.setPadding(dp(1),dp(2),dp(1),dp(2));
            b.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,TypedValue.COMPLEX_UNIT_SP);
            Glyph icon=new Glyph(i,active?a.GREEN:a.GRAY,active?a.PALE:0);
            icon.setBounds(0,0,dp(48),dp(30));b.setCompoundDrawables(null,icon,null,null);
            b.setCompoundDrawablePadding(dp(3));b.setOnClickListener(v->{if(a.tab!=item)go(item);});
        }
        return l;
    }
    void top(int tab,String title){
        a.tab=tab;a.sub=false;a.showPage(true);a.arm();
        LinearLayout line=a.row(a.page,0);
        if(tab==0){
            ImageView logo=new ImageView(a);logo.setImageResource(a.getApplicationInfo().icon);
            line.addView(logo,new LinearLayout.LayoutParams(dp(38),dp(38)));
        }
        TextView heading=a.text(line,title,tab==0?22:24,a.INK,0,true);
        if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        Button lock=a.button(line,a.t("Zablokuj","Lock"),a.PALE,a.GREEN,0);
        lock.setContentDescription(lock.getText());lock.setText("");lock.setPadding(0,0,0,0);
        LinearLayout.LayoutParams param=(LinearLayout.LayoutParams)lock.getLayoutParams();
        param.width=dp(48);param.height=dp(48);param.weight=0;
        Glyph icon=new Glyph(5,a.GREEN,a.PALE);icon.setBounds(0,0,dp(48),dp(30));
        lock.setCompoundDrawables(icon,null,null,null);lock.setOnClickListener(v->a.lock());
    }
    void actions(){
        LinearLayout actions=a.row(a.page,12);
        a.button(actions,t("＋ Dodaj sieć","+ Add network"),a.GREEN,a.WHITE,0)
            .setOnClickListener(v->a.edit(new Book.Net(),"",false));
        a.button(actions,t("Skanuj QR","Scan QR"),a.PALE,a.GREEN,0).setOnClickListener(v->a.pick(t("Kod QR Wi-Fi","Wi-Fi QR code"),
                new String[]{t("Skanuj aparatem","Scan with camera"),t("Wybierz obraz","Choose image")},-1,
                i->{if(i==0)a.scanner();else ImageQR.choose(a);}));
    }
    private void weight(View v,float w){((LinearLayout.LayoutParams)v.getLayoutParams()).weight=w;}
    private LinearLayout column(LinearLayout row){
        LinearLayout l=a.add(row,new LinearLayout(a),0);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    private void metric(LinearLayout l,int value,String name){
        LinearLayout box=column(l);
        a.text(box,String.valueOf(value),25,Color.WHITE,0,true);
        a.text(box,name,13,0xffebf6f3,3,false);
    }
    void start(){
        top(0,"WiFi KeyDock");
        Book book=a.vault.data;Audit data=new Audit(book,System.currentTimeMillis());
        LinearLayout hero=a.card(a.page,deep,15);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{deep,accent});
        bg.setCornerRadius(dp(22));hero.setBackground(bg);
        LinearLayout first=a.row(hero,0);
        LinearLayout left=column(first);weight(left,2.1f);
        a.text(left,t("Zapisane sieci","Saved networks"),15,0xffecf8f2,0,true);
        a.text(left,String.valueOf(data.count(ALL)),44,a.LIME,1,true);
        ImageView emblem=a.add(first,new ImageView(a),0);
        emblem.getLayoutParams().height=dp(80);
        emblem.setImageDrawable(new Signal(a.LIME));emblem.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        View divider=a.add(hero,new View(a),10);divider.getLayoutParams().height=dp(1);divider.setBackgroundColor(0x44ffffff);
        LinearLayout stats=a.row(hero,10);
        metric(stats,data.favorites,t("Ulubione","Favorites"));metric(stats,data.groups,t("Grupy","Groups"));
        metric(stats,data.count(REVIEW),t("Uwagi","To review"));
        hero.setOnClickListener(v->a.networks());
        actions();
        a.wifi.shortcut();
        if(data.count(ALL)==0){
            LinearLayout empty=a.card(a.page,a.WHITE,16);
            a.text(empty,t("Dodaj pierwszą sieć","Add your first network"),20,a.INK,0,true);
            a.text(empty,t("Wpisz dane lub zeskanuj kod QR. Masz już kopię KeyDock? Przywróć ją z pliku.",
                "Enter a network or scan a QR code. Already have a KeyDock backup? Restore it from a file."),15,a.GRAY,9,false);
            a.button(empty,t("Przywróć kopię","Restore backup"),a.PALE,a.GREEN,14).setOnClickListener(v->a.openBackup());
        }else{
            summary(data,false);
            if(a.config().getBoolean("remind",false)&&System.currentTimeMillis()-a.config().getLong("backup",0)>=30L*86400000L)
                a.button(a.page,t("Czas utworzyć kopię","Backup due"),a.WHITE,a.GREEN,12).setOnClickListener(v->a.backupForm(null));
            LinearLayout heading=a.row(a.page,17);
            a.text(heading,data.favorites==0?t("Ostatnio dodane","Recently added"):t("Ulubione","Favorites"),18,a.INK,0,true);
            a.button(heading,t("Wszystkie sieci","All networks"),a.PAPER,a.GREEN,0).setOnClickListener(v->a.networks());
            java.util.List<Book.Net> nets=new java.util.ArrayList<>(book.nets.values());
            nets.sort((x,y)->Long.compare(y.created,x.created));
            int shown=0;
            for(Book.Net n:nets){
                if(data.favorites>0&&!n.favorite)continue;
                LinearLayout item=a.card(a.page,a.WHITE,8),line=a.row(item,0);
                LinearLayout name=column(line);weight(name,2.7f);
                a.text(name,(n.favorite?"★  ":"")+n.title(),17,a.INK,0,true);
                a.text(name,a.modes()[n.mode]+(n.group.isEmpty()?"":"  ·  "+n.group),13,a.GRAY,4,false);
                item.setOnClickListener(v->a.details(n));
                Button qr=a.button(line,"QR",a.PALE,a.GREEN,0);qr.setContentDescription("QR · "+n.title());
                qr.setOnClickListener(v->a.showQR(book.qrRecord(n),false));
                if(++shown==3)break;
            }
        }
        a.updates.attach(a.page);
    }
    private int shade(Audit.Filter f){
        if(f==WEAK)return a.RED;
        if(f==MEDIUM)return a.dark?0xffffc269:0xff975200;
        return a.dark?0xff60dfad:0xff007759;
    }
    private String caption(Audit.Filter f){
        switch(f){
            case STRONG:return t("Mocne","Strong");
            case MEDIUM:return t("Średnie","Medium");
            case WEAK:return t("Słabe","Weak");
            case REUSED:return t("Powtórzone","Reused");
            case DUE:return t("Po terminie","Overdue");
            case REVIEW:return t("Do sprawdzenia","To review");
            case LINKED:return t("Połączone","Linked");
            default:return t("Wszystkie","All");
        }
    }
    private void summary(Audit data,boolean full){
        LinearLayout box=a.card(a.page,a.WHITE,16);
        a.text(box,t("Siła haseł sieci","Network password strength"),18,a.INK,0,true);
        LinearLayout row=a.row(box,12);
        ImageView chart=a.add(row,new ImageView(a),0);
        chart.getLayoutParams().height=dp(106);
        chart.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int[] values={data.count(STRONG),data.count(MEDIUM),data.count(WEAK)};
        chart.setImageDrawable(new Ring(values,new int[]{shade(STRONG),shade(MEDIUM),shade(WEAK)},a.INK));
        LinearLayout legend=column(row);weight(legend,1.35f);
        for(Audit.Filter f:new Audit.Filter[]{STRONG,MEDIUM,WEAK}){
            LinearLayout line=a.row(legend,0);line.setMinimumHeight(dp(34));
            TextView label=a.text(line,"●  "+caption(f),14,shade(f),0,true);weight(label,3.8f);
            TextView n=a.text(line,""+data.count(f),15,a.INK,0,true);n.setGravity(Gravity.END);
        }
        if(!full)a.button(box,t("Otwórz audyt","Open audit")+"  →",a.PALE,a.GREEN,12)
            .setOnClickListener(v->audit(data.count(REVIEW)>0?REVIEW:ALL));
        else{
            a.text(box,t("Powtórzone: ","Reused: ")+data.count(REUSED)+"    ·    "+caption(DUE)+": "+data.count(DUE),14,a.INK,12,true);
            a.text(box,t("Ocena orientacyjna, liczona lokalnie dla każdej sieci. Celowo połączone profile nie są duplikatami.",
                "Local estimate per network. Intentional links alone do not count as reuse."),13,a.GRAY,7,false);
        }
    }
    void audit(Audit.Filter choice){
        top(3,t("Audyt haseł","Password audit"));
        Book b=a.vault.data;Audit data=new Audit(b,System.currentTimeMillis());filter=choice;
        if(data.rows.isEmpty()){
            a.text(a.page,t("Dodaj sieć, aby sprawdzić jej hasło.","Add a network to check its password."),16,a.GRAY,24,false);
            actions();return;
        }
        summary(data,true);
        Audit.Filter[] options=Audit.Filter.values();String[] labels=new String[options.length];
        for(Audit.Filter f:options)labels[f.ordinal()]=caption(f)+"  ·  "+data.count(f);
        a.button(a.page,labels[filter.ordinal()]+"   ▾",a.PALE,a.GREEN,13)
            .setOnClickListener(v->a.pick(t("Pokaż sieci","Show networks"),labels,filter.ordinal(),i->audit(options[i])));
        if(data.count(filter)==0){
            a.text(a.page,t("Brak sieci w tym widoku.","No networks in this view."),16,a.GRAY,14,false);
            a.button(a.page,t("Pokaż wszystkie","Show all"),a.WHITE,a.GREEN,12).setOnClickListener(v->audit(ALL));
        }
        for(Audit.Entry e:data.rows){
            if(!e.matches(filter))continue;
            Book.Net n=b.nets.get(e.id);
            LinearLayout item=a.card(a.page,a.WHITE,12);
            a.text(item,n.title(),18,a.INK,0,true);
            a.text(item,n.ssid+(n.group.isEmpty()?"":"  ·  "+n.group)+"  ·  "+a.modes()[n.mode],13,a.GRAY,4,false);
            Audit.Filter f=e.matches(WEAK)?WEAK:e.matches(MEDIUM)?MEDIUM:STRONG;
            a.text(item,caption(f)+"  ·  "+t("Wiek hasła w dniach: ","Password age in days: ")+e.age,14,shade(f),10,true);
            if(e.matches(WEAK))a.text(item,t("Wygeneruj dłuższe, mniej przewidywalne hasło.","Generate a longer, less predictable password."),14,a.RED,6,false);
            if(e.reused){
                String other="";int matches=0;
                for(Book.Net x:b.nets.values())if(!x.key.equals(n.key)&&b.secret(x).value.equals(b.secret(n).value)){
                    if(matches++==0)other=x.title();
                }
                a.text(item,t("To samo hasło ma też sieć ","Password also used by ")+other+(matches>1?" (+"+(matches-1)+")":""),14,a.RED,6,true);
            }
            if(e.due)a.text(item,t("Minął termin zmiany hasła.","Password change reminder is due."),14,a.RED,6,true);
            if(e.linked)a.text(item,t("Celowo połączone sieci: ","Linked networks: ")+b.uses(n.key),13,a.GREEN,7,false);
            LinearLayout actions=a.row(item,11);
            a.button(actions,t("Szczegóły","Details"),a.PALE,a.GREEN,0).setOnClickListener(v->a.details(n));
            a.button(actions,t("Edytuj","Edit"),a.GREEN,a.WHITE,0).setOnClickListener(v->a.edit(n.copy(),b.secret(n).value,false));
        }
        a.text(a.page,t("Zmiana wpisu w sejfie nie zmienia ustawień routera.","Editing a saved entry does not change your router settings."),14,a.GRAY,16,false);
    }

    private abstract static class Art extends Drawable {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Art(){p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
        void stroke(int color,float width){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);}
        void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);}
        @Override public void setAlpha(int alpha){p.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        @Override public void draw(Canvas c){
            Rect b=getBounds();float scale=Math.min(b.width(),b.height())/100f;
            c.save();c.translate(b.exactCenterX(),b.exactCenterY());c.scale(scale,scale);c.translate(-50,-50);
            render(c);c.restore();
        }
        abstract void render(Canvas c);
    }
    private static final class Glyph extends Art {
        final int type,tint,bg;
        Glyph(int type,int tint,int bg){this.type=type;this.tint=tint;this.bg=bg;}
        @Override void render(Canvas c){
            c.save();c.translate(50,50);c.scale(100f/30,100f/30);
            if(bg!=0){fill(bg);c.drawRoundRect(-24,-15,24,15,15,15,p);}
            stroke(tint,2);
            Path line=new Path();
            switch(type){
                case 0:
                    line.moveTo(-9,-1);line.lineTo(0,-9);line.lineTo(9,-1);line.lineTo(9,8);
                    line.lineTo(3,8);line.lineTo(3,2);line.lineTo(-3,2);line.lineTo(-3,8);
                    line.lineTo(-9,8);line.close();break;
                case 1:
                    for(int r=6;r<=16;r+=5)c.drawArc(-r,8-r,r,8+r,227,86,false,p);
                    fill(tint);c.drawCircle(0,7,1.8f,p);break;
                case 2:
                    c.drawCircle(-5,4,4.5f,p);line.moveTo(-2,1);line.lineTo(8,-9);
                    line.lineTo(10,-7);line.moveTo(5,-6);line.lineTo(8,-3);break;
                case 3:
                    line.moveTo(0,-10);line.lineTo(8,-7);line.lineTo(8,0);line.quadTo(8,6,0,10);
                    line.quadTo(-8,6,-8,0);line.lineTo(-8,-7);line.close();
                    line.moveTo(-3,0);line.lineTo(-1,2);line.lineTo(4,-3);break;
                case 4:
                    c.drawCircle(0,0,7.5f,p);c.drawCircle(0,0,3,p);
                    for(int i=0;i<8;i++){c.drawLine(0,8,0,10,p);c.rotate(45);}break;
                default:
                    c.drawRoundRect(-7,-2,7,9,2,2,p);c.drawArc(-4.5f,-10,4.5f,0,180,180,false,p);
                    c.drawLine(-4.5f,-5,-4.5f,-2,p);c.drawLine(4.5f,-5,4.5f,-2,p);c.drawLine(0,2,0,5,p);
            }
            c.drawPath(line,p);c.restore();
        }
    }
    private static final class Signal extends Art {
        final int lime;
        Signal(int lime){this.lime=lime;}
        @Override void render(Canvas c){
            stroke(0x44ffffff,1);c.drawCircle(50,50,48,p);c.drawCircle(50,50,40,p);
            stroke(lime,5);
            for(int r=30;r>=20;r-=10)c.drawArc(50-r,54-r,50+r,54+r,225,90,false,p);
            c.drawCircle(50,53,8,p);c.drawLine(50,61,50,78,p);c.drawLine(50,75,58,75,p);
        }
    }
    private static final class Ring extends Art {
        final int[] counts,colors;
        final int ink;
        Ring(int[] counts,int[] colors,int ink){this.counts=counts;this.colors=colors;this.ink=ink;}
        @Override void render(Canvas c){
            int total=0,segments=0;
            for(int n:counts){total+=n;if(n>0)segments++;}
            if(total==0)return;
            float gap=segments>1?3:0,angle=-90+gap/2;
            p.setStrokeCap(Paint.Cap.BUTT);
            for(int i=0;i<counts.length;i++)if(counts[i]>0){
                float sweep=(360-gap*segments)*counts[i]/total;
                stroke(colors[i],10);c.drawArc(7,7,93,93,angle,sweep,false,p);angle+=sweep+gap;
            }
            fill(ink);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(26);
            c.drawText(String.valueOf(total),50,50-(p.ascent()+p.descent())/2,p);
        }
    }
}
