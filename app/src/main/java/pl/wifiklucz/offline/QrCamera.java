package pl.wifiklucz.offline;

import android.hardware.Camera;
import android.view.*;
import android.widget.TextView;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings("deprecation")
final class QrCamera implements SurfaceHolder.Callback {
    final MainActivity owner;
    final TextView message;
    Camera camera;
    boolean closed;
    final AtomicBoolean busy=new AtomicBoolean();
    QrCamera(MainActivity a,SurfaceView view,TextView status){
        owner=a;message=status;view.getHolder().addCallback(this);
    }
    @Override public void surfaceCreated(SurfaceHolder holder){
        if(closed)return;
        try{
            camera=Camera.open();
            Camera.Parameters params=camera.getParameters();
            if(params.getSupportedFocusModes().contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            Camera.Size best=null;
            for(Camera.Size s:params.getSupportedPreviewSizes())
                if(s.width<=1280&&(best==null||s.width>best.width))best=s;
            if(best!=null)params.setPreviewSize(best.width,best.height);
            params.setPreviewFormat(android.graphics.ImageFormat.NV21);
            camera.setParameters(params);Camera.Size size=camera.getParameters().getPreviewSize();
            int angle=owner.getWindowManager().getDefaultDisplay().getRotation()*90;
            Camera.CameraInfo info=new Camera.CameraInfo();Camera.getCameraInfo(0,info);
            camera.setDisplayOrientation((info.orientation-angle+360)%360);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback((data,c)->{
                if(data==null||closed||!busy.compareAndSet(false,true))return;
                MainActivity.worker.execute(()->{
                    try{
                        BinaryBitmap bmp=new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(
                            data,size.width,size.height,0,0,size.width,size.height,false)));
                        String payload=new QRCodeReader().decode(bmp).getText();
                        StringBuilder secret=new StringBuilder();Book.Net net=Book.parseQR(payload,secret);
                        owner.runOnUiThread(()->{
                            if(!closed&&owner.camera==this&&owner.active&&owner.vault!=null)
                                owner.edit(net,secret.toString(),false);
                        });
                    }catch(java.io.IOException e){
                        owner.runOnUiThread(()->{if(!closed)message.setText(owner.t("Wymagany kod Wi-Fi WPA lub SAE.","Use a WPA or SAE Wi-Fi code."));});
                    }catch(Exception ignored){}finally{busy.set(false);}
                });
            });
            camera.startPreview();
        }catch(Exception e){close();message.setText(owner.t("Nie udało się uruchomić aparatu.","Camera unavailable."));}
    }
    @Override public void surfaceChanged(SurfaceHolder h,int f,int w,int height){}
    @Override public void surfaceDestroyed(SurfaceHolder h){close();}
    void close(){
        closed=true;
        if(camera!=null){
            try{camera.setPreviewCallback(null);camera.stopPreview();}catch(RuntimeException ignored){}
            camera.release();camera=null;
        }
    }
}
