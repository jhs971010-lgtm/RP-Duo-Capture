package dev.misang.duocapture;
public final class ShortcutMatcherTest {
 static int checks;
 static void expect(int value,int wanted,String name){checks++;if(value!=wanted)throw new AssertionError(name+": "+value+" != "+wanted);}
 public static void main(String[] args){
  ShortcutMatcher chord=new ShortcutMatcher(106,107);
  expect(chord.event(107,true,0),0,"R3 alone down passes");
  expect(chord.event(107,false,0),0,"R3 alone up passes");
  expect(chord.event(106,true,0),0,"modifier passes");
  expect(chord.event(107,true,0),3,"chord fires and consumes");
  expect(chord.event(107,true,1),1,"held repeat never fires twice");
  expect(chord.event(106,false,0),0,"modifier released first still passes");
  expect(chord.event(107,false,0),1,"trigger release still consumed");
  expect(chord.event(106,true,0),0,"second chord modifier");
  expect(chord.event(107,true,0),3,"second chord works");
  expect(chord.event(107,false,0),1,"second chord trigger release");
  expect(chord.event(107,true,0),3,"modifier can stay held for another capture");
  chord.event(107,false,0);chord.event(106,false,0);
  expect(chord.event(99,true,0),0,"unrelated game button passes");
  ShortcutMatcher changed=new ShortcutMatcher(106,99);
  changed.event(106,true,0);
  expect(changed.event(107,true,0),0,"old trigger passes after reassignment");
  expect(changed.event(99,true,0),3,"L3+X custom chord works");
  ShortcutMatcher reverse=new ShortcutMatcher(106,107);
  expect(reverse.event(107,true,0),0,"reverse order trigger passes");
  expect(reverse.event(106,true,0),0,"reverse order does not fire");
  expect(reverse.event(107,false,0),0,"reverse order up also passes");
  ShortcutMatcher single=new ShortcutMatcher(0,107);
  expect(single.event(106,true,0),0,"single binding leaves other button alone");
  expect(single.event(107,true,0),3,"single trigger fires");
  expect(single.event(107,true,1),1,"single repeat consumed without refiring");
  expect(single.event(107,false,0),1,"single release consumed");
  expect(single.event(107,true,0),3,"single next press fires");
  ShortcutMatcher secondController=new ShortcutMatcher(106,107);
  expect(secondController.event(107,true,0),0,"another controller cannot complete chord");
  System.out.println(checks+" shortcut behavior checks passed");
 }
}
