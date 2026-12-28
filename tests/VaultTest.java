package pl.wifiklucz.offline;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.BadPaddingException;
import java.util.*;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.*;
import com.google.zxing.common.*;

public class VaultTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        Set<String> seen=new HashSet<>();
        for(int i=0;i<4;i++)for(int n=16;n<=63;n++)for(int j=0;j<20;j++){
            boolean simple=i%2==1, special=i>=2;
            String s=Vault.generate(n,simple,special);
            check(s.length()==n && s.matches(".*[A-Z].*") && s.matches(".*[a-z].*") && s.matches(".*[0-9].*"));
            check(s.matches(".*[^a-zA-Z0-9].*")==special && (!simple||!s.matches(".*[0Oo1Il].*")) && seen.add(s));
        }
        check(!Vault.validName("ąąąąąąąąąąąąąąąąą"));
        for(boolean sae:new boolean[]{false,true}){
            Vault.Record rec=new Vault.Record(Vault.generate(63,true,true),"Dom;Łódź:5G",sae,true,true);
            SecretKeySpec k=new SecretKeySpec(Vault.random(32),"AES");
            char[] pin="24398019".toCharArray(),next="892030".toCharArray();
            Vault a=Vault.create(k,pin,rec);
            byte[] enc=a.seal();
            check(!Arrays.equals(a.seal(),enc));
            Vault restored=Vault.open(k,pin,enc);
            check(restored.data.password.equals(rec.password)&&restored.data.ssid.equals(rec.ssid));
            SecretKeySpec bioKey=new SecretKeySpec(Vault.random(32),"AES");
            javax.crypto.Cipher encBio=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            encBio.init(javax.crypto.Cipher.ENCRYPT_MODE,bioKey);
            byte[] wrapped=restored.wrap(encBio);
            byte[] raw=Vault.decrypt(bioKey,Vault.join(encBio.getIV(),wrapped));
            check(Vault.openWithKey(k,raw,enc).data.payload().equals(rec.payload()));
            Vault.Record newer=new Vault.Record(Vault.generate(32,false,true),"nowa",sae,false,true);
            check(Vault.openWithKey(k,raw,restored.update(newer).seal()).data.payload().equals(newer.payload()));
            try{Vault.openWithKey(k,Vault.random(32),enc);throw new AssertionError();}catch(Vault.WrongPin ok){}
            Vault changed=Vault.create(k,next,restored.data);
            byte[] val=changed.seal();
            try{Vault.openWithKey(k,raw,val);throw new AssertionError();}catch(Vault.WrongPin ok){}
            Arrays.fill(raw,(byte)0);
            try{Vault.open(k,pin,val);throw new AssertionError();}catch(Vault.WrongPin ok){}
            Vault again=Vault.open(k,next,val);
            check(again.data.payload().equals(rec.payload()));
            val[19]^=1;
            try{Vault.open(k,next,val);throw new AssertionError();}catch(BadPaddingException ok){}
            BitMatrix qr=again.data.qr();int n=qr.getWidth();int[] img=new int[n*n];
            for(int y=0;y<n;y++)for(int x=0;x<n;x++)img[y*n+x]=qr.get(x,y)?0xff000000:0xffffffff;
            String decoded=new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(n,n,img)))).getText();
            check(decoded.equals("WIFI:T:"+(sae?"SAE":"WPA")+";S:Dom\\;Łódź\\:5G;P:"+rec.password+";;"));
        }
        System.out.println("OK "+seen.size()+" passwords; key wrapping and revocation; save, reopen, change PIN, old PIN rejection, modified storage rejection, WPA and SAE QR");
    }
}
