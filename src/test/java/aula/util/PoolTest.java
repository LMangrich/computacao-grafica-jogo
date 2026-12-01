package aula.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import aula.TesteUtil;
import aula.jogo.Cenarios;
import aula.jogo.Mundo;
import aula.obj.Inimigo;
import aula.obj.Object3D;

/** Object Pooling: nada e criado durante o jogo, so reaproveitado. */
class PoolTest {

	@Test
	@DisplayName("obter() entrega objetos diferentes ate a capacidade e depois null")
	void capacidade() {
		Pool<Object3D> p = new Pool<>(5, () -> new Object3D(0, 0, 0));
		Set<Object3D> vistos = Collections.newSetFromMap(new IdentityHashMap<>());
		for (int i = 0; i < 5; i++) {
			Object3D o = p.obter();
			assertNotNull(o);
			assertTrue(o.vivo);
			assertTrue(vistos.add(o));
		}
		assertNull(p.obter());
		assertEquals(5, p.ativos());
	}

	@Test
	@DisplayName("recolher() compacta: so os vivos ficam em [0, ativos)")
	void recolherCompacta() {
		Pool<Object3D> p = new Pool<>(10, () -> new Object3D(0, 0, 0));
		for (int i = 0; i < 10; i++) {
			p.obter().x = i;
		}
		for (int i = 0; i < 10; i += 3) {
			p.get(i).vivo = false; // mata 0, 3, 6, 9
		}
		p.recolher();
		assertEquals(6, p.ativos());
		for (int i = 0; i < p.ativos(); i++) {
			assertTrue(p.get(i).vivo);
			assertNotEquals(0f, p.get(i).x % 3f);
		}
	}

	@Test
	@DisplayName("milhares de ciclos obter/morrer reaproveitam sempre os mesmos objetos")
	void reusoSemAlocacao() {
		Pool<Object3D> p = new Pool<>(50, () -> new Object3D(0, 0, 0));
		Set<Object3D> originais = Collections.newSetFromMap(new IdentityHashMap<>());
		for (int i = 0; i < p.capacidade(); i++) {
			originais.add(p.get(i));
		}
		Random rnd = new Random(1);
		for (int ciclo = 0; ciclo < 20000; ciclo++) {
			Object3D o = p.obter();
			if (o != null) {
				assertTrue(originais.contains(o));
			}
			if (p.ativos() > 0) {
				p.get(rnd.nextInt(p.ativos())).vivo = false;
			}
			if (ciclo % 7 == 0) {
				p.recolher();
			}
		}
	}

	@Test
	@DisplayName("uma partida de verdade nunca cria inimigos fora do pool")
	void partidaUsaSoOPool() {
		Mundo m = new Mundo(TesteUtil.camera(), 5L);
		m.subirNivelAtivo = false;
		Set<Inimigo> originais = Collections.newSetFromMap(new IdentityHashMap<>());
		for (int i = 0; i < m.inimigos.capacidade(); i++) {
			originais.add(m.inimigos.get(i));
		}
		Cenarios.estresse(m, 300);
		m.jogador.atacando = true;
		for (int f = 0; f < 60 * 20; f++) {
			m.atualizar(TesteUtil.DT);
			for (int i = 0; i < m.inimigos.ativos(); i++) {
				assertTrue(originais.contains(m.inimigos.get(i)));
			}
		}
		assertTrue(m.abates > 0);
		assertTrue(m.inimigos.ativos() <= Mundo.MAX_INIMIGOS);
	}
}
