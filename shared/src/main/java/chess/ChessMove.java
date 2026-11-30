package chess;

import java.util.Objects;

/**
 * Represents moving a chess piece on a chessboard
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessMove {
    private final ChessPosition startPosition;
    private final ChessPosition endPosition;
    private final ChessPiece.PieceType promotionPiece;

    public ChessMove(ChessPosition startPosition, ChessPosition endPosition,
                     ChessPiece.PieceType promotionPiece) {
        this.startPosition = startPosition;
        this.endPosition = endPosition;
        this.promotionPiece = promotionPiece;
    }

    /**
     * @return ChessPosition of starting location
     */
    public ChessPosition getStartPosition() {
        return startPosition;
    }

    /**
     * @return ChessPosition of ending location
     */
    public ChessPosition getEndPosition() {
        return endPosition;
    }

    /**
     * Gets the type of piece to promote a pawn to if pawn promotion is part of this
     * chess move
     *
     * @return Type of piece to promote a pawn to, or null if no promotion
     */
    public ChessPiece.PieceType getPromotionPiece() {
        return promotionPiece;
    }

    public static ChessMove buildMove(String notation, String promotion) throws InvalidMoveException {
        notation = notation.trim().toLowerCase();

        if (!notation.matches("^[a-h][1-8][a-h][1-8]$")) {
            throw new InvalidMoveException();
        }

        ChessPosition startPosition = ChessBoard.algebraicToMatrix(notation.substring(0, 2));
        ChessPosition endPosition = ChessBoard.algebraicToMatrix(notation.substring(2));

        ChessPiece.PieceType promotionPiece = null;

        if (promotion != null) {
            promotionPiece = switch (promotion.toUpperCase()) {
                case "Q" -> ChessPiece.PieceType.QUEEN;
                case "K" -> ChessPiece.PieceType.KNIGHT;
                case "R" -> ChessPiece.PieceType.ROOK;
                case "B" -> ChessPiece.PieceType.BISHOP;
                default -> throw new InvalidMoveException();
            };
        }

        return new ChessMove(startPosition, endPosition, promotionPiece);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChessMove chessMove = (ChessMove) o;
        return Objects.equals(startPosition, chessMove.startPosition)
                && Objects.equals(endPosition, chessMove.endPosition)
                && promotionPiece == chessMove.promotionPiece;
    }

    @Override
    public int hashCode() {
        return Objects.hash(startPosition, endPosition, promotionPiece);
    }

    @Override
    public String toString() {
        return startPosition.toString() + " → " + endPosition.toString();
    }
}
