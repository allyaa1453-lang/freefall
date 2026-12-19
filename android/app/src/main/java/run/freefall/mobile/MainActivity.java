package run.freefall.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int BG=0xff101827, PANEL=0xff1c2940, TEXT=0xffedf3ff,
        MUTED=0xffa9bad1, ACCENT=0xff69e6c6;
    private LinearLayout root, messages;
    private ScrollView scroll;
    private EditText input;
    private TextView status;
    private Button send, mic;
    private String apiKey="", model="gpt-4o-mini";
    private boolean speak=false, busy=false, ttsReady=false;
    private TextToSpeech tts;
    private final ArrayList<String[]> history=new ArrayList<>();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private int generation=0;
    private static final int SPEECH=42;

    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView label(String s, int size, int color) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private Button button(String s, int color, int text) {
        Button b=new Button(this); b.setText(s); b.setAllCaps(false);
        b.setTextColor(text); b.setBackground(shape(color,14)); b.setMinHeight(dp(46));
        b.setPadding(dp(12),0,dp(12),0); return b;
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        SharedPreferences prefs=getSharedPreferences("settings",MODE_PRIVATE);
        model=prefs.getString("model",model); speak=prefs.getBoolean("speak",false);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG); root.setPadding(dp(16),dp(12),dp(16),dp(12));
        setContentView(root);
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout titles=new LinearLayout(this); titles.setOrientation(LinearLayout.VERTICAL);
        header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
        TextView title=label("Freefall Voice",26,TEXT); title.setTypeface(Typeface.DEFAULT,Typeface.BOLD); titles.addView(title);
        status=label("Hazır • Bağımsız sohbet",13,MUTED); titles.addView(status);
        Button settings=button("Ayarlar",PANEL,TEXT); header.addView(settings);
        settings.setOnClickListener(v->settings());
        scroll=new ScrollView(this);
        LinearLayout.LayoutParams scp=new LinearLayout.LayoutParams(-1,0,1); scp.topMargin=dp(16); scp.bottomMargin=dp(12);
        root.addView(scroll,scp); scroll.setFillViewport(false);
        messages=new LinearLayout(this); messages.setOrientation(LinearLayout.VERTICAL); scroll.addView(messages);
        bubble("Freefall","Merhaba! Yazabilir veya mikrofonla konuşabilirsin. Başlamak için Ayarlar bölümüne OpenAI API anahtarını gir.");
        LinearLayout bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL); root.addView(bar);
        input=new EditText(this); input.setTextColor(TEXT); input.setHintTextColor(MUTED);
        input.setHint("Mesaj yaz…"); input.setTextSize(16); input.setMaxLines(4);
        input.setPadding(dp(12),dp(10),dp(12),dp(10)); input.setBackground(shape(PANEL,14));
        bar.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        send=button("Gönder",ACCENT,BG);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-2); bp.leftMargin=dp(8); bar.addView(send,bp);
        send.setOnClickListener(v->submit(input.getText().toString()));
        mic=button("Mikrofonla konuş",PANEL,TEXT);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2); mp.topMargin=dp(10); root.addView(mic,mp);
        mic.setOnClickListener(v->listen());
        Button clear=button("Sohbeti temizle",BG,MUTED); root.addView(clear);
        clear.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Sohbet geçmişi silinsin mi?")
            .setNegativeButton("Vazgeç",null).setPositiveButton("Temizle",(d,w)->clearChat()).show());
        tts=new TextToSpeech(this,s->{ttsReady=s==TextToSpeech.SUCCESS;});
    }
    private void bubble(String who,String body) {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14),dp(11),dp(14),dp(12));
        box.setBackground(shape(who.equals("Sen")?0xff25453f:PANEL,16));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(10);
        messages.addView(box,p);
        TextView name=label(who,13,ACCENT); name.setTypeface(Typeface.DEFAULT,Typeface.BOLD); box.addView(name);
        TextView content=label(body,16,TEXT); content.setPadding(0,dp(5),0,0);
        content.setTextIsSelectable(true); box.addView(content);
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }
    private void settings() {
        LinearLayout form=new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20),dp(8),dp(20),0);
        form.addView(label("OpenAI API anahtarı",14,MUTED));
        EditText key=new EditText(this); key.setSingleLine(true);
        key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setHint("API anahtarı"); key.setText(apiKey); form.addView(key);
        form.addView(label("Model",14,MUTED));
        EditText mod=new EditText(this); mod.setSingleLine(true); mod.setText(model); form.addView(mod);
        CheckBox voice=new CheckBox(this); voice.setText("Yanıtları sesli oku"); voice.setChecked(speak); form.addView(voice);
        TextView note=label("Anahtar yalnızca bu uygulama oturumunda tutulur. Mesajlar OpenAI API’ye gönderilir ve kullanım ücreti doğabilir.",13,MUTED);
        form.addView(note);
        new AlertDialog.Builder(this).setTitle("Ayarlar").setView(form)
          .setNegativeButton("Vazgeç",null).setPositiveButton("Kaydet",(d,w)->{
            apiKey=key.getText().toString().trim();
            String m=mod.getText().toString().trim(); if(!m.isEmpty()) model=m;
            speak=voice.isChecked();
            getSharedPreferences("settings",MODE_PRIVATE).edit().putString("model",model).putBoolean("speak",speak).apply();
            status.setText("Hazır • "+model);
          }).show();
    }
    private void listen() {
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault().toLanguageTag());
        i.putExtra(RecognizerIntent.EXTRA_PROMPT,"Konuşmaya başla");
        try { startActivityForResult(i,SPEECH); }
        catch (Exception e) { Toast.makeText(this,"Bu cihazda konuşma tanıma hizmeti bulunamadı.",Toast.LENGTH_LONG).show(); }
    }
    @Override protected void onActivityResult(int req,int result,Intent data) {
        super.onActivityResult(req,result,data);
        if(req==SPEECH && result==RESULT_OK && data!=null) {
            ArrayList<String> r=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(r!=null && !r.isEmpty()) { input.setText(r.get(0)); input.setSelection(input.length()); }
        }
    }
    private void clearChat() {
        generation++; history.clear(); messages.removeAllViews();
        bubble("Freefall","Yeni sohbet hazır."); busy=false; send.setEnabled(true);
        if(tts!=null) tts.stop(); status.setText("Hazır • "+model);
    }
    private void submit(String raw) {
        String prompt=raw.trim(); if(prompt.isEmpty()||busy) return;
        if(apiKey.isEmpty()) { settings(); return; }
        input.setText(""); bubble("Sen",prompt); busy=true; send.setEnabled(false);
        status.setText("Yanıt bekleniyor…");
        history.add(new String[]{"user",prompt});
        final int g=generation; final String k=apiKey, m=model;
        final ArrayList<String[]> snapshot=new ArrayList<>(history);
        worker.execute(()->{
            String answer=null; String error=null;
            try { answer=request(k,m,snapshot); }
            catch(Exception e) { error=e instanceof IOException ? "Bağlantı hatası. İnternet bağlantını kontrol et." : e.getMessage(); }
            final String a=answer, err=error;
            runOnUiThread(()->{
                if(g!=generation || isFinishing() || isDestroyed()) return;
                busy=false; send.setEnabled(true); status.setText("Hazır • "+model);
                if(a!=null) {
                    history.add(new String[]{"assistant",a}); bubble("Freefall",a);
                    if(speak && ttsReady && tts!=null) tts.speak(a,TextToSpeech.QUEUE_FLUSH,null,"reply");
                } else {
                    if(!history.isEmpty()) history.remove(history.size()-1);
                    bubble("Hata",err==null?"İstek başarısız.":err);
                }
            });
        });
    }
    private String request(String key,String model,ArrayList<String[]> items) throws Exception {
        JSONObject body=new JSONObject(); body.put("model",model);
        JSONArray arr=new JSONArray();
        for(String[] item:items) { JSONObject o=new JSONObject(); o.put("role",item[0]); o.put("content",item[1]); arr.put(o); }
        body.put("messages",arr);
        HttpURLConnection c=(HttpURLConnection)new URL("https://api.openai.com/v1/chat/completions").openConnection();
        try {
            c.setRequestMethod("POST"); c.setConnectTimeout(20000); c.setReadTimeout(90000);
            c.setDoOutput(true); c.setRequestProperty("Authorization","Bearer "+key);
            c.setRequestProperty("Content-Type","application/json; charset=utf-8");
            byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);
            try(OutputStream out=c.getOutputStream()) { out.write(bytes); }
            int code=c.getResponseCode();
            if(code<200||code>=300) throw new Exception("API hatası ("+code+"). Anahtar, model ve bakiye ayarlarını kontrol et.");
            StringBuilder s=new StringBuilder();
            try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
                String line; while((line=in.readLine())!=null) s.append(line);
            }
            String answer=new JSONObject(s.toString()).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
            if(answer.trim().isEmpty()) throw new Exception("Boş yanıt alındı.");
            return answer;
        } finally { c.disconnect(); }
    }
    @Override protected void onDestroy() {
        generation++; worker.shutdownNow();
        if(tts!=null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
