package app.kharcha.budget;
import android.os.Bundle;import android.service.notification.*;import java.util.*;

public class NotifListener extends NotificationListenerService{
  static final Set<String> PK=new HashSet<>(Arrays.asList("com.google.android.apps.nbu.paisa.user","com.phonepe.app","net.one97.paytm","in.org.npci.upiapp","com.dreamplug.androidapp"));
  static String s(CharSequence c){return c==null?"":c.toString();}
  @Override public void onNotificationPosted(StatusBarNotification n){
    if(!PK.contains(n.getPackageName()))return;
    Bundle e=n.getNotification().extras;
    Core.handle(this,"notif",s(e.getCharSequence("android.title"))+" "+s(e.getCharSequence("android.text")),System.currentTimeMillis(),false);
  }
}
