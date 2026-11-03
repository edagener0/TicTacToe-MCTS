# Jogo do Galo com Monte Carlo Tree Search

> [!IMPORTANT]
> **O relatório do trabalho encontra-se em [`docs/relatorio.pdf`](docs/relatorio.pdf).**
> O código fonte LaTeX está em [`docs/relatorio/relatorio.tex`](docs/relatorio/relatorio.tex) e pode ser recompilado com `make report`.

**Inteligência Artificial 2026/27 — Problema 3: MCTS**

Um agente que joga o Jogo do Galo (Tic-Tac-Toe) com **Monte Carlo Tree Search (MCTS)** e a política de árvore **UCT**, escrito em Java.

[![Testes](https://github.com/edagener0/TicTacToe-MCTS/actions/workflows/tests.yml/badge.svg)](https://github.com/edagener0/TicTacToe-MCTS/actions/workflows/tests.yml)

---

## Índice

- [Jogo do Galo com Monte Carlo Tree Search](#jogo-do-galo-com-monte-carlo-tree-search)
  - [Índice](#índice)
  - [1. Identificação do grupo](#1-identificação-do-grupo)
  - [2. Início rápido](#2-início-rápido)
  - [3. O problema](#3-o-problema)
  - [4. Conceitos](#4-conceitos)
    - [4.1 Árvores de jogo, MAX e MIN](#41-árvores-de-jogo-max-e-min)
    - [4.2 Monte Carlo Tree Search](#42-monte-carlo-tree-search)
    - [4.3 O que é o UCT?](#43-o-que-é-o-uct)
    - [4.4 A política de árvore para dois jogadores](#44-a-política-de-árvore-para-dois-jogadores)
    - [4.5 Recompensas](#45-recompensas)
    - [4.6 Escolha da jogada final](#46-escolha-da-jogada-final)
  - [5. Como funciona o código](#5-como-funciona-o-código)
    - [5.1 Estrutura do projeto](#51-estrutura-do-projeto)
    - [5.2 Classes](#52-classes)
    - [5.3 Uma iteração do MCTS, passo a passo](#53-uma-iteração-do-mcts-passo-a-passo)
  - [6. Diagrama de classes UML](#6-diagrama-de-classes-uml)
  - [7. Opções de design](#7-opções-de-design)
  - [8. Testes unitários](#8-testes-unitários)
  - [9. Javadoc](#9-javadoc)
  - [10. Resultados, análise e discussão](#10-resultados-análise-e-discussão)
  - [11. Conclusões](#11-conclusões)
  - [12. Referências bibliográficas e ferramentas de IA utilizadas](#12-referências-bibliográficas-e-ferramentas-de-ia-utilizadas)

---

## 1. Identificação do grupo

| | |
|---|---|
| **Problema** | Problema 3 — MCTS (opção i: Jogo do Galo) |
| **Grupo** | PL1-G08 |
| **Elementos** | Martim Neves — a86010 |
| | Beatriz Alexandre — a88506 |
| | Mariana Afonso — a61845 |

---

## 2. Início rápido

**Requisitos:** um JDK com `javac` 21 ou mais recente, `make` e `curl` (usado apenas para descarregar o JUnit e o JaCoCo na primeira vez que se correm os testes). O `make zip` precisa também do `zip`.

```bash
make play                    # jogar contra o MCTS na consola (o humano é o X)
make play TIME=300           # ... dando ao MCTS 300 ms por jogada (por omissão 1000)
make experiment              # MCTS vs aleatório e MCTS vs MCTS, 50 jogos cada
make analysis                # todas as experiências da análise (≈ 3,5 min; tabelas em build/analysis.md)
make analysis ANALYSIS_ARGS=quick   # versão reduzida, em menos de 1 s
make experiment GAMES=100 EXP_TIME=10
make test                    # compilar e correr os testes JUnit
make coverage                # testes + relatório de cobertura JaCoCo (build/coverage/index.html)
make javadoc                 # documentação (build/javadoc/index.html)
make report                  # compilar o relatório LaTeX (docs/relatorio.pdf; precisa do pdflatex)
make zip                     # arquivo para entrega (build/MCTS-PL1-G08.zip)
make clean                   # apagar build/
make help                    # listar todos os alvos
```

Para jogar, escreve-se o **índice** de uma casa e carrega-se em Enter. As posições do tabuleiro são:

```
0 1 2
3 4 5
6 7 8
```

O `make play` corre o `Console.main`, que joga **3 jogos** seguidos e no fim mostra o tempo médio por jogo.

Os testes correm automaticamente no **GitHub Actions** ([`.github/workflows/tests.yml`](.github/workflows/tests.yml)) em cada *pull request* para a `main` e em cada *commit* feito diretamente na `main`. O relatório de cobertura fica disponível como artefacto de cada execução.

---

## 3. O problema

O Jogo do Galo joga-se num tabuleiro 3×3. O X e o O colocam o seu símbolo à vez, e o X joga sempre primeiro. Ganha o primeiro jogador a fazer 3 símbolos em linha (na horizontal, na vertical ou na diagonal). Se o tabuleiro ficar cheio sem nenhuma linha, o jogo termina empatado.

Em termos de IA, é um jogo **de dois agentes, determinístico, de informação perfeita e de soma nula**:

- **Dois agentes:** dois jogadores jogam alternadamente.
- **Determinístico:** uma jogada tem sempre o mesmo efeito; não há sorte envolvida.
- **Informação perfeita:** os dois jogadores veem o tabuleiro inteiro.
- **Soma nula:** o que um jogador ganha, o outro perde.

É um jogo pequeno: há no máximo 9! = 362 880 sequências de jogadas e 5 478 posições legais distintas. Além disso, está *resolvido*: se os dois jogadores jogarem na perfeição, o jogo acaba sempre **empatado**. Isto torna-o um bom banco de ensaio para um algoritmo de procura, porque sabemos como é o jogo perfeito. Um agente correto nunca deve perder, e dois agentes corretos devem empatar sempre.

A tarefa é construir um agente que recebe um `Ilayout` (o tabuleiro atual) e devolve o índice da casa onde quer jogar, sem alterar o tabuleiro. A jogada tem de ser escolhida com **MCTS**.

---

## 4. Conceitos

### 4.1 Árvores de jogo, MAX e MIN

Todas as posições de um jogo formam uma **árvore de jogo**:

- a **raiz** é a posição atual;
- os **filhos** de um nó são as posições a que se chega com uma jogada;
- as **folhas** (nós terminais) são jogos terminados.

O jogador para quem o agente está a escolher a jogada chama-se **MAX**, e o adversário **MIN**. O MAX quer o melhor resultado possível para o MAX, e o MIN quer o pior resultado possível para o MAX. Os níveis alternam: nos nós em que joga o MAX, é ele que escolhe o filho; no nível seguinte escolhe o MIN, e assim sucessivamente.

O algoritmo clássico, o **minimax**, explora a árvore inteira. Em jogos maiores isso é impossível, por isso o MCTS explora apenas as partes mais promissoras da árvore e estima o valor das posições **jogando jogos aleatórios** a partir delas.

### 4.2 Monte Carlo Tree Search

O MCTS constrói a árvore de procura aos poucos. Cada nó guarda dois contadores:

- `n` — **visitas**: quantas simulações passaram pelo nó;
- `w` — **vitórias**: a soma das recompensas dessas simulações, contadas do ponto de vista do MAX.

Assim, `w / n` estima quão bom é o nó para o MAX.

Enquanto houver tempo, o MCTS repete quatro fases (Russell & Norvig, Fig. 6.11):

```
function MONTE-CARLO-TREE-SEARCH(state) returns an action
    tree ← NODE(state)
    while IS-TIME-REMAINING() do
        leaf   ← SELECT(tree)
        child  ← EXPAND(leaf)
        result ← SIMULATE(child)
        BACK-PROPAGATE(result, child)
    return the move in ACTIONS(state) whose node has highest number of playouts
```

| Fase | O que faz |
|---|---|
| **Seleção** | Começa na raiz e vai descendo, escolhendo um filho com a **política de árvore** (UCT), até chegar a uma folha da árvore de procura. |
| **Expansão** | Liga à árvore os sucessores dessa folha. |
| **Simulação** (*playout*, *rollout*) | Para cada sucessor novo, faz **jogadas aleatórias** até o jogo acabar. |
| **Retropropagação** | Sobe até à raiz. Cada nó do caminho recebe `n += 1` e `w += recompensa`. |

Ao longo de muitas iterações, as boas jogadas acumulam mais visitas, a árvore cresce mais por baixo delas e as suas estimativas tornam-se mais precisas.

### 4.3 O que é o UCT?

**UCT significa "Upper Confidence bounds applied to Trees"** (limites superiores de confiança aplicados a árvores; Kocsis & Szepesvári, 2006). É a **política de árvore** que o MCTS usa na seleção: a regra que decide, em cada nó, para que filho descer.

Resolve o dilema **exploração vs. aproveitamento** (*exploration vs. exploitation*):

- **aproveitamento** é ir por onde os resultados têm sido bons (`w/n` alto);
- **exploração** é experimentar filhos pouco visitados, porque a sua estimativa ainda não é fiável e podem ser melhores do que parecem.

O UCT dá a cada filho `i` uma pontuação chamada **UCB1** (*Upper Confidence Bound*):

$$
\text{UCB1}(i) = \underbrace{\frac{w_i}{n_i}}_{\text{aproveitamento}} + \underbrace{c\sqrt{\frac{\ln t}{n_i}}}_{\text{exploração}}
$$

- `w_i / n_i` é a recompensa média do filho `i`.
- `t` é o número de visitas do **pai**, e `n_i` o número de visitas do filho.
- O termo de exploração cresce devagar com `t` (por causa do logaritmo) e diminui à medida que `n_i` aumenta. Um filho ignorado durante muito tempo acaba por ter um bónus suficientemente grande para voltar a ser experimentado.
- `c` é a **constante de exploração**. Um `c` maior explora mais, e `c = 0` é puramente guloso. A teoria para recompensas em `[0, 1]` sugere `c = √2`, que é o nosso valor por omissão. A Fig. 2 do enunciado usa `c = 0.2`.

O valor é uma estimativa *otimista* (um limite superior) do valor real do filho: "pode ser assim tão bom". Escolher o filho mais otimista é uma estratégia com garantias demonstradas para o problema dos *multi-armed bandits*, e o UCT aplica-a em cada nó da árvore. Com iterações suficientes, as escolhas do UCT convergem para a escolha do minimax.

Neste projeto, o UCT é a classe [`UCT`](src/UCT.java).

### 4.4 A política de árvore para dois jogadores

As vitórias `w` são sempre contadas **para o MAX**, por isso os dois jogadores não podem usar a mesma fórmula: um nó MIN tem de escolher o que é *mau* para o MAX. Como o enunciado exige (Fig. 2), o código faz o seguinte:

| De quem é a vez no pai | Regra |
|---|---|
| **MAX** | escolhe o filho que **maximiza** `w/n + c·√(ln t / n)` (o limite superior) |
| **MIN** | escolhe o filho que **minimiza** `w/n − c·√(ln t / n)` (o limite inferior) |

Porquê o limite **inferior** para o MIN, e não simplesmente minimizar o UCB1? Minimizar `w/n + bónus` afastaria o MIN dos filhos pouco visitados, porque são esses que têm o maior bónus, e o algoritmo deixaria de explorar nos nós MIN. Com o limite inferior, o bónus é subtraído: o MIN fica "otimista para o MIN" e os filhos pouco visitados são explorados pelos dois jogadores.

**Filhos não visitados primeiro:** para um filho com `n = 0`, as duas fórmulas dividem por zero. Qualquer filho que nunca foi visitado é escolhido **antes** de se avaliar qualquer fórmula.

A Fig. 2 do enunciado, reproduzida pelos testes unitários (`c = 0.2`):

```
                     MAX  v=11 w=5
          0.65 /         | 0.31        \ 0.74   ← maximizar
        v=4 w=2       v=1 w=0        v=5 w=3     MIN
                                0.19 /    \ 0.75 ← minimizar
                               v=3 w=1    v=1 w=1  MAX
                          1.21 /    \ 0.21        ← maximizar
                         v=1 w=1   v=1 w=0         MIN
```

### 4.5 Recompensas

Uma simulação acaba num jogo terminado, e o resultado é convertido numa recompensa **para o MAX**:

| Resultado | Recompensa |
|---|---|
| O MAX ganha | 1 |
| Empate | 0.5 |
| O MAX perde | 0 |

Isto mantém `w/n` em `[0, 1]`, o intervalo que o UCB1 pressupõe. O empate vale meia vitória, como o enunciado sugere (0 ou 0.5). Isto é importante no Jogo do Galo, onde o empate é o melhor que se consegue contra um adversário perfeito.

### 4.6 Escolha da jogada final

Quando o tempo acaba, o MCTS joga a jogada cujo nó tem **mais visitas** (o "filho robusto"), e não a de maior `w/n`. O número de visitas é a medida mais fiável: o UCT só continua a visitar um filho se ele continuar a parecer bom. Um filho com média alta mas poucas visitas pode ter tido apenas sorte.

---

## 5. Como funciona o código

### 5.1 Estrutura do projeto

```
TicTacToe-MCTS/
├── .github/workflows/tests.yml   testes automáticos no GitHub Actions
├── Makefile                      compilar, jogar, testar, cobertura, javadoc, zip
├── README.md                     este ficheiro (relatório)
├── docs/
│   ├── Problem 3 - MCTSv3.1c.pdf o enunciado
│   ├── relatorio.pdf             o relatório
│   └── relatorio/relatorio.tex   código fonte LaTeX do relatório
├── src/
│   ├── Ilayout.java              interface do jogo
│   ├── ID.java                   Blank / X / O
│   ├── Board.java                tabuleiro do Jogo do Galo
│   ├── IAgent.java               "dado um layout, devolve uma jogada"
│   ├── XAgent.java               agente aleatório
│   ├── MonteCarloTreeSearch.java o agente MCTS
│   ├── UCT.java                  política de árvore
│   ├── Tree.java                 árvore de procura (guarda a raiz)
│   ├── Node.java                 nó da árvore (estado + pai + filhos)
│   ├── State.java                posição + estatísticas (n, w)
│   ├── Console.java              humano vs MCTS no terminal
│   ├── TreePolicy.java           interface da regra de seleção (por omissão, o UCT)
│   ├── Experiment.java           jogos entre agentes
│   ├── Minimax.java              minimax exato (referência da análise)
│   └── Analysis.java             todas as experiências da análise (make analysis)
└── test/                         testes JUnit 6, um ficheiro por classe
```

O `make` cria `build/` (classes compiladas, Javadoc, cobertura, zip) e `lib/` (os jars do JUnit e do JaCoCo descarregados). Ambas as pastas são ignoradas pelo git.

### 5.2 Classes

| Classe | Responsabilidade |
|---|---|
| **`Ilayout`** | A única coisa que a procura conhece do jogo: `getTurn()`, `isGameOver()`, `getWinner()`, `getAvailableMoves()`, `getLastMove()` e `children()` (todas as posições a uma jogada de distância). Define também `N`, `M` (tamanho do tabuleiro) e `K` (quantos em linha ganham). |
| **`Board`** | Implementa `Ilayout` para o Jogo do Galo. O `move()` coloca um símbolo e verifica primeiro a vitória e só depois o empate. A verificação da vitória só olha para as 4 linhas que passam pela última jogada e funciona para quaisquer `N`, `M`, `K`. O `children()` devolve um tabuleiro clonado por cada casa vazia. |
| **`ID`** | `Blank`, `X`, `O`. Também indica "de quem é a vez" e "quem ganhou" (`Blank` = empate). |
| **`IAgent`** | `int play(Ilayout)`: o contrato que todos os jogadores implementam. |
| **`XAgent`** | Agente aleatório: escolhe uma casa vazia com probabilidade uniforme. É o adversário de referência. |
| **`State`** | Uma posição (`Ilayout`) e as suas estatísticas do MCTS: `visitCount` (`n`) e `winScore` (`w`). |
| **`Node`** | Um nó da árvore de procura: um `State`, o pai e os filhos. Os filhos só são criados através de `addChild`, por isso as ligações ao pai são sempre consistentes. |
| **`Tree`** | A árvore de procura; guarda a raiz. |
| **`TreePolicy`** | Interface da regra de seleção. O `MonteCarloTreeSearch` recebe-a no construtor; por omissão é `UCT::findBestNodeWithUCT`. |
| **`UCT`** | A política de árvore do enunciado: `upperBound`, `lowerBound` e `findBestNodeWithUCT` (não visitados primeiro, MAX maximiza, MIN minimiza). |
| **`MonteCarloTreeSearch`** | O agente. O `play()` corre o `search()` durante o tempo disponível e devolve a jogada do filho da raiz com mais visitas. |
| **`Console`** | Humano (X) contra agente (O) no terminal. Rejeita entradas inválidas e volta a perguntar. |
| **`Experiment`** | Joga muitos jogos entre agentes e mostra uma tabela de resultados. |
| **`Minimax`** | Minimax exato com memorização: valor de cada posição, jogadas ótimas, posições críticas e todas as posições alcançáveis. É a referência da análise. |
| **`Analysis`** | Corre todas as experiências da secção 10 e imprime as tabelas em Markdown (`make analysis`). |

### 5.3 Uma iteração do MCTS, passo a passo

`MonteCarloTreeSearch.search(layout)`:

1. **Criar a árvore** (`tree ← NODE(state)`). A raiz guarda o layout atual. O MAX é `layout.getTurn()`.
2. **Repetir até o tempo acabar** (pelo menos uma vez):
   1. **Seleção** — `selectPromisingNode`: a partir da raiz, chama `UCT.findBestNodeWithUCT` enquanto o nó tiver filhos. Na primeira iteração, a própria raiz é a folha selecionada.
   2. **Expansão** — se a folha **não for terminal**, liga-lhe todos os sucessores (`expandNode`, que usa `layout.children()`).
   3. **Simulação** — **para cada sucessor novo**, `simulateRandomPlayout` substitui repetidamente o layout por um elemento aleatório de `children()` até `isGameOver()`, e converte o vencedor numa recompensa para o MAX: 1, 0.5 ou 0. Se a folha selecionada for terminal, não há nada para expandir e usa-se diretamente o seu resultado.
   4. **Retropropagação** — `backPropagation`: para cada simulação, desde o nó onde começou até à raiz, `n += 1` e `w += recompensa`.
3. **Escolher** — o `play()` devolve o `getLastMove()` do filho da raiz com mais visitas.

Alguns pormenores:

- A primeira iteração expande a raiz e simula uma vez a partir de cada filho, por isso **todas as jogadas possíveis têm pelo menos uma simulação**, mesmo com muito pouco tempo.
- **Atalho:** se só houver uma casa vazia, o `play()` devolve-a sem procurar.
- **Folhas terminais:** um nó terminal nunca é expandido; a sua "simulação" limita-se a ler o resultado. Assim, uma jogada vencedora ou perdedora fica rapidamente com as estatísticas certas. Por exemplo, numa posição em que o MAX pode ganhar já, o filho vencedor acaba com `w = n`.

A procura nunca altera o layout que recebe: o `children()` devolve sempre tabuleiros novos.

---

## 6. Diagrama de classes UML

```mermaid
classDiagram
    direction LR

    class Ilayout {
        <<interface>>
        +int N
        +int M
        +int K
        +move(int index) boolean
        +isGameOver() boolean
        +getTurn() ID
        +getWinner() ID
        +getAvailableMoves() HashSet~Integer~
        +getLastMove() int
        +children() List~Ilayout~
    }

    class ID {
        <<enumeration>>
        Blank
        X
        O
    }

    class Board {
        <<final>>
        -ID[][] board
        -ID playersTurn
        -ID winner
        -HashSet~Integer~ movesAvailable
        -int moveCount
        -boolean gameOver
        -int lastMove
        +Board()
        +reset() void
        +move(int index) boolean
        +move(int x, int y) boolean
        +isBlank(int index) boolean
        +clone() Board
        +children() List~Ilayout~
        -isWinningMove(int x, int y) boolean
        -countInDirection(int x, int y, int dx, int dy) int
    }

    class IAgent {
        <<interface>>
        +play(Ilayout layout) int
    }

    class XAgent {
        -Random random
        +XAgent()
        +XAgent(Random random)
        +play(Ilayout board) int
    }

    class MonteCarloTreeSearch {
        +double WIN$
        +double DRAW$
        +double LOSS$
        -long timeLimitMillis
        -double explorationConstant
        -Random random
        -TreePolicy treePolicy
        +MonteCarloTreeSearch(long timeLimitMillis)
        +MonteCarloTreeSearch(long timeLimitMillis, double c, Random random)
        +MonteCarloTreeSearch(long timeLimitMillis, double c, Random random, TreePolicy treePolicy)
        +play(Ilayout layout) int
        +search(Ilayout layout) Tree
        -selectPromisingNode(Node root, ID max) Node
        -expandNode(Node node) void
        -simulateRandomPlayout(Node node, ID max) double
        -backPropagation(Node node, double result) void
        ~reward(ID winner, ID max)$ double
    }

    class TreePolicy {
        <<interface>>
        +select(Node node, ID max, double c) Node
    }

    class UCT {
        <<utility>>
        +double DEFAULT_EXPLORATION$
        +upperBound(int t, double w, int n, double c)$ double
        +lowerBound(int t, double w, int n, double c)$ double
        +findBestNodeWithUCT(Node node, ID max, double c)$ Node
    }

    class Tree {
        -Node root
        +Tree(Node root)
        +getRoot() Node
    }

    class Node {
        -State state
        -Node parent
        -List~Node~ children
        +Node(State state)
        +getState() State
        +getParent() Node
        +getChildren() List~Node~
        +addChild(State state) Node
        +isLeaf() boolean
        +isRoot() boolean
        +getChildWithMaxVisits() Node
    }

    class State {
        -Ilayout layout
        -int visitCount
        -double winScore
        +State(Ilayout layout)
        +getLayout() Ilayout
        +getPlayersTurn() ID
        +getMove() int
        +isTerminal() boolean
        +getVisitCount() int
        +getWinScore() double
        +incrementVisit() void
        +addScore(double score) void
    }

    class Console {
        -Board board
        -Scanner sc
        -IAgent agent
        +Console(Scanner sc, IAgent agent)
        ~play() void
        +main(String[] args)$ void
    }

    class Experiment {
        <<utility>>
        ~playGame(IAgent x, IAgent o)$ ID
        ~playMatch(IAgent x, IAgent o, int games)$ int[]
        +main(String[] args)$ void
    }

    class Minimax {
        -Map~Ilayout, Integer~ values
        +value(Ilayout layout) int
        +optimalMoves(Ilayout layout) Set~Integer~
        +isCritical(Ilayout layout) boolean
        +reachablePositions(Ilayout start)$ List~Ilayout~
    }

    class Analysis {
        <<utility>>
        ~run(Config config, PrintStream out)$ void
        ~accuracy(Minimax m, Ilayout layout, IntFunction agents, int trials)$ double
        ~minimizeUpperBound(Node node, ID max, double c)$ Node
        ~wilson(int successes, int n)$ String
        +main(String[] args)$ void
    }

    Ilayout <|.. Board
    IAgent <|.. XAgent
    IAgent <|.. MonteCarloTreeSearch
    Board --> ID
    Ilayout ..> ID
    MonteCarloTreeSearch ..> Tree : constrói
    MonteCarloTreeSearch --> TreePolicy : seleção
    UCT ..> TreePolicy : UCT::findBestNodeWithUCT
    MonteCarloTreeSearch ..> Ilayout : procura
    Tree *-- "1" Node : raiz
    Node *-- "0..*" Node : filhos
    Node --> "0..1" Node : pai
    Node *-- "1" State
    State --> "1" Ilayout
    UCT ..> Node
    Console *-- Board
    Console --> IAgent
    Experiment ..> IAgent
    Experiment ..> Board
    Analysis ..> Minimax
    Analysis ..> Experiment
    Analysis ..> MonteCarloTreeSearch
    Minimax ..> Ilayout
```

---

## 7. Opções de design

**Arquitetura**

1. **A procura só conhece o `Ilayout`.** A expansão e a simulação usam ambas o `Ilayout.children()`, o operador de sucessores, por isso o `MonteCarloTreeSearch` nunca menciona o `Board`. Qualquer jogo que implemente `Ilayout` pode ser procurado.
2. **`State`, `Node`, `Tree` e `UCT` separados.** O `State` diz *o que* é uma posição e guarda as suas estatísticas; o `Node` diz *onde* ela está na árvore; o `Tree` guarda a raiz; o `UCT` é a regra de seleção, implementada como funções estáticas puras para ser fácil de testar com a Fig. 2.
3. **O `Ilayout` foi estendido com `getLastMove()`** (o enunciado permite estender a interface). O MCTS precisa de saber que jogada deu origem a cada filho da raiz; como o layout se lembra dela, não é preciso nenhum mapeamento extra.
4. **O `IAgent` é uma interface com o método de instância `play(Ilayout)`.** O `XAgent` e o `MonteCarloTreeSearch` implementam-na, por isso o `Console` e o `Experiment` podem usar qualquer um dos dois.

**Algoritmo**

5. **As vitórias são contadas para o MAX**, com recompensas 1 / 0.5 / 0 (vitória / empate / derrota).
6. **O MAX maximiza o limite superior e o MIN minimiza o limite inferior** (Fig. 2). **Os filhos não visitados são escolhidos primeiro.**
7. **Constante de exploração `c = √2` por omissão** (o valor do UCB1 para recompensas em `[0, 1]`). É configurável no construtor; a Fig. 2 usa 0.2.
8. **Expansão completa e uma simulação por sucessor.** Quando uma folha não terminal é expandida, são-lhe ligados *todos* os sucessores (no Jogo do Galo são no máximo 9), e faz-se **uma simulação a partir de cada um**, como descrito no enunciado ("*Simulation: For each successor, apply a random sequence of operators until a terminal node is reached*"). É por isso que todas as folhas da Fig. 2 têm `v=1`.
9. **A jogada final é o filho mais visitado** (Fig. 6.11); em caso de empate, ganha o de menor índice.
10. **O recurso limitado é o tempo.** O `IS-TIME-REMAINING()` é `System.currentTimeMillis() < deadline`. Corre sempre pelo menos uma iteração, e uma jogada única é devolvida sem procurar.
11. **O `Random` pode ser injetado** (parâmetro do construtor), para os testes poderem usar uma semente fixa.
12. **Sem reutilização da árvore entre jogadas.** Cada `play()` constrói uma árvore nova. O Jogo do Galo é suficientemente pequeno para isto não custar nada de visível, e assim o `play()` não tem efeitos secundários.
13. **A regra de seleção é uma estratégia (`TreePolicy`).** O `MonteCarloTreeSearch` recebe-a no construtor (por omissão, o UCT do enunciado). Assim a análise compara a regra do enunciado com uma variante usando exatamente a mesma procura.
14. **A análise é reprodutível.** O `Minimax` dá a referência exata e o `Analysis` corre todas as experiências da secção 10 com sementes fixas; `make analysis` volta a gerar todas as tabelas.

---

## 8. Testes unitários

Os testes usam **JUnit 6** (Jupiter), estão em [`test/`](test/) e correm com `make test`. São **218 execuções de testes** (os testes parametrizados e repetidos contam individualmente). O `make coverage` corre-os com o **JaCoCo**:

| Classe | Instruções | Ramos | Linhas |
|---|---|---|---|
| Board | 100% | 100% | 100% |
| MonteCarloTreeSearch | 100% | 100% | 100% |
| UCT | 100% | 100% | 100% |
| Node | 100% | 100% | 100% |
| State | 100% | 100% | 100% |
| Tree | 100% | 100% | 100% |
| XAgent | 100% | 100% | 100% |
| Console | 100% | 100% | 100% |
| Experiment | 100% | 100% | 100% |
| Minimax | 100% | 100% | 100% |
| Analysis | 100% | 100% | 100% |
| ID | 100% | — | 100% |

| Classe de teste | O que verifica |
|---|---|
| `BoardTest` | Tabuleiro novo; jogadas válidas, em casas ocupadas e fora do tabuleiro (por índice e por coordenadas); correspondência índice ↔ coordenadas; vitória em cada uma das 8 linhas; vitória do O; vitória completada a meio da linha; vitória na última casa (não é empate); empate; jogadas depois do fim; `reset`; `clone` profundo; cópia defensiva das jogadas disponíveis; `children()` (número, ordem, vez, pai inalterado, vazio no fim); `equals`/`hashCode`; `toString`; `isBlank`. |
| `UCTTest` | **Todos os números da Fig. 2** (0.65, 0.31, 0.74, 0.19, 0.75, 1.21, 0.21) e **o caminho que a figura seleciona**; as fórmulas exatas; `c = 0`; `t = 1`; um `n` menor dá um bónus maior; `t`, `n`, `c` inválidos (incluindo NaN); não visitados primeiro; MAX maximiza, MIN minimiza; o MIN explora filhos pouco visitados (e minimizar o UCB1 não o faria); empates. |
| `MonteCarloTreeSearchTest` | Validação do construtor e das pré-condições (incluindo a política de árvore); a política dada é a usada na seleção; recompensas para o MAX; forma da árvore (um filho por jogada, por ordem, ligações ao pai); **as visitas batem certo** em toda a árvore e **nenhum nó fica por visitar** (cada sucessor é simulado); `0 ≤ w ≤ n` em todo o lado; até a procura mais curta visita todas as jogadas; chegada a nós terminais; um filho vencedor tem `w = n`; o layout nunca é alterado; o limite de tempo é respeitado; o atalho da jogada única. **Tática:** aproveitar uma vitória imediata (X e O), preferir ganhar a bloquear, bloquear (X e O), criar um garfo (*fork*), defender a armadilha dos cantos opostos. **Força:** nunca perde contra o agente aleatório (20 jogos) e o jogo contra si próprio é empate. |
| `MinimaxTest` | Valor do tabuleiro vazio (empate); jogos terminados; vitória imediata; garfo; memorização; jogadas ótimas das aberturas; **4 520 posições não terminais e 3 191 críticas**; argumentos inválidos. |
| `AnalysisTest` | Intervalo de Wilson; medição da precisão; a variante da regra do MIN; todas as experiências correm no modo rápido e produzem as tabelas esperadas; escolha da configuração. |
| `StateTest` | Valores iniciais, delegação no layout, `incrementVisit`, limites do `addScore` (incluindo NaN e infinito). |
| `NodeTest` | Ligações raiz/filho, ordem de inserção, lista de filhos só de leitura, `getChildWithMaxVisits` (máximo, empates, não visitados, folha). |
| `TreeTest` | Raiz nula rejeitada; a raiz é guardada. |
| `XAgentTest` | Jogada sempre legal, todas as casas alcançáveis, a mesma semente repete as jogadas, tabuleiro inalterado, validação dos argumentos. |
| `ConsoleTest` | Ganha o X, ganha o O, empate; entrada inválida (texto, fora do tabuleiro, casa ocupada) rejeitada e pedida de novo; fim da entrada; leitura dos argumentos; o `main` joga os 3 jogos a partir de **uma só** *stream* de entrada. |
| `ExperimentTest` | Todos os resultados são contados; agentes que jogam numa casa ocupada são detetados; leitura dos argumentos; o `main` mostra a tabela. |

Os testes do MCTS são limitados por tempo, por isso o número de iterações varia de máquina para máquina. As posições táticas foram escolhidas para bastarem algumas centenas de simulações, e os testes dão ao agente entre 200 e 500 ms, o que corresponde a dezenas de milhares de simulações.

---

## 9. Javadoc

```bash
make javadoc        # → build/javadoc/index.html
```

Todos os ficheiros de código têm Javadoc para a classe ou enumeração e para cada atributo, construtor e método. Os métodos documentam as **pré-condições** (`@pre`), as **pós-condições** (`@post`), os parâmetros, o valor devolvido e as exceções. A opção `-package` inclui também os membros com visibilidade de pacote, como a interface `Ilayout`. O Javadoc gerado é incluído no arquivo de entrega (`make zip`).

---

## 10. Resultados, análise e discussão

Os resultados completos, com tabelas e figuras, estão no capítulo 7 do [relatório](docs/relatorio.pdf). Aqui fica o resumo.

**Reprodutibilidade:** todas as experiências desta secção são feitas pela classe [`Analysis`](src/Analysis.java) e podem ser repetidas com `make analysis`, que imprime as tabelas em Markdown e as guarda em `build/analysis.md` (cerca de 3,5 minutos; `make analysis ANALYSIS_ARGS=quick` corre uma versão reduzida em menos de 1 segundo). Os geradores aleatórios usam sementes fixas, mas a procura é limitada por tempo, por isso os valores exatos variam ligeiramente de execução para execução e de máquina para máquina; as conclusões não mudam.

**Metodologia:** Intel Core Ultra 9 285H, OpenJDK 25, `c = √2` salvo indicação em contrário. A máquina virtual Java é aquecida antes de medir, para os tempos não incluírem a compilação JIT. Para as proporções indica-se o intervalo de confiança a 95% de Wilson. Como o Jogo do Galo está resolvido, a classe [`Minimax`](src/Minimax.java) calcula o valor exato de cada uma das **4 520 posições não terminais** e as respetivas **jogadas ótimas** (as que mantêm o valor da posição). Uma posição é **crítica** se tiver pelo menos uma jogada não ótima; há **3 191** posições críticas.

**Simulações por jogada** (média de 20 procuras; 5 para 1000 ms):

| Tempo por jogada | Tabuleiro vazio | Após 2 jogadas |
|---|---|---|
| 1 ms | 229 | 1 003 |
| 2 ms | 789 | 4 900 |
| 5 ms | 1 999 | 15 154 |
| 10 ms | 3 806 | 23 144 |
| 50 ms | 35 326 | 114 543 |
| 100 ms | 83 018 | 242 728 |
| 1000 ms | 1 172 639 | 2 150 898 |

Após duas jogadas há 2 a 6 vezes mais simulações no mesmo tempo, porque cada simulação é mais curta. Ou seja, **as decisões mais difíceis, no início do jogo, são também as que dispõem de menos simulações**.

**Jogos** (200 por confronto; vitórias do X / vitórias do O / empates):

| Tempo | Confronto | X / O / E | Proporção [IC 95%] |
|---|---|---|---|
| 1 ms | MCTS (X) vs Aleatório (O) | 197 / 0 / 3 | vitórias do MCTS: 98.5% [95.7, 99.5] |
| 1 ms | Aleatório (X) vs MCTS (O) | 4 / 172 / 24 | vitórias do MCTS: 86.0% [80.5, 90.1] |
| 1 ms | MCTS (X) vs MCTS (O) | 35 / 0 / 165 | empates: 82.5% [76.6, 87.1] |
| 10 ms | MCTS (X) vs Aleatório (O) | 199 / 0 / 1 | vitórias do MCTS: 99.5% [97.2, 99.9] |
| 10 ms | Aleatório (X) vs MCTS (O) | 0 / 186 / 14 | vitórias do MCTS: 93.0% [88.6, 95.8] |
| 10 ms | MCTS (X) vs MCTS (O) | 0 / 0 / 200 | empates: 100% [98.1, 100] |

**Jogadas ótimas nas 3 191 posições críticas**, por número de casas vazias (entre parênteses, o número de posições):

| Tempo | 8 (9) | 7 (60) | 6 (186) | 5 (640) | 4 (768) | 3 (1032) | 2 (496) | Total |
|---|---|---|---|---|---|---|---|---|
| 1 ms | 66.7% | 78.3% | 100% | 100% | 100% | 100% | 100% | 99.5% |
| 2 ms | 100% | 100% | 100% | 100% | 100% | 100% | 100% | 100% |
| 5 ms | 100% | 100% | 100% | 100% | 100% | 100% | 100% | 100% |
| 10 ms | 100% | 100% | 100% | 100% | 100% | 100% | 100% | 100% |

**Respostas ótimas nas aberturas** (200 decisões por posição):

| Jogadas feitas | Respostas ótimas | 1 ms | 2 ms | 5 ms | 10 ms |
|---|---|---|---|---|---|
| X no canto (0) | centro (4) | 60.0% | 95.5% | 100% | 100% |
| X numa aresta (1) | 0, 2, 4, 7 | 78.5% | 93.0% | 100% | 100% |
| X no centro (4) | cantos (0, 2, 6, 8) | 89.0% | 97.0% | 100% | 100% |
| X 0, O 4, X 8 | arestas (1, 3, 5, 7) | 100% | 100% | 100% | 100% |

**Posições táticas** (100 decisões por posição; jogadas ótimas calculadas pelo minimax):

| Posição (jogadas feitas) | Ótimas | 1 ms | 2 ms | 5 ms | 10 ms | 50 ms |
|---|---|---|---|---|---|---|
| X ganha já (0, 3, 1, 4) | 2 | 100% | 99% | 100% | 100% | 100% |
| O ganha ou bloqueia (0, 3, 1, 4, 8) | 2, 5 | 100% | 100% | 100% | 100% | 100% |
| O bloqueia (0, 4, 1) | 2 | 100% | 100% | 100% | 100% | 100% |
| X bloqueia (0, 4, 7, 2) | 6 | 100% | 100% | 100% | 100% | 100% |
| X cria um garfo (0, 1, 4, 8) | 3, 6 | 100% | 100% | 100% | 100% | 100% |
| O defende cantos opostos (0, 4, 8) | 1, 3, 5, 7 | 100% | 100% | 100% | 100% | 100% |

**Raiz no tabuleiro vazio** (1 s, cerca de 1.66 milhões de simulações): percentagem de visitas e valor `w/n` para o X de cada primeira jogada.

|   |   |   |
|---|---|---|
| 9.4% · 0.507 | 8.6% · 0.506 | 9.6% · 0.507 |
| 8.7% · 0.506 | **27.6% · 0.513** | 8.8% · 0.506 |
| 9.3% · 0.507 | 8.6% · 0.506 | 9.5% · 0.507 |

**Constante de exploração `c`** (2 ms por jogada; precisão média nas seis posições táticas, 100 decisões cada; 200 jogos do MCTS como O contra o agente aleatório):

| `c` | Precisão tática | Vitórias | Derrotas | Empates |
|---|---|---|---|---|
| 0 | 86.3% | 147 | 27 | 26 |
| 0.2 | 100% | 185 | 1 | 14 |
| 0.5 | 99.8% | 183 | 0 | 17 |
| 1 | 100% | 182 | 0 | 18 |
| √2 | 100% | 185 | 1 | 14 |
| 2 | 100% | 177 | 0 | 23 |
| 4 | 99.8% | 183 | 1 | 16 |

**Regra do MIN:** comparação com uma variante em que o MIN minimiza o UCB1 em vez do limite inferior. A variante é passada ao mesmo `MonteCarloTreeSearch` como outra `TreePolicy`, por isso tudo o resto é igual.

| Posição | Enunciado 2 ms | Variante 2 ms | Enunciado 10 ms | Variante 10 ms |
|---|---|---|---|---|
| X ganha já | 100% | 100% | 100% | 100% |
| O ganha ou bloqueia | 100% | 100% | 100% | 100% |
| O bloqueia | 100% | 100% | 100% | 100% |
| X bloqueia | 100% | 48% | 100% | 48% |
| X cria um garfo | 100% | 86% | 100% | 86% |
| O defende cantos opostos | 100% | 67% | 100% | 66% |
| **Média** | 100% | 83.5% | 100% | 83.3% |

| Jogos com 5 ms (200 contra o aleatório; 100 de cada lado entre as regras) | Vitórias do X | Vitórias do O | Empates |
|---|---|---|---|
| Aleatório (X) vs Enunciado (O) | 0 | 187 | 13 |
| Aleatório (X) vs Variante (O) | 25 | 164 | 11 |
| Enunciado (X) vs Variante (O) | 84 | 0 | 16 |
| Variante (X) vs Enunciado (O) | 1 | 49 | 50 |

**Análise**

- **Com 10 ms por jogada (cerca de 4 000 simulações) o MCTS não perdeu nenhum dos 400 jogos** contra o agente aleatório (taxa de derrotas inferior a 1% com 95% de confiança) e **empatou todos os 200 jogos contra si próprio**. Como dois jogadores perfeitos empatam sempre, isto é consistente com um jogo ótimo.
- **Com 1 ms o agente é mais fraco:** perdeu 4 jogos como O contra o agente aleatório (2.0%, IC [0.8, 5.0]) e, contra si próprio, o X ganhou 35 vezes. Os empates contra o agente aleatório não são, em geral, erros: o jogador aleatório às vezes defende por acaso, e o Jogo do Galo não tem vitória forçada. Como O, o MCTS ganha menos (86–93% contra 98.5–99.5% como X), porque o X joga primeiro e tem a iniciativa.
- **A partir de 2 ms, o MCTS escolheu uma jogada ótima em todas as 3 191 posições críticas.** Com 1 ms, todos os erros acontecem nas posições com 7 ou 8 casas vazias, ou seja, nas respostas às primeiras jogadas; a partir de 6 casas vazias acerta sempre.
- **A resposta a um canto é a decisão mais difícil:** só o centro empata, e o erro só é castigado várias jogadas depois, por um garfo. Com 1 ms o MCTS acerta em 60% dos casos; com 5 ms acerta sempre. Os erros vêm das aberturas, e não da tática imediata: nas posições táticas o MCTS acerta praticamente sempre (uma única falha em 100 com 2 ms). Segundo o minimax, na posição «O ganha ou bloqueia» bloquear também é ótimo, porque o O mantém uma vitória forçada; o critério de ótimo é manter o valor da posição, e não ganhar no menor número de jogadas.
- **O MCTS prefere abrir no centro** (27.6% das visitas). Segundo o minimax, todas as primeiras jogadas empatam; a preferência vem de as simulações aleatórias valorizarem posições com mais oportunidades de vitória contra jogadas imperfeitas. Os valores `w/n` (≈ 0.51) são estimativas enviesadas pelas simulações aleatórias, mas a *ordem* das visitas converge para jogadas ótimas, e é a ordem que decide a jogada.
- **É precisa alguma exploração.** Com `c = 0` a seleção é gulosa: o agente perde 27 dos 200 jogos contra o agente aleatório (13.5%, IC [9.4, 18.9]) e falha cerca de 14% das decisões táticas. Para qualquer `c` entre 0.2 e 4 os resultados são equivalentes (0 ou 1 derrota em 200 jogos; 99.8–100% de precisão tática).
- **A regra do MIN do enunciado é essencial.** Com a variante, nos nós MIN as respostas do adversário mais visitadas são sempre as preferidas, e as pouco visitadas, que podem ser precisamente as ameaças, quase não são exploradas. O agente falha mais de metade das vezes um bloqueio simples, perde 12.5% dos jogos contra um jogador aleatório (IC [8.6, 17.8], contra 0 derrotas da regra do enunciado) e perde a grande maioria dos jogos contra a versão correta, mesmo jogando primeiro. Mais tempo não resolve, porque o erro está na regra de seleção e não na falta de simulações.

**Limitações**

- Os resultados dependem da máquina, porque o recurso limitado é o tempo e não um número fixo de iterações; os tempos devem ser lidos através do número de simulações, e as pequenas diferenças entre execuções de `make analysis` devem-se a isso.
- A mesma posição alcançada por ordens de jogadas diferentes fica em nós diferentes (não há tabela de transposições), por isso as estatísticas não são partilhadas entre eles.
- As simulações são uniformemente aleatórias, o que enviesa os valores `w/n`. Simulações mais informadas (por exemplo, "ganha se puderes, bloqueia se tiveres de bloquear") tornariam as estimativas mais fiáveis e reduziriam os erros de abertura com orçamentos pequenos.
- A árvore é reconstruída em cada jogada; reutilizar a subárvore da jogada escolhida aproveitaria as simulações já feitas.

---

## 11. Conclusões

- O MCTS com a política UCT adaptada a dois jogadores (o MAX maximiza o limite superior, o MIN minimiza o limite inferior e os filhos não visitados são escolhidos primeiro) joga o Jogo do Galo de forma ótima com poucos milissegundos por jogada: a partir de 2 ms escolheu uma jogada ótima em todas as 3 191 posições críticas, e com 10 ms empatou todos os jogos contra si próprio e não perdeu nenhum contra o agente aleatório.
- Os erros com orçamentos pequenos concentram-se nas aberturas, onde as consequências de uma má jogada só aparecem várias jogadas depois e onde há menos simulações por segundo. A tática imediata é resolvida mesmo com algumas centenas de simulações.
- A regra do enunciado para os nós MIN é essencial: minimizar o UCB1 em vez do limite inferior reduz a precisão tática para cerca de 83% e faz o agente perder 12.5% dos jogos contra um jogador aleatório, independentemente do tempo disponível.
- É necessária alguma exploração (`c > 0`), mas neste jogo o valor exato de `c` entre 0.2 e 4 tem pouco efeito.
- Como a procura só depende do `Ilayout` e a regra de seleção é uma estratégia separada (`TreePolicy`), as classes do MCTS servem para qualquer outro jogo de dois jogadores e permitem comparar políticas de árvore de forma justa.
- A análise é reprodutível (`make analysis`), e os 218 testes unitários verificam a política de árvore com o exemplo do enunciado (Fig. 2), a consistência da árvore de procura, o minimax de referência, o jogo tático e a força do agente, com 100% de cobertura de código.

---

## 12. Referências bibliográficas e ferramentas de IA utilizadas

1. S. Russell e P. Norvig, *Artificial Intelligence: A Modern Approach*, 4.ª ed., Pearson, 2021. Capítulo 6 (*Adversarial Search*), Fig. 6.11.
2. Tic-tac-toe. Wikipédia. <https://en.wikipedia.org/wiki/Tic-tac-toe>
3. D. Silver et al., "A general reinforcement learning algorithm that masters chess, shogi, and Go through self-play", *Science* 362, 2018, pp. 1140–1144. <https://www.science.org/doi/10.1126/science.aar6404>
4. L. Kocsis e C. Szepesvári, "Bandit based Monte-Carlo Planning", *ECML 2006*, LNCS 4212, pp. 282–293.
5. P. Auer, N. Cesa-Bianchi e P. Fischer, "Finite-time Analysis of the Multiarmed Bandit Problem", *Machine Learning* 47, 2002, pp. 235–256. (UCB1)
6. C. Browne et al., "A Survey of Monte Carlo Tree Search Methods", *IEEE Transactions on Computational Intelligence and AI in Games* 4(1), 2012, pp. 1–43.
7. "Monte Carlo Tree Search for Tic-Tac-Toe Game in Java", Baeldung. <https://www.baeldung.com/java-monte-carlo-tree-search> (ponto de partida da primeira versão de `Node`, `State`, `Tree` e `UCT`).
8. Enunciado do Problema 3, *Inteligência Artificial 2026/27*, Universidade do Algarve.

**Ferramentas de IA:** o Claude Code (Anthropic, modelo Claude Opus 5.5) ajudou a refatorar e completar o código e a escrever o Javadoc, os testes unitários, o Makefile, o *workflow* de integração contínua e este README.
