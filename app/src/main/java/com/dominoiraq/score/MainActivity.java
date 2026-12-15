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
import java.util.ArrayList;

public class MainActivity extends Activity {
    int[] scores = {0,0};
    EditText[] names = new EditText[2];
    TextView[] scoreViews = new TextView[2];
    EditText pointsInput;
    RadioGroup targetGroup;
    TextView status;
    LinearLayout historyBox;
    ArrayList<String> history = new ArrayList<>();
    SharedPreferences prefs;
    int target = 101;
    int bg = Color.rgb(10, 14, 22), panel = Color.rgb(25, 31, 43), gold = Color.rgb(232,176,65);

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        prefs = getSharedPreferences("domino", MODE_PRIVATE);
        scores[0] = prefs.getInt("s0",0); scores[1] = prefs.getInt("s1",0);
        target = prefs.getInt("target",101);
        buildUi(); refresh();
    }
    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); t.setGravity(Gravity.CENTER); return t;
    }
    LinearLayout column() { LinearLayout l=new LinearLayout(this); l.setOrientation(1); return l; }
    LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(0); l.setGravity(Gravity.CENTER); return l; }
    void pad(View v,int n){v.setPadding(n,n,n,n);}
    void buildUi() {
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(bg);
        LinearLayout root=column(); root.setPadding(18,22,18,24); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(root); setContentView(scroll);
        TextView title=text("🁣  حساب الدومنه",27,Color.WHITE,true); root.addView(title);
        TextView sub=text("حاسبة نقاط الدومينو",14,0xFFD8C18F,false); root.addView(sub);
        addGap(root,18);
        TextView targetLabel=text("نقاط الفوز",17,Color.WHITE,true); root.addView(targetLabel);
        targetGroup=new RadioGroup(this); targetGroup.setOrientation(RadioGroup.HORIZONTAL); targetGroup.setGravity(Gravity.CENTER);
        RadioButton r101=new RadioButton(this); r101.setText("101 نقطة"); r101.setTextColor(Color.WHITE); r101.setButtonTintList(android.content.res.ColorStateList.valueOf(gold)); r101.setId(101);
        RadioButton r151=new RadioButton(this); r151.setText("151 نقطة"); r151.setTextColor(Color.WHITE); r151.setButtonTintList(android.content.res.ColorStateList.valueOf(gold)); r151.setId(151);
        targetGroup.addView(r101); targetGroup.addView(r151); targetGroup.check(target);
        targetGroup.setOnCheckedChangeListener((g,id)->{if(id==101||id==151){target=id;save();refresh();}});
        root.addView(targetGroup);
        addGap(root,14);
        LinearLayout teams=row(); root.addView(teams);
        for(int i=0;i<2;i++){
            final int team=i;
            LinearLayout card=column(); card.setBackground(shape(panel,24)); card.setPadding(10,14,10,14);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1); cp.setMargins(5,0,5,0); teams.addView(card,cp);
            names[i]=new EditText(this); names[i].setSingleLine(true); names[i].setTextColor(Color.WHITE); names[i].setHintTextColor(0xFFB9D4CA);
            names[i].setHint("اسم الفريق "+(i+1)); names[i].setText(prefs.getString("name"+i,"")); names[i].setTextSize(16); names[i].setGravity(Gravity.CENTER);
            names[i].setBackground(shape(0xFF30394B,14)); names[i].setPadding(5,8,5,8); card.addView(names[i],new LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT));
            scoreViews[i]=text("0",42,gold,true); card.addView(scoreViews[i]);
            TextView label=text("الفريق "+(i+1),13,0xFFB9D4CA,false); card.addView(label);
            Button plus=button("إضافة النقاط",0xFFDAAE4F,Color.BLACK); card.addView(plus,new LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT));
            plus.setOnClickListener(v->change(team,1));
            Button minus=button("خصم النقاط",0xFF465064,Color.WHITE); card.addView(minus,new LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT));
            minus.setOnClickListener(v->change(team,-1));
        }
        addGap(root,16);
        TextView entry=text("اكتب عدد النقاط الذي تريده",16,Color.WHITE,true); root.addView(entry);
        pointsInput=new EditText(this); pointsInput.setSingleLine(true); pointsInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        pointsInput.setHint("مثال: 3 أو 7 أو 12 أو أي رقم"); pointsInput.setTextColor(Color.WHITE); pointsInput.setHintTextColor(0xFFB9D4CA);
        pointsInput.setGravity(Gravity.CENTER); pointsInput.setTextSize(19); pointsInput.setBackground(shape(panel,16)); pointsInput.setPadding(10,12,10,12);
        root.addView(pointsInput,new LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT));
        addGap(root,12);
        status=text("",18,gold,true); root.addView(status);
        TextView histTitle=text("سجل النقاط",17,Color.WHITE,true); root.addView(histTitle);
        historyBox=column(); historyBox.setBackground(shape(panel,16)); historyBox.setPadding(12,8,12,8); root.addView(historyBox);
        addGap(root,14);
        Button reset=button("بدء مباراة جديدة",0xFF9B443B,Color.WHITE); root.addView(reset,new LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT));
        addGap(root,18);
        TextView footer=text("صنع في طوزخورماتو",15,0xFFE8B041,true); root.addView(footer);
        reset.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("مباراة جديدة").setMessage("هل تريد تصفير نقاط الفريقين؟").setNegativeButton("إلغاء",null).setPositiveButton("تصفير",(d,w)->{scores[0]=scores[1]=0;history.clear();save();refresh();}).show());
        names[0].addTextChangedListener(watcher(0)); names[1].addTextChangedListener(watcher(1));
    }
    android.text.TextWatcher watcher(int i){return new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){prefs.edit().putString("name"+i,s.toString()).apply();} public void afterTextChanged(android.text.Editable e){}};}
    Button button(String label,int color,int fg){Button b=new Button(this); b.setText(label); b.setTextColor(fg); b.setAllCaps(false); b.setTextSize(14); b.setBackground(shape(color,16)); return b;}
    void addGap(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,h));}
    void change(int team,int sign){
        String s=pointsInput.getText().toString().trim();
        if(s.isEmpty()){pointsInput.setError("اكتب عدد النقاط أولاً");return;}
        int n; try{n=Integer.parseInt(s);}catch(Exception e){pointsInput.setError("رقم غير صحيح");return;}
        if(n<=0){pointsInput.setError("أدخل رقماً أكبر من صفر");return;}
        if(sign<0 && scores[team]<n){Toast.makeText(this,"لا يمكن أن يصبح المجموع سالباً",Toast.LENGTH_SHORT).show();return;}
        scores[team]+=sign*n;
        String teamName=names[team].getText().toString().trim(); if(teamName.isEmpty())teamName="الفريق "+(team+1);
        history.add((sign>0?"+":"-")+n+"  "+teamName);
        pointsInput.setText(""); save(); refresh();
    }
    void save(){prefs.edit().putInt("s0",scores[0]).putInt("s1",scores[1]).putInt("target",target).apply();}
    void refresh(){
        if(scoreViews[0]==null)return;
        scoreViews[0].setText(""+scores[0]); scoreViews[1].setText(""+scores[1]);
        String winner=scores[0]>=target?(names[0].getText().toString().trim().isEmpty()?"الفريق الأول":names[0].getText().toString()):scores[1]>=target?(names[1].getText().toString().trim().isEmpty()?"الفريق الثاني":names[1].getText().toString()):"";
        status.setText(winner.isEmpty()?"المتبقي للفوز: "+Math.max(0,target-Math.max(scores[0],scores[1]))+" نقطة":"🏆 الفائز: "+winner);
        historyBox.removeAllViews();
        if(history.isEmpty())historyBox.addView(text("لا توجد جولات مسجلة بعد",13,0xFFB9D4CA,false));
        else for(int i=history.size()-1;i>=0;i--){TextView t=text(history.get(i),14,Color.WHITE,false);historyBox.addView(t);}
    }
}
