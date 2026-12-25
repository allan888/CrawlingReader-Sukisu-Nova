import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.PatternMatcher;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.*;

public final class ReaderDefaults {
    static final String PKG = "io.github.allan888.reader";
    static final ComponentName READER = new ComponentName(PKG, PKG+".MainActivity");
    static final String SIGNER = "78550ebc2fff0a4fc3f1bc23dff88ec74a337c77d5a8f4d77de32eb0f0cdffb0";
    static final String[] EXT = ("conf log cfg config ini properties env toml txt text md markdown mdown pdf json jsonl "
            +"xml yaml yml csv tsv sh bat prop rc gradle sql js css html java kt py c h cpp rs go lua srt ass "
            +"doc docx ppt pptx xls xlsx").split(" ");
    static final String[][] OFFICE = {
        {"doc", "application/msword"},
        {"docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"},
        {"ppt", "application/vnd.ms-powerpoint"},
        {"pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"},
        {"xls", "application/vnd.ms-excel"},
        {"xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"}
    };
    static final String[] TYPES = ("text/plain text/markdown text/x-markdown text/x-log text/x-conf text/x-ini "
            +"text/csv text/tab-separated-values text/xml text/yaml text/x-yaml text/css text/javascript "
            +"text/x-java-source text/x-python text/x-shellscript text/x-c text/x-c++src text/x-kotlin "
            +"text/x-properties text/x-sql text/html text/x-rust text/x-go text/x-lua text/x-toml "
            +"application/pdf application/json application/xml application/x-yaml application/x-markdown "
            +"application/x-conf application/javascript").split(" ");
    static final String BASE = "content://com.google.android.apps.nbu.files.provider/Download/test.";
    static final int USER = 0;
    static final long FLAGS = PackageManager.MATCH_DEFAULT_ONLY;
    static Object pm;
    static final Map<String,Method> api = new HashMap<>();

    static Object call(String key, Object... args) throws Exception {
        return api.get(key).invoke(pm,args);
    }
    static boolean verify() throws Exception {
        PackageInfo info = (PackageInfo)call("getPackageInfo", PKG, (long)PackageManager.GET_SIGNING_CERTIFICATES, USER);
        if (info == null || info.signingInfo == null) throw new Exception("Reader missing");
        Signature[] signatures = info.signingInfo.getApkContentsSigners();
        StringBuilder digest = new StringBuilder();
        for (byte b:MessageDigest.getInstance("SHA-256").digest(signatures[0].toByteArray()))
            digest.append(String.format(Locale.ROOT,"%02x",b&255));
        if (signatures.length != 1 || !SIGNER.contentEquals(digest)) throw new Exception("Unexpected signing certificate");
        boolean system = (info.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        System.out.println("Reader "+info.versionName+" signer OK, system="+system);
        return system;
    }

    static ComponentName name(ResolveInfo ri) {
        if (ri == null || ri.activityInfo == null) return null;
        return new ComponentName(ri.activityInfo.packageName,ri.activityInfo.name);
    }
    static ComponentName resolve(Intent i) throws Exception {
        return name((ResolveInfo)call("resolveIntent",i,i.getType(),FLAGS,USER));
    }
    static Intent probe(String ext, String type) {
        return new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(BASE+ext),type);
    }
    static boolean rule(String ext, String type, boolean apply) throws Exception {
        Intent i = probe(ext, type);
        if (READER.equals(resolve(i))) return true;
        if (!apply) return false;
        Object slice = call("queryIntentActivities",i,type,FLAGS,USER);
        List<?> choices = (List<?>)slice.getClass().getMethod("getList").invoke(slice);
        List<ComponentName> candidates = new ArrayList<>();
        int best = 0;
        for (Object item:choices) {
            ResolveInfo ri = (ResolveInfo)item;
            if (name(ri) == null) continue;
            candidates.add(name(ri));
            best = Math.max(best,ri.match);
        }
        if (!candidates.contains(READER)) return false;
        IntentFilter f = new IntentFilter(Intent.ACTION_VIEW);
        f.addCategory(Intent.CATEGORY_DEFAULT);
        f.addDataScheme("content");
        if (type != null) f.addDataType(type.isEmpty() ? "*/*" : type);
        if (type == null || type.isEmpty() || type.equals("application/octet-stream")) {
            f.addDataAuthority("*", null);
            f.addDataPath("."+ext, PatternMatcher.PATTERN_SUFFIX);
            f.addDataPath("."+ext.toUpperCase(Locale.ROOT), PatternMatcher.PATTERN_SUFFIX);
        }
        call("addPreferredActivity", f,best,candidates.toArray(new ComponentName[0]),READER,USER,true);
        return READER.equals(resolve(i));
    }

    static int check(boolean apply, String type, String[] extensions) throws Exception {
        int ok = 0;
        for (String ext:extensions) {
            if (rule(ext,type,apply)) ok++;
            else System.out.println("Unresolved: ."+ext+" "+type);
        }
        System.out.println("type="+(type == null ? "<none>" : type.isEmpty() ? "<empty>" : type)
            +" "+ok+"/"+extensions.length);
        return extensions.length-ok;
    }

    public static void main(String[] args) {
        try { run(args); }
        catch (Exception e) {
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }

    static void run(String[] args) throws Exception {
        pm = Class.forName("android.app.ActivityThread").getMethod("getPackageManager").invoke(null);
        for (Method m:Class.forName("android.content.pm.IPackageManager").getMethods()) {
            if (Arrays.asList("getPackageInfo","queryIntentActivities","resolveIntent","addPreferredActivity").contains(m.getName()))
                api.put(m.getName(),m);
        }
        boolean system = verify();
        if (args.length == 1 && "verify".equals(args[0])) return;
        boolean apply = args.length == 1 && "apply".equals(args[0]);
        if (apply && !system) throw new Exception("Not a system application. Check mount.log");
        int failed = 0;
        for (String t:TYPES) {
            String suffix = t.substring(t.indexOf('/')+1).replaceFirst("^x-","");
            if (suffix.equals("plain")) suffix="txt";
            if (suffix.equals("markdown")) suffix="md";
            if (suffix.equals("javascript")) suffix="js";
            failed += check(apply,t,new String[]{suffix});
        }
        for (String[] format:OFFICE) failed += check(apply,format[1],new String[]{format[0]});
        failed += check(apply,"application/octet-stream",EXT);
        failed += check(apply,null,EXT);
        failed += check(apply,"",EXT);
        System.out.println("Unresolved total: "+failed);
        if (failed != 0) System.exit(2);
    }
}
