import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import javax.swing.JFrame;

public class Jeu_Snake {

    public static void main(String[] args) {
        Fenetre fenetre = new Fenetre();
    }

    // --- CLASSE FENETRE ---
    static class Fenetre extends JFrame implements KeyListener {
        private final int WIDTH = 50;
        private final int GRID_SIZE = 13;

        private Snake snake;
        private Fruit fruit;
        private Obstacle[] obstacles;

        private boolean gameLost = false;
        private int offset = 0;
        private int score = 0;

        public Fenetre() {
            this.setTitle("Snake");
            this.setSize(GRID_SIZE * WIDTH, GRID_SIZE * WIDTH);
            this.setResizable(false);
            this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            this.setLocationRelativeTo(null);

            // Instanciation des objets
            snake = new Snake(0, 0, 39);

            // 4 obstacles représentants les 4 bordures
            obstacles = new Obstacle[4];
            obstacles[0] = new Obstacle(0, -1, GRID_SIZE, 1);           // Haut
            obstacles[1] = new Obstacle(0, GRID_SIZE, GRID_SIZE, 1);    // Bas
            obstacles[2] = new Obstacle(-1, 0, 1, GRID_SIZE);           // Gauche
            obstacles[3] = new Obstacle(GRID_SIZE, 0, 1, GRID_SIZE);    // Droite

            fruit = new Fruit(GRID_SIZE, snake);

            this.addKeyListener(this);
            this.setVisible(true);

            // Remplacement du Thread.sleep par un Timer Swing (16 ms = ~60 FPS)
            javax.swing.Timer timer = new javax.swing.Timer(16, e -> {
                if (!gameLost) {
                    offset += 5;
                    Snake.SnakeElement head = null;

                    if (offset >= WIDTH) {
                        offset = 0;
                        snake.deplacer();
                        head = snake.getHead();

                        // Verification collision obstacles
                        for (int i = 0; i < obstacles.length; i++) {
                            if (obstacles[i].touche(head.x, head.y)) {
                                gameLost = true;
                            }
                        }

                        // Auto-collision avec le corps (boucle for classique)
                        Snake.SnakeElement[] corpsTableau = snake.corps.toArray(new Snake.SnakeElement[0]);
                        for (int i = 1; i < corpsTableau.length; i++) {
                            if (corpsTableau[i].x == head.x && corpsTableau[i].y == head.y) {
                                gameLost = true;
                            }
                        }

                        // Collision Fruit
                        if (head.x == fruit.x && head.y == fruit.y) {
                            snake.isGrowing = true;
                            score += 10;
                            fruit.createApple(GRID_SIZE, snake);
                        }
                    }
                }

                // Le rafraîchissement est demandé ici par le Timer
                repaint();
            });

            // Démarrage de la boucle de jeu
            timer.start();
        }

        @Override
        public void paint(Graphics g) {
            super.paint(g);

            if (gameLost) {
                g.setColor(Color.RED);
                g.setFont(new Font("Arial", Font.BOLD, 40));
                g.drawString("Partie terminée", GRID_SIZE * WIDTH / 2 - g.getFontMetrics().stringWidth("Partie terminée") / 2, GRID_SIZE * WIDTH / 2);
                return;
            }

            // Dessin du fruit
            fruit.dessiner(g, WIDTH);

            // Dessin du serpent
            Snake.SnakeElement[] corpsTableau = snake.corps.toArray(new Snake.SnakeElement[0]);
            g.setColor(Color.DARK_GRAY);
            for (int i = 0; i < corpsTableau.length; i++) {
                Snake.SnakeElement p = corpsTableau[i];

                if (p.direction == 37 || p.direction == 39) {
                    g.fillRect(p.x * WIDTH + ((p.direction == 37) ? -offset : offset), p.y * WIDTH, WIDTH, WIDTH);
                } else {
                    g.fillRect(p.x * WIDTH, p.y * WIDTH + ((p.direction == 38) ? -offset : offset), WIDTH, WIDTH);
                }
            }

            // Score
            g.setColor(Color.BLUE);
            g.drawString("Score : " + score, 20, 50);

            // Force la synchronisation graphique pour éviter le scintillement sous Linux/Windows
            Toolkit.getDefaultToolkit().sync();
        }

        @Override
        public void keyTyped(KeyEvent e) {}

        @Override
        public void keyPressed(KeyEvent e) {
            int keyCode = e.getKeyCode();
            if (keyCode >= 37 && keyCode <= 40) {
                if (Math.abs(keyCode - snake.newDirection) != 2) {
                    snake.newDirection = keyCode;
                }
            }
        }

        @Override
        public void keyReleased(KeyEvent e) {}

        // --- CLASSE SNAKE ---
        static class Snake {
            Deque<SnakeElement> corps = new ArrayDeque<>();
            int newDirection = 39;
            boolean isGrowing = false;

            Snake(int startX, int startY, int dir) {
                this.newDirection = dir;
                corps.add(new SnakeElement(startX, startY, dir));
            }

            SnakeElement getHead() {
                return corps.getFirst();
            }

            void deplacer() {
                try {
                    SnakeElement head = (SnakeElement) corps.getFirst().clone();
                    head.move();
                    head.direction = newDirection;
                    corps.addFirst(head);

                    if (!isGrowing) {
                        corps.pollLast();
                    } else {
                        isGrowing = false;
                    }
                } catch (CloneNotSupportedException e) {
                    e.printStackTrace();
                }
            }

            // --- CLASSE SNAKEELEMENT ---
            static class SnakeElement implements Cloneable {
                public int x, y, direction;

                public SnakeElement(int x, int y, int direction) {
                    this.x = x;
                    this.y = y;
                    this.direction = direction;
                }

                public void move() {
                    if (direction == 37 || direction == 39) {
                        x += (direction == 37) ? -1 : 1;
                    } else {
                        y += (direction == 38) ? -1 : 1;
                    }
                }

                @Override
                protected Object clone() throws CloneNotSupportedException {
                    return new SnakeElement(x, y, direction);
                }
            }
        }

        // --- CLASSE OBSTACLE ---
        static class Obstacle {
            int x, y, largeur, hauteur;

            Obstacle(int x, int y, int largeur, int hauteur) {
                this.x = x;
                this.y = y;
                this.largeur = largeur;
                this.hauteur = hauteur;
            }

            boolean touche(int px, int py) {
                return (px >= x && px < x + largeur && py >= y && py < y + hauteur);
            }
        }

        // --- CLASSE FRUIT ---
        static class Fruit {
            int x, y;
            Random rand = new Random();

            Fruit(int gridSize, Snake snake) {
                createApple(gridSize, snake);
            }

            void createApple(int gridSize, Snake snake) {
                boolean positionAvailable;
                do {
                    this.x = rand.nextInt(gridSize - 1);
                    this.y = rand.nextInt(gridSize - 1);
                    positionAvailable = true;

                    Snake.SnakeElement[] corpsTableau = snake.corps.toArray(new Snake.SnakeElement[0]);
                    for (int i = 0; i < corpsTableau.length; i++) {
                        if (corpsTableau[i].x == this.x && corpsTableau[i].y == this.y) {
                            positionAvailable = false;
                            break;
                        }
                    }
                } while (!positionAvailable);
            }

            void dessiner(Graphics g, int width) {
                g.setColor(Color.RED);
                g.fillOval(x * width + width / 4, y * width + width / 4, width / 2, width / 2);
            }
        }
    }
}
