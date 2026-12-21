package app.kharcha.budget;
import android.os.Bundle;import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity{
  @Override public void onCreate(Bundle b){registerPlugin(KharchaPlugin.class);super.onCreate(b);}
}
