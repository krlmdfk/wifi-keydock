package pl.wifiklucz.offline;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

final class Vault {
    static final SecureRandom rng = new SecureRandom();
    static final int ROUNDS = 600000;
    static final class Record {
        final String password, ssid;
        final boolean sae, simple, symbols;
        Record(String password,String ssid,boolean sae,boolean simple,boolean symbols) {
            this.password=password;this.ssid=ssid;this.sae=sae;this.simple=simple;this.symbols=symbols;
        }
        byte[] encode() throws IOException {
            ByteArrayOutputStream buf=new ByteArrayOutputStream();
            DataOutputStream d=new DataOutputStream(buf);
            d.writeUTF(password);d.writeUTF(ssid);d.writeBoolean(sae);d.writeBoolean(simple);d.writeBoolean(symbols);
            return buf.toByteArray();
        }
        static Record read(byte[] raw) throws IOException {
            DataInputStream d=new DataInputStream(new ByteArrayInputStream(raw));
            Record r=new Record(d.readUTF(),d.readUTF(),d.readBoolean(),d.readBoolean(),d.readBoolean());
            if(d.available()!=0 || r.password.length()<16 || r.password.length()>63 || !validName(r.ssid))throw new IOException();
            return r;
        }
        String payload(){
            if(ssid.isEmpty())throw new IllegalStateException();
            return "WIFI:T:"+(sae?"SAE":"WPA")+";S:"+escape(ssid)+";P:"+escape(password)+";;";
        }
        BitMatrix qr() throws WriterException {
            Map<EncodeHintType,Object> options=new EnumMap<>(EncodeHintType.class);
            options.put(EncodeHintType.CHARACTER_SET,"UTF-8");
            options.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            options.put(EncodeHintType.MARGIN,4);
            return new QRCodeWriter().encode(payload(),BarcodeFormat.QR_CODE,640,640,options);
        }
    }
    static boolean validName(String s){
        return s.getBytes(StandardCharsets.UTF_8).length<=32 && s.indexOf('\0')<0 && s.indexOf('\n')<0 && s.indexOf('\r')<0;
    }
    static String escape(String s){
        StringBuilder b=new StringBuilder();
        for(char c:s.toCharArray()){if("\\;,:\"".indexOf(c)>=0)b.append('\\');b.append(c);}
        return b.toString();
    }
    static String generate(int n,boolean simple,boolean symbols){
        if(n<16||n>63)throw new IllegalArgumentException();
        String chars="abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"+(symbols?"!#%+-.=@_":"");
        if(simple)chars=chars.replaceAll("[0Oo1Il]","");
        for(;;){
            StringBuilder s=new StringBuilder(n);int bits=0;
            for(int i=0;i<n;i++){
                char c=chars.charAt(rng.nextInt(chars.length()));s.append(c);
                bits|=Character.isLowerCase(c)?1:Character.isUpperCase(c)?2:Character.isDigit(c)?4:8;
            }
            if(bits==(symbols?15:7))return s.toString();
        }
    }
    static byte[] random(int n){byte[] b=new byte[n];rng.nextBytes(b);return b;}
    static byte[] join(byte[]... parts)throws IOException{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        for(byte[] b:parts)buf.write(b);
        return buf.toByteArray();
    }
    static byte[] encrypt(SecretKey key,byte[] plain)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key);
        if(c.getIV().length!=12)throw new GeneralSecurityException();
        return join(c.getIV(),c.doFinal(plain));
    }
    static byte[] decrypt(SecretKey key,byte[] box)throws Exception{
        if(box.length<28)throw new IOException();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,box,0,12));
        return c.doFinal(box,12,box.length-12);
    }
    static final class WrongPin extends Exception {}
    final byte[] salt;
    private final SecretKey pinKey;
    private final SecretKey device;
    final Record data;
    private Vault(SecretKey device,byte[] salt,SecretKey pinKey,Record data){
        this.device=device;this.salt=salt;this.pinKey=pinKey;this.data=data;
    }
    Vault update(Record record){return new Vault(device,salt,pinKey,record);}
    private static SecretKey derive(char[] pin,byte[] salt)throws Exception{
        PBEKeySpec spec=new PBEKeySpec(pin,salt,ROUNDS,256);
        try{
            byte[] key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            try{return new SecretKeySpec(key,"AES");}finally{Arrays.fill(key,(byte)0);}
        }finally{spec.clearPassword();}
    }
    static Vault create(SecretKey device,char[] pin,Record r)throws Exception{
        byte[] salt=random(16);
        return new Vault(device,salt,derive(pin,salt),r);
    }
    byte[] seal()throws Exception{
        byte[] contents=data.encode();
        try{return encrypt(device,join(new byte[]{1},salt,encrypt(pinKey,contents)));}
        finally{Arrays.fill(contents,(byte)0);}
    }
    static Vault open(SecretKey device,char[] pin,byte[] file)throws Exception{
        byte[] inner=decrypt(device,file);
        if(inner.length<45||inner[0]!=1)throw new IOException();
        byte[] salt=Arrays.copyOfRange(inner,1,17);
        SecretKey key=derive(pin,salt);
        return readInner(device,inner,salt,key);
    }
    byte[] wrap(Cipher authorized)throws Exception{
        byte[] raw=pinKey.getEncoded();
        try{return authorized.doFinal(raw);}
        finally{Arrays.fill(raw,(byte)0);}
    }
    static Vault openWithKey(SecretKey device,byte[] raw,byte[] file)throws Exception{
        byte[] inner=decrypt(device,file);
        if(raw.length!=32||inner.length<45||inner[0]!=1)throw new IOException();
        return readInner(device,inner,Arrays.copyOfRange(inner,1,17),new SecretKeySpec(raw,"AES"));
    }
    private static Vault readInner(SecretKey device,byte[] inner,byte[] salt,SecretKey key)throws Exception{
        byte[] contents;
        try{contents=decrypt(key,Arrays.copyOfRange(inner,17,inner.length));}
        catch(BadPaddingException e){throw new WrongPin();}
        try{return new Vault(device,salt,key,Record.read(contents));}
        finally{Arrays.fill(contents,(byte)0);}
    }
}
