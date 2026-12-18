# 03 — Design: pacote `gui.ds` (contrato 0.2.0 — paleta sóbria Q15)

Dono: **jybank-design**. Tudo abaixo é `public` no pacote `gui.ds`. Front usa `gui.ds` e o `Ui` antigo; App usa
**só** `gui.ds` (não enxerga o `gui` package-private). Todo componente lê as cores **na hora de pintar**
(`Tokens.x()`), para que a troca de tema valha sem recriar nada que não precise.

## Compatibilidade
- A API estática atual de `gui.Ui` (botao, cartao, tabela, formulario, mensagem, erro, executar…) **continua
  existindo com as mesmas assinaturas**, mas passa a usar os tokens e o visual novo. Assim as telas antigas
  já ficam com cara nova antes do Front migrar cada uma.
- `gui.Temas.carregar/alternar/definir` continuam; por dentro passam a usar `gui.ds.Tema`.

## `Tokens` (classe final, só estáticos)
```java
// marca (fixas) — Q15: GRAFITE, VERDE, VERDE_ESCURO, VERDE_CLARO, SALVIA
// (NOITE, ROXO_PROFUNDO, ROXO, LILAS, CIANO ficam como aliases @Deprecated)
public static Color corDestaque();          // cor sólida de cartão de saldo/avatar/cabeçalho
// por tema (métodos, mudam com Tema)
public static Color fundo(), superficie(), superficieAlta() /* cartão elevado, folhas */, campo(),
                    texto(), textoSuave(), textoSobrePrimaria(), borda(), divisor(),
                    primaria(), primariaHover(), primariaPressionada(), acento(),
                    sucesso(), erro(), aviso(), info(),
                    sucessoFundo(), erroFundo(), avisoFundo(), infoFundo(),   // fundos suaves de chip/alerta
                    sombra(), selecao(), trilho();
public static Color[] categorias();          // 6 cores para gráficos, distinguíveis nos dois temas
public static GradientPaint gradienteMarca(float x0, float y0, float x1, float y1); // Q15: devolve pintura SÓLIDA
// espaçamento (px)
public static final int ESP_1 = 4, ESP_2 = 8, ESP_3 = 12, ESP_4 = 16, ESP_5 = 24, ESP_6 = 32, ESP_7 = 48;
// raios
public static final int RAIO_P = 8, RAIO_M = 12, RAIO_G = 16, RAIO_XG = 24;
// tipografia (Roboto via gui.Marca)
public enum Tipo { DISPLAY /*32 bold*/, TITULO /*22 bold*/, SUBTITULO /*17 medium/bold*/, CORPO /*14*/,
                   CORPO_FORTE /*14 bold*/, LEGENDA /*12*/, NUMERO /*28 bold, para saldos*/ }
public static Font fonte(Tipo tipo);
public static double contraste(Color a, Color b);   // razão WCAG
```

## `Tema`
```java
public static boolean escuro();
public static void definir(boolean escuro);          // troca a paleta, reinstala o LAF e avisa os ouvintes (na EDT)
public static void alternar();                       // inverte e grava a preferência (gui.Temas registra quem grava)
public static void ouvir(Runnable aoMudar);          // chamado depois de cada troca
public static void pararDeOuvir(Runnable aoMudar);
```

## `Icones`
```java
public enum Nome { INICIO, PIX, CARTAO, EXTRATO, TRANSFERIR, DEPOSITO, SAQUE, GRAFICO, PERFIL, CONFIG, SAIR,
                   SOL, LUA, CELULAR, OLHO, OLHO_FECHADO, CADEADO, CADEADO_ABERTO, COPIAR, DOWNLOAD, MAIS,
                   CHEVRON_DIREITA, CHEVRON_ESQUERDA, SINO, ALVO, CALENDARIO, BUSCA, CHECK, ALERTA, INFO,
                   FECHAR, QRCODE, RECIBO, CARTEIRA, CHAVE, LIXEIRA, RELOGIO, COMPRA, ESTORNO }
public static Icon icone(Nome nome, int tamanho);              // cor = Tokens.texto() na hora de pintar
public static Icon icone(Nome nome, int tamanho, Color cor);   // cor fixa
```
Desenhados com Graphics2D (traço de ~1,75 px em 24 px, cantos arredondados), sem arquivos de imagem.

