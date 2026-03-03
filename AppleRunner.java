
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.ArrayList;
import javax.swing.*;

public class AppleRunner extends JPanel implements ActionListener, KeyListener {

    // ================= WINDOW =================
    int WIDTH = 900;
    int HEIGHT = 320;

    // ================= STATES =================
    enum GameState {
        START, PLAYING, PAUSED, GAME_OVER
    }
    GameState state = GameState.START;

    // ================= IMAGES =================
    Image appleRun, appleJump, appleDead;
    Image knife1, knife2, cloudImg;

    // ================= ENTITY =================
    class Entity {

        double x, y, w, h;
        double rotation = 0;
        Image img;

        Entity(double x, double y, double w, double h, Image img) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.img = img;
        }
    }

    Entity apple;
    ArrayList<Entity> knives = new ArrayList<>();
    ArrayList<Entity> clouds = new ArrayList<>();
    ArrayList<Particle> particles = new ArrayList<>();

    // ================= PARTICLES =================
    class Particle {

        double x, y, vx, vy, life;

        Particle(double x, double y) {
            this.x = x;
            this.y = y;
            vx = Math.random() * 6 - 3;
            vy = -Math.random() * 4;
            life = 40;
        }

        void update() {
            x += vx;
            y += vy;
            vy += 0.3;
            life--;
        }
    }

    // ================= PHYSICS =================
    double velocityX = -9;
    double velocityY = 0;
    double gravity = 0.9;

    int groundY = HEIGHT - 40;
    int groundOffset = 0;

    // ================= CAMERA =================
    int shake = 0;

    // ================= SCORE =================
    int score = 0;
    int highScore = 0;

    // ================= DAY/NIGHT =================
    float dayProgress = 0;

    // ================= TIMERS =================
    Timer loop;
    Timer spawn;

    // =================================================
    public AppleRunner() {

        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        addKeyListener(this);

        // LOAD IMAGES (YOUR GIFS)
        appleRun = new ImageIcon(getClass().getResource("./img/apple-run.gif")).getImage();
        appleJump = new ImageIcon(getClass().getResource("./img/apple-jump.png")).getImage();
        appleDead = new ImageIcon(getClass().getResource("./img/apple-dead.png")).getImage();

        knife1 = new ImageIcon(getClass().getResource("./img/knife1.gif")).getImage();
        knife2 = new ImageIcon(getClass().getResource("./img/knife2.png")).getImage();

        cloudImg = new ImageIcon(getClass().getResource("./img/cloud.gif")).getImage();

        apple = new Entity(100, groundY - 70, 70, 70, appleRun);

        for (int i = 0; i < 5; i++) {
            clouds.add(new Entity(i * 220, 40 + (i % 2) * 20, 140, 70, cloudImg));
        }

        loadHighScore();

        loop = new Timer(1000 / 60, this);
        spawn = new Timer(1400, e -> spawnKnife());
    }

    // =================================================
    void spawnKnife() {
        if (state != GameState.PLAYING) {
            return;
        }

        Image img = Math.random() > 0.5 ? knife1 : knife2;
        knives.add(new Entity(WIDTH, groundY - 60, 60, 60, img));
    }

    // =================================================
    void updateGame() {

        if (state != GameState.PLAYING) {
            return;
        }

        // Day/Night cycle
        dayProgress += 0.001f;

        // gravity
        velocityY += gravity;
        apple.y += velocityY;

        if (apple.y > groundY - 70) {
            apple.y = groundY - 70;
            velocityY = 0;
            apple.rotation = 0;
            apple.img = appleRun;
        } else {
            apple.rotation += 8; // rotation jump effect
        }

        // knives
        for (Entity k : knives) {
            k.x += velocityX;
            k.rotation += 10;

            if (collide(apple, k)) {
                state = GameState.GAME_OVER;
                apple.img = appleDead;
                explodeJuice();
                shake = 18;
                saveHighScore();
                loop.stop();
                spawn.stop();
            }
        }

        // particles
        particles.removeIf(p -> p.life <= 0);
        for (Particle p : particles) {
            p.update();
        }

        // clouds
        for (Entity c : clouds) {
            c.x -= 1.5;
            if (c.x < -150) {
                c.x = WIDTH;
            }
        }

        groundOffset += velocityX;
        if (groundOffset < -40) {
            groundOffset = 0;
        }

        // difficulty curve
        velocityX -= 0.0008;

        score++;
        if (score > highScore) {
            highScore = score;
        }

        if (shake > 0) {
            shake--;
        }
    }

    // =================================================
    void explodeJuice() {
        for (int i = 0; i < 40; i++) {
            particles.add(new Particle(apple.x + 30, apple.y + 30));
        }
    }

    boolean collide(Entity a, Entity b) {
        return a.x < b.x + b.w
                && a.x + a.w > b.x
                && a.y < b.y + b.h
                && a.y + a.h > b.y;
    }

    // =================================================
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        int sx = (shake > 0) ? (int) (Math.random() * 10 - 5) : 0;
        int sy = (shake > 0) ? (int) (Math.random() * 10 - 5) : 0;
        g2.translate(sx, sy);

        draw(g2);
    }

    void draw(Graphics2D g) {

        // DAY NIGHT COLOR
        float t = (float) ((Math.sin(dayProgress) + 1) / 2);
        Color sky = new Color(
                (int) (30 + 200 * t),
                (int) (60 + 180 * t),
                (int) (120 + 135 * t));
        g.setColor(sky);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // clouds
        for (Entity c : clouds) {
            g.drawImage(c.img, (int) c.x, (int) c.y, (int) c.w, (int) c.h, null);
        }

        // ground
        g.setColor(Color.BLACK);
        g.fillRect(0, groundY, WIDTH, 3);

        for (int i = 0; i < WIDTH; i += 40) {
            g.drawLine(i + groundOffset, groundY, i + 20 + groundOffset, groundY);
        }

        drawRotated(g, apple);

        for (Entity k : knives) {
            drawRotated(g, k);
        }

        // particles
        g.setColor(new Color(255, 80, 80));
        for (Particle p : particles) {
            g.fillOval((int) p.x, (int) p.y, 6, 6);
        }

        // UI
        g.setFont(new Font("Segoe UI", Font.BOLD, 22));
        g.drawString("Score: " + score, 20, 30);
        g.drawString("High: " + highScore, 20, 55);

        if (state == GameState.START) {
            g.setFont(new Font("Segoe UI", Font.BOLD, 36));
            g.drawString("🍎 APPLE RUNNER", 280, 140);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 18));
            g.drawString("SPACE = Jump | ESC = Pause", 310, 180);
        }

        if (state == GameState.PAUSED) {
            g.drawString("PAUSED", 400, 150);
        }

        if (state == GameState.GAME_OVER) {
            g.drawString("GAME OVER - SPACE", 300, 150);
        }
    }

    void drawRotated(Graphics2D g, Entity e) {
        g.rotate(Math.toRadians(e.rotation),
                e.x + e.w / 2, e.y + e.h / 2);
        g.drawImage(e.img, (int) e.x, (int) e.y,
                (int) e.w, (int) e.h, null);
        g.rotate(-Math.toRadians(e.rotation),
                e.x + e.w / 2, e.y + e.h / 2);
    }

    // =================================================
    void loadHighScore() {
        try (DataInputStream in
                = new DataInputStream(new FileInputStream("save.dat"))) {
            highScore = in.readInt();
        } catch (Exception ignored) {
        }
    }

    void saveHighScore() {
        try (DataOutputStream out
                = new DataOutputStream(new FileOutputStream("save.dat"))) {
            out.writeInt(highScore);
        } catch (Exception ignored) {
        }
    }

    // =================================================
    public void actionPerformed(ActionEvent e) {
        updateGame();
        repaint();
    }

    // ================= INPUT =================
    public void keyPressed(KeyEvent e) {

        if (e.getKeyCode() == KeyEvent.VK_SPACE) {

            if (state == GameState.START) {
                state = GameState.PLAYING;
                loop.start();
                spawn.start();
                return;
            }

            if (state == GameState.PLAYING && velocityY == 0) {
                velocityY = -17;
                apple.img = appleJump;
            }

            if (state == GameState.GAME_OVER) {
                knives.clear();
                particles.clear();
                score = 0;
                velocityX = -9;
                apple.img = appleRun;
                state = GameState.PLAYING;
                loop.start();
                spawn.start();
            }
        }

        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
            if (state == GameState.PLAYING) {
                state = GameState.PAUSED;
            } else if (state == GameState.PAUSED) {
                state = GameState.PLAYING;
            }
        }
    }

    public void keyReleased(KeyEvent e) {
    }

    public void keyTyped(KeyEvent e) {
    }
}
