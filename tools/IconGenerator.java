import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Derives the launcher / splash / Play Store icon set from the original
 * Balkan Cami logo without altering its colours, symbols or proportions.
 * Only cropping, circular masking and high quality downscaling are applied.
 */
public final class IconGenerator {

    public static void main(String[] args) throws Exception {
        File src = new File(args[0]);
        File res = new File(args[1]);
        File docs = new File(args[2]);

        BufferedImage original = ImageIO.read(src);
        BufferedImage circle = circleArtwork(original);

        writePng(circle, new File(docs, "play-icon-512.png"), 512);
        writePng(circle, new File(res, "drawable-nodpi/logo_full.png"), 512);
        writePng(circle, new File(res, "drawable-nodpi/splash_logo_source.png"), 512);

        int[] legacy = {48, 72, 96, 144, 192};
        String[] buckets = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        for (int i = 0; i < legacy.length; i++) {
            File dir = new File(res, "mipmap-" + buckets[i]);
            writePng(legacyIcon(circle, legacy[i]), new File(dir, "ic_launcher.png"), legacy[i]);
            writePng(scale(circle, legacy[i]), new File(dir, "ic_launcher_round.png"), legacy[i]);
            writePng(adaptiveForeground(circle, (int) (legacy[i] * 108.0 / 48.0)),
                    new File(dir, "ic_launcher_foreground.png"),
                    (int) (legacy[i] * 108.0 / 48.0));
        }
        System.out.println("Icons generated from " + original.getWidth() + "x" + original.getHeight());
    }

    /** Crops the logo to its outer circle and applies an anti-aliased circular alpha mask. */
    private static BufferedImage circleArtwork(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        int minX = w, minY = h, maxX = 0, maxY = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = source.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
                // The logo sits on a plain white backdrop.
                if (r < 244 || g < 244 || b < 244) {
                    if (x < minX) minX = x;
                    if (y < minY) minY = y;
                    if (x > maxX) maxX = x;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX <= minX || maxY <= minY) {
            minX = 0; minY = 0; maxX = w - 1; maxY = h - 1;
        }
        int cx = (minX + maxX) / 2;
        int cy = (minY + maxY) / 2;
        int side = Math.max(maxX - minX, maxY - minY) + 2;
        side = Math.min(side, Math.min(w, h));
        int left = Math.max(0, Math.min(cx - side / 2, w - side));
        int top = Math.max(0, Math.min(cy - side / 2, h - side));

        BufferedImage out = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        applyQuality(g);
        g.drawImage(source.getSubimage(left, top, side, side), 0, 0, null);
        g.setComposite(AlphaComposite.DstIn);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        double inset = 0.5;
        g.fill(new Ellipse2D.Double(inset, inset, side - inset * 2, side - inset * 2));
        g.dispose();
        return out;
    }

    private static BufferedImage legacyIcon(BufferedImage artwork, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        applyQuality(g);
        // Cream rounded-square backdrop taken from the logo itself, artwork inset slightly.
        g.setColor(new Color(0xF7, 0xF1, 0xE1));
        double r = size * 0.22;
        g.fill(new RoundRectangle2D.Double(0, 0, size, size, r, r));
        int art = (int) Math.round(size * 0.86);
        int offset = (size - art) / 2;
        g.drawImage(scale(artwork, art), offset, offset, null);
        g.dispose();
        return out;
    }

    private static BufferedImage adaptiveForeground(BufferedImage artwork, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        applyQuality(g);
        // 66% of the 108dp canvas keeps the mark inside the adaptive icon safe zone.
        int art = (int) Math.round(size * 0.66);
        int offset = (size - art) / 2;
        g.drawImage(scale(artwork, art), offset, offset, null);
        g.dispose();
        return out;
    }

    private static BufferedImage scale(BufferedImage source, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        applyQuality(g);
        g.drawImage(source, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    private static void applyQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private static void writePng(BufferedImage image, File target, int size) throws Exception {
        File parent = target.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Cannot create " + parent);
        }
        BufferedImage normalized = image;
        if (image.getWidth() != size || image.getHeight() != size) {
            normalized = scale(image, size);
        }
        ImageIO.write(normalized, "png", target);
    }
}
