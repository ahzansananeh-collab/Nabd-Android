package com.quick.applock;
import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;
import java.util.Set;

public class LockService extends AccessibilityService {
    private String currentPackage="";
    static volatile String unlockedPackage="";
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(event==null||event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)return;
        CharSequence cs=event.getPackageName(); if(cs==null)return;
        String pkg=cs.toString(); if(pkg.equals(getPackageName()))return;
        if(!pkg.equals(currentPackage)){
            currentPackage=pkg;
            if(!pkg.equals(unlockedPackage)){
                Set<String> locked=AppPrefs.getLockedPackages(this);
                if(locked.contains(pkg)){
                    Intent i=new Intent(this,LockActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    i.putExtra(LockActivity.EXTRA_PACKAGE,pkg);
                    try{startActivity(i);}catch(Exception ignored){}
                }
            } else { /* This package has already been unlocked for this visit. */ }
            if(!pkg.equals(unlockedPackage))unlockedPackage="";
        }
    }
    @Override public void onInterrupt(){}
}
