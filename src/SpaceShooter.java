import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;


public class SpaceShooter extends JPanel implements ActionListener, KeyListener {
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int FPS = 60;

    private Timer timer;
    private Player player;
    private List<Enemy> enemies;
    private List<Bullet> bullets;
    private List<EnemyBullet> enemyBullets;
    private List<PowerUp> powerUps;
    private List<Explosion> explosions;
    private List<Star> stars;

    private int score;
    private int level;
    private int enemySpawnTimer;
    private boolean gameOver;
    private boolean paused;
    private Random rand;

    public SpaceShooter() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);

        rand = new Random();
        init();

        timer = new Timer(1000 / FPS, this);
        timer.start();
    }

    private void init() {
        player = new Player(WIDTH / 2, HEIGHT - 100);
        enemies = new ArrayList<>();
        bullets = new ArrayList<>();
        enemyBullets = new ArrayList<>();
        powerUps = new ArrayList<>();
        explosions = new ArrayList<>();
        stars = new ArrayList<>();

        // Create starfield
        for (int i = 0; i < 100; i++) {
            stars.add(new Star(rand.nextInt(WIDTH), rand.nextInt(HEIGHT)));
        }

        score = 0;
        level = 1;
        enemySpawnTimer = 0;
        gameOver = false;
        paused = false;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!gameOver && !paused) {
            update();
        }
        repaint();
    }

    private void update() {
        // Update stars
        for (Star star : stars) {
            star.update();
            if (star.y > HEIGHT) {
                star.y = 0;
                star.x = rand.nextInt(WIDTH);
            }
        }

        // Update player
        player.update();

        // Spawn enemies
        enemySpawnTimer++;
        int spawnRate = Math.max(30, 60 - level * 5);
        if (enemySpawnTimer > spawnRate) {
            enemySpawnTimer = 0;
            int type = rand.nextInt(3);
            enemies.add(new Enemy(rand.nextInt(WIDTH - 40), -40, type, level));
        }

        // Update enemies
        Iterator<Enemy> enemyIt = enemies.iterator();
        while (enemyIt.hasNext()) {
            Enemy enemy = enemyIt.next();
            enemy.update();

            // Enemy shooting
            if (rand.nextInt(100) < 2 + level) {
                enemyBullets.add(new EnemyBullet(enemy.x + enemy.width / 2, enemy.y + enemy.height));
            }

            // Remove off-screen enemies
            if (enemy.y > HEIGHT + 50) {
                enemyIt.remove();
            }

            // Check collision with player
            if (player.isAlive() && enemy.getBounds().intersects(player.getBounds())) {
                player.hit(20);
                explosions.add(new Explosion(enemy.x, enemy.y, false));
                enemyIt.remove();
            }
        }

        // Update bullets
        Iterator<Bullet> bulletIt = bullets.iterator();
        while (bulletIt.hasNext()) {
            Bullet bullet = bulletIt.next();
            bullet.update();

            if (bullet.y < -10) {
                bulletIt.remove();
                continue;
            }

            // Check collision with enemies
            Iterator<Enemy> enemyCheckIt = enemies.iterator();
            while (enemyCheckIt.hasNext()) {
                Enemy enemy = enemyCheckIt.next();
                if (bullet.getBounds().intersects(enemy.getBounds())) {
                    enemy.hp--;
                    bulletIt.remove();

                    if (enemy.hp <= 0) {
                        score += enemy.points;
                        explosions.add(new Explosion(enemy.x, enemy.y, false));
                        enemyCheckIt.remove();

                        // Drop power-up
                        if (rand.nextInt(10) < 3) {
                            powerUps.add(new PowerUp(enemy.x, enemy.y, rand.nextInt(3)));
                        }
                    }
                    break;
                }
            }
        }

        // Update enemy bullets
        Iterator<EnemyBullet> enemyBulletIt = enemyBullets.iterator();
        while (enemyBulletIt.hasNext()) {
            EnemyBullet eb = enemyBulletIt.next();
            eb.update();

            if (eb.y > HEIGHT + 10) {
                enemyBulletIt.remove();
                continue;
            }

            if (player.isAlive() && eb.getBounds().intersects(player.getBounds())) {
                player.hit(10);
                enemyBulletIt.remove();
            }
        }

        // Update power-ups
        Iterator<PowerUp> powerUpIt = powerUps.iterator();
        while (powerUpIt.hasNext()) {
            PowerUp pu = powerUpIt.next();
            pu.update();

            if (pu.y > HEIGHT) {
                powerUpIt.remove();
                continue;
            }

            if (player.isAlive() && pu.getBounds().intersects(player.getBounds())) {
                player.applyPowerUp(pu.type);
                powerUpIt.remove();
            }
        }

        // Update explosions
        explosions.removeIf(exp -> !exp.isAlive());
        for (Explosion exp : explosions) {
            exp.update();
        }

        // Check player death
        if (!player.isAlive()) {
            gameOver = true;
        }

        // Level up
        if (score > level * 1000) {
            level++;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw stars
        for (Star star : stars) {
            star.draw(g2d);
        }

        // Draw game objects
        for (Bullet bullet : bullets) bullet.draw(g2d);
        for (EnemyBullet eb : enemyBullets) eb.draw(g2d);
        for (Enemy enemy : enemies) enemy.draw(g2d);
        for (PowerUp pu : powerUps) pu.draw(g2d);
        for (Explosion exp : explosions) exp.draw(g2d);

        if (player.isAlive()) {
            player.draw(g2d);
        }

        // Draw HUD
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 20));
        g2d.drawString("Score: " + score, 10, 30);
        g2d.drawString("Level: " + level, 10, 60);

        // Health bar
        g2d.drawString("HP:", WIDTH - 150, 30);
        g2d.setColor(Color.RED);
        g2d.fillRect(WIDTH - 100, 15, player.hp, 20);
        g2d.setColor(Color.WHITE);
        g2d.drawRect(WIDTH - 100, 15, 100, 20);

        // Weapon indicator
        String weapon = player.weaponLevel == 1 ? "Single" : player.weaponLevel == 2 ? "Double" : "Triple";
        g2d.drawString("Weapon: " + weapon, 10, 90);

        if (gameOver) {
            g2d.setFont(new Font("Arial", Font.BOLD, 48));
            g2d.setColor(Color.RED);
            String msg = "GAME OVER";
            int msgWidth = g2d.getFontMetrics().stringWidth(msg);
            g2d.drawString(msg, WIDTH / 2 - msgWidth / 2, HEIGHT / 2);

            g2d.setFont(new Font("Arial", Font.PLAIN, 24));
            String restart = "Press R to Restart";
            int restartWidth = g2d.getFontMetrics().stringWidth(restart);
            g2d.setColor(Color.WHITE);
            g2d.drawString(restart, WIDTH / 2 - restartWidth / 2, HEIGHT / 2 + 50);
        }

        if (paused) {
            g2d.setFont(new Font("Arial", Font.BOLD, 48));
            g2d.setColor(Color.YELLOW);
            String msg = "PAUSED";
            int msgWidth = g2d.getFontMetrics().stringWidth(msg);
            g2d.drawString(msg, WIDTH / 2 - msgWidth / 2, HEIGHT / 2);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        if (key == KeyEvent.VK_R && gameOver) {
            init();
        }

        if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE) {
            paused = !paused;
        }

        if (!gameOver && !paused) {
            if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) player.left = true;
            if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) player.right = true;
            if (key == KeyEvent.VK_UP || key == KeyEvent.VK_W) player.up = true;
            if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) player.down = true;
            if (key == KeyEvent.VK_SPACE) player.shooting = true;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) player.left = false;
        if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) player.right = false;
        if (key == KeyEvent.VK_UP || key == KeyEvent.VK_W) player.up = false;
        if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) player.down = false;
        if (key == KeyEvent.VK_SPACE) player.shooting = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    // Inner classes
    class Player {
        double x, y;
        int width = 40, height = 40;
        int hp = 100;
        double speed = 5;
        boolean left, right, up, down, shooting;
        int shootCooldown = 0;
        int weaponLevel = 1;

        Player(double x, double y) {
            this.x = x;
            this.y = y;
        }

        void update() {
            if (left) x -= speed;
            if (right) x += speed;
            if (up) y -= speed;
            if (down) y += speed;

            x = Math.max(0, Math.min(WIDTH - width, x));
            y = Math.max(0, Math.min(HEIGHT - height, y));

            if (shooting && shootCooldown <= 0) {
                shoot();
                shootCooldown = 10;
            }

            if (shootCooldown > 0) shootCooldown--;
        }

        void shoot() {
            if (weaponLevel == 1) {
                bullets.add(new Bullet(x + width / 2 - 2, y));
            } else if (weaponLevel == 2) {
                bullets.add(new Bullet(x + 10, y));
                bullets.add(new Bullet(x + width - 10, y));
            } else {
                bullets.add(new Bullet(x + width / 2 - 2, y));
                bullets.add(new Bullet(x + 5, y + 10));
                bullets.add(new Bullet(x + width - 5, y + 10));
            }
        }

        void hit(int damage) {
            hp -= damage;
            if (hp < 0) hp = 0;
            explosions.add(new Explosion(x, y, true));
        }

        void applyPowerUp(int type) {
            if (type == 0) { // Health
                hp = Math.min(100, hp + 30);
            } else if (type == 1) { // Weapon upgrade
                weaponLevel = Math.min(3, weaponLevel + 1);
            } else { // Score boost
                score += 100;
            }
        }

        boolean isAlive() {
            return hp > 0;
        }

        Rectangle2D getBounds() {
            return new Rectangle2D.Double(x, y, width, height);
        }

        void draw(Graphics2D g) {
            // Ship body
            g.setColor(new Color(0, 150, 255));
            int[] xPoints = {(int)x + width/2, (int)x, (int)x + width};
            int[] yPoints = {(int)y, (int)y + height, (int)y + height};
            g.fillPolygon(xPoints, yPoints, 3);

            // Cockpit
            g.setColor(new Color(100, 200, 255));
            g.fillOval((int)x + width/2 - 8, (int)y + 10, 16, 16);

            // Wings
            g.setColor(new Color(0, 100, 200));
            g.fillRect((int)x - 5, (int)y + height - 15, 10, 15);
            g.fillRect((int)x + width - 5, (int)y + height - 15, 10, 15);
        }
    }

    class Enemy {
        double x, y;
        int width, height;
        double speed;
        int hp;
        int points;
        int type;
        double angle = 0;

        Enemy(double x, double y, int type, int level) {
            this.x = x;
            this.y = y;
            this.type = type;

            if (type == 0) { // Fast
                width = height = 30;
                speed = 2 + level * 0.3;
                hp = 1;
                points = 10;
            } else if (type == 1) { // Medium
                width = height = 40;
                speed = 1.5 + level * 0.2;
                hp = 2;
                points = 20;
            } else { // Tank
                width = height = 50;
                speed = 1 + level * 0.1;
                hp = 3;
                points = 30;
            }
        }

        void update() {
            y += speed;
            angle += 0.05;

            if (type == 0) {
                x += Math.sin(y * 0.05) * 2;
            }
        }

        Rectangle2D getBounds() {
            return new Rectangle2D.Double(x, y, width, height);
        }

        void draw(Graphics2D g) {
            g.translate(x + width/2, y + height/2);
            g.rotate(angle);

            if (type == 0) {
                g.setColor(new Color(255, 100, 100));
                g.fillOval(-width/2, -height/2, width, height);
                g.setColor(new Color(200, 50, 50));
                g.fillOval(-width/4, -height/4, width/2, height/2);
            } else if (type == 1) {
                g.setColor(new Color(255, 150, 0));
                int[] xp = {0, -width/2, 0, width/2};
                int[] yp = {-height/2, height/2, height/3, height/2};
                g.fillPolygon(xp, yp, 4);
            } else {
                g.setColor(new Color(150, 0, 255));
                g.fillRect(-width/2, -height/2, width, height);
                g.setColor(new Color(100, 0, 200));
                g.fillRect(-width/3, -height/3, width*2/3, height*2/3);
            }



            g.rotate(-angle);
            g.translate(-(x + width/2), -(y + height/2));
        }
    }

    class Bullet {
        double x, y;
        double speed = 10;
        int width = 4, height = 15;

        Bullet(double x, double y) {
            this.x = x;
            this.y = y;
        }

        void update() {
            y -= speed;
        }

        Rectangle2D getBounds() {
            return new Rectangle2D.Double(x, y, width, height);
        }

        void draw(Graphics2D g) {
            g.setColor(Color.YELLOW);
            g.fillRect((int)x, (int)y, width, height);
            g.setColor(Color.WHITE);
            g.fillRect((int)x + 1, (int)y, 2, height);
        }
    }

    class EnemyBullet {
        double x, y;
        double speed = 5;
        int width = 6, height = 12;

        EnemyBullet(double x, double y) {
            this.x = x;
            this.y = y;
        }

        void update() {
            y += speed;
        }

        Rectangle2D getBounds() {
            return new Rectangle2D.Double(x, y, width, height);
        }

        void draw(Graphics2D g) {
            g.setColor(Color.RED);
            g.fillOval((int)x, (int)y, width, height);
        }
    }

    class PowerUp {
        double x, y;
        double speed = 2;
        int size = 20;
        int type; // 0: health, 1: weapon, 2: score

        PowerUp(double x, double y, int type) {
            this.x = x;
            this.y = y;
            this.type = type;
        }

        void update() {
            y += speed;
        }

        Rectangle2D getBounds() {
            return new Rectangle2D.Double(x, y, size, size);
        }

        void draw(Graphics2D g) {
            if (type == 0) {
                g.setColor(Color.GREEN);
                g.fillRect((int)x, (int)y, size, size);
                g.setColor(Color.WHITE);
                g.fillRect((int)x + 8, (int)y + 4, 4, 12);
                g.fillRect((int)x + 4, (int)y + 8, 12, 4);
            } else if (type == 1) {
                g.setColor(Color.ORANGE);
                g.fillOval((int)x, (int)y, size, size);
                g.setColor(Color.YELLOW);
                g.fillOval((int)x + 5, (int)y + 5, size - 10, size - 10);
            } else {
                g.setColor(Color.CYAN);
                int[] xp = {(int)x + size/2, (int)x, (int)x + size/2, (int)x + size};
                int[] yp = {(int)y, (int)y + size/2, (int)y + size, (int)y + size/2};
                g.fillPolygon(xp, yp, 4);
            }
        }
    }

    class Explosion {
        double x, y;
        int frame = 0;
        int maxFrame = 20;
        boolean small;

        Explosion(double x, double y, boolean small) {
            this.x = x;
            this.y = y;
            this.small = small;
        }

        void update() {
            frame++;
        }

        boolean isAlive() {
            return frame < maxFrame;
        }

        void draw(Graphics2D g) {
            float progress = (float)frame / maxFrame;
            int size = (int)(30 * (1 - progress) * (small ? 0.5 : 1));
            int alpha = (int)(255 * (1 - progress));

            g.setColor(new Color(255, 200, 0, alpha));
            g.fillOval((int)x - size/2, (int)y - size/2, size, size);
            g.setColor(new Color(255, 100, 0, alpha));
            g.fillOval((int)x - size/3, (int)y - size/3, size*2/3, size*2/3);
        }
    }

    class Star {
        double x, y;
        double speed;
        int size;

        Star(double x, double y) {
            this.x = x;
            this.y = y;
            this.speed = 0.5 + Math.random() * 2;
            this.size = rand.nextInt(2) + 1;
        }

        void update() {
            y += speed;
        }

        void draw(Graphics2D g) {
            g.setColor(Color.WHITE);
            g.fillRect((int)x, (int)y, size, size);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Space Shooter");
            SpaceShooter game = new SpaceShooter();
            frame.add(game);
            frame.pack();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setResizable(false);
            frame.setVisible(true);
        });
    }
}