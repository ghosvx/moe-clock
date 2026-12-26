package dev.paralyzed.moe;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;

final class Art {
    static final int INK=0xff30263a, CREAM=0xfffff8f1, PINK=0xffff95b7, LILAC=0xffe5dcff,
        MUTED=0xff786c80, WHITE=0xfffffdfa;
    static int dp(Context c,float d) { return Math.round(c.getResources().getDisplayMetrics().density*d); }
    static GradientDrawable box(Context c,int fill,int radius,float stroke,int border) {
        GradientDrawable shape=new GradientDrawable();
        shape.setCornerRadius(dp(c,radius));
        shape.setColor(fill);
        shape.setStroke(dp(c,stroke),border);
        return shape;
    }
    static Drawable raised(Context c,int color,int radius,int depth) {
        LayerDrawable layers=new LayerDrawable(new Drawable[]{box(c,INK,radius,0,0),box(c,color,radius,1.7f,INK)});
        layers.setLayerInset(0,0,dp(c,depth),0,0);
        layers.setLayerInset(1,0,0,0,dp(c,depth));
        return layers;
    }

    static final String[] HEART={"01100110","12211221","12222221","12222221","01222210","00122100","00011000"};
    static final String[] STAR={"0001000","0012100","0012100","1122211","0012100","0012100","0001000"};
    static final String[] PLUS={"00100","00100","11111","00100","00100"};
    static final String[] SEARCH={"0111000","1000100","1000100","1000100","0111100","0000010","0000001"};
    static final String[] X={"10001","01010","00100","01010","10001"};
    static final String[] SLIDERS={"00110000","11111111","00110000","00000000","00000110","11111111","00000110"};
    static void draw(Canvas c,String[] pixels,float cx,float cy,float size,int color,int outline) {
        Paint p=new Paint();
        int unit=Math.max(1,Math.round(size/pixels[0].length()));
        int x0=Math.round(cx-unit*pixels[0].length()/2f),y0=Math.round(cy-unit*pixels.length/2f);
        for(int i=0;i<pixels.length;i++) for(int k=0;k<pixels[i].length();k++) {
            char ch=pixels[i].charAt(k);
            if(ch=='0') continue;
            p.setColor(ch=='1'?outline:color);
            int x=x0+k*unit,y=y0+i*unit;
            c.drawRect(x,y,x+unit,y+unit,p);
        }
    }
    static final class Glyph extends View {
        String[] pixels;
        int color,outline=INK,size;
        Glyph(Context c,String[] pixels,int size,int color,String label) {
            super(c);
            this.pixels=pixels; this.size=dp(c,size); this.color=color;
            setContentDescription(label);
            setFocusable(true);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            Art.draw(canvas,pixels,getWidth()/2f,getHeight()/2f,size,color,outline);
        }
    }

    static final class Paper extends View {
        Paper(Context c) {super(c);}
        @Override protected void onDraw(Canvas c) {
            float d=getResources().getDisplayMetrics().density,w=getWidth(),h=getHeight();
            Path clip=new Path();
            clip.addRoundRect(2*d,2*d,w-2*d,h-5*d,18*d,18*d,Path.Direction.CW);
            c.clipPath(clip);
            Paint p=new Paint();
            p.setStrokeWidth(d*.65f);
            p.setColor(0x66ffffff);
            for(float x=w/2% (16*d);x<w;x+=16*d)c.drawLine(x,0,x,h,p);
            for(float y=0;y<h;y+=16*d)c.drawLine(0,y,w,y,p);
            Art.draw(c,STAR,w*.115f,h*.47f,21*d,0xffffdd67,INK);
            Art.draw(c,STAR,w*.89f,h*.32f,16*d,0xffffdd67,INK);
            Art.draw(c,STAR,w*.93f,h*.53f,10*d,WHITE,0xff8875af);
            Art.draw(c,STAR,w*.065f,h*.64f,9*d,WHITE,0xff8875af);
        }
    }
}
