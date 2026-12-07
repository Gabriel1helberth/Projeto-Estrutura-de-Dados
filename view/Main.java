import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Tela da torre de controle. Toda a logica das filas fica no C;
 * esta classe so desenha e chama a ponte (Aeroporto).
 */
public class Main extends JFrame {

    // ---------- cores ----------
    static final Color FUNDO        = new Color(0xC6C5BE);
    static final Color PAINEL       = new Color(0xDCDBD4);
    static final Color BARRA        = new Color(0x34342F);
    static final Color LINHA        = new Color(0x4A4A44);
    static final Color TEXTO        = new Color(0x161616);
    static final Color TEXTO_FRACO  = new Color(0x606059);
    static final Color QUADRO       = new Color(0xA9A8A0);   // fundo do quadro de fichas
    static final Color FICHA_CHEGADA = new Color(0xF1E5AE);  // ficha amarela (chegada)
    static final Color FICHA_SAIDA  = new Color(0xC3D8EA);   // ficha azul (saida)
    static final Color ALERTA       = new Color(0xB0261C);
    static final Color OK           = new Color(0x2F6B2F);
    static final Color ATENCAO      = new Color(0x8C6400);

    static final Color RADAR_FUNDO  = new Color(0x101411);
    static final Color RADAR_GRADE  = new Color(0x2A3830);
    static final Color RADAR_EIXO   = new Color(0x4A5F50);
    static final Color RADAR_ALVO   = new Color(0xD6E2CF);
    static final Color RADAR_ROTULO = new Color(0x9FB898);
    static final Color RADAR_ALERTA = new Color(0xE8685C);

    static final int MAX_CODIGO = 19;          // char codigo[20]
    static final int MAX_MODELO = 39;          // char modelo[40]
    static final int COMBUSTIVEL_BAIXO = 500;  // abaixo disso: MIN FUEL

    static final String MONO = escolherFonte("Consolas", "DejaVu Sans Mono", "Lucida Console", Font.MONOSPACED);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    // ---------- filas (ponteiros do C) ----------
    private final long filaPouso = Aeroporto.criarFilaPouso();
    private final long filaDecolagem = Aeroporto.criarFilaDecolagem();
    private Aviao[] pousos = new Aviao[0];
    private Aviao[] decolagens = new Aviao[0];

    // ---------- componentes ----------
    private final JTextField campoCodigo = campo(8);
    private final JTextField campoModelo = campo(14);
    private final JTextField campoCombustivel = campo(6);
    private final JComboBox<String> campoPrioridade = new JComboBox<>(new String[]{"1", "2", "3", "4", "5"});
    private final JLabel lblErro = rotulo(" ", sans(Font.PLAIN, 12), ALERTA);

    private final DefaultListModel<Aviao> modeloPouso = new DefaultListModel<>();
    private final DefaultListModel<Aviao> modeloDecolagem = new DefaultListModel<>();
    private final JLabel contPouso = rotulo("0", mono(Font.BOLD, 13), Color.WHITE);
    private final JLabel contDecolagem = rotulo("0", mono(Font.BOLD, 13), Color.WHITE);

    private final Radar radar = new Radar();
    private final JTextPane log = new JTextPane();
    private final JLabel lblPista = rotulo(" ", mono(Font.BOLD, 13), Color.WHITE);
    private final JLabel lblRelogio = rotulo(" ", mono(Font.BOLD, 15), Color.WHITE);
    private javax.swing.Timer timerPista;
    private final Random sorteio = new Random();

