package aula.util;

import java.io.File;

/**
 * Acha os arquivos do jogo (shaders/, .obj, texturas) mesmo quando o programa e
 * iniciado de outra pasta (ex.: o VS Code roda a partir da raiz do workspace).
 *
 * 1) se o caminho existe a partir da pasta atual, usa ele (Eclipse, mvn exec:java);
 * 2) senao, sobe a partir da pasta das classes compiladas (target/classes ou bin/)
 *    ate achar a pasta do projeto, que e a que contem shaders/vertexShader.txt.
 */
public final class Recursos {
	private static final String MARCA = "shaders/vertexShader.txt";
	private static File raiz;
	private static boolean procurou = false;

	private Recursos() {
	}

	public static String caminho(String relativo) {
		if (new File(relativo).exists()) {
			return relativo;
		}
		File r = raizDoProjeto();
		if (r != null) {
			File f = new File(r, relativo);
			if (f.exists()) {
				return f.getPath();
			}
		}
		return relativo; // deixa o erro original (arquivo nao encontrado) aparecer
	}

	private static synchronized File raizDoProjeto() {
		if (!procurou) {
			procurou = true;
			try {
				File d = new File(Recursos.class.getProtectionDomain().getCodeSource().getLocation().toURI());
				for (int i = 0; i < 5 && d != null; i++, d = d.getParentFile()) {
					if (new File(d, MARCA).exists()) {
						raiz = d;
						break;
					}
				}
			} catch (Exception e) {
				raiz = null;
			}
		}
		return raiz;
	}
}
