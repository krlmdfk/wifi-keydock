package pl.wifiklucz.offline;

import android.app.Activity;
import android.content.Context;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.security.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Separate biometric wrapping key. The PIN vault never depends on it. */
final class BiometricAccess {
    private static final String ALIAS="wifi_biometric_wrap_1";
    private final AtomicFile file;
    BiometricAccess(Context context) {
        file=new AtomicFile(new File(context.getNoBackupFilesDir(),"bio-v1.bin"));
    }
    boolean enabled(){
        File path=file.getBaseFile();
        return path.exists() || new File(path.getPath()+".bak").exists();
    }
    private static KeyStore ks()throws Exception{
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);return store;
    }
    synchronized void remove()throws Exception{
        file.delete();
        KeyStore store=ks();
        if(store.containsAlias(ALIAS))store.deleteEntry(ALIAS);
        if(enabled())throw new IOException();
    }
    synchronized Cipher startSetup()throws Exception{
        if(enabled())throw new IllegalStateException();
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        KeyGenParameterSpec.Builder spec=new KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true);
        if(Build.VERSION.SDK_INT>=30)
            spec.setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG);
        else spec.setUserAuthenticationValidityDurationSeconds(-1);
        g.init(spec.build());
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,g.generateKey());return c;
    }
    synchronized void finishSetup(Cipher authenticated,Vault v)throws Exception{
        byte[] iv=authenticated.getIV();
        if(iv==null||iv.length!=12)throw new GeneralSecurityException();
        byte[] sealed=Vault.join(iv,v.wrap(authenticated));
        FileOutputStream out=file.startWrite();
        try{out.write(sealed);out.getFD().sync();file.finishWrite(out);}
        catch(Exception ex){file.failWrite(out);throw ex;}
        if(!Arrays.equals(sealed,file.readFully()))throw new IOException();
    }
    synchronized Cipher startOpen()throws Exception{
        byte[] record=file.readFully();
        if(record.length!=60)throw new IOException();
        Key key=ks().getKey(ALIAS,null);
        if(key==null)throw new InvalidKeyException();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,record,0,12));
        return c;
    }
    synchronized Vault finishOpen(Cipher authenticated,Store store)throws Exception{
        byte[] record=file.readFully();
        if(record.length!=60)throw new IOException();
        byte[] raw=authenticated.doFinal(record,12,record.length-12);
        try{return store.biometricOpen(raw);}
        finally{Arrays.fill(raw,(byte)0);}
    }
    interface Answer { void done(Cipher cipher,String error); }
    // Isolate references to API 28+ from the Android 8 PIN flow.
    static final class Prompt {
        static void show(MainActivity a,boolean setup,Cipher cipher,CancellationSignal signal,Answer answer){
            BiometricPrompt.Builder b=new BiometricPrompt.Builder(a)
                .setTitle(setup?a.t("Włącz biometrię","Enable biometrics"):a.t("Odblokuj WiFi KeyDock","Unlock WiFi KeyDock"))
                .setSubtitle(a.t("Potwierdź swoją tożsamość w telefonie","Confirm your identity on this device"))
                .setNegativeButton(setup?a.t("Anuluj","Cancel"):a.t("Użyj PIN-u","Use PIN"),a.getMainExecutor(),
                    (d,i)->answer.done(null,null));
            if(Build.VERSION.SDK_INT>=30)b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG);
            b.build().authenticate(new BiometricPrompt.CryptoObject(cipher),signal,a.getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback(){
                    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                        BiometricPrompt.CryptoObject o=result.getCryptoObject();
                        if(o==null||o.getCipher()!=cipher){answer.done(null,a.t("Brak potwierdzenia. Użyj PIN-u.","Verification failed. Use your PIN."));return;}
                        answer.done(o.getCipher(),null);
                    }
                    @Override public void onAuthenticationError(int code,CharSequence error){
                        if(code==BiometricPrompt.BIOMETRIC_ERROR_CANCELED||code==BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED)
                            answer.done(null,null);
                        else answer.done(null,a.t("Biometria niedostępna. Sprawdź odciski palców w ustawieniach telefonu lub użyj PIN-u.","Biometrics unavailable. Check your enrolled fingerprints or use the app PIN."));
                    }
                });
        }
    }
}
