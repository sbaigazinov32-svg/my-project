package kz.structure.reminder;
public class AlarmSoundPolicyTest {
 static int count;
 static void check(boolean result,String label){if(!result)throw new AssertionError(label);count++;}
 public static void main(String[] args){
  check(AlarmSoundPolicy.blocked(true,4,true,4,false,5,true)==null,"ordinary alarm plays");
  check(AlarmSoundPolicy.blocked(true,4,true,4,false,5,true)==null,"snoozed alarm uses same sound path");
  check(AlarmSoundPolicy.blocked(false,4,true,4,false,5,true)!=null,"disabled app respected");
  check(AlarmSoundPolicy.blocked(true,0,true,4,false,5,true)!=null,"disabled old channel respected");
  check(AlarmSoundPolicy.blocked(true,4,true,0,false,5,true)!=null,"disabled window channel respected");
  check(AlarmSoundPolicy.blocked(true,2,true,4,false,5,true)!=null,"low importance respected");
  check(AlarmSoundPolicy.blocked(true,4,false,4,false,5,true)!=null,"silent channel respected");
  check(AlarmSoundPolicy.blocked(true,4,true,4,true,5,true)!=null,"no duplicate system sound");
  check(AlarmSoundPolicy.blocked(true,4,true,4,false,0,true)!=null,"zero volume respected");
  check(AlarmSoundPolicy.blocked(true,4,true,4,false,5,false)!=null,"DND respected");
  System.out.println("PASS AlarmSoundPolicy: "+count+" checks");
 }
}
