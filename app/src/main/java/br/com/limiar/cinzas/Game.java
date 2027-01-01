
package br.com.limiar.cinzas;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Independent real-time gameplay simulation; no Android graphics dependencies. */
public final class Game {
    static final String[] AREAS = {"Pátio das Cinzas", "Cripta do Eco", "Pedreira dos Colossos", "Fortaleza dos Espinhos", "Santuário do Eclipse"};
    static final String[] BOSSES = {"Sentinela de Musgo", "Oráculo do Eco", "Colosso da Fenda", "Capitão Espinhal", "Rei do Eclipse"};
    static final String[] SKILLS = {"Pulso", "Passo espectral", "Impacto", "Lâminas de éter"};
    static final int SPEAR=0, ARCHER=1, GOLEM=2, BOMB=3, BOSS=4;
    static final float LIMIT_X=24f, LIMIT_Z=34f;
    final ArrayList<Enemy> enemies = new ArrayList<>();
    final ArrayList<Shot> shots = new ArrayList<>();
    final ArrayList<Wall> walls = new ArrayList<>();
    int stage, kills, unlocked, skillIndex, flasks=3, checkpoint, generation;
    int souls=0, level=1, relics=0, weaponLevel=1;
    boolean sprinting=false;
    float locomotion=0;
    final ArrayList<Loot> loot=new ArrayList<>();
    boolean inDungeon=false,dungeonCleared=false;
    int dungeonType=0;
    final boolean[] dungeonRewards={false,false};
    float portalCooldown=0;
    float x=0,z=17,face=180,hp=100,maxHp=100,stamina=100,mana=100;
    float moveX,moveZ,yaw,attack,roll,invulnerable,cooldown,skillFlash,time,noticeTime;
    float rollX,rollZ,rollDuration=.55f,rollProgress=1f;
    boolean finished, paused, bossSpawned, gateOpen, saveRequested, blocking;
    String notice="Explore a região e enfrente seu guardião.";

