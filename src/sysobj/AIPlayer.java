package sysobj;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import system.Const;

/**
 * AI Player extends Player, but implements a few methods that Player doesn't
 * need, mainly to do with determining if they have a legal move, what move they
 * should take, and what card they should play if they choose to play a card.
 * 
 * @since 23
 */
public class AIPlayer extends Player {

	/**
	 * Default constructor.
	 * @since 23
	 */
	public AIPlayer() {
	}
	
	/***
	 * Name-only constructor for an AI player.
	 * @param name of the AI player
	 * @since 23
	 */
	public AIPlayer(String name) {
		super(name);
		isHuman = false;
	}

	/**
	 * Parameterized constructor for AIPlayer, setting their name and orientation
	 * in the UI.
	 * @param name The name of the player.
	 * @param orientation Where in the UI they are occupying.
	 * @since 23
	 */
	public AIPlayer(String name, int orientation) {
		super(name, orientation);
	}

	/**
	 * Based on the last card played, decide if the right move is to play a card
	 * or to draw a card, or to pass the turn.
	 * @param lastPlayedCard The last card played to the discard pile.
	 * @return an integer representing which choice they made.
	 * @since 23
	 */
	public int decidePlayDraw(Card lastPlayedCard) {
		// store the result of hasLegalMove locally instead of calling it twice
		boolean hasMove = hasLegalMove(lastPlayedCard);
		if (!hasMove && getHandSize() >= Const.MAX_HAND_SIZE) {
			return Const.PASS;
		}

		if (hasMove) {
			return Const.PLAY;
		} else {
			return Const.DRAW;
		}
	}

	/**
	 * The logic to determine which card the AI player should play. Right now, a
	 * card is simply selected at random. However, if I wanted to add a difficulty
	 * slider, this is where that implementation would go.
	 * @param lastPlayedCard The last card played to the discard pile.
	 * @return The Card the AI player has decided to play.
	 * 
	 * @since 23
	 */
	public Card decideCard(Card lastPlayedCard) {
		/* ai will look through its hand and pick the first card that matches 
		 * the last played card in either rank or suit. if it picks an 8, it will
		 * pick a suit/rank at random. */
		for (Card c : this.hand) {
			Rank rank = c.getRank();
			if (rank == Rank.EIGHT) {
				return c;
			}

			if (rank == lastPlayedCard.getRank()
					|| c.getSuit() == lastPlayedCard.getSuit()) {
				return c;
			}
		}
		System.out.println("AIPlayer.decideCard() returned null card selection.");
		return null;
	}
	
	/**
	 * This card selection logic is designed to guide the AI through a selection
	 * process to determine what the optimal play is. The order of priorities is
	 * explained within: The method will select a card based on the current state
	 * of the game (what is the last card played, how many cards does each player
	 * have in their hand) and return it.
	 * 
	 * @return The card to be played.
	 * @param lastPlayedCard The card that was last played on the previous turn.
	 * @param oppPlyrCards How many cards the player opposite the AI has.
	 * @param prvPlyrCards How many cards the player before the AI has.
	 * @param nxtPlyrCards How many cards the player after the AI has.
	 * */
	public Card decideCard(
			Card lastPlayedCard,
			int oppPlyrCards,
			int prvPlyrCards,
			int nxtPlyrCards) {

		Rank rank;
		boolean lastPlayedIsTwo = lastPlayedCard.getRank() == Rank.TWO;

		/* Order of priorities:
		 * 
		 * 1. Playing cards that force opponents to draw (4 if there is no 2 on 
		 * the stack, otherwise, a 2)
		 * 
		 * 2. Playing cards that screw opponents by skipping turns/reversing turn
		 * order: if the player opposite has <= 3 cards in hand, skip the next
		 * player's turn. If the player who just played has <= 3 cards in hand,
		 * reverse the turn order to make them play again.
		 * 
		 * 3. Playing cards that either change the suit to the dominant suit in
		 * hand, or playing a card of the dominant suit in hand, in that order.
		 * 
		 * 4. If none of the above is true, and an eight is available, play it 
		 * and change the suit to the dominant suit in hand, if there is one.
		 * 
		 * 5. If none of the above is true, play any card.
		 * 
		 * This could be optimized for difficulty by taking into account penalty
		 * points so AI won't play cards that would result in them taking penalty
		 */

		// This is a little inefficient with the use of matches()
		System.out.printf("Hand: ");
		for (Card card : hand) {
			System.out.print(card.getRank() + " of " + card.getSuit() + ", ");
			rank = card.getRank();

			if (card.matches(lastPlayedCard)) {
				if (rank == Rank.FOUR) {
					// Prioritize playing a four
					return card;

				} else if (rank == Rank.TWO && lastPlayedIsTwo) {
					// Always play a two on top of a two
					return card;

				} else if (rank == Rank.ACE && prvPlyrCards <= Const.SMALL_HAND) {
					// Make prev. player play again if they have few cards in hand
					return card;

				} else if (rank == Rank.QUEEN && oppPlyrCards <= Const.SMALL_HAND) {
					// Skip the next player's turn if the opposite player has few cards
					return card;

				} else if (rank == Rank.EIGHT) {
					return card;
					
				} else {
					// Any other card
					return card;
				}
				
			} else {
				// Card would be an illegal play
				continue;
			}
		}
		System.out.println("decideCard is returning NULL.");

		// Player didn't have any legal cards in hand, this shouldn't be reached
		return null;
	}

