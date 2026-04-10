/**
 * Concentration.java
 * concentration game
 * @author Isaiah Santamaria
 * @version 4/8/2026
*/
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
/**
 * Main class for the Concentration game. Builds the GUI, manages game state,
 * and handles user interaction through CardButton action listeners.
 */
public class ConcentrationBonus implements Runnable {

    private static final int ROWS = 6;
    private static final int COLS = 6;
    private static final int MAX_NUMBER = 99; // values in [0, MAX_NUMBER]
    private static final int PAIRS  = (ROWS * COLS) / 2; 

    //  GUI components 
    private JFrame frame;
    private JPanel gridPanel;
    private JLabel statusLabel;
    private JButton newGameButton;
    private JButton resetButton;
    private JButton cheatButton;

    //  card grid 
    private CardButton[][] cards; // the extended-JButton grid

    //  game state 
    private int[][] values; // hidden values behind each card
    private int[][] valuesOrig; // saved for Reset
    private boolean waitingForNext;// true after a non-match is shown
    private CardButton firstCard; // first card flipped this turn
    private CardButton secondCard; // second card flipped this turn (non-match)

    //  player state 
    private int currentRound = 1;
    private int  redScore;
    private int  blueScore;
    private boolean redTurn; // true = Red's turn, false = Blue's turn
    private int  matchesFound;

    //cheatMode
    private boolean isCheat = true;

    /**
     * Builds and displays the game window on the Event Dispatch Thread.
     */
    @Override
    public void run() {
        frame = new JFrame("Concentration");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(8, 8));

