package aula.shaders;

public class StaticShader extends ShaderProgram{
	
	private static final String VERTEX_FILE = "./shaders/vertexShader.txt";
	private static final String FRAGMENT_FILE = "./shaders/fragmentShader.txt";
	
	public StaticShader() {
		super(aula.util.Recursos.caminho(VERTEX_FILE), aula.util.Recursos.caminho(FRAGMENT_FILE));
	}

	@Override
	protected void bindAttributes() {
		super.bindAttribute(0, "position");
		super.bindAttribute(1, "cor");
		super.bindAttribute(2, "normal");
		super.bindAttribute(3, "textuv");
	}
	

}