	/**
	 * When the AI player plays an 8, they must decide a suit for the 8. Right now,
	 * they choose one at random. If I wanted to modify the difficulty of the AI,
	 * I could get it to take into account how many of x suit they have in their
	 * hand and change the suit to match that suit.
	 * @return Suit The suit that they are changing the 8 to.
	 * @since 23
	 */
	public Suit chooseSuit(Difficulty difficulty) {
		if (difficulty == Difficulty.EASY) {
			Random r = new Random();
			int choice = r.nextInt(4);
			switch (choice) {
			case 0: return Suit.CLUBS;
			case 1: return Suit.DIAMONDS;
			case 2: return Suit.HEARTS;
			case 3: return Suit.SPADES;
			default: System.out.println("AIPlayer.chooseSuit() reached default case."); return null;
			}
		} else if (difficulty == Difficulty.HARD) {
			// Choose the suit that appears most in-hand
			Map<Suit, Integer> suitOccurrences = new HashMap<>();
			int maxOcc = 0;
			Suit retSuit = null;
			
			// Fill the map
			for (Card c : hand) {
				Suit suit = c.getSuit();
				if (suitOccurrences.containsKey(suit)) {
					// increase count for suit
					int occ = suitOccurrences.get(suit);
					suitOccurrences.put(suit, ++occ);
				} else {
					// add the suit
					suitOccurrences.put(suit, 0);
				}
			}
			
			// Find the suit that occurs most in the map
			for (Suit suit : suitOccurrences.keySet()) {
				if (suitOccurrences.get(suit) >= maxOcc) {
					retSuit = suit;
				}
			}
			
			return retSuit;
		}
		
		// Something went horribly wrong
		System.out.println("chooseSuit() is returning NULL.");
		return null;
	}
	
	/**
	 * Find the dominant suit in hand. If there is none, pick one at random.
	 * 
	 * @return The dominant suit.
	 */
	public Suit findDominantSuit() {
		Suit retSuit = null;
		int count = 0;
		Map<Suit, Integer> freqMap = new HashMap<>();

		for (Card card : hand) {
			Suit suit = card.getSuit();
			
			/* If the suit doesn't exist in the map yet, insert it. Otherwise, 
			 * need to increase the amt of times we've seen that suit. */
			if (!freqMap.containsKey(suit)) {
				freqMap.put(retSuit, 1);
			} else {
				int newCount = freqMap.get(suit);
				freqMap.put(suit, newCount);
			}
		}
		
		for (Suit suit : freqMap.keySet()) {
			int temp = freqMap.get(suit);
			if (freqMap.get(suit) > count) {
				retSuit = suit;
				count = temp;
			}
		}
		
		return retSuit;
	}
	
}
