package app.kharcha.budget;
import android.app.*;import android.content.*;import android.os.Build;import org.json.*;import java.util.regex.*;

public class Core {
  static SharedPreferences p(Context c){return c.getSharedPreferences("kharcha",0);}
  static final int CI=Pattern.CASE_INSENSITIVE;
  static final String M="([A-Za-z0-9@.&'\\- ]{2,40}?)(?=\\s*(?:\\n|;|,|\\.\\s|\\bon\\b|\\bref\\b|\\bupi\\b|$))";
  static final Pattern AMT=Pattern.compile("(?:Rs\\.?|INR|\u20B9)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",CI);
  static final Pattern MER=Pattern.compile("\\b(?:to|at)\\s+(?:VPA\\s+)?"+M,CI);
  static final Pattern MERIN=Pattern.compile("\\bfrom\\s+(?:VPA\\s+)?"+M,CI);
  static final Pattern REF=Pattern.compile("ref(?:erence)?(?:\\s*(?:no|number))?\\W*([0-9]{6,})",CI);
  static final Pattern STRONG=Pattern.compile("debited|\\bdr\\b",CI);
  static final Pattern DEB=Pattern.compile("\\bsent\\b|\\bpaid\\b|spent|withdrawn|purchase|successfully approved|payment of|payment successful",CI);
  static final Pattern IN=Pattern.compile("credited|received|refund",CI);
  static final Pattern NO=Pattern.compile("failed|declined|\\botp\\b|cashback|offer|request|expired|reward|pending|reversed",CI);
  static final Pattern CTX=Pattern.compile("a/c|acct|account|card|upi|credit",CI);
  static final Pattern LOOK=Pattern.compile("debited|credited|transaction|txn|upi|a/c|acct",CI);
  static final Pattern BAL=Pattern.compile("(?:avl\\.?\\s*bal(?:ance)?|available\\s*bal(?:ance)?|\\bbal(?:ance)?)\\W{0,6}(?:Rs\\.?|INR|\u20B9)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",CI);
  static final Pattern ACC=Pattern.compile("(?:a/c|acct|account)\\W{0,8}(?:no\\W{0,4})?[xX*.]*([0-9]{3,4})",CI);

  static JSONObject parse(String t,boolean sms)throws JSONException{
    if(t==null)return null;
    t=t.split("(?i)not you|sms block|block upi")[0];
    if(NO.matcher(t).find())return null;
    boolean strong=STRONG.matcher(t).find(),in=IN.matcher(t).find(),deb=DEB.matcher(t).find();
    String dir=strong?"out":in?"in":deb?"out":null;if(dir==null)return null;
    if(sms&&!CTX.matcher(t).find())return null;
    Matcher a=AMT.matcher(t);if(!a.find())return null;
    double amt=Double.parseDouble(a.group(1).replace(",",""));if(amt<=0)return null;
    String lc=t.toLowerCase(),m="";boolean isIn=dir.equals("in");
    Matcher mm=(isIn?MERIN:MER).matcher(t);if(mm.find())m=mm.group(1).trim().replaceAll("\\s+"," ");
    if(m.isEmpty()||m.matches("^[xX*0-9 ]+$"))m=isIn?"Money in":lc.contains("withdrawn")?"ATM cash":lc.contains("postpaid")?"Paytm Postpaid":"UPI payment";
    String ref="";Matcher r=REF.matcher(t);if(r.find())ref=r.group(1);
    Matcher b=BAL.matcher(t);double bal=b.find()?Double.parseDouble(b.group(1).replace(",","")):-1;
    Matcher ac=ACC.matcher(t);String acct=ac.find()?ac.group(1):"";
    return new JSONObject().put("dir",dir).put("amt",amt).put("m",m).put("ref",ref).put("bal",bal).put("acct",acct);
  }
  static String norm(String s){return s.toLowerCase().replaceAll("[^a-z]","");}
  static void enq(SharedPreferences sp,JSONObject o)throws JSONException{JSONArray q=new JSONArray(sp.getString("q","[]"));q.put(o);sp.edit().putString("q",q.toString()).apply();}

