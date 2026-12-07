package com.mlpmobile;

import java.util.Locale;

/** Navigation hierarchy, compatible with existing cached and live catalog assignments. */
final class LibraryHierarchy {
    static final String IMAGE_DIARIES="Image Diaries", GENERAL="General Marketplace Literacy";
    static final String[] GROUPS={GENERAL,"Vocations"};
    static final String[] SPANISH_VERSIONS={"Latin America","Bolivia"};
    static boolean matchesRegion(Catalog.Lesson lesson,String region){
        return !lesson.language().equals("Spanish")||region.isEmpty()||(lesson.region().equals("Bolivia")?"Bolivia":"Latin America").equals(region);
    }
    static String format(Catalog.Lesson lesson){
        switch(lesson.format().trim().toLowerCase(Locale.ROOT)){
            case "vocation":case "vocations":case "vocational":case "online":case "global":case "facilitator video":case "facilitator videos":case "image diary":case "image diaries":return IMAGE_DIARIES;
            default:return lesson.format();
        }
    }
    static String group(Catalog.Lesson lesson){
        if(!IMAGE_DIARIES.equals(format(lesson)))return "";
        String original=lesson.format().trim().toLowerCase(Locale.ROOT);
        if(original.equals("vocation")||original.equals("vocations")||original.equals("vocational"))return "Vocations";
        String submenu=lesson.submenu().trim().toLowerCase(Locale.ROOT);
        if(submenu.equals("vocations"))return "Vocations";
        return GENERAL;
    }
    static boolean contains(Catalog.Lesson lesson,String format,String group){
        return (format.isEmpty()||format(lesson).equals(format))&&(group.isEmpty()||group(lesson).equals(group));
    }
}