    static class Loot {
        final float x,z; final int value; boolean collected;
        Loot(float x,float z,int value){this.x=x;this.z=z;this.value=value;}
    }
    void levelUp(){
        int cost=25+level*20;
        if(souls<cost){say("Cinzas insuficientes: "+cost);return;}
        souls-=cost;level++;maxHp+=12;hp=maxHp;saveRequested=true;
        say("Nível "+level+" alcançado! Vida máxima aumentada.");
    }
    void improveWeapon(){
        int cost=35+weaponLevel*30;
        if(souls<cost){say("Cinzas insuficientes: "+cost);return;}
        souls-=cost;weaponLevel++;saveRequested=true;
        say("Arma aprimorada para +"+weaponLevel);
    }
    void collectLoot(){
        for(Loot l:loot)if(!l.collected&&dist(x,z,l.x,l.z)<1.8f){
            l.collected=true;relics++;souls+=l.value;saveRequested=true;
            say("Relíquia encontrada! +"+l.value+" cinzas.");
        }
    }
    static class Wall {
        final float x,z,w,d,h;
        Wall(float x,float z,float w,float d,float h){this.x=x;this.z=z;this.w=w;this.d=d;this.h=h;}
    }
    static class Enemy {
        float x,z,hp,maxHp,face,wind,cd,flash,phase;
        float strafeDirection=1f;
        final int type, bossKind;
        int pattern;
        Enemy(int type,int bossKind,float x,float z,float hp){
            this.type=type;this.bossKind=bossKind;this.x=x;this.z=z;this.hp=hp;maxHp=hp;cd=1;
        }
        boolean boss(){return type==BOSS;}
        float scale(){return boss()?1.65f: type==GOLEM?0.83f:0.86f;}
        float reach(){return type==GOLEM?2.2f:type==SPEAR?3.2f:boss()?3.6f:9f;}
    }
    static class Shot {
        float x,z,vx,vz,life,radius,damage;
        final boolean bomb;
        Shot(float x,float z,float vx,float vz,float life,float radius,float damage,boolean bomb){
            this.x=x;this.z=z;this.vx=vx;this.vz=vz;this.life=life;this.radius=radius;this.damage=damage;this.bomb=bomb;
        }
    }
    Game(int savedStage,int savedKills,boolean won){
        stage=Math.max(0,Math.min(4,savedStage));checkpoint=stage;kills=Math.max(0,savedKills);
        unlocked=stage;maxHp=100+stage*15;hp=maxHp;finished=won;makeArea();
    }
    void makeArea(){
        generation++;unlocked=stage;skillIndex=Math.max(0,stage-1);walls.clear();enemies.clear();shots.clear();loot.clear();bossSpawned=false;gateOpen=false;
        x=0;z=17;face=180;hp=maxHp;stamina=mana=100;flasks=3;attack=roll=invulnerable=cooldown=0;rollProgress=1f;
        if(stage==0){ for(int i=-1;i<=1;i+=2){wall(i*9,8,2,3,4);wall(i*11,-5,3,3,3.5f);} }
        if(stage==1){ for(int side=-1;side<=1;side+=2) for(int i=0;i<3;i++)wall(side*(7+i%2*6),13-i*9,5,2,5);}
        if(stage==2){for(int i=0;i<5;i++)wall((i%2==0?-1:1)*(8+(i%3)*2),12-i*6,2.8f,2.8f,3+i%2);}
        if(stage==3){for(int i=-1;i<=1;i+=2){wall(i*12,7,4,4,8);wall(i*12,-10,4,4,8);wall(i*7,1,4,1.1f,3);}}
        if(stage==4){for(int i=-1;i<=1;i+=2){wall(i*9,10,2,6,6);wall(i*9,-6,2,6,6);wall(i*4,-16,2,2,5);}}
        if(!inDungeon){
            // V9: four outer exploration pockets with ruins; central route remains open.
            for(int side:new int[]{-1,1}){
                wall(side*19f,19f,2.2f,4f,3.6f);
                wall(side*19f,-18f,2.4f,3.4f,4.2f);
                wall(side*16f,-28f,3.2f,2.0f,2.8f);
            }
        }
        if(inDungeon){
            if(dungeonType==0){
                for(int i=-2;i<=2;i++)if(i!=0)wall(i*3.1f,-2f,1.3f,3.5f,4.2f);
                enemies.add(new Enemy(SPEAR,-1,-8,3,70+stage*12));
                enemies.add(new Enemy(ARCHER,-1,7,0,65+stage*12));
                enemies.add(new Enemy(GOLEM,-1,0,-8,100+stage*12));
                say("Masmorra das Raízes: derrote o guardião ou volte ao sul.");
            }else{
                for(int i=-2;i<=2;i++)if(i!=0)wall(i*4.1f,-4f,2.1f,2.4f,5.3f);
                wall(-8,-12,2.2f,3.2f,4.6f);wall(8,-12,2.2f,3.2f,4.6f);
                enemies.add(new Enemy(BOMB,-1,-7,6,75+stage*14));
                enemies.add(new Enemy(ARCHER,-1,7,3,72+stage*14));
                enemies.add(new Enemy(SPEAR,-1,0,-7,88+stage*14));
                say("Catacumbas da Lua: cuidado com as emboscadas.");
            }
            return;
        }
        Random rng=new Random(803+stage);
        int[] types=stage==0?new int[]{SPEAR,SPEAR,GOLEM,ARCHER}:stage==1?new int[]{GOLEM,SPEAR,BOMB,ARCHER,SPEAR}:
            stage==2?new int[]{GOLEM,GOLEM,BOMB,SPEAR,ARCHER}:new int[]{SPEAR,ARCHER,GOLEM,BOMB,SPEAR,ARCHER};
        for(int i=0;i<types.length+4;i++){
            float ex=0,ez=0;boolean placed=false;
            for(int j=0;j<90;j++){
                ex=-21+rng.nextFloat()*42;ez=-28+rng.nextFloat()*52;
                if(free(ex,ez,0.7f)&&dist(ex,ez,0,17)>6){placed=true;for(Enemy e:enemies)if(dist(ex,ez,e.x,e.z)<2)placed=false;if(placed)break;}
            }
            if(placed)enemies.add(new Enemy(types[i%types.length],-1,ex,ez,40+stage*13+(types[i%types.length]==GOLEM?22:0)));
        }
        for(int i=0;i<12;i++){
            float lx=-21+((i*11+stage*3)%43),lz=-29+((i*13+stage*5)%57);
            if(free(lx,lz,.6f))loot.add(new Loot(lx,lz,10+stage*8+i*3));
        }
        say(AREAS[stage]+" · Explore, colete relíquias e enfrente o guardião.");
    }
    void wall(float x,float z,float w,float d,float h){walls.add(new Wall(x,z,w,d,h));}
    boolean free(float x,float z,float r){
        if(Math.abs(x)>LIMIT_X-r||Math.abs(z)>LIMIT_Z-r)return false;
        for(Wall w:walls)if(Math.abs(x-w.x)<w.w/2+r&&Math.abs(z-w.z)<w.d/2+r)return false;
        return true;
    }
    static float dist(float x,float z,float a,float b){return (float)Math.hypot(x-a,z-b);}
    static float angle(float dx,float dz){return (float)Math.toDegrees(Math.atan2(dx,dz));}
    void say(String s){notice=s;noticeTime=5;}
    void attack(){
        if(paused||finished||cooldown>0||roll>0||stamina<17)return;
        stamina-=17;attack=.46f;cooldown=.58f;
        Enemy nearest=null;float best=3.1f;
        for(Enemy e:enemies)if(e.hp>0&&dist(x,z,e.x,e.z)<best){best=dist(x,z,e.x,e.z);nearest=e;}
        if(nearest!=null){face=angle(nearest.x-x,nearest.z-z);damage(nearest,29+stage*7+(weaponLevel-1)*9);}
    }
    void dodge(){
        if(paused||finished||roll>0||stamina<24)return;
        stamina-=24;rollDuration=.62f;roll=rollDuration;rollProgress=0;invulnerable=.43f;attack=0;
        float a=(float)Math.toRadians(face);
        rollX=(float)Math.sin(a);rollZ=(float)Math.cos(a);
        if(unlocked>=2){rollDuration=.68f;roll=rollDuration;}
    }
    void heal(){
        if(!paused&&!finished&&flasks>0&&hp<maxHp){flasks--;hp=Math.min(maxHp,hp+maxHp*.52f);say("Frasco de cinzas utilizado.");}
    }
    void cycle(){if(unlocked>0){skillIndex=(skillIndex+1)%unlocked;say(SKILLS[skillIndex]);}}
    void skill(){
        if(paused||finished||unlocked==0){say("Vença o primeiro guardião para desbloquear um poder.");return;}
        if(mana<30||skillFlash>0)return;
        mana-=30;skillFlash=.65f;
        if(skillIndex==1){invulnerable=1.5f;roll=.55f;float a=(float)Math.toRadians(face);rollX=(float)Math.sin(a);rollZ=(float)Math.cos(a);}
        else{
            float r=skillIndex==2?4.2f:skillIndex==3?8:5.7f;
            for(Enemy e:enemies)if(e.hp>0&&dist(x,z,e.x,e.z)<r)damage(e,skillIndex==2?95:skillIndex==3?66:51);
        }
        say(SKILLS[skillIndex]);
    }
    void damage(Enemy e,float n){e.hp=Math.max(0,e.hp-n);e.flash=.2f;}
    void hurt(float damage){
        if(invulnerable>0)return;
        if(blocking&&stamina>12){stamina-=12;damage*=.28f;}
        hp=Math.max(0,hp-damage);invulnerable=.55f;
        if(hp<=0){stage=checkpoint;makeArea();say("Você caiu. Retornou ao altar.");}
    }
    void move(float dx,float dz){
        if(free(x+dx,z,.45f))x+=dx;
        if(free(x,z+dz,.45f))z+=dz;
    }
    void moveEnemy(Enemy e,float dx,float dz){
        float r=e.boss()?.85f:.52f;
        if(free(e.x+dx,e.z,r))e.x+=dx;
        if(free(e.x,e.z+dz,r))e.z+=dz;
    }
    void shoot(Enemy e,float dx,float dz,boolean bomb,float spread){
        float a=(float)Math.atan2(dx,dz)+spread;float speed=bomb?5f:10f;
        shots.add(new Shot(e.x,e.z,(float)Math.sin(a)*speed,(float)Math.cos(a)*speed,bomb?1.5f:2.3f,bomb?2.6f:.65f,12+stage*3,bomb));
    }
    void resolveEnemy(Enemy e,float dx,float dz,float d){
        if(!e.boss()){
            if(e.type==ARCHER){shoot(e,dx,dz,false,0);if(stage>=2)shoot(e,dx,dz,false,.17f);}
            else if(e.type==BOMB)shoot(e,dx,dz,true,0);
            else if(d<e.reach()+.5f)hurt(9+stage*3+(e.type==GOLEM?5:0));
            return;
        }
        switch(e.bossKind){
            case 0: if(d<5.2f)hurt(22);break;
            case 1: for(int i=-2;i<=2;i++)shoot(e,dx,dz,false,i*.22f);break;
            case 2: if(d<7.5f)hurt(32);break;
            case 3: if(e.pattern%2==0)shoot(e,dx,dz,true,0);else if(d<4.7f)hurt(27);break;
            default: if(e.pattern%2==0){for(int i=0;i<8;i++)shoot(e,dx,dz,false,i*(float)Math.PI/4);}
                else if(d<6.4f)hurt(34);break;
        }
    }
    void update(float dt){
        if(paused||finished)return;
        dt=Math.min(.05f,Math.max(0,dt));time+=dt;
        portalCooldown=Math.max(0,portalCooldown-dt);
        if(portalCooldown<=0&&!inDungeon&&Math.abs(z)<2&&(x<-12||x>12)){
            dungeonType=x<0?0:1;inDungeon=true;portalCooldown=2;makeArea();return;
        }
        if(portalCooldown<=0&&inDungeon&&z>19&&Math.abs(x)<3){inDungeon=false;portalCooldown=2;makeArea();return;}
        noticeTime=Math.max(0,noticeTime-dt);attack=Math.max(0,attack-dt);roll=Math.max(0,roll-dt);
        invulnerable=Math.max(0,invulnerable-dt);cooldown=Math.max(0,cooldown-dt);skillFlash=Math.max(0,skillFlash-dt);
        stamina=Math.min(100,stamina+dt*(blocking?7:19));mana=Math.min(100,mana+dt*4);
        float len=(float)Math.hypot(moveX,moveZ);
        float target=len>.05f?(sprinting&&stamina>2?1f:.6f):0f;
        locomotion+=(target-locomotion)*Math.min(1f,dt*9f);
        if(sprinting&&len>.05f&&roll<=0)stamina=Math.max(0,stamina-dt*12);
        collectLoot();
        if(roll>0){
            rollProgress=Math.min(1f,1f-roll/rollDuration);
            float speed=10.8f*(.40f+.60f*(float)Math.sin(Math.PI*rollProgress));
            move(rollX*dt*speed,rollZ*dt*speed);
        }
        else if(len>.05f){
            float angle=(float)Math.toRadians(yaw),c=(float)Math.cos(angle),s=(float)Math.sin(angle);
            float dx=(moveX*c+moveZ*s)/Math.max(1,len),dz=(-moveX*s+moveZ*c)/Math.max(1,len);
            if(attack<=0)face=angle(dx,dz);
            float speed=blocking?2.2f:attack>0?2f:sprinting&&stamina>2?8.2f:4.8f;
            move(dx*speed*dt,dz*speed*dt);
        }
        for(Enemy e:new ArrayList<>(enemies)){
            if(e.hp<=0)continue;
            e.flash=Math.max(0,e.flash-dt);e.cd=Math.max(0,e.cd-dt);
            e.phase+=dt;
            float dx=x-e.x,dz=z-e.z,d=Math.max(.01f,dist(x,z,e.x,e.z));e.face=angle(dx,dz);
            if(e.wind>0){
                e.wind-=dt;
                if(e.wind<=0){e.pattern++;resolveEnemy(e,dx,dz,d);if(!enemies.contains(e))return;e.cd=e.boss()?(e.hp<e.maxHp/2?1.25f:2.1f):1.2f;}
            }else if(d<e.reach()&&e.cd<=0){e.wind=e.boss()?.95f:.55f;}
            else if(d>e.reach()*.77f){
                float speed=e.boss()?2.3f:e.type==GOLEM?1.7f:e.type==SPEAR?3.7f:e.type==BOMB?2.6f:3.1f;
                float vx=dx/d,vz=dz/d;
                // Goblin tactical roles: flanking, retreating and zigzagging.
                if(e.type==SPEAR){
                    float flank=(float)Math.sin(e.phase*1.9f+e.x*.31f)*.55f;
                    float old=vx;vx-=flank*vz;vz+=flank*old;
                }else if(e.type==ARCHER&&d<5f){vx=-vx;vz=-vz;}
                else if(e.type==BOMB){
                    float zig=(float)Math.sin(e.phase*3.3f)*.85f;
                    float old=vx;vx-=zig*vz;vz+=zig*old;
                }
                if(!free(e.x+vx*.7f,e.z+vz*.7f,.65f)){float a=(e.x>0?1:-1);float old=vx;vx=-vz*a;vz=old*a;}
                moveEnemy(e,vx*speed*dt,vz*speed*dt);
            }
            for(Enemy other:enemies)if(other!=e&&other.hp>0){float r=dist(e.x,e.z,other.x,other.z);if(r>.001f&&r<1.25f)moveEnemy(e,(e.x-other.x)/r*dt,(e.z-other.z)/r*dt);}
        }
        for(Iterator<Shot> it=shots.iterator();it.hasNext();){
            Shot s=it.next();s.x+=s.vx*dt;s.z+=s.vz*dt;s.life-=dt;
            boolean impact=!free(s.x,s.z,.08f)||s.life<=0;
            boolean hit=(!s.bomb&&dist(x,z,s.x,s.z)<s.radius+.4f)||(s.bomb&&impact&&dist(x,z,s.x,s.z)<s.radius);
            if(impact||hit)it.remove();
            if(hit){int before=generation;hurt(s.damage);if(generation!=before)return;}
        }
        for(Iterator<Enemy> it=enemies.iterator();it.hasNext();){
            Enemy e=it.next();if(e.hp<=0){it.remove();kills++;souls+=e.boss()?100+stage*60:12+stage*5;saveRequested=true;if(e.boss()&&inDungeon){
                    dungeonCleared=true;gateOpen=true;
                    if(!dungeonRewards[dungeonType]){
                        dungeonRewards[dungeonType]=true;relics+=3;souls+=150;
                    }
                    saveRequested=true;say("Guardião derrotado! Retorne pela entrada sul.");
                }else if(e.boss()){gateOpen=true;unlocked=Math.min(4,stage+1);skillIndex=Math.max(0,unlocked-1);hp=maxHp;flasks=3;shots.clear();say(stage==4?"O Eclipse caiu. Alcance o portal.":"Guardião vencido. "+SKILLS[skillIndex]+" disponível. Vá ao portal.");}}
        }
        if(enemies.isEmpty()&&!bossSpawned){bossSpawned=true;enemies.add(new Enemy(BOSS,inDungeon?(dungeonType==0?2:1):stage,0,-15,inDungeon?240+stage*45:190+stage*95));say(inDungeon?(dungeonType==0?"Guardião das Raízes despertou!":"Oráculo da Lua despertou!"):BOSSES[stage]+" despertou!");}
        if(!inDungeon&&gateOpen&&z<-19&&Math.abs(x)<4){
            if(stage==4){finished=true;saveRequested=true;say("Limiar das Cinzas · Jornada concluída.");}
            else{stage++;checkpoint=stage;maxHp=100+stage*15;unlocked=stage;skillIndex=stage-1;makeArea();saveRequested=true;}
        }
    }
}
