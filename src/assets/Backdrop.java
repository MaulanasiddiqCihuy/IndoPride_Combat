package assets;

import util.AppLog;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/** Latar arena animasi (dari GIF babak). Frame disimpan terkompres (JPEG) dan hanya frame aktif yang di-decode. */
public final class Backdrop {
    public static final String PRACTICE = "pratice_mode__kopdes";

    public static final class Info {
        public final String id, group, name;
        public final int count, ms;

        Info(String id, String group, String name, int count, int ms) {
            this.id = id;
            this.group = group;
            this.name = name;
            this.count = count;
            this.ms = ms;
        }

        public String title() {
            return group + " - " + name;
        }
    }

    private static List<Info> all;
    private static final Map<String, Bg> cache = new HashMap<>();
    private static final Map<String, BufferedImage> thumbs = new HashMap<>();

    private static synchronized List<Info> all() {
        if (all != null) return all;
        all = new ArrayList<>();
        try (InputStream in = Backdrop.class.getResourceAsStream("/assets/bg/index.txt")) {
            if (in != null) {
                String txt = new String(in.readAllBytes(), "UTF-8");
                for (String line : txt.split("\n")) {
                    String[] p = line.trim().split("\\|");
                    if (p.length >= 5) all.add(new Info(p[0], p[1].replace('_', ' ').toUpperCase(), p[2].toUpperCase(), Integer.parseInt(p[3]), Integer.parseInt(p[4])));
                }
            }
        } catch (Exception e) {
            AppLog.warn("Gagal membaca daftar peta", e);
        }
        return all;
    }

    /** Semua latar untuk dipilih pemain (tanpa latar mode latihan). */
    public static List<Info> maps() {
        List<Info> l = new ArrayList<>();
        for (Info i : all()) if (!i.id.equals(PRACTICE)) l.add(i);
        return l;
    }

    public static Info info(String id) {
        for (Info i : all()) if (i.id.equals(id)) return i;
        return null;
    }

    /** Frame yang sedang aktif untuk satu latar. */
    public static final class Bg {
        private final byte[][] frames;
        private final int ms;
        private BufferedImage cur;
        private int curIdx = -1;

        Bg(byte[][] frames, int ms) {
            this.frames = frames;
            this.ms = ms;
        }

        public BufferedImage frame(long tick) {
            int idx = (int) ((tick * 1000L / 60L / Math.max(16, ms)) % frames.length);
            if (idx != curIdx || cur == null) {
                try {
                    cur = ImageIO.read(new ByteArrayInputStream(frames[idx]));
                    curIdx = idx;
                } catch (Exception e) {
                    AppLog.fine("Frame latar rusak, dilewati", e);
                }
            }
            return cur;
        }
    }

    public static synchronized Bg load(String id) {
        if (id == null) return null;
        Bg b = cache.get(id);
        if (b != null) return b;
        Info inf = info(id);
        if (inf == null) return null;
        if (cache.size() > 2) cache.clear();                         // hemat memori: simpan sedikit saja
        byte[][] fr = new byte[inf.count][];
        for (int i = 0; i < inf.count; i++) {
            try (InputStream in = Backdrop.class.getResourceAsStream(String.format("/assets/bg/%s/f%02d.jpg", id, i))) {
                if (in == null) return null;
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                in.transferTo(bo);
                fr[i] = bo.toByteArray();
            } catch (Exception e) {
                return null;
            }
        }
        b = new Bg(fr, inf.ms);
        cache.put(id, b);
        return b;
    }

    /** Gambar kecil untuk daftar pilihan map. */
    public static synchronized BufferedImage thumb(String id, int w, int h) {
        String key = id + w + "x" + h;
        BufferedImage t = thumbs.get(key);
        if (t != null) return t;
        Info inf = info(id);
        if (inf == null) return null;
        try (InputStream in = Backdrop.class.getResourceAsStream(String.format("/assets/bg/%s/f%02d.jpg", id, Math.min(inf.count - 1, 3)))) {
            if (in == null) return null;
            BufferedImage src = ImageIO.read(in);
            t = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = t.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src.getScaledInstance(w, h, Image.SCALE_SMOOTH), 0, 0, null);
            g.dispose();
            thumbs.put(key, t);
            return t;
        } catch (Exception e) {
            return null;
        }
    }
}
