package ui;

import assets.FighterRenderer;
import assets.RatRenderer;
import controller.InputHandler;
import entity.Fighter;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import main.Main;
import model.Adventure;
import model.CharacterData;
import model.Progress;

/**
 * Layar peta Petualangan. Beberapa peta (pulau) berjajar ke samping dan bisa digeser:
 *   - mouse : tekan lalu geser (drag), klik titik babak, klik panah kiri/kanan, roda mouse
 *   - papan ketik : A/D atau panah kiri/kanan = pindah babak, ENTER/F = buka, ESC = kembali
 * Tiap peta punya beberapa babak; tiap babak = 3 pertarungan kroco + 1 bos.
 */
public class AdventureMapPanel extends ScreenPanel {
    private static final int ISLAND_Y = 0;                  // posisi gambar pulau (sudah penuh layar)
    private static final int NODE_TOP = 96, NODE_H = 250;  // area vertikal titik-titik babak

    private final InputHandler in;
    private final List<Adventure.MapDef> maps = Adventure.maps();
    private final BufferedImage[] islands = new BufferedImage[maps.size()];
    private final List<CharacterData> roster = CharacterData.roster();
    private final Fighter[] preview = new Fighter[roster.size()];

    private double camX, targetCam;
    private int selMap, selIdx;
    private int lastPage = -1;
    private boolean focusOnce;                        // true = tampilkan peta pilihan dari menu utama apa adanya

    // geser dengan mouse
    private boolean dragging, moved;
    private double pressX, pressCam, lastX, vel;

    // popup detail babak
    private boolean popup;
    private List<Integer> heroes = new ArrayList<>();
    private int heroPos;
    private String lastHeroId = "mamang_gufron";

    private String toast = "";
    private int toastTimer;
    private Point2D.Double mouse = new Point2D.Double(-1, -1);

    public AdventureMapPanel(InputHandler in) {
        this.in = in;
        for (int i = 0; i < roster.size(); i++) preview[i] = new Fighter(roster.get(i), 0, true);
        for (int i = 0; i < maps.size(); i++) islands[i] = makeIsland(maps.get(i), i);

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onPress(toLogical(e.getPoint()));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouse = toLogical(e.getPoint());
                onDrag(mouse);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                onRelease(toLogical(e.getPoint()));
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouse = toLogical(e.getPoint());
                updateCursor();
            }

            @Override
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                if (popup) return;
                gotoPage(page() + (e.getWheelRotation() > 0 ? 1 : -1));
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    // ------------------------------------------------------------------ siklus layar
    @Override
    public void onShow() {
        super.onShow();
        popup = false;
        dragging = false;
        // setelah menyelesaikan babak, langsung arahkan ke babak berikutnya yang terbuka
        Adventure.MapDef m = maps.get(selMap);
        if (focusOnce) {
            focusOnce = false;
            targetCam = selMap * (double) W;
            camX = targetCam;
            lastPage = selMap;
            return;
        }
        if (!m.comingSoon && Progress.isCleared(m.chapters.get(selIdx))) {
            int next = firstOpenChapter(selMap);
            if (next >= 0) selIdx = next;
            else if (selMap + 1 < maps.size() && Progress.isMapOpen(selMap + 1)) {
                selMap++;
                selIdx = Math.max(0, firstOpenChapter(selMap));
            }
        }
        targetCam = selMap * W;
        camX = Math.min(camX, (maps.size() - 1) * (double) W);
        lastPage = selMap;
    }

    // ATRIBUSI AI (Claude): focusMap() dan flag focusOnce dibuat dengan bantuan AI.
    /** Dipanggil dari menu utama: buka peta Petualangan langsung di peta ke-mi. */
    public void focusMap(int mi) {
        if (mi < 0 || mi >= maps.size()) return;
        selMap = mi;
        int o = firstOpenChapter(mi);
        selIdx = o >= 0 ? o : 0;
        focusOnce = true;
    }

    private int firstOpenChapter(int mapIdx) {
        Adventure.MapDef m = maps.get(mapIdx);
        for (int i = 0; i < m.chapters.size(); i++) {
            Adventure.Chapter c = m.chapters.get(i);
            if (!Progress.isCleared(c) && Progress.isAvailable(c)) return i;
        }
        return -1;
    }

    private int page() {
        return (int) Math.max(0, Math.min(maps.size() - 1, Math.round(camX / W)));
    }

    private void gotoPage(int p) {
        p = Math.max(0, Math.min(maps.size() - 1, p));
        targetCam = p * (double) W;
        vel = 0;
    }

    private void syncSelection() {
        int p = page();
        if (p != lastPage) {
            lastPage = p;
            selMap = p;
            Adventure.MapDef m = maps.get(p);
            if (!m.comingSoon) {
                int open = firstOpenChapter(p);
                selIdx = open >= 0 ? open : 0;
            }
        }
    }

    // ------------------------------------------------------------------ input
    private void toast(String s) {
        toast = s;
        toastTimer = 110;
    }

    private Adventure.Chapter selected() {
        Adventure.MapDef m = maps.get(selMap);
        return m.comingSoon || m.chapters.isEmpty() ? null : m.chapters.get(Math.min(selIdx, m.chapters.size() - 1));
    }

    private void openPopup() {
        Adventure.Chapter c = selected();
        if (c == null) return;
        if (!Progress.isAvailable(c)) {
            toast(Progress.isMapOpen(c.map) ? "CLEAR THE PREVIOUS CHAPTER FIRST" : "THIS MAP IS LOCKED");
            return;
        }
        heroes.clear();
        for (int i = 0; i < roster.size(); i++) if (Progress.isUnlocked(roster.get(i))) heroes.add(i);
        CharacterData eq = Progress.equippedHero();
        if (eq != null) lastHeroId = eq.id();                // karakter yang digunakan di menu utama jadi pilihan awal
        heroPos = 0;
        for (int i = 0; i < heroes.size(); i++) if (roster.get(heroes.get(i)).id().equals(lastHeroId)) heroPos = i;
        popup = true;
    }

