package pl.wifiklucz.offline;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

public final class ReleaseFeedTest {
    static int checks=0;
    static void check(boolean b){checks++;if(!b)throw new AssertionError("case "+checks);}
    static JSONObject release(String tag)throws Exception {
        String name="WiFi-KeyDock-"+tag.substring(1)+".apk";
        return new JSONObject().put("tag_name",tag).put("draft",false).put("prerelease",false)
            .put("body","## Zmiany\n- **Poprawki** dla kodów QR")
            .put("assets",new JSONArray().put(new JSONObject().put("name",name).put("state","uploaded")
                .put("size",450000).put("browser_download_url",ReleaseFeed.WEB+"/download/"+tag+"/"+name)));
    }
    static void rejected(JSONObject r){
        try{ReleaseFeed.parse(r.toString());throw new AssertionError();}
        catch(Exception expected){checks++;}
    }
    interface Attempt {void run()throws Exception;}
    static void blocked(Attempt a)throws Exception{
        try{a.run();throw new AssertionError();}
        catch(IllegalArgumentException|SecurityException|IOException expected){checks++;}
    }
    static void transferTests()throws Exception{
        String sha="sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        JSONObject root=release("v2.1.0");
        JSONObject apk=root.getJSONArray("assets").getJSONObject(0);
        check(!ReleaseFeed.parse(root.toString()).installable());
        apk.put("digest",sha).put("size",3);
        ReleaseFeed r=ReleaseFeed.parse(root.toString());
        check(r.installable()&&r.size==3&&sha.equals(r.digest));
        check(ReleaseFeed.forInstall(r.tag,r.size,r.digest).download.equals(r.download));
        blocked(()->ReleaseFeed.forInstall("../../other",3,sha));
        blocked(()->ReleaseFeed.forInstall("v1.2.3",0,sha));
        blocked(()->ReleaseFeed.forInstall("v1.2.3",ApkDownload.MAX+1,sha));
        blocked(()->ReleaseFeed.forInstall("v1.2.3",3,"sha256:abc"));
        apk.put("digest","sha256:xyz");
        check(!ReleaseFeed.parse(root.toString()).installable());
        java.net.URL u=new java.net.URL(r.download);
        String host="release-assets.githubusercontent.com";
        check(ApkDownload.location(u,"https://"+host+"/a?b=test").getHost().equals(host));
        for(String bad:new String[]{"http://"+host+"/a","https://"+host+".example.org/a","https://"+host+"@example.org",
            "https://x@"+host,"https://"+host+":8080/a","https://example.org/a","file:///tmp/x","/different",null})
            blocked(()->ApkDownload.location(u,bad));
        byte[] bytes={97,98,99};ByteArrayOutputStream out=new ByteArrayOutputStream();
        int[] last={0};
        ApkDownload.copy(new ByteArrayInputStream(bytes),out,3,sha,n->last[0]=n);
        check(last[0]==100&&java.util.Arrays.equals(out.toByteArray(),bytes));
        for(int size:new int[]{2,4})blocked(()->ApkDownload.copy(new ByteArrayInputStream(bytes),out,size,sha,n->{}));
        bytes[2]=0;
        blocked(()->ApkDownload.copy(new ByteArrayInputStream(bytes),out,3,sha,n->{}));
    }
    public static void main(String[] args)throws Exception {
        transferTests();
        JSONObject r=release("v1.10.0");
        ReleaseFeed data=ReleaseFeed.parse(r.toString());
        long now=1700000000000L;
        check(data.download.equals(ReleaseFeed.WEB+"/download/v1.10.0/WiFi-KeyDock-1.10.0.apk"));
        check(data.notes.equals("Zmiany\n• Poprawki dla kodów QR"));
        check(data.shouldPrompt("1.2.0","","",0,now));
        check(!data.shouldPrompt("1.10.0","","",0,now));
        check(!data.shouldPrompt("1.11.0","","",0,now));
        check(!data.shouldPrompt("1.2.0","1.10.0","",0,now));
        check(data.shouldPrompt("1.2.0","1.9.0","1.9.0",now+20,now));
        check(!data.shouldPrompt("1.2.0","","1.10.0",now+ReleaseFeed.DAY,now));
        check(data.shouldPrompt("1.2.0","","1.10.0",now-1,now));
        check(!ReleaseFeed.due(now,now-ReleaseFeed.INTERVAL+1));
        check(ReleaseFeed.due(now,now-ReleaseFeed.INTERVAL));
        check(ReleaseFeed.due(now,now+1));
        check(ReleaseFeed.compare("v2.0.0","1.99.99")>0);
        check(ReleaseFeed.compare("1.2.1","v1.2.0")>0);
        rejected(release("v2.0.0").put("draft",true));
        rejected(release("v2.0.0").put("prerelease",true));
        rejected(release("v1.2.3-beta"));
        rejected(release("v1.2.0/../../malicious"));
        rejected(release("v1.2.999999999999999999"));
        rejected(new JSONObject());
        r.getJSONArray("assets").getJSONObject(0).put("browser_download_url","https://example.com/other.apk");
        check(ReleaseFeed.parse(r.toString()).download==null);
        check(ReleaseFeed.parse(release("v2.1.0").put("assets",new JSONArray()).toString()).download==null);
        check(ReleaseFeed.parse(r.put("body",JSONObject.NULL).toString()).notes.contains("GitHub"));
        check(ReleaseFeed.read(new ByteArrayInputStream("Łódź".getBytes(StandardCharsets.UTF_8))).equals("Łódź"));
        try{ReleaseFeed.read(new ByteArrayInputStream(new byte[ReleaseFeed.LIMIT+1]));throw new AssertionError();}
        catch(IOException expected){checks++;}
        System.out.println("PASS "+checks+" update tests");
    }
}
