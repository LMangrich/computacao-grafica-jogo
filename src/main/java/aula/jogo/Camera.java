package aula.jogo;

import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glUniformMatrix4fv;

import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import org.lwjgl.util.vector.Vector4f;

import aula.obj.Object3D;
import aula.shaders.ShaderProgram;

/**
 * Camera travada no centro do jogador, olhando o chao de cima com inclinacao.
 *
 *   view = T(0, 0, -DISTANCIA) * Rx(INCLINACAO) * T(-alvo)
 *
 * Toda a matematica (matrizes, "esta na tela?", area visivel do chao, raio do
 * anel de nascimento) e Java puro; so aplicar() conversa com o OpenGL.
 */
public class Camera {
	public static final float INCLINACAO = (float) Math.toRadians(65);
	public static final float DISTANCIA = 22f;
	/** tan(metade do campo de visao vertical). */
	public static final float TAN_MEIO_FOV = 0.36f;
	public static final float PERTO = 0.5f;
	public static final float LONGE = 100f;
	/** Distancia extra alem do canto visivel mais distante, para o inimigo nascer fora da tela. */
	public static final float MARGEM_SPAWN = 1.5f;

	private static final Vector3f EIXO_X = new Vector3f(1, 0, 0);

	public float alvoX = 0;
	public float alvoZ = 0;
	private int largura;
	private int altura;
	private final Matrix4f projecao = new Matrix4f();
	private final Matrix4f visao = new Matrix4f();
	private final Matrix4f pv = new Matrix4f();
	private final Vector3f tmp = new Vector3f();
	/** Cantos da area visivel do chao, relativos ao alvo: sup-esq, sup-dir, inf-dir, inf-esq. */
	private final float[] cantoX = new float[4];
	private final float[] cantoZ = new float[4];
	private float raioSpawn;
	private final FloatBuffer buffer = BufferUtils.createFloatBuffer(16);

	public Camera(int largura, int altura) {
		definirTela(largura, altura);
	}

	/** Chamado no inicio e quando a janela muda de tamanho (muda a proporcao). */
	public void definirTela(int largura, int altura) {
		this.largura = Math.max(1, largura);
		this.altura = Math.max(1, altura);
		float aspecto = (float) this.largura / this.altura;
		float t = TAN_MEIO_FOV * PERTO;
		float r = t * aspecto;
		setFrustum(projecao, -r, r, -t, t, PERTO, LONGE);
		calcularAreaVisivel();
		atualizarMatrizes();
	}

	/** Trava a camera no centro do objeto (o jogador). */
	public void seguir(Object3D alvo) {
		alvoX = alvo.x;
		alvoZ = alvo.z;
		atualizarMatrizes();
	}

	private void atualizarMatrizes() {
		visao.setIdentity();
		tmp.set(0, 0, -DISTANCIA);
		visao.translate(tmp);
		visao.rotate(INCLINACAO, EIXO_X);
		tmp.set(-alvoX, 0, -alvoZ);
		visao.translate(tmp);
		Matrix4f.mul(projecao, visao, pv);
	}

	/** O ponto (x, 0, z) do chao aparece na tela? (projeta e testa |x|,|y| <= w no clip space) */
	public boolean naTela(float x, float z) {
		return naTela(x, 0f, z);
	}

	public boolean naTela(float x, float y, float z) {
		float cx = pv.m00 * x + pv.m10 * y + pv.m20 * z + pv.m30;
		float cy = pv.m01 * x + pv.m11 * y + pv.m21 * z + pv.m31;
		float cw = pv.m03 * x + pv.m13 * y + pv.m23 * z + pv.m33;
		return cw > 0 && Math.abs(cx) <= cw && Math.abs(cy) <= cw;
	}

	/** Coordenadas normalizadas (NDC, -1..1) de um ponto do mundo. */
	public float[] paraNdc(float x, float y, float z) {
		float cx = pv.m00 * x + pv.m10 * y + pv.m20 * z + pv.m30;
		float cy = pv.m01 * x + pv.m11 * y + pv.m21 * z + pv.m31;
		float cw = pv.m03 * x + pv.m13 * y + pv.m23 * z + pv.m33;
		return new float[] { cx / cw, cy / cw };
	}

