package de.mini4k.bruecke;

import android.app.*;
import android.content.Intent;
import android.os.IBinder;

/** Vordergrunddienst: haelt die App am Leben, solange der Controller verbunden ist (Android hatte sie bei vollem RAM beendet). */
public class Dienst extends Service {
    @Override public int onStartCommand(Intent i,int f,int id){
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("flug","Verbindung zur Drohne",NotificationManager.IMPORTANCE_LOW));
        try { startForeground(1,new Notification.Builder(this,"flug").setSmallIcon(android.R.drawable.ic_menu_send).setContentTitle("Mini2 verbunden")
            .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).build()); }
        catch(RuntimeException e){ Protokoll.e(MainActivity.TAG,"Dienst",e); stopSelf(); }        // ohne Dienst laeuft die App weiter, nur ohne Schutz vor dem Aufraeumen
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent i){ return null; }
}