  static synchronized JSONObject handle(Context c,String src,String text,long ts,boolean silent){
    try{
      SharedPreferences sp=p(c);JSONObject t=parse(text,src.equals("sms"));
      if(t==null){
        if(!silent&&src.equals("sms")&&text!=null&&LOOK.matcher(text).find()&&AMT.matcher(text).find()&&!NO.matcher(text).find())
          enq(sp,new JSONObject().put("k","unp").put("ts",ts).put("t",text.length()>220?text.substring(0,220):text));
        return null;}
      JSONArray rec=new JSONArray(sp.getString("rec","[]"));
      double amt=t.getDouble("amt");String ref=t.getString("ref"),dir=t.getString("dir");
      for(int i=0;i<rec.length();i++){JSONObject r=rec.getJSONObject(i);
        if(!ref.isEmpty()&&ref.equals(r.optString("ref")))return null;
        if(r.getDouble("amt")==amt&&!r.getString("src").equals(src)&&Math.abs(r.getLong("ts")-ts)<180000)return null;}
      rec.put(new JSONObject().put("amt",amt).put("ref",ref).put("src",src).put("ts",ts));
      JSONArray keep=new JSONArray();for(int i=Math.max(0,rec.length()-40);i<rec.length();i++)keep.put(rec.get(i));
      String key=norm(t.getString("m")),cat="";
      if(dir.equals("out")){
        JSONObject rules=new JSONObject(sp.getString("rules","{}"));JSONArray ks=rules.names();
        if(ks!=null)for(int i=0;i<ks.length();i++){String k=ks.getString(i);if(!k.isEmpty()&&key.contains(k)){cat=rules.getString(k);break;}}}
      JSONObject it=new JSONObject().put("k",dir).put("amt",amt).put("m",t.getString("m")).put("ref",ref).put("ts",ts).put("src",src).put("cat",cat).put("scan",silent).put("bal",t.getDouble("bal")).put("acct",t.getString("acct"));
      JSONArray q=new JSONArray(sp.getString("q","[]"));q.put(it);
      SharedPreferences.Editor ed=sp.edit().putString("rec",keep.toString()).putString("q",q.toString());
      if(dir.equals("out")){
        double left=sp.getFloat("left",0)-amt;ed.putFloat("left",(float)left);
        if(!cat.isEmpty()){JSONObject lim=new JSONObject(sp.getString("lim","{}")),l=lim.optJSONObject(cat);
          if(l!=null&&l.getDouble("l")>0){double s0=l.getDouble("s"),s1=s0+amt,L=l.getDouble("l");l.put("s",s1);ed.putString("lim",lim.toString());
            if(!silent){String n=l.getString("n"),u="\u20B9"+Math.round(s1)+" of \u20B9"+Math.round(L)+" used.";
              if(s0<L&&s1>=L)post(c,(int)(ts%1000000)+1,n+" limit crossed",u);else if(s0<.8*L&&s1>=.8*L)post(c,(int)(ts%1000000)+1,n+" is at 80%",u);}}}
        ed.apply();
        if(!silent)notifyPay(c,it,left,sp.getBoolean("hasLeft",false),cat.isEmpty()?"":new JSONObject(sp.getString("cats","{}")).optString(cat,""));
      }else ed.apply();
      return it;
    }catch(Exception e){return null;}
  }

  static PendingIntent open(Context c){return PendingIntent.getActivity(c,0,c.getPackageManager().getLaunchIntentForPackage(c.getPackageName()),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
  static Notification.Builder nb(Context c,String ch,String name){
    if(Build.VERSION.SDK_INT>=26){((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(new NotificationChannel(ch,name,NotificationManager.IMPORTANCE_DEFAULT));return new Notification.Builder(c,ch);}
    return new Notification.Builder(c);}
  static void post(Context c,int id,String title,String text){
    Notification.Builder b=nb(c,"rem","Reminders").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(open(c)).setAutoCancel(true);
    ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id,b.build());}

  static void notifyPay(Context c,JSONObject it,double left,boolean hasLeft,String catName)throws JSONException{
    long ts=it.getLong("ts");
    String l=!hasLeft?"":left>=0?" \u20B9"+Math.round(left)+" left today.":" Over today by \u20B9"+Math.round(-left)+".";
    Notification.Builder b=nb(c,"pay","Payments").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("\u20B9"+Math.round(it.getDouble("amt"))+" at "+it.getString("m")).setContentText((catName.isEmpty()?"Tap a category:":catName+".")+l).setContentIntent(open(c)).setAutoCancel(true);
    if(catName.isEmpty()){JSONArray top=new JSONArray(p(c).getString("top","[]"));
      for(int i=0;i<top.length()&&i<3;i++){JSONObject o=top.getJSONObject(i);
        Intent in=new Intent(c,CatReceiver.class).putExtra("ts",ts).putExtra("cat",o.getString("id"));
        b.addAction(0,o.getString("name"),PendingIntent.getBroadcast(c,(int)(ts%100000)*10+i,in,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));}}
    ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int)(ts%1000000),b.build());
  }
}
