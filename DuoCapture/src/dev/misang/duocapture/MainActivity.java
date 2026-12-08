package dev.misang.duocapture;
import android.app.*;
import android.os.Bundle;
import android.os.Vibrator;
import android.content.Intent;
import android.content.UriPermission;
import android.net.Uri;
import android.database.Cursor;
import android.provider.DocumentsContract;
import android.graphics.Color;
import android.graphics.Typeface;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
 static MainActivity recorder;
 private TextView status,recordHint,folderLabel;
 private static final int PICK_FOLDER=41;
 private final TextView[] bindings=new TextView[ShortcutSettings.COUNT];
 private AlertDialog dialog;
 private boolean twoKeys;
 private int recordingAction,first,pending,stage;
 private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 private TextView text(LinearLayout parent,String value,int size){
  TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(Color.rgb(30,41,59));
  t.setPadding(0,dp(4),0,dp(4));parent.addView(t);return t;
 }
 private Button button(String label,View.OnClickListener action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(action);return b;}
 private void fullButton(LinearLayout p,String label,View.OnClickListener action){p.addView(button(label,action),new LinearLayout.LayoutParams(-1,-2));}
 public void onCreate(Bundle b){
  super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(240,244,248));getWindow().setNavigationBarColor(Color.rgb(240,244,248));getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(240,244,248));
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(12),dp(20),dp(24));scroll.addView(l);
  text(l,"듀오 캡처",27);status=text(l,"",15);
  text(l,"캡처할 화면마다 버튼을 따로 배정하세요.\n조합은 첫 번째 버튼을 누른 채 두 번째 버튼을 누르면 됩니다.",15);
  for(int a=0;a<ShortcutSettings.COUNT;a++){
   final int action=a;
   LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(14),dp(8),dp(14),dp(8));card.setBackgroundColor(Color.WHITE);
   LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(10);l.addView(card,cp);
   text(card,ShortcutSettings.TITLES[a],20).setTypeface(null,Typeface.BOLD);
   bindings[a]=text(card,"",18);
   LinearLayout row=new LinearLayout(this);row.setOrientation(0);card.addView(row);
   row.addView(button("버튼 배정",v->chooseMode(action)),new LinearLayout.LayoutParams(0,-2,1));
   row.addView(button("배정 해제",v->{ShortcutSettings.save(this,action,0,0);refresh();}),new LinearLayout.LayoutParams(0,-2,1));
   row.addView(button("캡처 테스트",v->{CaptureService s=CaptureService.instance;if(s!=null)s.capture(action);else Toast.makeText(this,"먼저 접근성에서 듀오 캡처를 켜주세요",Toast.LENGTH_LONG).show();}),new LinearLayout.LayoutParams(0,-2,1));
  }
  Switch confirmation=new Switch(this);confirmation.setText("캡처 완료 알림");confirmation.setTextSize(18);confirmation.setTextColor(Color.rgb(30,41,59));confirmation.setPadding(0,dp(14),dp(8),dp(8));confirmation.setChecked(ShortcutSettings.confirmation(this));confirmation.setOnCheckedChangeListener((v,enabled)->ShortcutSettings.confirmation(this,enabled));l.addView(confirmation,new LinearLayout.LayoutParams(-1,-2));
  text(l,"끄면 저장 완료 메시지 없이 캡처합니다. 실패 안내는 계속 표시합니다.",14);
  Switch vibration=new Switch(this);vibration.setText("캡처 완료 진동");vibration.setTextSize(18);vibration.setTextColor(Color.rgb(30,41,59));vibration.setPadding(0,dp(10),dp(8),dp(8));vibration.setChecked(ShortcutSettings.vibration(this));vibration.setOnCheckedChangeListener((v,enabled)->ShortcutSettings.vibration(this,enabled));l.addView(vibration,new LinearLayout.LayoutParams(-1,-2));
  text(l,"저장 완료 후 짧게 진동합니다. 알림과 별도로 설정할 수 있습니다.",14);
  text(l,"진동 세기",18);
  Spinner strength=new Spinner(this);strength.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"약하게","보통","강하게"}));strength.setSelection(ShortcutSettings.strength(this));strength.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int position,long id){ShortcutSettings.strength(MainActivity.this,position);}public void onNothingSelected(AdapterView<?> p){}});l.addView(strength);
  Vibrator motor=(Vibrator)getSystemService(VIBRATOR_SERVICE);
  if(motor==null || !motor.hasVibrator()){vibration.setEnabled(false);strength.setEnabled(false);text(l,"이 기기는 진동을 지원하지 않습니다.",14);}
  else if(!motor.hasAmplitudeControl())text(l,"이 기기는 진동 세기 조절을 지원하지 않아, 진동 길이로 체감 차이를 줍니다.",14);
  fullButton(l,"진동 세기 테스트",v->CaptureService.vibrateOnce(this));
  text(l,"저장 형식",20).setTypeface(null,Typeface.BOLD);
  RadioGroup formats=new RadioGroup(this);formats.setOrientation(RadioGroup.HORIZONTAL);
  RadioButton png=new RadioButton(this);png.setId(View.generateViewId());png.setText("PNG · 선명한 원본");formats.addView(png,new RadioGroup.LayoutParams(0,-2,1));
  RadioButton jpeg=new RadioButton(this);jpeg.setId(View.generateViewId());jpeg.setText("JPEG · 품질 조절");formats.addView(jpeg,new RadioGroup.LayoutParams(0,-2,1));
  formats.check(ShortcutSettings.jpeg(this)?jpeg.getId():png.getId());l.addView(formats);
  TextView qualityLabel=text(l,"JPEG 품질 · "+ShortcutSettings.quality(this)+" / 100",16);
  SeekBar quality=new SeekBar(this);quality.setMin(1);quality.setMax(100);quality.setProgress(ShortcutSettings.quality(this));quality.setEnabled(ShortcutSettings.jpeg(this));l.addView(quality,new LinearLayout.LayoutParams(-1,dp(44)));
  quality.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int value,boolean user){qualityLabel.setText("JPEG 품질 · "+value+" / 100");if(user)ShortcutSettings.quality(MainActivity.this,value);}});
  formats.setOnCheckedChangeListener((g,id)->{boolean enabled=id==jpeg.getId();ShortcutSettings.jpeg(this,enabled);quality.setEnabled(enabled);});
  text(l,"기본값은 90입니다. 100도 손실 압축이며, 원본을 그대로 보존하려면 PNG를 선택하세요.",14);
  text(l,"저장 폴더",20).setTypeface(null,Typeface.BOLD);folderLabel=text(l,"",16);
  fullButton(l,"저장 폴더 선택",v->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);String current=ShortcutSettings.folderUri(this);pick.putExtra(DocumentsContract.EXTRA_INITIAL_URI,current.isEmpty()?DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Pictures"):DocumentsContract.buildDocumentUriUsingTree(Uri.parse(current),DocumentsContract.getTreeDocumentId(Uri.parse(current))));startActivityForResult(pick,PICK_FOLDER);});
  fullButton(l,"기본 저장 폴더로 복원",v->{String old=ShortcutSettings.folderUri(this);ShortcutSettings.folder(this,"","Pictures/Screenshots");releaseFolder(old);refresh();});
  fullButton(l,"접근성 설정 열기",v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
  fullButton(l,"기본 키 배정으로 복원",v->new AlertDialog.Builder(this).setTitle("기본 키 배정으로 복원할까요?").setMessage("상·하 모두: L3 + R3\n상단만·하단만: 버튼 미배정\n완료 알림 설정은 유지합니다.").setPositiveButton("복원",(d,n)->{ShortcutSettings.defaults(this);refresh();}).setNegativeButton("취소",null).show());
  text(l,"상단 파일 이름은 _top, 하단은 _bottom으로 끝납니다.\n버튼 배정·저장 설정은 재부팅 후에도 유지됩니다. 조합의 각 버튼을 따로 누르면 원래 입력이 전달됩니다. 먼저 누른 버튼은 조합 중에도 게임에 전달될 수 있습니다. 단독 캡처 버튼은 게임으로 전달되지 않습니다.",14);
  fullButton(l,"라이선스 · 비상업적 이용",v->new AlertDialog.Builder(this).setTitle("PolyForm Noncommercial 1.0.0").setMessage("무료·비상업적 사용, 수정, 재배포를 허용합니다. 유료 판매, 유료 앱 포함, 광고 수익 등 영리 이용은 허용하지 않습니다.\n\n배포할 때 라이선스 또는 아래 URL과 저작권 고지를 유지해야 합니다. 공식 라이선스 전문이 우선합니다.\n\nhttps://polyformproject.org/licenses/noncommercial/1.0.0.txt\n\nRequired Notice: Copyright (c) 2026 Duo Capture contributors.").setPositiveButton("전문 보기",(d,n)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://polyformproject.org/licenses/noncommercial/1.0.0.txt")))).setNegativeButton("닫기",null).show());
  setContentView(scroll);refresh();
 }
 protected void onResume(){super.onResume();refresh();}
 protected void onPause(){if(dialog!=null)dialog.dismiss();super.onPause();}
 private void refresh(){if(status==null)return;status.setText(CaptureService.instance!=null?"● 캡처 사용 중":"○ 접근성에서 듀오 캡처를 켜주세요");for(int a=0;a<bindings.length;a++)if(bindings[a]!=null)bindings[a].setText(ShortcutSettings.description(this,a));if(folderLabel!=null)folderLabel.setText(ShortcutSettings.folderName(this));}
 private void releaseFolder(String old){if(old.isEmpty())return;try{for(UriPermission p:getContentResolver().getPersistedUriPermissions())if(p.getUri().toString().equals(old))getContentResolver().releasePersistableUriPermission(p.getUri(),(p.isReadPermission()?Intent.FLAG_GRANT_READ_URI_PERMISSION:0)|(p.isWritePermission()?Intent.FLAG_GRANT_WRITE_URI_PERMISSION:0));}catch(RuntimeException ignored){}}
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(request!=PICK_FOLDER || result!=RESULT_OK || data==null || data.getData()==null)return;
  Uri uri=data.getData();String previous=ShortcutSettings.folderUri(this);int flags=data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
  try{
   if((flags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)==0)throw new SecurityException("No write access");
   getContentResolver().takePersistableUriPermission(uri,flags);
   Uri document=DocumentsContract.buildDocumentUriUsingTree(uri,DocumentsContract.getTreeDocumentId(uri));String name="선택한 폴더";
   try(Cursor cursor=getContentResolver().query(document,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){if(cursor!=null && cursor.moveToFirst())name=cursor.getString(0);}
   if("com.android.externalstorage.documents".equals(uri.getAuthority())){String id=DocumentsContract.getTreeDocumentId(uri);name=id.startsWith("primary:")?"내부 저장소 / "+id.substring(8):"SD 카드 / "+id.substring(id.indexOf(':')+1);}
   ShortcutSettings.folder(this,uri.toString(),name);if(!previous.equals(uri.toString()))releaseFolder(previous);refresh();
  }catch(RuntimeException e){if(!previous.equals(uri.toString()))releaseFolder(uri.toString());Toast.makeText(this,"이 폴더에 저장할 수 없습니다. 다른 폴더를 선택해주세요.",Toast.LENGTH_LONG).show();}
 }
 private void chooseMode(int action){new AlertDialog.Builder(this).setTitle(ShortcutSettings.TITLES[action]+" · 버튼 배정").setItems(new String[]{"버튼 두 개 조합","버튼 하나"},(d,n)->beginRecording(action,n==0)).setNegativeButton("취소",null).show();}
 private void beginRecording(int action,boolean two){
  recordingAction=action;twoKeys=two;first=0;pending=0;stage=0;
  recordHint=new TextView(this);recordHint.setTextSize(20);recordHint.setPadding(dp(24),dp(20),dp(24),dp(20));
  recordHint.setText(two?"먼저 누를 게임패드 버튼을 눌렀다가 놓아주세요.":"캡처에 사용할 게임패드 버튼을 눌렀다가 놓아주세요.");
  dialog=new AlertDialog.Builder(this).setTitle(ShortcutSettings.TITLES[action]+" · 등록").setView(recordHint).setNegativeButton("취소",null).create();
  dialog.setOnKeyListener((d,k,e)->record(e));
  dialog.setOnDismissListener(d->{recorder=null;dialog=null;pending=0;refresh();});dialog.show();recorder=this;
 }
 static boolean record(KeyEvent e){MainActivity a=recorder;return a!=null && a.recordKey(e);}
 public boolean dispatchKeyEvent(KeyEvent e){if(record(e))return true;return super.dispatchKeyEvent(e);}
 private boolean recordKey(KeyEvent e){
  int k=e.getKeyCode();if(!KeyEvent.isGamepadButton(k))return false;
  if(e.getAction()==KeyEvent.ACTION_DOWN){
   if(e.getRepeatCount()!=0 || pending!=0)return true;
   if(twoKeys && stage==1 && k==first){recordHint.setText("첫 번째 버튼과 다른 버튼을 눌러주세요.");return true;}
   pending=k;recordHint.setText(ShortcutSettings.label(k)+" 감지됨 · 버튼을 놓아주세요.");return true;
  }
  if(e.getAction()==KeyEvent.ACTION_UP && k==pending){
   pending=0;
   if(twoKeys && stage==0){first=k;stage=1;recordHint.setText("첫 번째: "+ShortcutSettings.label(k)+"\n이제 함께 누를 두 번째 버튼을 눌렀다가 놓아주세요.");}
   else{
    int modifier=twoKeys?first:0;
    int conflict=ShortcutSettings.conflict(this,recordingAction,modifier,k);
    if(conflict>=0){first=0;stage=0;recordHint.setText("‘"+ShortcutSettings.TITLES[conflict]+"’의 버튼과 겹칩니다.\n다른 버튼으로 처음부터 등록해주세요.\n두 조합의 첫 번째 버튼은 같아도 됩니다.");return true;}
    ShortcutSettings.save(this,recordingAction,modifier,k);dialog.dismiss();Toast.makeText(this,ShortcutSettings.TITLES[recordingAction]+": "+ShortcutSettings.description(this,recordingAction),Toast.LENGTH_SHORT).show();
   }
  }
  return true;
 }
}
