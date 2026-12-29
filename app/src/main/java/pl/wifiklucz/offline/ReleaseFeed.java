package pl.wifiklucz.offline;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import java.util.regex.*;

/** Public metadata only. This class has no vault, Android context or user input. */
final class ReleaseFeed {
    static final String REPO="krlmdfk/wifi-keydock";
    static final String WEB="https://github.com/"+REPO+"/releases";
    static final String ENDPOINT="https://api.github.com/repos/"+REPO+"/releases/latest";
    static final long INTERVAL=15*60*1000L, DAY=24*60*60*1000L;
    static final int LIMIT=256*1024;
    private static final Pattern TAG=Pattern.compile("v?(0|[1-9][0-9]{0,7})\\.(0|[1-9][0-9]{0,7})\\.(0|[1-9][0-9]{0,7})");
    final String tag, version, notes, download, digest;
    final long size;
    boolean installable(){return download!=null && ApkDownload.valid(size,digest);}
    private ReleaseFeed(String tag,String notes,String download,long size,String digest) {
        this.tag=tag;this.version=tag.startsWith("v")?tag.substring(1):tag;
        this.notes=notes;this.download=download;this.size=size;this.digest=digest;
    }
    static ReleaseFeed forInstall(String tag,long size,String digest) {
        if(tag==null||!TAG.matcher(tag).matches()||!ApkDownload.valid(size,digest))
            throw new IllegalArgumentException();
        String version=tag.startsWith("v")?tag.substring(1):tag;
        return new ReleaseFeed(tag,"",assetUrl(tag,version),size,digest);
    }
    private static String assetUrl(String tag,String version){
        return WEB+"/download/"+tag+"/WiFi-KeyDock-"+version+".apk";
    }
    static int compare(String a,String b){
        Matcher left=TAG.matcher(a),right=TAG.matcher(b);
        if(!left.matches()||!right.matches())throw new IllegalArgumentException("Expected version x.y.z");
        for(int i=1;i<=3;i++){
            int cmp=Integer.compare(Integer.parseInt(left.group(i)),Integer.parseInt(right.group(i)));
            if(cmp!=0)return cmp;
        }
        return 0;
    }
    boolean shouldPrompt(String installed,String skipped,String later,long until,long now){
        return compare(version,installed)>0 && !version.equals(skipped)
            && !(version.equals(later)&&until>now&&until-now<=DAY);
    }
    static boolean due(long now,long last){return last<=0||now<last||now-last>=INTERVAL;}
    static String plainText(String text) {
        String s=text.replace("\r","").replaceAll("[\\p{Cc}&&[^\\n\\t]]|[\\u202A-\\u202E\\u2066-\\u2069]","")
            .replaceAll("(?m)^#{1,6} +","").replaceAll("(?m)^[-*] +","• ").replace("**","").replace("`","").trim();
        if(s.isEmpty())return "Pełny opis wydania znajdziesz na GitHubie.";
        return s.length()>5000?s.substring(0,5000)+"…":s;
    }
    static ReleaseFeed parse(String body)throws JSONException,IOException{
        JSONObject root=new JSONObject(body);
        String tag=root.getString("tag_name");
        if(root.getBoolean("draft")||root.getBoolean("prerelease")||!TAG.matcher(tag).matches())
            throw new IOException("Not a stable release");
        String v=tag.startsWith("v")?tag.substring(1):tag;
        String apk="WiFi-KeyDock-"+v+".apk";
        // Never follow a link supplied by the release description or arbitrary asset metadata.
        String expected=assetUrl(tag,v);
        JSONArray assets=root.optJSONArray("assets");
        String download=null, digest=null;long size=0;
        if(assets!=null)for(int i=0;i<assets.length();i++){
            JSONObject asset=assets.optJSONObject(i);
            if(asset!=null&&apk.equals(asset.optString("name"))&&expected.equals(asset.optString("browser_download_url"))
                &&"uploaded".equals(asset.optString("state"))&&asset.optLong("size",0)>0){
                download=expected;size=asset.optLong("size",0);
                digest=asset.optString("digest","");
                break;
            }
        }
        return new ReleaseFeed(tag,plainText(root.isNull("body")?"":root.optString("body","")),download,size,digest);
    }
    static String read(InputStream in)throws IOException{
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] chunk=new byte[8192];int count;
        while((count=in.read(chunk))!=-1){
            if(data.size()+count>LIMIT)throw new IOException("Response too long");
            data.write(chunk,0,count);
        }
        return new String(data.toByteArray(),StandardCharsets.UTF_8);
    }
    static final class HttpError extends IOException {
        final int code;
        HttpError(int code){this.code=code;}
    }
    static ReleaseFeed fetch()throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
        try{
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(6000);c.setReadTimeout(7000);
            c.setUseCaches(false);
            c.setRequestProperty("Accept","application/vnd.github+json");
            c.setRequestProperty("User-Agent","WiFi-KeyDock-Android");
            int status=c.getResponseCode();
            if(status!=200)throw new HttpError(status);
            try(InputStream in=c.getInputStream()){return parse(read(in));}
        }finally{c.disconnect();}
    }
}
