package aula.jogo;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.NULL;

import java.nio.IntBuffer;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWKeyCallbackI;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

/** Janela GLFW com contexto OpenGL (igual ao trabalho anterior + vsync opcional e redimensionar). */
public class Janela {
	private final long window;
	private int fbLargura;
	private int fbAltura;
	private boolean redimensionada = false;

	public Janela(int largura, int altura, String titulo, GLFWKeyCallbackI controles, boolean vsync) {
		GLFWErrorCallback.createPrint(System.err).set();

		if (!glfwInit())
			throw new IllegalStateException("Unable to initialize GLFW");

		glfwDefaultWindowHints();
		glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
		glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);

		window = glfwCreateWindow(largura, altura, titulo, NULL, NULL);
		if (window == NULL)
			throw new RuntimeException("Failed to create the GLFW window");

		glfwSetKeyCallback(window, controles);

		try (MemoryStack stack = stackPush()) {
			IntBuffer pWidth = stack.mallocInt(1);
			IntBuffer pHeight = stack.mallocInt(1);
			glfwGetWindowSize(window, pWidth, pHeight);

			GLFWVidMode vidmode = glfwGetVideoMode(glfwGetPrimaryMonitor());
			if (vidmode != null) {
				glfwSetWindowPos(window, (vidmode.width() - pWidth.get(0)) / 2,
						(vidmode.height() - pHeight.get(0)) / 2);
			}
		}

		glfwMakeContextCurrent(window);
		glfwSwapInterval(vsync ? 1 : 0); // 1 = v-sync (FPS = taxa do monitor), 0 = livre (benchmark)
		glfwShowWindow(window);

		GL.createCapabilities();

		// tamanho real em pixels (pode ser diferente da janela em telas HiDPI)
		try (MemoryStack stack = stackPush()) {
			IntBuffer w = stack.mallocInt(1);
			IntBuffer h = stack.mallocInt(1);
			glfwGetFramebufferSize(window, w, h);
			fbLargura = w.get(0);
			fbAltura = h.get(0);
		}
		glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
			if (w > 0 && h > 0) {
				fbLargura = w;
				fbAltura = h;
				redimensionada = true;
			}
		});
	}

	public void definirCliqueMouse(org.lwjgl.glfw.GLFWMouseButtonCallbackI callback) {
		glfwSetMouseButtonCallback(window, callback);
	}

	public int largura() {
		return fbLargura;
	}

	public int altura() {
		return fbAltura;
	}

	/** true uma unica vez depois de cada mudanca de tamanho. */
	public boolean consumirRedimensionamento() {
		boolean r = redimensionada;
		redimensionada = false;
		return r;
	}

	public boolean deveFechar() {
		return glfwWindowShouldClose(window);
	}

	public void setTitulo(String titulo) {
		glfwSetWindowTitle(window, titulo);
	}

	/** Mostra o frame desenhado e processa os eventos (teclado chama Controles aqui). */
	public void trocarBuffers() {
		glfwSwapBuffers(window);
		glfwPollEvents();
	}

	public void destruir() {
		glfwFreeCallbacks(window);
		glfwDestroyWindow(window);
		glfwTerminate();
		GLFWErrorCallback cb = glfwSetErrorCallback(null);
		if (cb != null) {
			cb.free();
		}
	}
}