    public Main() {
        super("Torre de Controle");
        getContentPane().setBackground(FUNDO);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                Aeroporto.liberarFilaPouso(filaPouso);
                Aeroporto.liberarFilaDecolagem(filaDecolagem);
            }
        });

        setLayout(new BorderLayout(0, 6));
        add(cabecalho(), BorderLayout.NORTH);
        add(centro(), BorderLayout.CENTER);
        add(rodape(), BorderLayout.SOUTH);

        campoPrioridade.setSelectedIndex(2);
        campoPrioridade.setFont(mono(Font.PLAIN, 13));
        campoCombustivel.setText("1000");
        pista(true, null);
        atualizar();
        registrar(TEXTO_FRACO, "Sistema iniciado. Pista 09/27 livre.");

        new javax.swing.Timer(50, e -> tick()).start();
        setMinimumSize(new Dimension(1150, 700));
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }

    // =====================================================================
    // Montagem da tela
    // =====================================================================

    private JPanel cabecalho() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BARRA);
        p.setBorder(new EmptyBorder(6, 10, 6, 10));
        p.add(rotulo("TWR   PISTA 09/27", mono(Font.BOLD, 15), Color.WHITE), BorderLayout.WEST);

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        direita.setOpaque(false);
        lblPista.setOpaque(true);
        lblPista.setBorder(new EmptyBorder(3, 10, 3, 10));
        direita.add(lblPista);
        direita.add(lblRelogio);
        p.add(direita, BorderLayout.EAST);
        return p;
    }

    private JPanel centro() {
        JPanel c = new JPanel(new GridBagLayout());
        c.setOpaque(false);
        c.setBorder(new EmptyBorder(0, 8, 0, 8));
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.insets = new Insets(0, 0, 0, 6);

        gc.gridx = 0; gc.weightx = 0.44;
        radar.setBorder(new LineBorder(LINHA));
        c.add(radar, gc);

        gc.gridx = 1; gc.weightx = 0.28;
        c.add(quadro("CHEGADAS (POUSO)", modeloPouso, true, contPouso, "Autorizar pouso", this::autorizarPouso), gc);

        gc.gridx = 2; gc.weightx = 0.28; gc.insets = new Insets(0, 0, 0, 0);
        c.add(quadro("SAÍDAS (DECOLAGEM)", modeloDecolagem, false, contDecolagem, "Autorizar decolagem", this::autorizarDecolagem), gc);
        return c;
    }

    private JPanel rodape() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 8, 8, 8));
        p.add(formulario(), BorderLayout.NORTH);

        log.setEditable(false);
        log.setBackground(new Color(0xF2F1EC));
        log.setBorder(new EmptyBorder(4, 8, 4, 8));
        JScrollPane sp = new JScrollPane(log);
        sp.setBorder(new LineBorder(LINHA));
        sp.setPreferredSize(new Dimension(100, 115));
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JPanel formulario() {
        JPanel linha = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        linha.setOpaque(false);
        linha.add(rotulo("Código", sans(Font.PLAIN, 12), TEXTO));
        linha.add(campoCodigo);
        linha.add(Box.createHorizontalStrut(6));
        linha.add(rotulo("Modelo", sans(Font.PLAIN, 12), TEXTO));
        linha.add(campoModelo);
        linha.add(Box.createHorizontalStrut(6));
        linha.add(rotulo("Prioridade (1 = emergência médica)", sans(Font.PLAIN, 12), TEXTO));
        linha.add(campoPrioridade);
        linha.add(Box.createHorizontalStrut(6));
        linha.add(rotulo("Combustível", sans(Font.PLAIN, 12), TEXTO));
        linha.add(campoCombustivel);
        linha.add(Box.createHorizontalStrut(10));
        linha.add(botao("Gerar dados", this::gerarVoo));
        linha.add(botao("Solicitar pouso", this::solicitarPouso));
        linha.add(botao("Solicitar decolagem", this::solicitarDecolagem));

        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(PAINEL);
        p.setBorder(new CompoundBorder(new LineBorder(LINHA), new EmptyBorder(8, 4, 6, 8)));
        p.add(linha, BorderLayout.CENTER);
        lblErro.setBorder(new EmptyBorder(0, 8, 0, 0));
        p.add(lblErro, BorderLayout.SOUTH);
        return p;
    }

    /** Quadro de fichas de voo: cabecalho escuro, lista de fichas e botao. */
    private JPanel quadro(String titulo, DefaultListModel<Aviao> modelo, boolean chegada,
                          JLabel contador, String textoBotao, Runnable acao) {
        JPanel topo = new JPanel(new BorderLayout());
        topo.setBackground(BARRA);
        topo.setBorder(new EmptyBorder(5, 8, 5, 8));
        topo.add(rotulo(titulo, mono(Font.BOLD, 13), Color.WHITE), BorderLayout.WEST);
        topo.add(contador, BorderLayout.EAST);

        JList<Aviao> lista = new JList<Aviao>(modelo) {
            @Override protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                if (getModel().getSize() == 0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    suavizar(g);
                    g.setFont(mono(Font.PLAIN, 12));
                    g.setColor(new Color(0x55554F));
                    g.drawString("sem tráfego", 12, 24);
                    g.dispose();
                }
            }
        };
        lista.setBackground(QUADRO);
        lista.setFixedCellHeight(48);
        lista.setFocusable(false);
        lista.setCellRenderer(new Ficha(chegada));
        lista.setSelectionModel(new DefaultListSelectionModel() {   // so leitura
            @Override public void setSelectionInterval(int a, int b) { }
            @Override public void addSelectionInterval(int a, int b) { }
        });
        JScrollPane sp = new JScrollPane(lista);
        sp.setBorder(null);
        sp.getViewport().setBackground(QUADRO);
        sp.getVerticalScrollBar().setUnitIncrement(16);

        JButton b = botao(textoBotao, acao);
        b.setPreferredSize(new Dimension(10, 34));

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PAINEL);
        p.setBorder(new LineBorder(LINHA));
        p.add(topo, BorderLayout.NORTH);
        p.add(sp, BorderLayout.CENTER);
        JPanel base = new JPanel(new BorderLayout());
        base.setBackground(PAINEL);
        base.setBorder(new EmptyBorder(6, 6, 6, 6));
        base.add(b);
        p.add(base, BorderLayout.SOUTH);
        return p;
    }

    private static JTextField campo(int colunas) {
        JTextField t = new JTextField(colunas);
        t.setFont(mono(Font.PLAIN, 13));
        t.setBackground(Color.WHITE);
        t.setForeground(TEXTO);
        t.setBorder(new CompoundBorder(new LineBorder(LINHA), new EmptyBorder(3, 5, 3, 5)));
        return t;
    }

    private static JLabel rotulo(String texto, Font f, Color cor) {
        JLabel l = new JLabel(texto);
        l.setFont(f);
        l.setForeground(cor);
        return l;
    }

    private static JButton botao(String texto, Runnable acao) {
        JButton b = new BotaoPlano(texto);
        b.addActionListener(e -> acao.run());
        return b;
    }

    // =====================================================================
    // Acoes
    // =====================================================================

    private void solicitarPouso() {
        Aviao d = lerFormulario();
        if (d == null) return;
        if (!Aeroporto.inserirPouso(filaPouso, d.getCodigo(), d.getModelo(), d.getPrioridade(), d.getCombustivel())) {
            erro("O sistema recusou os dados do pouso.");
            return;
        }
        registrar(TEXTO, d.getCodigo() + " solicita pouso. Prioridade " + d.getPrioridade()
                + ", combustível " + d.getCombustivel() + ".");
        concluirEntrada();
    }

    private void solicitarDecolagem() {
        Aviao d = lerFormulario();
        if (d == null) return;
        if (!Aeroporto.inserirDecolagem(filaDecolagem, d.getCodigo(), d.getModelo(), d.getPrioridade(), d.getCombustivel())) {
            erro("O sistema recusou os dados da decolagem.");
            return;
        }
        registrar(TEXTO, d.getCodigo() + " pronto para decolagem.");
        concluirEntrada();
    }

    private void autorizarPouso() {
        Aviao a = Aeroporto.removerPouso(filaPouso);
        if (a == null) {
            registrar(ATENCAO, "Nenhuma aeronave aguardando pouso.");
        } else {
            registrar(OK, a.getCodigo() + " autorizado a pousar, pista 09.");
            ocuparPista("POUSO " + a.getCodigo());
        }
        atualizar();
    }

    private void autorizarDecolagem() {
        Aviao a = Aeroporto.removerDecolagem(filaDecolagem);
        if (a == null) {
            registrar(ATENCAO, "Nenhuma aeronave aguardando decolagem.");
        } else {
            registrar(OK, a.getCodigo() + " autorizado a decolar, pista 09.");
            ocuparPista("DECOLAGEM " + a.getCodigo());
        }
        atualizar();
    }

    private void concluirEntrada() {
        lblErro.setText(" ");
        campoCodigo.setText("");
        campoModelo.setText("");
        campoCodigo.requestFocusInWindow();
        atualizar();
    }

    private void gerarVoo() {
        String[] companhias = {"LA", "G3", "AD", "TP", "AA", "UA"};
        String[] modelos = {"A320", "B738", "E195", "A332", "AT72", "B77W"};
        int[] pesos = {1, 2, 2, 3, 3, 3, 3, 4, 4, 5};
        campoCodigo.setText(companhias[sorteio.nextInt(companhias.length)] + (1000 + sorteio.nextInt(9000)));
        campoModelo.setText(modelos[sorteio.nextInt(modelos.length)]);
        campoCombustivel.setText(String.valueOf(200 + 50 * sorteio.nextInt(57)));
        campoPrioridade.setSelectedIndex(pesos[sorteio.nextInt(pesos.length)] - 1);
        lblErro.setText(" ");
    }

    /** Valida o formulario; devolve os dados ou null (mostrando o erro). */
    private Aviao lerFormulario() {
        String codigo = campoCodigo.getText().trim().toUpperCase();
        String modelo = campoModelo.getText().trim().toUpperCase();
        if (codigo.isEmpty() || modelo.isEmpty()) {
            erro("Informe o código e o modelo do avião.");
            return null;
        }
        if (codigo.getBytes(StandardCharsets.UTF_8).length > MAX_CODIGO) {
            erro("O código aceita no máximo " + MAX_CODIGO + " caracteres.");
            return null;
        }
        if (modelo.getBytes(StandardCharsets.UTF_8).length > MAX_MODELO) {
            erro("O modelo aceita no máximo " + MAX_MODELO + " caracteres.");
            return null;
        }
        int combustivel;
        try {
            combustivel = Integer.parseInt(campoCombustivel.getText().trim());
        } catch (NumberFormatException e) {
            erro("O combustível deve ser um número inteiro.");
            return null;
        }
        if (combustivel < 0 || combustivel > 1_000_000) {
            erro("O combustível deve estar entre 0 e 1.000.000.");
            return null;
        }
        String onde = filaDoCodigo(codigo);
        if (onde != null) {
            erro("O código " + codigo + " já está na fila de " + onde + ".");
            return null;
        }
        int prioridade = campoPrioridade.getSelectedIndex() + 1;
        return new Aviao(codigo, modelo, prioridade, combustivel);
    }

    /** Trava de duplicidade: diz em qual fila o código já está, ou null se estiver livre. */
    private String filaDoCodigo(String codigo) {
        for (Aviao a : pousos) if (a.getCodigo().equalsIgnoreCase(codigo)) return "pouso";
        for (Aviao a : decolagens) if (a.getCodigo().equalsIgnoreCase(codigo)) return "decolagem";
        return null;
    }

    private void erro(String msg) {
        lblErro.setText(msg);
        registrar(ALERTA, msg);
        Toolkit.getDefaultToolkit().beep();
    }

    // =====================================================================
    // Atualizacao da tela
    // =====================================================================

    /** Relê as duas filas do C e redesenha tudo. */
    private void atualizar() {
        pousos = Aeroporto.listarPouso(filaPouso);
        decolagens = Aeroporto.listarDecolagem(filaDecolagem);

        modeloPouso.clear();
        for (Aviao a : pousos) modeloPouso.addElement(a);
        modeloDecolagem.clear();
        for (Aviao a : decolagens) modeloDecolagem.addElement(a);

        contPouso.setText(String.valueOf(Aeroporto.quantidadePousos(filaPouso)));
        contDecolagem.setText(String.valueOf(Aeroporto.quantidadeDecolagens(filaDecolagem)));
        radar.definir(pousos);
    }

    private void tick() {
        radar.passo();
        String agora = LocalTime.now(BRASILIA).format(HORA) + " BRT";
        if (!agora.equals(lblRelogio.getText())) lblRelogio.setText(agora);
    }

    private void ocuparPista(String detalhe) {
        pista(false, detalhe);
        if (timerPista != null) timerPista.stop();
        timerPista = new javax.swing.Timer(5000, e -> pista(true, null));
        timerPista.setRepeats(false);
        timerPista.start();
    }

    private void pista(boolean livre, String detalhe) {
        lblPista.setText(livre ? "PISTA LIVRE" : "PISTA OCUPADA  " + detalhe);
        lblPista.setBackground(livre ? OK : ATENCAO);
    }

    private void registrar(Color cor, String msg) {
        StyledDocument doc = log.getStyledDocument();
        SimpleAttributeSet at = new SimpleAttributeSet();
        StyleConstants.setForeground(at, cor);
        StyleConstants.setFontFamily(at, MONO);
        StyleConstants.setFontSize(at, 12);
        try {
            if (doc.getLength() > 20000) doc.remove(0, 5000);
            doc.insertString(doc.getLength(), LocalTime.now(BRASILIA).format(HORA) + "  " + msg + "\n", at);
        } catch (BadLocationException ignorada) { }
        log.setCaretPosition(doc.getLength());
    }

    // =====================================================================
    // Utilitarios
    // =====================================================================

    static String escolherFonte(String... nomes) {
        Set<String> disponiveis = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : nomes) if (disponiveis.contains(n)) return n;
        return Font.MONOSPACED;
    }

    /** Prioridade 1 e a emergencia medica (MED); as demais aparecem como P2, P3... */
    static String rotuloPrioridade(Aviao a) { return a.getPrioridade() == 1 ? "MED" : "P" + a.getPrioridade(); }

    static Font mono(int estilo, float tamanho) { return new Font(MONO, estilo, 12).deriveFont(tamanho); }
    static Font sans(int estilo, float tamanho) { return new Font(Font.SANS_SERIF, estilo, 12).deriveFont(tamanho); }

    static void suavizar(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    /** Botao retangular cinza, sem gradiente. */
    static class BotaoPlano extends JButton {
        BotaoPlano(String texto) {
            super(texto);
            setFont(sans(Font.PLAIN, 12));
            setForeground(TEXTO);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorder(new CompoundBorder(new LineBorder(LINHA), new EmptyBorder(5, 12, 5, 12)));
        }

        @Override protected void paintComponent(Graphics g) {
            g.setColor(getModel().isPressed() ? new Color(0xB8B7B0) : new Color(0xE8E7E1));
            g.fillRect(0, 0, getWidth(), getHeight());
            super.paintComponent(g);
        }
    }

    // =====================================================================
    // Ficha de voo (flight strip)
    // =====================================================================

    static class Ficha extends JPanel implements ListCellRenderer<Aviao> {
        private final boolean chegada;
        private Aviao a;
        private int pos;

        Ficha(boolean chegada) {
            this.chegada = chegada;
            setOpaque(false);
        }

        @Override public Component getListCellRendererComponent(JList<? extends Aviao> lista, Aviao valor,
                                                                int indice, boolean sel, boolean foco) {
            a = valor;
            pos = indice + 1;
            return this;
        }

        @Override protected void paintComponent(Graphics g0) {
            if (a == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            suavizar(g);
            int x0 = 6, y0 = 3, w = getWidth() - 12, h = getHeight() - 6;

            g.setColor(chegada ? FICHA_CHEGADA : FICHA_SAIDA);
            g.fillRect(x0, y0, w, h);
            if (pos == 1) {                                   // ficha em uso: marca preta na lateral
                g.setColor(TEXTO);
                g.fillRect(x0, y0, 6, h);
            }

            int cPos = x0 + 36;                               // limites das colunas
            int cDir2 = x0 + w - 74;
            int cDir1 = cDir2 - 44;

            g.setColor(LINHA);
            g.drawRect(x0, y0, w, h);
            g.drawLine(cPos, y0, cPos, y0 + h);
            g.drawLine(cDir1, y0, cDir1, y0 + h);
            g.drawLine(cDir2, y0, cDir2, y0 + h);

            int meio = y0 + h / 2;

            g.setFont(mono(Font.PLAIN, 13));                  // posicao
            g.setColor(TEXTO);
            centralizar(g, String.format("%02d", pos), x0 + (pos == 1 ? 6 : 0), cPos, meio + 5);

            g.setFont(mono(Font.BOLD, 15));                   // indicativo e modelo
            g.drawString(a.getCodigo(), cPos + 8, y0 + 18);
            g.setFont(mono(Font.PLAIN, 11));
            g.setColor(TEXTO_FRACO);
            g.drawString(a.getModelo(), cPos + 8, y0 + h - 7);

            if (chegada) {
                g.setFont(mono(Font.BOLD, 14));               // prioridade
                g.setColor(a.getPrioridade() == 1 ? ALERTA : TEXTO);
                centralizar(g, rotuloPrioridade(a), cDir1, cDir2, meio + 5);

                boolean baixo = a.getCombustivel() < COMBUSTIVEL_BAIXO;
                g.setFont(mono(Font.PLAIN, 9));               // combustivel
                g.setColor(baixo ? ALERTA : TEXTO_FRACO);
                centralizar(g, baixo ? "MIN FUEL" : "COMB", cDir2, x0 + w, y0 + 13);
                g.setFont(mono(Font.BOLD, 13));
                g.setColor(baixo ? ALERTA : TEXTO);
                centralizar(g, String.valueOf(a.getCombustivel()), cDir2, x0 + w, y0 + h - 8);
            } else {
                g.setFont(mono(Font.PLAIN, 9));
                g.setColor(TEXTO_FRACO);
                centralizar(g, "PST", cDir1, cDir2, y0 + 13);
                centralizar(g, "SITUAÇÃO", cDir2, x0 + w, y0 + 13);
                g.setFont(mono(Font.BOLD, 13));
                g.setColor(TEXTO);
                centralizar(g, "09", cDir1, cDir2, y0 + h - 8);
                centralizar(g, pos == 1 ? "PRÓX" : "AGRD", cDir2, x0 + w, y0 + h - 8);
            }
            g.dispose();
        }

        private static void centralizar(Graphics2D g, String s, int esq, int dir, int y) {
            g.drawString(s, esq + (dir - esq - g.getFontMetrics().stringWidth(s)) / 2, y);
        }
    }

    // =====================================================================
    // Radar: sequencia de aproximacao no prolongamento da pista 09
    // =====================================================================

    /**
     * O 1o da fila de pouso fica mais perto da cabeceira; os outros vem atras,
     * na mesma reta. Quando um aviao entra, ele se desloca da borda ate a sua posicao.
     */
    static class Radar extends JPanel {
        private Aviao[] chegadas = new Aviao[0];
        private final Map<String, Double> dist = new HashMap<>();   // fracao da reta de aproximacao

        Radar() {
            setBackground(RADAR_FUNDO);
            setPreferredSize(new Dimension(480, 420));
        }

        void definir(Aviao[] novas) {
            chegadas = novas;
            Set<String> codigos = new HashSet<>();
            for (Aviao a : novas) {
                codigos.add(a.getCodigo());
                dist.putIfAbsent(a.getCodigo(), 1.1);
            }
            dist.keySet().retainAll(codigos);
            repaint();
        }

        void passo() {
            boolean mudou = false;
            for (int i = 0; i < chegadas.length; i++) {
                String k = chegadas[i].getCodigo();
                double atual = dist.getOrDefault(k, alvo(i));
                double novo = atual + (alvo(i) - atual) * 0.12;
                if (Math.abs(novo - atual) > 0.0005) {
                    dist.put(k, novo);
                    mudou = true;
                }
            }
            if (mudou) repaint();
        }

        private double alvo(int i) { return (i + 1.0) / (Math.max(chegadas.length, 5) + 0.5); }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            suavizar(g);
            int w = getWidth(), h = getHeight();
            double cab = w * 0.74;                 // cabeceira 09
            double cy = h * 0.52;
            double comp = 60;                      // comprimento da pista em pixels
            double cx = cab + comp / 2;            // centro do aeroporto
            double aprox = cab - 24;               // comprimento da reta de aproximacao

            g.setStroke(new BasicStroke(1f));      // aneis de distancia
            g.setFont(mono(Font.PLAIN, 10));
            for (int i = 1; i <= 5; i++) {
                double r = (aprox / 4) * i;
                g.setColor(RADAR_GRADE);
                g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
                g.setColor(RADAR_EIXO);
                g.drawString((i * 5) + "NM", (int) (cx + 3), (int) (cy - r + 12));
            }

            g.setColor(RADAR_EIXO);                // prolongamento da pista (tracejado)
            g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 6f}, 0f));
            g.draw(new Line2D.Double(10, cy, cab, cy));
            g.setStroke(new BasicStroke(1f));
            for (int i = 1; i <= 4; i++) {         // marcas a cada 5 NM
                double x = cab - (aprox / 4) * i;
                g.draw(new Line2D.Double(x, cy - 4, x, cy + 4));
            }

            g.setColor(new Color(0xBEBEBE));       // pista
            g.setStroke(new BasicStroke(4f));
            g.draw(new Line2D.Double(cab, cy, cab + comp, cy));
            g.setFont(mono(Font.PLAIN, 10));
            g.setColor(RADAR_EIXO);
            g.drawString("09", (int) cab - 4, (int) cy + 18);
            g.drawString("27", (int) (cab + comp) - 10, (int) cy + 18);

            for (int i = 0; i < chegadas.length; i++) {
                Aviao a = chegadas[i];
                double x = cab - dist.getOrDefault(a.getCodigo(), alvo(i)) * aprox;
                boolean acima = i % 2 == 0;
                boolean baixo = a.getCombustivel() < COMBUSTIVEL_BAIXO;

                g.setColor(new Color(0x5E7360));   // rastro (posicoes anteriores)
                for (int t = 1; t <= 3; t++) g.fill(new Rectangle2D.Double(x - 8 * t - 1, cy - 1, 2, 2));

                g.setColor(RADAR_ALVO);            // alvo
                g.setStroke(new BasicStroke(1.2f));
                g.draw(new Rectangle2D.Double(x - 3.5, cy - 3.5, 7, 7));

                double lx = x + 12, ly = acima ? cy - 20 : cy + 20;
                g.setColor(RADAR_ROTULO);          // linha de ligacao ao rotulo
                g.draw(new Line2D.Double(x + 4, acima ? cy - 4 : cy + 4, lx, ly));

                int ty = (int) (acima ? ly - 16 : ly + 4);
                g.setFont(mono(Font.BOLD, 11));
                g.setColor(i == 0 ? Color.WHITE : RADAR_ROTULO);
                g.drawString(a.getCodigo(), (int) lx + 2, ty + 10);
                g.setFont(mono(Font.PLAIN, 11));
                g.setColor(baixo ? RADAR_ALERTA : RADAR_ROTULO);
                g.drawString(rotuloPrioridade(a) + " " + a.getCombustivel() + (baixo ? " MIN" : ""),
                        (int) lx + 2, ty + 23);
            }

            g.setFont(mono(Font.PLAIN, 11));       // textos fixos
            g.setColor(RADAR_ROTULO);
            g.drawString("APP  RWY 09  SEQ " + chegadas.length, 10, 18);
            g.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
