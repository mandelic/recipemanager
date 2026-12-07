import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Crta ikonu aplikacije (komad slojevitog kolača s višnjom) kao PNG 1024 × 1024.
 * Pokretanje: java desktop/packaging/IconGenerator.java desktop/packaging/icon-1024.png
 * Zatim make-icns.sh složi Recepti.icns.
 */
public class IconGenerator {
    static final Color CREAM = new Color(0xFFF3DC);
    static final Color SPONGE = new Color(0xD39A5C);
    static final Color CHOCO = new Color(0x6E3620);
    static final Color GLAZE = new Color(0x5A2A17);

    public static void main(String[] args) throws Exception {
        int s = 1024;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        // Podloga: zaobljeni kvadrat kakav macOS očekuje (824 px s rubom od 100 px).
        RoundRectangle2D bg = new RoundRectangle2D.Double(100, 100, 824, 824, 185, 185);
        g.setColor(new Color(0, 0, 0, 40));
        g.fill(new RoundRectangle2D.Double(100, 110, 824, 824, 185, 185));
        g.setPaint(new GradientPaint(0, 100, new Color(0xFBF1E4), 0, 924, new Color(0xEBCFB0)));
        g.fill(bg);
        g.setClip(bg);

        // Tanjur
        g.setColor(new Color(0, 0, 0, 28));
        g.fill(new Ellipse2D.Double(214, 690, 600, 120));
        g.setPaint(new GradientPaint(0, 680, Color.WHITE, 0, 790, new Color(0xE9E4DE)));
        g.fill(new Ellipse2D.Double(210, 676, 604, 120));
        g.setColor(new Color(0xF7F4F0));
        g.fill(new Ellipse2D.Double(270, 694, 484, 76));

        // Komad kolača: prednja strana, desna strana, gornja ploha.
        double l = 300, r = 680, top = 430, bottom = 730, dx = 70, dy = -60;
        double[] bands = {0.0, 0.10, 0.36, 0.48, 0.74, 0.84, 1.0};
        Color[] colors = {GLAZE, SPONGE, CREAM, CHOCO, CREAM, SPONGE};
        for (int i = 0; i < colors.length; i++) {
            double y0 = top + (bottom - top) * bands[i];
            double y1 = top + (bottom - top) * bands[i + 1];
            g.setColor(colors[i]);
            g.fill(new java.awt.geom.Rectangle2D.Double(l, y0, r - l, y1 - y0 + 0.5));
            Path2D side = new Path2D.Double();
            side.moveTo(r, y0);
            side.lineTo(r + dx, y0 + dy);
            side.lineTo(r + dx, y1 + dy + 0.5);
            side.lineTo(r, y1 + 0.5);
            side.closePath();
            g.setColor(darker(colors[i], 0.80));
            g.fill(side);
        }

        // Glazura s kapljicama na prednjoj strani
        g.setColor(GLAZE);
        double glazeY = top + (bottom - top) * bands[1];
        double[][] drips = {{335, 46}, {420, 78}, {505, 38}, {590, 64}};
        for (double[] d : drips) {
            double w = 34;
            g.fill(new java.awt.geom.Rectangle2D.Double(d[0] - w / 2, glazeY - 2, w, d[1]));
            g.fill(new Ellipse2D.Double(d[0] - w / 2, glazeY + d[1] - w / 2 - 2, w, w));
        }

        // Gornja ploha
        Path2D topFace = new Path2D.Double();
        topFace.moveTo(l, top);
        topFace.lineTo(r, top);
        topFace.lineTo(r + dx, top + dy);
        topFace.lineTo(l + dx, top + dy);
        topFace.closePath();
        g.setPaint(new GradientPaint(0, (float) (top + dy), new Color(0x7E4027), 0, (float) top, new Color(0x63301C)));
        g.fill(topFace);

        // Šlag i višnja
        double cx = (l + r + dx) / 2 + 4, cy = top + dy / 2;
        g.setColor(new Color(0, 0, 0, 40));
        g.fill(new Ellipse2D.Double(cx - 70, cy - 18, 140, 44));
        g.setColor(CREAM);
        g.fill(new Ellipse2D.Double(cx - 66, cy - 40, 132, 56));
        g.fill(new Ellipse2D.Double(cx - 46, cy - 72, 92, 52));
        g.fill(new Ellipse2D.Double(cx - 26, cy - 98, 52, 40));
        g.setColor(new Color(0x5B7A2E));
        g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D stem = new Path2D.Double();
        stem.moveTo(cx + 6, cy - 128);
        stem.curveTo(cx + 14, cy - 170, cx + 40, cy - 196, cx + 70, cy - 206);
        g.draw(stem);
        g.setPaint(new GradientPaint((float) (cx - 40), (float) (cy - 170), new Color(0xE8433A), (float) (cx + 40), (float) (cy - 90), new Color(0x9E1418)));
        g.fill(new Ellipse2D.Double(cx - 44, cy - 172, 88, 84));
        g.setColor(new Color(255, 255, 255, 170));
        g.fill(new Ellipse2D.Double(cx - 26, cy - 156, 26, 20));

        g.dispose();
        ImageIO.write(img, "png", new File(args.length > 0 ? args[0] : "icon-1024.png"));
    }

    static Color darker(Color c, double f) {
        return new Color((int) (c.getRed() * f), (int) (c.getGreen() * f), (int) (c.getBlue() * f));
    }
}
