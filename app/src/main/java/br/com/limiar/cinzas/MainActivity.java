package br.com.limiar.cinzas;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;

/** Native Android Activity, native HUD, native OpenGL surface. No browser components. */
public final class MainActivity extends Activity {
    private GLSurfaceView surface;
    private Renderer engine;
    private Controls controls;
    private boolean left,right,forward,back;
    private float touchX,touchZ;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        engine=new Renderer(getSharedPreferences("limiar_save_v3",MODE_PRIVATE));
        surface=new GLSurfaceView(this);
        surface.setEGLContextClientVersion(2);
        surface.setEGLConfigChooser(8,8,8,0,16,0);
        surface.setPreserveEGLContextOnPause(true);
        surface.setRenderer(engine);
        surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        FrameLayout root=new FrameLayout(this);
        root.addView(surface,new FrameLayout.LayoutParams(-1,-1));
        controls=new Controls();
        root.addView(controls,new FrameLayout.LayoutParams(-1,-1));
        setContentView(root);immersive();
    }
    private void immersive(){
        if(Build.VERSION.SDK_INT>=30){
            WindowInsetsController c=getWindow().getInsetsController();
            if(c!=null){c.hide(WindowInsets.Type.systemBars());c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);}
        }else getWindow().getDecorView().setSystemUiVisibility(5894|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
    @Override protected void onPause(){
        super.onPause();touchX=touchZ=0;left=right=forward=back=false;
        if(surface!=null){surface.queueEvent(()->{engine.game.moveX=engine.game.moveZ=0;engine.game.blocking=false;engine.game.paused=true;engine.save();});surface.onPause();}
    }
    @Override protected void onResume(){super.onResume();if(surface!=null){surface.onResume();immersive();}}
      private void command(Runnable r){surface.queueEvent(r);}
    private void movement(){
        final float x=touchX+(right?1:0)-(left?1:0),z=touchZ+(back?1:0)-(forward?1:0);
        command(()->{engine.game.moveX=x;engine.game.moveZ=z;});
    }
    private void resetDialog(){
        new AlertDialog.Builder(this).setTitle("Nova jornada").setMessage("Apagar o progresso desta versão?")
                .setNegativeButton("Cancelar",null).setPositiveButton("Recomeçar",(d,w)->command(()->engine.newGame())).show();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        boolean down=e.getAction()==KeyEvent.ACTION_DOWN;
        switch(e.getKeyCode()){
            case KeyEvent.KEYCODE_W:case KeyEvent.KEYCODE_DPAD_UP:forward=down;break;
            case KeyEvent.KEYCODE_A:case KeyEvent.KEYCODE_DPAD_LEFT:left=down;break;
            case KeyEvent.KEYCODE_S:case KeyEvent.KEYCODE_DPAD_DOWN:back=down;break;
            case KeyEvent.KEYCODE_D:case KeyEvent.KEYCODE_DPAD_RIGHT:right=down;break;
            case KeyEvent.KEYCODE_SPACE: if(down&&e.getRepeatCount()==0)command(()->engine.game.attack());return true;
            case KeyEvent.KEYCODE_SHIFT_LEFT:case KeyEvent.KEYCODE_SHIFT_RIGHT:if(down&&e.getRepeatCount()==0)command(()->engine.game.dodge());return true;
            case KeyEvent.KEYCODE_Q:if(down&&e.getRepeatCount()==0)command(()->engine.game.skill());return true;
            case KeyEvent.KEYCODE_R:if(down&&e.getRepeatCount()==0)command(()->engine.game.heal());return true;
            case KeyEvent.KEYCODE_E:if(down&&e.getRepeatCount()==0)command(()->engine.game.cycle());return true;
            case KeyEvent.KEYCODE_F:command(()->engine.game.blocking=down);return true;
            case KeyEvent.KEYCODE_ESCAPE:case KeyEvent.KEYCODE_BACK:if(down&&e.getRepeatCount()==0)command(()->engine.game.paused=!engine.game.paused);return true;
            default:return super.dispatchKeyEvent(e);
        }
        movement();return true;
    }
    class Controls extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rect=new RectF();
        final float H=360f;
        float W=640f,scale=1,dragLast;
        int joy=-1,drag=-1,block=-1;
        Controls(){super(MainActivity.this);setFocusable(true);setFocusableInTouchMode(true);requestFocus();}
        private void text(Canvas c,String s,float x,float y,float size,int color,boolean center){
            paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));paint.setTextSize(size);paint.setColor(color);
            paint.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);c.drawText(s,x,y,paint);
        }
        private void box(Canvas c,float x,float y,float w,float h,int color){
            paint.setColor(color);rect.set(x,y,x+w,y+h);c.drawRoundRect(rect,5,5,paint);
        }
        private void bar(Canvas c,float x,float y,float w,float ratio,int color){
            box(c,x,y,w,7,0xD0212528);box(c,x,y,w*Math.max(0,Math.min(1,ratio)),7,color);
        }
        private void button(Canvas c,float x,float y,String label){
            box(c,x-25,y-16,50,32,0xAA172123);paint.setColor(0xBBAE9771);paint.setStyle(Paint.Style.STROKE);
            rect.set(x-25,y-16,x+25,y+16);c.drawRoundRect(rect,5,5,paint);paint.setStyle(Paint.Style.FILL);
            text(c,label,x,y+3,9,0xFFF0DFC0,true);
        }
              @Override protected void onDraw(Canvas c){
            super.onDraw(c);scale=getHeight()/H;if(scale<=0)return;W=getWidth()/scale;c.save();c.scale(scale,scale);
            Renderer.Snapshot s=engine.hud;
            box(c,9,9,157,62,0xC7151A1B);text(c,"VIGIA DAS CINZAS",17,23,10,0xFFDCC28D,false);
            bar(c,17,29,140,s.hp/s.maxHp,0xFFBE574E);bar(c,17,40,140,s.stamina/100,0xFF86A974);bar(c,17,51,140,s.mana/100,0xFF65B0C1);
            text(c,s.area,W/2,22,14,0xFFF1E5CA,true);text(c,"REGIÃO "+(s.stage+1)+"/5",W/2,35,9,0xFFBEB39D,true);
            text(c,"◆ "+s.kills+"    "+Math.round(s.fps)+" FPS",W-112,22,10,0xFFE6D9BE,false);button(c,W-34,47,"PAUSA");
            if(!s.notice.isEmpty())text(c,s.notice,W/2,52,10,0xFFF2D8A5,true);
            if(!s.boss.isEmpty()){text(c,s.boss,W/2,78,12,0xFFFFD39A,true);bar(c,W/2-100,84,200,s.bossHP,0xFFCF593A);}
            paint.setColor(0x77263035);c.drawCircle(70,H-72,48,paint);paint.setColor(0xB5C8BA94);c.drawCircle(70+touchX*30,H-72+touchZ*30,17,paint);
            button(c,W-34,H-75,"ATACAR");button(c,W-98,H-48,"ESQUIVA");button(c,W-34,H-35,"DEFESA");
            button(c,W-110,H-93,"PODER");button(c,W-177,H-47,"CURA "+s.flasks);button(c,W-177,H-88,"TROCAR");
            text(c,"Poder: "+s.skill,W-230,H-128,10,0xFFE8D7B4,false);
            if(s.gate)text(c,"Portal aberto · siga para o norte",W/2,H-25,12,0xFFB8E6C6,true);
            if(s.paused||s.finished){
                c.drawColor(0xBD101619);text(c,s.finished?"JORNADA CONCLUÍDA":"JOGO PAUSADO",W/2,135,26,0xFFF4DDB1,true);
                button(c,W/2,185,s.finished?"NOVO":"VOLTAR");button(c,W/2,235,"REINICIAR");
                text(c,"O progresso é salvo ao entrar em cada região.",W/2,272,10,0xFFCCC5B3,true);
            }
            c.restore();postInvalidateDelayed(33);
        }
        private boolean near(float x,float y,float a,float b){return Math.abs(x-a)<29&&Math.abs(y-b)<20;}
        private void joystick(float x,float y){
            touchX=(x-70)/40;touchZ=(y-(H-72))/40;float d=(float)Math.hypot(touchX,touchZ);
            if(d>1){touchX/=d;touchZ/=d;}movement();
        }
        @Override public boolean onTouchEvent(MotionEvent ev){
            int a=ev.getActionMasked(),i=ev.getActionIndex(),id=ev.getPointerId(i);
            float x=ev.getX(i)/scale,y=ev.getY(i)/scale;
            if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){
                Renderer.Snapshot s=engine.hud;
                if(s.paused||s.finished){
                    if(near(x,y,W/2,185)){if(s.finished)resetDialog();else command(()->engine.game.paused=false);}
                    else if(near(x,y,W/2,235))resetDialog();
                }else if(near(x,y,W-34,47))command(()->engine.game.paused=true);
                else if(x<142&&y>H-140&&joy<0){joy=id;joystick(x,y);}
                else if(near(x,y,W-34,H-75))command(()->engine.game.attack());
                else if(near(x,y,W-98,H-48))command(()->engine.game.dodge());
                else if(near(x,y,W-34,H-35)){block=id;command(()->engine.game.blocking=true);}
                else if(near(x,y,W-110,H-93))command(()->engine.game.skill());
                else if(near(x,y,W-177,H-47))command(()->engine.game.heal());
                else if(near(x,y,W-177,H-88))command(()->engine.game.cycle());
                else if(drag<0){drag=id;dragLast=x;}
            }else if(a==MotionEvent.ACTION_MOVE){
                for(int j=0;j<ev.getPointerCount();j++){int pointer=ev.getPointerId(j);float px=ev.getX(j)/scale,py=ev.getY(j)/scale;
                    if(pointer==joy)joystick(px,py);
                    if(pointer==drag){float d=(px-dragLast)*.65f;dragLast=px;command(()->engine.game.yaw-=d);}
                }
            }else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP||a==MotionEvent.ACTION_CANCEL){
                boolean all=a==MotionEvent.ACTION_CANCEL;
                if(id==joy||all){joy=-1;touchX=touchZ=0;movement();}
                if(id==drag||all)drag=-1;
                if(id==block||all){block=-1;command(()->engine.game.blocking=false);}
                if(a==MotionEvent.ACTION_UP)performClick();
            }
            return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
