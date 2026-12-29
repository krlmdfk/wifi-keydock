package pl.wifiklucz.offline;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;

/** One authenticated snapshot. Sharing is explicit, never inferred from an SSID or matching passwords. */
final class Book {
    static final int LIMIT=200, MAX_BYTES=2*1024*1024;
    private static final byte[] MAGIC="KEYDOCK2".getBytes(StandardCharsets.US_ASCII);
    static final class Net {
        String id=uuid(), key=uuid(), ssid="", name="", group="", notes="";
        long created=System.currentTimeMillis();
        int mode, length=24, days;
        boolean hidden,favorite,simple=true,symbols=true;
        String title(){return name.isEmpty()?ssid:name;}
        Net copy(){
            Net n=new Net(); n.id=id;n.key=key;n.ssid=ssid;n.name=name;n.group=group;n.notes=notes;
            n.created=created;n.mode=mode;n.length=length;n.days=days;n.hidden=hidden;
            n.favorite=favorite;n.simple=simple;n.symbols=symbols;return n;
        }
    }
    static final class Secret {
        final String value;
        final long changed;
        final List<String> old=new ArrayList<>();
        Secret(String s,long date){value=s;changed=date;}
        Secret rotate(String next,boolean keep){
            if(next.equals(value))return this;
            Secret r=new Secret(next,System.currentTimeMillis());
            if(keep){
                r.old.add(value);
                for(String s:old)if(!next.equals(s)&&r.old.size()<3)r.old.add(s);
            }
            return r;
        }
    }
    static String uuid(){return UUID.randomUUID().toString();}
    boolean history;
    final Map<String,Net> nets=new LinkedHashMap<>();
    final Map<String,Secret> keys=new LinkedHashMap<>();
    Book copy(){
        Book b=new Book();b.history=history;b.nets.putAll(nets);b.keys.putAll(keys);return b;
    }
    Book withHistory(boolean yes){
        Book b=copy();b.history=yes;
        if(!yes)for(Map.Entry<String,Secret> e:b.keys.entrySet()){
            Secret k=e.getValue();e.setValue(new Secret(k.value,k.changed));
        }
        return b;
    }
    Secret secret(Net n){return keys.get(n.key);}
    int uses(String key){int count=0;for(Net n:nets.values())if(n.key.equals(key))count++;return count;}
    boolean duplicate(Net n){
        for(Map.Entry<String,Secret> e:keys.entrySet())
            if(!e.getKey().equals(n.key)&&e.getValue().value.equals(secret(n).value))return true;
        return false;
    }
    Book remove(String id){
        Book b=copy();Net old=b.nets.remove(id);
        if(old!=null&&b.uses(old.key)==0)b.keys.remove(old.key);
        return b;
    }
    Book put(Net draft,String value,String link,boolean all){
        Net n=draft.copy();Net prev=nets.get(n.id);
        if(!valid(n)||!validPassword(value)||(prev==null&&nets.size()>=LIMIT))throw new IllegalArgumentException();
        Book b=copy();
        if(link!=null){
            if(!keys.containsKey(link)||!keys.get(link).value.equals(value))throw new IllegalArgumentException();
            n.key=link;
        }else if(prev==null){
            n.key=uuid();b.keys.put(n.key,new Secret(value,System.currentTimeMillis()));
        }else{
            n.key=prev.key;
            if(!all&&uses(n.key)>1)n.key=uuid();
            b.keys.put(n.key,secret(prev).rotate(value,history));
        }
        b.nets.put(n.id,n);
        if(prev!=null&&b.uses(prev.key)==0)b.keys.remove(prev.key);
        return b;
    }
    Vault.Record qrRecord(Net n){
        Vault.Record q=new Vault.Record(secret(n).value,n.ssid,n.mode==2,n.simple,n.symbols);
        q.hidden=n.hidden;return q;
    }
    static boolean validPassword(String s){
        return s!=null&&s.length()>=8&&s.getBytes(StandardCharsets.UTF_8).length<=63&&clean(s);
    }
    static boolean clean(String s){
        for(int i=0;i<s.length();i++)if(Character.isISOControl(s.charAt(i)))return false;
        return StandardCharsets.UTF_8.newEncoder().canEncode(s);
    }
    static boolean valid(Net n){
        return !n.ssid.isEmpty()&&Vault.validName(n.ssid)&&clean(n.ssid)&&n.name.length()<=80&&clean(n.name)
            &&n.group.length()<=48&&clean(n.group)&&n.notes.length()<=500&&n.created>0&&n.days>=0&&n.days<=3650
            &&n.mode>=0&&n.mode<=2&&n.length>=16&&n.length<=63;
    }
    static Net parseQR(String text, StringBuilder password)throws IOException{
        if(text==null||text.length()>2048||!text.startsWith("WIFI:"))throw new IOException();
        HashMap<String,String> fields=new HashMap<>();
        StringBuilder part=new StringBuilder();
        for(int i=5;i<=text.length();i++){
            char ch=i==text.length()?';':text.charAt(i);
            if(ch=='\\'){if(++i>=text.length())throw new IOException();part.append(text.charAt(i));}
            else if(ch==';'){
                int p=part.indexOf(":");
                if(p>0&&fields.put(part.substring(0,p),part.substring(p+1))!=null)throw new IOException();
                part.setLength(0);
            }else part.append(ch);
        }
        String type=fields.get("T"),pass=fields.get("P");
        Net n=new Net();n.ssid=fields.getOrDefault("S","");n.hidden=Boolean.parseBoolean(fields.get("H"));
        if("SAE".equalsIgnoreCase(type)||"WPA3".equalsIgnoreCase(type))n.mode=2;
        else if("WPA".equalsIgnoreCase(type)||"WPA2".equalsIgnoreCase(type))n.mode=1;
        else throw new IOException();
        if(!valid(n)||!validPassword(pass))throw new IOException();
        password.append(pass);return n;
    }
    byte[] encode()throws IOException{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        DataOutputStream d=new DataOutputStream(buf);
        d.writeInt(2);d.writeBoolean(history);d.writeInt(keys.size());
        for(Map.Entry<String,Secret> e:keys.entrySet()){
            Secret k=e.getValue();d.writeUTF(e.getKey());d.writeUTF(k.value);d.writeLong(k.changed);
            d.writeInt(k.old.size());for(String s:k.old)d.writeUTF(s);
        }
        d.writeInt(nets.size());
        for(Net n:nets.values()){
            d.writeUTF(n.id);d.writeUTF(n.key);d.writeUTF(n.ssid);d.writeUTF(n.name);d.writeUTF(n.group);d.writeUTF(n.notes);
            d.writeLong(n.created);d.writeInt(n.mode);d.writeInt(n.length);d.writeInt(n.days);
            d.writeBoolean(n.hidden);d.writeBoolean(n.favorite);d.writeBoolean(n.simple);d.writeBoolean(n.symbols);
        }
        return buf.toByteArray();
    }
    static void require(boolean ok)throws IOException{if(!ok)throw new IOException();}
    static String id(DataInputStream d)throws IOException{
        String s=d.readUTF();require(s.matches("[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}"));return s;
    }
    static Book read(byte[] raw)throws IOException{
        require(raw.length<=MAX_BYTES);
        DataInputStream d=new DataInputStream(new ByteArrayInputStream(raw));
        Book b=new Book();require(d.readInt()==2);b.history=d.readBoolean();
        int count=d.readInt();require(count>=0&&count<=LIMIT);
        for(int i=0;i<count;i++){
            String key=id(d);Secret k=new Secret(d.readUTF(),d.readLong());
            require(validPassword(k.value)&&k.changed>0&&b.keys.put(key,k)==null);
            int size=d.readInt();require(size>=0&&size<=(b.history?3:0));
            for(int j=0;j<size;j++){String s=d.readUTF();require(validPassword(s));k.old.add(s);}
        }
        int size=d.readInt();require(size>=count&&size<=LIMIT);
        for(int i=0;i<size;i++){
            Net n=new Net();n.id=id(d);n.key=id(d);n.ssid=d.readUTF();n.name=d.readUTF();n.group=d.readUTF();n.notes=d.readUTF();
            n.created=d.readLong();n.mode=d.readInt();n.length=d.readInt();n.days=d.readInt();
            n.hidden=d.readBoolean();n.favorite=d.readBoolean();n.simple=d.readBoolean();n.symbols=d.readBoolean();
            require(valid(n)&&b.keys.containsKey(n.key)&&b.nets.put(n.id,n)==null);
        }
        for(String key:b.keys.keySet())require(b.uses(key)>0);
        require(d.available()==0);return b;
    }
    /** Applies to new backups only. Read Unicode code points without retaining a password copy. */
    static final class PasswordRules {
        final boolean length, upper, special;
        PasswordRules(CharSequence value){
            int count=0;
            boolean capital=false, symbol=false;
            for(int i=0;i<value.length();){
                int cp=Character.codePointAt(value,i);
                i+=Character.charCount(cp);
                count++;
                if(Character.isUpperCase(cp))capital=true;
                switch(Character.getType(cp)){
                    case Character.CONNECTOR_PUNCTUATION:
                    case Character.DASH_PUNCTUATION:
                    case Character.START_PUNCTUATION:
                    case Character.END_PUNCTUATION:
                    case Character.INITIAL_QUOTE_PUNCTUATION:
                    case Character.FINAL_QUOTE_PUNCTUATION:
                    case Character.OTHER_PUNCTUATION:
                    case Character.MATH_SYMBOL:
                    case Character.CURRENCY_SYMBOL:
                    case Character.MODIFIER_SYMBOL:
                    case Character.OTHER_SYMBOL:
                        symbol=true;
                }
            }
            length=count>=8&&value.length()<=256;
            upper=capital;
            special=symbol;
        }
        boolean valid(){return length&&upper&&special;}
    }
    byte[] exportFile(char[] password)throws Exception{
        require(new PasswordRules(java.nio.CharBuffer.wrap(password)).valid());
        byte[] salt=Vault.random(16);SecretKey key=Vault.derive(password,salt);
        byte[] raw=encode();
        try{return Vault.join(MAGIC,salt,Vault.encrypt(key,raw));}
        finally{Arrays.fill(raw,(byte)0);}
    }
    static Book importFile(byte[] file,char[] password)throws Exception{
        require(file.length>=52&&file.length<=MAX_BYTES&&Arrays.equals(MAGIC,Arrays.copyOf(file,8)));
        SecretKey key=Vault.derive(password,Arrays.copyOfRange(file,8,24));
        byte[] raw=Vault.decrypt(key,Arrays.copyOfRange(file,24,file.length));
        try{return read(raw);}finally{Arrays.fill(raw,(byte)0);}
    }
}
