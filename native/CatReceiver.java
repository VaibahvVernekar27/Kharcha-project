package app.kharcha.budget;
import android.app.NotificationManager;import android.content.*;import org.json.*;

public class CatReceiver extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){
    long ts=i.getLongExtra("ts",0);String cat=i.getStringExtra("cat");if(cat==null)return;
    synchronized(Core.class){try{SharedPreferences sp=Core.p(c);Core.enq(sp,new JSONObject().put("k","recat").put("ts",ts).put("cat",cat));}catch(Exception e){}}
    ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel((int)(ts%1000000));
  }
}
