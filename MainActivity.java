package com.example.snakephoto;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    GameView game;
    static final int PICK = 7;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(18,24,31));
        TextView title = new TextView(this);
        title.setText("ЗМЕЙКА · ТВОЯ ГОЛОВА");
        title.setTextColor(Color.WHITE); title.setTextSize(19);
        title.setGravity(Gravity.CENTER); title.setPadding(8,18,8,12);
        root.addView(title, new LinearLayout.LayoutParams(-1,-2));
        game = new GameView();
        root.addView(game, new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER); controls.setPadding(8,10,8,16);
        Button photo = new Button(this); photo.setText("Выбрать изображение");
        photo.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*"); startActivityForResult(i, PICK);
        });
        Button restart = new Button(this); restart.setText("Заново");
        restart.setOnClickListener(v -> game.reset());
        controls.addView(photo); controls.addView(restart);
        root.addView(controls);
        setContentView(root);
    }
    @Override protected void onActivityResult(int r,int c,Intent d) {
        super.onActivityResult(r,c,d);
        if(r==PICK && c==RESULT_OK && d!=null && d.getData()!=null) {
            try { game.setHead(BitmapFactory.decodeStream(getContentResolver().openInputStream(d.getData()))); }
            catch(Exception ignored) {}
        }
    }

    class GameView extends View {
        final int cols=18, rows=28;
        ArrayList<Point> snake = new ArrayList<>();
        Point food = new Point(9,9);
        int dx=1,dy=0, score=0, tick=0;
        long last=0; boolean dead=false;
        Bitmap head;
        Paint p=new Paint(3);
        Random random=new Random();
        float downX,downY;
        GameView(){super(MainActivity.this); reset(); postInvalidate();}
        void setHead(Bitmap b){ if(b!=null){head=b; invalidate();} }
        void reset(){
            snake.clear(); for(int i=0;i<5;i++) snake.add(new Point(7-i,14));
            dx=1;dy=0;score=0;dead=false;placeFood(); invalidate();
        }
        void placeFood(){ food=new Point(random.nextInt(cols),random.nextInt(rows)); }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float cell=Math.min(getWidth()/(float)cols,getHeight()/(float)rows);
            float ox=(getWidth()-cell*cols)/2, oy=(getHeight()-cell*rows)/2;
            c.drawColor(Color.rgb(18,24,31));
            p.setColor(Color.rgb(30,42,51)); p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(ox,oy,ox+cell*cols,oy+cell*rows,18,18,p);
            p.setColor(Color.rgb(43,58,67)); p.setStrokeWidth(1);
            for(int x=1;x<cols;x++) c.drawLine(ox+x*cell,oy,ox+x*cell,oy+rows*cell,p);
            for(int y=1;y<rows;y++) c.drawLine(ox,oy+y*cell,ox+cols*cell,oy+y*cell,p);
            // Food pulses to make the eating target easy to see.
            float pulse=1f+(float)Math.sin(tick*.18f)*.12f;
            float fx=ox+(food.x+.5f)*cell, fy=oy+(food.y+.5f)*cell;
            p.setColor(Color.rgb(255,190,55));
            c.drawCircle(fx,fy,cell*.27f*pulse,p);
            p.setColor(Color.WHITE); c.drawCircle(fx-cell*.07f,fy-cell*.08f,cell*.055f,p);
            for(int i=snake.size()-1;i>=1;i--){
                Point a=snake.get(i);
                p.setColor(i%2==0?Color.rgb(45,190,135):Color.rgb(35,155,115));
                c.drawRoundRect(ox+a.x*cell+2,oy+a.y*cell+2,ox+(a.x+1)*cell-2,oy+(a.y+1)*cell-2,cell*.28f,cell*.28f,p);
            }
            Point h=snake.get(0);
            RectF dst=new RectF(ox+h.x*cell+1,oy+h.y*cell+1,ox+(h.x+1)*cell-1,oy+(h.y+1)*cell-1);
            if(head!=null){
                p.setColor(Color.WHITE);
                c.save(); Path clip=new Path(); clip.addRoundRect(dst,cell*.32f,cell*.32f,Path.Direction.CW); c.clipPath(clip);
                c.drawBitmap(head,null,dst,p); c.restore();
            } else {
                p.setColor(Color.rgb(70,220,160)); c.drawRoundRect(dst,cell*.32f,cell*.32f,p);
                p.setColor(Color.WHITE);
                c.drawCircle(dst.centerX()+dx*cell*.17f-dy*cell*.15f,dst.centerY()+dy*cell*.17f+dx*cell*.15f,cell*.07f,p);
            }
            // Animated mouth opens when the head reaches food.
            if(tick%12<7){
                p.setColor(Color.rgb(255,245,210));
                float mx=dst.centerX()+dx*cell*.39f, my=dst.centerY()+dy*cell*.39f;
                c.drawCircle(mx,my,cell*.10f,p);
            }
            p.setColor(Color.WHITE); p.setTextSize(18);
            c.drawText("Счёт: "+score,ox+12,oy-12<10?oy+24:oy-8,p);
            if(dead){
                p.setTextSize(28); p.setTextAlign(Paint.Align.CENTER);
                c.drawText("Игра окончена",getWidth()/2f,getHeight()/2f,p);
                p.setTextSize(15); c.drawText("Нажми «Заново»",getWidth()/2f,getHeight()/2f+28,p);
                p.setTextAlign(Paint.Align.LEFT);
            }
            if(!dead){ tick++; postInvalidateDelayed(115); }
            if(!dead && System.currentTimeMillis()-last>115){
                last=System.currentTimeMillis(); step();
            }
        }
        void step(){
            Point h=snake.get(0); Point n=new Point(h.x+dx,h.y+dy);
            if(n.x<0||n.y<0||n.x>=cols||n.y>=rows){dead=true;return;}
            for(Point s:snake) if(s.equals(n)){dead=true;return;}
            snake.add(0,n);
            if(n.equals(food)){score++; placeFood();} else snake.remove(snake.size()-1);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}
            if(e.getAction()==MotionEvent.ACTION_UP){
                float ax=e.getX()-downX, ay=e.getY()-downY;
                if(Math.abs(ax)>Math.abs(ay)){if(ax>0&&dx==0){dx=1;dy=0;}else if(ax<0&&dx==0){dx=-1;dy=0;}}
                else {if(ay>0&&dy==0){dx=0;dy=1;}else if(ay<0&&dy==0){dx=0;dy=-1;}}
                return true;
            }
            return true;
        }
    }
}
