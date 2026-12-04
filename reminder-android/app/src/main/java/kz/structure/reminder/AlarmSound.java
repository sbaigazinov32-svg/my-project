package kz.structure.reminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Build;
import java.util.concurrent.atomic.AtomicBoolean;

/** A short, bounded alarm player. Existing user channel settings remain authoritative. */
final class AlarmSound {
 static NotificationChannel windowChannel(NotificationManager manager,NotificationChannel source,int stage){
  // Respect a source the user lowered; never lower then try to re-raise a
  // persistent derivative channel (Android cannot raise its importance).
  if(source.getImportance()<NotificationManager.IMPORTANCE_HIGH)return source;
  String variant=source.shouldVibrate()?"_vibrate":"_quiet";
  NotificationChannel channel=new NotificationChannel("alarm_window_v1_"+stage+variant,
    source.getName()+" · окно",NotificationManager.IMPORTANCE_HIGH);
  // One sound owner: MediaPlayer plays the source channel's selected sound.
  // Android continues to deliver the window, notification and vibration.
  channel.setSound(null,null);
  channel.enableVibration(source.shouldVibrate());
  if(source.getVibrationPattern()!=null)channel.setVibrationPattern(source.getVibrationPattern());
  manager.createNotificationChannel(channel);
  return manager.getNotificationChannel(channel.getId());
 }

 static void play(Context context,NotificationChannel source,NotificationChannel window,
                  Runnable deliveryDone){
  Context c=context.getApplicationContext();
  NotificationManager manager=c.getSystemService(NotificationManager.class);
  AudioManager audio=c.getSystemService(AudioManager.class);
  int filter=manager.getCurrentInterruptionFilter();
  boolean priorityAlarms=false;
  if(filter==NotificationManager.INTERRUPTION_FILTER_PRIORITY){
   try{NotificationManager.Policy policy=Build.VERSION.SDK_INT>=30
        ?manager.getConsolidatedNotificationPolicy():manager.getNotificationPolicy();
     priorityAlarms=(policy.priorityCategories
       &NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS)!=0;}
   catch(SecurityException ignored){Diagnostics.log(c,"Звук: исключения режима Не беспокоить недоступны");}
  }
  boolean allowed=filter==NotificationManager.INTERRUPTION_FILTER_ALL
    ||filter==NotificationManager.INTERRUPTION_FILTER_ALARMS
    ||(filter==NotificationManager.INTERRUPTION_FILTER_PRIORITY&&(priorityAlarms||source.canBypassDnd()));
  String blocked=AlarmSoundPolicy.blocked(manager.areNotificationsEnabled(),source.getImportance(),
    source.getSound()!=null,window.getImportance(),window.getSound()!=null,
    audio.getStreamVolume(AudioManager.STREAM_ALARM),allowed);
  if(blocked!=null){Diagnostics.log(c,"Звук: "+blocked);deliveryDone.run();return;}
  Handler handler=new Handler(Looper.getMainLooper());
  MediaPlayer player;
  try{player=new MediaPlayer();}
  catch(RuntimeException error){Diagnostics.log(c,"Звук: проигрыватель недоступен "+error.getClass().getSimpleName());deliveryDone.run();return;}
  AtomicBoolean finished=new AtomicBoolean();
  Runnable cleanup=()->{if(!finished.compareAndSet(false,true))return;
    try{player.release();}finally{deliveryDone.run();}};
  Runnable timeout=()->{Diagnostics.log(c,"Звук: ограничение длительности сигнала");cleanup.run();};
  try{
   player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   player.setWakeMode(c,PowerManager.PARTIAL_WAKE_LOCK);
   player.setOnPreparedListener(mp->{if(finished.get())return;try{mp.start();Diagnostics.log(c,"Звук: начато воспроизведение сигнала");}
      catch(RuntimeException error){Diagnostics.log(c,"Звук: ошибка запуска "+error.getClass().getSimpleName());handler.removeCallbacks(timeout);cleanup.run();}});
   player.setOnCompletionListener(mp->{Diagnostics.log(c,"Звук: сигнал завершён");handler.removeCallbacks(timeout);cleanup.run();});
   player.setOnErrorListener((mp,what,extra)->{Diagnostics.log(c,"Звук: ошибка проигрывателя "+what+"/"+extra);handler.removeCallbacks(timeout);cleanup.run();return true;});
   handler.postDelayed(timeout,4500);
   player.setDataSource(c,source.getSound());
   player.prepareAsync();
  }catch(Exception error){Diagnostics.log(c,"Звук: ошибка подготовки "+error.getClass().getSimpleName());handler.removeCallbacks(timeout);cleanup.run();}
 }
}
