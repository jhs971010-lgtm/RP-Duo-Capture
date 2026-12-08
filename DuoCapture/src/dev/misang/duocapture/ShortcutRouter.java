package dev.misang.duocapture;
import java.util.HashMap;

/** Routes one controller event to at most one capture action. */
public final class ShortcutRouter {
 public static final class Result {
  public final int action;public final boolean consumed;
  Result(int action,boolean consumed){this.action=action;this.consumed=consumed;}
 }
 private final int[] modifiers,triggers;
 private final HashMap<Integer,ShortcutMatcher[]> devices=new HashMap<>();
 public ShortcutRouter(int[] modifiers,int[] triggers){
  if(modifiers.length!=triggers.length)throw new IllegalArgumentException("Different action counts");
  this.modifiers=modifiers.clone();this.triggers=triggers.clone();
 }
 public void removeDevice(int id){devices.remove(id);}
 public boolean uses(int key){for(int i=0;i<triggers.length;i++)if(triggers[i]!=0 && (key==triggers[i] || key==modifiers[i]))return true;return false;}
 public Result event(int device,int key,boolean down,int repeats){
  ShortcutMatcher[] state=devices.get(device);
  if(state==null){state=new ShortcutMatcher[triggers.length];for(int i=0;i<state.length;i++)if(triggers[i]!=0)state[i]=new ShortcutMatcher(modifiers[i],triggers[i]);devices.put(device,state);}
  int action=-1;boolean consumed=false;
  for(int i=0;i<state.length;i++)if(state[i]!=null){
   int result=state[i].event(key,down,repeats);
   consumed|=(result&ShortcutMatcher.CONSUME)!=0;
   if(action==-1 && (result&ShortcutMatcher.FIRE)!=0)action=i;
  }
  return new Result(action,consumed);
 }
 /** A single key may not also be part of another action's chord. Shared modifiers are allowed. */
 public static boolean conflicts(int m1,int t1,int m2,int t2){
  if(t1==0 || t2==0)return false;
  if(m1==0)return t1==t2 || t1==m2;
  if(m2==0)return t2==t1 || t2==m1;
  return (m1==m2 && t1==t2) || (m1==t2 && t1==m2);
 }
}
