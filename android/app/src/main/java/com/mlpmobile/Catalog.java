package com.mlpmobile;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Read-only catalog client. No credentials or production write operations. */
final class Catalog {
    static final String ENDPOINT = "https://marketplaceliteracyapp.org/api/mobile/catalog";
    record Lesson(String id, String title, String language, String format, String tags,
                  String category, String submenu, String youtubeID, String directURL, String region) {
        Lesson(String id,String title,String language,String format,String tags,String category,String submenu,String youtubeID,String directURL){this(id,title,language,format,tags,category,submenu,youtubeID,directURL,"Global");}
    }
    static List<Lesson> parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (root.optInt("version") != 1) throw new JSONException("Unsupported catalog version");
        JSONArray items = root.getJSONArray("lessons");
        List<Lesson> result = new ArrayList<>();
        for (int i=0;i<items.length();i++) {
            JSONObject x=items.getJSONObject(i);
            result.add(new Lesson(x.getString("id"), x.getString("title"),x.getString("language"),
                x.getString("format"),x.optString("tags",""), x.optString("category",""),
                x.isNull("submenu")?"":x.optString("submenu"),
                x.isNull("youtubeVideoID")?"":x.optString("youtubeVideoID"),
                x.isNull("directVideoURL")?"":x.optString("directVideoURL"),x.optString("region","Global")));
        }
        return Collections.unmodifiableList(result);
    }
    static String fetch() throws IOException, JSONException {
        HttpURLConnection connection=(HttpURLConnection)new URL(ENDPOINT).openConnection();
        connection.setConnectTimeout(15000); connection.setReadTimeout(20000);
        connection.setRequestProperty("Accept","application/json");
        try {
            if(connection.getResponseCode()!=200) throw new IOException("Catalog unavailable");
            try(InputStream input=connection.getInputStream()) {
                String json=read(input);
                parse(json); return json;
            }
        } finally { connection.disconnect(); }
    }
    static void cache(Context context,String json) throws IOException {
        File target=new File(context.getFilesDir(),"catalog.json");
        File temp=new File(context.getFilesDir(),"catalog.next");
        try(FileOutputStream output=new FileOutputStream(temp)) { output.write(json.getBytes(StandardCharsets.UTF_8)); }
        if(!temp.renameTo(target)) throw new IOException("Cannot cache catalog");
    }
    static List<Lesson> bundled(Context context) {
        try(InputStream in=context.getAssets().open("LibraryCatalog.json")) { return parse(read(in)); }
        catch(Exception ignored) { return Collections.emptyList(); }
    }
    static List<Lesson> cached(Context context) {
        try(InputStream in=new FileInputStream(new File(context.getFilesDir(),"catalog.json"))) {
            return parse(read(in));
        } catch(Exception ignored) { return Collections.emptyList(); }
    }
    static boolean matches(Lesson lesson,String query,boolean global) {
        String q=query.trim().toLowerCase(Locale.ROOT);
        String haystack=lesson.title()+" "+lesson.tags()+(global?" "+lesson.category()+" "+lesson.submenu():"");
        return haystack.toLowerCase(Locale.ROOT).contains(q);
    }
    static boolean safeHTTPS(String value) {
        try { URI uri=URI.create(value); return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost()!=null && uri.getUserInfo()==null; }
        catch(Exception ignored){return false;}
    }
    static String read(InputStream input) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192]; int count;
        while((count=input.read(buffer))!=-1) out.write(buffer,0,count);
        return out.toString("UTF-8");
    }
}