    private void startChapter() {
        Adventure.Chapter c = selected();
        if (c == null || heroes.isEmpty()) return;
        CharacterData hero = roster.get(heroes.get(heroPos));
        lastHeroId = hero.id();
        popup = false;
        Main.startAdventureBattle(hero, c);
    }

    private void moveSelection(int dir) {
        // pindah antar babak secara berurutan, termasuk lintas peta
        int flat = 0, cur = 0;
        List<Adventure.Chapter> all = Adventure.allChapters();
        Adventure.Chapter sel = selected();
        for (int i = 0; i < all.size(); i++) if (all.get(i) == sel) cur = i;
        flat = Math.max(0, Math.min(all.size() - 1, cur + dir));
        Adventure.Chapter n = all.get(flat);
        selMap = n.map;
        selIdx = n.index;
        lastPage = selMap;
        targetCam = selMap * (double) W;
    }

    @Override
    protected void update() {
        if (toastTimer > 0) toastTimer--;

        // kamera: ikuti jari/mouse saat drag, kalau tidak meluncur ke halaman terdekat
        if (!dragging) {
            camX += (targetCam - camX) * 0.16;
            if (Math.abs(targetCam - camX) < 0.4) camX = targetCam;
        }
        syncSelection();

        boolean esc = in.wasPressed(KeyEvent.VK_ESCAPE);
        boolean l = in.wasPressed(KeyEvent.VK_A, KeyEvent.VK_LEFT);
        boolean r = in.wasPressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT);
        boolean ok = in.wasPressed(KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_SPACE);

