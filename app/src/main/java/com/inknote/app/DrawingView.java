package com.inknote.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/** Pressure-aware stylus canvas. Touch input is intentionally ignored to reduce palm marks. */
public class DrawingView extends View {
    enum Tool { PEN, PENCIL, HIGHLIGHTER, ERASER }
    static class Sample { float x,y,p; Sample(float x,float y,float p){this.x=x;this.y=y;this.p=p;} }
    static class Stroke {
        int color; float baseWidth; Tool tool; ArrayList<Sample> samples = new ArrayList<>();
        Stroke(int c,float w,Tool t){color=c;baseWidth=w;tool=t;}
    }
    private final ArrayList<Stroke> strokes = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private Stroke active;
    private Tool tool = Tool.PEN;
    private int color = Color.BLACK;
    private float width = 3.2f;

    public DrawingView(Context context) { super(context); setLayerType(View.LAYER_TYPE_HARDWARE, null); }
    public void setTool(Tool t){ tool=t; }
    public void setColor(int c){ color=c; invalidate(); }
    public void changeWidth(float d){ width=Math.max(0.8f,Math.min(12f,width+d)); }
    public void undo(){ if(!strokes.isEmpty()){strokes.remove(strokes.size()-1); invalidate(); saveNow();} }
    public void clearPage(){strokes.clear();active=null;invalidate();saveNow();}

    @Override public boolean onTouchEvent(MotionEvent e) {
        int action=e.getActionMasked(); int index=e.getActionIndex();
        int type=e.getToolType(index);
        // Ignore fingers and palms. Only digitizer stylus/eraser input creates ink.
        if(type != MotionEvent.TOOL_TYPE_STYLUS && type != MotionEvent.TOOL_TYPE_ERASER) return true;
        float x=e.getX(index), y=e.getY(index);
        float pressure=Math.max(0.08f, Math.min(1f, e.getPressure(index)));
        if(action==MotionEvent.ACTION_DOWN || action==MotionEvent.ACTION_POINTER_DOWN){
            Tool chosen = type==MotionEvent.TOOL_TYPE_ERASER ? Tool.ERASER : tool;
            int strokeColor = chosen==Tool.ERASER ? Color.WHITE : color;
            active=new Stroke(strokeColor,width,chosen); active.samples.add(new Sample(x,y,pressure)); strokes.add(active); invalidate(); return true;
        }
        if(action==MotionEvent.ACTION_MOVE && active!=null){
            for(int i=0;i<e.getHistorySize();i++){
                float hp=Math.max(.08f,Math.min(1f,e.getHistoricalPressure(index,i)));
                active.samples.add(new Sample(e.getHistoricalX(index,i),e.getHistoricalY(index,i),hp));
            }
            active.samples.add(new Sample(x,y,pressure)); invalidate(); return true;
        }
        if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_POINTER_UP || action==MotionEvent.ACTION_CANCEL){
            active=null; invalidate(); saveNow(); return true;
        }
        return true;
    }

    @Override protected void onDraw(Canvas c){
        super.onDraw(c); c.drawColor(Color.WHITE);
        paint.setColor(Color.rgb(232,237,246)); paint.setStrokeWidth(1f); paint.setStyle(Paint.Style.STROKE);
        float step= getResources().getDisplayMetrics().density * 30f;
        for(float y=step;y<getHeight();y+=step)c.drawLine(0,y,getWidth(),y,paint);
        paint.setColor(Color.rgb(247,220,220)); c.drawLine(42,0,42,getHeight(),paint);
        for(Stroke s:strokes) drawStroke(c,s);
    }
    private void drawStroke(Canvas c, Stroke s){
        if(s.samples.isEmpty())return;
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(s.color); paint.setAlpha(s.tool==Tool.HIGHLIGHTER?95:255);
        if(s.tool==Tool.PENCIL) paint.setAlpha(190);
        if(s.samples.size()==1){ Sample a=s.samples.get(0); paint.setStyle(Paint.Style.FILL); paint.setAlpha(s.tool==Tool.HIGHLIGHTER?95:220); c.drawCircle(a.x,a.y,Math.max(1f,s.baseWidth*pressureScale(a.p,s.tool))/2f,paint); return; }
        for(int i=1;i<s.samples.size();i++){
            Sample a=s.samples.get(i-1), b=s.samples.get(i);
            float p=(a.p+b.p)*.5f;
            paint.setStrokeWidth(s.baseWidth*pressureScale(p,s.tool));
            c.drawLine(a.x,a.y,b.x,b.y,paint);
        }
        paint.setStyle(Paint.Style.FILL); Sample last=s.samples.get(s.samples.size()-1);
        paint.setAlpha(s.tool==Tool.HIGHLIGHTER?95:(s.tool==Tool.PENCIL?190:255));
        c.drawCircle(last.x,last.y,Math.max(1f,s.baseWidth*pressureScale(last.p,s.tool))/2f,paint);
    }
    private float pressureScale(float p,Tool t){
        if(t==Tool.HIGHLIGHTER)return 2.7f;
        if(t==Tool.ERASER)return 4.5f;
        if(t==Tool.PENCIL)return .45f + p*1.15f;
        return .35f + p*1.65f;
    }

    public void saveNow(){
        try{
            JSONArray all=new JSONArray();
            for(Stroke s:strokes){JSONObject o=new JSONObject();o.put("color",s.color);o.put("width",s.baseWidth);o.put("tool",s.tool.name());JSONArray pts=new JSONArray();
                for(Sample p:s.samples){JSONArray a=new JSONArray();a.put(p.x);a.put(p.y);a.put(p.p);pts.put(a);}o.put("points",pts);all.put(o);}
            File f=new File(getContext().getFilesDir(),"inknote-page.json");
            try(FileOutputStream out=new FileOutputStream(f)){out.write(all.toString().getBytes(StandardCharsets.UTF_8));}
        }catch(Exception ignored){}
    }
    public void loadSaved(){
        File f=new File(getContext().getFilesDir(),"inknote-page.json"); if(!f.exists())return;
        try(FileInputStream in=new FileInputStream(f)){
            byte[] bytes=new byte[(int)f.length()]; int n=in.read(bytes); JSONArray all=new JSONArray(new String(bytes,0,Math.max(0,n),StandardCharsets.UTF_8));
            strokes.clear(); for(int i=0;i<all.length();i++){JSONObject o=all.getJSONObject(i);Stroke s=new Stroke(o.getInt("color"),(float)o.getDouble("width"),Tool.valueOf(o.getString("tool")));JSONArray pts=o.getJSONArray("points");
                for(int j=0;j<pts.length();j++){JSONArray a=pts.getJSONArray(j);s.samples.add(new Sample((float)a.getDouble(0),(float)a.getDouble(1),(float)a.getDouble(2)));}strokes.add(s);}
            invalidate();
        }catch(Exception ignored){}
    }
}