	/**
	 * Desprojeta os 4 cantos da tela (NDC) e intersecta cada raio com o chao y = 0.
	 * Isso da o trapezio visivel do chao. O raio do anel de nascimento e a distancia
	 * do alvo ao canto mais distante + margem: qualquer ponto desse anel esta fora da tela.
	 */
	private void calcularAreaVisivel() {
		float ax = alvoX;
		float az = alvoZ;
		alvoX = 0;
		alvoZ = 0;
		atualizarMatrizes();
		Matrix4f inv = Matrix4f.invert(pv, new Matrix4f());
		float[][] ndc = { { -1, 1 }, { 1, 1 }, { 1, -1 }, { -1, -1 } };
		float maior = 0;
		for (int k = 0; k < 4; k++) {
			Vector4f pn = desprojetar(inv, ndc[k][0], ndc[k][1], -1f);
			Vector4f pf = desprojetar(inv, ndc[k][0], ndc[k][1], 1f);
			float t = (pf.y < 0) ? pn.y / (pn.y - pf.y) : 1f; // onde o raio cruza y = 0
			cantoX[k] = pn.x + (pf.x - pn.x) * t;
			cantoZ[k] = pn.z + (pf.z - pn.z) * t;
			maior = Math.max(maior, (float) Math.hypot(cantoX[k], cantoZ[k]));
		}
		raioSpawn = maior + MARGEM_SPAWN;
		alvoX = ax;
		alvoZ = az;
	}

	private static Vector4f desprojetar(Matrix4f inv, float x, float y, float z) {
		Vector4f v = Matrix4f.transform(inv, new Vector4f(x, y, z, 1f), null);
		v.x /= v.w;
		v.y /= v.w;
		v.z /= v.w;
		v.w = 1f;
		return v;
	}

	public float raioSpawn() {
		return raioSpawn;
	}

	public float cantoX(int k) {
		return alvoX + cantoX[k];
	}

	public float cantoZ(int k) {
		return alvoZ + cantoZ[k];
	}

	public float minX() {
		return alvoX + Math.min(Math.min(cantoX[0], cantoX[1]), Math.min(cantoX[2], cantoX[3]));
	}

	public float maxX() {
		return alvoX + Math.max(Math.max(cantoX[0], cantoX[1]), Math.max(cantoX[2], cantoX[3]));
	}

	public float minZ() {
		return alvoZ + Math.min(Math.min(cantoZ[0], cantoZ[1]), Math.min(cantoZ[2], cantoZ[3]));
	}

	public float maxZ() {
		return alvoZ + Math.max(Math.max(cantoZ[0], cantoZ[1]), Math.max(cantoZ[2], cantoZ[3]));
	}

	public int largura() {
		return largura;
	}

	public int altura() {
		return altura;
	}

	/**
	 * Chao infinito: em vez de um mapa enorme, desenha-se uma grade fixa de tiles
	 * que comeca em coord - (coord mod tam). O modulo e "sempre positivo"
	 * (((c % t) + t) % t) para funcionar tambem com coordenadas negativas.
	 */
	public static float origemTile(float coord, float tam) {
		float resto = ((coord % tam) + tam) % tam;
		return coord - resto;
	}

	// ======================= OpenGL =======================

	public void aplicar(ShaderProgram shader) {
		enviar(shader, "projection", projecao);
		enviar(shader, "view", visao);
	}

	private void enviar(ShaderProgram shader, String uniform, Matrix4f m) {
		buffer.clear();
		m.storeTranspose(buffer);
		buffer.flip();
		glUniformMatrix4fv(glGetUniformLocation(shader.programID, uniform), false, buffer);
	}

	private static void setFrustum(Matrix4f m, float l, float r, float b, float t, float n, float f) {
		m.setZero();
		m.m00 = 2 * n / (r - l);
		m.m11 = 2 * n / (t - b);
		m.m20 = (r + l) / (r - l);
		m.m21 = (t + b) / (t - b);
		m.m22 = -(f + n) / (f - n);
		m.m23 = -1;
		m.m32 = -(2 * f * n) / (f - n);
		m.m33 = 0;
	}
}
