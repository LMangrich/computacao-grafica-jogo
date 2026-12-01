# trab_sobrevivencia — sobrevivência contra hordas (MVP com colisão)

Base: `trab_movimentacao_M2`. Jogo de sobrevivência por tempo no estilo "reverse bullet hell": o jogador anda e **ataca com o clique** (ou Espaço), e ondas cada vez maiores de inimigos vêm na direção dele. Cada arma tem seu tempo de recarga: um clique faz atacar todas as armas que estão prontas. A exceção é a Aura, que fere sozinha quem chega perto. Sobreviva 5 minutos.

Reaproveitado **sem alteração** do trabalho anterior: `shaders/vertexShader.txt`, `shaders/fragmentShader.txt`, `ObjModel` (leitor de .obj), `VboCube`, `Model`, `ShaderProgram`, `TextureLoader`, `Face3D`, `Vector2f`, `Vector3f`. No `StaticShader` mudou uma linha: os caminhos dos shaders passam por `Recursos.caminho(...)`, para o jogo achar seus arquivos mesmo quando é iniciado de outra pasta. Os modelos são placeholders: o jogador é o `x-35_obj.obj` (com `x35text.jpg`), o inimigo elite é o `tank.obj` e o resto são cubos do `VboCube` com texturas geradas por código.

## 1. Como rodar

- **Eclipse:** importar como projeto Maven existente e executar `aula.Main3D` (igual ao trabalho anterior; a pasta de trabalho é a raiz do projeto, onde estão `shaders/` e os `.obj`).
- **VS Code:** na aba *Run and Debug* (Ctrl+Shift+D), escolher **"Sobrevivência (trab_sobrevivencia)"** e apertar F5. As configurações ficam em `.vscode/launch.json` na raiz do workspace, já com a pasta de trabalho certa para cada projeto. Se o editor mostrar *"non-project file"* nos arquivos deste projeto, use Ctrl+Shift+P → **Java: Clean Java Language Server Workspace** → *Reload and delete* para o VS Code importar o `pom.xml`.
- **Terminal:** `mvn compile exec:java`

| Tecla | Ação |
|---|---|
| `W A S D` ou setas | andar |
| clique esquerdo ou `Espaço` | atacar com as armas prontas (segurar ataca de novo assim que cada recarga acaba); a Aura não precisa de clique |
| `1` `2` `3` | escolher a melhoria na tela de subir de nível |
| `R` | jogar de novo (depois de vitória ou derrota) |
| `F12` | salvar a tela em `captura_N.png` |
| `ESC` | sair |

Opções de linha de comando (`mvn compile exec:java -Dexec.args="..."`):

| Opção | Efeito |
|---|---|
| `--benchmark [s]` | autopiloto no cenário de estresse, v-sync desligado, imprime o relatório de FPS (padrão 15 s) |
| `--sem-vsync` | joga sem v-sync (o título mostra o FPS máximo da máquina) |
| `--duracao N` | vitória aos N segundos (para demonstração) |
| `--autopiloto`, `--segundos N` | o computador joga sozinho; fecha depois de N s |
| `--captura T arq.png`, `--captura-levelup arq.png` | salvam a tela no segundo T / na primeira tela de nível |

## 2. Estrutura

Mesma organização de pacotes do `trab_movimentacao_M2` (`jogo`, `fisica`, `Model`, `obj`, `shaders`, `util`), mais um pacote para cada sistema novo:

```
src/main/java/aula/
├── Main3D.java            main + opções de linha de comando
├── jogo/      Jogo.java        loop principal: entrada → Mundo → desenho → FPS
│              Mundo.java       estado da partida + máquina de estados (SEM OpenGL)
│              EstadoJogo.java  PLAYING / LEVEL_UP / GAME_OVER / VICTORY
│              Camera.java      câmera travada no jogador, área visível, chão infinito
│              Cena.java        modelos, texturas e desenho do mundo
│              Hud.java         barras, textos, cartas de melhoria, tela final
│              Janela.java, Controles.java
│              Cenarios.java, Autopiloto.java, RelatorioFps.java  (benchmark)
├── armas/     Arma (laço de recarga), TipoArma + NivelArma (tabela de dados),
│              Varinha, Chicote, Aura, Faca
├── ondas/     TipoInimigo, Onda (linha da tabela), TabelaOndas, GeradorOndas
├── progressao/ SistemaExperiencia (XP, ímã, sorteio), Melhoria, TipoPassiva, Estatisticas
├── fisica/    Colisoes (detecção + resposta), GradeEspacial (fase larga)
├── Model/     Model, VboCube (reaproveitados), VboQuad (novo: chão, aura, HUD)
├── obj/       Object3D, Jogador, Inimigo, Projetil, Golpe, GemaXP, Particula,
│              ObjModel, Face3D, Vector2f, Vector3f (reaproveitados)
├── shaders/   ShaderProgram, StaticShader (reaproveitados)
└── util/      TextureLoader (reaproveitado), Pool, Texturas, Texto
src/test/java/aula/   testes (seção 7)
```

