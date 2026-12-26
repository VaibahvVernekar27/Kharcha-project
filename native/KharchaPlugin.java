package app.kharcha.budget;
import android.Manifest;import android.content.*;import android.database.Cursor;import android.net.Uri;import android.os.*;import android.provider.Settings;
import com.getcapacitor.*;import com.getcapacitor.annotation.CapacitorPlugin;import org.json.JSONArray;

@CapacitorPlugin(name="Kharcha")
public class KharchaPlugin extends Plugin{
  boolean has(String p){return Build.VERSION.SDK_INT<23||getContext().checkSelfPermission(p)==android.content.pm.PackageManager.PERMISSION_GRANTED;}
  void go(Intent i){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);getContext().startActivity(i);}
  void appInfo(){go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getContext().getPackageName())));}

  @PluginMethod public void drain(PluginCall c){
    try{synchronized(Core.class){SharedPreferences sp=Core.p(getContext());String q=sp.getString("q","[]");sp.edit().putString("q","[]").apply();
      JSObject o=new JSObject();o.put("items",new JSONArray(q));c.resolve(o);}}catch(Exception e){c.reject("drain failed");}
  }
  @PluginMethod public void setSnapshot(PluginCall c){
    synchronized(Core.class){SharedPreferences.Editor ed=Core.p(getContext()).edit();
      Double l=c.getDouble("left");if(l!=null)ed.putFloat("left",l.floatValue());
      ed.putBoolean("hasLeft",Boolean.TRUE.equals(c.getBoolean("hasLeft",false)));
      if(c.getString("rules")!=null)ed.putString("rules",c.getString("rules"));
      for(String k:new String[]{"cats","lim","top","loans","wk"})if(c.getString(k)!=null)ed.putString(k,c.getString(k));
      ed.apply();}
    c.resolve();
  }
  @PluginMethod public void status(PluginCall c){
    Context x=getContext();JSObject o=new JSObject();
    o.put("sms",has(Manifest.permission.RECEIVE_SMS)&&has(Manifest.permission.READ_SMS));
    String en=Settings.Secure.getString(x.getContentResolver(),"enabled_notification_listeners");
    o.put("notif",en!=null&&en.contains(x.getPackageName()));
    o.put("batt",Build.VERSION.SDK_INT<23||((PowerManager)x.getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(x.getPackageName()));
    c.resolve(o);
  }
  @PluginMethod public void ask(PluginCall c){
    if(Build.VERSION.SDK_INT>=23)getActivity().requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS,Manifest.permission.READ_SMS,"android.permission.POST_NOTIFICATIONS"},77);
    c.resolve();
  }
  @PluginMethod public void openNotifAccess(PluginCall c){go(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));c.resolve();}
  @PluginMethod public void openBattery(PluginCall c){
    try{go(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,Uri.parse("package:"+getContext().getPackageName())));}catch(Exception e){appInfo();}
    c.resolve();
  }
  @PluginMethod public void openAutostart(PluginCall c){
    try{Intent i=new Intent();i.setClassName("com.miui.securitycenter","com.miui.permcenter.autostart.AutoStartManagementActivity");go(i);}catch(Exception e){appInfo();}
    c.resolve();
  }
  @PluginMethod public void schedule(PluginCall c){RemReceiver.plan(getContext());c.resolve();}
  @PluginMethod public void saveBackup(PluginCall c){
    try{if(Build.VERSION.SDK_INT<29){c.reject("old android");return;}
      ContentValues v=new ContentValues();v.put(android.provider.MediaStore.Downloads.DISPLAY_NAME,c.getString("name","kharcha-backup.json"));v.put(android.provider.MediaStore.Downloads.MIME_TYPE,"application/json");
      Uri u=getContext().getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
      try(java.io.OutputStream o=getContext().getContentResolver().openOutputStream(u)){o.write(c.getString("text","").getBytes("UTF-8"));}
      c.resolve();}catch(Exception e){c.reject("backup failed");}
  }
  @PluginMethod public void scanOld(PluginCall c){
    long since=c.getLong("since",0L);int n=0;
    try(Cursor cur=getContext().getContentResolver().query(Uri.parse("content://sms/inbox"),new String[]{"address","body","date"},"date>?",new String[]{""+since},"date ASC")){
      while(cur!=null&&cur.moveToNext()){String a=cur.getString(0)==null?"":cur.getString(0);if(a.matches("^[+0-9 ]+$"))continue;
        if(Core.handle(getContext(),"sms",cur.getString(1),cur.getLong(2),true)!=null)n++;}
      JSObject o=new JSObject();o.put("count",n);c.resolve(o);
    }catch(Exception e){c.reject("no sms access");}
  }
}
