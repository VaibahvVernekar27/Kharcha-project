package app.kharcha.budget;
import android.content.*;import android.telephony.SmsMessage;import android.provider.Telephony;

public class SmsReceiver extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){
    SmsMessage[] ms=Telephony.Sms.Intents.getMessagesFromIntent(i);if(ms==null||ms.length==0)return;
    StringBuilder sb=new StringBuilder();String from="";
    for(SmsMessage m:ms){sb.append(m.getMessageBody());if(m.getOriginatingAddress()!=null)from=m.getOriginatingAddress();}
    if(from.matches("^[+0-9 ]+$"))return;
    Core.handle(c,"sms",sb.toString(),System.currentTimeMillis(),false);
  }
}
