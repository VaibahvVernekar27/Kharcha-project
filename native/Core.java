package app.kharcha.budget;
import android.app.*;import android.content.*;import android.os.Build;import org.json.*;import java.util.regex.*;

public class Core {
  static SharedPreferences p(Context c){return c.getSharedPreferences("kharcha",0);}
  static final int CI=Pattern.CASE_INSENSITIVE;
  static final Pattern AMT=Pattern.compile("(?:Rs\\.?|INR|\u20B9)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",CI);
  static final Pattern MER=Pattern.compile("\\b(?:to|at)\\s+(?:VPA\\s+)?([A-Za-z0-9@.&'\\- ]{2,40}?)(?=\\s*(?:\\n|;|,|\\.\\s|\\bon\\b|\\bref\\b|\\bupi\\b|$))",CI);
  static final Pattern REF=Pattern.compile("ref(?:erence)?(?:\\s*(?:no|number))?\\W*([0-9]{6,})",CI);
  static final Pattern DEB=Pattern.compile("debited|\\bdr\\b|\\bsent\\b|\\bpaid\\b|spent|withdrawn|purchase|successfully approved|payment of|payment successful",CI);
  static final Pattern NO=Pattern.compile("credited|received|refund|reversed|failed|declined|\\botp\\b|cashback|offer|request|expired|reward|pending",CI);
  static final Pattern CTX=Pattern.compile("a/c|acct|account|card|upi|credit",CI);

  static JSONObject parse(String t,boolean sms)throws JSONException{
    if(t==null)return null;
    t=t.split("(?i)not you|sms block|block upi")[0];
    if(NO.matcher(t).find()||!DEB.matcher(t).find())return null;
    if(sms&&!CTX.matcher(t).find())return null;
    Matcher a=AMT.matcher(t);if(!a.find())return null;
    double amt=Double.parseDouble(a.group(1).replace(",",""));if(amt<=0)return null;
    String m="";Matcher mm=MER.matcher(t);if(mm.find())m=mm.group(1).trim().replaceAll("\\s+"," ");
    String lc=t.toLowerCase();
    if(m.isEmpty()||m.matches("^[xX*0-9 ]+$")){m=lc.contains("withdrawn")?"ATM cash":lc.contains("postpaid")?"Paytm Postpaid":"UPI payment";}
    String ref="";Matcher r=REF.matcher(t);if(r.find())ref=r.group(1);
    return new JSONObject().put("amt",amt).put("m",m).put("ref",ref);
  }
  static String norm(String s){return s.toLowerCase().replaceAll("[^a-z]","");}

  static synchronized JSONObject handle(Context c,String src,String text,long ts,boolean silent){
    try{
      JSONObject t=parse(text,src.equals("sms"));if(t==null)return null;
      SharedPreferences sp=p(c);JSONArray rec=new JSONArray(sp.getString("rec","[]"));
      double amt=t.getDouble("amt");String ref=t.getString("ref");
      for(int i=0;i<rec.length();i++){JSONObject r=rec.getJSONObject(i);
        if(!ref.isEmpty()&&ref.equals(r.optString("ref")))return null;
        if(r.getDouble("amt")==amt&&!r.getString("src").equals(src)&&Math.abs(r.getLong("ts")-ts)<180000)return null;}
      rec.put(new JSONObject().put("amt",amt).put("ref",ref).put("src",src).put("ts",ts));
      JSONArray keep=new JSONArray();for(int i=Math.max(0,rec.length()-40);i<rec.length();i++)keep.put(rec.get(i));
      String key=norm(t.getString("m")),cat="";
      JSONObject rules=new JSONObject(sp.getString("rules","{}"));JSONArray ks=rules.names();
      if(ks!=null)for(int i=0;i<ks.length();i++){String k=ks.getString(i);if(!k.isEmpty()&&key.contains(k)){cat=rules.getString(k);break;}}
      JSONObject it=new JSONObject().put("amt",amt).put("m",t.getString("m")).put("ref",ref).put("ts",ts).put("src",src).put("cat",cat).put("scan",silent);
      JSONArray q=new JSONArray(sp.getString("q","[]"));q.put(it);
      double left=sp.getFloat("left",0)-amt;
      sp.edit().putString("rec",keep.toString()).putString("q",q.toString()).putFloat("left",(float)left).apply();
      if(!silent)notifyPay(c,it,left,sp.getBoolean("hasLeft",false),cat.isEmpty()?"":new JSONObject(sp.getString("cats","{}")).optString(cat,""));
      return it;
    }catch(Exception e){return null;}
  }

  static void notifyPay(Context c,JSONObject it,double left,boolean hasLeft,String catName)throws JSONException{
    NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
    if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("pay","Payments",NotificationManager.IMPORTANCE_DEFAULT));
    PendingIntent pi=PendingIntent.getActivity(c,0,c.getPackageManager().getLaunchIntentForPackage(c.getPackageName()),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    String l=!hasLeft?"":left>=0?" \u20B9"+Math.round(left)+" left today.":" Over today by \u20B9"+Math.round(-left)+".";
    String body=(catName.isEmpty()?"Tap to pick a category.":catName+".")+l;
    Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"pay"):new Notification.Builder(c);
    b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("\u20B9"+Math.round(it.getDouble("amt"))+" at "+it.getString("m")).setContentText(body).setContentIntent(pi).setAutoCancel(true);
    nm.notify((int)(it.getLong("ts")%1000000),b.build());
  }
}
