package main;

import controller.InputHandler;
import game.BattlePanel;
import game.SurvivalPanel;
import java.awt.CardLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import model.Adventure;
import model.CharacterData;
import model.GameMode;
import ui.AdventureMapPanel;
import ui.CharacterGalleryPanel;
import ui.CharacterSelectPanel;
import ui.DifficultyPanel;
import ui.LoadingPanel;
import ui.LoginPanel;
import ui.MapSelectPanel;
import ui.MainMenuPanel;
import ui.ProfilePanel;
import ui.ScoreboardPanel;
import ui.SurvivalIntroPanel;
import ui.ScreenPanel;
import ui.SettingsPanel;

/** Titik awal aplikasi + pengatur perpindahan layar. */
public class Main {
    private static final CardLayout cards = new CardLayout();
    private static final JPanel root = new JPanel(cards);
    private static final Map<String, ScreenPanel> screens = new HashMap<>();
    private static ScreenPanel current;
    private static InputHandler input;
    private static CharacterSelectPanel select;
    private static BattlePanel battle;
    private static SurvivalPanel survival;
    private static MapSelectPanel mapSelect;
    private static AdventureMapPanel adventurePanel;
    private static MainMenuPanel menuPanel;

    public static void main(String[] args) {
        model.Settings.load();
        SwingUtilities.invokeLater(Main::init);
    }

    private static void init() {
        input = new InputHandler();
        select = new CharacterSelectPanel(input);
        battle = new BattlePanel(input);
        mapSelect = new MapSelectPanel(input);
        survival = new SurvivalPanel(input);
        register("login", new LoginPanel(input));
        register("loading", new LoadingPanel());
        menuPanel = new MainMenuPanel(input);
        register("menu", menuPanel);
        register("settings", new SettingsPanel(input));
        register("select", select);
        adventurePanel = new AdventureMapPanel(input);
        register("adventure", adventurePanel);
        register("difficulty", new DifficultyPanel(input));
        register("mapselect", mapSelect);
        register("gallery", new CharacterGalleryPanel(input));
        register("battle", battle);
        register("scoreboard", new ScoreboardPanel(input));
        register("profile", new ProfilePanel(input));
        register("survivalintro", new SurvivalIntroPanel(input));
        register("survival", survival);

        JFrame frame = new JFrame("INDOPRIDE COMBAT");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (model.Account.isLoggedIn()) logout();     // harus keluar akun dulu; keluar aplikasi lewat layar login
                else System.exit(0);
            }
        });
        frame.setContentPane(root);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent e) {
                input.clearAll();   // cegah tombol "nyangkut" saat jendela kehilangan fokus
            }
        });
        frame.setVisible(true);
        show("login");
    }

    private static void register(String name, ScreenPanel p) {
        screens.put(name, p);
        root.add(p, name);
    }

    private static void show(String name) {
        if (current != null) current.onHide();
        current = screens.get(name);
        cards.show(root, name);
        input.clearPressed();
        current.onShow();
        // ATRIBUSI AI (Claude): musik lobi dibuat dengan bantuan AI.
        // musik lobi untuk semua layar menu; login, loading, dan arena punya musik sendiri
        if (!name.equals("login") && !name.equals("loading") && !name.equals("battle") && !name.equals("survival")) {
            assets.Sfx.track("music_lobby");
        }
    }

    public static void showMenu() { show("menu"); }

    /** Menu utama tepat setelah login/loading: popup iklan acara ikut tampil (ATRIBUSI AI (Claude): dibuat dengan bantuan AI). */
    public static void showMenuAfterLogin() {
        menuPanel.showAdOnNextShow();
        show("menu");
    }

    // ATRIBUSI AI (Claude): showLoading() dibuat dengan bantuan AI.
    /** Layar loading singkat setelah login, lalu otomatis ke menu utama. */
    public static void showLoading() { show("loading"); }

    /** Layar login (awal aplikasi). */
    public static void showLogin() { show("login"); }

    /** Keluar dari akun lalu kembali ke layar login. */
    public static void logout() {
        model.Account.logout();
        show("login");
    }

    public static void showSettings() { show("settings"); }

    /** Papan skor (mode Bertahan). */
    public static void showScoreboard() { show("scoreboard"); }

    /** Profil pemain. */
    public static void showProfile() { show("profile"); }

    /** Penjelasan mode Bertahan + pilih karakter. */
    public static void openSurvivalIntro() { show("survivalintro"); }

    /** Mulai pertarungan Bertahan dengan karakter pilihan. */
    public static void startSurvival(CharacterData hero) {
        survival.start(hero);
        show("survival");
    }

    // ATRIBUSI AI (Claude): dibuat dengan bantuan AI.
    /** Lanjutkan mode Bertahan dari simpanan. */
    public static void resumeSurvival(CharacterData hero, logic.SurvivalSave save) {
        survival.resume(hero, save);
        show("survival");
    }

    /** Layar peta Petualangan. */
    public static void showAdventure() { show("adventure"); }

    // ATRIBUSI AI (Claude): showAdventure(int) dibuat dengan bantuan AI.
    /** Layar peta Petualangan, langsung terfokus ke peta ke-mapIndex. */
    public static void showAdventure(int mapIndex) {
        adventurePanel.focusMap(mapIndex);
        show("adventure");
    }

    /** Mulai satu babak Petualangan dengan karakter pilihan pemain. */
    public static void startAdventureBattle(CharacterData hero, Adventure.Chapter chapter) {
        battle.startAdventure(hero, chapter);
        show("battle");
    }

    public static void openSelect(GameMode mode) {
        select.setMode(mode);
        show("select");
    }

    /** Pilih tingkat kesulitan komputer (mode Play vs Computer). */
    public static void openDifficulty() { show("difficulty"); }

    /** Galeri karakter beserta penjelasan skill. */
    public static void showGallery() { show("gallery"); }

    /** Kedua pemain sudah mengunci karakter -> pilih map. */
    public static void openMapSelect(CharacterData p1, CharacterData p2, boolean vsComputer) {
        mapSelect.setup(p1, p2, vsComputer);
        show("mapselect");
    }

    /** Kembali ke pemilihan karakter tanpa mereset pilihan. */
    public static void openSelectAgain() {
        select.keepNext();
        show("select");
    }

    public static void startBattle(CharacterData p1, CharacterData p2, boolean vsComputer, String mapId) {
        battle.start(p1, p2, vsComputer, mapId);
        show("battle");
    }

    /** Mode Latihan melawan dummy. */
    public static void startTraining(CharacterData hero) {
        battle.startTraining(hero);
        show("battle");
    }

    public static void exit() {
        System.exit(0);
    }
}
