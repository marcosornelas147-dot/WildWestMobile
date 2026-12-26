package com.wildwest.mobile;

import android.app.Activity;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class GameActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(5894 | 1024 | 512);
        FrameLayout root = new FrameLayout(this);
        GameView game = new GameView();
        root.addView(game);
        TextView pad = new TextView(this);
        pad.setText("◉\nMOVE");
        pad.setTextColor(0xffffffff);
        pad.setGravity(Gravity.CENTER);
        pad.setBackgroundColor(0x66301c12);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(150,150,Gravity.BOTTOM|Gravity.LEFT);
        pp.setMargins(28,0,0,28);
        root.addView(pad,pp);
        TextView shot = new TextView(this);
        shot.setText("FIRE");
        shot.setTextColor(0xffffffff);
        shot.setGravity(Gravity.CENTER);
        shot.setBackgroundColor(0xaa7b2118);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(130,130,Gravity.BOTTOM|Gravity.RIGHT);
        sp.setMargins(0,0,36,30);
        root.addView(shot,sp);
        shot.setOnTouchListener((v,e)->{ game.world.fire=e.getAction()!=MotionEvent.ACTION_UP && e.getAction()!=MotionEvent.ACTION_CANCEL; if(game.world.fire) game.world.hits++; return true; });
        setContentView(root);
    }

    final class GameView extends GLSurfaceView {
        final World world = new World();
        GameView() {
            super(GameActivity.this);
            setEGLContextClientVersion(2);
            setRenderer(world);
            setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float x=e.getX()/getWidth(), y=e.getY()/getHeight();
            if (e.getActionMasked()==MotionEvent.ACTION_DOWN || e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN) {
                if (x < .38f && y > .48f) { world.moveId=e.getPointerId(e.getActionIndex()); world.moveX=x; world.moveY=y; }
                else if (y > .68f && x > .72f) world.fire=true;
                else { world.lookId=e.getPointerId(e.getActionIndex()); world.lookX=x; world.lookY=y; }
                return true;
            }
            if (e.getActionMasked()==MotionEvent.ACTION_MOVE) {
                for(int i=0;i<e.getPointerCount();i++) {
                    int id=e.getPointerId(i); float px=e.getX(i)/getWidth(), py=e.getY(i)/getHeight();
                    if(id==world.moveId) { world.dx=(px-world.moveX)*3; world.dz=(py-world.moveY)*3; }
                    if(id==world.lookId) { world.yaw+=(px-world.lookX)*5; world.lookX=px; world.lookY=py; }
                }
                return true;
            }
            if(e.getActionMasked()==MotionEvent.ACTION_UP || e.getActionMasked()==MotionEvent.ACTION_POINTER_UP || e.getActionMasked()==MotionEvent.ACTION_CANCEL) {
                int id=e.getPointerId(e.getActionIndex());
                if(id==world.moveId) { world.moveId=-1; world.dx=world.dz=0; }
                if(id==world.lookId) world.lookId=-1;
                world.fire=false; return true;
            }
            return true;
        }
    }

    static final class World implements GLSurfaceView.Renderer {
        float yaw, dx, dz, moveX, moveY, lookX, lookY, px, pz, time;
        int moveId=-1, lookId=-1, hits; boolean fire;
        public void onSurfaceCreated(GL10 gl,EGLConfig c){gl.glClearColor(.66f,.78f,.91f,1);gl.glEnable(GL10.GL_DEPTH_TEST);gl.glEnable(GL10.GL_CULL_FACE);}
        public void onSurfaceChanged(GL10 gl,int w,int h){gl.glViewport(0,0,w,h);gl.glMatrixMode(GL10.GL_PROJECTION);gl.glLoadIdentity();float r=(float)w/h;gl.glFrustumf(-r,r,-1,1,1.5f,100);}
        public void onDrawFrame(GL10 gl){
            time+=.016f; px+=dx*.025f; pz+=dz*.025f;
            gl.glClear(GL10.GL_COLOR_BUFFER_BIT|GL10.GL_DEPTH_BUFFER_BIT); gl.glMatrixMode(GL10.GL_MODELVIEW); gl.glLoadIdentity();
            gl.glRotatef(12,1,0,0); gl.glRotatef(yaw,0,1,0); gl.glTranslatef(-px,-2.1f,-8-pz);
            cube(gl,0,-.2f,0,35,.2f,35,.64f,.48f,.29f);
            for(int i=-6;i<=6;i+=2){cube(gl,i*.85f,0,-5, .7f,.65f,.7f,.46f,.25f,.14f);cube(gl,i*.85f,.68f,-5,.88f,.12f,.88f,.32f,.13f,.09f);cube(gl,i*.85f,1.1f,-5,.08f,.42f,.08f,.28f,.16f,.1f);}
            cube(gl,0,.55f,0,.22f,.62f,.2f,.18f,.25f,.36f); cube(gl,0,1.05f,.02f,.2f,.12f,.23f,.68f,.43f,.22f); cube(gl,0,1.18f,.02f,.36f,.08f,.38f,.22f,.13f,.08f);
            cube(gl,0,1.28f,.02f,.5f,.06f,.48f,.16f,.1f,.06f);
            cube(gl,5,.45f,-9,1.6f,.5f,1.4f,.5f,.3f,.16f);cube(gl,5,1.02f,-9,1.8f,.08f,1.55f,.25f,.12f,.08f); cube(gl,5+(hits%3)*.25f,.35f,-7,.22f,.35f,.22f,hits%2==0?.72f:.28f,.12f,.08f);
            // UI is rendered by touch zones; world remains deliberately low-poly for mobile.
            gl.glFinish();
        }
        static void cube(GL10 g,float x,float y,float z,float sx,float sy,float sz,float r,float gg,float b){
            float[] v={-1,-1,1,1,-1,1,1,1,1,-1,1,1, 1,-1,-1,-1,-1,-1,-1,1,-1,1,1,-1, -1,-1,-1,-1,-1,1,-1,1,1,-1,1,-1, 1,-1,1,1,-1,-1,1,1,-1,1,1,1, -1,1,1,1,1,1,1,1,-1,-1,1,-1, -1,-1,-1,1,-1,-1,1,-1,1,-1,-1,1};
            short[] ix={0,1,2,0,2,3,4,5,6,4,6,7,8,9,10,8,10,11,12,13,14,12,14,15,16,17,18,16,18,19,20,21,22,20,22,23};
            FloatBuffer vb=ByteBuffer.allocateDirect(v.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();vb.put(v).position(0);
            ByteBuffer ib=ByteBuffer.allocateDirect(ix.length*2).order(ByteOrder.nativeOrder());for(short a:ix)ib.putShort(a);ib.position(0);
            g.glPushMatrix();g.glTranslatef(x,y,z);g.glScalef(sx,sy,sz);g.glColor4f(r,gg,b,1);g.glEnableClientState(GL10.GL_VERTEX_ARRAY);g.glVertexPointer(3,GL10.GL_FLOAT,0,vb);g.glDrawElements(GL10.GL_TRIANGLES,36,GL10.GL_UNSIGNED_SHORT,ib);g.glDisableClientState(GL10.GL_VERTEX_ARRAY);g.glPopMatrix();
        }
    }
}
