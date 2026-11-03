public class State {
    private Ilayout layout;
    private ID playersTurn;
    private int visitCount;
    private double winScore;

    public State(Ilayout layout, ID playersTurn)
    {
        validate(layout, playersTurn);
        this.layout = layout;
        this.playersTurn = playersTurn;
        this.visitCount = 0;
        this.winScore = 0.0;
    }

    public Ilayout getLayout()
    {
        return layout;
    }

    public ID getPlayersTurn()
    {
        return playersTurn;
    }

    public int getVisitCount()
    {
        return visitCount;
    }

    public double getWinScore()
    {
        return winScore;
    }

    public static void validate(Ilayout layout, ID playersTurn)
    {
        if (layout == null || playersTurn == ID.Blank)
        {
            throw new IllegalArgumentException("Invalid State.");
        }
    }
}
