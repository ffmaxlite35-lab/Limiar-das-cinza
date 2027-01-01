
package br.com.limiar.cinzas;

import android.content.SharedPreferences;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** OpenGL ES renderer. Batches static geometry into one VBO per map. */
final class Renderer implements GLSurfaceView.Renderer {
    final Game game;
    final SharedPreferences prefs;
    final float[] projection=new float[16],view=new float[16],vp=new float[16],model=new float[16],mvp=new float[16],root=new float[16],part=new float[16];
    Models.Rig[] rigs=new Models.Rig[10];
    Mesh map,bolt,ring,gate;
    int program,p,n,c,mvpLoc,modelLoc,fogLoc,tintLoc,eyeLoc;
    int builtStage=-1;
    float cameraX,cameraZ,fps=60;
    long last;
    volatile Snapshot hud;

    static final class Snapshot{
        final String area,notice,boss,skill;
        final float hp,maxHp,stamina,mana,bossHP,fps,x,z;
        final int kills,flasks,stage,souls,level,relics,weaponLevel;
        final boolean paused,finished,gate;

        Snapshot(Game g,float fps){
            area=Game.AREAS[g.stage];
            notice=g.noticeTime>0?g.notice:"";
            skill=g.unlocked>0?Game.SKILLS[g.skillIndex]:"Bloqueado";
            hp=g.hp;
            maxHp=g.maxHp;
            stamina=g.stamina;
            mana=g.mana;
            flasks=g.flasks;
            kills=g.kills;
            stage=g.stage;
            souls=g.souls;
            level=g.level;
            relics=g.relics;
            weaponLevel=g.weaponLevel;
            this.fps=fps;
            x=g.x;
            z=g.z;
            paused=g.paused;
            finished=g.finished;
            gate=g.gateOpen;
            String b="";
            float h=0;
            for(Game.Enemy e:g.enemies)
                if(e.boss()){
                    b=Game.BOSSES[e.bossKind];
                    h=e.hp/e.maxHp;
                }
            boss=b;
            bossHP=h;
        }
    }

    Renderer(SharedPreferences prefs){
        this.prefs=prefs;
        game=new Game(
            prefs.getInt("stage",0),
            prefs.getInt("kills",0),
            prefs.getBoolean("won",false)
        );
        game.souls=prefs.getInt("souls",0);
        game.level=prefs.getInt("level",1);
        game.relics=prefs.getInt("relics",0);
        game.weaponLevel=prefs.getInt("weaponLevel",1);
        game.maxHp=100+game.stage*15+(game.level-1)*12;
        game.hp=game.maxHp;
        hud=new Snapshot(game,60);
    }

    private static int shader(int type,String source){
        int s=GLES20.glCreateShader(type);
        GLES20.glShaderSource(s,source);
        GLES20.glCompileShader(s);
        int[] ok={0};
        GLES20.glGetShaderiv(s,GLES20.GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0)
            throw new IllegalStateException(GLES20.glGetShaderInfoLog(s));
        return s;
    }

    @Override
    public void onSurfaceCreated(GL10 unused,EGLConfig cfg){
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);

        String v="attribute vec3 aP,aN,aC; uniform mat4 uMVP,uM; varying vec3 vP,vN,vC; void main(){vec4 p=uM*vec4(aP,1.0);vP=p.xyz;vN=normalize(mat3(uM)*aN);vC=aC;gl_Position=uMVP*vec4(aP,1.0);}";