**Diferença importante:** no trabalho anterior cada objeto se desenhava (`DesenhaSe`). Aqui a simulação inteira (`Mundo`, objetos, sistemas) **não chama OpenGL**; quem desenha é a `Cena`/`Hud`. É isso que permite testar mira, dano e colisão sem abrir janela. Também mudou a unidade de tempo: `SimulaSe(float dt)` recebe **segundos**, não milissegundos.

## 3. Máquina de estados (`Mundo.atualizar`)

```
PLAYING ──(XP suficiente)──▶ LEVEL_UP ──(tecla 1/2/3)──▶ PLAYING
   │                            (dt = 0: tudo congelado)
   ├──(jogador.hp <= 0)──────▶ GAME_OVER
   └──(tempo >= duracaoAlvo)─▶ VICTORY        R → nova partida
```

Em `LEVEL_UP`, `GAME_OVER` e `VICTORY` o `dt` vira 0 e nada anda (nem relógio, nem inimigos, nem recarga das armas). Se o jogador subir vários níveis de uma vez, as escolhas aparecem uma depois da outra. O passo é limitado a `DT_MAX = 1/20 s`, para que um travamento não vire um salto enorme.

## 4. Os 5 sistemas (ordem dentro de um frame em `PLAYING`)

**A. Jogador e câmera.** `posição += normalize(entrada) · velocidade · dt` (normalizar impede que andar na diagonal seja √2 vezes mais rápido). `direcaoX/Z` é a *lastFacingDirection*: começa em (1, 0) e só muda quando o jogador anda. A câmera é travada no centro do jogador, inclinada 65°.

**C. Ondas (`GeradorOndas` + `TabelaOndas`).** A partida é uma tabela de faixas de tempo:

```java
//        inicio  fim  tipo        intervalo qtd multVida
new Onda(   60,  150, RASTEJANTE,  0.6f,     3,  1.5f),
```

Enquanto `inicio ≤ tempo < fim`, a cada `intervalo` nascem `qtd` inimigos com a vida multiplicada. As faixas se sobrepõem e ficam mais densas com o tempo (elites aos 2:00 e 4:00). Os inimigos têm **um único comportamento**: `velocidade = normalize(jogador − inimigo) · v`, recalculado a cada frame. Inimigos que ficaram longe demais (mais de 1,6·R) voltam para o anel em vez de ocupar o pool.

**B. Armas.** Cada arma tem `cooldownTimer`. A cada frame `timer = max(0, timer − dt)` e, quando `timer = 0` **e o botão de ataque está ativo** (clique esquerdo ou Espaço), ela ataca e faz `timer = recargaBase · jogador.multRecarga`. A Aura é marcada como `automatica` na tabela e ataca sozinha a cada recarga, com ou sem clique. Clicar durante a recarga não faz nada e não fica guardado para depois; segurar o botão ataca de novo assim que a recarga acaba. Um clique rápido (apertou e soltou entre dois frames) ainda vale, graças ao `BotaoAtaque`. Embaixo da barra de vida, uma barra na cor de cada arma de clique mostra a recarga (cheia = pronta). Os números de cada nível ficam em `TipoArma` (tabela de dados, 5 níveis). Inventário: 3 armas.

| Arma | Arquétipo | Como acerta |
|---|---|---|
| Varinha | projétil no alvo mais próximo | procura os inimigos mais próximos **dentro da tela** e atira na direção deles |
| Chicote | golpe direcional | retângulo **parado** na frente da *lastFacingDirection* por 0,15 s (nível 2+: também atrás) |
| Aura | área de efeito (**passiva**) | sozinha, a cada tique fere **todos** os inimigos que se sobrepõem ao círculo; um anel suave sai do centro a cada tique. Fraca de propósito no nível 1 (3 de dano por segundo, menos da metade da Varinha) e mais forte a cada nível escolhido (10 por segundo no nível 5) |
| Faca | projétil direcional | facas paralelas na *lastFacingDirection* |

