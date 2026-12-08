package dev.misang.duocapture;

/** Per-controller state, independent of Android for regression tests. */
public final class ShortcutMatcher {
 public static final int PASS=0, CONSUME=1, FIRE=2;
 private final int modifier,trigger;
 private boolean modifierDown,triggerDown,consumeTrigger;
 public ShortcutMatcher(int modifier,int trigger){this.modifier=modifier;this.trigger=trigger;}
 public int event(int key,boolean down,int repeats){
  if(modifier!=0 && key==modifier){modifierDown=down;return PASS;}
  if(key!=trigger)return PASS;
  if(down){
   boolean first=!triggerDown && repeats==0;triggerDown=true;
   if(first && (modifier==0 || modifierDown)){consumeTrigger=true;return CONSUME|FIRE;}
   return consumeTrigger?CONSUME:PASS;
  }
  boolean consumed=consumeTrigger;triggerDown=false;consumeTrigger=false;
  return consumed?CONSUME:PASS;
 }
}