        // status bar at top
        statusLabel = new JLabel("Welcome to Concentration!", SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        frame.add(statusLabel, BorderLayout.NORTH);

        // card grid
        gridPanel = new JPanel(new GridLayout(ROWS, COLS, 0, 0));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        frame.add(gridPanel, BorderLayout.CENTER);

        // control buttons at bottom 
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 8));
        newGameButton = new JButton("New Game");
        resetButton   = new JButton("Reset");
        cheatButton = new JButton("Cheat Mode");

        newGameButton.addActionListener(e -> startNewGame());
        resetButton.addActionListener(e -> resetGame());
        cheatButton.addActionListener(e -> cheatGame());

        controlPanel.add(newGameButton);
        controlPanel.add(resetButton);
        controlPanel.add(cheatButton);
        frame.add(controlPanel, BorderLayout.SOUTH);

        // initialise and show 
        buildGrid();
        startNewGame();

        frame.pack();
        frame.setMinimumSize(new Dimension(500, 560));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // Grid construction
    /**
     * Creates the ROWS x COLS grid of CardButtons and adds them to the panel.
     * Called once; thereafter cards are reused and only their state changes.
     */
    private void buildGrid() {
        cards = new CardButton[ROWS][COLS];
        gridPanel.removeAll();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                CardButton btn = new CardButton(r, c);
                btn.addActionListener(this::handleCardClick);
                cards[r][c] = btn;
                gridPanel.add(btn);
            }
            
        }
    }

    // Game lifecycle
    /**
     * Starts a completely new game: shuffles fresh random values and resets all
     * state. Called when the New Game button is pressed or on first launch.
     */
    private void startNewGame() {
        values = generateValues();
        valuesOrig = copyMatrix(values);
        initGameState();
        applyBoardToCards();
    }

    /**
     * Resets the board to the same configuration (same values) but restarts
     * scores and turn order from the beginning.
     */
    private void resetGame() {
        values = copyMatrix(valuesOrig);
        initGameState();
        applyBoardToCards();
    }

    /**
     * Display all the cards in the board to visable
     */
    private void cheatGame() {
    isCheat = !isCheat; // toggle the cheat state
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                CardButton card = cards[r][c];
                if (!card.isMatched()) {         // leave matched cards alone
                    if (isCheat) {
                        card.hideCard();         // cheat OFF → hide all
                    } else {
                        card.reveal();           // cheat ON  → show all
                    }
                }
            }
        }

    ///cheatButton.setText(isCheat ? "Cheat Mode" : "Hide Cards");
    }

    /**
     * Resets all non-value game state (scores, turn, flags) to initial values.
     */
    private void initGameState() {
        redScore = 0;
        blueScore = 0;
        redTurn = true;
        matchesFound  = 0;
        waitingForNext = false;
        firstCard = null;
        secondCard = null;
        updateStatus("Round " + currentRound + " Red's turn");
    }

    /**
     * Pushes the current values matrix into each CardButton so it knows what
     * value it holds, then hides all unmatched cards.
     */
    private void applyBoardToCards() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                cards[r][c].setValue(values[r][c]);
                cards[r][c].hideCard();
            }
        }
    }


    /**
     * Handles a click on any CardButton.
     * Implements the turn/wait/match/mismatch state machine.
     * @param e the ActionEvent from the clicked CardButton
     */
    private void handleCardClick(ActionEvent e) {
        CardButton clicked = (CardButton) e.getSource();

        // If a matched card is clicked, do nothing.
        if (clicked.isMatched()) {
            return;
        }

        // After a non-match result is displayed, ANY card click clears the
        // mismatched pair and starts the next player's turn.
        if (waitingForNext) {
            firstCard.hideCard();
            secondCard.hideCard();
            firstCard  = null;
            secondCard = null;
            waitingForNext = false;
            updateStatus("Round "+ currentRound  + " " + (redTurn ? "Red" : "Blue") + "'s turn");

            // If the card they clicked to clear is not already revealed,
            // treat this click as the first card of the new turn.
            if (!clicked.isRevealed()) {
                clicked.reveal();
                firstCard = clicked;
                currentRound ++;
                updateStatus("Round " + currentRound  + " " + (redTurn ? "Red" : "Blue") + " select again");
                
            }
            return;
        }

        // first card and first turn
        if (firstCard == null) {
            clicked.reveal();
            firstCard = clicked;
            updateStatus((redTurn ? "Red" : "Blue") + " select again");
            return;
        }

        // Prevent clicking the same card twice in one turn.
        if (clicked == firstCard) {
            return;
        }

        // Second card select evaluate the turn.
        clicked.reveal();
        secondCard = clicked;

        if (firstCard.getValue() == secondCard.getValue()) {
            // --- MATCH ---
            Color playerColor = redTurn ? Color.RED : Color.BLUE;
            firstCard.markMatched(playerColor);
            secondCard.markMatched(playerColor);

            if (redTurn) {
                redScore++;
            } else {
                blueScore++;
            }
            matchesFound++;

            firstCard  = null;
            secondCard = null;

            if (matchesFound == PAIRS) {
                showFinalScore();
            } else {
                updateStatus("Match for "+ (redTurn ? "Red" : "Blue") + ", press any to continue");
            }
            // Same player goes again — do NOT flip redTurn.

        } else {
            // --- NO MATCH ---
            // Leave cards visible; wait for next click to hide them.
            waitingForNext = true;
            String nextPlayer = redTurn ? "Blue" : "Red";
            updateStatus("Mismatch for "+ (redTurn ? "Red" : "Blue")+ ", press any to continue");
            redTurn = !redTurn;
        }
    }

    // End-of-game
    /**
     * Displays the final score in the status label and in a dialog box.
     */
    private void showFinalScore() {
        String result;
        if (redScore > blueScore) {
            result = "Red wins! " + redScore + " to " + blueScore + ".";
        } else if (blueScore > redScore) {
            result = "Blue wins! " + blueScore + " to " + redScore + ".";
        } else {
            result = "Players tied with " + redScore + " matches each";
        }
        updateStatus(result);
        JOptionPane.showMessageDialog(frame, result, "Game Over",
                JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Sets the status label text.
     * @param message the message to display
     */
    private void updateStatus(String message) {
        statusLabel.setText(message);
    }

    /**
     * Generates a ROWS x COLS matrix of integers where each value in
     * [0, MAX_NUMBER] appears exactly twice, placed at random positions.
     * @return the filled value matrix
     */
    private int[][] generateValues() {
        int[][] mat = new int[ROWS][COLS];
        boolean[][] filled = new boolean[ROWS][COLS];
        // Collect PAIRS unique values.
        int[] pool = new int[PAIRS];
        boolean[] used = new boolean[MAX_NUMBER + 1];
        for (int i = 0; i < PAIRS; i++) {
            int v;
            do {
                v = (int) (Math.random() * (MAX_NUMBER + 1));
            } while (used[v]);
            used[v] = true;
            pool[i] = v;
        }
        // Place each value twice at distinct random positions.
        for (int p = 0; p < PAIRS; p++) {
            for (int copy = 0; copy < 2; copy++) {
                int r, c;
                do {
                    r = (int) (Math.random() * ROWS);
                    c = (int) (Math.random() * COLS);
                } while (filled[r][c]);
                mat[r][c]    = pool[p];
                filled[r][c] = true;
            }
        }
        return mat;
    }

    /**
     * Returns a deep copy of a 2-D int array.
     * @param src the source matrix
     * @return the copied matrix
     */
    private int[][] copyMatrix(int[][] src) {
        int[][] copy = new int[src.length][src[0].length];
        for (int r = 0; r < src.length; r++) {
            System.arraycopy(src[r], 0, copy[r], 0, src[r].length);
        }
        return copy;
    }
 
    /**
     * Program entry point. Launches the GUI on the Event Dispatch Thread.
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new ConcentrationBonus());
    }
}

/**
 * A JButton that represents one card in the Concentration grid.
 * It knows its row/column position, the hidden value it holds, whether it has
 * been flipped face-up this turn, and whether it has been permanently matched.
 */
class CardButton extends JButton {

    /** Row index of this card in the grid. */
    private final int row;

    /** Column index of this card in the grid. */
    private final int col;

    /** The hidden integer value on this card. */
    private int value;

    /** True while the card is face-up (either selected or matched). */
    private boolean revealed;

    /** True once this card is part of a confirmed match. */
    private boolean matched;

    /**
     * Constructs a hidden CardButton at the given grid position.
     * @param row the row index
     * @param col the column index
     */
    public CardButton(int row, int col) {
        this.row = row;
        this.col = col;
        applyBaseStyle();
        hideCard();
    }

    /**
     * Applies the common visual style shared by all card states.
     */
    private void applyBaseStyle() {
        setOpaque(true);
        setBorderPainted(false);
        setFont(new Font("SansSerif", Font.BOLD, 18));
        setPreferredSize(new Dimension(72, 72));
    }
    /**
     * Hides the card face-down (white background, no text).
     * Does nothing if the card is already matched.
     */
    public void hideCard() {
        if (matched) {
            return;
        }
        revealed = false;
        setBackground(Color.WHITE);
        setForeground(Color.black);  
        setText("?");
    }

    



    /**
     * Flips the card face-up showing its value with a light-grey background.
     */
    public void reveal() {
        revealed = true;
        setBackground(Color.WHITE);
        setForeground(Color.BLACK);
        setText(String.valueOf(value));
    }

    /**
     * Permanently marks this card as matched, colouring it with the player's
     * colour and disabling further interaction.
     * @param playerColor Color.RED for the red player, Color.BLUE for blue
     */
    public void markMatched(Color playerColor) {
        matched  = true;
        revealed = true;
        setForeground(playerColor);   // red or blue text only
        setText(String.valueOf(value));
    }

    /**
     * Sets the hidden value stored in this card.
     * @param value the integer value to store
     */
    public void setValue(int value) {
        setText("?");
        this.value = value;
    }

    /**
     * Returns the hidden value stored in this card.
     * @return the card's integer value
     */
    public int getValue() {
        return value;
    }

    /**
     * Returns the row index of this card.
     * @return the row index
     */
    public int getRow() {
        return row;
    }

    /**
     * Returns the column index of this card.
     * @return the column index
     */
    public int getCol() {
        return col;
    }

    /**
     * Returns whether this card is currently face-up.
     * @return true if revealed
     */
    public boolean isRevealed() {
        return revealed;
    }

    /**
     * Returns whether this card has been permanently matched.
     * @return true if matched
     */
    public boolean isMatched() {
        return matched;
    }
}