        if (popup) {
            if (esc) popup = false;
            if (l && !heroes.isEmpty()) heroPos = (heroPos + heroes.size() - 1) % heroes.size();
            if (r && !heroes.isEmpty()) heroPos = (heroPos + 1) % heroes.size();
            if (ok) startChapter();
            return;
        }
        if (esc) {
            Main.showMenu();
            return;
        }
        if (l) moveSelection(-1);
        if (r) moveSelection(1);
        if (in.wasPressed(KeyEvent.VK_PAGE_UP, KeyEvent.VK_Q)) gotoPage(page() - 1);
        if (in.wasPressed(KeyEvent.VK_PAGE_DOWN, KeyEvent.VK_E)) gotoPage(page() + 1);
        if (ok) {
            if (selected() == null) toast(maps.get(selMap).comingSoon ? "NEXT SEASON" : "THIS MAP IS LOCKED");
            else openPopup();
        }
    }

    // ------------------------------------------------------------------ mouse
    private Rectangle backBtn() {
        return new Rectangle(14, 12, 112, 34);
    }

    private Rectangle arrowBtn(boolean left) {
        return new Rectangle(left ? 8 : W - 52, 230, 44, 64);
    }

    private Rectangle popupPanel() {
        return new Rectangle(110, 36, 740, 468);
    }

    private Rectangle popupClose() {
        Rectangle p = popupPanel();
        return new Rectangle(p.x + p.width - 46, p.y + 12, 32, 32);
    }

    private Rectangle popupStart() {
        Rectangle p = popupPanel();
        return new Rectangle(p.x + p.width / 2 - 120, p.y + p.height - 58, 240, 44);
    }

    private Rectangle heroArrow(boolean left) {
        Rectangle p = popupPanel();
        return new Rectangle(left ? p.x + 40 : p.x + p.width - 84, p.y + 318, 44, 56);
    }

    private double nodeX(int mapIdx, int i) {
        Rectangle r = islandRect[mapIdx];
        return r.x + maps.get(mapIdx).nodes[i][0] * r.width + mapIdx * (double) W - camX;
    }

    private double nodeY(int mapIdx, int i) {
        Rectangle r = islandRect[mapIdx];
        return r.y + maps.get(mapIdx).nodes[i][1] * r.height + bob();
    }

    private int bob() {
        return (int) Math.round(Math.sin(tick * 0.032) * 7);   // pulau mengapung naik-turun pelan
    }

    private int nodeAt(Point2D.Double p) {
        int pg = page();
        for (int mi = Math.max(0, pg - 1); mi <= Math.min(maps.size() - 1, pg + 1); mi++) {
            Adventure.MapDef m = maps.get(mi);
            for (int i = 0; i < m.chapters.size(); i++) {
                double rad = (i == 3 ? 30 : 24);
                if (Math.hypot(p.x - nodeX(mi, i), p.y - nodeY(mi, i)) <= rad) return mi * 10 + i;
            }
        }
        return -1;
    }

    private void updateCursor() {
        boolean hand = false;
        if (popup) {
            hand = popupClose().contains(mouse.x, mouse.y) || popupStart().contains(mouse.x, mouse.y)
                    || heroArrow(true).contains(mouse.x, mouse.y) || heroArrow(false).contains(mouse.x, mouse.y);
        } else {
            hand = nodeAt(mouse) >= 0 || backBtn().contains(mouse.x, mouse.y)
                    || arrowBtn(true).contains(mouse.x, mouse.y) || arrowBtn(false).contains(mouse.x, mouse.y);
        }
        setCursor(Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private void onPress(Point2D.Double p) {
        mouse = p;
        if (popup) {
            if (popupClose().contains(p.x, p.y) || !popupPanel().contains(p.x, p.y)) popup = false;
            else if (popupStart().contains(p.x, p.y)) startChapter();
            else if (heroArrow(true).contains(p.x, p.y) && !heroes.isEmpty()) heroPos = (heroPos + heroes.size() - 1) % heroes.size();
            else if (heroArrow(false).contains(p.x, p.y) && !heroes.isEmpty()) heroPos = (heroPos + 1) % heroes.size();
            return;
        }
        if (backBtn().contains(p.x, p.y)) {
            Main.showMenu();
            return;
        }
        if (arrowBtn(true).contains(p.x, p.y)) {
            gotoPage(page() - 1);
            return;
        }
        if (arrowBtn(false).contains(p.x, p.y)) {
            gotoPage(page() + 1);
            return;
        }
        dragging = true;
        moved = false;
        pressX = lastX = p.x;
        pressCam = camX;
        vel = 0;
    }

    private void onDrag(Point2D.Double p) {
        if (!dragging) return;
        double dx = p.x - pressX;
        if (Math.abs(dx) > 6) moved = true;
        double c = pressCam - dx;
        double max = (maps.size() - 1) * (double) W;
        if (c < 0) c *= 0.4;                       // karet di ujung kiri
        if (c > max) c = max + (c - max) * 0.4;    // karet di ujung kanan
        camX = c;
        vel = 0.6 * vel + 0.4 * (lastX - p.x);
        lastX = p.x;
    }

    private void onRelease(Point2D.Double p) {
        if (!dragging) return;
        dragging = false;
        if (!moved) {
            int hit = nodeAt(p);
            if (hit >= 0) {
                int mi = hit / 10, idx = hit % 10;
                selMap = mi;
                selIdx = idx;
                lastPage = mi;
                openPopup();                      // klik titik = langsung buka detail babaknya
            }
            targetCam = Math.round(camX / W) * (double) W;
            return;
        }
        // lepas geseran: geser cukup jauh (atau cukup cepat) = pindah ke peta berikutnya, kalau tidak = kembali
        int startPage = (int) Math.round(pressCam / W);
        double delta = camX - pressCam;
        int go = startPage;
        if (Math.abs(delta) > 130 || Math.abs(vel) > 3.5) go = startPage + (delta > 0 || (delta == 0 && vel > 0) ? 1 : -1);
        gotoPage(go);
    }

    // ------------------------------------------------------------------ gambar
    @Override
    protected void draw(Graphics2D g) {
        drawSea(g);
        drawClouds(g, 0.55, 0);

        int pg = page();
        for (int mi = Math.max(0, pg - 1); mi <= Math.min(maps.size() - 1, pg + 1); mi++) {
            double ox = mi * (double) W - camX;
            if (ox <= -W || ox >= W) continue;
            drawIsland(g, mi, (int) Math.round(ox));
            drawPaths(g, mi);
            drawNodes(g, mi);
        }
        drawClouds(g, 1.25, 1);
        drawTopBar(g);
        drawArrows(g);
        drawBottom(g);
        if (toastTimer > 0) drawToast(g);
        if (popup) drawPopup(g);
    }

    private void drawSea(Graphics2D g) {                       // kini: langit senja
        g.setPaint(new java.awt.LinearGradientPaint(0, 0, 0, H, new float[]{0f, 0.42f, 0.78f, 1f},
                new Color[]{new Color(58, 40, 122), new Color(46, 110, 170), new Color(120, 168, 190), new Color(143, 220, 221)}));
        g.fillRect(0, 0, W, H);
        Random r = new Random(5);
        for (int i = 0; i < 46; i++) {                            // bintang berkedip
            int sx = r.nextInt(W), sy = r.nextInt(190);
            int a = 60 + (int) (120 * Math.abs(Math.sin(tick * 0.03 + i)));
            g.setColor(new Color(255, 255, 240, a));
            g.fillRect(sx, sy, i % 5 == 0 ? 3 : 2, i % 5 == 0 ? 3 : 2);
        }
        g.setPaint(new java.awt.RadialGradientPaint(W * 0.5f, H * 1.02f, 420f, new float[]{0f, 1f},
                new Color[]{new Color(143, 220, 221, 120), new Color(143, 220, 221, 0)}));
        g.fillRect(0, 0, W, H);
        // pulau-pulau kecil jauh (siluet) yang ikut bergeser pelan
        for (int i = 0; i < 5; i++) {
            double bx = ((i * 330 - camX * 0.25 + tick * 0.05) % 1700 + 1700) % 1700 - 200;
            double by = 120 + (i * 97) % 230 + Math.sin(tick * 0.02 + i * 2) * 5;
            double sc = 0.5 + (i % 3) * 0.22;
            g.setColor(new Color(19, 80, 82, 70));
            g.fill(new java.awt.geom.Ellipse2D.Double(bx, by, 70 * sc, 16 * sc));
            g.fillPolygon(new int[]{(int) bx + 4, (int) (bx + 66 * sc), (int) (bx + 35 * sc)},
                    new int[]{(int) (by + 8 * sc), (int) (by + 8 * sc), (int) (by + 34 * sc)}, 3);
        }
    }

    private void drawClouds(Graphics2D g, double parallax, int layer) {
        Random r = new Random(40 + layer);
        int n = layer == 0 ? 7 : 4;
        for (int i = 0; i < n; i++) {
            double bx = r.nextInt(3000);
            double by = layer == 0 ? 20 + r.nextInt(440) : (r.nextBoolean() ? 6 + r.nextInt(30) : 470 + r.nextInt(50));
            double sc = layer == 0 ? 1 : 1.4;
            double x = ((bx - camX * parallax + tick * 0.12 * (1 + layer)) % 3000 + 3000) % 3000 - 220;
            pixelCloud(g, (int) x / 4 * 4, (int) by / 4 * 4, sc, layer == 0 ? 150 : 235);
        }
    }

    private void pixelCloud(Graphics2D g, int x, int y, double sc, int alpha) {
        int u = (int) (4 * sc);
        int[][] rows = {{4, 10}, {2, 14}, {0, 18}, {1, 17}};
        for (int ry = 0; ry < rows.length; ry++) {
            g.setColor(new Color(250, 252, 255, alpha));
            g.fillRect(x + rows[ry][0] * u, y + ry * u, (rows[ry][1] - rows[ry][0]) * u, u);
        }
        g.setColor(new Color(190, 210, 236, alpha));
        g.fillRect(x + u, y + 3 * u, 16 * u, u / 2 + 1);
    }

    private void drawIsland(Graphics2D g, int mi, int ox) {
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(islands[mi], ox, ISLAND_Y + bob(), W, H, null);
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
        Adventure.MapDef m = maps.get(mi);
        boolean open = Progress.isMapOpen(mi);
        if (!open) {                               // peta terkunci: kabut + gembok besar
            g.setColor(m.comingSoon ? new Color(5, 27, 27, 165) : new Color(10, 50, 51, 90));   // musim berikutnya: lebih gelap
            g.fillRect(ox, 0, W, H);
            drawLock(g, ox + W / 2, 250 + bob(), 3.4, new Color(240, 240, 250));
            g.setFont(UI.font(30));
            UI.outlineCenter(g, m.comingSoon ? "NEXT SEASON" : "LOCKED", ox + W / 2, 345, Color.WHITE, Color.BLACK, 2);
            if (!m.comingSoon) {
                g.setFont(UI.font(13));
                UI.outlineCenter(g, "CLEAR ALL CHAPTERS OF MAP " + mi + " TO UNLOCK", ox + W / 2, 370, new Color(143, 220, 221),
                        Color.BLACK, 2);
            }
        }
    }

    private void floatRock(Graphics2D g, int cx, int cy, int size) {
        int u = Math.max(2, size / 5);
        int[] widths = {3, 5, 5, 4, 3, 1};
        for (int r = 0; r < widths.length; r++) {
            int wd = widths[r] * u, x = cx - wd / 2, y = cy + r * u;
            g.setColor(r == 0 ? new Color(104, 150, 80) : (r % 2 == 0 ? new Color(116, 82, 58) : new Color(138, 98, 68)));
            g.fillRect(x, y, wd, u);
            g.setColor(new Color(40, 28, 24));
            g.fillRect(x, y, u / 2 + 1, u);
        }
    }

    private void drawLock(Graphics2D g, int cx, int cy, double s, Color c) {
        int w = (int) (14 * s), h = (int) (11 * s);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke((float) (3.4 * s)));
        g.drawArc(cx - (int) (4.6 * s), cy - (int) (6 * s), (int) (9.2 * s), (int) (12 * s), 0, 180);
        g.setStroke(new BasicStroke((float) (1.8 * s)));
        g.setColor(new Color(200, 200, 215));
        g.drawArc(cx - (int) (4.6 * s), cy - (int) (6 * s), (int) (9.2 * s), (int) (12 * s), 0, 180);
        g.setStroke(new BasicStroke(1));
        g.setColor(Color.BLACK);
        g.fillRoundRect(cx - w / 2 - 2, cy - 2, w + 4, h + 4, 6, 6);
        g.setColor(c);
        g.fillRoundRect(cx - w / 2, cy, w, h, 5, 5);
        g.setColor(new Color(20, 84, 86));
        g.fillOval(cx - (int) (1.6 * s), cy + (int) (3 * s), (int) (3.2 * s), (int) (3.2 * s));
        g.fillRect(cx - (int) (0.8 * s), cy + (int) (5 * s), (int) (1.6 * s), (int) (3.4 * s));
    }

    private void drawPaths(Graphics2D g, int mi) {
        Adventure.MapDef m = maps.get(mi);
        for (int i = 0; i + 1 < m.chapters.size(); i++) {
            double x1 = nodeX(mi, i), y1 = nodeY(mi, i), x2 = nodeX(mi, i + 1), y2 = nodeY(mi, i + 1);
            boolean done = Progress.isCleared(m.chapters.get(i));
            double len = Math.hypot(x2 - x1, y2 - y1);
            int steps = (int) (len / 12);
            for (int k = 1; k < steps; k++) {
                double t = k / (double) steps;
                // jalur melengkung sedikit
                double px = x1 + (x2 - x1) * t, py = y1 + (y2 - y1) * t - Math.sin(t * Math.PI) * 16;
                g.setColor(Color.BLACK);
                g.fillRect((int) px - 4, (int) py - 4, 8, 8);
                g.setColor(done ? new Color(120, 230, 120) : new Color(250, 244, 220));
                g.fillRect((int) px - 3, (int) py - 3, 6, 6);
            }
        }
    }

    private void drawNodes(Graphics2D g, int mi) {
        Adventure.MapDef m = maps.get(mi);
        for (int i = 0; i < m.chapters.size(); i++) {
            Adventure.Chapter ch = m.chapters.get(i);
            int cx = (int) Math.round(nodeX(mi, i)), cy = (int) Math.round(nodeY(mi, i));
            boolean boss = i == m.chapters.size() - 1;
            boolean cleared = Progress.isCleared(ch), avail = Progress.isAvailable(ch);
            boolean sel = mi == selMap && i == selIdx && !popup;
            int rad = boss ? 25 : 20;

            if (boss) {                                         // bendera BOSS
                g.setColor(Color.BLACK);
                g.fillRect(cx - 2, cy - rad - 28, 4, 30);
                g.setColor(new Color(220, 50, 50));
                int fs = Math.max(9, Math.min(12, rad / 2));
                g.setFont(UI.font(fs));
                int fw = g.getFontMetrics().stringWidth("BOSS") + 12, fh = fs + 8;
                int fx = Math.min(cx + 2, W - fw - 4), fy = Math.max(70, cy - rad - 28);
                g.fillRect(fx, fy, fw, fh);
                g.setColor(Color.BLACK);
                g.drawRect(fx, fy, fw, fh);
                g.setColor(Color.WHITE);
                g.drawString("BOSS", fx + 6, fy + fh - 5);
            }
            if (avail && !cleared) {                            // cincin berdenyut pada babak yang sedang berjalan
                double pulse = 4 + 4 * Math.sin(tick * 0.12);
                g.setColor(new Color(143, 220, 221, 110));
                g.fill(new Ellipse2D.Double(cx - rad - pulse, cy - rad - pulse, (rad + pulse) * 2, (rad + pulse) * 2));
            }
            g.setColor(Color.BLACK);
            g.fill(new Ellipse2D.Double(cx - rad - 4, cy - rad - 4, (rad + 4) * 2, (rad + 4) * 2));
            Color fill = cleared ? new Color(70, 190, 90)
                    : avail ? (boss ? new Color(220, 70, 60) : new Color(143, 220, 221)) : new Color(110, 116, 130);
            g.setPaint(new GradientPaint(0, cy - rad, fill.brighter(), 0, cy + rad, fill.darker()));
            g.fill(new Ellipse2D.Double(cx - rad, cy - rad, rad * 2, rad * 2));
            g.setPaint(null);
            if (sel) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(4));
                g.draw(new Ellipse2D.Double(cx - rad - 7, cy - rad - 7, (rad + 7) * 2, (rad + 7) * 2));
                g.setStroke(new BasicStroke(1));
                int ay = cy - rad - (boss ? 54 : 24) - (int) (4 * Math.abs(Math.sin(tick * 0.12)));   // panah memantul
                g.setColor(Color.BLACK);
                g.fillPolygon(new int[]{cx - 10, cx + 10, cx}, new int[]{ay - 12, ay - 12, ay + 2}, 3);
                g.setColor(new Color(143, 220, 221));
                g.fillPolygon(new int[]{cx - 7, cx + 7, cx}, new int[]{ay - 10, ay - 10, ay - 1}, 3);
            }
            if (!avail && !cleared) {
                drawLock(g, cx, cy - 8, 1.3, new Color(210, 214, 226));
            } else if (cleared) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[]{cx - 9, cx - 2, cx + 10}, new int[]{cy, cy + 8, cy - 8}, 3);
                g.setStroke(new BasicStroke(1));
            } else {
                g.setFont(UI.font(boss ? 24 : 22));
                UI.outlineCenter(g, String.valueOf(i + 1), cx, cy + 8, Color.WHITE, new Color(90, 40, 20), 2);
            }
            g.setFont(UI.font(11));
            UI.outlineCenter(g, ch.name, cx, cy + rad + 20, Color.WHITE, Color.BLACK, 2);
        }
    }

    private void drawTopBar(Graphics2D g) {
        boolean hov = backBtn().contains(mouse.x, mouse.y);
        Rectangle b = backBtn();
        // ATRIBUSI AI (Claude): tombol kembali memakai tombol bergambar dan judul memakai font/warna tema baru.
        UI.imageButton(g, UI.RECT, b.x, b.y - 2, Math.max(b.width, 124), Math.max(b.height, 36), "KEMBALI", 18, hov, true);
        g.setFont(UI.font(32));
        UI.outlineCenter(g, "PETUALANGAN", W / 2, 40, Color.WHITE, new Color(10, 48, 49), 3);
        g.setFont(UI.font(12));
        UI.outlineCenter(g, "GESER PETA  -  TAMATKAN BABAK UNTUK MEMBUKA KARAKTER BARU", W / 2, 60, Color.WHITE, Color.BLACK, 2);
    }

    private void drawArrows(Graphics2D g) {
        int pg = page();
        for (int k = 0; k < 2; k++) {
            boolean left = k == 0;
            if ((left && pg == 0) || (!left && pg == maps.size() - 1)) continue;
            Rectangle a = arrowBtn(left);
            boolean hov = a.contains(mouse.x, mouse.y);
            g.setColor(new Color(0, 0, 0, hov ? 200 : 140));
            g.fillRoundRect(a.x, a.y, a.width, a.height, 12, 12);
            g.setColor(new Color(143, 220, 221));
            int cx = a.x + a.width / 2, cy = a.y + a.height / 2;
            int d = left ? -1 : 1;
            for (int j = 0; j < 2; j++) {
                int ox = cx - d * 6 + d * j * 12;
                g.fillPolygon(new int[]{ox - d * 7, ox - d * 7, ox + d * 7}, new int[]{cy - 12, cy + 12, cy}, 3);
            }
        }
    }

    private void drawBottom(Graphics2D g) {
        // titik halaman
        int pg = page();
        for (int i = 0; i < maps.size(); i++) {
            int x = W / 2 + (int) ((i - (maps.size() - 1) / 2.0) * 22);
            g.setColor(Color.BLACK);
            g.fillOval(x - 7, 426, 14, 14);
            g.setColor(i == pg ? new Color(143, 220, 221) : new Color(120, 130, 150));
            g.fillOval(x - 5, 428, 10, 10);
        }

        // kartu info
        int x = 230, y = 448, w = 500, h = 78;
        g.setColor(Color.BLACK);
        g.fillRoundRect(x - 3, y - 3, w + 6, h + 6, 14, 14);
        g.setColor(new Color(8, 40, 41, 240));
        g.fillRoundRect(x, y, w, h, 12, 12);
        Adventure.MapDef m = maps.get(selMap);
        Adventure.Chapter c = selected();
        if (c == null) {
            g.setFont(UI.font(20));
            UI.outlineCenter(g, m.comingSoon ? "NEXT SEASON" : "MAP LOCKED", x + w / 2, y + 36, Color.WHITE, Color.BLACK, 2);
            g.setFont(UI.font(12));
            g.setColor(new Color(190, 200, 225));
            UI.centerText(g, m.subtitle, x + w / 2, y + 58);
            return;
        }
        g.setFont(UI.font(11));
        g.setColor(new Color(143, 220, 221));
        g.drawString("MAP " + (selMap + 1) + "  " + m.name + "   -   " + Progress.clearedCount(m) + "/" + m.chapters.size()
                + " CLEARED", x + 14, y + 20);
        g.setFont(UI.font(19));
        g.setColor(Color.WHITE);
        g.drawString("CHAPTER " + c.label() + "  " + c.name, x + 14, y + 44);
        boolean cleared = Progress.isCleared(c), avail = Progress.isAvailable(c);
        g.setFont(UI.font(11));
        String rewardText = c.rewardId == null ? "REWARD: VICTORY" : "REWARD: " + c.rewardId.toUpperCase();
        g.setColor(new Color(190, 200, 225));
        g.drawString("4 FIGHTS: 3 MINIONS + BOSS   -   " + rewardText, x + 14, y + 66);
        String st = cleared ? "CLEARED" : avail ? "PRESS ENTER / CLICK" : "LOCKED";
        g.setFont(UI.font(12));
        g.setColor(cleared ? new Color(120, 230, 120) : avail ? new Color(143, 220, 221) : new Color(170, 176, 190));
        g.drawString(st, x + w - 14 - g.getFontMetrics().stringWidth(st), y + 20);
        // bintang kesulitan
        for (int i = 0; i < 5; i++) {
            g.setColor(i < c.stars() ? new Color(143, 220, 221) : new Color(24, 100, 103));
            star(g, x + w - 24 - (4 - i) * 20, y + 52, 9);
        }
    }

    private void star(Graphics2D g, double cx, double cy, double r) {
        int n = 5;
        int[] xs = new int[n * 2], ys = new int[n * 2];
        for (int i = 0; i < n * 2; i++) {
            double a = -Math.PI / 2 + Math.PI * i / n;
            double rr = i % 2 == 0 ? r : r * 0.45;
            xs[i] = (int) Math.round(cx + Math.cos(a) * rr);
            ys[i] = (int) Math.round(cy + Math.sin(a) * rr);
        }
        g.fillPolygon(xs, ys, n * 2);
    }

    private void drawToast(Graphics2D g) {
        g.setFont(UI.font(15));
        int w = g.getFontMetrics().stringWidth(toast) + 40;
        int a = Math.min(255, toastTimer * 8);
        g.setColor(new Color(0, 0, 0, Math.min(200, a)));
        g.fillRoundRect(W / 2 - w / 2, 400, w, 30, 14, 14);
        g.setColor(new Color(255, 225, 90, a));
        UI.centerText(g, toast, W / 2, 421);
    }

    // ------------------------------------------------------------------ popup detail babak
    private void drawPopup(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, W, H);
        Rectangle p = popupPanel();
        Adventure.Chapter c = selected();
        if (c == null) return;
        g.setColor(Color.BLACK);
        g.fillRoundRect(p.x - 4, p.y - 4, p.width + 8, p.height + 8, 24, 24);
        g.setPaint(new GradientPaint(0, p.y, new Color(13, 61, 63), 0, p.y + p.height, new Color(6, 32, 33)));
        g.fillRoundRect(p.x, p.y, p.width, p.height, 20, 20);
        g.setPaint(null);
        g.setColor(new Color(143, 220, 221));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(p.x, p.y, p.width, p.height, 20, 20);
        g.setStroke(new BasicStroke(1));

        // judul + tombol tutup
        g.setFont(UI.font(13));
        g.setColor(new Color(143, 220, 221));
        UI.centerText(g, "MAP " + (c.map + 1) + "  -  " + maps.get(c.map).name, p.x + p.width / 2, p.y + 26);
        g.setFont(UI.font(30));
        UI.outlineCenter(g, "CHAPTER " + c.label() + "  " + c.name, p.x + p.width / 2, p.y + 60, Color.WHITE, Color.BLACK, 3);
        Rectangle x = popupClose();
        g.setColor(popupClose().contains(mouse.x, mouse.y) ? new Color(255, 90, 80) : new Color(210, 50, 50));
        g.fillRoundRect(x.x, x.y, x.width, x.height, 8, 8);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x.x + 9, x.y + 9, x.x + 23, x.y + 23);
        g.drawLine(x.x + 23, x.y + 9, x.x + 9, x.y + 23);
        g.setStroke(new BasicStroke(1));

        // cerita
        g.setFont(UI.font(12));
        g.setColor(new Color(205, 212, 235));
        List<String> lines = wrap(g, c.story, p.width - 80);
        for (int i = 0; i < Math.min(2, lines.size()); i++) UI.centerText(g, lines.get(i), p.x + p.width / 2, p.y + 84 + i * 16);

        // ---------- musuh ----------
        int ey = p.y + 130;
        g.setFont(UI.font(12));
        g.setColor(new Color(143, 220, 221));
        g.drawString("ENEMIES", p.x + 28, ey);
        g.setColor(new Color(170, 178, 205));
        g.drawString("3 minions  +  1 boss", p.x + 100, ey);
        int baseY = ey + 108;
        for (int i = 0; i < 4; i++) {
            boolean boss = i == 3;
            int tx = p.x + 28 + i * 112 + (boss ? 0 : 0);
            g.setColor(boss ? new Color(120, 28, 34, 190) : new Color(255, 255, 255, 26));
            g.fillRoundRect(tx, ey + 12, 104, 124, 12, 12);
            g.setColor(boss ? new Color(235, 70, 70) : new Color(255, 255, 255, 70));
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(tx, ey + 12, 104, 124, 12, 12);
            g.setStroke(new BasicStroke(1));
            RatRenderer.drawIdle(g, boss ? 2 : 1, boss ? 0 : i, c.map, tx + 52, baseY, 2, true, tick + i * 7);
            g.setFont(UI.font(9));
            String nm = boss ? c.bossName.replace("BOSS: ", "") : c.minions[i];
            UI.outlineCenter(g, nm, tx + 52, ey + 128, Color.WHITE, Color.BLACK, 1);
            if (boss) {
                g.setFont(UI.font(10));
                g.setColor(new Color(235, 70, 70));
                g.fillRoundRect(tx + 30, ey + 12 - 9, 44, 16, 8, 8);
                g.setColor(Color.WHITE);
                UI.centerText(g, "BOSS", tx + 52, ey + 12 + 3);
            }
        }

        // ---------- hadiah ----------
        int rx = p.x + 500;
        g.setFont(UI.font(12));
        g.setColor(new Color(143, 220, 221));
        g.drawString("REWARD", rx + 24, ey);
        CharacterData reward = null;
        if (c.rewardId != null) for (CharacterData d : roster) if (d.id().equals(c.rewardId)) reward = d;
        int bx = rx + 24, by = ey + 14, bs = 96;
        g.setColor(Color.BLACK);
        g.fillRoundRect(bx - 3, by - 3, bs + 6, bs + 6, 12, 12);
        if (reward != null) {
            boolean owned = Progress.isUnlocked(reward);
            FighterRenderer.drawPortrait(g, reward, bx, by, bs, bs);
            if (!owned) {
                g.setColor(new Color(0, 0, 0, 120));
                g.fillRect(bx, by, bs, bs);
                drawLock(g, bx + bs / 2, by + bs / 2 - 14, 1.6, new Color(235, 235, 245));
            }
            UI.fitOutlineCenter(g, reward.name, bx + bs / 2, by + bs + 22, bs + 30, 18, Color.WHITE, reward.color.darker(), 2);
            g.setFont(UI.font(10));
            g.setColor(owned ? new Color(120, 230, 120) : new Color(143, 220, 221));
            UI.centerText(g, owned ? "ALREADY OWNED" : "NEW FIGHTER", bx + bs / 2, by + bs + 38);
        } else {
            g.setColor(new Color(16, 69, 70));
            g.fillRect(bx, by, bs, bs);
            g.setFont(UI.font(40));
            g.setColor(new Color(143, 220, 221));
            UI.centerText(g, "*", bx + bs / 2, by + bs / 2 + 18);
            g.setFont(UI.font(12));
            g.setColor(Color.WHITE);
            UI.centerText(g, "GLORY!", bx + bs / 2, by + bs + 22);
        }
        g.setFont(UI.font(10));
        g.setColor(new Color(170, 178, 205));
        g.drawString("DIFFICULTY", rx + 140, ey + 40);
        for (int i = 0; i < 5; i++) {
            g.setColor(i < c.stars() ? new Color(143, 220, 221) : new Color(24, 100, 103));
            star(g, rx + 148 + (i % 3) * 22, ey + 62 + (i / 3) * 22, 10);
        }

        // ---------- pilih karakter ----------
        int hy = p.y + 300;
        g.setColor(new Color(255, 255, 255, 18));
        g.fillRoundRect(p.x + 24, hy, p.width - 48, 108, 14, 14);
        g.setFont(UI.font(12));
        g.setColor(new Color(143, 220, 221));
        g.drawString("CHOOSE YOUR FIGHTER", p.x + 38, hy + 20);
        if (!heroes.isEmpty()) {
            CharacterData d = roster.get(heroes.get(heroPos));
            Fighter pf = preview[heroes.get(heroPos)];
            pf.state = Fighter.State.IDLE;
            int cx = p.x + p.width / 2 - 150;
            FighterRenderer.drawScaled(g, pf, tick, cx, hy + 102, 0.95);
            UI.fitOutlineCenter(g, d.name, cx + 170, hy + 40, 220, 24, Color.WHITE, d.color.darker(), 3);
            g.setFont(UI.font(11));
            g.setColor(new Color(210, 210, 228));
            UI.centerText(g, d.noSkills ? "Skill segera hadir" : d.skill1Name + " / " + d.skill2Name + (d.skill3Name.isEmpty() ? "" : " / " + d.skill3Name), cx + 170, hy + 58);
            statBar(g, "POWER", d.power, cx + 90, hy + 74, d.color);
            statBar(g, "SPEED", d.speed, cx + 90, hy + 88, d.color);
            statBar(g, "DEFENSE", d.defense, cx + 90, hy + 102, d.color);
            g.setFont(UI.font(10));
            g.setColor(new Color(170, 178, 205));
            String cnt = (heroPos + 1) + " / " + heroes.size() + (heroes.size() > 1 ? "   (A / D)" : "");
            g.drawString(cnt, p.x + p.width - 38 - g.getFontMetrics().stringWidth(cnt), hy + 20);
            for (int k = 0; k < 2; k++) {
                if (heroes.size() < 2) break;
                Rectangle a = heroArrow(k == 0);
                a.y = hy + 24;
                boolean hov = a.contains(mouse.x, mouse.y);
                g.setColor(new Color(0, 0, 0, hov ? 210 : 150));
                g.fillRoundRect(a.x, a.y, a.width, a.height, 10, 10);
                g.setColor(new Color(143, 220, 221));
                int ccx = a.x + a.width / 2, ccy = a.y + a.height / 2, dd = k == 0 ? -1 : 1;
                g.fillPolygon(new int[]{ccx - dd * 8, ccx - dd * 8, ccx + dd * 9}, new int[]{ccy - 13, ccy + 13, ccy}, 3);
            }
        }

        // ---------- tombol mulai ----------
        Rectangle s = popupStart();
        boolean hov = s.contains(mouse.x, mouse.y);
        g.setColor(Color.BLACK);
        g.fillRoundRect(s.x - 3, s.y - 3, s.width + 6, s.height + 6, 16, 16);
        g.setPaint(new GradientPaint(0, s.y, hov ? new Color(143, 220, 221) : new Color(143, 220, 221), 0, s.y + s.height,
                new Color(214, 100, 10)));
        g.fillRoundRect(s.x, s.y, s.width, s.height, 14, 14);
        g.setPaint(null);
        g.setFont(UI.font(24));
        UI.outlineCenter(g, "START!", s.x + s.width / 2, s.y + 32, Color.WHITE, new Color(120, 50, 0), 2);
        g.setFont(UI.font(10));
        g.setColor(new Color(190, 198, 225));
        UI.centerText(g, "A / D : CHANGE FIGHTER      ENTER : START      ESC : CLOSE", p.x + p.width / 2, p.y + p.height - 8);
    }

    private void statBar(Graphics2D g, String label, int val, int x, int y, Color c) {
        g.setFont(UI.font(10));
        g.setColor(Color.WHITE);
        g.drawString(label, x, y);
        for (int i = 0; i < 10; i++) {
            g.setColor(i < val ? c.brighter() : new Color(255, 255, 255, 40));
            g.fillRect(x + 64 + i * 10, y - 8, 8, 8);
        }
    }

    private List<String> wrap(Graphics2D g, String text, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : text.split(" ")) {
            String t = line.length() == 0 ? w : line + " " + w;
            if (g.getFontMetrics().stringWidth(t) > maxW && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(t);
            }
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    // ------------------------------------------------------------------ gambar pulau (dari PETA PETUALANGAN)
    private final Rectangle[] islandRect = new Rectangle[Math.max(1, maps.size())];

    /** Pulau dari gambar assets/maps/<nama>.png (green screen sudah dibuang), diperbesar agar memenuhi layar. */
    private BufferedImage makeIsland(Adventure.MapDef m, int mapIdx) {
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        BufferedImage src = assets.AssetManager.image("/assets/maps/" + m.image + ".png");
        if (src == null) {
            islandRect[mapIdx] = new Rectangle(W / 2 - 200, 80, 400, 300);
            return out;
        }
        double maxW = 900, maxH = 364;
        double sc = Math.min(maxW / src.getWidth(), maxH / src.getHeight());
        int rw = (int) Math.round(src.getWidth() * sc), rh = (int) Math.round(src.getHeight() * sc);
        int rx = (W - rw) / 2, ry = 58;
        islandRect[mapIdx] = new Rectangle(rx, ry, rw, rh);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        BufferedImage cur = src;                       // perkecil bertahap supaya tetap halus
        int tw = cur.getWidth(), th = cur.getHeight();
        while (tw / 2 >= rw && th / 2 >= rh) {
            tw /= 2;
            th /= 2;
            BufferedImage t = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
            Graphics2D tg = t.createGraphics();
            tg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            tg.drawImage(cur, 0, 0, tw, th, null);
            tg.dispose();
            cur = t;
        }
        g.drawImage(cur, rx, ry, rw, rh, null);
        g.dispose();
        return out;
    }

    private static void joglo(BufferedImage img, int x, int y) {
        rect(img, x - 6, y - 3, 12, 6, 0xFFEADFC4);
        rect(img, x - 1, y, 3, 3, 0xFF6B4528);
        rect(img, x - 5, y - 2, 2, 2, 0xFF6FA8DC);
        rect(img, x + 3, y - 2, 2, 2, 0xFF6FA8DC);
        for (int r = 0; r < 6; r++) rect(img, x - (4 + r), y - 10 + r, 8 + 2 * r, 1, r % 2 == 0 ? 0xFFB4402E : 0xFF9C3426);
        rect(img, x - 2, y - 11, 4, 1, 0xFF5A2A20);
        rect(img, x - 9, y - 4, 18, 1, 0xFF70503A);
        rect(img, x - 6, y + 3, 12, 1, 0xFF8A7A5C);
    }

    private static void monument(BufferedImage img, int x, int y) {
        rect(img, x - 4, y + 1, 9, 2, 0xFFB8AC90);
        rect(img, x - 1, y - 14, 3, 15, 0xFFF0EAD8);
        rect(img, x - 3, y - 16, 7, 2, 0xFFD9CDB0);
        rect(img, x, y - 20, 1, 4, 0xFFD9CDB0);
        rect(img, x + 6, y - 14, 1, 17, 0xFF6B4528);          // tiang bendera
        rect(img, x + 7, y - 14, 6, 2, 0xFFD8202C);
        rect(img, x + 7, y - 12, 6, 2, 0xFFFFFFFF);
    }

    private static void warehouse(BufferedImage img, int x, int y) {
        rect(img, x - 7, y - 6, 14, 9, 0xFF70788E);
        rect(img, x - 8, y - 8, 16, 2, 0xFF4A5068);
        rect(img, x - 2, y - 2, 4, 5, 0xFF2A2E3E);
        for (int i = -6; i < 7; i += 3) px(img, x + i, y - 4, 0xFF5A6278);
        rect(img, x - 7, y + 3, 14, 1, 0xFF3A3F52);
    }

    private static void lamp(BufferedImage img, int x, int y) {
        rect(img, x, y - 8, 1, 9, 0xFF2A2E3E);
        rect(img, x - 1, y - 10, 3, 2, 0xFFFFE08A);
    }

    private static int[] rgb(int r, int g, int b) {
        return new int[]{0xFF000000 | (r << 16) | (g << 8) | b};
    }

    private static int[] rgba(int r, int g, int b, int a) {
        return new int[]{(a << 24) | (r << 16) | (g << 8) | b};
    }

    private static int shade(int argb, int d) {
        int a = argb >>> 24, r = clamp(((argb >> 16) & 255) + d), g = clamp(((argb >> 8) & 255) + d), b = clamp((argb & 255) + d);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static void px(BufferedImage img, int x, int y, int col) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) img.setRGB(x, y, col);
    }

    private static void rect(BufferedImage img, int x, int y, int w, int h, int col) {
        for (int yy = 0; yy < h; yy++) for (int xx = 0; xx < w; xx++) px(img, x + xx, y + yy, col);
    }

    private static void tree(BufferedImage img, int x, int y) {
        int out = 0xFF1C2A1E, dark = 0xFF2E7D3A, mid = 0xFF3FA04A, light = 0xFF6CC468;
        rect(img, x - 1, y, 2, 4, 0xFF6B4528);
        for (int dy = -6; dy <= 0; dy++) {
            for (int dx = -5; dx <= 5; dx++) {
                double d = Math.hypot(dx / 5.0, (dy + 3) / 3.4);
                if (d < 1.0) px(img, x + dx, y + dy, d > 0.86 ? out : (dx + dy < -4 ? light : (dx > 1 ? dark : mid)));
            }
        }
    }

    private static void house(BufferedImage img, int x, int y) {
        rect(img, x - 5, y - 4, 10, 7, 0xFFEADFC4);
        rect(img, x - 1, y - 1, 3, 4, 0xFF6B4528);
        rect(img, x - 4, y - 3, 2, 2, 0xFF6FA8DC);
        for (int i = 0; i < 4; i++) rect(img, x - 6 + i, y - 8 + i, 12 - 2 * i, 1, i % 2 == 0 ? 0xFFC8483C : 0xFFB03A30);
        rect(img, x - 3, y - 5, 6, 1, 0xFFB03A30);
        rect(img, x - 5, y + 3, 10, 1, 0xFF8A7A5C);
    }

    private static void crate(BufferedImage img, int x, int y) {
        rect(img, x - 3, y - 3, 7, 7, 0xFF1C1618);
        rect(img, x - 2, y - 2, 5, 5, 0xFFA87A48);
        px(img, x - 2, y - 2, 0xFF6B4528);
        px(img, x + 2, y + 2, 0xFF6B4528);
        px(img, x - 2, y + 2, 0xFF6B4528);
        px(img, x + 2, y - 2, 0xFF6B4528);
        px(img, x, y, 0xFF6B4528);
    }

    private static void bollard(BufferedImage img, int x, int y) {
        rect(img, x - 2, y - 3, 5, 6, 0xFF1C1618);
        rect(img, x - 1, y - 2, 3, 4, 0xFF3A3F52);
        rect(img, x - 2, y - 4, 5, 2, 0xFF50566E);
    }
}
