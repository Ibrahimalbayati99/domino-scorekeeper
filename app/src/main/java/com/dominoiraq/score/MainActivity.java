package com.dominoiraq.score;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.text.InputType;
import android.speech.tts.TextToSpeech;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.util.Locale;
import android.text.TextWatcher;
import android.text.Editable;
import java.util.ArrayList;

public class MainActivity extends Activity {
    int[] scores={0,0};
    EditText[] names=new EditText[2], inputs=new EditText[2];
    TextView[] scoreViews=new TextView[2];
    RadioGroup targetGroup;
    LinearLayout historyBox;
    ArrayList<String> history=new ArrayList<>();
    ArrayList<int[]> undoStack=new ArrayList<>();
    SharedPreferences prefs;
    int target=150;
    TextToSpeech announcer;
    ToneGenerator tones;
    boolean gameFinished=false;
    boolean soundEnabled=true;
    long matchStartMs=0,matchEndMs=0;
    TextView timerView,soundToggle;
    final Handler timerHandler=new Handler(Looper.getMainLooper());
    final Runnable timerTick=new Runnable(){public void run(){updateTimer();timerHandler.postDelayed(this,1000);}};
    Runnable resetAfterWin;
    final int bg=Color.rgb(5,9,15), panel=Color.rgb(13,20,29), gold=Color.rgb(238,184,75);
    final int blue=Color.rgb(8,66,126), red=Color.rgb(125,15,13);

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        prefs=getSharedPreferences("domino",MODE_PRIVATE);
        scores[0]=prefs.getInt("s0",0); scores[1]=prefs.getInt("s1",0); target=prefs.getInt("target",150); if(target!=101&&target!=150)target=150;
        gameFinished=scores[0]>=winningScore()||scores[1]>=winningScore();
        soundEnabled=prefs.getBoolean("sound_enabled",true);
        matchStartMs=prefs.getLong("match_start_ms",0L);matchEndMs=prefs.getLong("match_end_ms",0L);
        if(matchStartMs==0L){matchStartMs=System.currentTimeMillis();prefs.edit().putLong("match_start_ms",matchStartMs).apply();}
        if(gameFinished&&matchEndMs==0L){matchEndMs=System.currentTimeMillis();prefs.edit().putLong("match_end_ms",matchEndMs).apply();}
        try{tones=new ToneGenerator(AudioManager.STREAM_MUSIC,75);}catch(Exception ignored){}
        announcer=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS){try{Locale iraqi=new Locale("ar","IQ");announcer.setLanguage(iraqi);android.speech.tts.Voice chosen=null;java.util.Set<android.speech.tts.Voice> voices=announcer.getVoices();if(voices!=null){for(android.speech.tts.Voice voice:voices){Locale loc=voice.getLocale();String vn=voice.getName().toLowerCase(Locale.ROOT);if(loc.getLanguage().equals("ar")&&loc.getCountry().equalsIgnoreCase("IQ")&&(vn.contains("male")||vn.contains("masculine")||vn.contains("man"))){chosen=voice;break;}}if(chosen==null){for(android.speech.tts.Voice voice:voices){Locale loc=voice.getLocale();String vn=voice.getName().toLowerCase(Locale.ROOT);if(loc.getLanguage().equals("ar")&&(vn.contains("male")||vn.contains("masculine")||vn.contains("man"))){chosen=voice;break;}}}if(chosen==null){for(android.speech.tts.Voice voice:voices){Locale loc=voice.getLocale();if(loc.getLanguage().equals("ar")&&loc.getCountry().equalsIgnoreCase("IQ")){chosen=voice;break;}}}if(chosen!=null)announcer.setVoice(chosen);}announcer.setSpeechRate(0.86f);announcer.setPitch(0.72f);}catch(Exception ignored){}}});
        buildUi(); refresh();updateSoundButton();timerHandler.post(timerTick);
        if(gameFinished){final int w=winnerIndex();new Handler(Looper.getMainLooper()).post(()->showWinnerDialog(w));}
    }
    int dp(float value){ return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    GradientDrawable shape(int color,int stroke,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        if(stroke!=0)d.setStroke(2,stroke); return d;
    }
    TextView txt(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); t.setGravity(Gravity.CENTER); return t;
    }
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER);return l;}
    void gap(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(dp(1),dp(h)));}
    LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);}
    TextView action(String label,int size){
        TextView t=txt(label,size,Color.WHITE,true); t.setPadding(dp(8),dp(12),dp(8),dp(12));
        t.setBackground(shape(0xFF111A25,0xFF68717D,18)); return t;
    }
    void buildUi(){
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(bg);
        LinearLayout root=col(); root.setPadding(dp(12),dp(12),dp(12),dp(18)); root.setOnApplyWindowInsetsListener((v,insets)->{ v.setPadding(dp(12), insets.getSystemWindowInsetTop()+dp(12), dp(12), insets.getSystemWindowInsetBottom()+dp(18)); return insets; }); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(root); setContentView(scroll);

        LinearLayout top=row();
        TextView settings=txt("⚙",27,gold,true); top.addView(settings,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView title=txt("🁣  حساب الدومنه  🁣",24,0xFFFFE6B4,true);
        top.addView(title,new LinearLayout.LayoutParams(dp(0),dp(54),1));
        TextView info=txt("ⓘ",25,Color.WHITE,true); top.addView(info,new LinearLayout.LayoutParams(dp(42),dp(48)));
        root.addView(top);
        TextView section=txt("━━  إعداد المباراة  ━━",18,gold,true); root.addView(section);
        gap(root,8);

        for(int i=0;i<2;i++){
            final int k=i;
            LinearLayout line=row(); root.addView(line);
            line.addView(txt("👥 اسم الفريق "+(i+1),15,Color.WHITE,true),new LinearLayout.LayoutParams(dp(0),dp(48),1));
            names[i]=new EditText(this); names[i].setSingleLine(true); names[i].setTextSize(16);
            names[i].setTextColor(Color.WHITE); names[i].setHintTextColor(0xFF9CA6B2);
            names[i].setHint(i==0?"فريق أبو ورده":"فريق السادة"); names[i].setGravity(Gravity.CENTER);
            names[i].setPadding(dp(8),dp(4),dp(8),dp(4)); names[i].setBackground(shape(panel,0xFF626D79,14));
            names[i].setText(prefs.getString("name"+i,""));
            line.addView(names[i],new LinearLayout.LayoutParams(dp(0),dp(46),1.5f));
            names[i].addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){prefs.edit().putString("name"+k,s.toString()).apply();refresh();} public void afterTextChanged(Editable e){}});
        }
        gap(root,8);
        LinearLayout targetLine=row(); root.addView(targetLine);
        targetLine.addView(txt("🏆 نقاط الفوز",17,Color.WHITE,true),new LinearLayout.LayoutParams(dp(0),dp(48),1));
        targetGroup=new RadioGroup(this); targetGroup.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton r101=new RadioButton(this);r101.setId(101);r101.setText("101 نقطة");r101.setTextColor(Color.WHITE);
        RadioButton r150=new RadioButton(this);r150.setId(150);r150.setText("150 نقطة");r150.setTextColor(Color.WHITE);
        r101.setButtonTintList(android.content.res.ColorStateList.valueOf(gold));r150.setButtonTintList(android.content.res.ColorStateList.valueOf(gold));
        targetGroup.addView(r101);targetGroup.addView(r150);targetGroup.check(target);targetLine.addView(targetGroup);
        targetGroup.setOnCheckedChangeListener((g,id)->{if(id==101||id==150){target=id;save();refresh();if(!gameFinished&&winnerIndex()>=0)finishGame(winnerIndex());}});
        gap(root,8);
        LinearLayout utilityLine=row();utilityLine.setGravity(Gravity.CENTER);root.addView(utilityLine);
        timerView=txt("⏱ 00:00:00",18,gold,true);
        utilityLine.addView(timerView,new LinearLayout.LayoutParams(0,dp(46),1));
        soundToggle=action("🔊 الصوت شغال",14);
        utilityLine.addView(soundToggle,new LinearLayout.LayoutParams(dp(150),dp(46)));
        soundToggle.setOnClickListener(v->{soundEnabled=!soundEnabled;prefs.edit().putBoolean("sound_enabled",soundEnabled).apply();updateSoundButton();if(soundEnabled)announce("رجع الصوت يشتغل.");});
        gap(root,8);

        LinearLayout cards=row(); cards.setGravity(Gravity.CENTER); root.addView(cards);
        for(int i=0;i<2;i++){
            final int k=i; LinearLayout card=col(); card.setPadding(dp(7),dp(8),dp(7),dp(9));
            card.setBackground(shape(0xFF09131F,i==0?0xFF1675D1:0xFFB42120,23));
            LinearLayout.LayoutParams cp=weight();cp.setMargins(dp(3),dp(0),dp(3),dp(0));cards.addView(card,cp);
            TextView nm=txt("",17,Color.WHITE,true); nm.setPadding(dp(3),dp(9),dp(3),dp(9));
            nm.setBackground(shape(i==0?blue:red,0,15));card.addView(nm,new LinearLayout.LayoutParams(-1,dp(48)));
            names[i].setTag(nm);
            scoreViews[i]=txt("0",48,Color.WHITE,true); scoreViews[i].setPadding(dp(2),dp(8),dp(2),dp(8));
            card.addView(scoreViews[i],new LinearLayout.LayoutParams(-1,dp(100)));
            card.addView(txt("إدخال النقاط",13,0xFFE5E8ED,true));
            LinearLayout entry=row();card.addView(entry);
            TextView minus=txt("−",28,Color.WHITE,true);minus.setBackground(shape(0xFFB51D1B,0xFFFF5A50,13));
            entry.addView(minus,new LinearLayout.LayoutParams(dp(43),dp(45)));
            inputs[i]=new EditText(this);inputs[i].setSingleLine(true);inputs[i].setInputType(InputType.TYPE_CLASS_NUMBER);
            inputs[i].setText("");inputs[i].setTextColor(Color.BLACK);inputs[i].setTextSize(22);inputs[i].setGravity(Gravity.CENTER);inputs[i].setPadding(0,0,0,0);inputs[i].setIncludeFontPadding(false);inputs[i].setMinWidth(0);inputs[i].setMaxLines(1);inputs[i].setHint("");
            inputs[i].setBackground(shape(0xFFF1F2F4,0,10));
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(0),dp(45),1);ip.setMargins(dp(5),dp(0),dp(5),dp(0));entry.addView(inputs[i],ip);
            TextView plus=txt("+",27,Color.WHITE,true);plus.setBackground(shape(0xFF079A43,0xFF42D77A,13));
            entry.addView(plus,new LinearLayout.LayoutParams(dp(43),dp(45)));
            minus.setOnClickListener(v->apply(k,-1));plus.setOnClickListener(v->apply(k,1));
        }
        gap(root,12);
        LinearLayout actions=row();root.addView(actions);
        TextView undo=action("↶\nتراجع",15),round=action("⟳\nجولة جديدة",15),match=action("＋\nمباراة جديدة",15),save=action("▣\nحفظ النتيجة",15);
        for(TextView a:new TextView[]{undo,round,match,save}){LinearLayout.LayoutParams p=weight();p.setMargins(dp(2),dp(0),dp(2),dp(0));actions.addView(a,p);}
        undo.setOnClickListener(v->undo());round.setOnClickListener(v->{inputs[0].setText("");inputs[1].setText("");Toast.makeText(this,"أدخل نقاط الجولة الجديدة",Toast.LENGTH_SHORT).show();});
        match.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("مباراة جديدة").setMessage("تصفير نقاط الفريقين وبدء مباراة جديدة؟").setNegativeButton("إلغاء",null).setPositiveButton("نعم",(d,w)->resetMatch()).show());
        save.setOnClickListener(v->{save();Toast.makeText(this,"تم حفظ النتيجة على الجهاز",Toast.LENGTH_SHORT).show();});
        gap(root,12);root.addView(txt("━━  سجل الجولات  ━━",19,gold,true));
        historyBox=col();historyBox.setPadding(dp(8),dp(6),dp(8),dp(6));historyBox.setBackground(shape(panel,0xFF485361,16));root.addView(historyBox);
        gap(root,14);
        TextView footer=txt("🌴  صنع في طوزخورماتو  🌴",17,gold,true);
        footer.setPadding(dp(8),dp(12),dp(8),dp(12));footer.setBackground(shape(0xFF100D0A,0xFFB98632,24));root.addView(footer);
        settings.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("الإعدادات").setMessage("حساب الدومنه").setPositiveButton("حسناً",null).show());
        info.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("حول التطبيق").setMessage("حساب الدومنه\nحاسبة نقاط الدومينو\nصنع في طوزخورماتو").setPositiveButton("إغلاق",null).show());
    }
    void apply(int team,int sign){
        if(gameFinished){Toast.makeText(this,"انتهت المباراة — ابدأ مباراة جديدة",Toast.LENGTH_SHORT).show();return;}
        String value=inputs[team].getText().toString().trim();int n;
        try{n=Integer.parseInt(value);}catch(Exception e){inputs[team].setError("أدخل عدد النقاط");return;}
        if(n<=0){inputs[team].setError("أدخل رقماً أكبر من صفر");return;}
        if(sign<0&&scores[team]<n){Toast.makeText(this,"النقاط لا يمكن أن تصبح سالبة",Toast.LENGTH_SHORT).show();return;}
        undoStack.add(new int[]{scores[0],scores[1]});scores[team]+=sign*n;
        String name=teamName(team);
        history.add((history.size()+1)+" | "+name+" | "+(sign>0?"+":"−")+n+" | "+scores[team]);
        inputs[team].setText("");save();refresh();
        if(sign>0){
            announce("انضافت "+n+" نقطة لفريق "+name+". هسه صار رصيدكم "+scores[team]+" نقطة.");
            if(scores[team]>=winningScore())finishGame(team);
        }
    }
    String teamName(int team){String n=names[team].getText().toString().trim();return n.isEmpty()?"الفريق "+(team+1):n;}
    int winningScore(){return target==150?151:101;}
    int winnerIndex(){if(scores[0]>=winningScore())return 0;if(scores[1]>=winningScore())return 1;return -1;}
    void announce(String message){
        if(!soundEnabled)return;
        if(tones!=null)try{tones.startTone(ToneGenerator.TONE_PROP_BEEP,130);}catch(Exception ignored){}
        if(announcer!=null)try{announcer.speak(message,TextToSpeech.QUEUE_FLUSH,null,"domino_score");}catch(Exception ignored){}
    }
    void updateSoundButton(){
        if(soundToggle!=null)soundToggle.setText(soundEnabled?"🔊 الصوت شغال":"🔇 الصوت مكتوم");
    }
    void updateTimer(){
        if(timerView==null)return;
        long end=gameFinished&&matchEndMs>0?matchEndMs:System.currentTimeMillis();
        long seconds=Math.max(0,(end-matchStartMs)/1000);
        long hours=seconds/3600,minutes=(seconds%3600)/60,secs=seconds%60;
        timerView.setText(String.format(Locale.US,"⏱ %02d:%02d:%02d",hours,minutes,secs));
    }
    void finishGame(int winner){
        if(gameFinished)return;
        gameFinished=true;save();refresh();
        int loser=1-winner;
        String win=teamName(winner),lose=teamName(loser);
        String speech="مبروك "+win+"، عاشت إيدكم! فزتوا بالمباراة. النتيجة "+scores[winner]+" مقابل "+scores[loser]+". فريق "+lose+"، حظ أوفر بالمرة الجاية.";
        matchEndMs=System.currentTimeMillis();save();updateTimer();
        if(soundEnabled){
            if(tones!=null)try{tones.startTone(ToneGenerator.TONE_PROP_ACK,650);}catch(Exception ignored){}
            if(announcer!=null)try{announcer.speak(speech,TextToSpeech.QUEUE_ADD,null,"domino_winner");}catch(Exception ignored){}
        }
        showWinnerDialog(winner);
    }
    void showWinnerDialog(int winner){
        if(winner<0)return;
        String win=teamName(winner),lose=teamName(1-winner);
        String message="🏆 مبروك "+win+"!\n\nالفائز: "+scores[winner]+" نقطة\n"+lose+": "+scores[1-winner]+" نقطة\n\n🎉 أحسنتم!\n"+lose+" — حظ أوفر بالمرة الجاية.";
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("🎊 انتهت المباراة! 🎊")
            .setMessage(message+"\\n\\nراح تبدأ مباراة جديدة تلقائياً بعد 8 ثواني.")
            .setCancelable(false)
            .setPositiveButton("ابدأ مباراة جديدة",(d,w)->resetMatch())
            .create();
        dialog.show();
        resetAfterWin=()->{if(gameFinished){if(dialog.isShowing())dialog.dismiss();resetMatch();}};
        timerHandler.postDelayed(resetAfterWin,8000);
    }
    void resetMatch(){
        if(resetAfterWin!=null){timerHandler.removeCallbacks(resetAfterWin);resetAfterWin=null;}
        scores[0]=scores[1]=0;gameFinished=false;history.clear();undoStack.clear();
        matchStartMs=System.currentTimeMillis();matchEndMs=0L;save();refresh();updateTimer();
        Toast.makeText(this,"بدأت مباراة جديدة — بالتوفيق!",Toast.LENGTH_SHORT).show();
    }
    void undo(){if(undoStack.isEmpty()){Toast.makeText(this,"لا توجد خطوة للتراجع",Toast.LENGTH_SHORT).show();return;}
        int[] old=undoStack.remove(undoStack.size()-1);scores[0]=old[0];scores[1]=old[1];if(!history.isEmpty())history.remove(history.size()-1);gameFinished=scores[0]>=winningScore()||scores[1]>=winningScore();save();refresh();}
    void save(){prefs.edit().putInt("s0",scores[0]).putInt("s1",scores[1]).putInt("target",target).putLong("match_start_ms",matchStartMs).putLong("match_end_ms",matchEndMs).putBoolean("sound_enabled",soundEnabled).apply();}
    @Override protected void onDestroy(){timerHandler.removeCallbacks(timerTick);super.onDestroy();if(announcer!=null){announcer.stop();announcer.shutdown();}if(tones!=null)tones.release();}
    void refresh(){
        if(scoreViews[0]==null)return;
        for(int i=0;i<2;i++){scoreViews[i].setText(String.valueOf(scores[i]));TextView n=(TextView)names[i].getTag();if(n!=null){String s=names[i].getText().toString().trim();n.setText(s.isEmpty()?"فريق "+(i+1):s);}}
        historyBox.removeAllViews();
        historyBox.addView(txt("الجولة                         الفريق                    النقاط",13,gold,true));
        if(history.isEmpty())historyBox.addView(txt("لا توجد جولات مسجلة بعد",14,0xFFB9C2CE,false));
        else for(int i=history.size()-1;i>=0;i--)historyBox.addView(txt(history.get(i),14,Color.WHITE,false));

    }
}