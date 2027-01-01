package br.com.limiar.cinzas;

import java.util.Random;

/** Original polygonal character meshes. Armor plates, facial planes, weapons, cloth and stone. */
final class Models {
    static final int STEEL=0x74818A, DARK=0x29343A, GOLD=0xB39757, CLOTH=0x4B3437;
    static class Rig {
        Mesh body,arm,leg,weapon,shield;
        Rig(Mesh body,Mesh arm,Mesh leg,Mesh weapon,Mesh shield){
            this.body=body;this.arm=arm;this.leg=leg;this.weapon=weapon;this.shield=shield;
            for(Mesh m:new Mesh[]{body,arm,leg,weapon,shield})if(m!=null)m.upload();
        }
    }
    static Rig create(int kind,int boss){
        boolean knight=kind<0||kind==Game.BOSS, stone=kind==Game.GOLEM||(kind==Game.BOSS&&boss==2), goblin=!knight&&!stone;
        int armor=stone?0x6C7465:kind==Game.BOSS?new int[]{0x68785C,0x625878,0x6C7465,0x8A5946,0xA68A54}[boss]:knight?STEEL:0x71674B;
        int skin=goblin?0x779856:stone?0x687367:DARK;
        Mesh body=new Mesh(),arm=new Mesh(),leg=new Mesh(),weapon=new Mesh(),shield=null;
        // Tapered waist, broader upper torso, clavicle and bevelled breastplate.
        body.loft(0,0,0,new float[][]{{1.02f,.25f,.20f,0},{1.20f,.30f,.22f,0},{1.50f,.41f,.27f,0},{1.74f,.44f,.25f,0},{1.9f,.22f,.17f,0}},armor);
        body.loft(0,0,.19f,new float[][]{{1.18f,.23f,.08f,0},{1.48f,.34f,.12f,0},{1.75f,.31f,.11f,0}},stone?0x939283:GOLD);
        body.loft(0,0,0,new float[][]{{.91f,.27f,.2f,0},{1.03f,.35f,.25f,0},{1.12f,.33f,.23f,0}},DARK);
        body.box(0,1.04f,.245f,.18f,.15f,.06f,GOLD);
        // Original helmet or sculpted goblin face, not rounded limbs.
        body.loft(0,0,0,new float[][]{{1.85f,.13f,.12f,0},{1.97f,.21f,.19f,.03f},{2.22f,.24f,.21f,0},{2.39f,.18f,.17f,-.04f},{2.45f,.05f,.08f,-.04f}},knight?armor:skin);
        if(goblin){
            for(int s:new int[]{-1,1}){
                body.tri(Mesh.p(s*.16f,2.29f,.03f),Mesh.p(s*.53f,2.45f,-.02f),Mesh.p(s*.23f,2.05f,.02f),skin,1);
                body.tri(Mesh.p(s*.16f,2.29f,-.05f),Mesh.p(s*.23f,2.05f,-.05f),Mesh.p(s*.53f,2.45f,-.02f),skin,.85f);
                body.box(s*.106f,2.20f,.206f,.10f,.045f,.025f,0xE1B456);
            }
            body.loft(0,0,0,new float[][]{{2.02f,.10f,.11f,.20f},{2.16f,.07f,.12f,.23f},{2.21f,.045f,.06f,.20f}},skin);
        } else {
            body.box(0,2.18f,.207f,.32f,.064f,.035f,0x141B20);
            body.box(0,2.18f,.228f,.23f,.018f,.022f,kind<0?0xAFD4C8:0xDDA35F);
            for(int s:new int[]{-1,1})body.stone(s*.18f,2.04f,.135f,.12f,.25f,.17f,armor);
        }
        if(knight&&!stone){
            // Draped cloak; angled panels rather than a rectangular slab.
            int cloth=boss==1?0x544369:boss==4?0x55452F:CLOTH;
            for(int j=0;j<8;j++){
                float a=-.36f+j*.09f,b=a+.09f;
                body.quad(Mesh.p(a,1.78f,-.22f),Mesh.p(a*1.5f,.28f,-.49f-.04f*(j%2)),Mesh.p(b*1.5f,.24f,-.49f-.04f*((j+1)%2)),Mesh.p(b,1.78f,-.22f),cloth,.85f+(j%2)*.17f);
            }
        }
        if(kind==Game.BOSS){ // silhouettes differ by boss
            int n=boss==4?5:boss==0?2:boss==2?4:3;
            for(int i=0;i<n;i++){float x=(i-(n-1)*.5f)*.14f;
                body.loft(x,2.26f,0,new float[][]{{0,.065f,.075f,0},{.14f,.07f,.065f,0},{.37f+(i%2)*.19f,.005f,.008f,-.05f}},boss==1?0xB99FD9:GOLD);}
        }
        arm.loft(0,0,0,new float[][]{{-.81f,.09f,.11f,0},{-.66f,.14f,.14f,0},{-.32f,.12f,.11f,0},{-.10f,.17f,.17f,0},{.10f,.23f,.20f,0},{.20f,.15f,.15f,0}},armor);
        arm.loft(0,0,0,new float[][]{{-.80f,.09f,.10f,0},{-.67f,.14f,.14f,0},{-.37f,.125f,.13f,0}},stone?0x8F9382:DARK);
        arm.stone(0,-.88f,0,.18f,.21f,.20f,goblin?skin:GOLD);
        leg.loft(0,0,0,new float[][]{{-.92f,.14f,.20f,.07f},{-.78f,.15f,.17f,.025f},{-.47f,.15f,.15f,0},{-.22f,.17f,.16f,0},{0,.18f,.18f,0}},armor);
        leg.stone(0,-.94f,.10f,.30f,.16f,.42f,DARK);
        leg.stone(0,-.46f,.09f,.23f,.20f,.19f,GOLD);
        if(kind==Game.SPEAR){weapon.box(0,.33f,0,.07f,2.18f,.07f,0x70543C);weapon.loft(0,0,0,new float[][]{{1.38f,.065f,.05f,0},{1.57f,.17f,.065f,0},{1.97f,.002f,.004f,0}},STEEL);}
        else if(kind==Game.ARCHER){ // fantasy energy caster
            weapon.stone(0,.20f,0,.18f,.55f,.2f,DARK);weapon.loft(0,0,0,new float[][]{{.45f,.15f,.11f,0},{.67f,.20f,.16f,0},{.94f,.015f,.015f,0}},0x8ED8D1);
        }else if(kind==Game.BOMB){weapon.stone(0,.10f,0,.36f,.48f,.36f,0xC17A43);}
        else if(stone){weapon.stone(0,.11f,0,.35f,.38f,.38f,armor);}
        else{
            weapon.box(0,.05f,0,.10f,.35f,.10f,DARK);weapon.box(0,.25f,0,.46f,.09f,.16f,GOLD);
            weapon.loft(0,0,0,new float[][]{{.28f,.11f,.045f,0},{.52f,.16f,.06f,0},{1.31f,.14f,.05f,0},{1.64f,.005f,.004f,0}},STEEL);
            if(kind<0||boss==0||boss==3){shield=new Mesh();shield.loft(0,0,.06f,new float[][]{{-.58f,.05f,.055f,0},{-.37f,.27f,.06f,0},{.28f,.33f,.075f,0},{.55f,.22f,.06f,0}},GOLD);shield.loft(0,0,.13f,new float[][]{{-.42f,.05f,.025f,0},{-.25f,.21f,.045f,0},{.30f,.24f,.045f,0},{.44f,.16f,.025f,0}},DARK);}
        }
        return new Rig(body,arm,leg,weapon,shield);
    }
    static Mesh area(Game g){
        Mesh m=new Mesh();Random r=new Random(924+g.stage);
        int stone=new int[]{0x56635B,0x545866,0x756B61,0x586650,0x665C70}[g.stage];
        m.box(0,-.30f,0,34,.5f,46,0x383B39);
        for(int x=-16;x<=16;x+=2)for(int z=-22;z<=22;z+=2){
            int v=r.nextInt(24)+30;int c=(v<<16)|((v+6)<<8)|(v+4);
            m.box(x,-.025f,z,1.94f,.07f,1.94f,c);
        }
        for(int x=-16;x<=16;x+=2)for(int s:new int[]{-1,1})for(int h=0;h<4;h++)
            m.stone(x,h*.75f+.375f,s*22.3f,1.94f,.73f,.8f,stone);
        for(int z=-22;z<=22;z+=2)for(int s:new int[]{-1,1})for(int h=0;h<4;h++)
            m.stone(s*16.3f,h*.75f+.375f,z,.8f,.73f,1.94f,stone);
        for(Game.Wall w:g.walls){
            int rows=Math.max(1,(int)(w.h/.55f)),cols=Math.max(1,(int)(w.w/.9f));
            for(int y=0;y<rows;y++)for(int i=0;i<cols;i++)
                m.stone(w.x-w.w/2+(i+.5f)*w.w/cols,(y+.5f)*w.h/rows,w.z,w.w/cols*.985f,w.h/rows*.98f,w.d,stone);
            m.stone(w.x,w.h+.13f,w.z,w.w+.24f,.26f,w.d+.24f,0x777866);
            if(w.h>6)for(int i=-1;i<=1;i++)m.box(w.x+i*w.w/3,w.h+.48f,w.z,w.w/4,.70f,w.d,stone);
        }
        // Gate arch in the north, altar in the south and stone inlays.
        for(int s:new int[]{-1,1}){for(int h=0;h<7;h++)m.stone(s*3.1f,h*.67f+.34f,-21,1.0f,.65f,1.4f,stone);}
        for(int i=0;i<11;i++){double a=Math.PI*i/10;float x=(float)Math.cos(a)*3.1f,y=4.6f+(float)Math.sin(a)*2.4f;m.stone(x,y,-21,.99f,.80f,1.4f,stone);}
        m.stone(0,.18f,18,2.8f,.35f,2.6f,stone);m.stone(0,.53f,18,1.75f,.38f,1.6f,0x877B52);
        for(int i=0;i<20;i++){double a=2*Math.PI*i/20;float x=(float)Math.cos(a)*6,z=-13+(float)Math.sin(a)*6;m.box(x,.025f,z,.45f,.08f,.45f,0x7C7657);}
        m.upload();return m;
    }
}
