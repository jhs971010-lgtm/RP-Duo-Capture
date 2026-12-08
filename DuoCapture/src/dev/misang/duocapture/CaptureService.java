package dev.misang.duocapture;
import android.accessibilityservice.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.hardware.display.DisplayManager;
import android.hardware.input.InputManager;
import android.content.SharedPreferences;
import android.content.Context;
import android.media.AudioAttributes;
import android.provider.DocumentsContract;
import android.graphics.Bitmap;
import android.hardware.HardwareBuffer;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.*;
import android.util.Log;
import android.widget.Toast;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public class CaptureService extends AccessibilityService {
 static CaptureService instance;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private boolean busy=false,destroyed=false;
 private ShortcutRouter router;
 private SharedPreferences prefs;
 private final SharedPreferences.OnSharedPreferenceChangeListener preferenceListener=(p,k)->{if(k==null || k.startsWith("modifier") || k.startsWith("trigger"))router=null;};
 private InputManager inputManager;
 private final InputManager.InputDeviceListener deviceListener=new InputManager.InputDeviceListener(){
  public void onInputDeviceAdded(int id){if(router!=null)router.removeDevice(id);}
  public void onInputDeviceChanged(int id){if(router!=null)router.removeDevice(id);}
  public void onInputDeviceRemoved(int id){if(router!=null)router.removeDevice(id);}
 };
 private int successes=0;
 public void onServiceConnected(){
  destroyed=false;instance=this;AccessibilityServiceInfo info=getServiceInfo();info.flags|=AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;setServiceInfo(info);
  prefs=ShortcutSettings.prefs(this);prefs.registerOnSharedPreferenceChangeListener(preferenceListener);
  inputManager=(InputManager)getSystemService(INPUT_SERVICE);inputManager.registerInputDeviceListener(deviceListener,handler);
 }
 public void onAccessibilityEvent(AccessibilityEvent e){}
 public void onInterrupt(){router=null;}
 public void onDestroy(){destroyed=true;instance=null;handler.removeCallbacksAndMessages(null);if(prefs!=null)prefs.unregisterOnSharedPreferenceChangeListener(preferenceListener);if(inputManager!=null)inputManager.unregisterInputDeviceListener(deviceListener);io.shutdown();super.onDestroy();}
 protected boolean onKeyEvent(KeyEvent e){
  if(MainActivity.recorder!=null){router=null;return MainActivity.record(e);}
  if(e.getAction()!=KeyEvent.ACTION_DOWN && e.getAction()!=KeyEvent.ACTION_UP)return false;
  if(router==null){
   int[] modifiers=new int[ShortcutSettings.COUNT],triggers=new int[ShortcutSettings.COUNT];
   for(int i=0;i<triggers.length;i++){modifiers[i]=ShortcutSettings.modifier(this,i);triggers[i]=ShortcutSettings.trigger(this,i);}
   router=new ShortcutRouter(modifiers,triggers);
  }
  if(!router.uses(e.getKeyCode()))return false;
  ShortcutRouter.Result result=router.event(e.getDeviceId(),e.getKeyCode(),e.getAction()==KeyEvent.ACTION_DOWN,e.getRepeatCount());
  if(result.action>=0)capture(result.action);
  return result.consumed;
 }
 private static final class Panel {
  final Display display;final String name;
  Panel(Display display,String name){this.display=display;this.name=name;}
 }
 private static final class SaveOptions {
  final boolean jpeg,confirmation,vibration;
  final int quality;
  final String tree;
  SaveOptions(Context c){jpeg=ShortcutSettings.jpeg(c);confirmation=ShortcutSettings.confirmation(c);vibration=ShortcutSettings.vibration(c);tree=ShortcutSettings.folderUri(c);quality=ShortcutSettings.quality(c);}
 }
 static void vibrateOnce(Context context){
  Vibrator motor=(Vibrator)context.getSystemService(Context.VIBRATOR_SERVICE);
  if(motor==null || !motor.hasVibrator())return;
  int strength=ShortcutSettings.strength(context);
  boolean amplitude=motor.hasAmplitudeControl();
  int duration=amplitude?35:new int[]{15,35,70}[strength];
  int intensity=amplitude?new int[]{60,140,255}[strength]:VibrationEffect.DEFAULT_AMPLITUDE;
  try{motor.vibrate(VibrationEffect.createOneShot(duration,intensity),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());}
  catch(RuntimeException e){Log.w("DuoCapture","Vibration unavailable",e);}
 }
 public void capture(int action){
  if(busy || destroyed)return;
  if(action<0 || action>=ShortcutSettings.COUNT)return;
  busy=true;successes=0;
  SaveOptions options=new SaveOptions(this);
  String stamp=new SimpleDateFormat("yyyyMMdd_HHmmss_SSS",Locale.US).format(new Date());
  ArrayList<Panel> displays=new ArrayList<>();
  DisplayManager dm=(DisplayManager)getSystemService(DISPLAY_SERVICE);
  Display top=dm.getDisplay(Display.DEFAULT_DISPLAY),bottom=null;
  for(Display d:dm.getDisplays())if(d.getDisplayId()!=Display.DEFAULT_DISPLAY && (d.getFlags()&Display.FLAG_PRESENTATION)!=0){bottom=d;break;}
  if(action!=ShortcutSettings.BOTTOM && top!=null)displays.add(new Panel(top,"top"));
  if(action!=ShortcutSettings.TOP && bottom!=null)displays.add(new Panel(bottom,"bottom"));
  saveNext(displays,0,stamp,action,options);
 }
 private void saveNext(ArrayList<Panel> ds,int index,String stamp,int action,SaveOptions options){
  if(destroyed)return;
  if(index>=ds.size()){
   busy=false;
   int expected=action==ShortcutSettings.BOTH?2:1;
   boolean complete=successes==expected;
   if(complete && options.vibration)vibrateOnce(this);
   if(!complete || options.confirmation)Toast.makeText(this,complete?(action==ShortcutSettings.BOTH?"상·하 화면 저장 완료":action==ShortcutSettings.TOP?"상단 화면 저장 완료":"하단 화면 저장 완료"):"캡처 "+successes+"/"+expected+"개 저장됨 · 화면이 없거나 캡처하지 못했습니다",Toast.LENGTH_SHORT).show();
   return;
  }
  Panel target=ds.get(index);Display d=target.display;String panel=target.name;
  takeScreenshot(d.getDisplayId(),getMainExecutor(),new TakeScreenshotCallback(){
   public void onSuccess(ScreenshotResult r){
    if(destroyed){r.getHardwareBuffer().close();return;}
    io.execute(()->{
     Uri uri=null;Bitmap hardware=null,bitmap=null;HardwareBuffer buffer=r.getHardwareBuffer();
     try{
      hardware=Bitmap.wrapHardwareBuffer(buffer,r.getColorSpace());
      if(hardware==null)throw new Exception("No bitmap");
      bitmap=hardware.copy(Bitmap.Config.ARGB_8888,false);
      String filename="Duo_"+stamp+"_"+panel+(options.jpeg?".jpg":".png");
      String mime=options.jpeg?"image/jpeg":"image/png";
      if(options.tree.isEmpty()){
       ContentValues v=new ContentValues();v.put(MediaStore.Images.Media.DISPLAY_NAME,filename);v.put(MediaStore.Images.Media.MIME_TYPE,mime);v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Screenshots");v.put(MediaStore.Images.Media.IS_PENDING,1);
       uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
      }else{
       Uri tree=Uri.parse(options.tree);Uri folder=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
       uri=DocumentsContract.createDocument(getContentResolver(),folder,mime,filename);
      }
      if(uri==null)throw new Exception("Cannot create capture file");
      try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null || !bitmap.compress(options.jpeg?Bitmap.CompressFormat.JPEG:Bitmap.CompressFormat.PNG,options.jpeg?options.quality:100,out))throw new Exception("Image encoding failed");}
      if(options.tree.isEmpty()){ContentValues done=new ContentValues();done.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(uri,done,null,null);}
      successes++;
     }catch(Exception e){
      if(uri!=null)try{if(options.tree.isEmpty())getContentResolver().delete(uri,null,null);else DocumentsContract.deleteDocument(getContentResolver(),uri);}catch(Exception cleanup){Log.w("DuoCapture","Cannot remove incomplete capture",cleanup);}
      Log.e("DuoCapture","save "+panel,e);
     }
     finally{if(bitmap!=null)bitmap.recycle();if(hardware!=null)hardware.recycle();buffer.close();handler.postDelayed(()->saveNext(ds,index+1,stamp,action,options),400);}
    });
   }
   public void onFailure(int error){Log.e("DuoCapture","capture "+panel+" error="+error);handler.postDelayed(()->saveNext(ds,index+1,stamp,action,options),400);}
  });
 }
}
