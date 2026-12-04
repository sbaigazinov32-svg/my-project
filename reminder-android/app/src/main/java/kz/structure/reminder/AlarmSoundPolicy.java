package kz.structure.reminder;

/** Decisions use existing channel/user settings; no stream volume is changed. */
final class AlarmSoundPolicy {
 static String blocked(boolean notificationsEnabled,int sourceImportance,boolean sourceSound,
                       int windowImportance,boolean windowSound,int alarmVolume,
                       boolean interruptionAllowsAlarm){
  if(!notificationsEnabled)return "Уведомления отключены";
  if(sourceImportance<3||windowImportance<3)return "Канал без звукового оповещения";
  if(!sourceSound)return "Звук канала отключён";
  if(windowSound)return "Звук воспроизводит Android";
  if(alarmVolume<=0)return "Громкость будильника равна нулю";
  if(!interruptionAllowsAlarm)return "Звук ограничен режимом Не беспокоить";
  return null;
 }
}
