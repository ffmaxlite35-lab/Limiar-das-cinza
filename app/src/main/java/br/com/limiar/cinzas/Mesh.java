package br.com.limiar.cinzas;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;

/** Triangle meshes with flat geometric normals and baked material colors. */
final class Mesh {
    private float[] data = new float[8192];
    private int size, buffer, count;
    void vertex(float[] p,float nx,float ny,float nz,int color,float shade){
        if(size+9>data.length)data=Arrays.copyOf(data,data.length*2);
        data[size++]=p[0];data[size++]=p[1];data[size++]=p[2];
        data[size++]=nx;data[size++]=ny;data[size++]=nz;
        data[size++]=((color>>16)&255)/255f*shade;
        data[size++]=((color>>8)&255)/255f*shade;
        data[size++]=(color&255)/255f*shade;
    }
    void tri(float[] a,float[] b,float[] c,int color,float shade){
        float ux=b[0]-a[0],uy=b[1]-a[1],uz=b[2]-a[2],vx=c[0]-a[0],vy=c[1]-a[1],vz=c[2]-a[2];
        float nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;
        float l=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);if(l<.00001f)return;
        vertex(a,nx/l,ny/l,nz/l,color,shade);vertex(b,nx/l,ny/l,nz/l,color,shade);vertex(c,nx/l,ny/l,nz/l,color,shade);
    }
    void quad(float[] a,float[] b,float[] c,float[] d,int color,float shade){tri(a,b,c,color,shade);tri(a,c,d,color,shade);}
    static float[] p(float x,float y,float z){return new float[]{x,y,z};}
    /** Beveled/chamfered profile loft. Rings describe y, half-width, half-depth and center z. Not a sphere. */
    void loft(float x,float y,float z,float[][] rings,int color){
        float[][][] points=new float[rings.length][8][];
        float[] px={-.68f,.68f,1,1,.68f,-.68f,-1,-1};
        float[] pz={1,1,.55f,-.55f,-1,-1,-.55f,.55f};
        for(int i=0;i<rings.length;i++)for(int j=0;j<8;j++)points[i][j]=p(x+rings[i][1]*px[j],y+rings[i][0],z+rings[i][3]+rings[i][2]*pz[j]);
        for(int i=0;i<rings.length-1;i++)for(int j=0;j<8;j++){
            int k=(j+1)%8;quad(points[i][j],points[i][k],points[i+1][k],points[i+1][j],color,1-(j%3)*.065f);
        }
        int end=rings.length-1;for(int j=1;j<7;j++){tri(points[0][0],points[0][j+1],points[0][j],color,.75f);tri(points[end][0],points[end][j],points[end][j+1],color,1.06f);}
    }
    void box(float x,float y,float z,float w,float h,float d,int color){
        float l=x-w/2,r=x+w/2,b=y-h/2,t=y+h/2,n=z-d/2,f=z+d/2;
        quad(p(l,b,f),p(r,b,f),p(r,t,f),p(l,t,f),color,1);
        quad(p(r,b,n),p(l,b,n),p(l,t,n),p(r,t,n),color,.85f);
        quad(p(r,b,f),p(r,b,n),p(r,t,n),p(r,t,f),color,.92f);
        quad(p(l,b,n),p(l,b,f),p(l,t,f),p(l,t,n),color,.82f);
        quad(p(l,t,f),p(r,t,f),p(r,t,n),p(l,t,n),color,1.12f);
        quad(p(l,b,n),p(r,b,n),p(r,b,f),p(l,b,f),color,.72f);
    }
    void stone(float x,float y,float z,float w,float h,float d,int color){
        loft(x,y-h/2,z,new float[][]{{0,w*.43f,d*.42f,0},{h*.13f,w*.5f,d*.5f,0},{h*.85f,w*.5f,d*.5f,0},{h,w*.4f,d*.41f,0}},color);
    }
    void upload(){
        if(buffer!=0)release();
        int[] id={0};GLES20.glGenBuffers(1,id,0);buffer=id[0];count=size/9;
        FloatBuffer f=ByteBuffer.allocateDirect(size*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        f.put(data,0,size).position(0);GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,buffer);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER,size*4,f,GLES20.GL_STATIC_DRAW);
        data=null;
    }
    void draw(int position,int normal,int color){
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER,buffer);
        GLES20.glVertexAttribPointer(position,3,GLES20.GL_FLOAT,false,36,0);
        GLES20.glVertexAttribPointer(normal,3,GLES20.GL_FLOAT,false,36,12);
        GLES20.glVertexAttribPointer(color,3,GLES20.GL_FLOAT,false,36,24);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,count);
    }
    void release(){if(buffer!=0){GLES20.glDeleteBuffers(1,new int[]{buffer},0);buffer=0;}}
}
