package com.t.assistant;

import android.app.Activity;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class RobotActivity extends Activity {
    private GLSurfaceView surface;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(0xFF101426);

        TextView title = new TextView(this);
        title.setText("T • 3D ROBOT");
        title.setTextColor(0xFFAAA0FF);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        title.setPadding(12, 18, 12, 18);
        layout.addView(title);

        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(2);
        surface.setRenderer(new RobotRenderer());
        surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        layout.addView(surface, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView info = new TextView(this);
        info.setText("Merhaba! Ben T. 3D robot görünümündeyim.");
        info.setTextColor(0xFFFFFFFF);
        info.setGravity(Gravity.CENTER);
        info.setPadding(12, 16, 12, 22);
        layout.addView(info);
        setContentView(layout);
    }

    @Override protected void onPause() {
        super.onPause();
        if (surface != null) surface.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (surface != null) surface.onResume();
    }

    private static class RobotRenderer implements GLSurfaceView.Renderer {
        private static final String VERTEX =
                "uniform mat4 uMVP; attribute vec4 aPosition;" +
                "void main(){ gl_Position = uMVP * aPosition; }";
        private static final String FRAGMENT =
                "precision mediump float; uniform vec4 uColor;" +
                "void main(){ gl_FragColor = uColor; }";

        private final float[] projection = new float[16];
        private final float[] view = new float[16];
        private final float[] model = new float[16];
        private final float[] mvp = new float[16];
        private FloatBuffer vertices;
        private ShortBuffer indices;
        private int indexCount;
        private int program;
        private int positionHandle;
        private int matrixHandle;
        private int colorHandle;
        private long startTime;

        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            GLES20.glClearColor(0.055f, 0.075f, 0.14f, 1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            program = createProgram(VERTEX, FRAGMENT);
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
            matrixHandle = GLES20.glGetUniformLocation(program, "uMVP");
            colorHandle = GLES20.glGetUniformLocation(program, "uColor");
            createSphere();
            startTime = System.currentTimeMillis();
        }

        @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
            GLES20.glViewport(0, 0, width, height);
            float ratio = (float) width / Math.max(1, height);
            Matrix.perspectiveM(projection, 0, 42f, ratio, 0.1f, 100f);
            Matrix.setLookAtM(view, 0, 0f, 0.2f, 7f, 0f, 0f, 0f, 0f, 1f, 0f);
        }

        @Override public void onDrawFrame(GL10 gl) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            vertices.position(0);
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT,
                    false, 12, vertices);
            GLES20.glEnableVertexAttribArray(positionHandle);

            float t = (System.currentTimeMillis() - startTime) / 1000f;
            float sway = (float) Math.sin(t * 1.4f) * 0.045f;
            drawPart(0f, 0.85f, 0f, 0.48f, 0.62f, 0.28f,
                    0.30f, 0.72f, 1f);
            drawPart(0f, 1.72f, 0f, 0.34f, 0.36f, 0.31f,
                    0.55f, 0.82f, 1f);
            drawPart(-0.13f, 1.78f, 0.285f, 0.055f, 0.065f, 0.035f,
                    0.15f, 0.95f, 1f);
            drawPart(0.13f, 1.78f, 0.285f, 0.055f, 0.065f, 0.035f,
                    0.15f, 0.95f, 1f);
            drawPart(-0.59f, 0.98f + sway, 0f, 0.16f, 0.52f, 0.17f,
                    0.36f, 0.48f, 0.95f);
            drawPart(0.59f, 0.98f - sway, 0f, 0.16f, 0.52f, 0.17f,
                    0.36f, 0.48f, 0.95f);
            drawPart(-0.25f, -0.02f, 0f, 0.19f, 0.55f, 0.21f,
                    0.25f, 0.38f, 0.85f);
            drawPart(0.25f, -0.02f, 0f, 0.19f, 0.55f, 0.21f,
                    0.25f, 0.38f, 0.85f);
            drawPart(0f, 0.87f, 0.285f, 0.12f, 0.12f, 0.035f,
                    0.12f, 0.95f, 0.78f);
        }

        private void drawPart(float x, float y, float z, float sx, float sy,
                              float sz, float red, float green, float blue) {
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, x, y, z);
            Matrix.scaleM(model, 0, sx, sy, sz);
            Matrix.multiplyMM(mvp, 0, view, 0, model, 0);
            Matrix.multiplyMM(mvp, 0, projection, 0, mvp, 0);
            GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvp, 0);
            GLES20.glUniform4f(colorHandle, red, green, blue, 1f);
            indices.position(0);
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount,
                    GLES20.GL_UNSIGNED_SHORT, indices);
        }

        private void createSphere() {
            int rings = 18;
            int sectors = 24;
            float[] data = new float[(rings + 1) * (sectors + 1) * 3];
            int p = 0;
            for (int r = 0; r <= rings; r++) {
                double v = Math.PI * r / rings;
                for (int s = 0; s <= sectors; s++) {
                    double u = 2.0 * Math.PI * s / sectors;
                    data[p++] = (float) (Math.sin(v) * Math.cos(u));
                    data[p++] = (float) Math.cos(v);
                    data[p++] = (float) (Math.sin(v) * Math.sin(u));
                }
            }
            short[] faces = new short[rings * sectors * 6];
            p = 0;
            for (int r = 0; r < rings; r++) {
                for (int s = 0; s < sectors; s++) {
                    short a = (short) (r * (sectors + 1) + s);
                    short b = (short) (a + sectors + 1);
                    faces[p++] = a; faces[p++] = b; faces[p++] = (short) (a + 1);
                    faces[p++] = (short) (a + 1); faces[p++] = b;
                    faces[p++] = (short) (b + 1);
                }
            }
            vertices = ByteBuffer.allocateDirect(data.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            vertices.put(data).position(0);
            indices = ByteBuffer.allocateDirect(faces.length * 2)
                    .order(ByteOrder.nativeOrder()).asShortBuffer();
            indices.put(faces).position(0);
            indexCount = faces.length;
        }

        private int createProgram(String vertex, String fragment) {
            int vs = compileShader(GLES20.GL_VERTEX_SHADER, vertex);
            int fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragment);
            int result = GLES20.glCreateProgram();
            GLES20.glAttachShader(result, vs);
            GLES20.glAttachShader(result, fs);
            GLES20.glLinkProgram(result);
            int[] status = new int[1];
            GLES20.glGetProgramiv(result, GLES20.GL_LINK_STATUS, status, 0);
            if (status[0] == 0) {
                String error = GLES20.glGetProgramInfoLog(result);
                GLES20.glDeleteProgram(result);
                throw new RuntimeException("OpenGL program error: " + error);
            }
            GLES20.glDeleteShader(vs);
            GLES20.glDeleteShader(fs);
            return result;
        }

        private int compileShader(int type, String source) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, source);
            GLES20.glCompileShader(shader);
            int[] status = new int[1];
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
            if (status[0] == 0) {
                String error = GLES20.glGetShaderInfoLog(shader);
                GLES20.glDeleteShader(shader);
                throw new RuntimeException("OpenGL shader error: " + error);
            }
            return shader;
        }
    }
}
