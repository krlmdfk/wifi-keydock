package pl.wifiklucz.offline;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.io.*;
import java.util.*;

final class ImageQR {
    static final int LIMIT=16*1024*1024;
    private static byte[] read(InputStream input)throws IOException{
        if(input==null)throw new IOException();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] chunk=new byte[32768];
        for(int n;(n=input.read(chunk))!=-1;){
            if(n==0||bytes.size()+n>LIMIT)throw new IOException();
            bytes.write(chunk,0,n);
        }
        return bytes.toByteArray();
    }
    static String decode(InputStream stream)throws Exception{
        byte[] data=read(stream);
        BitmapFactory.Options o=new BitmapFactory.Options();
        o.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,data.length,o);
        int width=o.outWidth,height=o.outHeight;
        if(width<21||height<21||width>32768||height>32768||(long)width*height>200000000)throw new IOException();
        o.inJustDecodeBounds=false;o.inSampleSize=1;
        while(Math.max(width,height)/o.inSampleSize>2048)o.inSampleSize*=2;
        Bitmap bitmap=BitmapFactory.decodeByteArray(data,0,data.length,o);
        if(bitmap==null)throw new IOException();
        width=bitmap.getWidth();height=bitmap.getHeight();
        int[] rgb=new int[width*height];
        try{bitmap.getPixels(rgb,0,width,0,0,width,height);}finally{bitmap.recycle();}
        for(int i=0;i<rgb.length;i++)if((rgb[i]>>>24)<128)rgb[i]=Color.WHITE;
        RGBLuminanceSource source=new RGBLuminanceSource(width,height,rgb);
        Map<DecodeHintType,Object> hints=new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER,true);
        QRCodeReader reader=new QRCodeReader();
        try{return reader.decode(new BinaryBitmap(new HybridBinarizer(source)),hints).getText();}
        catch(ReaderException e){return reader.decode(new BinaryBitmap(new HybridBinarizer(source.invert())),hints).getText();}
    }
    static void choose(MainActivity a){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try{a.startActivityForResult(i,23);}
        catch(ActivityNotFoundException e){a.toast(a.t("Nie znaleziono aplikacji do wyboru obrazu.","No image picker available."));}
    }
    static void open(MainActivity a,Uri uri){
        a.header(a.t("Import kodu QR","Import QR code"));
        android.widget.TextView status=a.text(a.page,a.t("Odczytuję obraz…","Reading image…"),16,a.GRAY,18,false);
        int token=a.epoch;
        android.widget.LinearLayout screen=a.page;
        MainActivity.worker.execute(()->{
            try(InputStream in=a.getContentResolver().openInputStream(uri)){
                StringBuilder password=new StringBuilder();
                Book.Net n=Book.parseQR(decode(in),password);
                a.runOnUiThread(()->{
                    if(token==a.epoch&&a.active&&a.vault!=null&&screen==a.page)a.reviewQR(n,password.toString());
                });
            }catch(Exception|OutOfMemoryError ex){
                a.runOnUiThread(()->{
                    if(token!=a.epoch||!a.active||a.vault==null||screen!=a.page)return;
                    status.setText(a.t("Nie udało się odczytać kodu Wi-Fi. Wybierz wyraźny obraz do 16 MB z jednym kodem WPA lub SAE.",
                        "Could not read the Wi-Fi code. Choose a clear image up to 16 MB with one WPA or SAE code."));
                    a.button(screen,a.t("Wybierz inny obraz","Choose another image"),a.PALE,a.GREEN,12).setOnClickListener(v->choose(a));
                });
            }
        });
    }
}
