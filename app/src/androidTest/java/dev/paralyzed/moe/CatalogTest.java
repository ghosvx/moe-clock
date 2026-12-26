package dev.paralyzed.moe;

import android.app.*;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import java.io.File;
import java.io.FileOutputStream;

/** Device smoke test and offline contact sheet, using the same code as the launcher. */
public final class CatalogTest extends Instrumentation {
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments);start(); }
    @Override public void onStart() {
        Bundle report=new Bundle();
        try {
            Context c=getTargetContext();
            int cols=4, rows=(Engine.THEMES.length+cols-1)/cols;
            Bitmap sheet=Bitmap.createBitmap(1600,rows*256+166,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(sheet);
            canvas.drawColor(Art.CREAM);
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(58);paint.setColor(Art.INK);
            canvas.drawText("Moe Clock",40,92,paint);
            paint.setTextSize(31);paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(c.getString(R.string.all_themes)+"   /   "+Engine.THEMES.length+"      •      12:34",1554,86,paint);
            for(int i=0;i<Engine.THEMES.length;i++) {
                String key=Engine.THEMES[i][0];
                Engine.Options options=new Engine.Options(key);
                for(int d=0;d<10;d++){
                    Bitmap digit=ClockWidget.render(c,options,String.valueOf(d));
                    int ink=0;
                    for(int y=0;y<digit.getHeight();y++) for(int x=0;x<digit.getWidth();x++)
                        if(Color.alpha(digit.getPixel(x,y))>10)ink++;
                    if(ink<10)throw new AssertionError(key+" empty digit "+d);
                }
                runOnMainSync(()->{
                    FrameLayout parent=new FrameLayout(c);
                    View v=ClockWidget.views(c,0,options).apply(c,parent);
                    for(int h:new int[]{112,350,650}){
                        v.measure(View.MeasureSpec.makeMeasureSpec(600,View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                        v.layout(0,0,600,h);
                        if(v.findViewById(R.id.bitmap).getHeight()<1)throw new AssertionError(key+" not visible");
                    }
                });
                int x=32+388*(i%cols),y=130+256*(i/cols);
                paint.setColor(Art.WHITE);paint.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(x,y,x+370,y+238,30,30,paint);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);paint.setColor(0xffdacdd5);
                canvas.drawRoundRect(x,y,x+370,y+238,30,30,paint);
                paint.setStyle(Paint.Style.FILL);
                Bitmap time=ClockWidget.render(c,options,"12:34");
                float ratio=Math.min(330f/time.getWidth(),156f/time.getHeight());
                float w=time.getWidth()*ratio/2,h=time.getHeight()*ratio/2;
                canvas.drawBitmap(time,null,new RectF(x+185-w,y+96-h,x+185+w,y+96+h),paint);
                paint.setTextSize(24);paint.setColor(Art.INK);paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(Engine.THEMES[i][1],x+185,y+211,paint);
            }
            File out=new File(c.getExternalFilesDir(null),"themes.png");
            try(FileOutputStream stream=new FileOutputStream(out)){
                sheet.compress(Bitmap.CompressFormat.PNG,100,stream);
            }
            report.putString("catalog",Engine.THEMES.length+" themes passed: "+out);
            finish(Activity.RESULT_OK,report);
        } catch(Throwable t) {
            report.putString("error",android.util.Log.getStackTraceString(t));
            finish(Activity.RESULT_CANCELED,report);
        }
    }
}
