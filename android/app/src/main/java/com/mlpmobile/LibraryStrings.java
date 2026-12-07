package com.mlpmobile;

import android.content.Context;
import org.json.*;
import java.util.Locale;

/** Uses the same six-language dictionary as the native iOS library. */
final class LibraryStrings {
    static final String[] LANGUAGES = {"English", "French", "Hindi", "Spanish", "Swahili", "Telugu"};
    static final String[] NATIVE = {"English", "Français", "हिन्दी", "Español", "Kiswahili", "తెలుగు"};
    static final String[] CODES = {"en", "fr", "hi", "es", "sw", "te"};
    static final String[] FORMATS = {"Image Diaries", "Doodle", "Animation", "VideoScribe", "Global", "Vocations", "Online"};
    static final String[] FORMAT_KEYS = {"imageDiaries", "doodle", "animation", "videoScribe", "global", "vocations", "online"};
    private final JSONObject table;
    String language = "English";
    LibraryStrings(Context context) {
        try (var input = context.getAssets().open("LibraryTranslations.json")) {
            table = new JSONObject(Catalog.read(input));
        } catch (Exception e) { throw new IllegalStateException("Missing library translations", e); }
    }
    static int index(String language) {
        for (int i=0; i<LANGUAGES.length; i++) if (LANGUAGES[i].equals(language)) return i;
        return 0;
    }
    String text(String key, Object... args) {
        JSONArray values = table.optJSONArray(key);
        String value = values == null ? key : values.optString(index(language), key);
        return String.format(Locale.forLanguageTag(CODES[index(language)]), value.replace("%ld", "%d").replace("%@", "%s"), args);
    }
    String count(int n) { return text(n==1 ? "resourceOne" : "resourcesMany", n); }
    String format(String value) {
        if(value.equals("Latin America"))return text("latinAmerica");
        if(value.equals("Bolivia"))return text("bolivia");
        if(LibraryHierarchy.GENERAL.equals(value))return text("generalMarketplaceLiteracy");
        for (int i=0;i<FORMATS.length;i++) if (FORMATS[i].equals(value)) return text(FORMAT_KEYS[i]);
        return value;
    }
}