**D. Colisões** (detalhes na seção 6).

**E. Experiência.** O inimigo morto deixa uma gema. Fora do `raioColeta` (pickupRadius) a gema fica parada; dentro dele vira "atraída" e **acelera** até o jogador (`v += 40·dt`), virando XP ao encostar. XP para o próximo nível: `5 + 7·(nível − 1)`. Na subida, sorteiam-se 3 opções entre: arma nova (se houver espaço), nível de arma que o jogador tem, ou item passivo (Força +10% de dano, Foco −8% de recarga, Botas +10% de velocidade, Ímã +30% de raio de coleta, Coração +20 de vida).

**As armas têm níveis (1 a 5).** Escolher de novo uma arma que você já tem deixa **essa mesma arma** mais forte; não cria outra nem ocupa outro slot. As cartas mostram o nível e exatamente o que muda (`Melhoria`):

```
[1] MELHORAR ARMA        [2] ARMA NOVA              [3] ITEM
Aura  Nv 1 → 2           Faca  Nv 1                 Força  Nv 1 → 2
Dano 3 → 4               Arremessa facas...         +10% de dano
Raio 1,6 → 1,9           Dano 8 a cada 0,8 s        Dano +10% → +20%
```

O HUD também mostra o nível de cada arma e item (`Varinha Nv 3 · Aura Nv 1`).

**Cura.** Quando tudo já está no nível máximo não há o que escolher: a subida de nível vira **cura direta de 30**, sem abrir tela nem parar o jogo. Toda cura (essa e a do Coração) aparece só como um aviso no canto superior esquerdo, embaixo do nível: o ícone de uma poção e `+N`, com a vida **realmente** recuperada (sem passar da vida máxima). Curas seguidas se somam enquanto o aviso está na tela; ele dura 2,5 s e pisca antes de sumir. Com a vida cheia, nada aparece.

## 5. Object Pooling (`util/Pool`)

Inimigos (800), projéteis (400), golpes (32), gemas (1500) e partículas (1500) são criados **uma única vez** no início da partida. Os ativos ficam juntos em `[0, ativos)`: `obter()` só "acorda" um objeto livre, e `recolher()` (uma vez por frame) troca cada morto com o último ativo, em O(1) e sem deixar buracos. Durante o jogo não há `new`, então o coletor de lixo não causa engasgos. Pool cheio: o nascimento é descartado (contado em `descartados`) e a gema soma o XP numa gema que já existe.

## 6. A matemática

O jogo é 2D no plano do chão (XZ), então as esferas envolventes do trabalho anterior viram **círculos**, com o mesmo truque de não calcular a raiz:

$$
d < r_1 + r_2 \iff (x_1-x_2)^2 + (z_1-z_2)^2 < (r_1+r_2)^2
$$

### 6.1 Fase larga: grade espacial
Com 800 inimigos, testar todos os pares seria 320 mil testes por frame. A `GradeEspacial` coloca cada inimigo na célula `(⌊x/2⌋, ⌊z/2⌋)`, e uma consulta só olha as células que o círculo de busca cobre. As células ficam numa tabela hash com listas ligadas em vetores de `int` (nada é alocado). Como células diferentes podem cair no mesmo balde, a consulta filtra pela célula exata, e cada inimigo aparece **uma vez** (o teste compara o resultado com a força bruta).

### 6.2 Projétil × inimigo: segmento × círculo (sem tunelamento)
O README anterior avisava que um tiro rápido pode "pular" o bloco entre dois frames. Agora testa-se o **segmento** percorrido no frame, de A até B:

$$
t = \text{clamp}\left(\frac{(C-A)\cdot(B-A)}{|B-A|^2},\,0,\,1\right),\qquad P = A + t\,(B-A),\qquad \text{colide se } |P-C| < r_{proj}+r_{inim}
$$

Entre os inimigos atingidos, o primeiro a levar o tiro é o de **menor t** (o primeiro no caminho). A perfuração diz quantos ele atravessa, e um mesmo inimigo nunca é atingido duas vezes pelo mesmo projétil.

