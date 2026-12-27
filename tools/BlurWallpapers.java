import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Pre-renders the glass backdrop of each built-in wallpaper. Run: java tools/BlurWallpapers.java app/src/main/res/drawable-nodpi */
public class BlurWallpapers {
    static final int W = 240, H = 135, RADIUS = 4;

    public static void main(String[] args) throws Exception {
        for (String name : new String[] {"bluehour", "sunrise", "desert"}) {
            BufferedImage source = ImageIO.read(new File(args[0], "wall_" + name + ".jpg"));
            BufferedImage small = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = small.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source.getScaledInstance(W, H, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
            g.dispose();
            int[] pixels = small.getRGB(0, 0, W, H, null, 0, W);
            for (int i = 0; i < 3; i++) box(pixels);
            small.setRGB(0, 0, W, H, pixels, 0, W);
            ImageIO.write(small, "jpg", new File(args[0], "blur_" + name + ".jpg"));
        }
    }

    // Same separable box blur as Blur.kt.
    static void box(int[] px) {
        int[] line = new int[Math.max(W, H)];
        for (int y = 0; y < H; y++) pass(px, line, y * W, 1, W);
        for (int x = 0; x < W; x++) pass(px, line, x, W, H);
    }

    static void pass(int[] px, int[] line, int start, int stride, int n) {
        for (int i = 0; i < n; i++) line[i] = px[start + i * stride];
        int window = RADIUS * 2 + 1;
        for (int i = 0; i < n; i++) {
            int r = 0, g = 0, b = 0;
            for (int k = -RADIUS; k <= RADIUS; k++) {
                int c = line[Math.max(0, Math.min(n - 1, i + k))];
                r += (c >> 16) & 255;
                g += (c >> 8) & 255;
                b += c & 255;
            }
            px[start + i * stride] = 0xFF000000 | (r / window << 16) | (g / window << 8) | (b / window);
        }
    }
}