        String f="precision highp float; varying vec3 vP,vN,vC; uniform vec3 uFog,uTint,uEye; void main(){vec3 n=normalize(vN);vec3 sun=normalize(vec3(-0.45,0.85,0.3));vec3 eye=normalize(uEye-vP);float diffuse=max(0.0,dot(n,sun));float hemi=0.22+0.19*max(n.y,0.0);float grain=0.91+0.09*sin(vP.x*23.0+sin(vP.z*51.0)*2.0)*sin(vP.y*31.0+vP.z*14.0);float rough=clamp(1.0-(vC.r+vC.g+vC.b)*0.23,0.28,0.92);float spec=pow(max(dot(reflect(-sun,n),eye),0.0),mix(32.0,5.0,rough))*(1.0-rough)*0.55;vec3 radiance=max(vec3(0.0),vC*uTint*(hemi+diffuse*0.90)*grain*1.65+vec3(spec)+vec3(0.025,0.032,0.042));vec3 mapped=(radiance*(2.51*radiance+0.03))/(radiance*(2.43*radiance+0.59)+0.14);vec3 col=pow(clamp(mapped,0.0,1.0),vec3(1.0/2.2));float dist=length(uEye-vP);float haze=clamp(1.0-exp(-0.00072*dist*dist),0.0,0.78);gl_FragColor=vec4(mix(col,uFog,haze),1.0);}";

        int vs=shader(GLES20.GL_VERTEX_SHADER,v);
        int fs=shader(GLES20.GL_FRAGMENT_SHADER,f);

        program=GLES20.glCreateProgram();
        GLES20.glAttachShader(program,vs);
        GLES20.glAttachShader(program,fs);
        GLES20.glLinkProgram(program);

        int[] ok={0};
        GLES20.glGetProgramiv(program,GLES20.GL_LINK_STATUS,ok,0);
        if(ok[0]==0)
            throw new IllegalStateException(GLES20.glGetProgramInfoLog(program));

        GLES20.glDeleteShader(vs);
        GLES20.glDeleteShader(fs);

        p=GLES20.glGetAttribLocation(program,"aP");
        n=GLES20.glGetAttribLocation(program,"aN");
        c=GLES20.glGetAttribLocation(program,"aC");

        mvpLoc=GLES20.glGetUniformLocation(program,"uMVP");
        modelLoc=GLES20.glGetUniformLocation(program,"uM");
        fogLoc=GLES20.glGetUniformLocation(program,"uFog");
        tintLoc=GLES20.glGetUniformLocation(program,"uTint");
        eyeLoc=GLES20.glGetUniformLocation(program,"uEye");

        rigs[0]=Models.create(-1,-1);
        for(int i=0;i<4;i++)
            rigs[i+1]=Models.create(i,-1);
        for(int i=0;i<5;i++)
            rigs[i+5]=Models.create(Game.BOSS,i);

        bolt=new Mesh();
        bolt.loft(
            0,0,0,
            new float[][]{
                {-.12f,.03f,.04f,0},
                {0,.14f,.30f,0},
                {.18f,.04f,.03f,0}
            },
            0xE1B659
        );
        bolt.upload();

        ring=new Mesh();
        for(int i=0;i<36;i++){
            float a=i*(float)Math.PI/18;
            float b=(i+1)*(float)Math.PI/18;
            ring.quad(
                Mesh.p((float)Math.cos(a),0,(float)Math.sin(a)),
                Mesh.p((float)Math.cos(b),0,(float)Math.sin(b)),
                Mesh.p(.92f*(float)Math.cos(b),0,.92f*(float)Math.sin(b)),
                Mesh.p(.92f*(float)Math.cos(a),0,.92f*(float)Math.sin(a)),
                0xDCA34A,1
            );
        }
        ring.upload();

        gate=new Mesh();
        gate.box(0,1.5f,0,4.5f,3,.17f,0x478C82);
        gate.upload();

