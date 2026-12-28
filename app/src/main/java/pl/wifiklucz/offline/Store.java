package pl.wifiklucz.offline;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.security.*;
import javax.crypto.*;

final class Store {
    private static final String ALIAS="wifiVaultKey_v1";
    final BiometricAccess bio;
    final AtomicFile file;
    final SharedPreferences attempts;
    Store(Context ctx){
        bio=new BiometricAccess(ctx);
        file=new AtomicFile(new File(ctx.getNoBackupFilesDir(),"wifi.bin"));
        attempts=ctx.getSharedPreferences("limits",Context.MODE_PRIVATE);
    }
    boolean exists(){
        File f=file.getBaseFile();
        return f.exists()||new File(f.getPath()+".bak").exists();
    }
    private SecretKey device(boolean create)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        Key k=ks.getKey(ALIAS,null);
        if(k!=null)return (SecretKey)k;
        if(!create)throw new KeyStoreException();
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());
        return g.generateKey();
    }
    synchronized Vault save(Vault v)throws Exception{
        byte[] raw=v.seal();
        FileOutputStream out=file.startWrite();
        try{out.write(raw);out.getFD().sync();file.finishWrite(out);}
        catch(Exception e){file.failWrite(out);throw e;}
        if(!java.util.Arrays.equals(raw,file.readFully()))throw new IOException();
        return v;
    }
    synchronized Vault biometricOpen(byte[] raw)throws Exception{
        return Vault.openWithKey(device(false),raw,file.readFully());
    }
    long delay(){return Math.max(0,Math.min(300000,attempts.getLong("until",0)-System.currentTimeMillis()));}
    synchronized Vault enter(boolean first,boolean change,char[] pin,char[] next)throws Exception{
        if(first){
            if(exists())throw new IOException();
            return save(Vault.create(device(true),pin,new Vault.Record(Vault.generate(24,true,false),"",false,true,false)));
        }
        if(delay()>0)throw new Vault.WrongPin();
        SecretKey d=device(false);
        Vault v;
        try{v=Vault.open(d,pin,file.readFully());}
        catch(Vault.WrongPin bad){
            int n=attempts.getInt("n",0)+1;
            long ms=n<5?0:Math.min(300000L,30000L<<Math.min(4,n-5));
            attempts.edit().putInt("n",n).putLong("until",System.currentTimeMillis()+ms).commit();
            throw bad;
        }
        attempts.edit().clear().commit();
        if(!change)return v;
        Vault updated=save(Vault.create(d,next,v.data));
        // A new salt and key already make any older biometric record unusable.
        try{if(bio.enabled())bio.remove();}catch(Exception ignored){}
        return updated;
    }
}
