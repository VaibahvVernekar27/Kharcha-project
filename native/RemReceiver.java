package app.kharcha.budget;
import android.app.*;import android.content.*;import org.json.*;import java.util.Calendar;

public class RemReceiver extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){
    if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){plan(c);return;}
    String t=i.getStringExtra("t");if(t==null)return;SharedPreferences sp=Core.p(c);
    try{
      if(t.equals("eve")&&sp.getBoolean("hasLeft",false))Core.post(c,9001,"Any cash spending today?","Tap to add it so your numbers stay true.");
      if(t.equals("wk")&&!sp.getString("wk","").isEmpty())Core.post(c,9003,"Your week with Kharcha",sp.getString("wk",""));
      if(t.equals("emi")){JSONArray l=new JSONArray(sp.getString("loans","[]"));int today=Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        for(int k=0;k<l.length();k++){JSONObject o=l.getJSONObject(k);int d=o.getInt("d")-today;
          if(d>=0&&d<=2)Core.post(c,9100+k,"EMI due "+(d==0?"today":"in "+d+" day"+(d>1?"s":"")),o.getString("n")+", \u20B9"+o.getLong("e"));}}
    }catch(Exception e){}
  }
  static void plan(Context c){AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    set(c,am,1,"eve",21,AlarmManager.INTERVAL_DAY,-1);set(c,am,2,"emi",9,AlarmManager.INTERVAL_DAY,-1);set(c,am,3,"wk",20,AlarmManager.INTERVAL_DAY*7,Calendar.SUNDAY);}
  static void set(Context c,AlarmManager am,int id,String t,int h,long iv,int dow){
    Calendar cal=Calendar.getInstance();cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);
    if(dow>0)while(cal.get(Calendar.DAY_OF_WEEK)!=dow)cal.add(Calendar.DAY_OF_MONTH,1);
    while(cal.getTimeInMillis()<System.currentTimeMillis())cal.add(Calendar.DAY_OF_MONTH,dow>0?7:1);
    am.setInexactRepeating(AlarmManager.RTC_WAKEUP,cal.getTimeInMillis(),iv,PendingIntent.getBroadcast(c,id,new Intent(c,RemReceiver.class).putExtra("t",t),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
  }
}
