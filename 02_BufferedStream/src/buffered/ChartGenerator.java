package buffered;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Xuat bieu do cot PNG thong luong sao chep tep (MiB/s) bang Java 2D.
 */
public class ChartGenerator {

    static String fmtVi(double v, int digits) {
        return String.format(Locale.US, "%." + digits + "f", v).replace('.', ',');
    }

    static double niceStep(double rough) {
        double exp = Math.floor(Math.log10(Math.max(rough, 1e-6)));
        double f = rough / Math.pow(10, exp);
        double nf = (f <= 1) ? 1 : (f <= 2) ? 2 : (f <= 5) ? 5 : 10;
        return nf * Math.pow(10, exp);
    }

    static void save(double noBuffer, double buffered, int sizeMiB, Path path) throws IOException {
        int W = 1200, H = 640;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);

        String title = "Thông lượng sao chép tệp " + sizeMiB + " MiB (MiB/s)";
        g.setColor(new Color(20, 35, 60));
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        FontMetrics fmTitle = g.getFontMetrics();
        g.drawString(title, (W - fmTitle.stringWidth(title)) / 2, 52);

        int left = 150, right = 1100, top = 110, bottom = 530;
        int plotW = right - left, plotH = bottom - top;

        double rawMax = Math.max(noBuffer, buffered);
        double step = niceStep(rawMax / 5.0);
        double maxY = Math.ceil((rawMax * 1.15) / step) * step;
        int ticks = (int) Math.round(maxY / step);

        g.setFont(new Font("SansSerif", Font.PLAIN, 19));
        FontMetrics fmTick = g.getFontMetrics();
        for (int i = 0; i <= ticks; i++) {
            double val = i * step;
            int y = bottom - (int) Math.round(plotH * (val / maxY));
            g.setColor(i == 0 ? new Color(55, 65, 81) : new Color(220, 226, 234));
            g.setStroke(new BasicStroke(i == 0 ? 2.0f : 1.0f));
            g.drawLine(left, y, right, y);

            String s = (step >= 1 && Math.abs(val - Math.round(val)) < 1e-6)
                    ? String.format("%d", Math.round(val))
                    : fmtVi(val, 1);
            g.setColor(new Color(55, 65, 81));
            g.drawString(s, left - fmTick.stringWidth(s) - 16, y + 7);
        }

        g.setColor(new Color(55, 65, 81));
        g.setStroke(new BasicStroke(2.0f));
        g.drawLine(left, top, left, bottom);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setFont(new Font("SansSerif", Font.BOLD, 20));
        g2.setColor(new Color(31, 41, 55));
        String yLabel = "Thông lượng (MiB/s)";
        FontMetrics fmY = g2.getFontMetrics();
        g2.translate(48, top + plotH / 2 + fmY.stringWidth(yLabel) / 2);
        g2.rotate(-Math.PI / 2);
        g2.drawString(yLabel, 0, 0);
        g2.dispose();

        double[] values = {noBuffer, buffered};
        String[] labels = {"Không đệm đầu vào", "Có đệm đầu vào (8 KiB)"};
        Color[] colors = {new Color(100, 116, 139), new Color(16, 130, 108)};

        int barW = 200;
        int gap = (plotW - values.length * barW) / (values.length + 1);
        for (int i = 0; i < values.length; i++) {
            int x = left + gap + i * (barW + gap);
            int h = (int) Math.round(plotH * (values[i] / maxY));
            int y = bottom - h;

            g.setColor(colors[i]);
            g.fillRect(x, y, barW, h);
            g.setColor(colors[i].darker());
            g.setStroke(new BasicStroke(1.5f));
            g.drawRect(x, y, barW, h);

            String valStr = fmtVi(values[i], 2) + " MiB/s";
            g.setFont(new Font("SansSerif", Font.BOLD, 22));
            g.setColor(new Color(17, 24, 39));
            FontMetrics fmV = g.getFontMetrics();
            g.drawString(valStr, x + (barW - fmV.stringWidth(valStr)) / 2, y - 14);

            g.setFont(new Font("SansSerif", Font.PLAIN, 22));
            FontMetrics fmL = g.getFontMetrics();
            g.drawString(labels[i], x + (barW - fmL.stringWidth(labels[i])) / 2, bottom + 40);
        }

        g.dispose();
        ImageIO.write(img, "png", path.toFile());
    }
}
