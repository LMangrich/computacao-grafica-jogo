package aula.Model;

import static org.lwjgl.opengl.GL20.*;

import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;

/**
 * Quadrado de -1 a +1 no plano XY (z = 0), no mesmo formato do VboCube
 * (atributos 0 = posicao, 1 = cor, 3 = uv). Usado no chao, na aura, nas
 * sombras e no HUD.
 *
 * O vertexShader troca as coordenadas de textura: uv = (textuv.y, 1 - textuv.x).
 * Para a imagem aparecer em pe, cada vertice recebe textuv = (1 - v, u), onde
 * (u, v) e a coordenada desejada na imagem (v = 0 na linha de cima).
 */
public class VboQuad extends Model {
	int vbo_vertex_handle;
	int vbo_color_handle;
	int vbo_texture_handle;

	int vertices = 6;
	int vertex_size = 3;
	int color_size = 3;
	int texture_size = 2;

	@Override
	public void load() {
		float[] posicoes = {
			-1f, -1f, 0f,   1f, -1f, 0f,   1f, 1f, 0f,
			 1f,  1f, 0f,  -1f,  1f, 0f,  -1f, -1f, 0f,
		};
		float[] cores = new float[vertices * color_size];
		java.util.Arrays.fill(cores, 1f);
		// inf-esq (0,1) inf-dir (1,1) sup-dir (1,0) | sup-dir sup-esq (0,0) inf-esq, convertidos para (1-v, u)
		float[] uvs = {
			0f, 0f,   0f, 1f,   1f, 1f,
			1f, 1f,   1f, 0f,   0f, 0f,
		};

		vbo_vertex_handle = criarVbo(posicoes);
		vbo_color_handle = criarVbo(cores);
		vbo_texture_handle = criarVbo(uvs);
	}

	private static int criarVbo(float[] dados) {
		FloatBuffer buffer = BufferUtils.createFloatBuffer(dados.length);
		buffer.put(dados).flip();
		int handle = glGenBuffers();
		glBindBuffer(GL_ARRAY_BUFFER, handle);
		glBufferData(GL_ARRAY_BUFFER, buffer, GL_STATIC_DRAW);
		glBindBuffer(GL_ARRAY_BUFFER, 0);
		return handle;
	}

	@Override
	public void draw() {
		glBindBuffer(GL_ARRAY_BUFFER, vbo_vertex_handle);
		glEnableVertexAttribArray(0);
		glVertexAttribPointer(0, vertex_size, GL_FLOAT, false, 0, 0);

		glBindBuffer(GL_ARRAY_BUFFER, vbo_color_handle);
		glEnableVertexAttribArray(1);
		glVertexAttribPointer(1, color_size, GL_FLOAT, false, 0, 0);

		glBindBuffer(GL_ARRAY_BUFFER, vbo_texture_handle);
		glEnableVertexAttribArray(3);
		glVertexAttribPointer(3, texture_size, GL_FLOAT, false, 0, 0);

		glDrawArrays(GL_TRIANGLES, 0, vertices);
	}
}