### 6.3 Chicote × inimigo: círculo × retângulo orientado
O golpe é um retângulo com centro R, eixo longo **u** = direção do olhar e eixo **v** = (−u_z, u_x):
1. leva o centro do inimigo para as coordenadas do retângulo: `lu = (C−R)·u`, `lv = (C−R)·v`;
2. prende o ponto dentro do retângulo: `qu = clamp(lu, −meioComp, meioComp)`, `qv = clamp(lv, −meiaLarg, meiaLarg)`; esse é o ponto do retângulo mais próximo do inimigo;
3. colide se `(lu−qu)² + (lv−qv)² < r²`.

Cada golpe guarda os ids que já atingiu: o inimigo leva o dano **uma vez**, mesmo ficando dentro do retângulo por vários frames.

### 6.4 Resposta: projeção (separação), impulso (knockback) e dano
- **Projeção.** Dois inimigos sobrepostos são afastados ao longo da normal `n = (B−A)/d`, cada um na proporção inversa da sua massa (`A −= n·pen·m_B/(m_A+m_B)`, `B += n·pen·m_A/(m_A+m_B)`). O jogador tem massa "infinita": empurra os inimigos para fora dele e não é empurrado. Corrigir um par pode empurrar um inimigo para dentro de outro, então a passada se repete **4 vezes por frame** (estilo Gauss-Seidel). Medido com 300 inimigos em volta do jogador: com 1 passada a pior sobreposição foi 0,59 (soma dos raios = 0,70); com 4 passadas, 0,16.
- **Impulso.** O acerto soma `impulso / massa` à velocidade de empurrão do inimigo, que decai com `e^(−8t)`. O elite (massa 20) quase não recua.
- **Dano de contato.** A detecção vem antes da resposta: se algum inimigo encosta, o jogador leva o **maior** dano entre os que encostaram e fica 0,5 s invulnerável (pisca na tela).

### 6.5 Câmera, "está na tela?" e anel de nascimento
- `view = T(0,0,−22) · Rx(65°) · T(−jogador)`. Para saber se um inimigo está na tela (mira da Varinha), projeta-se o ponto: `clip = P·V·(x,0,z,1)` está na tela se `|clip.x| ≤ clip.w` e `|clip.y| ≤ clip.w`.
- A área visível do chão é um **trapézio** (câmera inclinada). Ele é obtido desprojetando os 4 cantos da tela (`(P·V)⁻¹`) e cortando cada raio no plano y = 0. O raio do anel de nascimento é `R = canto mais distante + 1,5`. Como o trapézio inteiro fica dentro do círculo do canto mais distante, qualquer ponto do anel (ângulo sorteado em [0, 2π)) está **fora da tela**.

### 6.6 Chão infinito com módulo
Em vez de um mapa enorme, desenha-se só a grade de tiles (4×4 unidades) que cobre a área visível, a partir de

$$
\text{origem} = c - \big(((c \bmod T) + T) \bmod T\big)
$$

O "mod duas vezes" deixa o resto sempre positivo, então funciona também com coordenadas negativas: −0,5 vai para −4, não para 0. O xadrez de dois tons usa o índice do tile, que não muda quando a câmera anda; por isso o chão parece infinito e parado.

### 6.7 Por que um inimigo mais lento nunca alcança quem anda em círculo
Perseguição pura (sempre na direção **atual** do alvo) contra um alvo que anda em círculo de raio R: se o perseguidor tem velocidade k·v com k < 1, ele cai num círculo interno de raio k·R e fica para trás a uma distância R·√(1−k²). Esse é o comportamento físico correto, e não um bug de mira (o teste `seguemOJogadorEmMovimento` documenta isso). Por isso, no jogo, andar em círculos é uma estratégia real contra os inimigos lentos.

## 7. Testes

`mvn test` roda **128 testes** (JUnit 5). Só os 3 de FPS abrem janela; sem tela no Linux eles são pulados. Para rodar sem eles: `mvn test -DexcludedGroups=janela`.

