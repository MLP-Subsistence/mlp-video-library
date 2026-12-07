package com.mlpmobile;

import org.junit.Test;
import static org.junit.Assert.*;

public class CatalogPolicyTest {
    @Test public void spanishVersionsStaySeparatedAndOldCachesDefaultToLatinAmerica(){
        Catalog.Lesson old=new Catalog.Lesson("1","Original","Spanish","Image Diaries","","","","","");
        Catalog.Lesson bolivia=new Catalog.Lesson("2","Bolivia","Spanish","Image Diaries","","","","","","Bolivia");
        assertTrue(LibraryHierarchy.matchesRegion(old,"Latin America"));
        assertFalse(LibraryHierarchy.matchesRegion(old,"Bolivia"));
        assertTrue(LibraryHierarchy.matchesRegion(bolivia,"Bolivia"));
        assertFalse(LibraryHierarchy.matchesRegion(bolivia,"Latin America"));
    }
    @Test public void imageDiaryHierarchyPreservesLegacyAndCanonicalAssignments(){
        Catalog.Lesson general=new Catalog.Lesson("1","General","English","Image Diaries","","","","","");
        Catalog.Lesson vocation=new Catalog.Lesson("2","Trade","English","Vocational","","","","","");
        Catalog.Lesson online=new Catalog.Lesson("3","Online","English","Online","","","Online Image Diaries","","");
        Catalog.Lesson migrated=new Catalog.Lesson("4","Trade","English","Image Diaries","","","Vocations","","");
        assertEquals(LibraryHierarchy.GENERAL,LibraryHierarchy.group(general));
        assertTrue(LibraryHierarchy.contains(vocation,"Image Diaries","Vocations"));
        assertTrue(LibraryHierarchy.contains(online,"Image Diaries",LibraryHierarchy.GENERAL));
        assertTrue(LibraryHierarchy.contains(migrated,"Image Diaries","Vocations"));
        assertFalse(LibraryHierarchy.contains(online,"Image Diaries","Vocations"));
        for(Catalog.Lesson lesson:new Catalog.Lesson[]{general,vocation,online,migrated}){
            int groups=0;for(String group:LibraryHierarchy.GROUPS)if(LibraryHierarchy.contains(lesson,"Image Diaries",group))groups++;
            assertEquals("Each clip appears in exactly one submenu",1,groups);
        }
    }
    @Test public void externalLinksRejectUnsafeSchemesAndEmbeddedCredentials(){
        assertTrue(Catalog.safeHTTPS("https://marketplaceliteracyapp.org/studio"));
        assertTrue(Catalog.safeHTTPS("https://www.youtube.com/watch?v=abc"));
        for(String value:new String[]{"javascript:alert(1)","file:///etc/passwd","http://example.com","https://","https://user:pass@example.com"})assertFalse(value,Catalog.safeHTTPS(value));
    }
    @Test public void searchMatchesNativeIOSScope(){
        Catalog.Lesson lesson=new Catalog.Lesson("1","21. Understanding customers","French","Image Diaries","marketing","business","Online ML","","");
        assertTrue(Catalog.matches(lesson," CUSTOMERS ",false));
        assertTrue(Catalog.matches(lesson,"MARKETING",false));
        assertTrue(Catalog.matches(lesson,"Online ML",true));
        assertFalse(Catalog.matches(lesson,"Online ML",false));
        assertFalse(Catalog.matches(lesson,"not in catalog",true));
    }
}
