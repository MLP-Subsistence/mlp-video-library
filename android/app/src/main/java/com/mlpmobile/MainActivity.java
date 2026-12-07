package com.mlpmobile;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

/** Native Android counterpart of the SwiftUI Library / Search experience. */
public class MainActivity extends Activity {
    private LibraryStrings ui;
    private List<Catalog.Lesson> lessons=Collections.emptyList(), visible=Collections.emptyList();
    private final ExecutorService network=Executors.newSingleThreadExecutor();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String page="home",language="English",format="",query="",selectedID="";
    private String searchLanguage="",searchFormat="";
    private String group="",searchGroup="",version="",searchVersion="";
    private boolean searchTab=false,loading=false,cached=false,loadFailed=false,foreground=false,playlistFinished=false;
    private LinearLayout root,body,results,tabs;
    private ScrollView scroll;
    private WebView player;
    private TextView playbackStatus,position;
    private View refreshButton,fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private long playerGeneration=0;
    private int rust,ink,secondary,canvas,card,border;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ui=new LibraryStrings(this);
        language=getPreferences(0).getString("language","English");
        if(state!=null) {
            page=state.getString("page","home");language=state.getString("language",language);
            format=state.getString("format","");query=state.getString("query","");
            searchTab=state.getBoolean("searchTab");searchLanguage=state.getString("searchLanguage","");
            searchFormat=state.getString("searchFormat","");selectedID=state.getString("selectedID","");
            group=state.getString("group","");searchGroup=state.getString("searchGroup","");version=state.getString("version","");searchVersion=state.getString("searchVersion","");
        }
        if(group.equals("Online"))group=LibraryHierarchy.GENERAL;
        if(searchGroup.equals("Online"))searchGroup=LibraryHierarchy.GENERAL;
        ui.language=language;
        lessons=Catalog.cached(this);
        if(lessons.isEmpty() || (BuildConfig.DEBUG && getIntent().getBooleanExtra("useBundledCatalogForUITests",false))) lessons=Catalog.bundled(this);
        cached=!lessons.isEmpty();
        getOnBackInvokedDispatcherCompat();render();
        if(!(BuildConfig.DEBUG && getIntent().getBooleanExtra("useBundledCatalogForUITests",false))) refresh();
    }
    private void getOnBackInvokedDispatcherCompat() {
        if(Build.VERSION.SDK_INT>=33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::goBack);
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);b.putString("page",page);b.putString("language",language);b.putString("format",format);
        b.putString("query",query);b.putBoolean("searchTab",searchTab);b.putString("searchLanguage",searchLanguage);
        b.putString("searchFormat",searchFormat);b.putString("selectedID",selectedID);
        b.putString("group",group);b.putString("searchGroup",searchGroup);b.putString("version",version);b.putString("searchVersion",searchVersion);
    }
    @Override protected void onResume() { super.onResume();foreground=true;if(player!=null)player.onResume(); }
    @Override protected void onPause() {
        foreground=false;if(player!=null){player.evaluateJavascript("window.playbackActive=false;if(window.player&&window.player.pauseVideo)window.player.pauseVideo();document.querySelectorAll('video').forEach(v=>v.pause())",null);player.onPause();}
        super.onPause();
    }
    @Override protected void onDestroy() { destroyPlayer();handler.removeCallbacksAndMessages(null);network.shutdownNow();super.onDestroy(); }
    // Modern gestures use the API-33 callback above; this handles API 24–32.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @SuppressWarnings("deprecation") @Override public void onBackPressed(){goBack();}
    private void goBack() {
        if(fullscreenView!=null){exitFullscreen();return;}
        if(searchTab){selectTab(false);return;}
        if(page.equals("clips")){page=format.equals(LibraryHierarchy.IMAGE_DIARIES)?"groups":"formats";query="";selectedID="";group="";render();}
        else if(page.equals("groups")){page="formats";render();}
        else if(page.equals("formats")){page=language.equals("Spanish")?"versions":"home";render();}
        else if(page.equals("versions")){page="home";render();}
        else finish();
    }
    private void palette() {
        boolean dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        rust=Color.rgb(dark?245:166,dark?150:64,dark?110:38);
        ink=Color.parseColor(dark?"#F2F2F7":"#1C1C1E");secondary=Color.parseColor(dark?"#AEAEB2":"#68686D");
        canvas=Color.parseColor(dark?"#000000":"#F2F2F7");card=Color.parseColor(dark?"#1C1C1E":"#FFFFFF");border=Color.parseColor(dark?"#38383A":"#E5E5EA");
        int systemFlags=dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if(!dark&&Build.VERSION.SDK_INT>=26)systemFlags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(systemFlags);
    }
    private void render() {
        destroyPlayer();results=null;palette();ui.language=language;
        root=column();root.setBackgroundColor(card);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);}
            else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);root.requestApplyInsets();
        LinearLayout header=row();header.setPadding(dp(4),0,dp(4),0);header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(iconButton("back",ui.text("goBack"),v->goBack()),new LinearLayout.LayoutParams(dp(48),dp(52)));
        if(!searchTab&&page.equals("home"))header.getChildAt(0).setVisibility(View.INVISIBLE);
        LinearLayout brand=row();brand.setGravity(Gravity.CENTER);
        ImageView logo=image("brand_icon");logo.setBackground(shape(rust,7,false));logo.setClipToOutline(true);brand.addView(logo,new LinearLayout.LayoutParams(dp(30),dp(30)));
        TextView title=text(ui.text("siteTitle"),17,true,ink);title.setPadding(dp(8),0,0,0);brand.addView(title);
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(56),1));
        refreshButton=iconButton("refresh",ui.text("refreshLibrary"),v->refresh());refreshButton.setEnabled(!loading);refreshButton.setAlpha(loading?.35f:1f);
        header.addView(refreshButton,new LinearLayout.LayoutParams(dp(48),dp(52)));root.addView(header);
        divider(root);
        FrameLayout viewport=new FrameLayout(this);viewport.setBackgroundColor(canvas);
        root.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        viewport.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        // Preserve iOS's generous phone spacing without over-stretching tablet cards.
        body=column();body.setClipChildren(false);body.setClipToPadding(false);body.setPadding(dp(20),dp(20),dp(20),dp(28));
        int maxWidth=dp(760);int available=getResources().getDisplayMetrics().widthPixels;
        if(available>maxWidth)body.setPadding((available-maxWidth)/2+dp(20),dp(20),(available-maxWidth)/2+dp(20),dp(28));
        scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(searchTab)renderSearch();else if(page.equals("home"))renderHome();else if(page.equals("versions"))renderVersions();else if(page.equals("formats"))renderFormats();else if(page.equals("groups"))renderGroups();else renderClips();
        divider(root);tabs=row();tabs.setPadding(dp(20),dp(6),dp(20),dp(6));tabs.setBackgroundColor(card);
        addTab(false,"library");addTab(true,"search");root.addView(tabs,new LinearLayout.LayoutParams(-1,dp(68)));
    }
    private void addTab(boolean search,String key) {
        boolean active=searchTab==search;LinearLayout tab=column();tab.setGravity(Gravity.CENTER);tab.setContentDescription(ui.text(key));
        LinearLayout glyph=column();glyph.setGravity(Gravity.CENTER);glyph.setBackground(shape(active?blend(rust,card,.12f):card,22,false));
        glyph.addView(new LibraryIcon(this,key,active?rust:secondary),new LinearLayout.LayoutParams(dp(23),dp(23)));
        tab.addView(glyph,new LinearLayout.LayoutParams(dp(64),dp(32)));
        TextView label=text(ui.text(key),11,true,active?rust:secondary);label.setGravity(Gravity.CENTER);tab.addView(label);
        clickable(tab,v->selectTab(search));tabs.addView(tab,new LinearLayout.LayoutParams(0,-1,1));
    }
    private void selectTab(boolean search) {
        hideKeyboard();searchTab=search;query="";selectedID="";render();
    }
    private void renderHome() {
        body.setBackgroundColor(card);body.setPadding(body.getPaddingLeft(),dp(28),body.getPaddingRight(),dp(28));
        TextView project=eyebrow(ui.text("project"));project.setGravity(Gravity.CENTER);body.addView(project);
        TextView caption=text(ui.text("caption"),16,false,ink);caption.setGravity(Gravity.CENTER);caption.setLineSpacing(dp(3),1);add(body,caption,14,30);
        LinearLayout studio=row();studio.setPadding(dp(16),dp(16),dp(16),dp(16));studio.setGravity(Gravity.CENTER_VERTICAL);studio.setBackground(shape(canvas,14,true));
        studio.addView(new LibraryIcon(this,"studio",rust),new LinearLayout.LayoutParams(dp(26),dp(26)));
        LinearLayout copy=column();copy.setPadding(dp(12),0,dp(8),0);copy.addView(text(ui.text("studio"),16,true,ink));add(copy,text(ui.text("studioCaption"),12,false,ink),4,0);
        studio.addView(copy,new LinearLayout.LayoutParams(0,-2,1));studio.addView(new LibraryIcon(this,"arrow",rust),new LinearLayout.LayoutParams(dp(21),dp(21)));
        studio.setContentDescription(ui.text("studio"));clickable(studio,v->startActivity(new Intent(this,StudioActivity.class)));add(body,studio,0,28);
        LinearLayout languages=column();languages.setPadding(dp(20),dp(28),dp(20),dp(12));languages.setBackgroundColor(canvas);
        LinearLayout.LayoutParams section=new LinearLayout.LayoutParams(-1,-2);section.leftMargin=-dp(20);section.rightMargin=-dp(20);body.addView(languages,section);
        languages.addView(eyebrow(ui.text("chooseLanguage")));add(languages,text(ui.text("selectLanguage"),29,true,ink),8,18);status(languages);
        for(int i=0;i<LibraryStrings.LANGUAGES.length;i++){
            final int index=i;String name=LibraryStrings.LANGUAGES[i];int count=count(name,"");
            LinearLayout cardView=column();cardView.setBackground(shape(card,16,true));cardView.setClipToOutline(true);
            ImageView thumbnail=image("language_"+name.toLowerCase(Locale.ROOT));thumbnail.setScaleType(ImageView.ScaleType.FIT_CENTER);
            cardView.addView(thumbnail,new LinearLayout.LayoutParams(-1,dp(178)));
            LinearLayout detail=column();detail.setPadding(dp(16),dp(16),dp(16),dp(16));
            TextView badge=text(LibraryStrings.NATIVE[i],12,false,rust);badge.setPadding(dp(9),dp(5),dp(9),dp(5));badge.setBackground(shape(blend(rust,card,.09f),5,false));detail.addView(badge,new LinearLayout.LayoutParams(-2,-2));
            LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.addView(text(LibraryStrings.NATIVE[i],20,true,ink),new LinearLayout.LayoutParams(0,-2,1));line.addView(new LibraryIcon(this,"arrow",rust),new LinearLayout.LayoutParams(dp(22),dp(22)));add(detail,line,8,8);
            detail.addView(text(count>0?ui.count(count):ui.text("browseResources"),14,false,ink));cardView.addView(detail);
            cardView.setContentDescription(LibraryStrings.NATIVE[i]+", "+ui.count(count));
            clickable(cardView,v->{language=LibraryStrings.LANGUAGES[index];ui.language=language;getPreferences(0).edit().putString("language",language).apply();page=language.equals("Spanish")?"versions":"formats";version="";query="";selectedID="";render();});
            add(languages,cardView,0,16);
        }
    }
    private void renderVersions(){
        body.addView(text(ui.text("languageResources"),30,true,ink));add(body,eyebrow(ui.text("chooseVersion")),12,22);
        for(String name:LibraryHierarchy.SPANISH_VERSIONS){
            LinearLayout tile=row();tile.setPadding(dp(16),dp(16),dp(16),dp(16));tile.setGravity(Gravity.CENTER_VERTICAL);tile.setBackground(shape(card,16,true));
            LinearLayout copy=column();copy.addView(text(ui.format(name),22,true,ink));
            int total=0;for(Catalog.Lesson lesson:lessons)if(lesson.language().equals("Spanish")&&LibraryHierarchy.matchesRegion(lesson,name))total++;
            add(copy,text(ui.count(total),14,false,rust),8,0);tile.addView(copy,new LinearLayout.LayoutParams(0,-2,1));tile.addView(new LibraryIcon(this,"arrow",rust),new LinearLayout.LayoutParams(dp(22),dp(22)));
            tile.setContentDescription(ui.format(name));clickable(tile,v->{version=name;page="formats";query="";selectedID="";render();});add(body,tile,0,16);
        }
    }
    private void renderFormats() {
        body.addView(text(ui.text("languageResources")+(language.equals("Spanish")&&!version.isEmpty()?" · "+ui.format(version):""),30,true,ink));add(body,text(ui.text("selectFormat"),18,true,rust),12,8);add(body,text(ui.text("videoStyleHelp"),14,false,secondary),0,22);status(body);
        List<String> formats=availableFormats(language);if(formats.isEmpty())empty(body,ui.text("unavailable"));
        for(String name:formats){
            LinearLayout tile=row();tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(16),dp(16),dp(16),dp(16));tile.setBackground(shape(card,16,true));
            tile.addView(image("format_"+name.replace(" ","").toLowerCase(Locale.ROOT)),new LinearLayout.LayoutParams(dp(46),dp(46)));
            LinearLayout info=column();info.setPadding(dp(14),0,dp(8),0);info.addView(text(ui.format(name),17,true,ink));add(info,text(ui.count(count(language,name)),12,false,rust),4,0);
            tile.addView(info,new LinearLayout.LayoutParams(0,-2,1));tile.addView(new LibraryIcon(this,"arrow",rust),new LinearLayout.LayoutParams(dp(22),dp(22)));
            tile.setContentDescription(ui.format(name));clickable(tile,v->{format=name;group="";page=name.equals(LibraryHierarchy.IMAGE_DIARIES)?"groups":"clips";query="";selectedID="";render();});add(body,tile,0,14);
        }
    }
    private void renderGroups(){
        body.addView(text(ui.format(LibraryHierarchy.IMAGE_DIARIES),30,true,ink));add(body,eyebrow(ui.text("chooseGroup")),12,22);status(body);
        for(String name:LibraryHierarchy.GROUPS){
            if(count(language,LibraryHierarchy.IMAGE_DIARIES,name)==0)continue;
            LinearLayout tile=row();tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(16),dp(16),dp(16),dp(16));tile.setBackground(shape(card,16,true));
            String icon=name.equals(LibraryHierarchy.GENERAL)?"imagediaries":name.toLowerCase(Locale.ROOT);
            tile.addView(image("format_"+icon),new LinearLayout.LayoutParams(dp(46),dp(46)));
            LinearLayout info=column();info.setPadding(dp(14),0,dp(8),0);info.addView(text(ui.format(name),17,true,ink));add(info,text(ui.count(count(language,LibraryHierarchy.IMAGE_DIARIES,name)),12,false,rust),4,0);
            tile.addView(info,new LinearLayout.LayoutParams(0,-2,1));tile.addView(new LibraryIcon(this,"arrow",rust),new LinearLayout.LayoutParams(dp(22),dp(22)));
            tile.setContentDescription(ui.format(name));clickable(tile,v->{group=name;page="clips";query="";selectedID="";render();});add(body,tile,0,14);
        }
    }
    private void renderClips() {
        body.addView(eyebrow(LibraryStrings.NATIVE[LibraryStrings.index(language)]+" / "+ui.format(format)));
        String title=ui.format(group.isEmpty()?format:group);
        add(body,text(title,28,true,ink),6,4);add(body,text(ui.text("publishedResources",count(language,format,group)),14,false,secondary),0,16);
        searchBox(ui.text("searchFormat",title));status(body);
        results=column();body.addView(results,new LinearLayout.LayoutParams(-1,-2));renderResults();
    }
    private void renderSearch() {
        body.addView(text(ui.text("searchResources"),30,true,ink));spacer(body,18);searchBox(ui.text("searchTopics"));
        LinearLayout filters=column();filters.setPadding(dp(16),dp(12),dp(16),dp(12));filters.setBackground(shape(card,12,false));
        add(filters,eyebrow(ui.text("findResources")),0,10);
        filter(filters,ui.text("language"),searchLanguage.isEmpty()?ui.text("allLanguages"):LibraryStrings.NATIVE[LibraryStrings.index(searchLanguage)],()->languagePicker());
        if(searchLanguage.equals("Spanish")){divider(filters);filter(filters,ui.text("chooseVersion"),searchVersion.isEmpty()?ui.text("allVersions"):ui.format(searchVersion),()->versionPicker());}
        divider(filters);filter(filters,ui.text("format"),searchFormat.isEmpty()?ui.text("allFormats"):ui.format(searchFormat),()->formatPicker());
        if(searchFormat.equals(LibraryHierarchy.IMAGE_DIARIES)){
            divider(filters);filter(filters,ui.text("chooseGroup"),searchGroup.isEmpty()?ui.text("allGroups"):ui.format(searchGroup),()->groupPicker());
        }
        add(body,filters,0,18);status(body);results=column();body.addView(results);renderResults();
    }
    private void filter(LinearLayout parent,String label,String value,Runnable action){
        LinearLayout row=row();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(12),0,dp(12));row.addView(text(label,16,false,ink),new LinearLayout.LayoutParams(0,-2,1));
        TextView selected=text(value+"  ⌄",15,false,rust);row.addView(selected);row.setContentDescription(label+": "+value);clickable(row,v->action.run());parent.addView(row);
    }
    private void languagePicker(){
        String[] items=new String[7];items[0]=ui.text("allLanguages");System.arraycopy(LibraryStrings.NATIVE,0,items,1,6);
        new AlertDialog.Builder(this).setTitle(ui.text("language")).setItems(items,(dialog,index)->{
            searchLanguage=index==0?"":LibraryStrings.LANGUAGES[index-1];searchFormat="";searchGroup="";searchVersion="";
            if(!searchLanguage.isEmpty()){language=searchLanguage;ui.language=language;getPreferences(0).edit().putString("language",language).apply();}
            selectedID="";render();
        }).show();
    }
    private void formatPicker(){
        List<String> formats=availableFormats(searchLanguage);String[] items=new String[formats.size()+1];items[0]=ui.text("allFormats");
        for(int i=0;i<formats.size();i++)items[i+1]=ui.format(formats.get(i));
        new AlertDialog.Builder(this).setTitle(ui.text("format")).setItems(items,(dialog,index)->{searchFormat=index==0?"":formats.get(index-1);searchGroup="";selectedID="";render();}).show();
    }
    private void versionPicker(){
        String[] items={ui.text("allVersions"),ui.format("Latin America"),ui.format("Bolivia")};
        new AlertDialog.Builder(this).setTitle(ui.text("chooseVersion")).setItems(items,(dialog,index)->{searchVersion=index==0?"":LibraryHierarchy.SPANISH_VERSIONS[index-1];searchFormat="";searchGroup="";selectedID="";render();}).show();
    }
    private String activeRegion(){
        if(searchTab)return searchLanguage.equals("Spanish")?searchVersion:"";
        return language.equals("Spanish")&&!page.equals("home")&&!page.equals("versions")?version:"";
    }
    private void groupPicker(){
        String[] items=new String[LibraryHierarchy.GROUPS.length+1];items[0]=ui.text("allGroups");for(int i=0;i<LibraryHierarchy.GROUPS.length;i++)items[i+1]=ui.format(LibraryHierarchy.GROUPS[i]);
        new AlertDialog.Builder(this).setTitle(ui.text("chooseGroup")).setItems(items,(dialog,index)->{searchGroup=index==0?"":LibraryHierarchy.GROUPS[index-1];selectedID="";render();}).show();
    }
    private void searchBox(String hint) {
        LinearLayout box=row();box.setGravity(Gravity.CENTER_VERTICAL);box.setPadding(dp(12),0,dp(8),0);box.setBackground(shape(blend(secondary,card,.10f),12,false));
        box.addView(new LibraryIcon(this,"search",secondary),new LinearLayout.LayoutParams(dp(20),dp(20)));
        EditText field=new EditText(this);field.setSingleLine(true);field.setTextSize(16);field.setTextColor(ink);field.setHintTextColor(secondary);field.setHint(hint);field.setBackgroundColor(Color.TRANSPARENT);field.setPadding(dp(10),dp(12),dp(4),dp(12));field.setText(query);field.setSelectAllOnFocus(false);
        field.setContentDescription(hint);field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        field.setOnEditorActionListener((v,action,event)->{hideKeyboard();return true;});
        box.addView(field,new LinearLayout.LayoutParams(0,dp(48),1));
        View clear=iconButton("close",ui.text("clearSearch"),v->field.setText(""));box.addView(clear,new LinearLayout.LayoutParams(dp(36),dp(44)));
        field.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){query=s.toString();selectedID="";renderResults();}public void afterTextChanged(Editable e){}});
        add(body,box,0,20);
    }
    private List<Catalog.Lesson> filtered() {
        List<Catalog.Lesson> filtered=new ArrayList<>();
        for(Catalog.Lesson item:lessons){
            String lang=searchTab?searchLanguage:language,fmt=searchTab?searchFormat:format;
            String selectedGroup=searchTab?searchGroup:group;
            if((lang.isEmpty()||item.language().equals(lang))&&LibraryHierarchy.matchesRegion(item,activeRegion())&&LibraryHierarchy.contains(item,fmt,selectedGroup)&&Catalog.matches(item,query,searchTab))filtered.add(item);
        }
        return filtered;
    }
    private void renderResults() {
        if(results==null)return;destroyPlayer();results.removeAllViews();visible=filtered();
        add(results,text(ui.text("resources")+" ("+visible.size()+")",13,true,secondary),0,10);
        if(visible.isEmpty()){empty(results,ui.text(lessons.isEmpty()?"unavailable":"noMatches"));return;}
        LinearLayout list=column();list.setBackground(shape(card,12,false));results.addView(list,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<visible.size();i++){
            Catalog.Lesson lesson=visible.get(i);final int index=i;
            LinearLayout item=column();item.setPadding(dp(16),dp(6),dp(16),dp(6));
            LinearLayout title=row();title.setGravity(Gravity.CENTER_VERTICAL);title.setPadding(0,dp(12),0,dp(12));
            TextView name=text(lesson.title(),16,true,ink);name.setLineSpacing(dp(2),1);title.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            LibraryIcon play=new LibraryIcon(this,"play",rust);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(23),dp(23));ip.leftMargin=dp(10);title.addView(play,ip);
            title.setContentDescription(lesson.title());clickable(title,v->{hideKeyboard();selectedID=lesson.id();playlistFinished=false;renderResults();});item.addView(title);
            list.addView(item,new LinearLayout.LayoutParams(-1,-2));
            if(lesson.id().equals(selectedID)){
                ui.language=lesson.language();createPlayer(item,lesson,index);
                LinearLayout controls=row();controls.setGravity(Gravity.CENTER_VERTICAL);controls.setPadding(0,dp(12),0,dp(12));
                position=text(playlistFinished?ui.text("playlistComplete"):ui.text("clipPosition",i+1,visible.size()),12,false,secondary);
                controls.addView(position,new LinearLayout.LayoutParams(0,-2,1));
                TextView next=button(ui.text("nextClip")+"  ▸",v->advance(lesson.id()));next.setEnabled(i+1<visible.size());next.setAlpha(i+1<visible.size()?1:.4f);controls.addView(next);item.addView(controls);
                ui.language=language;
                scroll.post(()->{if(!isFinishing())scroll.smoothScrollTo(0,results.getTop()+item.getTop());});
            }
            if(i<visible.size()-1)divider(list);
        }
    }
    private void advance(String from) {
        if(!selectedID.equals(from)||!foreground)return;
        for(int i=0;i<visible.size();i++)if(visible.get(i).id().equals(from)){
            if(i+1<visible.size()){selectedID=visible.get(i+1).id();playlistFinished=false;renderResults();}
            else{playlistFinished=true;if(position!=null)position.setText(ui.text("playlistComplete"));}
            return;
        }
    }
    private void createPlayer(LinearLayout parent,Catalog.Lesson lesson,int index) {
        boolean youtube=lesson.youtubeID().matches("[A-Za-z0-9_-]{11}");
        if(!youtube&&!Catalog.safeHTTPS(lesson.directURL())){parent.addView(text(ui.text("noVideo"),14,false,secondary));return;}
        WebView web=new WebView(this);player=web;long generation=++playerGeneration;
        web.setBackgroundColor(Color.BLACK);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        int width=getResources().getDisplayMetrics().widthPixels-body.getPaddingLeft()-body.getPaddingRight()-dp(32);
        parent.addView(web,new LinearLayout.LayoutParams(-1,Math.max(dp(200),width*9/16)));
        playbackStatus=text(ui.text("loading"),14,false,secondary);add(parent,playbackStatus,12,8);
        final String videoLanguage=lesson.language();final LibraryStrings strings=new LibraryStrings(this);strings.language=videoLanguage;
        LinearLayout fallback=row();fallback.setGravity(Gravity.CENTER_VERTICAL);
        fallback.addView(button(strings.text("retryVideo"),v->{selectedID=lesson.id();renderResults();}));
        if(youtube){TextView open=button(strings.text("openYouTube"),v->openExternal("https://www.youtube.com/watch?v="+lesson.youtubeID()));LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(-2,-2);op.leftMargin=dp(8);fallback.addView(open,op);}
        fallback.setVisibility(View.GONE);parent.addView(fallback);
        Runnable timeout=()->{if(player==web&&generation==playerGeneration){playbackStatus.setText(strings.text("slowVideo"));fallback.setVisibility(View.VISIBLE);}};
        handler.postDelayed(timeout,25000);
        web.addJavascriptInterface(new Object(){
            private boolean handledEnd=false;
            @JavascriptInterface public void report(String state,int code){handler.post(()->{
                if(player!=web||generation!=playerGeneration)return;
                handler.removeCallbacks(timeout);fallback.setVisibility(View.GONE);playbackStatus.setVisibility(View.VISIBLE);
                switch(state){
                    case "ready":playbackStatus.setText(strings.text("starting"));break;
                    case "playing":handledEnd=false;playbackStatus.setVisibility(View.GONE);break;
                    case "paused":playbackStatus.setVisibility(View.GONE);break;
                    case "ended":if(foreground&&!handledEnd){handledEnd=true;advance(lesson.id());}break;
                    case "blocked":playbackStatus.setText(strings.text("tapPlay"));break;
                    default:playbackStatus.setText(strings.text(state.equals("error")?((code==101||code==150)?"embedBlocked":"youtubeError"):"videoFailed",code));fallback.setVisibility(View.VISIBLE);
                }
            });}
        },"NativePlayback");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){if(request.isForMainFrame()){openExternal(request.getUrl().toString());return true;}return false;}
            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){if(request.isForMainFrame()&&player==web){playbackStatus.setText(strings.text("videoFailed"));fallback.setVisibility(View.VISIBLE);}}
            @Override public void onPageFinished(WebView view,String url){if(!foreground)view.evaluateJavascript("window.playbackActive=false;",null);}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onShowCustomView(View view,CustomViewCallback callback){showFullscreen(view,callback);}
            @Override public void onHideCustomView(){exitFullscreen();}
        });
        String origin="https://"+getPackageName();
        String common="<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'><meta name='referrer' content='strict-origin-when-cross-origin'><style>html,body{margin:0;height:100%;width:100%;background:black}#player,video{width:100%;height:100%}</style></head><body>";
        String report="function report(s,c){NativePlayback.report(s,c||0)};window.playbackActive=true;";
        String html;
        if(youtube) html=common+"<div id='player'></div><script>"+report+"function onYouTubeIframeAPIReady(){window.player=new YT.Player('player',{host:'https://www.youtube-nocookie.com',videoId:'"+lesson.youtubeID()+"',playerVars:{autoplay:0,playsinline:1,controls:1,rel:0,hl:'"+LibraryStrings.CODES[LibraryStrings.index(videoLanguage)]+"',origin:'"+origin+"',widget_referrer:'"+origin+"'},events:{onReady:e=>{report('ready');if(window.playbackActive)e.target.playVideo()},onStateChange:e=>{if(e.data===1)report('playing');else if(e.data===2)report('paused');else if(e.data===0)report('ended')},onAutoplayBlocked:()=>report('blocked'),onError:e=>report('error',e.data)}})}</script><script src='https://www.youtube.com/iframe_api' onerror=\"report('network')\"></script></body></html>";
        else html=common+"<video controls autoplay playsinline src=\""+TextUtils.htmlEncode(lesson.directURL())+"\"></video><script>"+report+"let v=document.querySelector('video');v.onplaying=()=>report('playing');v.onended=()=>report('ended');v.onerror=()=>report('network');v.play().catch(()=>report('blocked'));</script></body></html>";
        web.loadDataWithBaseURL(origin,html,"text/html","UTF-8",null);
    }
    private void showFullscreen(View view,WebChromeClient.CustomViewCallback callback){
        if(fullscreenView!=null){callback.onCustomViewHidden();return;}fullscreenView=view;fullscreenCallback=callback;
        view.setBackgroundColor(Color.BLACK);addContentView(view,new android.view.ViewGroup.LayoutParams(-1,-1));
    }
    private void exitFullscreen(){if(fullscreenView!=null){((ViewGroup)fullscreenView.getParent()).removeView(fullscreenView);fullscreenView=null;if(fullscreenCallback!=null){fullscreenCallback.onCustomViewHidden();fullscreenCallback=null;}}}
    private void destroyPlayer(){
        playerGeneration++;exitFullscreen();
        if(player!=null){player.removeJavascriptInterface("NativePlayback");player.stopLoading();player.loadUrl("about:blank");if(player.getParent() instanceof ViewGroup)((ViewGroup)player.getParent()).removeView(player);player.destroy();player=null;}
    }
    private void refresh(){
        if(loading)return;loading=true;loadFailed=false;if(refreshButton!=null){refreshButton.setEnabled(false);refreshButton.setAlpha(.35f);}
        network.execute(()->{
            List<Catalog.Lesson> data=null;boolean failed=false;
            try{String json=Catalog.fetch();data=Catalog.parse(json);try{Catalog.cache(this,json);}catch(Exception ignored){}}catch(Exception e){failed=true;}
            final List<Catalog.Lesson> fetched=data;final boolean error=failed;
            handler.post(()->{if(isDestroyed())return;loading=false;loadFailed=error;if(fetched!=null){lessons=fetched;cached=false;}else cached=!lessons.isEmpty();
                // Rebuilding an active player would interrupt playback; refresh its data on the next navigation.
                if(player==null)render();else{refreshButton.setEnabled(true);refreshButton.setAlpha(1);}
            });
        });
    }
    private void status(LinearLayout parent){
        if(cached)add(parent,text(ui.text("cached"),13,false,secondary),0,14);
        else if(loadFailed)add(parent,text(ui.text("connectRefresh"),14,false,secondary),0,14);
        else if(loading&&lessons.isEmpty()){ProgressBar progress=new ProgressBar(this);add(parent,progress,0,16);}
    }
    private List<String> availableFormats(String lang){
        Set<String> available=new TreeSet<>();for(Catalog.Lesson x:lessons)if((lang.isEmpty()||x.language().equals(lang))&&LibraryHierarchy.matchesRegion(x,activeRegion()))available.add(LibraryHierarchy.format(x));
        List<String> result=new ArrayList<>();for(String f:LibraryStrings.FORMATS)if(available.remove(f))result.add(f);result.addAll(available);return result;
    }
    private int count(String lang,String fmt){return count(lang,fmt,"");}
    private int count(String lang,String fmt,String selectedGroup){int n=0;for(Catalog.Lesson x:lessons)if(x.language().equals(lang)&&LibraryHierarchy.matchesRegion(x,activeRegion())&&LibraryHierarchy.contains(x,fmt,selectedGroup))n++;return n;}
    private void empty(LinearLayout parent,String message){TextView empty=text(message+"\n\n"+ui.text("refreshOrSearch"),16,false,secondary);empty.setGravity(Gravity.CENTER);empty.setPadding(dp(20),dp(40),dp(20),dp(40));parent.addView(empty);}
    private void openExternal(String value){try{Uri uri=Uri.parse(value);String scheme=uri.getScheme();if(Catalog.safeHTTPS(value)||"mailto".equals(scheme)||"tel".equals(scheme))startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(ActivityNotFoundException ignored){Toast.makeText(this,"No app available to open this link",Toast.LENGTH_SHORT).show();}}
    private void hideKeyboard(){if(getCurrentFocus()!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(getCurrentFocus().getWindowToken(),0);getCurrentFocus().clearFocus();}}
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);return v;}
    private TextView text(String value,int size,boolean bold,int color){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(color);v.setFontFeatureSettings("kern");if(bold)v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));v.setIncludeFontPadding(false);return v;}
    private TextView eyebrow(String value){TextView v=text(value,12,true,rust);v.setLetterSpacing(.06f);return v;}
    private ImageView image(String name){ImageView image=new ImageView(this);int id=getResources().getIdentifier(name,"drawable",getPackageName());if(id==0)id=getResources().getIdentifier("format_global","drawable",getPackageName());image.setImageResource(id);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return image;}
    private GradientDrawable shape(int color,int radius,boolean stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke)d.setStroke(dp(1),border);return d;}
    private void clickable(View view,View.OnClickListener click){view.setOnClickListener(click);view.setFocusable(true);view.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(blend(rust,Color.TRANSPARENT,.16f)),null,shape(Color.WHITE,14,false)));}
    private View iconButton(String kind,String label,View.OnClickListener click){FrameLayout box=new FrameLayout(this);LibraryIcon icon=new LibraryIcon(this,kind,rust);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER);box.addView(icon,lp);box.setContentDescription(label);clickable(box,click);return box;}
    private TextView button(String label,View.OnClickListener click){TextView v=text(label,14,true,rust);v.setGravity(Gravity.CENTER);v.setPadding(dp(12),dp(12),dp(12),dp(12));v.setMinHeight(dp(48));v.setBackground(shape(blend(rust,card,.08f),8,false));clickable(v,click);return v;}
    private void add(LinearLayout parent,View view,int top,int bottom){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);lp.bottomMargin=dp(bottom);parent.addView(view,lp);}
    private void spacer(LinearLayout parent,int height){parent.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    private void divider(LinearLayout parent){View line=new View(this);line.setBackgroundColor(border);parent.addView(line,new LinearLayout.LayoutParams(-1,dp(0.5f)));}
    private int blend(int front,int back,float fraction){return Color.argb(255,Math.round(Color.red(front)*fraction+Color.red(back)*(1-fraction)),Math.round(Color.green(front)*fraction+Color.green(back)*(1-fraction)),Math.round(Color.blue(front)*fraction+Color.blue(back)*(1-fraction)));}
}
