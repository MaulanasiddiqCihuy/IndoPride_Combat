package assets;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/** Memuat gambar dari folder src/assets (classpath). Mengembalikan null jika file tidak ada. */
public class AssetManager {
    private static final Map<String, BufferedImage> cache = new HashMap<>();
    private static final Set<String> missing = new HashSet<>();

    /** Memuat gambar tanpa menyimpannya di cache (untuk frame animasi yang jumlahnya banyak). */
    public static BufferedImage imageNoCache(String path) {
        try (InputStream in = AssetManager.class.getResourceAsStream(path)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    public static BufferedImage image(String path) {
        if (cache.containsKey(path)) return cache.get(path);
        if (missing.contains(path)) return null;
        try (InputStream in = AssetManager.class.getResourceAsStream(path)) {
            if (in == null) {
                missing.add(path);
                return null;
            }
            BufferedImage img = ImageIO.read(in);
            cache.put(path, img);
            return img;
        } catch (IOException e) {
            missing.add(path);
            return null;
        }
    }
}
