package com.quick.applock;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private final int ink=0xFF18313B,teal=0xFF138E87,muted=0xFF607782;
    private LinearLayout root,appList;
    private Set<String> selected;
    @Override protected void onCreate(Bundle b){super.onCreate(b);selected=AppPrefs.getLockedPackages(this);buildScreen();}
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setGravity(Gravity.RIGHT);return t;
    }
    private Button button(String s,Runnable r){
        Button b=new Button(this);b.setText(s);b.setTextColor(0xFFFFFFFF);b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal));b.setOnClickListener(v->r.run());return b;
    }
    private void gap(int h){View v=new View(this);root.addView(v,new LinearLayout.LayoutParams(1,h));}
    private void buildScreen(){
        ScrollView scroll=new ScrollView(this);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(22,20,22,28);
        root.setBackgroundColor(0xFFF4F7F8);scroll.addView(root);
        TextView title=text("درع التطبيقات",27,ink,true);title.setGravity(Gravity.CENTER);root.addView(title);
        TextView sub=text("حماية تطبيقاتك بالبصمة أو النمط أو الرقم السري",14,muted,false);sub.setGravity(Gravity.CENTER);root.addView(sub);
        gap(12);
        TextView status=text(serviceEnabled()?"● خدمة الحماية مفعّلة":"● خدمة الحماية غير مفعّلة",15,serviceEnabled()?teal:0xFFB45A35,true);
        status.setGravity(Gravity.CENTER);root.addView(status);
        root.addView(button("تفعيل خدمة قفل التطبيقات",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        gap(6);root.addView(button("إنشاء / تغيير الرقم السري",this::setPin));
        gap(6);root.addView(button("إنشاء / تغيير نمط الرسم",this::setPattern));
        gap(16);root.addView(text("اختر التطبيقات التي تريد قفلها",18,ink,true));
        root.addView(text("فعّل المربع بجانب التطبيق. التغييرات تحفظ تلقائياً.",13,muted,false));
        gap(6);appList=new LinearLayout(this);appList.setOrientation(LinearLayout.VERTICAL);root.addView(appList);loadApps();
        TextView note=text("مهم: يلزم تفعيل خدمة إمكانية الوصول حتى يكتشف التطبيق فتح البرامج المحمية. البصمة تستخدم البصمة المسجلة في الهاتف.",12,muted,false);
        note.setPadding(4,22,4,0);root.addView(note);setContentView(scroll);
    }
    private boolean serviceEnabled(){
        String enabled=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if(enabled==null)return false;
        String mine=new ComponentName(this,LockService.class).flattenToString();
        return enabled.toLowerCase().contains(mine.toLowerCase());
    }
    private void loadApps(){
        Intent query=new Intent(Intent.ACTION_MAIN,null);query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<android.content.pm.ResolveInfo> apps=getPackageManager().queryIntentActivities(query,0);
        Collections.sort(apps,(a,b)->a.loadLabel(getPackageManager()).toString()
            .compareToIgnoreCase(b.loadLabel(getPackageManager()).toString()));
        for(android.content.pm.ResolveInfo info:apps){
            String pkg=info.activityInfo.packageName;if(pkg.equals(getPackageName()))continue;
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(8,5,8,5);row.setBackgroundColor(0xFFFFFFFF);
            android.widget.ImageView icon=new android.widget.ImageView(this);
            try{icon.setImageDrawable(info.loadIcon(getPackageManager()));}catch(Exception ignored){}
            row.addView(icon,new LinearLayout.LayoutParams(42,42));
            TextView name=text(info.loadLabel(getPackageManager()).toString(),15,ink,false);
            name.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
            LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1);np.setMargins(8,0,8,0);row.addView(name,np);
            CheckBox check=new CheckBox(this);check.setButtonTintList(android.content.res.ColorStateList.valueOf(teal));
            check.setChecked(selected.contains(pkg));
            check.setOnCheckedChangeListener((v,checked)->{
                if(checked)selected.add(pkg);else selected.remove(pkg);
                AppPrefs.setLockedPackages(this,selected);
            });
            row.addView(check);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);
            rp.setMargins(0,0,0,5);appList.addView(row,rp);
        }
    }
    private void setPin(){
        EditText input=new EditText(this);input.setHint("رقم من 4 إلى 12 خانة");
        input.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        new AlertDialog.Builder(this).setTitle("تعيين الرقم السري").setView(input).setNegativeButton("إلغاء",null)
            .setPositiveButton("حفظ",(d,w)->{
                String v=input.getText().toString();
                if(v.length()<4||v.length()>12){Toast.makeText(this,"استخدم 4 إلى 12 رقماً",Toast.LENGTH_LONG).show();return;}
                AppPrefs.saveCredential(this,"pin",v);Toast.makeText(this,"تم حفظ الرقم السري",Toast.LENGTH_SHORT).show();
            }).show();
    }
    private void setPattern(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(12,12,12,12);
        TextView hint=text("ارسم نمطاً يصل بين أربع نقاط على الأقل",14,muted,false);hint.setGravity(Gravity.CENTER);
        PatternView pattern=new PatternView(this);box.addView(hint);box.addView(pattern,new LinearLayout.LayoutParams(-1,280));
        final String[] drawn={null};pattern.setListener(v->{drawn[0]=v;hint.setText("تم التقاط النمط. اضغط حفظ.");});
        new AlertDialog.Builder(this).setTitle("تعيين نمط القفل").setView(box).setNegativeButton("إلغاء",null)
            .setPositiveButton("حفظ",(d,w)->{
                if(drawn[0]==null){Toast.makeText(this,"ارسم نمطاً من أربع نقاط على الأقل",Toast.LENGTH_LONG).show();return;}
                AppPrefs.saveCredential(this,"pattern",drawn[0]);Toast.makeText(this,"تم حفظ النمط",Toast.LENGTH_SHORT).show();
            }).show();
    }
    @Override protected void onResume(){
        super.onResume();
        if(root!=null){selected=AppPrefs.getLockedPackages(this);buildScreen();}
    }
}
