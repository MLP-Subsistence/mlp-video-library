package com.mlpmobile;

import android.test.ActivityInstrumentationTestCase2;
import android.view.*;
import android.webkit.WebView;
import android.widget.*;
import android.graphics.Bitmap;
import java.io.File;
import java.io.FileOutputStream;

/** Exercises actual native views and the live read-only catalog on an emulator. */
@SuppressWarnings("deprecation")
public class LibraryFlowTest extends ActivityInstrumentationTestCase2<MainActivity> {
    public LibraryFlowTest(){super(MainActivity.class);}
    private MainActivity activity;
    private View root(){return activity.getWindow().getDecorView();}
    private TextView text(View view,String value){
        if(view instanceof TextView&&((TextView)view).getText().toString().equals(value))return (TextView)view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){TextView found=text(group.getChildAt(i),value);if(found!=null)return found;}}return null;
    }
    private View description(View view,String value){
        if(view.getContentDescription()!=null&&value.contentEquals(view.getContentDescription()))return view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=description(group.getChildAt(i),value);if(found!=null)return found;}}return null;
    }
    private View kind(View view,Class<?> cls){if(cls.isInstance(view))return view;if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=kind(group.getChildAt(i),cls);if(found!=null)return found;}}return null;}
    private void click(View view){assertNotNull(view);getInstrumentation().runOnMainSync(()->{View target=view;while(!target.isClickable()&&target.getParent() instanceof View)target=(View)target.getParent();target.performClick();});getInstrumentation().waitForIdleSync();}
    private void capture(String name) throws Exception {
        getInstrumentation().waitForIdleSync();Thread.sleep(500);
        Bitmap screenshot=getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(screenshot);
        try(FileOutputStream out=new FileOutputStream(new File(activity.getFilesDir(),"qa-"+name+".png"))){screenshot.compress(Bitmap.CompressFormat.PNG,100,out);}screenshot.recycle();
    }
    public void testLibraryPlaybackSearchAndFrench() throws Exception {
        getInstrumentation().getTargetContext().getSharedPreferences(MainActivity.class.getName(),0).edit().putString("language","English").commit();
        setActivityInitialTouchMode(true);
        android.content.Intent intent = new android.content.Intent();
        intent.putExtra("useBundledCatalogForUITests", true);
        setActivityIntent(intent);
        activity=getActivity();
        for(int i=0;i<150&&text(root(),"197 videos")==null;i++)Thread.sleep(200);
        assertNotNull("Live or cached English catalog loaded",text(root(),"197 videos"));
        for(int i=0;i<150&&!description(root(),"Refresh library").isEnabled();i++)Thread.sleep(200);
        capture("home");
        click(text(root(),"English"));assertNotNull(text(root(),"Videos in English"));
        assertNull("Vocations is no longer a top-level format",description(root(),"Vocations"));
        assertNull("Online is no longer a top-level format",description(root(),"Online"));
        capture("formats");
        click(description(root(),"Image Diaries"));assertNotNull(text(root(),"Image Diaries"));
        assertNotNull(description(root(),"Vocations"));assertNull(description(root(),"Online"));
        capture("submenus");
        click(description(root(),"Vocations"));
        assertNotNull(text(root(),"30 videos available"));
        click(description(root(),"Back"));
        click(description(root(),"General Marketplace Literacy"));
        // Select the first actual resource title and verify an embedded native-hosted player.
        getInstrumentation().runOnMainSync(()->{EditText field=(EditText)kind(root(),EditText.class);field.setText("customer");});
        getInstrumentation().waitForIdleSync();assertNotNull(kind(root(),EditText.class));
        getInstrumentation().runOnMainSync(()->{EditText field=(EditText)kind(root(),EditText.class);field.setText("");});
        getInstrumentation().waitForIdleSync();
        // Find the first row identified by its play icon parent (title plus icon).
        final View[] row={null};findResource(root(),row);click(row[0]);
        assertNotNull("Selected clip renders an embedded player",kind(root(),WebView.class));
        assertNotNull(text(root(),"Next video  ▸"));
        Thread.sleep(8000);capture("clips");
        click(description(root(),"Search"));assertNotNull(text(root(),"Search videos"));
        capture("search");
        EditText search=(EditText)kind(root(),EditText.class);
        getInstrumentation().runOnMainSync(()->search.setText("zzzz-not-a-lesson-zzzz"));getInstrumentation().waitForIdleSync();
        assertNotNull(text(root(),"No videos found\n\nPull down to refresh, or try another search."));
        click(description(root(),"Library"));click(description(root(),"Back"));click(description(root(),"Back"));click(description(root(),"Back"));
        click(text(root(),"Français"));assertNotNull(text(root(),"Vidéos en français"));assertNotNull(text(root(),"Vidéos à partir de photos"));
        assertNull(description(root(),"Métiers"));assertNull(description(root(),"En ligne"));
        assertNotNull(description(root(),"Bibliothèque"));
        capture("french");
        click(description(root(),"Vidéos à partir de photos"));assertNotNull(description(root(),"Métiers"));assertNull(description(root(),"En ligne"));
        capture("french-submenus");
        click(description(root(),"Comprendre les marchés au quotidien"));assertNotNull(text(root(),"53 vidéos disponibles"));
    }
    private void findResource(View view,View[] out){
        if(out[0]!=null)return;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;
            if(group.getChildCount()==2&&group.getChildAt(0) instanceof TextView&&group.getChildAt(1) instanceof LibraryIcon&&view.isClickable()&&view.getContentDescription()!=null){out[0]=view;return;}
            for(int i=0;i<group.getChildCount();i++)findResource(group.getChildAt(i),out);
        }
    }
}
