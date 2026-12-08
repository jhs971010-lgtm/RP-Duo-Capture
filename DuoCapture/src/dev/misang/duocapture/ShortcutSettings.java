package dev.misang.duocapture;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;
final class ShortcutSettings {
 static final String FILE="shortcut";
 static final int BOTH=0,TOP=1,BOTTOM=2,COUNT=3;
 static final String[] TITLES={"상·하 모두 캡처","상단만 캡처","하단만 캡처"};
 static SharedPreferences prefs(Context c){return c.getSharedPreferences(FILE,Context.MODE_PRIVATE);}
 static int modifier(Context c,int action){SharedPreferences p=prefs(c);return p.getInt("modifier_"+action,action==BOTH?p.getInt("modifier",106):0);}
 static int trigger(Context c,int action){SharedPreferences p=prefs(c);return p.getInt("trigger_"+action,action==BOTH?p.getInt("trigger",107):0);}
 static void save(Context c,int action,int modifier,int trigger){prefs(c).edit().putInt("modifier_"+action,modifier).putInt("trigger_"+action,trigger).apply();}
 static void defaults(Context c){SharedPreferences.Editor e=prefs(c).edit();for(int a=0;a<COUNT;a++){e.putInt("modifier_"+a,a==BOTH?106:0);e.putInt("trigger_"+a,a==BOTH?107:0);}e.apply();}
 static int conflict(Context c,int action,int m,int t){for(int a=0;a<COUNT;a++)if(a!=action && ShortcutRouter.conflicts(m,t,modifier(c,a),trigger(c,a)))return a;return -1;}
 static boolean confirmation(Context c){return prefs(c).getBoolean("confirmation",true);}
 static void confirmation(Context c,boolean enabled){prefs(c).edit().putBoolean("confirmation",enabled).apply();}
 static boolean vibration(Context c){return prefs(c).getBoolean("vibration",false);}
 static void vibration(Context c,boolean enabled){prefs(c).edit().putBoolean("vibration",enabled).apply();}
 static int strength(Context c){return Math.max(0,Math.min(2,prefs(c).getInt("vibration_strength",1)));}
 static void strength(Context c,int value){prefs(c).edit().putInt("vibration_strength",value).apply();}
 static boolean jpeg(Context c){return "jpeg".equals(prefs(c).getString("image_format","png"));}
 static void jpeg(Context c,boolean enabled){prefs(c).edit().putString("image_format",enabled?"jpeg":"png").apply();}
 static int quality(Context c){return Math.max(1,Math.min(100,prefs(c).getInt("jpeg_quality",90)));}
 static void quality(Context c,int value){prefs(c).edit().putInt("jpeg_quality",Math.max(1,Math.min(100,value))).apply();}
 static String folderUri(Context c){return prefs(c).getString("folder_uri","");}
 static String folderName(Context c){return prefs(c).getString("folder_name","Pictures/Screenshots");}
 static void folder(Context c,String uri,String name){prefs(c).edit().putString("folder_uri",uri).putString("folder_name",name).apply();}
 static String label(int key){
  switch(key){
   case KeyEvent.KEYCODE_BUTTON_THUMBL:return "L3";
   case KeyEvent.KEYCODE_BUTTON_THUMBR:return "R3";
   case KeyEvent.KEYCODE_BUTTON_L1:return "L1";
   case KeyEvent.KEYCODE_BUTTON_R1:return "R1";
   case KeyEvent.KEYCODE_BUTTON_L2:return "L2";
   case KeyEvent.KEYCODE_BUTTON_R2:return "R2";
   case KeyEvent.KEYCODE_BUTTON_SELECT:return "SELECT";
   case KeyEvent.KEYCODE_BUTTON_START:return "START";
   case KeyEvent.KEYCODE_BUTTON_MODE:return "MODE";
   default:return KeyEvent.keyCodeToString(key).replace("KEYCODE_BUTTON_","");
  }
 }
 static String description(Context c,int action){int trigger=trigger(c,action);if(trigger==0)return "버튼 미배정";int m=modifier(c,action);String t=label(trigger);return m==0?t+" 단독":label(m)+" + "+t;}
}
