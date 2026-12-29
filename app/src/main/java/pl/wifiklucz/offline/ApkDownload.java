package pl.wifiklucz.offline;

import java.io.*;
import java.net.*;
import java.security.*;
import javax.net.ssl.HttpsURLConnection;

/** Transfer only the canonical public release asset. No vault or Android state. */
final class ApkDownload {
    static final long MAX=64L*1024*1024;
    interface Progress { void report(int percent) throws IOException; }
    static boolean valid(long size,String digest){
        return size>0 && size<=MAX && digest!=null && digest.matches("sha256:[a-f0-9]{64}");
    }
    static URL location(URL from,String to)throws IOException{
        if(to==null||to.length()>16384||to.contains("\\"))throw new IOException();
        URL next=new URL(from,to);
        String host=next.getHost();
        if(!"https".equals(next.getProtocol())||next.getUserInfo()!=null||
            (next.getPort()!=-1&&next.getPort()!=443)||
            !("release-assets.githubusercontent.com".equals(host)||"objects.githubusercontent.com".equals(host)
              ||"github-releases.githubusercontent.com".equals(host)))throw new IOException();
        return next;
    }
    private static String hex(byte[] bytes){
        StringBuilder out=new StringBuilder("sha256:");
        for(byte b:bytes)out.append(Integer.toHexString((b&255)|256).substring(1));
        return out.toString();
    }
    static void copy(InputStream input,OutputStream output,long size,String digest,Progress progress)throws IOException{
        if(!valid(size,digest))throw new SecurityException();
        MessageDigest sha;
        try{sha=MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
        byte[] buf=new byte[32768];long count=0;int last=-1;
        for(int n;(n=input.read(buf))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            count+=n;if(count>size)throw new SecurityException();
            sha.update(buf,0,n);output.write(buf,0,n);
            int pct=(int)(count*100/size);
            if(last!=pct&&pct<100){progress.report(pct);last=pct;}
        }
        if(count!=size)throw new EOFException();
        if(!digest.equals(hex(sha.digest())))throw new SecurityException();
        progress.report(100);
    }
    static void fetch(ReleaseFeed release,File apk,Progress progress)throws IOException{
        if(!release.installable())throw new SecurityException();
        URL address=new URL(release.download);
        for(int redirects=0;redirects<=3;redirects++){
            HttpsURLConnection c=(HttpsURLConnection)address.openConnection();
            try{
                c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(20000);
                c.setUseCaches(false);
                c.setRequestProperty("User-Agent","WiFi-KeyDock-Android");
                c.setRequestProperty("Accept-Encoding","identity");
                int code=c.getResponseCode();
                if(code==302||code==301||code==307||code==308||code==303){
                    address=location(address,c.getHeaderField("Location"));continue;
                }
                long length=c.getContentLengthLong();
                if(code!=200||(length>=0&&length!=release.size))throw new IOException();
                try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(apk)){
                    copy(in,out,release.size,release.digest,progress);
                }
                return;
            }finally{c.disconnect();}
        }
        throw new IOException();
    }
}
