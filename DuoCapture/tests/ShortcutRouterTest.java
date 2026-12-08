package dev.misang.duocapture;
public final class ShortcutRouterTest {
 static int checks;
 static void check(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
 public static void main(String[] args){
  ShortcutRouter r=new ShortcutRouter(new int[]{106,106,106},new int[]{107,99,100});
  check(!r.event(1,106,true,0).consumed,"shared modifier passes");
  ShortcutRouter.Result both=r.event(1,107,true,0);
  check(both.action==0 && both.consumed,"both screen action");
  check(r.event(1,107,true,1).action==-1,"repeat cannot duplicate action");
  check(r.event(1,107,false,0).consumed,"both release swallowed");
  ShortcutRouter.Result top=r.event(1,99,true,0);
  check(top.action==1 && top.consumed,"top screen action independently routed");
  r.event(1,99,false,0);
  ShortcutRouter.Result bottom=r.event(1,100,true,0);
  check(bottom.action==2 && bottom.consumed,"bottom screen action independently routed");
  r.event(1,100,false,0);r.event(1,106,false,0);
  check(r.event(1,99,true,0).action==-1,"top trigger alone never captures");
  check(!r.event(1,99,false,0).consumed,"unmodified trigger passes");
  r.event(1,106,true,0);
  check(r.event(2,107,true,0).action==-1,"cannot combine different controllers");
  r.removeDevice(1);
  check(r.event(1,100,true,0).action==-1,"device reconnect clears held modifier");
  ShortcutRouter single=new ShortcutRouter(new int[]{0,106,0},new int[]{107,99,0});
  check(single.event(1,107,true,0).action==0,"single key and different chord coexist");
  check(single.event(1,107,false,0).consumed,"single key up consumed");
  check(!single.uses(100),"disabled action does not intercept keys");
  check(!ShortcutRouter.conflicts(106,107,106,99),"shared modifier allowed");
  check(ShortcutRouter.conflicts(106,107,106,107),"duplicate chord rejected");
  check(ShortcutRouter.conflicts(106,107,107,106),"reverse duplicate rejected");
  check(ShortcutRouter.conflicts(0,107,106,107),"single trigger overlap rejected");
  check(ShortcutRouter.conflicts(106,107,0,106),"single modifier overlap rejected");
  check(!ShortcutRouter.conflicts(0,0,106,107),"unassigned binding cannot conflict");
  check(!ShortcutRouter.conflicts(0,99,106,107),"independent single and chord allowed");
  ShortcutRouter ambiguous=new ShortcutRouter(new int[]{106,108},new int[]{99,99});
  ambiguous.event(1,106,true,0);ambiguous.event(1,108,true,0);
  check(ambiguous.event(1,99,true,0).action==0,"one event fires at most one action");
  System.out.println(checks+" multi-action routing checks passed");
 }
}
