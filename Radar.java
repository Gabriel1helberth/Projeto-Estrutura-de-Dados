import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/**
 * Radar desenhado numa área virtual de 1000x640, escalada para o tamanho do painel.
 * A cabeceira 09 fica em (600, 320) e a final se estende para a esquerda.
 */
class Radar extends JPanel {

    private static final int NM = 22; // unidades por milha náutica
    private static final Color ANEL = new Color(0x20304a);
    private static final Color PISTA = new Color(0x3a4558);

    boolean aneis = true, solo = true, etiquetaCompleta = true;
    boolean arrastando, sobrePista, ocupada;
    String status = "RWY 09 LIVRE";

    private final Map<String, Point> deslocamento = new HashMap<>();       // etiquetas movidas pelo controlador
    private final Map<String, Point> usado = new HashMap<>();
    private final Map<String, Rectangle> etiquetas = new LinkedHashMap<>(); // onde cada etiqueta foi desenhada
    private Rectangle pista = new Rectangle();
    private double escala, ox, oy;

    Radar() {
        setBackground(new Color(0x0f1621));
        MouseAdapter arrastarEtiqueta = new MouseAdapter() {
            private String pegando;
            private Point ultimo;

            @Override
            public void mousePressed(MouseEvent e) {
                pegando = null;
                for (var item : etiquetas.entrySet()) {
                    if (item.getValue().contains(e.getPoint())) {
                        pegando = item.getKey(); // a última desenhada fica por cima
                    }
                }
                ultimo = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (pegando == null) {
                    return;
                }
                Point novo = new Point(usado.get(pegando));
                novo.translate(e.getX() - ultimo.x, e.getY() - ultimo.y);
                deslocamento.put(pegando, novo);
                ultimo = e.getPoint();
                repaint();
            }
        };
        addMouseListener(arrastarEtiqueta);
        addMouseMotionListener(arrastarEtiqueta);
    }

    /** Diz se um ponto (em coordenadas do radar) está sobre a pista, com folga para o dedo. */
    boolean naPista(Point p) {
        Rectangle area = new Rectangle(pista);
        area.grow(30, 30);
        return area.contains(p);
    }

    private Point pt(double x, double y) {
        return new Point((int) (ox + x * escala), (int) (oy + y * escala));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        escala = Math.min(getWidth() / 1000.0, getHeight() / 640.0);
        ox = (getWidth() - 1000 * escala) / 2;
        oy = (getHeight() - 640 * escala) / 2;
        etiquetas.clear();
        usado.clear();

        if (aneis) {
            Point centro = pt(665, 320);
            for (int i = 1; i <= 4; i++) {
                int r = (int) (110 * i * escala);
                g.setColor(ANEL);
                g.drawOval(centro.x - r, centro.y - r, 2 * r, 2 * r);
                g.setColor(Torre.MUDO);
                g.setFont(Torre.mono(Font.PLAIN, 10));
                g.drawString(5 * i + " NM", centro.x + 4, centro.y - r - 4);
            }
        }

        g.setColor(Torre.BORDA);
        linha(g, pt(40, 320), pt(600, 320), 1);
        linha(g, pt(590, 350), pt(790, 350), (float) (6 * escala));

        pista = new Rectangle(pt(600, 313), new Dimension((int) (130 * escala), (int) (14 * escala)));
        g.setColor(sobrePista ? Torre.MUDO : PISTA);
        g.fill(pista);
        g.setColor(ocupada ? Torre.PERIGO : arrastando ? Torre.TEXTO : Torre.MUDO);
        g.setStroke(new BasicStroke(ocupada || arrastando ? 2 : 1));
        g.draw(pista);
        g.setColor(Torre.TEXTO);
        g.setFont(Torre.mono(Font.BOLD, 10));
        g.drawString("09", pista.x + 4, pista.y + pista.height - 3);

        // Posição na fila do C = distância na final (4, 8, 12... NM da cabeceira).
        List<Fila.Aviao> pousos = Fila.listaPouso();
        for (int i = 0; i < pousos.size(); i++) {
            Fila.Aviao a = pousos.get(i);
            int dist = 4 + i * 4;
            String autorizada = i == 0 ? "ILS" : String.format("%03d", Math.round((dist - 4) * 3.18));
            String[] linhas = {
                a.codigo(),
                String.format("%03d ↓%s", Math.round(dist * 3.18), autorizada),
                Math.min(250, 140 + dist * 5) + " KT"};
            Point padrao = new Point(10, ladoDaEtiqueta(a.codigo()) ? 10 : -52);
            alvo(g, "A" + a.codigo(), pt(600 - dist * NM, 320), Torre.nivel(a), true, linhas, padrao);
        }

        if (solo) {
            List<Fila.Aviao> decolagens = Fila.listaDecolagem();
            for (int i = 0; i < decolagens.size(); i++) {
                Fila.Aviao a = decolagens.get(i);
                String[] linhas = {a.codigo(), i == 0 ? "PONTO ESPERA" : "TÁXI", "0 KT"};
                alvo(g, "D" + a.codigo(), pt(600 + i * 30, 350), Torre.OK, false, linhas, new Point(16, 22 + (i % 3) * 48));
            }
        }

        Color corStatus = ocupada ? Torre.PERIGO : Torre.OK;
        g.setFont(Torre.mono(Font.BOLD, 13));
        int largura = g.getFontMetrics().stringWidth(status) + 24;
        g.setColor(getBackground());
        g.fillRoundRect(12, 12, largura, 30, 8, 8);
        g.setColor(corStatus);
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(12, 12, largura, 30, 8, 8);
        g.drawString(status, 24, 32);
    }

    /** Símbolo, linha guia e etiqueta (indicativo, altitude atual/autorizada, velocidade). */
    private void alvo(Graphics2D g, String chave, Point p, Color cor, boolean noAr, String[] linhas, Point padrao) {
        if (!etiquetaCompleta) {
            linhas = new String[] {linhas[0]};
        }
        Point o = deslocamento.getOrDefault(chave, padrao);
        Rectangle caixa = new Rectangle(p.x + o.x, p.y + o.y, 90, linhas.length * 14 + 6);

        g.setStroke(new BasicStroke(1));
        g.setColor(cor);
        g.drawLine(p.x, p.y, caixa.x, caixa.y + 10);
        if (noAr) {
            g.fillOval(p.x - 5, p.y - 5, 10, 10);
        } else {
            g.fillRect(p.x - 4, p.y - 4, 8, 8);
        }

        g.setColor(getBackground());
        g.fill(caixa);
        g.setColor(cor);
        g.draw(caixa);
        for (int i = 0; i < linhas.length; i++) {
            g.setColor(i == 0 ? cor : Torre.TEXTO);
            g.setFont(Torre.mono(i == 0 ? Font.BOLD : Font.PLAIN, 11));
            g.drawString(linhas[i], caixa.x + 5, caixa.y + 14 + i * 14);
        }
        etiquetas.put(chave, caixa);
        usado.put(chave, o);
    }

    private static void linha(Graphics2D g, Point de, Point ate, float largura) {
        g.setStroke(new BasicStroke(largura, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(de.x, de.y, ate.x, ate.y);
    }

    /** A etiqueta fica sempre do mesmo lado para a mesma aeronave, mesmo quando a fila anda. */
    private static boolean ladoDaEtiqueta(String codigo) {
        return codigo.chars().sum() % 2 == 1;
    }
}