        map=null;
        builtStage=-1;
        last=0;
        cameraX=game.x;
        cameraZ=game.z;
    }

    @Override
    public void onSurfaceChanged(GL10 unused,int w,int h){
        GLES20.glViewport(0,0,w,h);
        Matrix.perspectiveM(
            projection,0,57,
            w/(float)Math.max(1,h),
            .2f,130
        );
    }

    private void draw(
        Mesh mesh,float[] matrix,
        float r,float g,float b
    ){
        Matrix.multiplyMM(mvp,0,vp,0,matrix,0);
        GLES20.glUniformMatrix4fv(
            mvpLoc,1,false,mvp,0
        );
        GLES20.glUniformMatrix4fv(
            modelLoc,1,false,matrix,0
        );
        GLES20.glUniform3f(tintLoc,r,g,b);
        mesh.draw(p,n,c);
    }

    private void actor(
        Models.Rig rig,
        float x,float z,float face,
        float scale,float gait,float attack,
        float tint,float dodgePhase,boolean block
    ){
        Matrix.setIdentityM(root,0);
        Matrix.translateM(root,0,x,.025f,z);
        Matrix.rotateM(root,0,face,0,1,0);
        Matrix.scaleM(root,0,scale,scale,scale);

        if(dodgePhase>=0f){
            float tuck=(float)Math.sin(
                Math.PI*dodgePhase
            );
            Matrix.translateM(root,0,0,-.66f*tuck,0);
            Matrix.translateM(root,0,0,1.10f,0);
            Matrix.rotateM(
                root,0,
                -360f*(dodgePhase*dodgePhase*
                (3f-2f*dodgePhase)),
                1,0,0
            );
            Matrix.translateM(root,0,0,-1.10f,0);
        }

        System.arraycopy(root,0,model,0,16);
        Matrix.translateM(
            model,0,0,
            (float)Math.sin(game.time*2.3f)*.012f,
            0
        );
        draw(rig.body,model,tint,1,1);

        for(int s:new int[]{-1,1}){
            System.arraycopy(root,0,part,0,16);
            Matrix.translateM(part,0,s*.2f,.99f,0);
            Matrix.rotateM(part,0,s*gait,1,0,0);
            draw(rig.leg,part,tint,1,1);

            System.arraycopy(root,0,part,0,16);
            Matrix.translateM(part,0,s*.44f,1.71f,0);
            Matrix.rotateM(part,0,s*11,0,0,1);
            Matrix.rotateM(
                part,0,
                s==1?-s*gait*.6f-attack:
                block?-50:s*gait*.5f,
                1,0,0
            );
            draw(rig.arm,part,tint,1,1);

            Matrix.translateM(part,0,0,-.89f,.04f);

            if(s==1){
                Matrix.rotateM(
                    part,0,
                    85-attack*.55f,
                    1,0,0
                );
                draw(rig.weapon,part,tint,1,1);
            }else if(rig.shield!=null){
                Matrix.rotateM(
                    part,0,
                    block?-15:8,
                    1,0,0
                );
                draw(rig.shield,part,1,1,1);
            }
        }
    }

    private void at(
        Mesh mesh,
        float x,float y,float z,
        float scale,
        float r,float g,float b
    ){
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,x,y,z);
        Matrix.scaleM(model,0,scale,scale,scale);
        draw(mesh,model,r,g,b);
    }

    @Override
    public void onDrawFrame(GL10 unused){
        long now=System.nanoTime();

        if(last!=0){
            long wait=16666667L-(now-last);
            if(wait>2000000L){
                try{
                    Thread.sleep(
                        wait/1000000L,
                        (int)(wait%1000000L)
                    );
                }catch(InterruptedException e){
                    Thread.currentThread().interrupt();
                }
                now=System.nanoTime();
            }
        }

        float raw=last==0?1f/60:
            Math.min(.1f,(now-last)/1e9f);
        last=now;

        fps=.95f*fps+.05f/
            Math.max(.001f,raw);
        game.update(raw);

        if(game.saveRequested){
            game.saveRequested=false;
            save();
        }

        if(builtStage!=game.generation){
            if(map!=null)map.release();
            map=Models.area(game);
            builtStage=game.generation;
            cameraX=game.x;
            cameraZ=game.z;
        }

        float[] fog={.075f,.095f,.105f};
        if(game.stage==1){
            fog[0]=.05f;
            fog[1]=.055f;
            fog[2]=.095f;
        }

        GLES20.glClearColor(
            fog[0],fog[1],fog[2],1
        );
        GLES20.glClear(
            GLES20.GL_COLOR_BUFFER_BIT|
            GLES20.GL_DEPTH_BUFFER_BIT
        );

        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(p);
        GLES20.glEnableVertexAttribArray(n);
        GLES20.glEnableVertexAttribArray(c);
        GLES20.glUniform3fv(fogLoc,1,fog,0);

        float follow=Math.min(1,raw*7);
        cameraX+=(game.x-cameraX)*follow;
        cameraZ+=(game.z-cameraZ)*follow;

        float yaw=(float)Math.toRadians(game.yaw);
        float eyeX=cameraX+
            (float)Math.sin(yaw)*5.6f;
        float eyeY=4.0f;
        float eyeZ=cameraZ+
            (float)Math.cos(yaw)*5.6f;

        GLES20.glUniform3f(
            eyeLoc,eyeX,eyeY,eyeZ
        );

        Matrix.setLookAtM(
            view,0,
            eyeX,eyeY,eyeZ,
            cameraX,1.65f,cameraZ,
            0,1,0
        );

        Matrix.multiplyMM(
            vp,0,projection,0,view,0
        );

        Matrix.setIdentityM(model,0);
        draw(map,model,1,1,1);

        if(!game.inDungeon){
            at(gate,-14,0,0,1,.7f,1.3f,1.7f);
            at(gate,14,0,0,1,1.5f,.75f,1.6f);
        }

        at(
            gate,0,0,-21,1,
            game.gateOpen?1.1f:.45f,
            game.gateOpen?1.55f:.55f,
            game.gateOpen?1.35f:.55f
        );

        float gait=
            (float)Math.sin(
                game.time*(game.sprinting?14:9)
            )*32*game.locomotion;

        actor(
            rigs[0],
            game.x,game.z,game.face,
            1,gait,
            game.attack>0?
                70*(float)Math.sin(
                    game.attack/.46f*Math.PI
                ):0,
            game.invulnerable>0?1.25f:1,
            game.roll>0?game.rollProgress:-1f,
            game.blocking
        );

        for(Game.Enemy e:game.enemies){
            float d=Game.dist(
                e.x,e.z,game.x,game.z
            );

            float walk=
                e.wind<=0&&d>e.reach()*.77f?
                (float)Math.sin(
                    game.time*8+e.x
                )*23:0;

            actor(
                rigs[e.boss()?5+e.bossKind:e.type+1],
                e.x,e.z,e.face,e.scale(),
                walk,
                e.wind>0?80*(1-e.wind):0,
                e.flash>0?1.7f:1,
                -1f,false
            );

            if(e.wind>0)
                at(
                    ring,e.x,.06f,e.z,
                    e.boss()?
                        Math.min(
                            e.bossKind==2?7.5f:5.2f,
                            7.5f
                        ):
                        e.reach(),
                    1.5f,.63f,.38f
                );
        }

        for(Game.Loot l:game.loot)
            if(!l.collected)
                at(
                    bolt,l.x,
                    .45f+
                    (float)Math.sin(
                        game.time*2+l.x
                    )*.13f,
                    l.z,.65f,
                    .75f,1.35f,1.6f
                );

        for(Game.Shot s:game.shots)
            at(
                bolt,
                s.x,
                s.bomb?.65f:1.1f,
                s.z,
                s.bomb?1.5f:1,
                1.5f,1.2f,.6f
            );

        if(game.skillFlash>0)
            at(
                ring,
                game.x,.055f,game.z,
                2.5f+
                (1-game.skillFlash/.65f)*4,
                .45f,1.7f,1.8f
            );

        hud=new Snapshot(game,fps);
    }

    void save(){
        prefs.edit()
            .putInt("stage",game.checkpoint)
            .putInt("kills",game.kills)
            .putBoolean("won",game.finished)
            .putInt("souls",game.souls)
            .putInt("level",game.level)
            .putInt("relics",game.relics)
            .putInt("weaponLevel",game.weaponLevel)
            .apply();
    }

    void newGame(){
        game.stage=game.checkpoint=game.kills=0;
        game.maxHp=100;
        game.souls=0;
        game.level=1;
        game.relics=0;
        game.weaponLevel=1;
        game.finished=false;
        game.paused=false;
        game.makeArea();
        save();
    }
}
