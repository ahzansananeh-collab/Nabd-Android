package com.quick.applock;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

public class PatternView extends View {
    public interface Listener { void onPatternComplete(String value); }
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final boolean[] selected=new boolean[9];
    private final List<Integer> points=new ArrayList<>();
    private Listener listener;
    private float radius,spacing,startX,startY;
    private boolean tracking;
    public PatternView(Context c){super(c);init();}
    public PatternView(Context c,AttributeSet a){super(c,a);init();}
    private void init(){setLayerType(View.LAYER_TYPE_SOFTWARE,null);setFocusable(true);}
    public void setListener(Listener l){listener=l;}
    public void reset(){
        points.clear(); for(int i=0;i<9;i++)selected[i]=false;
        path.reset(); tracking=false; invalidate();
    }
    private float cx(int i){return startX+(i%3)*spacing;}
    private float cy(int i){return startY+(i/3)*spacing;}
    @Override protected void onMeasure(int w,int h){
        int size=Math.min(MeasureSpec.getSize(w),MeasureSpec.getSize(h));
        if(size<=0)size=300;
        setMeasuredDimension(size,size); radius=size*.045f; spacing=size*.30f;
        startX=size*.20f; startY=size*.20f;
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(Math.max(5f,getWidth()*.012f));
        paint.setColor(0xFF138E87); paint.setStrokeCap(Paint.Cap.ROUND); c.drawPath(path,paint);
        for(int i=0;i<9;i++){
            paint.setStyle(Paint.Style.FILL); paint.setColor(selected[i]?0xFF138E87:0xFFB7C4CE);
            c.drawCircle(cx(i),cy(i),radius,paint);
            if(selected[i]){paint.setColor(0xFFDAF4F1);c.drawCircle(cx(i),cy(i),radius*.38f,paint);}
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX(),y=e.getY();
        if(e.getAction()==MotionEvent.ACTION_DOWN){reset();tracking=true;addNearest(x,y);return true;}
        if(e.getAction()==MotionEvent.ACTION_MOVE&&tracking){addNearest(x,y);invalidate();return true;}
        if(e.getAction()==MotionEvent.ACTION_UP&&tracking){
            addNearest(x,y);tracking=false;StringBuilder b=new StringBuilder();
            for(int p:points)b.append(p);
            if(listener!=null&&points.size()>=4)listener.onPatternComplete(b.toString());
            invalidate();return true;
        }
        return true;
    }
    private void addNearest(float x,float y){
        int nearest=-1;float best=radius*2.5f;
        for(int i=0;i<9;i++){
            float dx=x-cx(i),dy=y-cy(i),d=(float)Math.sqrt(dx*dx+dy*dy);
            if(!selected[i]&&d<best){best=d;nearest=i;}
        }
        if(nearest<0)return;
        selected[nearest]=true;points.add(nearest);
        if(points.size()==1)path.moveTo(cx(nearest),cy(nearest));else path.lineTo(cx(nearest),cy(nearest));
    }
}
