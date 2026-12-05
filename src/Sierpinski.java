import com.jogamp.opengl.*;
import com.jogamp.opengl.awt.GLCanvas;
import com.jogamp.common.nio.Buffers;
import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public class Sierpinski implements GLEventListener {
    private int program, vao, colorLoc, vertexCount;
    private final List<Float> verts = new ArrayList<>();

    private static final String VERT_SRC =
        "#version 330 core\n" +
        "layout(location = 0) in vec2 aPos;\n" +
        "void main() { gl_Position = vec4(aPos, 0.0, 1.0); }\n";

    private static final String FRAG_SRC =
        "#version 330 core\n" +
        "uniform vec4 uColor;\n" +
        "out vec4 fragColor;\n" +
        "void main() { fragColor = uColor; }\n";

    public static void main(String[] args) {
        GLCanvas canvas = new GLCanvas(new GLCapabilities(GLProfile.get(GLProfile.GL3)));
        canvas.addGLEventListener(new Sierpinski());
        JFrame frame = new JFrame("Sierpinski Gasket");
        frame.setSize(800, 800);
        frame.add(canvas);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
        new com.jogamp.opengl.util.FPSAnimator(canvas, 60).start();
    }

    private float[] mid(float[] p, float[] q) {
        return new float[]{(p[0] + q[0]) / 2f, (p[1] + q[1]) / 2f};
    }
    
    private void divide(float[] a, float[] b, float[] c, int depth) {
        if (depth == 0) {
            addVertex(a);
            addVertex(b);
            addVertex(c);
             return;
        }
        float[] ab = mid(a, b);
        float[] bc = mid(b, c);
        float[] ca = mid(c, a);
        divide(a, ab, ca, depth - 1);
        divide(ab, b, bc, depth - 1);
        divide(ca, bc, c, depth - 1);
    }

    private void addVertex(float[] p) { verts.add(p[0]); verts.add(p[1]); }

    @Override
    public void init(GLAutoDrawable d) {
        GL3 gl = d.getGL().getGL3();

        divide(new float[]{-0.9f, -0.9f}, new float[]{0.9f, -0.9f}, new float[]{0f, 0.9f}, 6);

        float[] data = new float[verts.size()];
        for (int i = 0; i < data.length; i++) data[i] = verts.get(i);
        vertexCount = data.length / 2;

        program = gl.glCreateProgram();
        gl.glAttachShader(program, compile(gl, GL3.GL_VERTEX_SHADER, VERT_SRC));
        gl.glAttachShader(program, compile(gl, GL3.GL_FRAGMENT_SHADER, FRAG_SRC));
        gl.glLinkProgram(program);
        colorLoc = gl.glGetUniformLocation(program, "uColor");

        int[] ids = new int[1];
        gl.glGenVertexArrays(1, ids, 0);
        vao = ids[0];
        gl.glBindVertexArray(vao);
        gl.glGenBuffers(1, ids, 0);
        gl.glBindBuffer(GL.GL_ARRAY_BUFFER, ids[0]);
        gl.glBufferData(GL.GL_ARRAY_BUFFER, (long) data.length * Float.BYTES,
                        Buffers.newDirectFloatBuffer(data), GL.GL_STATIC_DRAW);
        gl.glVertexAttribPointer(0, 2, GL.GL_FLOAT, false, 0, 0);
        gl.glEnableVertexAttribArray(0);
    }

    @Override
    public void display(GLAutoDrawable d) {
        GL3 gl = d.getGL().getGL3();
        gl.glClearColor(0f, 0f, 0f, 1f);
        gl.glClear(GL.GL_COLOR_BUFFER_BIT);
        gl.glUseProgram(program);
        gl.glUniform4f(colorLoc, 0.2f, 0.8f, 1.0f, 1f);
        gl.glBindVertexArray(vao);
        gl.glDrawArrays(GL.GL_TRIANGLES, 0, vertexCount);
    }

    @Override public void reshape(GLAutoDrawable d, int x, int y, int w, int h) { }
    @Override public void dispose(GLAutoDrawable d) { }

    private int compile(GL3 gl, int type, String src) {
        int s = gl.glCreateShader(type);
        gl.glShaderSource(s, 1, new String[]{src}, null);
        gl.glCompileShader(s);
        int[] ok = new int[1];
        gl.glGetShaderiv(s, GL3.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            byte[] log = new byte[1024];
            gl.glGetShaderInfoLog(s, log.length, null, 0, log, 0);
            throw new RuntimeException(new String(log).trim());
        }
        return s;
    }
}