import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Torre de controle: view em Java Swing, filas de pouso e decolagem em C. */
public class Torre {

    // Fundo azul-ardósia (nunca preto) e só três cores com significado.
    static final Color FUNDO = new Color(0x121a26);
    static final Color PAINEL = new Color(0x18212f);
    static final Color PAINEL2 = new Color(0x1f2a3b);
    static final Color BORDA = new Color(0x2c3a50);
    static final Color TEXTO = new Color(0xd3dbe6);
    static final Color MUDO = new Color(0x8394ab);
    static final Color OK = new Color(0x4cc38a);      // normal
    static final Color ATENCAO = new Color(0xe3ad48); // atenção
    static final Color PERIGO = new Color(0xe5534b);  // perigo

    static final String[] CATEGORIA = {"", "MED", "ALTA", "NORM", "BAIXA"}; // MED = emergência médica (1)

    static Color nivel(Fila.Aviao a) {
        if (a.prioridade() == 1 || a.combustivel() <= 10) return PERIGO;
        if (a.prioridade() == 2 || a.combustivel() <= 25) return ATENCAO;
        return OK;
    }

    static Font mono(int estilo, int tamanho) {
        return new Font(Font.MONOSPACED, estilo, tamanho);
    }

    private final JFrame janela = new JFrame("Torre de Controle · RWY 09");
    private final Radar radar = new Radar();
    private final JPanel listaPouso = coluna();
    private final JPanel listaDecolagem = coluna();
    private final JPanel alertas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel contagem = rotulo("", TEXTO, mono(Font.BOLD, 14));
    private final Fantasma fantasma = new Fantasma();
    private String aviso = "";
    private boolean pistaOcupada;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Torre().abrir());
    }

    private void abrir() {
        // filtros 10% | radar 70% | tiras 20%
        JPanel meio = new JPanel(new GridBagLayout());
        adicionarColuna(meio, painel(filtros()), 0, 0.10);
        adicionarColuna(meio, radar, 1, 0.70);
        adicionarColuna(meio, painel(ladoDireito()), 2, 0.20);

        janela.getContentPane().setBackground(FUNDO);
        janela.add(topo(), BorderLayout.NORTH);
        janela.add(meio, BorderLayout.CENTER);
        janela.add(rodape(), BorderLayout.SOUTH);
        janela.setGlassPane(fantasma);
        janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        janela.setSize(1366, 800);
        janela.setLocationRelativeTo(null);
        atualizar();
        janela.setVisible(true);
    }

    // ---------- barras de topo e rodapé ----------

    private JComponent topo() {
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        esquerda.setOpaque(false);
        esquerda.add(rotulo("TWR · RWY 09", TEXTO, new Font(Font.SANS_SERIF, Font.BOLD, 15)));
        esquerda.add(rotulo("VENTO 090°/08KT (SIM)", MUDO, mono(Font.PLAIN, 13)));
        esquerda.add(rotulo("QNH 1015 (SIM)", MUDO, mono(Font.PLAIN, 13)));

        JLabel relogio = rotulo("", TEXTO, mono(Font.BOLD, 22));
        ZoneId brasilia = ZoneId.of("America/Sao_Paulo");
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("HH:mm:ss 'BRT'");
        Runnable tique = () -> relogio.setText(ZonedDateTime.now(brasilia).format(formato));
        tique.run();
        new Timer(1000, e -> tique.run()).start();

        JPanel topo = new JPanel(new BorderLayout());
        topo.setBackground(PAINEL);
        topo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDA), BorderFactory.createEmptyBorder(10, 0, 10, 16)));
        topo.add(esquerda, BorderLayout.WEST);
        topo.add(relogio, BorderLayout.EAST);
        return topo;
    }

    private JComponent rodape() {
        alertas.setOpaque(false);
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBackground(PAINEL);
        rodape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDA), BorderFactory.createEmptyBorder(10, 8, 10, 16)));
        rodape.add(alertas, BorderLayout.CENTER);
        rodape.add(contagem, BorderLayout.EAST);
        return rodape;
    }

    // ---------- filtros (decluttering) ----------

    private JComponent filtros() {
        JPanel botoes = new JPanel(new GridLayout(3, 1, 0, 6));
        botoes.setOpaque(false);
        botoes.add(alternar("ANÉIS", () -> radar.aneis = !radar.aneis, () -> radar.aneis));
        botoes.add(alternar("SOLO", () -> radar.solo = !radar.solo, () -> radar.solo));
        botoes.add(alternar("ETIQUETA", () -> radar.etiquetaCompleta = !radar.etiquetaCompleta, () -> radar.etiquetaCompleta));
        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(botoes, BorderLayout.NORTH);
        return topo;
    }

    private JButton alternar(String nome, Runnable trocar, BooleanSupplier ligado) {
        JButton b = botao("");
        Runnable marcar = () -> b.setText((ligado.getAsBoolean() ? "■ " : "□ ") + nome);
        b.addActionListener(e -> {
            trocar.run();
            marcar.run();
            radar.repaint();
        });
        marcar.run();
        return b;
    }

    // ---------- tiras e formulário ----------

    private JComponent ladoDireito() {
        JPanel listas = new JPanel(new GridLayout(2, 1, 0, 8));
        listas.setOpaque(false);
        listas.add(secao("POUSO", listaPouso));
        listas.add(secao("TÁXI / DECOLAGEM", listaDecolagem));

        JPanel lado = new JPanel(new BorderLayout(0, 8));
        lado.setOpaque(false);
        lado.add(listas, BorderLayout.CENTER);
        lado.add(formulario(), BorderLayout.SOUTH);
        return lado;
    }

    private JComponent formulario() {
        Campo codigo = new Campo("INDICATIVO");
        Campo modelo = new Campo("TIPO (B738)");
        Campo combustivel = new Campo("COMB %");
        combustivel.setText("60");

        boolean[] chegada = {true};
        int[] prioridade = {3};
        JPanel prioridades = segmentado(new String[] {"MED", "ALTA", "NORM", "BAIXA"}, 2, i -> prioridade[0] = i + 1);
        JPanel tipo = segmentado(new String[] {"CHEGADA", "PARTIDA"}, 0, i -> {
            chegada[0] = i == 0;
            prioridades.setVisible(chegada[0]);
            combustivel.setEnabled(chegada[0]);
        });

        JButton criar = botao("CRIAR TIRA");
        marcar(criar, true);
        criar.addActionListener(e -> {
            String cod = codigo.getText().trim().toUpperCase();
            String mod = modelo.getText().trim().toUpperCase();
            if (cod.isEmpty() || cod.length() > 19 || mod.length() > 39) {
                avisar("INDICATIVO VAZIO OU MUITO LONGO");
                return;
            }
            boolean ok;
            if (chegada[0]) {
                int comb;
                try {
                    comb = Integer.parseInt(combustivel.getText().trim());
                } catch (NumberFormatException ex) {
                    comb = -1;
                }
                if (comb < 0 || comb > 100) {
                    avisar("COMBUSTÍVEL DE 0 A 100");
                    return;
                }
                ok = Fila.inserirPouso(new Fila.Aviao(cod, mod, prioridade[0], comb));
            } else {
                ok = Fila.inserirDecolagem(new Fila.Aviao(cod, mod, 1, 0));
            }
            if (!ok) {
                avisar("INFORME O TIPO DA AERONAVE");
                return;
            }
            codigo.setText("");
            modelo.setText("");
            codigo.requestFocusInWindow();
            atualizar();
        });

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.setOpaque(false);
        form.add(tipo);
        form.add(linha(codigo, modelo));
        form.add(prioridades);
        form.add(linha(combustivel, criar));
        return form;
    }

    /** Recarrega as filas do C e redesenha a tela. */
    private void atualizar() {
        List<Fila.Aviao> pousos = Fila.listaPouso();
        List<Fila.Aviao> decolagens = Fila.listaDecolagem();
        preencher(listaPouso, pousos, true);
        preencher(listaDecolagem, decolagens, false);
        contagem.setText("ARR " + pousos.size() + " · DEP " + decolagens.size());
        radar.repaint();
        atualizarAlertas();
    }

    private void preencher(JPanel lista, List<Fila.Aviao> avioes, boolean pouso) {
        lista.removeAll();
        if (avioes.isEmpty()) {
            lista.add(rotulo("  Fila vazia", MUDO, new Font(Font.SANS_SERIF, Font.PLAIN, 12)));
        }
        for (int i = 0; i < avioes.size(); i++) {
            Fila.Aviao a = avioes.get(i);
            String info = pouso
                    ? String.format("%s %s · COMB %d%%", a.modelo(), CATEGORIA[a.prioridade()], a.combustivel())
                    : String.format("%s · #%d", a.modelo(), i + 1);
            Tira tira = new Tira(a, info, pouso ? nivel(a) : OK, i == 0);
            if (i == 0) {
                permitirArrastar(tira, pouso); // só o primeiro: o C sempre remove o primeiro da fila
            }
            lista.add(tira);
            lista.add(Box.createVerticalStrut(6));
        }
        lista.revalidate();
        lista.repaint();
    }

    // ---------- arrastar a tira até a pista ----------

    private void permitirArrastar(Tira tira, boolean pouso) {
        MouseAdapter gesto = new MouseAdapter() {
            private Point pegada;

            @Override
            public void mousePressed(MouseEvent e) {
                pegada = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                Point naJanela = SwingUtilities.convertPoint(tira, e.getPoint(), janela.getRootPane());
                fantasma.mostrar(tira, new Point(naJanela.x - pegada.x, naJanela.y - pegada.y));
                radar.arrastando = true;
                radar.sobrePista = radar.naPista(SwingUtilities.convertPoint(tira, e.getPoint(), radar));
                radar.repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                boolean arrastou = radar.arrastando;
                fantasma.esconder();
                radar.arrastando = radar.sobrePista = false;
                radar.repaint();
                if (arrastou && radar.naPista(SwingUtilities.convertPoint(tira, e.getPoint(), radar))) {
                    autorizar(pouso);
                }
            }
        };
        tira.addMouseListener(gesto);
        tira.addMouseMotionListener(gesto);
    }

    private void autorizar(boolean pouso) {
        if (pistaOcupada) {
            avisar("PISTA OCUPADA");
            return;
        }
        Fila.Aviao a = pouso ? Fila.autorizarPouso() : Fila.autorizarDecolagem();
        if (a == null) {
            return;
        }
        pistaOcupada = radar.ocupada = true;
        radar.status = "RWY 09 OCUPADA · " + a.codigo() + (pouso ? " POUSANDO" : " DECOLANDO");
        atualizar();
        depoisDe(4000, () -> {
            pistaOcupada = radar.ocupada = false;
            radar.status = "RWY 09 LIVRE";
            atualizar();
        });
    }

    // ---------- alertas ----------

    private void avisar(String texto) {
        aviso = texto;
        atualizarAlertas();
        depoisDe(4000, () -> {
            if (aviso.equals(texto)) {
                aviso = "";
                atualizarAlertas();
            }
        });
    }

    private void atualizarAlertas() {
        alertas.removeAll();
        if (!aviso.isEmpty()) {
            alertas.add(alerta(aviso, ATENCAO));
        }
        for (Fila.Aviao a : Fila.listaPouso()) {
            Color cor = nivel(a);
            if (cor != OK) {
                alertas.add(alerta(a.codigo() + " " + CATEGORIA[a.prioridade()] + " COMB " + a.combustivel() + "%", cor));
            }
        }
        if (alertas.getComponentCount() == 0) {
            alertas.add(alerta("SEM ALERTAS", OK));
        }
        alertas.revalidate();
        alertas.repaint();
    }

    // ---------- componentes pequenos ----------

    private static void depoisDe(int ms, Runnable acao) {
        Timer t = new Timer(ms, e -> acao.run());
        t.setRepeats(false);
        t.start();
    }

    private static JLabel alerta(String texto, Color cor) {
        JLabel l = rotulo(texto, cor, mono(Font.BOLD, 12));
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(cor), BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        return l;
    }

    private static JLabel rotulo(String texto, Color cor, Font fonte) {
        JLabel l = new JLabel(texto);
        l.setForeground(cor);
        l.setFont(fonte);
        return l;
    }

    private static JPanel coluna() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    private static JComponent secao(String titulo, JPanel lista) {
        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(lista, BorderLayout.NORTH);
        JScrollPane rolagem = new JScrollPane(topo);
        rolagem.setBorder(null);
        rolagem.getViewport().setBackground(PAINEL);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        rolagem.getVerticalScrollBar().setUI(new BarraEscura());
        rolagem.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));

        JPanel secao = new JPanel(new BorderLayout(0, 6));
        secao.setOpaque(false);
        secao.add(rotulo(titulo, MUDO, new Font(Font.SANS_SERIF, Font.PLAIN, 11)), BorderLayout.NORTH);
        secao.add(rolagem, BorderLayout.CENTER);
        return secao;
    }

    private static JComponent painel(JComponent conteudo) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PAINEL);
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        p.add(conteudo);
        return p;
    }

    private static JPanel linha(JComponent a, JComponent b) {
        JPanel p = new JPanel(new GridLayout(1, 2, 6, 0));
        p.setOpaque(false);
        p.add(a);
        p.add(b);
        return p;
    }

    private static void adicionarColuna(JPanel destino, JComponent c, int coluna, double peso) {
        c.setPreferredSize(new Dimension(1, 1)); // o espaço é dividido só pelos pesos
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = coluna;
        g.weightx = peso;
        g.weighty = 1;
        g.fill = GridBagConstraints.BOTH;
        destino.add(c, g);
    }

    private static final Border BORDA_BOTAO = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDA), BorderFactory.createEmptyBorder(6, 8, 6, 8));

    private static JButton botao(String texto) {
        JButton b = new JButton(texto);
        b.setUI(new BasicButtonUI());
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        b.setBorder(BORDA_BOTAO);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(60, 44)); // alvo de toque de 44 px
        marcar(b, false);
        return b;
    }

    private static void marcar(JButton b, boolean selecionado) {
        b.setBackground(selecionado ? TEXTO : PAINEL2);
        b.setForeground(selecionado ? FUNDO : TEXTO);
    }

    /** Botões em que só um fica selecionado. */
    private static JPanel segmentado(String[] rotulos, int inicial, IntConsumer escolher) {
        JPanel p = new JPanel(new GridLayout(1, rotulos.length, 4, 0));
        p.setOpaque(false);
        JButton[] botoes = new JButton[rotulos.length];
        for (int i = 0; i < rotulos.length; i++) {
            int indice = i;
            botoes[i] = botao(rotulos[i]);
            botoes[i].addActionListener(e -> {
                for (int j = 0; j < botoes.length; j++) {
                    marcar(botoes[j], j == indice);
                }
                escolher.accept(indice);
            });
            marcar(botoes[i], i == inicial);
            p.add(botoes[i]);
        }
        return p;
    }

    // ---------- tira de voo ----------

    static final class Tira extends JComponent {
        private final Fila.Aviao aviao;
        private final String info;
        private final Color cor;
        private final boolean ativa;

        Tira(Fila.Aviao aviao, String info, Color cor, boolean ativa) {
            this.aviao = aviao;
            this.info = info;
            this.cor = cor;
            this.ativa = ativa;
            int altura = ativa ? 66 : 52;
            setPreferredSize(new Dimension(200, altura));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, altura));
            setAlignmentX(LEFT_ALIGNMENT);
            if (ativa) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setToolTipText("Arraste até a pista para autorizar");
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            desenhar((Graphics2D) g, 0, 0, getWidth(), getHeight());
        }

        void desenhar(Graphics2D g, int x, int y, int w, int h) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(PAINEL2);
            g.fillRoundRect(x, y, w - 1, h - 1, 8, 8);
            g.setColor(ativa ? MUDO : BORDA);
            g.drawRoundRect(x, y, w - 1, h - 1, 8, 8);
            g.setColor(cor);
            g.fillRect(x + 1, y + 1, 6, h - 2);

            g.setColor(ativa ? TEXTO : MUDO);
            g.setFont(mono(Font.BOLD, 17));
            g.drawString(aviao.codigo(), x + 16, y + 22);
            g.setColor(MUDO);
            g.setFont(mono(Font.PLAIN, 12));
            g.drawString(info, x + 16, y + 40);
            if (ativa) {
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
                g.drawString("ARRASTE ATÉ A PISTA", x + 16, y + 57);
            }
        }
    }

    /** Cópia da tira que segue o ponteiro durante o arraste (desenhada no glass pane). */
    static final class Fantasma extends JComponent {
        private Tira tira;
        private Point posicao;

        void mostrar(Tira tira, Point posicao) {
            this.tira = tira;
            this.posicao = posicao;
            setVisible(true);
            repaint();
        }

        void esconder() {
            tira = null;
            setVisible(false);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            if (tira == null) {
                return;
            }
            Graphics2D g = (Graphics2D) g0.create();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.9f));
            tira.desenhar(g, posicao.x, posicao.y, tira.getWidth(), tira.getHeight());
            g.dispose();
        }
    }

    /** Barra de rolagem fina e escura, sem setas. */
    static final class BarraEscura extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = BORDA;
            trackColor = PAINEL;
        }

        @Override
        protected JButton createDecreaseButton(int orientacao) { return semSeta(); }

        @Override
        protected JButton createIncreaseButton(int orientacao) { return semSeta(); }

        private static JButton semSeta() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }
    }

    /** Campo de texto escuro com dica quando está vazio. */
    static final class Campo extends JTextField {
        private final String dica;

        Campo(String dica) {
            this.dica = dica;
            setBackground(FUNDO);
            setForeground(TEXTO);
            setCaretColor(TEXTO);
            setDisabledTextColor(BORDA);
            setFont(mono(Font.PLAIN, 15));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDA), BorderFactory.createEmptyBorder(0, 10, 0, 10)));
            setPreferredSize(new Dimension(60, 44));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && !hasFocus()) {
                g.setColor(MUDO);
                g.setFont(getFont());
                g.drawString(dica, 10, getHeight() / 2 + 5);
            }
        }
    }
}