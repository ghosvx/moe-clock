package dev.paralyzed.moe;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

import static android.appwidget.AppWidgetManager.*;
import static android.view.ViewGroup.LayoutParams.*;
import static dev.paralyzed.moe.Art.*;

public final class MainActivity extends Activity {
    private Engine.Options options;
    private int widgetId,category;
    private boolean edit,wide,small;
    private boolean overrideLabel;
    private FrameLayout sample;
    private TextView title,count,empty;
    private EditText search;
    private GridView grid;
    private Gallery gallery;
    private final Set<String> favorites=new HashSet<>();
    private final List<TextView> filters=new ArrayList<>();
    private Glyph favoriteFilter,searchButton;
    private TextClock currentTime;
    private int[] matches={};

    int dp(float value){ return Art.dp(this,value); }
    LinearLayout row(boolean vertical){
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        return box;
    }
    LinearLayout.LayoutParams lp(int w,int h,float weight){
        return new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);
    }
    TextView text(String value,int size,boolean bold){
        TextView v=new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(INK);
        v.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setSingleLine(); v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }
    void pad(View v,int x,int y){ v.setPadding(dp(x),dp(y),dp(x),dp(y)); }
    void click(View v,Runnable action) {
        v.setClickable(true); v.setFocusable(true);
        TypedValue tv=new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground,tv,true);
        v.setForeground(getDrawable(tv.resourceId));
        v.setOnClickListener(ignored->action.run());
    }
    @Override protected void attachBaseContext(Context context) {
        super.attachBaseContext(Languages.localized(context));
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        setResult(RESULT_CANCELED);
        widgetId=getIntent().getIntExtra(EXTRA_APPWIDGET_ID,INVALID_APPWIDGET_ID);
        SharedPreferences prefs=Engine.prefs(this);
        edit=prefs.contains("clock"+widgetId);
        String saved=prefs.getString("clock"+widgetId,prefs.getString("last",""));
        options=new Engine.Options(state==null?saved:state.getString("options",saved));
        overrideLabel=state==null ? edit : state.getBoolean("overrideLabel");
        favorites.addAll(prefs.getStringSet("favorites",Collections.emptySet()));
        Configuration device=getResources().getConfiguration();
        wide=device.screenWidthDp>=640 && device.screenWidthDp>device.screenHeightDp;
        small=device.screenHeightDp<700;
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        LinearLayout root=row(!wide);
        root.setGravity(Gravity.TOP);
        root.setBackgroundColor(CREAM);
        pad(root,16,0);
        if(Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,insets)->{
            Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(dp(16)+i.left,i.top,dp(16)+i.right,i.bottom);
            return WindowInsets.CONSUMED;
        });
        LinearLayout left=row(true),right=row(true);
        root.addView(left,wide?lp(0,MATCH_PARENT,1):lp(MATCH_PARENT,WRAP_CONTENT,0));
        root.addView(right,wide?lp(0,MATCH_PARENT,1.18f):lp(MATCH_PARENT,0,1));
        if(wide)left.setPadding(0,0,dp(16),0);
        header(left);
        preview(left,device.screenHeightDp);
        catalog(right);
        LinearLayout action=row(false);
        action.setGravity(Gravity.CENTER);
        action.setBackground(raised(this,PINK,17,4));
        action.setPadding(0,0,0,dp(4));
        if(!edit) action.addView(new Glyph(this,PLUS,16,INK,null),lp(28,42,0));
        TextView caption=text(edit?getString(R.string.save_changes):widgetId==0?getString(R.string.add_widget):getString(R.string.create_widget),17,true);
        caption.setGravity(Gravity.CENTER);
        action.addView(caption,lp(WRAP_CONTENT,MATCH_PARENT,0));
        click(action,this::submit);
        LinearLayout.LayoutParams bottom=lp(MATCH_PARENT,small?54:60,0);
        bottom.setMargins(0,dp(10),0,dp(12));
        (wide?left:root).addView(action,bottom);
        setContentView(root);
        updatePreview();
        if(state!=null) {
            category=state.getInt("filter");
            if(state.getBoolean("search")) {
                toggleSearch();
                search.setText(state.getString("query",""));
            }
        }
        refresh(true);
        if(state!=null)grid.setSelection(state.getInt("scroll"));
    }
    @Override protected void onStart() {
        super.onStart();
        AppWidgetManager mgr=getInstance(this);
        int[] ids=mgr.getAppWidgetIds(new ComponentName(this,ClockWidget.class));
        if(ids.length>0)new ClockWidget().onUpdate(this,mgr,ids);
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        b.putString("options",options.encode());
        b.putBoolean("overrideLabel",overrideLabel);
        b.putInt("filter",category); b.putInt("scroll",grid.getFirstVisiblePosition());
        b.putString("query",search.getText().toString());
        b.putBoolean("search",search.getVisibility()==View.VISIBLE);
    }
    void header(LinearLayout parent) {
        LinearLayout bar=row(false);
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.icon);
        logo.setBackground(box(this,PINK,11,0,0));
        logo.setClipToOutline(true);
        bar.addView(logo,lp(34,34,0));
        TextView brand=text("Moe Clock",getResources().getConfiguration().screenWidthDp<360?19:24,true);
        brand.setLetterSpacing(-.035f);
        pad(brand,10,0);
        bar.addView(brand,lp(0,MATCH_PARENT,1));
        TextView language=text(Languages.badge(this)+" ▾",14,true);
        language.setContentDescription(getString(R.string.language));
        language.setGravity(Gravity.CENTER);
        language.setBackground(box(this,WHITE,14,1.4f,INK));
        LinearLayout.LayoutParams languageSize=lp(58,40,0);
        languageSize.rightMargin=dp(8);
        bar.addView(language,languageSize);
        click(language,()->Languages.show(this));
        favoriteFilter=new Glyph(this,HEART,20,WHITE,getString(R.string.favorites));
        favoriteFilter.setBackground(box(this,WHITE,14,1.4f,INK));
        bar.addView(favoriteFilter,lp(42,40,0));
        click(favoriteFilter,()->{category=category==4?0:4;refresh(true);});
        parent.addView(bar,lp(MATCH_PARENT,small?56:68,0));
    }
    void preview(LinearLayout parent,int height) {
        FrameLayout card=new FrameLayout(this);
        card.setBackground(raised(this,LILAC,20,3));
        card.addView(new Paper(this),new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT));
        LinearLayout contents=row(true);
        contents.setPadding(dp(12),dp(6),dp(12),dp(9));
        LinearLayout top=row(false);
        View light=new View(this);
        light.setBackground(box(this,0xff75e6b4,9,1.2f,INK));
        top.addView(light,lp(10,10,0));
        TextView live=text(getString(R.string.now),13,true);
        pad(live,6,0);top.addView(live);
        TextClock time=currentTime=new TextClock(this);
        time.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);time.setTextSize(14);time.setTextColor(INK);
        top.addView(time);
        contents.addView(top,lp(MATCH_PARENT,26,0));
        sample=new FrameLayout(this);
        contents.addView(sample,lp(MATCH_PARENT,0,1));
        LinearLayout footer=row(false);
        title=text("",18,true);
        footer.addView(title,lp(0,MATCH_PARENT,1));
        LinearLayout settings=row(false);
        settings.setGravity(Gravity.CENTER);
        settings.setBackground(box(this,WHITE,12,1.3f,INK));
        settings.addView(new Glyph(this,SLIDERS,17,INK,null),lp(22,28,0));
        TextView tune=text(getString(R.string.customize),13,true);
        tune.setPadding(dp(4),0,0,0);
        settings.addView(tune);
        pad(settings,10,0);
        click(settings,this::settings);
        footer.addView(settings,lp(WRAP_CONTENT,34,0));
        contents.addView(footer,lp(MATCH_PARENT,40,0));
        card.addView(contents);
        parent.addView(card,wide?lp(MATCH_PARENT,0,1):lp(MATCH_PARENT,Math.min(268,Math.max(144,(int)(height*.272f))),0));
    }
    void updatePreview() {
        currentTime.setFormat12Hour(options.format());currentTime.setFormat24Hour(options.format());
        title.setText(Engine.name(options.key));
        sample.removeAllViews();
        View v=getLayoutInflater().inflate(Engine.resource(this,options.key,"layout"),sample,false);
        v.setBackgroundResource(ClockWidget.PANELS[options.bg]);
        for(int id:new int[]{R.id.picture,R.id.readout}){
            TextClock clock=v.findViewById(id);
            clock.setFormat12Hour(options.format());
            clock.setFormat24Hour(options.format());
        }
        v.findViewById(R.id.readout).setVisibility(options.label?View.VISIBLE:View.GONE);
        sample.addView(v,new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT));
    }
    void catalog(LinearLayout parent) {
        LinearLayout line=row(false);
        TextView heading=text(getString(R.string.themes),22,true);
        line.addView(heading);
        count=text("",13,true);
        count.setGravity(Gravity.CENTER);
        count.setBackground(box(this,0xffffdeea,12,0,0));
        LinearLayout.LayoutParams n=lp(38,25,0);n.leftMargin=dp(9);
        line.addView(count,n);
        line.addView(new View(this),lp(0,1,1));
        searchButton=new Glyph(this,SEARCH,20,INK,getString(R.string.search));
        click(searchButton,this::toggleSearch);
        line.addView(searchButton,lp(44,44,0));
        parent.addView(line,lp(MATCH_PARENT,small?46:56,0));
        search=new EditText(this);
        search.setHint(getString(R.string.search_hint));search.setSingleLine();
        search.setTextSize(16);search.setTextColor(INK);
        search.setBackground(box(this,WHITE,12,1.3f,INK));
        pad(search,12,0);search.setVisibility(View.GONE);
        search.addTextChangedListener(new TextWatcher() {
            public void onTextChanged(CharSequence s,int start,int before,int count){refresh(true);}
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void afterTextChanged(Editable value){}
        });
        parent.addView(search,lp(MATCH_PARENT,43,0));
        HorizontalScrollView scroller=new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        LinearLayout chips=row(false);
        for(String label:new String[]{getString(R.string.all),getString(R.string.characters),getString(R.string.objects),getString(R.string.digits)}) {
            int index=filters.size();
            TextView chip=text(label,13,true);
            chip.setGravity(Gravity.CENTER);
            pad(chip,11,0);
            click(chip,()->{category=index;refresh(true);});
            LinearLayout.LayoutParams params=lp(WRAP_CONTENT,34,0);
            if(index!=0)params.leftMargin=dp(6);
            chips.addView(chip,params);filters.add(chip);
        }
        scroller.addView(chips);
        LinearLayout.LayoutParams margin=lp(MATCH_PARENT,36,0);
        margin.setMargins(0,dp(2),0,dp(12));parent.addView(scroller,margin);
        FrameLayout holder=new FrameLayout(this);
        grid=new GridView(this);
        grid.setNumColumns(getResources().getConfiguration().screenWidthDp>=600&&!wide?3:2);
        grid.setHorizontalSpacing(dp(11));grid.setVerticalSpacing(dp(11));
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));grid.setVerticalScrollBarEnabled(false);
        gallery=new Gallery();grid.setAdapter(gallery);
        holder.addView(grid);
        empty=text("",15,false);
        empty.setSingleLine(false);empty.setGravity(Gravity.CENTER);
        empty.setTextColor(MUTED);holder.addView(empty);
        grid.setEmptyView(empty);
        parent.addView(holder,lp(MATCH_PARENT,0,1));
    }
    void toggleSearch(){
        boolean show=search.getVisibility()!=View.VISIBLE;
        searchButton.pixels=show?X:SEARCH;searchButton.invalidate();
        searchButton.setContentDescription(getString(show?R.string.close_search:R.string.search));
        search.setVisibility(show?View.VISIBLE:View.GONE);
        InputMethodManager ime=getSystemService(InputMethodManager.class);
        if(show) {
            search.requestFocus();
            search.post(()->ime.showSoftInput(search,InputMethodManager.SHOW_IMPLICIT));
        } else {
            search.setText("");
            ime.hideSoftInputFromWindow(search.getWindowToken(),0);
        }
    }
    void refresh(boolean reset) {
        matches=Engine.select(category,search.getText().toString(),String.join(",",favorites));
        count.setText(String.valueOf(matches.length));
        favoriteFilter.color=category==4?PINK:WHITE;favoriteFilter.invalidate();
        favoriteFilter.setSelected(category==4);
        empty.setText(category==4 && favorites.isEmpty()?getString(R.string.empty_favorites):getString(R.string.no_results));
        for(int i=0;i<filters.size();i++){
            TextView chip=filters.get(i);
            chip.setSelected(category==i);
            chip.setTextColor(category==i?WHITE:INK);
            chip.setBackground(box(this,category==i?INK:WHITE,18,1.2f,category==i?INK:0xffd9cfd3));
        }
        gallery.notifyDataSetChanged();
        if(reset)grid.setSelection(0);
    }

    final class Gallery extends BaseAdapter {
        public int getCount(){return matches.length;}
        public Object getItem(int p){return Engine.THEMES[matches[p]];}
        public long getItemId(int p){return matches[p];}
        public View getView(int pos,View recycled,ViewGroup parent) {
            String[] data=(String[])getItem(pos);
            String key=data[0],name=data[1];
            boolean active=options.key.equals(key),liked=favorites.contains(key);
            LinearLayout card=row(true);
            card.setLayoutParams(new AbsListView.LayoutParams(MATCH_PARENT,dp(small?123:145)));
            card.setBackground(box(MainActivity.this,active?0xffffdfeb:WHITE,16,
                active?2:1.2f,active?INK:0xffdfd3d8));
            card.setSelected(active);
            card.setPadding(dp(10),dp(9),dp(6),dp(2));
            View art=getLayoutInflater().inflate(Engine.resource(MainActivity.this,key,"layout"),card,false);
            card.addView(art,lp(MATCH_PARENT,0,1));
            TextClock picture=art.findViewById(R.id.picture);
            picture.setFormat12Hour(options.format());picture.setFormat24Hour(options.format());
            LinearLayout line=row(false);
            TextView label=text(name,14,true);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP,name.length()>14?12:14);
            line.addView(label,lp(0,MATCH_PARENT,1));
            Glyph heart=new Glyph(MainActivity.this,HEART,17,liked?PINK:Color.TRANSPARENT,
                getString(liked?R.string.favorite_remove:R.string.favorite_add,name));
            heart.outline=liked?INK:MUTED;
            click(heart,()->{
                if(!favorites.remove(key))favorites.add(key);
                Engine.prefs(MainActivity.this).edit().putStringSet("favorites",new HashSet<>(favorites)).apply();
                refresh(false);
            });
            line.addView(heart,lp(40,40,0));
            card.addView(line,lp(MATCH_PARENT,40,0));
            click(card,()->{
                if(!active) {
                    boolean labelBeforeChange=options.label;
                    options=new Engine.Options(key+"|"+options.bg+"|"+(options.twelve?12:24));
                    if(overrideLabel)options.label=labelBeforeChange;
                    updatePreview();refresh(false);
                }
                getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(),0);
            });
            return card;
        }
    }

    void settings(){
        Engine.Options original=new Engine.Options(options.encode());
        LinearLayout body=row(true);pad(body,18,16);
        body.addView(text(getString(R.string.clock_settings),21,true),lp(MATCH_PARENT,40,0));
        body.addView(text(getString(R.string.background),15,true),lp(MATCH_PARENT,38,0));
        String[] labels={getString(R.string.transparent),getString(R.string.cream),getString(R.string.pink),getString(R.string.night)};
        RadioGroup radios=new RadioGroup(this);
        for(int i=0;i<labels.length;i++) {
            RadioButton option=new RadioButton(this);
            option.setText(labels[i]);option.setId(View.generateViewId());
            radios.addView(option,lp(MATCH_PARENT,40,0));
            option.setChecked(i==options.bg);
        }
        radios.setOnCheckedChangeListener((g,id)->{
            options.bg=g.indexOfChild(g.findViewById(id));updatePreview();
        });
        body.addView(radios);
        Switch twelve=new Switch(this);twelve.setText(getString(R.string.twelve_hour));
        twelve.setChecked(options.twelve);
        twelve.setOnCheckedChangeListener((v,on)->{options.twelve=on;updatePreview();refresh(false);});
        body.addView(twelve,lp(MATCH_PARENT,50,0));
        Switch label=new Switch(this);label.setText(getString(R.string.show_readout));
        label.setChecked(options.label);
        label.setOnCheckedChangeListener((v,on)->{options.label=on;updatePreview();});
        body.addView(label,lp(MATCH_PARENT,50,0));
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        Runnable restore=()->{options=original;updatePreview();refresh(false);};
        AlertDialog dialog=new AlertDialog.Builder(this).setView(scroll)
            .setNegativeButton(getString(R.string.cancel),(d,i)->restore.run())
            .setOnCancelListener(d->restore.run())
            .setPositiveButton(getString(R.string.done),(dialogInterface,which)->{
                if(options.label!=original.label)overrideLabel=true;
            }).create();
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(box(this,CREAM,24,1.5f,INK));
        dialog.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(36),dp(420)),WRAP_CONTENT);
    }

    void submit(){
        String data=options.encode();
        Engine.prefs(this).edit().putString("last",data).apply();
        if(widgetId!=INVALID_APPWIDGET_ID) {
            ClockWidget.save(this,widgetId,data);
            setResult(RESULT_OK,new Intent().putExtra(EXTRA_APPWIDGET_ID,widgetId));
            finish();return;
        }
        AppWidgetManager mgr=getInstance(this);
        if(mgr.isRequestPinAppWidgetSupported()){
            ComponentName provider=new ComponentName(this,ClockWidget.class);
            Intent result=new Intent(this,PinResult.class).putExtra("options",data);
            int flags=PendingIntent.FLAG_ONE_SHOT|PendingIntent.FLAG_UPDATE_CURRENT;
            if(Build.VERSION.SDK_INT>=31) flags|=PendingIntent.FLAG_MUTABLE;
            PendingIntent callback=PendingIntent.getBroadcast(this,(int)SystemClock.elapsedRealtime(),result,flags);
            Bundle extras=new Bundle();
            extras.putParcelable(EXTRA_APPWIDGET_PREVIEW,ClockWidget.views(this,0,options));
            try {
                if(mgr.requestPinAppWidget(provider,extras,callback))return;
            } catch(IllegalStateException ignored){}
        }
        new AlertDialog.Builder(this).setTitle(getString(R.string.manual_title))
            .setMessage(getString(R.string.manual_body))
            .setPositiveButton(getString(R.string.understood),null).show();
    }
}