| Classe | O que prova |
|---|---|
| `ondas/PerseguicaoInimigosTest` (15) | de 16 ângulos × 3 distâncias, o inimigo anda exatamente para `normalize(jogador − inimigo)`; a velocidade é a da tabela; a distância cai a cada frame até encostar, no tempo previsto; inimigos perseguem um jogador em movimento (cos do ângulo > 0,9999 em todo frame); as ondas reais cercam o jogador e o dano de contato é exatamente `golpes × dano do tipo`; o anel de nascimento tem raio fixo e fica sempre fora da tela, com ângulos bem espalhados; cada tipo só nasce dentro da sua faixa da tabela, na quantidade exata; inimigos distantes são reciclados; sem NaN |
| `armas/ArmasTest` (68) | **ataque manual**: sem o botão as armas de clique não atacam (mesmo prontas e com inimigo ao alcance) e só a Aura age sozinha, um clique = um ataque por arma pronta, clique durante a recarga é perdido, e clicar sem parar não ataca mais rápido que a recarga; a tabela de níveis é consistente; o inventário tem limite de 3; **cada arma em cada nível (com e sem Força) causa exatamente `dano_do_nível × multDano` por acerto** (40 casos); Varinha mira o mais próximo **dentro da tela** (mesmo com um mais perto fora dela), não atira sem alvo, nível 2 em dois alvos, perfuração; recarga = base × multiplicador; Chicote só na frente / também atrás no nível 2 / usa a última direção / dano uma vez por golpe / dura 0,15 s; Aura passiva (age sem clique, clicar não acelera), acerta todos dentro e ninguém fora, raio e tique por nível, fraca no nível 1 e mais forte a cada nível; Faca na direção do olhar e paralelas; **cada arma sozinha contra 90 s das ondas reais**: ataca, acerta, mata, todo acerto tem o dano da tabela, e XP solto = XP coletado + XP no chão; partida completa com subida de nível |
| `fisica/ColisoesTest` (8) | círculo×círculo, segmento×círculo (pega o tiro que atravessaria), círculo×retângulo girado, grade = força bruta, separação proporcional à massa, multidão de 300 sem sobreposição relevante, projétil acerta o primeiro do caminho, dano de contato com i-frames |
| `progressao/MelhoriaTest` (5) | cartas mostram `Nv X → Y` e cada atributo que muda (texto exato), arma nova em Nv 1, itens com o total acumulado, e escolher a mesma arma deixa **a mesma** arma mais forte sem ocupar outro slot |
| `jogo/BotaoAtaqueTest` (4) | clique rápido não se perde, segurar vale em todos os frames, mouse e Espaço juntos |
| `jogo/MaquinaEstadosTest` (20) | estados e transições, LEVEL_UP congela tudo, escolhas encadeadas/inválidas, sorteio respeita o inventário, com tudo no máximo a subida cura direto sem abrir tela (aviso `+30`, somando curas seguidas, some sozinho; nada com vida cheia), o aviso mostra a cura real (inclusive do Coração), GAME_OVER, VICTORY, passo limitado, movimento normalizado, *lastFacingDirection*, ímã (parada fora do raio, acelerando dentro), câmera travada, módulo do chão e tiles cobrindo a tela |
| `util/PoolTest` (4) | capacidade, compactação, milhares de ciclos sem objetos novos, partida inteira só com objetos do pool |
| `desempenho/DesempenhoSimulacaoTest` (1) | custo de um frame de **simulação** com ~500 inimigos vivos e 3 armas no máximo |
| `desempenho/FpsJanelaTest` (3) | **FPS com a janela real**: início de partida e horda cheia sem v-sync (meta: média e pior segundo ≥ 60), e com v-sync |

Resultados medidos (AMD Radeon Graphics "renoir", integrada, Mesa 22.3.6, 1500×1000):

| Cenário | FPS médio | Pior segundo | 1% low |
|---|---:|---:|---:|
| Início de partida, sem v-sync | 1722 | 1501 | 858 |
| Horda cheia: 607 inimigos, Varinha/Chicote/Aura no nível 5, sem v-sync | 880 | 785 | 513 |
| Horda cheia, com v-sync (como o jogo roda normalmente) | 60,6 | 60 | 41,6 |

Só a simulação (sem desenho) da horda cheia custa **0,38 ms** por frame em média (p99 0,43 ms).

Dano medido contra as ondas reais (90 s, arma sozinha no nível 3): Varinha 139 acertos × 15 = 2085; Chicote 181 × 22 = 3982; Aura (passiva) 375 × 5 = 1875; Faca 75 × 12 = 900. Em todos os casos o menor e o maior dano por acerto são iguais ao valor da tabela.

## 8. O que ficou de fora (escopo do MVP)

Conforme o enunciado, foram removidos: meta-progressão (ouro, personagens, PowerUps), relíquias e Arcanas, evoluções e uniões de armas, baú de tesouro, o chefe invencível dos 30 minutos, modificadores de fase e mapas complexos. A partida dura 5 minutos e o mapa é um chão infinito.