## Componentes
```java
public class Cartao extends JPanel {                  // superfície com cantos RAIO_G e sombra suave
    public Cartao();                                   // BorderLayout, padding ESP_5
    public Cartao(String titulo);                      // com cabeçalho (Tipo.SUBTITULO)
    public Cartao(String titulo, JComponent acaoDireita);
    public Cartao comConteudo(JComponent c);
    public Cartao comPadding(int px);
    public Cartao elevacao(int nivel);                 // 0 = só borda, 1 = padrão, 2 = destaque
    public Cartao destaque(boolean gradienteMarca);    // fundo com gradiente da marca e texto claro (cartão de saldo)
    public Cartao aoClicar(Runnable acao);             // hover + cursor de mão
}

public class Botao extends JButton {
    public enum Estilo { PRIMARIO, SECUNDARIO, FANTASMA, PERIGO, SUCESSO }
    public enum Tamanho { PEQUENO /*32px*/, MEDIO /*40px*/, GRANDE /*48px*/ }
    public static Botao primario(String texto, Runnable acao);
    public static Botao secundario(String texto, Runnable acao);
    public static Botao fantasma(String texto, Runnable acao);
    public static Botao perigo(String texto, Runnable acao);
    public static Botao icone(Icones.Nome icone, String dica, Runnable acao);   // botão redondo só com ícone
    public Botao comIcone(Icones.Nome icone);
    public Botao tamanho(Tamanho t);
    public Botao larguraTotal();
}

public class AcaoRapida extends JComponent {          // ícone em círculo + rótulo embaixo (atalhos "Pix", "Transferir"…)
    public AcaoRapida(Icones.Nome icone, String rotulo, Runnable acao);
}

public class CampoTexto extends JPanel {               // campo arredondado com ícone opcional e placeholder
    public CampoTexto(String placeholder);
    public CampoTexto(String placeholder, Icones.Nome icone);
    public JTextField campo();
    public String texto(); public void texto(String t);
    public CampoTexto erro(String mensagemOuNull);     // borda vermelha + mensagem embaixo
}
public class CampoSenha extends CampoTexto {           // JPasswordField + botão olho para mostrar/ocultar
    public CampoSenha(String placeholder);
    public String senha();                             // campo() devolve o JPasswordField
}
public class CampoValor extends CampoTexto {           // "R$ 0,00", digitação de centavos da direita para a esquerda
    public CampoValor();
    public BigDecimal valor();                         // null se vazio
    public void valor(BigDecimal v);
}

public class Chip extends JComponent {
    public enum Tipo { NEUTRO, MARCA, SUCESSO, ERRO, AVISO, INFO }
    public Chip(String texto, Tipo tipo);
    public static Chip filtro(String texto, boolean selecionado, Consumer<Boolean> aoMudar);  // selecionável
    public void selecionado(boolean s); public boolean selecionado();
}

public class Avatar extends JComponent { public Avatar(String nome, int tamanho); }   // iniciais em círculo com gradiente

public class ItemLista extends JPanel {                // linha de lista: ícone em círculo, título, subtítulo, valor à direita
    public ItemLista(Icon icone, String titulo, String subtitulo, String valorDireita, Color corValor);
    public static ItemLista transacao(domain.Transacao t);  // ícone/cor/sinal pelo tipo, data dd/MM HH:mm, valor formatado
    public ItemLista aoClicar(Runnable acao);
}

public class EstadoVazio extends JPanel { public EstadoVazio(Icones.Nome icone, String titulo, String texto, JComponent acaoOuNull); }

public class CartaoVisual extends JComponent {         // desenho de cartão de crédito (proporção 1,586), gradiente, chip, final, apelido, validade
    public CartaoVisual(String apelido, String numeroMascarado, String validade, String titular);
    public void bloqueado(boolean b);                  // cinza + cadeado
    public void cancelado(boolean b);
}

public class GraficoRosca extends JComponent {
    public record Fatia(String rotulo, double valor, Color cor) { }
    public void dados(List<Fatia> fatias);
    public void textoCentral(String titulo, String valor);
    public JComponent legenda();                       // legenda pronta (cor, rótulo, %)
}
public class GraficoBarras extends JComponent {
    public record Barra(String rotulo, double valor, Color cor /* null = primaria */) { }
    public void dados(List<Barra> barras);
    public void horizontal(boolean h);
}
public class GraficoLinha extends JComponent {
    public record Ponto(String rotulo, double valor) { }
    public void pontos(List<Ponto> pontos);            // área preenchida com gradiente suave, marcador no último ponto
}

public final class Textos {                            // rótulos prontos com a fonte/cor certa
    public static JLabel display(String t), titulo(String t), subtitulo(String t), corpo(String t),
                         legenda(String t), suave(String t), valor(BigDecimal v);   // valor: formatado em R$, verde/vermelho pelo sinal
    public static JLabel quebraLinha(String t, int largura);  // HTML com largura fixa
}

public final class Rolagem {
    public static JScrollPane de(JComponent c);        // sem borda, barra fina (BarraRolagemUI), rolagem suave (16 px)
}

public final class Avisos {                            // toast
    public enum Tipo { SUCESSO, ERRO, AVISO, INFO }
    public static void mostrar(Component referencia, String titulo, String texto, Tipo tipo);
    // perto da janela de 'referencia'; no app celular aparece dentro da moldura (o App pode passar a própria tela)
}

public class Alternador extends JComponent {           // switch liga/desliga animado
    public Alternador(boolean ligado, Consumer<Boolean> aoMudar);
    public void ligado(boolean l); public boolean ligado();
}

public class BarraProgresso extends JComponent { public void valor(double zeroAUm); public void cor(Color c); }
```

## Testes obrigatórios (**T** `gui/ds`)
- Contraste ≥ 4,5 de `texto()`/`textoSuave()` sobre `fundo()`/`superficie()` e de `textoSobrePrimaria()` sobre
  `primaria()`, nos dois temas.
- Todos os componentes e todos os ícones montam e pintam num `BufferedImage` nos dois temas sem exceção.
- `Tema.ouvir` é chamado na troca.
