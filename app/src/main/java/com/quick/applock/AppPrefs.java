package com.quick.applock;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class AppPrefs {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("dir3_secure_settings",Context.MODE_PRIVATE);
    }
    static void saveCredential(Context c,String kind,String value) {
        try {
            byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
            byte[] hash=derive(value,salt);
            prefs(c).edit()
                .putString(kind+"_salt",Base64.encodeToString(salt,Base64.NO_WRAP))
                .putString(kind+"_hash",Base64.encodeToString(hash,Base64.NO_WRAP)).apply();
        } catch(Exception e) { throw new IllegalStateException("تعذر حفظ وسيلة القفل",e); }
    }
    static boolean hasCredential(Context c,String kind) { return prefs(c).contains(kind+"_hash"); }
    static boolean verifyCredential(Context c,String kind,String value) {
        try {
            String s=prefs(c).getString(kind+"_salt",null), h=prefs(c).getString(kind+"_hash",null);
            if(s==null||h==null) return false;
            return MessageDigest.isEqual(Base64.decode(h,Base64.NO_WRAP),
                derive(value,Base64.decode(s,Base64.NO_WRAP)));
        } catch(Exception e) { return false; }
    }
    private static byte[] derive(String value,byte[] salt)throws Exception {
        PBEKeySpec spec=new PBEKeySpec(value.toCharArray(),salt,80000,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    static Set<String> getLockedPackages(Context c) {
        return new HashSet<>(prefs(c).getStringSet("locked_packages",new HashSet<>()));
    }
    static void setLockedPackages(Context c,Set<String> packages) {
        prefs(c).edit().putStringSet("locked_packages",new HashSet<>(packages)).apply();
    }
}
